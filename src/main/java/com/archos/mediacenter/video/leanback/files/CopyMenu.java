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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * "Copy to this device" in a file's or folder's menu while browsing a connection (TRANSFERS.md, `transfers-v6/tv/01`,
 * `02`): the item with where it goes, the notice once it is queued, and the row's pill while it is on its way.
 */
final class CopyMenu
{
    static final String LABEL = "Copy to this device";
    static final String ICON = "download";

    private static final Pattern ID = Pattern.compile("\\s*[\\[{](?:tmdb|tvdb|imdb)(?:id)?[-=]\\w+[]}]",
                                                      Pattern.CASE_INSENSITIVE);
    private static final Pattern YEAR = Pattern.compile("\\((?:19|20)\\d\\d\\)");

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

    /** Just the folder ("Movies"), so the menu is no wider than its own items (#331); Transfers shows the whole way. */
    String place(boolean episodes)
    {
        String[] way = FolderChooser.label(queue.settings().folder(episodes), drives).split(" › ");
        return way[way.length - 1];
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
        return (mixed ? "Movies and TV Shows" : place(episodes > 0)) + size;
    }

    void start(MetaFile2 file, Base known, Function<MetaFile2, Base> library)
    {
        if (!file.isDirectory())
        {
            Transfer copy = NewCopy.of(context, file, known);
            if (queue.add(copy))
            {
                one(copy);
            }
            return;
        }
        Handler main = new Handler(Looper.getMainLooper());
        FolderCopy.start(context, file.getUri(), library, added -> main.post(() -> found(file.getName(), added)));
    }

    private void found(String folder, List<Transfer> added)
    {
        if (added == null || added.isEmpty())
        {
            PreviewDialog.read(context, folder, added == null
                ? "This folder doesn't answer. Check its connection, then try again."
                : "Nothing to copy: this folder has no videos that aren't on this device or on their way already.");
            return;
        }
        several(called(folder, added), added);
    }

    private void several(String what, List<Transfer> added)
    {
        String videos = added.size() == 1 ? "1 video" : added.size() + " videos";
        String follow = added.size() == 1 ? " · follow it" : " · follow them";
        started(what, videos + follow + " in Files › Transfers.", added);
    }

    /** The notice for titles of the library (#329); {@code what} is null for the title they are of. */
    void queued(String what, List<Transfer> added)
    {
        if (added.size() == 1)
        {
            one(added.get(0));
        }
        else if (!added.isEmpty())
        {
            several(what != null ? what : called("", added), added);
        }
    }

    private void one(Transfer copy)
    {
        started(tidy(copy.title).replace(" · ", " "), "Follow it in Files › Transfers.", List.of(copy));
    }

    /**
     * #330: the matched title of what a folder holds, with the year its name gives; a folder of several titles goes by
     * its own name, without the ID in brackets.
     */
    static String called(String folder, List<Transfer> copies)
    {
        String name = tidy(folder);
        String title = null;
        for (Transfer copy : copies)
        {
            String one = copy.title.split(" · ", 2)[0];
            if (copy.video < 0 || title != null && !title.equals(one))
            {
                return name;
            }
            title = one;
        }
        Matcher year = YEAR.matcher(name);
        return title == null ? name : year.find() && !title.contains(year.group()) ? title + " " + year.group() : title;
    }

    /** "Little Women (2019) {tmdb-331482}" and "[tmdbid-331482]" without the ID, which is for the scan alone. */
    static String tidy(String name)
    {
        String left = ID.matcher(name).replaceAll("").trim();
        return left.isEmpty() ? name : left;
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

    /** What an item's pill says while it, or anything in the folder, is being copied; null otherwise. */
    static String pill(Uri file, boolean folder, Map<String, Transfer> underWay)
    {
        if (underWay.isEmpty() || !NewCopy.canCopy(file))
        {
            return null;
        }
        String address = file.toString();
        if (!folder)
        {
            return TransferWords.filePill(underWay.get(address));
        }
        String inside = address.endsWith("/") ? address : address + "/";
        for (String source : underWay.keySet())
        {
            if (source.startsWith(inside))
            {
                return "Copying";
            }
        }
        return null;
    }
}
