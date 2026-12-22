package com.archos.mediacenter.video.utils;

import android.net.Uri;
import android.os.SystemClock;
import com.archos.filecorelibrary.FileUtils;
import com.archos.filecorelibrary.MetaFile2;
import com.archos.filecorelibrary.RawLister;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * P47 (owner, 30 Nov; back on in 0.160.2): the subtitle files in a network folder, so one beside a video is known
 * and never downloaded again. The folder is listed once for all its videos and kept for ten minutes (it used to be
 * listed again for every episode), and never while a video plays: the player has the server to itself (P54).
 */
final class NetworkSidecars
{
    static final long KEPT_MS = 10 * 60_000;
    /** After a server didn't answer, it isn't asked again for this long. */
    static final long QUIET_MS = 60_000;
    private static final int FOLDERS = 40;
    private static final Map<String, Listing> LISTED = new HashMap<>();

    /** Lists one folder; replaced in tests. */
    interface Lister
    {
        List<MetaFile2> list(Uri folder) throws Exception;
    }

    static Lister lister = folder -> {
        RawLister raw = com.archos.mediacenter.filecoreextension.upnp2.RawListerFactoryWithUpnp
            .getRawListerForUrl(folder);
        return raw == null ? null : raw.getFileList();
    };

    private static final class Listing
    {
        final List<String> names;
        final long until;

        Listing(List<String> names, long until)
        {
            this.names = names;
            this.until = until;
        }
    }

    private NetworkSidecars()
    {
    }

    /** The subtitle files in the video's folder and its Subs folder; null when that can't be told just now. */
    static synchronized List<String> beside(Uri video)
    {
        Uri folder = FileUtils.getParentUrl(video);
        if (folder == null)
        {
            return null;
        }
        String key = folder.toString();
        long now = SystemClock.elapsedRealtime();
        Listing kept = LISTED.get(key);
        if (kept != null && now < kept.until)
        {
            return kept.names;
        }
        if (PlaybackWriteHold.playing())
        {
            return kept == null ? null : kept.names;
        }
        List<String> names;
        try
        {
            names = subtitles(folder, true);
        }
        catch (Exception | LinkageError unreachable)
        {
            names = null;
        }
        if (LISTED.size() >= FOLDERS)
        {
            LISTED.clear();
        }
        LISTED.put(key, new Listing(names, SystemClock.elapsedRealtime() + (names == null ? QUIET_MS : KEPT_MS)));
        return names;
    }

    private static List<String> subtitles(Uri folder, boolean inside) throws Exception
    {
        List<MetaFile2> files = lister.list(folder);
        if (files == null)
        {
            return null;
        }
        List<String> names = new ArrayList<>();
        for (MetaFile2 file : files)
        {
            String name = file.getName();
            if (file.isDirectory())
            {
                if (inside && name.toLowerCase(Locale.ROOT).matches("subs?|subtitles?"))
                {
                    List<String> more = subtitles(file.getUri(), false);
                    names.addAll(more == null ? Collections.emptyList() : more);
                }
            }
            else if (name.matches(SubtitleDiscovery.SIDECAR))
            {
                names.add(name);
            }
        }
        return names;
    }

    /** For tests. */
    static synchronized void forget()
    {
        LISTED.clear();
    }
}
