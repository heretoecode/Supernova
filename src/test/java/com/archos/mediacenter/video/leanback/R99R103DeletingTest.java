package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.app.Dialog;
import android.net.Uri;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowSystemClock;

/**
 * Deleting (REVIEW_0158_25 R99–R103; LIBRARY.md › Delete warnings, `rows-captions/tv/18`): the warning fits under the
 * top bar with two or twelve episodes, the poster leaves at once and comes back if a file can't go, the grid's gaps
 * are worked out again after a removal, and memory goes back when the app leaves the screen.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R99R103DeletingTest
{
    /** The pages' cards ask the picture loader for artwork; the test application has none until one is set. */
    @Before
    public void pictureLoader()
    {
        try
        {
            com.squareup.picasso.Picasso.get();
        }
        catch (IllegalStateException none)
        {
            com.squareup.picasso.Picasso.setSingletonInstance(new com.squareup.picasso.Picasso.Builder(
                org.robolectric.RuntimeEnvironment.getApplication()).build());
        }
    }

    private static List<DeleteWarning.File> episodes(int count)
    {
        List<DeleteWarning.File> files = new ArrayList<>();
        for (int i = 1; i <= count; i++)
        {
            int season = i <= 8 ? 1 : 2;
            String name = "Greenwood.S0" + season + "E" + (i < 10 ? "0" : "") + i + ".mkv";
            DeleteWarning.File file = new DeleteWarning.File(Uri.parse("smb://home-server/TV/" + name), name,
                                                             "1080p · 5.1 · HEVC", "Home server", 2_100_000_000L);
            file.season = season;
            file.episode = LibraryActions.episodeLine(season, i, i == 3 ? "" : "The Long Tide, part " + i, name);
            file.inLibrary = i != 4;
            files.add(file);
        }
        return files;
    }

    private View showWarning(ActivityController<TopNavigationTest.Host> host, int count) throws Exception
    {
        FrameLayout page = new FrameLayout(host.get());
        page.setBackgroundColor(0xFF16181C);
        host.get().setContentView(page);
        DeleteWarning.show(host.get(), "Greenwood", true, episodes(count), true, (files, history, trakt, folder) -> {
        });
        Review0158Fixture.settle(page);
        Dialog dialog = ShadowDialog.getLatestDialog();
        View root = dialog.getWindow().getDecorView();
        Review0158Fixture.settle(root);
        int screen = host.get().getResources().getDisplayMetrics().heightPixels;
        int top = TvLayout.heroTop(host.get());
        WindowManager.LayoutParams at = dialog.getWindow().getAttributes();
        assertEquals("Under the top bar", Gravity.TOP, at.gravity & Gravity.VERTICAL_GRAVITY_MASK);
        assertEquals(top, at.y);
        View scroll = root.findViewWithTag("delete.scroll");
        assertTrue("Fits above the screen's foot: " + scroll.getHeight(),
                   top + scroll.getHeight() <= screen - SupernovaStyle.dp(host.get(), DeleteWarning.FOOT_DP));
        View panel = root.findViewWithTag("delete.warning");
        assertEquals("Nothing hidden below: the whole warning shows", panel.getHeight(), scroll.getHeight());
        assertEquals("Delete Greenwood?", ((TextView) root.findViewWithTag("delete.heading")).getText().toString());
        return root;
    }

    @Test
    public void r99TheWarningFitsWithTwoEpisodes() throws Exception
    {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try
        {
            View root = showWarning(host, 2);
            PreviewPagesTest.capture(root, "r99-delete-two-episodes");
            View list = root.findViewWithTag("delete.episodes");
            ViewGroup rows = root.findViewWithTag("delete.rows");
            assertEquals("No empty gap under two episodes", rows.getHeight(), list.getHeight());
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void r99TheWarningFitsWithTwelveEpisodesAndShowsFour() throws Exception
    {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try
        {
            View root = showWarning(host, 12);
            PreviewPagesTest.capture(root, "r99-delete-twelve-episodes");
            View list = root.findViewWithTag("delete.episodes");
            ViewGroup rows = root.findViewWithTag("delete.rows");
            assertTrue("Four episodes show, the rest scroll", list.getHeight() < rows.getHeight());
            assertEquals(DeleteWarning.heightTo((android.widget.LinearLayout) rows, DeleteWarning.VISIBLE_EPISODES),
                         list.getHeight());
            // Clean Up, then the total, then the buttons.
            int[] cleanUp = new int[2];
            int[] total = new int[2];
            int[] keep = new int[2];
            root.findViewWithTag("delete.cleanup.folder").getLocationOnScreen(cleanUp);
            root.findViewWithTag("delete.total").getLocationOnScreen(total);
            root.findViewWithTag("delete.keep").getLocationOnScreen(keep);
            assertTrue(cleanUp[1] < total[1]);
            assertTrue(total[1] < keep[1]);
            assertTrue("Keep files focused first", root.findViewWithTag("delete.keep").isFocused());
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void r99EpisodesWithoutANameReadEpisodeAndTheirNumber()
    {
        assertEquals("S2026 E1202 · Episode 1202",
                     LibraryActions.episodeLine(2026, 1202, "Match of the Day 1964 S2026E1202",
                                                "Match of the Day 1964 S2026E1202.mkv"));
        assertEquals("S2026 E1202 · Episode 1202", LibraryActions.episodeLine(2026, 1202, "", "x.mkv"));
        assertEquals("S1 E2 · The Long Tide", LibraryActions.episodeLine(1, 2, "The Long Tide", "x.mkv"));
        assertEquals(2026, LibraryActions.seasonOf("Match of the Day 1964 S2026E1202.mkv"));
        assertEquals(1202, LibraryActions.episodeOf("Match of the Day 1964 S2026E1202.mkv"));
        assertEquals(2, LibraryActions.seasonOf("Show.s02e05.1080p.mkv"));
        assertEquals(-1, LibraryActions.episodeOf("Show.Special.mkv"));
    }

    @Test
    public void r100TheNoticesSayWhatHappens()
    {
        assertEquals("Deleting Match of the Day · 2 files", LibraryActions.deletingWords("Match of the Day", 2));
        assertEquals("Deleting Anora · 1 file", LibraryActions.deletingWords("Anora", 1));
        assertEquals("Pilot.mkv: Home server didn't delete this file.",
                     LibraryActions.failedWords("Pilot.mkv", "Home server didn't delete this file."));
    }

    /** The title is left out of every page from the moment it is asked to go, whatever the page last read. */
    @Test
    public void r100ThePosterGoesAtOnceAndComesBackIfAFileCannotGo()
    {
        ShadowSystemClock.advanceBy(Duration.ofSeconds(5));
        Snapshot shown = shows(3, 0);
        shown.readAt = SystemClock.elapsedRealtime();
        Object second = shown.shows.get(1).media;
        AtomicInteger drawn = new AtomicInteger();
        Departures.listen(drawn::incrementAndGet);
        try
        {
            Departures.leaving(second);
            assertEquals("the pages are told at once", 1, drawn.get());
            assertEquals(List.of("Series 1", "Series 3"), names(Departures.here(shown.shows, shown)));
            Departures.stays(second);
            assertEquals(2, drawn.get());
            assertEquals("a file couldn't go: it is back", 3, Departures.here(shown.shows, shown).size());

            Departures.leaving(second);
            ShadowSystemClock.advanceBy(Duration.ofSeconds(1));
            Departures.left(second);
            assertEquals("a reading from before still holds it", 2, Departures.here(shown.shows, shown).size());
            ShadowSystemClock.advanceBy(Duration.ofSeconds(1));
            shown.readAt = SystemClock.elapsedRealtime();
            assertEquals("a reading from after is believed", 3, Departures.here(shown.shows, shown).size());
        }
        finally
        {
            Departures.clearForTest();
        }
    }

    private static List<String> names(List<Entry> titles)
    {
        List<String> names = new ArrayList<>();
        titles.forEach(title -> names.add(((Tvshow) title.media).getName()));
        return names;
    }

    private static Snapshot shows(int count, long skip)
    {
        Snapshot s = new Snapshot();
        for (long id = 1; id <= count; id++)
        {
            if (id != skip)
            {
                s.shows.add(new Entry(new Tvshow(id, "Series " + id, null, 1, 4, 0, "/fixture/tv/" + id), 100 - id,
                                      id, "Drama"));
            }
        }
        return s;
    }

    /** The left edge of every poster card on screen, row by row (top → lefts). */
    private static Map<Integer, List<int[]>> rows(RecyclerView list)
    {
        Map<Integer, List<int[]>> rows = new TreeMap<>();
        for (int i = 0; i < list.getChildCount(); i++)
        {
            View child = list.getChildAt(i);
            if (!(child.getTag() instanceof String) || !((String) child.getTag()).matches("s\\d+"))
            {
                continue;
            }
            rows.computeIfAbsent(child.getTop(), k -> new ArrayList<>())
                .add(new int[] {child.getLeft(), child.getRight()});
        }
        return rows;
    }

    @Test
    public void r101AfterARemovalEveryRowKeepsEvenGaps() throws Exception
    {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try
        {
            PreviewPages pages = new PreviewPages(host.get(), (h, item) -> {
            });
            pages.setDiscovery(new PreviewDiscovery());
            pages.setSnapshot(shows(16, -1));
            TopNavigation nav = new TopNavigation(host.get(), pages, pages::setTab, pages::atTop);
            host.get().setContentView(nav);
            pages.setTab(2);
            nav.selectTab(2);
            for (int i = 0; i < 6; i++)
            {
                PreviewPagesTest.layout(nav);
            }
            RecyclerView list = org.robolectric.util.ReflectionHelpers.getField(pages, "list");
            Map<Integer, List<int[]>> before = rows(list);
            // The fifth show goes from the middle of the first row.
            pages.setSnapshot(shows(16, 5));
            for (int i = 0; i < 6; i++)
            {
                PreviewPagesTest.layout(nav);
            }
            Map<Integer, List<int[]>> after = rows(list);
            assertFalse(after.isEmpty());
            List<int[]> firstBefore = before.values().iterator().next();
            for (List<int[]> row : after.values())
            {
                for (int i = 0; i < row.size(); i++)
                {
                    assertEquals("Column " + i + " in the same place as before", firstBefore.get(i)[0], row.get(i)[0]);
                    if (i > 0)
                    {
                        assertTrue("Posters never touch or overlap", row.get(i)[0] > row.get(i - 1)[1]);
                    }
                }
            }
            PreviewPagesTest.capture(nav, "r101-grid-after-removal");
        }
        finally
        {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void r103LeavingTheScreenGivesTheArtworkBack() throws Exception
    {
        String app = new String(Files.readAllBytes(Paths.get(
            "src/main/java/com/archos/mediacenter/video/CustomApplication.java")), StandardCharsets.UTF_8);
        int trim = app.indexOf("static void trimArtwork(int level)");
        String body = app.substring(trim, app.indexOf("public void onCreate()", trim));
        assertTrue(body.contains("FilesArtwork.release()"));
        assertTrue(body.contains("OfficialTitleArtwork.release()"));
        assertTrue(body.contains("TRIM_MEMORY_UI_HIDDEN"));
        com.archos.mediacenter.video.data.FilesArtwork.release();
        OfficialTitleArtwork.release();
    }
}
