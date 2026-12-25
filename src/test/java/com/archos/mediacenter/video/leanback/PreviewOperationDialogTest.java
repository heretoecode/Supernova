package com.archos.mediacenter.video.leanback;

import android.app.*;
import android.os.Looper;
import com.archos.mediacenter.video.leanback.screensaver.Screensaver;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;
import org.robolectric.shadows.ShadowToast;

/** Checks operation dialog cancellation, completion dismissal and focused failure notices. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
public class PreviewOperationDialogTest {
    @Before
    public void isolatePreviewTransport() {
        PreviewAsyncFixtures.offlineTransport();
    }
    @After
    public void drainPreviewWorkers() throws Exception {
        PreviewAsyncFixtures.drain();
    }
    @Test
    public void completionDismissalDoesNotCancelTheOperation() {
        Activity host = Robolectric.buildActivity(Activity.class).setup().get();
        AtomicInteger cancelled = new AtomicInteger();
        Dialog dialog =
            PreviewOperationDialog.show(host, "Download Subtitles", "Downloading…", cancelled::incrementAndGet);
        assertEquals("semantic:operation:cancel", dialog.getCurrentFocus().getTag());
        dialog.dismiss();
        assertEquals(0, cancelled.get());
    }
    @Test
    public void cancelButtonAndBackUseTheSameCancellationPath() {
        Activity host = Robolectric.buildActivity(Activity.class).setup().get();
        AtomicInteger cancelled = new AtomicInteger();
        Dialog dialog =
            PreviewOperationDialog.show(host, "Download Subtitles", "Searching…", cancelled::incrementAndGet);
        dialog.getCurrentFocus().performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals(1, cancelled.get());
        assertFalse(dialog.isShowing());
        dialog = PreviewOperationDialog.show(host, "Download Subtitles", "Searching…", cancelled::incrementAndGet);
        dialog.onBackPressed();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals(2, cancelled.get());
        assertFalse(dialog.isShowing());
    }
    @Test
    public void failureNoticeHasFocusedCloseWithoutCopyOrToast() {
        Activity host = Robolectric.buildActivity(Activity.class).setup().get();
        AtomicInteger closed = new AtomicInteger();
        Dialog dialog =
            PreviewOperationDialog.notice(host, "Download Subtitles", "No subtitles found.", closed::incrementAndGet);
        assertEquals("semantic:operation:close", dialog.getCurrentFocus().getTag());
        assertNull(PreviewPagesTest.findText(dialog.getWindow().getDecorView(), "Copy"));
        int before = ShadowToast.shownToastCount();
        dialog.getCurrentFocus().performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals(1, closed.get());
        assertEquals(before, ShadowToast.shownToastCount());
    }
    /** R413: a notice with nothing to do afterwards ended the app as it closed. */
    @Test
    public void aNoticeWithNothingToDoAfterwardsJustCloses() {
        Activity host = Robolectric.buildActivity(Activity.class).setup().get();
        Dialog dialog = PreviewOperationDialog.notice(host, "Android settings", "This TV has none.", null);
        dialog.onBackPressed();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertFalse(dialog.isShowing());
    }
    /** #283: the box that ended the app on 24 Dec, closed with its button and with Back. */
    @Test
    public void theBoxWithoutAScreensaverChooserClosesEitherWay() {
        Activity host = Robolectric.buildActivity(Activity.class).setup().get();
        Shadows.shadowOf(RuntimeEnvironment.getApplication()).checkActivities(true);
        for (boolean back : new boolean[] {false, true}) {
            Screensaver.openAndroidSettings(host);
            Dialog box = org.robolectric.shadows.ShadowDialog.getLatestDialog();
            assertTrue(box.isShowing());
            if (back)
                box.onBackPressed();
            else
                box.getCurrentFocus().performClick();
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            assertFalse(box.isShowing());
        }
    }
}
