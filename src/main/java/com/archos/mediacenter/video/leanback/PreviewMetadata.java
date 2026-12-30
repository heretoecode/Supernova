package com.archos.mediacenter.video.leanback;

import android.content.ContentProviderOperation;
import android.content.Context;
import android.content.OperationApplicationException;
import android.os.Handler;
import android.os.Looper;
import android.os.RemoteException;
import android.os.SystemClock;
import android.text.TextUtils;

import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.info.VideoInfoCommonClass;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.details.PreviewMediaInfo;
import com.archos.mediacenter.video.utils.PlaybackWriteHold;
import com.archos.mediacenter.video.utils.SubtitleDiscovery;
import com.archos.mediacenter.video.utils.VideoMetadata;
import com.archos.mediaprovider.video.VideoStore;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Looks into the library's files in the background, one at a time, through NOVA's own reader (never a second scanner):
 * resolution, codecs, dynamic range. What the library's database doesn't keep of it stands in {@link MeasuredFiles}.
 *
 * <p>R383: what is found is written down for many files together. Each file's own notice made the pages read the whole
 * library again and draw themselves anew, for as long as a new library was being looked into.
 */
final class PreviewMetadata
{
    private static final long PAUSE_MS = 250;
    /** So many files are written down together, or as many as were found in the time below. */
    static final int TOGETHER = 25;
    static final long TOGETHER_MS = TimeUnit.MINUTES.toMillis(1);
    private static final ExecutorService worker =
        Executors.newSingleThreadExecutor(task -> new Thread(task, "SupernovaMetadata"));
    private static final ScheduledExecutorService queue =
        Executors.newSingleThreadScheduledExecutor(task -> new Thread(task, "SupernovaTechnicalQueue"));

    // What follows belongs to the queue's own thread.
    /** The files still to be looked into, by their number, the most wanted first. */
    private static final Map<Long, Entry> jobs = new LinkedHashMap<>();
    /** The next turn, when one is booked. */
    private static ScheduledFuture<?> next;
    /** A file is being looked into. */
    private static boolean looking;
    /** Looked into, and not yet written down. */
    private static final Map<Entry, ContentProviderOperation> found = new LinkedHashMap<>();
    private static long foundSince;
    private static boolean tidied;
    /** How many files have been looked into since the app began. The main thread's. */
    private static int looks;

    static int looks()
    {
        return looks;
    }

    private PreviewMetadata()
    {
    }

    /** The library as it was read last: which of its files have yet to be looked into, those on this page first. */
    static void library(Context context, Snapshot snapshot, int tab)
    {
        Context app = context.getApplicationContext();
        queue.execute(() -> {
            if (!tidied)
            {
                tidied = true;
                MeasuredFiles.tidy(app);
            }
            jobs.clear();
            jobs.putAll(waiting(snapshot, tab));
            found.keySet().forEach(file -> jobs.remove(number(file)));
            if (!looking)
            {
                book(app, 0);
            }
        });
    }

    /**
     * These files' tracks are wanted on a page: those looked into before {@link TrackFacts} were kept are looked into
     * once more, ahead of the rest.
     */
    static void tracks(Context context, List<Entry> files)
    {
        Context app = context.getApplicationContext();
        queue.execute(() -> {
            Map<Long, Entry> first = new LinkedHashMap<>();
            for (Entry file : files)
            {
                if (file.tracks == null && ((Video) file.media).isIndexed() && !found.containsKey(file))
                {
                    first.put(number(file), file);
                }
            }
            if (first.isEmpty() || jobs.keySet().containsAll(first.keySet()))
            {
                return;
            }
            jobs.forEach(first::putIfAbsent);
            jobs.clear();
            jobs.putAll(first);
            if (!looking)
            {
                book(app, 0);
            }
        });
    }

    /** The files nobody has looked into yet: Home's first, then this page's, then every copy of everything. Pure. */
    static Map<Long, Entry> waiting(Snapshot snapshot, int tab)
    {
        Map<Long, Entry> waiting = new LinkedHashMap<>();
        for (List<Entry> list : Arrays.asList(snapshot.continuingMovies, snapshot.continuingShows,
                                              snapshot.recent.subList(0, Math.min(30, snapshot.recent.size())),
                                              tab == 2 ? snapshot.episodes : snapshot.movies, snapshot.movies,
                                              snapshot.episodes, snapshot.unmatched, snapshot.technical))
        {
            for (Entry file : list)
            {
                if (!file.measured && file.media instanceof Video && ((Video) file.media).isIndexed())
                {
                    waiting.putIfAbsent(number(file), file);
                }
            }
        }
        return waiting;
    }

    private static long number(Entry file)
    {
        return ((Video) file.media).getId();
    }

    private static void book(Context app, long wait)
    {
        if (next != null)
        {
            next.cancel(false);
        }
        next = queue.schedule(() -> turn(app), wait, TimeUnit.MILLISECONDS);
    }

    private static void turn(Context app)
    {
        next = null;
        if (looking)
        {
            return;
        }
        if (jobs.isEmpty())
        {
            writeDown(app);
            return;
        }
        // R383: like the look-ups at TMDB (R97), this waits while the remote is in use and while a video plays: it
        // reads from the same drive or server.
        long busy = PreviewEnrichmentQueue.backgroundWait(RemoteIdle.waitFor(), PlaybackWriteHold.playing());
        if (busy > 0)
        {
            book(app, busy);
            return;
        }
        long now = System.currentTimeMillis();
        long soonest = MeasuredFiles.AGAIN_MOST_MS;
        for (Iterator<Entry> files = jobs.values().iterator(); files.hasNext();)
        {
            Entry file = files.next();
            long wait = pause(app, file, now);
            if (wait <= 0)
            {
                files.remove();
                looking = true;
                worker.execute(() -> look(app, file));
                return;
            }
            soonest = Math.min(soonest, wait);
        }
        writeDown(app);
        book(app, Math.max(PAUSE_MS, soonest));
    }

    private static void writeDown(Context app)
    {
        if (found.isEmpty())
        {
            return;
        }
        List<Entry> files = new ArrayList<>(found.keySet());
        ArrayList<ContentProviderOperation> library = new ArrayList<>(found.values());
        found.clear();
        try
        {
            app.getContentResolver().applyBatch(VideoStore.AUTHORITY, library);
            MeasuredFiles.found(app, files);
        }
        catch (OperationApplicationException | RemoteException | RuntimeException failure)
        {
            // They are looked into again another time.
            Diagnostics.error("list_metadata_unavailable", failure);
        }
    }

    /** How long a file waits yet: one that couldn't be read for its time, one whose drive or server is away. */
    static long pause(Context app, Entry file, long now)
    {
        long wait = file.measureAgainAt - now;
        if (wait > 0 && wait <= MeasuredFiles.AGAIN_MOST_MS)
        {
            return wait;
        }
        return LibraryHealth.state(app, (Video) file.media) == LibraryHealth.State.AVAILABLE ? 0
                                                                                             : MeasuredFiles.AGAIN_MS;
    }

    /** The worker's part: one file. */
    private static void look(Context app, Entry file)
    {
        // The library may have been read before this file's last look was written down.
        MeasuredFiles.onto(app, List.of(file));
        boolean known = file.measured && file.tracks != null || pause(app, file, System.currentTimeMillis()) > 0;
        VideoMetadata facts = known ? null : read(app, file);
        Entry shown = facts == null ? null : inMemory(file);
        new Handler(Looper.getMainLooper()).post(() -> {
            if (facts != null)
            {
                apply(file, facts);
            }
            if (shown != null)
            {
                apply(shown, facts);
            }
            if (facts != null)
            {
                looks++;
            }
            queue.execute(() -> looked(app, file, facts, known ? 0 : PAUSE_MS));
        });
    }

    /** One file has been looked into; the next follows after a short pause. */
    private static void looked(Context app, Entry file, VideoMetadata facts, long pause)
    {
        looking = false;
        long now = SystemClock.elapsedRealtime();
        if (complete(facts))
        {
            foundSince = found.isEmpty() ? now : foundSince;
            found.put(file, facts.saving(((Video) file.media).getFilePath()));
            jobs.remove(number(file));
        }
        else if (!file.measured)
        {
            jobs.putIfAbsent(number(file), file);
        }
        if (found.size() >= TOGETHER || !found.isEmpty() && now - foundSince >= TOGETHER_MS)
        {
            writeDown(app);
        }
        book(app, pause);
    }

    private static boolean complete(VideoMetadata facts)
    {
        return facts != null && facts.getVideoTrack() != null && facts.getVideoWidth() > 0;
    }

    private static VideoMetadata read(Context app, Entry file)
    {
        Video video = (Video) file.media;
        VideoMetadata result = null;
        String operation = Diagnostics.operation("technical_metadata");
        long started = SystemClock.elapsedRealtime();
        try
        {
            result = VideoInfoCommonClass.retrieveMetadata(video, app);
            if (complete(result))
            {
                SubtitleDiscovery.recordLocal(app, video, result);
            }
        }
        catch (Exception | LinkageError failure)
        {
            Diagnostics.error("list_metadata_unavailable", failure);
        }
        if (!complete(result))
        {
            MeasuredFiles.failed(app, file, System.currentTimeMillis());
        }
        Diagnostics.event("technical_metadata_result", "operation_id", operation, "media_id", video.getId(),
                          "complete", complete(result));
        Diagnostics.finishOperation(operation, "technical_metadata", started);
        return result;
    }

    /** The same file in the library as it is now, when that has been read again since; else null. */
    private static Entry inMemory(Entry file)
    {
        Snapshot library = PreviewLibraryLoader.memoryCache();
        if (library == null)
        {
            return null;
        }
        for (Entry entry : library.technical)
        {
            if (entry.media instanceof Video && number(entry) == number(file))
            {
                return entry == file || entry.bytes != file.bytes || entry.modified != file.modified ? null : entry;
            }
        }
        return null;
    }

    private static void apply(Entry entry, VideoMetadata metadata)
    {
        ((Video) entry.media).setMetadata(metadata);
        VideoMetadata.VideoTrack track = metadata.getVideoTrack();
        if (track != null)
        {
            entry.codec = PreviewMediaInfo.format(track.format);
            entry.bitrate = 1000L * Math.max(0, track.bitRate);
            MeasuredFiles.onto(entry, track.dynamicRange(), track.dolbyVisionProfile, track.dolbyVisionCompatibility);
        }
        entry.tracks = TrackFacts.of(metadata).intern();
        int width = metadata.getVideoWidth();
        int height = metadata.getVideoHeight();
        if (width > 0 && height > 0)
        {
            entry.resolution = width >= 3840 || height >= 2160 ? "4K"
                : width >= 1728 || height >= 1040              ? "1080p"
                : width >= 1200 || height >= 720               ? "720p"
                                                               : "SD";
        }
        Set<String> audio = new LinkedHashSet<>();
        for (int i = 0; i < metadata.getAudioTrackNb(); i++)
        {
            VideoMetadata.AudioTrack sound = metadata.getAudioTrack(i);
            if (sound != null && sound.format != null)
            {
                audio.add(sound.format + (sound.channels == null ? "" : " · " + sound.channels));
            }
        }
        if (!audio.isEmpty())
        {
            entry.audio = TextUtils.join(" · ", audio);
        }
    }
}
