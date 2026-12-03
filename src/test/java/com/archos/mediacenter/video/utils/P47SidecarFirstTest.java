package com.archos.mediacenter.video.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.net.Uri;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * P47 (owner, 30 Nov): a subtitle file beside the video in one of your languages means Supernova never downloads one
 * for it; with none, its own finding stays in use.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30)
public class P47SidecarFirstTest {
    /** P54 (owner, 3 Dec): no SFTP or other network listing while browsing until the playback fault is found. */
    @Test
    public void networkVideosAreNotListedWhileSftpPlaybackIsInvestigated() {
        assertFalse(SubtitleDiscovery.listsNetworkSidecars(Uri.parse("sftp://seedbox.example/tv/Show.S01E01.mkv")));
        assertFalse(SubtitleDiscovery.listsNetworkSidecars(Uri.parse("sshj://seedbox.example/tv/Show.S01E01.mkv")));
        assertFalse(SubtitleDiscovery.listsNetworkSidecars(Uri.parse("smbj://nas.example/films/Film.mkv")));
        assertFalse("local folders are read directly",
                    SubtitleDiscovery.listsNetworkSidecars(Uri.parse("file:///storage/films/Film.mkv")));
    }

    @Test
    public void oneOfYourLanguagesBesideTheVideoIsEnough() {
        assertTrue(SubtitleDiscovery.covers(new HashSet<>(Arrays.asList("en")), "en,fr"));
        assertTrue(SubtitleDiscovery.covers(new HashSet<>(Arrays.asList("en")), "en"));
    }

    @Test
    public void otherwiseSupernovaStillFindsOne() {
        assertFalse(SubtitleDiscovery.covers(Collections.emptySet(), "en"));
        assertFalse(SubtitleDiscovery.covers(new HashSet<>(Arrays.asList("de")), "en,fr"));
    }

    @Test
    public void theOwnersSidecarNamesAreRead() {
        String base = "Show Title - S01E02 - Episode Title [1080p]";
        assertEquals("en", SubtitleDiscovery.sidecarLanguage(base, base + ".en.srt"));
        assertEquals("", SubtitleDiscovery.sidecarLanguage(base, base + ".srt"));
        assertEquals("fre", SubtitleDiscovery.sidecarLanguage(base, base + ".fre.ass"));
        assertNull("another episode's subtitle", SubtitleDiscovery.sidecarLanguage(base, "Show Title - S01E03.en.srt"));
        assertNull("not a subtitle", SubtitleDiscovery.sidecarLanguage(base, base + ".nfo"));
    }
}
