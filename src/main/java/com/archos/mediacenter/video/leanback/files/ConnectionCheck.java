package com.archos.mediacenter.video.leanback.files;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import com.archos.filecorelibrary.ServerAnswer;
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
                boolean reachable = state(root).answered();
                if (reachable)
                {
                    prefs(app).edit().putLong(key(root), System.currentTimeMillis()).apply();
                }
                done.accept(root, reachable);
            }
        });
    }

    /** A folder's state for Test: it answered with files, answered empty, refused the login or couldn't be reached. */
    public enum Folder
    {
        HOLDS_FILES, EMPTY, REFUSED, UNREACHABLE;

        boolean answered()
        {
            return this == HOLDS_FILES || this == EMPTY;
        }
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
                if (state.answered())
                {
                    prefs(app).edit().putLong(key(folder), System.currentTimeMillis()).apply();
                }
                states.add(state);
            }
            done.accept(states);
        });
    }

    /** Test's words (P61): "Connected", "Connected · Media (2) is empty", or why not. Pure. */
    public static String answer(List<Uri> folders, List<Folder> states)
    {
        List<String> empty = new java.util.ArrayList<>();
        boolean any = false;
        for (int index = 0; index < states.size(); index++)
        {
            Folder state = states.get(index);
            any |= state.answered();
            if (state == Folder.EMPTY)
            {
                empty.add(folders.size() > 1 ? FilesPageData.folderName(folders.get(index)) + " (" + (index + 1) + ")"
                                             : FilesPageData.folderName(folders.get(index)));
            }
        }
        if (!any)
        {
            if (states.contains(Folder.REFUSED))
            {
                return "The login was refused · check the user name and password";
            }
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
        Future<List<?>> listing =
            LIST.submit(() -> RawListerFactoryWithUpnp.getRawListerForUrl(folder).getFileList());
        try
        {
            return state(listing.get(LIMIT_SECONDS, TimeUnit.SECONDS));
        }
        catch (Exception failed)
        {
            listing.cancel(true);
            return state(failed);
        }
    }

    /** What a listing says of its folder. No listing at all is no empty folder (#424). Pure. */
    static Folder state(List<?> files)
    {
        if (files == null)
        {
            return Folder.UNREACHABLE;
        }
        return files.isEmpty() ? Folder.EMPTY : Folder.HOLDS_FILES;
    }

    /** What a failed listing says of its folder. Pure. */
    static Folder state(Exception failed)
    {
        return ServerAnswer.of(failed) == ServerAnswer.REFUSED ? Folder.REFUSED : Folder.UNREACHABLE;
    }

    public static long lastSeen(Context context, Uri root)
    {
        return prefs(context).getLong(key(root), 0);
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
