package com.archos.mediacenter.video.leanback;

import android.app.Application;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ImageView;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** R94: Studio / Network shows each one's logo from TMDB in white; the icon stays where there is none (0.160.2). */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R94StudioLogosTest
{
    private static final StudioLogos.Fetch REAL = StudioLogos.fetch;
    private ActivityController<TopNavigationTest.Host> host;
    private final List<Entry> pool = new ArrayList<>();

    @Before
    public void setUp() throws Exception
    {
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        StudioLogos.forget(host.get());
        Snapshot snapshot = Review0158Fixture.snapshot();
        String[] films = {"Northlight Pictures", "Two Rivers Productions", "Blue Harbour Films", "Ironbridge Studios"};
        String[] logos = {"/north.png", "", "/harbour.png", "/block.png"};
        for (int i = 0; i < films.length; i++)
        {
            Entry film = snapshot.movies.get(i);
            film.studio = films[i];
            film.onlineId = 9100 + i;
            keep("movie", film.onlineId, "production_companies", films[i], logos[i]);
            pool.add(film);
        }
        String[] shows = {"Cobalt Television", "Lantern Radio TV"};
        String[] marks = {"/cobalt.png", ""};
        for (int i = 0; i < shows.length; i++)
        {
            Entry show = snapshot.shows.get(i);
            show.studio = shows[i];
            show.onlineId = 9200 + i;
            keep("tv", show.onlineId, "networks", shows[i], marks[i]);
            pool.add(show);
        }
        StudioLogos.fetch = address -> {
            String name = address.getLastPathSegment();
            return name.startsWith("block") ? block() : words(name.substring(0, name.indexOf('.')).toUpperCase());
        };
    }

    @After
    public void tearDown()
    {
        StudioLogos.fetch = REAL;
    }

    private void keep(String kind, long id, String list, String name, String logo) throws Exception
    {
        JSONObject company = new JSONObject().put("name", name).put("logo_path", logo.isEmpty() ? null : logo);
        JSONObject details = new JSONObject().put("id", id).put(list, new JSONArray().put(company));
        PreviewMetadataCache.load(host.get(), kind, id, "", () -> details);
    }

    /** A made-up logo: red letters on nothing. */
    private static Bitmap words(String name)
    {
        Bitmap logo = Bitmap.createBitmap(185, 60, Bitmap.Config.ARGB_8888);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(0xFFCC2233);
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextSize(36);
        new Canvas(logo).drawText(name, 8, 44, paint);
        return logo;
    }

    private static Bitmap block()
    {
        Bitmap logo = Bitmap.createBitmap(100, 60, Bitmap.Config.ARGB_8888);
        logo.eraseColor(0xFF2255AA);
        return logo;
    }

    private static ImageView icon(Dialog list, int row)
    {
        View label = list.getWindow().getDecorView().findViewWithTag("preview-label:" + row);
        return (ImageView) ((ViewGroup) label.getParent()).getChildAt(0);
    }

    private static boolean logo(Dialog list, int row)
    {
        return icon(list, row).getDrawable() instanceof BitmapDrawable;
    }

    private Dialog open() throws Exception
    {
        Dialog list = LibraryLists.studios(host.get(), pool, new TreeSet<>(), () -> { });
        for (int i = 0; i < 3000 && !logo(list, 0); i++)
        {
            Thread.sleep(20);
            ShadowLooper.idleMainLooper();
        }
        Thread.sleep(200);
        ShadowLooper.idleMainLooper();
        return list;
    }

    @Test
    public void aLogoIsDrawnWhiteWithoutItsEmptyEdges()
    {
        Bitmap white = StudioLogos.whitened(words("NORTH"));
        assertTrue("its empty edges are gone", white.getWidth() < 185 && white.getHeight() < 60);
        int seen = 0;
        for (int x = 0; x < white.getWidth(); x++)
        {
            int pixel = white.getPixel(x, white.getHeight() / 2);
            if (Color.alpha(pixel) == 255)
            {
                assertEquals(Color.WHITE, pixel);
                seen++;
            }
        }
        assertTrue(seen > 0);
    }

    /** #281: wide or square, a logo stands in the middle of the one box and never outside it. */
    @Test
    public void everyLogoIsInTheMiddleOfTheSameBox()
    {
        int[][] shapes = {{400, 40}, {60, 60}, {30, 90}, {20, 8}};
        for (int[] shape : shapes)
        {
            RectF drawn = new RectF(0, 0, shape[0], shape[1]);
            Bitmap logo = Bitmap.createBitmap(shape[0], shape[1], Bitmap.Config.ARGB_8888);
            StudioLogos.fit(logo, 110, 40).mapRect(drawn);
            assertEquals(55f, drawn.centerX(), .1f);
            assertEquals(20f, drawn.centerY(), .1f);
            assertTrue(drawn.width() <= 110.1f && drawn.height() <= 40.1f);
            assertTrue("as large as it can be", drawn.width() > 109.9f || drawn.height() > 39.9f);
        }
    }

    @Test
    public void aFilledBadgeOrAnEmptyPictureIsNoLogo()
    {
        assertNull(StudioLogos.whitened(block()));
        assertNull(StudioLogos.whitened(Bitmap.createBitmap(20, 20, Bitmap.Config.ARGB_8888)));
    }

    @Test
    public void theAddressesComeFromTheDetailsAlreadyKept()
    {
        Map<String, String> found =
            StudioLogos.addresses(host.get(), pool, Arrays.asList("Cobalt Television", "Two Rivers Productions"));
        assertEquals("/cobalt.png", found.get("cobalt television"));
        assertFalse(found.containsKey("two rivers productions"));
        // Kept: asked again, the titles are not read.
        assertEquals("/cobalt.png", StudioLogos.addresses(host.get(), new ArrayList<>(),
            Arrays.asList("Cobalt Television")).get("cobalt television"));
    }

    /** Names A–Z: Blue Harbour, Cobalt, Ironbridge (a block), Lantern (none), Northlight, Two Rivers (none). */
    @Test
    public void theListShowsLogosAndKeepsTheIconsWhereThereIsNone() throws Exception
    {
        Dialog list = open();
        boolean[] expected = {true, true, false, false, true, false};
        for (int i = 0; i < expected.length; i++)
        {
            assertEquals("row " + i, expected[i], logo(list, i));
            assertEquals("every name starts at the same place", PreviewDialog.dp(host.get(), StudioLogos.WIDTH_DP),
                         icon(list, i).getLayoutParams().width);
        }
        WindowManager.LayoutParams at = list.getWindow().getAttributes();
        View decor = list.getWindow().getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(at.width, View.MeasureSpec.EXACTLY),
                      View.MeasureSpec.makeMeasureSpec(at.height, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, at.width, at.height);
        PreviewPagesTest.capture(decor, "r94-studio-logos");
    }
}
