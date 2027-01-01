package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.Titles;
import com.archos.mediacenter.video.people.UserViews;
import com.archos.mediacenter.video.people.Viewer;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/** Surprise me (#371; `ai-picks-v1/tv/01`, `02`): what was asked for, which titles fit it, and which one it will be. */
final class SurpriseMe
{
    /** Tests put one here that always deals the same. */
    static Random chance = new Random();

    static final String[] LENGTHS = {"Any", "Under 90 min", "Under 2 hours"};
    private static final long[] UNDER = {0, TimeUnit.MINUTES.toMillis(90), TimeUnit.HOURS.toMillis(2)};
    /** "Rated at least": Any, then these out of ten. */
    static final int[] RATINGS = {0, 5, 6, 7, 8, 9};

    private static final String EVENING = "supernova_surprise_evening";
    private static final String SHOWN = "supernova_surprise_shown";

    private final Context context;
    private final Snapshot library;
    /** Which titles of a library belong to the page it was pressed on. */
    private final Function<Snapshot, List<Entry>> page;

    boolean unwatched = true;
    String genre = "";
    int length;
    int rating;
    /** 0 for whoever is watching. */
    long user;
    /** 0 for no tag. */
    long tag;

    SurpriseMe(Context context, Snapshot library, Function<Snapshot, List<Entry>> page)
    {
        this.context = context;
        this.library = library;
        this.page = page;
    }

    /** The same wishes again, for the library as it is now. */
    SurpriseMe again(Snapshot now)
    {
        SurpriseMe next = new SurpriseMe(context, now, page);
        next.unwatched = unwatched;
        next.genre = genre;
        next.length = length;
        next.rating = rating;
        next.user = People.of(context).user(user) == null ? 0 : user;
        next.tag = People.of(context).tag(tag) == null ? 0 : tag;
        return next;
    }

    /** Everything on the page for whoever it is for, before any other wish. */
    List<Entry> pool()
    {
        Person other = user == 0 || user == Viewer.id(context) ? null : People.of(context).user(user);
        List<Entry> all = page.apply(other == null ? library : UserViews.as(context, library, other));
        if (tag == 0)
        {
            return all;
        }
        Set<String> tagged = People.of(context).titlesWith(tag);
        List<Entry> with = new ArrayList<>();
        for (Entry entry : all)
        {
            if (tagged.contains(Titles.of(entry)))
            {
                with.add(entry);
            }
        }
        return with;
    }

    boolean anyFilms()
    {
        for (Entry entry : page.apply(library))
        {
            if (entry.media instanceof Movie)
            {
                return true;
            }
        }
        return false;
    }

    private boolean fits(Entry entry)
    {
        boolean inTime = length == 0
            || entry.media instanceof Movie && entry.runtime > 0 && entry.runtime < UNDER[length];
        return (!unwatched || TonightRows.unopened(entry)) && inTime
            && TonightRows.rating(entry) >= RATINGS[rating]
            && (genre.isEmpty() || PreviewGenres.parseJoined(entry.genres).contains(genre));
    }

    /** What may still be picked this evening: what fits, less what it has already offered. */
    List<Entry> fitting(long now)
    {
        Set<String> shown = shown(now);
        List<Entry> fitting = new ArrayList<>();
        for (Entry entry : pool())
        {
            if (fits(entry) && !shown.contains(entry.key()))
            {
                fitting.add(entry);
            }
        }
        return fitting;
    }

    /** One of them, not to be offered again this evening; null when nothing is left. */
    Entry pick(long now, Random chance)
    {
        List<Entry> fitting = fitting(now);
        if (fitting.isEmpty())
        {
            return null;
        }
        Entry picked = fitting.get(chance.nextInt(fitting.size()));
        Set<String> shown = new HashSet<>(shown(now));
        shown.add(picked.key());
        prefs().edit().putLong(EVENING, TonightRows.evening(now)).putStringSet(SHOWN, shown).apply();
        return picked;
    }

    private Set<String> shown(long now)
    {
        return prefs().getLong(EVENING, 0) == TonightRows.evening(now)
            ? prefs().getStringSet(SHOWN, new HashSet<>()) : new HashSet<>();
    }

    private SharedPreferences prefs()
    {
        return PreferenceManager.getDefaultSharedPreferences(context);
    }

    /** "Unwatched · under 2 hours · rated 7 or more · added 3 weeks ago": why it fits, and how long it has waited. */
    String why(Entry entry, long now)
    {
        List<String> reasons = new ArrayList<>();
        if (unwatched)
        {
            reasons.add("unwatched");
        }
        if (!genre.isEmpty())
        {
            reasons.add(genre);
        }
        if (length > 0)
        {
            reasons.add(LENGTHS[length].replace("Under", "under").replace("min", "minutes"));
        }
        if (rating > 0)
        {
            reasons.add("rated " + RATINGS[rating] + " or more");
        }
        if (entry.added > 0)
        {
            reasons.add("added " + ago(now - LibraryChoices.millis(entry.added)));
        }
        String line = String.join(" · ", reasons);
        return line.isEmpty() ? "" : Character.toUpperCase(line.charAt(0)) + line.substring(1);
    }

    /** "today", "yesterday", "5 days ago", "3 weeks ago", "4 months ago", "2 years ago". */
    static String ago(long ms)
    {
        long days = Math.max(0, TimeUnit.MILLISECONDS.toDays(ms));
        if (days < 2)
        {
            return days == 0 ? "today" : "yesterday";
        }
        return days < 14 ? count(days, "day") : days < 61 ? count(days / 7, "week")
            : days < 365 ? count(days / 30, "month") : count(days / 365, "year");
    }

    private static String count(long many, String what)
    {
        return many + " " + what + (many == 1 ? "" : "s") + " ago";
    }
}
