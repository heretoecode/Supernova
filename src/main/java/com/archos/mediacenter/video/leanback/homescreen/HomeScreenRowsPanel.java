package com.archos.mediacenter.video.leanback.homescreen;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;

import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.FloatingPanel;
import com.archos.mediacenter.video.leanback.PreviewHomeRows;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.leanback.homescreen.HomeScreenRows.Choice;
import com.archos.mediacenter.video.leanback.homescreen.HomeScreenStore.There;

import java.util.HashSet;
import java.util.Set;

/**
 * Settings › Library › Shield Home Screen › Rows on the home screen (`home-screen-rows-v1/tv/02`, `03`): one switch per
 * Home row in Home's order. Turned on, Android asks its own question once ({@link HomeScreenAsk}); with a no the
 * switch goes off again.
 */
public final class HomeScreenRowsPanel
{
    static final String TITLE = "Rows on the home screen";
    static final String NOTE = "In Home’s order. Android asks once for each new row.";
    private static final int WIDTH_DP = 380;
    private static final int UNDER_NOTE_DP = 7;

    private final Activity page;
    private final SharedPreferences prefs;
    private final Runnable changed;
    private final Handler main = new Handler(Looper.getMainLooper());
    private FloatingPanel panel;
    private HomeScreenAsk ask;

    private HomeScreenRowsPanel(Activity page, Runnable changed)
    {
        this.page = page;
        this.changed = changed;
        prefs = HomeScreen.prefs(page);
    }

    /** @param changed called as a row is turned on or off, for the count beside the setting */
    public static void show(Activity page, Runnable changed)
    {
        HomeScreenRowsPanel made = new HomeScreenRowsPanel(page, changed);
        made.look(null);
    }

    /** The switch above it. Off, all of it goes; on again, Android wants to be asked again about every chosen row. */
    public static void turned(Activity page, boolean on, Runnable changed)
    {
        if (on)
        {
            HomeScreenAsk.again(page, changed);
        }
        else
        {
            HomeScreen.settingChanged(page);
        }
    }

    /** "2 rows", for the setting's own line. */
    public static String count(Context context)
    {
        return HomeScreenRows.count(context);
    }

    /** Which rows are really there is asked of Android first: one can be taken off on the Shield itself. */
    private void look(String focus)
    {
        HomeScreen.answer(() -> {
            Set<String> unseen = new HashSet<>();
            try
            {
                for (There row : new HomeScreenStore(page.getApplicationContext()).rows().values())
                {
                    if (!row.seen)
                    {
                        unseen.add(row.row);
                    }
                }
            }
            catch (RuntimeException noHomeScreen)
            {
                Diagnostics.error("home_screen_unread", noHomeScreen);
            }
            main.post(() -> {
                if (!page.isFinishing() && !page.isDestroyed())
                {
                    build(unseen, focus);
                }
            });
        });
    }

    private void build(Set<String> unseen, String focus)
    {
        panel = new FloatingPanel(page, TITLE);
        panel.fixedWidth(WIDTH_DP);
        panel.dimPage();
        panel.words("home.screen.rows.title", TITLE, 15, Color.WHITE, 9);
        View note = panel.words("home.screen.rows.note", NOTE, 11, SupernovaStyle.TEXT_SECONDARY, 5);
        ((ViewGroup.MarginLayoutParams) note.getLayoutParams()).bottomMargin =
            SupernovaStyle.dp(page, UNDER_NOTE_DP);
        Set<String> wanted = HomeScreen.rows(prefs);
        for (Choice choice : HomeScreenRows.of(page, PreviewHomeRows.toRead(page)))
        {
            boolean on = wanted.contains(choice.id) && !unseen.contains(choice.id);
            panel.toggle(tag(choice), choice.icon, choice.name, choice.second, on, yes -> turn(choice, yes));
        }
        ask = new HomeScreenAsk(page, panel.body, this::told);
        View row = focus == null ? null : panel.body.findViewWithTag(focus);
        panel.show(row);
    }

    static String tag(Choice choice)
    {
        return "home.screen.row:" + choice.id;
    }

    private void turn(Choice choice, boolean on)
    {
        HomeScreen.choose(prefs, choice.id, on);
        changed.run();
        if (!on)
        {
            HomeScreen.settingChanged(page);
            return;
        }
        ask.about(choice);
    }

    private void told(Choice choice, boolean yes)
    {
        if (yes)
        {
            HomeScreen.settingChanged(page);
            return;
        }
        HomeScreen.choose(prefs, choice.id, false);
        changed.run();
        HomeScreenAsk.refused(page, choice);
        if (panel.body.isAttachedToWindow())
        {
            panel.dismiss();
            look(tag(choice));
        }
    }
}
