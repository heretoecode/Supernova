package com.archos.mediacenter.video.diagnostics;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 0.160.4 items 4 and 5: "SMB 1", "Drive 2": the same number for the same connection or drive in every report, and
 * nothing in the report that says which server or drive it is. What is kept to do that is a salted fingerprint.
 */
final class PlaceNumbers
{
    private static final String FILE = "diagnostic_places";
    private static final String SALT = "salt";
    private final SharedPreferences kept;
    private final Map<String, String> known = new ConcurrentHashMap<>();

    PlaceNumbers(Context context)
    {
        kept = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** The place's name in the report, or "" when there is nothing to tell places apart by. */
    String name(Uri uri)
    {
        if (uri == null)
            return "";
        String scheme = uri.getScheme() == null ? "file" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (scheme.equals("file"))
            return drive(uri.getPath());
        String host = uri.getHost();
        String kind = kind(scheme);
        if (kind.isEmpty() || host == null || host.isEmpty())
            return "";
        int port = uri.getPort();
        return number(kind, host.toLowerCase(Locale.ROOT) + ":" + port);
    }

    private String drive(String path)
    {
        String volume = volume(path);
        if (volume.isEmpty())
            return "Internal storage";
        return number("Drive", volume);
    }

    /** The name of the mounted drive a file is on ("1234-ABCD"), or "" for the box's own storage. */
    static String volume(String path)
    {
        if (path == null || !path.startsWith("/storage/"))
            return "";
        String rest = path.substring("/storage/".length());
        int end = rest.indexOf('/');
        String volume = end < 0 ? rest : rest.substring(0, end);
        return volume.equals("emulated") || volume.equals("self") ? "" : volume;
    }

    static String kind(String scheme)
    {
        switch (scheme)
        {
            case "smb":
            case "smbj":
                return "SMB";
            case "sftp":
            case "sshj":
                return "SFTP";
            case "webdav":
            case "webdavs":
            case "dav":
            case "davs":
                return "WebDAV";
            case "ftp":
            case "ftps":
                return "FTP";
            case "upnp":
                return "UPnP";
            case "http":
            case "https":
                return "Web";
            default:
                return "";
        }
    }

    private String number(String kind, String identity)
    {
        return known.computeIfAbsent(kind + "|" + identity, key -> kind + " " + numbered(kind, key));
    }

    private synchronized int numbered(String kind, String key)
    {
        String fingerprint = kind + "." + fingerprint(key);
        int number = kept.getInt(fingerprint, 0);
        if (number > 0)
            return number;
        number = kept.getInt(kind, 0) + 1;
        kept.edit().putInt(kind, number).putInt(fingerprint, number).apply();
        return number;
    }

    private String fingerprint(String key)
    {
        String salt = kept.getString(SALT, "");
        if (salt.isEmpty())
        {
            salt = UUID.randomUUID().toString();
            kept.edit().putString(SALT, salt).apply();
        }
        try
        {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest((salt + key).getBytes(StandardCharsets.UTF_8));
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < 8; i++)
                text.append(String.format(Locale.ROOT, "%02x", hash[i]));
            return text.toString();
        }
        catch (NoSuchAlgorithmException impossible)
        {
            throw new IllegalStateException(impossible);
        }
    }

    /** How Android has each drive now ("mounted", "mounted_ro", "unmountable" …), by its name in the report. */
    Map<String, String> drives(Context context)
    {
        Map<String, String> states = new TreeMap<>();
        StorageManager storage = (StorageManager) context.getSystemService(Context.STORAGE_SERVICE);
        if (storage == null || android.os.Build.VERSION.SDK_INT < 24)
            return states;
        for (StorageVolume volume : storage.getStorageVolumes())
        {
            if (volume.isPrimary())
                continue;
            String uuid = volume.getUuid();
            File folder = android.os.Build.VERSION.SDK_INT >= 30 ? volume.getDirectory() : null;
            String identity = folder != null ? folder.getName() : uuid;
            if (identity != null && !identity.isEmpty())
                states.put(number("Drive", identity), volume.getState());
        }
        return states;
    }
}
