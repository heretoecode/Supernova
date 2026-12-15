package com.archos.mediacenter.video.player;

/**
 * R47 (11 Dec report): 61 settings were written while a video played: the paused video and its address (18 each),
 * the last-played time (11) and the preview's journey time (11). R16 asked for none. While a video plays these are
 * now held in memory; they are written once on pause, stop or leaving the player. The 10 s checkpoints still keep
 * the resume point in the library itself (not a setting), so a crash loses nothing that matters.
 */
final class PlaybackSettingsWrites
{
    private boolean clearPausedOnLeave;
    /** R66: the address of the video paused by you (empty for none known), null when not paused; memory only. */
    private static volatile String pausedUri;

    static void rememberPause(String uri)
    {
        pausedUri = uri == null ? "" : uri;
    }

    static void forgetPause()
    {
        pausedUri = null;
    }

    static boolean pausedInMemory()
    {
        return pausedUri != null;
    }

    static String pausedUriInMemory()
    {
        String uri = pausedUri;
        return uri == null || uri.isEmpty() ? null : uri;
    }

    /** True when a checkpoint may write settings (never periodic); R66 then holds them until playback ends. */
    static boolean due(boolean periodic)
    {
        return !periodic;
    }

    /** Play was pressed: the stored "paused by you" is cleared when the player is left, not now. */
    void played()
    {
        clearPausedOnLeave = true;
    }

    /** Paused by you: written now (a pause is a moment to write), nothing left to clear. */
    void paused()
    {
        clearPausedOnLeave = false;
    }

    /** Leaving the player: true once when the stored pause is to be cleared. */
    boolean clearOnLeave()
    {
        boolean clear = clearPausedOnLeave;
        clearPausedOnLeave = false;
        return clear;
    }
}
