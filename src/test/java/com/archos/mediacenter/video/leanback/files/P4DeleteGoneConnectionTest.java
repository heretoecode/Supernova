package com.archos.mediacenter.video.leanback.files;

import android.net.Uri;
import com.archos.mediacenter.video.browser.Delete;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * P4 (owner, 27 Nov): Delete on a copy whose connection was removed said "Couldn't delete the file". It now takes the
 * copy out of the library and says why. Only copies the sweep flagged count: a file on a share that is simply not in
 * the library is deleted as usual.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 28)
public class P4DeleteGoneConnectionTest {
    @Test
    public void aFlaggedCopyCounts() {
        Map<String, Object> health = new HashMap<>();
        health.put("media:42", "sftp://old-server/tv/Show/S02E09.mkv");
        health.put(ConnectionGone.REASON_KEY + "42", ConnectionGone.REASON);
        assertTrue(ConnectionGone.flaggedFile(health, "sftp://old-server/tv/Show/S02E09.mkv"));
    }

    @Test
    public void anUnflaggedOrOtherwiseMissingFileDoesNot() {
        Map<String, Object> health = new HashMap<>();
        health.put("media:42", "sftp://old-server/tv/Show/S02E09.mkv");
        assertFalse("missing for another reason", ConnectionGone.flaggedFile(health,
                                                                             "sftp://old-server/tv/Show/S02E09.mkv"));
        health.put(ConnectionGone.REASON_KEY + "42", ConnectionGone.REASON);
        assertFalse("a different file", ConnectionGone.flaggedFile(health, "sftp://other/film.mkv"));
        assertFalse(ConnectionGone.flaggedFile(health, ""));
    }

    @Test
    public void theMessageSaysTheConnectionWasRemoved() {
        String words = Delete.connectionGoneMessage(Uri.parse("sftp://fixture-server/tv/Show/S02E09.mkv"));
        assertTrue(words, words.contains("connection"));
        assertTrue(words, words.contains("removed from your library"));
        assertFalse(words, words.contains("Couldn't delete"));
    }

    /** P3: why a copy can't be played: its connection was removed, or the library found the file missing. */
    @Test
    public void unavailableReasons() {
        assertEquals("connection removed", ConnectionGone.unavailableReason(ConnectionGone.REASON, true));
        assertEquals("file missing", ConnectionGone.unavailableReason(null, true));
        assertNull(ConnectionGone.unavailableReason(null, false));
    }
}
