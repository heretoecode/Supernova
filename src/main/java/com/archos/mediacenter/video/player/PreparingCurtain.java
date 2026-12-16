package com.archos.mediacenter.video.player;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.archos.mediacenter.video.diagnostics.Diagnostics;

/**
 * R55 (owner, 11 Dec: after OK on a Continue Watching card the screen was empty for about 1.8 s before Preparing
 * playback appeared): Preparing playback is shown at once on OK, over the page that was pressed, while the player
 * starts. The player then draws the same screen from the same parts (see {@link PlaybackHandOff}), so the change from
 * this curtain to the player is not seen. The curtain goes when the page underneath stops, or after 10 s.
 */
public final class PreparingCurtain
{
    static final long LONGEST_MS = 10000;

    private PreparingCurtain()
    {
    }

    /** Raises the curtain over {@code page} for the play {@code intent}; nothing if the page can't take it. */
    public static void raise(Activity page, Intent intent)
    {
        if (page == null || page.isFinishing() || intent == null)
            return;
        if (!(page.getWindow().getDecorView() instanceof ViewGroup))
            return;
        ViewGroup decor = (ViewGroup) page.getWindow().getDecorView();
        PreviewPlaybackLoading curtain = new PreviewPlaybackLoading(page, intent, true);
        curtain.setTag("semantic:preparing.curtain");
        decor.addView(curtain, new FrameLayout.LayoutParams(-1, -1));
        Diagnostics.event("prepare_curtain", "page", page.getClass().getSimpleName());
        Runnable lower = () -> lower(decor, curtain);
        Handler main = new Handler(Looper.getMainLooper());
        main.postDelayed(lower, LONGEST_MS);
        Application app = page.getApplication();
        app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks()
        {
            @Override
            public void onActivityStopped(Activity activity)
            {
                if (activity != page)
                    return;
                app.unregisterActivityLifecycleCallbacks(this);
                main.removeCallbacks(lower);
                lower(decor, curtain);
            }

            @Override
            public void onActivityDestroyed(Activity activity)
            {
                onActivityStopped(activity);
            }

            @Override
            public void onActivityCreated(Activity activity, Bundle state)
            {
            }

            @Override
            public void onActivityStarted(Activity activity)
            {
            }

            @Override
            public void onActivityResumed(Activity activity)
            {
            }

            @Override
            public void onActivityPaused(Activity activity)
            {
            }

            @Override
            public void onActivitySaveInstanceState(Activity activity, Bundle state)
            {
            }
        });
    }

    private static void lower(ViewGroup decor, View curtain)
    {
        if (curtain.getParent() == decor)
            decor.removeView(curtain);
    }
}
