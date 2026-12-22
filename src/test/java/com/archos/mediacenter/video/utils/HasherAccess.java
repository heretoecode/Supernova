package com.archos.mediacenter.video.utils;

import com.archos.filecorelibrary.FileEditor;

/** Lets the audit's tests hand the subtitle search a file of their own. */
public final class HasherAccess
{
    private HasherAccess()
    {
    }

    public static String hash(FileEditor file, long length) throws Exception
    {
        return OpenSubtitlesHasher.computeHash(file, length);
    }
}
