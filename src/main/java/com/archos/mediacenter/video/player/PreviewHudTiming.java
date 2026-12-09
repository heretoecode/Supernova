package com.archos.mediacenter.video.player;

import java.util.Locale;

/**
 * Duration arithmetic independent of presentation. Known-duration HUD predicts the end if playback continues or
 * resumes now.
 */
public final class PreviewHudTiming {
    public static long end(long now, long duration, long position, float speed) {
        if (duration <= 0)
            return -1;
        if (!Float.isFinite(speed) || speed <= 0)
            speed = 1;
        long left = Math.max(0, duration - Math.max(0, Math.min(duration, position)));
        return now + Math.round(left / (double) speed);
    }

    public static float pillLeft(float desired, int trackWidth, int pillWidth) {
        return Math.max(0, Math.min(desired, Math.max(0, trackWidth - pillWidth)));
    }

    /** The old fixed form, "00:07:41" (kept for the classic player). */
    public static String timestamp(long ms) {
        long seconds = Math.max(0, ms) / 1000;
        return String.format(Locale.ROOT, "%02d:%02d:%02d", seconds / 3600, seconds / 60 % 60, seconds % 60);
    }

    /**
     * PLAYER.md (owner, 6 Dec, screenshots 21:11): a time with no leading zeros and no leading hour under an hour:
     * "7:41", "46:30", "1:02:26".
     */
    public static String clock(long ms) {
        long seconds = Math.max(0, ms) / 1000;
        long hours = seconds / 3600;
        if (hours > 0)
            return String.format(Locale.ROOT, "%d:%02d:%02d", hours, seconds / 60 % 60, seconds % 60);
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }

    /** The controls' time: "7:41 / 46:30" (position and length). */
    public static String positionAndLength(long position, long duration) {
        return clock(position) + " / " + clock(duration);
    }

    private PreviewHudTiming() {
    }
}
