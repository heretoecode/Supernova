package com.archos.mediacenter.video.people;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/** A user (USERS_TAGS.md): a person, a group of two or more people, or Guest. */
public final class Person
{
    public static final String PERSON = "person";
    public static final String GROUP = "group";
    public static final String GUEST = "guest";
    /** Everything watched before users arrived is the first user's. */
    public static final long FIRST = 1;

    /** The icon picker's names (USERS_TAGS.md): what each kind of user starts with. */
    public static final String PERSON_ICON = "Person";
    public static final String GROUP_ICON = "Two people";
    public static final String GUEST_ICON = "Guest";

    public final long id;
    public final String kind;
    public final String name;
    public final String icon;
    /** Who is in a group; empty for anyone else. */
    public final Set<Long> members;

    public Person(long id, String kind, String name, String icon, Collection<Long> members)
    {
        this.id = id;
        this.kind = kind;
        this.name = name;
        this.icon = icon;
        this.members = Collections.unmodifiableSet(new LinkedHashSet<>(members));
    }

    public boolean group()
    {
        return kind.equals(GROUP);
    }

    public boolean guest()
    {
        return kind.equals(GUEST);
    }

    public boolean person()
    {
        return kind.equals(PERSON);
    }

    /** "Alex's", "James'": whose it is. */
    public String owns()
    {
        return owns(name);
    }

    public static String owns(String name)
    {
        return name.endsWith("s") || name.endsWith("S") ? name + "’" : name + "’s";
    }
}
