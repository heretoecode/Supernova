package com.archos.mediacenter.video.leanback.details;

import android.content.Context;
import android.graphics.Rect;
import android.widget.HorizontalScrollView;

/**
 * R225 (owner, 18 Dec: More Like This' last card cut off at the right when focused): a row that scrolls a focused
 * card to inside its padding (the side margin and room for the grown card and its ring), not to the screen's edge, and
 * stops with the last card inside the right margin as every other row does.
 */
public final class MarginRail extends HorizontalScrollView
{
    public MarginRail(Context context)
    {
        super(context);
    }

    @Override
    protected int computeScrollDeltaToGetChildRectOnScreen(Rect rect)
    {
        if (getChildCount() == 0)
        {
            return 0;
        }
        return delta(rect, getScrollX(), getWidth(), getPaddingLeft(), getPaddingRight(), getChildAt(0).getWidth());
    }

    /** How far to scroll so the card sits inside the padding, never past either end of the row. */
    static int delta(Rect card, int scroll, int width, int left, int right, int content)
    {
        int target = scroll;
        if (card.right + right > scroll + width)
        {
            target = card.right + right - width;
        }
        else if (card.left - left < scroll)
        {
            target = card.left - left;
        }
        int range = Math.max(0, content + left + right - width);
        target = Math.max(0, Math.min(range, target));
        return target - scroll;
    }
}
