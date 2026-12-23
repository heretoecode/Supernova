package com.archos.mediacenter.video.leanback.details;

import android.content.Context;

import com.archos.mediacenter.video.leanback.UndoNotice;
import com.archos.mediacenter.video.leanback.people.GuestNotice;
import com.archos.mediacenter.video.transfers.FollowedSeries;
import com.archos.mediacenter.video.transfers.NewEpisodes;
import com.archos.mediacenter.video.transfers.Transfers;

import java.util.List;

/**
 * "Bring new episodes to this device" in a series' More menu, first under Files & Media (TRANSFERS.md,
 * `transfers-v6/tv/07`). It follows the series, so new episodes come from whichever connection has them.
 */
public final class SeriesCopies
{
    static final String BRING = "Bring new episodes to this device\nEach new episode is copied and checked";
    static final String STOP = "Stop bringing new episodes";

    private SeriesCopies()
    {
    }

    /** Adds the row; a series its information service doesn't know can't be followed. */
    static void addTo(List<String> labels, List<String> icons, List<Runnable> commands, Context context, long online,
                      String name, String picture)
    {
        if (online <= 0)
        {
            return;
        }
        boolean on = Transfers.of(context).follows(online);
        labels.add(on ? STOP : BRING);
        icons.add("download");
        // R329: Guest changes nothing, and a series copied here takes room on the device.
        commands.add(GuestNotice.guard(context, on ? () -> stop(context, online)
                                                   : () -> bring(context, online, name, picture)));
    }

    private static void bring(Context context, long online, String name, String picture)
    {
        NewEpisodes.start(context, online, name, picture);
        UndoNotice.started(context, "download", "New episodes of " + name + " will be copied to this device",
                           "Follow them in Files › Transfers.", () -> Transfers.of(context).stopFollowing(online));
    }

    private static void stop(Context context, long online)
    {
        FollowedSeries stopped = Transfers.of(context).stopFollowing(online);
        if (stopped != null)
        {
            stoppedNotice(context, stopped);
        }
    }

    /** Also what Files › Transfers says when it is stopped there. */
    public static void stoppedNotice(Context context, FollowedSeries stopped)
    {
        UndoNotice.started(context, "tv", "New episodes of " + stopped.name + " stay where they are",
                           "Episodes already copied stay on this device.",
                           () -> Transfers.of(context).follow(stopped));
    }
}
