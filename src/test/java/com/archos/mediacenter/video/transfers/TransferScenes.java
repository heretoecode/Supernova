package com.archos.mediacenter.video.transfers;

import android.content.Context;

import org.robolectric.util.ReflectionHelpers;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** The queue standing still, holding what the approved Transfers frames show: for the pages' tests. */
public final class TransferScenes
{
    private static final long MB = 1_000_000L;

    private TransferScenes()
    {
    }

    /** Nothing it is asked to do later is ever done, so a scene stays as it was set. */
    private static final class Still extends ScheduledThreadPoolExecutor
    {
        Still()
        {
            super(1);
        }

        @Override public void execute(Runnable work)
        {
        }

        @Override public ScheduledFuture<?> schedule(Runnable work, long delay, TimeUnit unit)
        {
            return null;
        }

        @Override public <V> ScheduledFuture<V> schedule(Callable<V> work, long delay, TimeUnit unit)
        {
            return null;
        }
    }

    /** The app's queue from here on, empty. */
    public static Transfers empty(Context context, File folder)
    {
        ScheduledExecutorService clock = new Still();
        Transfers queue = new Transfers(new TransferStore(new File(folder, "kept")), new TransferSettings(context),
                                        new FakeWorld(), clock);
        Transfers.use(queue);
        return queue;
    }

    public static void none()
    {
        Transfers.use(null);
    }

    /** `transfers-v6/tv/03`: one of everything, at {@code now}. */
    public static Transfers frame(Context context, File folder, long now)
    {
        Transfers queue = empty(context, folder);
        Transfer dune = put(queue, "dune", "Dune: Part Two", "Seedbox", false, 62_000 * MB);
        dune.state = Transfer.State.NEEDS_OK;
        dune.leaves = 31_000 * MB;
        Transfer five = put(queue, "five", "Marshals · S1 E5", "Put.io", true, 2_100 * MB);
        five.state = Transfer.State.COPYING;
        five.done = 1_410 * MB;
        five.slowed = true;
        put(queue, "conclave", "Conclave", "Backup #1", false, 4_200 * MB).hold = Transfer.Hold.TURN;
        Transfer six = new Transfer("six", "smb://nas/films/six.mkv", "Marshals · S1 E6", "Put.io", true, "", "six.mkv",
                                    -1, "", true, 4);
        six.size = 2_200 * MB;
        ReflectionHelpers.<List<Transfer>>getField(queue, "queue").add(six);
        Transfer older = put(queue, "tidelands", "Tidelands · S1 E2", "Put.io", true, 1_800 * MB);
        finish(older, now - 19 * 3600_000L);
        Transfer newer = put(queue, "salt", "The Salt Road", "Seedbox", false, 14_800 * MB);
        finish(newer, now - 38 * 60_000L);
        FollowedSeries marshals = new FollowedSeries(77, "Marshals", "");
        marshals.last = "S1 E6";
        marshals.lastAt = now - 3600_000L;
        ReflectionHelpers.<List<FollowedSeries>>getField(queue, "followed").add(marshals);
        return queue;
    }

    private static void finish(Transfer copy, long when)
    {
        copy.state = Transfer.State.FINISHED;
        copy.done = copy.size;
        copy.finished = when;
        copy.file = "/storage/emulated/0/Movies/" + copy.name;
    }

    /** Puts one more in the queue as it is, without setting anything going. */
    public static Transfer put(Transfers queue, String id, String title, String place, boolean episode, long size)
    {
        List<Transfer> held = ReflectionHelpers.getField(queue, "queue");
        Transfer copy = new Transfer(id, "smb://nas/films/" + id + ".mkv", title, place, episode, "", id + ".mkv", -1,
                                     "", false, held.size());
        copy.size = size;
        copy.root = "/storage/emulated/0/" + (episode ? "TV Shows" : "Movies");
        held.add(copy);
        return copy;
    }

    /** The copy itself, to move a scene on; {@link #tell} makes the page look. */
    public static Transfer held(Transfers queue, String id)
    {
        for (Transfer copy : ReflectionHelpers.<List<Transfer>>getField(queue, "queue"))
        {
            if (copy.id.equals(id))
            {
                return copy;
            }
        }
        return null;
    }

    /** Its network file is still there. */
    public static void onItsConnection(Transfers queue, Transfer copy)
    {
        ReflectionHelpers.<FakeWorld>getField(queue, "world").put(copy.source, 1);
    }

    public static void remove(Transfers queue, String id)
    {
        ReflectionHelpers.<List<Transfer>>getField(queue, "queue").remove(held(queue, id));
    }

    public static void tell(Transfers queue)
    {
        for (Runnable listener : new ArrayList<>(ReflectionHelpers.<List<Runnable>>getField(queue, "listeners")))
        {
            listener.run();
        }
    }

    /** As if this copy were running, boosted: Play has to ask. */
    public static void boosting(Transfers queue, String id)
    {
        Transfer copy = held(queue, id);
        copy.state = Transfer.State.COPYING;
        copy.boosted = true;
        ReflectionHelpers.<java.util.Map<String, CopyRun>>getField(queue, "running")
            .put(id, new CopyRun(queue, copy, null, new FakeWorld()));
    }

    /** Whether copies are held back for as long as this is watched. */
    public static boolean slowed(Transfers queue)
    {
        return ReflectionHelpers.getField(queue, "slowForThisWatch");
    }

    public static void watching(Transfers queue, boolean watching)
    {
        ReflectionHelpers.<FakeWorld>getField(queue, "world").watching = watching;
    }
}
