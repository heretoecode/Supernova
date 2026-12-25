package com.archos.mediacenter.video.leanback.search;
import android.net.Uri;
import com.archos.mediacenter.video.metadata.ForgivingMatchSearch;
import java.text.Normalizer;
import java.util.Locale;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.regex.Pattern;

/** Bounded Unicode matching and ranking over actual indexed library fields. */
public final class PreviewSearchText
{
    // R11: compiled once. Search used to compile these afresh for every field of every title.
    private static final Pattern MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern NOT_WORD = Pattern.compile("[^\\p{L}\\p{N}]+");
    private static final Pattern SPACES = Pattern.compile(" +");
    private static final Pattern ARTICLE = Pattern.compile("^(the|an|a)(?: +|$)");
    /** R151: typos are forgiven only in words this long or longer. */
    static final int TYPO_LETTERS = 5;

    public static String fold(String value)
    {
        if (value == null)
            return "";
        String plain = MARKS.matcher(Normalizer.normalize(value, Normalizer.Form.NFKD)).replaceAll("");
        String lower = plain.toLowerCase(Locale.ROOT).replace('ł', 'l').replace('ø', 'o').replace("ß", "ss");
        String words = NOT_WORD.matcher(lower).replaceAll(" ").trim();
        return SPACES.matcher(words).replaceAll(" ");
    }

    private static String articles(String text)
    {
        return ARTICLE.matcher(text).replaceFirst("");
    }

    /** R11: a value folded and stripped of its leading article, ready to rank against many searches. */
    public static String prepare(String value)
    {
        return articles(fold(value));
    }

    public static int rank(String query, String... values)
    {
        String[] prepared = new String[values.length];
        for (int i = 0; i < values.length; i++)
            prepared[i] = prepare(values[i]);
        return rankPrepared(prepare(query), prepared);
    }

    /** R11: rank a prepared search against prepared values: no folding, no patterns, in the per-title loop. */
    public static int rankPrepared(String needle, String... candidates)
    {
        if (needle.isEmpty())
            return 0;
        int best = 0;
        String[] tokens = needle.split(" ");
        for (String candidate : candidates)
        {
            if (candidate.equals(needle))
                best = Math.max(best, 100);
            else if (candidate.startsWith(needle))
                best = Math.max(best, 90);
            else if (best < 50 && allTokensPresent(tokens, candidate))
                best = 50;
        }
        return best;
    }

    /**
     * R151: every typed word must start a word of the value; a one-letter typo counts only in words of five letters
     * or more (so "dune" no longer finds "June", "Done" or "Tune").
     */
    private static boolean allTokensPresent(String[] tokens, String candidate)
    {
        if (candidate.isEmpty())
            return false;
        String[] words = candidate.split(" ");
        for (String token : tokens)
        {
            boolean present = false;
            for (String word : words)
                if (word.startsWith(token) || typo(token, word))
                {
                    present = true;
                    break;
                }
            if (!present)
                return false;
        }
        return true;
    }

    /** R151: a one-letter typo, only between words of five letters or more. */
    static boolean typo(String token, String word)
    {
        if (token.length() < TYPO_LETTERS || word.length() < TYPO_LETTERS)
            return false;
        return ForgivingMatchSearch.oneEdit(token, word);
    }

    /**
     * What the titles of one index have in common, made and kept once: every episode of a show has its name, its people
     * and its genres, and there may be fifty thousand of them.
     */
    static final class Words
    {
        private final Map<String, String> texts = new HashMap<>();
        private final Map<List<String>, List<String>> lists = new HashMap<>();
        private final Map<List<String>, String[]> ready = new HashMap<>();
        private final Map<String, String> folded = new HashMap<>();
        private final Map<String, Uri> addresses = new HashMap<>();

        String one(String text)
        {
            return first(texts, text, text);
        }

        List<String> list(List<String> values)
        {
            List<String> small = values.isEmpty() ? Collections.emptyList() : Arrays.asList(values.toArray(new String[0]));
            return first(lists, small, small);
        }

        Uri address(String text)
        {
            return text.isEmpty() ? null : addresses.computeIfAbsent(text, Uri::parse);
        }

        String[] prepared(List<String> values)
        {
            String[] prepared = new String[values.size()];
            for (int i = 0; i < prepared.length; i++)
                prepared[i] = folded.computeIfAbsent(values.get(i) == null ? "" : values.get(i),
                                                     PreviewSearchText::prepare);
            return first(ready, Arrays.asList(prepared), prepared);
        }

        private static <K, V> V first(Map<K, V> kept, K same, V value)
        {
            V first = kept.putIfAbsent(same, value);
            return first == null ? value : first;
        }
    }

    /**
     * R11: one title's search fields, prepared once when the index is built. R151: a title matches only on its
     * titles (and original titles), a person, a genre or its year; never on the file name or on words split across
     * fields. A single letter matches only the start of a title's word.
     */
    public static final class Fields
    {
        final String[] titles;
        final String[] people;
        final String[] genres;
        final List<String> genreNames;
        final String year;

        public Fields(List<String> titles, List<String> people, String filename)
        {
            this(titles, people, Collections.emptyList(), 0);
        }

        public Fields(List<String> titles, List<String> people, List<String> genres, int year)
        {
            this(titles, people, genres, year, new Words());
        }

        Fields(List<String> titles, List<String> people, List<String> genres, int year, Words words)
        {
            this.titles = words.prepared(titles);
            this.people = words.prepared(people);
            this.genreNames = words.list(named(genres));
            this.genres = words.prepared(genreNames);
            this.year = year > 0 ? words.one(String.valueOf(year)) : "";
        }

        private static List<String> named(List<String> values)
        {
            List<String> kept = new ArrayList<>();
            for (String value : values)
                if (value != null && !value.trim().isEmpty())
                    kept.add(value.trim());
            return kept;
        }

        /** Matches the titles alone. */
        public int titleRank(String needle)
        {
            return rankPrepared(needle, titles);
        }

        /** Matches the people alone; a single letter never matches a person. */
        public int peopleRank(String needle)
        {
            if (needle.length() < 2)
                return 0;
            return rankPrepared(needle, people);
        }

        /** R151: a genre matches when the search is the genre or the start of it (two letters or more). */
        public String genre(String needle)
        {
            if (needle.length() < 2)
                return "";
            for (int i = 0; i < genres.length; i++)
                if (genres[i].startsWith(needle))
                    return genreNames.get(i);
            return "";
        }

        /** R151: the year matches only when the search is the whole year. */
        public boolean year(String needle)
        {
            return !year.isEmpty() && year.equals(needle);
        }

        /** Titles, then people, then genre, then year; 0 for anything else. */
        public int rank(String needle)
        {
            int title = titleRank(needle);
            if (title > 0)
                return 1000 + title;
            int person = peopleRank(needle);
            if (person > 0)
                return 500 + person;
            if (!genre(needle).isEmpty())
                return 300;
            return year(needle) ? 200 : 0;
        }

        /** R151: why a title that isn't matched by its title is shown: "Drama · genre" or "Released 2019". */
        public String reason(String needle)
        {
            if (titleRank(needle) > 0 || peopleRank(needle) > 0)
                return "";
            String genre = genre(needle);
            if (!genre.isEmpty())
                return genre + " · genre";
            return year(needle) ? "Released " + year : "";
        }
    }

    /** R151: titles and original titles outrank people; the file name and words across fields never match. */
    public static int rankFields(String query, List<String> titles, List<String> people, String filename)
    {
        return new Fields(titles, people, filename).rank(prepare(query));
    }

    public static final class Document<T>
    {
        public final T value;
        public final List<String> titles;
        public final List<String> people;
        public final String filename;

        public Document(T value, List<String> titles, List<String> people, String filename)
        {
            this.value = value;
            this.titles = titles;
            this.people = people;
            this.filename = filename;
        }
    }

    public static final class Ranked<T>
    {
        public final T value;
        public final int rank;

        private Ranked(T value, int rank)
        {
            this.value = value;
            this.rank = rank;
        }
    }

    public static <T> List<Ranked<T>> ranked(String query, List<Document<T>> documents)
    {
        List<Ranked<T>> result = new ArrayList<>();
        if (articles(fold(query)).isEmpty())
            return Collections.emptyList();
        for (Document<T> document : documents)
        {
            int score = rankFields(query, document.titles, document.people, document.filename);
            if (score > 0)
                result.add(new Ranked<>(document.value, score));
        }
        result.sort(Comparator.comparingInt((Ranked<T> item) -> item.rank).reversed());
        return Collections.unmodifiableList(result);
    }

    public static boolean matches(String query, String... values)
    {
        return fold(query).isEmpty() || rank(query, values) > 0;
    }

    private PreviewSearchText()
    {
    }
}
