package com.archos.mediacenter.video.diagnostics;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * The app's settings as it keeps them (the test expansion): what a press in Settings really changed, and a way to put
 * one back. Anything that could be a login is told only as "kept". Debug builds only, like {@link HealthProbe}.
 */
final class HealthPrefs
{
    private static final String FILE = "health-prefs.json";
    private static final Pattern PRIVATE = Pattern.compile("pass|token|secret|api_?key|credential|user_?name|login",
                                                           Pattern.CASE_INSENSITIVE);

    private HealthPrefs()
    {
    }

    static JSONObject written(Context context) throws JSONException, IOException
    {
        JSONObject all = new JSONObject();
        for (Map.Entry<String, ?> one : PreferenceManager.getDefaultSharedPreferences(context).getAll().entrySet())
            all.put(one.getKey(), told(one.getKey(), one.getValue()));
        try (FileOutputStream file = context.openFileOutput(FILE, Context.MODE_PRIVATE))
        {
            file.write(all.toString().getBytes(StandardCharsets.UTF_8));
        }
        return new JSONObject().put("settings", all.length());
    }

    private static Object told(String name, Object value)
    {
        if (PRIVATE.matcher(name).find() && !(value instanceof Boolean))
            return "kept";
        return value instanceof Collection ? new JSONArray((Collection<?>) value) : value;
    }

    static JSONObject set(Context context, String name, String kind, String value) throws JSONException
    {
        SharedPreferences.Editor edit = PreferenceManager.getDefaultSharedPreferences(context).edit();
        switch (kind)
        {
            case "switch":
                edit.putBoolean(name, Boolean.parseBoolean(value));
                break;
            case "number":
                edit.putInt(name, Integer.parseInt(value));
                break;
            case "long":
                edit.putLong(name, Long.parseLong(value));
                break;
            case "words":
                edit.putString(name, value);
                break;
            case "gone":
                edit.remove(name);
                break;
            default:
                return new JSONObject().put("failed", "no such kind: " + kind);
        }
        return new JSONObject().put("set", edit.commit());
    }
}
