package com.archos.mediacenter.video.leanback.files;

import java.util.Locale;
import java.util.Set;

/** Folders a drive or a server keeps for itself: the folder pickers leave them out (#332). */
public final class SystemFolders
{
    private static final Set<String> ANYWHERE = Set.of(
        "lost.dir", "lost+found", "system volume information", "recycler", "recycled", "found.000", "@eadir",
        "#recycle", "#snapshot");

    private SystemFolders()
    {
    }

    /** {@code onDrive}: on this device or a drive in it, where Android keeps a folder of its own. */
    public static boolean hides(String name, boolean onDrive)
    {
        if (name == null || name.startsWith(".") || name.startsWith("$"))
        {
            return true;
        }
        String plain = name.toLowerCase(Locale.ROOT);
        return ANYWHERE.contains(plain) || onDrive && plain.equals("android");
    }
}
