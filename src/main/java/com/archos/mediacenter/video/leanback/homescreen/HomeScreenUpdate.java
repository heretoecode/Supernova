package com.archos.mediacenter.video.leanback.homescreen;

import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.SystemClock;

import androidx.tvprovider.media.tv.TvContractCompat.PreviewPrograms;
import androidx.tvprovider.media.tv.TvContractCompat.WatchNextPrograms;

import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.HomeRowTitles;
import com.archos.mediacenter.video.leanback.MainActivityLeanback;
import com.archos.mediacenter.video.leanback.PreviewDiscovery;
import com.archos.mediacenter.video.leanback.PreviewHomeRows;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.PreviewPages;
import com.archos.mediacenter.video.leanback.homescreen.HomeScreenRows.Choice;
import com.archos.mediacenter.video.leanback.homescreen.HomeScreenStore.There;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.Tag;
import com.archos.mediacenter.video.people.TagRows;
import com.archos.mediacenter.video.people.UserViews;
import com.archos.mediacenter.video.people.Viewer;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * One update of the home screen (HOME_SCREEN_ROWS.md › Behaviour): the chosen rows with up to 20 titles each in Home's
 * order, and Play Next. What a user may not see never gets there, because it goes by that user's view of the library.
 */
final class HomeScreenUpdate
{
    static final int TITLES = 20;
    private static final long STARTED_MS = 2 * 60_000L;
    static final String NAME = "Supernova · ";

    private final Context app;
    private final SharedPreferences prefs;
    private final HomeScreenStore store;
    private final Set<String> pictures = new HashSet<>();
    private final Person of;
    /** False while somebody else is watching than the one user the rows are for: what they watched isn't at hand. */
    private final boolean own;
    private final Snapshot view;
    private final PreviewHomeRows home;
    private int written;
    private int shownTitles;

    private HomeScreenUpdate(Context app, HomeScreenStore store, Snapshot library)
    {
        this.app = app;
        this.store = store;
        prefs = HomeScreen.prefs(app);
        Person viewer = Viewer.now(app);
        of = rowsFor(People.of(app), prefs.getString(HomeScreen.FOR, HomeScreen.WHOEVER), viewer);
        own = of.id == viewer.id;
        view = own ? UserViews.of(app, library) : UserViews.as(app, library, of);
        home = PreviewHomeRows.toRead(app);
    }

    static void run(Context app, HomeScreenStore store, Snapshot library, String why)
    {
        long began = SystemClock.elapsedRealtime();
        HomeScreenUpdate update = new HomeScreenUpdate(app, store, library);
        if (update.view == null)
        {
            return;
        }
        int rows = update.rows();
        int playNext = update.playNext();
        HomeScreenPictures.keepOnly(app, update.pictures);
        Diagnostics.event("home_screen_updated", "why", why, "rows", rows, "titles", update.shownTitles, "play_next",
                          playNext, "written", update.written, "elapsed_ms", SystemClock.elapsedRealtime() - began);
    }

    /** The user chosen in "Rows for", or whoever is watching; also when that user is no longer there. */
    static Person rowsFor(People people, String chosen, Person viewer)
    {
        for (Person user : people.users())
        {
            if (Long.toString(user.id).equals(chosen))
            {
                return user;
            }
        }
        return viewer;
    }

    private int rows()
    {
        Set<String> wanted = HomeScreen.rows(prefs);
        Set<String> off = new HashSet<>();
        Set<String> shown = new HashSet<>(prefs.getStringSet(HomeScreen.SHOWN, Set.of()));
        Map<String, There> there = store.rows();
        Map<Tag, List<Entry>> tags = TagRows.of(app, view, TagRows.today());
        boolean charts = wanted.contains("trending") || wanted.contains("popular");
        HomeRowTitles titles = new HomeRowTitles(home, view, charts ? PreviewDiscovery.load(app)
                                                                    : new PreviewDiscovery());
        int count = 0;
        for (Choice choice : HomeScreenRows.of(app, home))
        {
            There row = there.remove(choice.id);
            if (!wanted.contains(choice.id))
            {
                remove(row);
                continue;
            }
            if (row != null && !row.seen && !choice.id.equals(HomeScreen.asking))
            {
                // Taken off on the Shield itself, or Android never showed it: that is a no, and its switch goes off.
                Diagnostics.event(shown.remove(choice.id) ? "home_screen_row_taken_off" : "home_screen_row_asked",
                                  "row", kind(choice), "allowed", false);
                off.add(choice.id);
                remove(row);
                continue;
            }
            List<Entry> entries = choice.tag != null ? named(tags, choice.tag) : titles(titles, choice.row);
            if (entries == null || row == null && entries.isEmpty())
            {
                // Nothing to say about it now (it goes by what another user watched), or nothing to show yet.
                if (row != null)
                {
                    pictures.addAll(store.pictures(row));
                    count++;
                }
                continue;
            }
            String name = NAME + (choice.id.equals("similar") ? titles.name(choice.row) : choice.name);
            row = put(row, choice.id, name);
            if (row == null)
            {
                continue;
            }
            if (row.seen)
            {
                shown.add(choice.id);
            }
            written += store.titles(row, programs(entries));
            shownTitles += Math.min(TITLES, entries.size());
            count++;
        }
        for (There gone : there.values())
        {
            // The Home row is hidden or deleted.
            off.add(gone.row);
            shown.remove(gone.row);
            remove(gone);
        }
        // Only what this update turned off: a switch may have been turned on in Settings meanwhile.
        HomeScreen.choose(prefs, shown, off);
        return count;
    }

    private void remove(There row)
    {
        if (row != null)
        {
            store.remove(row);
            written++;
        }
    }

    private There put(There row, String id, String name)
    {
        if (row == null)
        {
            There made = store.add(id, name, supernova(app));
            if (made != null)
            {
                store.show(made);
                written++;
            }
            return made;
        }
        if (!name.equals(row.name))
        {
            store.rename(row, name);
            written++;
        }
        return row;
    }

    private static List<Entry> named(Map<Tag, List<Entry>> tags, Tag tag)
    {
        for (Map.Entry<Tag, List<Entry>> row : tags.entrySet())
        {
            if (row.getKey().id == tag.id)
            {
                return row.getValue();
            }
        }
        return Collections.emptyList();
    }

    /** Null when only the user the rows are for can say, and somebody else is watching. */
    private List<Entry> titles(HomeRowTitles titles, PreviewHomeRows.Row row)
    {
        if (!own && row.id.equals("recent"))
        {
            return view.recent;
        }
        return !own && (row.id.equals("watched") || row.id.equals("similar")) ? null : titles.of(row);
    }

    /** What Diagnostics may say of a row: never the name somebody gave it. */
    static String kind(Choice choice)
    {
        return choice.tag != null ? "tag" : choice.row.custom() ? "own" : choice.id;
    }

    private List<ContentValues> programs(List<Entry> entries)
    {
        List<ContentValues> programs = new ArrayList<>();
        Set<String> there = new HashSet<>();
        for (Entry entry : entries)
        {
            if (programs.size() == TITLES)
            {
                break;
            }
            if (there.add(entry.key()))
            {
                ContentValues title = title(entry, own ? HomeRowTitles.line(entry) : HomeRowTitles.kind(entry));
                title.put(PreviewPrograms.COLUMN_INTENT_URI,
                          HomeScreenOpen.details(app, entry.key(), of.id).toUri(Intent.URI_INTENT_SCHEME));
                programs.add(title);
            }
        }
        return programs;
    }

    private ContentValues title(Entry entry, String line)
    {
        ContentValues title = new ContentValues();
        title.put(PreviewPrograms.COLUMN_INTERNAL_PROVIDER_ID, entry.key());
        title.put(PreviewPrograms.COLUMN_TYPE, type(entry));
        title.put(PreviewPrograms.COLUMN_TITLE, PreviewPages.displayName(entry));
        title.put(PreviewPrograms.COLUMN_SHORT_DESCRIPTION, line);
        Uri picture = HomeScreenPictures.of(app, entry.backdrop != null ? entry.backdrop
                                                                         : entry.media.getPosterUri());
        pictures.add(picture.getLastPathSegment());
        title.put(PreviewPrograms.COLUMN_POSTER_ART_URI, picture.toString());
        title.put(PreviewPrograms.COLUMN_POSTER_ART_ASPECT_RATIO, PreviewPrograms.ASPECT_RATIO_16_9);
        return title;
    }

    private static int type(Entry entry)
    {
        if (entry.media instanceof Episode)
        {
            return PreviewPrograms.TYPE_TV_EPISODE;
        }
        return entry.media instanceof Tvshow ? PreviewPrograms.TYPE_TV_SERIES
            : entry.media instanceof Movie ? PreviewPrograms.TYPE_MOVIE : PreviewPrograms.TYPE_CLIP;
    }

    private int playNext()
    {
        if (!prefs.getBoolean(HomeScreen.PLAY_NEXT, true))
        {
            written += store.playNext(Collections.emptyList());
            return 0;
        }
        if (!own)
        {
            // Theirs stay as they left them; anybody else's never show under their name.
            if (prefs.getLong(HomeScreen.OWNER, 0) != of.id)
            {
                written += store.playNext(Collections.emptyList());
            }
            else
            {
                pictures.addAll(store.playNextPictures());
            }
            return 0;
        }
        List<Entry> continuing = new HomeRowTitles(home, view, new PreviewDiscovery()).continuing();
        Map<String, Long> out = takenOut(continuing);
        List<ContentValues> programs = new ArrayList<>();
        for (Entry entry : continuing)
        {
            Long before = out.get(entry.key());
            if (carriesOn(entry, watchedOf(entry)) && (before == null || watchedAt(entry) > before))
            {
                programs.add(next(entry));
            }
        }
        written += store.playNext(programs);
        prefs.edit().putLong(HomeScreen.OWNER, of.id).putString(HomeScreen.TAKEN_OUT, new JSONObject(out).toString())
            .apply();
        return programs.size();
    }

    /** Titles somebody took out of Play Next on the Shield stay out until they are watched again. */
    private Map<String, Long> takenOut(List<Entry> continuing)
    {
        Map<String, Long> known = new HashMap<>();
        if (prefs.getLong(HomeScreen.OWNER, of.id) == of.id)
        {
            try
            {
                JSONObject kept = new JSONObject(prefs.getString(HomeScreen.TAKEN_OUT, "{}"));
                for (Iterator<String> keys = kept.keys(); keys.hasNext();)
                {
                    String key = keys.next();
                    known.put(key, kept.getLong(key));
                }
            }
            catch (JSONException unreadable)
            {
                known.clear();
            }
        }
        Set<String> now = store.takenOut();
        Map<String, Long> out = new HashMap<>();
        for (Entry entry : continuing)
        {
            Long before = now.contains(entry.key()) ? Long.valueOf(watchedAt(entry)) : known.get(entry.key());
            if (before != null)
            {
                out.put(entry.key(), before);
            }
        }
        return out;
    }

    private int watchedOf(Entry entry)
    {
        for (Entry show : view.shows)
        {
            if (show.key().equals(entry.key()))
            {
                return show.watchedEpisodes;
            }
        }
        return 0;
    }

    /** Started for over 2 minutes and under 90% through; or the next episode of a show some of which was watched. */
    static boolean carriesOn(Entry entry, int watchedEpisodes)
    {
        if (!(entry.media instanceof Video))
        {
            return false;
        }
        long at = ((Video) entry.media).getResumeMs();
        long length = ((Video) entry.media).getDurationMs();
        if (at > STARTED_MS)
        {
            return length <= 0 || at < length * .9;
        }
        return entry.media instanceof Episode && watchedEpisodes > 0;
    }

    private static long watchedAt(Entry entry)
    {
        // The library keeps seconds; Android wants milliseconds.
        return entry.playedAt > 100_000_000_000L ? entry.playedAt : entry.playedAt * 1000;
    }

    private ContentValues next(Entry entry)
    {
        Video video = (Video) entry.media;
        ContentValues title = title(entry, HomeRowTitles.line(entry));
        boolean started = video.getResumeMs() > STARTED_MS;
        title.put(WatchNextPrograms.COLUMN_WATCH_NEXT_TYPE,
                  started ? WatchNextPrograms.WATCH_NEXT_TYPE_CONTINUE : WatchNextPrograms.WATCH_NEXT_TYPE_NEXT);
        title.put(WatchNextPrograms.COLUMN_LAST_ENGAGEMENT_TIME_UTC_MILLIS, watchedAt(entry));
        if (started && video.getDurationMs() > 0)
        {
            title.put(WatchNextPrograms.COLUMN_LAST_PLAYBACK_POSITION_MILLIS, (int) video.getResumeMs());
            title.put(WatchNextPrograms.COLUMN_DURATION_MILLIS, (int) video.getDurationMs());
        }
        if (video instanceof Episode)
        {
            Episode episode = (Episode) video;
            title.put(WatchNextPrograms.COLUMN_SEASON_DISPLAY_NUMBER, Integer.toString(episode.getSeasonNumber()));
            title.put(WatchNextPrograms.COLUMN_EPISODE_DISPLAY_NUMBER, Integer.toString(episode.getEpisodeNumber()));
        }
        title.put(PreviewPrograms.COLUMN_INTENT_URI,
                  HomeScreenOpen.play(app, video.getId(), of.id).toUri(Intent.URI_INTENT_SCHEME));
        return title;
    }

    static Intent supernova(Context app)
    {
        return new Intent(app, MainActivityLeanback.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }
}
