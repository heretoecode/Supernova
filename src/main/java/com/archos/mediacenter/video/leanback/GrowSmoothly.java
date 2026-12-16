package com.archos.mediacenter.video.leanback;

import android.animation.ValueAnimator;
import android.graphics.Outline;
import android.view.View;
import android.view.ViewOutlineProvider;

/**
 * P125 (owner, 11 Dec; recording 162147): when a pop-up's content changes size (Searching… → the results) it grows
 * or shrinks to its new size over about 150 ms instead of jumping in one frame, keeping P122's size to content. The
 * panel's rounded clip follows the growing height, so its corners stay round all the way; the layout itself takes
 * its new size at once (nothing below waits for the animation).
 */
public final class GrowSmoothly
{
    /** How long a pop-up takes to reach its new size. */
    public static final long DURATION_MS = 150;

    private GrowSmoothly()
    {
    }

    /** Makes {@code panel} grow smoothly; it is clipped to a rounded rectangle of {@code radius}. */
    public static void apply(View panel, float radius)
    {
        Shown shown = new Shown();
        panel.setTag(com.archos.mediacenter.video.R.id.preview_grow_smoothly, shown);
        panel.setOutlineProvider(new ViewOutlineProvider()
        {
            @Override
            public void getOutline(View view, Outline outline)
            {
                int height = shown.height < 0 ? view.getHeight() : Math.min(view.getHeight(), shown.height);
                outline.setRoundRect(0, 0, view.getWidth(), Math.max(1, height), radius);
            }
        });
        panel.setClipToOutline(true);
        panel.addOnLayoutChangeListener((view, l, t, r, b, ol, ot, or, ob) -> {
            int before = ob - ot;
            int after = b - t;
            if (before <= 0 || before == after || !view.isShown())
                return;
            if (shown.animator != null)
                shown.animator.cancel();
            ValueAnimator grow = ValueAnimator.ofInt(before, after);
            grow.setDuration(DURATION_MS);
            grow.addUpdateListener(step -> {
                shown.height = (int) step.getAnimatedValue();
                view.invalidateOutline();
            });
            shown.animator = grow;
            grow.start();
        });
    }

    /** True when the panel grows smoothly (tests). */
    public static boolean grows(View panel)
    {
        return panel.getTag(com.archos.mediacenter.video.R.id.preview_grow_smoothly) instanceof Shown;
    }

    private static final class Shown
    {
        int height = -1;
        ValueAnimator animator;
    }
}
