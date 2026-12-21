package com.archos.mediacenter.video.utils;

import android.content.Context;
import androidx.preference.PreferenceManager;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Settings › Subtitles › Custom fonts folder: the fonts in the chosen folder are copied into the app's own store, so
 * they are still there when the drive they came from isn't. The player's subtitle engine reads only the store.
 */
public final class SubtitleFontsFolderSync {

    private static final Logger log = LoggerFactory.getLogger(SubtitleFontsFolderSync.class);

    private static final String STORE = "subtitle_fonts";

    /** What the subtitle engine can use; the same list as has_font_ext() in sub_format_ssa.c. */
    private static final Set<String> FONTS = Set.of("ttf", "otf", "ttc");

    private SubtitleFontsFolderSync() {
    }

    /** The app's own copy of the fonts (made or not); it goes only with the app's data. */
    public static File getFontsStoreDir(Context context) {
        return new File(context.getFilesDir(), STORE);
    }

    /** The folder chosen in Settings, or null when none is. */
    public static File chosenFolder(Context context) {
        String path = PreferenceManager.getDefaultSharedPreferences(context)
                          .getString(VideoPreferencesCommon.KEY_SUBTITLE_FONTS_FOLDER_URI, null);
        return path == null || !path.startsWith("/") ? null : new File(path);
    }

    /**
     * Brings the store up to date with the folder: nothing is copied when the same fonts are already there. Returns
     * how many fonts the store holds, or -1 when the folder can't be read (the store is then left alone). Reads
     * files, so never on the main thread.
     */
    public static int sync(Context context, File folder) {
        List<File> wanted = fonts(folder);
        if (wanted == null) {
            log.warn("sync: the fonts folder can't be read; the fonts copied before stay");
            return -1;
        }
        File store = getFontsStoreDir(context);
        if (same(wanted, store))
            return wanted.size();
        if (!store.isDirectory() && !store.mkdirs())
            return -1;
        File[] old = store.listFiles();
        if (old != null)
            for (File font : old)
                if (!font.delete())
                    log.warn("sync: an old copy of a font could not be removed");
        int copied = 0;
        for (File font : wanted) {
            File copy = new File(store, font.getName());
            try {
                Files.copy(font.toPath(), copy.toPath());
                Files.setLastModifiedTime(copy.toPath(), FileTime.fromMillis(font.lastModified()));
                copied++;
            } catch (IOException | RuntimeException failed) {
                log.warn("sync: a font could not be copied", failed);
            }
        }
        return copied;
    }

    /** The font files directly in a folder, or null when it can't be read. */
    private static List<File> fonts(File folder) {
        File[] inside = folder == null ? null : folder.listFiles();
        if (inside == null)
            return null;
        List<File> fonts = new ArrayList<>();
        for (File file : inside) {
            String name = file.getName();
            String kind = name.substring(name.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
            if (file.isFile() && FONTS.contains(kind))
                fonts.add(file);
        }
        return fonts;
    }

    private static boolean same(List<File> wanted, File store) {
        String[] kept = store.list();
        if (kept == null || kept.length != wanted.size())
            return false;
        for (File font : wanted) {
            File copy = new File(store, font.getName());
            // Some drives keep times only to two seconds.
            if (copy.length() != font.length() || Math.abs(copy.lastModified() - font.lastModified()) > 2000)
                return false;
        }
        return true;
    }

    /** What the player hands the subtitle engine: the store's path, or null with no folder chosen or no fonts. */
    public static String getFontsStorePath(Context context) {
        if (chosenFolder(context) == null)
            return null;
        File store = getFontsStoreDir(context);
        String[] fonts = store.list();
        return fonts != null && fonts.length > 0 ? store.getAbsolutePath() : null;
    }
}
