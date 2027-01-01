package com.archos.mediacenter.video.leanback.files;

import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.people.Titles;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * #366 (AI_PICKS.md `05`): the films and the seasons whose copies are weak, worst first, each with the one thing that is
 * most wrong with it. Only what the files have been found to be counts: one that hasn't been looked into isn't listed.
 * Pure.
 */
public final class WeakCopies
{
    /** What is wrong with it, in the order of the list. */
    enum Weakness
    {
        LOW_QUALITY("Low quality"), OLD_FORMAT("Old format"), STEREO("Stereo only"), LOW_BITRATE("Low bitrate"),
        MIXED("Mixed quality");

        final String words;

        Weakness(String words)
        {
            this.words = words;
        }
    }

    /** A film, or one season of a show. */
    public static final class Item
    {
        /** As {@link Titles} knows the title; with its season, the item's own name. */
        final String title;
        /** -1 for a film. */
        final int season;
        /** The film's best copy, or the season's first episode. */
        final Entry entry;
        final List<Entry> files;
        final Weakness weakness;
        /** "2019 · Film", "TV show · Season 2". */
        final String about;
        /** And what is wrong with it: "720p, 1.8 Mb/s · stereo only". */
        final String line;
        private final long bitrate;

        private Item(String title, int season, Entry entry, List<Entry> files, Weakness weakness,
                     String about, String said)
        {
            this.title = title;
            this.season = season;
            this.entry = entry;
            this.files = files;
            this.weakness = weakness;
            this.about = about;
            line = said.isEmpty() ? about : about + " · " + said;
            bitrate = WeakCopies.bitrate(entry);
        }

        String key()
        {
            return key(title, season);
        }

        static String key(String title, int season)
        {
            return season < 0 ? title : title + "|S" + season;
        }

        boolean film()
        {
            return season < 0;
        }
    }

    private static final Set<String> OLD_FILES = Set.of("AVI", "DIVX", "WMV", "ASF", "MPG", "MPEG", "VOB", "FLV", "RM",
                                                        "RMVB", "3GP");
    private static final Pattern OLD_PICTURES = Pattern.compile("divx|xvid|mpeg|wmv|vc-?1|h\\.?263");
    private static final Pattern NEW_PICTURES = Pattern.compile("avc|26[45]|hevc|av1|vp9");
    private static final Pattern SMALLER = Pattern.compile("265|hevc|av1|vp9");
    private static final Pattern SURROUND = Pattern.compile("[3-9]\\.[0-9]|atmos|truehd|dts:x|surround|[3-9] channels");
    private static final Pattern TWO_SPEAKERS = Pattern.compile("stereo|mono|\\b[12]\\.0|\\b[12] channels");
    /** Before these years a mono or stereo track is how it was made. */
    private static final int FILMS_HAVE_SURROUND = 1995;
    private static final int SHOWS_HAVE_SURROUND = 2008;
    private static final List<String> PICTURES = List.of("SD", "720p", "1080p", "4K");

    private WeakCopies()
    {
    }

    /** {@code films}, {@code shows}: whether there is a server that could find a better one. */
    static List<Item> of(Snapshot library, Collection<String> kept, boolean films, boolean shows)
    {
        List<Item> items = new ArrayList<>();
        if (library == null)
        {
            return items;
        }
        Map<String, List<Entry>> movies = new LinkedHashMap<>();
        Map<Long, TreeMap<Integer, Map<Integer, Entry>>> seasons = new LinkedHashMap<>();
        for (Entry file : library.technical)
        {
            if (films && file.media instanceof Movie && file.onlineId > 0)
            {
                movies.computeIfAbsent(Titles.of(file), none -> new ArrayList<>()).add(file);
            }
            else if (shows && file.media instanceof Episode && file.show > 0)
            {
                Episode episode = (Episode) file.media;
                seasons.computeIfAbsent(file.show, none -> new TreeMap<>())
                    .computeIfAbsent(episode.getSeasonNumber(), none -> new TreeMap<>())
                    .merge(episode.getEpisodeNumber(), file, (one, other) -> better(other, one) ? other : one);
            }
        }
        movies.forEach((title, copies) -> film(items, title, copies));
        seasons.forEach((show, of) -> show(items, of));
        items.removeIf(item -> kept.contains(item.key()));
        items.sort(Comparator.comparing((Item item) -> item.weakness).thenComparingLong(item -> item.bitrate));
        return items;
    }

    private static boolean better(Entry one, Entry than)
    {
        int apart = PICTURES.indexOf(one.resolution) - PICTURES.indexOf(than.resolution);
        return apart > 0 || apart == 0 && bitrate(one) > bitrate(than);
    }

    private static void film(List<Item> items, String title, List<Entry> copies)
    {
        Entry best = copies.get(0);
        for (Entry copy : copies)
        {
            best = better(copy, best) ? copy : best;
        }
        Weakness weakness = weakness(best, best.year(), FILMS_HAVE_SURROUND);
        if (title == null || weakness == null)
        {
            return;
        }
        String about = (best.year() > 0 ? best.year() + " · " : "") + "Film";
        items.add(new Item(title, -1, best, copies, weakness, about, words(best, weakness)));
    }

    private static void show(List<Item> items, TreeMap<Integer, Map<Integer, Entry>> seasons)
    {
        int finest = -1;
        int finestSeason = 0;
        Map<Integer, Integer> usual = new TreeMap<>();
        for (Map.Entry<Integer, Map<Integer, Entry>> season : seasons.entrySet())
        {
            int picture = usual(season.getValue().values());
            usual.put(season.getKey(), picture);
            if (season.getKey() > 0 && picture > finest)
            {
                finest = picture;
                finestSeason = season.getKey();
            }
        }
        for (Map.Entry<Integer, Map<Integer, Entry>> season : seasons.entrySet())
        {
            int number = season.getKey();
            if (number <= 0)
            {
                // Specials are what they are: trailers and interviews
                continue;
            }
            List<Entry> files = new ArrayList<>(season.getValue().values());
            Weakness weakness = most(files);
            int picture = usual.get(number);
            if (weakness == null && picture >= 0 && picture < finest)
            {
                weakness = Weakness.MIXED;
            }
            if (weakness == null)
            {
                continue;
            }
            Weakness of = weakness;
            Entry one = files.stream().filter(file -> of.equals(weakness(file))).findFirst().orElse(files.get(0));
            String said = of == Weakness.MIXED
                ? PICTURES.get(picture) + " while Season " + finestSeason + " is " + PICTURES.get(finest)
                : words(one, of) + (of == Weakness.OLD_FORMAT ? " files" : "");
            items.add(new Item(Titles.of(one), number, one, files, of, "TV show · Season " + number, said));
        }
    }

    /** The picture that most of a season's episodes have; -1 when it isn't known. */
    private static int usual(Collection<Entry> files)
    {
        int most = -1;
        long best = 0;
        for (int i = 0; i < PICTURES.size(); i++)
        {
            String picture = PICTURES.get(i);
            long count = files.stream().filter(file -> picture.equals(file.resolution)).count();
            if (count > 0 && count >= best)
            {
                best = count;
                most = i;
            }
        }
        return most;
    }

    /** What is wrong with at least half of a season's episodes: the worst of it; null when there is no such thing. */
    private static Weakness most(List<Entry> files)
    {
        int weak = 0;
        Weakness worst = null;
        for (Entry file : files)
        {
            Weakness one = weakness(file);
            weak += one == null ? 0 : 1;
            worst = one == null || worst != null && worst.compareTo(one) <= 0 ? worst : one;
        }
        return weak * 2 >= files.size() ? worst : null;
    }

    private static Weakness weakness(Entry episode)
    {
        return weakness(episode, episode.year(), SHOWS_HAVE_SURROUND);
    }

    private static Weakness weakness(Entry file, int year, int surroundSince)
    {
        long rate = bitrate(file);
        boolean small = file.resolution.equals("SD");
        if (OLD_FILES.contains(file.container) || old(file.codec))
        {
            return Weakness.OLD_FORMAT;
        }
        if (small || file.resolution.equals("720p") && rate > 0 && rate < enough(file))
        {
            return Weakness.LOW_QUALITY;
        }
        if (file.resolution.isEmpty())
        {
            return null;
        }
        if (rate > 0 && rate < enough(file))
        {
            return Weakness.LOW_BITRATE;
        }
        return year >= surroundSince && stereo(file.audio) && !file.resolution.equals("720p") ? Weakness.STEREO : null;
    }

    /** Below this the picture falls apart in motion and in the dark; newer codecs need about half. */
    private static long enough(Entry file)
    {
        long enough = file.resolution.equals("4K") ? 8_000_000 : file.resolution.equals("1080p") ? 2_500_000 : 2_000_000;
        return SMALLER.matcher(file.codec.toLowerCase(Locale.ROOT)).find() ? enough / 2 : enough;
    }

    static boolean stereo(String audio)
    {
        String said = audio.toLowerCase(Locale.ROOT);
        return TWO_SPEAKERS.matcher(said).find() && !SURROUND.matcher(said).find();
    }

    private static boolean old(String codec)
    {
        String said = codec.toLowerCase(Locale.ROOT);
        return OLD_PICTURES.matcher(said).find() && !NEW_PICTURES.matcher(said).find();
    }

    private static long bitrate(Entry file)
    {
        return file.bitrate > 0 ? file.bitrate : file.runtime > 60_000 ? file.bytes * 8000 / file.runtime : 0;
    }

    private static String words(Entry file, Weakness weakness)
    {
        int lines = ((Video) file.media).getMeasuredHeight();
        String picture = !file.resolution.equals("SD") ? file.resolution : lines > 480 ? "576p" : "480p";
        long rate = bitrate(file);
        boolean says = rate > 0 && weakness != Weakness.STEREO && weakness != Weakness.OLD_FORMAT;
        String words = picture + (says ? String.format(Locale.UK, "%s%.1f Mb/s", picture.isEmpty() ? "" : ", ",
                                                       rate / 1_000_000d) : "");
        String more = weakness == Weakness.OLD_FORMAT ? OLD_FILES.contains(file.container) ? file.container : file.codec
            : weakness == Weakness.STEREO ? "no surround track" : stereo(file.audio) ? "stereo only" : "";
        return words + (more.isEmpty() ? "" : (words.isEmpty() ? "" : " · ") + more);
    }
}
