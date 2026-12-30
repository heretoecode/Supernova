package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import com.archos.mediascraper.BaseTags;
import com.archos.mediascraper.EpisodeTags;
import com.archos.mediascraper.MovieTags;
import com.archos.mediascraper.ShowTags;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * Fix match (REVIEW_0158_25 R104–R112; FILES.md › Fix match page, `fix-match-0158-25/tv/01`–`03`): the keyboard
 * wholly on screen with no Done / Cancel, the help line that wraps, the number and year in the file name ranking
 * that title first, a show matched as a whole show, §9 arrows and no scroll bar, and cancelled requests not faults.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R104R112FixMatchTest
{
    private static String source(String path) throws Exception
    {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }

    private static MovieTags movie(String title, int year, long id)
    {
        MovieTags tags = new MovieTags();
        tags.setTitle(title);
        tags.setYear(year);
        tags.setOnlineId(id);
        return tags;
    }

    private static EpisodeTags episode(int season, int number, String title, String plot)
    {
        EpisodeTags tags = new EpisodeTags();
        tags.setSeason(season);
        tags.setEpisode(number);
        tags.setTitle(title);
        tags.setPlot(plot);
        tags.setOnlineId(5000 + number);
        ShowTags show = new ShowTags();
        show.setTitle("Harbour Wives");
        tags.setShowTags(show);
        return tags;
    }

    private static <T extends View> T find(View view, Class<T> kind)
    {
        if (kind.isInstance(view))
        {
            return kind.cast(view);
        }
        if (view instanceof ViewGroup)
        {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++)
            {
                T found = find(group.getChildAt(i), kind);
                if (found != null)
                {
                    return found;
                }
            }
        }
        return null;
    }

    private PreviewMatchSearch page(ActivityController<TopNavigationTest.Host> host, String title)
    {
        FrameLayout screen = new FrameLayout(host.get());
        screen.setBackgroundColor(0xFF000000);
        // Under the top bar, as the real page sits in TopNavigation.
        screen.setPadding(0, TvLayout.heroTop(host.get()), 0, 0);
        PreviewMatchSearch search = new PreviewMatchSearch(host.get(), title, text -> {
        }, chosen -> {
        });
        screen.addView(search, new FrameLayout.LayoutParams(-1, -1));
        host.get().setContentView(screen);
        return search;
    }

    private static void keyboardFits(View root)
    {
        PreviewKeyboard keyboard = find(root, PreviewKeyboard.class);
        assertNotNull(keyboard);
        int[] at = new int[2];
        keyboard.getLocationInWindow(at);
        int screen = root.getResources().getDisplayMetrics().heightPixels;
        assertTrue("The keyboard's bottom row is on screen: " + (at[1] + keyboard.getHeight()) + " of " + screen,
                   at[1] + keyboard.getHeight() <= screen);
        View done = Review0158Fixture.byText(keyboard, "Done");
        assertTrue("A search: no Done / Cancel", done == null || !done.isShown());
    }

    @Test
    public void r104r106r107MovieKeyboardFitsAndTheNumberedTitleIsFirst() throws Exception
    {
        ActivityController<TopNavigationTest.Host> host = Robolectric.buildActivity(TopNavigationTest.Host.class);
        host.setup();
        PreviewMatchSearch search = page(host, "Lantern Hill");
        search.setThisTitle("movie", "Lantern Hill", null, "Lantern Hill · 2026 · Movie", "File",
                            "Lantern Hill (2026) {tmdb-100234}.mp4", "Seedbox › Movies · 2.3 GB");
        search.setFileHints("Lantern Hill (2026) {tmdb-100234}.mp4", "/Movies/Lantern Hill (2026)");
        search.setCurrentOnlineId(100234);
        List<BaseTags> found = new ArrayList<>(Arrays.asList(
            movie("Lantern Hill", 2014, 31337), movie("Lantern Hill Road", 1994, 4242),
            movie("Lantern Hill", 2026, 100234), movie("The Lanterns of Hill End", 2019, 777)));
        search.setResults(found);
        View root = host.get().getWindow().getDecorView();
        Review0158Fixture.settle(root);
        View first = root.findViewWithTag("semantic:match.result:0");
        assertEquals("Lantern Hill (2026)", first.getContentDescription().toString());
        assertNotNull(first.findViewWithTag("semantic:match.current"));
        TextView reason = (TextView) first.findViewWithTag("semantic:match.reason");
        assertEquals(MatchHints.BY_NUMBER, reason.getText().toString());
        TextView help = (TextView) root.findViewWithTag("semantic:match.help");
        assertEquals(PreviewMatchSearch.HELP_MOVIE, help.getText().toString());
        assertTrue("The help line wraps, never runs off", help.getLineCount() >= 1 && help.getRight() <= 1920);
        ScrollView scroll = (ScrollView) root.findViewWithTag("semantic:match.scroll");
        assertFalse("No scroll bar (R109)", scroll.isVerticalScrollBarEnabled());
        keyboardFits(root);
        first.requestFocus();
        Review0158Fixture.settle(root);
        assertTrue(Review0158Fixture.anyText(first, "Refresh and return") != null);
        PreviewPagesTest.capture(root, "r104-fix-match-movie");
        // R282: the poster is cut to the round corners of its edge.
        View poster = ((ViewGroup) first).getChildAt(0);
        assertTrue("Cut to its corners", poster.getClipToOutline());
        GradientDrawable card = (GradientDrawable) poster.getBackground();
        assertEquals(4 * poster.getResources().getDisplayMetrics().density, card.getCornerRadius(), 0.5f);
        // R280: both buttons on one line, whole, inside the row, each icon in its words' colour.
        for (String tag : new String[] {"semantic:match.return", "semantic:match.stay"})
        {
            TextView button = first.findViewWithTag(tag);
            assertEquals(tag + " is on one line", 1, button.getLineCount());
            assertEquals(tag + " is whole", 0, button.getLayout().getEllipsisCount(0));
            Rect place = new Rect(0, 0, button.getWidth(), button.getHeight());
            ((ViewGroup) first).offsetDescendantRectToMyCoords(button, place);
            assertTrue(tag + " fits its row", place.right <= first.getWidth());
            assertEquals(tag + ": the icon is in the words' colour",
                         new PorterDuffColorFilter(button.getCurrentTextColor(), PorterDuff.Mode.SRC_IN),
                         button.getCompoundDrawables()[0].getColorFilter());
        }
    }

    private static void press(View root, int key)
    {
        root.dispatchKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, key));
        root.dispatchKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, key));
        Review0158Fixture.settle(root);
    }

    /** #305: the chosen row shows the work in its buttons' place; Refresh and stay then leaves it marked Current. */
    @Test
    public void theChosenRowShowsTheWorkInItsPlace() throws Exception
    {
        ActivityController<TopNavigationTest.Host> host = Robolectric.buildActivity(TopNavigationTest.Host.class);
        host.setup();
        PreviewMatchSearch search = page(host, "Lantern Hill");
        BaseTags current = movie("Lantern Hill", 2026, 100234);
        search.setCurrentOnlineId(100234);
        search.setResults(new ArrayList<>(Arrays.asList(current, movie("Lantern Hill Road", 1994, 4242))));
        View root = host.get().getWindow().getDecorView();
        Review0158Fixture.settle(root);
        root.findViewWithTag("semantic:match.result:0").requestFocus();
        press(root, android.view.KeyEvent.KEYCODE_DPAD_RIGHT);
        press(root, android.view.KeyEvent.KEYCODE_DPAD_CENTER);
        search.working(current);
        Review0158Fixture.settle(root);
        View row = root.findViewWithTag("semantic:match.result:0");
        assertNotNull(Review0158Fixture.anyText(row, "Refreshing…"));
        assertFalse("in the buttons' place", row.findViewWithTag("semantic:match.stay").isShown());
        search.worked(3, 12);
        Review0158Fixture.settle(root);
        assertNotNull(Review0158Fixture.anyText(row, "Refreshing 3 of 12…"));
        PreviewPagesTest.capture(root, "fix-match-refreshing");
        press(root, android.view.KeyEvent.KEYCODE_DPAD_DOWN);
        assertTrue("the remote rests on it", row.isFocused());
        assertTrue("the page stays", search.settled(true));
        Review0158Fixture.settle(root);
        row = root.findViewWithTag("semantic:match.result:0");
        assertTrue(row.isFocused());
        assertNotNull(row.findViewWithTag("semantic:match.current"));
        assertTrue("its buttons are back", row.findViewWithTag("semantic:match.stay").isShown());
        assertFalse(PreviewMatchSearch.stayOnFiles);
        press(root, android.view.KeyEvent.KEYCODE_DPAD_CENTER);
        search.working(current);
        assertFalse("Refresh and return leaves the page", search.settled(true));
        host.pause().stop().destroy();
    }

    @Test
    public void r108AShowMatchesAsAWholeShow() throws Exception
    {
        ActivityController<TopNavigationTest.Host> host = Robolectric.buildActivity(TopNavigationTest.Host.class);
        host.setup();
        PreviewMatchSearch search = page(host, "Harbour Wives");
        search.setShowEpisodes(24);
        search.setThisTitle("show", "Harbour Wives", null, "Dine Out · TV show", "In your library",
                            "3 seasons · 24 episodes", "Seedbox › TV Shows › Harbour Wives");
        ShowTags best = new ShowTags();
        best.setTitle("Harbour Wives");
        best.setOnlineId(9001);
        ShowTags reunion = new ShowTags();
        reunion.setTitle("Harbour Wives: Reunion");
        reunion.setOnlineId(9002);
        search.setResults(Arrays.asList(best, reunion));
        View root = host.get().getWindow().getDecorView();
        Review0158Fixture.settle(root);
        assertNotNull(Review0158Fixture.anyText(root, "This show"));
        TextView help = (TextView) root.findViewWithTag("semantic:match.help");
        assertEquals(PreviewMatchSearch.helpShow(24), help.getText().toString());
        View first = root.findViewWithTag("semantic:match.result:0");
        assertEquals("Matches all 24 episodes",
                     ((TextView) first.findViewWithTag("semantic:match.reason")).getText().toString());
        keyboardFits(root);
        PreviewPagesTest.capture(root, "r108-fix-match-whole-show");
        String pages = source("src/main/java/com/archos/mediacenter/video/leanback/PreviewPages.java");
        assertTrue("A show on a library page opens the whole-show page",
                   pages.contains("LibraryActions.openShowMatch(getContext(), (Tvshow)e.media)"));
        String search2 = source("src/main/java/com/archos/mediacenter/video/leanback/search/PreviewSearch.java");
        assertTrue(search2.contains("LibraryActions.openShowMatch(activity, r.show)"));
    }

    @Test
    public void r105r106AnEpisodeShowsItsDescriptionAndChangeShow() throws Exception
    {
        ActivityController<TopNavigationTest.Host> host = Robolectric.buildActivity(TopNavigationTest.Host.class);
        host.setup();
        PreviewMatchSearch search = page(host, "Harbour Wives · S2 E7");
        search.setThisTitle("episode", "S2 E7 · The Long Lunch", null, "Harbour Wives", "File",
                            "Harbour.Wives.S02E07.1080p.mkv", "Seedbox › TV Shows · 1.4 GB");
        search.parentSeries("Harbour Wives", () -> {
        });
        search.setResults(Arrays.asList(
            episode(2, 6, "Open House", "A viewing goes sideways."),
            episode(2, 7, "The Long Lunch", "Rose finally tells Poppy about the boathouse, and a dinner for twelve "
                + "becomes a dinner for three."),
            episode(2, 8, "Low Tide", "")));
        View root = host.get().getWindow().getDecorView();
        Review0158Fixture.settle(root);
        assertNotNull(root.findViewWithTag("semantic:match.change-series"));
        assertNotNull(Review0158Fixture.anyText(root, "Episodes of Harbour Wives"));
        View second = root.findViewWithTag("semantic:match.result:1");
        second.requestFocus();
        Review0158Fixture.settle(root);
        View plot = second.findViewWithTag("semantic:match.plot");
        assertTrue("The focused episode shows its description (no Match Preview pop-up)", plot.isShown());
        keyboardFits(root);
        PreviewPagesTest.capture(root, "r105-fix-match-one-episode");
        String fragment = source(
            "src/main/java/com/archos/mediacenter/video/leanback/scrapping/FixMatchFragment.java");
        assertFalse("No Match Preview pop-up", fragment.contains("\"Match Preview\""));
    }

    @Test
    public void r107TheNameNumberThenTheYearRankFirst()
    {
        MatchHints numbered = MatchHints.of("Lantern Hill (2026) {tmdb-100234}.mp4");
        assertEquals(100234, numbered.tmdb);
        assertEquals(2026, numbered.year);
        assertEquals("100234", numbered.number());
        MatchHints imdb = MatchHints.of("The.Film.2019.tt0133093.mkv");
        assertEquals("tt0133093", imdb.number());
        MatchHints dated = MatchHints.of("Lantern.Hill.2026.1080p.mkv");
        List<BaseTags> order = dated.ranked(Arrays.asList(movie("Lantern Hill", 2014, 1), movie("Lantern Hill",
                                                                                                2026, 2)));
        assertEquals(2, order.get(0).getOnlineId());
        assertEquals(MatchHints.BY_YEAR, dated.reason(order.get(0)));
        assertNull(MatchHints.of("Lantern.Hill.mkv").number());
    }

    @Test
    public void r110r112FixMatchIsInTheReportAndCancelsAreNotFaults() throws Exception
    {
        String base = source(
            "src/main/java/com/archos/mediacenter/video/leanback/scrapping/FixMatchFragment.java");
        assertTrue(base.contains("\"fix_match_search\""));
        assertTrue(base.contains("\"fix_match_chosen\""));
        String video = source(
            "src/main/java/com/archos/mediacenter/video/leanback/scrapping/FixMatchTitleFragment.java");
        assertTrue(video.contains("\"fix_match_saved\""));
        assertTrue(com.archos.mediacenter.video.streaming.StreamingRepository.cancelled(
            new java.io.InterruptedIOException("interrupted")));
        assertFalse(com.archos.mediacenter.video.streaming.StreamingRepository.cancelled(
            new java.net.SocketTimeoutException("timeout")));
        assertTrue(com.archos.mediacenter.video.streaming.StreamingRepository.cancelled(
            new java.io.IOException("Canceled")));
        assertFalse(com.archos.mediacenter.video.streaming.StreamingRepository.cancelled(
            new java.io.IOException("Connection reset")));
    }
}
