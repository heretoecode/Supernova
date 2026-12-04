package com.archos.mediacenter.video.leanback.files;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import com.archos.mediacenter.filecoreextension.upnp2.RawListerFactoryWithUpnp;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Whether a saved connection answers: its top folder is listed (saved logins apply), with a time limit, on a worker
 * thread. A success is remembered as "last seen" (Files › Connections, mock-up network-files-tabs/05).
 */
public final class ConnectionCheck
{
    static final long LIMIT_SECONDS = 15;
    private static final String SEEN = "files_connection_last_seen";
    private static final ExecutorService WORK = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "FilesConnectionCheck");
        thread.setDaemon(true);
        return thread;
    });
    private static final ExecutorService LIST = Executors.newCachedThreadPool(task -> {
        Thread thread = new Thread(task, "FilesConnectionList");
        thread.setDaemon(true);
        return thread;
    });

    private ConnectionCheck()
    {
    }

    /** Checks each root in turn; {@code done} gets the root and whether it answered (on the worker thread). */
    public static void check(Context context, List<Uri> roots, BiConsumer<Uri, Boolean> done)
    {
        Context app = context.getApplicationContext();
        WORK.execute(() -> {
            for (Uri root : roots)
            {
                boolean reachable = answers(root);
                if (reachable)
                {
                    prefs(app).edit().putLong(key(root), System.currentTimeMillis()).apply();
                }
                done.accept(root, reachable);
            }
        });
    }

    /** A folder's state for Test: it answered with files, answered empty, or couldn't be reached. */
    public enum Folder
    {
        HOLDS_FILES, EMPTY, UNREACHABLE
    }

    /** Lists each folder in turn (worker thread); {@code done} gets every folder's state, in order. */
    public static void checkFolders(Context context, List<Uri> folders, Consumer<List<Folder>> done)
    {
        Context app = context.getApplicationContext();
        WORK.execute(() -> {
            List<Folder> states = new java.util.ArrayList<>();
            for (Uri folder : folders)
            {
                Folder state = state(folder);
                if (state != Folder.UNREACHABLE)
                {
                    prefs(app).edit().putLong(key(folder), System.currentTimeMillis()).apply();
                }
                states.add(state);
            }
            done.accept(states);
        });
    }

    /** Test's words (P61): "Connected", "Connected · Media (2) is empty", or "Can't reach it · …". Pure. */
    public static String answer(List<Uri> folders, List<Folder> states)
    {
        List<String> empty = new java.util.ArrayList<>();
        boolean any = false;
        for (int index = 0; index < states.size(); index++)
        {
            Folder state = states.get(index);
            any |= state != Folder.UNREACHABLE;
            if (state == Folder.EMPTY)
            {
                empty.add(folders.size() > 1 ? FilesPageData.folderName(folders.get(index)) + " (" + (index + 1) + ")"
                                             : FilesPageData.folderName(folders.get(index)));
            }
        }
        if (!any)
        {
            return "Can't reach it · check it's switched on and on this network";
        }
        if (empty.isEmpty())
        {
            return "Connected";
        }
        return "Connected · " + String.join(", ", empty) + (empty.size() == 1 ? " is empty" : " are empty");
    }

    private static Folder state(Uri folder)
    {
        Future<Integer> listing = LIST.submit(() -> {
            List<?> files = RawListerFactoryWithUpnp.getRawListerForUrl(folder).getFileList();
            return files == null ? 0 : files.size();
        });
        try
        {
            return listing.get(LIMIT_SECONDS, TimeUnit.SECONDS) == 0 ? Folder.EMPTY : Folder.HOLDS_FILES;
        }
        catch (Exception failed)
        {
            listing.cancel(true);
            return Folder.UNREACHABLE;
        }
    }

    public static long lastSeen(Context context, Uri root)
    {
        return prefs(context).getLong(key(root), 0);
    }

    private static boolean answers(Uri root)
    {
        Future<?> listing = LIST.submit(() -> {
            RawListerFactoryWithUpnp.getRawListerForUrl(root).getFileList();
            return null;
        });
        try
        {
            listing.get(LIMIT_SECONDS, TimeUnit.SECONDS);
            return true;
        }
        catch (Exception failed)
        {
            listing.cancel(true);
            return false;
        }
    }

    private static SharedPreferences prefs(Context context)
    {
        return context.getSharedPreferences(SEEN, Context.MODE_PRIVATE);
    }

    /** No address (which may carry a login) is stored: only a short hash of it. */
    private static String key(Uri root)
    {
        return Integer.toHexString(root.toString().hashCode());
    }
}
