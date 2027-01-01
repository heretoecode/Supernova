package com.archos.mediacenter.video.leanback.settings;

import android.app.Application;
import android.content.SharedPreferences;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.utils.HistoricalBackupFixture;
import com.archos.mediacenter.video.utils.backup.*;
import com.archos.mediaprovider.video.VideoOpenHelper;
import java.io.*;
import java.nio.file.Files;
import java.util.*;
import org.json.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;

/** Checks backup preparation, review, confirmation, cancellation and verified publication state. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class BackupOperationModelTest {
    private Application app;
    private SharedPreferences prefs;
    private BackupOperationModel model;

    @Before
    public void setup() {
        app = RuntimeEnvironment.getApplication();
        prefs = PreferenceManager.getDefaultSharedPreferences(app);
        prefs.edit().clear().putInt("preview_accent41", 7).putString("oauth_token", "AUTH_CANARY").commit();
        app.deleteDatabase("media.db");
        new File(app.getFilesDir(), "supernova-restore/preferences-v1.json").delete();
        model = new BackupOperationModel(app, Runnable::run);
    }

    private byte[] archive() throws Exception {
        File file = new File(app.getCacheDir(), "incoming.zip");
        JSONObject appearance =
            new JSONObject()
                .put("schema", 1)
                .put("category", "APPEARANCE")
                .put("values",
                    new JSONObject().put("preview_accent41", new JSONObject().put("type", "INT").put("value", 19)));
        LogicalBackupArchive.writeCategories(file, Map.of(BackupCategory.APPEARANCE, appearance), () -> false);
        return Files.readAllBytes(file.toPath());
    }

    private void phase(BackupOperationModel.Phase phase) {
        assertEquals(model.current().message, phase, model.current().phase);
        assertFalse(model.isBusy());
    }

    @Test
    public void actualExportIsPreparedBeforePickerAndVerifiedDestinationCanBeRetried() throws Exception {
        model.create(Set.of(BackupCategory.APPEARANCE));
        phase(BackupOperationModel.Phase.EXPORT_READY);
        assertTrue(model.current().retryExport);
        model.destinationPending();
        phase(BackupOperationModel.Phase.DESTINATION_PENDING);
        model.publish(new VerifiedBackupPublication.Destination() {
            @Override
            public OutputStream openWrite() throws IOException {
                throw new IOException("Provider unavailable");
            }
            @Override
            public InputStream openRead() {
                throw new AssertionError();
            }
            @Override
            public boolean removeIncomplete() {
                return false;
            }
        });
        phase(BackupOperationModel.Phase.FAILED);
        assertTrue(model.current().retryExport);
        assertTrue(model.current().message.contains("incomplete"));
        ByteArrayOutputStream destination = new ByteArrayOutputStream();
        model.publish(new VerifiedBackupPublication.Destination() {
            @Override
            public OutputStream openWrite() {
                return destination;
            }
            @Override
            public InputStream openRead() {
                return new ByteArrayInputStream(destination.toByteArray());
            }
            @Override
            public boolean removeIncomplete() {
                throw new AssertionError();
            }
        });
        phase(BackupOperationModel.Phase.EXPORTED);
        assertTrue(destination.size() > 0);
        assertEquals("AUTH_CANARY", prefs.getString("oauth_token", null));
    }

    @Test
    public void cancelledPickerRetainsVerifiedArchiveAndDoesNotOpenAnyDestination() {
        model.create(Set.of(BackupCategory.APPEARANCE));
        model.destinationPending();
        model.destinationCancelled();
        phase(BackupOperationModel.Phase.CANCELLED);
        assertTrue(model.current().retryExport);
        assertTrue(new File(app.getCacheDir(), "supernova-logical-backups").listFiles().length > 0);
    }

    @Test
    public void matchesProductionExportImportUsesRealReceivingInventoryWithoutChangingOtherState() throws Exception {
        try (var helper = new VideoOpenHelper(app)) {
            var db = helper.getWritableDatabase();
            db.execSQL(
                "INSERT INTO files(_id,remote_id,media_type,_data,bookmark) VALUES(10,10,3,'file:///fixture.mkv',5432)");
            db.execSQL(
                "INSERT INTO MOVIE(_id,video_id,m_online_id,Nova_pinned,name_movie) VALUES(100,10,123,9,'Receiving canonical title')");
            db.execSQL("UPDATE files SET ArchosMediaScraper_type=11,ArchosMediaScraper_id=100 WHERE _id=10");
        }
        model.create(Set.of(BackupCategory.APPEARANCE, BackupCategory.MATCHES));
        phase(BackupOperationModel.Phase.EXPORT_READY);
        ByteArrayOutputStream saved = new ByteArrayOutputStream();
        model.publish(new VerifiedBackupPublication.Destination() {
            @Override
            public OutputStream openWrite() {
                return saved;
            }
            @Override
            public InputStream openRead() {
                return new ByteArrayInputStream(saved.toByteArray());
            }
            @Override
            public boolean removeIncomplete() {
                return false;
            }
        });
        phase(BackupOperationModel.Phase.EXPORTED);
        model.open(new ByteArrayInputStream(saved.toByteArray()));
        phase(BackupOperationModel.Phase.REVIEW);
        assertEquals(Set.of(BackupCategory.APPEARANCE, BackupCategory.MATCHES), model.current().categories);
        model.preview(Set.of(BackupCategory.MATCHES));
        phase(BackupOperationModel.Phase.RESTORE_PREVIEW);
        assertEquals(0, model.current().unresolved);
        model.confirm();
        phase(BackupOperationModel.Phase.RESTORED);
        assertEquals(7, prefs.getInt("preview_accent41", 0));
        assertEquals("AUTH_CANARY", prefs.getString("oauth_token", null));
        try (var helper = new VideoOpenHelper(app);
            var row = helper.getReadableDatabase().rawQuery(
                "SELECT bookmark,m_online_id,Nova_pinned FROM video WHERE _id=10", null)) {
            assertTrue(row.moveToFirst());
            assertEquals(5432, row.getLong(0));
            assertEquals(123, row.getLong(1));
            assertEquals(9, row.getLong(2));
        }
    }

    /** #405 (R476): one film on the device itself, and nothing at all could be put back. */
    @Test
    public void aFilmOnTheDeviceItselfDoesNotStopTheRestore() throws Exception {
        long choices = com.archos.mediaprovider.video.VideoStore.paramsFromTracks(1, 2);
        try (var helper = new VideoOpenHelper(app)) {
            var db = helper.getWritableDatabase();
            db.execSQL("INSERT INTO files(_id,remote_id,media_type,_data,Archos_playerParams,Archos_lastTimePlayed)"
                + " VALUES(10,10,3,'/storage/emulated/0/Movies/Lantern #2 (2001).mkv'," + choices + ",1000),"
                + "(11,11,3,'smb://box/films/Harbour (2002).mkv'," + choices + ",1000)");
        }
        Set<BackupCategory> both = Set.of(BackupCategory.APPEARANCE, BackupCategory.TITLE_PLAYBACK);
        model.create(both);
        phase(BackupOperationModel.Phase.EXPORT_READY);
        ByteArrayOutputStream saved = new ByteArrayOutputStream();
        model.publish(new VerifiedBackupPublication.Destination() {
            @Override
            public OutputStream openWrite() {
                return saved;
            }
            @Override
            public InputStream openRead() {
                return new ByteArrayInputStream(saved.toByteArray());
            }
            @Override
            public boolean removeIncomplete() {
                return false;
            }
        });
        phase(BackupOperationModel.Phase.EXPORTED);
        model.open(new ByteArrayInputStream(saved.toByteArray()));
        model.preview(both);
        phase(BackupOperationModel.Phase.RESTORE_PREVIEW);
        model.confirm();
        phase(BackupOperationModel.Phase.RESTORED);
        for (long film : new long[] {10, 11})
            assertTrue("its choices found film " + film, prefs.contains(TitlePlaybackOverrides.key(film)));
        JSONObject waiting = new JSONObject(prefs.getString(PortableTitlePlayback.PENDING, "{}"));
        assertEquals("none is without its film", 0, waiting.getJSONArray("rows").length());
    }

    @Test
    public void validatedReviewAndPreviewDoNotWriteUntilExplicitConfirm() throws Exception {
        model.open(new ByteArrayInputStream(archive()));
        phase(BackupOperationModel.Phase.REVIEW);
        assertEquals(Set.of(BackupCategory.APPEARANCE), model.current().categories);
        assertEquals(7, prefs.getInt("preview_accent41", 0));
        model.preview(Set.of(BackupCategory.APPEARANCE));
        phase(BackupOperationModel.Phase.RESTORE_PREVIEW);
        assertEquals(7, prefs.getInt("preview_accent41", 0));
        model.confirm();
        phase(BackupOperationModel.Phase.RESTORED);
        assertEquals(19, prefs.getInt("preview_accent41", 0));
        assertEquals("AUTH_CANARY", prefs.getString("oauth_token", null));
        assertFalse(new File(app.getFilesDir(), "supernova-restore/preferences-v1.json").exists());
        assertEquals(0, new File(app.getCacheDir(), "supernova-logical-restore").listFiles().length);
    }

    @Test
    public void changedDestinationAfterPreviewFailsAndLeavesManualStateIntact() throws Exception {
        model.open(new ByteArrayInputStream(archive()));
        model.preview(Set.of(BackupCategory.APPEARANCE));
        prefs.edit().putInt("preview_accent41", 31).commit();
        model.confirm();
        phase(BackupOperationModel.Phase.FAILED);
        assertEquals(31, prefs.getInt("preview_accent41", 0));
        assertFalse(model.current().recoveryRequired);
        assertFalse(new File(app.getFilesDir(), "supernova-restore/preferences-v1.json").exists());
    }

    @Test
    public void invalidInputAndMissingSelectionNeverWriteDestination() throws Exception {
        model.open(new ByteArrayInputStream(new byte[] {
            1, 2, 3
        }));
        phase(BackupOperationModel.Phase.FAILED);
        assertEquals(7, prefs.getInt("preview_accent41", 0));
        model.open(new ByteArrayInputStream(archive()));
        model.preview(Set.of(BackupCategory.HISTORY));
        phase(BackupOperationModel.Phase.FAILED);
        assertEquals(7, prefs.getInt("preview_accent41", 0));
    }

    @Test
    public void cancellationBeforeQueuedWorkBeginsPreventsPreparationAndParallelJobs() {
        List<Runnable> queued = new ArrayList<>();
        model = new BackupOperationModel(app, queued::add);
        model.create(Set.of(BackupCategory.APPEARANCE));
        assertTrue(model.isBusy());
        try {
            model.create(Set.of(BackupCategory.AUDIO));
            fail();
        } catch (IllegalStateException expected) {
        }
        model.cancel();
        queued.get(0).run();
        phase(BackupOperationModel.Phase.CANCELLED);
        assertFalse(new File(app.getCacheDir(), "supernova-logical-backups").exists());
    }

    @Test
    public void publicationCancellationRetainsPrivateBackupAndReportsUnverifiedExternalFile() {
        model.create(Set.of(BackupCategory.APPEARANCE));
        model.publish(new VerifiedBackupPublication.Destination() {
            @Override
            public OutputStream openWrite() {
                return new OutputStream() {
                    @Override
                    public void write(int b) {
                        model.cancel();
                    }
                    @Override
                    public void write(byte[] bytes, int offset, int length) {
                        model.cancel();
                    }
                };
            }
            @Override
            public InputStream openRead() {
                throw new AssertionError();
            }
            @Override
            public boolean removeIncomplete() {
                return false;
            }
        });
        phase(BackupOperationModel.Phase.CANCELLED);
        assertTrue(model.current().retryExport);
        assertTrue(model.current().message.contains("incomplete"));
    }

    @Test
    public void privateRetentionIsBoundedAndDoesNotDeleteUnownedFiles() throws Exception {
        File folder = new File(app.getCacheDir(), "supernova-logical-backups");
        folder.mkdirs();
        File unrelated = new File(folder, "user-kept.txt");
        Files.writeString(unrelated.toPath(), "KEEP");
        for (int i = 0; i < 5; i++) {
            model.create(Set.of(BackupCategory.APPEARANCE));
            phase(BackupOperationModel.Phase.EXPORT_READY);
        }
        assertEquals(3, folder.listFiles(file -> file.getName().endsWith(".zip")).length);
        assertEquals("KEEP", Files.readString(unrelated.toPath()));
    }

    @Test
    public void legacySelectionGetsSeparateWholeReplacementPreviewAndNeverLogicalCategoryConfirmation()
        throws Exception {
        try (VideoOpenHelper helper =
                 new VideoOpenHelper(app)) {
            helper.getWritableDatabase().execSQL(
                "INSERT INTO files(_id,media_type,_data,bookmark) VALUES(77,3,'file:///fixture.mkv',4444)");
        }
        File file = new File(HistoricalBackupFixture.export(app));
        model.open(new FileInputStream(file));
        phase(BackupOperationModel.Phase.LEGACY_PREVIEW);
        assertTrue(model.current().message.contains("authentication is cleared"));
        assertEquals("AUTH_CANARY", prefs.getString("oauth_token", null));
        try {
            model.confirm();
            fail();
        } catch (IllegalStateException expected) {
        }
        model.confirmLegacy();
        phase(BackupOperationModel.Phase.RESTORED);
        assertNull(prefs.getString("oauth_token", null));
        assertTrue(file.exists());
        assertEquals(0, app.getCacheDir().listFiles(f -> f.getName().startsWith("restore-") && f.isDirectory()).length);
    }

    @Test
    public void closeReviewDeletesOnlyPrivateCopyAndKeepsLiveConfiguration() throws Exception {
        model.open(new ByteArrayInputStream(archive()));
        model.closeReview();
        phase(BackupOperationModel.Phase.IDLE);
        assertEquals(0, new File(app.getCacheDir(), "supernova-logical-restore").listFiles().length);
        assertEquals(7, prefs.getInt("preview_accent41", 0));
    }
}
