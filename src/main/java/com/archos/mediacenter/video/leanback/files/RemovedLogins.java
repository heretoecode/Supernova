package com.archos.mediacenter.video.leanback.files;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import androidx.annotation.WorkerThread;

import com.archos.filecorelibrary.samba.NetworkCredentialsDatabase;
import com.archos.mediacenter.video.transfers.Transfer;
import com.archos.mediacenter.video.transfers.Transfers;

import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * A connection that is removed takes its saved password with it (#349): once Undo has run out, and only when the
 * library has no other folder of that server. A copy still to be made or cleared up keeps it until it is done; that,
 * and a notice cut short by the app closing, are looked at again with {@link SelfRepair}.
 */
final class RemovedLogins
{
    private static final String WAITING = "removed_servers";
    /** The servers whose Undo is still there to be pressed. */
    private static final Set<String> UNDO = Collections.synchronizedSet(new HashSet<>());
    private static final Object LOCK = new Object();

    private RemovedLogins()
    {
    }

    private static SharedPreferences care(Context context)
    {
        return context.getSharedPreferences(SelfRepair.CARE, Context.MODE_PRIVATE);
    }

    static Set<String> waiting(Context context)
    {
        return new HashSet<>(care(context).getStringSet(WAITING, Collections.emptySet()));
    }

    /** A folder has just left the library, and Undo is on the screen. */
    static void removed(Context context, Uri folder)
    {
        String server = ConnectionIdentity.server(folder);
        UNDO.add(server);
        synchronized (LOCK)
        {
            Set<String> waiting = waiting(context);
            waiting.add(server);
            care(context).edit().putStringSet(WAITING, waiting).apply();
        }
    }

    /** Undo was pressed, or has gone. A server that is back in the library keeps its login. */
    static void settled(Context context, Uri folder)
    {
        UNDO.remove(ConnectionIdentity.server(folder));
        settle(context);
    }

    /** Forgets what may be forgotten by now, in the background. */
    static void settle(Context context)
    {
        Context app = context.getApplicationContext();
        if (!waiting(app).isEmpty())
        {
            Transfers copies = Transfers.of(app);
            copies.onceRead(() -> settle(app, copies));
        }
    }

    @WorkerThread
    private static void settle(Context context, Transfers copies)
    {
        synchronized (LOCK)
        {
            Set<String> waiting = waiting(context);
            Set<String> kept = servers(LibraryChanges.inLibrary(context));
            Set<String> copying = copying(copies);
            Set<String> going = new HashSet<>(waiting);
            going.removeAll(UNDO);
            going.removeAll(copying);
            waiting.removeAll(going);
            going.removeAll(kept);
            if (!going.isEmpty())
            {
                NetworkCredentialsDatabase logins = NetworkCredentialsDatabase.getInstance();
                logins.loadCredentials(context);
                logins.forget(address -> going.contains(ConnectionIdentity.server(Uri.parse(address))));
            }
            care(context).edit().putStringSet(WAITING, waiting).apply();
        }
    }

    private static Set<String> servers(Collection<Uri> places)
    {
        Set<String> servers = new HashSet<>();
        for (Uri place : places)
        {
            servers.add(ConnectionIdentity.server(place));
        }
        return servers;
    }

    /** The servers a copy still has to read from, or to clear up on. */
    private static Set<String> copying(Transfers transfers)
    {
        Set<String> servers = new HashSet<>();
        for (Transfer copy : transfers.all())
        {
            if (copy.unfinished() || copy.sourceWaits)
            {
                servers.add(ConnectionIdentity.server(Uri.parse(copy.source)));
            }
        }
        return servers;
    }
}
