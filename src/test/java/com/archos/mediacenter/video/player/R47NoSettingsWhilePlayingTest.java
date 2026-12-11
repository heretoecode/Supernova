package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * R47 (11 Dec report): 61 settings written while a video played. An hour of playback (a checkpoint every 10 s, play
 * pressed again after a pause) now writes no setting until pause, stop or leaving the player.
 */
public class R47NoSettingsWhilePlayingTest
{
    @Test
    public void anHourOfPlaybackWritesNothingUntilPause()
    {
        int writes = 0;
        for (int checkpoint = 0; checkpoint < 360; checkpoint++)
        {
            if (PlaybackSettingsWrites.due(true))
                writes++;
        }
        assertTrue("no setting written in an hour of playback", writes == 0);
        assertTrue("pause, stop and leaving write", PlaybackSettingsWrites.due(false));
    }

    @Test
    public void playClearsThePausedFlagOnlyWhenThePlayerIsLeft()
    {
        PlaybackSettingsWrites writes = new PlaybackSettingsWrites();
        writes.paused();
        for (int press = 0; press < 18; press++)
            writes.played();
        assertTrue("one clear when leaving, not eighteen while playing", writes.clearOnLeave());
        assertFalse("and only once", writes.clearOnLeave());
        writes.played();
        writes.paused();
        assertFalse("a pause before leaving keeps the stored pause", writes.clearOnLeave());
    }
}
