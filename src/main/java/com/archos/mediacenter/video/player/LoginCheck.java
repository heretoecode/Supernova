package com.archos.mediacenter.video.player;

import android.content.Context;
import android.net.Uri;

import com.archos.filecorelibrary.samba.NetworkCredentialsDatabase;

import java.util.Locale;

/**
 * R212 (owner, 17 Dec 2026): a network video whose connection has no saved login can't be opened, and before 0.159.2
 * the player blamed the file ("isn't where the library expects it"). After a fresh install, or once 0.159.1 dropped
 * NOVA's old scrambled passwords, every connection needs its login again: the player now says "Log in again to
 * <connection>" with a button to the connection's login. A connection saved on the form always has a login row, a
 * guest one included (an empty or "anonymous" user), so "no row at all" means the login is missing.
 */
public final class LoginCheck
{
    private LoginCheck()
    {
    }

    /** True for the kinds of connection that keep a login on the form: SMB, FTP, SFTP and WebDAV. */
    public static boolean asksLogin(Uri uri)
    {
        if (uri == null || uri.getScheme() == null)
            return false;
        String scheme = uri.getScheme().toLowerCase(Locale.ROOT);
        return scheme.startsWith("smb") || scheme.startsWith("ftp") || scheme.equals("sftp")
               || scheme.equals("sshj") || scheme.startsWith("webdav");
    }

    /** True when this address needs a login and none is saved for it. Pure, for tests. */
    public static boolean missing(Uri uri, NetworkCredentialsDatabase.Credential saved)
    {
        return asksLogin(uri) && saved == null;
    }

    /** "Log in again to Seedbox". */
    public static String words(String connection)
    {
        String name = connection == null || connection.trim().isEmpty() ? "the server" : connection.trim();
        return "Log in again to " + name;
    }

    /**
     * Whether the login for this address is missing, read from the saved logins. Off the main thread: the saved
     * logins may still be loading. False when they can't be read (the old message then stands).
     */
    static boolean missingNow(Context context, Uri uri)
    {
        if (!asksLogin(uri))
            return false;
        try
        {
            com.archos.filecorelibrary.NetworkInitialization.awaitReady(context.getApplicationContext());
            return missing(uri, NetworkCredentialsDatabase.getInstance().getCredential(uri.toString()));
        }
        catch (Exception unreadable)
        {
            return false;
        }
    }

    /** The connection's name as given on the form, else its server's address. */
    static String connectionName(Context context, Uri uri)
    {
        String given = com.archos.mediacenter.video.leanback.files.FilesPageData.givenName(context, uri);
        if (given != null && !given.trim().isEmpty())
            return given;
        return uri.getHost() == null ? "the server" : uri.getHost();
    }
}
