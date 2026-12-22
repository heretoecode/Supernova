package com.archos.mediacenter.video.leanback.people;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.view.View;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.FloatingPanel;
import com.archos.mediacenter.video.leanback.IconPicker;
import com.archos.mediacenter.video.leanback.PickerIcons;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.UserSwitch;
import com.archos.mediacenter.video.people.Viewer;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.LongConsumer;

/**
 * Edit a group (USERS_TAGS.md, `users-tags-v8/tv/24`): Name · Icon · Members · Delete. A new one asks for its name,
 * then who is in it, and exists once it has both.
 */
final class GroupPanel
{
    private final Context context;
    private final People people;
    private final LongConsumer back;
    private long id;
    private String name = "";
    private String icon = Person.GROUP_ICON;
    private final Set<Long> members = new LinkedHashSet<>();
    private Sheet sheet;
    private FloatingPanel.Head head;
    private TextView who;

    GroupPanel(Context context, LongConsumer back)
    {
        this.context = context;
        this.back = back;
        people = People.of(context);
    }

    /** @param with someone already ticked; null for nobody */
    void add(Long with)
    {
        if (with != null)
        {
            members.add(with);
        }
        TextView value = build(null);
        sheet.then(() -> sheet.type(value, text -> head.name.setText(text), () -> {
            named();
            if (id == 0 && !name.isEmpty())
            {
                sheet.then(this::choose);
            }
        }));
    }

    void edit(long group)
    {
        id = group;
        build(null);
    }

    private TextView build(String focus)
    {
        Person group = people.user(id);
        if (group != null)
        {
            name = group.name;
            icon = group.icon;
            members.clear();
            members.addAll(group.members);
        }
        sheet = new Sheet(context, "Edit a group", () -> back.accept(id));
        FloatingPanel panel = sheet.panel;
        head = panel.head(PickerIcons.mark(icon), name,
                          group == null ? "New group · needs a name and two people"
                                        : PeopleWords.about(people, group));
        TextView value = sheet.name("people.name", name, text -> head.name.setText(text), this::named);
        TextView[] chosen = {null};
        chosen[0] = panel.opener("people.icon", "shapes", "Icon", icon, () ->
            IconPicker.show(context, icon, (View) chosen[0].getParent(), picked -> {
                icon = picked;
                chosen[0].setText(picked);
                head.icon(PickerIcons.mark(picked));
                if (id > 0)
                {
                    people.icon(id, picked);
                }
            }));
        who = panel.opener("people.members", PickerIcons.mark(Person.PERSON_ICON), "Members", names(), this::choose);
        if (group != null)
        {
            panel.line();
            View delete = panel.door("people.delete", "delete", "Delete " + name,
                                     "Its titles go back to their members", this::delete);
            delete.findViewWithTag("chevron").setVisibility(View.GONE);
        }
        sheet.show(focus);
        return value;
    }

    private String names()
    {
        return members.isEmpty() ? "None yet" : PeopleWords.names(people, members);
    }

    private void named()
    {
        String typed = head.name.getText().toString().trim();
        if (id > 0 && !typed.isEmpty())
        {
            people.rename(id, typed);
        }
        name = id > 0 ? people.user(id).name : typed;
        make();
        sheet.go(() -> build("people.name"));
    }

    /** A new group with a name and two people is one from now on. */
    private void make()
    {
        if (id == 0 && !name.isEmpty() && people.mayBeGroup(members))
        {
            id = people.addGroup(name, icon, members).id;
        }
    }

    /** The people under the Members row; Guest is there to say why not. */
    private void choose()
    {
        FloatingPanel list = new FloatingPanel(context, "Members");
        TextView rule = list.note("A group needs at least two people.");
        for (Person person : people.people())
        {
            View[] row = {null};
            row[0] = list.choice("people.member:" + person.id, PickerIcons.mark(person.icon), person.name, null,
                                 members.contains(person.id), () -> press(person, row[0], rule));
        }
        Person guest = people.guest();
        if (guest != null)
        {
            FloatingPanel.quiet(list.choice("people.member:" + guest.id, PickerIcons.mark(guest.icon), guest.name,
                                            "Can't be in a group", false, () -> {
                                            }));
        }
        list.onClosed(() -> sheet.go(() -> build("people.members")));
        list.under((View) who.getParent());
        list.show(null);
    }

    private void press(Person person, View row, View rule)
    {
        Set<Long> wanted = new LinkedHashSet<>(members);
        if (!wanted.remove(person.id))
        {
            wanted.add(person.id);
        }
        if (id > 0 && !people.setMembers(id, wanted))
        {
            shake(rule);
            return;
        }
        members.clear();
        members.addAll(wanted);
        FloatingPanel.tick(row, members.contains(person.id));
        who.setText(names());
        make();
    }

    /** Not that one: a short shake, once. */
    static void shake(View view)
    {
        float by = view.getResources().getDisplayMetrics().density * 5;
        ObjectAnimator.ofFloat(view, "translationX", 0, -by, by, -by / 2, by / 2, 0).setDuration(320).start();
    }

    private void delete()
    {
        Person group = people.user(id);
        int titles = PeopleWords.count(people, group);
        String go = titles == 0 ? "" : "Its " + PeopleWords.titles(titles) + (titles == 1 ? " goes" : " go")
            + " back to " + people.membersOf(group) + ". ";
        PreviewDialog.warning(context, "Delete " + name + "?", go + "Its progress goes. No videos are deleted.",
                              "Keep " + name, "Delete " + name, () -> sheet.go(() -> {
                                  gone(context, people.delete(id, 0, new LinkedHashSet<>()));
                                  back.accept(0);
                              }));
    }

    /** What the users who went leave behind: this device opens as someone else, and nobody watches as them. */
    static void gone(Context context, Iterable<Person> all)
    {
        for (Person one : all)
        {
            UserSwitch.gone(context, one.id, Viewer.first(context).id);
        }
    }
}
