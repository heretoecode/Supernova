package com.archos.mediacenter.video.leanback.search;
import java.text.Normalizer;
import java.util.Locale;
import java.util.List;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.regex.Pattern;

/** Bounded Unicode matching and ranking over actual indexed library fields. */
public final class PreviewSearchText
{
    // R11: compiled once. Search used to compile these afresh for every field of every title.
    private static final Pattern MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern NOT_WORD = Pattern.compile("[^\\p{L}\\p{N}]+");
    private static final Pattern SPACES = Pattern.compile(" +");
    private static final Pattern ARTICLE = Pattern.compile("^(the|an|a)(?: +|$)");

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

    private static boolean allTokensPresent(String[] tokens, String candidate)
    {
        if (candidate.isEmpty())
            return false;
        String[] words = candidate.split(" ");
        for (String token : tokens)
        {
            boolean present = false;
            for (String word : words)
                if (word.startsWith(token) || token.length() >= 4 && oneEdit(token, word))
                {
                    present = true;
                    break;
                }
            if (!present)
                return false;
        }
        return true;
    }

    /** R11: one title's search fields, prepared once when the index is built. */
    public static final class Fields
    {
        final String[] titles;
        final String[] people;
        final String across;
        final String titlesAcross;
        final String peopleAcross;
        final String filename;

        public Fields(List<String> titles, List<String> people, String filename)
        {
            this.titles = prepareAll(titles);
            this.people = prepareAll(people);
            List<String> combined = new ArrayList<>(titles);
            combined.addAll(people);
            combined.removeIf(value -> value == null || value.isEmpty());
            this.across = prepare(String.join(" ", combined));
            this.titlesAcross = joined(titles);
            this.peopleAcross = joined(people);
            this.filename = prepare(filename);
        }

        private static String[] prepareAll(List<String> values)
        {
            String[] prepared = new String[values.size()];
            for (int i = 0; i < prepared.length; i++)
                prepared[i] = prepare(values.get(i));
            return prepared;
        }

        private static String joined(List<String> values)
        {
            List<String> kept = new ArrayList<>(values);
            kept.removeIf(value -> value == null || value.isEmpty());
            return prepare(String.join(" ", kept));
        }

        /** Matches the titles alone: as {@code rankFields(query, titles, none, "")}. */
        public int titleRank(String needle)
        {
            return Math.max(rankPrepared(needle, titles), rankPrepared(needle, titlesAcross));
        }

        /** Matches the people alone: as {@code rankFields(query, none, people, "")}. */
        public int peopleRank(String needle)
        {
            return Math.max(rankPrepared(needle, people), rankPrepared(needle, peopleAcross));
        }

        /** The same order as {@link #rankFields}: titles, then people, then both together, then the file name. */
        public int rank(String needle)
        {
            int title = rankPrepared(needle, titles);
            if (title > 0)
                return 1000 + title;
            int person = rankPrepared(needle, people);
            if (person > 0)
                return 500 + person;
            int acrossFields = rankPrepared(needle, across);
            if (acrossFields > 0)
                return 400 + acrossFields;
            int file = rankPrepared(needle, filename);
            return file == 0 ? 0 : 100 + file;
        }
    }

    /** Titles/original titles outrank people/studios; a filename-only hit is always last. */
    public static int rankFields(String query, List<String> titles, List<String> people, String filename)
    {
        int title = rank(query, titles.toArray(new String[0]));
        if (title > 0)
            return 1000 + title;
        int person = rank(query, people.toArray(new String[0]));
        if (person > 0)
            return 500 + person;
        List<String> combined = new ArrayList<>(titles);
        combined.addAll(people);
        combined.removeIf(value -> value == null || value.isEmpty());
        int acrossFields = rank(query, String.join(" ", combined));
        if (acrossFields > 0)
            return 400 + acrossFields;
        int file = rank(query, filename);
        return file == 0 ? 0 : 100 + file;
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

    /** At most one substitution/insertion/deletion; no unbounded matrix allocation. */
    static boolean oneEdit(String a, String b)
    {
        if (Math.abs(a.length() - b.length()) > 1)
            return false;
        int i = 0, j = 0, edits = 0;
        while (i < a.length() && j < b.length())
        {
            if (a.charAt(i) == b.charAt(j))
            {
                i++;
                j++;
                continue;
            }
            if (++edits > 1)
                return false;
            if (a.length() <= b.length())
                j++;
            if (a.length() >= b.length())
                i++;
        }
        return edits + (a.length() - i) + (b.length() - j) <= 1;
    }

    private PreviewSearchText()
    {
    }
}
