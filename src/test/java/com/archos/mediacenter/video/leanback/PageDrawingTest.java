package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.search.PreviewSearch;
import com.archos.mediacenter.video.leanback.search.PreviewSearchTestAccess;
import com.squareup.picasso.Picasso;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.List;

/**
 * #340 (R439): the line under the toolbars was painted as one rectangle for every pixel of its width, about 1,800 each
 * time a page was drawn, and a turning ring draws the page again and again. Failed before; passes after.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
public class PageDrawingTest
{
    /** Far more than any page needs, and far fewer than one for each pixel. */
    private static final int MOST = 150;

    private ActivityController<TopNavigationTest.Host> host;
    private TopNavigation nav;
    private PreviewSearch search;

    @Before
    public void setUp()
    {
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException e)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        search = new PreviewSearch(host.get(), 0, null);
        nav = new TopNavigation(host.get(), search, n -> {
        }, () -> true);
        nav.selectTab(5);
        host.get().setContentView(nav);
    }

    @After
    public void tearDown()
    {
        host.pause().stop().destroy();
    }

    private static void few(String page, View shown)
    {
        CountingCanvas drawn = CountingCanvas.of(shown);
        System.out.println("DRAWN " + page + " " + drawn.all + " " + drawn.by);
        assertTrue(page + " is drawn with " + drawn.all + " rectangles: " + drawn.by, drawn.all <= MOST);
    }

    @Test
    public void searchWhileItLooks() throws Exception
    {
        android.widget.EditText query = org.robolectric.util.ReflectionHelpers.getField(search, "query");
        query.setText("slow");
        Review0158Fixture.settle(nav);
        few("Search, looking", nav);
    }

    @Test
    public void searchWithItsResults() throws Exception
    {
        List<Object> films = new ArrayList<>();
        for (int i = 1; i <= 12; i++)
        {
            String name = "Slow Burn " + i;
            films.add(new Movie(i, "/storage/Films/" + name + ".mkv", name, i, "", 2015, 0, "", null, 6720000, 0, 0,
                                0, false, false, false, false, i, 0, 1920, 1080, null, null, null, null, 0, 1, 1000,
                                0));
        }
        PreviewSearchTestAccess.results(search, "slow", films, null);
        PreviewSearchTestAccess.loading(search, "Stream more from the world of Slow Burn");
        Review0158Fixture.settle(nav);
        few("Search, with results", nav);
    }

    @Test
    public void aLibraryPage() throws Exception
    {
        android.widget.FrameLayout holder = new android.widget.FrameLayout(host.get());
        PreviewPages movies = new PreviewPages(host.get(), (card, item) -> {
        });
        holder.addView(movies, new android.widget.FrameLayout.LayoutParams(-1, -1));
        TopNavigation library = new TopNavigation(host.get(), holder, index -> {
        }, movies::atTop);
        host.get().setContentView(library);
        movies.setTab(1);
        PreviewPagesTest.layout(library);
        few("Movies", library);
    }

    /** The kept picture is as large as the line, whatever density the TV has now. */
    @Test
    public void theLineIsNeverScaled()
    {
        LiftedPenLine line = new LiftedPenLine();
        line.setBounds(0, 0, 400, 3);
        Bitmap page = Bitmap.createBitmap(800, 9, Bitmap.Config.ARGB_8888);
        page.setDensity(640);
        Canvas canvas = new Canvas(page);
        canvas.setDensity(640);
        line.draw(canvas);
        assertTrue("its middle is bright", Color.alpha(page.getPixel(200, 1)) > 140);
        assertEquals("nothing past its end", 0, Color.alpha(page.getPixel(420, 1)));
        assertEquals("nothing under it", 0, Color.alpha(page.getPixel(200, 4)));
    }
}
