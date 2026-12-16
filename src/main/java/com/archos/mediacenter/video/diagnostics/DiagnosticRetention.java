package com.archos.mediacenter.video.diagnostics;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * R171 (owner, 12 Dec): "Keep diagnostics for" (1 · 2 · 4 weeks) always wins. Files older than the chosen period go;
 * inside it, no day is ever dropped. The size cap (set for four weeks of heavy use) only stops runaway growth: when
 * it is reached, the oldest files are thinned first, keeping every event except the repeated routine ones (artwork
 * steps, operation begin and end, heartbeats, focus moves), which make up about 85% of the bytes (15 Dec report).
 */
final class DiagnosticRetention
{
    /** About four weeks of heavy use, with room to spare (the 15 Dec report wrote about 10 MB a busy day). */
    static final long CAP = 320L * 1024 * 1024;

    /** Repeated routine events: thinned when the cap is reached, and not written while it still is. */
    static final Set<String> ROUTINE = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
        "operation_begin", "operation_end", "metadata_package_stage", "metadata_package_complete", "artwork_request",
        "artwork_ready",
        "artwork_operation_begin", "artwork_cancelled", "heartbeat", "focus_navigation", "focus", "transport_read",
        "configuration_changed")));

    /** What one trim did. */
    static final class Result
    {
        long removedByAge;
        long thinnedBytes;
        long total;
        boolean full;
    }

    /**
     * Removes recorder files older than {@code oldestKeptMs}; then, while the rest exceed {@code budget}, thins the
     * oldest files of their routine events. Never removes a file inside the kept period. {@code full} is true when
     * thinning everything still leaves the files over the budget: the caller then skips new routine events.
     */
    static Result trim(List<RetentionSnapshot.Entry> oldestFirst, long budget, long oldestKeptMs, Set<String> thinned)
    {
        Result result = new Result();
        long total = 0;
        for (RetentionSnapshot.Entry entry : oldestFirst)
        {
            if (entry.modified > 0 && entry.modified < oldestKeptMs && entry.file.delete())
            {
                result.removedByAge += entry.bytes;
                continue;
            }
            total += entry.bytes;
        }
        for (RetentionSnapshot.Entry entry : oldestFirst)
        {
            if (total <= budget)
                break;
            if (!entry.file.exists() || thinned.contains(entry.name) || live(entry.name))
                continue;
            long before = entry.file.length();
            long after = thin(entry.file, entry.modified);
            thinned.add(entry.name);
            if (after >= 0)
            {
                total -= before - after;
                result.thinnedBytes += before - after;
            }
        }
        result.total = total;
        result.full = total > budget;
        return result;
    }

    /** The streams being written now are thinned only once they are rotated into history. */
    static boolean live(String name)
    {
        return name.equals("events.jsonl") || name.equals("playback.jsonl") || name.equals("flight.jsonl");
    }

    /** True when {@code line} is one of the routine events. */
    static boolean routine(String line)
    {
        int at = line.indexOf("\"event\":\"");
        if (at < 0)
            return false;
        int start = at + 9;
        int end = line.indexOf('"', start);
        return end > start && ROUTINE.contains(line.substring(start, end));
    }

    /** Rewrites {@code file} without its routine events, keeping its date; returns its new size, or -1. */
    static long thin(File file, long modified)
    {
        File temp = new File(file.getParentFile(), file.getName() + ".thin");
        try (BufferedReader in = new BufferedReader(
                 new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8));
             BufferedWriter out = new BufferedWriter(
                 new OutputStreamWriter(new FileOutputStream(temp), StandardCharsets.UTF_8)))
        {
            String line;
            while ((line = in.readLine()) != null)
            {
                if (routine(line))
                    continue;
                out.write(line);
                out.write('\n');
            }
        }
        catch (IOException failure)
        {
            temp.delete();
            return -1;
        }
        if (!temp.renameTo(file))
        {
            temp.delete();
            return -1;
        }
        if (modified > 0)
            file.setLastModified(modified);
        return file.length();
    }

    /** The one history file a rotated piece joins: one a day ("history-yyyyMMdd000000.jsonl"). */
    static File dayFile(File dir, long modified)
    {
        String day = new java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.ROOT)
            .format(new java.util.Date(modified));
        return new File(dir, "history-" + day + "000000.jsonl");
    }

    /** Appends {@code piece} to its day's history file and removes it; the day file keeps the newer date. */
    static void joinHistory(File dir, File piece) throws IOException
    {
        long modified = piece.lastModified();
        File day = dayFile(dir, modified);
        try (FileInputStream in = new FileInputStream(piece);
             FileOutputStream out = new FileOutputStream(day, true))
        {
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1)
                out.write(buffer, 0, read);
        }
        if (!piece.delete())
            throw new IOException("rotation unavailable");
        if (modified > 0)
            day.setLastModified(Math.max(modified, day.lastModified()));
    }

    private DiagnosticRetention()
    {
    }

    /** R171: a day's history file is exported whole up to this size (other streams keep their own limit). */
    static final int HISTORY_FILE_LIMIT = 64 * 1024 * 1024;

    /** The export size limit for one file: a day's history whole, any other stream at {@code streamLimit}. */
    static int fileCap(String name, int streamLimit)
    {
        return name.startsWith("history-") ? HISTORY_FILE_LIMIT : streamLimit;
    }
}
