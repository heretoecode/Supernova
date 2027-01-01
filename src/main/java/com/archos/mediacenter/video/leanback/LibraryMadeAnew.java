package com.archos.mediacenter.video.leanback;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediaprovider.video.DamagedLibrary;

/**
 * #398 (R469): the library's database was found damaged, and Android put a new, empty one in its place. The library
 * stood empty until the next start, without a word. It is read again at once, and the viewer is told why, on the page
 * in front or the next one to come. Viewing history has a file of its own and stays.
 */
public final class LibraryMadeAnew
{
    static final String WORDS = "Your library was damaged, so it’s being read again. "
        + "Matches you made by hand will need making again.";
    static final String STORE = "supernova_library_made_anew";
    static final String UNTOLD = "untold";
    /** What was under way when it was found comes to its end first; a second finding in that time is the same one. */
    static final long SETTLES_MS = 3000;
    private static final long SHOWN_MS = 12_000;

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static boolean waiting;

    private LibraryMadeAnew()
    {
    }

    /** From the app's start, in the one process that reads the library. */
    public static void install(Context context)
    {
        Context app = context.getApplicationContext();
        DamagedLibrary.whenFound(() -> found(app));
    }

    private static synchronized void found(Context app)
    {
        if (waiting)
            return;
        waiting = true;
        Diagnostics.event("library_database_damaged", "then", "read again");
        store(app).edit().putBoolean(UNTOLD, true).apply();
        MAIN.postDelayed(() -> readAgain(app), SETTLES_MS);
    }

    private static void readAgain(Context app)
    {
        synchronized (LibraryMadeAnew.class)
        {
            waiting = false;
        }
        PreviewLibraryScan.requestWhole(app);
        Activity page = PageInFront.now();
        if (page != null)
            arrived(page);
    }

    /** From {@link PageInFront}: told once. */
    static void arrived(Activity page)
    {
        SharedPreferences store = store(page);
        if (!store.getBoolean(UNTOLD, false))
            return;
        store.edit().remove(UNTOLD).apply();
        page.getWindow().getDecorView().post(() -> PreviewNotice.show(page, WORDS, false, SHOWN_MS));
    }

    private static SharedPreferences store(Context context)
    {
        return context.getApplicationContext().getSharedPreferences(STORE, Context.MODE_PRIVATE);
    }
}
