package com.archos.mediacenter.video.transfers;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.transfers.Transfer.State;
import com.archos.mediacenter.video.transfers.Transfer.Why;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

/** The queue as the owner lives with it: copies, waits, asks, stops and goes on (TRANSFERS.md, Behaviour). */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 30, application = Application.class)
public final class TransfersTest
{
    private static final int SMALL = 300_000;
    private static final String FILM = "smb://nas/films/The Salt Road.mkv";
    private static final String EPISODE = "sftp://box/tv/Marshals.S01E05.mkv";

    @Rule public TemporaryFolder folder = new TemporaryFolder();
    private final FakeWorld world = new FakeWorld();
    private File movies;
    private File shows;
    private TransferSettings settings;
    private ScheduledExecutorService clock;
    private Transfers queue;

    @Before public void begin() throws Exception
    {
        movies = folder.newFolder("Movies");
        shows = folder.newFolder("TV Shows");
        settings = new TransferSettings(RuntimeEnvironment.getApplication());
        settings.folder(false, movies);
        settings.folder(true, shows);
        start();
    }

    @After public void end() throws Exception
    {
        stop();
        PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication()).edit().clear().commit();
    }

    /** The app starts: a queue that reads what the last one kept. */
    private void start() throws Exception
    {
        clock = Transfers.thread();
        queue = new Transfers(new TransferStore(new File(folder.getRoot(), "kept")), settings, world, clock);
        clock.submit(queue::load).get();
    }

    /** The app is gone, as after a power cut: nothing more is written down. */
    private void stop() throws Exception
    {
        world.gateOpen = true;
        clock.shutdownNow();
        clock.awaitTermination(5, TimeUnit.SECONDS);
    }

    private static Transfer copy(String id, String source, String title)
    {
        boolean episode = title.contains(" E");
        String name = source.substring(source.lastIndexOf('/') + 1);
        return new Transfer(id, source, title, "Backup", episode, episode ? "Marshals/Season 1" : "", name, -1, "",
                            false, Long.parseLong(id));
    }

    private Transfer look(String id)
    {
        for (Transfer transfer : queue.all())
        {
            if (transfer.id.equals(id))
            {
                return transfer;
            }
        }
        return null;
    }

    private static void nap()
    {
        try
        {
            Thread.sleep(10);
        }
        catch (InterruptedException called)
        {
            throw new IllegalStateException(called);
        }
    }

    private static void until(String what, BooleanSupplier done) throws InterruptedException
    {
        long end = System.nanoTime() + 20_000_000_000L;
        while (!done.getAsBoolean() && System.nanoTime() < end)
        {
            Thread.sleep(10);
        }
        assertTrue(what, done.getAsBoolean());
    }

    private void untilState(String id, State state) throws InterruptedException
    {
        until(id + " is " + state, () -> look(id) != null && look(id).state == state);
    }

    @Test public void aFilmGoesToMoviesAndAnEpisodeToItsSeason() throws Exception
    {
        byte[] film = world.put(FILM, SMALL);
        byte[] episode = world.put(EPISODE, SMALL);
        assertTrue(queue.add(copy("1", FILM, "The Salt Road")));
        assertTrue(queue.add(copy("2", EPISODE, "Marshals · S1 E5")));
        untilState("1", State.FINISHED);
        untilState("2", State.FINISHED);
        assertArrayEquals(film, Files.readAllBytes(new File(movies, "The Salt Road.mkv").toPath()));
        assertArrayEquals(episode,
            Files.readAllBytes(new File(shows, "Marshals/Season 1/Marshals.S01E05.mkv").toPath()));
        assertTrue("the library looks where the copies are", world.library.contains(movies));
        assertTrue(world.library.contains(shows));
        assertEquals("the network copy stays", 2, world.network.size());
        assertEquals("nothing unfinished is left behind", 1, movies.list().length);
        until("the TV may sleep", () -> !world.awake);
    }

    @Test public void theSameFileIsNeverCopiedTwiceAtOnce() throws Exception
    {
        world.put(FILM, SMALL);
        world.gateOpen = false;
        assertTrue(queue.add(copy("1", FILM, "The Salt Road")));
        assertFalse(queue.add(copy("2", FILM, "The Salt Road")));
        assertEquals(1, queue.all().size());
        world.gateOpen = true;
        untilState("1", State.FINISHED);
        assertTrue("once it is done it may be copied again", queue.add(copy("3", FILM, "The Salt Road")));
        untilState("3", State.FINISHED);
        assertTrue("beside the first, never over it", new File(movies, "The Salt Road (2).mkv").isFile());
    }

    @Test public void oneCopyAtATimeUnlessTheOwnerSaysMore() throws Exception
    {
        world.put(FILM, SMALL);
        world.put(EPISODE, SMALL);
        world.gateOpen = false;
        queue.add(copy("1", FILM, "The Salt Road"));
        queue.add(copy("2", EPISODE, "Marshals · S1 E5"));
        untilState("1", State.COPYING);
        until("the second waits its turn", () -> look("2").hold == Transfer.Hold.TURN);
        settings.set(TransferSettings.AT_ONCE, "2");
        queue.settingsChanged();
        untilState("2", State.COPYING);
        world.gateOpen = true;
        untilState("1", State.FINISHED);
        untilState("2", State.FINISHED);
    }

    @Test public void aBigOverrunWaitsForAnOkAndCopyAnywayGoesAhead() throws Exception
    {
        world.put(FILM, SMALL);
        world.free = 50 * FakeWorld.GB;
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.NEEDS_OK);
        assertEquals("the badge and the dot", 1, queue.needsLook());
        assertEquals(50 * FakeWorld.GB - SMALL, look("1").leaves);
        assertEquals(0, movies.list().length);
        queue.allow("1");
        untilState("1", State.FINISHED);
        assertEquals(0, queue.needsLook());
    }

    @Test public void makingRoomSettlesIt() throws Exception
    {
        world.put(FILM, SMALL);
        world.free = 50 * FakeWorld.GB;
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.NEEDS_OK);
        world.free = 300 * FakeWorld.GB;
        queue.lookRoundSoon();
        untilState("1", State.FINISHED);
    }

    @Test public void aFullDriveOffersNoCopyAnyway() throws Exception
    {
        world.put(FILM, SMALL);
        world.free = 1000;
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.NEEDS_OK);
        assertEquals(Why.FULL, look("1").why);
        queue.allow("1");
        until("still doesn't fit", () -> look("1").state == State.NEEDS_OK && look("1").allowed);
    }

    @Test public void anotherFolderTakesIt() throws Exception
    {
        world.put(FILM, SMALL);
        world.free = 50 * FakeWorld.GB;
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.NEEDS_OK);
        world.free = 500 * FakeWorld.GB;
        File other = folder.newFolder("Other");
        queue.sendTo("1", other);
        untilState("1", State.FINISHED);
        assertTrue(new File(other, "The Salt Road.mkv").isFile());
        assertEquals("the usual folder stays as it was", movies, settings.folder(false));
    }

    /** The old folder is cleared just after the copy to the new one has begun: only its own things may go. */
    @Test public void aCopySentElsewhereKeepsTheListOfItsPieces() throws Exception
    {
        byte[] film = world.put(FILM, (int) BlockLog.BLOCK * 2);
        world.free = 50 * FakeWorld.GB;
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.NEEDS_OK);
        File other = folder.newFolder("Other");
        world.roomAt.put(other.getPath(), 500 * FakeWorld.GB);
        world.gateClosesAfter = BlockLog.BLOCK + 1_000_000;
        world.onceStarted = () -> {
            for (int wait = 0; wait < 500 && world.gateOpen; wait++)
            {
                nap();
            }
        };
        queue.sendTo("1", other);
        until("one piece is there and the second is coming", () -> !world.gateOpen);
        until("the old folder has been cleared", () -> world.onceStarted == null);
        clock.submit(() -> { }).get();
        assertTrue("its pieces are still written down", new File(folder.getRoot(), "kept/1.blocks").isFile());
        world.gateOpen = true;
        untilState("1", State.FINISHED);
        assertArrayEquals(film, Files.readAllBytes(new File(other, "The Salt Road.mkv").toPath()));
        assertFalse("it came across once", told("transfer_check_failed", ""));
    }

    /** Room was made while the folders were looked through, so it had already gone on by itself. */
    @Test public void aCopyThatWentOnByItselfStillGoesWhereItIsSent() throws Exception
    {
        byte[] film = world.put(FILM, SMALL);
        world.free = 50 * FakeWorld.GB;
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.NEEDS_OK);
        world.gateOpen = false;
        world.free = 500 * FakeWorld.GB;
        queue.lookRoundSoon();
        untilState("1", State.COPYING);
        File other = folder.newFolder("Other");
        queue.sendTo("1", other);
        assertEquals("it doesn't show as copying to where it no longer goes", State.WAITING, look("1").state);
        world.gateOpen = true;
        untilState("1", State.FINISHED);
        assertArrayEquals(film, Files.readAllBytes(new File(other, "The Salt Road.mkv").toPath()));
        until("nothing is left in the first folder", () -> movies.list().length == 0);
    }

    @Test public void sentAwayAndBackAgainItIsStillWhole() throws Exception
    {
        byte[] film = world.put(FILM, SMALL);
        world.gateOpen = false;
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.COPYING);
        File other = folder.newFolder("Other");
        queue.sendTo("1", other);
        queue.sendTo("1", movies);
        world.gateOpen = true;
        untilState("1", State.FINISHED);
        assertArrayEquals(film, Files.readAllBytes(new File(movies, "The Salt Road.mkv").toPath()));
        assertEquals(1, movies.list().length);
        assertEquals("nothing went to the other one", 0, other.list().length);
    }

    @Test public void oneThatIsAllThereAlreadyStaysWhereItIs() throws Exception
    {
        world.put(FILM, SMALL);
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.FINISHED);
        File other = folder.newFolder("Other");
        queue.sendTo("1", other);
        clock.submit(() -> { }).get();
        assertEquals(State.FINISHED, look("1").state);
        assertEquals("Play still finds it", new File(movies, "The Salt Road.mkv").getPath(), look("1").file);
        assertEquals(movies.getPath(), look("1").root);
    }

    /** A drive pulled out, its copy cancelled, the drive put back: the unfinished copy is hidden, so it must go. */
    @Test public void whatIsLeftOnADriveThatIsAwayGoesOnceItIsBack() throws Exception
    {
        world.put(FILM, SMALL);
        world.gateClosesAfter = 0;
        queue.add(copy("1", FILM, "The Salt Road"));
        until("it has begun", () -> !world.gateOpen && movies.list().length == 1);
        File pulledOut = new File(folder.getRoot(), "pulled out");
        world.awayAt.add(movies.getPath());
        assertTrue(movies.renameTo(pulledOut));
        queue.cancel("1");
        world.gateOpen = true;
        until("it stopped", () -> !world.awake);
        world.now += Transfers.UNDO_MS + 1;
        queue.lookRoundSoon();
        clock.submit(() -> { }).get();
        stop();
        start();
        assertTrue(pulledOut.renameTo(movies));
        assertEquals("the unfinished copy came back with its drive", 1, movies.list().length);
        world.awayAt.clear();
        queue.lookRoundSoon();
        until("it is cleared away", () -> movies.list().length == 0);
    }

    @Test public void aScanGoesFirstAndTheCopyGoesOnAfterwards() throws Exception
    {
        world.put(FILM, SMALL);
        world.scanning = true;
        queue.add(copy("1", FILM, "The Salt Road"));
        until("held for the scan", () -> look("1").hold == Transfer.Hold.SCAN);
        assertEquals(State.WAITING, look("1").state);
        world.scanning = false;
        untilState("1", State.FINISHED);
    }

    /** #314 (0.162.1): scans that came and went stopped each copy nineteen times in half an hour. */
    @Test public void aScanSlowsWhatIsUnderWayAndNeverStopsIt() throws Exception
    {
        world.put(FILM, SMALL);
        world.gateOpen = false;
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.COPYING);
        world.scanning = true;
        world.gateOpen = true;
        until("slowed for the scan", () -> look("1").slowedForScan || look("1").state == State.CHECKING
            || look("1").state == State.MATCHING || look("1").state == State.FINISHED);
        untilState("1", State.FINISHED);
        assertTrue(world.events.toString(), world.events.stream().noneMatch(one -> one.startsWith("transfer_paused")));
    }

    @Test public void theReportHasEachCopysOwnFigures() throws Exception
    {
        world.standby = true;
        world.listed = Surroundings.Listed.NOT_YET;
        world.put(FILM, 3_000_000);
        queue.add(copy("1", FILM, "The Salt Road"));
        until("copied, not listed yet", () -> look("1").state == State.MATCHING && look("1").tries == 1);
        world.listed = Surroundings.Listed.MATCHED;
        world.now += 31_000;
        untilState("1", State.FINISHED);
        until("told", () -> world.events.stream().anyMatch(one -> one.startsWith("transfer_finished")));
        String told = world.events.stream().filter(one -> one.startsWith("transfer_finished")).findFirst().get();
        assertTrue(told, told.contains("mb_in_standby, 2"));
        assertEquals(1.0, CopyRun.speed(1_049_000, 1000), 0.01);
    }

    /** Copied overnight and listed by the scan next morning: then the network copy goes after all. */
    @Test public void aNetworkCopyKeptForTheLibraryGoesOnceTheLibraryHasTheCopy() throws Exception
    {
        settings.removesSource(true);
        world.listed = Surroundings.Listed.NOT_YET;
        world.put(FILM, SMALL);
        queue.add(copy("1", FILM, "The Salt Road"));
        for (int look = 0; look < 8; look++)
        {
            int tries = look;
            until("looked", () -> look("1").state == State.FINISHED || look("1").tries > tries);
            world.now += 700_000;
        }
        untilState("1", State.FINISHED);
        until("it waits", () -> look("1").sourceWaits);
        assertTrue(world.network.containsKey(FILM));
        queue.sourcesThatWait();
        assertTrue("not while the library hasn't got it", look("1").sourceWaits);
        world.listed = Surroundings.Listed.MATCHED;
        stop();
        start();
        until("gone after all", () -> look("1").sourceRemoved);
        assertEquals(List.of(FILM), world.removed);
        assertFalse(look("1").sourceWaits);
    }

    @Test public void oneTheOwnerKeepsIsNotOfferedAgain() throws Exception
    {
        world.put(FILM, SMALL);
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.FINISHED);
        assertTrue("the switch is off", queue.stillOnTheNetwork().isEmpty());
        settings.removesSource(true);
        assertEquals(1, queue.stillOnTheNetwork().size());
        queue.keepSources(queue.stillOnTheNetwork());
        assertTrue(queue.stillOnTheNetwork().isEmpty());
        assertTrue(world.network.containsKey(FILM));
    }

    @Test public void playbackPausesItWhenTheOwnerChosePause() throws Exception
    {
        world.put(FILM, SMALL);
        settings.set(TransferSettings.WHILE_WATCHING, TransferRules.PAUSE);
        world.watching = true;
        queue.add(copy("1", FILM, "The Salt Road"));
        until("held for playback", () -> look("1").hold == Transfer.Hold.WATCHING);
        world.watching = false;
        untilState("1", State.FINISHED);
    }

    @Test public void theReportIsToldOfPausesAndOfWhatCameAcrossInStandby() throws Exception
    {
        world.put(FILM, (int) BlockLog.BLOCK + 2_000_000);
        world.gateOpen = false;
        world.standby = true;
        settings.set(TransferSettings.WHILE_WATCHING, TransferRules.PAUSE);
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.COPYING);
        world.watching = true;
        world.gateOpen = true;
        until("it said why it paused", () -> told("transfer_paused", "why, watching"));
        world.watching = false;
        untilState("1", State.FINISHED);
        until("it said how much came across in standby", () -> told("transfer_finished", "mb_in_standby, 1"));
    }

    private boolean told(String event, String fact)
    {
        synchronized (world.events)
        {
            return world.events.stream().anyMatch(told -> told.startsWith(event) && told.contains(fact));
        }
    }

    @Test public void pressingPlayAsksOnlyDuringABoost() throws Exception
    {
        world.put(FILM, SMALL);
        world.gateOpen = false;
        assertFalse(queue.asksBeforePlaying());
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.COPYING);
        assertFalse("copying gently: no question", queue.asksBeforePlaying());
        queue.boost("1", true);
        assertTrue(queue.asksBeforePlaying());
        queue.slowForThisWatch(true);
        world.watching = true;
        assertEquals(TransferRules.Pace.SLOW, queue.pace(look("1")));
        queue.slowForThisWatch(false);
        assertEquals("Keep boost", TransferRules.Pace.FULL, queue.pace(look("1")));
        world.watching = false;
        queue.boost("1", false);
        assertFalse(queue.asksBeforePlaying());
        queue.boostAll(true);
        assertTrue(queue.asksBeforePlaying());
        queue.boostAll(false);
        assertFalse(queue.asksBeforePlaying());
        world.gateOpen = true;
        untilState("1", State.FINISHED);
    }

    @Test public void pauseHoldsItAndResumeGoesOn() throws Exception
    {
        world.put(FILM, SMALL);
        world.gateOpen = false;
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.COPYING);
        queue.pause("1");
        assertEquals(State.PAUSED, look("1").state);
        world.gateOpen = true;
        queue.lookRoundSoon();
        Thread.sleep(200);
        assertEquals("nothing starts it but the owner", State.PAUSED, look("1").state);
        queue.go("1");
        untilState("1", State.FINISHED);
    }

    @Test public void cancelTakesItAwayAndUndoBringsItBack() throws Exception
    {
        world.put(FILM, (int) BlockLog.BLOCK + SMALL);
        world.gateOpen = false;
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.COPYING);
        Transfer gone = queue.cancel("1");
        assertNull(look("1"));
        queue.restore(gone);
        world.gateOpen = true;
        untilState("1", State.FINISHED);
        assertArrayEquals(world.network.get(FILM),
            Files.readAllBytes(new File(movies, "The Salt Road.mkv").toPath()));
    }

    @Test public void aCancelledCopyLeavesNothingBehind() throws Exception
    {
        world.put(EPISODE, SMALL);
        world.gateOpen = false;
        queue.add(copy("1", EPISODE, "Marshals · S1 E5"));
        untilState("1", State.COPYING);
        until("its folder is made", () -> new File(shows, "Marshals/Season 1").isDirectory());
        queue.cancel("1");
        world.gateOpen = true;
        world.now += Transfers.UNDO_MS + 1;
        queue.lookRoundSoon();
        until("its folders are gone", () -> shows.list().length == 0);
        assertTrue("the folder copies go to stays", shows.isDirectory());
        assertTrue("the network copy is untouched", world.network.containsKey(EPISODE));
    }

    @Test public void aServerThatIsAwayIsTriedAgain() throws Exception
    {
        world.put(FILM, SMALL);
        world.unreachable = true;
        queue.add(copy("1", FILM, "The Salt Road"));
        until("waits for the server", () -> look("1").why == Why.UNREACHABLE && look("1").tries == 1);
        assertEquals(State.WAITING, look("1").state);
        assertEquals("the owner has nothing to do", 0, queue.needsLook());
        until("the TV may sleep until the next try", () -> !world.awake && world.nextTry > world.now);
        world.unreachable = false;
        world.now += 31_000;
        untilState("1", State.FINISHED);
    }

    /** R320: a file still downloading on the server was copied whole, over and over, until it was done there. */
    @Test public void aFileStillBeingWrittenIsLeftUntilItStaysAsItIs() throws Exception
    {
        byte[] film = world.put(FILM, SMALL);
        world.gateOpen = false;
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.COPYING);
        world.modified = 6;
        world.gateOpen = true;
        until("it changed meanwhile", () -> look("1").why == Why.CHANGING && look("1").tries == 1);
        assertEquals(State.WAITING, look("1").state);
        assertEquals("nothing of it is kept", 0, look("1").done);
        world.modified = 7;
        world.now += 31_000;
        until("it is still changing", () -> look("1").tries == 2);
        assertEquals("not copied again for that", 1, started());
        world.now += 61_000;
        untilState("1", State.FINISHED);
        assertEquals(2, started());
        assertArrayEquals(film, Files.readAllBytes(new File(movies, "The Salt Road.mkv").toPath()));
    }

    private long started()
    {
        synchronized (world.events)
        {
            return world.events.stream().filter(event -> event.startsWith("transfer_started")).count();
        }
    }

    @Test public void aDroppedConnectionGoesOnWhereItWas() throws Exception
    {
        byte[] film = world.put(FILM, (int) BlockLog.BLOCK * 2);
        world.dropsAfter = BlockLog.BLOCK + 2_000_000;
        queue.add(copy("1", FILM, "The Salt Road"));
        until("the connection dropped", () -> look("1").tries == 1 || look("1").state == State.FINISHED);
        world.now += 31_000;
        untilState("1", State.FINISHED);
        assertArrayEquals(film, Files.readAllBytes(new File(movies, "The Salt Road.mkv").toPath()));
        assertTrue(world.events.toString(), world.events.stream()
            .anyMatch(event -> event.startsWith("transfer_started") && event.contains("from_percent, 50")));
    }

    @Test public void aPowerCutCostsOnlyThePieceBeingCopied() throws Exception
    {
        byte[] film = world.put(FILM, (int) BlockLog.BLOCK * 2);
        world.dropsAfter = BlockLog.BLOCK + 2_000_000;
        queue.add(copy("1", FILM, "The Salt Road"));
        until("part of it is copied", () -> look("1").tries == 1);
        until("the queue is written down", () -> new File(folder.getRoot(), "kept/queue.json").isFile());
        stop();
        start();
        untilState("1", State.FINISHED);
        assertArrayEquals(film, Files.readAllBytes(new File(movies, "The Salt Road.mkv").toPath()));
        assertEquals("one copy, not two", 1, movies.list().length);
    }

    @Test public void aStopJustAfterTheNameWasGivenBringsNothingAgain() throws Exception
    {
        byte[] film = world.put(FILM, SMALL);
        Files.write(new File(movies, "The Salt Road.mkv").toPath(), film);
        Transfer named = copy("1", FILM, "The Salt Road");
        named.file = new File(movies, "The Salt Road.mkv").getPath();
        queue.add(named);
        untilState("1", State.FINISHED);
        assertEquals(1, movies.list().length);
    }

    @Test public void aDriveThatIsPulledOutIsWaitedFor() throws Exception
    {
        world.put(FILM, SMALL);
        world.driveAway = true;
        queue.add(copy("1", FILM, "The Salt Road"));
        until("waits for the drive", () -> look("1").why == Why.DRIVE_AWAY);
        assertEquals(State.WAITING, look("1").state);
        world.driveAway = false;
        world.now += 31_000;
        untilState("1", State.FINISHED);
    }

    @Test public void aFileThatIsGoneStopsAndSaysSo() throws Exception
    {
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.STOPPED);
        assertEquals(Why.GONE, look("1").why);
        assertEquals(1, queue.needsLook());
    }

    @Test public void theNetworkCopyGoesOnlyWhenAskedCheckedAndMatched() throws Exception
    {
        settings.removesSource(true);
        world.put(FILM, SMALL);
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.FINISHED);
        assertEquals(List.of(FILM), world.removed);
        assertTrue(look("1").sourceRemoved);

        world.listed = Surroundings.Listed.UNMATCHED;
        world.put(EPISODE, SMALL);
        queue.add(copy("2", EPISODE, "Marshals · S1 E5"));
        untilState("2", State.FINISHED);
        assertFalse("no match: the network copy stays", look("2").sourceRemoved);
        assertTrue(world.network.containsKey(EPISODE));
    }

    @Test public void theNetworkCopyStaysWhenItsSubtitlesDidNotCome() throws Exception
    {
        settings.removesSource(true);
        world.companionsFail = true;
        world.put(FILM, SMALL);
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.FINISHED);
        assertTrue(world.removed.isEmpty());
        assertTrue(world.network.containsKey(FILM));
    }

    @Test public void aCopyCancelledAtTheLastMomentNeverCostsTheNetworkCopy() throws Exception
    {
        settings.removesSource(true);
        world.whileAdopting = () -> queue.cancel("1");
        world.put(FILM, SMALL);
        queue.add(copy("1", FILM, "The Salt Road"));
        until("the last of it is over", () -> look("1") == null && told("transfer_finished", "source_removed"));
        assertTrue("the network copy stays", world.removed.isEmpty());
        assertTrue(world.network.containsKey(FILM));
    }

    @Test public void aCopyWhoseDriveIsPulledOutAtTheLastMomentIsNotFinished() throws Exception
    {
        settings.removesSource(true);
        byte[] film = world.put(FILM, SMALL);
        File named = new File(movies, "The Salt Road.mkv");
        File elsewhere = new File(folder.getRoot(), "pulled out");
        world.whileAdopting = () -> {
            world.driveAway = true;
            assertTrue(named.renameTo(elsewhere));
        };
        queue.add(copy("1", FILM, "The Salt Road"));
        until("waits for its drive", () -> look("1").why == Why.DRIVE_AWAY);
        assertEquals(State.WAITING, look("1").state);
        assertTrue("the network copy stays", world.network.containsKey(FILM));
        assertTrue(elsewhere.renameTo(named));
        world.driveAway = false;
        world.now += 31_000;
        untilState("1", State.FINISHED);
        assertArrayEquals(film, Files.readAllBytes(named.toPath()));
        assertEquals("nothing came across twice", 1, movies.list().length);
        assertEquals(List.of(FILM), world.removed);
    }

    @Test public void aPauseStandsWhateverHappensAtThatMoment() throws Exception
    {
        world.put(FILM, SMALL);
        world.driveAway = true;
        world.whileLookingAtTheDrive = () -> queue.pause("1");
        queue.add(copy("1", FILM, "The Salt Road"));
        until("the drive was looked at", () -> look("1").state == State.PAUSED && !world.awake);
        assertEquals("the pause stands", State.PAUSED, look("1").state);

        world.driveAway = false;
        world.free = 1;
        world.whileLookingAtTheDrive = () -> queue.pause("1");
        queue.go("1");
        until("the room was looked at", () -> look("1").state == State.PAUSED && !world.awake);
        assertEquals("not even too little room undoes it", State.PAUSED, look("1").state);
    }

    @Test public void aDriveThatFilledUpSaysSo() throws Exception
    {
        world.put(FILM, SMALL);
        Transfer copy = copy("1", FILM, "The Salt Road");
        copy.root = movies.getPath();
        // Nothing can be written there, and by then there is no room left either.
        assertTrue(Transfers.part(copy).mkdir());
        world.whileLookingAtTheDrive = () -> world.whileLookingAtTheDrive = () -> world.free = 0;
        queue.add(copy);
        untilState("1", State.STOPPED);
        assertEquals(Why.FULL, look("1").why);
    }

    /** #407: on a full drive something else than the copy itself may fail first; that blamed the server. */
    @Test public void aFullDriveIsNotTheServersDoing() throws Exception
    {
        world.put(FILM, SMALL);
        world.breaks = new IllegalStateException("The note of this copy couldn't be kept");
        world.whileLookingAtTheDrive = () -> world.whileLookingAtTheDrive = () -> world.free = 0;
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.STOPPED);
        assertEquals(Why.FULL, look("1").why);
    }

    /** #407: the drive filled as the last of the copy came; only its place in the library was still to be written. */
    @Test public void aDriveFilledAtTheVeryEndIsNotTheServersDoingEither() throws Exception
    {
        byte[] film = world.put(FILM, SMALL);
        world.whileAdopting = () -> {
            world.free = 2L * 1024 * 1024;
            throw new IllegalStateException("The library's note couldn't be kept");
        };
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.STOPPED);
        assertEquals(Why.FULL, look("1").why);
        File named = new File(movies, "The Salt Road.mkv");
        assertArrayEquals("whole, and kept", film, Files.readAllBytes(named.toPath()));
        world.free = 500 * FakeWorld.GB;
        queue.go("1");
        untilState("1", State.FINISHED);
        assertEquals("nothing came across twice", 1, movies.list().length);
    }

    @Test public void withRoomLeftItIsTheServerThatIsAskedAgain() throws Exception
    {
        world.put(FILM, SMALL);
        world.breaks = new IllegalStateException("The line went");
        queue.add(copy("1", FILM, "The Salt Road"));
        until("waits for the server", () -> look("1").why == Why.UNREACHABLE);
        assertEquals(State.WAITING, look("1").state);
        assertEquals(Why.FULL, CopyRun.why(new IllegalStateException("database or disk is full (code 13)")));
    }

    @Test public void aClockPutBackKeepsNoCopyWaiting() throws Exception
    {
        world.put(FILM, SMALL);
        world.unreachable = true;
        queue.add(copy("1", FILM, "The Salt Road"));
        until("waits for the server", () -> look("1").tries == 1);
        world.unreachable = false;
        world.now -= 5 * 3_600_000;
        queue.lookRoundSoon();
        untilState("1", State.FINISHED);
    }

    @Test public void unfinishedCopiesNothingKnowsOfAreClearedAway() throws Exception
    {
        stop();
        // The list is lost, as when the app's data is cleared.
        File list = new File(folder.getRoot(), "kept/queue.json");
        list.delete();
        assertFalse(list.exists());
        String number = "0f8fad5b-d9cb-469f-a165-70867728950e";
        File season = new File(shows, "Marshals/Season 1");
        assertTrue(season.mkdirs());
        File film = new File(movies, ".Old Film.mkv." + number + ".copying");
        File episode = new File(season, ".Marshals.S01E05.mkv." + number + ".copying");
        File other = new File(movies, ".somebody else's.copying");
        File kept = new File(movies, "Old Film.mkv");
        for (File file : List.of(film, episode, other, kept))
        {
            Files.write(file.toPath(), new byte[] {1});
        }
        start();
        until("Supernova's own are gone", () -> !film.exists() && !episode.exists());
        until("and the folders made for them", () -> !new File(shows, "Marshals").exists());
        assertTrue("somebody else's file stays", other.exists());
        assertTrue(kept.exists());
        until("it is known to be done", list::isFile);
    }

    @Test public void aNetworkCopyThatCannotGoIsReported() throws Exception
    {
        settings.removesSource(true);
        world.deleteFails = true;
        world.put(FILM, SMALL);
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.FINISHED);
        assertTrue(look("1").sourceLeft);
        assertFalse(look("1").sourceRemoved);
    }

    @Test public void theLibraryIsAskedAgainBeforeItCountsAsUnmatched() throws Exception
    {
        settings.removesSource(true);
        world.listed = Surroundings.Listed.NOT_YET;
        world.put(FILM, SMALL);
        queue.add(copy("1", FILM, "The Salt Road"));
        until("copied, not listed yet", () -> look("1").state == State.MATCHING && look("1").tries == 1);
        assertTrue(world.network.containsKey(FILM));
        world.listed = Surroundings.Listed.MATCHED;
        world.now += 31_000;
        untilState("1", State.FINISHED);
        assertEquals(List.of(FILM), world.removed);
    }

    @Test public void theQueueComesBackAsItWas() throws Exception
    {
        world.free = 50 * FakeWorld.GB;
        world.put(FILM, SMALL);
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.NEEDS_OK);
        FollowedSeries series = new FollowedSeries(4242, "Marshals", "");
        series.known.add("1x5");
        queue.follow(series);
        queue.brought(4242, "1x6", "S1 E6");
        clock.submit(() -> {
        }).get();
        stop();
        start();
        assertEquals(State.NEEDS_OK, look("1").state);
        assertTrue(queue.follows(4242));
        assertEquals("S1 E6", queue.followed().get(0).last);
        assertEquals(2, queue.followed().get(0).known.size());
        assertNotNull(queue.stopFollowing(4242));
        assertFalse(queue.follows(4242));
    }

    @Test public void aDamagedQueueStartsEmptyInsteadOfFailing() throws Exception
    {
        stop();
        File kept = new File(folder.getRoot(), "kept");
        assertTrue(kept.isDirectory() || kept.mkdirs());
        Files.write(new File(kept, "queue.json").toPath(), "{\"transfers\":[{".getBytes());
        start();
        assertTrue(queue.all().isEmpty());
        assertTrue(world.events.toString().contains("transfers_queue_unreadable"));
        world.put(FILM, SMALL);
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.FINISHED);
    }

    /** A clock that only writes down what it was asked. */
    private static final class Asked extends ScheduledThreadPoolExecutor
    {
        private final List<Runnable> asked = new ArrayList<>();

        Asked()
        {
            super(1);
        }

        @Override public void execute(Runnable work)
        {
            asked.add(work);
        }
    }

    @Test public void aFolderIsQueuedInOneGo() throws Exception
    {
        Asked asked = new Asked();
        Transfers waiting = new Transfers(new TransferStore(new File(folder.getRoot(), "waiting")), settings, world,
                                          asked);
        int[] told = {0};
        waiting.listen(() -> told[0]++);
        List<Transfer> copies = new ArrayList<>();
        for (int number = 1; number <= 5000; number++)
        {
            copies.add(copy(String.valueOf(number), "smb://nas/films/Film " + number % 4000 + ".mkv", "Film " + number));
        }
        assertEquals("one of each file", 4000, waiting.addAll(copies).size());
        assertEquals("the pages hear of it once", 1, told[0]);
        assertEquals("written once, looked round once", 2, asked.asked.size());
        for (int number = 1; number <= 10; number++)
        {
            waiting.add(copy(String.valueOf(number), "smb://nas/more/Film " + number + ".mkv", "Film " + number));
        }
        assertEquals("nothing is asked twice while it waits", 2, asked.asked.size());
        assertEquals(4010, waiting.all().size());
        assertEquals(4010, waiting.underWay().size());
        asked.shutdownNow();
    }

    @Test public void whatIsWrittenDownIsTheQueueAsItIsAtThatMoment() throws Exception
    {
        Asked asked = new Asked();
        TransferStore store = new TransferStore(new File(folder.getRoot(), "waiting"));
        Transfers waiting = new Transfers(store, settings, world, asked);
        waiting.load();
        waiting.add(copy("1", FILM, "The Salt Road"));
        Thread writer = new Thread(waiting::keep);
        synchronized (store)
        {
            writer.start();
            until("it waits for its turn to write", () -> writer.getState() == Thread.State.BLOCKED);
            waiting.pause("1");
        }
        writer.join();
        assertEquals(State.PAUSED, store.load().transfers.get(0).state);
        asked.shutdownNow();
    }

    /** #272: the folder is changed while one is copying, one waits, one is paused and one is done. */
    @Test public void copiesUnderWayGoToTheNewFolderWithWhatIsThereOfThem() throws Exception
    {
        byte[] film = world.put(FILM, (int) BlockLog.BLOCK * 2);
        world.put("smb://nas/films/Two.mkv", SMALL);
        world.put("smb://nas/films/Three.mkv", SMALL);
        world.put("smb://nas/films/Done.mkv", SMALL);
        queue.add(copy("4", "smb://nas/films/Done.mkv", "Done"));
        untilState("4", State.FINISHED);
        world.gateClosesAfter = BlockLog.BLOCK + 1_000_000;
        queue.add(copy("1", FILM, "The Salt Road"));
        queue.add(copy("2", "smb://nas/films/Two.mkv", "Two"));
        queue.add(copy("3", "smb://nas/films/Three.mkv", "Three"));
        until("one piece is there and the second is coming", () -> !world.gateOpen);
        queue.pause("3");
        File other = folder.newFolder("Films");
        List<String> underWay = queue.underWayTo(false, movies);
        assertEquals("the finished one is not asked about", List.of("1", "2", "3"), underWay);
        world.dropsAfter = -1;
        queue.sendOn(underWay, other);
        assertTrue("what is there came along", look("1").done >= BlockLog.BLOCK);
        world.gateOpen = true;
        untilState("1", State.FINISHED);
        untilState("2", State.FINISHED);
        assertEquals("paused is paused", State.PAUSED, look("3").state);
        queue.go("3");
        untilState("3", State.FINISHED);
        assertArrayEquals(film, Files.readAllBytes(new File(other, "The Salt Road.mkv").toPath()));
        assertTrue(new File(other, "Three.mkv").isFile());
        until("only the finished one is left there", () -> movies.list().length == 1);
        assertEquals(new File(movies, "Done.mkv").getPath(), look("4").file);
        assertEquals("no network file is touched", 4, world.network.size());
    }

    /** #272: it had its name by the time the owner said Yes: moved, and the library follows. */
    @Test public void oneThatIsDoneByThenIsMovedThere() throws Exception
    {
        byte[] episode = world.put(EPISODE, SMALL);
        queue.add(copy("1", EPISODE, "Marshals · S1 E5"));
        untilState("1", State.FINISHED);
        File season = new File(shows, "Marshals/Season 1");
        Files.write(new File(season, "Marshals.S01E05.en.srt").toPath(), new byte[] {1, 2});
        File other = folder.newFolder("Series");
        queue.sendOn(List.of("1"), other);
        File there = new File(other, "Marshals/Season 1/Marshals.S01E05.mkv");
        until("it is there", () -> look("1").state == State.FINISHED && there.isFile());
        assertArrayEquals(episode, Files.readAllBytes(there.toPath()));
        assertEquals(there.getPath(), look("1").file);
        assertEquals(other.getPath(), look("1").root);
        assertTrue("its subtitles too", new File(there.getParentFile(), "Marshals.S01E05.en.srt").isFile());
        assertEquals("the folders made for it are gone", 0, shows.list().length);
        assertEquals(List.of(new File(season, "Marshals.S01E05.mkv").getPath()), world.forgotten);
        assertTrue(world.adopted.contains(there.getPath()));
        assertTrue(world.network.containsKey(EPISODE));
    }

    /** 0.162.2: a copy on its way to a folder never takes the place of one that is given the same name just then. */
    @Test public void aMovedCopyWaitsWhileAnotherIsGivenItsName() throws Exception
    {
        byte[] film = world.put(FILM, SMALL);
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.FINISHED);
        File other = folder.newFolder("Films");
        File there = new File(other, "The Salt Road.mkv");
        synchronized (CopyRun.NAMING)
        {
            queue.sendOn(List.of("1"), other);
            long end = System.nanoTime() + 1_500_000_000L;
            while (!there.exists() && System.nanoTime() < end)
            {
                Thread.sleep(10);
            }
            assertFalse("it chose its name while another copy was being given one", there.exists());
            Files.write(there.toPath(), new byte[] {1, 2, 3});
        }
        until("it is there", () -> look("1").state == State.FINISHED && !look("1").file.startsWith(movies.getPath()));
        assertArrayEquals("the other one is still itself", new byte[] {1, 2, 3}, Files.readAllBytes(there.toPath()));
        assertEquals(new File(other, "The Salt Road (2).mkv").getPath(), look("1").file);
        assertArrayEquals(film, Files.readAllBytes(new File(look("1").file).toPath()));
    }

    /** #272, another drive: copied, read back, and only then removed from the first; with no room it stays whole. */
    @Test public void toAnotherDriveItIsCopiedAndCheckedBeforeTheFirstOneGoes() throws Exception
    {
        File first = new File("/dev/shm/supernova-test-" + System.nanoTime() + "/Movies");
        assertTrue(first.mkdirs());
        try
        {
            settings.folder(false, first);
            byte[] film = world.put(FILM, SMALL);
            queue.add(copy("1", FILM, "The Salt Road"));
            untilState("1", State.FINISHED);
            File other = folder.newFolder("Films");
            world.roomAt.put(other.getPath(), 1000L);
            queue.sendOn(List.of("1"), other);
            until("no room: it stays", () -> told("transfer_not_moved", "") && look("1").state == State.FINISHED);
            assertTrue(new File(first, "The Salt Road.mkv").isFile());
            assertEquals(0, other.list().length);
            assertEquals("its match was not asked for again", 1, world.adopted.size());
            world.roomAt.clear();
            queue.sendOn(List.of("1"), other);
            File there = new File(other, "The Salt Road.mkv");
            until("it is there", () -> look("1").state == State.FINISHED && there.getPath().equals(look("1").file));
            assertArrayEquals(film, Files.readAllBytes(there.toPath()));
            assertEquals(1, other.list().length);
            assertEquals("the first one went", 0, first.list().length);
        }
        finally
        {
            for (File left : first.listFiles())
            {
                left.delete();
            }
            first.delete();
            first.getParentFile().delete();
        }
    }

    /** #272: a power cut after the new name was written down, before or after the file had it. */
    @Test public void aStopInTheMiddleOfAMoveLosesNothing() throws Exception
    {
        byte[] film = world.put(FILM, SMALL);
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.FINISHED);
        File other = folder.newFolder("Films");
        File there = new File(other, "The Salt Road.mkv");
        for (boolean renamed : new boolean[] {true, false})
        {
            clock.submit(() -> { }).get();
            stop();
            TransferStore store = new TransferStore(new File(folder.getRoot(), "kept"));
            TransferStore.Kept kept = store.load();
            Transfer one = kept.transfers.get(0);
            File from = new File(movies, "The Salt Road.mkv");
            File now = new File(one.file);
            assertTrue(now.renameTo(renamed ? there : from));
            one.state = State.MATCHING;
            one.root = movies.getPath();
            one.goTo = other.getPath();
            one.before = from.getPath();
            one.file = there.getPath();
            store.save(kept);
            start();
            until("it goes on", () -> look("1").state == State.FINISHED);
            assertArrayEquals(film, Files.readAllBytes(new File(look("1").file).toPath()));
            assertEquals(1, movies.list().length + other.list().length);
        }
    }

    /** #273: only the network copies of what is whole and the same title, and only of those that were asked about. */
    @Test public void switchedOnLaterItRemovesTheNetworkCopiesOfWhatIsDone() throws Exception
    {
        world.put(FILM, SMALL);
        world.put(EPISODE, SMALL);
        queue.add(copy("1", FILM, "The Salt Road"));
        queue.add(copy("2", EPISODE, "Marshals · S1 E5"));
        untilState("1", State.FINISHED);
        untilState("2", State.FINISHED);
        settings.removesSource(true);
        world.listed = Surroundings.Listed.UNMATCHED;
        assertEquals("another title by now", List.of(), queue.removable());
        world.listed = Surroundings.Listed.MATCHED;
        Files.write(new File(shows, "Marshals/Season 1/Marshals.S01E05.mkv").toPath(), new byte[] {1});
        List<Transfer> removable = queue.removable();
        assertEquals("the damaged one is not among them", 1, removable.size());
        queue.removeSources(removable);
        until("the network copy went", () -> look("1").sourceRemoved && look("1").state == State.FINISHED);
        assertEquals(List.of(FILM), world.removed);
        assertEquals("what was watched there since came along", List.of(FILM), world.caughtUp);
        assertEquals("its match was not done again", 2, world.adopted.size());
        assertTrue(world.network.containsKey(EPISODE));
        assertTrue(new File(movies, "The Salt Road.mkv").isFile());
        assertEquals(List.of(), queue.removable());
    }

    /** #273 "No, just new copies", then another folder: a move never costs an older copy its network file. */
    @Test public void movingAnOldCopyLeavesItsNetworkFileAlone() throws Exception
    {
        world.put(FILM, SMALL);
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.FINISHED);
        settings.removesSource(true);
        File other = folder.newFolder("Films");
        queue.sendOn(List.of("1"), other);
        until("moved", () -> look("1").state == State.FINISHED && other.getPath().equals(look("1").root));
        assertTrue(world.removed.isEmpty());
    }

    /** #280: off the list by hand, with Undo, or by itself after so many days; the file always stays. */
    @Test public void finishedCopiesLeaveTheListAndTheirFilesStay() throws Exception
    {
        world.put(FILM, SMALL);
        world.put(EPISODE, SMALL);
        queue.add(copy("1", FILM, "The Salt Road"));
        untilState("1", State.FINISHED);
        Transfer gone = queue.takeOff("1");
        assertNull(look("1"));
        queue.restore(gone);
        assertEquals(State.FINISHED, look("1").state);
        assertEquals("a week, until the owner says otherwise", 7, settings.clearAfter());
        settings.set(TransferSettings.CLEAR_AFTER, "0");
        world.now += 400L * 24 * 3600_000;
        queue.settingsChanged();
        clock.submit(() -> { }).get();
        assertNotNull("Never", look("1"));
        world.unreachable = true;
        queue.add(copy("2", EPISODE, "Marshals · S1 E5"));
        settings.set(TransferSettings.CLEAR_AFTER, "30");
        queue.settingsChanged();
        until("older than a month", () -> look("1") == null);
        assertNotNull("one that isn't done never goes by itself", look("2"));
        assertNull(queue.takeOff("2"));
        assertTrue(new File(movies, "The Salt Road.mkv").isFile());
    }

    @Test public void onlyTheLastFinishedCopiesStayListed() throws Exception
    {
        settings.set(TransferSettings.AT_ONCE, "3");
        int copies = Transfers.FINISHED_KEPT + 5;
        for (int number = 1; number <= copies; number++)
        {
            String source = "smb://nas/films/Film " + number + ".mkv";
            world.put(source, 1000);
            queue.add(copy(String.valueOf(number), source, "Film " + number));
        }
        until("all are copied", () -> movies.list().length == copies && !world.awake);
        assertEquals(Transfers.FINISHED_KEPT, queue.all().size());
    }

    @Test public void theDriveSaysWhyItRefused() throws IOException
    {
        assertEquals(Why.FULL, CopyRun.why(new FileCopier.WriteFailure(
            new IOException("write failed: ENOSPC (No space left on device)"))));
        assertEquals(Why.TOO_BIG, CopyRun.why(new FileCopier.WriteFailure(
            new IOException("write failed: EFBIG (File too large)"))));
        assertEquals(Why.CANNOT_WRITE, CopyRun.why(new FileCopier.WriteFailure(
            new IOException("open failed: EACCES (Permission denied)"))));
    }
}
