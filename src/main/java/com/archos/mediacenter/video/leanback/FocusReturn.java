package com.archos.mediacenter.video.leanback;

import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;

import com.archos.mediacenter.video.diagnostics.Diagnostics;

import java.util.ArrayList;
import java.util.List;

/**
 * #337: where the remote goes as a panel closes. To what opened it; drawn anew, to the new one; and when that has gone
 * (a title removed, a folder forgotten), to the row that took its place, or the last one. Never to the top bar, and
 * never to the page's first row because its rows happen to share a name.
 */
final class FocusReturn
{
    private final Object tag;
    private final int id;
    private final Rect at = new Rect();
    private final boolean fromBar;

    FocusReturn(View opener)
    {
        tag = opener == null ? null : opener.getTag();
        id = opener == null ? View.NO_ID : opener.getId();
        fromBar = opener != null && Diagnostics.inTopBarOrTabs(opener);
        if (opener != null)
        {
            place(opener, at);
        }
    }

    static boolean usable(View view)
    {
        return view != null && view.isAttachedToWindow() && view.isShown() && view.isFocusable() && view.isEnabled();
    }

    private static void place(View view, Rect into)
    {
        int[] corner = new int[2];
        view.getLocationInWindow(corner);
        into.set(corner[0], corner[1], corner[0] + view.getWidth(), corner[1] + view.getHeight());
    }

    /** What the remote returns to when its opener has gone; null when the page has nothing to press. */
    View instead(View root)
    {
        List<View> named = new ArrayList<>();
        named(root, named);
        if (named.size() == 1)
        {
            return named.get(0);
        }
        View here = root.findFocus();
        if (usable(here) && here != root && (inItsPlace(here) || justDrawn(here)))
        {
            return here;
        }
        View nearest = null;
        for (View candidate : root.getFocusables(View.FOCUS_FORWARD))
        {
            boolean may = usable(candidate) && !Diagnostics.inTopBarOrTabs(candidate) && candidate != root;
            if (may && (nearest == null || away(candidate) < away(nearest)))
            {
                nearest = candidate;
            }
        }
        return nearest;
    }

    /** Not laid out yet: the page has just drawn itself anew and put the remote there itself. */
    private boolean justDrawn(View here)
    {
        return here.getHeight() == 0 && !Diagnostics.inTopBarOrTabs(here);
    }

    private void named(View view, List<View> found)
    {
        boolean same = tag != null ? tag.equals(view.getTag()) : id != View.NO_ID && id == view.getId();
        if (same && usable(view))
        {
            found.add(view);
        }
        for (int i = 0; view instanceof ViewGroup && i < ((ViewGroup) view).getChildCount(); i++)
        {
            named(((ViewGroup) view).getChildAt(i), found);
        }
    }

    /** Rows are told apart by their height on the page first. */
    private long away(View view)
    {
        Rect there = new Rect();
        place(view, there);
        return 10L * Math.abs(there.centerY() - at.centerY()) + Math.abs(there.centerX() - at.centerX());
    }

    /** Where the opener was, or the row right beside it. */
    boolean inItsPlace(View landed)
    {
        if (landed == null || !fromBar && Diagnostics.inTopBarOrTabs(landed))
        {
            return false;
        }
        Rect there = new Rect();
        place(landed, there);
        return Math.abs(there.centerY() - at.centerY()) <= 3 * Math.max(at.height(), there.height()) / 2;
    }

    /** The same control, or the same one drawn anew. */
    boolean same(View opener, View landed)
    {
        return landed != null
            && (landed == opener || tag != null && tag.equals(landed.getTag()) && inItsPlace(landed)
                || tag == null && id != View.NO_ID && id == landed.getId());
    }
}
