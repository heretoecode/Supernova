package com.archos.mediacenter.video.diagnostics;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;

import androidx.preference.PreferenceManager;

import java.io.OutputStream;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Settings › System › Diagnostics › Save a diagnostic report (page sheet SETTINGS.md): saved in the row itself, no
 * Android file picker. The ZIP goes to Download › Supernova › Diagnostics (owner, 4 Dec 2026; backups stay in
 * Download › Supernova › Backups), made if missing; the row reads "Saving…", then "Done · saved at 23:51".
 */
public final class DiagnosticReportSaver {
    /** The row's live second line; empty when nothing has been saved in this run of the app. */
    public static final String STATUS = "supernova_diagnostic_report_status";
    public static final String FOLDER = "Download/Supernova/Diagnostics";
    /** The folder in words, for the row and the notice. */
    public static final String FOLDER_WORDS = "Download › Supernova › Diagnostics";

    private DiagnosticReportSaver() {
    }

    public static void save(Context context) {
        Context app = context.getApplicationContext();
        status(app, "Saving…");
        new Thread(() -> {
            boolean saved = false;
            try {
                saved = write(app, "", true);
            } catch (Exception failure) {
                Diagnostics.error("diagnostic_export_failed", failure);
            }
            String time = DateFormat.getTimeInstance(DateFormat.SHORT).format(new Date());
            status(app, saved ? "Done · saved at " + time + " in " + FOLDER_WORDS + " · never includes passwords"
                              : "Couldn't save the report. Try again.");
        }, "DiagnosticReportSaver").start();
    }

    /**
     * Writes one report; {@code after} goes on the end of its name. Only the owner's own save starts the next report's
     * window: one that saves itself (0.160.6) leaves the owner's next report covering everything.
     */
    static boolean write(Context app, String after, boolean owners) throws Exception {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q)
            return false;
        String name = "Supernova Diagnostics - "
            + new SimpleDateFormat("yyyy-MM-dd HH-mm-ss", Locale.ROOT).format(new Date()) + after + ".zip";
        ContentValues values = values(name);
        ContentResolver resolver = app.getContentResolver();
        Uri target = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        if (target == null)
            return false;
        long started = android.os.SystemClock.elapsedRealtime();
        int files;
        long bytes;
        try (OutputStream raw = resolver.openOutputStream(target, "w")) {
            if (raw == null)
                return false;
            Counted out = new Counted(raw);
            files = Diagnostics.export(app, out);
            bytes = out.bytes;
        }
        values.clear();
        values.put(MediaStore.MediaColumns.IS_PENDING, 0);
        resolver.update(target, values, null, null);
        if (owners)
            Diagnostics.reportSaved();
        // R171: one event per save with its time taken, size and file count (was only the status line's text).
        Diagnostics.event("report_saved", "took_ms", android.os.SystemClock.elapsedRealtime() - started,
                          "bytes", bytes, "files", files, "by", owners ? "owner" : "itself");
        return true;
    }

    /** Counts the bytes written to the report. */
    static final class Counted extends java.io.FilterOutputStream {
        long bytes;

        Counted(OutputStream out) {
            super(out);
        }

        @Override
        public void write(int value) throws java.io.IOException {
            out.write(value);
            bytes++;
        }

        @Override
        public void write(byte[] data, int offset, int length) throws java.io.IOException {
            out.write(data, offset, length);
            bytes += length;
        }
    }

    /** Where the report goes: Download › Supernova › Diagnostics (Android makes the folder if it is missing). */
    static ContentValues values(String name) {
        ContentValues values = new ContentValues();
        values.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
        values.put(MediaStore.MediaColumns.MIME_TYPE, "application/zip");
        values.put(MediaStore.MediaColumns.RELATIVE_PATH, FOLDER);
        values.put(MediaStore.MediaColumns.IS_PENDING, 1);
        return values;
    }

    private static void status(Context app, String line) {
        PreferenceManager.getDefaultSharedPreferences(app).edit().putString(STATUS, line).apply();
    }
}
