package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.leanback.widget.ArrayObjectAdapter;
import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.details.PreviewMoviePage;
import com.squareup.picasso.Picasso;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * R179–R181 (owner, 14 Dec, measured on the Shield): the gap from the boxes to the line under a tab row was 22, 13,
 * 9, 7 and 4-5 px on Details, the library, the player, Files and Settings; Files and Settings drew a flat line at
 * half brightness; the library's boxes were 8 px apart; the first box sat at 77 (Details), 58 (library) and 56
 * (player) px instead of on the top bar's 52. Now: 12 px, one lifted-pen line (60% and 2.5 px in the middle, about
 * 13% at the margins, still visible at the very end), boxes 16 px apart, the first box on the margin. Files and
 * Settings are measured in {@link R27SharedTabRowTest}.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R179R181TabRowsTest
{
    @Before
    public void offline()
    {
        Shadows.shadowOf(RuntimeEnvironment.getApplication())
            .grantPermissions("app.supernova.player.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION");
        PreviewAsyncFixtures.offlineTransport();
        PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication())
            .edit()
            .putBoolean("try_new_ui", true)
            .putBoolean("supernova_onboarding_complete", true)
            .commit();
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException e)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
    }

    @After
    public void drain() throws Exception
    {
        PreviewAsyncFixtures.drain();
    }

    @Test
    public void theLiftedPenLineIsBrightAndThickInTheMiddleAndVisibleToTheEnds()
    {
        // 1816 px wide and 3 px tall: the line as it is drawn at 1080p.
        Bitmap bitmap = Bitmap.createBitmap(1816, 3, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        LiftedPenLine line = new LiftedPenLine();
        line.setBounds(0, 0, 1816, 3);
        line.draw(canvas);
        float middle = Color.alpha(bitmap.getPixel(908, 1)) / 255f;
        float quarter = Color.alpha(bitmap.getPixel(454, 1)) / 255f;
        float nearEnd = Color.alpha(bitmap.getPixel(8, 1)) / 255f;
        float lastLeft = Color.alpha(bitmap.getPixel(0, 1)) / 255f;
        float lastRight = Color.alpha(bitmap.getPixel(1815, 1)) / 255f;
        assertEquals("60% in the middle", 0.60f, middle, 0.03f);
        assertTrue("dimmer at a quarter (" + quarter + ")", quarter < middle && quarter > 0.13f);
        assertEquals("about 13% at the margins", 0.13f, nearEnd, 0.03f);
        assertTrue("still visible at the very ends", lastLeft > 0.03f && lastRight > 0.03f);
        int thickMiddle = coveredRows(bitmap, 908);
        int thickEnd = coveredRows(bitmap, 8);
        assertEquals("2.5 px in the middle, all three rows", 3, thickMiddle);
        int edgeRow = Color.alpha(bitmap.getPixel(8, 0));
        assertTrue("thinner at the margins", edgeRow < Color.alpha(bitmap.getPixel(908, 0)));
        assertTrue("just over 1 px at the margins", thickEnd >= 1);
        assertEquals(1, LiftedPenLine.thicknessAt(0.5f), 0.001f);
        assertEquals(0.44f, LiftedPenLine.thicknessAt(0f), 0.001f);
    }

    @Test
    public void filesAndSettingsUseTheSharedLine()
    {
        View line = PageTabs.rowLine(RuntimeEnvironment.getApplication());
        assertTrue("the lifted-pen line, not a flat 12% line", line.getBackground() instanceof LiftedPenLine);
        assertEquals("tabs.row-line", line.getTag());
    }

    @Test
    public void libraryToolbarStartsOnTheMarginWithBoxes16PxApart() throws Exception
    {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try
        {
            FrameLayout holder = new FrameLayout(host.get());
            PreviewPages movies = new PreviewPages(host.get(), (card, item) -> {
            });
            holder.addView(movies, new FrameLayout.LayoutParams(-1, -1));
            TopNavigation navigation = new TopNavigation(host.get(), holder, index -> {
            }, movies::atTop);
            host.get().setContentView(navigation);
            movies.setTab(1);
            PreviewPagesTest.layout(navigation);
            int side = TvLayout.sideMargin(navigation.getContext());
            View first = navigation.findViewWithTag("control:0");
            View second = navigation.findViewWithTag("control:1");
            assertNotNull(first);
            assertNotNull(second);
            assertEquals("the first box on the top bar's left edge", side, left(first));
            int gap = left(second) - (left(first) + first.getWidth());
            assertEquals("boxes 16 px apart at 1080p", PageTabs.boxGap(navigation.getContext()), gap);
            View line = navigation.findViewWithTag("library.toolbar.divider");
            assertTrue(line.getBackground() instanceof LiftedPenLine);
            PreviewPagesTest.capture(navigation, "r179-library-toolbar");
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void detailsTabsStartOnTheMarginWith12PxToTheLine() throws Exception
    {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try
        {
            PreviewMoviePage page = new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {
            }, () -> {
            }, uri -> {
            });
            TopNavigation shell = new TopNavigation(host.get(), page, i -> {
            }, page::atTop);
            host.get().setContentView(shell);
            page.bind(new Movie(1, "/fixture/film", "Tab Film", 0, "Synopsis", 2026, 7, "", null, 100000, 0, 0, 0,
                                false, false, false, false, 1, 1, 1920, 1080, "AAC", null, null, null, 0, 1, 1000,
                                0));
            PreviewPagesTest.layout(shell);
            TextView tab = page.findViewWithTag("section:Details");
            assertNotNull(tab);
            int side = TvLayout.sideMargin(shell.getContext());
            assertEquals("the first tab on the top bar's left edge", side, left(tab));
            View row = (View) tab.getParent();
            int lineTop = row.getHeight() - LiftedPenLine.height(shell.getContext());
            int twelve = PageTabs.lineGapUnderBoxes(shell.getContext());
            assertEquals("12 px from the box to the line", twelve, lineTop - tab.getBottom());
            PreviewPagesTest.capture(shell, "r179-details-tabs");
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void thePlayerTabsUseTheSameGapSpacingAndLine() throws IOException
    {
        String source = new String(Files.readAllBytes(
            Paths.get("src/main/java/com/archos/mediacenter/video/player/PlayerPartsStrip.java")),
            StandardCharsets.UTF_8);
        assertTrue("12 px under the boxes", source.contains("PageTabs.lineGapUnderBoxes(context)"));
        assertTrue("boxes 16 px apart", source.contains("PageTabs.boxGap(context)"));
        assertTrue("first box on the margin", source.contains("alignTabsToMargin()"));
        assertTrue("the lifted-pen line", source.contains("LiftedPenLine.height(context)"));
    }

    private static int coveredRows(Bitmap bitmap, int x)
    {
        int rows = 0;
        for (int y = 0; y < bitmap.getHeight(); y++)
        {
            if (Color.alpha(bitmap.getPixel(x, y)) > 20)
            {
                rows++;
            }
        }
        return rows;
    }

    private static int left(View view)
    {
        int[] at = new int[2];
        view.getLocationInWindow(at);
        return at[0];
    }
}
