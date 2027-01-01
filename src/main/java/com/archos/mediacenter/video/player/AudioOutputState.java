package com.archos.mediacenter.video.player;

import com.archos.mediacenter.video.diagnostics.Diagnostics;

/**
 * What the engine says about the sound it is sending out (NOVA 1099ea1, 7f583da). Decoded sound can wait for the picture
 * as long as it likes; sound passed through untouched can't be delayed at all; sound re-encoded as Dolby Digital can
 * wait as long as the engine's own store of it lasts.
 */
final class AudioOutputState
{
    static final int NO_LIMIT = Integer.MAX_VALUE;

    private Integer reported;

    /** A new player: nothing has been said yet. */
    void reset()
    {
        reported = null;
    }

    /** The engine's answer: 0 decoded, 1 passed through, more: re-encoded, and how many ms it can wait.
     *  @return whether the longest delay changed */
    boolean reported(int extra, boolean passthroughWanted)
    {
        int before = longestDelay(passthroughWanted);
        reported = extra <= 0 ? NO_LIMIT : extra == 1 ? 0 : extra;
        Diagnostics.event("audio_output", "output", extra <= 0 ? "decoded" : extra == 1 ? "passthrough" : "dolby_digital",
                          "limit_ms", extra > 1 ? extra : 0);
        return longestDelay(passthroughWanted) != before;
    }

    /** The longest the sound can be held back, in ms. Until the engine answers, the setting is the best guess. */
    int longestDelay(boolean passthroughWanted)
    {
        if (reported != null)
            return reported;
        return passthroughWanted ? 0 : NO_LIMIT;
    }

    /** How the sound goes out, for "Playing at its best?" (#371). */
    PlayingAtItsBest.Out out()
    {
        return reported == null ? PlayingAtItsBest.Out.UNKNOWN
            : reported == NO_LIMIT ? PlayingAtItsBest.Out.DECODED
            : reported == 0 ? PlayingAtItsBest.Out.UNTOUCHED
            : PlayingAtItsBest.Out.DOLBY_DIGITAL;
    }

    /** The engine counts the other way round: a negative number holds the sound back. */
    int forEngine(int delay, boolean passthroughWanted)
    {
        return Math.max(delay, -longestDelay(passthroughWanted));
    }
}
