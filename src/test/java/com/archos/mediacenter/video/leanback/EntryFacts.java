package com.archos.mediacenter.video.leanback;

import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;

/** Tests in other packages: a file as it is once it has been looked into. */
public final class EntryFacts
{
    private EntryFacts()
    {
    }

    public static void looked(Entry file, String range, String tracks)
    {
        file.hdr = range;
        file.tracks = tracks;
        file.measured = true;
    }
}
