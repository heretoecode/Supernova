package com.archos.mediacenter.video.leanback.files;

import android.content.Context;
import android.util.SparseArray;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import java.util.ArrayList;
import java.util.List;

/**
 * The column of a folder's rows, made only around the remote (R339): a folder of ten thousand films made every row at
 * once and held the screen for seconds. More are made as the remote comes near either end of what there is; empty
 * space stands in for the rows above that aren't made yet, so the page stands where it would with all of them.
 */
final class LongColumn extends LinearLayout
{
    /** Adds what one row of the list is made of: the row, and any line before it. */
    interface Maker
    {
        void make(int index);
    }

    /** Rows made on each side of where the remote starts, and with each helping after that: over two screens. */
    static final int HELPING = 24;
    /** The remote this near an end asks for the next helping. */
    private static final int NEAR = 10;

    private final Runnable more = this::more;
    private Maker maker;
    private int total;
    /** The rows there are now: from {@code first} up to {@code last}, itself not made. */
    private int first;
    private int last;
    /** In place of the rows above the first; null when that is the list's own first. */
    private View above;
    /** Where the next view goes while rows are being made, or -1. */
    private int placing = -1;
    /** The row being made, or -1. */
    private int making = -1;
    private final SparseArray<View> made = new SparseArray<>();

    LongColumn(Context context)
    {
        super(context);
        setOrientation(VERTICAL);
    }

    /** The list afresh: this many rows, made around the one the remote is to stand on. */
    void show(int rows, int start, Maker by)
    {
        removeAllViews();
        maker = by;
        total = rows;
        first = Math.max(0, start - HELPING);
        last = first;
        if (first > 0)
        {
            above = new View(getContext());
            // It is the rows it stands for, so the one after it still gets its line
            above.setTag(FileRows.ROW);
            addView(above, new LayoutParams(-1, 0));
        }
        make(first, Math.min(total, Math.max(0, start) + HELPING));
        last = Math.min(total, Math.max(0, start) + HELPING);
    }

    /** How many rows there are so far, for tests. */
    int made()
    {
        return last - first;
    }

    /** All the rows of the list, made or not. */
    int total()
    {
        return total;
    }

    /** One row of the list, or null while it isn't made. */
    View row(int index)
    {
        return made.get(index);
    }

    /** The rows there are, from the top. */
    List<View> rows()
    {
        List<View> found = new ArrayList<>();
        for (int n = 0; n < made.size(); n++)
        {
            found.add(made.valueAt(n));
        }
        return found;
    }

    /** Which row of the list this view is in, or -1. */
    int with(View inside)
    {
        for (int n = 0; n < made.size(); n++)
        {
            if (FilesPage.isInside(made.valueAt(n), inside))
            {
                return made.keyAt(n);
            }
        }
        return -1;
    }

    /** Whether the row being made is the list's own first. */
    boolean makingFirst()
    {
        return making == 0;
    }

    /** Where the row being made ends so far: one past its last view. */
    int placed()
    {
        return placing < 0 ? getChildCount() : placing;
    }

    private void make(int from, int to)
    {
        placing = from < first ? 1 : getChildCount();
        for (int index = from; index < to; index++)
        {
            making = index;
            maker.make(index);
            made.put(index, getChildAt(placing - 1));
        }
        making = -1;
        placing = -1;
    }

    @Override
    public void addView(View child, int index, ViewGroup.LayoutParams params)
    {
        super.addView(child, index < 0 && placing >= 0 ? placing++ : index, params);
    }

    @Override
    public void removeAllViews()
    {
        removeCallbacks(more);
        maker = null;
        made.clear();
        above = null;
        total = 0;
        first = 0;
        last = 0;
        super.removeAllViews();
    }

    @Override
    public void requestChildFocus(View child, View focused)
    {
        super.requestChildFocus(child, focused);
        if (first > 0 || last < total)
        {
            // Not in the middle of the focus moving: the rows it is moving to are there already.
            removeCallbacks(more);
            post(more);
        }
    }

    private void more()
    {
        View child = getFocusedChild();
        int at = child == null ? -1 : indexOfChild(child);
        if (at < 0 || last <= first)
        {
            return;
        }
        int each = Math.max(1, (getChildCount() - (above == null ? 0 : 1)) / (last - first));
        if (last < total && getChildCount() - at <= NEAR * each)
        {
            int to = Math.min(total, last + HELPING);
            make(last, to);
            last = to;
        }
        if (first > 0 && at <= NEAR * each)
        {
            int from = Math.max(0, first - HELPING);
            make(from, first);
            first = from;
            if (first == 0)
            {
                View space = above;
                above = null;
                removeView(space);
            }
        }
    }

    /** The space above is as tall as the rows it stands for: every row of one list is as tall as the next. */
    @Override
    protected void onMeasure(int width, int height)
    {
        super.onMeasure(width, height);
        if (above == null || last <= first)
        {
            return;
        }
        long tall = 0;
        for (int i = 1; i < getChildCount(); i++)
        {
            LayoutParams margins = (LayoutParams) getChildAt(i).getLayoutParams();
            tall += getChildAt(i).getMeasuredHeight() + margins.topMargin + margins.bottomMargin;
        }
        // The list's very first row has no line over it; each of these has.
        View top = getChildAt(1);
        int line = top == made.get(first) ? 0 : top.getMeasuredHeight();
        int wanted = (int) (tall * first / (last - first)) - line;
        if (above.getLayoutParams().height != wanted)
        {
            above.getLayoutParams().height = wanted;
            super.onMeasure(width, height);
        }
    }
}
