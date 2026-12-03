package com.archos.mediacenter.video.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import org.junit.Test;

/**
 * P47 (owner, 30 Nov): a subtitle file beside the video in one of your languages means Supernova never downloads one
 * for it; with none, its own finding stays in use.
 */
public class P47SidecarFirstTest {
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
