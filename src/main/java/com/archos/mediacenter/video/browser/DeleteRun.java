package com.archos.mediacenter.video.browser;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import com.archos.filecorelibrary.FileEditor;
import com.archos.filecorelibrary.FileEditorFactory;
import com.archos.filecorelibrary.FileUtils;
import com.archos.filecorelibrary.MetaFile2;
import com.archos.filecorelibrary.NetworkInitialization;
import com.archos.filecorelibrary.localstorage.LocalStorageFileEditor;
import com.archos.filecorelibrary.webdav.WebdavFileEditor;
import com.archos.mediacenter.filecoreextension.upnp2.MetaFileFactoryWithUpnp;
import com.archos.mediacenter.filecoreextension.upnp2.RawListerFactoryWithUpnp;
import com.archos.mediacenter.video.data.LibraryRows;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.files.ConnectionGone;
import com.archos.mediacenter.video.leanback.files.EmptyFolders;
import com.archos.mediacenter.video.leanback.files.FolderBrowser;
import com.archos.mediacenter.video.leanback.files.PlaceName;
import com.archos.mediacenter.video.leanback.files.StaleConnections;
import com.archos.mediacenter.video.utils.Companions;
import com.archos.mediacenter.video.utils.VideoUtils;
import com.archos.mediaprovider.video.VideoStore.Video.VideoColumns;
import com.archos.mediaprovider.video.VideoStoreInternal;
import com.archos.mediascraper.NfoParser;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/**
 * Deletes the files ticked in the delete warning (LIBRARY.md › Delete warnings), one after the other on a thread of
 * its own: each video, the subtitles and descriptions that are its own ({@link Companions}), and its folder where that
 * was asked for and nothing at all is left in it.
 *
 * What goes with a video is taken from its folder's own list of names, never put together here: "Film #2.mkv" once
 * made up the address of a folder, and all that was in it went (0.161.1, R391).
 */
public final class DeleteRun
{
    /** "Season 2", "S02", "Series 2 (2019)", "Specials": the folder around one is its show's. */
    private static final Pattern SEASON_FOLDER =
        Pattern.compile("(?i)(season|series|s)[ ._-]*\\d{1,4}(\\W.*)?|specials?");

    /** What became of the files. */
    public static final class Outcome
    {
        private final List<Uri> gone = new ArrayList<>();
        /** Those that weren't there to be deleted: only their places in the library went. */
        private final Map<Uri, DeleteFailure> missing = new LinkedHashMap<>();
        private final Map<Uri, DeleteFailure> kept = new LinkedHashMap<>();
        private String words = "";

        /** Whether a file is still there, or may be. */
        public boolean keptSome()
        {
            return !kept.isEmpty();
        }

        /** Whether this one has left the library, deleted now or gone before. */
        public boolean went(Uri file)
        {
            return gone.contains(file) || missing.containsKey(file);
        }

        /** The one notice at the end: "Deleted", or which file stayed and why. */
        public String words()
        {
            return words;
        }

        private String words(PlaceName places)
        {
            if (!kept.isEmpty())
            {
                Uri first = kept.keySet().iterator().next();
                String more = kept.size() == 1 ? "" : " and " + (kept.size() - 1) + " more";
                String together = same(places, kept);
                return together != null
                    ? name(first) + more + ": " + together
                    : name(first) + ": " + kept.get(first).words(places, first, false) + " " + (kept.size() - 1)
                          + " more couldn't be deleted.";
            }
            if (!gone.isEmpty() || missing.isEmpty())
            {
                return "Deleted";
            }
            String together = same(places, missing);
            return together != null ? together
                                    : "These files were already gone, so they've been removed from your library.";
        }

        /** The words for all of these files when the same is to be said of each, else null. */
        private static String same(PlaceName places, Map<Uri, DeleteFailure> files)
        {
            Set<String> words = new LinkedHashSet<>();
            for (Map.Entry<Uri, DeleteFailure> file : files.entrySet())
            {
                words.add(file.getValue().words(places, file.getKey(), files.size() > 1));
            }
            return words.size() == 1 ? words.iterator().next() : null;
        }
    }

    /** A folder's files and folders by name, as this run found them and changed them. */
    private static final class Listing
    {
        final Uri folder;
        final Map<String, MetaFile2> files = new LinkedHashMap<>();
        final Map<String, MetaFile2> folders = new LinkedHashMap<>();

        Listing(Uri folder)
        {
            this.folder = folder;
        }

        Set<String> videos()
        {
            Set<String> videos = new LinkedHashSet<>(files.keySet());
            videos.removeIf(name -> !FolderBrowser.videoName(name));
            return videos;
        }
    }

    /** The season an episode belonged to. */
    private record Season(long show, String title, int number)
    {
    }

    private final Context context;
    private final boolean emptyFolders;
    private final Outcome outcome = new Outcome();
    /** Null for a folder that couldn't be read. */
    private final Map<Uri, Listing> listings = new HashMap<>();
    /** Servers that couldn't be reached in this run: they aren't kept trying for every file. */
    private final Map<String, DeleteFailure> silent = new HashMap<>();
    /** The folders that something was deleted from. */
    private final Set<Uri> touched = new LinkedHashSet<>();
    private final Map<Season, Set<Uri>> seasons = new LinkedHashMap<>();
    private int companions;
    private int left;
    private int foldersGone;

    private DeleteRun(Context context, boolean emptyFolders)
    {
        this.context = context;
        this.emptyFolders = emptyFolders;
    }

    /**
     * @param emptyFolders whether a folder that these files leave empty goes too
     * @param answer always called, on the main thread, when all is done
     */
    public static void start(Context context, Collection<Uri> files, boolean emptyFolders, Consumer<Outcome> answer)
    {
        DeleteRun run = new DeleteRun(context.getApplicationContext(), emptyFolders);
        List<Uri> these = new ArrayList<>(files);
        new Thread(() -> {
            run.delete(these);
            run.outcome.words = run.outcome.words(new PlaceName(run.context));
            new Handler(Looper.getMainLooper()).post(() -> answer.accept(run.outcome));
        }, "SupernovaDelete").start();
    }

    private void delete(List<Uri> files)
    {
        try
        {
            NetworkInitialization.awaitReady(context);
        }
        catch (IOException unready)
        {
            // Each server is still asked, and says so itself
        }
        for (Uri file : files)
        {
            Diagnostics.event("delete_started", "scheme", file.getScheme());
            DeleteFailure failure;
            try
            {
                failure = delete(file);
            }
            catch (RuntimeException unexpected)
            {
                failure = DeleteFailure.of(unexpected);
            }
            record(file, failure);
        }
        try
        {
            StaleConnections.forgetOtherRecords(context, outcome.gone);
            deleteWhatSeasonsShared();
            deleteEmptyFolders();
        }
        catch (RuntimeException unexpected)
        {
            Diagnostics.error("delete_tidying_failed", unexpected, "reason", "unexpected");
        }
        Diagnostics.event("delete_finished", "files", files.size(), "deleted", outcome.gone.size(), "missing",
                          outcome.missing.size(), "kept", outcome.kept.size(), "companions", companions,
                          "companions_left", left, "folders", foldersGone);
    }

    private void record(Uri file, DeleteFailure failure)
    {
        if (failure == null)
        {
            outcome.gone.add(file);
            Diagnostics.event("delete_done", "scheme", file.getScheme());
        }
        else if (failure.leftTheLibrary())
        {
            outcome.missing.put(file, failure);
            Diagnostics.event("delete_already_gone", "scheme", file.getScheme(), "reason", failure.name());
        }
        else
        {
            outcome.kept.put(file, failure);
            Diagnostics.event("delete_failed", "scheme", file.getScheme(), "reason", failure.name(), "http_status",
                              failure.httpStatus, "failure_class", failure.failureClass);
        }
    }

    /** One video with all that is its own. Null once it has gone, else why it hasn't. */
    private DeleteFailure delete(Uri file)
    {
        if (ConnectionGone.connectionGone(context, file))
        {
            // P4: nobody can say any more whether it is there
            forget(context, file);
            return new DeleteFailure(DeleteFailure.Reason.CONNECTION_REMOVED);
        }
        String scheme = String.valueOf(file.getScheme()).toLowerCase(Locale.ROOT);
        if (Arrays.asList("upnp", "http", "https").contains(scheme))
        {
            return new DeleteFailure(DeleteFailure.Reason.NEVER);
        }
        String drive = PlaceName.drive(file);
        if (drive != null && !new File(drive).exists())
        {
            // Pulled out, its files with it: none of them has gone
            return new DeleteFailure(DeleteFailure.Reason.NETWORK);
        }
        String server = scheme + "://" + file.getAuthority();
        if (silent.containsKey(server))
        {
            return silent.get(server);
        }
        Listing beside = listing(FileUtils.getParentUrl(file));
        Season season = season(file);
        DeleteFailure failure = deleteAlone(file, beside != null && beside.files.containsKey(name(file)));
        if (failure == null || failure.reason == DeleteFailure.Reason.GONE)
        {
            forget(context, file);
        }
        if (failure == null && beside != null)
        {
            try
            {
                deleteCompanions(file, beside, season);
            }
            catch (RuntimeException unexpected)
            {
                // The video has gone, whatever becomes of what lay beside it
                Diagnostics.error("delete_tidying_failed", unexpected, "reason", "companions");
            }
        }
        else if (failure != null && failure.reason == DeleteFailure.Reason.NETWORK && !FileUtils.isLocal(file))
        {
            silent.put(server, failure);
        }
        return failure;
    }

    /** @param seen whether its folder has just shown it: whether it is there needn't be asked again */
    private DeleteFailure deleteAlone(Uri file, boolean seen)
    {
        DeleteFailure failure = seen ? null : lookFor(file);
        if (failure != null)
        {
            return failure;
        }
        failure = order(file);
        if (failure == null || failure.reason != DeleteFailure.Reason.NETWORK)
        {
            return failure;
        }
        // The line dropped. Perhaps only the answer was lost, so look before saying that it's still there
        failure = lookFor(file);
        failure = failure == null ? order(file) : failure;
        return failure != null && failure.reason == DeleteFailure.Reason.GONE ? null : failure;
    }

    /** Null when it's there, or when its connection looks by itself before it deletes. */
    private static DeleteFailure lookFor(Uri file)
    {
        String scheme = String.valueOf(file.getScheme()).toLowerCase(Locale.ROOT);
        if (scheme.startsWith("webdav") || scheme.equals("content"))
        {
            return null;
        }
        try
        {
            boolean there = MetaFileFactoryWithUpnp.getMetaFileForUrl(file) != null;
            return there ? null : new DeleteFailure(DeleteFailure.Reason.GONE);
        }
        catch (Exception failure)
        {
            return DeleteFailure.of(failure);
        }
    }

    private DeleteFailure order(Uri file)
    {
        try
        {
            FileEditor editor = FileEditorFactory.getFileEditorForUrl(file, context);
            if (!editor.delete())
            {
                return new DeleteFailure(FileUtils.isLocal(file) ? DeleteFailure.Reason.SAID_NO
                                                                 : DeleteFailure.Reason.REFUSED);
            }
            boolean absent = editor instanceof WebdavFileEditor && ((WebdavFileEditor) editor).wasAlreadyAbsent();
            return absent ? new DeleteFailure(DeleteFailure.Reason.GONE) : null;
        }
        catch (Exception failure)
        {
            return DeleteFailure.of(failure);
        }
    }

    /**
     * Takes a file that has gone out of the library, at once: a page that asks again in the same moment doesn't find
     * it any more. The file itself isn't touched. Not for the main thread.
     */
    public static void forget(Context context, Uri file)
    {
        String[] path = {VideoUtils.getMediaLibCompatibleFilepathFromUri(file)};
        ContentResolver library = context.getContentResolver();
        try
        {
            if ("file".equals(file.getScheme()))
            {
                // Android's own library first: ours is filled from it
                new LocalStorageFileEditor(file, context).deleteFromDatabase(file);
                library.delete(VideoStoreInternal.FILES_IMPORT, "_data=?", path);
                askAndroidAgain(context, path[0]);
            }
            library.delete(VideoStoreInternal.FILES_SCANNED, "_data=?", path);
        }
        catch (RuntimeException unavailable)
        {
            Diagnostics.error("delete_forget_failed", unavailable, "reason", "library_record_kept");
        }
    }

    /** An import that was already running may have read the file just before it went. */
    @SuppressWarnings("deprecation")
    private static void askAndroidAgain(Context context, String path)
    {
        Intent scan = new Intent(Intent.ACTION_MEDIA_SCANNER_SCAN_FILE, Uri.parse(path));
        context.sendBroadcast(scan.setPackage(context.getPackageName()));
    }

    private void deleteCompanions(Uri file, Listing beside, Season season)
    {
        String video = name(file);
        beside.files.remove(video);
        touched.add(beside.folder);
        if (season != null)
        {
            seasons.computeIfAbsent(season, none -> new LinkedHashSet<>()).add(beside.folder);
        }
        Set<String> others = beside.videos();
        take(beside, Companions.beside(video, beside.files.keySet(), others));
        for (MetaFile2 folder : beside.folders.values())
        {
            Listing subtitles = Companions.subtitleFolder(folder.getName()) ? listing(folder.getUri()) : null;
            if (subtitles != null)
            {
                take(subtitles, Companions.inSubtitleFolder(video, subtitles.files.keySet(), others));
            }
        }
        Listing own = ownFolderFor(beside.folder);
        if (own != null)
        {
            take(own, Companions.beside(video, own.files.keySet(), others));
        }
    }

    /** Without access to all files, the descriptions of this device's films lie in a folder of Supernova's own. */
    private Listing ownFolderFor(Uri folder)
    {
        Uri own = FileUtils.relocateNfoAppPublicDir(folder);
        return own.equals(folder) || !new File(own.getPath()).isDirectory() ? null : listing(own);
    }

    private void take(Listing folder, Collection<String> names)
    {
        for (String name : names)
        {
            MetaFile2 file = folder.files.get(name);
            boolean gone = false;
            try
            {
                gone = file != null && file.isFile() && file.getFileEditorInstance(context).delete();
            }
            catch (Exception refused)
            {
                // The video has gone; what is left of it beside its place does no harm
            }
            if (gone)
            {
                folder.files.remove(name);
                touched.add(folder.folder);
                companions++;
            }
            else
            {
                left++;
            }
        }
    }

    private Season season(Uri file)
    {
        String path = VideoUtils.getMediaLibCompatibleFilepathFromUri(file);
        try (Cursor row = LibraryRows.file(path).read(context))
        {
            if (row == null || !row.moveToFirst())
            {
                return null;
            }
            long show = row.getLong(row.getColumnIndexOrThrow(VideoColumns.SCRAPER_SHOW_ID));
            String title = row.getString(row.getColumnIndexOrThrow(VideoColumns.SCRAPER_TITLE));
            int number = row.getInt(row.getColumnIndexOrThrow(VideoColumns.SCRAPER_E_SEASON));
            return show <= 0 || title == null ? null : new Season(show, title, number);
        }
    }

    /** "Write .nfo files" also leaves a season's poster and a show's description beside the episodes. */
    private void deleteWhatSeasonsShared()
    {
        for (Map.Entry<Season, Set<Uri>> each : seasons.entrySet())
        {
            Season season = each.getKey();
            if (!nothingLeft(season.show(), season.number()))
            {
                continue;
            }
            Set<String> names = new LinkedHashSet<>();
            names.add(NfoParser.getCustomSeasonPosterName(season.title(), season.number()));
            if (nothingLeft(season.show(), -1))
            {
                names.add(NfoParser.getCustomShowNfoName(season.title()));
                names.add(NfoParser.getCustomShowPosterName(season.title()));
                names.add(NfoParser.getCustomShowBackdropName(season.title()));
            }
            for (Uri folder : each.getValue())
            {
                for (Listing listing : Arrays.asList(listing(folder), ownFolderFor(folder)))
                {
                    if (listing != null)
                    {
                        Set<String> there = new LinkedHashSet<>(names);
                        there.retainAll(listing.files.keySet());
                        take(listing, there);
                    }
                }
            }
        }
    }

    /** Whether the library has no episode of the season left (or of the show, -1). When it can't say: no. */
    private boolean nothingLeft(long show, int season)
    {
        try (Cursor files = LibraryRows.everyFile(show, season).read(context))
        {
            return files != null && files.getCount() == 0;
        }
    }

    private void deleteEmptyFolders()
    {
        if (!emptyFolders)
        {
            return;
        }
        EmptyFolders library = new EmptyFolders(context);
        List<Uri> innermostFirst = new ArrayList<>(touched);
        innermostFirst.sort(Comparator.comparingInt((Uri folder) -> folder.getPathSegments().size()).reversed());
        for (Uri folder : innermostFirst)
        {
            if (deletedEmpty(library, folder) && SEASON_FOLDER.matcher(name(folder)).matches())
            {
                deletedEmpty(library, FileUtils.getParentUrl(folder));
            }
        }
    }

    private boolean deletedEmpty(EmptyFolders library, Uri folder)
    {
        if (folder == null || !library.mayGo(folder))
        {
            return false;
        }
        Listing now = read(folder);
        if (now == null || !now.files.isEmpty() || !now.folders.isEmpty())
        {
            return false;
        }
        boolean gone = false;
        try
        {
            gone = FileEditorFactory.getFileEditorForUrl(folder, context).deleteEmptyFolder();
        }
        catch (Exception refused)
        {
            // It stays, empty
        }
        foldersGone += gone ? 1 : 0;
        return gone;
    }

    private Listing listing(Uri folder)
    {
        if (folder != null && !listings.containsKey(folder))
        {
            listings.put(folder, read(folder));
        }
        return listings.get(folder);
    }

    private Listing read(Uri folder)
    {
        try
        {
            List<MetaFile2> all = RawListerFactoryWithUpnp.getRawListerForUrl(folder).getFileList();
            if (all == null)
            {
                return null;
            }
            Listing listing = new Listing(folder);
            for (MetaFile2 each : all)
            {
                (each.isDirectory() ? listing.folders : listing.files).put(each.getName(), each);
            }
            return listing;
        }
        catch (Exception unread)
        {
            return null;
        }
    }

    /** The name as its folder lists it, whatever signs are in it. */
    private static String name(Uri file)
    {
        return String.valueOf(FileUtils.wholeAddress(file).getLastPathSegment());
    }
}
