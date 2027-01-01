package com.archos.mediacenter.video.player;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import com.archos.filecorelibrary.ServerAnswer;
import com.archos.filecorelibrary.samba.NetworkCredentialsDatabase;

import com.archos.mediacenter.filecoreextension.upnp2.MetaFileFactoryWithUpnp;
import com.archos.mediacenter.video.browser.DeleteFailure;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.files.PlaceName;

import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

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
     * Whether a folder that couldn't be listed wants its login typed again (#392): none is kept, or the connection's
     * own top folder is refused. Further down a refusal is that folder's own. Off the main thread.
     */
    public static boolean wanted(Context context, Uri folder, boolean top, Exception failure)
    {
        return missingNow(context, folder)
               || top && asksLogin(folder) && ServerAnswer.of(failure) == ServerAnswer.REFUSED;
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

    /**
     * After a failed open of a network video, off the main thread: whether its login is missing. If it is, the
     * message says "Log in again to <connection>" and Log in opens the connection's login on Files; if not, a file
     * not at its stored address is looked for in the connection's other folders (RULES §24) and reopened from there.
     * Nothing happens if the message has gone meanwhile. Moved here from PlayerActivity, whose size may only shrink.
     */
    static void afterFailure(Activity player, OpenFailurePanel shown, Uri address, int code,
                             Supplier<OpenFailurePanel> showing, Consumer<Uri> reopen)
    {
        if (!asksLogin(address))
        {
            lookElsewhere(player, shown, address, code, showing, reopen);
            return;
        }
        Context app = player.getApplicationContext();
        new Thread(() -> {
            boolean missing = missingNow(app, address);
            String name = missing ? PlaceName.within(app, address) : null;
            player.runOnUiThread(() -> {
                if (shown != showing.get() || player.isFinishing())
                    return;
                if (missing)
                    showMissing(player, shown, address, name);
                else
                    lookElsewhere(player, shown, address, code, showing, reopen);
            });
        }, "SupernovaLoginCheck").start();
    }

    /** RULES §24: a network file not at its stored address (1001) is looked for in the connection's other folders. */
    private static void lookElsewhere(Activity player, OpenFailurePanel shown, Uri address, int code,
                                      Supplier<OpenFailurePanel> showing, Consumer<Uri> reopen)
    {
        if (code != 1001)
            return;
        Context app = player.getApplicationContext();
        new Thread(() -> {
            String why = why(app, address);
            player.runOnUiThread(() -> {
                if (shown != showing.get() || player.isFinishing())
                    return;
                shown.because(why);
                if (OpenFailurePanel.NOT_THERE.equals(why))
                    search(player, shown, address, showing, reopen);
            });
        }, "SupernovaFileCheck").start();
    }

    /**
     * What the file's server says of a file that couldn't be read (R422). Only its own "no such file" says the file
     * isn't there: before, a server that was switched off had the file blamed, and was searched for it. Not on the
     * main thread.
     */
    static String why(Context context, Uri address)
    {
        Exception failure = null;
        try
        {
            com.archos.filecorelibrary.NetworkInitialization.awaitReady(context);
            if (MetaFileFactoryWithUpnp.getMetaFileForUrl(address) != null)
                return OpenFailurePanel.UNREADABLE;
        }
        catch (Exception unanswered)
        {
            failure = unanswered;
        }
        if (DeleteFailure.alreadyGone(failure))
            return OpenFailurePanel.NOT_THERE;
        return ServerAnswer.unreached(failure) ? OpenFailurePanel.SERVER_LOST : OpenFailurePanel.UNREADABLE;
    }

    private static void search(Activity player, OpenFailurePanel shown, Uri address,
                               Supplier<OpenFailurePanel> showing, Consumer<Uri> reopen)
    {
        shown.note("Looking for it in the connection's other folders…");
        com.archos.mediacenter.video.leanback.files.SelfRepair.afterFailedOpen(player, address, found ->
            player.runOnUiThread(() -> {
                if (shown != showing.get() || player.isFinishing())
                    return;
                if (found == null)
                {
                    shown.note("It isn't in the connection's other folders either");
                    return;
                }
                Diagnostics.event("open_failure_found_again", "source_kind", found.getScheme());
                reopen.accept(found);
            }));
    }

    private static void showMissing(Activity player, OpenFailurePanel shown, Uri address, String name)
    {
        Diagnostics.event("open_failure_login_missing", "source_kind", address.getScheme());
        shown.login(words(name), () -> {
            Diagnostics.event("open_failure_log_in", "source_kind", address.getScheme());
            com.archos.mediacenter.video.leanback.files.FilesLogin.askLogin(address);
            player.startActivity(new Intent(player, com.archos.mediacenter.video.leanback.MainActivityLeanback.class)
                                     .putExtra("preview_tab", 3)
                                     .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP));
            player.finish();
        });
    }
}
