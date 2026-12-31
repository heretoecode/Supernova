package com.archos.mediacenter.video.diagnostics;

import com.archos.mediacenter.video.player.Player;
import com.archos.mediacenter.video.player.PlayerService;
import com.archos.mediacenter.video.utils.VideoMetadata;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * What the player knows of the film it plays (the test expansion): its tracks, its decoder, its frames, and what was
 * chosen for it. Asked on the screen's own thread, like everything else that is asked of the player.
 */
final class HealthPlayer
{
    private HealthPlayer()
    {
    }

    static JSONObject told() throws JSONException
    {
        Player player = Player.sPlayer;
        if (player == null)
            return new JSONObject().put("state", "none");
        JSONObject told = new JSONObject()
                              .put("state", player.isBusy() ? "busy" : player.isPlaying() ? "playing" : "still")
                              .put("error", player.getErrorDesc());
        PlayerService service = PlayerService.sPlayerService;
        if (service != null && service.getVideoInfo() != null)
            told.put("id", service.getVideoInfo().id);
        if (player.isBusy())
            return told;
        told.put("at", player.getCurrentPosition())
            .put("of", player.getDuration())
            .put("wide", player.getVideoWidth())
            .put("tall", player.getVideoHeight())
            .put("aspect", player.getVideoAspect())
            .put("decoder", player.initializedNativeDecoder())
            .put("frames", player.nativeFrameMetrics() == null ? null : new JSONArray(player.nativeFrameMetrics()))
            .put("chosen", numbers(player.mResumeCtx));
        VideoMetadata film = player.getVideoMetadata();
        if (film == null)
            return told;
        if (film.getVideoTrack() != null)
            told.put("video", facts(film.getVideoTrack()));
        JSONArray sounds = new JSONArray();
        for (int i = 0; i < film.getAudioTrackNb(); i++)
            sounds.put(facts(film.getAudioTrack(i)));
        JSONArray words = new JSONArray();
        for (int i = 0; i < film.getSubtitleTrackNb(); i++)
            words.put(facts(film.getSubtitleTrack(i)));
        return told.put("sounds", sounds).put("subtitles", words).put("chapters", film.getChapters().size());
    }

    /** A track or a place chosen without the panels; those are opened by checks of their own. */
    static JSONObject choose(String what, int value) throws JSONException
    {
        Player player = Player.sPlayer;
        if (player == null || player.isBusy())
            return new JSONObject().put("done", false);
        switch (what)
        {
            case "sound":
                return new JSONObject().put("done", player.setAudioTrack(value));
            case "subtitle":
                return new JSONObject().put("done", player.setSubtitleTrack(value));
            case "sound_delay":
                player.setAvDelay(value);
                break;
            case "subtitle_delay":
                player.setSubtitleDelay(value);
                break;
            default:
                player.seekTo(value);
        }
        return new JSONObject().put("done", true);
    }

    /** The public facts of a track, by their names in the code. */
    private static JSONObject facts(Object track) throws JSONException
    {
        JSONObject told = new JSONObject();
        for (Field field : track.getClass().getFields())
            if (!Modifier.isStatic(field.getModifiers()))
                put(told, field, track);
        return told;
    }

    /** What the player was told to use: the track, the delays, the speed. */
    private static JSONObject numbers(Object chosen) throws JSONException
    {
        JSONObject told = new JSONObject();
        for (Field field : chosen.getClass().getDeclaredFields())
            if (field.getType() == int.class || field.getType() == float.class)
                put(told, field, chosen);
        return told;
    }

    private static void put(JSONObject told, Field field, Object from) throws JSONException
    {
        try
        {
            field.setAccessible(true);
            Object value = field.get(from);
            told.put(field.getName(), value instanceof Float ? Double.valueOf(value.toString()) : value);
        }
        catch (IllegalAccessException refused)
        {
            told.put(field.getName(), "?");
        }
    }
}
