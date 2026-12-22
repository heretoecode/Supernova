package com.archos.mediacenter.video.people;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** What a title has in common with others: all {@link Suggestions} is given to work with. */
public final class TitleFacts
{
    /** Its name where users and tags are kept ({@link Titles}). */
    public final String title;
    public final String name;
    public final boolean show;
    public int year;
    public double rating;
    public boolean forChildren;
    public String collection = "";
    public final Set<String> genres = new LinkedHashSet<>();
    public final Set<String> studios = new LinkedHashSet<>();
    public final Set<String> directors = new LinkedHashSet<>();
    public final Set<String> leads = new LinkedHashSet<>();
    public final Set<String> keywords = new LinkedHashSet<>();
    /** The folders its files are in, by name. */
    public final Set<String> folders = new LinkedHashSet<>();

    public TitleFacts(String title, String name, boolean show)
    {
        this.title = title;
        this.name = name;
        this.show = show;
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

    /** True when these words hold that word or phrase: "christmas eve" holds "Christmas", "warrior" doesn't hold "war". */
    static boolean holds(String words, String phrase)
    {
        String wanted = plain(phrase);
        return !wanted.isEmpty() && (" " + plain(words) + " ").contains(" " + wanted + " ");
    }

    static String plain(String words)
    {
        return words.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]+", " ").trim();
    }

    /** "9 films", "1 show", "4 titles" when there are both. */
    static String kind(Collection<TitleFacts> titles)
    {
        long shows = titles.stream().filter(one -> one.show).count();
        String word = shows == 0 ? "film" : shows == titles.size() ? "show" : "title";
        return titles.size() == 1 ? word : word + "s";
    }
}
