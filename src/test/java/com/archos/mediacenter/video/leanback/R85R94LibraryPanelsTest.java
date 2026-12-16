package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.app.Dialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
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

/**
 * Library pages (REVIEW_0158_25 R85–R94; `library-filters-0158-25/tv/01`–`03`): icons that follow focus both ways,
 * lists beside the Filters menu, Match as chips, Your Own Range first with counts, logos that keep their colour, the
 * keyboard over the panel, one genre each with its own icon, languages A to Z with flags, Sort by as steps.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R85R94LibraryPanelsTest
{
    private ActivityController<TopNavigationTest.Host> host;
    private final CustomLibraryPage page = new CustomLibraryPage();
    private Snapshot snapshot;

    @Before
    public void setUp()
    {
        PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication()).edit().clear().commit();
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        snapshot = Review0158Fixture.snapshot();
        String[] languages = {"en", "de", "da", "fr", "es"};
        int i = 0;
        for (Entry entry : snapshot.movies)
            entry.language = languages[i++ % languages.length];
        Entry first = snapshot.shows.get(0);
        snapshot.shows.set(0, new Entry(first.media, first.added, first.show, "Action & Adventure|Drama"));
    }

    private Dialog customise()
    {
        LibraryCustomisePanel.Host fake = new LibraryCustomisePanel.Host() {
            private String sort = LibraryPageModel.TITLE;
            private boolean ascending = true;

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
                return sort;
            }

            public void setSort(String key)
            {
                sort = key;
            }

            public boolean ascending()
            {
                return ascending;
            }

            public void setAscending(boolean value)
            {
                ascending = value;
            }

            public void pageChanged()
            {
            }

            public void deletePage()
            {
            }
        };
        Dialog dialog = LibraryCustomisePanel.show(host.get(), fake);
        ShadowLooper.idleMainLooper();
        return dialog;
    }

    private static View find(Dialog dialog, String tag)
    {
        return dialog.getWindow().getDecorView().findViewWithTag(tag);
    }

    private static List<String> labels(Dialog list)
    {
        List<String> found = new ArrayList<>();
        for (int i = 0; ; i++) {
            View label = find(list, "preview-label:" + i);
            if (!(label instanceof TextView))
                return found;
            found.add(String.valueOf(((TextView) label).getText()));
        }
    }

    @Test
    public void r85r76AGenreIconRedrawsWhenItsColourChanges()
    {
        PreviewGenres.Icon icon = new PreviewGenres.Icon("Drama");
        int[] redrawn = {0};
        icon.setCallback(new Drawable.Callback() {
            public void invalidateDrawable(Drawable who)
            {
                redrawn[0]++;
            }

            public void scheduleDrawable(Drawable who, Runnable what, long when)
            {
            }

            public void unscheduleDrawable(Drawable who, Runnable what)
            {
            }
        });
        icon.setColorFilter(null);
        assertEquals(1, redrawn[0]);
    }

    @Test
    public void r86ListsOpenBesideTheMenu()
    {
        assertArrayEquals(new int[] {104 + 400 + 24}, PreviewDialog.besideMenu(104, 400, 600, 1920, 28, 24));
        assertArrayEquals("no room on the right: on the left",
                          new int[] {1400 - 24 - 600}, PreviewDialog.besideMenu(1400, 400, 600, 1920, 28, 24));
    }

    @Test
    public void r87r91GenresHaveMatchChipsAndOneEntryEach() throws Exception
    {
        Dialog panel = customise();
        find(panel, "customise.genres").performClick();
        ShadowLooper.idleMainLooper();
        Dialog list = ShadowDialog.getLatestDialog();
        List<String> rows = labels(list);
        assertEquals("Match", rows.get(0));
        assertNotNull("Any · All chips", find(list, "preview-chips:0"));
        assertEquals(0, PreviewDialog.chipChosen(list, 0));
        View match = find(list, "preview-label:0");
        View row = (View) match.getParent();
        row.requestFocus();
        row.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT));
        assertEquals(1, PreviewDialog.chipChosen(list, 0));
        assertTrue("All chosen", page.allGenres);
        boolean joint = false;
        for (String label : rows)
            joint |= label.startsWith("Action & Adventure");
        assertFalse("TV's joint genre counted under the film ones: " + rows, joint);
        assertTrue(rows.stream().anyMatch(label -> label.startsWith("Action · ")));
        assertTrue(rows.stream().anyMatch(label -> label.startsWith("Adventure · ")));
        PreviewPagesTest.capture(list.getWindow().getDecorView(), "r87-match-chips");
        list.dismiss();
        panel.dismiss();
    }

    @Test
    public void r91JointGenresSplitAndDramaHasItsOwnMask()
    {
        assertEquals(new java.util.LinkedHashSet<>(Arrays.asList("Action", "Adventure")),
                     PreviewGenres.joined("Action & Adventure"));
        assertEquals(new java.util.LinkedHashSet<>(Arrays.asList("Science Fiction", "Fantasy")),
                     PreviewGenres.joined("Sci-Fi & Fantasy"));
        assertEquals(new java.util.LinkedHashSet<>(Arrays.asList("War")), PreviewGenres.joined("War & Politics"));
        assertTrue(PreviewGenres.matches("Action & Adventure", new java.util.HashSet<>(Arrays.asList("Action"))));
        assertFalse("Drama's mask differs from Comedy's", sameIcon("Comedy", "Drama"));
    }

    private static boolean sameIcon(String a, String b)
    {
        return draw(a).sameAs(draw(b));
    }

    private static Bitmap draw(String name)
    {
        Bitmap bitmap = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888);
        PreviewGenres.Icon icon = new PreviewGenres.Icon(name);
        icon.setBounds(0, 0, 48, 48);
        icon.draw(new Canvas(bitmap));
        return bitmap;
    }

    @Test
    public void r88YourOwnRangeComesFirstAndEveryQuickChoiceHoldsTitles()
    {
        List<Entry> pool = new ArrayList<>(snapshot.movies);
        List<String> labels = new ArrayList<>();
        List<int[]> ranges = new ArrayList<>();
        int[] rows = LibraryFilters.yearRows(pool, 0, 0, labels, ranges);
        assertArrayEquals(new int[] {1, 2}, rows);
        assertEquals("— Your own range", labels.get(0));
        assertEquals("From · Any", labels.get(1));
        assertEquals("To · Any", labels.get(2));
        assertEquals("— Quick choices", labels.get(3));
        for (int i = 4; i < labels.size(); i++) {
            int[] range = ranges.get(i);
            if (range != null && (range[0] > 0 || range[1] > 0)) {
                assertTrue("a count: " + labels.get(i), labels.get(i).matches(".* · \\d+ titles?$"));
                assertFalse("no empty choice: " + labels.get(i), labels.get(i).endsWith(" · 0 titles"));
            }
        }
    }

    @Test
    public void r89LogosKeepTheirColourThroughFocus()
    {
        LinearLayout row = new LinearLayout(host.get());
        ImageView logo = new ImageView(host.get());
        logo.setImageDrawable(new android.graphics.drawable.ColorDrawable(0xffe50914));
        android.graphics.ColorFilter brand =
            new android.graphics.PorterDuffColorFilter(0xffe50914, android.graphics.PorterDuff.Mode.SRC_IN);
        logo.setColorFilter(brand);
        logo.setTag(com.archos.mediacenter.video.R.id.supernova_keep_colour, Boolean.TRUE);
        row.addView(logo);
        PreviewDialog.whiteFillFocus(host.get(), row);
        row.getOnFocusChangeListener().onFocusChange(row, true);
        assertEquals("focused: still the brand colour", brand, logo.getColorFilter());
        row.getOnFocusChangeListener().onFocusChange(row, false);
        assertEquals("after focus: still the brand colour", brand, logo.getColorFilter());
    }

    @Test
    public void r90r92r93PageNameKeyboardLanguagesAndSortSteps() throws Exception
    {
        Dialog panel = customise();
        View sort = find(panel, "customise.sort");
        assertNotNull(sort);
        LinearLayout chips = sort.findViewWithTag("chips");
        assertEquals("three choices stepped in the row", 3, chips.getChildCount());
        assertEquals("layers", kind(find(panel, "customise.includes")));
        assertEquals("building", kind(find(panel, "customise.studio")));
        assertEquals("letter-t", kind(find(panel, "customise.name")));

        find(panel, "customise.language").performClick();
        ShadowLooper.idleMainLooper();
        Dialog languages = ShadowDialog.getLatestDialog();
        List<String> rows = labels(languages);
        assertEquals("Any", rows.get(0));
        List<String> names = new ArrayList<>();
        for (String label : rows.subList(1, rows.size()))
            names.add(label.replaceFirst(" · .*$", ""));
        List<String> sorted = new ArrayList<>(names);
        sorted.sort(String::compareToIgnoreCase);
        assertEquals("A to Z by name", sorted, names);
        View flag = ((ViewGroup) find(languages, "preview-label:1").getParent()).getChildAt(0);
        assertTrue(((ImageView) flag).getDrawable() instanceof PreviewLanguageIcon);
        PreviewPagesTest.capture(languages.getWindow().getDecorView(), "r92-language-flags");
        languages.dismiss();

        int panelWidth = panel.getWindow().getAttributes().width;
        find(panel, "customise.name").performClick();
        ShadowLooper.idleMainLooper();
        Dialog keyboard = ShadowDialog.getLatestDialog();
        assertEquals("the panel's width", Math.max(SupernovaStyle.dp(host.get(), 320), panelWidth),
                     keyboard.getWindow().getAttributes().width);
        keyboard.dismiss();
        panel.dismiss();
    }

    private static String kind(View row)
    {
        ImageView icon = row.findViewWithTag("icon");
        return org.robolectric.util.ReflectionHelpers.getField(icon.getDrawable(), "kind");
    }
}
