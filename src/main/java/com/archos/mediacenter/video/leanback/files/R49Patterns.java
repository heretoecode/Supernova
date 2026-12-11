package com.archos.mediacenter.video.leanback.files;

import android.net.Uri;
import java.util.regex.Pattern;

/** R49: a window on Files' folder pattern for tests (built once, in FilesPage). */
public final class R49Patterns
{
    private R49Patterns()
    {
    }

    public static Pattern seasonFolder()
    {
        return FilesPage.SEASON_FOLDER;
    }

    public static String showFolder(Uri file)
    {
        return FilesPage.showFolder(file);
    }
}
