package com.archos.mediacenter.video.leanback.files;

import android.net.Uri;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Seedbox titles found again (owner, 4 Dec 2026; BRIEF_0158_D §1, P56, P61, RULES §24 "Supernova fixes itself"). One
 * connection held two folder records: one with the titles, one empty, and older titles stored under the empty one, so
 * they opened to a black screen. For each connection, a title stored under a folder that is now empty or gone is
 * looked for in the connection's other folders (the same path inside the folder first, else the same name and size,
 * found once only) and relinked, keeping its history and match. Only if it is nowhere does it go to Missing files.
 * Then an empty folder record that no title is stored under, and that another folder of the same connection now
 * supersedes, is tidied away. A folder the owner added that is empty but not superseded is kept. Pure, for tests.
 */
public final class FolderRelink
{
    /** One library row: its id, stored address and size. */
    public record Stored(long id, String path, long size)
    {
    }

    /** One file a folder listing found. */
    public record Found(Uri uri, long size)
    {
    }

    /** A move: a stored row, the folder it was under (null when under none), the folder and file it moves to. */
    public record Move(Stored row, Uri from, Uri to, Uri file)
    {
    }

    /** What the sweep will do for one connection. */
    public static final class Plan
    {
        public final List<Move> moves = new ArrayList<>();
        public final List<Stored> missing = new ArrayList<>();
        public final List<Uri> tidy = new ArrayList<>();
        /** Rows already in the library at the address a move would take: the move must merge them. */
        public final Map<Long, Long> duplicates = new HashMap<>();
        /** R14/P95: titles found at their own stored address: any "missing" mark left on them is stale. */
        public final List<Long> present = new ArrayList<>();
    }

    private FolderRelink()
    {
    }

    /** The server and login a place belongs to, however it is spelt (sshj or sftp, port 22 or none). */
    static String connection(Uri place)
    {
        if (place == null || place.getScheme() == null)
            return "";
        Uri top = place.buildUpon().path("/").build();
        String user = place.getUserInfo() == null ? "" : place.getUserInfo().split(":", 2)[0];
        return user.toLowerCase(Locale.ROOT) + "@" + ConnectionIdentity.key(top);
    }

    /** The library's places grouped by connection, network ones only, in their order. */
    public static Map<String, List<Uri>> byConnection(List<Uri> places)
    {
        Map<String, List<Uri>> groups = new LinkedHashMap<>();
        for (Uri place : places)
        {
            if (place == null || place.getScheme() == null || "file".equals(place.getScheme()))
                continue;
            String key = connection(place);
            List<Uri> group = groups.computeIfAbsent(key, k -> new ArrayList<>());
            boolean known = false;
            for (Uri already : group)
                known |= ConnectionIdentity.key(already).equals(ConnectionIdentity.key(place));
            if (!known)
                group.add(place);
        }
        return groups;
    }

    /** The part of a file's address below a folder ("/Show/S01E01.mkv"), or null when the file isn't under it. */
    static String inside(Uri folder, String file)
    {
        String root = ConnectionIdentity.key(folder);
        String key = ConnectionIdentity.key(Uri.parse(file));
        if (root.isEmpty() || !key.startsWith(root + "/"))
            return null;
        return key.substring(root.length());
    }

    /**
     * Plans one connection. {@code listings} holds every file found under each folder (null for a folder that couldn't
     * be listed); {@code rows} is the library. A connection none of whose folders answered is left alone: nothing is
     * moved, marked or tidied while it can't be reached.
     */
    public static Plan plan(List<Uri> folders, Map<Uri, List<Found>> listings, List<Stored> rows)
    {
        return plan(folders, listings, rows, java.util.Collections.emptySet());
    }

    /**
     * R14 (0.158.20): as above, and {@code incomplete} names folders whose listing stopped short (too many files):
     * while any folder holding titles is incomplete, a title not found is not yet counted missing, because it was not
     * looked for everywhere. A folder record inside another of the same connection is merged into the outer one (it
     * is tidied: the outer already covers it). An empty or gone record (or one with no videos, R14) that no title is
     * stored under is tidied once another folder of the connection holds videos.
     */
    public static Plan plan(List<Uri> folders, Map<Uri, List<Found>> listings, List<Stored> rows,
                            java.util.Set<Uri> incomplete)
    {
        Plan plan = new Plan();
        List<Uri> holding = new ArrayList<>();
        List<Uri> emptyOrGone = new ArrayList<>();
        for (Uri folder : folders)
        {
            List<Found> listed = listings.get(folder);
            // R14 (0.158.21 report): the seedbox's second "media" folder answered with files but no videos, so it
            // counted as holding and was never tidied. A folder holds titles only if it holds videos.
            if (listed != null && holdsVideos(listed))
                holding.add(folder);
            else
                emptyOrGone.add(folder);
        }
        if (holding.isEmpty())
            return plan;
        String server = connection(folders.get(0));
        Map<String, Long> stored = new HashMap<>();
        for (Stored row : rows)
            stored.put(ConnectionIdentity.key(Uri.parse(row.path)), row.id);
        Map<String, Found> byKey = new HashMap<>();
        Map<String, List<Found>> byName = new HashMap<>();
        Map<String, List<Found>> byNameOnly = new HashMap<>();
        boolean lookedEverywhere = true;
        for (Uri folder : holding)
        {
            lookedEverywhere &= !incomplete.contains(folder);
            for (Found found : listings.get(folder))
            {
                byKey.put(ConnectionIdentity.key(found.uri), found);
                byName.computeIfAbsent(nameAndSize(found.uri.getLastPathSegment(), found.size),
                                       k -> new ArrayList<>()).add(found);
                byNameOnly.computeIfAbsent(nameOnly(found.uri.getLastPathSegment()), k -> new ArrayList<>())
                    .add(found);
            }
        }
        Map<Uri, Integer> leftUnder = new HashMap<>();
        for (Stored row : rows)
        {
            Uri file = Uri.parse(row.path);
            if (!server.equals(connection(file)))
                continue;
            Uri under = folderOf(folders, row.path);
            if (byKey.containsKey(ConnectionIdentity.key(file)))
                plan.present.add(row.id);
            if (under != null && holding.contains(under))
                continue;
            Found target = null;
            if (under != null)
            {
                String inner = inside(under, row.path);
                for (Uri other : holding)
                {
                    Found same = byKey.get(ConnectionIdentity.key(other) + inner);
                    if (same != null && (row.size < 0 || same.size < 0 || same.size == row.size))
                    {
                        target = same;
                        break;
                    }
                }
            }
            if (target == null)
            {
                List<Found> named = byName.get(nameAndSize(file.getLastPathSegment(), row.size));
                if (named != null && named.size() == 1)
                    target = named.get(0);
            }
            if (target == null)
            {
                // R14: a release name is unique on a seedbox; a stored size that is unknown or out of date
                // must not stop the title being found (182 counted missing that play).
                List<Found> named = byNameOnly.get(nameOnly(file.getLastPathSegment()));
                if (named != null && named.size() == 1)
                    target = named.get(0);
            }
            if (target == null)
            {
                if (lookedEverywhere)
                    plan.missing.add(row);
                if (under != null)
                    leftUnder.merge(under, 1, Integer::sum);
                continue;
            }
            Uri to = folderOf(holding, target.uri.toString());
            plan.moves.add(new Move(row, under, to, target.uri));
            Long already = stored.get(ConnectionIdentity.key(target.uri));
            if (already != null && already != row.id)
                plan.duplicates.put(row.id, already);
        }
        // R14: a record inside another record of this connection is merged into the outer one (titles under it
        // are under the outer too); the outer must have answered.
        for (Uri folder : folders)
            for (Uri outer : folders)
                if (outer != folder && holding.contains(outer) && !plan.tidy.contains(outer)
                    && inside(outer, folder.toString()) != null && !plan.tidy.contains(folder))
                    plan.tidy.add(folder);
        // An empty or gone record that no title is stored under is tidied (another folder of the connection holds
        // files: the early return above). One that still holds titles not found is kept.
        for (Uri folder : emptyOrGone)
        {
            if (plan.tidy.contains(folder))
                continue;
            // One that couldn't be listed just now is tidied only if no title was stored under it at all (a
            // moment's failure never removes a folder that held titles); an empty one once its titles have moved.
            boolean answered = listings.get(folder) != null;
            boolean holdsTitles = leftUnder.containsKey(folder);
            for (Stored row : rows)
                holdsTitles |= folder.equals(folderOf(folders, row.path)) && (!answered || !moved(plan, row));
            if (!holdsTitles)
                plan.tidy.add(folder);
        }
        return plan;
    }

    /**
     * When the address a title moves to is already in the library as a second row (the newer folder's scan added it),
     * the stored title keeps its place, history and match unless the second row was played more recently; the other
     * row goes. True: keep the stored title.
     */
    public static boolean keepStored(long storedLastPlayed, long duplicateLastPlayed)
    {
        return duplicateLastPlayed <= storedLastPlayed;
    }

    static boolean holdsVideos(List<Found> listed)
    {
        for (Found found : listed)
        {
            String name = found.uri.getLastPathSegment();
            if (name != null && FolderBrowser.videoName(name))
                return true;
        }
        return false;
    }

    private static boolean moved(Plan plan, Stored row)
    {
        for (Move move : plan.moves)
            if (move.row.id == row.id)
                return true;
        return false;
    }

    /** The deepest of these folders that holds this file, or null. */
    static Uri folderOf(List<Uri> folders, String file)
    {
        Uri best = null;
        int depth = -1;
        for (Uri folder : folders)
        {
            if (inside(folder, file) != null && ConnectionIdentity.key(folder).length() > depth)
            {
                best = folder;
                depth = ConnectionIdentity.key(folder).length();
            }
        }
        return best;
    }

    private static String nameOnly(String name)
    {
        return name == null ? "" : name.toLowerCase(Locale.ROOT);
    }

    private static String nameAndSize(String name, long size)
    {
        return (name == null ? "" : name) + "|" + size;
    }

    /** Library Care's line, once: "Seedbox: an empty folder was tidied up · 23 titles found again". */
    public static String careLine(String connectionName, int tidied, int found)
    {
        List<String> parts = new ArrayList<>();
        if (tidied == 1)
            parts.add("an empty folder was tidied up");
        else if (tidied > 1)
            parts.add(tidied + " empty folders were tidied up");
        if (found == 1)
            parts.add("1 title found again");
        else if (found > 1)
            parts.add(found + " titles found again");
        if (parts.isEmpty())
            return null;
        String text = String.join(" · ", parts);
        String name = connectionName == null || connectionName.isEmpty() ? "" : connectionName + ": ";
        return name + text;
    }
}
