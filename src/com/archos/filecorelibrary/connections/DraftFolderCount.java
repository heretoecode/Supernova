package com.archos.filecorelibrary.connections;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Locale;

/**
 * Counts what a connection's folder holds: the folders straight in it, and the videos all the way down (0.162.1). It
 * looks for a few seconds only, nearest folders first, so a big library gives "more than" instead of a long wait.
 */
final class DraftFolderCount
{
    static final long LOOK_MS = 4000;
    private static final int ENOUGH_VIDEOS = 100000;

    record Entry(String name, boolean directory)
    {
    }

    interface Lister
    {
        /** What is in this folder; {@code leftMs} is how long it may still take. */
        List<Entry> list(String folder, long leftMs) throws Exception;
    }

    interface Checkpoint
    {
        void check() throws java.io.IOException;
    }

    final int folders;
    final int videos;
    /** False when time ran out or a folder below the chosen one could not be read. */
    final boolean whole;

    private DraftFolderCount(int folders, int videos, boolean whole)
    {
        this.folders = folders;
        this.videos = videos;
        this.whole = whole;
    }

    /** Only the chosen folder's own listing may fail the test: one below it that can't be read is passed over. */
    static DraftFolderCount look(String root, Lister lister, Checkpoint checkpoint, long lookMs) throws Exception
    {
        long until = System.nanoTime() + lookMs * 1000000L;
        ArrayDeque<String> waiting = new ArrayDeque<>();
        int folders = 0;
        int videos = 0;
        boolean whole = true;
        String folder = root;
        while (folder != null)
        {
            checkpoint.check();
            long left = (until - System.nanoTime()) / 1000000L;
            boolean first = folder == root;
            if (!first && (left <= 0 || videos >= ENOUGH_VIDEOS))
            {
                whole = false;
                break;
            }
            try
            {
                String base = folder.endsWith("/") ? folder : folder + "/";
                for (Entry entry : lister.list(folder, Math.max(1, left)))
                {
                    if (entry.name().equals(".") || entry.name().equals(".."))
                        continue;
                    if (entry.directory())
                    {
                        waiting.add(base + entry.name());
                        folders += first ? 1 : 0;
                    }
                    else if (video(entry.name()))
                        videos++;
                }
            }
            catch (Exception unreadable)
            {
                if (first)
                    throw unreadable;
                whole = false;
            }
            folder = waiting.poll();
        }
        return new DraftFolderCount(folders, videos, whole);
    }

    static boolean video(String name)
    {
        return name.toLowerCase(Locale.ROOT).matches(".*\\.(mkv|mp4|m4v|avi|mov|ts|m2ts|mpeg|mpg|webm|wmv|vob|iso)$");
    }
}
