package com.archos.mediacenter.video.leanback.files;

import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;

import com.archos.filecorelibrary.MetaFile2;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.player.FileListingOwner;
import com.archos.mediaprovider.video.LibraryCount;
import com.archos.mediaprovider.video.MissingMediaActions;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;
import com.archos.mediaprovider.video.VideoStore;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * RULES §24 "Supernova fixes itself" (owner, 4 Dec 2026): the library repairs itself on the Shield, with no press. At
 * each start (a minute after the app opens), after each scan, and at once when a network title fails to open, each
 * connection's folders are listed and titles stored under a folder that is now empty or gone are relinked to the same
 * file in another folder of the connection (FolderRelink). Then the matcher repair runs (MatchRepair). One worker,
 * never the main thread; at most every ten minutes unless a failed open asks.
 */
public final class SelfRepair
{
    public static final String CARE = "files_library_care";
    static final String CARE_LINE = "self_repair_line";
    private static final String LAST_RUN = "self_repair_last_run";
    private static final long EVERY_MS = 10L * 60 * 1000;
    /** R14: a listing stops here and says so; titles not found are then not counted missing. */
    private static final int MOST_FILES = 100_000;
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "SupernovaSelfRepair");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        return thread;
    });

    /** Item 17 (7–8 Dec reports): Files pages on screen; while any is, self-repair waits (never holds up Files). */
    private static final java.util.concurrent.atomic.AtomicInteger FILES_SHOWN =
        new java.util.concurrent.atomic.AtomicInteger();
    /** The longest self-repair waits for Files before giving this pass up. */
    private static final long LONGEST_WAIT_MS = 15L * 60 * 1000;
    private static final long WAIT_STEP_MS = 250;

    private SelfRepair()
    {
    }

    /** Files came on screen (true) or left it (false). Main thread. */
    public static void filesOnScreen(boolean shown)
    {
        if (shown)
            FILES_SHOWN.incrementAndGet();
        else
            FILES_SHOWN.updateAndGet(count -> Math.max(0, count - 1));
    }

    /** Tests: no Files page counted (an earlier test's page may still be attached). */
    static void forgetFilesPages()
    {
        FILES_SHOWN.set(0);
    }

    /** True while a Files page is on screen. */
    public static boolean filesShown()
    {
        return FILES_SHOWN.get() > 0;
    }

    /**
     * Waits while Files is on screen (worker thread only). False when Files stayed on screen past the longest wait or
     * the worker was interrupted: the pass stops there and runs again later.
     */
    static boolean yieldToFiles()
    {
        long waited = 0;
        while (filesShown())
        {
            if (waited >= LONGEST_WAIT_MS)
                return false;
            try
            {
                Thread.sleep(WAIT_STEP_MS);
            }
            catch (InterruptedException stop)
            {
                Thread.currentThread().interrupt();
                return false;
            }
            waited += WAIT_STEP_MS;
        }
        return true;
    }

    /** At start and after each finished scan: runs unless it ran in the last ten minutes. */
    public static void soon(Context context)
    {
        if (context == null || "robolectric".equals(android.os.Build.FINGERPRINT))
            return;
        Context app = context.getApplicationContext();
        WORKER.execute(() -> {
            SharedPreferences care = app.getSharedPreferences(CARE, Context.MODE_PRIVATE);
            if (System.currentTimeMillis() - care.getLong(LAST_RUN, 0) < EVERY_MS)
                return;
            care.edit().putLong(LAST_RUN, System.currentTimeMillis()).apply();
            if (!yieldToFiles())
                return;
            // R36: records of connections the owner no longer has go first, so nothing below works on them.
            StaleConnections.sweep(app);
            RemovedLogins.settle(app);
            relinkAll(app, null);
            if (yieldToFiles())
                MatchRepair.run(app);
        });
    }

    /**
     * A network title failed to open: its connection is checked now. {@code found} gets the title's new address when
     * it was found again in another folder, or null (on the worker thread).
     */
    public static void afterFailedOpen(Context context, Uri failed, Consumer<Uri> found)
    {
        if (context == null || failed == null || "file".equals(failed.getScheme()))
        {
            found.accept(null);
            return;
        }
        Context app = context.getApplicationContext();
        WORKER.execute(() -> found.accept(relinkAll(app, failed)));
    }

    /**
     * G4: the connection and folder record a stored address belongs to, as short redacted ids (a hash, never the
     * address), or "none" for the folder when it lies under none of the connection's folders. Worker thread only.
     */
    public static String[] recordIds(Context context, Uri file)
    {
        try
        {
            List<Uri> places = LibraryChanges.inLibrary(context);
            String connection = FolderRelink.connection(file);
            Uri folder = FolderRelink.folderOf(FolderRelink.byConnection(places)
                .getOrDefault(connection, new ArrayList<>()), file.toString());
            return new String[] {redacted(connection),
                                 folder == null ? "none" : redacted(ConnectionIdentity.key(folder))};
        }
        catch (RuntimeException unavailable)
        {
            return new String[] {"unknown", "unknown"};
        }
    }

    /** A short stable id for a place: the first eight hex digits of its SHA-256. Pure. */
    static String redacted(String place)
    {
        try
        {
            byte[] digest = java.security.MessageDigest.getInstance("SHA-256")
                .digest(place.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (int index = 0; index < 4; index++)
                hex.append(String.format(java.util.Locale.ROOT, "%02x", digest[index]));
            return hex.toString();
        }
        catch (java.security.NoSuchAlgorithmException impossible)
        {
            return "unknown";
        }
    }

    /** Lists, plans and applies; returns the new address of {@code wanted} when it moved. Worker thread only. */
    static Uri relinkAll(Context context, Uri wanted)
    {
        Uri movedTo = null;
        try
        {
            List<FolderRelink.Stored> rows = new ArrayList<>();
            for (MissingMediaActions.StoredFile file : MissingMediaActions.read(context))
                rows.add(new FolderRelink.Stored(file.id(), file.path(), file.size()));
            Map<String, List<Uri>> connections = FolderRelink.byConnection(LibraryChanges.inLibrary(context));
            String only = wanted == null ? null : FolderRelink.connection(wanted);
            for (Map.Entry<String, List<Uri>> connection : connections.entrySet())
            {
                if (only != null && !only.equals(connection.getKey()))
                    continue;
                Uri moved = repairConnection(context, connection.getValue(), rows, wanted);
                if (moved != null)
                    movedTo = moved;
            }
        }
        catch (Exception unavailable)
        {
            Diagnostics.event("library_self_repair_skipped", "reason", unavailable.getClass().getSimpleName());
        }
        return movedTo;
    }

    private static Uri repairConnection(Context context, List<Uri> folders, List<FolderRelink.Stored> rows,
                                        Uri wanted)
    {
        Map<Uri, List<FolderRelink.Found>> listings = new HashMap<>();
        java.util.Set<Uri> incomplete = new java.util.HashSet<>();
        for (Uri folder : folders)
        {
            boolean[] cut = {false};
            listings.put(folder, listAll(context, folder, cut));
            if (cut[0])
                incomplete.add(folder);
        }
        FolderRelink.Plan plan = FolderRelink.plan(folders, listings, rows, incomplete);
        SharedPreferences health = context.getSharedPreferences(SupernovaLibraryPolicy.HEALTH, 0);
        // R14/P95: a title found where it is stored is not missing, whatever an older mark says.
        int cleared = 0;
        SharedPreferences.Editor stale = health.edit();
        for (Long id : plan.present)
            if (health.contains("media:" + id))
            {
                stale.remove("media:" + id).remove("missing_since:" + id);
                cleared++;
            }
        if (cleared > 0)
            stale.apply();
        if (plan.moves.isEmpty() && plan.missing.isEmpty() && plan.tidy.isEmpty())
        {
            if (cleared > 0)
                Diagnostics.event("library_self_repair", "found_again", 0, "missing", 0, "tidied", 0,
                                  "folders", folders.size(), "stale_marks_cleared", cleared);
            return null;
        }
        Uri movedTo = null;
        int found = 0;
        for (FolderRelink.Move move : plan.moves)
        {
            try
            {
                if (apply(context, move, plan.duplicates.get(move.row().id()), rows))
                {
                    found++;
                    if (wanted != null && ConnectionIdentity.key(wanted).equals(
                            ConnectionIdentity.key(Uri.parse(move.row().path()))))
                        movedTo = move.file();
                }
            }
            catch (Exception notMoved)
            {
                Diagnostics.event("library_relink_failed", "reason", notMoved.getClass().getSimpleName());
            }
        }
        SharedPreferences.Editor marks = health.edit();
        int missing = 0;
        for (FolderRelink.Stored row : plan.missing)
        {
            if (health.contains("media:" + row.id()))
                continue;
            marks.putString("media:" + row.id(), SupernovaLibraryPolicy.canonical(Uri.parse(row.path())))
                .putLong("missing_since:" + row.id(), System.currentTimeMillis());
            missing++;
        }
        marks.apply();
        int tidied = 0;
        for (Uri folder : plan.tidy)
            if (LibraryChanges.apply(context, selection -> selection.remove(folder)))
                tidied++;
        String line = FolderRelink.careLine(FilesPageData.givenName(context, folders.get(0)), tidied, found);
        if (line != null)
            context.getSharedPreferences(CARE, Context.MODE_PRIVATE).edit().putString(CARE_LINE, line)
                .remove(CARE_LINE + "_shown").apply();
        Diagnostics.event("library_self_repair", "found_again", found, "missing", plan.missing.size(),
                          "newly_missing", missing, "tidied", tidied, "folders", folders.size(),
                          "stale_marks_cleared", cleared, "listing_cut_short", incomplete.size());
        if (found > 0 || missing > 0)
        {
            PreviewLibraryLoader.invalidateHistoryCache(context);
            LibraryCount.raise(context);
        }
        return movedTo;
    }

    /** Relinks one title; with a second row already at the new address, the two become one first. */
    private static boolean apply(Context context, FolderRelink.Move move, Long duplicate,
                                 List<FolderRelink.Stored> rows) throws Exception
    {
        FolderRelink.Stored row = move.row();
        MissingMediaActions.StoredFile stored = new MissingMediaActions.StoredFile(row.id(), row.path(), row.size());
        if (duplicate != null)
        {
            FolderRelink.Stored other = null;
            for (FolderRelink.Stored candidate : rows)
                if (candidate.id() == duplicate)
                    other = candidate;
            if (other == null)
                return false;
            MissingMediaActions.StoredFile second =
                new MissingMediaActions.StoredFile(other.id(), other.path(), other.size());
            if (!FolderRelink.keepStored(lastPlayed(context, row.id()), lastPlayed(context, other.id())))
                return MissingMediaActions.remove(context, stored);
            if (!MissingMediaActions.remove(context, second))
                return false;
        }
        return MissingMediaActions.relinkAcrossSources(context, stored, null, move.to(), move.file().toString());
    }

    private static long lastPlayed(Context context, long id)
    {
        try (Cursor cursor = context.getContentResolver().query(VideoStore.Video.Media.EXTERNAL_CONTENT_URI,
                 new String[] {VideoStore.Video.VideoColumns.ARCHOS_LAST_TIME_PLAYED},
                 VideoStore.Video.VideoColumns._ID + "=?", new String[] {String.valueOf(id)}, null))
        {
            return cursor != null && cursor.moveToFirst() && !cursor.isNull(0) ? cursor.getLong(0) : 0;
        }
        catch (RuntimeException unavailable)
        {
            return 0;
        }
    }

    /** Every file under a folder, or null when it can't be listed (never counted as empty). */
    private static List<FolderRelink.Found> listAll(Context context, Uri folder, boolean[] cutShort)
    {
        List<FolderRelink.Found> files = new ArrayList<>();
        ArrayDeque<Uri> waiting = new ArrayDeque<>();
        waiting.add(folder);
        try
        {
            while (!waiting.isEmpty() && files.size() < MOST_FILES)
            {
                // Never while Files is on screen: a listing that had to stop counts as not answered (null).
                if (!yieldToFiles())
                    return null;
                List<MetaFile2> listed = FileListingOwner.directory(context, waiting.remove(), () -> false);
                if (listed == null)
                    return null;
                for (MetaFile2 file : listed)
                {
                    if (file.isDirectory())
                        waiting.add(file.getUri());
                    else if (file.isFile())
                        files.add(new FolderRelink.Found(file.getUri(), file.length()));
                }
            }
            cutShort[0] = !waiting.isEmpty();
            return files;
        }
        catch (Exception unreachable)
        {
            return null;
        }
    }

    /**
     * Library Care's line: shown from the first time Library Care is drawn after the repair, for a day, then
     * forgotten, so it says so once without vanishing at the next redraw. Main thread.
     */
    public static String careLine(Context context)
    {
        SharedPreferences care = context.getSharedPreferences(CARE, Context.MODE_PRIVATE);
        String line = care.getString(CARE_LINE, null);
        if (line == null)
            return null;
        long now = System.currentTimeMillis();
        long shown = care.getLong(CARE_LINE + "_shown", 0);
        if (shown == 0)
        {
            care.edit().putLong(CARE_LINE + "_shown", now).apply();
            return line;
        }
        if (now - shown > 24L * 60 * 60 * 1000)
        {
            care.edit().remove(CARE_LINE).remove(CARE_LINE + "_shown").apply();
            return null;
        }
        return line;
    }
}
