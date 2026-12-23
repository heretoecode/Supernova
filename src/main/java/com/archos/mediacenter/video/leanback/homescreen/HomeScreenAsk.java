package com.archos.mediacenter.video.leanback.homescreen;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewTreeObserver;

import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;
import androidx.tvprovider.media.tv.TvContractCompat;

import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PreviewHomeRows;
import com.archos.mediacenter.video.leanback.PreviewNotice;
import com.archos.mediacenter.video.leanback.homescreen.HomeScreenRows.Choice;
import com.archos.mediacenter.video.leanback.homescreen.HomeScreenStore.There;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Android's own question before a row may be on the home screen (HOME_SCREEN_ROWS.md, `03`), in Android's own words
 * and look. The answer is read from the row itself once Supernova is in front again: Android marks it as shown.
 */
final class HomeScreenAsk
{
    private static final int ASK = 16103;
    /** Android answers for some rows without a word, and then nothing of Supernova's ever loses the remote. */
    private static final long UNASKED_MS = 1500;

    private final Activity page;
    private final Context app;
    private final View watched;
    private final BiConsumer<Choice, Boolean> answer;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ViewTreeObserver.OnWindowFocusChangeListener back = this::windowFocus;
    private Choice asking;

    /** @param watched something in the window that has the remote while the question is asked */
    HomeScreenAsk(Activity page, View watched, BiConsumer<Choice, Boolean> answer)
    {
        this.page = page;
        this.watched = watched;
        this.answer = answer;
        app = page.getApplicationContext();
        watched.getViewTreeObserver().addOnWindowFocusChangeListener(back);
    }

    private void windowFocus(boolean focused)
    {
        if (focused)
        {
            answered();
        }
    }

    /** Nothing more to ask: the window needn't tell this any more (a page's window lives on, a panel's doesn't). */
    private void done()
    {
        watched.getViewTreeObserver().removeOnWindowFocusChangeListener(back);
    }

    void about(Choice choice)
    {
        HomeScreen.asking = choice.id;
        HomeScreen.answer(() -> {
            There row = made(choice);
            main.post(() -> ask(choice, row));
        });
    }

    private There made(Choice choice)
    {
        try
        {
            HomeScreenStore store = new HomeScreenStore(app);
            Map<String, There> rows = store.rows();
            There row = rows.get(choice.id);
            return row != null ? row
                : store.add(choice.id, HomeScreenUpdate.NAME + choice.name, HomeScreenUpdate.supernova(app));
        }
        catch (RuntimeException refused)
        {
            Diagnostics.error("home_screen_row_failed", refused);
            return null;
        }
    }

    private void ask(Choice choice, There row)
    {
        asking = choice;
        if (row == null || row.seen)
        {
            answered();
            return;
        }
        try
        {
            page.startActivityForResult(new Intent(TvContractCompat.ACTION_REQUEST_CHANNEL_BROWSABLE)
                                            .putExtra(TvContractCompat.EXTRA_CHANNEL_ID, row.id), ASK);
            main.postDelayed(this::unasked, UNASKED_MS);
        }
        catch (ActivityNotFoundException | SecurityException noQuestion)
        {
            answered();
        }
    }

    /** While this page is paused the question is still on its way, however long a busy box takes over it. */
    private void unasked()
    {
        if (asking == null || page.isDestroyed())
        {
            return;
        }
        boolean paused = page instanceof LifecycleOwner
            && !((LifecycleOwner) page).getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED);
        if (paused || !watched.hasWindowFocus())
        {
            main.postDelayed(this::unasked, UNASKED_MS);
            return;
        }
        answered();
    }

    private void answered()
    {
        Choice choice = asking;
        if (choice == null)
        {
            return;
        }
        asking = null;
        HomeScreen.answer(() -> {
            boolean yes = seen(choice);
            HomeScreen.asking = null;
            Diagnostics.event("home_screen_row_asked", "row", HomeScreenUpdate.kind(choice), "allowed", yes);
            main.post(() -> answer.accept(choice, yes));
        });
    }

    /** With a no, the row goes again. */
    private boolean seen(Choice choice)
    {
        try
        {
            HomeScreenStore store = new HomeScreenStore(app);
            There row = store.rows().get(choice.id);
            if (row != null && !row.seen)
            {
                store.remove(row);
            }
            return row != null && row.seen;
        }
        catch (RuntimeException refused)
        {
            Diagnostics.error("home_screen_row_failed", refused);
            return false;
        }
    }

    static void refused(Activity page, Choice choice)
    {
        PreviewNotice.show(page, choice.name + " isn’t on the home screen · Android needs a yes", false);
    }

    /** Supernova is on the home screen again: Android is asked about each chosen row, one after the other. */
    static void again(Activity page, Runnable answered)
    {
        Deque<Choice> left = new ArrayDeque<>();
        List<Choice> all = HomeScreenRows.of(page, PreviewHomeRows.toRead(page));
        for (Choice choice : all)
        {
            if (HomeScreen.rows(HomeScreen.prefs(page)).contains(choice.id))
            {
                left.add(choice);
            }
        }
        HomeScreenAsk[] ask = {null};
        ask[0] = new HomeScreenAsk(page, page.getWindow().getDecorView(), (choice, yes) -> {
            if (!yes)
            {
                HomeScreen.choose(HomeScreen.prefs(page), choice.id, false);
                refused(page, choice);
            }
            answered.run();
            next(page, ask[0], left);
        });
        next(page, ask[0], left);
    }

    private static void next(Activity page, HomeScreenAsk ask, Deque<Choice> left)
    {
        Choice choice = left.poll();
        if (choice == null)
        {
            ask.done();
            HomeScreen.settingChanged(page);
            return;
        }
        ask.about(choice);
    }
}
