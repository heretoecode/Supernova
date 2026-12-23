package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** R352, R353: when the loading ring shows and goes, and what counts as a stop to fill up. */
public class PlaybackWaitTest
{
    private final PlaybackWait wait = new PlaybackWait();
    private long now = 1_000_000;
    private long position = 60_000;

    private PlaybackWait after(long ms, boolean playing, Object seek, boolean reopening, long dryMs)
    {
        now += ms;
        wait.look(now, new PlaybackWait.Look(playing, seek, reopening, dryMs, position));
        return wait;
    }

    private void plays(int looks)
    {
        for (int i = 0; i < looks; i++)
        {
            position += 500;
            assertFalse(after(500, true, null, false, 0).ring());
            assertFalse(wait.filling());
        }
    }

    @Test
    public void aSeeksRingComesAfterHalfASecondAndGoesWithThePicture()
    {
        plays(4);
        Object seek = new Object();
        position = 600_000;
        assertFalse(after(10, true, seek, false, 0).ring());
        assertTrue(wait.waiting());
        assertFalse(after(400, true, seek, false, 0).ring());
        assertTrue(after(100, true, seek, false, 0).ring());
        assertFalse("a seek isn't a stop to fill up", after(3_000, true, seek, false, 2_900).filling());
        assertTrue(wait.ring());
        assertFalse(after(100, true, null, false, 0).ring());
        assertFalse(wait.waiting());
        plays(4);
    }

    @Test
    public void aQuickSeekShowsNothing()
    {
        plays(2);
        Object seek = new Object();
        position += 10_000;
        assertFalse(after(0, true, seek, false, 0).ring());
        assertFalse(after(300, true, seek, false, 0).ring());
        assertFalse(after(100, true, null, false, 0).ring());
        assertFalse(after(400, true, null, false, 0).ring());
    }

    @Test
    public void holdingTheButtonKeepsTheRingOnWhileEachPictureIsDue()
    {
        plays(2);
        after(0, true, new Object(), false, 0);
        for (int i = 0; i < 40; i++)
        {
            position += 10_000;
            after(200, true, new Object(), false, 0);
        }
        assertTrue(wait.ring());
    }

    @Test
    public void aFilmThatGoesOnNeedsNoRingWhateverWasTold()
    {
        plays(2);
        Object seek = new Object();
        position += 30_000;
        after(0, true, seek, false, 0);
        assertTrue(after(600, true, seek, false, 0).ring());
        // The picture's own message never came, but the film goes on.
        for (int i = 0; i < 12; i++)
        {
            position += 100;
            after(100, true, seek, false, 0);
        }
        assertFalse(wait.ring());
    }

    @Test
    public void aPausedFilmsMissingPictureDoesNotTurnForEver()
    {
        Object seek = new Object();
        after(0, false, seek, false, 0);
        assertTrue(after(600, false, seek, false, 0).ring());
        assertTrue(after(20_000, false, seek, false, 0).ring());
        assertFalse(after(10_000, false, seek, false, 0).ring());
        // A new seek is a new wait.
        Object next = new Object();
        after(100, false, next, false, 0);
        assertTrue(after(600, false, next, false, 0).ring());
    }

    @Test
    public void aFilmWithNothingLeftToPlayStopsToFillUp()
    {
        plays(4);
        long stood = now;
        assertFalse("half a second", after(400, true, null, false, 400).ring());
        assertTrue(after(200, true, null, false, 600).ring());
        assertFalse(wait.filling());
        assertTrue(after(400, true, null, false, 1_000).filling());
        assertEquals("counted from where the picture stopped", stood, wait.stoodSince());
        // The data comes: it is over when the picture moves, not a moment before.
        assertTrue(after(100, true, null, false, 0).filling());
        assertTrue(wait.ring());
        position += 80;
        assertFalse(after(100, true, null, false, 0).filling());
        assertFalse(wait.ring());
    }

    @Test
    public void aLongStillPictureIsNotAStop()
    {
        plays(2);
        // A slide in the film: the picture stands, the sound plays.
        for (int i = 0; i < 40; i++)
        {
            assertFalse(after(500, true, null, false, 0).ring());
            assertFalse(wait.filling());
        }
        // A gap in the sound: nothing to hear for a while, the picture goes on.
        for (int i = 0; i < 40; i++)
        {
            position += 500;
            assertFalse(after(500, true, null, false, 500L * i).ring());
            assertFalse(wait.filling());
        }
    }

    @Test
    public void aBrokenConnectionShowsTheRingUntilItsFilmGoesOn()
    {
        plays(4);
        after(1_000, true, null, false, 1_000);
        assertTrue(wait.filling());
        // The read failed: the film is opened again, and has no engine to ask in the meantime.
        for (int i = 0; i < 20; i++)
        {
            assertTrue(after(500, true, null, true, 0).ring());
            assertTrue(wait.filling());
        }
        after(500, true, new Object(), false, 0);
        assertTrue(wait.ring());
        assertFalse(wait.filling());
        position += 40;
        assertFalse(after(100, true, null, false, 0).ring());
    }

    @Test
    public void aPauseEndsTheWaitAndIsNotCountedAsPartOfIt()
    {
        plays(4);
        after(1_200, true, null, false, 1_200);
        assertTrue(wait.filling());
        assertFalse(after(200, false, null, false, 1_400).filling());
        assertFalse(wait.ring());
        // Ten minutes later it plays again and runs dry again.
        after(600_000, true, null, false, 0);
        long again = now;
        assertFalse(after(400, true, null, false, 400).ring());
        after(700, true, null, false, 1_100);
        assertTrue(wait.filling());
        assertEquals(again, wait.stoodSince());
    }

    @Test
    public void onlyAFilmThatPlaysOrWaitsIsLookedAt()
    {
        assertTrue(PlaybackWait.settled(PlaybackWait.NOTHING));
        assertTrue(PlaybackWait.settled(new PlaybackWait.Look(false, null, false, 5_000, 60_000)));
        assertFalse(PlaybackWait.settled(new PlaybackWait.Look(true, null, false, 0, 60_000)));
        assertFalse(PlaybackWait.settled(new PlaybackWait.Look(false, new Object(), false, 0, 60_000)));
        assertFalse(PlaybackWait.settled(new PlaybackWait.Look(false, null, true, 0, 60_000)));
    }
}
