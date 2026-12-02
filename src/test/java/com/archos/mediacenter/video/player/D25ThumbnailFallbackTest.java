package com.archos.mediacenter.video.player;

import android.app.Application;
import android.graphics.Bitmap;
import java.io.IOException;
import java.util.TreeMap;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * D25 (0.158.12 report: "decoder returned no frame" x16, each recorded as an error with a trace): a moment the
 * decoder gives no picture for is not a fault. The nearest frame already made stands in, quietly.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class D25ThumbnailFallbackTest {
    @Test
    public void theNearestFrameStandsIn() {
        TreeMap<Long, Bitmap> frames = new TreeMap<>();
        Bitmap early = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888);
        Bitmap late = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888);
        frames.put(10_000L, early);
        frames.put(70_000L, late);
        assertSame(early, SeekThumbnails.nearest(frames, 20_000L));
        assertSame(late, SeekThumbnails.nearest(frames, 60_000L));
        assertSame("after the last frame", late, SeekThumbnails.nearest(frames, 900_000L));
        assertSame("before the first frame", early, SeekThumbnails.nearest(frames, 0L));
        assertNull("nothing made yet", SeekThumbnails.nearest(new TreeMap<>(), 5_000L));
    }

    @Test
    public void noFrameIsItsOwnKindNotAGeneralFailure() {
        IOException none = new SeekThumbnails.NoFrame("Extractor returned no frame");
        assertTrue(none instanceof SeekThumbnails.NoFrame);
        assertFalse(new IOException("JPEG encode failed") instanceof SeekThumbnails.NoFrame);
    }
}
