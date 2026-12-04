package com.archos.mediacenter.video.diagnostics;

import static org.junit.Assert.assertEquals;

import android.app.Application;
import android.content.ContentValues;
import android.provider.MediaStore;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * BRIEF_0158_E §1.9 (owner, 4 Dec 2026): diagnostics reports go to Download › Supernova › Diagnostics; backups stay
 * in Download › Supernova › Backups. Fails before (Download/Supernova); passes after.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class DiagnosticsFolderTest
{
    @Test
    public void aReportIsWrittenToTheDiagnosticsFolder()
    {
        ContentValues values = DiagnosticReportSaver.values("Supernova Diagnostics - 2026-12-04 10-36-00.zip");
        assertEquals("Download/Supernova/Diagnostics", values.getAsString(MediaStore.MediaColumns.RELATIVE_PATH));
        assertEquals("Download › Supernova › Diagnostics", DiagnosticReportSaver.FOLDER_WORDS);
    }
}
