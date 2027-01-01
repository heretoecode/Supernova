package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.os.Looper;
import android.widget.TextView;

import androidx.fragment.app.FragmentActivity;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediaprovider.video.DamagedLibrary;
import com.archos.mediaprovider.video.VideoStoreImportService;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.time.Duration;
import java.util.ArrayList;

/**
 * #398 (R469): the library's database is found damaged while the app runs. Android puts an empty one in its place, and
 * the library stood empty until the next start, without a word.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class R469LibraryMadeAnewTest
{
    private Application app;
    private PeopleScreen page;

    @Before
    public void start()
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        Shadows.shadowOf(app).grantPermissions("app.supernova.player.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION");
        PeopleScreen.ready();
        PreviewLibraryLoader.cached = null;
        while (Shadows.shadowOf(app).getNextStartedService() != null)
        {
            continue;
        }
    }

    @After
    public void close() throws Exception
    {
        if (page != null)
        {
            page.close();
        }
        DamagedLibrary.whenFound(null);
    }

    private static void foundDamaged()
    {
        new DamagedLibrary().onCorruption(SQLiteDatabase.create(null));
    }

    private static void after(long ms)
    {
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms));
    }

    private int readings()
    {
        int found = 0;
        for (Intent next = Shadows.shadowOf(app).getNextStartedService(); next != null;
             next = Shadows.shadowOf(app).getNextStartedService())
        {
            if (VideoStoreImportService.class.getName().equals(next.getComponent().getClassName()))
            {
                found++;
            }
        }
        return found;
    }

    private void page()
    {
        page = new PeopleScreen("movies", PreviewLibraryLoader.build(new ArrayList<>(), new ArrayList<>()));
        PageInFront.arrived((FragmentActivity) page.activity());
        page.settle();
    }

    private TextView notice()
    {
        return page.activity().findViewById(android.R.id.content).findViewWithTag("preview-notice");
    }

    @Test
    public void itIsReadAgainAtOnceAndTheViewerIsTold() throws Exception
    {
        page();
        assertNull(notice());
        readings();
        foundDamaged();
        foundDamaged();
        after(LibraryMadeAnew.SETTLES_MS + 200);
        assertEquals("once, however often it was found", 1, readings());
        assertNotNull(notice());
        assertEquals(LibraryMadeAnew.WORDS, notice().getText().toString());
        PreviewPagesTest.capture(page.activity().findViewById(android.R.id.content), "r469-library-read-again");
        after(13_000);
        for (int tick = 0; tick < 60; tick++)
        {
            after(20);
        }
        assertNull("it goes by itself", notice());
        PageInFront.arrived((FragmentActivity) page.activity());
        after(200);
        assertNull("and is told once", notice());
    }

    @Test
    public void withNoPageInFrontTheNextOneTells()
    {
        foundDamaged();
        after(LibraryMadeAnew.SETTLES_MS + 200);
        assertEquals(1, readings());
        page();
        after(100);
        assertNotNull(notice());
        assertTrue(notice().getText().toString().contains("damaged"));
    }
}
