package com.archos.mediacenter.video.utils.backup;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PortablePreferredVersions;
import com.archos.mediacenter.video.utils.DbUtils;
import com.archos.mediaprovider.video.LibraryCount;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;

/**
 * What a restored backup says about files the library didn't have yet: the titles hidden, and the copies picked by
 * hand. Each is done as its file turns up, once, so what is changed by hand afterwards stays (0.162.1: neither was
 * ever done, and hidden titles came back into view).
 */
public final class RestoredChoices
{
    /** What was waiting, and the library's own count, when it was last gone through: nothing new, nothing to do. */
    private static String gone;

    private RestoredChoices()
    {
    }

    /** As the library is read. */
    public static void apply(Context context) throws IOException
    {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        try
        {
            JSONObject hidden = waiting(prefs, PortableHiddenItems.PENDING);
            JSONObject versions = waiting(prefs, PortablePreferredVersions.PENDING);
            if (hidden == null && versions == null)
            {
                return;
            }
            long library = LibraryCount.of(context);
            String now = library + " " + hidden + versions;
            if (library != LibraryCount.UNKNOWN && now.equals(gone))
            {
                return;
            }
            PortablePhysicalReferences files = new PortablePhysicalReferences(
                context, LogicalBackupCatalog.capture(context, () -> false).physical);
            SharedPreferences.Editor edit = prefs.edit();
            if (hidden != null)
            {
                hide(context, hidden, files);
                edit.putString(PortableHiddenItems.PENDING, hidden.toString());
            }
            if (versions != null)
            {
                for (var choice : PortablePreferredVersions.prepare(context, versions, files).values.entrySet())
                {
                    edit.putString(choice.getKey(), (String) choice.getValue());
                }
            }
            edit.apply();
            gone = now;
        }
        catch (JSONException unreadable)
        {
            throw new IOException("Restored choices could not be read", unreadable);
        }
    }

    /** What still waits for its file, or null for nothing. */
    private static JSONObject waiting(SharedPreferences prefs, String name) throws JSONException
    {
        String saved = prefs.getString(name, null);
        JSONObject payload = saved == null ? null : new JSONObject(saved);
        return payload == null || payload.getJSONArray("rows").length() == 0 ? null : payload;
    }

    /** Hides the files that are here now; the others stay in {@code payload}. */
    private static void hide(Context context, JSONObject payload, PortablePhysicalReferences files)
        throws JSONException
    {
        PortableHiddenItems.validate(payload);
        JSONArray rows = payload.getJSONArray("rows");
        JSONArray left = new JSONArray();
        for (int i = 0; i < rows.length(); i++)
        {
            Video file = files.resolve(rows.getJSONObject(i).getString("physical"));
            if (file == null)
            {
                left.put(rows.getJSONObject(i));
                continue;
            }
            DbUtils.markAsHiddenByUser(context, file);
        }
        payload.put("rows", left);
    }
}
