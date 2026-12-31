package com.archos.mediacenter.video.leanback;
import android.content.Context;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.browser.adapters.object.*;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import org.json.*;

/** Exactly one persisted page. Draft changes never mutate media, watch state or the saved page. */
public final class CustomLibraryPage {
    public static final String KEY = "supernova_custom_library_page";
    public String name = "Library Page", icon = "Library", type = "both", view = "grid", sort = "title",
                  watched = "all", language = "", studio = "", collection = "";
    public boolean allGenres, descending;
    /** Year range: {@code year} is the first year, {@code yearTo} the last (0 = open). Both 0 = any year. */
    public int year, yearTo;
    public double rating;
    public final Set<String> genres = new TreeSet<>();

    public static CustomLibraryPage load(Context c) {
        String data = PreferenceManager.getDefaultSharedPreferences(c).getString(KEY, null);
        CustomLibraryPage page = data == null ? null : decode(data);
        return page != null && page.validation() == null ? page : null;
    }

    public String encode() {
        try {
            return new JSONObject()
                .put("name", name)
                .put("icon", icon)
                .put("type", type)
                .put("view", view)
                .put("sort", sort)
                .put("watched", watched)
                .put("allGenres", allGenres)
                .put("descending", descending)
                .put("year", year)
                .put("yearTo", yearTo)
                .put("rating", rating)
                .put("language", language)
                .put("studio", studio)
                .put("collection", collection)
                .put("genres", new JSONArray(genres))
                .toString();
        } catch (JSONException error) {
            throw new IllegalStateException(error);
        }
    }

    public static CustomLibraryPage decode(String data) {
        CustomLibraryPage page = new CustomLibraryPage();
        try {
            JSONObject value = new JSONObject(data);
            page.name = value.getString("name");
            page.icon = value.optString("icon", "Library");
            page.type = value.optString("type", "both");
            page.view = value.optString("view", "grid");
            page.sort = value.optString("sort", "title");
            page.watched = value.optString("watched", "all");
            page.allGenres = value.optBoolean("allGenres");
            page.descending = value.optBoolean("descending");
            page.language = value.optString("language");
            page.studio = value.optString("studio");
            page.collection = value.optString("collection");
            page.year = value.optInt("year");
            // Pages saved before 0.156 had one year; it becomes the range year–year.
            page.yearTo = value.optInt("yearTo", page.year);
            page.rating = value.optDouble("rating", 0);
            JSONArray genres = value.optJSONArray("genres");
            if (genres != null)
                for (int i = 0; i < genres.length(); i++)
                    page.genres.add(genres.getString(i));
        } catch (JSONException error) {
            return null;
        }
        return page;
    }

    public String validation() {
        if (name.trim().isEmpty() || name.trim().length() > 40)
            return "Enter a page name from 1 to 40 characters.";
        if (!Arrays.asList("movies", "tv", "both").contains(type))
            return "Choose Movies, TV Shows or Both.";
        if (!Arrays.asList("Library", "Movies", "TV Shows", "Documentaries").contains(icon) || year < 0 || year > 9999
            || yearTo < 0 || yearTo > 9999 || year > 0 && yearTo > 0 && yearTo < year
            || !Arrays.asList("grid", "list").contains(view) || !Arrays.asList("title", "year", "added").contains(sort)
            || !Arrays.asList("all", "watched", "unwatched", "progress").contains(watched) || Double.isNaN(rating)
            || rating < 0 || rating > 10)
            return "Choose valid page filters and display options.";
        return null;
    }

    /** True when a title's year falls in the page's range (any year when no range is set). */
    boolean inYears(int titleYear) {
        if (year <= 0 && yearTo <= 0)
            return true;
        if (titleYear <= 0)
            return false;
        return (year <= 0 || titleYear >= year) && (yearTo <= 0 || titleYear <= yearTo);
    }

    /** "Any", "2005", "2003 – 2006", "From 2010", "Up to 1989". */
    String yearSummary() {
        return LibraryLists.yearSummary(year, yearTo);
    }

    /** The studios and networks chosen (R258: several), kept as one line in the saved page. */
    Set<String> studios() {
        return PreviewGenres.parse(studio);
    }

    public boolean save(Context c) {
        if (validation() != null)
            return false;
        name = name.trim();
        PreferenceManager.getDefaultSharedPreferences(c).edit().putString(KEY, encode()).apply();
        return true;
    }

    public static boolean delete(Context c) {
        PreferenceManager.getDefaultSharedPreferences(c).edit().remove(KEY).apply();
        return true;
    }

    /**
     * D18 (0.158.9 report: 2.4 % slow frames on this page): the page asks for its titles on every bind, so the last
     * answer is kept for the same library snapshot and the same settings.
     */
    private AtomicReference<Answer> last = new AtomicReference<>();

    private static final class Answer {
        final Snapshot library;
        final String settings;
        final List<Entry> titles;

        Answer(Snapshot library, String settings, List<Entry> titles) {
            this.library = library;
            this.settings = settings;
            this.titles = titles;
        }
    }

    public List<Entry> entries(Snapshot snapshot) {
        String settings = settingsKey();
        Answer kept = last.get();
        if (kept == null || snapshot != kept.library || !settings.equals(kept.settings)) {
            kept = new Answer(snapshot, settings, filter(snapshot));
            last.set(kept);
        }
        return new ArrayList<>(kept.titles);
    }

    /** The page as it is set up now, whatever is changed later: for a thread of its own. The last answer is shared. */
    CustomLibraryPage asNow() {
        CustomLibraryPage now = decode(encode());
        now.last = last;
        return now;
    }

    private String settingsKey() {
        return type + "|" + genres + "|" + allGenres + "|" + year + "|" + yearTo + "|" + language + "|" + studio
            + "|" + collection + "|" + watched + "|" + rating + "|" + sort + "|" + descending;
    }

    private boolean inLanguage(String title) {
        return language.isEmpty() || LibraryLists.languageKey(language).equals(LibraryLists.languageKey(title));
    }

    private static boolean fromStudio(String title, Set<String> chosen) {
        return chosen.isEmpty() || PreviewGenres.parse(title).stream().anyMatch(chosen::contains);
    }

    private boolean ofGenres(String title)
    {
        if (genres.isEmpty())
        {
            return true;
        }
        Set<String> available = PreviewGenres.parseJoined(title);
        return allGenres ? available.containsAll(genres) : genres.stream().anyMatch(available::contains);
    }

    private List<Entry> filter(Snapshot snapshot) {
        List<Entry> source = new ArrayList<>(), result = new ArrayList<>();
        Set<String> continuing = new java.util.HashSet<>();
        for (Entry item : snapshot.continuingShows)
            continuing.add(item.key());
        if (!type.equals("tv"))
            source.addAll(snapshot.movies);
        if (!type.equals("movies"))
            source.addAll(snapshot.shows);
        // Read once, not again for each title: that froze a big library for a second (R437).
        Set<String> studios = studios();
        for (Entry entry : source) {
            if (!ofGenres(entry.genres) || !inYears(entry.year()) || !inLanguage(entry.language)
                || !fromStudio(entry.studio, studios)
                || !collection.isEmpty() && !collection.equals(entry.collection))
                continue;
            boolean seen = entry.media instanceof Video ? ((Video) entry.media).isWatched()
                                                        : entry.media instanceof Tvshow
                    && ((Tvshow) entry.media).getEpisodeCount() > 0 && ((Tvshow) entry.media).isWatched();
            boolean progress = entry.media instanceof Video && ((Video) entry.media).getResumeMs() > 0
                || continuing.contains(entry.key());
            if (watched.equals("watched") && !seen || watched.equals("unwatched") && seen
                || watched.equals("progress") && !progress)
                continue;
            double actual = entry.media instanceof Movie ? ((Movie) entry.media).getRating()
                : entry.media instanceof Tvshow ? ((Tvshow) entry.media).getRating()
                                                         : 0;
            if (rating > 0 && (actual <= 0 || actual < rating))
                continue;
            result.add(entry);
        }
        Comparator<Entry> order = sort.equals("year") ? Comparator.comparingInt(Entry::year)
            : sort.equals("added") ? Comparator.comparingLong(e -> e.added)
                                   : Comparator.comparing(PreviewPages::displayName, String.CASE_INSENSITIVE_ORDER);
        if (descending)
            order = order.reversed();
        result.sort(order.thenComparing(Entry::key));
        return result;
    }
}
