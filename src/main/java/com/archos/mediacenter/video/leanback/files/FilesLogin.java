package com.archos.mediacenter.video.leanback.files;

import android.net.Uri;

import com.archos.mediacenter.video.scanning.ScanProgress;

import java.util.List;

/**
 * R212 (owner, 17 Dec 2026): Files' side of "Log in again to <connection>". The player's Log in leaves the address
 * here and opens Files, which opens that connection's login form on Connections; a scan refused for its login stays
 * on the tab row until the login is opened or another scan starts. Kept apart from FilesPage, whose size may only
 * shrink (docs/0.159/RATCHETS.json).
 */
public final class FilesLogin
{
    /** The address whose connection's login the player asked for, until Files opens it. */
    private static volatile Uri pending;
    /** When a login was last opened from the scan control (a refusal before it no longer shows). */
    private static volatile long openedAt;

    private FilesLogin()
    {
    }

    /** "Log in" on the player's message: Files opens this address's connection's login next time it shows. */
    public static void askLogin(Uri address)
    {
        pending = address;
    }

    /** The address waiting for its login, taken once; null when none, or when the connections aren't listed yet. */
    static Uri take(boolean listed)
    {
        Uri wanted = pending;
        if (wanted == null || !listed)
            return null;
        pending = null;
        return wanted;
    }

    /** A new connection's address for the server, when none of the listed connections is on it. */
    static Uri serverRoot(Uri address)
    {
        return address.buildUpon().path("/").clearQuery().fragment(null).build();
    }

    /** The listed connection a video's address belongs to: the deepest folder holding it, else the same server. */
    public static FilesPage.Connection loginConnection(List<FilesPage.Connection> listed, Uri address)
    {
        FilesPage.Connection best = null;
        String path = address.getPath() == null ? "" : address.getPath();
        String server = FilesPageData.serverNameKey(address);
        for (FilesPage.Connection connection : listed)
        {
            if (connection.root == null || !server.equals(FilesPageData.serverNameKey(connection.root)))
                continue;
            String root = connection.root.getPath() == null ? "" : connection.root.getPath();
            boolean holds = path.startsWith(root);
            boolean bestHolds = best != null && best.root.getPath() != null && path.startsWith(best.root.getPath());
            if (best == null || holds && (!bestHolds || root.length() > best.root.getPath().length()))
                best = connection;
        }
        return best;
    }

    /** The listed connection a scan's source name stands for ("Seedbox", "Seedbox Films"), else null. */
    static FilesPage.Connection named(List<FilesPage.Connection> listed, String label)
    {
        FilesPage.Connection match = null;
        for (FilesPage.Connection connection : listed)
        {
            if (connection.name != null && label != null && connection.root != null
                && (label.equalsIgnoreCase(connection.name) || label.startsWith(connection.name + " ")))
                match = connection;
        }
        return match;
    }

    /** The scan's login was opened: its refusal no longer shows. */
    static void opened()
    {
        openedAt = System.currentTimeMillis();
    }

    /** The last scan was refused for its login and nothing has happened since. */
    static boolean loginNeeded(ScanProgress progress, boolean scanning)
    {
        return loginNeeded(progress, scanning, openedAt);
    }

    /** The last scan was refused for its login, after {@code openedAt}, and none runs now. Pure, for tests. */
    public static boolean loginNeeded(ScanProgress progress, boolean scanning, long openedAt)
    {
        return progress != null && !scanning && !progress.running
               && progress.failure == ScanProgress.Failure.SIGN_IN
               && progress.startedUtcMs + Math.max(0, progress.durationMs) > openedAt;
    }
}
