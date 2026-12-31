package com.archos.mediacenter.video.leanback.files;

import android.net.Uri;
import java.util.List;
import java.util.Locale;

/**
 * P2 (owner, 27 Nov 2026): re-adding or reconnecting the same server must re-link the library to it, never add copies.
 * The same server can be written several ways (sshj:// or sftp://, smbj:// or smb://, port 22 typed or left blank, a
 * trailing slash), and each spelling used to become a new library source whose files were added again. A connection
 * that names a place already in the library keeps the spelling the library already uses.
 */
final class ConnectionIdentity
{
    private ConnectionIdentity()
    {
    }

    /** The place this address names, written one way: scheme family, host, real port, folder. Pure, for tests. */
    static String key(Uri uri)
    {
        if (uri == null || uri.getScheme() == null)
            return "";
        String scheme = family(uri.getScheme().toLowerCase(Locale.ROOT));
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
        int port = uri.getPort();
        if (port == defaultPort(scheme))
            port = -1;
        String path = uri.getPath() == null ? "" : uri.getPath();
        while (path.endsWith("/"))
            path = path.substring(0, path.length() - 1);
        return scheme + "://" + host + (port < 0 ? "" : ":" + port) + path;
    }

    /** The server this address is on, whatever the folder: scheme family, host, real port. */
    static String server(Uri uri)
    {
        return uri == null || !uri.isHierarchical() ? "" : key(uri.buildUpon().path("").build());
    }

    /** The library's own spelling of this place when it already has one, else the address as built. */
    static Uri preferExisting(List<Uri> inLibrary, Uri built)
    {
        String wanted = key(built);
        if (inLibrary != null)
            for (Uri existing : inLibrary)
                if (existing != null && key(existing).equals(wanted))
                    return existing;
        return built;
    }

    private static String family(String scheme)
    {
        switch (scheme)
        {
            case "sshj":
                return "sftp";
            case "smbj":
                return "smb";
            default:
                return scheme;
        }
    }

    private static int defaultPort(String family)
    {
        switch (family)
        {
            case "sftp":
                return 22;
            case "smb":
                return 445;
            // FTPS starts as FTP and then encrypts (AUTH TLS), on the same port.
            case "ftp":
            case "ftps":
                return 21;
            case "webdav":
                return 80;
            case "webdavs":
                return 443;
            default:
                return -1;
        }
    }
}
