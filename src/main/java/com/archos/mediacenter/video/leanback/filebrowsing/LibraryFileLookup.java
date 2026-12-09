package com.archos.mediacenter.video.leanback.filebrowsing;

import android.content.Context;
import android.net.Uri;
import com.archos.mediacenter.video.browser.loader.PlainQuery;
import com.archos.mediacenter.video.browser.loader.VideoLoader;
import com.archos.mediacenter.video.browser.loader.VideosInFolderLoader;
import com.archos.mediaprovider.video.VideoStore;

/** Browser enrichment uses physical rows, independently of Library's watched/hidden display filters. */
public final class LibraryFileLookup extends VideosInFolderLoader
{
    public LibraryFileLookup(Context context, Uri folder)
    {
        super(context, databasePath(folder));
    }

    static String databasePath(Uri uri)
    {
        return "file".equalsIgnoreCase(uri.getScheme()) ? uri.getPath() : uri.toString();
    }

    public static String key(Uri uri)
    {
        return "file".equalsIgnoreCase(uri.getScheme()) ? "file:" + uri.getPath() : uri.toString();
    }

    public static String keyForDatabasePath(String path)
    {
        return path.startsWith("/") ? "file:" + path : key(Uri.parse(path));
    }

    /** R19: the rows of {@code new LibraryFileLookup(context, folder)} as a plain read, for worker threads. */
    public static PlainQuery plain(Uri folder)
    {
        String path = VideosInFolderLoader.folderPath(databasePath(folder));
        return new PlainQuery(VideoLoader.mProjection, lookupSelection(), lookupArgs(path), null);
    }

    private static String lookupSelection()
    {
        String data = VideoStore.MediaColumns.DATA;
        return data + " NOT LIKE ? ESCAPE '\\' AND " + data + " LIKE ? ESCAPE '\\'";
    }

    private static String[] lookupArgs(String folder)
    {
        // Preserve literal '%' and '_' in real folder names.
        String escaped = folder.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return new String[] {escaped + "%/%", escaped + "%"};
    }

    @Override
    public String getSelection()
    {
        return lookupSelection();
    }

    @Override
    public String[] getSelectionArgs()
    {
        // Parent loader adds the trailing slash.
        String[] original = super.getSelectionArgs();
        return lookupArgs(original[0].substring(0, original[0].length() - 3));
    }
}
