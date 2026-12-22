package com.archos.mediacenter.video.leanback.homescreen;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.pm.ProviderInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;

import com.archos.mediacenter.video.leanback.PeopleScreen;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Set;

/** #78: the picture Supernova sends has the dark fade in it, because Android's home screen writes the words itself. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class HomeScreenPicturesTest
{
    private Application app;
    private ContentResolver resolver;

    @Before
    public void setUp()
    {
        app = RuntimeEnvironment.getApplication();
        PeopleScreen.ready();
        ProviderInfo info = new ProviderInfo();
        info.authority = app.getPackageName() + ".homescreen";
        Robolectric.buildContentProvider(HomeScreenPictures.class).create(info);
        resolver = app.getContentResolver();
    }

    private static Bitmap white()
    {
        Bitmap white = Bitmap.createBitmap(HomeScreenPictures.WIDTH, HomeScreenPictures.HEIGHT,
                                           Bitmap.Config.ARGB_8888);
        white.eraseColor(Color.WHITE);
        return white;
    }

    /** How readable white words are there: the contrast W3C asks for is 4.5 to 1. */
    private static double contrast(int colour)
    {
        double shade = Color.red(colour) / 255.0;
        double light = shade <= .03928 ? shade / 12.92 : Math.pow((shade + .055) / 1.055, 2.4);
        return 1.05 / (light + .05);
    }

    @Test
    public void whiteWordsAreReadableOnTheLightestPicture()
    {
        Bitmap picture = HomeScreenPictures.draw(white());
        assertEquals("the upper part is as it was", Color.WHITE, picture.getPixel(480, 200));
        for (float down : new float[] {.75f, .8f, .9f, .99f})
        {
            int colour = picture.getPixel(480, Math.round(HomeScreenPictures.HEIGHT * down));
            assertTrue(down + " of the way down: " + contrast(colour), contrast(colour) >= 4.5);
        }
    }

    @Test
    public void theHomeScreenReadsItByNameAndNothingElse() throws Exception
    {
        File art = new File(app.getCacheDir(), "backdrop.png");
        try (FileOutputStream out = new FileOutputStream(art))
        {
            white().compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        Uri[] made = {null};
        Thread worker = new Thread(() -> made[0] = HomeScreenPictures.of(app, Uri.fromFile(art)));
        worker.start();
        worker.join();
        assertNotNull(made[0]);
        try (InputStream in = resolver.openInputStream(made[0]))
        {
            Bitmap read = BitmapFactory.decodeStream(in);
            assertArrayEquals(new int[] {960, 540}, new int[] {read.getWidth(), read.getHeight()});
            assertTrue("faded", Color.red(read.getPixel(480, 535)) < 60);
            assertTrue("and light above", Color.red(read.getPixel(480, 100)) > 240);
        }
        Uri folder = Uri.parse("content://" + app.getPackageName() + ".homescreen");
        for (String other : new String[] {"../shared_prefs/x.xml", "..%2Fx.jpg", "x.jpg", "", "a/b.jpg"})
        {
            assertThrows(other, FileNotFoundException.class,
                         () -> resolver.openInputStream(Uri.parse(folder + "/" + other)));
        }
        assertThrows(FileNotFoundException.class, () -> resolver.openOutputStream(made[0]));
        assertEquals("nothing can be listed", null, resolver.query(folder, null, null, null, null));
        assertEquals(0, resolver.delete(made[0], null, null));
        assertEquals(null, resolver.insert(folder, new ContentValues()));
    }

    @Test
    public void picturesOfTitlesThatHaveGoneGoToo()
    {
        Uri plain = HomeScreenPictures.of(app, null);
        File folder = new File(app.getNoBackupFilesDir(), "home-screen");
        assertEquals(1, folder.list().length);
        HomeScreenPictures.keepOnly(app, Set.of(plain.getLastPathSegment()));
        assertEquals(1, folder.list().length);
        HomeScreenPictures.keepOnly(app, Set.of());
        assertEquals(0, folder.list().length);
        assertFalse(new File(folder, plain.getLastPathSegment()).exists());
    }

    @Test
    public void aPictureThatCannotBeReadIsAPlainCardForNow()
    {
        Uri[] made = {null, null};
        Thread worker = new Thread(() -> {
            made[0] = HomeScreenPictures.of(app, Uri.parse("file:///nowhere/backdrop.jpg"));
            made[1] = HomeScreenPictures.of(app, null);
        });
        worker.start();
        try
        {
            worker.join();
        }
        catch (InterruptedException stopped)
        {
            throw new AssertionError(stopped);
        }
        assertEquals(made[1], made[0]);
    }
}
