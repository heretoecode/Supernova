package com.archos.mediacenter.video.leanback.settings;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.utils.backup.BackupCategory;
import java.io.File;
import java.io.FileInputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Settings › System › Backup (SETTINGS.md, owner, 27 Nov 2026; `settings-v3/tv/12`–`15`, `18`): What to back up,
 * Backups folder ›, Back up now (progress and Stop in the row, "Done · …" after) and Restore › (the backups found in
 * the folder → In This Backup → Restore this backup, asks first → progress in the row → Restart now). Runs on the same
 * verified backup engine as before; no Android file picker opens.
 */
public final class BackupRows
{
    /** Android has been asked to start the app again: this one ends. */
    private static Runnable end = () -> Runtime.getRuntime().exit(0);

    private final PreferenceFragmentCompat fragment;
    private final SharedPreferences prefs;
    private BackupOperationModel model;
    private boolean restoring;
    private File pending;
    /** R15: the file the press is saving now (taken from {@code pending} once). */
    private File saving;
    /** The backup In This Backup is showing (`14b`). */
    private File reviewing;

    private BackupRows(PreferenceFragmentCompat fragment)
    {
        this.fragment = fragment;
        this.prefs = PreferenceManager.getDefaultSharedPreferences(fragment.requireContext());
    }

    static void install(PreferenceFragmentCompat fragment, PreferenceGroup into)
    {
        new BackupRows(fragment).add(into);
    }

    private void add(PreferenceGroup into)
    {
        Context c = fragment.requireContext();
        ListPreference what = new ListPreference(c);
        what.setKey(BackupFolder.WHAT);
        what.setTitle("What to back up");
        what.setEntries(BackupFolder.WHAT_NAMES);
        what.setEntryValues(BackupFolder.WHAT_VALUES);
        what.setDefaultValue(BackupFolder.WHAT_VALUES[0]);
        // P82 (owner, 4 Dec): stepping onto Choose only picks it; OK on the row opens the groups.
        what.setOnPreferenceClickListener(p -> {
            if (BackupFolder.WHAT_VALUES[2].equals(what.getValue()))
            {
                chooseGroups();
            }
            return true;
        });
        into.addPreference(what);
        ListPreference automatic = new ListPreference(c);
        automatic.setKey(AutoBackup.KEY);
        automatic.setTitle("Back up automatically");
        automatic.setEntries(AutoBackup.NAMES);
        automatic.setEntryValues(AutoBackup.VALUES);
        automatic.setDefaultValue("week");
        into.addPreference(automatic);
        Preference folder = new Preference(c);
        folder.setKey(BackupFolder.KEY);
        folder.setTitle("Backups folder");
        folder.setSummaryProvider(p -> BackupFolder.label(BackupFolder.folder(c)));
        folder.setOnPreferenceClickListener(p -> {
            FolderChooser.show(c, FolderChooser.BACKUPS, BackupFolder.folder(c), chosen -> {
                BackupFolder.use(c, chosen);
            });
            return true;
        });
        into.addPreference(folder);
        Preference now = new Preference(c);
        now.setKey(BackupFolder.NOW);
        now.setTitle("Back up now");
        now.setSummary("Saves a backup in the backups folder.");
        now.setOnPreferenceClickListener(p -> {
            backUpNow();
            return true;
        });
        into.addPreference(now);
        Preference restore = new Preference(c);
        restore.setKey(BackupFolder.RESTORE);
        restore.setTitle("Restore");
        restore.setSummary("Puts back what a backup holds.");
        restore.setOnPreferenceClickListener(p -> {
            // `15`: while a restore runs, OK is Stop; once it is done, OK is Restart now.
            if (restoring && model().isBusy())
            {
                model().cancel();
            }
            else if (prefs.getLong(BackupFolder.RESTORED_AT, 0) > 0)
            {
                prefs.edit().remove(BackupFolder.RESTORED_AT).apply();
                restart(c);
            }
            else
            {
                restoreList();
            }
            return true;
        });
        into.addPreference(restore);
        openFromFiles();
    }

    /**
     * R157: Files' Restore or Details on a backup opens Settings here with that file named; In This Backup opens for
     * it once, then the request is cleared so a rebuild of the page doesn't open it again.
     */
    private void openFromFiles()
    {
        android.content.Intent intent = fragment.requireActivity().getIntent();
        String path = intent.getStringExtra(OpenBackup.EXTRA);
        if (path == null)
        {
            return;
        }
        intent.removeExtra(OpenBackup.EXTRA);
        File backup = new File(path);
        if (backup.isFile())
        {
            open(backup);
        }
    }

    private BackupOperationModel model()
    {
        if (model == null)
        {
            FragmentActivity activity = fragment.requireActivity();
            model = new ViewModelProvider(activity).get(BackupOperationModel.class);
            model.states().observe(fragment, this::render);
        }
        return model;
    }

    /** "Choose": the groups with ticks, floating on the right (`18` left). */
    private void chooseGroups()
    {
        Set<String> saved = prefs.getStringSet(BackupFolder.GROUPS, new LinkedHashSet<>(List.of("0", "1", "2", "3")));
        Set<Integer> ticked = new HashSet<>();
        for (String index : saved)
        {
            ticked.add(Integer.parseInt(index));
        }
        String[] labels = new String[BackupFolder.GROUP_NAMES.length];
        for (int i = 0; i < labels.length; i++)
        {
            labels[i] = BackupFolder.GROUP_NAMES[i];
        }
        android.app.Dialog[] shown = new android.app.Dialog[1];
        shown[0] = PreviewDialog.choose(fragment.requireContext(), "What to back up", labels, 0, ticked, false,
                                        index -> {
                                            if (!ticked.remove(index))
                                            {
                                                ticked.add(index);
                                            }
                                            Set<String> keep = new LinkedHashSet<>();
                                            for (Integer at : ticked)
                                            {
                                                keep.add(String.valueOf(at));
                                            }
                                            prefs.edit().putStringSet(BackupFolder.GROUPS, keep).apply();
                                            PreviewDialog.updateChecks(shown[0], ticked);
                                        });
    }

    private void backUpNow()
    {
        BackupOperationModel engine = model();
        if (engine.isBusy())
        {
            engine.cancel();
            return;
        }
        Set<BackupCategory> selected = BackupFolder.selected(prefs);
        if (selected.isEmpty())
        {
            status(BackupFolder.STATUS, "Nothing chosen to back up");
            return;
        }
        restoring = false;
        File folder = BackupFolder.folder(fragment.requireContext());
        pending = new File(folder, BackupFolder.fileName(System.currentTimeMillis()));
        status(BackupFolder.STATUS, "Backing up…");
        progress(BackupFolder.PROGRESS, 25);
        engine.create(selected);
    }

    /** The backups in the folder, newest first, with the plain line at the foot. */
    private void restoreList()
    {
        Context c = fragment.requireContext();
        File folder = BackupFolder.folder(c);
        List<File> found = BackupFolder.backups(folder);
        String where = BackupFolder.label(folder);
        if (found.isEmpty())
        {
            PreviewDialog.message(c, "Restore", "No backups yet. Back up now, or copy one from another device into "
                                                    + where + ".", false, new String[] {"Close"}, 0, index -> {
                                                    });
            return;
        }
        List<String> labels = new ArrayList<>();
        List<String> icons = new ArrayList<>();
        // R191 (owner, 14 Dec): the list says what it is for, in the §5 heading style.
        labels.add(RESTORE_HEADING);
        icons.add(null);
        for (File backup : found)
        {
            labels.add(BackupFolder.describe(backup));
            icons.add(restoreIcon(backup.getName()));
        }
        icons.add(null);
        icons.add(null);
        labels.add("— ");
        labels.add(PreviewDialog.NOTE + "Backups from another device: copy them into " + where
                   + " and they appear here.");
        PreviewDialog.choose(c, "Restore", labels.toArray(new String[0]), icons.toArray(new String[0]), 1,
                             index -> {
                                 int backup = index - 1;
                                 if (backup >= 0 && backup < found.size())
                                 {
                                     open(found.get(backup));
                                 }
                             });
    }

    static final String RESTORE_HEADING = "— Restore which backup?";

    /**
     * R190 (owner, 14 Dec): which backup is which at a glance: one made automatically has the clock with its arrow,
     * one you made the save icon (they all had the same clock).
     */
    public static String restoreIcon(String fileName)
    {
        return fileName != null && fileName.startsWith(AutoBackup.PREFIX) ? "history" : "save";
    }

    private void open(File backup)
    {
        restoring = true;
        reviewing = backup;
        prefs.edit().remove(BackupFolder.RESTORED_AT).apply();
        status(BackupFolder.RESTORE_STATUS, "Reading the backup…");
        try
        {
            model().open(new FileInputStream(backup));
        }
        catch (Exception unreadable)
        {
            status(BackupFolder.RESTORE_STATUS, "This backup could not be read");
        }
    }

    /**
     * "In This Backup" (`14b`): a panel beside the Restore row with what the backup holds, then Restore this backup,
     * which asks first; Back closes it and nothing changes.
     */
    private void inThisBackup(BackupOperationModel.State state, boolean legacy)
    {
        Context c = fragment.requireContext();
        status(BackupFolder.RESTORE_STATUS, "");
        progress(BackupFolder.RESTORE_PROGRESS, -1);
        long when = reviewing != null ? reviewing.lastModified() : System.currentTimeMillis();
        long bytes = reviewing != null ? reviewing.length() : 0;
        String[] made = reviewing != null ? BackupFolder.describe(reviewing).split("\n") : new String[0];
        String line = made.length > 1 ? made[1] : BackupFolder.size(bytes);
        String heading = InThisBackupPanel.heading(when, System.currentTimeMillis());
        android.view.View row = fragment.getView() == null ? null
            : fragment.getView().findViewWithTag("settings.preference." + BackupFolder.RESTORE);
        InThisBackupPanel.show(c, row, heading, InThisBackupPanel.made(line),
                               InThisBackupPanel.parts(state.categories), () -> {
                                   status(BackupFolder.RESTORE_STATUS, "Restoring…");
                                   progress(BackupFolder.RESTORE_PROGRESS, 30);
                                   if (legacy)
                                   {
                                       model().confirmLegacy();
                                   }
                                   else
                                   {
                                       model().preview(state.categories);
                                   }
                               }, () -> model().closeReview());
    }

    private void progress(String key, int percent)
    {
        prefs.edit().putInt(key, percent).apply();
    }

    private void render(BackupOperationModel.State state)
    {
        if (state == null || !fragment.isAdded())
        {
            return;
        }
        switch (state.phase)
        {
            case EXPORT_READY:
                // R15 (0.158.20): "ready" can be delivered more than once (the page coming back); the press's file
                // is taken once, so one press saves one backup.
                if (pending != null)
                {
                    saving = pending;
                    pending = null;
                    status(BackupFolder.STATUS, "Saving…");
                    progress(BackupFolder.PROGRESS, 60);
                    model().publish(BackupFolder.destination(saving));
                }
                break;
            case EXPORTED:
                progress(BackupFolder.PROGRESS, -1);
                status(BackupFolder.STATUS, "Done · saved at " + clock() + " · " + (saving == null ? ""
                                                                                   : saving.getName()));
                saving = null;
                break;
            case REVIEW:
                inThisBackup(state, false);
                break;
            case LEGACY_PREVIEW:
                inThisBackup(state, true);
                break;
            case RESTORE_PREVIEW:
                progress(BackupFolder.RESTORE_PROGRESS, 60);
                model().confirm();
                break;
            case RESTORING:
            case RESTORING_LEGACY:
                progress(BackupFolder.RESTORE_PROGRESS, 80);
                status(BackupFolder.RESTORE_STATUS, "Restoring…");
                break;
            case RESTORED:
                // `15`: Done · restart to finish, Restart now in the row; the row's line says when it was restored.
                progress(BackupFolder.RESTORE_PROGRESS, -1);
                prefs.edit().putLong(BackupFolder.RESTORED_AT, System.currentTimeMillis()).apply();
                status(BackupFolder.RESTORE_STATUS, "");
                break;
            case FAILED:
            case CANCELLED:
                String line = state.phase == BackupOperationModel.Phase.CANCELLED ? "Stopped" : "Didn't finish";
                status(restoring ? BackupFolder.RESTORE_STATUS : BackupFolder.STATUS, line + " · " + state.message);
                progress(restoring ? BackupFolder.RESTORE_PROGRESS : BackupFolder.PROGRESS, -1);
                pending = null;
                saving = null;
                break;
            default:
                if (model().isBusy() && state.message != null && !state.message.isEmpty())
                {
                    status(restoring ? BackupFolder.RESTORE_STATUS : BackupFolder.STATUS, state.message);
                }
                break;
        }
    }

    public static void restart(Context c)
    {
        Intent start = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if (start == null)
        {
            return;
        }
        start.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        c.startActivity(start);
        written(c);
        end.run();
    }

    /**
     * #425: a change just made is written within moments, but the app ends before that: after the restart the row still
     * said Restart now, and no other backup could be restored. An empty commit waits for the changes before it.
     */
    private static void written(Context c)
    {
        PreferenceManager.getDefaultSharedPreferences(c).edit().commit();
    }

    /** R327: a test that let the app end itself took the whole test program with it. */
    public static void endForTest(Runnable instead)
    {
        end = instead;
    }

    private void status(String key, String line)
    {
        prefs.edit().putString(key, line).apply();
    }

    private static String clock()
    {
        return new SimpleDateFormat("HH:mm", Locale.UK).format(new Date());
    }
}
