package com.archos.mediacenter.video.leanback.people;

import android.content.Context;
import android.view.View;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.FloatingPanel;
import com.archos.mediacenter.video.leanback.IconPicker;
import com.archos.mediacenter.video.leanback.PickerIcons;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.UndoNotice;
import com.archos.mediacenter.video.leanback.settings.TraktSignIn;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.TraktAccounts;
import com.archos.mediacenter.video.people.UserSwitch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.LongConsumer;

/**
 * Edit a user (USERS_TAGS.md, `users-tags-v8/tv/03`, `19`), Guest (`03g`) or someone new (`25`). Everything applies as
 * it is chosen; a new user exists once they have a name. Back leads to Edit users and tags, on their row.
 */
final class UserPanel
{
    private final Context context;
    private final People people;
    private final LongConsumer back;
    /** 0 until a new user has a name. */
    private long id;
    private boolean fresh;
    private String name = "";
    private String icon = Person.PERSON_ICON;
    private Sheet sheet;
    private FolderRules folderRules;
    private FloatingPanel.Head head;
    private TextView groups;

    UserPanel(Context context, LongConsumer back)
    {
        this.context = context;
        this.back = back;
        people = People.of(context);
    }

    void add()
    {
        fresh = true;
        TextView value = build(null);
        sheet.then(() -> sheet.type(value, this::typed, this::named));
    }

    void edit(long user)
    {
        id = user;
        build(null);
    }

    private TextView build(String focus)
    {
        Person user = people.user(id);
        if (user != null)
        {
            name = user.name;
            icon = user.icon;
        }
        sheet = new Sheet(context, "Edit a user", () -> back.accept(id));
        FloatingPanel panel = sheet.panel;
        head = panel.head(PickerIcons.mark(icon), name, line());
        TextView value = sheet.name("people.name", name, this::typed, this::named);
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
        if (user != null && user.guest())
        {
            panel.line();
            View clear = panel.door("people.clear", "restart", "Clear guest", "Progress reset", this::clear);
            clear.findViewWithTag("chevron").setVisibility(View.GONE);
        }
        else if (fresh)
        {
            groups = panel.opener("people.groups", PickerIcons.mark(Person.GROUP_ICON), "Also in", withLine(),
                                  groupNames(), this::alsoIn);
        }
        else
        {
            rest(panel, user);
        }
        sheet.show(focus);
        return value;
    }

    private void rest(FloatingPanel panel, Person user)
    {
        String account = TraktAccounts.name(context, id);
        String connected = account == null ? "Not connected" : account.isEmpty() ? "Connected" : account;
        panel.opener("people.trakt", "trakt", "Trakt", user.owns() + " own account; tracking off until turned on",
                     connected, () -> trakt(account != null));
        panel.heading("Automatic Tagging");
        folderRules = FolderRules.row(sheet, id, 0, "New videos in these folders become " + user.owns(),
                                      this::folders);
        if (people.mayDelete(user))
        {
            panel.line();
            panel.action("people.delete", "delete", "Delete " + user.name,
                         () -> sheet.go(() -> new DeleteUserPanel(context, id, () -> {
                             build("people.delete");
                         }, () -> back.accept(0)).show()));
        }
    }

    private String line()
    {
        return fresh ? "New user" : PeopleWords.about(people, people.user(id));
    }

    private void typed(String text)
    {
        head.name.setText(text);
        if (groups != null)
        {
            name = text.trim();
            ((TextView) ((View) groups.getParent()).findViewWithTag("second")).setText(withLine());
        }
    }

    /** The keyboard has closed: an empty name changes nothing, and makes nobody. */
    private void named()
    {
        String typed = head.name.getText().toString().trim();
        if (id > 0)
        {
            if (!typed.isEmpty())
            {
                people.rename(id, typed);
            }
            name = people.user(id).name;
        }
        else if (!typed.isEmpty())
        {
            Person made = people.addPerson(typed, icon);
            id = made.id;
            name = made.name;
        }
        rebuild("people.name");
    }

    private void rebuild(String focus)
    {
        sheet.go(() -> build(focus));
    }

    /** Drawn again after the folder picker, then what comes next. */
    private void folders(Consumer<FolderRules> then)
    {
        build("people.folders");
        sheet.then(() -> then.accept(folderRules));
    }

    // ---- groups ----

    private String withLine()
    {
        return name.isEmpty() ? "Groups they watch with" : "Groups " + name + " watches with";
    }

    private String groupNames()
    {
        List<String> names = new ArrayList<>();
        for (Person group : id > 0 ? people.groupsOf(id) : Collections.<Person>emptyList())
        {
            names.add(group.name);
        }
        return names.isEmpty() ? "None" : String.join(", ", names);
    }

    /** `25`: the groups under the row, several can be ticked, and a new one with this person in it. */
    private void alsoIn()
    {
        if (id == 0)
        {
            sheet.panel.body.findViewWithTag("people.name").performClick();
            return;
        }
        FloatingPanel list = new FloatingPanel(context, "Also in");
        for (Person group : people.groups())
        {
            View[] row = {null};
            row[0] = list.choice("people.group:" + group.id, PickerIcons.mark(group.icon), group.name,
                                 people.membersOf(group), group.members.contains(id), () -> {
                                     join(people.user(group.id), row[0]);
                                 });
        }
        if (!people.groups().isEmpty())
        {
            list.line();
        }
        View add = list.door("people.group.new", "plus", "New group with " + name, "Choose who else is in it", () -> {
            list.dismiss();
            sheet.go(() -> new GroupPanel(context, made -> build("people.groups")).add(id));
        });
        add.findViewWithTag("chevron").setVisibility(View.GONE);
        list.under((View) groups.getParent());
        list.show(null);
    }

    private void join(Person group, View row)
    {
        Set<Long> members = new LinkedHashSet<>(group.members);
        if (!members.remove(id))
        {
            members.add(id);
        }
        if (people.setMembers(group.id, members))
        {
            FloatingPanel.tick(row, members.contains(id));
            ((TextView) row.findViewWithTag("second")).setText(people.membersOf(people.user(group.id)));
            groups.setText(groupNames());
        }
        else
        {
            GroupPanel.shake(row);
        }
    }

    // ---- Trakt and Guest ----

    private void trakt(boolean connected)
    {
        if (!connected)
        {
            TraktSignIn.show(context, id, () -> rebuild("people.trakt"));
            return;
        }
        Person user = people.user(id);
        PreviewDialog.message(context, "Sign " + user.name + " out of Trakt",
                              "Supernova stops keeping " + user.owns() + " watching in step with Trakt. What is on "
                                  + "Trakt stays there.",
                              false, new String[] {"Stay signed in", "Sign out"}, 0, index -> {
                                  if (index == 1)
                                  {
                                      TraktAccounts.signOut(context, id);
                                      rebuild("people.trakt");
                                  }
                              });
    }

    /** Cleared as the notice goes, so Undo has everything still there to keep. */
    private void clear()
    {
        UndoNotice.started(context, PickerIcons.mark(icon), name + " cleared", "Progress reset; nothing else changed.",
                           () -> {
                           }, () -> UserSwitch.clear(context, id));
    }
}
