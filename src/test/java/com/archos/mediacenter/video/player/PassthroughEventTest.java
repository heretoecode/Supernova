package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;

import com.archos.medialib.AvosMediaPlayer;
import com.archos.medialib.IMediaPlayer;

import org.junit.Test;

/**
 * Brief H step 5, item 39 (NOVA f90bc3e): NOVA's "compressed audio output" event uses number 10005, which Supernova's
 * engine already sends for "seek picture ready". Until the engine build (0.159.2) gives one of them a new number,
 * the player must not read 10005 as passthrough. This test fails the day the numbers change, as a reminder to wire
 * the passthrough answer into the report and Playback Settings.
 */
public class PassthroughEventTest
{
    @Test
    public void theTwoEventsStillShareANumber()
    {
        assertEquals(AvosMediaPlayer.MEDIA_INFO_SEEK_PICTURE_READY, IMediaPlayer.MEDIA_INFO_AUDIO_OUTPUT_COMPRESSED);
    }
}
