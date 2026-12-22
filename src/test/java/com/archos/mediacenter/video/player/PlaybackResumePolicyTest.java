package com.archos.mediacenter.video.player;

import static com.archos.mediacenter.video.player.PlaybackResumePolicy.StartupSource.CHECKPOINT;
import static com.archos.mediacenter.video.player.PlaybackResumePolicy.StartupSource.EXPLICIT;
import static com.archos.mediacenter.video.player.PlaybackResumePolicy.StartupSource.NONE;
import static com.archos.mediacenter.video.player.PlaybackResumePolicy.StartupSource.RETAINED_LIVE;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Where a film starts when several places are known (0.160.5, coverage). */
public class PlaybackResumePolicyTest
{
    @Test public void thePlacePlaybackWasInterruptedWins()
    {
        assertEquals(CHECKPOINT, PlaybackResumePolicy.chooseStartupSource(false, 0, 5000, 9000));
        assertEquals(CHECKPOINT, PlaybackResumePolicy.chooseStartupSource(true, 7000, 5000, 9000));
    }

    @Test public void aNewLaunchUsesThePlaceItWasGiven()
    {
        assertEquals(EXPLICIT, PlaybackResumePolicy.chooseStartupSource(false, -1, 5000, 9000));
        assertEquals(NONE, PlaybackResumePolicy.chooseStartupSource(false, -1, 0, 9000));
        assertEquals(NONE, PlaybackResumePolicy.chooseStartupSource(false, -1, -1, -1));
    }

    @Test public void comingBackToTheSameFilmCarriesOnWhereItIs()
    {
        assertEquals(RETAINED_LIVE, PlaybackResumePolicy.chooseStartupSource(true, -1, 5000, 9000));
        assertEquals("the very start is a place too", RETAINED_LIVE,
                     PlaybackResumePolicy.chooseStartupSource(true, -1, 5000, 0));
        assertEquals(EXPLICIT, PlaybackResumePolicy.chooseStartupSource(true, -1, 5000, -1));
    }

    @Test public void aCheckpointBelongsToItsOwnLaunch()
    {
        assertTrue("after the service was restarted", PlaybackResumePolicy.mayRestoreCheckpoint(false, null, "b"));
        assertTrue(PlaybackResumePolicy.mayRestoreCheckpoint(true, "a", "a"));
        assertFalse(PlaybackResumePolicy.mayRestoreCheckpoint(true, "a", "b"));
        assertTrue(PlaybackResumePolicy.isContinuingLaunch(true, "a", "a"));
        assertFalse(PlaybackResumePolicy.isContinuingLaunch(true, "a", "b"));
        assertFalse(PlaybackResumePolicy.isContinuingLaunch(false, "a", "a"));
        assertTrue(PlaybackResumePolicy.startsNewExternalSession(-1, true));
        assertFalse(PlaybackResumePolicy.startsNewExternalSession(4000, true));
        assertFalse(PlaybackResumePolicy.startsNewExternalSession(-1, false));
    }

    @Test public void startOverIsNotTurnedIntoResume()
    {
        int remote = 2;
        assertFalse("another app asked for the start",
                    PlaybackResumePolicy.shouldPromoteSameUriToLastPosition(0, remote, true));
        assertTrue(PlaybackResumePolicy.shouldPromoteSameUriToLastPosition(0, remote, false));
        assertFalse(PlaybackResumePolicy.shouldPromoteSameUriToLastPosition(remote, remote, false));
        assertFalse("never played", PlaybackResumePolicy.isDatabaseResumeEligible(0, 0, remote));
        assertTrue(PlaybackResumePolicy.isDatabaseResumeEligible(1, 0, remote));
        assertTrue(PlaybackResumePolicy.isDatabaseResumeEligible(0, remote, remote));
        assertTrue(PlaybackResumePolicy.shouldPreserveLiveSelection(true, true));
        assertFalse(PlaybackResumePolicy.shouldPreserveLiveSelection(true, false));
        assertFalse(PlaybackResumePolicy.shouldPreserveLiveSelection(false, true));
    }

    @Test public void anotherAppIsToldTheNewestPlaceEvenWhenItIsTheStart()
    {
        assertEquals(0, PlaybackResumePolicy.chooseExternalResultPosition(0, 5000, 9000));
        assertEquals(5000, PlaybackResumePolicy.chooseExternalResultPosition(-1, 5000, 9000));
        assertEquals(9000, PlaybackResumePolicy.chooseExternalResultPosition(-1, -1, 9000));
        assertEquals(0, PlaybackResumePolicy.chooseExternalResultPosition(-1, -1, -1));
    }

    @Test public void onlyThePausedFilmIsPaused()
    {
        assertTrue(PlaybackResumePolicy.isPausedSession(true, 0, "smb://nas/a.mkv", "smb://nas/a.mkv"));
        assertFalse(PlaybackResumePolicy.isPausedSession(true, 0, "smb://nas/a.mkv", "smb://nas/b.mkv"));
        assertFalse(PlaybackResumePolicy.isPausedSession(true, -1, "smb://nas/a.mkv", "smb://nas/a.mkv"));
        assertFalse(PlaybackResumePolicy.isPausedSession(false, 0, "smb://nas/a.mkv", "smb://nas/a.mkv"));
        assertFalse(PlaybackResumePolicy.isPausedSession(true, 0, null, null));
    }
}
