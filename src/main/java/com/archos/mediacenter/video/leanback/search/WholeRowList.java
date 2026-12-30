package com.archos.mediacenter.video.leanback.search;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.view.View;

import com.archos.mediacenter.video.leanback.FadeBands;
import com.archos.mediacenter.video.leanback.PreviewFocusRecycler;

/**
 * One of Search's two lists (#309, owner, 25 Dec 2026; SEARCH.md): whole rows only, never a part of one. A row that
 * doesn't stand whole inside the list isn't drawn, and the arrows sit in the gaps above the first and under the last.
 */
final class WholeRowList extends PreviewFocusRecycler
{
    /** A row and the space under it. */
    static final int ROW_DP = 48;
    static final int BETWEEN_DP = 2;
    /** The gaps that hold the arrows. */
    static final int ABOVE_DP = 11;
    static final int BELOW_DP = 14;

    private final FadeBands.Chevron arrow;

    WholeRowList(Context context)
    {
        super(context);
        setVerticalScrollBarEnabled(false);
        setOverScrollMode(OVER_SCROLL_NEVER);
        setPadding(0, dp(ABOVE_DP), 0, dp(BELOW_DP));
        setClipToPadding(false);
        arrow = new FadeBands.Chevron(context);
    }

    private int dp(float value)
    {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    /** The height of a list that shows this many rows. */
    static int heightOf(Context context, int rows)
    {
        float density = context.getResources().getDisplayMetrics().density;
        return Math.round((ABOVE_DP + BELOW_DP + rows * (ROW_DP + BETWEEN_DP)) * density);
    }

    /** True for a row, with its heading where it has one, that stands wholly inside the list. */
    boolean whole(View row)
    {
        int heading = getLayoutManager() == null ? 0 : getLayoutManager().getTopDecorationHeight(row);
        return row.getTop() - heading >= getPaddingTop() && row.getBottom() <= getHeight() - getPaddingBottom();
    }

    @Override
    public boolean drawChild(Canvas canvas, View child, long time)
    {
        return whole(child) && super.drawChild(canvas, child, time);
    }

    /** The first, or the last, row of all isn't among those that show. */
    boolean more(boolean above)
    {
        int first = Integer.MAX_VALUE;
        int last = -1;
        for (int i = 0; i < getChildCount(); i++)
        {
            if (whole(getChildAt(i)))
            {
                int at = getChildAdapterPosition(getChildAt(i));
                first = at < 0 ? first : Math.min(first, at);
                last = Math.max(last, at);
            }
        }
        return last >= 0 && (above ? first > 0 : last < getAdapter().getItemCount() - 1);
    }

    @Override
    public void draw(Canvas canvas)
    {
        super.draw(canvas);
        float middle = getWidth() / 2f;
        if (more(true))
        {
            arrow.draw(canvas, middle, getPaddingTop() / 2f, true);
        }
        if (more(false))
        {
            arrow.draw(canvas, middle, getHeight() - getPaddingBottom() / 2f, false);
        }
    }

    /** The row the remote goes to shows whole, with the space under it or the heading over it. */
    @Override
    public boolean requestChildRectangleOnScreen(View child, Rect rect, boolean immediate)
    {
        Rect whole = new Rect(rect);
        whole.top = -getLayoutManager().getTopDecorationHeight(child);
        whole.bottom = child.getHeight() + dp(BETWEEN_DP);
        return super.requestChildRectangleOnScreen(child, whole, immediate);
    }
}
