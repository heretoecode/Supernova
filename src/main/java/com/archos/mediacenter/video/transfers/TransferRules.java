package com.archos.mediacenter.video.transfers;

import java.util.Locale;

/**
 * How copies run (TRANSFERS.md; owner, 16 Nov 2026). Pure, so every rule has its own test: how much room is kept
 * free, how fast a copy may go, when full speed is on, what a copied file is called.
 */
public final class TransferRules
{
    /** Keep free on this device: a share of the drive the copies go to. */
    public static final int[] KEEP_FREE = {5, 10, 15, 20};
    public static final int KEEP_FREE_DEFAULT = 10;
    /** An overrun of up to 2% of the amount kept free goes ahead. */
    static final int OVERRUN_PERCENT = 2;
    /** Days a finished copy stays listed; 0 is Never (#280). */
    public static final int[] CLEAR_AFTER = {1, 7, 30, 0};
    public static final int CLEAR_AFTER_DEFAULT = 7;

    /** Full speed hours: when each window opens; -1 is Off. Every window is five hours long. */
    public static final int[] FULL_SPEED_FROM = {-1, 22, 23, 0, 1, 2};
    public static final int FULL_SPEED_DEFAULT = 2;
    static final int FULL_SPEED_HOURS = 5;

    /** While you watch. */
    public static final String PAUSE = "pause";
    public static final String SLOW_DOWN = "slow";
    public static final String CARRY_ON = "carry_on";

    /** Slowed for playback: at most this many bytes a second, and a quarter of the time. */
    static final long SLOW_BYTES_A_SECOND = 2_000_000;
    static final int SLOW_SHARE = 25;
    /** Gently: reading no more than half of the time, so the connection stays free for browsing. */
    static final int GENTLE_SHARE = 50;

    /** Between two tries of a copy whose server or drive is away: never more than ten minutes. */
    static final long LONGEST_WAIT = 600_000L;

    /** How fast a copy may go at this moment. */
    public enum Pace
    {
        FULL,
        GENTLE,
        SLOW,
        /** Not at all: a scan is running. */
        AFTER_SCAN,
        /** Not at all: something is playing and the owner chose Pause. */
        AFTER_PLAYBACK;

        public boolean held()
        {
            return this == AFTER_SCAN || this == AFTER_PLAYBACK;
        }
    }

    /** Whether there is room for a copy. */
    public enum Room
    {
        ENOUGH,
        /** It would leave less than the owner keeps free: it needs an OK. */
        NEEDS_OK,
        /** It doesn't fit at all. */
        TOO_LITTLE
    }

    private TransferRules()
    {
    }

    public static long keptFree(long total, int percent)
    {
        return total / 100 * percent;
    }

    /** {@code toCome}: what is still to be written, this copy's and that of the others already running. */
    public static Room room(long free, long total, long toCome, int percent, boolean allowed)
    {
        long left = free - toCome;
        if (left < 0)
        {
            return Room.TOO_LITTLE;
        }
        long keep = keptFree(total, percent);
        boolean smallOverrun = keep - left <= keep / 100 * OVERRUN_PERCENT;
        return allowed || left >= keep || smallOverrun ? Room.ENOUGH : Room.NEEDS_OK;
    }

    /** The hour full speed ends. */
    public static int fullSpeedUntil(int from)
    {
        return (from + FULL_SPEED_HOURS) % 24;
    }

    /** True between the chosen hour and five hours later, over midnight too. */
    public static boolean fullSpeed(int from, int hour)
    {
        return from >= 0 && (hour - from + 24) % 24 < FULL_SPEED_HOURS;
    }

    /**
     * Scans come first, then playback, then speed. A boost runs flat out, during playback too unless the owner chose
     * "Slow copies while I watch" when pressing Play.
     */
    public static Pace pace(boolean scanning, boolean watching, String whileWatching, boolean fullSpeed,
                            boolean boosted, boolean slowForThisWatch)
    {
        if (scanning)
        {
            return Pace.AFTER_SCAN;
        }
        if (watching && !(boosted && !slowForThisWatch))
        {
            if (PAUSE.equals(whileWatching))
            {
                return Pace.AFTER_PLAYBACK;
            }
            if (!CARRY_ON.equals(whileWatching) || boosted)
            {
                return Pace.SLOW;
            }
        }
        return boosted || fullSpeed ? Pace.FULL : Pace.GENTLE;
    }

    /**
     * How long to wait after a piece of {@code bytes} that took {@code took} ms, so the copy keeps to its pace. The
     * wait follows the piece, so a slow connection waits longer than a fast one: it is the one that needs the rest.
     */
    static long rest(Pace pace, long bytes, long took)
    {
        if (pace == Pace.GENTLE)
        {
            return took * (100 - GENTLE_SHARE) / GENTLE_SHARE;
        }
        if (pace == Pace.SLOW)
        {
            long byShare = took * (100 - SLOW_SHARE) / SLOW_SHARE;
            long bySpeed = bytes * 1000 / SLOW_BYTES_A_SECOND - took;
            return Math.max(byShare, bySpeed);
        }
        return 0;
    }

    /** Half a minute after the first failure, then longer each time, never more than ten minutes. */
    static long nextTry(int tries)
    {
        long wait = 30_000L << Math.min(Math.max(0, tries - 1), 5);
        return Math.min(wait, LONGEST_WAIT);
    }

    /**
     * A name every drive accepts: Windows and Android refuse some characters and a dot or space at the end; one that
     * starts with a dot is hidden, so the library would never list it.
     */
    public static String fileName(String name)
    {
        String clean = name.replaceAll("[\\\\/:*?\"<>|\\x00-\\x1f]", " ").replaceAll(" +", " ")
            .replaceAll("^[. ]+|[. ]+$", "");
        return clean.isEmpty() ? "Untitled" : shorten(clean);
    }

    /** At most 200 bytes with its ending kept: a drive's limit is 255, and the unfinished copy's name is longer. */
    private static String shorten(String name)
    {
        String ending = ending(name);
        String stem = name.substring(0, name.length() - ending.length());
        while ((stem + ending).getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 200 && stem.length() > 1)
        {
            stem = stem.substring(0, stem.offsetByCodePoints(stem.length(), -1));
        }
        return stem.trim() + ending;
    }

    private static String ending(String name)
    {
        int dot = name.lastIndexOf('.');
        return dot > 0 && name.length() - dot <= 6 ? name.substring(dot) : "";
    }

    /** "Film.mkv", then "Film (2).mkv": a copy never takes the place of a file that is already there. */
    static String numbered(String name, int number)
    {
        if (number < 2)
        {
            return name;
        }
        String ending = ending(name);
        return name.substring(0, name.length() - ending.length()) + " (" + number + ")" + ending;
    }

    /** Where an episode goes inside TV Shows. */
    public static String episodeFolder(String show, int season)
    {
        String name = fileName(show);
        return season < 0 ? name : name + "/" + (season == 0 ? "Specials" : String.format(Locale.ROOT, "Season %d",
            season));
    }
}
