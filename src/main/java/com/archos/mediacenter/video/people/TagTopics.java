package com.archos.mediacenter.video.people;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * What may become a new tag, and what it is called. TMDB's keywords run to thousands ("based on novel or book"), and a
 * large studio says nothing about a film, so only subjects a person would name a tag after are offered.
 */
final class TagTopics
{
    /** A keyword's subject and the icon it suggests; null for the icon most of the titles share. */
    private static final Map<String, String> SUBJECTS = new LinkedHashMap<>();
    /** The same subjects as whole words ({@link TitleFacts#spaced}), the longest first. */
    private static final List<String> LONGEST_FIRST = new ArrayList<>();
    private static final Pattern COMPANY = Pattern.compile(" (inc|llc|ltd)$");
    private static final Pattern STUDIO_FIRST = Pattern.compile("(?i)^studio (?=\\S)");
    private static final Pattern STUDIO_LAST = Pattern.compile(
        "(?i)(?<=\\S) (animation|collection|entertainment|films?|pictures|productions?|studios?|television)$");
    private static final Set<String> LARGE = Set.of(
        "warner bros pictures", "warner bros", "warner bros television", "universal pictures", "paramount",
        "paramount pictures", "columbia pictures", "20th century fox", "20th century studios", "sony pictures",
        "new line cinema", "metro goldwyn mayer", "tristar pictures", "touchstone pictures", "lionsgate",
        "miramax", "canal", "netflix", "amazon", "amazon studios", "prime video", "apple tv", "hulu", "disney",
        "hbo", "nbc", "abc", "cbs", "fox", "bbc one", "bbc two", "itv1", "channel 4", "tf1 films production",
        "dune entertainment", "tsg entertainment", "regency enterprises", "village roadshow pictures",
        "relativity media", "legendary pictures", "walt disney pictures", "film4 productions", "studiocanal");

    static
    {
        SUBJECTS.put("christmas", "Christmas tree");
        SUBJECTS.put("halloween", "Pumpkin");
        SUBJECTS.put("winter", "Snowflake");
        SUBJECTS.put("summer", "Sun");
        SUBJECTS.put("space", "Rocket");
        SUBJECTS.put("space travel", "Rocket");
        SUBJECTS.put("superhero", "Star");
        SUBJECTS.put("royalty", "Crown");
        SUBJECTS.put("cat", "Cat");
        SUBJECTS.put("dog", "Dog");
        SUBJECTS.put("football", "Football");
        SUBJECTS.put("video game", "Gamepad");
        SUBJECTS.put("anime", "Popcorn");
        for (String subject : List.of(
                 "time travel", "heist", "zombie", "vampire", "werewolf", "dinosaur", "dragon", "magic", "robot",
                 "alien", "artificial intelligence", "martial arts", "spy", "wedding", "boxing", "motor racing",
                 "pirate", "world war ii", "world war i", "cold war", "submarine", "shark", "dystopia",
                 "post apocalyptic future", "stop motion", "cooking", "chess", "ghost", "haunted house", "serial killer",
                 "road trip", "high school", "ballet", "mafia", "prison", "courtroom", "mythology", "fairy tale",
                 "samurai", "ninja", "train", "airplane", "mountain", "island", "baseball", "basketball", "tennis",
                 "horse", "witch", "monster", "kaiju", "virtual reality", "parallel universe", "ancient rome",
                 "ancient egypt", "medieval", "treasure hunt", "political thriller", "silent film", "film noir"))
        {
            SUBJECTS.put(subject, null);
        }
        SUBJECTS.keySet().forEach(subject -> LONGEST_FIRST.add(TitleFacts.spaced(subject)));
        LONGEST_FIRST.sort(Comparator.comparingInt(subject -> -subject.length()));
    }

    private TagTopics()
    {
    }

    /** The subject a keyword is about: "christmas party" is about "christmas"; null for one that makes no tag. */
    static String subject(String keyword)
    {
        return subjectOf(TitleFacts.spaced(keyword));
    }

    /** The same for a keyword that is spaced already. */
    static String subjectOf(String spaced)
    {
        for (String subject : LONGEST_FIRST)
        {
            if (spaced.contains(subject))
            {
                return subject.trim();
            }
        }
        return null;
    }

    static String icon(String subject)
    {
        return SUBJECTS.get(subject);
    }

    static boolean large(String studio)
    {
        return LARGE.contains(COMPANY.matcher(TitleFacts.plain(studio)).replaceAll(""));
    }

    /** "Studio Ghibli" makes Ghibli, "Pixar Animation Studios" Pixar, "The Long Night Collection" The Long Night. */
    static String shorter(String name)
    {
        String made = name.trim();
        for (String before = ""; !before.equals(made);)
        {
            before = made;
            made = STUDIO_LAST.matcher(STUDIO_FIRST.matcher(made).replaceAll("")).replaceAll("");
        }
        return made;
    }

    static String capital(String words)
    {
        return words.isEmpty() ? words : Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }
}
