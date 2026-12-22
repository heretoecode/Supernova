package com.archos.mediacenter.video.people;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/** Who sees what (settled 30 Nov): a user's view is their own titles plus untagged ones; Guest sees everything. */
public final class ViewRules
{
    private ViewRules()
    {
    }

    /** True when a title of these users is in this user's view. Search always finds it, whatever this says. */
    public static boolean sees(Person viewer, Set<Long> owners)
    {
        return viewer == null || viewer.guest() || owners.isEmpty() || owners.contains(viewer.id);
    }

    /** Whose progress a play counts for: the viewer's own, and for a group every member's. */
    public static Set<Long> countsFor(Person viewer)
    {
        return viewer.group() ? viewer.members : Collections.emptySet();
    }

    /** "Alex", "Alex and Me", "Alex, Jo and Me". */
    public static String and(Collection<String> names)
    {
        List<String> all = List.copyOf(names);
        if (all.size() < 2)
        {
            return all.isEmpty() ? "" : all.get(0);
        }
        return String.join(", ", all.subList(0, all.size() - 1)) + " and " + all.get(all.size() - 1);
    }
}
