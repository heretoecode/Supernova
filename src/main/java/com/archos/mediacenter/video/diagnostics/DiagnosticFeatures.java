package com.archos.mediacenter.video.diagnostics;

import java.util.ArrayList;
import java.util.Arrays;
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
        return String.join("", sections(window));
    }

    /** One text a feature: its name on the first line, then what it did, each fault marked FINDING. */
    static List<String> sections(List<JSONObject> window)
    {
        return Arrays.asList(settingUp(window), traktRows(window), screensaver(window), copies(window),
                             people(window), homeScreen(window));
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

    /** Supernova on the Shield's home screen: what was put there, what Android refused, and what was opened there. */
    static String homeScreen(List<JSONObject> window)
    {
        int updates = 0;
        int written = 0;
        int refused = 0;
        int allowed = 0;
        int takenOff = 0;
        int opened = 0;
        int played = 0;
        int gone = 0;
        int problems = 0;
        long slowest = 0;
        JSONObject last = null;
        for (JSONObject record : window)
        {
            switch (record.optString("event"))
            {
                case "home_screen_updated" ->
                {
                    updates++;
                    written += record.optInt("written");
                    slowest = Math.max(slowest, record.optLong("duration_ms"));
                    last = record;
                }
                case "home_screen_row_asked" ->
                {
                    allowed += record.optBoolean("allowed") ? 1 : 0;
                    refused += record.optBoolean("allowed") ? 0 : 1;
                }
                case "home_screen_row_taken_off" -> takenOff++;
                case "home_screen_opened" ->
                {
                    opened++;
                    played += record.optString("how").equals("play") ? 1 : 0;
                    gone += record.optBoolean("found") ? 0 : 1;
                }
                case "home_screen_failed", "home_screen_row_failed", "home_screen_unread" -> problems++;
                default ->
                {
                }
            }
        }
        if (updates + refused + allowed + takenOff + opened + problems == 0)
            return "On the Shield's home screen: nothing since the last report\n\n";
        StringBuilder text = new StringBuilder("On the Shield's home screen\n  Updates: ").append(updates);
        if (last != null)
            text.append(", ").append(written).append(" titles or rows written; the slowest took ").append(slowest)
                .append(" ms\n  Last one ").append(DiagnosticReportWindow.when(last.optLong("utc_ms"))).append(" (")
                .append(last.optString("why")).append("): ").append(last.optInt("rows")).append(" rows, ")
                .append(last.optInt("titles")).append(" titles, ").append(last.optInt("play_next"))
                .append(" in Play Next");
        text.append("\n  Rows Android was asked for: ").append(allowed + refused).append(", refused ").append(refused);
        if (takenOff > 0)
            text.append("\n  Rows taken off on the Shield: ").append(takenOff);
        text.append("\n  Titles opened from there: ").append(opened).append(", of which ").append(played)
            .append(" in Play Next");
        if (gone > 0)
            text.append("; ").append(gone).append(" had left the library");
        text.append('\n');
        if (problems > 0)
            text.append("  Problems: ").append(problems).append(" · FINDING\n");
        return text.append('\n').toString();
    }

    /** A switch between users that takes longer than this is written up as slow. */
    private static final long SWITCH_LIMIT_MS = 2000;

    /** Users and tags: switches and how long they took, what was tagged by itself or on a suggestion. Never a name. */
    static String people(List<JSONObject> window)
    {
        int switches = 0;
        int guest = 0;
        long slowest = 0;
        int users = 0;
        int folderTitles = 0;
        int tagsMade = 0;
        int added = 0;
        int skipped = 0;
        int notices = 0;
        int problems = 0;
        for (JSONObject record : window)
        {
            switch (record.optString("event"))
            {
                case "user_switched" ->
                {
                    switches++;
                    guest += record.optString("kind").equals("guest") ? 1 : 0;
                    slowest = Math.max(slowest, record.optLong("duration_ms"));
                    users = record.optInt("users");
                }
                case "folder_rule_applied" -> folderTitles += record.optInt("titles");
                case "tag_made" -> tagsMade++;
                case "suggestion_added" -> added++;
                case "suggested_tags_added" ->
                {
                    added += record.optInt("tags");
                    tagsMade += record.optInt("new_tags");
                }
                case "suggestion_skipped" -> skipped++;
                case "guest_notice_shown" -> notices++;
                case "user_switch_waited", "tag_suggestions_failed", "play_not_recorded", "watch_without_failed" ->
                    problems++;
                default ->
                {
                }
            }
        }
        if (switches + folderTitles + tagsMade + added + skipped + notices + problems == 0)
            return "Users and tags: not used since the last report\n\n";
        StringBuilder text = new StringBuilder("Users and tags\n  Switches: ").append(switches);
        if (switches > 0)
            text.append(" (").append(guest).append(" to Guest), between ").append(users).append(" users; the slowest took ")
                .append(slowest).append(" ms").append(slowest > SWITCH_LIMIT_MS ? " · FINDING" : "");
        text.append("\n  Titles given by folder rules: ").append(folderTitles)
            .append("\n  Tags made: ").append(tagsMade).append(", added from suggestions: ").append(added)
            .append(", suggestions skipped: ").append(skipped).append('\n');
        if (notices > 0)
            text.append("  Times Guest was told no: ").append(notices).append('\n');
        if (problems > 0)
            text.append("  Problems: ").append(problems).append(" · FINDING\n");
        return text.append('\n').toString();
    }
}
