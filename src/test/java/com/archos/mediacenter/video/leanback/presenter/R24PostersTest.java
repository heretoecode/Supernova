package com.archos.mediacenter.video.leanback.presenter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.net.Uri;
import com.archos.mediacenter.video.data.ArtworkMemory;
import com.archos.mediacenter.video.leanback.LibraryLoadAhead;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Set;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * R24 (owner, 6 Dec 21:24): each row of the library page arrived empty and filled about 0.4 s later. Posters were read
 * at full size only once their card was on screen, nothing was loaded ahead, and six failed again on every visit.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R24PostersTest
{
    private static final int COLUMNS = 7;
    private static final int TITLES = 2000;
    private static final int ROWS_ON_SCREEN = 2;

    /**
     * Scrolls a 2,000-title page row by row: every card of a row coming into view was loaded ahead when the rows above
     * were drawn, so none reaches the screen empty after the first screen.
     */
    @Test
    public void scrollingTwoThousandTitlesRowByRowShowsNoEmptyCardAfterTheFirstScreen()
    {
        Set<Integer> loaded = new HashSet<>();
        int loadedTo = -1;
        int empty = 0;
        int rows = (TITLES + COLUMNS - 1) / COLUMNS;
        for (int top = 0; top + ROWS_ON_SCREEN <= rows; top++)
        {
            int first = top * COLUMNS;
            int last = Math.min(TITLES, (top + ROWS_ON_SCREEN) * COLUMNS) - 1;
            for (int p = first; p <= last; p++)
            {
                boolean firstScreen = top == 0;
                if (!firstScreen && !loaded.contains(p) && p >= (top + ROWS_ON_SCREEN - 1) * COLUMNS)
                    empty++;
                loaded.add(p);
                int end = Math.min(TITLES - 1, LibraryLoadAhead.end(p, COLUMNS, 2));
                for (int ahead = Math.max(p + 1, loadedTo + 1); ahead <= end; ahead++)
                    loaded.add(ahead);
                loadedTo = Math.max(loadedTo, end);
            }
        }
        assertEquals("cards that reached the screen empty after the first screen", 0, empty);
    }

    @Test
    public void aCardSizedCopyIsMadeAndPreferred() throws IOException
    {
        Context context = RuntimeEnvironment.getApplication();
        File original = poster(context, 1000, 1500);
        Uri source = Uri.fromFile(original);
        int width = 280;
        int height = 420;
        assertEquals("no copy yet: the original", source, CardPosters.prefer(context, source, width, height));
        File copy = CardPosters.copyFile(context, source, width, height);
        assertNotNull(copy);
        CardPosters.write(original, copy, width, height);
        assertTrue(copy.isFile());
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(copy.getPath(), bounds);
        assertEquals(width, bounds.outWidth);
        assertEquals(height, bounds.outHeight);
        assertTrue("the copy is far smaller", copy.length() * 4 < original.length());
        assertEquals(Uri.fromFile(copy), CardPosters.prefer(context, source, width, height));
    }

    @Test
    public void onlyLocalPostersGetCopies()
    {
        Context context = RuntimeEnvironment.getApplication();
        assertNull(CardPosters.copyFile(context, Uri.parse("https://image.example/poster.jpg"), 280, 420));
        assertNull(CardPosters.copyFile(context, null, 280, 420));
        assertEquals(4, CardPosters.sampleSize(1200, 1800, 280, 420));
        assertEquals(1, CardPosters.sampleSize(300, 450, 280, 420));
    }

    @Test
    public void aPosterFadesOnlyWhenLate()
    {
        assertFalse(PreviewCardPresenter.lateFade(40));
        assertFalse(PreviewCardPresenter.lateFade(100));
        assertTrue(PreviewCardPresenter.lateFade(180));
    }

    @Test
    public void aRecoveredPosterIsSavedOverTheMissingFile() throws IOException
    {
        Context context = RuntimeEnvironment.getApplication();
        File found = poster(context, 200, 300);
        File missing = new File(context.getCacheDir(), "posters/gone/missing-poster.jpg");
        assertFalse(missing.exists());
        assertTrue(ArtworkRecovery.keepForGood(Uri.fromFile(missing), Uri.fromFile(found)));
        assertTrue(missing.isFile());
        assertEquals(found.length(), missing.length());
        assertFalse("nothing is overwritten", ArtworkRecovery.keepForGood(Uri.fromFile(missing), Uri.fromFile(found)));
        assertFalse(ArtworkRecovery.keepForGood(Uri.fromFile(missing), Uri.parse("https://image.example/p.jpg")));
    }

    @Test
    public void theCacheHoldsALibraryPage() throws IOException
    {
        // The Shield allows the app 512 MB; 0.160.3 made the cap a share of that (ArtworkMemoryTest).
        assertEquals(64 * 1024 * 1024, ArtworkMemory.cacheBytes(512L * 1024 * 1024));
        String presenter = new String(Files.readAllBytes(new File(
            "src/main/java/com/archos/mediacenter/video/leanback/presenter/PreviewCardPresenter.java").toPath()));
        assertTrue("posters in the lighter colour format", presenter.contains("config(Bitmap.Config.RGB_565)"));
    }

    private static File poster(Context context, int width, int height) throws IOException
    {
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        for (int y = 0; y < height; y += 7)
            for (int x = 0; x < width; x += 5)
                bitmap.setPixel(x, y, Color.rgb((x * 13) % 255, (y * 7) % 255, (x + y) % 255));
        File file = File.createTempFile("poster", ".jpg", context.getCacheDir());
        try (FileOutputStream out = new FileOutputStream(file))
        {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out);
        }
        return file;
    }
}
