package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.SystemClock;
import com.archos.filecorelibrary.FileUtils;
import com.archos.filecorelibrary.MetaFile2;
import com.archos.mediacenter.filecoreextension.upnp2.RawListerFactoryWithUpnp;
import com.archos.mediacenter.video.data.LibraryRows;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.files.FolderBrowser;
import com.archos.mediacenter.video.leanback.files.PlaceName;
import com.archos.mediacenter.video.utils.VideoUtils;
import com.archos.mediaprovider.video.PersonalVideoActions;
import com.archos.mediaprovider.video.VideoStore.Video.VideoColumns;
import com.archos.mediascraper.ShowUtils;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A show's episodes that lie beside those the library knows, and that it doesn't know itself (LIBRARY.md › Delete
 * warnings, "including any not yet in your library").
 *
 * A folder can hold several shows, and films too. A file counts as the show's only when its name says the same show
 * as one of the show's own files in that folder, and says which episode it is, and the library doesn't have it as
 * something else (0.161.1, R389: it once was every video in the folder, ticked).
 */
final class StrayEpisodes
{
    /** All the looking there is time for; a server that is slow to answer adds nothing. */
    private static final long PATIENCE_MS = 5000;
    private static final int AT_ONCE = 4;
    private static final Pattern NAMELESS = Pattern.compile("(?i)[\\W_]*s(\\d{1,4})\\W*e(\\d{1,4})(\\D.*)?");

    /** What a file's name says: which show, spelt one way, and which of its episodes. */
    record Said(String show, int season, int episode)
    {
    }

    /** The show's own files in one folder: their names, and the names they give the show. */
    private static final class Own
    {
        final Set<String> files = new HashSet<>();
        final Set<String> shows = new HashSet<>();
    }

    private final Context context;
    private final long show;
    private final int season;
    private final Map<Uri, Own> folders = new LinkedHashMap<>();

    private StrayEpisodes(Context context, Collection<Uri> known, long show, int season)
    {
        this.context = context;
        this.show = show;
        this.season = season;
        for (Uri file : known)
        {
            Uri folder = FileUtils.getParentUrl(file);
            if (folder != null)
            {
                Own own = folders.computeIfAbsent(folder, none -> new Own());
                own.files.add(name(file));
                Said said = said(name(file));
                if (said != null)
                {
                    own.shows.add(said.show());
                }
            }
        }
    }

    /**
     * @param known the show's files the warning lists already
     * @param show its number in the library
     * @param season only this season's, or -1 for every one's
     * @return the others; not for the screen's own thread
     */
    static List<DeleteWarning.File> beside(Context context, Collection<Uri> known, long show, int season)
    {
        return new StrayEpisodes(context, known, show, season).find();
    }

    private List<DeleteWarning.File> find()
    {
        PlaceName places = new PlaceName(context);
        List<DeleteWarning.File> found = new ArrayList<>();
        for (Map.Entry<Uri, List<MetaFile2>> folder : listed().entrySet())
        {
            Own own = folders.get(folder.getKey());
            Set<String> taken = takenIn(folder.getKey());
            if (taken == null)
            {
                continue;
            }
            taken.addAll(own.files);
            for (MetaFile2 file : folder.getValue())
            {
                boolean video = !file.isDirectory() && FolderBrowser.videoName(file.getName());
                Said said = video ? said(file.getName()) : null;
                if (said != null && own.shows.contains(said.show()) && (season < 0 || said.season() == season)
                    && taken.add(file.getName()))
                {
                    found.add(stray(file, said, places));
                }
            }
        }
        return found;
    }

    private static DeleteWarning.File stray(MetaFile2 file, Said said, PlaceName places)
    {
        DeleteWarning.File stray = new DeleteWarning.File(file.getUri(), file.getName(), file.getName(),
                                                          places.of(file.getUri()), file.length());
        stray.inLibrary = false;
        stray.season = said.season();
        stray.episode = Deletion.episodeLine(said.season(), said.episode(), "", file.getName());
        return stray;
    }

    /** What this name says, or null when it doesn't name an episode by its numbers. */
    static Said said(String fileName)
    {
        Matcher nameless = NAMELESS.matcher(fileName);
        if (nameless.matches())
        {
            return new Said("", Integer.parseInt(nameless.group(1)), Integer.parseInt(nameless.group(2)));
        }
        Map<String, String> parts = ShowUtils.parseShowName(fileName);
        String show = parts == null ? "" : spelt(parts.get(ShowUtils.SHOW));
        if (show.isEmpty())
        {
            return null;
        }
        try
        {
            return new Said(show + "|" + spelt(parts.get(ShowUtils.YEAR)) + "|" + spelt(parts.get(ShowUtils.ORIGIN)),
                            Integer.parseInt(parts.get(ShowUtils.SEASON)),
                            Integer.parseInt(parts.get(ShowUtils.EPNUM)));
        }
        catch (NumberFormatException other)
        {
            return null;
        }
    }

    private static String spelt(String words)
    {
        return words == null ? "" : words.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{N}]", "");
    }

    /**
     * The names in this folder that are something of their own to the library: a film, another show's, this show's
     * where its pages list it, a personal video. Null when the library can't be asked.
     */
    private Set<String> takenIn(Uri folder)
    {
        String path = VideoUtils.getMediaLibCompatibleFilepathFromUri(folder);
        try (Cursor rows = LibraryRows.everyFileIn(path, PersonalVideoActions.COLUMN).read(context))
        {
            if (rows == null)
            {
                return null;
            }
            Set<String> taken = new HashSet<>();
            while (rows.moveToNext())
            {
                if (!free(rows))
                {
                    int address = rows.getColumnIndexOrThrow(VideoColumns.DATA);
                    taken.add(name(VideoUtils.getFileUriFromMediaLibPath(rows.getString(address))));
                }
            }
            return taken;
        }
        catch (RuntimeException unavailable)
        {
            Diagnostics.error("stray_episodes_unread", unavailable);
            return null;
        }
    }

    /** A file the library has but found no title for, or an episode of this show that was removed from it. */
    private boolean free(Cursor row)
    {
        long itsShow = number(row, VideoColumns.SCRAPER_SHOW_ID);
        if (number(row, PersonalVideoActions.COLUMN) > 0 || number(row, VideoColumns.SCRAPER_MOVIE_ID) > 0)
        {
            return false;
        }
        boolean removed = number(row, VideoColumns.ARCHOS_HIDDEN_BY_USER) > 0;
        boolean asked = season < 0 || number(row, VideoColumns.SCRAPER_E_SEASON) == season;
        return itsShow <= 0 || itsShow == show && removed && asked;
    }

    private static long number(Cursor row, String column)
    {
        return row.getLong(row.getColumnIndexOrThrow(column));
    }

    /** What lies in each folder that answered in time. */
    private Map<Uri, List<MetaFile2>> listed()
    {
        ExecutorService lookers = Executors.newFixedThreadPool(AT_ONCE, run -> {
            Thread looker = new Thread(run, "stray-episodes");
            looker.setDaemon(true);
            return looker;
        });
        Map<Uri, Future<List<MetaFile2>>> asked = new LinkedHashMap<>();
        for (Uri folder : folders.keySet())
        {
            asked.put(folder,
                      lookers.submit(() -> RawListerFactoryWithUpnp.getRawListerForUrl(folder).getFileList()));
        }
        long until = SystemClock.elapsedRealtime() + PATIENCE_MS;
        Map<Uri, List<MetaFile2>> listed = new LinkedHashMap<>();
        for (Map.Entry<Uri, Future<List<MetaFile2>>> folder : asked.entrySet())
        {
            try
            {
                long left = Math.max(0, until - SystemClock.elapsedRealtime());
                List<MetaFile2> files = folder.getValue().get(left, TimeUnit.MILLISECONDS);
                if (files != null)
                {
                    listed.put(folder.getKey(), files);
                }
            }
            catch (InterruptedException stopped)
            {
                Thread.currentThread().interrupt();
                break;
            }
            catch (Exception unanswered)
            {
                // The warning still lists what the library knows
            }
        }
        lookers.shutdownNow();
        return listed;
    }

    private static String name(Uri file)
    {
        return String.valueOf(FileUtils.wholeAddress(file).getLastPathSegment());
    }
}
