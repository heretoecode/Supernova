package com.archos.mediacenter.video.leanback;

import android.app.Dialog;
import android.content.Context;
import android.view.View;

import com.archos.mediacenter.video.leanback.people.PeopleFilter;
import com.archos.mediacenter.video.leanback.people.PeopleFilterRows;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Filters (`library-pages/23`, `24`; redrawn in `users-tags-v8/tv/09`): Titles, then Users and Tags once there are any,
 * then Clear filters apart by a line. A title row opens its list on top of the menu; a user or tag is stepped Off ·
 * Hide · Only in its row. Choices apply at once; Back closes.
 */
final class LibraryFilterMenu
{
    private final Context context;
    private final List<String> labels = new ArrayList<>();
    private final List<String> icons = new ArrayList<>();
    private final List<Supplier<String>> values = new ArrayList<>();
    private final List<Consumer<Runnable>> lists = new ArrayList<>();
    private Dialog menu;

    LibraryFilterMenu(Context context)
    {
        this.context = context;
    }

    /** A row that opens a list: its value on the right, kept up to date as the list changes it. */
    void row(String label, String icon, Supplier<String> value, Consumer<Runnable> list)
    {
        labels.add(PreviewDialog.OPENS + label);
        icons.add(icon);
        values.add(value);
        lists.add(list);
    }

    void show(View anchor, PeopleFilter people, Runnable changed, Runnable clear)
    {
        PeopleFilterRows rows = new PeopleFilterRows(context, people, changed);
        int first = rows.any() ? 1 : 0;
        if (rows.any())
        {
            labels.add(0, "— Titles");
            icons.add(0, null);
            rows.into(labels, icons);
        }
        labels.add("— ");
        icons.add(null);
        labels.add("Clear filters");
        icons.add("close");
        int last = labels.size() - 1;
        menu = PreviewDialog.menuBelow(context, anchor, "Filters", labels.toArray(new String[0]),
                                       icons.toArray(new String[0]), Collections.emptySet(), first, false, n -> {
            if (n == last)
            {
                menu.dismiss();
                clear.run();
            }
            else if (n - first < lists.size())
            {
                lists.get(n - first).accept(() -> values(first));
            }
            else
            {
                rows.press(n);
            }
        });
        values(first);
        rows.steppers(menu);
    }

    private void values(int first)
    {
        for (int i = 0; i < values.size(); i++)
        {
            PreviewDialog.value(menu, first + i, values.get(i).get());
        }
    }
}
