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
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Shader;
import android.net.Uri;

import com.archos.mediacenter.video.leanback.PeopleScreen;
import com.squareup.picasso.Picasso;
import com.squareup.picasso.Request;
import com.squareup.picasso.RequestHandler;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.UnknownHostException;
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
        onWorker(() -> made[0] = new HomeScreenPictures.Maker(app).of(Uri.fromFile(art), null));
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
        HomeScreenPictures.Maker first = new HomeScreenPictures.Maker(app);
        Uri plain = first.of(null, null);
        File folder = new File(app.getNoBackupFilesDir(), "home-screen");
        assertEquals(1, folder.list().length);
        first.clearUnused();
        assertEquals(1, folder.list().length);
        HomeScreenPictures.Maker second = new HomeScreenPictures.Maker(app);
        second.keep(Set.of(plain.getLastPathSegment()));
        second.clearUnused();
        assertEquals("a row that is left as it is keeps its pictures", 1, folder.list().length);
        new HomeScreenPictures.Maker(app).clearUnused();
        assertEquals(0, folder.list().length);
        assertFalse(new File(folder, plain.getLastPathSegment()).exists());
    }

    @Test
    public void aPictureThatCannotBeReadIsAPlainCardForNow() throws Exception
    {
        Uri[] made = {null, null};
        onWorker(() -> {
            HomeScreenPictures.Maker maker = new HomeScreenPictures.Maker(app);
            made[0] = maker.of(Uri.parse("file:///nowhere/backdrop.jpg"), null);
            made[1] = maker.of(null, null);
        });
        assertEquals(made[1], made[0]);
    }

    /** As on Home's own cards: a poster is shown whole, not a strip of it, also when its backdrop has gone. */
    @Test
    public void aTitleWithoutABackdropShowsItsPosterWhole() throws Exception
    {
        File art = new File(app.getCacheDir(), "poster.png");
        Bitmap poster = Bitmap.createBitmap(400, 600, Bitmap.Config.ARGB_8888);
        poster.eraseColor(Color.WHITE);
        try (FileOutputStream out = new FileOutputStream(art))
        {
            poster.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        Uri[] made = {null};
        onWorker(() -> made[0] = new HomeScreenPictures.Maker(app).of(Uri.parse("file:///nowhere/backdrop.jpg"),
                                                                       Uri.fromFile(art)));
        try (InputStream in = resolver.openInputStream(made[0]))
        {
            Bitmap read = BitmapFactory.decodeStream(in);
            assertArrayEquals(new int[] {960, 540}, new int[] {read.getWidth(), read.getHeight()});
            assertTrue("the poster in the middle", Color.red(read.getPixel(480, 20)) > 240);
            assertTrue("the card beside it", Color.red(read.getPixel(200, 20)) < 40);
            assertTrue("and there", Color.red(read.getPixel(760, 20)) < 40);
        }
    }

    /** With the network gone or very slow, one update doesn't try all of a hundred pictures. */
    @Test
    public void afterAFewThatCantBeHadTheRestWaitForTheNextUpdate() throws Exception
    {
        int[] asked = {0};
        Picasso real = Picasso.get();
        Picasso offline = new Picasso.Builder(app).addRequestHandler(new RequestHandler()
        {
            @Override
            public boolean canHandleRequest(Request request)
            {
                return true;
            }

            @Override
            public Result load(Request request, int network) throws IOException
            {
                asked[0]++;
                throw new UnknownHostException("offline");
            }
        }).build();
        ReflectionHelpers.setStaticField(Picasso.class, "singleton", offline);
        try
        {
            onWorker(() -> {
                HomeScreenPictures.Maker maker = new HomeScreenPictures.Maker(app);
                for (int i = 0; i < 20; i++)
                {
                    assertNotNull(maker.of(Uri.parse("https://art.example/" + i + ".jpg"), null));
                }
            });
        }
        finally
        {
            ReflectionHelpers.setStaticField(Picasso.class, "singleton", real);
        }
        assertEquals(3, asked[0]);
    }

    /** Picasso reads no picture on the main thread. */
    private static void onWorker(Runnable work) throws InterruptedException
    {
        Throwable[] failed = {null};
        Thread worker = new Thread(work);
        worker.setUncaughtExceptionHandler((thread, failure) -> failed[0] = failure);
        worker.start();
        worker.join();
        if (failed[0] != null)
        {
            throw new AssertionError(failed[0]);
        }
    }

    /** Light and dark artwork as the home screen gets it, with words over it where `04` has them. */
    @Test
    public void lightAndDarkCardsBesideTheMockup() throws Exception
    {
        int[][] art = {{0xFF7A5B3C, 0xFF3A2A1C}, {0xFFE9E2D3, 0xFFC4CDD3}, {0xFF6B3A5B, 0xFF2D1A2B},
                       {0xFFF3EDE2, 0xFFDCCBA5}};
        String[][] words = {{"Marshals", "S1 E6 · 38 min left"}, {"Northern Lights", "1 h 12 min left"},
                            {"Slow Harbour", "S2 E3 · 12 min left"}, {"Glass Harbour", "1 h 50 min left"}};
        Bitmap row = Bitmap.createBitmap(1760, 245, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(row);
        canvas.drawColor(0xFF1D2126);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        for (int i = 0; i < art.length; i++)
        {
            Bitmap picture = white();
            paint.setShader(new LinearGradient(0, 0, picture.getWidth(), picture.getHeight(), art[i][0], art[i][1],
                                               Shader.TileMode.CLAMP));
            new Canvas(picture).drawPaint(paint);
            paint.setShader(null);
            int left = 10 + i * 432;
            canvas.drawBitmap(HomeScreenPictures.draw(picture), null, new Rect(left, 10, left + 400, 235), paint);
            paint.setColor(Color.WHITE);
            paint.setTextSize(23);
            canvas.drawText(words[i][0], left + 18, 172, paint);
            paint.setTextSize(18);
            canvas.drawText(words[i][1], left + 18, 202, paint);
        }
        save(row, "home-screen-06-cards");
    }

    private static void save(Bitmap picture, String name) throws Exception
    {
        File file = new File("build/reports/preview-ui/" + name + ".png");
        file.getParentFile().mkdirs();
        try (FileOutputStream out = new FileOutputStream(file))
        {
            assertTrue(picture.compress(Bitmap.CompressFormat.PNG, 100, out));
        }
    }
}
