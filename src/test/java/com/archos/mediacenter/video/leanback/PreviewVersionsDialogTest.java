package com.archos.mediacenter.video.leanback;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.net.Uri;
import android.view.View;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.Assert.*;

/** Checks version selection preserves dialog state and resume positions without exposing private locations. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class PreviewVersionsDialogTest {
    private Video movie(long id) {
        return movie(id, 0, 0);
    }
    private Video movie(long id, int resume, long played) {
        return new Movie(id, "/storage/version-" + id + ".mkv", "Film", 1, "Plot", 2024, 7, "", null, 100000, resume, 0,
            0, false, false, false, false, 1, played, 1920, 1080, null, null, null, null, 0, 1, 500000, 0);
    }
    @Test
    public void titlePositionIsReconstructedAfterSelectedVersionReload() {
        Video played = movie(1, 42000, 200), selected = movie(2, 7000, 100);
        PreviewVariants.restoreTitleResume(Arrays.asList(played, selected), selected);
        assertEquals(42000, selected.getResumeMs());
        assertEquals(42000, selected.getAutomaticResumeMs());
        Video refreshed = movie(2, 7000, 100);
        PreviewVariants.restoreTitleResume(Arrays.asList(movie(1, 42000, 200), refreshed), refreshed);
        assertEquals(42000, refreshed.getResumeMs());
        assertEquals(100, refreshed.getLastPlayed());
    }
    @Test
    public void newestRestartOverridesOlderPositionWithoutChangingOtherFileHistory() {
        Video old = movie(1, 42000, 100), restarted = movie(2, 0, 200);
        PreviewVariants.restoreTitleResume(Arrays.asList(old, restarted), old);
        assertEquals(0, old.getResumeMs());
        assertEquals(0, restarted.getResumeMs());
        assertEquals(200, restarted.getLastPlayed());
    }
    /** #315: the shared copies list; choosing one shows it on the page and closes the list. */
    @Test
    public void choosingAnotherCopyShowsIt() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().visible().get();
        View anchor = new View(activity);
        activity.setContentView(anchor);
        Video first = movie(1), second = movie(2);
        AtomicReference<Video> selected = new AtomicReference<>(first);
        Dialog dialog = PreviewVersionsDialog.show(activity, anchor, Arrays.asList(second, first), first, selected::set);
        View rows = dialog.getWindow().getDecorView();
        assertTrue(rows.findViewWithTag(1).getContentDescription().toString().endsWith(", selected"));
        assertFalse(rows.findViewWithTag(2).getContentDescription().toString().endsWith(", selected"));
        rows.findViewWithTag(2).performClick();
        assertSame(second, selected.get());
        assertFalse(dialog.isShowing());
    }
    @Test
    public void locationOmitsAuthenticationAndQueryMaterial() {
        assertEquals("HTTPS · example.com/media/film.mkv",
            PreviewVariants.safeLocation(
                Uri.parse("https://user:password@example.com/media/film.mkv?token=secret#private")));
        assertEquals(
            "Local storage · /storage/film.mkv", PreviewVariants.safeLocation(Uri.parse("file:///storage/film.mkv")));
    }
}
