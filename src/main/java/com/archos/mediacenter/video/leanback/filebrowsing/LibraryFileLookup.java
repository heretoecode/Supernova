package com.archos.mediacenter.video.leanback.filebrowsing;

import android.net.Uri;
import com.archos.mediacenter.video.data.LibraryRows;
import com.archos.mediacenter.video.data.LibraryRead;
import com.archos.mediaprovider.video.VideoStore;

/** Browser enrichment uses physical rows, independently of Library's watched/hidden display filters. */
public final class LibraryFileLookup
{
    private LibraryFileLookup()
    {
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

    /** The library rows of the files directly in a folder. */
    public static LibraryRead plain(Uri folder)
    {
        String path = LibraryRows.folderPath(databasePath(folder));
        return new LibraryRead(LibraryRows.videoColumns(), lookupSelection(), lookupArgs(path), null);
    }

    private static String lookupSelection()
    {
        String data = VideoStore.MediaColumns.DATA;
        return data + " NOT LIKE ? ESCAPE '\\' AND " + data + " LIKE ? ESCAPE '\\'"
            + LibraryRows.UNDER;
    }

    private static String[] lookupArgs(String folder)
    {
        // Preserve literal '%' and '_' in real folder names.
        String escaped = folder.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return new String[] {escaped + "%/%", escaped + "%", folder, folder + LibraryRows.LAST};
    }
}
