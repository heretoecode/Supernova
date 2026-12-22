package com.archos.mediacenter.video.leanback.people;

import android.content.Context;

import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.Tag;
import com.archos.mediacenter.video.people.UserViews;
import com.archos.mediacenter.video.people.ViewRules;
import com.archos.mediacenter.video.people.Viewer;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** What users and tags say about themselves, the same words wherever they are listed (USERS_TAGS.md). */
public final class PeopleWords
{
    static final String DEFAULT = "Default user on this device";
    static final String GUEST = "Watches anything; changes nothing";
    private static final String[] MONTHS = {
        "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    };

    private PeopleWords()
    {
    }

    static String titles(int count)
    {
        return count == 0 ? "No titles yet" : count == 1 ? "1 title" : count + " titles";
    }

    static int count(People people, Person user)
    {
        return UserViews.here(people.titlesOf(user.id));
    }

    static int count(People people, Tag tag)
    {
        return UserViews.here(people.titlesWith(tag.id));
    }

    /** Under a name in the switcher: only what helps to choose; nothing for a person who isn't the default. */
    public static String choosing(Context context, People people, Person user)
    {
        if (user.guest())
        {
            return GUEST;
        }
        if (Viewer.first(context).id == user.id)
        {
            return DEFAULT;
        }
        return user.group() ? people.membersOf(user) : "";
    }

    /** Under a name in Edit users and tags: "14 titles · in Together", "Alex and Me · 62 titles". */
    static String editing(Context context, People people, Person user)
    {
        if (user.guest())
        {
            return GUEST;
        }
        if (user.group())
        {
            return people.membersOf(user) + " · " + titles(count(people, user));
        }
        if (Viewer.first(context).id == user.id)
        {
            return DEFAULT;
        }
        return titles(count(people, user)) + groups(people, user, false);
    }

    /** Under the name on a user's own panel: "14 titles · in Together with Me". */
    static String about(People people, Person user)
    {
        if (user.guest())
        {
            return GUEST;
        }
        if (user.group())
        {
            return "Group · " + titles(count(people, user)) + " · watched here counts for each member";
        }
        return titles(count(people, user)) + groups(people, user, true);
    }

    /** " · in Together with Me"; with several groups, only their names. */
    private static String groups(People people, Person user, boolean with)
    {
        List<Person> groups = people.groupsOf(user.id);
        if (groups.isEmpty())
        {
            return "";
        }
        List<String> names = new ArrayList<>();
        groups.forEach(group -> names.add(group.name));
        String in = " · in " + ViewRules.and(names);
        if (!with || groups.size() > 1)
        {
            return in;
        }
        List<Long> others = new ArrayList<>(groups.get(0).members);
        others.remove(user.id);
        return in + " with " + names(people, others);
    }

    static String names(People people, Iterable<Long> users)
    {
        List<String> names = new ArrayList<>();
        for (Long id : users)
        {
            if (people.user(id) != null)
            {
                names.add(people.user(id).name);
            }
        }
        return ViewRules.and(names);
    }

    /** "24 titles · on Home in season". */
    static String tag(People people, Tag tag)
    {
        String home = tag.home.equals(Tag.SEASON) ? " · on Home in season" : tag.home.equals(Tag.ALWAYS)
            ? " · on Home" : "";
        return titles(count(people, tag)) + home;
    }

    static String madeBy(People people, Tag tag)
    {
        Person maker = people.user(tag.madeBy);
        return titles(count(people, tag)) + (maker == null ? "" : " · made by " + maker.name);
    }

    /** 1201 is "1 Dec". */
    static String day(int day)
    {
        return day % 100 + " " + MONTHS[Math.max(1, Math.min(12, day / 100)) - 1];
    }

    static String month(int month)
    {
        return MONTHS[month - 1];
    }

    /** A title's users and tags, as they read under Tags in a menu: "Me · Classics". */
    static String of(People people, String title)
    {
        List<String> names = new ArrayList<>();
        Set<Long> users = people.usersOf(title);
        for (Person user : people.users())
        {
            if (users.contains(user.id))
            {
                names.add(user.name);
            }
        }
        Set<Long> tags = people.tagsOf(title);
        for (Tag tag : people.tags())
        {
            if (tags.contains(tag.id))
            {
                names.add(tag.name);
            }
        }
        return names.isEmpty() ? "None yet" : String.join(" · ", names);
    }
}
