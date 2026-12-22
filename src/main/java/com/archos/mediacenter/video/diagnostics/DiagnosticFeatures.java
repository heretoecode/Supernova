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
        return settingUp(window);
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
}
