package com.archos.mediacenter.video.people;

import com.archos.mediacenter.video.leanback.PickerIcons;
import com.archos.mediacenter.video.leanback.TitleOrder;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Which tags would suit which titles (USERS_TAGS.md, "Tag suggestions from TMDB and from your own use"). Only ever a
 * suggestion: nothing here changes anything. Worked out from {@link TitleFacts} alone, so every rule can be tested.
 */
public final class Suggestions
{
    /** Titles that must share something before a new tag is offered for it. */
    public static final int NEW_TAG_FROM = 5;
    /** New tags offered at once; the next ones come when these are made or skipped. */
    static final int NEW_TAGS = 3;
    /** Titles by one studio or person that must carry a tag before the others are thought to belong to it. */
    private static final int ALIKE_FROM = 3;
    /** Titles a tag needs before it is clear what they have in common. */
    private static final int LEARN_FROM = 5;
    /** Where skipped new tags are kept, in place of a title. */
    public static final String NEW = "new tag";
    private static final String NONE_YET = ", none tagged yet";

    /** One title and the tag or user that would suit it, with the reason in a line. */
    public static final class Suggestion
    {
        public final TitleFacts title;
        /** One of the two; the other is null. */
        public final Tag tag;
        public final Person user;
        public final String why;
        final int strength;
        private final String what;

        Suggestion(TitleFacts title, Tag tag, Person user, String why, int strength)
        {
            this.title = title;
            this.tag = tag;
            this.user = user;
            this.why = why;
            this.strength = strength;
            what = tag != null ? "tag:" + tag.id : "user:" + user.id;
        }

        public String what()
        {
            return what;
        }

        public String name()
        {
            return tag != null ? tag.name : user.name;
        }

        public String icon()
        {
            return tag != null ? tag.icon : user.icon;
        }
    }

    /** A tag that isn't there yet, and the titles it would be for. */
    public static final class NewTag
    {
        public final String name;
        public final String icon;
        public final String why;
        /** Without the icon it would get, which a row that shows the icon needn't say. */
        public final String reason;
        /** What a skip remembers: "studio:Studio Ghibli". */
        public final String what;
        public final List<TitleFacts> titles;
        final int strength;

        NewTag(String name, String icon, String reason, String what, List<TitleFacts> titles, int strength)
        {
            this.name = name;
            this.icon = icon;
            this.reason = reason;
            why = reason + " · icon: " + icon;
            this.what = what;
            this.titles = titles;
            this.strength = strength;
        }

        /** "9 films". */
        public String count()
        {
            return Suggestions.count(titles);
        }

        /** "The other 8 Studio Ghibli films", once one of them has the tag. */
        public String others()
        {
            String shared = reason.substring(reason.indexOf(' '));
            return "The other " + (titles.size() - 1) + shared.replace(NONE_YET, "");
        }
    }

    /** Every suggestion a title has, the strongest first; titles with the strongest first. */
    public final Map<String, List<Suggestion>> byTitle = new LinkedHashMap<>();
    public final List<NewTag> newTags;
    /** Every new tag there could be, the clearest first; those about the same titles included. */
    private final List<NewTag> anyNew;
    private final People people;
    private final List<TitleFacts> titles;
    private final Map<String, List<TitleFacts>> everyStudio;
    private final Map<String, List<TitleFacts>> everyDirector;
    private final Map<String, List<TitleFacts>> everyLead;
    private final Map<String, List<TitleFacts>> everyGenre;
    /** Every keyword and folder name in the library, once, as whole words: ten thousand titles repeat most of them. */
    private final Map<String, String> keywords;
    private final Map<String, String> folders;
    /** The keywords a tag could be named after, and that subject. */
    private final Map<String, String> subjects = new HashMap<>();
    private final int usualYear;
    private final boolean mostForChildren;

    private Suggestions(People people, List<TitleFacts> titles, Map<String, Set<Long>> watchedBy, long usual)
    {
        this.people = people;
        this.titles = titles;
        everyStudio = by(titles, one -> one.studios);
        everyDirector = by(titles, one -> one.directors);
        everyLead = by(titles, one -> one.leads);
        everyGenre = by(titles, one -> one.genres);
        keywords = spaced(titles, one -> one.keywords);
        folders = spaced(titles, one -> one.folders);
        keywords.forEach((keyword, words) -> {
            String subject = TagTopics.subjectOf(words);
            if (subject != null)
            {
                subjects.put(keyword, subject);
            }
        });
        usualYear = percentile(titles, one -> one.year, 50);
        mostForChildren = most(titles, one -> one.forChildren);
        List<Suggestion> all = new ArrayList<>();
        namesakes(all);
        for (Tag tag : people.tags())
        {
            forGroup(tag, null, people.titlesWith(tag.id), all);
            lookAlikes(tag, all);
        }
        for (Person user : people.users())
        {
            if (!user.guest())
            {
                forGroup(null, user, people.titlesOf(user.id), all);
            }
        }
        watchers(watchedBy, usual, all);
        all.sort(Comparator.<Suggestion>comparingInt(one -> -one.strength)
                     .thenComparing(one -> one.title.name, TitleOrder.BY_NAME));
        for (Suggestion one : all)
        {
            List<Suggestion> has = byTitle.computeIfAbsent(one.title.title, k -> new ArrayList<>());
            if (!says(has, one.what()))
            {
                has.add(one);
            }
        }
        anyNew = everyNew(titles);
        newTags = apart(anyNew, NEW_TAGS);
    }

    /**
     * The strongest few for one title, for its Tags list: each a {@link Suggestion} or a {@link NewTag} (USERS_TAGS.md
     * `06`).
     */
    public List<Object> forTitle(String title, int most)
    {
        List<Object> found = new ArrayList<>(byTitle.getOrDefault(title, Collections.emptyList()));
        List<NewTag> about = new ArrayList<>(anyNew);
        about.removeIf(one -> one.titles.stream().noneMatch(has -> has.title.equals(title)));
        found.addAll(apart(about, most));
        found.sort(Comparator.comparingInt(one -> -(one instanceof NewTag ? ((NewTag) one).strength
            : ((Suggestion) one).strength)));
        return new ArrayList<>(found.subList(0, Math.min(most, found.size())));
    }

    /**
     * The titles a tag was offered for before it was there: with Ghibli made for one of nine films, the other eight are
     * still suggested.
     */
    private void namesakes(List<Suggestion> all)
    {
        shared(titles, (what, name, why, icon, has, strength) -> {
            Tag tag = people.tag(name);
            if (tag == null)
            {
                return;
            }
            for (TitleFacts one : has)
            {
                if (!people.tagsOf(one.title).contains(tag.id) && !people.skipped(one.title, "tag:" + tag.id))
                {
                    all.add(new Suggestion(one, tag, null, "one of " + why, strength));
                }
            }
        });
    }

    private static boolean says(List<Suggestion> suggestions, String what)
    {
        for (Suggestion one : suggestions)
        {
            if (one.what().equals(what))
            {
                return true;
            }
        }
        return false;
    }

    private static Map<String, String> spaced(List<TitleFacts> titles, Function<TitleFacts, List<String>> words)
    {
        Map<String, String> spaced = new HashMap<>();
        titles.forEach(one -> words.apply(one).forEach(
            word -> spaced.computeIfAbsent(word, TitleFacts::spaced)));
        return spaced;
    }

    private static Set<String> those(Map<String, String> words, Predicate<String> which)
    {
        Set<String> found = new HashSet<>();
        words.forEach((word, spaced) -> {
            if (which.test(spaced))
            {
                found.add(word);
            }
        });
        return found;
    }

    private static String first(List<String> words, Set<String> among)
    {
        for (String word : among.isEmpty() ? Collections.<String>emptyList() : words)
        {
            if (among.contains(word))
            {
                return word;
            }
        }
        return null;
    }

    /**
     * {@code watchedBy} is who has ever played each title; {@code usual} the default user, who watches most things
     * alone, so that says nothing.
     */
    public static Suggestions of(People people, List<TitleFacts> titles, Map<String, Set<Long>> watchedBy, long usual)
    {
        return new Suggestions(people, titles, watchedBy, usual);
    }

    /** One row per title, its strongest suggestion. */
    public List<Suggestion> strongest()
    {
        List<Suggestion> first = new ArrayList<>();
        byTitle.values().forEach(has -> first.add(has.get(0)));
        return first;
    }

    // Titles for a tag or a user that is there.

    private void forGroup(Tag tag, Person user, Set<String> members, List<Suggestion> all)
    {
        String name = tag != null ? tag.name : user.name;
        List<TitleFacts> has = new ArrayList<>();
        List<TitleFacts> others = new ArrayList<>();
        for (TitleFacts one : titles)
        {
            (members.contains(one.title) ? has : others).add(one);
        }
        Function<TitleFacts, Collection<String>> collection = one -> one.collection.isEmpty()
            ? Collections.emptyList() : Collections.singletonList(one.collection);
        Map<String, List<TitleFacts>> collections = by(has, collection);
        Map<String, List<TitleFacts>> studios = tag == null ? Collections.emptyMap() : by(has, one -> one.studios);
        Map<String, List<TitleFacts>> directors = tag == null ? Collections.emptyMap() : by(has, one -> one.directors);
        Map<String, List<TitleFacts>> leads = tag == null ? Collections.emptyMap() : by(has, one -> one.leads);
        String wanted = TitleFacts.spaced(name);
        Set<String> said = tag == null ? Collections.emptySet() : those(keywords, words -> words.contains(wanted));
        Set<String> called = those(folders, wanted::equals);
        String what = tag != null ? "tag:" + tag.id : "user:" + user.id;
        for (TitleFacts one : others)
        {
            if (people.skipped(one.title, what) || user != null && !people.usersOf(one.title).isEmpty())
            {
                continue;
            }
            String keyword = first(one.keywords, said);
            if (keyword != null)
            {
                all.add(new Suggestion(one, tag, user, "\"" + keyword + "\" in its TMDB keywords", 100));
            }
            String folder = first(one.folders, called);
            if (folder != null)
            {
                all.add(new Suggestion(one, tag, user, "in the folder " + folder, 95));
            }
            List<TitleFacts> series = collections.get(one.collection);
            if (series != null)
            {
                all.add(new Suggestion(one, tag, user, "same collection as " + series.size() + " you tagged " + name,
                                       90));
            }
            alike(one, tag, one.studios, studios, everyStudio, false, 70, all);
            alike(one, tag, one.directors, directors, everyDirector, true, 65, all);
            alike(one, tag, one.leads, leads, everyLead, true, 55, all);
        }
    }

    /** "4 Nolan films are tagged Classics": three or more, and at least half of what there is by them. */
    private static void alike(TitleFacts one, Tag tag, List<String> names, Map<String, List<TitleFacts>> tagged,
                              Map<String, List<TitleFacts>> every, boolean person, int strength, List<Suggestion> all)
    {
        for (String name : names)
        {
            List<TitleFacts> has = tagged.getOrDefault(name, Collections.emptyList());
            if (has.size() >= ALIKE_FROM && has.size() * 2 >= every.get(name).size()
                && (person || !TagTopics.large(name)))
            {
                String called = person ? name.substring(name.lastIndexOf(' ') + 1) : name;
                all.add(new Suggestion(one, tag, null, has.size() + " " + called + " " + TitleFacts.kind(has)
                                                           + " are tagged " + tag.name, strength));
                return;
            }
        }
    }

    private static Map<String, List<TitleFacts>> by(Collection<TitleFacts> titles,
                                                    Function<TitleFacts, Collection<String>> values)
    {
        Map<String, List<TitleFacts>> found = new LinkedHashMap<>();
        for (TitleFacts one : titles)
        {
            for (String value : values.apply(one))
            {
                found.computeIfAbsent(value, k -> new ArrayList<>()).add(one);
            }
        }
        return found;
    }

    // What a tag's titles have in common.

    /** "looks like your Classics: older, highly rated": at least two things, and not true of most of the library. */
    private void lookAlikes(Tag tag, List<Suggestion> all)
    {
        Set<String> members = people.titlesWith(tag.id);
        List<TitleFacts> has = new ArrayList<>(titles);
        has.removeIf(one -> !members.contains(one.title));
        if (has.size() < LEARN_FROM)
        {
            return;
        }
        List<String> words = new ArrayList<>();
        List<Function<TitleFacts, Boolean>> traits = new ArrayList<>();
        int until = percentile(has, one -> one.year, 80);
        if (until > 0 && until <= usualYear - 10)
        {
            words.add("older");
            traits.add(one -> one.year > 0 && one.year <= until);
        }
        int score = percentile(has, one -> (int) Math.round(one.rating * 10), 20);
        if (score >= 70)
        {
            words.add("highly rated");
            traits.add(one -> one.rating * 10 >= score);
        }
        if (most(has, one -> one.forChildren) && !mostForChildren)
        {
            words.add("for children");
            traits.add(one -> one.forChildren);
        }
        by(has, one -> one.genres).forEach((genre, with) -> {
            if (words.size() < 3 && with.size() * 10 >= has.size() * 8
                && everyGenre.get(genre).size() * 2 < titles.size())
            {
                words.add(genre);
                traits.add(one -> one.genres.contains(genre));
            }
        });
        if (traits.size() < 2)
        {
            return;
        }
        List<TitleFacts> like = new ArrayList<>(titles);
        like.removeIf(one -> traits.stream().anyMatch(trait -> !trait.apply(one)));
        if (like.size() * 10 > titles.size() * 4)
        {
            return;
        }
        for (TitleFacts one : like)
        {
            if (!members.contains(one.title) && !people.skipped(one.title, "tag:" + tag.id))
            {
                all.add(new Suggestion(one, tag, null, "looks like your " + tag.name + ": " + String.join(", ", words),
                                       40));
            }
        }
    }

    private static boolean most(List<TitleFacts> titles, Function<TitleFacts, Boolean> trait)
    {
        return titles.stream().filter(trait::apply).count() * 10 >= titles.size() * 8L;
    }

    /** The value this many in a hundred of the titles are at or below, those without one left out. */
    private static int percentile(List<TitleFacts> titles, Function<TitleFacts, Integer> value, int part)
    {
        List<Integer> values = new ArrayList<>();
        titles.forEach(one -> values.add(value.apply(one)));
        values.removeIf(one -> one <= 0);
        Collections.sort(values);
        return values.isEmpty() ? 0 : values.get(Math.min(values.size() - 1, values.size() * part / 100));
    }

    // Who watches it.

    private void watchers(Map<String, Set<Long>> watchedBy, long usual, List<Suggestion> all)
    {
        for (TitleFacts one : titles)
        {
            Set<Long> by = watchedBy.getOrDefault(one.title, Collections.emptySet());
            Person user = by.size() == 1 ? people.user(by.iterator().next()) : null;
            if (user != null && !user.guest() && user.id != usual && people.usersOf(one.title).isEmpty()
                && !people.skipped(one.title, "user:" + user.id))
            {
                all.add(new Suggestion(one, null, user, "only " + user.name + " watches this", 85));
            }
        }
    }

    // Tags that aren't there yet.

    /**
     * Something five or more of these titles share that no tag covers yet: a collection, a small studio, a director or a
     * subject among their keywords. The clearest few, each about different titles.
     */
    public List<NewTag> newTags(List<TitleFacts> among)
    {
        return apart(everyNew(among), NEW_TAGS);
    }

    private List<NewTag> everyNew(List<TitleFacts> among)
    {
        List<NewTag> found = new ArrayList<>();
        shared(among, (what, name, why, icon, has, strength) -> offer(found, what, name, why, icon, has, strength));
        found.sort(Comparator.<NewTag>comparingInt(one -> -one.strength - Math.min(20, one.titles.size()))
                       .thenComparing(one -> one.name));
        return found;
    }

    private interface Shared
    {
        void by(String what, String name, String why, String icon, List<TitleFacts> has, int strength);
    }

    /** Whatever enough of these titles have in common, with the name a tag for it would have. */
    private void shared(List<TitleFacts> among, Shared then)
    {
        enough(among, one -> one.collection.isEmpty() ? Collections.emptyList()
                                                      : Collections.singletonList(one.collection))
            .forEach((name, has) -> then.by("collection:" + name, TagTopics.shorter(name),
                                            count(has) + " from " + name, null, has, 60));
        enough(among, one -> one.studios).forEach((name, has) -> {
            if (!TagTopics.large(name))
            {
                then.by("studio:" + name, TagTopics.shorter(name), has.size() + " " + name + " "
                            + TitleFacts.kind(has), name.contains("Ghibli") ? "Cat" : null, has, 55);
            }
        });
        enough(among, one -> one.directors).forEach((name, has) -> then.by(
            "director:" + name, name, has.size() + " " + name + " " + TitleFacts.kind(has), null, has, 45));
        enough(among, this::subjects).forEach((subject, has) -> then.by(
            "keyword:" + subject, TagTopics.capital(subject),
            count(has) + " with \"" + subject + "\" in their TMDB keywords",
            TagTopics.icon(subject), has, TagTopics.icon(subject) == null ? 40 : 58));
    }

    /** The first few, each about different titles. */
    private static List<NewTag> apart(List<NewTag> found, int most)
    {
        List<NewTag> kept = new ArrayList<>();
        for (NewTag one : found)
        {
            if (kept.size() < most && kept.stream().noneMatch(other -> overlap(one, other)))
            {
                kept.add(one);
            }
        }
        return kept;
    }

    private static Map<String, List<TitleFacts>> enough(List<TitleFacts> titles,
                                                        Function<TitleFacts, Collection<String>> values)
    {
        Map<String, List<TitleFacts>> found = by(titles, values);
        found.values().removeIf(has -> has.size() < NEW_TAG_FROM);
        return found;
    }

    private Collection<String> subjects(TitleFacts one)
    {
        Set<String> about = new LinkedHashSet<>();
        one.keywords.forEach(keyword -> about.add(subjects.get(keyword)));
        about.remove(null);
        return about;
    }

    private static String count(List<TitleFacts> titles)
    {
        return titles.size() + " " + TitleFacts.kind(titles);
    }

    private static boolean overlap(NewTag one, NewTag other)
    {
        Set<TitleFacts> shared = new HashSet<>(one.titles);
        shared.retainAll(new HashSet<>(other.titles));
        return one.name.equalsIgnoreCase(other.name) || shared.size() * 10 >= one.titles.size() * 6;
    }

    private void offer(List<NewTag> found, String what, String name, String why, String icon, List<TitleFacts> has,
                       int strength)
    {
        if (name.isEmpty() || people.tag(name) != null || people.skipped(NEW, what))
        {
            return;
        }
        // Not for what is true of most of a large library, nor for what a tag already gathers.
        if (titles.size() >= 40 && has.size() * 4 > titles.size())
        {
            return;
        }
        Map<Long, Integer> tagged = new HashMap<>();
        has.forEach(one -> people.tagsOf(one.title).forEach(tag -> tagged.merge(tag, 1, Integer::sum)));
        if (tagged.values().stream().anyMatch(count -> count * 2 >= has.size()))
        {
            return;
        }
        String mark = icon != null ? icon : icon(has);
        found.add(new NewTag(name, mark, why + (tagged.isEmpty() ? NONE_YET : ""), what, has, strength));
    }

    /** The genre most of them share, else a film reel. */
    private static String icon(List<TitleFacts> has)
    {
        String most = "Film reel";
        int count = has.size() / 2;
        for (Map.Entry<String, List<TitleFacts>> genre : by(has, one -> one.genres).entrySet())
        {
            if (genre.getValue().size() > count && PickerIcons.known(genre.getKey()))
            {
                most = genre.getKey();
                count = genre.getValue().size();
            }
        }
        return most;
    }

    // Several at once.

    /** What Add suggested tags would do: nothing happens until {@link #apply}. Users are never added this way. */
    public static final class Plan
    {
        /** Each title and the tags it gets, new ones included, the strongest first. */
        public final Map<TitleFacts, List<Object>> adds = new LinkedHashMap<>();
        public final Set<NewTag> newTags = new LinkedHashSet<>();
        public int tags;

        /** The new tags are made, everything is added in one write; answers with the tags that weren't there yet. */
        public List<Tag> apply(People people, long madeBy)
        {
            Map<NewTag, Long> made = new HashMap<>();
            List<Tag> fresh = new ArrayList<>();
            for (NewTag one : newTags)
            {
                // Made by hand since it was suggested: that one is used, and Undo leaves it be.
                boolean there = people.tag(one.name) != null;
                Tag tag = people.addTag(one.name, one.icon, madeBy);
                made.put(one, tag.id);
                if (!there)
                {
                    fresh.add(tag);
                }
            }
            Map<String, Set<Long>> more = new LinkedHashMap<>();
            adds.forEach((title, what) -> {
                Set<Long> ids = new LinkedHashSet<>();
                what.forEach(one -> ids.add(one instanceof Tag ? ((Tag) one).id : made.get(one)));
                more.put(title.title, ids);
            });
            people.addTags(more);
            return fresh;
        }
    }

    /** The {@code most} strongest tags for each of these titles (null: every title). */
    public Plan plan(Collection<String> wanted, int most)
    {
        List<TitleFacts> among = new ArrayList<>(titles);
        Set<String> those = wanted == null ? null : new HashSet<>(wanted);
        among.removeIf(one -> those != null && !those.contains(one.title));
        Map<NewTag, Set<TitleFacts>> fresh = new LinkedHashMap<>();
        (wanted == null ? newTags : newTags(among)).forEach(tag -> fresh.put(tag, new HashSet<>(tag.titles)));
        Plan plan = new Plan();
        for (TitleFacts one : among)
        {
            Map<Object, Integer> choices = new LinkedHashMap<>();
            for (Suggestion has : byTitle.getOrDefault(one.title, Collections.emptyList()))
            {
                if (has.tag != null)
                {
                    choices.put(has.tag, has.strength);
                }
            }
            fresh.forEach((tag, has) -> {
                if (has.contains(one))
                {
                    choices.put(tag, tag.strength);
                }
            });
            List<Object> best = new ArrayList<>(choices.keySet());
            best.sort(Comparator.comparingInt(choice -> -choices.get(choice)));
            best = best.subList(0, Math.min(most, best.size()));
            if (!best.isEmpty())
            {
                plan.adds.put(one, new ArrayList<>(best));
                plan.tags += best.size();
                best.forEach(choice -> {
                    if (choice instanceof NewTag)
                    {
                        plan.newTags.add((NewTag) choice);
                    }
                });
            }
        }
        return plan;
    }
}
