package com.archos.mediacenter.video.health;

import static org.junit.Assert.assertEquals;
import android.app.Application;
import com.archos.mediacenter.video.utils.CanonicalMatchProviderTest;
import com.archos.mediaprovider.video.LibraryHealthEvidence;
import com.archos.mediaprovider.video.VideoOpenHelper;
import java.io.EOFException;
import java.io.File;
import java.net.SocketTimeoutException;
import org.junit.Before;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.SQLiteMode;

@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
@SQLiteMode(SQLiteMode.Mode.NATIVE)
public class LibraryHealthRepositoryTest
{
    private final CanonicalMatchProviderTest fixture = new CanonicalMatchProviderTest();
    private Application app;

    @Before public void setup()
    {
        fixture.setup();
        app = RuntimeEnvironment.getApplication();
        new File(app.getNoBackupFilesDir(), "library-health-v1.db").delete();
        try (VideoOpenHelper helper = new VideoOpenHelper(app))
        {
            helper.getWritableDatabase().execSQL("UPDATE files SET _size=123");
            helper.getWritableDatabase().execSQL(
                "UPDATE files SET ArchosMediaScraper_id=-2,ArchosMediaScraper_type=-1 WHERE _id=11");
        }
    }

    @After public void close()
    {
        fixture.close();
    }

    @Test public void recordsKnownReasonsAndKeepsUnknownFailuresHonest()
    {
        assertEquals(LibraryHealthEvidence.Reason.TIMED_OUT,
                     LibraryHealthEvidence.readReason(new SocketTimeoutException()));
        assertEquals(LibraryHealthEvidence.Reason.DAMAGED,
                     LibraryHealthEvidence.readReason(new EOFException()));
        assertEquals(LibraryHealthEvidence.Reason.UNSUPPORTED,
                     LibraryHealthEvidence.readReason(new UnsupportedOperationException()));
        assertEquals(LibraryHealthEvidence.Reason.UNKNOWN,
                     LibraryHealthEvidence.readReason(new java.io.IOException("Private source")));
    }
}
