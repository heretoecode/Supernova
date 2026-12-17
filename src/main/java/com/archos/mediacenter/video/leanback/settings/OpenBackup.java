package com.archos.mediacenter.video.leanback.settings;

import android.content.Context;
import android.content.Intent;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * R157 (owner, 12 Dec; files-0158-25/tv/3): a Supernova backup found while browsing Files. It is recognised by the
 * backup record inside the zip, and Restore or Details opens Settings' In This Backup page for that file.
 */
public final class OpenBackup
{
    /** The intent extra naming the backup Settings opens on arrival. */
    public static final String EXTRA = "supernova_open_backup";
    /** Backup sits on Settings' fifth page (SettingsLayout.page(5, … "Backup" …)). */
    private static final int BACKUP_PAGE = 5;

    private OpenBackup()
    {
    }

    /** True when the file is a zip holding Supernova's backup record. Reads the file: never on the main thread. */
    public static boolean isBackup(File file)
    {
        if (file == null || !file.isFile() || !file.getName().toLowerCase(Locale.ROOT).endsWith(".zip"))
        {
            return false;
        }
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(file))
        {
            return zip.getEntry("manifest.json") != null;
        }
        catch (IOException | RuntimeException unreadable)
        {
            return false;
        }
    }

    /** "Supernova backup · 12 Dec 2026 19:55 · 110 KB". Pure. */
    public static String line(long when, long bytes)
    {
        String date = new SimpleDateFormat("d MMM yyyy HH:mm", Locale.UK).format(new Date(when));
        return "Supernova backup · " + date + " · " + BackupFolder.size(bytes);
    }

    /** Settings › Backup, opening In This Backup for this file; Back returns to Files. */
    public static Intent intent(Context context, File backup)
    {
        return new Intent(context, SettingsActivity.class)
            .putExtra("supernova_settings_category", BACKUP_PAGE)
            .putExtra("supernova_settings_section", "Backup")
            .putExtra(EXTRA, backup.getAbsolutePath());
    }
}
