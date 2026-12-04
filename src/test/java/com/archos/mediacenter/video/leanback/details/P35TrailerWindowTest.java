package com.archos.mediacenter.video.leanback.details;

import static org.junit.Assert.assertEquals;

import android.app.Dialog;
import android.view.View;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;
import com.archos.mediascraper.ScraperTrailer;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * P35 (REVIEW_0158_12; DETAILS.md › Extras): the Extras player opened nearly full screen, off centre, with the sharp
 * page showing round it. Proof: the video window is two thirds of the screen each way at 16:9 (1280 x 720 at 1080p,
 * 2560 x 1440 at 4K), never taller than two thirds of the screen; the blur and centring are drawn in the window code.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P35TrailerWindowTest {
    @Test
    public void openedWindowIsCentredOverTheWholeScreen() throws Exception {
        var host = Robolectric.buildActivity(androidx.fragment.app.FragmentActivity.class).setup().visible();
        try {
            PreviewTrailer.show(host.get(), new ScraperTrailer(ScraperTrailer.Type.SHOW_TRAILER, "Official Trailer",
                                                               "abcdefghijk", "YouTube", ""));
            Dialog dialog = ShadowDialog.getLatestDialog();
            assertNotNull("the trailer opened", dialog);
            View stage = dialog.getWindow().getDecorView().findViewWithTag("trailer.stage");
            assertNotNull("one full-screen layer", stage);
            View frame = stage.findViewWithTag("trailer.window");
            assertNotNull(frame);
            int width = 960;
            int height = 540;
            stage.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                          View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
            stage.layout(0, 0, width, height);
            int[] expected = PreviewTrailer.window(width, height);
            assertEquals(expected[0], frame.getWidth());
            assertEquals(expected[1], frame.getHeight());
            assertEquals("centred across", (width - frame.getWidth()) / 2, frame.getLeft(), 1);
            assertEquals("centred down", (height - frame.getHeight()) / 2, frame.getTop(), 1);
            assertTrue("the artwork edge is round it", frame.getForeground() != null);
            PreviewPagesTest.capture(stage, "p35-trailer-window");
            dialog.dismiss();
        } finally {
            host.pause().stop().destroy();
        }
    }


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
