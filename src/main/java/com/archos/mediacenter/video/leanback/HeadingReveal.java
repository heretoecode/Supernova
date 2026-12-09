package com.archos.mediacenter.video.leanback;

import android.graphics.Rect;
import com.archos.mediacenter.video.R;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.ScrollView;

/**
 * P109 (owner, 7 Dec; RULES §16): focusing a section's first row always shows its heading. Whatever sits between
 * the row just focused and the selectable row above it (a heading, a gap, a line of facts) is brought back into view
 * with it; with nothing selectable above, the page scrolls right back to its top. Headings stay unfocusable. One
 * piece for every page: call {@link #watch(ScrollView)} once on the page's scroll.
 */
public final class HeadingReveal implements ViewTreeObserver.OnGlobalFocusChangeListener,
    View.OnAttachStateChangeListener
{
    private final ScrollView scroll;

    private HeadingReveal(ScrollView scroll)
    {
        this.scroll = scroll;
    }

    /** Watches focus inside this scroll from now on. Safe to call before or after the scroll is on screen. */
    public static void watch(ScrollView scroll)
    {
        if (scroll.getTag(R.id.heading_reveal) != null)
            return;
        HeadingReveal reveal = new HeadingReveal(scroll);
        scroll.setTag(R.id.heading_reveal, reveal);
        scroll.addOnAttachStateChangeListener(reveal);
        if (scroll.isAttachedToWindow())
            reveal.onViewAttachedToWindow(scroll);
    }

    @Override
    public void onViewAttachedToWindow(View view)
    {
        scroll.getViewTreeObserver().addOnGlobalFocusChangeListener(this);
    }

    @Override
    public void onViewDetachedFromWindow(View view)
    {
        scroll.getViewTreeObserver().removeOnGlobalFocusChangeListener(this);
    }

    @Override
    public void onGlobalFocusChanged(View oldFocus, View newFocus)
    {
        if (newFocus == null || !inside(newFocus))
            return;
        // After the scroll's own move to the row, so this one wins.
        scroll.post(() -> reveal(newFocus));
    }

    private boolean inside(View view)
    {
        for (View v = view; v != null; v = v.getParent() instanceof View ? (View) v.getParent() : null)
        {
            if (v == scroll)
                return view != scroll;
        }
        return false;
    }

    /** Scrolls up so the space above the focused row, back to the selectable row before it, shows too. */
    void reveal(View focused)
    {
        if (!focused.hasFocus() || scroll.getChildCount() == 0)
            return;
        int top = revealTop(scroll, focused);
        if (top < 0 || top >= scroll.getScrollY())
            return;
        scroll.scrollTo(scroll.getScrollX(), top);
    }

    /**
     * Where the scroll should stand to show the focused row's heading: the bottom of the nearest selectable row above
     * it, or 0 when there is none. -1 when that would push the focused row itself off the bottom of the screen.
     */
    public static int revealTop(ScrollView scroll, View focused)
    {
        View content = scroll.getChildAt(0);
        Rect row = new Rect(0, 0, focused.getWidth(), focused.getHeight());
        ((ViewGroup) content).offsetDescendantRectToMyCoords(focused, row);
        int above = nearestAbove(content, focused, row.top);
        int top = above <= 0 ? 0 : above;
        if (row.bottom - top > scroll.getHeight() - scroll.getPaddingTop() - scroll.getPaddingBottom())
            return -1;
        return top;
    }

    /** The bottom of the lowest selectable view that ends above {@code rowTop}, in content coordinates; 0 if none. */
    private static int nearestAbove(View content, View focused, int rowTop)
    {
        int[] best = {0};
        Rect place = new Rect();
        walk((ViewGroup) content, content, focused, rowTop, place, best);
        return best[0];
    }

    private static void walk(ViewGroup group, View content, View focused, int rowTop, Rect place, int[] best)
    {
        for (int i = 0; i < group.getChildCount(); i++)
        {
            View child = group.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE || child == focused)
                continue;
            if (child.isFocusable())
            {
                place.set(0, 0, child.getWidth(), child.getHeight());
                ((ViewGroup) content).offsetDescendantRectToMyCoords(child, place);
                if (place.bottom <= rowTop && place.bottom > best[0])
                    best[0] = place.bottom;
                continue;
            }
            if (child instanceof ViewGroup)
                walk((ViewGroup) child, content, focused, rowTop, place, best);
        }
    }
}
