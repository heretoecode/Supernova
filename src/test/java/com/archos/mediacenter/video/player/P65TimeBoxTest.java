package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * P65 (REVIEW_0158_18; BRIEF_0158_E §3; mock-up `refine-0158-19/tv/01b`). The seek time box said "Episode" under the
 * time. With Seek preview off it shows the time alone; it never shows "Episode" or "Film". Fails before (the part's
 * name was always shown); passes after.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class P65TimeBoxTest
{
    @Test
    public void seekPreviewOffShowsTheTimeAlone()
    {
        assertEquals("", PlayerController.timeBoxWords(SeekThumbnailPreferences.OFF, "Chapter 2"));
        assertEquals("00:14:47", PlayerController.scrubLabel("00:14:47", "").toString());
    }

    @Test
    public void neverEpisodeOrFilm()
    {
        assertEquals("", PlayerController.timeBoxWords(SeekThumbnailPreferences.FRAMES, "Episode"));
        assertEquals("", PlayerController.timeBoxWords(SeekThumbnailPreferences.CHAPTERS, "Film"));
        assertEquals("Intro", PlayerController.timeBoxWords(SeekThumbnailPreferences.FRAMES, "Intro"));
    }
}
