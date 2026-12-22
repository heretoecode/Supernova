package com.archos.mediacenter.video.diagnostics;

import java.util.Map;
import java.util.TreeMap;
import org.json.JSONObject;

/** The report's Media Transfers section, gathered from its events. Never a title, a folder or an address. */
final class Copies
{
    private final Map<String, Integer> paused = new TreeMap<>();
    private final Map<String, Integer> waits = new TreeMap<>();
    private final Map<String, Integer> stopped = new TreeMap<>();
    private int queued;
    private int newEpisodes;
    private int finished;
    private int resumed;
    private int cancelled;
    private int checksFailed;
    private int needsOk;
    private int unmatched;
    private int removed;
    private int keptAtSource;
    private int refused;
    private int damaged;
    private long mb;
    private long standbyMb;
    private double slowest = Double.MAX_VALUE;
    private double fastest;

    void add(JSONObject record)
    {
        standbyMb += record.optString("event").startsWith("transfer_") ? record.optLong("mb_in_standby") : 0;
        switch (record.optString("event"))
        {
            case "transfer_queued" ->
            {
                queued += Math.max(1, record.optInt("files"));
                newEpisodes += record.optBoolean("new_episode") ? 1 : 0;
            }
            case "transfer_started" -> resumed += record.optInt("from_percent") > 0 ? 1 : 0;
            case "transfer_finished" -> done(record);
            case "transfer_paused" -> paused.merge(record.optString("why"), 1, Integer::sum);
            case "transfer_waits" -> waits.merge(why(record), 1, Integer::sum);
            case "transfer_stopped" -> stopped.merge(why(record), 1, Integer::sum);
            case "transfer_cancelled" -> cancelled++;
            case "transfer_check_failed" -> checksFailed++;
            case "transfer_needs_ok" -> needsOk++;
            case "transfer_source_kept" -> keptAtSource++;
            case "transfer_service_refused", "transfer_service_timeout" -> refused++;
            case "transfers_queue_unreadable", "transfers_queue_not_kept" -> damaged++;
            default ->
            {
            }
        }
    }

    private void done(JSONObject record)
    {
        finished++;
        mb += record.optLong("mb");
        unmatched += record.optString("listed").equals("matched") ? 0 : 1;
        removed += record.optBoolean("source_removed") ? 1 : 0;
        double speed = record.optDouble("mb_a_second", 0);
        if (speed > 0)
        {
            slowest = Math.min(slowest, speed);
            fastest = Math.max(fastest, speed);
        }
    }

    private static String why(JSONObject record)
    {
        return record.optString("source") + " " + record.optString("why").replace('_', ' ');
    }

    private boolean nothing()
    {
        return queued + finished + resumed + cancelled + checksFailed + needsOk + refused + damaged == 0
            && paused.isEmpty() && waits.isEmpty() && stopped.isEmpty();
    }

    String words()
    {
        if (nothing())
        {
            return "Media Transfers: nothing copied since the last report\n\n";
        }
        StringBuilder text = new StringBuilder("Media Transfers\n  Asked for: ").append(queued);
        if (newEpisodes > 0)
        {
            text.append(", ").append(newEpisodes).append(" of them new episodes");
        }
        text.append("\n  Copied and checked: ").append(finished).append(", ").append(mb).append(" MB");
        if (fastest > 0)
        {
            text.append(", ").append(slowest).append("–").append(fastest).append(" MB a second");
        }
        text.append("\n  Copied with the TV in standby: ").append(standbyMb).append(" MB\n");
        line(text, "Went on from where they were", resumed, false);
        line(text, "Cancelled", cancelled, false);
        line(text, "Asked for your OK", needsOk, false);
        line(text, "Finished without a match to carry over", unmatched, false);
        line(text, "Network copies removed", removed, false);
        line(text, "Network copies that couldn't be removed", keptAtSource, true);
        line(text, "Copies that differed from the original and were made again", checksFailed, true);
        line(text, "Times Android stopped the job that keeps copies going", refused, true);
        line(text, "Times the list of copies couldn't be read or kept", damaged, true);
        each(text, "Paused for", paused, false);
        each(text, "Tried again later", waits, false);
        each(text, "Stopped", stopped, true);
        return text.append('\n').toString();
    }

    private static void line(StringBuilder text, String words, int count, boolean finding)
    {
        if (count > 0)
        {
            text.append("  ").append(words).append(": ").append(count).append(finding ? " · FINDING\n" : "\n");
        }
    }

    private static void each(StringBuilder text, String words, Map<String, Integer> counts, boolean finding)
    {
        counts.forEach((why, count) -> line(text, words + " (" + why + ")", count, finding));
    }
}
