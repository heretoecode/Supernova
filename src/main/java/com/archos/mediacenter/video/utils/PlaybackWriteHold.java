package com.archos.mediacenter.video.utils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * R66 (owner, 12 Dec; the 15 Dec report still showed 20 settings written during two plays): no setting is written
 * while a video plays, paused included. Every write made while playback is on is held here, in the order made (a
 * later write under the same name replaces the earlier one), and done once playback ends. R47's test only checked the
 * periodic checkpoints; pause, the paused flag, Home's reopen memory and the scan scheduler still wrote.
 */
public final class PlaybackWriteHold
{
    private static final Object LOCK = new Object();
    private static final Map<String, Runnable> HELD = new LinkedHashMap<>();
    private static boolean playing;

    private PlaybackWriteHold()
    {
    }

    /** A video started playing: writes are held from now on. */
    public static void begin()
    {
        synchronized (LOCK)
        {
            playing = true;
        }
    }

    /** Playback ended: every held write is done now, in the order made. */
    public static void end()
    {
        List<Runnable> due;
        synchronized (LOCK)
        {
            playing = false;
            due = new ArrayList<>(HELD.values());
            HELD.clear();
        }
        for (Runnable write : due)
            write.run();
    }

    /** True while a video plays (paused included). */
    public static boolean playing()
    {
        synchronized (LOCK)
        {
            return playing;
        }
    }

    /** Does the write now, or holds it until playback ends; a later write under the same name replaces it. */
    public static void write(String name, Runnable write)
    {
        synchronized (LOCK)
        {
            if (playing)
            {
                HELD.remove(name);
                HELD.put(name, write);
                return;
            }
        }
        write.run();
    }

    /** Writes held now (for tests and diagnostics). */
    public static int held()
    {
        synchronized (LOCK)
        {
            return HELD.size();
        }
    }
}
