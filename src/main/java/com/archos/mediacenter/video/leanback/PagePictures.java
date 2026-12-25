package com.archos.mediacenter.video.leanback;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.os.Debug;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.player.PlayerActivity;

import java.util.ArrayList;
import java.util.List;

/**
 * The pictures of pages nobody sees (#284, check 8). Home, a library page, Details and a season can stand behind one
 * another, and each held all its artwork: some 30 MB a page. The page on screen and the one Back leads to keep theirs;
 * those further back let go of them, and load them again as soon as they are the next one behind, so none is ever seen
 * without. What pages leave behind is also cleared up at a quiet moment instead of whenever Android gets round to it.
 */
public final class PagePictures implements Application.ActivityLifecycleCallbacks
{
    private static final int MB = 1024 * 1024;
    /** Nothing is cleared up before the app itself uses this much; a page may take 450 MB with all that is around it. */
    static final long CLEAR_FROM = 220L * MB;
    /** Nobody has gone anywhere for this long. */
    private static final long QUIET_MS = 4000;
    /** A video is well under way: its start is never slowed. */
    private static final long PLAYING_MS = 20_000;
    private static final long AGAIN_MS = 60_000;

    private final Handler main = new Handler(Looper.getMainLooper());
    /** The open pages, the first one opened first. */
    private final List<Activity> pages = new ArrayList<>();
    private final Runnable clearUp = this::clearUp;
    private long clearedAt = -AGAIN_MS;

    private PagePictures()
    {
    }

    public static void install(Application app)
    {
        app.registerActivityLifecycleCallbacks(new PagePictures());
    }

    /** How this view gets its picture back; null when it has none. */
    public static void again(ImageView view, Runnable load)
    {
        view.setTag(R.id.picture_again, load);
    }

    private void settle()
    {
        for (int page = 0; page < pages.size(); page++)
        {
            boolean near = page >= pages.size() - 2;
            View window = pages.get(page).getWindow().peekDecorView();
            if (window != null)
            {
                each(window, near);
            }
        }
        main.removeCallbacks(clearUp);
        main.postDelayed(clearUp, front() instanceof PlayerActivity ? PLAYING_MS : QUIET_MS);
    }

    private Activity front()
    {
        return pages.isEmpty() ? null : pages.get(pages.size() - 1);
    }

    private static void each(View view, boolean wanted)
    {
        if (view instanceof ImageView && view.getTag(R.id.picture_again) instanceof Runnable)
        {
            ImageView picture = (ImageView) view;
            if (!wanted && picture.getDrawable() != null)
            {
                picture.setImageDrawable(null);
                picture.setTag(R.id.picture_away, true);
            }
            else if (wanted && picture.getTag(R.id.picture_away) != null)
            {
                picture.setTag(R.id.picture_away, null);
                if (picture.getDrawable() == null)
                {
                    ((Runnable) picture.getTag(R.id.picture_again)).run();
                }
            }
        }
        if (view instanceof ViewGroup)
        {
            ViewGroup group = (ViewGroup) view;
            for (int child = 0; child < group.getChildCount(); child++)
            {
                each(group.getChildAt(child), wanted);
            }
        }
    }

    static long used()
    {
        Runtime app = Runtime.getRuntime();
        return app.totalMemory() - app.freeMemory() + Debug.getNativeHeapAllocatedSize();
    }

    /** At most once a minute. */
    private void clearUp()
    {
        long now = SystemClock.elapsedRealtime();
        long before = used();
        if (before < CLEAR_FROM || now - clearedAt < AGAIN_MS)
        {
            return;
        }
        clearedAt = now;
        Thread worker = new Thread(() -> {
            Runtime.getRuntime().gc();
            Diagnostics.event("memory_cleared", "before_mb", before / MB, "after_mb", used() / MB);
        }, "SupernovaClearUp");
        worker.setPriority(Thread.MIN_PRIORITY);
        worker.start();
    }

    @Override
    public void onActivityCreated(Activity page, Bundle state)
    {
        pages.add(page);
    }

    @Override
    public void onActivityStarted(Activity page)
    {
        // Come back to over the heads of others, as the top bar does: it is the one on screen from now on.
        if (front() != page)
        {
            pages.remove(page);
            pages.add(page);
        }
        if (page instanceof PlayerActivity)
        {
            CustomApplication.releaseArtwork();
        }
        settle();
    }

    @Override
    public void onActivityResumed(Activity page)
    {
    }

    @Override
    public void onActivityPaused(Activity page)
    {
    }

    @Override
    public void onActivityStopped(Activity page)
    {
        settle();
    }

    @Override
    public void onActivitySaveInstanceState(Activity page, Bundle state)
    {
    }

    @Override
    public void onActivityDestroyed(Activity page)
    {
        pages.remove(page);
        settle();
    }
}
