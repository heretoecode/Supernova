package com.archos.mediacenter.video.leanback.requests;

import android.app.Activity;
import android.content.Context;

import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.PreviewNotice;
import com.archos.mediacenter.video.leanback.UndoNotice;
import com.archos.mediacenter.video.requests.EveryMinute;
import com.archos.mediacenter.video.requests.MediaServer;
import com.archos.mediacenter.video.requests.RequestedTitles;
import com.archos.mediacenter.video.requests.Seerr;
import com.archos.mediacenter.video.requests.SeerrTitle;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/**
 * #364: a request from any page (DISCOVER_REQUEST.md, frames `03`–`06`): a film is sent at once, a show after its seasons
 * are chosen; the notice says what was asked for, and its Undo takes the request back.
 */
public final class Requesting
{
    private Requesting()
    {
    }

    /** OK on Request: a film goes at once (or after one more OK, if that is chosen), a show opens its seasons. */
    public static void start(Activity activity, SeerrTitle title, Runnable changed)
    {
        if (title.show())
        {
            SeasonPicker.show(activity, title, changed);
            return;
        }
        asking(activity, title, title.name,
               () -> send(activity, title, title.name,
                          () -> Seerr.request(activity.getApplicationContext(), title.kind, title.id, null), changed));
    }

    /** One season from its own row; the seasons of the picker have been looked at already. */
    public static void season(Activity activity, SeerrTitle show, int season, Runnable changed)
    {
        List<Integer> one = Collections.singletonList(season);
        asking(activity, show, "Season " + season + " of " + show.name, () -> seasons(activity, show, one, changed));
    }

    /** {@code seasons} null: all of them, and new ones as they come out. */
    static void seasons(Activity activity, SeerrTitle show, List<Integer> seasons, Runnable changed)
    {
        Context app = activity.getApplicationContext();
        send(activity, show, seasons == null ? "All seasons" : RequestedTitles.seasonsWords(seasons),
             () -> Seerr.request(app, show.kind, show.id, seasons), changed);
    }

    /** The episodes of a season that aren't here. */
    public static void rest(Activity activity, SeerrTitle show, int season, List<Integer> episodes, Runnable changed)
    {
        Context app = activity.getApplicationContext();
        String what = "the rest of Season " + season;
        asking(activity, show, what + " of " + show.name,
               () -> send(activity, show, what, () -> Seerr.rest(app, show, season, episodes), changed));
    }

    /** "Ask before requesting" (Settings › Services › Seerr). */
    private static void asking(Activity activity, SeerrTitle title, String what, Runnable go)
    {
        if (!MediaServer.SEERR.asksFirst(activity))
        {
            go.run();
            return;
        }
        String as = MediaServer.SEERR.requestAs(activity) == 0
            ? "" : " as " + MediaServer.SEERR.requestAsName(activity);
        PreviewDialog.message(activity, "Request " + what + "?",
                              "It goes to Seerr" + as + ", which passes it to " + server(title) + ".", false,
                              new String[] {"Request", "Cancel"}, 0, which -> {
                                  if (which == 0)
                                  {
                                      go.run();
                                  }
                              });
    }

    static String server(SeerrTitle title)
    {
        return title.show() ? "Sonarr" : "Radarr";
    }

    private static void send(Activity activity, SeerrTitle title, String what, Supplier<Seerr.Sent> request,
                             Runnable changed)
    {
        EveryMinute.once(request, sent -> {
            if (!sent.good())
            {
                told(activity, sent.problem, true);
                changed.run();
                return;
            }
            changed.run();
            if (gone(activity))
            {
                return;
            }
            String server = server(title);
            if (sent.request == 0)
            {
                PreviewNotice.show(activity, server + " is looking for " + what, false);
                return;
            }
            String more = sent.waits ? "It waits for approval in Seerr."
                : "Seerr has passed it to " + server + ". You can carry on watching.";
            UndoNotice.started(activity, "check", "Requested: " + what, more,
                               () -> cancel(activity, Collections.singletonList(sent.request), changed));
        });
    }

    /** Takes requests back in Seerr; what has come already stays where it is. */
    public static void cancel(Activity activity, Collection<Integer> requests, Runnable changed)
    {
        Context app = activity.getApplicationContext();
        EveryMinute.once(() -> String.valueOf(Seerr.cancel(app, requests)), problem -> {
            boolean good = problem.equals("null");
            told(activity, good ? "Request cancelled" : problem, !good);
            changed.run();
        });
    }

    private static void told(Activity activity, String words, boolean error)
    {
        PreviewNotice.show(gone(activity) ? activity.getApplicationContext() : activity, words, error);
    }

    private static boolean gone(Activity activity)
    {
        return activity.isFinishing() || activity.isDestroyed();
    }
}
