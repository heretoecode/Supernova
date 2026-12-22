package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.archos.medialib.AvosMediaPlayer;
import com.archos.medialib.IMediaPlayer;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** 0.159.6 (NOVA 1099ea1, 7f583da): how far the sound can be held back follows what the engine really sends out. */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 33)
public class AudioOutputStateTest
{
    @Test
    public void untilTheEngineAnswersTheSettingDecides()
    {
        AudioOutputState output = new AudioOutputState();
        assertEquals(0, output.longestDelay(true));
        assertEquals(AudioOutputState.NO_LIMIT, output.longestDelay(false));
    }

    @Test
    public void theEnginesAnswerWins()
    {
        AudioOutputState output = new AudioOutputState();
        assertTrue("passthrough is on, but this sound is decoded", output.reported(0, true));
        assertEquals(AudioOutputState.NO_LIMIT, output.longestDelay(true));
        assertTrue(output.reported(1, true));
        assertEquals(0, output.longestDelay(true));
        assertTrue(output.reported(500, true));
        assertEquals(500, output.longestDelay(true));
        assertFalse("the same answer again", output.reported(500, true));
        output.reset();
        assertEquals("the next video starts afresh", 0, output.longestDelay(true));
    }

    @Test
    public void theEngineIsNeverAskedForMoreThanItCanDo()
    {
        AudioOutputState output = new AudioOutputState();
        output.reported(500, true);
        assertEquals("the engine counts the other way round", -500, output.forEngine(-800, true));
        assertEquals(-200, output.forEngine(-200, true));
        assertEquals("sound ahead of the picture has no limit", 800, output.forEngine(800, true));
    }

    /** 0.158.26 found both events using 10005; the new engine gives the seek picture numbers of its own. */
    @Test
    public void itsNumberIsItsOwn()
    {
        assertNotEquals(AvosMediaPlayer.MEDIA_INFO_SEEK_PICTURE_READY, IMediaPlayer.MEDIA_INFO_AUDIO_OUTPUT_COMPRESSED);
        assertNotEquals(AvosMediaPlayer.MEDIA_INFO_SEEK_PICTURE_FAILED, IMediaPlayer.MEDIA_INFO_AUDIO_OUTPUT_COMPRESSED);
    }
}
