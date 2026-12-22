package com.archos.mediacenter.video.leanback.people;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.FloatingPanel;
import com.archos.mediacenter.video.leanback.IconPicker;
import com.archos.mediacenter.video.leanback.PickerIcons;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Tag;
import com.archos.mediacenter.video.people.Viewer;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.LongConsumer;

/**
 * Edit a tag (USERS_TAGS.md, `users-tags-v8/tv/15`): Name · Icon · On Home (Off, Always or In season with its days) ·
 * Automatic Tagging · Delete. A new tag exists once it has a name.
 */
final class TagPanel
{
    private static final List<String> HOME = Arrays.asList(Tag.OFF, Tag.ALWAYS, Tag.SEASON);
    private static final int[] DAYS = {31, 29, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31};
    private final Context context;
    private final People people;
    private final LongConsumer back;
    private Tag tag;
    private String icon = "";
    private Sheet sheet;
    private FolderRules folderRules;
    private FloatingPanel.Head head;

    TagPanel(Context context, LongConsumer back)
    {
        this.context = context;
        this.back = back;
        people = People.of(context);
    }

    void add()
    {
        TextView value = build(null);
        sheet.then(() -> sheet.type(value, text -> head.name.setText(text), this::named));
    }

    void edit(long id)
    {
        tag = people.tag(id);
        build(null);
    }

    private TextView build(String focus)
    {
        icon = tag == null ? icon : tag.icon;
        sheet = new Sheet(context, "Edit a tag", () -> back.accept(tag == null ? 0 : tag.id));
        FloatingPanel panel = sheet.panel;
        head = panel.head(PickerIcons.mark(icon), tag == null ? "" : tag.name,
                          tag == null ? "New tag" : PeopleWords.madeBy(people, tag));
        TextView value = sheet.name("people.name", tag == null ? "" : tag.name, text -> head.name.setText(text),
                                    this::named);
        TextView[] chosen = {null};
        chosen[0] = panel.opener("people.icon", "shapes", "Icon", icon.isEmpty() ? "Tag" : icon, () ->
            IconPicker.show(context, icon, (View) chosen[0].getParent(), picked -> {
                icon = picked;
                chosen[0].setText(picked);
                head.icon(PickerIcons.mark(picked));
                if (tag != null)
                {
                    change(new Tag(tag.id, tag.name, icon, tag.madeBy, tag.home, tag.from, tag.until));
                }
            }));
        if (tag != null)
        {
            rest(panel);
        }
        sheet.show(focus);
        return value;
    }

    private void change(Tag now)
    {
        tag = now;
        people.change(now);
    }

    private void rest(FloatingPanel panel)
    {
        panel.heading("On Home");
        View[] season = new View[2];
        panel.chips("people.home", "list", "Show as a row", new String[] {"Off", "Always", "In season"},
                    HOME.indexOf(tag.home), which -> {
                        change(new Tag(tag.id, tag.name, tag.icon, tag.madeBy, HOME.get(which), tag.from, tag.until));
                        show(season, which == 2);
                        panel.refit();
                    });
        season[0] = day(panel, "people.from", "From", tag.from, day ->
            change(new Tag(tag.id, tag.name, tag.icon, tag.madeBy, tag.home, day, tag.until)));
        season[1] = day(panel, "people.until", "Until", tag.until, day ->
            change(new Tag(tag.id, tag.name, tag.icon, tag.madeBy, tag.home, tag.from, day)));
        show(season, tag.home.equals(Tag.SEASON));
        panel.heading("Automatic Tagging");
        folderRules = FolderRules.row(sheet, 0, tag.id, "New videos in these folders get the " + tag.name + " tag",
                                      this::folders);
        panel.line();
        int titles = PeopleWords.count(people, tag);
        String comes = titles == 0 ? "No videos are deleted"
            : "Comes off " + PeopleWords.titles(titles) + "; no videos are deleted";
        View delete = panel.door("people.delete", "delete", "Delete " + tag.name, comes, () -> delete(comes));
        delete.findViewWithTag("chevron").setVisibility(View.GONE);
    }

    private static void show(View[] rows, boolean on)
    {
        for (View row : rows)
        {
            row.setVisibility(on ? View.VISIBLE : View.GONE);
        }
    }

    private View day(FloatingPanel panel, String row, String label, int now, IntConsumer chosen)
    {
        TextView[] value = {null};
        int[] day = {now};
        value[0] = panel.opener(row, PickerIcons.MARK + label, label, PeopleWords.day(now), () ->
            date((View) value[0].getParent(), label, day[0], picked -> {
                day[0] = picked;
                value[0].setText(PeopleWords.day(picked));
                chosen.accept(picked);
            }));
        return (View) value[0].getParent();
    }

    /** The day under its row: the day and the month, each stepped with Left and Right, applied as they change. */
    private void date(View row, String label, int now, IntConsumer chosen)
    {
        FloatingPanel list = new FloatingPanel(context, label);
        int[] at = {now / 100, now % 100};
        FloatingPanel.ChipRow[] days = {null};
        days[0] = list.chips("people.day", "date", "Day", days(at[0]), at[1] - 1, which -> {
            at[1] = which + 1;
            chosen.accept(at[0] * 100 + at[1]);
        });
        String[] months = new String[DAYS.length];
        for (int month = 0; month < months.length; month++)
        {
            months[month] = PeopleWords.month(month + 1);
        }
        list.chips("people.month", "year", "Month", months, at[0] - 1, which -> {
            at[0] = which + 1;
            at[1] = Math.min(at[1], DAYS[which]);
            days[0].setOptions(days(at[0]));
            chosen.accept(at[0] * 100 + at[1]);
        });
        list.under(row);
        list.show(null);
    }

    private static String[] days(int month)
    {
        String[] days = new String[DAYS[month - 1]];
        for (int day = 0; day < days.length; day++)
        {
            days[day] = String.valueOf(day + 1);
        }
        return days;
    }

    /** The keyboard has closed: an empty name changes nothing, and makes no tag. */
    private void named()
    {
        String typed = head.name.getText().toString().trim();
        Tag same = typed.isEmpty() ? null : people.tag(typed);
        if (tag == null && !typed.isEmpty())
        {
            tag = people.addTag(typed, icon, Viewer.id(context));
        }
        else if (tag != null && !typed.isEmpty() && (same == null || same.id == tag.id))
        {
            change(new Tag(tag.id, typed, tag.icon, tag.madeBy, tag.home, tag.from, tag.until));
        }
        sheet.go(() -> build("people.name"));
    }

    /** Drawn again after the folder picker, then what comes next. */
    private void folders(Consumer<FolderRules> then)
    {
        build("people.folders");
        sheet.then(() -> then.accept(folderRules));
    }

    private void delete(String comes)
    {
        PreviewDialog.warning(context, "Delete " + tag.name + "?", comes + ".", "Keep " + tag.name,
                              "Delete " + tag.name, () -> sheet.go(() -> {
                                  people.deleteTag(tag.id);
                                  back.accept(0);
                              }));
    }
}
