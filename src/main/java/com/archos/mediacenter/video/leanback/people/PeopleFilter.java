package com.archos.mediacenter.video.leanback.people;

import android.content.Context;

import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.Tag;
import com.archos.mediacenter.video.people.Titles;
import com.archos.mediacenter.video.people.ViewRules;
import com.archos.mediacenter.video.people.Viewer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;

/**
 * A library page's Users and Tags filters (USERS_TAGS.md, `users-tags-v8/tv/09`): Off · Hide · Only for each. Somebody
 * else starts at Hide, because that is what the view does; Off brings their titles back on this page, Only shows
 * nothing else. The choices belong to the user who made them: another user starts afresh.
 */
public final class PeopleFilter
{
    static final int OFF = 0;
    static final int HIDE = 1;
    static final int ONLY = 2;
    static final String[] STATES = {"Off", "Hide", "Only"};
    private final Context context;
    private final Map<String, Integer> chosen = new TreeMap<>();
    private long viewer;
    /** The last {@link #pool}: a page asks for it several times as it draws. */
    private Snapshot pool;
    private Snapshot poolOf;
    private String poolFor;

    /** {@code kept} is what {@link #encode} gave; anything else is no filter. */
    public PeopleFilter(Context context, String kept)
    {
        this.context = context;
        for (String part : kept.split("\\|"))
        {
            if (part.startsWith("by"))
            {
                viewer = number(part.substring(2));
            }
            else if (part.matches("[ut][0-9]+=[012]"))
            {
                chosen.put(part.substring(0, part.length() - 2), part.charAt(part.length() - 1) - '0');
            }
        }
    }

    private static long number(String words)
    {
        try
        {
            return Long.parseLong(words);
        }
        catch (NumberFormatException damaged)
        {
            return 0;
        }
    }

    public String encode()
    {
        StringBuilder words = new StringBuilder();
        if (active())
        {
            words.append("by").append(viewer);
            chosen.forEach((id, state) -> words.append('|').append(id).append('=').append(state));
        }
        return words.toString();
    }

    public boolean active()
    {
        if (!chosen.isEmpty() && viewer != Viewer.id(context))
        {
            chosen.clear();
        }
        return !chosen.isEmpty();
    }

    public void clear()
    {
        chosen.clear();
    }

    private int state(String id, int usual)
    {
        return active() ? chosen.getOrDefault(id, usual) : usual;
    }

    int state(Person user)
    {
        return state("u" + user.id, Viewer.guest(context) ? OFF : HIDE);
    }

    int state(Tag tag)
    {
        return state("t" + tag.id, OFF);
    }

    void set(Person user, int state)
    {
        put("u" + user.id, state, Viewer.guest(context) ? OFF : HIDE);
    }

    void set(Tag tag, int state)
    {
        put("t" + tag.id, state, OFF);
    }

    private void put(String id, int state, int usual)
    {
        active();
        viewer = Viewer.id(context);
        if (state == usual)
        {
            chosen.remove(id);
        }
        else
        {
            chosen.put(id, state);
        }
    }

    /** Everyone who can be filtered: not the user watching, not Guest. */
    List<Person> others()
    {
        List<Person> others = new ArrayList<>(People.of(context).users());
        others.removeIf(user -> user.guest() || user.id == Viewer.id(context));
        return others;
    }

    /** "Me's view hides Alex and Together. Change who's watching in the top bar."; null when it hides nobody. */
    String note()
    {
        List<String> names = new ArrayList<>();
        for (Person user : others())
        {
            if (state(user) == HIDE)
            {
                names.add(user.name);
            }
        }
        return names.isEmpty() || Viewer.guest(context) ? null
            : Viewer.now(context).name + "'s view hides " + (names.size() > 3 ? "everyone else" : ViewRules.and(names))
                  + ". Change who's watching in the top bar.";
    }

    /** The view with the titles these choices bring back; the same view when they bring none. */
    public Snapshot pool(Snapshot view)
    {
        if (view.hidden.isEmpty())
        {
            return view;
        }
        List<Entry> back = new ArrayList<>(view.hidden);
        back.removeIf(new Pass()::stays);
        if (back.isEmpty())
        {
            return view;
        }
        String made = encode();
        if (view != poolOf || !made.equals(poolFor))
        {
            pool = with(back, view);
            poolOf = view;
            poolFor = made;
        }
        return pool;
    }

    /** What the page still leaves out, for its count. */
    public Snapshot left(Snapshot view)
    {
        Pass now = new Pass();
        List<Entry> out = new ArrayList<>(view.hidden);
        out.removeIf(entry -> !now.stays(entry));
        return with(out, new Snapshot());
    }

    private static Snapshot with(List<Entry> more, Snapshot view)
    {
        Snapshot all = new Snapshot();
        all.movies.addAll(view.movies);
        all.shows.addAll(view.shows);
        all.unmatched.addAll(view.unmatched);
        for (Entry entry : more)
        {
            (entry.media instanceof Tvshow ? all.shows : all.movies).add(entry);
        }
        return all;
    }

    /** The choices as they are now, for all the titles of a page: who is let in, who and what is asked for. */
    private final class Pass implements Predicate<Entry>
    {
        private final People people = People.of(context);
        private final long watching = Viewer.id(context);
        private final boolean all = !active();
        private final Set<Long> notHidden = new HashSet<>();
        private final Set<Long> onlyUsers = new HashSet<>();
        private final Set<Long> onlyTags = new HashSet<>();
        private final Set<Long> hiddenTags = new HashSet<>();

        Pass()
        {
            for (Person user : people.users())
            {
                int state = state(user);
                if (state != HIDE)
                {
                    notHidden.add(user.id);
                }
                if (state == ONLY && !user.guest() && user.id != watching)
                {
                    onlyUsers.add(user.id);
                }
            }
            for (Tag tag : people.tags())
            {
                int state = state(tag);
                if (state != OFF)
                {
                    (state == HIDE ? hiddenTags : onlyTags).add(tag.id);
                }
            }
        }

        /** True while everybody this title belongs to is at Hide. */
        boolean stays(Entry entry)
        {
            return Collections.disjoint(people.usersOf(Titles.of(entry)), notHidden);
        }

        @Override
        public boolean test(Entry entry)
        {
            if (all)
            {
                return true;
            }
            String title = Titles.of(entry);
            Set<Long> owners = people.usersOf(title);
            Set<Long> tags = people.tagsOf(title);
            // Guest sees everybody's until told otherwise; everyone else's view has already left these out.
            boolean hidden = !owners.isEmpty() && !owners.contains(watching) && Collections.disjoint(owners, notHidden);
            return !hidden && Collections.disjoint(tags, hiddenTags)
                && (onlyUsers.isEmpty() || !Collections.disjoint(owners, onlyUsers))
                && (onlyTags.isEmpty() || !Collections.disjoint(tags, onlyTags));
        }
    }

    /** Whether a title belongs on the page: asked once, then used for every title on it. */
    public Predicate<Entry> pass()
    {
        return new Pass();
    }
}
