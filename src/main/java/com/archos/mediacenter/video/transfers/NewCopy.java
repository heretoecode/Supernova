package com.archos.mediacenter.video.transfers;

import android.content.Context;
import android.net.Uri;
import com.archos.filecorelibrary.MetaFile2;
import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.leanback.files.FilesPageData;
import com.archos.mediascraper.ShowUtils;

import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * What a new copy is called and where it goes: films straight into Movies, episodes into TV Shows › the series ›
 * Season n, under the file's own name. A file the library doesn't know is read from its name, as a scan would.
 */
public final class NewCopy
{
    /** The kinds of connection a file can be copied from. */
    private static final Set<String> NETWORK =
        Set.of("smb", "smbj", "ftp", "ftps", "sftp", "sshj", "webdav", "webdavs");

    private NewCopy()
    {
    }

    public static boolean canCopy(Uri file)
    {
        return file != null && file.getScheme() != null
            && NETWORK.contains(file.getScheme().toLowerCase(Locale.ROOT));
    }

    /** A copy of a listed file: its size is known before it begins. */
    public static Transfer of(Context context, MetaFile2 file, Base known)
    {
        Transfer copy = of(context, file.getUri(), known);
        copy.size = Math.max(0, file.length());
        return copy;
    }

    /** {@code known} is the file's title in the library, or null. */
    public static Transfer of(Context context, Uri file, Base known)
    {
        String place = place(context, file);
        long now = System.currentTimeMillis();
        String id = UUID.randomUUID().toString();
        String name = TransferRules.fileName(String.valueOf(file.getLastPathSegment()));
        long video = known instanceof Video ? ((Video) known).getId() : -1;
        if (known instanceof Episode)
        {
            Episode episode = (Episode) known;
            return new Transfer(id, file.toString(),
                title(episode.getShowName(), episode.getSeasonNumber(), episode.getEpisodeNumber()), place, true,
                TransferRules.episodeFolder(episode.getShowName(), episode.getSeasonNumber()), name, video,
                picture(episode.getPictureUri()), false, now);
        }
        if (known instanceof Movie && ((Movie) known).getOnlineId() > 0)
        {
            return new Transfer(id, file.toString(), known.getName(), place, false, "", name, video,
                                picture(((Movie) known).getPreviewBackdrop()), false, now);
        }
        Map<String, String> show = ShowUtils.parseShowName(name);
        String series = show == null ? null : show.get(ShowUtils.SHOW);
        if (series != null && !series.isEmpty())
        {
            int season = number(show.get(ShowUtils.SEASON));
            return new Transfer(id, file.toString(), title(series, season, number(show.get(ShowUtils.EPNUM))), place,
                                true, TransferRules.episodeFolder(series, season), name, video, "", false, now);
        }
        int dot = name.lastIndexOf('.');
        return new Transfer(id, file.toString(), dot > 0 ? name.substring(0, dot) : name, place, false, "", name,
                            video, "", false, now);
    }

    /** "Marshals · S1 E5". */
    static String title(String show, int season, int episode)
    {
        return show + " · S" + season + " E" + episode;
    }

    private static String picture(Uri picture)
    {
        return picture == null ? "" : picture.toString();
    }

    private static int number(String digits)
    {
        try
        {
            return Integer.parseInt(String.valueOf(digits).trim());
        }
        catch (NumberFormatException none)
        {
            return 1;
        }
    }

    /** The connection's name, or its server's when it was never given one. */
    static String place(Context context, Uri file)
    {
        String given = FilesPageData.givenName(context, file);
        if (given != null && !given.trim().isEmpty())
        {
            return given.trim();
        }
        return file.getHost() == null ? "the network" : file.getHost();
    }
}
