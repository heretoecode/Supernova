package com.archos.mediacenter.video.player;

import android.content.Context;
import android.net.Uri;

import com.archos.filecorelibrary.FileUtils;
import com.archos.mediacenter.video.diagnostics.Diagnostics;

import java.util.EnumSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Diagnostics G4 (owner, 4 Dec 2026): each open records its steps, so a failure names the step it failed at. The
 * seedbox opens of 4 Dec failed before reaching the server, and the report couldn't say so. Steps, in order: the
 * stored address; the connection and folder record it belongs to (as redacted ids, never the address); whether the
 * file is there; the connection opened; the first bytes read. Nothing here slows the open: the folder record and the
 * file check run beside it, on their own thread.
 */
final class OpenSteps
{
    enum Step
    {
        STORED_ADDRESS, FOLDER_RECORD, FILE_THERE, CONNECTION_OPENED, FIRST_BYTES
    }

    private static final ExecutorService CHECKS = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "SupernovaOpenSteps");
        thread.setDaemon(true);
        return thread;
    });

    private final EnumSet<Step> reached = EnumSet.noneOf(Step.class);
    private volatile String connectionId = "unknown";
    private volatile String folderId = "unknown";
    private volatile String fileThere = "not_checked";
    private boolean ended;

    /** The first step not reached: where an open that failed stopped. Pure. */
    synchronized Step failedAt()
    {
        for (Step step : Step.values())
            if (!reached.contains(step))
                return step;
        return Step.FIRST_BYTES;
    }

    synchronized void reached(Step step)
    {
        reached.add(step);
    }

    synchronized boolean has(Step step)
    {
        return reached.contains(step);
    }

    /** Starts the record of one open; network titles also look up their folder record and check the file is there. */
    static OpenSteps begin(Context context, Uri uri)
    {
        OpenSteps steps = new OpenSteps();
        if (uri == null)
            return steps;
        steps.reached(Step.STORED_ADDRESS);
        if (FileUtils.isLocal(uri) || context == null)
        {
            steps.connectionId = "local";
            steps.folderId = "local";
            steps.reached(Step.FOLDER_RECORD);
            steps.reached(Step.FILE_THERE);
            return steps;
        }
        Context app = context.getApplicationContext();
        CHECKS.execute(() -> steps.check(app, uri));
        return steps;
    }

    private void check(Context context, Uri uri)
    {
        String[] ids = com.archos.mediacenter.video.leanback.files.SelfRepair.recordIds(context, uri);
        connectionId = ids[0];
        folderId = ids[1];
        if (!"none".equals(folderId))
            reached(Step.FOLDER_RECORD);
        try
        {
            com.archos.filecorelibrary.MetaFile2 file = FileListingOwner.inspect(context, uri, () -> false);
            fileThere = file != null && file.isFile() ? "yes" : "no";
        }
        catch (Exception missing)
        {
            fileThere = com.archos.mediacenter.video.browser.Delete.alreadyGone(missing) ? "no" : "unknown";
        }
        if ("yes".equals(fileThere))
            reached(Step.FILE_THERE);
        Diagnostics.event("open_step", "step", "file_check", "connection", connectionId, "folder_record", folderId,
                          "file_there", fileThere, "source_kind", uri.getScheme());
    }

    /** One event for the whole open when it ends: done, or failed at a named step. */
    void ended(boolean failed, String reason, String scheme)
    {
        synchronized (this)
        {
            if (ended)
                return;
            ended = true;
        }
        Diagnostics.event(failed ? "open_failed_at" : "open_steps_done", "step",
                          (failed ? failedAt() : Step.FIRST_BYTES).name().toLowerCase(java.util.Locale.ROOT),
                          "connection", connectionId, "folder_record", folderId, "file_there", fileThere,
                          "reason", reason == null ? "" : reason, "source_kind", scheme == null ? "unknown" : scheme);
    }
}
