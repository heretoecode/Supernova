package com.archos.mediacenter.video.transfers;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Finds unfinished copies nothing knows of any more. Only the queue's own hidden name counts, with the copy's long
 * number in it ({@link Transfers#part}); every other file is somebody's and stays.
 */
final class Forgotten
{
    /** ".Film.mkv.0f8fad5b-d9cb-469f-a165-70867728950e.copying". */
    private static final Pattern OURS = Pattern.compile(
        "\\..+\\.[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.copying");
    /** Copies lie at most this many folders deep: TV Shows › Series › Season. */
    private static final int DEEPEST = 2;

    private Forgotten()
    {
    }

    static List<File> in(File root)
    {
        List<File> found = new ArrayList<>();
        look(root, 0, found);
        return found;
    }

    private static void look(File folder, int depth, List<File> found)
    {
        File[] files = folder.listFiles();
        for (File file : files == null ? new File[0] : files)
        {
            if (OURS.matcher(file.getName()).matches())
            {
                if (file.isFile())
                {
                    found.add(file);
                }
            }
            else if (depth < DEEPEST && file.isDirectory())
            {
                look(file, depth + 1, found);
            }
        }
    }
}
