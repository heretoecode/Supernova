package com.archos.mediacenter.video.leanback.files;

import android.net.Uri;
import android.os.StatFs;

import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.adapter.object.Box;
import com.archos.mediacenter.video.leanback.adapter.object.Shortcut;

import java.util.ArrayList;
import java.util.List;

/** Turns the old Files page's lists (storage boxes, indexed connections, library media) into the new page's rows. */
public final class FilesPageData
{
    private FilesPageData()
    {
    }

    /** R274: the last reading of the drives; Files draws from it at once while a new one is made. */
    private static volatile List<FilesPage.Device> lastDevices;

    /**
     * R274 (19 Dec report): reading each drive's space held Files up for as long as half a second. The page gets the
     * last reading now (the first time, the drives without their space) and {@code fresh} the new one when it's made.
     */
    public static List<FilesPage.Device> devicesNow(List<Box> boxes, List<Base> media,
                                                    java.util.function.Consumer<List<FilesPage.Device>> fresh)
    {
        List<Box> drives = new ArrayList<>(boxes);
        List<Base> library = new ArrayList<>(media);
        com.archos.mediacenter.video.data.BackgroundWork.read(() -> devices(drives, library), read -> {
            lastDevices = read;
            fresh.accept(read);
        });
        List<FilesPage.Device> plain = devices(boxes, null);
        List<FilesPage.Device> kept = lastDevices;
        List<FilesPage.Device> shown = new ArrayList<>();
        for (FilesPage.Device drive : plain)
        {
            FilesPage.Device before = null;
            for (int i = 0; kept != null && before == null && i < kept.size(); i++)
            {
                if (java.util.Objects.equals(kept.get(i).path, drive.path))
                {
                    before = kept.get(i);
                }
            }
            shown.add(before == null ? drive : before);
        }
        return shown;
    }

    /** The drives; with no {@code media}, only their names (nothing is read from the drives themselves). */
    public static List<FilesPage.Device> devices(List<Box> boxes, List<Base> media)
    {
        List<FilesPage.Device> devices = new ArrayList<>();
        for (Box box : boxes)
        {
            Box.ID id = box.getBoxId();
            if (id != Box.ID.FOLDERS && id != Box.ID.USB && id != Box.ID.SDCARD && id != Box.ID.OTHER)
            {
                continue;
            }
            String path = box.getPath();
            if ((path == null || path.isEmpty()) && id == Box.ID.FOLDERS)
            {
                // Internal storage has no path on its box: its space is the device's shared storage (F14).
                path = android.os.Environment.getExternalStorageDirectory().getPath();
            }
            long free = 0;
            long total = 0;
            try
            {
                if (path != null && media != null)
                {
                    StatFs stats = new StatFs(path);
                    free = stats.getAvailableBytes();
                    total = stats.getTotalBytes();
                }
            }
            catch (IllegalArgumentException unreadable)
            {
                // A drive that was just removed: shown without its space rather than not at all.
            }
            boolean removable = id != Box.ID.FOLDERS;
            // The tab is already This Device, so its row is Internal storage (F19).
            // P115 (owner, 10 Dec): "<label> · <model>", the kind on the second line only; Internal storage's
            // second line starts "This device".
            String name = id == Box.ID.FOLDERS ? "Internal storage" : DeviceLine.driveName(box.getName());
            String kind = id == Box.ID.USB ? "USB drive" : id == Box.ID.SDCARD ? "Memory card"
                : id == Box.ID.FOLDERS ? "This device" : "";
            devices.add(new FilesPage.Device(name, kind, removable, media == null ? 0 : countUnder(media, path), free, total, path));
        }
        devices.sort(DeviceLine.ORDER);
        return devices;
    }

    public static final String NAMES = "files_connection_names";

    /** The name given on the connection form (F52: suggested from the address, changeable with Edit). */
    public static void rename(android.content.Context context, Uri root, String name)
    {
        // M6 (owner, 26 Nov): the name belongs to the server, whatever folder the form saved, so every place that
        // names the connection (Connections, Library Care, scans, Missing files) finds the new name at once.
        context.getSharedPreferences(NAMES, android.content.Context.MODE_PRIVATE).edit()
            .putString(serverNameKey(root), name).putString(nameKey(root), name).apply();
    }

    /** The name given to the server a file or folder lives on, or null when none was given. */
    public static String givenName(android.content.Context context, Uri anywhere)
    {
        if (anywhere == null)
        {
            return null;
        }
        android.content.SharedPreferences names =
            context.getSharedPreferences(NAMES, android.content.Context.MODE_PRIVATE);
        String name = names.getString(serverNameKey(anywhere), null);
        return name != null ? name : names.getString(nameKey(anywhere), null);
    }

    /** One key per server: the kind of connection (smbj and smb alike), host and port; never a login. */
    static String serverNameKey(Uri uri)
    {
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(java.util.Locale.ROOT);
        String family = scheme.startsWith("smb") ? "smb" : scheme.equals("sshj") ? "sftp"
            : scheme.startsWith("webdav") ? "webdav" : scheme.startsWith("ftp") ? "ftp" : scheme;
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(java.util.Locale.ROOT);
        return "server:" + Integer.toHexString((family + "://" + host + ":" + uri.getPort()).hashCode());
    }

    /** No address (which may carry a login) is stored as a key: only a short hash of it. */
    private static String nameKey(Uri root)
    {
        return Integer.toHexString(root.buildUpon().clearQuery().build().toString().hashCode());
    }

    /** Your connections with the names given on the form and the login's user name (F38). */
    public static List<FilesPage.Connection> connections(android.content.Context context, List<Shortcut> shortcuts,
                                                         List<Base> media)
    {
        List<FilesPage.Connection> plain = connections(shortcuts, media);
        List<FilesPage.Connection> named = new ArrayList<>();
        android.content.SharedPreferences names =
            context.getSharedPreferences(NAMES, android.content.Context.MODE_PRIVATE);
        for (FilesPage.Connection connection : plain)
        {
            String name = connection.name;
            String account = "";
            if (connection.root != null)
            {
                String given = givenName(context, connection.root);
                name = given != null ? given : name;
                account = account(connection.root);
            }
            named.add(new FilesPage.Connection(name, connection.root, connection.reachable, connection.videos,
                                               connection.lastSeenMs, account));
        }
        return named;
    }

    private static String account(Uri root)
    {
        try
        {
            com.archos.filecorelibrary.samba.NetworkCredentialsDatabase.Credential credential =
                com.archos.filecorelibrary.samba.NetworkCredentialsDatabase.getInstance().getCredential(
                    root.toString());
            String user = credential == null ? "" : credential.getUsername();
            return user == null || "anonymous".equals(user) ? "" : user;
        }
        catch (RuntimeException unavailable)
        {
            return "";
        }
    }

    public static List<FilesPage.Connection> connections(List<Shortcut> shortcuts, List<Base> media)
    {
        List<FilesPage.Connection> connections = new ArrayList<>();
        for (Shortcut shortcut : shortcuts)
        {
            Uri root = shortcut.getUri();
            String name = shortcut.getName() == null || shortcut.getName().isEmpty()
                ? (root == null ? "Connection" : root.getHost())
                : shortcut.getName();
            long videos = root == null ? 0 : countUnder(media, root.toString());
            connections.add(new FilesPage.Connection(name, root, null, videos, 0));
        }
        return connections;
    }

    public static List<FilesPage.Source> sources(List<FilesPage.Device> devices, List<Shortcut> shortcuts)
    {
        List<FilesPage.Source> sources = new ArrayList<>();
        if (!devices.isEmpty())
        {
            sources.add(new FilesPage.Source("This device", Uri.parse("file:///"), true));
        }
        // One button per server (F52), named by the connection's name, so two WebDAV servers stay apart.
        java.util.LinkedHashMap<String, List<Uri>> servers = new java.util.LinkedHashMap<>();
        java.util.Map<String, String> names = new java.util.HashMap<>();
        for (Shortcut shortcut : shortcuts)
        {
            if (shortcut.getUri() != null)
            {
                String name = shortcut.getName() == null || shortcut.getName().isEmpty()
                    ? shortcut.getUri().getHost()
                    : shortcut.getName();
                String key = serverKey(shortcut.getUri(), shortcut.getUri().getUserInfo());
                servers.computeIfAbsent(key, k -> new ArrayList<>()).add(shortcut.getUri());
                names.putIfAbsent(key, name);
            }
        }
        for (java.util.Map.Entry<String, List<Uri>> server : servers.entrySet())
        {
            sources.add(new FilesPage.Source(names.get(server.getKey()), server.getValue().get(0), false,
                                             server.getValue()));
        }
        return sources;
    }

    /** The server and login a folder belongs to (F52): scheme, host, port and user name. */
    static String serverKey(Uri root, String account)
    {
        if (root == null)
        {
            return "";
        }
        return root.getScheme() + "://" + (account == null ? "" : account) + "@" + root.getHost() + ":" + root.getPort();
    }

    /** "Films" from webdavs://webdav.put.io/Films/ ; the server's name for its top folder. */
    public static String folderName(Uri root)
    {
        java.util.List<String> parts = root.getPathSegments();
        return parts == null || parts.isEmpty() ? root.getHost() : parts.get(parts.size() - 1);
    }

    /** "Films, TV". */
    public static String folderNames(java.util.List<Uri> folders)
    {
        java.util.List<String> names = new ArrayList<>();
        for (Uri folder : folders)
        {
            names.add(folderName(folder));
        }
        return android.text.TextUtils.join(", ", names);
    }

    /**
     * One connection per server and login (F52, approved 17 Nov): the folders chosen are part of it. Named by the
     * first folder's given name; reachable if any folder answered; videos add up.
     */
    public static List<FilesPage.Connection> byServer(List<FilesPage.Connection> connections)
    {
        java.util.LinkedHashMap<String, List<FilesPage.Connection>> groups = new java.util.LinkedHashMap<>();
        for (FilesPage.Connection connection : connections)
        {
            String key = connection.root == null ? "#" + groups.size() : serverKey(connection.root,
                                                                                   connection.account);
            groups.computeIfAbsent(key, k -> new ArrayList<>()).add(connection);
        }
        List<FilesPage.Connection> result = new ArrayList<>();
        for (List<FilesPage.Connection> members : groups.values())
        {
            FilesPage.Connection first = members.get(0);
            List<Uri> folders = new ArrayList<>();
            long videos = 0;
            long seen = 0;
            Boolean reachable = Boolean.FALSE;
            java.util.Set<String> places = new java.util.HashSet<>();
            java.util.Map<String, Long> perFolder = new java.util.HashMap<>();
            for (FilesPage.Connection member : members)
            {
                // R14/P94: one place spelt two ways is one folder ("SFTP · media", never "media, media").
                for (Uri folder : member.folders)
                    if (folder == null || places.add(ConnectionIdentity.key(folder)))
                        folders.add(folder);
                // P94 Top Folders: each folder's own count (a member holds one folder).
                for (Uri folder : member.folders)
                    if (folder != null)
                        perFolder.merge(ConnectionIdentity.key(folder), Math.max(0, member.videosIn(folder)),
                                        Long::sum);
                videos += Math.max(0, member.videos);
                seen = Math.max(seen, member.lastSeenMs);
                if (Boolean.TRUE.equals(member.reachable))
                {
                    reachable = Boolean.TRUE;
                }
                else if (member.reachable == null && !Boolean.TRUE.equals(reachable))
                {
                    reachable = null;
                }
            }
            result.add(new FilesPage.Connection(first.name, first.root, reachable, videos, seen, first.account,
                                                folders, perFolder));
        }
        return result;
    }

    /** Worker thread only: how many files MediaLib recorded as unreadable. */
    public static int unreadable(android.content.Context context)
    {
        try (com.archos.mediaprovider.video.LibraryHealthEvidence store =
                 new com.archos.mediaprovider.video.LibraryHealthEvidence(context);
             android.database.Cursor rows = store.getReadableDatabase().rawQuery(
                 "SELECT COUNT(*) FROM evidence WHERE kind=?", new String[] {"COULD_NOT_READ"}))
        {
            return rows.moveToFirst() ? rows.getInt(0) : 0;
        }
        catch (RuntimeException unavailable)
        {
            return 0;
        }
    }

    /** New devices from the network search (mock-up network-files-tabs/05, "Found on your network"). */
    public static List<FilesPage.Found> found(com.archos.mediacenter.video.connections.NetworkDeviceDiscovery.Snapshot
                                                  snapshot)
    {
        List<FilesPage.Found> found = new ArrayList<>();
        if (snapshot == null)
        {
            return found;
        }
        for (com.archos.mediacenter.video.connections.NetworkDeviceDiscovery.Row row : snapshot.devices())
        {
            if (row.membership() != com.archos.mediacenter.video.connections.NetworkDeviceDiscovery.Membership.NEW)
            {
                continue;
            }
            // P114 (approved 7 Dec, network-names/01): the plain name, then the kind, model and address.
            boolean smb = row.kind() == com.archos.mediacenter.video.connections.NetworkDeviceDiscovery.Kind.SMB_SERVER;
            DeviceNames.Shown shown = DeviceNames.shown(row.name(), smb, row.uri());
            found.add(new FilesPage.Found(shown.name(), shown.line(), row.uri(), shown.icon(), row.name()));
        }
        return found;
    }

    public static int videoCount(List<Base> media)
    {
        int count = 0;
        for (Base item : media)
        {
            if (item instanceof Video)
            {
                count++;
            }
        }
        return count;
    }

    static long countUnder(List<Base> media, String root)
    {
        if (root == null || root.isEmpty())
        {
            return 0;
        }
        boolean here = root.startsWith("file:");
        long count = 0;
        for (Base item : media)
        {
            if (!(item instanceof Video))
            {
                continue;
            }
            Video video = (Video) item;
            String path = video.getFilePath();
            // Check 4 (speed): an address is as it is written; only a plain path has another form, "file:///…", and
            // that can only be in a folder written the same way, never in a connection's.
            boolean address = path != null && path.contains("://");
            Uri uri = address || !here ? null : video.getFileUri();
            if (path != null && path.startsWith(root) || uri != null && uri.toString().startsWith(root))
            {
                count++;
            }
        }
        return count;
    }

    /** Turned off in Files (FL3): the connection stays listed, and Supernova doesn't look in it. */
    static boolean switchedOff(android.content.Context context, Uri root)
    {
        return off(context).contains(com.archos.mediaprovider.video.SupernovaLibraryPolicy.canonical(root));
    }

    private static java.util.Set<String> off(android.content.Context context)
    {
        return new java.util.HashSet<>(androidx.preference.PreferenceManager.getDefaultSharedPreferences(context)
            .getStringSet(com.archos.mediaprovider.video.SupernovaLibraryPolicy.CONNECTIONS_OFF,
                          java.util.Collections.emptySet()));
    }

    /**
     * Turns these folders off, or on again; false when they already were. All of a connection's folders go together
     * (0.162.1: only the first of them did, so the others' titles stayed).
     */
    static boolean switchOff(android.content.Context context, java.util.Collection<Uri> folders, boolean off)
    {
        java.util.Set<String> now = off(context);
        boolean changed = false;
        for (Uri folder : folders)
        {
            String key = com.archos.mediaprovider.video.SupernovaLibraryPolicy.canonical(folder);
            changed |= off ? now.add(key) : now.remove(key);
        }
        if (changed)
        {
            androidx.preference.PreferenceManager.getDefaultSharedPreferences(context).edit()
                .putStringSet(com.archos.mediaprovider.video.SupernovaLibraryPolicy.CONNECTIONS_OFF, now).apply();
        }
        return changed;
    }
}
