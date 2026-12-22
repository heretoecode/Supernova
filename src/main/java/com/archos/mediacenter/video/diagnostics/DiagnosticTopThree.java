package com.archos.mediacenter.video.diagnostics;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.json.JSONObject;

/**
 * 0.160.6 item 5 (owner, 22 Dec 2026): the report opens with the three things most worth fixing, in plain words, each
 * with the line that proves it. Crashes weigh most, then a video that would not play, then freezes; after those,
 * whatever is furthest over its limit. Pure.
 */
final class DiagnosticTopThree
{
    static final int SHOWN = 3;
    /** The same failure this often is worth naming; once or twice is the internet being the internet. */
    static final int REPEATED = 3;
    /** How a feature's part of the report marks a fault. */
    private static final String FINDING = " · FINDING";

    /** One thing worth fixing. */
    static final class Worth
    {
        final int weight;
        final String plain;
        final String evidence;

        Worth(int weight, String plain, String evidence)
        {
            this.weight = weight;
            this.plain = plain;
            this.evidence = evidence;
        }
    }

    private DiagnosticTopThree()
    {
    }

    static String build(List<JSONObject> window)
    {
        List<Worth> all = all(window);
        if (all.isEmpty())
            return "Most worth fixing: nothing stands out (no crash, freeze or failed play, nothing over its limit)\n\n";
        StringBuilder text = new StringBuilder("Most worth fixing\n");
        for (int i = 0; i < Math.min(SHOWN, all.size()); i++)
            text.append(i + 1).append(". ").append(all.get(i).plain).append("\n   Evidence: ")
                .append(all.get(i).evidence).append('\n');
        if (all.size() > SHOWN)
            text.append("   (").append(all.size() - SHOWN).append(" more below)\n");
        return text.append('\n').toString();
    }

    /** Everything found, the most worth fixing first. */
    static List<Worth> all(List<JSONObject> window)
    {
        List<Worth> found = new ArrayList<>();
        crashes(window, found);
        plays(window, found);
        freezes(window, found);
        found.addAll(DiagnosticHealthSummary.over(window));
        services(window, found);
        DiagnosticHeat.Total heat = DiagnosticHeat.total(window);
        if (heat.slowed > 0)
            found.add(new Worth(45, "The Shield slows itself down for the heat", DiagnosticHeat.slowed(heat)));
        features(window, found);
        repeats(window, found);
        found.sort((a, b) -> b.weight - a.weight);
        return found;
    }

    /** How far over a limit, as a weight: twice over is 40, four times or more is 80. */
    static int over(double times)
    {
        return (int) Math.round(20 * Math.max(1, Math.min(4, times)));
    }

    private static String times(int count)
    {
        return count == 1 ? "once" : count == 2 ? "twice" : count + " times";
    }

    private static String when(JSONObject record)
    {
        return DiagnosticReportWindow.when(record.optLong("utc_ms"));
    }

    /** The records of the same kind together, in the order they first came. */
    private static Map<String, List<JSONObject>> grouped(List<JSONObject> window, String event, String... keys)
    {
        Map<String, List<JSONObject>> groups = new LinkedHashMap<>();
        for (JSONObject record : window)
        {
            if (!record.optString("event").equals(event))
                continue;
            StringBuilder key = new StringBuilder();
            for (String name : keys)
                key.append(record.optString(name)).append('|');
            groups.computeIfAbsent(key.toString(), k -> new ArrayList<>()).add(record);
        }
        return groups;
    }

    private static void crashes(List<JSONObject> window, List<Worth> found)
    {
        int written = 0;
        for (List<JSONObject> same : grouped(window, "uncaught_exception", "reason", "top_frame").values())
        {
            JSONObject last = same.get(same.size() - 1);
            written += same.size();
            found.add(new Worth(100 + 10 * same.size(), "Supernova crashed " + times(same.size()),
                                when(last) + ", " + DiagnosticReportWindow.plain(last)));
        }
        // Android's own records: a crash the app wrote down itself is not told twice.
        for (List<JSONObject> same : grouped(window, "previous_session_unclean_exit", "reason").values())
        {
            JSONObject last = same.get(same.size() - 1);
            int count = last.optInt("reason") == 4 ? same.size() - written : same.size();
            if (count <= 0)
                continue;
            String plain = last.optInt("reason") == 6 ? "Supernova stopped answering and Android closed it "
                : last.optInt("reason") == 5 ? "The video engine crashed " : "Supernova crashed ";
            String page = last.optString("last_page");
            found.add(new Worth(100 + 10 * count, plain + times(count),
                                DiagnosticReportWindow.when(last.optLong("exit_utc_ms", last.optLong("utc_ms")))
                                    + (page.isEmpty() ? "" : ", on " + page) + ", from Android's own record"));
        }
    }

    private static void plays(List<JSONObject> window, List<Worth> found)
    {
        for (List<JSONObject> same : grouped(window, "player_error", "reason", "source_kind").values())
        {
            JSONObject last = same.get(same.size() - 1);
            found.add(new Worth(60 + 5 * Math.min(6, same.size()), "A video would not play (" + times(same.size()) + ")",
                                when(last) + ", " + last.optString("reason", "reason not known") + ", while "
                                    + last.optString("step", "playing") + ", from "
                                    + last.optString("source_kind", "unknown")));
        }
    }

    private static void freezes(List<JSONObject> window, List<Worth> found)
    {
        for (List<JSONObject> same : grouped(window, "main_thread_freeze", "trace").values())
        {
            JSONObject worst = same.get(0);
            for (JSONObject freeze : same)
                if (freeze.optLong("waited_ms") > worst.optLong("waited_ms"))
                    worst = freeze;
            long seconds = Math.max(1, Math.round(worst.optLong("waited_ms") / 1000.0));
            String page = worst.optString("page", "unknown");
            found.add(new Worth((int) Math.min(90, 30 + 10 * seconds + 2 * same.size()),
                                "The screen froze " + times(same.size()) + " (" + seconds
                                    + (seconds == 1 ? " second" : " seconds") + " or more)",
                                when(worst) + ", on " + worst.optString("screen", "unknown")
                                    + (page.equals("unknown") ? "" : " › " + page) + ", doing " + doing(worst)));
        }
    }

    /** The first of Supernova's own steps in a freeze's trace, else the first step of all. */
    static String doing(JSONObject freeze)
    {
        String[] steps = freeze.optString("trace").split("\n");
        for (String step : steps)
            if (step.startsWith("com.archos.") || step.startsWith("app.supernova."))
                return step.substring(step.lastIndexOf('.', step.lastIndexOf('.') - 1) + 1);
        return steps[0].isEmpty() ? "something not recorded" : steps[0];
    }

    private static void services(List<JSONObject> window, List<Worth> found)
    {
        for (OnlineServices.Total total : OnlineServices.totals(window))
        {
            String asked = String.format(Locale.UK, "%,d requests: %,d failed, %,d refused as too many, %,d ms on average",
                                         total.asked(), total.failures, total.tooBusy, total.average());
            if (total.failing())
                found.add(new Worth(50, total.name + " keeps failing", asked));
            else if (total.tooBusy > 0)
                found.add(new Worth(35, total.name + " is asked too often and refuses", asked));
            else if (total.slow())
                found.add(new Worth(over((double) total.average() / OnlineServices.SLOW_MS),
                                    total.name + " answers slowly", asked));
        }
    }

    /** Whatever one of the 0.161 features marked as a fault in its own part of the report, once for each feature. */
    private static void features(List<JSONObject> window, List<Worth> found)
    {
        for (String section : DiagnosticFeatures.sections(window))
        {
            String[] lines = section.split("\n");
            List<String> faults = new ArrayList<>();
            for (String line : lines)
                if (line.contains(FINDING))
                    faults.add(line.replace(FINDING, "").trim());
            if (!faults.isEmpty())
                found.add(new Worth(30 + 2 * Math.min(5, faults.size()), "Something went wrong in: " + lines[0],
                                    String.join("; ", faults)));
        }
    }

    /** A failure that keeps coming back and is not already told above. */
    private static void repeats(List<JSONObject> window, List<Worth> found)
    {
        Map<String, Integer> reasons = new LinkedHashMap<>();
        for (JSONObject record : window)
        {
            String event = record.optString("event");
            if (record.optString("severity").equals("ERROR") && !event.equals("player_error"))
                reasons.merge(DiagnosticHealthSummary.reasonLine(record), 1, Integer::sum);
        }
        for (Map.Entry<String, Integer> reason : reasons.entrySet())
            if (reason.getValue() >= REPEATED)
                found.add(new Worth(Math.min(40, 15 + reason.getValue()),
                                    "The same thing failed " + times(reason.getValue()),
                                    reason.getKey().replace(" ×:", ":")));
    }
}
