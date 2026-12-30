package org.horizon36596.simloop.vision;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Collections;

import org.junit.jupiter.api.Test;

/** Verify printed 36h11 cells in rendered pixels, including the two border rings. */
class AprilTagRenderingTest {
    private static final FrameStyle STYLE = FrameStyle.builder().light(1, 0, 0, 0, 1).build();
    // An 8-inch tag 32 inches ahead of a 320-pixel focal length lens spans 80 pixels.
    private static final SimFrameRenderer RENDERER = SimFrameRenderer.builder(
            new CameraLens(320, 320, 80, 80, 160, 160), CameraMount.front(0, 10, 0))
            .style(STYLE).build();

    @Test
    void rendersReferencePatternsInPrintedOrientation() {
        // Reference family v3.4.5, white = 1, most significant bit at the upper left.
        checkPattern(0, 0xd5d628584L);
        checkPattern(30, 0xe4aba3076L);
        checkPattern(586, 0xe83be4b73L);
    }

    @Test
    void upsideDownPrintRotatesPixelsAndCornersWithoutChangingVisibility() {
        AprilTagLayout upright = AprilTagLayout.builder().addTag(30, 32, 0, 10, Math.PI, 8).build();
        AprilTagLayout inverted = AprilTagLayout.builder()
                .addTiltedTag(30, 32, 0, 10, Math.PI, 0, 8, true).build();
        SimFrame normal = RENDERER.render(Collections.emptyList(), 0, 0, 0, CameraOccluders.none(), upright);
        SimFrame flipped = RENDERER.render(Collections.emptyList(), 0, 0, 0, CameraOccluders.none(), inverted);
        for (int y = 35; y <= 125; y += 10) {
            for (int x = 35; x <= 125; x += 10) {
                assertEquals(normal.getRgb(x, y), flipped.getRgb(160 - x, 160 - y));
            }
        }
        SimTagCamera camera = new SimTagCamera(RENDERER.getLens(), RENDERER.getMount(),
                0, Double.POSITIVE_INFINITY, 90, Collections.emptyList());
        double[][] original = camera.observe(upright, 0, 0, 0).get(0).getCornersPx();
        double[][] rotated = camera.observe(inverted, 0, 0, 0).get(0).getCornersPx();
        for (int i = 0; i < 4; i++) {
            assertEquals(original[(i + 2) % 4][0], rotated[i][0], 1e-9);
            assertEquals(original[(i + 2) % 4][1], rotated[i][1], 1e-9);
        }
    }

    @Test
    void idsOutsideTheFamilyStillRenderForGeometryTests() {
        AprilTagLayout layout = AprilTagLayout.builder().addTag(587, 32, 0, 10, Math.PI, 8).build();
        SimFrame frame = RENDERER.render(Collections.emptyList(), 0, 0, 0, CameraOccluders.none(), layout);
        assertEquals(587, frame.getTagIdAt(80, 80));
    }

    private static void checkPattern(int id, long pattern) {
        AprilTagLayout layout = AprilTagLayout.builder().addTag(id, 32, 0, 10, Math.PI, 8).build();
        SimFrame frame = RENDERER.render(Collections.emptyList(), 0, 0, 0, CameraOccluders.none(), layout);
        for (int row = 0; row < 10; row++) {
            for (int col = 0; col < 10; col++) {
                boolean white = row == 0 || col == 0 || row == 9 || col == 9;
                if (row >= 2 && row <= 7 && col >= 2 && col <= 7) {
                    white = ((pattern >>> (35 - (row - 2) * 6 - (col - 2))) & 1L) != 0;
                }
                assertEquals(white ? STYLE.getTagWhiteRgb() : STYLE.getTagBlackRgb(),
                        frame.getRgb(35 + col * 10, 35 + row * 10),
                        "tag " + id + " at column " + col + ", row " + row);
            }
        }
    }
}
