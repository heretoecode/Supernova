package com.archos.mediacenter.video.leanback.settings;

import android.app.Dialog;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.utils.trakt.Trakt;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.LossWarning;
import com.archos.mediacenter.video.leanback.ViewingHistory;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Library › Clear viewing history (SETTINGS.md, round 3; `settings-v3/tv/08`): here, and on Trakt when asked. */
final class HistoryClearing
{
    static final String HERE = "clear.here";
    static final String ON_TRAKT = "clear.trakt";
    /** Asks Trakt; true when everything there is gone. Tests answer for it. */
    static Predicate<Context> trakt = app -> new Trakt(app).clearWatchedHistory().status == Trakt.Status.SUCCESS;

    private HistoryClearing()
    {
    }

    static Dialog ask(Context context)
    {
        List<LossWarning.Place> places = new ArrayList<>();
        places.add(new LossWarning.Place(HERE, "On this device", "Supernova's own history", true));
        if (SettingsTraktPage.signedIn(PreferenceManager.getDefaultSharedPreferences(context)))
        {
            places.add(new LossWarning.Place(ON_TRAKT, "On Trakt too", "Also removes your watched history on Trakt",
                                             false));
        }
        Context app = context.getApplicationContext();
        return LossWarning.show(context, "Clear viewing history?",
                                "Where you stopped and what you have watched are forgotten. Your library and files are"
                                    + " kept.",
                                places, "Clear", from -> {
                                    if (from[0])
                                    {
                                        ViewingHistory.clear(app, () -> say(app, "Viewing history cleared"));
                                    }
                                    if (from.length > 1 && from[1])
                                    {
                                        clearOnTrakt(app);
                                    }
                                });
    }

    private static void clearOnTrakt(Context app)
    {
        new Thread(() -> {
            boolean done = trakt.test(app);
            Diagnostics.event("trakt_history_cleared", "result", done ? "done" : "stopped");
            new Handler(Looper.getMainLooper()).post(
                () -> say(app, done ? "Watched history cleared on Trakt"
                                    : "Trakt didn't answer, so some history may be left there. Try again later."));
        }, "TraktHistoryClear").start();
    }

    private static void say(Context app, String words)
    {
        Toast.makeText(app, words, Toast.LENGTH_LONG).show();
    }
}
