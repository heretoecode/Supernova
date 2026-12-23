package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;
import android.widget.TextView;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.diagnostics.ConnectionFigures;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.files.FilesPage;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;
import org.robolectric.util.ReflectionHelpers;
import org.robolectric.util.ReflectionHelpers.ClassParameter;

import java.io.File;
import java.util.Arrays;
import java.util.List;

/**
 * 0.161 (#121): Files › Your Library › How Your Connections Did (network-stats-v1/tv/01), from the events a film, a scan
 * and a drive really write down to the row on the page.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class YourLibraryConnectionsTest
{
    private static final long MB = 1024 * 1024;
    private static final long GB = 1024 * MB;
    private static final String NAS = "smbj://nas.example/films/";
    private static final String CLOUD = "webdavs://cloud.example/films/";
    private static final String BOX = "sshj://box.example:2222/films/";
    private static final String FIRST = "/storage/AAAA-0001";
    private static final String SECOND = "/storage/AAAA-0002";

    @Rule public final TemporaryFolder folder = new TemporaryFolder();
    private PeopleScreen screen;
    private int streams;

    @Before
    public void aFreshWeek() throws Exception
    {
        startedUp();
        PeopleScreen.ready();
        Diagnostics.setEnabled(RuntimeEnvironment.getApplication(), true);
        ReflectionHelpers.setStaticField(Diagnostics.class, "connectionFigures", ReflectionHelpers.callConstructor(
            ConnectionFigures.class, ClassParameter.from(File.class, folder.getRoot())));
    }

    /** The app writes whether it has been set up a moment after it starts: what the test says has to come after. */
    private static void startedUp() throws InterruptedException
    {
        for (Thread thread : Thread.getAllStackTraces().keySet())
        {
            if ("nova-deferred-init".equals(thread.getName()))
            {
                thread.join(10_000);
            }
        }
    }

    @After
    public void closed() throws Exception
    {
        if (screen != null)
        {
            screen.close();
        }
        Diagnostics.setEnabled(RuntimeEnvironment.getApplication(), true);
    }

    private static void film(Snapshot library, String place, String title, long gigabytes)
    {
        int id = library.movies.size() + 1;
        Movie movie = new Movie(id, place + title + ".mkv", title, id, "A film.", 2024, 7, "", null, 100_000, 0, 0, 0,
                                false, false, false, false, id, id, 3840, 2160, "Atmos", null, null, null, 0, 1,
                                gigabytes * GB, 0);
        Entry entry = new Entry(movie, id, 0, "Drama");
        library.movies.add(entry);
        library.recent.add(entry);
        library.technical.add(entry);
    }

    private static Snapshot library()
    {
        Snapshot library = new Snapshot();
        film(library, "/storage/emulated/0/Movies/", "The Lighthouse Keeper", 9);
        film(library, FIRST + "/Movies/", "Harbour Lights", 38);
        film(library, FIRST + "/Movies/", "The Long Tide", 44);
        film(library, SECOND + "/Movies/", "Paper Lanterns", 12);
        film(library, NAS, "Winter Garden", 61);
        film(library, NAS, "The Quiet Mile", 27);
        film(library, CLOUD, "Salt and Stone", 14);
        film(library, BOX, "Night Ferry", 8);
        film(library, "smb://old.example/films/", "The Old Shed", 3);
        return library;
    }

    /** The connections' names as given on the form: never an address. */
    private static List<FilesPage.Connection> connections()
    {
        return Arrays.asList(
            connection("Living-room NAS", NAS, "smbj://nas.example/series/", "smbj://nas.example/concerts/"),
            connection("Cloud drive", CLOUD), connection("Seedbox", BOX, "sshj://box.example:2222/series/"),
            connection("Office NAS", "smbj://office.example/films/"));
    }

    private static FilesPage.Connection connection(String name, String root, String... others)
    {
        List<Uri> folders = new java.util.ArrayList<>();
        folders.add(Uri.parse(root));
        for (String other : others)
        {
            folders.add(Uri.parse(other));
        }
        return new FilesPage.Connection(name, Uri.parse(root), true, 12, 0, "", folders);
    }

    private FilesPage yourLibrary()
    {
        screen = new PeopleScreen("network", library());
        FilesPage page = Review0157RenderTest.find(screen.activity().getWindow().getDecorView(), FilesPage.class);
        assertNotNull(page);
        page.setDevices(Arrays.asList(
            new FilesPage.Device("Internal storage", "", false, 1, GB, 2 * GB, "/storage/emulated/0"),
            new FilesPage.Device("Backup #1", "USB drive", true, 2, GB, 2 * GB, FIRST),
            new FilesPage.Device("Backup #2", "USB drive", true, 1, GB, 2 * GB, SECOND)), device -> {
            });
        page.setConnections(connections(), null);
        screen.tabs().tab(FilesPage.YOUR_LIBRARY).requestFocus();
        screen.settle();
        return page;
    }

    private void stream(String uri, String boundary, long megabytes, long seconds, int retries)
    {
        streams++;
        Diagnostics.event("transport_read", "stream_id", "s" + streams, "place", Diagnostics.placeOf(Uri.parse(uri)),
                          "boundary", boundary, "bytes", megabytes * MB, "read_ns", seconds * 1_000_000_000L,
                          "explicit_retries", retries);
    }

    private static void play(String uri, int pauses)
    {
        Diagnostics.beginPlayback(Uri.parse(uri));
        for (int i = 0; i < pauses; i++)
        {
            ShadowLooper.idleMainLooper(20, java.util.concurrent.TimeUnit.SECONDS);
            Diagnostics.event("playback_buffering_start");
        }
        Diagnostics.endPlayback("finished");
        ShadowLooper.idleMainLooper(1, java.util.concurrent.TimeUnit.SECONDS);
    }

    /** What the scanner says when a connection's folder has been looked through. */
    private void scanned(String root, String batch)
    {
        Uri uri = Uri.parse(root);
        Activity activity = screen.activity();
        activity.sendBroadcast(new Intent(activity.getPackageName() + ".SCAN_LIFECYCLE")
                                   .setPackage(activity.getPackageName())
                                   .putExtra("phase", "complete")
                                   .putExtra("batch_id", batch)
                                   .putExtra("source_id", "0123456789abcdef01234567")
                                   .putExtra("source_kind", uri.getScheme())
                                   .putExtra("source_port", uri.getPort())
                                   .putExtra("source_location", uri.getHost() + uri.getPath()));
        ShadowLooper.idleMainLooper(1, java.util.concurrent.TimeUnit.SECONDS);
    }

    /** The drawn week: a fast NAS, a cloud drive that struggles, a seedbox, two drives, and one never used. */
    private void theDrawnWeek()
    {
        for (int i = 0; i < 6; i++)
        {
            play(NAS + "Winter Garden.mkv", 0);
        }
        stream(NAS + "Winter Garden.mkv", "CLOSED", 920, 10, 0);
        for (int pauses : new int[] {3, 1, 0})
        {
            play(CLOUD + "Salt and Stone.mkv", pauses);
        }
        stream(CLOUD + "Salt and Stone.mkv", "CLOSED", 90, 10, 2);
        stream(CLOUD + "Salt and Stone.mkv", "FAILED", 0, 0, 0);
        for (int i = 0; i < 11; i++)
        {
            play(BOX + "Night Ferry.mkv", 0);
        }
        stream(BOX + "Night Ferry.mkv", "CLOSED", 380, 10, 1);
        for (int i = 0; i < 14; i++)
        {
            play("file://" + (i % 3 == 0 ? SECOND : FIRST) + "/Movies/Harbour Lights.mkv", 0);
        }
        Diagnostics.event("drive_minute", "place", Diagnostics.placeOf(Uri.parse("file://" + FIRST + "/a")), "files",
                          40, "bytes", 1200 * MB, "read_ns", 10_000_000_000L, "open_ns", 1, "slowest_open_ns", 1);
        for (String batch : new String[] {"batch-1", "batch-2", "batch-3"})
        {
            scanned(NAS, batch);
            scanned("smbj://nas.example/series/", batch);
            scanned(BOX, batch);
        }
    }

    /** The figures of the row whose name is this, in the section under this heading. */
    private static String row(View page, String heading, String name)
    {
        ViewGroup column = (ViewGroup) Review0158Fixture.anyText(page, heading).getParent();
        boolean under = false;
        for (int i = 0; i < column.getChildCount(); i++)
        {
            View child = column.getChildAt(i);
            if (child instanceof TextView)
            {
                under = ((TextView) child).getText().toString().equals(heading)
                    || under && ((TextView) child).getCompoundDrawables()[0] == null;
                continue;
            }
            if (under && child.getContentDescription() != null
                && child.getContentDescription().toString().startsWith(name + ", "))
            {
                return child.getContentDescription() + " | " + second(child);
            }
        }
        return null;
    }

    private static String second(View row)
    {
        ViewGroup words = (ViewGroup) ((ViewGroup) row).getChildAt(1);
        return ((TextView) words.getChildAt(1)).getText().toString();
    }

    private void scrollTo(View page, String heading) throws Exception
    {
        View title = Review0158Fixture.anyText(page, heading);
        ScrollView scroll = (ScrollView) title.getParent().getParent();
        scroll.scrollTo(0, title.getTop() - 24);
        screen.settle();
    }

    @Test
    public void theWeekAsItIsDrawn() throws Exception
    {
        FilesPage page = yourLibrary();
        theDrawnWeek();
        page.setConnections(connections(), null);
        screen.settle();
        String did = "How Your Connections Did";
        assertEquals("Living-room NAS, 92 MB/s, average speed, No drops, reliability | "
                     + "SMB · Fine for 4K · 6 plays · 3 scans", row(page, did, "Living-room NAS"));
        assertEquals("Cloud drive, 9 MB/s, average speed, Dropped 3×, reliability | "
                     + "WebDAV · Too slow for 4K at times: 4 pauses to fill up · 3 plays",
                     row(page, did, "Cloud drive"));
        assertEquals("Seedbox, 38 MB/s, average speed, Dropped 1×, reliability | "
                     + "SFTP · Fine for 4K · 11 plays · 3 scans", row(page, did, "Seedbox"));
        assertEquals("Office NAS, Unknown, average speed, Unknown, reliability | SMB · Not used this week",
                     row(page, did, "Office NAS"));
        assertEquals("USB drives, 120 MB/s, average speed, No errors, reliability | "
                     + "Backup #1 · Backup #2 · Fine for everything · 14 plays", row(page, did, "USB drives"));
        assertTrue(row(page, did, "By connection type"),
                   row(page, did, "By connection type").endsWith(
                       " | SMB 92 MB/s · WebDAV 9 MB/s · SFTP 38 MB/s · USB 120 MB/s"));
        scrollTo(page, did);
        screen.picture("network-01-how-your-connections-did");
    }

    @Test
    public void bySourceUsesYourOwnNames() throws Exception
    {
        FilesPage page = yourLibrary();
        String source = "By Source";
        assertTrue(row(page, source, "Internal storage"), row(page, source, "Internal storage").endsWith("This device"));
        assertTrue(row(page, source, "Backup #1"), row(page, source, "Backup #1").contains("2 videos | USB drive"));
        assertTrue(row(page, source, "Living-room NAS"),
                   row(page, source, "Living-room NAS").contains("2 videos | SMB · 3 folders"));
        assertTrue(row(page, source, "Cloud drive"), row(page, source, "Cloud drive").endsWith("| WebDAV"));
        assertNotNull("a connection that was taken off keeps its address, there is no other name for it",
                      row(page, source, "old.example"));
        assertNull("no videos, no row", row(page, source, "Office NAS"));
        assertNull("the server's address isn't its name", row(page, source, "nas.example"));
        scrollTo(page, source);
        screen.picture("network-02-by-source");
    }

    @Test
    public void nothingMeasuredYetSaysSo() throws Exception
    {
        FilesPage page = yourLibrary();
        assertTrue(row(page, "How Your Connections Did", "Living-room NAS").contains("SMB · Not used this week"));
        assertNull("no speeds, no line of them", row(page, "How Your Connections Did", "By connection type"));
        scrollTo(page, "How Your Connections Did");
        screen.picture("network-03-nothing-measured");
    }

    @Test
    public void loggingSwitchedOffIsSaid()
    {
        Diagnostics.setEnabled(RuntimeEnvironment.getApplication(), false);
        FilesPage page = yourLibrary();
        assertNotNull(Review0158Fixture.anyText(page, "Nothing new is measured while Diagnostic logging is off"));
    }

    @Test
    public void nothingInTheSectionTakesTheRemote() throws Exception
    {
        FilesPage page = yourLibrary();
        View tab = screen.tabs().tab(FilesPage.YOUR_LIBRARY);
        ScrollView scroll = (ScrollView) Review0158Fixture.anyText(page, "How Your Connections Did").getParent()
                                .getParent();
        for (int i = 0; i < 3; i++)
        {
            screen.remote(KeyEvent.KEYCODE_DPAD_DOWN);
            screen.picture("network-04-scrolled");
        }
        assertTrue("Down scrolls while the remote stays on the tab", tab.isFocused() && scroll.getScrollY() > 0);
        assertFalse(scroll.getChildAt(0).hasFocusable());
    }
}
