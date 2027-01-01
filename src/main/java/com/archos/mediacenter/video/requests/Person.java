package com.archos.mediacenter.video.requests;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** #364: a person and everything they were in, as Seerr passes it on from TMDB (DISCOVER_REQUEST.md, `tv/08`). */
public final class Person
{
    private static final List<String> JOBS =
        Arrays.asList("Creator", "Director", "Writer", "Screenplay", "Story", "Producer", "Executive Producer",
                      "Original Music Composer", "Director of Photography", "Editor");

    /** One title and what the person did in it: "as Nell", "director". */
    public static final class Credit
    {
        public final SeerrTitle title;
        public final String part;
        /** How many people have rated it: what a person is known for, more or less. */
        final int votes;

        Credit(SeerrTitle title, String part, int votes)
        {
            this.title = title;
            this.part = part;
            this.votes = votes;
        }

        /** "2024 · as Kit". */
        public String line()
        {
            String year = title.year() > 0 ? String.valueOf(title.year()) : "";
            return year.isEmpty() || part.isEmpty() ? year + part : year + " · " + part;
        }
    }

    public final long id;
    public final String name;
    public final String portrait;
    public final String biography;
    /** "Actor · Director · born 3 March 1984 (42)". */
    public final String line;
    /** Newest first; what isn't out yet before the rest. */
    public final List<Credit> titles;

    private Person(JSONObject from, List<Credit> titles, String roles, LocalDate today)
    {
        id = from.optLong("id");
        name = SeerrTitle.text(from, "name");
        portrait = SeerrTitle.picture(from, "profilePath");
        biography = SeerrTitle.text(from, "biography").replaceAll("\\s+", " ");
        this.titles = titles;
        String life = life(TitleState.date(SeerrTitle.text(from, "birthday")),
                           TitleState.date(SeerrTitle.text(from, "deathday")), today);
        line = roles.isEmpty() || life.isEmpty() ? roles + life : roles + " · " + life;
    }

    /** "born 3 March 1984 (42)", "born 3 March 1940, died 2011 (71)". */
    static String life(LocalDate born, LocalDate died, LocalDate today)
    {
        if (born == null)
        {
            return "";
        }
        String words = "born " + born.format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK));
        int age = Period.between(born, died == null ? today : died).getYears();
        return words + (died == null ? "" : ", died " + died.getYear()) + " (" + age + ")";
    }

    /** By TMDB's number, or by name where that isn't known. Off the main thread; null when nobody is found. */
    public static Person read(Context context, long id, String name)
    {
        long number = id > 0 ? id : named(ServerClient.get(context, MediaServer.SEERR, "search?page=1&query="
            + android.net.Uri.encode(name)).object().optJSONArray("results"), name);
        if (number <= 0)
        {
            return null;
        }
        ServerAnswer who = ServerClient.get(context, MediaServer.SEERR, "person/" + number);
        ServerAnswer all = ServerClient.get(context, MediaServer.SEERR, "person/" + number + "/combined_credits");
        return who.good() && all.good() ? of(who.object(), all.object(), LocalDate.now()) : null;
    }

    static long named(JSONArray found, String name)
    {
        for (int i = 0; found != null && i < found.length(); i++)
        {
            JSONObject one = found.optJSONObject(i);
            if (one != null && "person".equals(one.optString("mediaType")) && name.equalsIgnoreCase(
                    SeerrTitle.text(one, "name")))
            {
                return one.optLong("id");
            }
        }
        return 0;
    }

    static Person of(JSONObject who, JSONObject credits, LocalDate today)
    {
        Map<String, Credit> all = new LinkedHashMap<>();
        List<String> roles = new ArrayList<>();
        JSONArray cast = credits.optJSONArray("cast");
        for (int i = 0; cast != null && i < cast.length(); i++)
        {
            JSONObject one = cast.optJSONObject(i);
            String as = one == null ? "" : SeerrTitle.text(one, "character");
            add(all, one, as.isEmpty() ? "" : "as " + as);
        }
        if (!all.isEmpty())
        {
            roles.add("Actor");
        }
        JSONArray crew = credits.optJSONArray("crew");
        for (String job : JOBS)
        {
            for (int i = 0; crew != null && i < crew.length(); i++)
            {
                JSONObject one = crew.optJSONObject(i);
                if (one != null && job.equals(one.optString("job")))
                {
                    add(all, one, job.toLowerCase(Locale.UK));
                    String role = job.equals("Screenplay") || job.equals("Story") ? "Writer"
                        : job.equals("Executive Producer") ? "Producer" : job.equals("Original Music Composer")
                        ? "Composer" : job;
                    if (!roles.contains(role) && roles.size() < 3)
                    {
                        roles.add(role);
                    }
                }
            }
        }
        // What they are known for comes first: "Director · Actor".
        String known = SeerrTitle.text(who, "knownForDepartment");
        String first = known.equals("Directing") ? "Director" : known.equals("Writing") ? "Writer"
            : known.equals("Production") ? "Producer" : "Actor";
        roles.sort(Comparator.comparing(role -> !role.equals(first)));
        List<Credit> titles = new ArrayList<>(all.values());
        titles.sort(Comparator.comparing((Credit one) -> one.title.date == null ? LocalDate.MAX : one.title.date)
                        .reversed());
        return new Person(who, titles, String.join(" · ", roles), today);
    }

    private static void add(Map<String, Credit> all, JSONObject one, String part)
    {
        SeerrTitle title = one == null ? null : SeerrTitle.of(one.optString("mediaType"), one, LocalDate.now());
        if (title != null && !title.genre.equals("talk") && !title.genre.equals("news"))
        {
            all.putIfAbsent(title.key(), new Credit(title, part, one.optInt("voteCount")));
        }
    }

    public List<Credit> here(InLibrary library)
    {
        List<Credit> here = new ArrayList<>(titles);
        here.removeIf(one -> !library.has(one.title));
        return here;
    }

    /** The ones most people have seen, twelve at most. */
    public List<Credit> knownFor()
    {
        List<Credit> known = new ArrayList<>(titles);
        known.removeIf(one -> one.title.artwork(500).isEmpty() || one.part.equals("as Self"));
        known.sort(Comparator.comparing((Credit one) -> -one.votes));
        return known.subList(0, Math.min(12, known.size()));
    }
}
