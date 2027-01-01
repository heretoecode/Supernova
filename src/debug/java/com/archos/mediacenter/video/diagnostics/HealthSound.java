package com.archos.mediacenter.video.diagnostics;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;

import org.json.JSONException;
import org.json.JSONObject;

/**
 * Test expansion, check 65, debug builds only: something else that wants to be heard, as the Assistant or another app
 * would ask Android for the sound: for good, for a moment, or only a little quieter. "over" gives it back.
 */
final class HealthSound
{
    private static AudioFocusRequest asked;

    private HealthSound() {}

    static JSONObject wanted(Context context, String how) throws JSONException
    {
        AudioManager manager = context.getSystemService(AudioManager.class);
        if (asked != null)
            manager.abandonAudioFocusRequest(asked);
        asked = null;
        int gain = switch (String.valueOf(how))
        {
            case "for good" -> AudioManager.AUDIOFOCUS_GAIN;
            case "for a moment" -> AudioManager.AUDIOFOCUS_GAIN_TRANSIENT;
            case "quieter" -> AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK;
            default -> 0;
        };
        if (gain == 0)
            return new JSONObject().put("over", true);
        asked = new AudioFocusRequest.Builder(gain)
                    .setAudioAttributes(new AudioAttributes.Builder()
                                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                            .build())
                    .setOnAudioFocusChangeListener(change -> {})
                    .build();
        boolean given = manager.requestAudioFocus(asked) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
        return new JSONObject().put("given", given);
    }
}
