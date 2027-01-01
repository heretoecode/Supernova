package com.archos.mediacenter.video.player;

import com.archos.mediacenter.video.leanback.PickerIcons;
import com.archos.medialib.LibAvos;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * "Playing at its best?" (#371; AI_PICKS.md 07, 08): what the film is, what reaches the TV and the amplifier, and
 * whether anything in between is spoiling it. Only what is measured is said; what isn't known reads "Unknown". Pure.
 */
final class PlayingAtItsBest
{
    static final String FRAME_RATE_SETTING = "Match the video’s frame rate";
    /** The sound goes out decoded, untouched, or packed again as Dolby Digital; or the engine hasn't said. */
    enum Out { UNKNOWN, DECODED, UNTOUCHED, DOLBY_DIGITAL }

    /** The film as it plays this moment. Nothing here knows a file's address. */
    static final class Now
    {
        /** "film" or "episode". */
        String noun = "film";
        int width;
        int height;
        String codec = "";
        String range = "";
        double fps;
        double hz;
        /** The setting is on, and the TV has a rate this film's goes into evenly. */
        boolean matching;
        boolean canMatch;
        int decoder = LibAvos.MP_DECODER_ANY;
        /** Software was asked for in Settings. */
        boolean softwareChosen;
        /** Frames dropped since {@link #watchedMs} ago; -1 when this device doesn't say. */
        long dropped = -1;
        long watchedMs;
        String sound = "";
        boolean hasSound = true;
        Out out = Out.UNKNOWN;
        /** Where the film is ("This device", or the connection's name), and bytes a second; -1 when unknown. */
        String place = "";
        String placeIcon = "integration";
        double reads = -1;
        double needs = -1;
        /** Milliseconds read ahead, counted down to what is certain, in steps this long; -1 when it isn't told. */
        long aheadMs = -1;
        long aheadStepMs;
    }

    /** One line of the panel. */
    static final class Line
    {
        final String heading;
        final String tag;
        final String icon;
        final String label;
        final String value;
        final boolean fault;

        Line(String heading, String tag, String icon, String label, String value, boolean fault)
        {
            this.heading = heading;
            this.tag = tag;
            this.icon = icon;
            this.label = label;
            this.value = value;
            this.fault = fault;
        }
    }

    final List<Line> lines = new ArrayList<>();
    /** What is wrong, in plain words, the worst first; empty when nothing is. */
    final List<String> faults = new ArrayList<>();
    /** What the app can do about it there and then, or null. */
    final String button;

    private PlayingAtItsBest(Now now)
    {
        boolean judders = now.canMatch && !fits(now.fps, now.hz);
        boolean software = now.decoder == LibAvos.MP_DECODER_SW;
        boolean drops = tooMany(now.dropped, now.watchedMs, now.fps);
        boolean slow = now.reads > 0 && now.needs > 0 && now.reads < now.needs;
        if (judders)
        {
            faults.add("The TV is showing this " + Math.round(now.fps) + " fps " + now.noun + " at " + hz(now.hz) +
                       ", so movement judders. " +
                       (now.matching ? "It didn’t change when it was asked to." : "Turn on " + FRAME_RATE_SETTING + "."));
        }
        if (slow)
        {
            faults.add(now.place + " is slower than this " + now.noun + " needs, so it may stop to fill up.");
        }
        if (software)
        {
            faults.add(now.softwareChosen
                           ? "Software decoding is chosen in Settings, so it may stutter."
                           : "This device can’t decode this " + now.noun + " in hardware, so it may stutter.");
        }
        // Frames dropped by a wrong rate or a software decoder are that fault's effect, not one more to fix.
        if (drops && !judders && !software)
        {
            faults.add("Frames are being dropped, so movement may stutter.");
        }
        button = !judders ? null : now.matching ? "Ask it again" : "Turn it on";

        picture(now, judders, software, drops);
        sound(now);
        connection(now, slow);
    }

    static PlayingAtItsBest of(Now now)
    {
        return new PlayingAtItsBest(now);
    }

    boolean allGood()
    {
        return faults.isEmpty();
    }

    /** "All good", "One thing to fix", "Two things to fix". */
    String verdict()
    {
        String[] counts = {"", "One thing", "Two things", "Three things", "Four things"};
        return allGood() ? "All good" : counts[Math.min(faults.size(), counts.length - 1)] + " to fix";
    }

    /** Under the verdict. */
    String words(Now now)
    {
        if (!allGood())
        {
            return String.join("\n", faults);
        }
        return now.out == Out.UNTOUCHED
            ? "Picture and sound are reaching your TV and amplifier as they are in the file"
            : "Nothing is holding the picture or the sound back";
    }

    private void picture(Now now, boolean judders, boolean software, boolean drops)
    {
        String size = size(now.width, now.height);
        lines.add(new Line("Picture", "video", "picture", "Video", joined(size, codec(now.codec), now.range), false));
        String rate = now.fps <= 0 ? "Unknown"
            : plain(now.fps, 3) + " fps" + (now.hz > 0 ? " · TV at " + hz(now.hz) : "");
        lines.add(new Line("Picture", "rate", PickerIcons.MARK + "Monitor", "Frame rate", rate, judders));
        lines.add(new Line("Picture", "decoder", "sparkle", "Decoder",
                           now.decoder == LibAvos.MP_DECODER_ANY ? "Unknown" : software ? "Software" : "Hardware",
                           software));
        lines.add(new Line("Picture", "dropped", "gauge", "Dropped frames", dropped(now), drops));
    }

    private void sound(Now now)
    {
        if (!now.hasSound)
        {
            lines.add(new Line("Sound", "audio", "audio", "Audio", "None", false));
            return;
        }
        lines.add(new Line("Sound", "audio", "audio", "Audio", now.sound.isEmpty() ? "Unknown" : now.sound, false));
        String out = now.out == Out.UNTOUCHED ? "Untouched (passthrough)"
            : now.out == Out.DECODED ? "Decoded here"
            : now.out == Out.DOLBY_DIGITAL ? "As Dolby Digital"
            : "Unknown";
        lines.add(new Line("Sound", "amplifier", "speaker",
                           now.out == Out.DECODED ? "To the TV or amplifier" : "To the amplifier", out, false));
    }

    private void connection(Now now, boolean slow)
    {
        String needs = now.needs > 0 ? now.noun + " needs " + speed(now.needs) : "";
        String value = now.reads > 0 ? joined(speed(now.reads), needs)
            : needs.isEmpty() ? "Unknown"
            : Character.toUpperCase(needs.charAt(0)) + needs.substring(1);
        lines.add(new Line("Connection", "connection", now.placeIcon, now.place.isEmpty() ? "Connection" : now.place,
                           value, slow));
        if (now.aheadMs >= 0)
        {
            lines.add(new Line("Connection", "buffer", "layers", "Buffer", ahead(now.aheadMs, now.aheadStepMs), false));
        }
    }

    /** Whether every frame is shown for the same time: the TV's rate is a whole number of the film's. */
    static boolean fits(double fps, double hz)
    {
        if (fps <= 0 || hz <= 0)
        {
            return true;
        }
        double times = hz / fps;
        return Math.round(times) >= 1 && Math.abs(times - Math.round(times)) < .01;
    }

    /** More than one frame in two hundred, and not the odd handful at a start or a jump. */
    static boolean tooMany(long dropped, long watchedMs, double fps)
    {
        double shown = watchedMs / 1000.0 * (fps > 0 ? fps : 24);
        return dropped > 24 && dropped > shown / 200;
    }

    private static String dropped(Now now)
    {
        if (now.dropped < 0)
        {
            return "Unknown";
        }
        if (now.dropped == 0)
        {
            return "None";
        }
        long minutes = Math.max(1, Math.round(now.watchedMs / 60_000.0));
        return now.dropped + " in " + minutes + " min";
    }

    private static String size(int width, int height)
    {
        return width <= 0 || height <= 0 ? ""
            : width >= 3840 || height >= 2160 ? "4K"
            : width >= 1728 || height >= 1040 ? "1080p"
            : width >= 1200 || height >= 720 ? "720p"
            : width + " × " + height;
    }

    /** The engine writes "HEVC/h265 (Main10)" and the like: its short name alone. */
    static String codec(String said)
    {
        String upper = said == null ? "" : said.trim().toUpperCase(Locale.ROOT);
        if (upper.contains("265") || upper.contains("HEVC"))
        {
            return "HEVC";
        }
        if (upper.contains("264") || upper.startsWith("AVC"))
        {
            return "H.264";
        }
        if (upper.contains("AV1"))
        {
            return "AV1";
        }
        return said == null ? "" : said.trim();
    }

    static String hz(double hz)
    {
        return plain(hz, 2) + " Hz";
    }

    /** "60", "59.94", "23.976": no more figures than it has. */
    private static String plain(double number, int places)
    {
        String text = String.format(Locale.UK, "%." + places + "f", number);
        return text.replaceAll("\\.?0+$", "");
    }

    /** As Files says it: whole megabytes from ten up. */
    static String speed(double bytesASecond)
    {
        double megabytes = bytesASecond / (1024 * 1024);
        boolean whole = megabytes >= 10 || Math.abs(megabytes - Math.rint(megabytes)) < .05;
        return String.format(Locale.UK, whole ? "%.0f MB/s" : "%.1f MB/s", Math.max(.1, megabytes));
    }

    /** The engine tells it in hundredths of the film, so this is at least how much there is. */
    static String ahead(long certainMs, long stepMs)
    {
        long seconds = certainMs / 1000;
        if (seconds > 0)
        {
            return seconds < 90 ? seconds + " s ahead" : Math.round(seconds / 60.0) + " min ahead";
        }
        long step = Math.max(1, (long) Math.ceil(stepMs / 1000.0));
        return "Under " + (step < 90 ? step + " s" : (long) Math.ceil(step / 60.0) + " min") + " ahead";
    }

    private static String joined(String... parts)
    {
        List<String> said = new ArrayList<>();
        for (String part : parts)
        {
            if (part != null && !part.isEmpty())
            {
                said.add(part);
            }
        }
        return said.isEmpty() ? "Unknown" : String.join(" · ", said);
    }
}
