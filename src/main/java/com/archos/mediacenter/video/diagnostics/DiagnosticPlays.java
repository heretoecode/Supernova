package com.archos.mediacenter.video.diagnostics;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.json.JSONObject;

/**
 * 0.160.4 item 3: one line per play, so a film that stuttered can be told from one that didn't: the decoder, the TV's
 * frame rate, the sound, sound against picture, rebuffering and subtitles. Never the film's name. Pure.
 */
final class DiagnosticPlays
{
    /** The newest plays listed; older ones are counted. */
    static final int SHOWN = 40;
    /** Sound and picture further apart than this are seen (broadcasters allow about this much). */
    static final long DRIFT_LIMIT_MS = 80;

    private DiagnosticPlays()
    {
    }

    /** What one play's records say. */
    private static final class Play
    {
        JSONObject begin;
        /** #312: which connection the library's file came over. */
        JSONObject file;
        JSONObject decoder;
        JSONObject frames;
        JSONObject wantedRate;
        JSONObject rateResult;
        String output = "";
        String sound = "";
        long drift = -1;
        long stalls;
        long stalledMs;
        long failedSubtitles;
        long firstPictureMs = -1;
        long ended;
        String error = "";
        String left = "";
        boolean over;
        boolean anotherFollowed;
    }

    static String all(List<JSONObject> window)
    {
        return all(window, -1, Map.of());
    }

    /** R485: a play on another version than this report's says which. */
    static String all(List<JSONObject> window, int version, Map<Integer, String> versions)
    {
        Map<String, Play> plays = new LinkedHashMap<>();
        for (JSONObject record : window)
        {
            String session = record.optString("session");
            if (session.isEmpty())
                continue;
            if (record.optString("event").equals("playback_begin"))
            {
                for (Play before : plays.values())
                    before.anotherFollowed |= !before.over;
                plays.computeIfAbsent(session, k -> new Play()).begin = record;
            }
            Play play = plays.get(session);
            if (play != null)
                add(play, record);
        }
        if (plays.isEmpty())
            return "Each play: nothing played in this report\n\n";
        List<Play> newest = new ArrayList<>(plays.values());
        StringBuilder text = new StringBuilder("Each play (oldest first)\n");
        int skipped = Math.max(0, newest.size() - SHOWN);
        if (skipped > 0)
            text.append("  and ").append(skipped).append(" before these\n");
        for (Play play : newest.subList(skipped, newest.size()))
            text.append("  ").append(line(play)).append(on(play, version, versions)).append('\n');
        return text.append('\n').toString();
    }

    private static String on(Play play, int version, Map<Integer, String> versions)
    {
        int played = play.begin.optInt("app_version", version);
        return version < 0 || played == version ? "" : " · on " + versions.getOrDefault(played, "an older version");
    }

    private static void add(Play play, JSONObject record)
    {
        play.ended = Math.max(play.ended, record.optLong("utc_ms"));
        switch (record.optString("event"))
        {
            case "playback_file":
                play.file = record;
                break;
            case "playback_decoder":
                play.decoder = record;
                break;
            case "playback_frame_metrics":
                play.frames = record;
                if (record.has("scheduled_audio_video_phase_ms") && !record.isNull("scheduled_audio_video_phase_ms"))
                    play.drift = Math.max(play.drift, Math.abs(record.optLong("scheduled_audio_video_phase_ms")));
                break;
            case "refresh_rate_switch":
                play.wantedRate = record;
                break;
            case "refresh_rate_switch_result":
                play.rateResult = record;
                break;
            case "audio_output":
                if (record.has("output"))
                    play.output = record.optString("output");
                else
                    play.sound = record.optString("format");
                break;
            case "playback_buffering_end":
                if (record.optBoolean("after_pause"))
                    break;
                play.stalls++;
                play.stalledMs += record.optLong("duration_ms");
                break;
            case "subtitle_failed":
                play.failedSubtitles++;
                break;
            case "first_frame":
                play.firstPictureMs = record.optLong("ms");
                break;
            case "player_error":
                play.error = record.optString("reason", "unknown");
                break;
            case "playback_exit_requested":
                play.left = record.optString("reason");
                break;
            case "playback_end":
                play.over = true;
                break;
            default:
                break;
        }
    }

    /** #285: why a play has no picture: it failed, or it was left before there was one. */
    private static String neverStarted(Play play)
    {
        long seconds = Math.max(0, play.ended - play.begin.optLong("utc_ms")) / 1000;
        if (!play.error.isEmpty())
            return "never started: it failed after " + seconds + " s (" + play.error + ") · FINDING: would not open";
        switch (play.left)
        {
            case "user_back":
                return "never started: you pressed Back after " + seconds + " s, before the first picture";
            case "network_connection_lost":
                return "never started: the network went after " + seconds + " s";
            default:
                if (play.over)
                    return "never started: closed after " + seconds + " s, before the first picture";
                return play.anotherFollowed
                    ? "never started: another video was started instead"
                    : "never started: the app was closed, or the report was saved, while it was opening";
        }
    }

    private static String line(Play play)
    {
        List<String> findings = new ArrayList<>();
        StringBuilder line = new StringBuilder(DiagnosticReportWindow.when(play.begin.optLong("utc_ms")));
        JSONObject from = play.file == null ? play.begin : play.file;
        String place = from.optString("place");
        line.append(" · ").append(place.isEmpty() ? from.optString("source", "unknown") : place).append(" · ");
        if (play.decoder == null && play.frames == null && play.firstPictureMs < 0)
            return line.append(neverStarted(play)).toString();
        line.append(Math.max(0, play.ended - play.begin.optLong("utc_ms")) / 60_000).append(" min: ")
            .append(decoder(play, findings)).append(" · ").append(rate(play, findings)).append(" · ")
            .append(sound(play)).append(" · ").append(drift(play, findings)).append(" · ")
            .append(stalls(play, findings)).append(" · ").append(dropped(play, findings));
        if (play.firstPictureMs >= 0)
            line.append(" · first picture after ").append(play.firstPictureMs).append(" ms");
        if (play.failedSubtitles > 0)
        {
            line.append(" · subtitles failed ").append(play.failedSubtitles).append("×");
            findings.add("subtitles that would not load");
        }
        if (!findings.isEmpty())
            line.append(" · FINDING: ").append(String.join(", ", findings));
        return line.toString();
    }

    private static String decoder(Play play, List<String> findings)
    {
        if (play.decoder == null)
            return "decoder not reported";
        String how = play.decoder.optString("implementation", "unknown");
        String name = play.frames == null ? "" : play.frames.optString("initialized_decoder");
        String words = play.decoder.optString("video_format", "unknown") + ", "
            + (how.equals("hardware_api") ? "hardware" : how.equals("software") ? "software" : "decoder unknown")
            + (name.isEmpty() || name.equals("Unknown") ? "" : " (" + name + ")");
        if (how.equals("software"))
            findings.add("decoded in software");
        return words;
    }

    private static String rate(Play play, List<String> findings)
    {
        if (play.wantedRate == null)
            return "frame rate not reported";
        String film = hz(play.wantedRate.optDouble("video_fps")) + " film";
        if (play.wantedRate.optString("route").equals("off"))
            return film + ", TV left at " + hz(play.wantedRate.optDouble("refresh_hz_before")) + " (switching off)";
        if (play.rateResult == null)
            return film + ", TV already at " + hz(play.wantedRate.optDouble("refresh_hz_before"));
        String now = hz(play.rateResult.optDouble("refresh_hz"));
        if (play.rateResult.optString("outcome").equals("switched"))
            return film + ", TV switched to " + now;
        findings.add("the TV did not switch");
        return film + ", TV stayed at " + now;
    }

    private static String hz(double rate)
    {
        if (Double.isNaN(rate) || rate <= 0)
            return "? Hz";
        String text = String.format(Locale.UK, "%.3f", rate);
        return text.replaceAll("\\.?0+$", "") + " Hz";
    }

    private static String sound(Play play)
    {
        String format = play.sound.isEmpty() || play.sound.equals("unknown") ? "sound" : play.sound;
        switch (play.output)
        {
            case "passthrough":
                return format + " passed straight through";
            case "dolby_digital":
                return format + " converted to Dolby Digital";
            case "decoded":
                return format + " converted to plain stereo or multichannel";
            default:
                return format + ", output not reported";
        }
    }

    private static String drift(Play play, List<String> findings)
    {
        if (play.drift < 0)
            return "sound against picture not reported";
        if (play.drift > DRIFT_LIMIT_MS)
            findings.add("sound and picture apart");
        return "sound and picture within " + play.drift + " ms";
    }

    private static String stalls(Play play, List<String> findings)
    {
        if (play.stalls == 0)
            return "no rebuffering";
        findings.add("rebuffering");
        return "rebuffered " + play.stalls + "×, " + play.stalledMs / 1000 + " s in all";
    }

    /** The engine's own counts, which grow during a play: the last record holds the total. */
    private static String dropped(Play play, List<String> findings)
    {
        if (play.frames == null || !play.frames.optBoolean("native_available"))
            return "dropped frames not reported";
        long shown = play.frames.optLong("accepted_output_frames", -1);
        long lost = Math.max(0, play.frames.optLong("late_dropped_frames", -1))
            + Math.max(0, play.frames.optLong("early_dropped_frames", -1));
        if (shown > 0 && lost * 1000 > shown)
            findings.add("more than 1 frame in 1,000 dropped");
        return lost + " frames dropped" + (shown > 0 ? " of " + shown : "");
    }
}
