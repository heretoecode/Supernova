package com.archos.mediacenter.video.player;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ReplacementSpan;

/**
 * The details line under the title, one design for Preparing playback and the player (owner, 18 Nov 2026; PP2, PP3,
 * PL1): the age badge always comes first, inline, then the rest ("[18] · Season 2 · Episode 3 · Title"). No reasons.
 */
public final class TitleBlockLine
{
    static final String SEPARATOR = " · ";

    private TitleBlockLine()
    {
    }

    /** P110 (owner, approved 6 Dec): the small lines one step larger (13 → 15) and medium weight. */
    static final int SMALL_LINE_SP = 15;
    /** P110: a firmer shadow under the small lines, black about 60 %, a little wider. */
    static final int SHADOW_COLOUR = 0x99000000;
    static final int SHADOW_RADIUS_DP = 8;

    /** The episode and facts lines' look, the same on Preparing playback and the player. */
    public static void style(android.widget.TextView line)
    {
        float density = line.getResources().getDisplayMetrics().density;
        line.setTextSize(SMALL_LINE_SP);
        line.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        line.setShadowLayer(SHADOW_RADIUS_DP * density, 0, density, SHADOW_COLOUR);
    }

    /**
     * The line, with the badge first when the age rating is known. P106/P110 (owner, 5–6 Dec): no dot after the
     * badge ("[15] Season 1 · Episode 1 · Pilot", "[12A] 2026 · 2 h 8 min · Music · Drama").
     */
    public static CharSequence line(Context context, String age, String details)
    {
        String rest = details == null ? "" : details.trim();
        if (age == null || age.trim().isEmpty() || !PlaybackAgeOverlay.valid(age))
            return rest;
        SpannableStringBuilder out = new SpannableStringBuilder();
        String badge = age.trim();
        out.append(badge);
        out.setSpan(new Badge(context.getResources().getDisplayMetrics().density), 0, badge.length(),
                    Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if (!rest.isEmpty())
            out.append(" ").append(rest);
        return out;
    }

    /**
     * P106 (owner, 5 Dec): the episode's title line and the facts line, with the badge first on one of them: the
     * episode's line when there is one, otherwise (a film) the facts line. Never a line of its own.
     */
    public static CharSequence[] lines(Context context, String age, String episode, String facts)
    {
        String own = episode == null ? "" : episode.trim();
        String rest = facts == null ? "" : facts.trim();
        if (!own.isEmpty())
            return new CharSequence[] {line(context, age, own), rest};
        return new CharSequence[] {"", line(context, age, rest)};
    }

    /**
     * The title block's facts line without the badge (PLAYER.md): year · length · up to four genres
     * ("2019 · 2 h 51 min · Drama · Crime · Thriller · Mystery"). Empty parts are left out.
     */
    public static String facts(int year, long durationMs, java.util.Collection<String> genres)
    {
        java.util.List<String> parts = new java.util.ArrayList<>();
        if (year > 0)
            parts.add(String.valueOf(year));
        String length = length(durationMs);
        if (!length.isEmpty())
            parts.add(length);
        int shown = 0;
        for (String genre : genres == null ? java.util.Collections.<String>emptyList() : genres)
        {
            if (genre == null || genre.trim().isEmpty() || shown == 4)
                continue;
            parts.add(genre.trim());
            shown++;
        }
        return android.text.TextUtils.join(SEPARATOR, parts);
    }

    /**
     * R229 (owner, 18 Dec): the title line said 46 min where the Episodes card said 47 for one episode. Every length
     * in the player is the file's real length in whole minutes, rounded to the nearest; anything under a minute is 1.
     */
    public static long minutes(long durationMs)
    {
        if (durationMs <= 0)
            return 0;
        return Math.max(1, Math.round(durationMs / 60000d));
    }

    /** R290: a file's length in words, the same on every page and in the player: "1 h 52 min", "2 h", "48 min". */
    public static String length(long durationMs)
    {
        return com.archos.mediacenter.video.leanback.SharedMetadata.runtime(minutes(durationMs));
    }

    /**
     * The facts for a video from the library in memory: a film's year, length and genres; an episode's length with
     * its show's year and genres. "" while the library has not been read.
     */
    /** R45: the facts line Preparing playback drew for a video, so the player draws the very same line. */
    private static long rememberedId = -1;
    private static String rememberedFacts = "";

    /** Preparing playback keeps the line it drew ("2025 · 55 min · Drama · Mystery · Crime"). */
    public static synchronized void remember(long videoId, String facts)
    {
        if (videoId <= 0 || facts == null || facts.isEmpty())
            return;
        rememberedId = videoId;
        rememberedFacts = facts;
    }

    /** The line Preparing playback drew for this video, or "" if it drew none. */
    public static synchronized String remembered(long videoId)
    {
        return videoId > 0 && videoId == rememberedId ? rememberedFacts : "";
    }

    public static String factsFor(long videoId, long durationMs)
    {
        com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot library =
            com.archos.mediacenter.video.leanback.PreviewLibraryLoader.memoryCache();
        if (library == null || videoId <= 0)
            return "";
        for (java.util.List<com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry> list
             : java.util.Arrays.asList(library.movies, library.episodes))
        {
            for (com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry entry : list)
            {
                if (!(entry.media instanceof com.archos.mediacenter.video.browser.adapters.object.Video)
                    || ((com.archos.mediacenter.video.browser.adapters.object.Video) entry.media).getId() != videoId)
                    continue;
                long length = durationMs > 0 ? durationMs : entry.runtime;
                return facts(year(entry, library), length,
                             com.archos.mediacenter.video.leanback.PreviewGenres.parse(entry.genres));
            }
        }
        return "";
    }

    private static int year(com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry entry,
                            com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot library)
    {
        if (entry.media instanceof com.archos.mediacenter.video.browser.adapters.object.Movie)
            return ((com.archos.mediacenter.video.browser.adapters.object.Movie) entry.media).getYear();
        for (com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry show : library.shows)
        {
            if (show.show == entry.show && yearOf(show.releaseDate) > 0)
                return yearOf(show.releaseDate);
        }
        return yearOf(entry.releaseDate);
    }

    /**
     * P84 (REVIEW_0158_18): a release date's year. Some dates are stored as a time in milliseconds
     * ("1748995200000"), whose first four digits gave the year 1748 for a 2025 show.
     */
    static int yearOf(String date)
    {
        if (date == null)
            return 0;
        String text = date.trim();
        try
        {
            if (text.matches("\\d{9,}"))
            {
                long value = Long.parseLong(text);
                long millis = text.length() >= 11 ? value : value * 1000L;
                java.util.Calendar calendar = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
                calendar.setTimeInMillis(millis);
                return calendar.get(java.util.Calendar.YEAR);
            }
            if (text.matches("\\d{4}([^0-9].*)?"))
                return Integer.parseInt(text.substring(0, 4));
        }
        catch (NumberFormatException notAYear)
        {
            return 0;
        }
        return 0;
    }

    /** The age rating in a thin outlined box, sized to the line's own text (outline = information, RULES §3). */
    static final class Badge extends ReplacementSpan
    {
        private final float density;

        Badge(float density)
        {
            this.density = density;
        }

        @Override
        public int getSize(Paint paint, CharSequence text, int start, int end, Paint.FontMetricsInt fm)
        {
            if (fm != null)
            {
                // P84: the line makes room for the whole box (its outline reaches past the letters), so its foot
                // is never cut off.
                Paint.FontMetricsInt own = paint.getFontMetricsInt();
                int room = Math.round(3 * density);
                fm.ascent = Math.min(own.ascent, Math.round(paint.getFontMetrics().ascent - room));
                fm.descent = Math.max(own.descent, Math.round(paint.getFontMetrics().descent + room));
                fm.top = Math.min(own.top, fm.ascent);
                fm.bottom = Math.max(own.bottom, fm.descent);
            }
            return Math.round(paint.measureText(text, start, end) + 14 * density);
        }

        @Override
        public void draw(Canvas canvas, CharSequence text, int start, int end, float x, int top, int y, int bottom,
                         Paint paint)
        {
            float width = paint.measureText(text, start, end) + 14 * density;
            Paint.FontMetrics metrics = paint.getFontMetrics();
            RectF box = new RectF(x + density, y + metrics.ascent - density, x + width - density,
                                  y + metrics.descent + density);
            int colour = paint.getColor();
            Paint.Style style = paint.getStyle();
            float stroke = paint.getStrokeWidth();
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(Math.max(1, density));
            paint.setColor(0xDDFFFFFF);
            canvas.drawRoundRect(box, 4 * density, 4 * density, paint);
            paint.setStyle(style);
            paint.setStrokeWidth(stroke);
            paint.setColor(colour);
            canvas.drawText(text, start, end, x + 7 * density, y, paint);
        }
    }
}
