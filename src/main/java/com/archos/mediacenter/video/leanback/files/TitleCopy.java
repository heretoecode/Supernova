package com.archos.mediacenter.video.leanback.files;

import android.content.Context;

import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.LibraryItemMenu;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.people.GuestNotice;
import com.archos.mediacenter.video.people.Titles;
import com.archos.mediacenter.video.transfers.FolderCopy;
import com.archos.mediacenter.video.transfers.NewCopy;
import com.archos.mediacenter.video.transfers.Transfer;
import com.archos.mediacenter.video.transfers.Transfers;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * "Copy to this device" for a title of the library: in the menu of a held poster and in Details' More, where a show has
 * its season and the whole of it (#329). The same copy as in Files' menu; only for what isn't on this device yet.
 */
public final class TitleCopy
{
    private static final String SEASON = "Copy this season";
    private static final String SHOW = "Copy the whole show";

    /** Rows for a menu: a label with its second line, its icon and what it does. */
    interface Rows
    {
        void add(String label, String icon, Runnable copy);
    }

    private final Context context;
    private final Transfers queue;
    private final CopyMenu menu;

    private TitleCopy(Context context)
    {
        this.context = context;
        menu = new CopyMenu(context);
        menu.setDrives(PlaceName.drives());
        queue = menu.queue();
    }

    /** A held poster's menu: the film, the episode, or all of the show. */
    public static void into(Context context, LibraryItemMenu.Spec spec, Base media)
    {
        TitleCopy copy = new TitleCopy(context);
        copy.row(CopyMenu.LABEL, "", copy.missing(files(media)), null, (label, icon, run) -> {
            spec.copyLabel = label;
            spec.copy = run;
        });
    }

    /**
     * Details' More.
     *
     * @param media the film, episode or show of the page
     * @param playing the season of a season's page, else the one Play plays from; -1 for a film or an episode
     */
    public static void addTo(List<String> labels, List<String> icons, List<Runnable> commands, Context context,
                             Base media, int playing)
    {
        if (media == null)
        {
            return;
        }
        Rows rows = (label, icon, run) -> {
            labels.add(label);
            icons.add(icon);
            commands.add(GuestNotice.guard(context, run));
        };
        TitleCopy copy = new TitleCopy(context);
        List<Video> files = files(media);
        List<Video> missing = copy.missing(files);
        if (!(media instanceof Tvshow))
        {
            copy.row(CopyMenu.LABEL, "", missing, null, rows);
            return;
        }
        // Before the page knows what Play plays: the first season with something to copy.
        int season = playing >= 0 || missing.isEmpty() ? playing : ((Episode) missing.get(0)).getSeasonNumber();
        List<Video> here = new ArrayList<>(missing);
        here.removeIf(one -> ((Episode) one).getSeasonNumber() != season);
        boolean several = files.stream().anyMatch(one -> ((Episode) one).getSeasonNumber() != season);
        if (several)
        {
            copy.row(SEASON, " · Season " + season, here, "Season " + season + " of " + media.getName(), rows);
        }
        copy.row(SHOW, "", missing, null, rows);
    }

    /** The library's files of a title; the one at hand alone while the library isn't in memory. */
    private static List<Video> files(Base media)
    {
        List<Video> files = new ArrayList<>();
        Snapshot shown = PreviewLibraryLoader.memoryCache();
        Snapshot library = shown == null || shown.whole == null ? shown : shown.whole;
        if (library != null && media instanceof Tvshow)
        {
            for (Entry entry : library.episodes)
            {
                if (entry.show == ((Tvshow) media).getTvshowId())
                {
                    files.add((Video) entry.media);
                }
            }
        }
        else if (media instanceof Video)
        {
            files.add((Video) media);
            String title = Titles.of(media);
            for (Entry entry : library == null || title == null ? new ArrayList<Entry>() : library.technical)
            {
                if (media.getClass().isInstance(entry.media) && title.equals(Titles.of(entry))
                    && sameEpisode(media, entry.media))
                {
                    files.add((Video) entry.media);
                }
            }
        }
        return files;
    }

    private static boolean sameEpisode(Base one, Base other)
    {
        return !(one instanceof Episode) || which((Episode) one).equals(which((Episode) other));
    }

    private static String which(Episode one)
    {
        return one.getSeasonNumber() + ":" + one.getEpisodeNumber();
    }

    /** One file to copy for the film, and for each episode, that is on a connection and not on this device. */
    private List<Video> missing(List<Video> files)
    {
        Map<String, List<Video>> each = new LinkedHashMap<>();
        for (Video file : files)
        {
            each.computeIfAbsent(file instanceof Episode ? which((Episode) file) : "", k -> new ArrayList<>())
                .add(file);
        }
        List<Video> missing = new ArrayList<>();
        for (List<Video> copies : each.values())
        {
            Video from = null;
            boolean settled = false;
            for (Video one : copies)
            {
                settled |= one.isLocalFile() || queue.of(one.getFileUri().toString()) != null;
                from = from == null && NewCopy.canCopy(one.getFileUri()) ? one : from;
            }
            if (!settled && from != null && !FolderCopy.here(queue.settings(), copy(from)))
            {
                missing.add(from);
            }
        }
        return missing;
    }

    private Transfer copy(Video file)
    {
        Transfer copy = NewCopy.of(context, file.getFileUri(), file);
        copy.size = Math.max(0, file.getSize());
        return copy;
    }

    /** {@code called} is what the notice names; null for the title of what is copied. */
    private void row(String label, String part, List<Video> files, String called, Rows rows)
    {
        if (files.isEmpty())
        {
            return;
        }
        long bytes = 0;
        for (Video file : files)
        {
            bytes += Math.max(0, file.getSize());
        }
        String size = bytes > 0 ? " · " + TransferWords.size(bytes) : "";
        rows.add(label + "\nTo " + menu.place(files.get(0) instanceof Episode) + part + size, icon(label),
                 () -> start(files, called));
    }

    /** Bring new episodes has the arrow in a show's menu, where no two icons are alike. */
    private static String icon(String label)
    {
        return label.equals(SEASON) ? "copy" : label.equals(SHOW) ? "files-stack" : CopyMenu.ICON;
    }

    private void start(List<Video> files, String called)
    {
        List<Transfer> copies = new ArrayList<>();
        files.forEach(file -> copies.add(copy(file)));
        menu.queued(called, queue.addAll(copies));
    }
}
