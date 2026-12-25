package com.archos.mediacenter.video.transfers;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.SystemClock;
import com.archos.mediaprovider.ArchosMediaIntent;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.files.MatchRepair;
import com.archos.mediacenter.video.people.UserSwitch;
import com.archos.mediaprovider.video.VideoStore;
import com.archos.mediaprovider.video.VideoStoreImportService;
import com.archos.mediascraper.BaseTags;

import java.io.File;

/**
 * Makes a finished copy the same title as the file it came from (TRANSFERS.md, "the copy is the same title"): the
 * library lists it at once, and its match, its place and its watched mark carry over, so nothing shows twice.
 */
final class CopiedTitle
{
    /** How long the library is given to list the new file before the queue moves on and looks again later. */
    private static final long WAIT_MS = 30_000;

    /** What the library knows of a file that belongs to the title, not to the file. */
    private static final String[] CARRIED = {
        VideoStore.Video.VideoColumns.BOOKMARK,
        VideoStore.Video.VideoColumns.ARCHOS_BOOKMARK,
        VideoStore.Video.VideoColumns.ARCHOS_LAST_TIME_PLAYED,
        VideoStore.Video.VideoColumns.ARCHOS_PLAYER_PARAMS,
        VideoStore.Video.VideoColumns.ARCHOS_PLAYER_SUBTITLE_DELAY,
        VideoStore.Video.VideoColumns.ARCHOS_TRAKT_SEEN,
        VideoStore.Video.VideoColumns.ARCHOS_TRAKT_LIBRARY,
        VideoStore.Video.VideoColumns.ARCHOS_TRAKT_RESUME
    };

    private CopiedTitle()
    {
    }

    static Surroundings.Listed adopt(Context context, Transfer transfer, File copy)
    {
        long listed = waitFor(context, copy);
        if (listed < 0)
        {
            return Surroundings.Listed.NOT_YET;
        }
        return carry(context, transfer, listed) ? Surroundings.Listed.MATCHED : Surroundings.Listed.UNMATCHED;
    }

    private static long waitFor(Context context, File copy)
    {
        long id = row(context, copy.getPath());
        if (id >= 0)
        {
            return id;
        }
        VideoStore.requestIndexing(Uri.fromFile(copy), context);
        long until = SystemClock.elapsedRealtime() + WAIT_MS;
        boolean asked = false;
        while (id < 0 && SystemClock.elapsedRealtime() < until)
        {
            SystemClock.sleep(1000);
            if (!asked)
            {
                // Android knows the file by now; the library reads Android's list when asked.
                asked = true;
                importNew(context);
            }
            id = row(context, copy.getPath());
        }
        return id;
    }

    private static void importNew(Context context)
    {
        try
        {
            context.startService(new Intent(context, VideoStoreImportService.class)
                .setAction(ArchosMediaIntent.ACTION_VIDEO_SCANNER_IMPORT_INCR));
        }
        catch (IllegalStateException inTheBackground)
        {
            // The library's own watch on Android's list picks it up.
            Diagnostics.event("transfer_import_left_to_library", "reason",
                              inTheBackground.getClass().getSimpleName());
        }
    }

    private static long row(Context context, String path)
    {
        try (Cursor found = context.getContentResolver().query(VideoStore.Video.Media.EXTERNAL_CONTENT_URI,
                 new String[] {VideoStore.Video.VideoColumns._ID}, VideoStore.MediaColumns.DATA + "=?",
                 new String[] {path}, null))
        {
            return found != null && found.moveToFirst() ? found.getLong(0) : -1;
        }
    }

    /** The same film or episode in the library, both of them there. */
    static boolean same(Context context, Transfer transfer)
    {
        long original = row(context, transfer.source);
        long copy = row(context, transfer.file);
        return original >= 0 && copy >= 0 && matched(context, original)
            && identity(context, original).equals(identity(context, copy));
    }

    private static boolean matched(Context context, long id)
    {
        try (Cursor found = context.getContentResolver().query(VideoStore.Video.Media.EXTERNAL_CONTENT_URI,
                 new String[] {VideoStore.Video.VideoColumns.ARCHOS_MEDIA_SCRAPER_ID},
                 VideoStore.Video.VideoColumns._ID + "=?", new String[] {String.valueOf(id)}, null))
        {
            return found != null && found.moveToFirst() && found.getLong(0) > 0;
        }
    }

    /** The network file was watched after the copy was: the copy goes on from there. */
    static void catchUp(Context context, Transfer transfer)
    {
        long copy = row(context, transfer.file);
        if (copy >= 0 && played(context, transfer.source) > played(context, transfer.file))
        {
            carry(context, transfer, copy);
        }
    }

    private static long played(Context context, String path)
    {
        try (Cursor found = context.getContentResolver().query(VideoStore.Video.Media.EXTERNAL_CONTENT_URI,
                 new String[] {VideoStore.Video.VideoColumns.ARCHOS_LAST_TIME_PLAYED},
                 VideoStore.MediaColumns.DATA + "=?", new String[] {path}, null))
        {
            return found != null && found.moveToFirst() ? found.getLong(0) : 0;
        }
    }

    /**
     * True when the copy now has the match of the file it came from: the network file, or itself in the folder it
     * was in before, where its owner may have watched some more of it since.
     */
    static boolean carry(Context context, Transfer transfer, long copy)
    {
        long here = transfer.before.isEmpty() ? -1 : row(context, transfer.before);
        String from = here >= 0 ? transfer.before : transfer.source;
        long original = here >= 0 ? here : row(context, from);
        if (original < 0)
        {
            return false;
        }
        String[] columns = new String[CARRIED.length + 2];
        System.arraycopy(CARRIED, 0, columns, 0, CARRIED.length);
        columns[CARRIED.length] = VideoStore.Video.VideoColumns.ARCHOS_MEDIA_SCRAPER_ID;
        columns[CARRIED.length + 1] = VideoStore.Video.VideoColumns.ARCHOS_MEDIA_SCRAPER_TYPE;
        long match;
        int type;
        ContentValues values = new ContentValues();
        try (Cursor kept = context.getContentResolver().query(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, columns,
                 VideoStore.Video.VideoColumns._ID + "=?", new String[] {String.valueOf(original)}, null))
        {
            if (kept == null || !kept.moveToFirst())
            {
                return false;
            }
            for (int index = 0; index < CARRIED.length; index++)
            {
                if (!kept.isNull(index))
                {
                    values.put(CARRIED[index], kept.getString(index));
                }
            }
            match = kept.getLong(CARRIED.length);
            type = kept.getInt(CARRIED.length + 1);
        }
        if (values.size() > 0)
        {
            context.getContentResolver().update(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, values,
                VideoStore.Video.VideoColumns._ID + "=?", new String[] {String.valueOf(copy)});
        }
        UserSwitch.copied(context, from, transfer.file);
        boolean matched = match > 0 && (type == BaseTags.TV_SHOW || type == BaseTags.MOVIE);
        return matched && match(context, transfer, from, match, type, copy);
    }

    private static boolean match(Context context, Transfer transfer, String from, long match, int type, long copy)
    {
        MatchRepair.Matches matches = MatchRepair.matches(context);
        Uri address = from.startsWith("/") ? Uri.fromFile(new File(from)) : Uri.parse(from);
        Object kept = matches.snapshot(new MatchRepair.Title(-1, address, match, type, transfer.title));
        Uri file = Uri.fromFile(new File(transfer.file));
        return kept != null && matches.restore(new MatchRepair.Title(copy, file, -1, -1, null), kept)
            && identity(context, copy).equals(identity(context, row(context, from)));
    }

    /** What the title is at its information service: the same for both files, or the copy is not the same title. */
    private static String identity(Context context, long id)
    {
        String[] columns = {VideoStore.Video.VideoColumns.SCRAPER_M_ONLINE_ID,
                            VideoStore.Video.VideoColumns.SCRAPER_S_ONLINE_ID,
                            VideoStore.Video.VideoColumns.SCRAPER_E_SEASON,
                            VideoStore.Video.VideoColumns.SCRAPER_E_EPISODE};
        try (Cursor found = context.getContentResolver().query(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, columns,
                 VideoStore.Video.VideoColumns._ID + "=?", new String[] {String.valueOf(id)}, null))
        {
            if (found == null || !found.moveToFirst())
            {
                return "none:" + id;
            }
            return found.getLong(0) + ":" + found.getLong(1) + ":" + found.getInt(2) + ":" + found.getInt(3);
        }
    }
}
