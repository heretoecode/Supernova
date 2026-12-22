package com.archos.mediacenter.video.leanback;

import android.app.Application;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.search.PreviewSearchTestAccess;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeSet;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.shadows.ShadowLooper;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 0.159.4: the panels and lists of Customise Home, Customise page, Filters and Home's row settings (R247, R249–R251,
 * R255, R257–R262, R268).
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R247R268PanelsAndListsTest
{
    private ActivityController<TopNavigationTest.Host> host;
    private Snapshot snapshot;
    private final CustomLibraryPage page = new CustomLibraryPage();

    @Before
    public void setUp()
    {
        PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication()).edit().clear().commit();
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        snapshot = Review0158Fixture.snapshot();
        String[] languages = {"en", "und", "fre", "xx", ""};
        String[] studios = {"Lighthouse Pictures", "Aster Films", "North Pier"};
        int i = 0;
        for (Entry entry : snapshot.movies)
        {
            entry.language = languages[i % languages.length];
            entry.studio = studios[i++ % studios.length];
        }
        Entry show = snapshot.shows.get(0);
        snapshot.shows.set(0, new Entry(show.media, show.added, show.show, "Sci-Fi & Fantasy|Drama"));
        PreviewLibraryLoader.cached = snapshot;
    }

    private Dialog customisePage(View button)
    {
        Dialog dialog = LibraryCustomisePanel.show(host.get(), new LibraryCustomisePanel.Host() {
            public CustomLibraryPage page()
            {
                return page;
            }

            public Snapshot snapshot()
            {
                return snapshot;
            }

            public int show()
            {
                return 0;
            }

            public void setShow(int show)
            {
            }

            public boolean list()
            {
                return false;
            }

            public void setList(boolean list)
            {
            }

            public String sort()
            {
                return LibraryPageModel.TITLE;
            }

            public void setSort(String key)
            {
            }

            public boolean ascending()
            {
                return true;
            }

            public void setAscending(boolean value)
            {
            }

            public void pageChanged()
            {
            }

            public void deletePage()
            {
            }
        }, button);
        ShadowLooper.idleMainLooper();
        return dialog;
    }

    private Dialog open(Dialog panel, String row)
    {
        View view = find(panel, row);
        assertNotNull(row, view);
        view.requestFocus();
        view.performClick();
        ShadowLooper.idleMainLooper();
        Dialog list = ShadowDialog.getLatestDialog();
        assertTrue("a list opened", list != panel);
        return list;
    }

    private static View find(Dialog dialog, String tag)
    {
        return dialog.getWindow().getDecorView().findViewWithTag(tag);
    }

    private static String words(Dialog list, String tag)
    {
        View view = find(list, tag);
        return view instanceof TextView ? String.valueOf(((TextView) view).getText()) : null;
    }

    /** The list's rows from top to bottom: headings in capitals' place as "— Name", items by their label. */
    private static List<String> order(Dialog list)
    {
        List<String> found = new ArrayList<>();
        ViewGroup rows = (ViewGroup) find(list, "choice.rows");
        for (int i = 0; i < rows.getChildCount(); i++)
        {
            View row = rows.getChildAt(i);
            Object label = row.getTag() instanceof Integer ? row.findViewWithTag("preview-label:" + row.getTag()) : null;
            found.add(label != null ? String.valueOf(((TextView) label).getText()) : "— " + row.getContentDescription());
        }
        return found;
    }

    private static View layOut(Dialog dialog)
    {
        View decor = dialog.getWindow().getDecorView();
        WindowManager.LayoutParams at = dialog.getWindow().getAttributes();
        decor.measure(View.MeasureSpec.makeMeasureSpec(at.width, View.MeasureSpec.EXACTLY),
                      View.MeasureSpec.makeMeasureSpec(at.height, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, at.width, at.height);
        return decor;
    }

    private static void press(View row, int key)
    {
        row.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        ShadowLooper.idleMainLooper();
    }

    // R247, R262 ---------------------------------------------------------------------------------------------------

    @Test
    public void aPanelKeepsTwentyFourPixelsClearOfItsButton()
    {
        // Home (1080p, measured on the Shield): the button ends at 1103, the panel is 795 wide.
        Rect home = new Rect(817, 860, 1103, 926);
        assertArrayEquals(new int[] {1127, 112}, FloatingPanel.clear(home, 795, 1868, 112, 24, 640));
        // An own page: the button is at the right end of the toolbar, so the panel opens under it.
        Rect library = new Rect(1580, 130, 1868, 196);
        assertArrayEquals(new int[] {1073, 220}, FloatingPanel.clear(library, 795, 1868, 112, 24, 640));
        assertArrayEquals("nothing in the way", new int[] {1068, 112},
                          FloatingPanel.clear(new Rect(52, 860, 300, 926), 800, 1868, 112, 24, 640));
        assertArrayEquals("no button", new int[] {1068, 112}, FloatingPanel.clear(null, 800, 1868, 112, 24, 640));
    }

    @Test
    public void customisePageOpensUnderItsButtonAndCoversNoneOfIt() throws Exception
    {
        FrameLayout frame = new FrameLayout(host.get());
        TextView button = new TextView(host.get());
        frame.addView(button, new FrameLayout.LayoutParams(288, 66));
        host.get().setContentView(frame);
        ShadowLooper.idleMainLooper();
        button.setX(1580);
        button.setY(130);
        Rect at = FloatingPanel.onScreen(button);
        Dialog panel = customisePage(button);
        Rect shown = PreviewDialog.frameOf(panel);
        assertFalse("button " + at + ", panel " + shown, Rect.intersects(at, shown));
        assertTrue("24 px clear", shown.top - at.bottom >= 24 || shown.left - at.right >= 24);
        assertTrue("on the screen", shown.bottom <= 1080);
        PreviewPagesTest.capture(layOut(panel), "r262-customise-page-under-its-button");
    }

    // R249, R250 ---------------------------------------------------------------------------------------------------

    @Test
    public void theYearListIsTheSameFromCustomiseAndHome() throws Exception
    {
        Dialog panel = customisePage(null);
        Dialog list = open(panel, "customise.years");
        List<String> library = order(list);
        assertEquals("— Quick Choices", library.get(0));
        assertEquals("Any year", library.get(1));
        assertEquals("From", library.get(library.size() - 2));
        assertEquals("To", library.get(library.size() - 1));
        assertEquals("— Your Own Range", library.get(library.size() - 3));
        assertTrue("no decades, no This year: " + library, library.size() <= 6);
        assertTrue("span and count", words(list, "preview-second:1").matches("\\d{4} – \\d{4} · \\d+ titles"));
        int from = library.size() - 2;
        assertEquals("range-from", kind(find(list, "preview-label:" + from)));
        assertEquals("range-to", kind(find(list, "preview-label:" + (from + 1))));
        String oldest = String.valueOf(LibraryFilters.years(LibraryLists.everything(snapshot))
                                           .stream().mapToInt(Integer::intValue).min().getAsInt());
        assertEquals("‹  " + oldest + "  ›", words(list, "preview-step:" + from));
        View row = (View) find(list, "preview-label:" + from).getParent();
        row.requestFocus();
        press(row, KeyEvent.KEYCODE_DPAD_RIGHT);
        assertTrue("Right moves From to the next year that holds a title", page.year > Integer.parseInt(oldest));
        assertEquals("‹  " + page.year + "  ›", words(list, "preview-step:" + from));
        assertEquals("From " + page.year, ((TextView) find(panel, "customise.years").findViewWithTag("value"))
                                              .getText().toString());
        PreviewPagesTest.capture(layOut(list), "r249-year-list");
        list.dismiss();
        panel.dismiss();
        Dialog home = homeRow();
        Dialog again = open(home, "home.row.years");
        assertEquals("one Year list everywhere", library, order(again));
    }

    private Dialog homeRow()
    {
        PreviewHomeRows.customise(host.get(), () -> {
        });
        ShadowLooper.idleMainLooper();
        Dialog customise = ShadowDialog.getLatestDialog();
        find(customise, "home.customise.add").performClick();
        ShadowLooper.idleMainLooper();
        return ShadowDialog.getLatestDialog();
    }

    private static String kind(View label)
    {
        View row = (View) label.getParent();
        ImageView icon = (ImageView) ((ViewGroup) row).getChildAt(0);
        return org.robolectric.util.ReflectionHelpers.getField(icon.getDrawable(), "kind");
    }

    @Test
    public void steppedValuesAlwaysShowTheirArrowsSoftAtRest()
    {
        Dialog row = homeRow();
        for (String tag : new String[] {"home.row.includes", "home.row.rating", "home.row.maximum"})
        {
            LinearLayout chips = find(row, tag).findViewWithTag("chips");
            boolean seen = false;
            for (int i = 0; i < chips.getChildCount(); i++)
            {
                TextView chip = (TextView) chips.getChildAt(i);
                if (chip.getVisibility() != View.VISIBLE)
                {
                    continue;
                }
                seen = true;
                android.text.Spanned text = (android.text.Spanned) chip.getText();
                assertTrue(tag, text.toString().startsWith("‹") && text.toString().endsWith("›"));
                int colour = text.getSpans(0, 1, android.text.style.ForegroundColorSpan.class)[0].getForegroundColor();
                assertEquals(tag + " soft, not hidden", FloatingPanel.ARROW_REST, colour);
            }
            assertTrue(tag, seen);
        }
    }

    // R251 --------------------------------------------------------------------------------------------------------

    @Test
    public void addARowAndARowsSettingsAreOneWidth() throws Exception
    {
        Dialog add = homeRow();
        assertEquals("732 px at 1080p", 732, add.getWindow().getAttributes().width);
        PreviewPagesTest.capture(layOut(add), "r251-add-a-row");
        PreviewHomeRows model = new PreviewHomeRows(host.get());
        PreviewHomeRows.Row row = new PreviewHomeRows.Row("custom:one", "Sunday films with a long name to be cut");
        model.rows.add(row);
        model.save();
        PreviewHomeRows.customise(host.get(), () -> {
        });
        ShadowLooper.idleMainLooper();
        View line = find(ShadowDialog.getLatestDialog(), "home.customise.row:custom:one");
        line.requestFocus();
        press(line, KeyEvent.KEYCODE_DPAD_RIGHT);
        press(line, KeyEvent.KEYCODE_DPAD_RIGHT);
        line.performClick();
        ShadowLooper.idleMainLooper();
        Dialog edit = ShadowDialog.getLatestDialog();
        assertNotNull("the row's settings", find(edit, "home.row.name"));
        assertEquals("the same panel, the same width", 732, edit.getWindow().getAttributes().width);
    }

    // R255 --------------------------------------------------------------------------------------------------------

    @Test
    public void deleteThisPageSitsWhollyInsideThePanel() throws Exception
    {
        Dialog panel = customisePage(null);
        View decor = layOut(panel);
        View row = find(panel, "customise.delete");
        TextView note = row.findViewWithTag("note");
        assertEquals("the note only while focused", View.INVISIBLE, note.getVisibility());
        assertNull("no pill", row.findViewWithTag("buttons"));
        assertNull("one line", row.findViewWithTag("second"));
        row.requestFocus();
        layOut(panel);
        assertTrue(row.isFocused());
        assertEquals(View.VISIBLE, note.getVisibility());
        ScrollView scroll = (ScrollView) find(panel, "floating.panel").getParent();
        Rect box = new Rect(0, 0, row.getWidth(), row.getHeight());
        ((ViewGroup) find(panel, "floating.panel")).offsetDescendantRectToMyCoords(row, box);
        // As on the TV: what a focused row asks the scroll view for.
        scroll.requestChildRectangleOnScreen(find(panel, "floating.panel"), new Rect(box), true);
        int below = scroll.getHeight() - (box.bottom - scroll.getScrollY());
        assertTrue("26 px under the focused row, was cut off (" + below + ")", below >= 26);
        PreviewPagesTest.capture(decor, "r255-delete-this-page");
    }

    // R257 --------------------------------------------------------------------------------------------------------

    @Test
    public void aListOpensOnTopOfItsPanelOverTheSameSpot() throws Exception
    {
        Dialog panel = customisePage(null);
        Rect under = PreviewDialog.frameOf(panel);
        for (String row : new String[] {"customise.genres", "customise.years", "customise.language",
            "customise.studio"})
        {
            Dialog list = open(panel, row);
            Rect on = PreviewDialog.frameOf(list);
            assertEquals(row + ": the panel's top", under.top, on.top);
            assertEquals(row + ": the panel's right edge", under.right, on.right);
            assertTrue(row + ": the panel's width at least", on.width() >= under.width());
            assertTrue(row + ": on the screen", on.bottom <= 1080);
            list.dismiss();
            ShadowLooper.idleMainLooper();
        }
        Dialog home = homeRow();
        Rect settings = PreviewDialog.frameOf(home);
        for (String row : new String[] {"home.row.genres", "home.row.years", "home.row.sort"})
        {
            Dialog list = open(home, row);
            Rect on = PreviewDialog.frameOf(list);
            assertEquals(row + ": the panel's top", settings.top, on.top);
            assertEquals(row + ": the panel's right edge", settings.right, on.right);
            list.dismiss();
            ShadowLooper.idleMainLooper();
        }
        // The icon picker opens just under its row, which stays in view (users-tags-v8/tv/17).
        Dialog picker = open(home, "home.row.icon");
        assertEquals("the picker's right edge", settings.right, PreviewDialog.frameOf(picker).right);
        assertTrue("under the panel's top", PreviewDialog.frameOf(picker).top > settings.top);
        picker.dismiss();
        ShadowLooper.idleMainLooper();
        // The Filters menu drops from the left: a wider list keeps the menu's left edge.
        assertArrayEquals(new int[] {104, 210, 600},
                          PreviewDialog.onTop(new Rect(104, 210, 504, 500), 600, 1920, 28, false));
    }

    // R258, R261 --------------------------------------------------------------------------------------------------

    @Test
    public void whatIsChosenComesFirstAndMovesOnlyWhenTheListOpensAgain() throws Exception
    {
        page.genres.addAll(Arrays.asList("Thriller", "Comedy"));
        Dialog panel = customisePage(null);
        Dialog list = open(panel, "customise.genres");
        List<String> rows = order(list);
        assertEquals("Match", rows.get(0));
        assertEquals("— Chosen", rows.get(1));
        assertTrue(rows.get(2).startsWith("Comedy · "));
        assertTrue(rows.get(3).startsWith("Thriller · "));
        assertEquals("— All Genres", rows.get(4));
        List<String> rest = new ArrayList<>(rows.subList(5, rows.size()));
        List<String> sorted = new ArrayList<>(rest);
        sorted.sort(String::compareToIgnoreCase);
        assertEquals("A to Z", sorted, rest);
        PreviewPagesTest.capture(layOut(list), "r258-chosen-first");
        ViewGroup box = (ViewGroup) find(list, "choice.rows");
        View drama = null;
        for (int i = 0; i < box.getChildCount(); i++)
        {
            CharSequence words = box.getChildAt(i).getContentDescription();
            drama = String.valueOf(words).startsWith("Drama") ? box.getChildAt(i) : drama;
        }
        drama.requestFocus();
        drama.performClick();
        assertTrue(page.genres.contains("Drama"));
        assertEquals("nothing moves under the remote", rows, order(list));
        assertTrue(drama.isFocused());
        list.dismiss();
        ShadowLooper.idleMainLooper();
        List<String> again = order(open(panel, "customise.genres"));
        assertTrue("up under Chosen next time: " + again, again.get(3).startsWith("Drama · "));
    }

    @Test
    public void aNetworkShowsTheTvAndAStudioTheBuilding() throws Exception
    {
        Entry film = snapshot.movies.get(0);
        Entry show = snapshot.shows.get(0);
        film.studio = "Aster Films";
        show.studio = "Harbour TV";
        assertEquals(new TreeSet<>(Arrays.asList("Harbour TV")), LibraryLists.networks(Arrays.asList(film, show)));
        Dialog list = open(customisePage(null), "customise.studio");
        PreviewPagesTest.capture(layOut(list), "r94-network-and-studio-icons");
    }

    @Test
    public void severalStudiosCanBeChosen()
    {
        Dialog panel = customisePage(null);
        Dialog list = open(panel, "customise.studio");
        ((View) find(list, "preview-label:0").getParent()).performClick();
        ((View) find(list, "preview-label:2").getParent()).performClick();
        assertEquals(new TreeSet<>(Arrays.asList("Aster Films", "North Pier")), new TreeSet<>(page.studios()));
        int films = 0;
        for (Entry entry : snapshot.movies)
        {
            films += page.studios().contains(entry.studio) ? 1 : 0;
        }
        assertEquals(films, page.entries(snapshot).stream()
                                .filter(e -> page.studios().contains(e.studio)).count());
        assertEquals(films, page.entries(snapshot).size());
    }

    @Test
    public void oneGenreCountForSearchFiltersCustomiseAndHome()
    {
        Map<String, Integer> counts = LibraryLists.genreCounts(LibraryLists.everything(snapshot));
        assertFalse("TV's joint genre counts under the film ones", counts.containsKey("Sci-Fi & Fantasy"));
        assertEquals("Search's landing", counts, PreviewSearchTestAccess.genreCounts(host.get()));
        Dialog panel = customisePage(null);
        List<String> customise = order(open(panel, "customise.genres"));
        List<String> home = order(open(homeRow(), "home.row.genres"));
        assertEquals("the same list and counts", customise, home);
        for (Map.Entry<String, Integer> genre : counts.entrySet())
        {
            assertTrue(genre.toString(),
                       customise.contains(genre.getKey() + " · " + LibraryLists.titles(genre.getValue())));
        }
    }

    // R259 --------------------------------------------------------------------------------------------------------

    @Test
    public void titlesWithNoLanguageAreUnknownAndLast() throws Exception
    {
        Dialog panel = customisePage(null);
        Dialog list = open(panel, "customise.language");
        List<String> rows = order(list);
        assertEquals("Any", rows.get(0));
        String last = rows.get(rows.size() - 1);
        assertTrue("last: " + rows, last.startsWith("Unknown · "));
        for (String row : rows)
        {
            assertFalse("no raw codes: " + rows, row.matches("[a-z]{2,3} · .*"));
        }
        assertTrue(rows.stream().anyMatch(row -> row.startsWith("French · ")));
        PreviewLanguageIcon tile = (PreviewLanguageIcon) ((ImageView) ((ViewGroup) find(
            list, "preview-label:" + (rows.size() - 1)).getParent()).getChildAt(0)).getDrawable();
        assertTrue("the plain grey tile, not Automatic's sparkle", tile.plain());
        ((View) find(list, "preview-label:" + (rows.size() - 1)).getParent()).performClick();
        assertEquals("choosing it shows those titles", Integer.parseInt(last.replaceAll("\\D", "")),
                     page.entries(snapshot).size());
        assertEquals("Unknown", SharedMetadata.languageName("und"));
        assertEquals("Unknown", SharedMetadata.languageName("qqq"));
    }

    // R260, R268 -------------------------------------------------------------------------------------------------

    /** The grains of a speckled page, in the fade's band, are the page's own: nothing is painted over them. */
    @Test
    public void theFadeTakesTheWordsAwayAndLeavesThePageAlone() throws Exception
    {
        int width = 600;
        int height = 700;
        FrameLayout pageView = new FrameLayout(host.get());
        Bitmap grain = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        grain.eraseColor(Color.BLACK);
        Random random = new Random(7);
        for (int i = 0; i < 4200; i++)
        {
            grain.setPixel(random.nextInt(width), random.nextInt(height), Color.WHITE);
        }
        pageView.setBackground(new android.graphics.drawable.BitmapDrawable(host.get().getResources(), grain));
        FadeBands.List scroll = new FadeBands.List(host.get());
        LinearLayout lines = new LinearLayout(host.get());
        lines.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < 40; i++)
        {
            View line = new View(host.get());
            line.setBackgroundColor(Color.RED);
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(300, 60);
            lines.addView(line, size);
        }
        scroll.addView(lines);
        pageView.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        pageView.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                         View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        pageView.layout(0, 0, width, height);
        scroll.scrollTo(0, 600);
        Bitmap drawn = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        pageView.draw(new Canvas(drawn));
        // Right of the lines, every pixel of the page is untouched, in the bands too (their arrow is left of here).
        for (int y = 0; y < height; y++)
        {
            for (int x = 330; x < width; x++)
            {
                assertEquals("page painted over at " + x + "," + y, grain.getPixel(x, y), drawn.getPixel(x, y));
            }
        }
        // Where the lines are, the band's outer half shows none of them, and its inner edge all of them.
        int band = FadeBands.bandHeight(scroll);
        assertEquals(84, band);
        for (int y : new int[] {2, band / 2, height - band / 2, height - 3})
        {
            int pixel = drawn.getPixel(100, y);
            assertTrue("no line under the arrow at " + y, Color.red(pixel) == Color.green(pixel));
        }
        assertEquals(Color.RED, drawn.getPixel(100, band + 1));
        assertEquals(Color.RED, drawn.getPixel(100, height - band - 2));
        PreviewPagesTest.capture(pageView, "r268-fade-over-the-speckle");
    }

    @Test
    public void aFocusedRowStopsClearOfTheBand()
    {
        String[] options = new String[40];
        for (int i = 0; i < options.length; i++)
        {
            options[i] = "Choice " + i;
        }
        Dialog list = PreviewDialog.menuBelow(host.get(), null, "Things", options, null, Collections.emptySet(), 0,
                                              true, n -> {
                                              });
        layOut(list);
        ScrollView scroll = (ScrollView) find(list, "choice.rows").getParent();
        View row = (View) find(list, "preview-label:20").getParent();
        scroll.requestChildRectangleOnScreen((View) row.getParent(),
                                             new Rect(0, row.getTop(), row.getWidth(), row.getBottom()), true);
        int bottom = row.getBottom() - scroll.getScrollY();
        assertTrue("a row stops above the foot's band", bottom <= scroll.getHeight() - FadeBands.bandHeight(scroll));
        list.dismiss();
    }

    @Test
    public void everyScrollingListUsesTheOneFade() throws Exception
    {
        java.io.File root = new java.io.File("src/main/java/com/archos/mediacenter/video/leanback");
        try (java.util.stream.Stream<java.nio.file.Path> files = java.nio.file.Files.walk(root.toPath()))
        {
            for (java.nio.file.Path file : (Iterable<java.nio.file.Path>) files::iterator)
            {
                if (!file.toString().endsWith(".java") || file.endsWith("FadeBands.java"))
                {
                    continue;
                }
                String source = new String(java.nio.file.Files.readAllBytes(file), "UTF-8");
                assertFalse(file + " paints a band of its own", source.contains("FadeBands.attachOnPage"));
            }
        }
    }
}
