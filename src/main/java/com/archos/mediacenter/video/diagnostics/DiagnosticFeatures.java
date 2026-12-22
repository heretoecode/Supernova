package com.archos.mediacenter.video.diagnostics;

import java.util.ArrayList;
import java.util.List;
import org.json.JSONObject;

/** 0.161: what each new feature says about itself since the last report, a section each. Pure. */
final class DiagnosticFeatures
{
    private DiagnosticFeatures()
    {
    }

    static String all(List<JSONObject> window)
    {
        return settingUp(window) + traktRows(window) + screensaver(window) + copies(window);
    }

    /** Setting Supernova up on Home: the way taken, and how it ended or where it was left. */
    static String settingUp(List<JSONObject> window)
    {
        String path = "";
        List<String> steps = new ArrayList<>();
        String access = "";
        JSONObject finished = null;
        JSONObject last = null;
        int problems = 0;
        for (JSONObject record : window)
        {
            String event = record.optString("event");
            if (!event.startsWith("onboarding_"))
                continue;
            last = record;
            if (event.equals("onboarding_step"))
            {
                path = record.optString("path");
                steps.add(record.optString("step").replace('_', ' '));
                finished = null;
            }
            else if (event.equals("onboarding_access"))
                access = record.optBoolean("allowed") ? "allowed" : "not allowed";
            else if (event.equals("onboarding_finished"))
                finished = record;
            else if (event.endsWith("_refused") || event.endsWith("_unreadable") || event.endsWith("_failed"))
                problems++;
        }
        if (last == null)
            return "Setting Supernova up: not used since the last report\n\n";
        StringBuilder text = new StringBuilder("Setting Supernova up\n  Way taken: ")
            .append(path.equals("restore") ? "restore from a backup" : path.equals("fresh") ? "start fresh" : "none yet")
            .append('\n');
        if (!steps.isEmpty())
            text.append("  Steps: ").append(String.join(" → ", steps)).append('\n');
        if (!access.isEmpty())
            text.append("  Access to files: ").append(access).append('\n');
        String when = DiagnosticReportWindow.when(last.optLong("utc_ms"));
        if (finished != null && finished.optBoolean("anything_chosen"))
            text.append("  Finished ").append(when).append('\n');
        else if (finished != null)
            text.append("  Finished with nothing chosen, ").append(when).append('\n');
        else
            text.append("  Left at: ").append(steps.isEmpty() ? "welcome" : steps.get(steps.size() - 1)).append(", ")
                .append(when).append('\n');
        if (problems > 0)
            text.append("  Problems: ").append(problems).append(" · FINDING\n");
        return text.append('\n').toString();
    }

    /** Home's Trakt list rows: the daily checks, how the last one ended, and what Trakt didn't answer. */
    static String traktRows(List<JSONObject> window)
    {
        int checks = 0;
        int failed = 0;
        int unread = 0;
        int chosen = 0;
        JSONObject last = null;
        for (JSONObject record : window)
        {
            switch (record.optString("event"))
            {
                case "trakt_row_checked" ->
                {
                    checks++;
                    last = record;
                }
                case "trakt_row_failed" ->
                {
                    failed++;
                    last = record;
                }
                case "trakt_lists_unread", "trakt_list_unread" -> unread++;
                case "trakt_list_chosen" -> chosen++;
                default ->
                {
                }
            }
        }
        if (checks + failed + unread + chosen == 0)
            return "Trakt list rows: none checked since the last report\n\n";
        StringBuilder text = new StringBuilder("Trakt list rows\n  Checks: ").append(checks + failed);
        if (failed > 0)
            text.append(", of which ").append(failed).append(" failed");
        text.append('\n');
        if (last != null)
        {
            String when = DiagnosticReportWindow.when(last.optLong("utc_ms"));
            text.append("  Last one ").append(when).append(": ");
            if (last.has("reason"))
                text.append("failed (").append(last.optString("reason")).append(") · FINDING\n");
            else
                text.append(last.optInt("found")).append(" of ").append(last.optInt("looked"))
                    .append(" titles on your services\n");
        }
        if (chosen > 0)
            text.append("  Lists chosen in the window: ").append(chosen).append('\n');
        if (unread > 0)
            text.append("  Times Trakt didn't answer the window: ").append(unread).append('\n');
        return text.append('\n').toString();
    }

    /** Media Transfers: what was copied to the device, how fast, in standby or not, and what held it up. */
    static String copies(List<JSONObject> window)
    {
        Copies seen = new Copies();
        for (JSONObject record : window)
        {
            seen.add(record);
        }
        return seen.words();
    }

    /** The Supernova screensaver: how often and how long it ran, its pictures, and any that couldn't be shown. */
    static String screensaver(List<JSONObject> window)
    {
        int times = 0;
        int ended = 0;
        long minutes = 0;
        long pictures = 0;
        long missed = 0;
        JSONObject last = null;
        for (JSONObject record : window)
        {
            String event = record.optString("event");
            if (event.equals("screensaver_started"))
            {
                times++;
                last = record;
            }
            else if (event.equals("screensaver_ended"))
            {
                ended++;
                minutes += record.optLong("minutes");
                pictures += record.optLong("pictures");
                missed += record.optLong("missed");
            }
        }
        if (times == 0)
            return "Screensaver: not used since the last report\n\n";
        StringBuilder text = new StringBuilder("Screensaver\n  Times: ").append(times).append(", ").append(minutes)
            .append(" min in all, ").append(pictures).append(" pictures\n  Last one ")
            .append(DiagnosticReportWindow.when(last.optLong("utc_ms"))).append(": ")
            .append(last.optInt("titles")).append(" titles to choose from, a new one every ")
            .append(last.optInt("every_s")).append(" s\n");
        if (last.optInt("titles") == 0)
            text.append("  No title had a picture · FINDING\n");
        else if (ended > 0 && pictures == 0)
            text.append("  No picture was shown · FINDING\n");
        if (missed > 0)
            text.append("  Pictures that couldn't be read: ").append(missed)
                .append(missed > pictures ? " · FINDING\n" : "\n");
        return text.append('\n').toString();
    }
}
