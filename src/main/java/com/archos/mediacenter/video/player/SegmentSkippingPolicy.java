package com.archos.mediacenter.video.player;
import android.content.SharedPreferences;
import com.archos.mediacenter.utils.introdb.IntroSegments;
import java.util.Locale;
/** Independent policies operate only on supported provider intervals; uncertain material plays normally. */
public final class SegmentSkippingPolicy {
    public static final String MASTER = "supernova_segment_enabled";
    /** #367, F6: films skip by their own choices. */
    public static final String FILMS = "supernova_segment_films";
    private static final String FILM = "supernova_segment_film_";

    /** COUNT (#367, F6): the button counts down five seconds, then skips by itself. */
    public enum Mode { NORMAL, PROMPT, COUNT, AUTO, SMART }
    public static String key(IntroSegments.Type type) {
        return "supernova_segment_" + type.name().toLowerCase(Locale.ROOT);
    }

    public static String filmKey(IntroSegments.Type type) {
        return FILM + type.name().toLowerCase(Locale.ROOT);
    }

    /** A film isn't binge-watched: what an episode skips only then, a film offers. */
    public static Mode filmDefault(IntroSegments.Type type) {
        Mode mode = defaultMode(type);
        return mode == Mode.SMART ? Mode.PROMPT : mode;
    }

    /** The choice for what is playing: a film's own, where films have their own. */
    public static Mode mode(SharedPreferences prefs, IntroSegments.Type type, boolean film) {
        if (!film || !prefs.getBoolean(FILMS, false))
            return mode(prefs, type);
        try {
            return Mode.valueOf(prefs.getString(filmKey(type), filmDefault(type).name()));
        } catch (IllegalArgumentException invalid) {
            return filmDefault(type);
        }
    }

    public static Mode defaultMode(IntroSegments.Type type) {
        switch (type) {
            case INTRO:
                return Mode.PROMPT;
            case RECAP:
            case PREVIEW:
                return Mode.SMART;
            default:
                return Mode.AUTO;
        }
    }
    public static Mode mode(SharedPreferences prefs, IntroSegments.Type type) {
        try {
            return Mode.valueOf(prefs.getString(key(type), defaultMode(type).name()));
        } catch (IllegalArgumentException invalid) {
            return defaultMode(type);
        }
    }
    /**
  * Skip (AUTO) always skips; "Skip when binge-watching" (SMART; Settings page sheet, owner 13 Nov 2026) skips when
  * the episode was reached by binge-watching, for every part.
  */
    public static boolean auto(Mode mode, IntroSegments.Type type, boolean bingeArrival) {
        if (mode == Mode.AUTO)
            return true;
        return mode == Mode.SMART && bingeArrival;
    }

    /** Show button (PROMPT) always offers Skip, and so does the one that counts down (COUNT); "Skip when binge-watching" offers it when not binge-watching. */
    public static boolean prompt(Mode mode, boolean bingeArrival) {
        return mode == Mode.PROMPT || mode == Mode.COUNT || mode == Mode.SMART && !bingeArrival;
    }
    public static boolean safe(IntroSegments.Type type, IntroSegments.Segment segment, long position, int duration) {
        // No open-ended marker or fabricated EOF. A concrete boundary before the end retains post-credit material.
        if (segment.startMs == null || segment.endMs == null || segment.startMs < 0 || segment.endMs <= segment.startMs
            || segment.endMs <= position || duration <= 0)
            return false;
        return PlayerService.isSafeAutoSkipTarget(segment.endMs, duration);
    }
    private SegmentSkippingPolicy() {
    }
}
