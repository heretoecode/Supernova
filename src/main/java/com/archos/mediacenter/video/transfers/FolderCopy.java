package com.archos.mediacenter.video.transfers;

import android.content.Context;
import android.net.Uri;
import android.os.Process;
import com.archos.filecorelibrary.MetaFile2;
import com.archos.filecorelibrary.RawListerFactory;
import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.files.FolderBrowser;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/** "Copy to this device" on a folder (TRANSFERS.md, frame 01): every video inside it, folders within it included. */
public final class FolderCopy
{
    private static final int DEEPEST = 6;
    private static final int MOST = 5000;

    /** Lists one folder of a connection. */
    interface Lister
    {
        List<MetaFile2> list(Uri folder) throws Exception;
    }

    private FolderCopy()
    {
    }

    /**
     * Looks in the folder on a thread of its own and queues what it finds; {@code queued} hears what was added, or
     * null when the folder doesn't answer.
     */
    public static void start(Context context, Uri folder, Function<MetaFile2, Base> known,
                             Consumer<List<Transfer>> queued)
    {
        Context app = context.getApplicationContext();
        new Thread(() -> {
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND);
            List<Transfer> added = null;
            try
            {
                added = queue(app, videos(folder, one -> RawListerFactory.getRawListerForUrl(one).getFileList()),
                              known);
            }
            catch (Exception noAnswer)
            {
                Diagnostics.event("transfer_folder_unreadable", "error", noAnswer.getClass().getSimpleName());
            }
            queued.accept(added);
        }, "CopyFolder").start();
    }

    static List<Transfer> queue(Context app, List<MetaFile2> videos, Function<MetaFile2, Base> known)
    {
        Transfers queue = Transfers.of(app);
        List<Transfer> copies = new ArrayList<>();
        for (MetaFile2 video : videos)
        {
            Transfer copy = NewCopy.of(app, video, known.apply(video));
            if (!here(queue.settings(), copy))
            {
                copies.add(copy);
            }
        }
        return queue.addAll(copies);
    }

    /** True when the file is where a copy of it would go, whole: copying it again would only make a second one. */
    public static boolean here(TransferSettings settings, Transfer copy)
    {
        File folder = settings.folder(copy.episode);
        File file = new File(copy.folder.isEmpty() ? folder : new File(folder, copy.folder), copy.name);
        return copy.size > 0 && file.length() == copy.size;
    }

    /** The videos in a folder and the folders inside it. Only the folder itself failing to answer is an error. */
    static List<MetaFile2> videos(Uri folder, Lister lister) throws Exception
    {
        List<MetaFile2> found = new ArrayList<>();
        gather(lister.list(folder), lister, 1, found);
        return found;
    }

    private static void gather(List<MetaFile2> files, Lister lister, int depth, List<MetaFile2> found)
    {
        for (MetaFile2 file : files == null ? new ArrayList<MetaFile2>() : files)
        {
            String name = file.getName();
            if (name == null || name.startsWith(".") || found.size() >= MOST)
            {
                continue;
            }
            if (!file.isDirectory())
            {
                if (FolderBrowser.videoName(name))
                {
                    found.add(file);
                }
                continue;
            }
            if (depth >= DEEPEST)
            {
                continue;
            }
            try
            {
                gather(lister.list(file.getUri()), lister, depth + 1, found);
            }
            catch (Exception refused)
            {
                Diagnostics.event("transfer_subfolder_unreadable", "error", refused.getClass().getSimpleName());
            }
        }
    }
}
