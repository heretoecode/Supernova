package com.archos.mediacenter.video.leanback.settings;

import static org.junit.Assert.assertEquals;

import android.app.Application;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.utils.backup.BackupCategory;
import com.archos.mediacenter.video.utils.backup.VerifiedBackupPublication;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Set;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.SQLiteMode;

/**
 * R15 (DIAGNOSTICS_0158_19; BRIEF_0158_E §1.4). One press of Back up now made three complete backups in 11 s: the
 * "ready" state reached the Backups row more than once and each time the verified backup was saved again. A backup
 * that is saving or saved is never saved again. Fails before (three saves); passes after (one).
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class R15OneBackupTest
{
    @Test
    public void onePressOneBackup()
    {
        Application app = RuntimeEnvironment.getApplication();
        PreferenceManager.getDefaultSharedPreferences(app).edit().clear().putInt("preview_accent41", 7).commit();
        BackupOperationModel model = new BackupOperationModel(app, Runnable::run);
        model.create(Set.of(BackupCategory.APPEARANCE));
        int[] opened = {0};
        ByteArrayOutputStream written = new ByteArrayOutputStream();
        VerifiedBackupPublication.Destination folder = new VerifiedBackupPublication.Destination()
        {
            @Override
            public OutputStream openWrite()
            {
                opened[0]++;
                written.reset();
                return written;
            }

            @Override
            public InputStream openRead()
            {
                return new ByteArrayInputStream(written.toByteArray());
            }

            @Override
            public boolean removeIncomplete()
            {
                return false;
            }
        };
        // "Ready" delivered three times, as on the owner's Shield.
        model.publish(folder);
        model.publish(folder);
        model.publish(folder);
        assertEquals(BackupOperationModel.Phase.EXPORTED, model.current().phase);
        assertEquals("one backup saved", 1, opened[0]);
    }
}
