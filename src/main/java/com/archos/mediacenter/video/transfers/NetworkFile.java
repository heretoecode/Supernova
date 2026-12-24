package com.archos.mediacenter.video.transfers;

import android.content.Context;
import android.net.Uri;
import com.archos.filecorelibrary.FileUtils;
import com.archos.filecorelibrary.MetaFile2;
import com.archos.filecorelibrary.NetworkInitialization;
import com.archos.filecorelibrary.RawListerFactory;
import com.archos.filecorelibrary.ReadOptions;
import com.archos.mediacenter.video.browser.DeleteFailure;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.files.FolderBrowser;
import com.archos.mediacenter.video.utils.Companions;
import com.archos.mediaprovider.ArchosMediaFile;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A file on a connection, found by listing its folder: one question answers whether it is still there, how big it is
 * and which subtitles lie beside it.
 */
final class NetworkFile implements Surroundings.Remote
{
    private static final int BUFFER = 1024 * 1024;
    /** A subtitle is small; anything bigger beside a film with a subtitle's ending is something else. */
    private static final long BIGGEST_SUBTITLE = 64L * 1024 * 1024;

    private final Context context;
    private final MetaFile2 file;
    /** All that come across with the film: rather one too many. */
    private final List<MetaFile2> subtitles;
    /** Those of them that are the film's and no other's: only these may go with it. */
    private final Collection<String> own;

    NetworkFile(Context context, MetaFile2 file, List<MetaFile2> beside)
    {
        this.context = context;
        this.file = file;
        this.subtitles = subtitles(file.getName(), beside);
        Set<String> names = new HashSet<>();
        Set<String> otherVideos = new HashSet<>();
        for (MetaFile2 one : beside)
        {
            if (one.isFile() && !one.getName().equals(file.getName()))
            {
                (FolderBrowser.videoName(one.getName()) ? otherVideos : names).add(one.getName());
            }
        }
        this.own = Companions.beside(file.getName(), names, otherVideos);
    }

    /** Null when the folder answers and the file isn't in it, or the folder itself is gone. */
    static NetworkFile find(Context context, Uri address) throws Exception
    {
        NetworkInitialization.awaitReady(context);
        List<MetaFile2> beside;
        try
        {
            beside = RawListerFactory.getRawListerForUrl(FileUtils.getParentUrl(address)).getFileList();
        }
        catch (Exception refused)
        {
            if (DeleteFailure.alreadyGone(refused))
            {
                return null;
            }
            throw refused;
        }
        if (beside == null)
        {
            throw new IOException("The folder didn't answer");
        }
        String name = FileUtils.wholeAddress(address).getLastPathSegment();
        MetaFile2 file = null;
        for (MetaFile2 one : beside)
        {
            if (one.isFile() && one.getName().equals(name))
            {
                file = one;
            }
        }
        return file == null ? null : new NetworkFile(context, file, beside);
    }

    /** "Film.mkv" brings "Film.srt" and "Film.en.srt", never "Film 2.srt". */
    static List<MetaFile2> subtitles(String name, List<MetaFile2> beside)
    {
        String stem = Companions.stem(name) + ".";
        List<MetaFile2> found = new ArrayList<>();
        for (MetaFile2 one : beside)
        {
            if (one.isFile() && one.getName().startsWith(stem) && one.length() <= BIGGEST_SUBTITLE
                && isSubtitle(one.getName()))
            {
                found.add(one);
            }
        }
        return found;
    }

    private static boolean isSubtitle(String name)
    {
        ArchosMediaFile.MediaFileType type = ArchosMediaFile.getFileType(name);
        return type != null && ArchosMediaFile.isSubtitleFileType(type.fileType);
    }

    @Override public long size()
    {
        return file.length();
    }

    @Override public long modified()
    {
        return file.lastModified();
    }

    @Override public InputStream open(long from) throws Exception
    {
        ReadOptions wholeFile = new ReadOptions(ReadOptions.Purpose.DEFAULT, -1, false, 0, 0,
                                                ReadOptions.SmbjAccess.SEQUENTIAL);
        return file.getFileEditorInstance(context).getInputStream(from, wholeFile);
    }

    @Override public boolean bringCompanions(File copy)
    {
        boolean all = true;
        for (MetaFile2 subtitle : subtitles)
        {
            File target = beside(copy, subtitle);
            all &= target.exists() || bring(subtitle, target);
        }
        return all;
    }

    /** Where a subtitle goes: it keeps the part after the film's own name, and takes the copy's name before it. */
    private File beside(File copy, MetaFile2 subtitle)
    {
        String rest = subtitle.getName().substring(Companions.stem(file.getName()).length());
        return new File(copy.getParentFile(), Companions.stem(copy.getName()) + rest);
    }

    private boolean bring(MetaFile2 from, File target)
    {
        File part = new File(target.getParentFile(), "." + target.getName() + ".copying");
        try (InputStream in = from.getFileEditorInstance(context).getInputStream();
             FileOutputStream out = new FileOutputStream(part))
        {
            byte[] buffer = new byte[BUFFER];
            for (int read = in.read(buffer); read >= 0; read = in.read(buffer))
            {
                out.write(buffer, 0, read);
            }
            out.getFD().sync();
        }
        catch (Exception lost)
        {
            part.delete();
            return false;
        }
        boolean whole = part.length() == from.length() && part.renameTo(target);
        if (!whole)
        {
            part.delete();
        }
        return whole;
    }

    /**
     * Deletes the file and those of its subtitles that are no other video's. Everything stays when the file is no
     * longer the one that was copied, or when a subtitle beside it won't come across; whatever else lies there always
     * stays.
     */
    boolean remove(Transfer copied, File copy) throws Exception
    {
        boolean same = size() == copied.size && modified() == copied.modified;
        if (!same || !bringCompanions(copy) || !file.getFileEditorInstance(context).delete())
        {
            return false;
        }
        for (MetaFile2 subtitle : subtitles)
        {
            if (own.contains(subtitle.getName()) && beside(copy, subtitle).length() == subtitle.length())
            {
                removeSubtitle(subtitle);
            }
        }
        return true;
    }

    private void removeSubtitle(MetaFile2 subtitle)
    {
        try
        {
            subtitle.getFileEditorInstance(context).delete();
        }
        catch (Exception refused)
        {
            // The film itself has gone; a subtitle left behind does no harm.
            Diagnostics.event("transfer_subtitle_left", "error", refused.getClass().getSimpleName());
        }
    }
}
