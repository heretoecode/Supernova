package com.archos.mediacenter.video.metadata;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * P126 (owner, 11 Dec; R64: Three-Body had no UK rating on TMDB, so no badge anywhere). The age rating, in order:
 * TMDB's for the chosen country; else TMDB's for another country (the US first, then the others in TMDB's order);
 * else OMDb's (a US rating) when an OMDb key has been entered; each converted to the chosen country's scale so every
 * badge reads the same way (US TV-MA → 18, TV-14 → 15, R → 18, PG-13 → 12A). Otherwise none.
 */
public final class AgeRatingFallback
{
    /** A rating and, when converted, where it came from ("US", "TV-MA"). */
    public static final class Rating
    {
        public final String rating;
        public final String fromCountry;
        public final String fromRating;

        Rating(String rating, String fromCountry, String fromRating)
        {
            this.rating = rating;
            this.fromCountry = fromCountry;
            this.fromRating = fromRating;
        }

        /** True when it was converted from another country's rating (diagnostics say so; Details says from what). */
        public boolean converted()
        {
            return fromCountry != null;
        }

        /** Where a converted rating came from, for diagnostics only: never shown on a page (R203, owner, 17 Dec). */
        public String source()
        {
            if (!converted())
                return "";
            String from = "OMDB".equals(fromCountry) ? "the US rating (OMDb)" : "the " + fromCountry + " rating";
            return "From " + from + " " + fromRating;
        }
    }

    /** OMDb's ratings are the US's. */
    public static final String OMDB = "OMDB";

    private AgeRatingFallback()
    {
    }

    /** The country's own rating, not converted. */
    public static Rating own(String rating)
    {
        return new Rating(rating, null, null);
    }

    /**
     * The rating to show for {@code country}. {@code data} is TMDB's release_dates / content_ratings; {@code omdbRated}
     * OMDb's "Rated" field (or null); {@code tv} chooses the TV scale where a country has one.
     */
    public static Rating choose(JSONObject data, String country, String omdbRated, boolean tv)
    {
        Map<String, String> byCountry = ratings(data);
        String own = byCountry.get(country);
        if (own != null)
            return new Rating(own, null, null);
        List<String> order = new ArrayList<>();
        order.add("US");
        for (String other : byCountry.keySet())
            if (!order.contains(other))
                order.add(other);
        for (String other : order) {
            String value = byCountry.get(other);
            if (value == null)
                continue;
            String converted = convert(other, value, country, tv);
            if (converted != null)
                return new Rating(converted, other, value);
        }
        if (omdbRated != null && !omdbRated.trim().isEmpty()) {
            String converted = convert("US", omdbRated.trim(), country, tv);
            if (converted != null)
                return new Rating(converted, OMDB, omdbRated.trim());
        }
        return null;
    }

    /** Each country's rating in TMDB's answer: a show's own, else a film's theatrical release (type 3), else any. */
    static Map<String, String> ratings(JSONObject data)
    {
        Map<String, String> found = new LinkedHashMap<>();
        JSONArray regions = data == null ? null : data.optJSONArray("results");
        if (regions == null)
            return found;
        for (int i = 0; i < regions.length(); i++) {
            JSONObject region = regions.optJSONObject(i);
            if (region == null)
                continue;
            String where = region.optString("iso_3166_1").toUpperCase(Locale.ROOT);
            if (where.isEmpty() || found.containsKey(where))
                continue;
            String rating = region.optString("rating").trim();
            JSONArray releases = region.optJSONArray("release_dates");
            if (rating.isEmpty() && releases != null) {
                String any = "";
                for (int j = 0; j < releases.length(); j++) {
                    JSONObject release = releases.optJSONObject(j);
                    String value = release == null ? "" : release.optString("certification").trim();
                    if (value.isEmpty())
                        continue;
                    if (release.optInt("type") == 3) {
                        rating = value;
                        break;
                    }
                    if (any.isEmpty())
                        any = value;
                }
                if (rating.isEmpty())
                    rating = any;
            }
            if (!rating.isEmpty())
                found.put(where, rating);
        }
        return found;
    }

    /** {@code value} from {@code from} on {@code to}'s scale, or null when it can't be read. */
    public static String convert(String from, String value, String to, boolean tv)
    {
        int age = age(from, value);
        if (age < 0)
            return null;
        return onScale(to, age, tv);
    }

    /** The youngest age a rating admits alone (0 = everyone), or -1 when unknown ("Not Rated", "NR"). */
    static int age(String country, String value)
    {
        String v = value.trim().toUpperCase(Locale.ROOT);
        Integer known = US.get(v);
        if ("US".equals(country) && known != null)
            return known;
        known = GB.get(v);
        if ("GB".equals(country) && known != null)
            return known;
        if ("FR".equals(country) && ("U".equals(v) || "TP".equals(v)))
            return 0;
        if ("AL".equals(v) || "TP".equals(v) || "G".equals(v) || "U".equals(v) || "ATP".equals(v))
            return 0;
        String digits = v.replaceAll("[^0-9]", "");
        if (digits.isEmpty() || digits.length() > 2)
            return -1;
        return Integer.parseInt(digits);
    }

    /** On the target country's scale: the UK's and the US's by name, others as the nearest common age. */
    static String onScale(String country, int age, boolean tv)
    {
        if ("GB".equals(country)) {
            if (age <= 0)
                return "U";
            if (age <= 8)
                return "PG";
            if (age <= 12)
                return tv ? "12" : "12A";
            if (age <= 15)
                return "15";
            return "18";
        }
        if ("US".equals(country)) {
            if (tv)
                return age <= 0 ? "TV-G" : age <= 8 ? "TV-PG" : age <= 15 ? "TV-14" : "TV-MA";
            return age <= 0 ? "G" : age <= 8 ? "PG" : age <= 13 ? "PG-13" : age <= 17 ? "R" : "NC-17";
        }
        int[] steps = {0, 6, 12, 16, 18};
        for (int step : steps)
            if (age <= step)
                return String.valueOf(step);
        return "18";
    }

    /** The owner's examples set these: PG-13 → 12A, TV-14 → 15, R and TV-MA → 18. */
    private static final Map<String, Integer> US = scale(
        "G", 0, "PG", 8, "PG-13", 12, "R", 18, "NC-17", 18,
        "TV-Y", 0, "TV-Y7", 7, "TV-G", 0, "TV-PG", 8, "TV-14", 15, "TV-MA", 18);

    private static final Map<String, Integer> GB = scale(
        "U", 0, "UC", 0, "PG", 8, "12A", 12, "12", 12, "15", 15, "18", 18, "R18", 18);

    private static Map<String, Integer> scale(Object... pairs)
    {
        Map<String, Integer> map = new java.util.HashMap<>();
        for (int i = 0; i < pairs.length; i += 2)
            map.put((String) pairs[i], (Integer) pairs[i + 1]);
        return map;
    }
}
