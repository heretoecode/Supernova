package com.archos.mediacenter.video.utils;

import com.archos.mediacenter.utils.videodb.XmlDb;
import com.archos.mediascraper.NfoParser;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Which of the files beside a video are its own, by their names alone: its subtitles, and the description and pictures
 * kept beside it. Only these may be deleted with it. Deleting "Alien.mkv" once took "Alien 3.srt" too (0.161.1, R390),
 * so a name has to say that it belongs: whatever could be another film's, or can't be told, stays where it is.
 */
public final class Companions
{
    private static final Pattern BETWEEN_WORDS = Pattern.compile("[\\s._\\-&+()\\[\\],]+");
    private static final Pattern NUMBER = Pattern.compile("\\d{1,2}");
    /** "Film.II.srt" is the second film's, though "ii" is a language's code, as "vi" is. */
    private static final Pattern ROMAN_NUMERAL = Pattern.compile("(?i:i{2,3})|[IVX]{2,}");
    private static final Set<String> FOLDERS =
        new HashSet<>(Arrays.asList("sub", "subs", "subtitle", "subtitles"));
    /** What a subtitle can be, besides its language. */
    private static final Set<String> KINDS = new HashSet<>(Arrays.asList(
        "forced", "foreign", "parts", "only", "sdh", "hi", "cc", "default", "full", "normal", "commentary", "signs",
        "songs", "lyrics"));
    private static final Set<String> LANGUAGES = languages();
    private static final Set<String> CLOSER = closer();

    private Companions()
    {
    }

    private static Set<String> languages()
    {
        Set<String> all = new HashSet<>(Arrays.asList(
            "ger", "fre", "dut", "chi", "cze", "gre", "per", "rum", "slo", "alb", "arm", "baq", "bur", "geo", "ice",
            "mac", "may", "tib", "wel", "fil", "cmn", "yue", "chs", "cht", "zht", "zhs", "pob", "spl", "scc", "scr"));
        for (String code : Locale.getISOLanguages())
        {
            // Android also lists hundreds of three-letter codes, and "man", "war" and "new" are among them
            if (code.length() != 2)
            {
                continue;
            }
            Locale language = Locale.forLanguageTag(code);
            all.add(code);
            all.add(language.getDisplayLanguage(Locale.ENGLISH).toLowerCase(Locale.ROOT));
            try
            {
                all.add(language.getISO3Language());
            }
            catch (MissingResourceException unnamed)
            {
                // Some have no three-letter code
            }
        }
        return all;
    }

    /** Words that say more about a language ("pt-BR", "zh-Hant"), and nothing by themselves. */
    private static Set<String> closer()
    {
        Set<String> all = new HashSet<>(Arrays.asList(
            "hans", "hant", "latn", "cyrl", "arab", "latin", "america", "american", "brazilian", "brazil", "european",
            "simplified", "traditional", "castilian", "latino", "canadian", "british", "mandarin", "cantonese"));
        for (String country : Locale.getISOCountries())
        {
            all.add(country.toLowerCase(Locale.ROOT));
        }
        return all;
    }

    /** "The Salt Road" of "The Salt Road.mkv". */
    public static String stem(String name)
    {
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    /** Whether this is a folder where a film's subtitles are kept ("Subs" beside it). */
    public static boolean subtitleFolder(String name)
    {
        return FOLDERS.contains(name.toLowerCase(Locale.ROOT));
    }

    /**
     * The files that go with this video.
     * @param names every file in its folder
     * @param videos the other videos in its folder: what may be theirs stays
     */
    public static List<String> beside(String video, Collection<String> names, Collection<String> videos)
    {
        List<String> own = new ArrayList<>();
        boolean shared = shared(video, videos);
        // The note NOVA leaves beside a video on a server, how far it was watched: ".Film.mkv.45.archos.resume.xml"
        Pattern watched = Pattern.compile("\\." + Pattern.quote(video) + "\\.\\d+" + Pattern.quote(XmlDb.FILE_NAME));
        for (String name : names)
        {
            if (watched.matcher(name).matches()
                || !shared && (description(video, name) || subtitle(video, name, videos)))
            {
                own.add(name);
            }
        }
        return own;
    }

    /**
     * The files that go with this video from the "Subs" folder beside it. One without a film's name ("en.srt") goes
     * only when no other video is left that could be using it.
     */
    public static List<String> inSubtitleFolder(String video, Collection<String> names, Collection<String> videos)
    {
        List<String> own = new ArrayList<>();
        boolean shared = shared(video, videos);
        for (String name : names)
        {
            if (!shared && subtitle(video, name, videos)
                || videos.isEmpty() && isSubtitle(name) && recognised(stem(name), true))
            {
                own.add(name);
            }
        }
        return own;
    }

    /**
     * Whether a subtitle may be shown with this video. Less strict than {@link #subtitle}, since nothing is lost by a
     * choice too many: any words may follow the video's name, but not more of the last one ("Aliens.srt" isn't
     * Alien's), and not when they are another video's name (0.161.2, R409).
     * @param stem the video's name without its ending
     * @param stems those of every video in its folder
     */
    public static boolean playsWith(String stem, String subtitle, Collection<String> stems)
    {
        return begins(subtitle, stem) && !anothers(stem, subtitle, stems);
    }

    /** Whether this subtitle has another video's name, and that one says more than this video's. */
    public static boolean anothers(String stem, String subtitle, Collection<String> stems)
    {
        for (String other : stems)
        {
            if (!other.equals(stem) && begins(subtitle, other) && !(begins(subtitle, stem) && begins(stem, other)))
            {
                return true;
            }
        }
        return false;
    }

    private static boolean begins(String name, String stem)
    {
        return name.startsWith(stem)
            && (name.length() == stem.length() || !Character.isLetterOrDigit(name.codePointAt(stem.length())));
    }

    /** Whether another video there has the very same name before its ending, and so the same subtitles. */
    private static boolean shared(String video, Collection<String> videos)
    {
        String stem = stem(video);
        for (String other : videos)
        {
            if (stem(other).equals(stem))
            {
                return true;
            }
        }
        return false;
    }

    /** "Film.srt", "Film.en.srt", "Film.en-US.forced.srt" and "Film.mkv.srt" of "Film.mkv"; never "Film.2.srt". */
    static boolean subtitle(String video, String name, Collection<String> videos)
    {
        String stem = name.startsWith(video + ".") ? video : stem(video);
        if (!isSubtitle(name) || !name.startsWith(stem + "."))
        {
            return false;
        }
        for (String other : videos)
        {
            // "Film.en.srt" is that of "Film.en.mkv", where there is one
            if (stem(other).length() > stem.length() && name.startsWith(stem(other) + "."))
            {
                return false;
            }
        }
        String between = stem(name).substring(stem.length());
        return between.isEmpty() || recognised(between, false);
    }

    private static boolean isSubtitle(String name)
    {
        String ending = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        return name.lastIndexOf('.') > 0 && VideoUtils.getSubtitleExtensions().contains(ending);
    }

    /** Whether these words say only which subtitles they are: every one is known, and one names a language or a kind. */
    private static boolean recognised(String words, boolean mayBeginWithANumber)
    {
        boolean said = false;
        boolean first = true;
        for (String word : BETWEEN_WORDS.split(words))
        {
            if (word.isEmpty())
            {
                continue;
            }
            String plain = word.toLowerCase(Locale.ROOT);
            boolean says = !ROMAN_NUMERAL.matcher(word).matches()
                && (LANGUAGES.contains(plain) || KINDS.contains(plain));
            boolean number = NUMBER.matcher(word).matches() && (mayBeginWithANumber || !first);
            if (!says && !number && !CLOSER.contains(plain))
            {
                return false;
            }
            said |= says;
            first = false;
        }
        return said;
    }

    /** The description and the two pictures that go by the video's own name. */
    static boolean description(String video, String name)
    {
        String stem = stem(video);
        return name.equals(stem + NfoParser.NFO_EXTENSION) || name.equals(stem + NfoParser.CUSTOM_NFO_EXTENSION)
            || name.equals(stem + NfoParser.POSTER_EXTENSION) || name.equals(stem + NfoParser.BACKDROP_EXTENSION);
    }
}
