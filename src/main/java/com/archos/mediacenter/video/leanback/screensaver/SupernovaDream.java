package com.archos.mediacenter.video.leanback.screensaver;

import android.content.SharedPreferences;
import android.os.SystemClock;
import android.service.dreams.DreamService;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.screensaver.Screensaver.Order;
import com.archos.mediacenter.video.leanback.screensaver.Screensaver.Title;

import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Android's screensaver service: it shows {@link ScreensaverView} while the TV is idle. Any key ends it, which Android
 * does by itself for a screensaver that takes no keys of its own.
 */
public class SupernovaDream extends DreamService
{
    private ScreensaverView view;
    private ExecutorService worker;
    private long startedAt;
    private boolean dreaming;

    @Override
    public void onAttachedToWindow()
    {
        super.onAttachedToWindow();
        setInteractive(false);
        setFullscreen(true);
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
        view = new ScreensaverView(this, Screensaver.words(prefs), Screensaver.everyMs(prefs));
        setContentView(view);
    }

    @Override
    public void onDreamingStarted()
    {
        super.onDreamingStarted();
        dreaming = true;
        startedAt = SystemClock.elapsedRealtime();
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(this);
        String shows = Screensaver.shows(prefs);
        worker = Executors.newSingleThreadExecutor(task -> new Thread(task, "SupernovaScreensaver"));
        worker.execute(() -> {
            List<Title> titles = Screensaver.titles(getApplicationContext(), shows);
            Diagnostics.event("screensaver_started", "shows", shows, "every_s", Screensaver.everyMs(prefs) / 1000,
                              "words", Screensaver.words(prefs), "titles", titles.size());
            ScreensaverView into = view;
            if (into != null)
            {
                into.post(() -> begin(titles));
            }
        });
    }

    private void begin(List<Title> titles)
    {
        if (dreaming && view != null)
        {
            view.start(new Order(titles, new Random()));
        }
    }

    @Override
    public void onDreamingStopped()
    {
        end();
        super.onDreamingStopped();
    }

    @Override
    public void onDetachedFromWindow()
    {
        end();
        view = null;
        super.onDetachedFromWindow();
    }

    /** Once, however Android ends it. */
    private void end()
    {
        if (!dreaming)
        {
            return;
        }
        dreaming = false;
        worker.shutdownNow();
        view.stop();
        Diagnostics.event("screensaver_ended", "minutes", (SystemClock.elapsedRealtime() - startedAt) / 60000,
                          "pictures", view.shown, "missed", view.missed);
    }
}
