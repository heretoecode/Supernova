package com.archos.mediacenter.video.leanback;

import android.app.Activity;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.Lifecycle;
import java.lang.ref.WeakReference;

/**
 * The page that has the screen, for what is told when work in the background ends: by then it may be another than the
 * one it was asked for on.
 */
public final class PageInFront
{
    private static WeakReference<FragmentActivity> last = new WeakReference<>(null);

    private PageInFront()
    {
    }

    /** From every page as it comes to the front. */
    public static void arrived(FragmentActivity page)
    {
        last = new WeakReference<>(page);
        UndoNotice.arrived(page);
        LibraryMadeAnew.arrived(page);
    }

    /** Null while a film plays, and while another app has the screen. */
    public static Activity now()
    {
        FragmentActivity page = last.get();
        boolean inFront = page != null && !page.isFinishing()
            && page.getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED);
        return inFront ? page : null;
    }
}
