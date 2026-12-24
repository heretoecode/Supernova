package com.archos.mediacenter.video.transfers;

import android.content.Context;
import android.database.ContentObserver;
import android.database.Cursor;
import android.net.Uri;
import com.archos.mediacenter.video.data.BackgroundWork;
import com.archos.mediacenter.video.leanback.files.PlaceName;
import com.archos.mediaprovider.video.VideoStore;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * "Bring new episodes to this device" (TRANSFERS.md, frame 07): whenever the library learns of an episode of a
 * followed series that wasn't there before, on any connection, it is queued. It follows the series, not a folder, and
 * goes by the library's own list, so it works the same whichever way the episode was found.
 */
public final class NewEpisodes extends ContentObserver
{
    /** A scan writes many rows in a row: looked at once, when it has been quiet for a moment. */
    private static final long QUIET_MS = 10_000;

    /** One episode's file, as the library lists it. */
    record Listed(long id, String address, int season, int episode, String picture)
    {
        boolean here()
        {
            return address.startsWith("/") || address.startsWith("file:");
        }
    }

    private final Context context;
    private final Transfers queue;
    private final ScheduledExecutorService clock;
    private ScheduledFuture<?> look;
    private boolean watching;

    NewEpisodes(Context context, Transfers queue, ScheduledExecutorService clock)
    {
        super(null);
        this.context = context;
        this.queue = queue;
        this.clock = clock;
    }

    /** Watches the library while at least one series is followed. */
    synchronized void watch(boolean wanted)
    {
        if (wanted == watching)
        {
            return;
        }
        watching = wanted;
        if (wanted)
        {
            context.getContentResolver().registerContentObserver(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, true,
                                                                 this);
            onChange(false);
        }
        else
        {
            context.getContentResolver().unregisterContentObserver(this);
        }
    }

    @Override public synchronized void onChange(boolean self)
    {
        if (look != null)
        {
            look.cancel(false);
        }
        look = clock.schedule(this::look, QUIET_MS, TimeUnit.MILLISECONDS);
    }

    void look()
    {
        for (FollowedSeries series : queue.followed())
        {
            for (Listed file : wanted(series, episodes(context, series.online)))
            {
                String key = FollowedSeries.key(file.season, file.episode);
                queue.add(copy(series, file));
                queue.brought(series.online, key, "S" + file.season + " E" + file.episode);
            }
        }
    }

    private Transfer copy(FollowedSeries series, Listed file)
    {
        Uri address = Uri.parse(file.address);
        return new Transfer(UUID.randomUUID().toString(), file.address,
            NewCopy.title(series.name, file.season, file.episode), PlaceName.of(context, address), true,
            TransferRules.episodeFolder(series.name, file.season),
            TransferRules.fileName(String.valueOf(address.getLastPathSegment())), file.id, file.picture, true,
            System.currentTimeMillis());
    }

    /** The files to bring: episodes not known yet, one file each, and none that this device has already. Pure. */
    static List<Listed> wanted(FollowedSeries series, List<Listed> files)
    {
        Map<String, Listed> one = new LinkedHashMap<>();
        for (Listed file : files)
        {
            String key = FollowedSeries.key(file.season, file.episode);
            if (!series.known.contains(key) && (!one.containsKey(key) || file.here()))
            {
                one.put(key, file);
            }
        }
        List<Listed> wanted = new ArrayList<>();
        for (Listed file : one.values())
        {
            if (!file.here() && NewCopy.canCopy(Uri.parse(file.address)))
            {
                wanted.add(file);
            }
        }
        return wanted;
    }

    /** Switches it on for a series ({@code online}: its number at its information service). */
    public static void start(Context context, long online, String name, String picture)
    {
        Context app = context.getApplicationContext();
        BackgroundWork.run(() -> Transfers.of(app).follow(begin(app, online, name, picture)));
    }

    /** The series as it is now: what is listed already is not new. */
    static FollowedSeries begin(Context context, long online, String name, String picture)
    {
        FollowedSeries series = new FollowedSeries(online, name, picture);
        for (Listed file : episodes(context, online))
        {
            series.known.add(FollowedSeries.key(file.season, file.episode));
        }
        return series;
    }

    static List<Listed> episodes(Context context, long online)
    {
        List<Listed> found = new ArrayList<>();
        String[] columns = {VideoStore.Video.VideoColumns._ID, VideoStore.MediaColumns.DATA,
                            VideoStore.Video.VideoColumns.SCRAPER_E_SEASON,
                            VideoStore.Video.VideoColumns.SCRAPER_E_EPISODE,
                            VideoStore.Video.VideoColumns.SCRAPER_E_PICTURE};
        try (Cursor rows = context.getContentResolver().query(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, columns,
                 VideoStore.Video.VideoColumns.SCRAPER_S_ONLINE_ID + "=?", new String[] {String.valueOf(online)},
                 VideoStore.Video.VideoColumns._ID))
        {
            while (rows != null && rows.moveToNext())
            {
                String address = rows.getString(1);
                if (address != null && rows.getInt(3) > 0)
                {
                    found.add(new Listed(rows.getLong(0), address, rows.getInt(2), rows.getInt(3),
                                         picture(rows.getString(4))));
                }
            }
        }
        return found;
    }

    private static String picture(String file)
    {
        return file == null || file.isEmpty() ? "" : Uri.fromFile(new java.io.File(file)).toString();
    }
}
