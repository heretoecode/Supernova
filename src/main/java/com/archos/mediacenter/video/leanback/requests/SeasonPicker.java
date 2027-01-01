package com.archos.mediacenter.video.leanback.requests;

import android.app.Activity;
import android.graphics.Color;
import android.view.View;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.FloatingPanel;
import com.archos.mediacenter.video.leanback.PreviewNotice;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.requests.EveryMinute;
import com.archos.mediacenter.video.requests.MediaServer;
import com.archos.mediacenter.video.requests.SeerrTitle;
import com.archos.mediacenter.video.requests.SeerrTitle.Season;
import com.archos.mediacenter.video.requests.SeerrUser;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * #364: which seasons to ask for (DISCOVER_REQUEST.md, `tv/04`): All seasons, then each, the ones that are out ticked;
 * who asks; Request 2 seasons · Cancel. A season asked for already says so and can't be ticked.
 */
final class SeasonPicker
{
    private static final int WIDTH_DP = 380;

    private final Activity activity;
    private final SeerrTitle show;
    private final Runnable changed;
    private final FloatingPanel panel;
    private final TreeSet<Integer> chosen = new TreeSet<>();
    private final Map<Integer, View> rows = new LinkedHashMap<>();
    private final View everything;
    private final TextView user;
    private final TextView request;
    /** All seasons, and new ones as they come out. */
    private boolean all;

    private SeasonPicker(Activity activity, SeerrTitle show, Runnable changed)
    {
        this.activity = activity;
        this.show = show;
        this.changed = changed;
        panel = new FloatingPanel(activity, "Request");
        panel.fixedWidth(WIDTH_DP);
        panel.dimPage();
        panel.words("request.title", "Request " + show.name, 18, Color.WHITE, 9).setMaxLines(2);
        panel.words("request.line", "Sent to Seerr, which passes it to Sonarr. It appears in your library by itself.",
                    12, SupernovaStyle.TEXT_SECONDARY, 5);
        panel.heading("Seasons");
        everything = panel.choice("request.all", "checkbox checked", "All seasons", "And new seasons as they come out",
                                  false, this::everything);
        LocalDate today = LocalDate.now();
        for (Season season : show.seasons)
        {
            View row = panel.choice("request.season." + season.number, "tv", "Season " + season.number, line(season),
                                    false, () -> toggle(season.number));
            if (!season.free())
            {
                FloatingPanel.still(row);
                FloatingPanel.quiet(row);
                continue;
            }
            rows.put(season.number, row);
            if (season.out(today))
            {
                chosen.add(season.number);
            }
        }
        panel.line();
        user = panel.opener("request.as", "person", "Request as", MediaServer.SEERR.requestAsName(activity),
                            this::users);
        View foot = panel.foot("request.foot", new String[] {"Request", "Cancel"}, new String[] {"check", "close"},
                               which -> {
                                   if (which == 0)
                                   {
                                       send();
                                   }
                                   else
                                   {
                                       panel.dismiss();
                                   }
                               });
        request = (TextView) foot;
        ticks();
    }

    static void show(Activity activity, SeerrTitle show, Runnable changed)
    {
        SeasonPicker picker = new SeasonPicker(activity, show, changed);
        picker.panel.show(picker.everything);
    }

    /** "8 episodes · 2021", and how it stands once somebody asked for it. */
    private static String line(Season season)
    {
        List<String> words = new ArrayList<>();
        if (season.episodes > 0)
        {
            words.add(season.episodes == 1 ? "1 episode" : season.episodes + " episodes");
        }
        if (season.aired == null || season.aired.isAfter(LocalDate.now()))
        {
            words.add("Not out yet");
        }
        else
        {
            words.add(String.valueOf(season.aired.getYear()));
        }
        if (!season.free())
        {
            words.add(season.words());
        }
        return String.join(" · ", words);
    }

    private void everything()
    {
        all = !all;
        chosen.clear();
        if (all)
        {
            chosen.addAll(rows.keySet());
        }
        ticks();
    }

    private void toggle(int season)
    {
        all = false;
        if (!chosen.remove(season))
        {
            chosen.add(season);
        }
        ticks();
    }

    private void ticks()
    {
        FloatingPanel.tick(everything, all);
        for (Map.Entry<Integer, View> row : rows.entrySet())
        {
            FloatingPanel.tick(row.getValue(), chosen.contains(row.getKey()));
        }
        request.setText(words(all, chosen.size()));
    }

    /** The button says what it will ask for. */
    static String words(boolean all, int seasons)
    {
        return all ? "Request all seasons" : seasons == 0 ? "Choose a season"
            : seasons == 1 ? "Request 1 season" : "Request " + seasons + " seasons";
    }

    private void send()
    {
        if (chosen.isEmpty() && !all)
        {
            return;
        }
        panel.dismiss();
        Requesting.seasons(activity, show, all ? null : new ArrayList<>(chosen), changed);
    }

    private void users()
    {
        EveryMinute.once(() -> SeerrUser.all(activity.getApplicationContext()), found -> {
            if (!panel.isShowing())
            {
                return;
            }
            if (found == null)
            {
                PreviewNotice.show(activity, "Seerr didn't say who its users are", true);
                return;
            }
            RequestAs.choose(activity, (View) user.getParent(), found,
                             () -> user.setText(MediaServer.SEERR.requestAsName(activity)));
        });
    }
}
