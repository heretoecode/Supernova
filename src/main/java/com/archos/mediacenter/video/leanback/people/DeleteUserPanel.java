package com.archos.mediacenter.video.leanback.people;

import android.content.Context;
import android.graphics.Color;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.FloatingPanel;
import com.archos.mediacenter.video.leanback.PickerIcons;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.Tag;
import com.archos.mediacenter.video.people.UserViews;
import com.archos.mediacenter.video.people.ViewRules;
import com.archos.mediacenter.video.people.Viewer;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * "Delete Alex?" (USERS_TAGS.md, `users-tags-v8/tv/04`): what goes, where their titles go, what becomes of the tags
 * they made and, when this device opened as them, who it opens as instead. Keep has the remote; no video is deleted.
 */
final class DeleteUserPanel
{
    private final Context context;
    private final People people;
    private final Person user;
    private final Runnable kept;
    private final Runnable deleted;
    private long titlesTo;
    private long nextFirst;
    private final Set<Long> tagsToo = new LinkedHashSet<>();

    DeleteUserPanel(Context context, long user, Runnable kept, Runnable deleted)
    {
        this.context = context;
        this.kept = kept;
        this.deleted = deleted;
        people = People.of(context);
        this.user = people.user(user);
    }

    void show()
    {
        Sheet sheet = new Sheet(context, "Delete " + user.name, kept);
        FloatingPanel panel = sheet.panel;
        List<Person> going = going();
        String titles = "Delete " + user.name + "?";
        text(panel, "people.delete.title", titles, 18, Color.WHITE, 9);
        text(panel, "people.delete.line", user.owns() + " progress goes.", 14, Color.WHITE, 9);
        text(panel, "people.delete.more", more(going), 11, SupernovaStyle.TEXT_SECONDARY, 4);
        titles(panel, going);
        tags(panel);
        if (Viewer.first(context).id == user.id)
        {
            next(panel, going);
        }
        panel.show(panel.foot("people.delete.choice", new String[] {"Keep " + user.name, "Delete " + user.name},
                              new String[] {null, "delete"}, which -> {
                                  if (which == 0)
                                  {
                                      panel.dismiss();
                                  }
                                  else
                                  {
                                      sheet.go(this::delete);
                                  }
                              }));
    }

    private void text(FloatingPanel panel, String tag, String words, float size, int colour, int above)
    {
        TextView text = new TextView(context);
        text.setTag(tag);
        text.setText(words);
        text.setTextSize(size);
        text.setTextColor(colour);
        text.setIncludeFontPadding(false);
        if (size > 14)
        {
            text.setTypeface(SupernovaStyle.LABEL);
        }
        LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(-1, -2);
        at.topMargin = panel.dp(above);
        at.leftMargin = panel.dp(10);
        at.rightMargin = panel.dp(10);
        panel.body.addView(text, at);
    }

    /** With this user: the groups that would be left with one person. */
    private List<Person> going()
    {
        List<Person> all = new ArrayList<>();
        all.add(user);
        for (Person group : people.groupsOf(user.id))
        {
            if (group.members.size() <= 2)
            {
                all.add(group);
            }
        }
        return all;
    }

    /** "Together goes too: a group needs two people. No videos are deleted." */
    private static String more(List<Person> going)
    {
        List<String> groups = new ArrayList<>();
        going.subList(1, going.size()).forEach(group -> groups.add(group.name));
        String too = groups.isEmpty() ? "" : ViewRules.and(groups) + (groups.size() == 1 ? " goes" : " go")
            + " too: a group needs two people. ";
        return too + "No videos are deleted.";
    }

    /** Where they go: a group that stays, then the others, then nobody in particular. */
    private void titles(FloatingPanel panel, List<Person> going)
    {
        Set<String> theirs = new HashSet<>();
        going.forEach(one -> theirs.addAll(people.titlesOf(one.id)));
        int count = UserViews.here(theirs);
        if (theirs.isEmpty())
        {
            return;
        }
        List<Person> places = new ArrayList<>(people.groupsOf(user.id));
        people.groups().forEach(group -> {
            if (!places.contains(group))
            {
                places.add(group);
            }
        });
        places.addAll(people.people());
        places.removeAll(going);
        String[] options = new String[places.size() + 1];
        for (int i = 0; i < places.size(); i++)
        {
            options[i] = "Move to " + places.get(i).name;
        }
        options[places.size()] = "Leave untagged";
        titlesTo = places.isEmpty() ? 0 : places.get(0).id;
        panel.heading(user.owns() + (count == 0 ? " Titles" : count == 1 ? " Title" : " " + count + " Titles"));
        panel.chips("people.delete.titles", PickerIcons.mark(Person.GROUP_ICON), "Where they go", options, 0,
                    which -> titlesTo = which < places.size() ? places.get(which).id : 0);
    }

    private void tags(FloatingPanel panel)
    {
        List<Tag> made = people.madeBy(user.id);
        if (made.isEmpty())
        {
            return;
        }
        panel.heading("Tags " + user.name + " Made");
        for (Tag tag : made)
        {
            panel.chips("people.delete.tag:" + tag.id, PickerIcons.mark(tag.icon), tag.name,
                        PeopleWords.titles(PeopleWords.count(people, tag)), new String[] {"Keep", "Delete"}, 0,
                        which -> {
                            if (which == 0)
                            {
                                tagsToo.remove(tag.id);
                            }
                            else
                            {
                                tagsToo.add(tag.id);
                            }
                        });
        }
    }

    private void next(FloatingPanel panel, List<Person> going)
    {
        List<Person> others = people.users();
        others.removeAll(going);
        String[] names = new String[others.size()];
        for (int i = 0; i < names.length; i++)
        {
            names[i] = others.get(i).name;
        }
        nextFirst = others.get(0).id;
        panel.heading("This Device");
        panel.chips("people.delete.default", PickerIcons.MARK + "Monitor", "New default user", names, 0,
                    which -> nextFirst = others.get(which).id);
    }

    private void delete()
    {
        if (nextFirst > 0)
        {
            Viewer.setFirst(context, nextFirst);
        }
        GroupPanel.gone(context, people.delete(user.id, titlesTo, tagsToo));
        deleted.run();
    }
}
