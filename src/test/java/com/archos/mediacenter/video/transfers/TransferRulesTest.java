package com.archos.mediacenter.video.transfers;

import static com.archos.mediacenter.video.transfers.TransferRules.CARRY_ON;
import static com.archos.mediacenter.video.transfers.TransferRules.PAUSE;
import static com.archos.mediacenter.video.transfers.TransferRules.SLOW_DOWN;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.archos.mediacenter.video.transfers.TransferRules.Pace;
import com.archos.mediacenter.video.transfers.TransferRules.Room;

import org.junit.Test;

import java.nio.charset.StandardCharsets;

/** Every rule of How copies run (TRANSFERS.md), one by one. */
public final class TransferRulesTest
{
    private static final long GB = 1_000_000_000L;

    @Test public void aCopyThatLeavesWhatIsKeptFreeGoesAhead()
    {
        assertEquals(Room.ENOUGH, TransferRules.room(200 * GB, 1000 * GB, 60 * GB, 10, false));
        assertEquals(Room.ENOUGH, TransferRules.room(160 * GB, 1000 * GB, 60 * GB, 10, false));
    }

    @Test public void anOverrunOfUpToTwoPercentOfWhatIsKeptFreeGoesAhead()
    {
        // 100 GB kept free: 98 GB left is a small overrun, a little less is not.
        assertEquals(Room.ENOUGH, TransferRules.room(158 * GB, 1000 * GB, 60 * GB, 10, false));
        assertEquals(Room.NEEDS_OK, TransferRules.room(157 * GB, 1000 * GB, 60 * GB, 10, false));
        assertEquals(Room.ENOUGH, TransferRules.room(157 * GB, 1000 * GB, 60 * GB, 10, true));
    }

    @Test public void copyAnywayNeverOverfillsTheDrive()
    {
        assertEquals(Room.TOO_LITTLE, TransferRules.room(50 * GB, 1000 * GB, 60 * GB, 10, true));
        assertEquals(Room.TOO_LITTLE, TransferRules.room(50 * GB, 1000 * GB, 60 * GB, 10, false));
    }

    @Test public void fullSpeedRunsFiveHoursOverMidnightToo()
    {
        assertTrue(TransferRules.fullSpeed(2, 2));
        assertTrue(TransferRules.fullSpeed(2, 6));
        assertFalse(TransferRules.fullSpeed(2, 7));
        assertFalse(TransferRules.fullSpeed(2, 1));
        assertTrue(TransferRules.fullSpeed(22, 23));
        assertTrue(TransferRules.fullSpeed(22, 2));
        assertFalse(TransferRules.fullSpeed(22, 3));
        assertFalse("Off", TransferRules.fullSpeed(-1, 2));
    }

    @Test public void scansComeFirstEvenBeforeABoost()
    {
        assertEquals(Pace.AFTER_SCAN, TransferRules.pace(true, false, SLOW_DOWN, true, true, false));
    }

    @Test public void whileYouWatchIsObeyed()
    {
        assertEquals(Pace.AFTER_PLAYBACK, TransferRules.pace(false, true, PAUSE, true, false, false));
        assertEquals(Pace.SLOW, TransferRules.pace(false, true, SLOW_DOWN, true, false, false));
        assertEquals(Pace.GENTLE, TransferRules.pace(false, true, CARRY_ON, false, false, false));
        assertEquals(Pace.FULL, TransferRules.pace(false, true, CARRY_ON, true, false, false));
    }

    @Test public void aBoostRunsFlatOutUnlessSlowedForThisWatch()
    {
        assertEquals(Pace.FULL, TransferRules.pace(false, false, SLOW_DOWN, false, true, false));
        assertEquals("Keep boost", Pace.FULL, TransferRules.pace(false, true, SLOW_DOWN, false, true, false));
        assertEquals(Pace.SLOW, TransferRules.pace(false, true, SLOW_DOWN, false, true, true));
        assertEquals("asked for, so slowed even with Carry on", Pace.SLOW,
                     TransferRules.pace(false, true, CARRY_ON, false, true, true));
        assertEquals("boost picks up again", Pace.FULL,
                     TransferRules.pace(false, false, SLOW_DOWN, false, true, true));
    }

    @Test public void gentlyOutsideTheFullSpeedHours()
    {
        assertEquals(Pace.GENTLE, TransferRules.pace(false, false, SLOW_DOWN, false, false, false));
        assertEquals(Pace.FULL, TransferRules.pace(false, false, SLOW_DOWN, true, false, false));
    }

    @Test public void eachPaceRestsAsMuchAsItShould()
    {
        assertEquals(0, TransferRules.rest(Pace.FULL, 1_000_000, 100));
        assertEquals("half of the time", 100, TransferRules.rest(Pace.GENTLE, 1_000_000, 100));
        assertEquals("two million bytes a second", 490, TransferRules.rest(Pace.SLOW, 1_000_000, 10));
        assertEquals("a quarter of the time on a slow line", 3000, TransferRules.rest(Pace.SLOW, 1_000_000, 1000));
    }

    @Test public void triesAreFurtherApartEachTimeUpToTenMinutes()
    {
        assertEquals(30_000, TransferRules.nextTry(1));
        assertEquals(60_000, TransferRules.nextTry(2));
        assertEquals(480_000, TransferRules.nextTry(5));
        assertEquals(600_000, TransferRules.nextTry(6));
        assertEquals(600_000, TransferRules.nextTry(5000));
    }

    @Test public void namesEveryDriveAccepts()
    {
        assertEquals("What If S1 E1.mkv", TransferRules.fileName("What If? S1:E1.mkv"));
        assertEquals("Etc", TransferRules.fileName("Etc... "));
        assertEquals("Untitled", TransferRules.fileName("???"));
        String longest = TransferRules.fileName("長い名前".repeat(60) + ".mkv");
        assertTrue(longest.getBytes(StandardCharsets.UTF_8).length <= 200);
        assertTrue(longest.endsWith(".mkv"));
        String emoji = TransferRules.fileName("🚀".repeat(80) + ".mkv");
        assertEquals("no half characters", emoji, new String(emoji.getBytes(StandardCharsets.UTF_8),
                                                             StandardCharsets.UTF_8));
    }

    @Test public void aNameCanNeverLeaveItsFolder()
    {
        assertEquals("film.mkv", TransferRules.fileName("../../film.mkv"));
        assertEquals("Untitled", TransferRules.fileName(".."));
        assertEquals("Up/Season 1", TransferRules.episodeFolder("../Up", 1));
        assertEquals("Face Off/Season 1", TransferRules.episodeFolder("Face/Off", 1));
    }

    @Test public void episodesGoIntoTheirSeriesAndSeason()
    {
        assertEquals("Marshals/Season 1", TransferRules.episodeFolder("Marshals", 1));
        assertEquals("Marshals/Specials", TransferRules.episodeFolder("Marshals", 0));
    }

    @Test public void aNameThatIsTakenGetsANumber()
    {
        assertEquals("Film.mkv", TransferRules.numbered("Film.mkv", 1));
        assertEquals("Film (2).mkv", TransferRules.numbered("Film.mkv", 2));
        assertEquals("No ending (3)", TransferRules.numbered("No ending", 3));
    }
}
