package com.archos.mediacenter.video.browser.subtitlesmanager;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.archos.mediacenter.video.utils.VideoUtils;

import org.junit.Test;

/** Brief H step 5, item 37 (NOVA 6d672cb, f64ff82, 5a13770): .sami subtitle files, each track in its own language. */
public class SamiSubtitlesTest
{
    @Test
    public void samiFilesBesideTheVideoAreSubtitles()
    {
        assertTrue(SubtitleManager.isSamiPath(true, "/films/Lantern Bay (2021)/Lantern Bay.sami"));
        assertTrue(SubtitleManager.isSamiPath(true, "smb://server/share/Lantern Bay.SMI"));
        assertFalse("a track inside the video is not a SAMI file", SubtitleManager.isSamiPath(false, "x.sami"));
        assertFalse(SubtitleManager.isSamiPath(true, "/films/Lantern Bay.srt"));
        assertTrue("recognised as a subtitle file", VideoUtils.getSubtitleExtensions().contains("sami"));
    }

    @Test
    public void aSamiTrackUsesTheLanguageItDeclares()
    {
        assertEquals("en", SubtitleManager.samiLanguage(true, "/films/Lantern Bay.sami", "en-GB"));
        assertEquals("fr", SubtitleManager.samiLanguage(true, "/films/Lantern Bay.smi", "fr_FR"));
        assertNull("no declared language: the file name decides", SubtitleManager.samiLanguage(true, "a.sami", ""));
        assertNull("not SAMI: the file name decides", SubtitleManager.samiLanguage(true, "a.en.srt", "en"));
    }
}
