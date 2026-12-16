package com.archos.mediacenter.video.leanback;

import android.text.TextUtils;
import android.widget.TextView;

/**
 * P123 (owner, 11 Dec; RULES §9): text cut short with "…" scrolls sideways on the focused row so it can be read whole.
 * After a short pause it runs once at reading speed and returns to the start; rows not in focus end in "…". One piece
 * for every choice list.
 */
public final class Marquee
{
    private Marquee()
    {
    }

    /** Sets the line up: one line, "…" at rest. Call {@link #focus} as its row gains or loses focus. */
    public static void onFocus(TextView line)
    {
        line.setSingleLine(true);
        line.setMarqueeRepeatLimit(1);
        line.setHorizontalFadingEdgeEnabled(false);
        focus(line, false);
    }

    /** Scrolls the line while its row has focus; "…" again once it loses it. */
    public static void focus(TextView line, boolean focused)
    {
        line.setEllipsize(focused ? TextUtils.TruncateAt.MARQUEE : TextUtils.TruncateAt.END);
        line.setSelected(focused);
    }

    /**
     * Makes each line scroll while {@code row} has focus, keeping whatever the row already does on focus. Call after
     * the row's own focus listener is set.
     */
    public static void follow(android.view.View row, TextView... lines)
    {
        for (TextView line : lines)
            onFocus(line);
        android.view.View.OnFocusChangeListener before = row.getOnFocusChangeListener();
        row.setOnFocusChangeListener((view, focused) -> {
            if (before != null)
                before.onFocusChange(view, focused);
            for (TextView line : lines)
                focus(line, focused);
        });
    }

    /** True when the line is set to scroll now (tests). */
    public static boolean scrolling(TextView line)
    {
        return line.getEllipsize() == TextUtils.TruncateAt.MARQUEE && line.isSelected();
    }
}
