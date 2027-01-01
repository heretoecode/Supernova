package com.archos.mediacenter.video.requests;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * #365: the room on the server that Radarr and Sonarr look after, as they report it, and how much each of their titles
 * takes there. Read only, and off the main thread.
 */
public final class ServerSpace
{
    public long total;
    public long free;
    /** "Radarr and Sonarr report it"; what couldn't be asked, when nothing could. */
    public String said = "";
    /** By {@link SeerrTitle}'s key: what it takes there. */
    private final Map<String, Long> titles = new HashMap<>();
    private final List<String> disks = new ArrayList<>();

    /** Null while neither is connected. */
    public static ServerSpace read(Context context)
    {
        ServerSpace space = new ServerSpace();
        List<String> answered = new ArrayList<>();
        String problem = null;
        for (MediaServer server : List.of(MediaServer.RADARR, MediaServer.SONARR))
        {
            if (!server.connected(context))
            {
                continue;
            }
            String wrong = space.ask(context, server);
            if (wrong == null)
            {
                answered.add(server.label);
            }
            problem = problem == null && wrong != null ? server.label + ": " + wrong : problem;
        }
        if (answered.isEmpty() && problem == null)
        {
            return null;
        }
        space.said = answered.isEmpty() ? problem
            : String.join(" and ", answered) + (answered.size() == 1 ? " reports it" : " report it");
        return space;
    }

    private String ask(Context context, MediaServer server)
    {
        ServerAnswer roots = ServerClient.get(context, server, "rootfolder");
        ServerAnswer space = roots.good() ? ServerClient.get(context, server, "diskspace") : roots;
        if (!space.good())
        {
            return space.problem;
        }
        for (int i = 0; i < roots.list().length(); i++)
        {
            JSONObject root = roots.list().optJSONObject(i);
            JSONObject disk = root == null ? null : disk(space.list(), root.optString("path"));
            if (disk != null)
            {
                add(disk);
            }
        }
        boolean films = server == MediaServer.RADARR;
        ServerAnswer all = ServerClient.get(context, server, films ? "movie" : "series");
        for (int i = 0; i < all.list().length(); i++)
        {
            JSONObject title = all.list().optJSONObject(i);
            long takes = title == null ? 0 : title.optLong("sizeOnDisk");
            JSONObject counted = title == null ? null : title.optJSONObject("statistics");
            takes = takes > 0 || counted == null ? takes : counted.optLong("sizeOnDisk");
            if (takes > 0 && title.optLong("tmdbId") > 0)
            {
                titles.put(key(films, title.optLong("tmdbId")), takes);
            }
        }
        return null;
    }

    /** Both servers' folders are usually on one disk, and it is counted once. */
    private void add(JSONObject disk)
    {
        String same = disk.optLong("totalSpace") + " " + disk.optLong("freeSpace") / 1_000_000_000L;
        if (disk.optLong("totalSpace") > 0 && !disks.contains(same))
        {
            disks.add(same);
            total += disk.optLong("totalSpace");
            free += disk.optLong("freeSpace");
        }
    }

    /** The disk a folder is on: the longest of their paths that it lies under. */
    static JSONObject disk(JSONArray disks, String folder)
    {
        JSONObject found = null;
        for (int i = 0; i < disks.length(); i++)
        {
            JSONObject disk = disks.optJSONObject(i);
            String path = disk == null ? null : disk.optString("path");
            if (path != null && under(folder, path)
                && (found == null || path.length() > found.optString("path").length()))
            {
                found = disk;
            }
        }
        return found;
    }

    private static boolean under(String folder, String path)
    {
        String end = path.endsWith("/") || path.endsWith("\\") ? "" : "/";
        return folder.equals(path) || folder.startsWith(path + end)
            || folder.startsWith(path + (end.isEmpty() ? "" : "\\"));
    }

    private static String key(boolean film, long tmdb)
    {
        return (film ? SeerrTitle.FILM : SeerrTitle.SHOW) + ":" + tmdb;
    }

    /** Whether the server has this title. */
    public boolean holds(boolean film, long tmdb)
    {
        return titles.containsKey(key(film, tmdb));
    }

    public long used()
    {
        return Math.max(0, total - free);
    }
}
