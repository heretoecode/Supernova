package com.archos.mediacenter.video.leanback.files;

import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;

import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.people.Rematch;
import com.archos.mediaprovider.video.PersonalVideoActions;
import com.archos.mediaprovider.video.VideoStore;
import com.archos.mediascraper.BaseTags;
import com.archos.mediascraper.EpisodeTags;
import com.archos.mediascraper.ScrapeDetailResult;
import com.archos.mediascraper.Scraper;
import com.archos.mediascraper.TagsFactory;
import com.archos.mediascraper.preprocess.SearchInfo;
import com.archos.mediascraper.preprocess.SearchPreprocessor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * P6 (a) repair and P59 (owner, 4 Dec 2026; BRIEF_0158_D §2). After the matcher fix, every title in Not matched and
 * every title whose match looks wrong (MatchSanity: its show or film shares no word with its file or folder) is looked
 * up again with the fixed matcher; where the new match agrees with the name in the file or folder it is applied by
 * itself, with no press. Watch history stays: it lives on the file, not the match. Whatever this can't settle stays
 * for Accept all best guesses, which applies the same look-ups on a press and can be undone exactly.
 */
public final class MatchRepair
{
    /** One title as the library holds it. */
    public record Title(long id, Uri file, long scraperId, int scraperType, String matchedName)
    {
        boolean matched()
        {
            return scraperId > 0;
        }
    }

    /** What a look-up found: the show's or film's name, and how to save it. */
    public interface Found
    {
        String name();

        boolean save();
    }

    /** The matcher, swapped in tests. */
    public interface Lookup
    {
        Found find(Title title);
    }

    /** How a title's current match is kept and put back (Undo). */
    public interface Matches
    {
        Object snapshot(Title title);

        boolean restore(Title title, Object snapshot);
    }

    private static final String TRIED = "match_repair_tried_1599";
    private static final int MOST_PER_RUN = 150;

    private MatchRepair()
    {
    }

    /** The folder that names a title: the parent, or the grandparent when the parent is "Season 01". */
    static String showFolder(Uri file)
    {
        if (file == null || file.getPathSegments().size() < 2)
            return null;
        List<String> parts = file.getPathSegments();
        String parent = parts.get(parts.size() - 2);
        if (parent.matches("(?i)(season|series|specials|saison)[ ._-]*\\d*") && parts.size() >= 3)
            return parts.get(parts.size() - 3);
        return parent;
    }

    /** True when a match shares no word with the title's file or folder (P6 b). Pure. */
    static boolean looksWrong(Title title)
    {
        return title.matched() && title.file() != null && MatchSanity.looksWrong(
            title.file().getLastPathSegment(), showFolder(title.file()), title.matchedName());
    }

    /** True when a found show or film agrees with the name in the file or folder. Pure. */
    static boolean agrees(Title title, String foundName)
    {
        if (foundName == null || foundName.trim().isEmpty() || title.file() == null)
            return false;
        String file = title.file().getLastPathSegment();
        String folder = showFolder(title.file());
        boolean anyWords = !MatchSanity.words(MatchSanity.writtenName(file)).isEmpty()
            || !MatchSanity.words(MatchSanity.writtenName(folder)).isEmpty();
        return anyWords && !MatchSanity.looksWrong(file, folder, foundName);
    }

    /** The titles the repair looks at: not matched, or matched to something their name doesn't resemble. Pure. */
    static List<Title> toRepair(List<Title> library, Set<String> fine)
    {
        List<Title> found = new ArrayList<>();
        for (Title title : library)
        {
            if (fine.contains(String.valueOf(title.id())) || title.file() == null)
                continue;
            if (!title.matched() || looksWrong(title))
                found.add(title);
        }
        return found;
    }

    /** Looks each title up and applies the matches that agree with its name; returns the ids put right. Pure. */
    static List<Long> repair(List<Title> titles, Lookup lookup)
    {
        List<Long> fixed = new ArrayList<>();
        for (Title title : titles)
        {
            Found found;
            try
            {
                found = lookup.find(title);
            }
            catch (RuntimeException lookupFailed)
            {
                continue;
            }
            if (found != null && agrees(title, found.name()) && found.save())
                fixed.add(title.id());
        }
        return fixed;
    }

    /** Accept all best guesses: what each title was before, so Undo puts every one back as it was. */
    public static final class Accepted
    {
        public final Map<Title, Object> before = new LinkedHashMap<>();
        public final List<Long> matched = new ArrayList<>();
    }

    /** Accepts every best guess that has one; the rest stay listed. Pure but for the given lookup and matches. */
    public static Accepted acceptAll(List<Title> titles, Lookup lookup, Matches matches)
    {
        Accepted accepted = new Accepted();
        for (Title title : titles)
        {
            Object was = matches.snapshot(title);
            Found found;
            try
            {
                found = lookup.find(title);
            }
            catch (RuntimeException lookupFailed)
            {
                continue;
            }
            if (found != null && agrees(title, found.name()) && found.save())
            {
                accepted.before.put(title, was);
                accepted.matched.add(title.id());
            }
        }
        return accepted;
    }

    /** Undo: every accepted title gets its earlier match (or none) back. */
    public static int undo(Accepted accepted, Matches matches)
    {
        int restored = 0;
        for (Map.Entry<Title, Object> entry : accepted.before.entrySet())
            if (matches.restore(entry.getKey(), entry.getValue()))
                restored++;
        return restored;
    }

    /** "32 titles matched to their best guess". */
    public static String notice(int count)
    {
        return count == 1 ? "1 title matched to its best guess" : count + " titles matched to their best guess";
    }

    // ---- On the Shield -------------------------------------------------------------------------------------------

    /** The repair at start: worker thread only, at most 150 titles a run, each tried once in this version. */
    static void run(Context context)
    {
        SharedPreferences care = context.getSharedPreferences(SelfRepair.CARE, Context.MODE_PRIVATE);
        Set<String> fine = care.getStringSet("not_a_movie", new HashSet<>());
        Set<String> tried = new HashSet<>(care.getStringSet(TRIED, new HashSet<>()));
        List<Title> waiting = new ArrayList<>();
        for (Title title : toRepair(library(context), fine))
            if (!tried.contains(String.valueOf(title.id())) && waiting.size() < MOST_PER_RUN)
                waiting.add(title);
        if (waiting.isEmpty())
            return;
        List<Long> fixed = repair(waiting, lookup(context));
        for (Title title : waiting)
            tried.add(String.valueOf(title.id()));
        care.edit().putStringSet(TRIED, tried).apply();
        Diagnostics.event("library_match_repair", "looked_at", waiting.size(), "put_right", fixed.size());
        if (!fixed.isEmpty())
            context.getContentResolver().notifyChange(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, null);
    }

    /** The library's titles with their current match. */
    public static List<Title> library(Context context)
    {
        List<Title> titles = new ArrayList<>();
        String[] columns = {VideoStore.Video.VideoColumns._ID, VideoStore.MediaColumns.DATA,
                            VideoStore.Video.VideoColumns.ARCHOS_MEDIA_SCRAPER_ID,
                            VideoStore.Video.VideoColumns.ARCHOS_MEDIA_SCRAPER_TYPE,
                            VideoStore.Video.VideoColumns.SCRAPER_S_NAME, VideoStore.Video.VideoColumns.SCRAPER_M_NAME};
        try (Cursor cursor = context.getContentResolver().query(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, columns,
                                                                null, null, null))
        {
            while (cursor != null && cursor.moveToNext())
            {
                String data = cursor.getString(1);
                if (data == null)
                    continue;
                int type = cursor.getInt(3);
                String name = type == BaseTags.TV_SHOW ? cursor.getString(4) : cursor.getString(5);
                Uri file = data.startsWith("/") ? Uri.fromFile(new java.io.File(data)) : Uri.parse(data);
                titles.add(new Title(cursor.getLong(0), file, cursor.getLong(2), type, name));
            }
        }
        catch (RuntimeException unavailable)
        {
            Diagnostics.event("library_match_repair_skipped", "reason", unavailable.getClass().getSimpleName());
        }
        return titles;
    }

    /** The fixed matcher: the name in the file leads (MediaLib P6 a). */
    public static Lookup lookup(Context context)
    {
        Scraper scraper = new Scraper(context);
        return title -> {
            SearchInfo info = SearchPreprocessor.instance().parseFileBased(title.file(), title.file());
            ScrapeDetailResult result = scraper.getAutoDetails(info);
            if (result == null || result.tag == null || result.tag.getTitle() == null)
                return null;
            BaseTags tag = result.tag;
            String name = tag instanceof EpisodeTags ? ((EpisodeTags) tag).getShowTitle() : tag.getTitle();
            return new Found()
            {
                @Override public String name()
                {
                    return name;
                }

                @Override public boolean save()
                {
                    tag.setVideoId(title.id());
                    return Rematch.save(context, title.id(),
                                        () -> PersonalVideoActions.saveIfMatchable(context, title.id(), tag) >= 0);
                }
            };
        };
    }

    /** Matches kept and put back on the Shield: the whole earlier match, or "none". */
    public static Matches matches(Context context)
    {
        return new Matches()
        {
            @Override public Object snapshot(Title title)
            {
                if (!title.matched())
                    return new long[] {title.scraperId(), title.scraperType()};
                try
                {
                    return title.scraperType() == BaseTags.TV_SHOW
                        ? TagsFactory.buildEpisodeTags(context, title.scraperId())
                        : TagsFactory.buildMovieTags(context, title.scraperId());
                }
                catch (RuntimeException unreadable)
                {
                    return null;
                }
            }

            @Override public boolean restore(Title title, Object snapshot)
            {
                return Rematch.save(context, title.id(), () -> putBack(title, snapshot));
            }

            private boolean putBack(Title title, Object snapshot)
            {
                if (snapshot instanceof BaseTags)
                {
                    ((BaseTags) snapshot).setVideoId(title.id());
                    return ((BaseTags) snapshot).save(context, title.id()) >= 0;
                }
                long[] none = snapshot instanceof long[] ? (long[]) snapshot : new long[] {-1, -1};
                ContentValues values = new ContentValues(2);
                values.put(VideoStore.Video.VideoColumns.ARCHOS_MEDIA_SCRAPER_ID, none[0]);
                values.put(VideoStore.Video.VideoColumns.ARCHOS_MEDIA_SCRAPER_TYPE, none[1]);
                return context.getContentResolver().update(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, values,
                    VideoStore.MediaColumns._ID + "=?", new String[] {String.valueOf(title.id())}) > 0;
            }
        };
    }
}
