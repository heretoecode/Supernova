package com.archos.mediacenter.video.leanback.files;

import android.net.Uri;
import android.text.TextUtils;
import android.widget.LinearLayout;

import com.archos.mediacenter.video.browser.Delete;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Files › Your Library › By Source (FILES.md; network-stats-v1/tv/01): the videos on this device, on each drive and on
 * each connection, by the names Files gives them everywhere else, then by connection type. Read only.
 */
final class SourceRows
{
    static final String NOTE = "The videos in your library on each source, not the space left on it.";

    /** One source: its row's words and its videos. */
    static final class Source
    {
        final String icon;
        final String name;
        final String second;
        final String kind;
        long videos;
        long bytes;

        Source(String icon, String name, String second, String kind)
        {
            this.icon = icon;
            this.name = name;
            this.second = second;
            this.kind = kind;
        }
    }

    private static final String HERE = "here";
    private final Map<String, Source> sources = new LinkedHashMap<>();
    private final Map<String, String> drives = new LinkedHashMap<>();
    /** The source of each folder met so far: a library has many files to a folder, and each is asked about once. */
    private final Map<String, Source> folders = new HashMap<>();

    /** The sources in their order: this device, the drives, then the connections as the Connections tab lists them. */
    SourceRows(List<FilesPage.Device> devices, List<FilesPage.Connection> connections)
    {
        sources.put(HERE, new Source("tv", "Internal storage", "This device", "This device"));
        for (FilesPage.Device device : devices)
        {
            if (device.removable && device.path != null)
            {
                drives.put(device.path, device.name);
                sources.put(device.path, new Source("usbdrive", device.name, "USB drive", "USB"));
            }
        }
        for (FilesPage.Connection connection : connections)
        {
            String place = Diagnostics.placeOf(connection.root);
            if (!place.isEmpty())
            {
                String kind = ConnectionLine.kind(connection.root.getScheme());
                int folders = connection.folders.size();
                sources.putIfAbsent(place, new Source(FilesPage.connectionIcon(kind), connection.name,
                                                      folders > 1 ? kind + " · " + folders + " folders" : kind, kind));
            }
        }
    }

    void add(Uri file, long bytes)
    {
        String address = String.valueOf(file);
        Source source = folders.computeIfAbsent(address.substring(0, address.lastIndexOf('/') + 1), k -> source(file));
        source.videos++;
        source.bytes += Math.max(0, bytes);
    }

    private Source source(Uri file)
    {
        String kind = FilesPage.sourceKind(file);
        if (kind.equals("This device"))
        {
            return sources.get(HERE);
        }
        if (kind.equals("USB"))
        {
            String path = String.valueOf(file.getPath());
            for (String drive : drives.keySet())
            {
                if (path.startsWith(drive + "/"))
                {
                    return sources.get(drive);
                }
            }
            return sources.computeIfAbsent("away", k -> new Source("usbdrive", "USB drive", "Not plugged in", "USB"));
        }
        String place = Diagnostics.placeOf(file);
        String key = place.isEmpty() ? kind + " " + file.getHost() : place;
        return sources.computeIfAbsent(key, k -> new Source(FilesPage.connectionIcon(kind), Delete.serverName(file),
                                                            kind, kind));
    }

    /** The sources that hold videos. */
    List<Source> held()
    {
        List<Source> held = new ArrayList<>();
        for (Source source : sources.values())
        {
            if (source.videos > 0)
            {
                held.add(source);
            }
        }
        return held;
    }

    /** "SMB 0.8 TB · USB 2.1 TB". */
    String byType(FileRows rows)
    {
        Map<String, Long> kinds = new TreeMap<>();
        for (Source source : held())
        {
            kinds.merge(source.kind, source.bytes, Long::sum);
        }
        List<String> parts = new ArrayList<>();
        for (Map.Entry<String, Long> kind : kinds.entrySet())
        {
            parts.add(kind.getKey() + " " + rows.size(kind.getValue()));
        }
        return TextUtils.join(" · ", parts);
    }

    /** Draws the section, or nothing when the library is empty. */
    static void draw(FileRows rows, LinearLayout column, List<FilesPage.Device> devices,
                     List<FilesPage.Connection> connections)
    {
        PreviewLibraryLoader.Snapshot snapshot = PreviewLibraryLoader.memoryCache();
        if (snapshot == null)
        {
            return;
        }
        SourceRows sources = new SourceRows(devices, connections);
        for (List<PreviewLibraryLoader.Entry> entries : List.of(snapshot.movies, snapshot.episodes))
        {
            for (PreviewLibraryLoader.Entry entry : entries)
            {
                if (entry.media instanceof Video)
                {
                    sources.add(((Video) entry.media).getFileUri(), ((Video) entry.media).getSize());
                }
            }
        }
        List<Source> held = sources.held();
        if (held.isEmpty())
        {
            return;
        }
        rows.heading(column, "By Source", "storage", true);
        rows.note(column, NOTE);
        for (Source source : held)
        {
            rows.statRow(column, source.icon, source.name, source.second, rows.size(source.bytes),
                         FilesPage.count(source.videos, "video"), false);
        }
        rows.statRow(column, "layers", "By connection type", sources.byType(rows), "", false);
    }
}
