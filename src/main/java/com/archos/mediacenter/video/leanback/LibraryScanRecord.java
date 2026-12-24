package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.preference.PreferenceManager;

/** Persist terminal scan evidence, never infer a completion timestamp from page refresh. */
final class LibraryScanRecord {
    static void record(Context context, String domain, String phase) {
        SharedPreferences.Editor edit =
            PreferenceManager.getDefaultSharedPreferences(context).edit();
        if (phase.equals("complete") || phase.equals("batch_complete"))
            edit.putLong("library_scan_completed_" + domain, System.currentTimeMillis());
        if (phase.equals("complete") || phase.equals("batch_complete") || phase.equals("partial")
            || phase.equals("failed") || phase.equals("batch_failed") || phase.equals("cancelled"))
            edit.putString("library_scan_terminal_" + domain, phase);
        edit.apply();
    }

    private LibraryScanRecord() {
    }
}
