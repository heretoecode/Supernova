package com.archos.mediacenter.video.leanback.files;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;
import com.archos.mediaprovider.video.VideoStore;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * P2 second half and P4 (owner, 27 Nov 2026): copies whose connection is gone (a server reconnected under another
 * address, or removed) are flagged at once in Library Care › Missing files, "Its connection was removed", with Find it
 * again · Remove. Only flags, never removes; when the connection comes back the flag clears itself. Never marks
 * anything when the library's connections can't be read.
 */
public final class ConnectionGone
{
    static final String REASON_KEY = "missing_reason:";
    static final String REASON = "connection_removed";
    private static final Set<String> NETWORK = new HashSet<>(Arrays.asList(
        "sftp", "sshj", "smb", "smbj", "ftp", "ftps", "webdav", "webdavs"));
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    private static final long EVERY_MS = 60_000;
    private static volatile long lastSweep;

    private ConnectionGone()
    {
    }

    /** True for a network copy that lies under none of the library's places. Pure, for tests. */
    static boolean gone(Uri file, List<Uri> places)
    {
        if (file == null || file.getScheme() == null
            || !NETWORK.contains(file.getScheme().toLowerCase(Locale.ROOT)) || places == null || places.isEmpty())
            return false;
        String key = ConnectionIdentity.key(file);
        for (Uri place : places)
        {
            String root = ConnectionIdentity.key(place);
            if (!root.isEmpty() && (key.equals(root) || key.startsWith(root + "/")))
                return false;
        }
        return true;
    }

    /** True when this missing record was made because its connection was removed. */
    public static boolean flagged(Context context, long id)
    {
        return REASON.equals(store(context).getString(REASON_KEY + id, null));
    }

    /** Flags (or clears) copies by their connection, off the main thread, at most once a minute. */
    public static void sweep(Context context, List<Video> videos)
    {
        long now = System.currentTimeMillis();
        if (context == null || videos == null || now - lastSweep < EVERY_MS)
            return;
        lastSweep = now;
        Context app = context.getApplicationContext();
        List<Video> copy = new ArrayList<>(videos);
        WORKER.execute(() -> run(app, copy));
    }

    private static void run(Context context, List<Video> videos)
    {
        List<Uri> places = LibraryChanges.inLibrary(context);
        if (places.isEmpty())
            return;
        SharedPreferences health = store(context);
        SharedPreferences.Editor edit = health.edit();
        int flagged = 0;
        int cleared = 0;
        for (Video video : videos)
        {
            Uri file = video.getFileUri();
            long id = video.getId();
            boolean ours = REASON.equals(health.getString(REASON_KEY + id, null));
            if (gone(file, places))
            {
                if (!health.contains("media:" + id))
                {
                    edit.putString("media:" + id, SupernovaLibraryPolicy.canonical(file))
                        .putLong("missing_since:" + id, System.currentTimeMillis())
                        .putString(REASON_KEY + id, REASON);
                    flagged++;
                }
            }
            else if (ours)
            {
                edit.remove("media:" + id).remove("missing_since:" + id).remove(REASON_KEY + id);
                cleared++;
            }
        }
        if (flagged == 0 && cleared == 0)
            return;
        edit.apply();
        Diagnostics.event("library_connection_gone", "flagged", flagged, "cleared", cleared, "reason", REASON);
        context.getContentResolver().notifyChange(VideoStore.Video.Media.EXTERNAL_CONTENT_URI, null);
    }

    private static SharedPreferences store(Context context)
    {
        return context.getApplicationContext().getSharedPreferences(SupernovaLibraryPolicy.HEALTH, 0);
    }
}
