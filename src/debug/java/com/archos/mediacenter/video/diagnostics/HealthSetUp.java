package com.archos.mediacenter.video.diagnostics;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.TrafficStats;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.SystemClock;
import android.system.ErrnoException;
import android.system.Os;

import androidx.annotation.RequiresApi;
import androidx.preference.PreferenceManager;

import com.archos.filecorelibrary.MetaFile2;
import com.archos.filecorelibrary.RawListerFactory;
import com.archos.filecorelibrary.samba.NetworkCredentialsDatabase;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewLibraryScan;
import com.archos.mediacenter.video.leanback.details.VideoDetailsActivity;
import com.archos.mediacenter.video.leanback.details.VideoDetailsFragment;
import com.archos.mediacenter.video.leanback.files.FilesPageData;
import com.archos.mediacenter.video.leanback.files.LibraryChanges;
import com.archos.mediacenter.video.leanback.homescreen.HomeScreenOpen;
import com.archos.mediacenter.video.leanback.settings.AutoBackup;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.Tag;
import com.archos.mediacenter.video.people.Titles;
import com.archos.mediacenter.video.transfers.NewCopy;
import com.archos.mediacenter.video.transfers.Transfer;
import com.archos.mediacenter.video.transfers.Transfers;
import com.archos.mediacenter.video.utils.backup.BackupCategory;
import com.archos.mediacenter.video.utils.backup.LogicalBackupArchive;
import com.archos.mediacenter.video.utils.backup.LogicalBackupExporter;
import com.archos.mediacenter.video.utils.backup.VerifiedBackupPublication;
import com.archos.mediaprovider.ArchosMediaCommon;
import com.archos.mediaprovider.VideoDb;
import com.archos.mediaprovider.video.VideoStore;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * What the deep audit's emulator runs set up and look into (0.161.1): a huge library, people and tags for it, a
 * connection to the test machine, a copy, and what the app holds open. Debug builds only, like {@link HealthProbe};
 * every name is made up.
 */
@RequiresApi(29)
final class HealthSetUp
{
    /** An address kept for examples: nothing ever answers there. */
    private static final String BIG = "smb://192.0.2.10/Big/";
    private static final String[] FIRST = {"Paper", "Copper", "Silent", "Borrowed", "Winter", "Crooked", "Seventh",
                                           "Velvet", "Hollow", "Amber", "Tidal", "Clockwork", "Émile's", "Żółty",
                                           "Naïve", "Snow 雪", "O’Hare’s", "50%", "[Red]", "Mr. & Mrs."};
    private static final String[] SECOND = {"Lighthouse", "Orchard", "Ferry", "Almanac", "Harbour", "Telescope",
                                            "Bakery", "Observatory", "Allotment", "Railway", "Kettle", "Marmalade"};
    private static final String[] GENRES = {"Drama", "Comedy", "Mystery", "Adventure", "Science Fiction",
                                            "Documentary", "Animation"};
    private static final int FILM = 11;
    private static final int EPISODE = 12;
    private static volatile JSONObject last = new JSONObject();

    private HealthSetUp()
    {
    }

    /** What the last long job came to: asked for again and again, as a broadcast may not take longer than ten seconds. */
    static JSONObject last()
    {
        return last;
    }

    interface Job
    {
        JSONObject run() throws Exception;
    }

    static JSONObject start(String name, Job job) throws JSONException
    {
        last = new JSONObject().put("job", name).put("running", true);
        new Thread(() -> {
            long began = SystemClock.elapsedRealtime();
            JSONObject came = new JSONObject();
            try
            {
                came = job.run();
            }
            catch (Exception | OutOfMemoryError failed)
            {
                put(came, "failed", String.valueOf(failed));
            }
            put(came, "job", name);
            put(came, "ms", SystemClock.elapsedRealtime() - began);
            last = came;
        }, "HealthSetUp").start();
        return last;
    }

    private static void put(JSONObject into, String name, Object value)
    {
        try
        {
            into.put(name, value);
        }
        catch (JSONException impossible)
        {
            throw new IllegalStateException(impossible);
        }
    }

    // ---- the huge library ------------------------------------------------------------------------------------

    /**
     * Films and shows as a scan of a network folder would leave them, with the made-up library's own pictures: through
     * the app's own database, a few hundred at a time, so whatever else it is doing goes on in between.
     */
    static JSONObject fill(Context context, int films, int shows, int episodes) throws JSONException
    {
        SQLiteDatabase library = VideoDb.getHolder(context).get();
        List<String[]> pictures = pictures(library);
        for (int from = 1; from <= films; from += 400)
        {
            int first = from;
            together(library, () -> {
                for (int film = first; film <= Math.min(films, first + 399); film++)
                    film(library, film, pictures);
            });
        }
        for (int from = 1; from <= shows; from += 8)
        {
            int first = from;
            together(library, () -> {
                for (int show = first; show <= Math.min(shows, first + 7); show++)
                    show(library, show, episodes, pictures);
            });
        }
        LibraryChanges.apply(context, selection -> selection.include(Uri.parse(BIG)));
        context.getContentResolver().notifyChange(VideoStore.ALL_CONTENT_URI, null);
        return new JSONObject().put("films", films).put("episodes", shows * episodes);
    }

    private static void together(SQLiteDatabase library, Runnable writing)
    {
        library.beginTransactionNonExclusive();
        try
        {
            writing.run();
            library.setTransactionSuccessful();
        }
        finally
        {
            library.endTransaction();
        }
    }

    private static List<String[]> pictures(SQLiteDatabase library)
    {
        List<String[]> found = new ArrayList<>();
        try (Cursor rows = library.rawQuery("SELECT cover_movie,backdrop_movie FROM movie WHERE cover_movie IS NOT NULL",
                                            null))
        {
            while (rows.moveToNext())
                found.add(new String[] {rows.getString(0), rows.getString(1)});
        }
        if (found.isEmpty())
            found.add(new String[] {null, null});
        return found;
    }

    private static String name(int number)
    {
        return "The " + FIRST[number % FIRST.length] + " " + SECOND[number / FIRST.length % SECOND.length] + " "
            + number;
    }

    private static void film(SQLiteDatabase library, int number, List<String[]> pictures)
    {
        String name = name(number);
        int year = 1950 + number % 76;
        long id = file(library, "Films/" + name + " (" + year + ")", name, number, FILM, 700_000 + number);
        String[] picture = pictures.get(number % pictures.size());
        ContentValues row = new ContentValues();
        row.put("_id", 700_000 + number);
        row.put("video_id", id);
        row.put("name_movie", name);
        row.put("year_movie", year);
        row.put("rating_movie", 3 + number % 7);
        row.put("plot_movie", ("The made-up story of " + name + ". ").repeat(5));
        row.put("cover_movie", picture[0]);
        row.put("backdrop_movie", picture[1]);
        row.put("m_online_id", 80_000_000 + number);
        row.put("m_genres", GENRES[number % GENRES.length] + ", " + GENRES[number / 7 % GENRES.length]);
        row.put("m_studios", "Lantern Pictures " + number % 60);
        row.put("m_content_rating", number % 5 == 0 ? "15" : "PG");
        library.insertOrThrow("movie", null, row);
    }

    private static void show(SQLiteDatabase library, int number, int episodes, List<String[]> pictures)
    {
        String name = name(number + 5) + " Club";
        String[] picture = pictures.get(number % pictures.size());
        ContentValues row = new ContentValues();
        long show = 800_000 + number;
        row.put("_id", show);
        row.put("name_show", name);
        row.put("cover_show", picture[0]);
        row.put("backdrop_show", picture[1]);
        row.put("rating_show", 4 + number % 6);
        row.put("plot_show", ("The made-up series " + name + ". ").repeat(5));
        row.put("s_online_id", 81_000_000 + number);
        row.put("s_genres", GENRES[number % GENRES.length]);
        row.put("s_studios", "Channel " + number % 40);
        library.insertOrThrow("show", null, row);
        for (int episode = 1; episode <= episodes; episode++)
            episode(library, show, name, number, episode, episodes, picture);
    }

    private static void episode(SQLiteDatabase library, long show, String name, int number, int episode, int episodes,
                                String[] picture)
    {
        int season = (episode - 1) / 10 + 1;
        int inSeason = (episode - 1) % 10 + 1;
        long match = 1_000_000L + (long) number * episodes + episode;
        String title = String.format(java.util.Locale.ROOT, "%s S%02dE%02d", name, season, inSeason);
        long id = file(library, "Series/" + name + "/Season " + season, title, number * episodes + episode, EPISODE,
                       match);
        ContentValues row = new ContentValues();
        row.put("_id", match);
        row.put("video_id", id);
        row.put("show_episode", show);
        row.put("name_episode", "Episode the " + episode);
        row.put("season_episode", season);
        row.put("number_episode", inSeason);
        row.put("aired_episode", 1_000_000_000_000L + (number * 50L + episode) * 604_800_000L % 700_000_000_000L);
        row.put("plot_episode", "What happens next is made up. What happens after that is, too.");
        row.put("cover_episode", picture[0]);
        row.put("e_online_id", 90_000_000L + match);
        library.insertOrThrow("episode", null, row);
    }

    /** One in nine was watched, one in seventy is half way. */
    private static long file(SQLiteDatabase library, String folder, String name, int number, int kind, long match)
    {
        long now = System.currentTimeMillis() / 1000;
        ContentValues row = new ContentValues();
        row.put("_data", BIG + Uri.encode(folder + "/" + name + ".mkv", "/ "));
        row.put("_display_name", name + ".mkv");
        row.put("_size", 1_500_000_000L + number * 1000L);
        row.put("date_added", now - number * 900L);
        row.put("date_modified", now - number * 900L);
        row.put("mime_type", "video/x-matroska");
        row.put("title", name);
        row.put("media_type", 3);
        row.put("bucket_id", String.valueOf(folder.hashCode()));
        row.put("bucket_display_name", folder.substring(folder.lastIndexOf('/') + 1));
        long id = library.insertOrThrow("files_scanned", null, row) + ArchosMediaCommon.SCANNED_ID_OFFSET;
        boolean halfWay = number % 70 == 3;
        library.execSQL("UPDATE files SET ArchosMediaScraper_id=?,ArchosMediaScraper_type=?,duration=5400000,"
                            + "width=1920,height=1080,Archos_bookmark=?,Archos_lastTimePlayed=?,Archos_traktSeen=? "
                            + "WHERE remote_id=?",
                        new Object[] {match, kind, halfWay ? 1_200_000 : 0,
                                      halfWay || number % 9 == 0 ? now - number * 60L : 0,
                                      number % 9 == 0 ? 1 : 0, id});
        return id;
    }

    /** A household's worth of users and tags over what the library holds. */
    static JSONObject people(Context context) throws JSONException
    {
        PreviewLibraryLoader.Snapshot library = PreviewLibraryLoader.memoryCache();
        if (library == null)
            return new JSONObject().put("failed", "the library isn't read yet");
        List<String> titles = new ArrayList<>();
        for (PreviewLibraryLoader.Entry film : library.movies)
            titles.add(Titles.of(film));
        for (PreviewLibraryLoader.Entry show : library.shows)
            titles.add(Titles.of(show));
        titles.removeIf(java.util.Objects::isNull);
        People people = People.of(context);
        Person ada = people.addPerson("Ada", "Star");
        Person tomas = people.addPerson("Tomas", "Heart");
        people.addGroup("Ada & Tomas", "Home", List.of(ada.id, tomas.id));
        people.addGuest();
        String[] names = {"Christmas", "Family", "Cosy", "Halloween", "Rainy Sundays"};
        for (int number = 0; number < names.length; number++)
        {
            Tag tag = people.addTag(names[number], "Star", Person.FIRST);
            people.tag(every(titles, number + 2, number), tag.id, true);
        }
        people.giveTo(every(titles, 4, 0), ada.id, true);
        people.giveTo(every(titles, 5, 1), tomas.id, true);
        return new JSONObject().put("titles", titles.size()).put("users", people.users().size());
    }

    private static List<String> every(List<String> titles, int step, int from)
    {
        List<String> some = new ArrayList<>();
        for (int at = from; at < titles.size(); at += step)
            some.add(titles.get(at));
        return some;
    }

    // ---- the test machine ------------------------------------------------------------------------------------

    /** What Files' Save does for a new connection, and then a scan. */
    static JSONObject share(Context context, String address, String user, String password, String name)
        throws JSONException
    {
        Uri uri = Uri.parse(address);
        NetworkCredentialsDatabase logins = NetworkCredentialsDatabase.getInstance();
        NetworkCredentialsDatabase.Credential login =
            new NetworkCredentialsDatabase.Credential(user, password, uri.toString(), "", false);
        logins.saveCredential(login);
        logins.addCredential(login);
        boolean saved = LibraryChanges.apply(context, selection -> selection.include(uri));
        FilesPageData.rename(context, uri, name);
        new Handler(Looper.getMainLooper()).post(() -> PreviewLibraryScan.request(context));
        return new JSONObject().put("saved", saved);
    }

    static JSONObject copy(Context context, String address) throws JSONException
    {
        Transfer copy = NewCopy.of(context, Uri.parse(address), null);
        return new JSONObject().put("queued", Transfers.of(context).add(copy)).put("id", copy.id);
    }

    static JSONObject copies(Context context) throws JSONException
    {
        JSONArray all = new JSONArray();
        for (Transfer copy : Transfers.of(context).all())
        {
            File there = copy.file.isEmpty() ? null : new File(copy.file);
            all.put(new JSONObject()
                        .put("id", copy.id)
                        .put("source", copy.source)
                        .put("name", copy.name)
                        .put("state", copy.state)
                        .put("why", copy.why)
                        .put("hold", copy.hold)
                        .put("done", copy.done)
                        .put("size", copy.size)
                        .put("tries", copy.tries)
                        .put("file", copy.file)
                        .put("on_disk", there == null ? -1 : there.length()));
        }
        return new JSONObject().put("copies", all).put("scanning", PreviewLibraryScan.active());
    }

    /** A folder as the app itself gets it from the server, or how that failed. */
    static JSONObject listing(String address) throws JSONException
    {
        JSONObject told = new JSONObject();
        try
        {
            List<MetaFile2> files = RawListerFactory.getRawListerForUrl(Uri.parse(address)).getFileList();
            told.put("answered", files != null);
            JSONArray names = new JSONArray();
            for (MetaFile2 file : files == null ? new ArrayList<MetaFile2>() : files)
            {
                names.put(new JSONObject().put("name", file.getName()).put("size", file.length()));
            }
            return told.put("files", names);
        }
        catch (Exception failed)
        {
            return told.put("failed", String.valueOf(failed));
        }
    }

    /** What the buttons of a copy's row do: Pause, Resume, Copy anyway, Cancel, Undo is left to the page itself. */
    static JSONObject change(Context context, String id, String what) throws JSONException
    {
        Transfers copies = Transfers.of(context);
        switch (what)
        {
            case "pause":
                copies.pause(id);
                break;
            case "go":
                copies.go(id);
                break;
            case "allow":
                copies.allow(id);
                break;
            case "cancel":
                return new JSONObject().put("cancelled", copies.cancel(id) != null);
            case "clear":
                return new JSONObject().put("cleared", copies.takeOff(id) != null);
            default:
                copies.settingsChanged();
        }
        return new JSONObject().put("asked", what);
    }

    /** The automatic backup, now: as if the last one were long ago. */
    static JSONObject backup(Context context) throws JSONException
    {
        PreferenceManager.getDefaultSharedPreferences(context)
            .edit()
            .putString(AutoBackup.KEY, "day")
            .remove(AutoBackup.KEY + "_last")
            .remove(AutoBackup.KEY + "_tried")
            .commit();
        AutoBackup.runIfDue(context);
        return new JSONObject().put("asked", true);
    }

    /** Everything is gathered for a backup, as Back up now does it; what stops it is told in full. */
    static JSONObject gather(Context context) throws JSONException
    {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        Map<String, ?> before = prefs.getAll();
        JSONObject came = new JSONObject();
        try
        {
            Set<BackupCategory> all = EnumSet.copyOf(LogicalBackupArchive.registered());
            File archive = LogicalBackupExporter.preparePrivate(context, all, () -> false);
            VerifiedBackupPublication.prepare(archive, () -> false);
            came.put("bytes", archive.length());
            archive.delete();
        }
        catch (IOException | RuntimeException failed)
        {
            StringBuilder why = new StringBuilder();
            for (Throwable one = failed; one != null; one = one.getCause())
            {
                why.append(one).append(" at ").append(one.getStackTrace()[0]).append(" < ")
                    .append(one.getStackTrace()[1]).append("; ");
            }
            came.put("failed", why.toString());
        }
        Map<String, ?> after = prefs.getAll();
        JSONArray changed = new JSONArray();
        for (String key : after.keySet())
        {
            if (!String.valueOf(after.get(key)).equals(String.valueOf(before.get(key))))
            {
                changed.put(key);
            }
        }
        return came.put("changed", changed);
    }

    /** A title's Details, as its card would open them. */
    static JSONObject open(Context context, String words) throws JSONException
    {
        Video found = find(words);
        if (found == null)
            return new JSONObject()
                .put("failed", "not in the library")
                .put("in_the_database", stored(context, words))
                .put("scanning", PreviewLibraryScan.active());
        // CLEAR_TASK: else a Details left open before comes back instead of this one
        context.startActivity(new Intent(context, VideoDetailsActivity.class)
                                  .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK)
                                  .putExtra(VideoDetailsFragment.EXTRA_VIDEO, found));
        return new JSONObject().put("opened", found.getName());
    }

    /** The title's card on the TV's own home screen is pressed: its address as the TV has stored it. */
    static JSONObject card(Context context, String words) throws JSONException
    {
        Video found = find(words);
        if (found == null)
            return new JSONObject().put("failed", "not in the library");
        Intent card = HomeScreenOpen.details(context, "v" + found.getId(), Person.FIRST);
        try
        {
            context.startActivity(Intent.parseUri(card.toUri(Intent.URI_INTENT_SCHEME), Intent.URI_INTENT_SCHEME)
                                      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        }
        catch (URISyntaxException impossible)
        {
            return new JSONObject().put("failed", impossible.toString());
        }
        return new JSONObject().put("opened", found.getName());
    }

    /** How many files of this name the library's database holds, whatever the pages show. */
    private static int stored(Context context, String words)
    {
        try (Cursor files = context.getContentResolver().query(VideoStore.Video.Media.EXTERNAL_CONTENT_URI,
                                                               new String[] {VideoStore.Video.VideoColumns._ID},
                                                               VideoStore.MediaColumns.DATA + " LIKE ?",
                                                               new String[] {"%" + words + "%"}, null))
        {
            return files == null ? -1 : files.getCount();
        }
    }

    private static Video find(String words)
    {
        PreviewLibraryLoader.Snapshot library = PreviewLibraryLoader.memoryCache();
        List<PreviewLibraryLoader.Entry> all = new ArrayList<>();
        if (library != null)
        {
            all.addAll(library.movies);
            all.addAll(library.episodes);
            all.addAll(library.unmatched);
        }
        for (PreviewLibraryLoader.Entry entry : all)
        {
            if (!(entry.media instanceof Video) || !((Video) entry.media).getFilePath().contains(words))
                continue;
            return (Video) entry.media;
        }
        return null;
    }

    // ---- what the app holds ----------------------------------------------------------------------------------

    /** After a clean-up of memory: what is still held, open and running, and how big the app's folders are. */
    static JSONObject use(Context context) throws JSONException
    {
        Runtime runtime = Runtime.getRuntime();
        runtime.gc();
        System.runFinalization();
        SystemClock.sleep(300);
        runtime.gc();
        File[] tasks = new File("/proc/self/task").listFiles();
        JSONObject sizes = new JSONObject();
        folders(context.getDataDir(), sizes);
        File outside = context.getExternalFilesDir(null);
        if (outside != null && outside.getParentFile() != null)
            sizes.put("outside", size(outside.getParentFile()));
        return new JSONObject()
            .put("java_kb", (runtime.totalMemory() - runtime.freeMemory()) / 1024)
            .put("native_kb", android.os.Debug.getNativeHeapAllocatedSize() / 1024)
            .put("tasks", tasks == null ? -1 : tasks.length)
            .put("threads", threads())
            .put("open", open())
            .put("folders", sizes)
            .put("cpu_ms", Process.getElapsedCpuTime())
            .put("up_ms", SystemClock.elapsedRealtime() - Process.getStartElapsedRealtime())
            .put("received", TrafficStats.getUidRxBytes(Process.myUid()))
            .put("sent", TrafficStats.getUidTxBytes(Process.myUid()));
    }

    private static void folders(File data, JSONObject sizes) throws JSONException
    {
        File[] inside = data.listFiles();
        if (inside == null)
            return;
        for (File folder : inside)
        {
            File[] own = folder.getName().equals("files") ? folder.listFiles() : null;
            if (own == null)
            {
                sizes.put(folder.getName(), size(folder));
                continue;
            }
            for (File one : own)
                sizes.put("files/" + one.getName(), size(one));
        }
    }

    private static long size(File of)
    {
        File[] inside = of.isDirectory() ? of.listFiles() : null;
        if (inside == null)
            return of.isDirectory() ? 0 : of.length();
        long all = 0;
        for (File one : inside)
            all += size(one);
        return all;
    }

    /** Java's threads by name, without their numbers. */
    private static JSONObject threads() throws JSONException
    {
        Map<String, Integer> names = new TreeMap<>();
        for (Thread thread : Thread.getAllStackTraces().keySet())
            names.merge(thread.getName().replaceAll("[0-9]+", "#").replaceAll("0x[0-9a-f#]+", "#"), 1, Integer::sum);
        return new JSONObject(names);
    }

    /** What is open, by kind: files by their folder and ending, the rest by what they are. */
    private static JSONObject open() throws JSONException
    {
        Map<String, Integer> kinds = new TreeMap<>();
        File[] all = new File("/proc/self/fd").listFiles();
        for (File one : all == null ? new File[0] : all)
        {
            String what;
            try
            {
                what = Os.readlink(one.getPath());
            }
            catch (ErrnoException gone)
            {
                continue;
            }
            int bracket = what.indexOf(":[");
            if (bracket > 0)
                what = what.substring(0, bracket);
            else if (what.contains("/databases/"))
                what = "database " + what.substring(what.lastIndexOf('/') + 1);
            else if (what.startsWith("/system") || what.startsWith("/apex") || what.startsWith("/vendor")
                     || what.contains(".apk") || what.startsWith("/dev"))
                what = "Android's own";
            else
                what = what.replaceAll("[0-9]+", "#");
            kinds.merge(what, 1, Integer::sum);
        }
        return new JSONObject(kinds);
    }

    /** Every database the app keeps, checked by SQLite itself; an unreadable one says why. */
    static JSONObject check(Context context) throws JSONException
    {
        JSONObject checked = new JSONObject();
        for (String name : context.databaseList())
        {
            File file = context.getDatabasePath(name);
            if (name.endsWith("-journal") || name.endsWith("-wal") || name.endsWith("-shm") || !file.isFile())
                continue;
            try (SQLiteDatabase database = SQLiteDatabase.openDatabase(file.getPath(), null,
                                                                       SQLiteDatabase.OPEN_READWRITE))
            {
                checked.put(name, says(database, "PRAGMA quick_check") + ", version " + database.getVersion()
                                + ", links " + says(database, "PRAGMA foreign_key_check"));
            }
            catch (RuntimeException broken)
            {
                checked.put(name, "BROKEN: " + broken);
            }
        }
        return checked;
    }

    private static String says(SQLiteDatabase database, String question)
    {
        try (Cursor rows = database.rawQuery(question, null))
        {
            return rows.moveToFirst() ? rows.getString(0) + (rows.getCount() > 1 ? " and more" : "") : "ok";
        }
    }
}
