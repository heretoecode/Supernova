package com.archos.mediacenter.video.people;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** What a title has in common with others: all {@link Suggestions} is given to work with. */
public final class TitleFacts
{
    private static final Pattern BETWEEN_WORDS = Pattern.compile("[^\\p{L}\\p{N}]+");
    /** Its name where users and tags are kept ({@link Titles}). */
    public final String title;
    public final String name;
    public final boolean show;
    public int year;
    public double rating;
    public boolean forChildren;
    public String collection = "";
    /** Each word once, in short lists: a large library keeps ten thousand of these at a time. */
    public final List<String> genres = new ArrayList<>(0);
    public final List<String> studios = new ArrayList<>(0);
    public final List<String> directors = new ArrayList<>(0);
    public final List<String> leads = new ArrayList<>(0);
    public final List<String> keywords = new ArrayList<>(0);
    /** The folders its files are in, by name. */
    public final List<String> folders = new ArrayList<>(0);

    public TitleFacts(String title, String name, boolean show)
    {
        this.title = title;
        this.name = name;
        this.show = show;
    }

    /** What isn't among them yet. */
    static void add(List<String> to, Collection<String> more)
    {
        for (String one : more)
        {
            if (!to.contains(one))
            {
                to.add(one);
            }
        }
    }

    /** "Ada North (Mia, the pilot), Bo West" is two people; what they play is left out. */
    public static List<String> people(String words, int most)
    {
        List<String> people = new ArrayList<>();
        int inside = 0;
        StringBuilder one = new StringBuilder();
        for (char letter : (words == null ? "" : words + ",").toCharArray())
        {
            if (letter == ',' && inside <= 0)
            {
                String name = one.toString().trim();
                if (!name.isEmpty() && people.size() < most)
                {
                    people.add(name);
                }
                one.setLength(0);
                continue;
            }
            inside += letter == '(' ? 1 : letter == ')' ? -1 : 0;
            if (inside == 0 && letter != ')')
            {
                one.append(letter);
            }
        }
        return people;
    }

    /**
     * Small letters, and a single space for all that is neither a letter nor a number; "!!!" stays as it is. A folder
     * named on a Mac spells "ë" as an e and two dots: here it is one letter, as it is everywhere else.
     */
    static String plain(String words)
    {
        String small = Normalizer.normalize(words, Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
        String plain = BETWEEN_WORDS.matcher(small).replaceAll(" ").trim();
        return plain.isEmpty() ? small.trim() : plain;
    }

    /**
     * The plain words with a space at either end, so that one holds another only as whole words: "christmas eve" holds
     * "Christmas", "warrior" doesn't hold "war".
     */
    static String spaced(String words)
    {
        return " " + plain(words) + " ";
    }

    /** "9 films", "1 show", "4 titles" when there are both. */
    static String kind(Collection<TitleFacts> titles)
    {
        long shows = titles.stream().filter(one -> one.show).count();
        String word = shows == 0 ? "film" : shows == titles.size() ? "show" : "title";
        return titles.size() == 1 ? word : word + "s";
    }
}
