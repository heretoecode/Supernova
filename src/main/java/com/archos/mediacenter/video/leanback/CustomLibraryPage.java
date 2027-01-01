package com.archos.mediacenter.video.leanback;
import android.content.Context;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.browser.adapters.object.*;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.*;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Tag;
import com.archos.mediacenter.video.people.Titles;
import com.archos.mediacenter.video.people.UserViews;
import java.util.*;
import org.json.*;

/**
 * A library page of your own; up to four (#370). Draft changes never mutate media, watch state or the saved pages.
 * What a page shows is what fits every one of its choices: in any of its folders, with any of its tags, and so on.
 */
public final class CustomLibraryPage {
    public static final String KEY = "supernova_custom_library_page";
    public static final int MOST = 4;
    static final String LIBRARY_ICON = "Library";

    /** A folder whose titles are on the page: its address as the library writes it, its name and where it is. */
    public static final class Folder {
        final String address;
        final String name;
        final String where;

        public Folder(String address, String name, String where) {
            this.address = address;
            this.name = name;
            this.where = where;
        }
    }

    /** "1" to "4", and its own for as long as it is there. */
    public String id = "1";
    /** Where it shows: a word of the top bar, a row on Home. */
    public boolean topBar = true, home;
    public final List<Folder> folders = new ArrayList<>();
    public final Set<Long> tags = new TreeSet<>();
    /** For reading the tags; null for a page nobody has kept or opened yet. */
    private Context context;
    public String name = "Library Page", icon = "Library", type = "both", view = "grid", sort = "title",
                  watched = "all", language = "", studio = "", collection = "";
    public boolean allGenres, descending;
    /** Year range: {@code year} is the first year, {@code yearTo} the last (0 = open). Both 0 = any year. */
    public int year, yearTo;
    public double rating;
    public final Set<String> genres = new TreeSet<>();

    /** Your pages in the order of the top bar. */
    public static List<CustomLibraryPage> all(Context c) {
        List<CustomLibraryPage> pages = new ArrayList<>();
        for (String one : split(PreferenceManager.getDefaultSharedPreferences(c).getString(KEY, null))) {
            CustomLibraryPage page = decode(one);
            if (page != null && page.validation() == null && pages.size() < MOST) {
                page.context = c.getApplicationContext();
                pages.add(page);
            }
        }
        return pages;
    }

    private static List<String> split(String data) {
        List<String> pages = new ArrayList<>();
        try {
            if (data != null && data.startsWith("[")) {
                JSONArray all = new JSONArray(data);
                for (int i = 0; i < all.length(); i++)
                    pages.add(all.getJSONObject(i).toString());
            } else if (data != null) {
                pages.add(data);
            }
        } catch (JSONException unreadable) {
            return new ArrayList<>();
        }
        return pages;
    }

    /** The first of your pages. */
    public static CustomLibraryPage load(Context c) {
        List<CustomLibraryPage> pages = all(c);
        return pages.isEmpty() ? null : pages.get(0);
    }

    public static CustomLibraryPage load(Context c, String id) {
        return all(c).stream().filter(page -> page.id.equals(id)).findFirst().orElse(null);
    }

    /** Its place among your pages; where the next one would go when it isn't one of them. */
    static int place(List<CustomLibraryPage> pages, String id) {
        for (int i = 0; i < pages.size(); i++)
            if (pages.get(i).id.equals(id))
                return i;
        return pages.size();
    }

    /** A page that isn't kept yet, as the next of yours; null when there are four. */
    static CustomLibraryPage another(Context c) {
        List<CustomLibraryPage> pages = all(c);
        for (int i = 1; i <= MOST; i++) {
            String id = String.valueOf(i);
            if (place(pages, id) == pages.size()) {
                CustomLibraryPage page = new CustomLibraryPage();
                page.id = id;
                page.context = c.getApplicationContext();
                return page;
            }
        }
        return null;
    }

    /** What its own filters and columns are kept under. */
    String scope() {
        return "1".equals(id) ? "custom" : "custom" + id;
    }

    /** What {@link PreviewIcon} draws for it. */
    public String mark() {
        return PickerIcons.known(icon) ? PickerIcons.mark(icon) : "library";
    }

    /** Every page as one value. */
    public static String encode(List<CustomLibraryPage> pages) {
        if (pages.size() == 1)
            return pages.get(0).encode();
        JSONArray all = new JSONArray();
        try {
            for (CustomLibraryPage page : pages)
                all.put(new JSONObject(page.encode()));
        } catch (JSONException error) {
            throw new IllegalStateException(error);
        }
        return all.toString();
    }

    public String encode() {
        try {
            JSONArray places = new JSONArray();
            for (Folder folder : folders)
                places.put(new JSONObject()
                               .put("address", folder.address)
                               .put("name", folder.name)
                               .put("where", folder.where));
            return new JSONObject()
                .put("id", id)
                .put("topBar", topBar)
                .put("home", home)
                .put("folders", places)
                .put("tags", new JSONArray(tags))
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
            page.id = value.optString("id", "1");
            page.topBar = value.optBoolean("topBar", true);
            page.home = value.optBoolean("home");
            JSONArray folders = value.optJSONArray("folders");
            for (int i = 0; folders != null && i < folders.length(); i++) {
                JSONObject folder = folders.getJSONObject(i);
                page.folders.add(new Folder(folder.getString("address"), folder.getString("name"),
                                            folder.optString("where")));
            }
            JSONArray tags = value.optJSONArray("tags");
            for (int i = 0; tags != null && i < tags.length(); i++)
                page.tags.add(tags.getLong(i));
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
        if (!id.matches("[1-4]") || !knownIcon(icon) || year < 0 || year > 9999
            || yearTo < 0 || yearTo > 9999 || year > 0 && yearTo > 0 && yearTo < year
            || !Arrays.asList("grid", "list").contains(view) || !Arrays.asList("title", "year", "added").contains(sort)
            || !Arrays.asList("all", "watched", "unwatched", "progress").contains(watched) || Double.isNaN(rating)
            || rating < 0 || rating > 10)
            return "Choose valid page filters and display options.";
        return null;
    }

    public static boolean knownIcon(String icon) {
        return Arrays.asList(LIBRARY_ICON, "Movies", "TV Shows", "Documentaries").contains(icon)
            || PickerIcons.known(icon);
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
        return save(c, place(all(c), id));
    }

    /** The same, at this place among your pages. */
    boolean save(Context c, int place) {
        if (validation() != null)
            return false;
        List<CustomLibraryPage> pages = all(c);
        pages.removeIf(page -> page.id.equals(id));
        if (pages.size() >= MOST)
            return false;
        context = c.getApplicationContext();
        pages.add(Math.max(0, Math.min(place, pages.size())), this);
        PreferenceManager.getDefaultSharedPreferences(c).edit().putString(KEY, encode(pages)).apply();
        return true;
    }

    public static boolean delete(Context c, String id) {
        List<CustomLibraryPage> pages = all(c);
        pages.removeIf(page -> page.id.equals(id));
        android.content.SharedPreferences.Editor edit = PreferenceManager.getDefaultSharedPreferences(c).edit();
        (pages.isEmpty() ? edit.remove(KEY) : edit.putString(KEY, encode(pages))).apply();
        return true;
    }

    /** So many answers for one library: four pages, and a few more while one of them is being changed. */
    private static final int KEPT = 12;
    /**
     * D18 (0.158.9 report: 2.4 % slow frames on this page): a page asks for its titles on every bind, and Home for
     * its row, so the answers are kept for as long as that library is.
     */
    private static final Map<Snapshot, Map<String, List<Entry>>> ANSWERS = new WeakHashMap<>();

    public List<Entry> entries(Snapshot snapshot) {
        String settings = settingsKey();
        synchronized (ANSWERS) {
            Map<String, List<Entry>> known = ANSWERS.get(snapshot);
            if (known != null && known.containsKey(settings))
                return new ArrayList<>(known.get(settings));
        }
        List<Entry> found = filter(snapshot);
        synchronized (ANSWERS) {
            Map<String, List<Entry>> known = ANSWERS.computeIfAbsent(snapshot, library -> new HashMap<>());
            if (known.size() >= KEPT)
                known.clear();
            known.put(settings, found);
        }
        return new ArrayList<>(found);
    }

    /** The page as it is set up now, whatever is changed later: for a thread of its own. */
    CustomLibraryPage asNow() {
        CustomLibraryPage now = decode(encode());
        now.context = context;
        return now;
    }

    private String settingsKey() {
        StringBuilder places = new StringBuilder();
        for (Folder folder : folders)
            places.append(folder.address).append('\n');
        String tagged = tags.isEmpty() || context == null ? "" : tags + "@" + People.of(context).version();
        return places + "|" + tagged + "|" + type + "|" + genres + "|" + allGenres + "|" + year + "|" + yearTo
            + "|" + language + "|" + studio + "|" + collection + "|" + watched + "|" + rating + "|" + sort + "|" + descending;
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

    /** What is in one of its folders and has one of its tags; null when it asks for neither. */
    private Set<String> gathered(Snapshot snapshot) {
        Set<String> inFolders = new HashSet<>();
        Snapshot whole = snapshot.whole == null ? snapshot : snapshot.whole;
        for (Folder folder : folders)
            inFolders.addAll(UserViews.titlesIn(whole, folder.address));
        List<Tag> wanted = tagsHere();
        if (wanted.isEmpty())
            return folders.isEmpty() ? null : inFolders;
        Set<String> tagged = new HashSet<>();
        for (Tag tag : wanted)
            tagged.addAll(People.of(context).titlesWith(tag.id));
        if (!folders.isEmpty())
            tagged.retainAll(inFolders);
        return tagged;
    }

    /** Its tags, without one that has been deleted since. */
    List<Tag> tagsHere() {
        List<Tag> here = new ArrayList<>();
        for (long id : tags) {
            Tag tag = context == null ? null : People.of(context).tag(id);
            if (tag != null)
                here.add(tag);
        }
        return here;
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
        Set<String> gathered = gathered(snapshot);
        for (Entry entry : source) {
            if (gathered != null && !gathered.contains(Titles.of(entry)) || !ofGenres(entry.genres)
                || !inYears(entry.year()) || !inLanguage(entry.language)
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
