package com.archos.mediacenter.video.leanback.people;

import android.app.Dialog;
import android.content.Context;

import com.archos.mediacenter.video.leanback.PickerIcons;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.Tag;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The Users and Tags groups of the Filters menu: one row each, ‹ Off · Hide · Only ›, and what the view hides. */
public final class PeopleFilterRows
{
    private final Context context;
    private final PeopleFilter filter;
    private final Runnable changed;
    private final Map<Integer, Object> rows = new LinkedHashMap<>();
    private Dialog menu;
    private int noteAt = -1;

    public PeopleFilterRows(Context context, PeopleFilter filter, Runnable changed)
    {
        this.context = context;
        this.filter = filter;
        this.changed = changed;
    }

    public boolean any()
    {
        return !filter.others().isEmpty() || !People.of(context).tags().isEmpty();
    }

    public void into(List<String> labels, List<String> icons)
    {
        List<Person> others = filter.others();
        if (!others.isEmpty())
        {
            add(labels, icons, "— Users", null, null);
            others.forEach(user -> add(labels, icons, user.name, PickerIcons.mark(user.icon), user));
        }
        List<Tag> tags = People.of(context).tags();
        if (!tags.isEmpty())
        {
            add(labels, icons, "— Tags", null, null);
            tags.forEach(tag -> add(labels, icons, tag.name, PickerIcons.mark(tag.icon), tag));
        }
        if (filter.note() != null)
        {
            noteAt = labels.size();
            add(labels, icons, PreviewDialog.NOTE + filter.note(), null, null);
        }
    }

    private void add(List<String> labels, List<String> icons, String label, String icon, Object value)
    {
        if (value != null)
        {
            rows.put(labels.size(), value);
        }
        labels.add(label);
        icons.add(icon);
    }

    /** Once the menu shows: each row's value, stepped with Left and Right. */
    public void steppers(Dialog shown)
    {
        menu = shown;
        rows.keySet().forEach(row -> PreviewDialog.inlineStepper(menu, row, PeopleFilter.STATES[state(row)], step -> {
            int next = state(row) + step;
            if (next >= 0 && next < PeopleFilter.STATES.length)
            {
                set(row, next);
            }
        }));
    }

    /** OK goes on to the next, round and round. */
    public void press(int row)
    {
        if (rows.containsKey(row))
        {
            set(row, (state(row) + 1) % PeopleFilter.STATES.length);
        }
    }

    private int state(int row)
    {
        Object value = rows.get(row);
        return value instanceof Person ? filter.state((Person) value) : filter.state((Tag) value);
    }

    private void set(int row, int state)
    {
        Object value = rows.get(row);
        if (value instanceof Person)
        {
            filter.set((Person) value, state);
        }
        else
        {
            filter.set((Tag) value, state);
        }
        PreviewDialog.setStep(menu, row, PeopleFilter.STATES[state]);
        if (noteAt >= 0)
        {
            PreviewDialog.updateNote(menu, noteAt, filter.note());
        }
        changed.run();
    }
}
