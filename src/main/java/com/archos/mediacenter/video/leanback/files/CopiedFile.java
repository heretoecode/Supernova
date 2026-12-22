package com.archos.mediacenter.video.leanback.files;

import android.content.Context;
import android.net.Uri;

import com.archos.filecorelibrary.MetaFile2;
import com.archos.filecorelibrary.localstorage.JavaFile2;
import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.transfers.Transfer;

import java.io.File;
import java.util.List;
import java.util.function.BiConsumer;

/** Opens a finished copy from Files › Transfers: Play and Details on its row. */
final class CopiedFile
{
    private CopiedFile()
    {
    }

    /** The copy's title in the library, or null while it isn't listed (or was deleted since). */
    static Base known(Transfer finished, List<Base> library)
    {
        for (Base item : library)
        {
            Uri file = item instanceof Video ? ((Video) item).getFileUri() : null;
            if (file != null && finished.file.equals(file.getPath()) && !isNetwork(file))
            {
                return item;
            }
        }
        return null;
    }

    private static boolean isNetwork(Uri file)
    {
        return file.getScheme() != null && !"file".equals(file.getScheme());
    }

    static void open(Transfer finished, List<Base> library, BiConsumer<MetaFile2, Base> player)
    {
        player.accept(new JavaFile2(new File(finished.file)), known(finished, library));
    }

    static void details(Context context, Transfer finished, List<Base> library, FolderBrowser.Actions actions)
    {
        Base item = known(finished, library);
        if (item != null && actions != null)
        {
            actions.details(item);
            return;
        }
        boolean there = new File(finished.file).exists();
        PreviewDialog.read(context, finished.title, there
            ? "It isn't in the library yet. Its page opens once the library has listed it."
            : "This file is no longer on this device.");
    }
}
