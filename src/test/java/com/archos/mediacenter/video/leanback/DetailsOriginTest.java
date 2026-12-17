package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.view.View;
import android.widget.Button;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * Brief 0.158.22 item 7, RULES §2 (owner, 6 Dec): Details marks where you came from. Before, Details marked Movies
 * for a film and TV Shows for an episode whatever page opened it (a film from the Home hero marked Movies).
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class DetailsOriginTest
{
    private static final String[] TAGS = {"home", "movies", "tv", "network", "settings", "search", "custom"};

    @Test
    public void detailsMarksThePageItWasOpenedFrom() throws Exception
    {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            for (int from : new int[] {0, 1, 2, 6, 5}) {
                bar(host).selectTab(from);
                TopNavigation details = bar(host);
                details.selectOrigin();
                assertMarked(details, from);
                if (from == 0) {
                    PreviewPagesTest.layout(details);
                    PreviewPagesTest.capture(details, "details-marks-home-when-opened-from-home");
                }
            }
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void detailsFromDetailsStillMarksWhereTheJourneyBegan() throws Exception
    {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            bar(host).selectTab(0);
            bar(host).selectOrigin();
            TopNavigation moreLikeThis = bar(host);
            moreLikeThis.selectOrigin();
            assertMarked(moreLikeThis, 0);
            assertEquals(0, TopNavigation.origin());
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void noPageOpenedFromAnotherMarksByTheTitlesKind() throws Exception
    {
        String root = "src/main/java/com/archos/mediacenter/video/";
        String[] pages = {
            "leanback/details/VideoDetailsFragment.java", "leanback/details/PreviewSeasonActivity.java",
            "leanback/details/PreviewShowActivity.java", "streaming/PreviewRemoteDetailsActivity.java"};
        for (String page : pages) {
            String source = new String(Files.readAllBytes(Path.of(root + page)));
            assertTrue(page + " marks its origin", source.contains(".selectOrigin();"));
            assertFalse(page + " never picks the mark itself", source.matches("(?s).*\\.selectTab\\(.*"));
        }
    }

    private static TopNavigation bar(ActivityController<TopNavigationTest.Host> host)
    {
        Button content = new Button(host.get());
        TopNavigation nav = new TopNavigation(host.get(), content, index -> {
        }, () -> true);
        host.get().setContentView(nav);
        return nav;
    }

    private static void assertMarked(TopNavigation nav, int index)
    {
        for (int i = 0; i < TAGS.length; i++) {
            View tab = nav.findViewWithTag("semantic:topnav." + TAGS[i]);
            assertEquals("tab " + TAGS[i] + " (opened from " + TAGS[index] + ")", i == index, tab.isSelected());
        }
    }
}
