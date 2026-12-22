package com.archos.mediacenter.video;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.TempDirectory;

/** The test process ends while a thread is still loading the database engine: the tidying-up waits for it. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
public class PatientNativeRuntimeLoaderTest
{
    @Test
    public void theFolderIsNotDeletedWhileTheEngineIsLoadedFromIt() throws Exception
    {
        Collection<?> folders = (Collection<?>) PatientNativeRuntimeLoader.temporaryFolders();
        int before = folders.size();
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Throwable> failed = new AtomicReference<>();
        Thread startUp = new Thread(() -> {
            try (SQLiteDatabase database = SQLiteDatabase.create(null);
                 Cursor row = database.rawQuery("SELECT 'x' COLLATE LOCALIZED", null))
            {
                assertTrue(row.moveToFirst());
                assertEquals("x", row.getString(0));
            }
            catch (Throwable broken)
            {
                failed.set(broken);
            }
            done.countDown();
        });
        startUp.start();
        while (folders.size() == before && done.getCount() > 0)
            Thread.onSpinWait();
        Method tidyUp = TempDirectory.class.getDeclaredMethod("clearAllDirectories");
        tidyUp.setAccessible(true);
        tidyUp.invoke(null);
        assertTrue(done.await(60, TimeUnit.SECONDS));
        assertEquals("the engine loaded", null, failed.get());
    }
}
