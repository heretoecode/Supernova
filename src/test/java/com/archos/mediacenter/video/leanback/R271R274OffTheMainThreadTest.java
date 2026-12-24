package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.adapter.object.Box;
import com.archos.mediacenter.video.leanback.files.FilesPage;
import com.archos.mediacenter.video.leanback.files.FilesPageData;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mockito;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

/** The 19 Dec report's freezes (R271), the start's settings files (R272) and the drives (R274). */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R271R274OffTheMainThreadTest
{
    private final Context context = RuntimeEnvironment.getApplication();

    @After
    public void put()
    {
        PreviewUtilityBackground.madeWhenDrawn = true;
        PreviewUtilityBackground.forget();
    }

    @Test
    public void drawingAPageNeverWaitsForTheGrains() throws Exception
    {
        PreviewUtilityBackground.madeWhenDrawn = false;
        PreviewUtilityBackground.forget();
        PreviewUtilityBackground page = new PreviewUtilityBackground(context);
        page.setBounds(0, 0, 640, 360);
        page.draw(new Canvas(Bitmap.createBitmap(640, 360, Bitmap.Config.ARGB_8888)));
        Bitmap made = null;
        for (int i = 0; i < 3000 && made == null; i++)
        {
            Thread.sleep(20);
            made = PreviewUtilityBackground.kept();
        }
        assertNotNull("made in the background", made);
        ShadowLooper.idleMainLooper();
        page.setBounds(0, 0, 320, 200);
        page.draw(new Canvas(Bitmap.createBitmap(320, 200, Bitmap.Config.ARGB_8888)));
        Thread.sleep(100);
        assertSame("a smaller window uses the same grains", made, PreviewUtilityBackground.kept());
    }

    @Test
    public void availabilityIsKeptUntilItChanges()
    {
        android.content.SharedPreferences health =
            context.getSharedPreferences(SupernovaLibraryPolicy.HEALTH, Context.MODE_PRIVATE);
        health.edit().clear().commit();
        Movie film = Mockito.mock(Movie.class);
        Mockito.when(film.getId()).thenReturn(7L);
        Mockito.when(film.getFileUri()).thenReturn(Uri.parse("smb://server.example/films/one.mkv"));
        assertEquals(LibraryHealth.State.AVAILABLE, LibraryHealth.state(context, film));
        health.edit().putString("media:7", "one.mkv").commit();
        ShadowLooper.idleMainLooper();
        assertEquals(LibraryHealth.State.MISSING, LibraryHealth.state(context, film));
        health.edit().putBoolean("offline:smb://server.example/films", true).commit();
        ShadowLooper.idleMainLooper();
        assertEquals(LibraryHealth.State.SOURCE_OFFLINE, LibraryHealth.state(context, film));
        health.edit().remove("offline:smb://server.example/films").remove("media:7").commit();
        ShadowLooper.idleMainLooper();
        assertEquals(LibraryHealth.State.AVAILABLE, LibraryHealth.state(context, film));
    }

    @Test
    public void filesDrawsAtOnceAndTheDrivesFollow() throws Exception
    {
        Box box = Mockito.mock(Box.class);
        Mockito.when(box.getBoxId()).thenReturn(Box.ID.USB);
        Mockito.when(box.getName()).thenReturn("Films Drive");
        Mockito.when(box.getPath()).thenReturn(context.getFilesDir().getPath());
        Movie film = Mockito.mock(Movie.class);
        Mockito.when(film.getFilePath()).thenReturn(context.getFilesDir().getPath() + "/one.mkv");
        AtomicReference<List<FilesPage.Device>> read = new AtomicReference<>();
        List<FilesPage.Device> now =
            FilesPageData.devicesNow(Collections.singletonList(box), Arrays.asList(film), read::set);
        assertEquals("the drive shows at once", 1, now.size());
        assertEquals("its films are counted in the background", 0, now.get(0).videos);
        for (int i = 0; i < 3000 && read.get() == null; i++)
        {
            Thread.sleep(20);
            ShadowLooper.idleMainLooper();
        }
        assertEquals(1, read.get().get(0).videos);
        List<FilesPage.Device> again =
            FilesPageData.devicesNow(Collections.singletonList(box), Arrays.asList(film), read::set);
        assertEquals("the next time, from the last reading", 1, again.get(0).videos);
    }

    @Test
    public void theAppAsksForThemAsItStarts() throws Exception
    {
        String app = read("CustomApplication.java");
        assertTrue(app.contains("BackgroundWork.loadSettingsAhead(mContext,"));
        assertTrue(app.contains("PreviewUtilityBackground.prepare(mContext);"));
        assertTrue(read("leanback/details/PreviewMoviePage.java").contains("PreviewTrailer.warm(getContext());"));
        assertFalse(read("leanback/PreviewPages.java").contains("FilesPageData.devices(files, media)"));
    }

    private static String read(String file) throws Exception
    {
        return new String(Files.readAllBytes(Paths.get("src/main/java/com/archos/mediacenter/video/" + file)), "UTF-8");
    }
}
