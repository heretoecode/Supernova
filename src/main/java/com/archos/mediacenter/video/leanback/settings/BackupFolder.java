package com.archos.mediacenter.video.leanback.settings;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Environment;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.utils.backup.BackupCategory;
import com.archos.mediacenter.video.utils.backup.VerifiedBackupPublication;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Settings › System › Backup (SETTINGS.md; owner, 27 Nov 2026): backups are saved in one folder, Download › Supernova ›
 * Backups unless changed, and Restore lists every backup found there, newest first, including one copied in by hand.
 */
public final class BackupFolder
{
    static final String KEY = "supernova_backups_folder";
    static final String WHAT = "supernova_backup_what";
    static final String GROUPS = "supernova_backup_groups";
    static final String STATUS = "supernova_backup_status";
    static final String RESTORE_STATUS = "supernova_restore_status";
    static final String NOW = "supernova_backup_now";
    static final String RESTORE = "supernova_restore";
    /** `15`: how far a backup or restore has gone (0–100), shown as a bar in its row; -1 when none is running. */
    static final String PROGRESS = "supernova_backup_progress";
    static final String RESTORE_PROGRESS = "supernova_restore_progress";
    /** `15`: when the last restore finished; while set, the Restore row offers Restart now. */
    public static final String RESTORED_AT = "supernova_restore_done";
    static final String[] WHAT_VALUES = {"everything", "settings", "choose"};
    static final String[] WHAT_NAMES = {"Everything", "Settings only", "Choose"};

    /** The six groups of "Choose" (SETTINGS.md › System), each with the line on what it holds. */
    public static final String[] GROUP_NAMES = {"Settings", "Home rows and library pages", "Viewing history",
                                         "Fixed matches and hidden titles", "Connections"};
    static final String[] GROUP_LINES = {"Every choice on these tabs.",
                                         "Your Home rows, own library pages, pinned titles and playlists.",
                                         "What you watched, where you stopped, bookmarks, users and tags.",
                                         "Titles you matched by hand, hidden titles and preferred versions.",
                                         "Your connections, without usernames or passwords."};

    private BackupFolder()
    {
    }

    static File defaultFolder()
    {
        File download = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
        return new File(new File(download, "Supernova"), "Backups");
    }

    public static File folder(Context context)
    {
        String saved = PreferenceManager.getDefaultSharedPreferences(context).getString(KEY, "");
        return saved.isEmpty() ? defaultFolder() : new File(saved);
    }

    public static void use(Context context, File folder)
    {
        PreferenceManager.getDefaultSharedPreferences(context).edit().putString(KEY, folder.getPath()).apply();
    }

    /** "Download › Supernova › Backups": the folder named from the device's storage down. */
    public static String label(File folder)
    {
        String path = folder.getPath();
        String storage = Environment.getExternalStorageDirectory().getPath();
        String publicRoot = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).getParent();
        for (String root : new String[] {publicRoot, storage})
        {
            if (root != null && path.startsWith(root + "/"))
            {
                path = path.substring(root.length());
                break;
            }
        }
        List<String> parts = new ArrayList<>();
        for (String part : path.split("/"))
        {
            if (!part.isEmpty())
            {
                parts.add(part);
            }
        }
        return parts.isEmpty() ? "This device" : String.join(" › ", parts);
    }

    /** Every backup in the folder (a .zip), newest first. Pure apart from reading the folder. */
    public static List<File> backups(File folder)
    {
        List<File> found = new ArrayList<>();
        File[] files = folder.listFiles();
        if (files == null)
        {
            return found;
        }
        for (File file : files)
        {
            if (file.isFile() && file.getName().toLowerCase(Locale.ROOT).endsWith(".zip"))
            {
                found.add(file);
            }
        }
        Collections.sort(found, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        return found;
    }

    /** Restore's line on the row: "3 backups", "1 backup", "None yet". */
    static String count(int backups)
    {
        if (backups == 0)
        {
            return "None yet";
        }
        return backups == 1 ? "1 backup" : backups + " backups";
    }

    /** A new backup's file name: "Supernova backup 2026-12-03 1240.zip". */
    static String fileName(long time)
    {
        return "Supernova backup " + new SimpleDateFormat("yyyy-MM-dd HHmm", Locale.ROOT).format(new Date(time))
            + ".zip";
    }

    /** What a backup says about itself without being opened whole: when, by which version, what it holds, its size. */
    public static final class Facts
    {
        public final long when;
        public final String version;
        public final String what;
        public final long bytes;

        Facts(long when, String version, String what, long bytes)
        {
            this.when = when;
            this.version = version;
            this.what = what;
            this.bytes = bytes;
        }
    }

    /**
     * P98 (owner, 4 Dec 2026): a backup in Restore's list, two lines: "Thu 4 Dec · 10:36", then "0.158.19 ·
     * Everything · 124 KB" (the version that made it, what it holds, its size). Read from the backup's manifest;
     * an unreadable one shows its date and size only.
     */
    static String describe(File backup)
    {
        Facts facts = facts(backup);
        return describe(facts.when, facts.version, facts.what, facts.bytes);
    }

    /** Reads the file: never on the main thread for more than a few. */
    public static Facts facts(File backup)
    {
        long when = backup.lastModified();
        String version = null;
        String what = null;
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(backup))
        {
            java.util.zip.ZipEntry entry = zip.getEntry("manifest.json");
            if (entry != null && entry.getSize() < 64 * 1024)
            {
                org.json.JSONObject manifest = new org.json.JSONObject(words(zip, entry));
                version = manifest.optString("applicationVersion", null);
                when = manifest.optLong("createdUtc", when);
                what = held(manifest.optJSONArray("categories"));
            }
        }
        catch (IOException | org.json.JSONException | RuntimeException unreadable)
        {
            // Date and size only.
        }
        return new Facts(when, version, what, backup.length());
    }

    private static String words(java.util.zip.ZipFile zip, java.util.zip.ZipEntry entry) throws IOException
    {
        try (InputStream in = zip.getInputStream(entry))
        {
            byte[] bytes = new byte[(int) Math.max(0, entry.getSize())];
            int read = 0;
            while (read < bytes.length)
            {
                int got = in.read(bytes, read, bytes.length - read);
                if (got < 0)
                {
                    break;
                }
                read += got;
            }
            return new String(bytes, 0, read, java.nio.charset.StandardCharsets.UTF_8);
        }
    }

    private static String held(org.json.JSONArray categories)
    {
        if (categories == null)
        {
            return null;
        }
        Set<String> names = new LinkedHashSet<>();
        for (int i = 0; i < categories.length(); i++)
        {
            org.json.JSONObject category = categories.optJSONObject(i);
            names.add(category != null ? category.optString("id") : categories.optString(i));
        }
        return what(names);
    }

    /** P98: the two lines. Pure. */
    static String describe(long when, String version, String what, long bytes)
    {
        String first = new SimpleDateFormat("EEE d MMM · HH:mm", Locale.UK).format(new Date(when));
        List<String> second = new ArrayList<>();
        if (version != null && !version.isEmpty())
            second.add(version);
        if (what != null && !what.isEmpty())
            second.add(what);
        second.add(size(bytes));
        return first + "\n" + String.join(" · ", second);
    }

    /** P98: under 1 MB in KB ("124 KB"); from 1 MB with one decimal ("1.4 MB"). Pure. */
    public static String size(long bytes)
    {
        if (bytes < 1024L * 1024)
            return Math.max(1, Math.round(bytes / 1024.0)) + " KB";
        return String.format(Locale.UK, "%.1f MB", bytes / (1024.0 * 1024.0));
    }

    /** "Everything", "Settings only" or "Some things", from the categories a backup holds. Pure. */
    static String what(Set<String> held)
    {
        Set<String> everything = new LinkedHashSet<>();
        for (BackupCategory category : com.archos.mediacenter.video.utils.backup.BackupSelection.categories(
                 com.archos.mediacenter.video.utils.backup.BackupSelection.Preset.EVERYTHING,
                 EnumSet.noneOf(BackupCategory.class)))
            everything.add(category.name());
        if (held.containsAll(everything))
            return "Everything";
        boolean settingsOnly = !held.isEmpty();
        for (BackupCategory category : BackupCategory.values())
            if (held.contains(category.name()) && category.settings() == null)
                settingsOnly = false;
        return settingsOnly ? "Settings only" : "Some things";
    }

    /** What "What to back up" selects: Everything, Settings only, or the chosen groups. */
    static Set<BackupCategory> selected(SharedPreferences prefs)
    {
        String what = prefs.getString(WHAT, WHAT_VALUES[0]);
        Set<BackupCategory> chosen = EnumSet.noneOf(BackupCategory.class);
        if (WHAT_VALUES[1].equals(what))
        {
            for (BackupCategory category : BackupCategory.values())
            {
                if (category.settings() != null)
                {
                    chosen.add(category);
                }
            }
            return chosen;
        }
        if (!WHAT_VALUES[2].equals(what))
        {
            return com.archos.mediacenter.video.utils.backup.BackupSelection.categories(
                com.archos.mediacenter.video.utils.backup.BackupSelection.Preset.EVERYTHING, chosen);
        }
        Set<String> groups = prefs.getStringSet(GROUPS, new LinkedHashSet<>(List.of("0", "1", "2", "3")));
        for (BackupCategory category : BackupCategory.values())
        {
            if (groups.contains(String.valueOf(group(category))))
            {
                chosen.add(category);
            }
        }
        return chosen;
    }

    /** The group a category belongs to (0–4, as GROUP_NAMES). */
    static int group(BackupCategory category)
    {
        if (category.settings() != null)
        {
            return 0;
        }
        switch (category)
        {
            case HOME:
            case CUSTOM_PAGES:
            case PINNED:
            case PLAYLISTS:
            case WATCH_NEXT:
                return 1;
            case CONTINUE_CHOICES:
            case POSITIONS:
            case TITLE_PLAYBACK:
            case HISTORY:
            case BOOKMARKS:
            case PEOPLE:
                return 2;
            case SOURCES:
            case LOCATIONS:
                return 4;
            default:
                return 3;
        }
    }

    /** Writes the backup straight into the folder; only a file this backup made is ever removed. */
    static VerifiedBackupPublication.Destination destination(File target)
    {
        return new VerifiedBackupPublication.Destination()
        {
            private boolean created;

            @Override
            public OutputStream openWrite() throws IOException
            {
                File parent = target.getParentFile();
                if (parent != null && !parent.isDirectory() && !parent.mkdirs())
                {
                    throw new IOException("The backups folder could not be made");
                }
                created = !target.exists();
                return new FileOutputStream(target);
            }

            @Override
            public InputStream openRead() throws IOException
            {
                return new FileInputStream(target);
            }

            @Override
            public boolean removeIncomplete()
            {
                return created && target.delete();
            }
        };
    }
}
