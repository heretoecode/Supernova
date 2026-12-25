package com.archos.mediacenter.video.leanback;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.BatchingListUpdateCallback;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListUpdateCallback;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What a page's list has to be told to become another one. Android's own comparison tries every row against every
 * other as soon as little is alike: from 10,000 films to 1,000 shows it held the screen for so long that Android ended
 * the app (R431). So first how far apart the two are, which is quickly known: what is close is compared row by row as
 * ever, and otherwise the whole stretch between what is alike at both ends is swapped at once.
 */
final class ListChange
{
    /** The rows of both lists times the rows that differ: up to here the fine comparison takes no time to speak of. */
    static final long FINE = 4_000_000;

    /** Whether the row that was here and the one that is here now look alike; the two are the same title. */
    interface Alike
    {
        boolean now(int was, int is);
    }

    private final int[] was;
    private final int[] is;
    /** The rows alike at the top, and where the ones alike at the bottom begin in either list. */
    private final int top;
    private final int wasEnd;
    private final int isEnd;
    private final boolean swapped;

    /** By what tells a row from every other. */
    ListChange(List<String> before, List<String> after)
    {
        int from = 0;
        while (from < before.size() && from < after.size() && before.get(from).equals(after.get(from)))
        {
            from++;
        }
        int old = before.size();
        int now = after.size();
        while (old > from && now > from && before.get(old - 1).equals(after.get(now - 1)))
        {
            old--;
            now--;
        }
        // Most of the time nothing or a title or two has changed: only what is between the two ends is looked up.
        Map<String, Integer> known = new HashMap<>();
        was = numbers(before, from, old, known);
        is = numbers(after, from, now, known);
        top = from;
        wasEnd = old;
        isEnd = now;
        long rows = old - from + now - from;
        swapped = rows * (rows - 2L * inOrder(known.size())) > FINE;
    }

    /** The row that was here is taken away and made afresh, even if its title is still on the page. */
    boolean swaps(int position)
    {
        return swapped && position >= top && position < wasEnd;
    }

    void tell(Alike alike, ListUpdateCallback list)
    {
        if (!swapped)
        {
            compare(alike).dispatchUpdatesTo(list);
            return;
        }
        BatchingListUpdateCallback told = new BatchingListUpdateCallback(list);
        if (wasEnd > top)
        {
            told.onRemoved(top, wasEnd - top);
        }
        if (isEnd > top)
        {
            told.onInserted(top, isEnd - top);
        }
        for (int row = 0; row < is.length; row++)
        {
            boolean kept = row < top || row >= isEnd;
            if (kept && !alike.now(row < top ? row : row - isEnd + wasEnd, row))
            {
                told.onChanged(row, 1, null);
            }
        }
        told.dispatchLastEvent();
    }

    private DiffUtil.DiffResult compare(Alike alike)
    {
        return DiffUtil.calculateDiff(new DiffUtil.Callback()
        {
            @Override
            public int getOldListSize()
            {
                return was.length;
            }

            @Override
            public int getNewListSize()
            {
                return is.length;
            }

            @Override
            public boolean areItemsTheSame(int before, int now)
            {
                return was[before] == is[now];
            }

            @Override
            public boolean areContentsTheSame(int before, int now)
            {
                return alike.now(before, now);
            }
        });
    }

    /**
     * The same number for the same title in both lists: from nought between {@code top} and {@code end}; above and below
     * those, where the lists are alike, by how far from the top or the bottom it is.
     */
    @NonNull
    private static int[] numbers(List<String> rows, int top, int end, Map<String, Integer> known)
    {
        int[] numbers = new int[rows.size()];
        for (int row = 0; row < top; row++)
        {
            numbers[row] = -1 - row;
        }
        for (int row = end; row < numbers.length; row++)
        {
            numbers[row] = -1 - top - (numbers.length - row);
        }
        for (int row = top; row < end; row++)
        {
            Integer number = known.get(rows.get(row));
            if (number == null)
            {
                number = known.size();
                known.put(rows.get(row), number);
            }
            numbers[row] = number;
        }
        return numbers;
    }

    /** How many rows between the two ends are in both lists and still in the same order. */
    private int inOrder(int numbers)
    {
        int[] places = new int[numbers];
        Arrays.fill(places, -1);
        for (int row = top; row < wasEnd; row++)
        {
            places[was[row]] = row;
        }
        int[] last = new int[Math.min(wasEnd, isEnd) - top];
        int found = 0;
        for (int row = top; row < isEnd; row++)
        {
            int place = places[is[row]];
            if (place < 0)
            {
                continue;
            }
            int at = Arrays.binarySearch(last, 0, found, place);
            if (at < 0)
            {
                at = -at - 1;
                last[at] = place;
                found = Math.max(found, at + 1);
            }
        }
        return found;
    }
}
