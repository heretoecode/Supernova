package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.view.View;

/** A results list straight on a page, with the one fade of every scrolling list (R260, R268; {@link FadeBands}). */
public final class FadingRecycler extends PreviewFocusRecycler implements FadeBands.Fading
{
    private final FadeBands arrows;

    public FadingRecycler(Context context)
    {
        super(context);
        setVerticalScrollBarEnabled(false);
        setOverScrollMode(OVER_SCROLL_IF_CONTENT_SCROLLS);
        arrows = new FadeBands(this);
    }

    @Override
    public int above()
    {
        return canScrollVertically(-1) ? Math.max(1, computeVerticalScrollOffset()) : 0;
    }

    @Override
    public int below()
    {
        int rest = computeVerticalScrollRange() - computeVerticalScrollExtent() - computeVerticalScrollOffset();
        return canScrollVertically(1) ? Math.max(1, rest) : 0;
    }

    /** The whole list fades, its headings (item decorations) included. */
    @Override
    public void draw(Canvas canvas)
    {
        FadeBands.drawFaded(this, canvas, super::draw);
        arrows.draw(canvas);
    }

    /** A row that takes focus stops clear of the bands. */
    @Override
    public boolean requestChildRectangleOnScreen(View child, Rect rect, boolean immediate)
    {
        int band = FadeBands.bandHeight(this);
        Rect clear = new Rect(rect);
        if (above() > 0 || child.getTop() + rect.top < 0)
        {
            clear.top -= band;
        }
        if (below() > 0)
        {
            clear.bottom += band;
        }
        return super.requestChildRectangleOnScreen(child, clear, immediate);
    }
}
