package com.archos.mediacenter.video.browser;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.SharedPreferences;
import android.net.Uri;
import androidx.preference.PreferenceManager;
import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.leanback.DeviceFiles;
import com.archos.mediacenter.video.leanback.RealLibrary;
import com.archos.mediacenter.video.leanback.ServedFolder;
import com.archos.mediaprovider.video.NetworkScannerServiceVideo;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;
import com.archos.mediascraper.NfoParser;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

/** What goes when a video is deleted, and what never does (LIBRARY.md › Delete warnings; 0.161.1, R390, R391). */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, shadows = DeviceFiles.EveryFile.class)
public final class DeleteRunTest
{
    @Rule public TemporaryFolder device = new TemporaryFolder();
    private Application app;
    private ServedFolder server;

    @Before public void aLibrary() throws Exception
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        RealLibrary.empty();
        DeviceFiles.ready();
        server = new ServedFolder();
        RealLibrary.folders(server.at("Films"), server.at("TV"), Uri.fromFile(device.getRoot()).toString());
    }

    @After public void serverOff() throws Exception
    {
        server.close();
    }

    private DeleteRun.Outcome delete(boolean emptyFolders, String... files) throws Exception
    {
        List<Uri> addresses = new ArrayList<>();
        for (String file : files)
        {
            addresses.add(Uri.parse(file));
        }
        FutureTask<DeleteRun.Outcome> run = new FutureTask<>(() -> DeleteRun.run(app, addresses, emptyFolders));
        new Thread(run, "delete-files").start();
        return run.get(60, TimeUnit.SECONDS);
    }

    /** A file on this device: "Films/Anchor.mkv" in the test's own folder. */
    private String here(String path) throws Exception
    {
        File file = new File(device.getRoot(), path);
        file.getParentFile().mkdirs();
        file.createNewFile();
        return Uri.fromFile(file).toString();
    }

    private List<String> left(String folder)
    {
        String[] names = new File(device.getRoot(), folder).list();
        if (names == null)
        {
            return null;
        }
        Arrays.sort(names);
        return List.of(names);
    }

    private static boolean listed(String file)
    {
        return RealLibrary.number(file, "_id") >= 0;
    }

    // What goes with a video

    @Test public void itsOwnSubtitlesGoAndAnotherFilmsStay() throws Exception
    {
        String film = server.add("Films/The Crossing.mkv");
        for (String name : new String[] {"The Crossing.en.srt", "The Crossing.nfo", "The Crossing 2.mkv",
                                         "The Crossing 2.en.srt", "The Crossing 2.nfo", "poster.jpg"})
        {
            server.add("Films/" + name);
        }
        assertEquals("Deleted", delete(true, film).words());
        assertEquals(List.of("The Crossing 2.en.srt", "The Crossing 2.mkv", "The Crossing 2.nfo", "poster.jpg"),
                     server.in("Films"));
    }

    @Test public void onThisDeviceToo() throws Exception
    {
        String film = here("Films/The Crossing.mkv");
        here("Films/The Crossing.en.srt");
        here("Films/The Crossing 2.mkv");
        here("Films/The Crossing 2.en.srt");
        assertEquals("Deleted", delete(true, film).words());
        assertEquals(List.of("The Crossing 2.en.srt", "The Crossing 2.mkv"), left("Films"));
    }

    @Test public void fromASharedSubtitleFolderOnlyItsOwn() throws Exception
    {
        String first = server.add("TV/Greenwood/Greenwood.S01E01.mkv");
        server.add("TV/Greenwood/Greenwood.S01E02.mkv");
        for (String name : new String[] {"Greenwood.S01E01.en.srt", "Greenwood.S01E02.en.srt",
                                         "Greenwood.S01E03.en.srt", "2_English.srt"})
        {
            server.add("TV/Greenwood/Subs/" + name);
        }
        assertEquals("Deleted", delete(true, first).words());
        assertEquals(List.of("Greenwood.S01E02.mkv", "Subs"), server.in("TV/Greenwood"));
        assertEquals(List.of("2_English.srt", "Greenwood.S01E02.en.srt", "Greenwood.S01E03.en.srt"),
                     server.in("TV/Greenwood/Subs"));
    }

    /** R391: "The Crossing#2.mkv" emptied the folder "The Crossing" beside it. */
    @Test public void aNameWithOddSignsTakesNothingElseWithIt() throws Exception
    {
        for (String name : new String[] {"The Crossing#2.mkv", "The Crossing?.mkv", "The Crossing%2.mkv"})
        {
            here("Odd/The Crossing/Quite another film.mkv");
            here("Odd/The Crossing.mkv");
            String film = here("Odd/" + name);
            assertEquals(name, "Deleted", delete(true, film).words());
            assertEquals(name, List.of("The Crossing", "The Crossing.mkv"), left("Odd"));
            assertEquals(name, List.of("Quite another film.mkv"), left("Odd/The Crossing"));

            server.add("Films/The Crossing/Quite another film.mkv");
            server.add("Films/The Crossing.mkv");
            String served = server.add("Films/" + name).replace("%", "%25").replace("#", "%23").replace("?", "%3F");
            assertEquals(name, "Deleted", delete(true, served).words());
            assertEquals(name, List.of("The Crossing", "The Crossing.mkv"), server.in("Films"));
            assertEquals(name, List.of("Quite another film.mkv"), server.in("Films/The Crossing"));
        }
    }

    /** On an older Android too, where the old delete went about it another way. */
    @Test @Config(sdk = 28) public void anOddNameOnAnOlderAndroid() throws Exception
    {
        here("Odd/The Crossing/Quite another film.mkv");
        String film = here("Odd/The Crossing#2.mkv");
        assertEquals("Deleted", delete(true, film).words());
        assertEquals(List.of("The Crossing"), left("Odd"));
        assertEquals(List.of("Quite another film.mkv"), left("Odd/The Crossing"));
    }

    /** What "Write .nfo files" left beside a season goes with its last episode, and not before. */
    @Test public void aSeasonsPosterGoesWithItsLastEpisode() throws Exception
    {
        String first = episode(1);
        String second = episode(2);
        String poster = NfoParser.getCustomSeasonPosterName("Greenwood", 1);
        String show = NfoParser.getCustomShowNfoName("Greenwood");
        String other = NfoParser.getCustomSeasonPosterName("Tidelands", 1);
        for (String name : new String[] {poster, show, other})
        {
            server.add("TV/Season 1/" + name);
        }
        delete(false, first);
        assertTrue(server.has("TV/Season 1/" + poster));
        assertTrue(server.has("TV/Season 1/" + show));
        delete(false, second);
        assertEquals("another show's stay", List.of(other), server.in("TV/Season 1"));
    }

    private String episode(int number) throws Exception
    {
        String file = server.add("TV/Season 1/Greenwood.S01E0" + number + ".mkv");
        RealLibrary.episode(file, "Greenwood", 70, 1, number);
        return file;
    }

    // Its folder

    @Test public void theFolderGoesOnlyWhenNothingIsLeftInIt() throws Exception
    {
        String alone = here("Films/Anchor/Anchor.mkv");
        here("Films/Anchor/Anchor.en.srt");
        String withMore = here("Films/Breakwater/Breakwater.mkv");
        here("Films/Breakwater/notes.txt");
        String kept = here("Films/Harbour/Harbour.mkv");
        delete(true, alone, withMore);
        delete(false, kept);
        assertEquals(List.of("Breakwater", "Harbour"), left("Films"));
        assertEquals(List.of("notes.txt"), left("Films/Breakwater"));
        assertEquals("not asked for", List.of(), left("Films/Harbour"));
    }

    @Test public void aShowsFolderGoesWithItsLastSeason() throws Exception
    {
        String first = here("TV/Greenwood/Season 1/Greenwood.S01E01.mkv");
        String second = here("TV/Greenwood/Season 2/Greenwood.S02E01.mkv");
        delete(true, first);
        assertEquals(List.of("Season 2"), left("TV/Greenwood"));
        delete(true, second);
        assertEquals(List.of(), left("TV"));
    }

    @Test public void theLibrarysOwnFolderNeverGoes() throws Exception
    {
        String film = here("Only one/Anchor.mkv");
        RealLibrary.folders(Uri.fromFile(new File(device.getRoot(), "Only one")).toString());
        delete(true, film);
        assertEquals(List.of("Only one"), left(""));
        assertEquals(List.of(), left("Only one"));
    }

    // Its place in the library

    @Test public void itLeavesTheLibraryAtOnce() throws Exception
    {
        String film = server.add("Films/Anchor.mkv");
        RealLibrary.film(film, "Anchor", 11);
        String other = server.add("Films/Breakwater.mkv");
        RealLibrary.film(other, "Breakwater", 12);
        delete(true, film);
        assertFalse(listed(film));
        assertTrue(listed(other));
    }

    @Test public void aFileThatStaysStaysInTheLibrary() throws Exception
    {
        String film = server.add("Films/Anchor.mkv");
        RealLibrary.film(film, "Anchor", 11);
        server.add("Films/Anchor.en.srt");
        server.refuse("Anchor.mkv", 403);
        DeleteRun.Outcome outcome = delete(true, film);
        assertTrue(outcome.keptSome());
        assertFalse(outcome.went(Uri.parse(film)));
        assertTrue(listed(film));
        assertTrue("with its subtitles", server.has("Films/Anchor.en.srt"));
    }

    @Test public void aFileThatWasAlreadyGoneIsTakenOutAndSaidSo() throws Exception
    {
        String film = server.add("Films/Anchor.mkv");
        String second = server.at("Films/Breakwater.mkv");
        RealLibrary.film(second, "Breakwater", 12);
        assertEquals("This file was already gone from 127.0.0.1, so it's been removed from your library.",
                     delete(true, second).words());
        assertFalse(listed(second));
        assertEquals("something was deleted", "Deleted", delete(true, film, second).words());
    }

    /** R395: a film was only deleted, and only left the library, once the scan of a whole folder had ended. */
    @Test public void aRunningScanHoldsNothingUp() throws Exception
    {
        PreferenceManager.getDefaultSharedPreferences(app).edit().putBoolean("supernova_onboarding_complete", true)
            .commit();
        server.add("Films/Breakwater.mkv");
        server.hold();
        NetworkScannerServiceVideo scanner = Robolectric.buildService(NetworkScannerServiceVideo.class).get();
        Thread scan = new Thread(() -> ReflectionHelpers.callInstanceMethod(
            scanner, "doScan", ClassParameter.from(Uri.class, Uri.parse(server.at("Films/"))),
            ClassParameter.from(long.class, 1L)), "scan");
        scan.start();
        try (ServedFolder attic = new ServedFolder())
        {
            for (int i = 0; i < 1200 && server.asked("Films").isEmpty(); i++)
            {
                Thread.sleep(50);
            }
            assertFalse("the scan waits for its server", server.asked("Films").isEmpty());
            String film = attic.add("Films/Anchor.mkv");
            RealLibrary.folders(server.at("Films"), attic.at("Films"));
            RealLibrary.film(film, "Anchor", 11);
            assertEquals("Deleted", delete(true, film).words());
            assertFalse(attic.has("Films/Anchor.mkv"));
            assertFalse(listed(film));
            assertTrue("and still does", scan.isAlive());
        }
        finally
        {
            server.answer();
            scan.join(20_000);
        }
    }

    /** P4: its server isn't asked: the copy leaves the library, and the notice says why. */
    @Test public void aCopyOnARemovedConnectionOnlyLeavesTheLibrary() throws Exception
    {
        String film = server.add("Films/Anchor.mkv");
        RealLibrary.film(film, "Anchor", 11);
        long number = RealLibrary.number(film, "_id");
        SharedPreferences health = app.getSharedPreferences(SupernovaLibraryPolicy.HEALTH, 0);
        health.edit().putString("media:" + number, SupernovaLibraryPolicy.canonical(Uri.parse(film)))
            .putString("missing_reason:" + number, "connection_removed").commit();
        assertEquals("The connection to 127.0.0.1 was removed, so this copy can't be reached. It's been removed from"
                         + " your library.",
                     delete(true, film).words());
        assertFalse(listed(film));
        assertTrue("the file itself is left alone", server.has("Films/Anchor.mkv"));
        assertEquals(List.of(), server.asked("Films"));
    }

    // What went wrong

    @Test public void aServerThatIsOffIsAskedOnceAndNothingLeavesTheLibrary() throws Exception
    {
        String first = server.add("Films/Anchor.mkv");
        String second = server.add("Films/Breakwater.mkv");
        RealLibrary.film(first, "Anchor", 11);
        RealLibrary.film(second, "Breakwater", 12);
        server.close();
        assertEquals("Anchor.mkv and 1 more: Couldn't reach 127.0.0.1 to delete these files. Check the connection"
                         + " and try again.",
                     delete(true, first, second).words());
        assertTrue(listed(first));
        assertTrue(listed(second));
    }

    /** The server did it, and the line dropped before it could say so. */
    @Test public void aLostAnswerIsAskedForAgain() throws Exception
    {
        String film = server.add("Films/Anchor.mkv");
        server.add("Films/Anchor.en.srt");
        server.dropAfterDeleting("Anchor.mkv");
        assertEquals("Deleted", delete(true, film).words());
        assertEquals("its subtitles went too", List.of(), server.in("Films"));
    }

    /** A drive that was pulled out took its films along: none of them has gone. */
    @Test public void aFilmOnADriveThatIsAwayStaysInTheLibrary() throws Exception
    {
        String film = "/storage/1234-ABCD/Films/Anchor.mkv";
        RealLibrary.film(film, "Anchor", 11);
        assertTrue(listed(film));
        assertEquals("Anchor.mkv: Couldn't reach the USB drive to delete this file. Check the connection and try"
                         + " again.",
                     delete(true, "file://" + film).words());
        assertTrue(listed(film));
    }

    @Test public void eachFileThatStaysIsCounted() throws Exception
    {
        String gone = server.add("Films/Anchor.mkv");
        String refused = server.add("Films/Breakwater.mkv");
        String broken = server.add("Films/Harbour.mkv");
        server.refuse("Breakwater.mkv", 403);
        server.refuse("Harbour.mkv", 500);
        DeleteRun.Outcome outcome = delete(true, gone, refused, broken);
        assertEquals("Breakwater.mkv: 127.0.0.1 didn't allow this file to be deleted. 1 more couldn't be deleted.",
                     outcome.words());
        assertTrue(outcome.went(Uri.parse(gone)));
        assertEquals(List.of("Breakwater.mkv", "Harbour.mkv"), server.in("Films"));
    }

    /** Nothing can be deleted on a media server, and nothing is tried. */
    @Test public void aMediaServersFileIsNeverAsked() throws Exception
    {
        DeleteRun.Outcome outcome = delete(true, "upnp://4711/1/Anchor.mkv");
        assertEquals("Anchor.mkv: The media server doesn't allow deleting files over this connection.",
                     outcome.words());
        assertTrue(outcome.keptSome());
    }
}
