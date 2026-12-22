package com.archos.mediacenter.video.leanback.people;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.FloatingPanel;
import com.archos.mediacenter.video.leanback.PickerIcons;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.Tag;
import com.archos.mediacenter.video.people.Viewer;

import java.util.function.LongConsumer;

/**
 * Edit users and tags (USERS_TAGS.md, `users-tags-v8/tv/23`): Users with Add a user, Groups with Add a group, Tags
 * with New tag, and this device's default user. Every row opens its own panel in the same place; Back comes back here,
 * on the row it was left from.
 */
public final class UsersAndTags
{
    private final Context context;
    private final People people;

    private UsersAndTags(Context context)
    {
        this.context = context;
        people = People.of(context);
    }

    public static void show(Context context)
    {
        new UsersAndTags(context).open(null);
    }

    /** One user's panel on its own (onboarding); {@code back} is told whose it was. */
    public static void edit(Context context, Person user, LongConsumer back)
    {
        if (user.group())
        {
            new GroupPanel(context, back).edit(user.id);
        }
        else
        {
            new UserPanel(context, back).edit(user.id);
        }
    }

    /** Someone new, from their name on; {@code back} is told who, or 0 when nobody was made. */
    public static void add(Context context, LongConsumer back)
    {
        new UserPanel(context, back).add();
    }

    void open(String focus)
    {
        Sheet sheet = new Sheet(context, "Edit users and tags", null);
        FloatingPanel panel = sheet.panel;
        panel.heading("Users");
        for (Person user : people.users())
        {
            if (!user.group())
            {
                user(sheet, user);
            }
        }
        panel.action("people.add.user", "plus", "Add a user",
                     () -> sheet.go(() -> add(context, id -> open("people.user:" + id))));
        if (people.guest() == null)
        {
            // Left out while setting up: this is the way back.
            panel.action("people.add.guest", PickerIcons.mark(Person.GUEST_ICON), "Add Guest",
                         () -> sheet.go(() -> open("people.user:" + people.addGuest().id)));
        }
        panel.heading("Groups");
        for (Person group : people.groups())
        {
            user(sheet, group);
        }
        View add = panel.door("people.add.group", "plus", "Add a group", "Two or more people who watch together",
                              () -> sheet.go(() -> new GroupPanel(context, id -> open("people.user:" + id)).add(null)));
        add.findViewWithTag("chevron").setVisibility(View.GONE);
        panel.heading("Tags");
        for (Tag tag : people.tags())
        {
            String row = "people.tag:" + tag.id;
            panel.door(row, PickerIcons.mark(tag.icon), tag.name, PeopleWords.tag(people, tag),
                       () -> sheet.go(() -> new TagPanel(context, id -> open("people.tag:" + id)).edit(tag.id)));
        }
        panel.action("people.add.tag", "tag", "New tag",
                     () -> sheet.go(() -> new TagPanel(context, id -> open("people.tag:" + id)).add()));
        panel.heading("This Device");
        TextView[] first = {null};
        first[0] = panel.opener("people.default", PickerIcons.MARK + "Monitor", "Default user",
                                "Supernova opens as this user", Viewer.first(context).name,
                                () -> defaults(sheet, first[0]));
        sheet.show(focus);
    }

    private void user(Sheet sheet, Person user)
    {
        sheet.panel.door("people.user:" + user.id, PickerIcons.mark(user.icon), user.name,
                         PeopleWords.editing(context, people, user),
                         () -> sheet.go(() -> edit(context, user, id -> open("people.user:" + id))));
    }

    /** The users under the Default user row, a tick on the one there is now. */
    private void defaults(Sheet sheet, TextView value)
    {
        FloatingPanel list = new FloatingPanel(context, "Default user");
        View row = (View) value.getParent();
        View focus = null;
        for (Person user : people.users())
        {
            boolean now = user.id == Viewer.first(context).id;
            View line = list.choice("people.default:" + user.id, PickerIcons.mark(user.icon), user.name, null, now,
                                    () -> {
                                        Viewer.setFirst(context, user.id);
                                        list.dismiss();
                                        sheet.go(() -> open("people.default"));
                                    });
            focus = now ? line : focus;
        }
        list.under(row);
        list.show(focus);
    }
}
