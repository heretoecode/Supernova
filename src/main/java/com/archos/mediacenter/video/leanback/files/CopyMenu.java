package com.archos.mediacenter.video.leanback.files;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import com.archos.filecorelibrary.MetaFile2;
import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.UndoNotice;
import com.archos.mediacenter.video.leanback.settings.FolderChooser;
import com.archos.mediacenter.video.transfers.FolderCopy;
import com.archos.mediacenter.video.transfers.NewCopy;
import com.archos.mediacenter.video.transfers.Transfer;
import com.archos.mediacenter.video.transfers.Transfers;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * "Copy to this device" in a file's or folder's menu while browsing a connection (TRANSFERS.md, `transfers-v6/tv/01`,
 * `02`): the item with where it goes, the notice once it is queued, and the row's pill while it is on its way.
 */
final class CopyMenu
{
    static final String LABEL = "Copy to this device";
    static final String ICON = "download";

    private final Context context;
    private final Transfers queue;
    private Map<String, String> drives = new HashMap<>();

    CopyMenu(Context context)
    {
        this.context = context;
        queue = Transfers.of(context);
    }

    void setDrives(Map<String, String> latest)
    {
        drives = latest;
    }

    Transfers queue()
    {
        return queue;
    }

    /** The menu's item, or null when there is nothing to copy: a file here already, or one on its way. */
    String item(MetaFile2 file, Base known, List<Base> inside)
    {
        if (!NewCopy.canCopy(file.getUri()))
        {
            return null;
        }
        if (file.isDirectory())
        {
            return LABEL + "\nTo " + folderGoesTo(inside);
        }
        if (!FolderBrowser.video(file) || queue.of(file.getUri().toString()) != null)
        {
            return null;
        }
        Transfer copy = NewCopy.of(context, file, known);
        if (FolderCopy.here(queue.settings(), copy))
        {
            return null;
        }
        String size = copy.size > 0 ? " · " + TransferWords.size(copy.size) : "";
        return LABEL + "\nTo " + place(copy.episode) + size;
    }

    private String place(boolean episodes)
    {
        return FolderChooser.label(queue.settings().folder(episodes), drives);
    }

    /** What the library knows of the folder says where it goes and how big it is. */
    private String folderGoesTo(List<Base> inside)
    {
        long bytes = 0;
        int episodes = 0;
        for (Base item : inside)
        {
            bytes += item instanceof Video ? Math.max(0, ((Video) item).getSize()) : 0;
            episodes += item instanceof Episode ? 1 : 0;
        }
        String size = bytes > 0 ? " · " + TransferWords.size(bytes) : "";
        boolean mixed = inside.isEmpty() || episodes > 0 && episodes < inside.size();
        return (mixed ? "your Movies and TV Shows folders" : place(episodes > 0)) + size;
    }

    void start(MetaFile2 file, Base known, Function<MetaFile2, Base> library)
    {
        if (!file.isDirectory())
        {
            Transfer copy = NewCopy.of(context, file, known);
            if (queue.add(copy))
            {
                started(copy.title.replace(" · ", " "), "Follow it in Files › Transfers.", List.of(copy));
            }
            return;
        }
        Handler main = new Handler(Looper.getMainLooper());
        FolderCopy.start(context, file.getUri(), library, added -> main.post(() -> found(file.getName(), added)));
    }

    private void found(String folder, List<Transfer> added)
    {
        if (context instanceof android.app.Activity && ((android.app.Activity) context).isFinishing())
        {
            return;
        }
        if (added == null || added.isEmpty())
        {
            PreviewDialog.read(context, folder, added == null
                ? "This folder doesn't answer. Check its connection, then try again."
                : "Nothing to copy: this folder has no videos that aren't on this device or on their way already.");
            return;
        }
        String videos = added.size() == 1 ? "1 video" : added.size() + " videos";
        started(folder, videos + " · follow them in Files › Transfers.", added);
    }

    private void started(String what, String second, List<Transfer> copies)
    {
        UndoNotice.started(context, ICON, "Copying " + what + " to this device", second, () -> {
            for (Transfer copy : copies)
            {
                queue.cancel(copy.id);
            }
        });
    }

    /** What this item's pill says while it is being copied; null otherwise. */
    String pill(Uri file, boolean folder)
    {
        return NewCopy.canCopy(file) ? pill(file, folder, queue.all()) : null;
    }

    /** What the rows' pills say now, by address: a file's own progress, "Copying" for a folder with any inside. */
    static String pill(Uri file, boolean folder, List<Transfer> copies)
    {
        String address = file.toString();
        String inside = address.endsWith("/") ? address : address + "/";
        for (Transfer copy : copies)
        {
            if (!copy.unfinished())
            {
                continue;
            }
            if (!folder && copy.source.equals(address))
            {
                return TransferWords.filePill(copy);
            }
            if (folder && copy.source.startsWith(inside))
            {
                return "Copying";
            }
        }
        return null;
    }
}
