package com.archos.mediacenter.video.leanback.onboarding;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.archos.mediacenter.video.data.BackgroundWork;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.files.FilesPage;
import com.archos.mediacenter.video.leanback.settings.BackupFolder;
import com.archos.mediacenter.video.leanback.settings.BackupOperationModel;
import com.archos.mediacenter.video.leanback.settings.InThisBackupPanel;
import com.archos.mediacenter.video.leanback.settings.OpenBackup;
import com.archos.mediacenter.video.utils.backup.BackupCounts;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * Restore on a new install (ONBOARDING.md {@code 06}–{@code 09}): the backups found, the one being looked at, and the
 * restore itself, on the same checked engine as Settings › Backup. Nothing asks "are you sure?": nothing is here yet
 * to lose.
 */
final class OnboardingRestore
{
    enum Moved
    {
        FOUND,
        READ,
        PROGRESS,
        RESTORED,
        FAILED
    }

    static final class Found
    {
        final File file;
        final BackupFolder.Facts facts;

        Found(File file)
        {
            this.file = file;
            facts = BackupFolder.facts(file);
        }

        private String mark()
        {
            return file.getPath() + ":" + file.lastModified() + ":" + file.length();
        }
    }

    /** How many folders deep a USB drive is searched: Download › Supernova › Backups is three. */
    private static final int DEEP = 3;
    private static final int MOST_FOLDERS = 2000;

    private final Context context;
    private final Consumer<Moved> moved;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final BackupOperationModel engine;
    private List<Found> backups = Collections.emptyList();
    private File folder;
    /** The drive being looked at, by name; null for the backups folder. */
    private String drive;
    private Found opened;
    private String said = "";
    private int percent;
    private int looking;
    private boolean busy;

    OnboardingRestore(Context context, Consumer<Moved> moved)
    {
        this.context = context;
        this.moved = moved;
        folder = BackupFolder.folder(context);
        FragmentActivity activity = (FragmentActivity) context;
        engine = new ViewModelProvider(activity).get(BackupOperationModel.class);
        engine.states().observe(activity, (Observer<BackupOperationModel.State>) this::changed);
        engine.progress().observe(activity, now -> {
            percent = Math.max(percent, now);
            moved.accept(Moved.PROGRESS);
        });
    }

    List<Found> backups()
    {
        return backups;
    }

    Found opened()
    {
        return opened;
    }

    int percent()
    {
        return percent;
    }

    /** A plain line on what went wrong, or that a look found nothing; empty most of the time. */
    String said()
    {
        return said;
    }

    boolean onDrive()
    {
        return drive != null;
    }

    /** "Download › Supernova › Backups", or the drive's name. */
    String place()
    {
        return drive != null ? drive : BackupFolder.label(folder);
    }

    /** Looks in another folder, or (with its name) all over a USB drive. */
    void lookIn(File place, String driveName)
    {
        folder = place;
        drive = driveName;
        look(Collections.emptyList(), true);
    }

    /** Looks again; the page hears only when something changed, or when it was asked for. */
    void look(List<FilesPage.Device> drives, boolean asked)
    {
        if (busy && !asked)
        {
            return;
        }
        busy = true;
        int request = ++looking;
        File place = folder;
        boolean wholeDrive = drive != null;
        BackgroundWork.read(() -> found(place, wholeDrive), now -> {
            if (request != looking)
            {
                return;
            }
            busy = false;
            boolean changed = !marks(now).equals(marks(backups));
            backups = now;
            said = asked && now.isEmpty() ? "Nothing found in " + place() + "." : asked || changed ? "" : said;
            if (changed || asked)
            {
                Diagnostics.event("onboarding_backups", "found", now.size(), "on_drive", wholeDrive);
                moved.accept(Moved.FOUND);
            }
        });
    }

    private static List<String> marks(List<Found> found)
    {
        List<String> marks = new ArrayList<>();
        for (Found one : found)
        {
            marks.add(one.mark());
        }
        return marks;
    }

    /** The backups in the folder; on a drive, every one down to three folders deep. Newest first. */
    static List<Found> found(File place, boolean wholeDrive)
    {
        List<Found> found = new ArrayList<>();
        if (!wholeDrive)
        {
            for (File file : BackupFolder.backups(place))
            {
                found.add(new Found(file));
            }
        }
        else
        {
            List<File> level = Collections.singletonList(place);
            int folders = 0;
            for (int depth = 0; depth <= DEEP && folders < MOST_FOLDERS; depth++)
            {
                List<File> next = new ArrayList<>();
                for (File folder : level)
                {
                    folders++;
                    for (File file : BackupFolder.backups(folder))
                    {
                        if (OpenBackup.isBackup(file))
                        {
                            found.add(new Found(file));
                        }
                    }
                    File[] inside = depth == DEEP ? null : folder.listFiles(
                        one -> one.isDirectory() && !one.getName().startsWith(".") && !one.getName().equals("Android"));
                    if (inside != null)
                    {
                        Collections.addAll(next, inside);
                    }
                }
                level = next;
            }
        }
        found.sort((a, b) -> Long.compare(b.facts.when, a.facts.when));
        return found;
    }

    void open(Found backup)
    {
        if (engine.isBusy())
        {
            return;
        }
        opened = backup;
        said = "";
        percent = 0;
        try
        {
            engine.open(new FileInputStream(backup.file));
        }
        catch (IOException | RuntimeException unreadable)
        {
            Diagnostics.error("onboarding_backup_unreadable", unreadable);
            failed("This backup could not be read.");
        }
    }

    /** Choose another: the opened backup is let go of. */
    void close()
    {
        opened = null;
        if (!engine.isBusy())
        {
            engine.closeReview();
        }
    }

    /** What the opened backup holds, each part with how much ({@code 07}); a part it hasn't says so. */
    List<String[]> parts()
    {
        BackupCounts counts = engine.counts();
        List<String[]> parts = new ArrayList<>();
        List<String[]> plain = InThisBackupPanel.parts(engine.current().categories);
        String[] amounts = counts == null
            ? new String[5]
            : new String[] {null, counts.rowsAndPages(), counts.history(), counts.matchesAndHidden(),
                            counts.servers()};
        for (int i = 0; i < amounts.length; i++)
        {
            String[] part = plain.get(i);
            parts.add(new String[] {part[0], amounts[i] == null ? part[1] : amounts[i]});
        }
        return parts;
    }

    void restore()
    {
        percent = 0;
        BackupOperationModel.State now = engine.current();
        if (now.phase == BackupOperationModel.Phase.LEGACY_PREVIEW)
        {
            engine.confirmLegacy();
        }
        else
        {
            engine.preview(now.categories);
        }
    }

    private void changed(BackupOperationModel.State state)
    {
        if (opened == null)
        {
            return;
        }
        switch (state.phase)
        {
            case REVIEW:
            case LEGACY_PREVIEW:
                moved.accept(Moved.READ);
                break;
            case RESTORE_PREVIEW:
                engine.confirm();
                break;
            case RESTORED:
                percent = 100;
                moved.accept(Moved.RESTORED);
                break;
            case FAILED:
            case CANCELLED:
                failed(percent > 0 ? "The restore did not finish. " + state.message
                                   : "This backup could not be read. Nothing was changed.");
                break;
            default:
                break;
        }
    }

    private void failed(String words)
    {
        said = words;
        opened = null;
        main.post(() -> moved.accept(Moved.FAILED));
    }
}
