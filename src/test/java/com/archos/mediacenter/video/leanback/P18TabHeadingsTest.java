package com.archos.mediacenter.video.leanback;

import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import androidx.leanback.widget.ArrayObjectAdapter;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.details.PreviewMoviePage;
import com.archos.mediascraper.ScraperTrailer;
import com.squareup.picasso.Picasso;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import org.robolectric.util.ReflectionHelpers;
import static org.junit.Assert.*;

/**
 * P18 (owner, 27 Nov): tab content started at different heights (Episodes higher, "Season 2" too close to its cards;
 * Extras' and More Like This' headings too low). One rule: the first heading the same distance below the tab line on
 * every tab, and cards about 26 px (at 1080p) under every heading.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P18TabHeadingsTest {
    @Before
    public void offline() {
        PreviewAsyncFixtures.offlineTransport();
        try {
            Picasso.get();
        } catch (IllegalStateException e) {
            Picasso.setSingletonInstance(new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
    }

    @After
    public void drain() throws Exception {
        PreviewAsyncFixtures.drain();
    }

    @Test
    public void everyTabSpacesItsHeadingsAlike() throws Exception {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            PreviewMoviePage page = new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {
            }, () -> {
            }, uri -> {
            });
            TopNavigation shell = new TopNavigation(host.get(), page, i -> {
            }, page::atTop);
            host.get().setContentView(shell);
            page.bindShow(new Tvshow(100, "Fixture Series", null, 2, 16, 0, "/fixture/tv"), () -> {
            });
            page.setSeason(1, episodes(1));
            page.setSeason(2, episodes(2));
            List<ScraperTrailer> extras = new ArrayList<>();
            extras.add(new ScraperTrailer(ScraperTrailer.Type.SHOW_TRAILER, "Trailer", "abcdefghijk", "YouTube", ""));
            extras.add(new ScraperTrailer(ScraperTrailer.Type.SHOW_TRAILER, "Teaser", "lmnopqrstuv", "YouTube", ""));
            page.setTags(null, extras, Collections.emptyList());
            PreviewPagesTest.layout(shell);
            int below = Math.round(26f * shell.getResources().getDisplayMetrics().widthPixels / 1920f);
            List<Integer> firstGaps = new ArrayList<>();
            for (String tab : new String[] {"Episodes", "Extras"}) {
                ReflectionHelpers.callInstanceMethod(page, "showSection",
                                                     ReflectionHelpers.ClassParameter.from(String.class, tab),
                                                     ReflectionHelpers.ClassParameter.from(boolean.class, false));
                PreviewPagesTest.layout(shell);
                View tabRow = (View) page.findViewWithTag("section:" + tab).getParent();
                LinearLayout content = visibleContent(page);
                assertNotNull(tab + " content", content);
                boolean first = true;
                for (int i = 0; i < content.getChildCount() - 1; i++) {
                    View heading = content.getChildAt(i);
                    if (!(heading instanceof android.widget.TextView) || heading.isFocusable())
                        continue;
                    // RULES §26 (found by the P45 comparison): headings 32 px at 1080p, medium weight, white.
                    android.widget.TextView words = (android.widget.TextView) heading;
                    float size = 16 * words.getResources().getDisplayMetrics().scaledDensity;
                    assertEquals(tab + ": heading size", size, words.getTextSize(), 0.5f);
                    assertEquals(tab + ": heading white", 0xFFFFFFFF, words.getCurrentTextColor());
                    View row = content.getChildAt(i + 1);
                    if (first) {
                        firstGaps.add(top(heading) - bottom(tabRow));
                        first = false;
                    }
                    int toCards = top(row) + row.getPaddingTop() - bottom(heading);
                    assertTrue(tab + ": cards about 26 px under the heading (" + toCards + ")",
                               Math.abs(toCards - below) <= 3);
                }
                // Bring the tabs and their content into view for the render.
                int pageTop = top(page);
                page.scrollTo(0, Math.max(0, top(tabRow) - pageTop + page.getScrollY() - 8));
                PreviewPagesTest.layout(shell);
                PreviewPagesTest.capture(shell, "p18-" + tab.toLowerCase() + "-heading");
                page.scrollTo(0, 0);
                PreviewPagesTest.layout(shell);
            }
            assertEquals("two tabs measured", 2, firstGaps.size());
            assertTrue("the first heading sits alike on every tab " + firstGaps,
                       Math.abs(firstGaps.get(0) - firstGaps.get(1)) <= 2);
        } finally {
            host.pause().stop().destroy();
        }
    }

    private static LinearLayout visibleContent(View root) {
        if (!root.isShown())
            return null;
        if ("details.section.content".equals(root.getTag()) && ((ViewGroup) root).getChildCount() > 0)
            return (LinearLayout) root;
        if (root instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) root).getChildCount(); i++) {
                LinearLayout found = visibleContent(((ViewGroup) root).getChildAt(i));
                if (found != null)
                    return found;
            }
        return null;
    }

    private static int top(View view) {
        int[] at = new int[2];
        view.getLocationInWindow(at);
        return at[1];
    }

    private static int bottom(View view) {
        return top(view) + view.getHeight();
    }

    private static List<Episode> episodes(int season) {
        List<Episode> list = new ArrayList<>();
        for (int n = 1; n <= 4; n++) {
            long id = 100 * season + n;
            list.add(new Episode(id, id, season, n, "Episode " + n, 1642377600000L, 0, "", "Synopsis",
                                 "Fixture Series", "/fixture/tv/S" + season + "E" + n, null, null, 0, 0, 0, 0, false,
                                 false, false, false, 1, 0, 1920, 1080, null, null, null, null, 0, 1, 2000));
        }
        return list;
    }
}
