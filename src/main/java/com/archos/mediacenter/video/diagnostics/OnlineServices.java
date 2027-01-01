package com.archos.mediacenter.video.diagnostics;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import org.json.JSONObject;

/**
 * 0.160.6 item 1 (owner, 22 Dec 2026): how each online service did in this report: its answer time, its failures and
 * how often it refused because it was asked too much. The five the app leans on always have their line. Pure.
 */
final class OnlineServices
{
    /** An answer slower than this, on average, is worth a look. */
    static final long SLOW_MS = 2_000;
    /** This many failures or more, and more than one request in ten, is the service (or the way it is asked). */
    static final int ENOUGH_FAILURES = 3;
    static final double FAILED_SHARE = 0.1;

    /** The services in the order the report lists them, by the name their events carry. */
    static final String[][] SERVICES = {{"tmdb", "TMDB"}, {"trakt", "Trakt"}, {"omdb", "OMDb"},
                                        {"introdb", "IntroDB"}, {"justwatch", "JustWatch (asked through TMDB)"}};

    /** #363: the owner's own servers; only those that were asked have a line. */
    static final String[][] OWN = {{"seerr", "Seerr"}, {"sonarr", "Sonarr"}, {"radarr", "Radarr"}};

    /** One service's whole report. */
    static final class Total
    {
        String name;
        long requests;
        long failures;
        long tooBusy;
        long notFound;
        long offline;
        long totalMs;
        long slowestMs;

        long asked()
        {
            return requests - offline;
        }

        long average()
        {
            return asked() <= 0 ? 0 : totalMs / asked();
        }

        boolean slow()
        {
            return average() > SLOW_MS;
        }

        boolean failing()
        {
            return failures >= ENOUGH_FAILURES && failures > asked() * FAILED_SHARE;
        }
    }

    private OnlineServices()
    {
    }

    static List<Total> totals(List<JSONObject> window)
    {
        Map<String, Total> found = new TreeMap<>();
        for (JSONObject record : window)
        {
            if (!record.optString("event").equals("service_answers"))
                continue;
            Total total = found.computeIfAbsent(record.optString("service"), k -> new Total());
            total.requests += record.optLong("requests");
            total.failures += record.optLong("failures");
            total.tooBusy += record.optLong("too_busy");
            total.notFound += record.optLong("not_found");
            total.offline += record.optLong("offline");
            total.totalMs += record.optLong("total_ms");
            total.slowestMs = Math.max(total.slowestMs, record.optLong("slowest_ms"));
        }
        List<Total> totals = new ArrayList<>();
        for (String[] service : SERVICES)
        {
            Total total = found.getOrDefault(service[0], new Total());
            total.name = service[1];
            totals.add(total);
        }
        for (String[] server : OWN)
        {
            Total total = found.get(server[0]);
            if (total != null)
            {
                total.name = server[1];
                totals.add(total);
            }
        }
        return totals;
    }

    static String report(List<JSONObject> window)
    {
        StringBuilder text = new StringBuilder("Online services\n");
        for (Total total : totals(window))
            text.append("  ").append(total.name).append(": ").append(line(total)).append('\n');
        return text.append('\n').toString();
    }

    private static String line(Total total)
    {
        if (total.requests == 0)
            return "not asked in this report";
        if (total.asked() == 0)
            return total.offline + " requests, all while there was no internet";
        StringBuilder line = new StringBuilder();
        line.append(count(total.asked(), "request", "requests")).append(", answered in ")
            .append(number(total.average())).append(" ms on average, slowest ").append(number(total.slowestMs))
            .append(" ms · ").append(count(total.failures, "failure", "failures")).append(" · ")
            .append(total.tooBusy == 0 ? "never too busy" : "too busy " + count(total.tooBusy, "time", "times"));
        if (total.notFound > 0)
            line.append(" · ").append(number(total.notFound)).append(" not known there");
        if (total.offline > 0)
            line.append(" · ").append(number(total.offline)).append(" more while there was no internet");
        List<String> findings = new ArrayList<>();
        if (total.tooBusy > 0)
            findings.add("asked too often (it answered that it was too busy)");
        if (total.failing())
            findings.add("failing");
        if (total.slow())
            findings.add("slow (over " + number(SLOW_MS) + " ms)");
        if (!findings.isEmpty())
            line.append(" · FINDING: ").append(String.join(", ", findings));
        return line.toString();
    }

    private static String count(long number, String one, String many)
    {
        return number == 0 ? "no " + many : number(number) + " " + (number == 1 ? one : many);
    }

    private static String number(long value)
    {
        return String.format(Locale.UK, "%,d", value);
    }
}
