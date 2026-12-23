package com.archos.mediacenter.video.leanback.files;

import android.view.View;
import android.view.ViewGroup;

import com.archos.mediacenter.video.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the remote stands among a page's rows (R344). A page is drawn again after a press and whenever there is news:
 * the remote stays on its row and its button, and once the row has gone the one that took its place has it.
 */
final class RowPlace
{
    private final Object what;
    private final int place;
    /** Which of the row's buttons, or -1 for the row itself. */
    private final int button;

    private RowPlace(View row, int place, View focus)
    {
        this.what = row.getTag(R.id.files_row);
        this.place = place;
        int at = -1;
        List<View> buttons = buttons(row);
        for (int n = 0; n < buttons.size(); n++)
        {
            at = FilesPage.isInside(buttons.get(n), focus) ? n : at;
        }
        this.button = at;
    }

    /** The row that many rows down, whatever it is now. */
    RowPlace(int place)
    {
        this.what = null;
        this.place = place;
        this.button = -1;
    }

    int place()
    {
        return place;
    }

    /** The row of this column that this view is in, or null. A long list counts with all its rows, made or not. */
    static RowPlace of(ViewGroup column, View focus)
    {
        int before = 0;
        for (int n = 0; column != null && focus != null && n < column.getChildCount(); n++)
        {
            View child = column.getChildAt(n);
            if (FilesPage.isInside(child, focus))
            {
                if (!(child instanceof LongColumn))
                {
                    return child.isFocusable() ? new RowPlace(child, before, focus) : null;
                }
                int row = ((LongColumn) child).with(focus);
                return row < 0 ? null : new RowPlace(((LongColumn) child).row(row), before + row, focus);
            }
            before += rows(child);
        }
        return null;
    }

    private static int rows(View child)
    {
        return child instanceof LongColumn ? ((LongColumn) child).total() : child.isFocusable() ? 1 : 0;
    }

    private static List<View> buttons(View row)
    {
        List<View> found = new ArrayList<>();
        for (int n = 0; row instanceof ViewGroup && n < ((ViewGroup) row).getChildCount(); n++)
        {
            View child = ((ViewGroup) row).getChildAt(n);
            if (child.isFocusable())
            {
                found.add(child);
            }
        }
        return found;
    }

    /** Which row of a list that comes next in this column stands there. */
    int within(ViewGroup column)
    {
        int before = 0;
        for (int n = 0; n < column.getChildCount(); n++)
        {
            before += rows(column.getChildAt(n));
        }
        return Math.max(0, place - before);
    }

    /** The remote's row now that the page has been drawn again; null when the page has no rows. */
    View in(ViewGroup column)
    {
        List<View> made = new ArrayList<>();
        View there = null;
        int before = 0;
        for (int n = 0; column != null && n < column.getChildCount(); n++)
        {
            View child = column.getChildAt(n);
            int inside = place - before;
            if (child instanceof LongColumn)
            {
                made.addAll(((LongColumn) child).rows());
                there = there == null && inside >= 0 ? ((LongColumn) child).row(inside) : there;
            }
            else if (child.isFocusable())
            {
                made.add(child);
                there = inside == 0 ? child : there;
            }
            before += rows(child);
        }
        for (View row : made)
        {
            if (!same(there) && same(row))
            {
                there = row;
            }
        }
        return there != null || made.isEmpty() ? there : made.get(made.size() - 1);
    }

    private boolean same(View row)
    {
        return row != null && what != null && what.equals(row.getTag(R.id.files_row));
    }

    /** Gives the remote its row again; false when the page has none to give. */
    boolean focus(ViewGroup column)
    {
        View row = in(column);
        if (row == null || !row.requestFocus())
        {
            return false;
        }
        List<View> buttons = buttons(row);
        if (same(row) && button >= 0 && button < buttons.size())
        {
            buttons.get(button).requestFocus();
        }
        return true;
    }
}
