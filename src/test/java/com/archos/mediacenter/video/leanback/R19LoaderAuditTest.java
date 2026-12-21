package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import com.archos.mediacenter.video.data.LibraryRead;
import com.archos.mediacenter.video.data.LibraryRows;
import com.archos.mediacenter.video.leanback.filebrowsing.LibraryFileLookup;
import com.archos.mediascraper.EpisodeTags;
import com.archos.mediascraper.ShowTags;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * R19 follow-up (owner, 9 Dec): every place that built a NOVA screen loader off the main thread (Delete's file check,
 * the watched-state seasons, the next episode on Details and in the player, the file browsers' library facts, the
 * recommendations service) now reads the database with a plain query. A loader needs a main-thread handler; built on
 * a worker it throws "Can't create handler inside thread", which closed the app. The build fails if one comes back.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class R19LoaderAuditTest
{
    private static final Pattern LOADER = Pattern.compile("new\\s+([A-Z]\\w*Loader)\\s*\\(");
    private static final Pattern BACKGROUND = Pattern.compile(
        "new Thread\\(|\\.execute\\(|\\.submit\\(|doInBackground|onHandleIntent|doWork\\(|runInBackground");

    @Test
    public void noLoaderIsBuiltInsideBackgroundWork() throws IOException
    {
        List<String> found = new ArrayList<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/java")))
        {
            for (Path file : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator)
            {
                for (String hit : loadersInBackground(Files.readString(file)))
                    found.add(file + ": " + hit);
            }
        }
        assertTrue("Screen loaders built off the main thread: " + found, found.isEmpty());
    }

    @Test
    public void theScanCatchesTheOldPattern()
    {
        String old = "void watched() {\n"
            + "    artworkWorker().execute(() -> {\n"
            + "        try (Cursor c = new SeasonsLoader(app, id).loadInBackground()) {\n"
            + "        }\n"
            + "    });\n"
            + "}\n";
        assertEquals(1, loadersInBackground(old).size());
        String fine = "void key() {\n    Cursor c = new SeasonsLoader(app, id).loadInBackground();\n}\n";
        assertEquals(0, loadersInBackground(fine).size());
    }

    @Test
    public void noLooperHackIsLeft() throws IOException
    {
        List<String> found = new ArrayList<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/java")))
        {
            for (Path file : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator)
            {
                if (Files.readString(file).contains("Looper.prepare("))
                    found.add(file.toString());
            }
        }
        assertTrue("Looper.prepare() hides a loader on a worker thread: " + found, found.isEmpty());
    }

    /** Item 8: NOVA's own loaders are left only for the switched-off Android TV channels; nothing else may use one. */
    @Test
    public void novasLoadersServeOnlyTheSwitchedOffChannels() throws IOException
    {
        String novas = "com.archos.mediacenter.video.browser.loader";
        List<String> found = new ArrayList<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/java")))
        {
            for (Path file : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator)
            {
                String name = file.getFileName().toString();
                String text = Files.readString(file);
                if (name.equals("ChannelManager.java") || text.contains("package " + novas + ";"))
                    continue;
                if (text.contains(novas))
                    found.add(name + " uses a NOVA loader");
                if (text.contains("AsyncTask;") || text.contains("extends AsyncTask"))
                    found.add(name + " uses AsyncTask");
            }
        }
        assertTrue("Read the library with LibraryRows: " + found, found.isEmpty());
    }

    @Test
    public void aSeasonIsReadInOrderAndAnEpisodeOnce()
    {
        LibraryRead season = LibraryRows.episodes(42, 3);
        assertArrayEquals(new String[] {"42", "3"}, season.selectionArgs);
        assertTrue(season.sortOrder.startsWith("e_season"));
        assertTrue(LibraryRows.episodesOnce(42).uri.getQueryParameter("group").contains("e_online_id"));
        LibraryRead one = LibraryRows.file("/storage/fixture/Films/A Very Long Film Name (2026).mkv");
        assertArrayEquals(new String[] {"/storage/fixture/Films/A Very Long Film Name (2026).mkv"}, one.selectionArgs);
        assertTrue(one.selection.endsWith("_data = ?"));
    }

    @Test
    public void thePlainReadsRunOnAWorkerWithoutACrash() throws InterruptedException
    {
        Context context = RuntimeEnvironment.getApplication();
        AtomicReference<Throwable> thrown = new AtomicReference<>();
        Thread worker = new Thread(() -> {
            try
            {
                for (LibraryRead query : new LibraryRead[] {
                    LibraryRows.seasons(42),
                    LibraryRows.episodes(42, 3),
                    LibraryRows.nextEpisode(new EpisodeTags(new ShowTags(), 2, 5)),
                    LibraryRows.inFolder("/storage/fixture/Films"),
                    LibraryFileLookup.plain(Uri.parse("file:///storage/fixture/Films")),
                    LibraryRows.file("/storage/fixture/Films/Film.mkv")})
                {
                    Cursor cursor = query.read(context);
                    if (cursor != null)
                        cursor.close();
                }
                assertNull(LibraryRows.seasons(1).read(null));
            }
            catch (Throwable failure)
            {
                thrown.set(failure);
            }
        }, "plain-reads");
        worker.start();
        worker.join(10_000);
        assertNull("A plain read threw on a worker thread: " + thrown.get(), thrown.get());
    }

    /** Each loader built inside a block whose header starts background work (a worker, a thread, a task). */
    static List<String> loadersInBackground(String source)
    {
        List<String> hits = new ArrayList<>();
        Matcher matcher = LOADER.matcher(source);
        while (matcher.find())
        {
            int depth = 0;
            for (int i = matcher.start() - 1; i >= 0; i--)
            {
                char c = source.charAt(i);
                if (c == '}')
                {
                    depth++;
                }
                else if (c == '{' && depth > 0)
                {
                    depth--;
                }
                else if (c == '{')
                {
                    int lineStart = source.lastIndexOf('\n', i - 1);
                    int previous = lineStart <= 0 ? 0 : source.lastIndexOf('\n', lineStart - 1);
                    String header = source.substring(Math.max(0, previous), i);
                    if (BACKGROUND.matcher(header).find())
                    {
                        int line = 1 + (int) source.substring(0, matcher.start()).chars().filter(x -> x == '\n').count();
                        hits.add("line " + line + " " + matcher.group(1));
                        break;
                    }
                }
            }
        }
        return hits;
    }
}
