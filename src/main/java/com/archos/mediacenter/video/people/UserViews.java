package com.archos.mediacenter.video.people;

import android.content.Context;

import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;

/**
 * The library as the present user sees it: their own titles plus untagged ones. The library itself is always read and
 * kept whole (Search, Files, health, storage and backups work on everything); a page asks for its view as it shows.
 */
public final class UserViews
{
    private static Snapshot lastWhole;
    private static Snapshot lastView;
    private static long lastUser = -1;
    private static int lastVersion = -1;

    private UserViews()
    {
    }

    /** False for a library read as another user: their progress is never shown as this one's. */
    public static boolean current(Context context, Snapshot library)
    {
        Snapshot whole = library.whole == null ? library : library.whole;
        return whole.viewer == 0 || whole.viewer == Viewer.id(context);
    }

    /** The same library again when there is nothing to hide, so one user alone never notices any of this. */
    public static synchronized Snapshot of(Context context, Snapshot library)
    {
        if (library == null || !current(context, library))
        {
            return null;
        }
        Snapshot whole = library.whole == null ? library : library.whole;
        Person viewer = Viewer.now(context);
        People people = People.of(context);
        if (viewer.guest() || !people.anyOwned())
        {
            lastWhole = null;
            lastView = null;
            return whole;
        }
        int version = people.version();
        if (whole == lastWhole && viewer.id == lastUser && version == lastVersion)
        {
            return lastView;
        }
        lastView = view(whole, people, viewer);
        lastWhole = whole;
        lastUser = viewer.id;
        lastVersion = version;
        return lastView;
    }

    /**
     * The library as another user may see it, for something kept for them alone (their rows on the Shield's home
     * screen). Its progress is still that of whoever is watching.
     */
    public static Snapshot as(Context context, Snapshot library, Person user)
    {
        return view(library.whole == null ? library : library.whole, People.of(context), user);
    }

    static Snapshot view(Snapshot whole, People people, Person viewer)
    {
        Snapshot view = new Snapshot();
        view.whole = whole;
        // Every file, whoever's: Library Care, storage and the lookups behind a page's details need them all.
        view.technical.addAll(whole.technical);
        view.episodes.addAll(whole.episodes);
        view.unmatched.addAll(whole.unmatched);
        Map<Entry, Boolean> known = new HashMap<>();
        keep(whole.movies, view.movies, view.hidden, people, viewer, known);
        keep(whole.shows, view.shows, view.hidden, people, viewer, known);
        keep(whole.featured, view.featured, null, people, viewer, known);
        keep(whole.recent, view.recent, null, people, viewer, known);
        keep(whole.played, view.played, null, people, viewer, known);
        keep(whole.watched, view.watched, null, people, viewer, known);
        keep(whole.continuingMovies, view.continuingMovies, null, people, viewer, known);
        keep(whole.continuingShows, view.continuingShows, null, people, viewer, known);
        return view;
    }

    private static void keep(List<Entry> from, List<Entry> to, List<Entry> hidden, People people, Person viewer,
                             Map<Entry, Boolean> known)
    {
        for (Entry entry : from)
        {
            if (known.computeIfAbsent(entry, one -> people.sees(viewer, Titles.of(one))))
            {
                to.add(entry);
            }
            else if (hidden != null)
            {
                hidden.add(entry);
            }
        }
    }

    /**
     * After each full read of the library, on its worker: a file that has since been matched keeps the users and tags
     * it was given without a match, then the folder rules give their new videos away. Quick when there is neither.
     */
    public static void afterRead(Context context, Snapshot whole)
    {
        People people = People.of(context);
        if (people.anyUnmatched())
        {
            follow(people, whole);
        }
        for (FolderRule rule : people.rules())
        {
            Set<String> changed = people.applyRule(rule, titlesIn(whole, rule.folder));
            if (!changed.isEmpty())
            {
                Diagnostics.event("folder_rule_applied", "for", rule.user > 0 ? "user" : "tag", "titles",
                                  changed.size());
            }
        }
    }

    /** Each matched file is asked for its old name once, until something is given or taken again. */
    private static synchronized void follow(People people, Snapshot whole)
    {
        int state = people.version();
        Set<Long> known = people.followedAt == state ? people.followed : Collections.emptySet();
        Set<String> seen = new HashSet<>();
        Set<Long> followed = new HashSet<>();
        Map<String, String> matched = new LinkedHashMap<>();
        for (Entry entry : whole.technical)
        {
            String title = entry.onlineId > 0 && entry.media instanceof Video ? Titles.of(entry) : null;
            if (title == null)
            {
                continue;
            }
            long file = ((Video) entry.media).getId();
            followed.add(file);
            if (known.contains(file))
            {
                continue;
            }
            String before = entry.media instanceof Episode ? Titles.show(0, ((Episode) entry.media).getShowName())
                                                           : Titles.movie(0, entry.path);
            if (before != null && seen.add(before) && !before.equals(title) && people.knows(before))
            {
                matched.put(before, title);
            }
        }
        people.followed = followed;
        people.followedAt = matched.isEmpty() ? state : 0;
        people.moved(matched);
    }

    /** The titles with a file in this folder or anywhere under it. */
    public static Set<String> titlesIn(Snapshot whole, String folder)
    {
        Set<String> found = new LinkedHashSet<>();
        for (Entry entry : whole.technical)
        {
            String title = entry.path != null && entry.path.startsWith(folder) ? Titles.of(entry) : null;
            if (title != null)
            {
                found.add(title);
            }
        }
        return found;
    }

    /** Known by name only: an old library isn't kept in memory for the sake of a count. */
    private static WeakReference<Snapshot> lastCounted = new WeakReference<>(null);
    private static Set<String> lastTitles = Collections.emptySet();

    /** How many of these are still in the library: a title that was removed keeps its user, but isn't counted. */
    public static synchronized int here(Collection<String> titles)
    {
        Snapshot library = PreviewLibraryLoader.memoryCache();
        Snapshot whole = library == null || library.whole == null ? library : library.whole;
        if (whole == null)
        {
            return titles.size();
        }
        if (whole != lastCounted.get())
        {
            lastTitles = names(whole);
            lastCounted = new WeakReference<>(whole);
        }
        int count = 0;
        for (String title : titles)
        {
            count += lastTitles.contains(title) ? 1 : 0;
        }
        return count;
    }

    /** Every title that has a file here; a show's name is made once, not for each of its episodes. */
    private static Set<String> names(Snapshot whole)
    {
        Set<String> found = new HashSet<>();
        Set<Long> shows = new HashSet<>();
        for (Entry entry : whole.technical)
        {
            if (!(entry.media instanceof Episode) || entry.show <= 0 || shows.add(entry.show))
            {
                found.add(Titles.of(entry));
            }
        }
        return found;
    }

    /** Films and shows, each once, whoever's they are. */
    public static List<Entry> everything(Snapshot library)
    {
        Snapshot whole = library.whole == null ? library : library.whole;
        List<Entry> all = new ArrayList<>(whole.movies);
        all.addAll(whole.shows);
        return all;
    }

    /** The online numbers of films (or shows) that are here but outside this user's view. */
    public static Set<Long> othersOnline(Context context, Snapshot library, boolean shows)
    {
        Set<Long> found = new HashSet<>();
        Snapshot view = of(context, library);
        for (Entry entry : view == null ? new ArrayList<Entry>() : view.hidden)
        {
            if (entry.media instanceof Tvshow == shows && entry.onlineId > 0)
            {
                found.add(entry.onlineId);
            }
        }
        return found;
    }

    /** "12 hidden by Me" on Movies or TV Shows. */
    public static int hidden(Snapshot view, boolean shows)
    {
        int count = 0;
        for (Entry entry : view.hidden)
        {
            if (entry.media instanceof Tvshow == shows)
            {
                count++;
            }
        }
        return count;
    }
}
