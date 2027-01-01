package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.*;
import android.text.style.*;
import android.view.View;
import android.widget.*;
import com.archos.mediacenter.video.browser.adapters.object.*;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.details.PreviewMediaInfo;
import com.archos.mediacenter.video.streaming.StreamingRepository;
import com.archos.mediacenter.video.utils.SubtitleDiscovery;
import com.archos.mediacenter.video.utils.VideoMetadata;
import java.io.Serializable;
import com.archos.mediacenter.video.metadata.AgeRatingFallback;
import org.json.*;
import java.util.*;

/** Shared, compact metadata. Descriptive provider facts never imply local file capabilities. */
public final class SharedMetadata {
    public static final class Facts implements Serializable {
        public String certificate = "", year = "", genres = "", context = "";
        public double rating;
        public long votes;

        public Facts copy() {
            Facts copy = new Facts();
            copy.certificate = certificate;
            copy.year = year;
            copy.genres = genres;
            copy.context = context;
            copy.rating = rating;
            copy.votes = votes;
            copy.technical.addAll(technical);
            return copy;
        }

        public final List<String> technical = new ArrayList<>();
    }

    /** "2 h 3 min", "2 h", "48 min" (owner, 18 Nov 2026; DT9). */
    public static String runtime(long minutes) {
        if (minutes <= 0)
            return "";
        String hours = minutes >= 60 ? minutes / 60 + " h" : "";
        String rest = minutes % 60 > 0 ? minutes % 60 + " min" : "";
        return hours.isEmpty() ? rest : rest.isEmpty() ? hours : hours + " " + rest;
    }

    /** Whole, readable money (DT9): "$25 million", "$1.2 billion", "$850,000". */
    public static String money(long dollars) {
        if (dollars >= 1_000_000_000L)
            return "$" + shortNumber(dollars / 1e9) + " billion";
        if (dollars >= 1_000_000L)
            return "$" + shortNumber(dollars / 1e6) + " million";
        return "$" + java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(dollars);
    }

    private static String shortNumber(double value) {
        double rounded = Math.round(value * 10) / 10.0;
        return rounded == Math.rint(rounded) ? String.valueOf((long) rounded)
                                             : String.format(java.util.Locale.US, "%.1f", rounded);
    }

    /** What missing information says everywhere (RULES §6). */
    public static final String UNKNOWN = "Unknown";

    /**
     * A bare language code ("ara", "en") as its name ("Arabic", "English"); anything else unchanged (DT9). R259: the
     * codes for "undetermined" (und, mis) and any code with no name are "Unknown", never the code itself; "several"
     * and "none spoken" say so.
     */
    public static String languageName(String code) {
        String value = code == null ? "" : code.trim();
        if (!value.matches("[A-Za-z]{2,3}"))
            return value;
        // R223: the one language-name step: "fre" and "fra" are both French (bibliographic codes included).
        String lang = PreviewLanguageIcon.twoLetter(value).toLowerCase(java.util.Locale.ROOT);
        if (lang.equals("und") || lang.equals("mis"))
            return UNKNOWN;
        if (lang.equals("mul"))
            return "Several languages";
        if (lang.equals("zxx") || lang.equals("xx"))
            return "No spoken language";
        String name = new java.util.Locale(lang).getDisplayLanguage(java.util.Locale.ENGLISH);
        return name.isEmpty() || name.equalsIgnoreCase(value) || name.equalsIgnoreCase(lang) ? UNKNOWN : name;
    }

    /** "1 season", "10 episodes": facts are in sentence case (RULES, Information lines). */
    public static String count(int value, String singular) {
        return value <= 0 ? "" : value + " " + singular + (value == 1 ? "" : "s");
    }

    public static String votes(long count) {
        return count >= 1000000 ? String.format(Locale.UK, "%.1fm votes", count / 1000000d)
            : count >= 1000 ? String.format(Locale.UK, "%.1fk votes", count / 1000d)
                                : count + " votes";
    }

    public static CharSequence primary(Facts f) {
        SpannableStringBuilder row = new SpannableStringBuilder();
        boolean afterBadge = false;
        // One order everywhere: Age rating · Year · Length · Genres (owner, 12 Nov 2026; notes §29).
        for (String value : new String[] {
            f.certificate, f.year, f.context, f.genres,
                 f.rating > 0 && f.rating <= 10 ? String.format(Locale.UK, "TMDB %.1f/10", f.rating) : "",
                 f.rating > 0 && f.rating <= 10 && f.votes > 0 ? votes(f.votes) : ""
        }) {
            if (value == null || value.trim().isEmpty())
                continue;
            // R182 (owner, 14 Dec; RULES §14b): no dot after the age badge, only a space (as the player shows it).
            if (row.length() > 0)
                row.append(afterBadge ? " " : " · ");
            afterBadge = false;
            int start = row.length();
            row.append(value.trim());
            if (value.equals(f.certificate)) {
                row.setSpan(new AgeBadge(), start, row.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                afterBadge = true;
            }
            if (value.endsWith(" votes"))
                row.setSpan(new ForegroundColorSpan(0xffb8c5ce), start, row.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        return row;
    }

    public static void bind(TextView primary, LinearLayout badges, Facts facts, int limit) {
        primary.setText(primary(facts));
        primary.setVisibility(primary.length() == 0 ? View.GONE : View.VISIBLE);
        primary.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        primary.setTextColor(Color.WHITE);
        primary.setIncludeFontPadding(false);
        primary.setShadowLayer(2, 0, 1, Color.BLACK);
        badges.removeAllViews();
        Set<String> seen = new LinkedHashSet<>(facts.technical);
        for (String value : seen) {
            if (badges.getChildCount() >= limit)
                break;
            if (value == null || value.trim().isEmpty())
                continue;
            TextView badge = SharedThreePanel.text(primary.getContext(), value, 12);
            badge.setSingleLine(true);
            badge.setIncludeFontPadding(false);
            badge.setPadding(dp(primary.getContext(), 6), dp(primary.getContext(), 3), dp(primary.getContext(), 6),
                dp(primary.getContext(), 3));
            GradientDrawable border = new GradientDrawable();
            border.setColor(0x60071522);
            border.setCornerRadius(dp(primary.getContext(), 4));
            border.setStroke(dp(primary.getContext(), 1), 0xbbb8c5ce);
            badge.setBackground(border);
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-2, -2);
            size.rightMargin = dp(primary.getContext(), 6);
            badges.addView(badge, size);
        }
        badges.setVisibility(badges.getChildCount() == 0 ? View.GONE : View.VISIBLE);
    }

    /**
     * Hero card policy, Home and Details alike (RULES §14d): {@code Age rating · Year · Length · Genres}, the age
     * rating in a small outlined badge, genres in TMDB's order, four at most; anything missing is left out. No score
     * and no format badges on either card; those stay in the Details tab.
     */
    public static Facts cardFacts(Facts original, boolean home) {
        Facts facts = original.copy();
        facts.votes = 0;
        facts.rating = 0;
        facts.technical.clear();
        Set<String> genres = PreviewGenres.parse(facts.genres);
        List<String> compact = new ArrayList<>(genres);
        facts.genres = android.text.TextUtils.join(", ", compact.subList(0, Math.min(4, compact.size())));
        return facts;
    }

    public static void bindCard(TextView primary, LinearLayout badges, Facts original, boolean home) {
        Facts facts = cardFacts(original, home);
        if (!LibraryChoices.ageRatings(primary.getContext()))
            facts.certificate = "";
        primary.setTextSize(16 * TvLayout.scale(primary.getContext()));
        primary.setSingleLine(true);
        primary.setEllipsize(TextUtils.TruncateAt.END);
        bind(primary, badges, facts, 5);
        // R234 (owner, 18 Dec): one facts line on both heroes, Home's: medium, pure white, a firmer shadow.
        primary.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        primary.setTextColor(Color.WHITE);
        primary.setShadowLayer(dp(primary.getContext(), 3), 0, dp(primary.getContext(), 1), 0xF0000000);
    }

    private static String kind(Entry entry) {
        return entry.media instanceof Movie ? "movie" : "tv";
    }

    private static String section(Entry entry) {
        return entry.media instanceof Episode ? "season/" + ((Episode) entry.media).getSeasonNumber() : "";
    }

    /** R270: true when {@link #entry} answers from memory, so the screen's own thread may ask. */
    public static boolean ready(Context c, Entry entry) {
        if (entry == null || entry.onlineId <= 0)
            return true;
        String kind = kind(entry);
        return PreviewMetadataCache.ready(c, kind, entry.onlineId, section(entry))
            && (entry.media instanceof Episode || ratingReady(c, kind, entry.onlineId));
    }

    /** R270: true when {@link #countryRating} answers from memory. */
    public static boolean ratingReady(Context c, String kind, long onlineId) {
        return c == null || onlineId <= 0
            || PreviewMetadataCache.ready(c, kind, onlineId, ratingSection(kind))
            && com.archos.mediacenter.video.metadata.OmdbSupplement.ready(c, kind, onlineId);
    }

    private static String ratingSection(String kind) {
        return "tv".equals(kind) ? "content_ratings" : "release_dates";
    }

    /** What the library itself knows of a title: no file is read. {@link #entry} adds the kept TMDB details. */
    public static Facts known(Context c, Entry entry) {
        Facts facts = new Facts();
        if (entry == null)
            return facts;
        facts.year = entry.year() > 0 ? String.valueOf(entry.year()) : "";
        facts.genres = entry.genres.replace('|', ',');
        // The legacy index loses territory; only the country-scoped cache can supply an age badge.
        facts.certificate = "";
        // Indexed/NFO scores do not retain a verified provider.
        facts.rating = 0;
        // R235 (owner, 18 Dec): Home's hero shows the length too, as Details does (one hero, RULES §14d).
        if (entry.media instanceof Tvshow)
            facts.context = join(count(entry.seasons, "season"), count(entry.episodes, "episode"));
        else if (entry.media instanceof Video)
            facts.context = runtime(com.archos.mediacenter.video.player.TitleBlockLine.minutes(
                ((Video) entry.media).getDurationMs()));
        if (entry.media instanceof Video)
            facts.technical.addAll(technical(c, (Video) entry.media));
        return facts;
    }

    public static Facts entry(Context c, Entry entry, boolean home) {
        Facts facts = known(c, entry);
        if (entry == null)
            return facts;
        boolean episode = entry.media instanceof Episode;
        String kind = kind(entry);
        String section = section(entry);
        JSONObject cached = entry.onlineId > 0 ? PreviewMetadataCache.read(c, kind, entry.onlineId, section) : null,
                   data = cached == null ? null : cached.optJSONObject("data");
        if (episode && data != null) {
            JSONArray episodes = data.optJSONArray("episodes");
            data = null;
            if (episodes != null)
                for (int n = 0; n < episodes.length(); n++) {
                    JSONObject candidate = episodes.optJSONObject(n);
                    if (candidate != null
                        && candidate.optInt("episode_number") == ((Episode) entry.media).getEpisodeNumber()) {
                        data = candidate;
                        break;
                    }
                }
        }
        if (data != null) {
            if (data.optDouble("vote_average", 0) > 0)
                facts.rating = data.optDouble("vote_average");
            facts.votes = data.optLong("vote_count");
        }
        if (!episode && entry.onlineId > 0) {
            String local = countryCertificate(c, kind, entry.onlineId);
            if (!local.isEmpty())
                facts.certificate = local;
        }
        return facts;
    }

    public static List<String> technical(Context c, Video video) {
        List<String> badges = new ArrayList<>();
        if (LibraryHealth.state(c, video) != LibraryHealth.State.AVAILABLE)
            return badges;
        int w = video.getMeasuredWidth(), h = video.getMeasuredHeight();
        if (w > 0 && h > 0)
            badges.add(w >= 3840 || h >= 2160 ? "4K UHD"
                    : w >= 1728 || h >= 1040 ? "FHD"
                    : w >= 1200 || h >= 720 ? "HD"
                                              : "SD");
        String hdr = PreviewVariants.dynamicRange(c, video);
        if (!hdr.isEmpty())
            badges.add(hdr);
        VideoMetadata data = video.getMetadata();
        Set<String> measuredAudio = new LinkedHashSet<>();
        if (data != null)
            for (int n = 0; n < data.getAudioTrackNb(); n++) {
                VideoMetadata.AudioTrack track = data.getAudioTrack(n);
                if (track != null) {
                    String value = PreviewMediaInfo.audioTrack(track.format, track.channels, 0);
                    if (!value.isEmpty())
                        measuredAudio.add(value);
                }
            }
        String audio = measuredAudio.isEmpty() ? PreviewMediaInfo.format(video.getCalculatedBestAudioFormat())
                                               : TextUtils.join(" / ", measuredAudio);
        if (!audio.isEmpty())
            badges.add(audio);
        boolean subtitles = false, sdh = false, captions = false, ad = false;
        if (data != null) {
            for (int n = 0; n < data.getSubtitleTrackNb(); n++) {
                VideoMetadata.SubtitleTrack track = data.getSubtitleTrack(n);
                if (track != null) {
                    subtitles = true;
                    sdh |= (track.disposition & 128) != 0;
                    captions |= (track.disposition & (1 << 16)) != 0;
                }
            }
            for (int n = 0; n < data.getAudioTrackNb(); n++) {
                VideoMetadata.AudioTrack track = data.getAudioTrack(n);
                if (track != null)
                    ad |= (track.disposition & 256) != 0;
            }
        }
        if (subtitles)
            badges.add(subtitleLabel(sdh, captions));
        if (ad)
            badges.add("AD");
        for (String local : SubtitleDiscovery.localBadges(c, video))
            if (!badges.contains(local)
                && !(local.equals("Subtitles")
                    && (badges.contains("SDH") || badges.contains("Captions") || badges.contains("Captions/SDH"))))
                badges.add(local);
        return badges;
    }

    /** FFmpeg's CAPTIONS flag verifies caption text; it does not establish a closed-caption transport codec. */
    public static String subtitleLabel(boolean sdh, boolean captions) {
        return captions ? (sdh ? "Captions/SDH" : "Captions") : sdh ? "SDH" : "Subtitles";
    }

    /**
     * P103 (owner, 6 Dec: Home's hero said 12A, Details PG-13): the one age rating Home and Details both show, for the
     * country set in Settings, from the kept TMDB ratings; "" when not known yet.
     */
    public static String countryCertificate(Context c, String kind, long onlineId) {
        AgeRatingFallback.Rating rating = countryRating(c, kind, onlineId);
        return rating == null ? "" : rating.rating;
    }

    /** P126: the badge for the chosen country, converted from another country's (or OMDb's) when it has none. */
    public static AgeRatingFallback.Rating countryRating(Context c, String kind, long onlineId) {
        if (c == null || onlineId <= 0)
            return null;
        JSONObject ratings = PreviewMetadataCache.read(c, kind, onlineId, ratingSection(kind));
        JSONObject data = ratings == null ? null : ratings.optJSONObject("data");
        String country = StreamingRepository.country(c);
        String found = certificate(data, country);
        if (!found.isEmpty())
            return AgeRatingFallback.own(found);
        String omdb = com.archos.mediacenter.video.metadata.OmdbSupplement.rated(c, kind, onlineId);
        AgeRatingFallback.Rating other = AgeRatingFallback.choose(data, country, omdb, "tv".equals(kind));
        if (other != null) {
            converted(kind, onlineId, other);
            return other;
        }
        noBadge(kind, onlineId, noBadgeReason(data, country));
        return null;
    }

    private static final java.util.Set<String> NO_BADGE_LOGGED =
        java.util.Collections.synchronizedSet(new java.util.HashSet<>());

    /** P121 (R71): why a title shows no age badge, once per title and reason in each run of the app. */
    private static void noBadge(String kind, long onlineId, String reason) {
        if (NO_BADGE_LOGGED.size() > 2000 || !NO_BADGE_LOGGED.add(kind + onlineId + reason))
            return;
        com.archos.mediacenter.video.diagnostics.Diagnostics.event("age_badge_missing", "kind", kind,
            "online_id", onlineId, "reason", reason);
    }

    /** P126: a badge converted from another country's rating, once per title in each run of the app. */
    private static void converted(String kind, long onlineId, AgeRatingFallback.Rating rating) {
        if (NO_BADGE_LOGGED.size() > 2000 || !NO_BADGE_LOGGED.add(kind + onlineId + "converted"))
            return;
        com.archos.mediacenter.video.diagnostics.Diagnostics.event("age_badge", "kind", kind,
            "online_id", onlineId, "reason", "converted", "from", rating.fromCountry,
            "from_rating", rating.fromRating, "shown", rating.rating);
    }

    /**
     * R71: "not_fetched" (the ratings aren't kept yet), "none_for_country" (other countries have one) or
     * "none_anywhere".
     */
    public static String noBadgeReason(JSONObject data, String country) {
        JSONArray regions = data == null ? null : data.optJSONArray("results");
        if (regions == null)
            return "not_fetched";
        for (int i = 0; i < regions.length(); i++) {
            JSONObject region = regions.optJSONObject(i);
            if (region == null || country.equals(region.optString("iso_3166_1")))
                continue;
            if (!certificate(data, region.optString("iso_3166_1")).isEmpty())
                return "none_for_country";
        }
        return "none_anywhere";
    }

    public static String certificate(JSONObject data, String country) {
        JSONArray regions = data == null ? null : data.optJSONArray("results");
        if (regions == null)
            return "";
        for (int i = 0; i < regions.length(); i++) {
            JSONObject region = regions.optJSONObject(i);
            if (region == null || !country.equals(region.optString("iso_3166_1")))
                continue;
            String rating = region.optString("rating");
            if (!rating.isEmpty())
                return rating;
            JSONArray releases = region.optJSONArray("release_dates");
            String fallback = "";
            if (releases != null)
                for (int n = 0; n < releases.length(); n++) {
                    JSONObject release = releases.optJSONObject(n);
                    if (release == null)
                        continue;
                    String value = release.optString("certification");
                    if (value.isEmpty())
                        continue;
                    if (release.optInt("type") == 3)
                        return value;
                    if (fallback.isEmpty())
                        fallback = value;
                }
            return fallback;
        }
        return "";
    }

    public static String join(String... values) {
        List<String> present = new ArrayList<>();
        for (String value : values)
            if (value != null && !value.isEmpty())
                present.add(value);
        return TextUtils.join(" · ", present);
    }

    /** The approved soft shadow radius for text on hero artwork. */
    public static float heroShadow(Context c) {
        return 6 * c.getResources().getDisplayMetrics().density;
    }

    private static int dp(Context c, int n) {
        return PreviewDialog.dp(c, n);
    }

    /**
     * The age rating's outlined small box. P27 (owner, 27 Nov): the box was drawn a quarter of the text size above
     * and below the line it sat in, so the text view trimmed its top and bottom edges ("( PG )"). The span now makes
     * its line tall enough for the whole box, and the box never reaches past the line it is given.
     */
    static final class AgeBadge extends ReplacementSpan {
        public int getSize(Paint p, CharSequence text, int start, int end, Paint.FontMetricsInt fm) {
            if (fm != null) {
                Paint.FontMetricsInt own = p.getFontMetricsInt();
                int room = (int) Math.ceil(inset(p)) + 2;
                fm.ascent = Math.min(fm.ascent, Math.round(p.ascent()) - room);
                fm.top = Math.min(own.top, fm.ascent);
                fm.descent = Math.max(fm.descent, Math.round(p.descent()) + room);
                fm.bottom = Math.max(own.bottom, fm.descent);
            }
            return Math.round(p.measureText(text, start, end) + p.getTextSize() * .6f) + 2;
        }

        static float inset(Paint p) {
            return p.getTextSize() * .25f;
        }

        public void draw(
            Canvas c, CharSequence text, int start, int end, float x, int top, int y, int bottom, Paint p) {
            Paint outline = new Paint(p);
            outline.setStyle(Paint.Style.STROKE);
            outline.setStrokeWidth(1);
            float inset = inset(p);
            float width = getSize(p, text, start, end, null) - 2;
            float boxTop = Math.max(top + .5f, y + p.ascent() - inset);
            float boxBottom = Math.min(bottom - .5f, y + p.descent() + inset);
            c.drawRoundRect(x + .5f, boxTop, x + .5f + width, boxBottom, 3, 3, outline);
            c.drawText(text, start, end, x + .5f + p.getTextSize() * .3f, y, p);
        }
    }

    private SharedMetadata() {
    }
}
