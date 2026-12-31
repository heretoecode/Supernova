package com.archos.mediacenter.video.transfers;

import com.archos.mediacenter.video.leanback.files.FolderBrowser;
import com.archos.mediacenter.video.utils.Companions;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Set;

/**
 * Takes a copy that had its name already to the folder the owner sent it on to (TRANSFERS.md, #272): renamed on the
 * same drive; on another drive copied, read back and compared, and only then removed from the first. Whatever goes
 * wrong, it stays where it was, whole. Only ever the queue's own copy and its subtitles.
 */
final class CopyMove
{
    private final Transfers queue;
    private final Transfer transfer;
    private final TransferStore store;
    private final Surroundings world;
    private final FileCopier.Gate gate;

    CopyMove(Transfers queue, Transfer transfer, TransferStore store, Surroundings world, FileCopier.Gate gate)
    {
        this.queue = queue;
        this.transfer = transfer;
        this.store = store;
        this.world = world;
        this.gate = gate;
    }

    /** Where the copy is now; null when it has to stand aside first and goes on afterwards. */
    File go()
    {
        File named = new File(transfer.file);
        String root = transfer.goTo;
        if (root.isEmpty())
        {
            return named;
        }
        File from = transfer.before.isEmpty() ? named : new File(transfer.before);
        try
        {
            File there = underWay(named, from);
            there = there != null ? there : world.drive(new File(root)) == null ? from : move(from, new File(root));
            if (there == null)
            {
                return null;
            }
            if (there.equals(from))
            {
                return stays(from, "no_room_or_drive");
            }
            return arrived(from, there, root);
        }
        catch (IOException | RuntimeException refused)
        {
            return stays(from, refused.getClass().getSimpleName());
        }
    }

    /** The app stopped in the middle: the copy that has its new name already, or null. */
    private File underWay(File named, File from)
    {
        if (named.equals(from) || !named.isFile() || named.length() != transfer.size)
        {
            return null;
        }
        return named;
    }

    private File move(File from, File root) throws IOException
    {
        File folder = transfer.folder.isEmpty() ? root : new File(root, transfer.folder);
        if (!from.isFile() || !folder.isDirectory() && !folder.mkdirs())
        {
            return from;
        }
        world.addToLibrary(root);
        if (Transfers.sameDrive(transfer.root, root.getPath()))
        {
            synchronized (CopyRun.NAMING)
            {
                File target = writtenDown(from, folder);
                if (from.renameTo(target))
                {
                    FileCopier.settled(folder);
                    return target;
                }
            }
        }
        return copy(from, root, folder);
    }

    private File copy(File from, File root, File folder) throws IOException
    {
        Surroundings.Drive drive = world.drive(root);
        if (drive == null || !queue.fits(from.length(), drive))
        {
            return from;
        }
        FileCopier copier = new FileCopier(Transfers.part(transfer, root.getPath()), store.log(transfer.id),
                                           from.length(), from.lastModified());
        try
        {
            if (!copier.copy(at -> from(from, at), gate, done -> { }))
            {
                return null;
            }
        }
        catch (Exception refused)
        {
            copier.forget();
            throw new IOException(refused);
        }
        FileCopier.Check same = copier.check(gate);
        if (same == FileCopier.Check.STOPPED)
        {
            return null;
        }
        if (same == FileCopier.Check.DIFFERENT)
        {
            copier.forget();
            return from;
        }
        synchronized (CopyRun.NAMING)
        {
            File target = writtenDown(from, folder);
            copier.name(target);
            return target;
        }
    }

    private static InputStream from(File file, long at) throws IOException
    {
        InputStream in = Files.newInputStream(file.toPath());
        long left = at;
        while (left > 0)
        {
            long skipped = in.skip(left);
            if (skipped <= 0)
            {
                in.close();
                throw new IOException("The copy is shorter than it was");
            }
            left -= skipped;
        }
        return in;
    }

    /** Before anything has its new name: a power cut in between must not lose track of where the copy is. */
    private File writtenDown(File from, File folder)
    {
        File target = FileCopier.free(folder, from.getName());
        synchronized (queue)
        {
            transfer.before = from.getPath();
            transfer.file = target.getPath();
        }
        queue.keep();
        return target;
    }

    private File arrived(File from, File there, String root) throws IOException
    {
        boolean safe = there.isFile() && there.length() == transfer.size && FileCopier.settled(there.getParentFile());
        if (from.isFile() && !safe)
        {
            there.delete();
            return stays(from, "not_settled");
        }
        subtitles(from, there);
        if (from.isFile() && !from.delete())
        {
            there.delete();
            return stays(from, "not_removed");
        }
        String first;
        synchronized (queue)
        {
            first = transfer.root;
            transfer.root = root;
            transfer.goTo = "";
            transfer.tries = 0;
        }
        queue.keep();
        emptied(from.getParentFile(), first);
        world.event("transfer_moved", "same_drive", Transfers.sameDrive(first, root), "mb", transfer.size >> 20);
        return there;
    }

    private File stays(File from, String why)
    {
        synchronized (queue)
        {
            transfer.goTo = "";
            transfer.before = "";
            transfer.file = from.getPath();
        }
        queue.keep();
        world.event("transfer_not_moved", "why", why);
        return from;
    }

    /** The copy's own subtitles go with it; one that can't stays behind and does no harm. */
    private static void subtitles(File from, File there)
    {
        Set<String> names = new HashSet<>();
        Set<String> videos = new HashSet<>();
        File[] beside = from.getParentFile().listFiles();
        for (File one : beside == null ? new File[0] : beside)
        {
            if (one.isFile() && !one.getName().equals(from.getName()))
            {
                (FolderBrowser.videoName(one.getName()) ? videos : names).add(one.getName());
            }
        }
        String stem = Companions.stem(from.getName());
        for (String name : Companions.beside(from.getName(), names, videos))
        {
            File subtitle = new File(from.getParentFile(), name);
            if (!NetworkFile.isSubtitle(name) || !name.startsWith(stem))
            {
                continue;
            }
            File target = new File(there.getParentFile(), Companions.stem(there.getName())
                                                          + name.substring(stem.length()));
            if (target.exists() || subtitle.renameTo(target))
            {
                continue;
            }
            across(subtitle, target);
        }
    }

    private static void across(File subtitle, File target)
    {
        try
        {
            Files.copy(subtitle.toPath(), target.toPath());
            if (target.length() == subtitle.length() && FileCopier.settled(target.getParentFile()))
            {
                subtitle.delete();
            }
        }
        catch (IOException refused)
        {
            target.delete();
        }
    }

    /** The folders made for it go too, while they are empty: delete() refuses a folder with anything in it. */
    private static void emptied(File folder, String root)
    {
        File at = folder;
        while (at != null && at.getPath().startsWith(root + "/") && at.delete())
        {
            at = at.getParentFile();
        }
    }
}
