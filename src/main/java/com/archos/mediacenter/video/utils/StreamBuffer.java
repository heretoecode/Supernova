package com.archos.mediacenter.video.utils;

/**
 * Stream buffer (owner, 3 Dec 2026; mock-up settings-v3/tv/20): three sizes, Standard 24 MB (default), Large 48 MB,
 * Extra large 96 MB, replacing NOVA's typed MB box. No larger: playback memory already runs near its budget.
 */
public final class StreamBuffer
{
    static final int[] SIZES = {24, 48, 96};

    private StreamBuffer()
    {
    }

    /** The saved value as one of the three sizes: a size typed into the old box moves to the nearest; else 24. */
    public static String snap(String saved)
    {
        int size;
        try
        {
            size = Integer.parseInt(saved == null ? "" : saved.trim());
        }
        catch (NumberFormatException notANumber)
        {
            return String.valueOf(SIZES[0]);
        }
        int best = SIZES[0];
        for (int candidate : SIZES)
        {
            if (Math.abs(candidate - size) < Math.abs(best - size))
                best = candidate;
        }
        return String.valueOf(best);
    }
}
