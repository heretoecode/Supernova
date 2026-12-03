package com.archos.mediacenter.video.leanback.details;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * P35 (REVIEW_0158_12; DETAILS.md › Extras): the Extras player opened nearly full screen, off centre, with the sharp
 * page showing round it. Proof: the video window is two thirds of the screen each way at 16:9 (1280 x 720 at 1080p,
 * 2560 x 1440 at 4K), never taller than two thirds of the screen; the blur and centring are drawn in the window code.
 */
public class P35TrailerWindowTest {
    @Test
    public void windowIsTwoThirdsAt1080p() {
        int[] size = PreviewTrailer.window(1920, 1080);
        assertEquals(1280, size[0]);
        assertEquals(720, size[1]);
    }

    @Test
    public void windowIsTwoThirdsAt4k() {
        int[] size = PreviewTrailer.window(3840, 2160);
        assertEquals(2560, size[0]);
        assertEquals(1440, size[1]);
    }

    @Test
    public void windowKeeps16by9OnAWideScreen() {
        int[] size = PreviewTrailer.window(2560, 1080);
        assertEquals(720, size[1]);
        assertEquals(1280, size[0]);
    }
}
