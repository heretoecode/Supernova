package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.app.Dialog;
import android.graphics.drawable.Drawable;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ImageView;
import androidx.preference.PreferenceManager;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
import org.robolectric.util.ReflectionHelpers;

/**
 * Customise Home (REVIEW_0158_25 R74–R81, R83, R84; `customise-home-0158-25/tv/01`): the button centred under the last
 * row, panels sized to their content and below the top bar, icons that follow focus both ways, Move without a jump,
 * one focus change per press, the keyboard's outline, distinct icons and the smaller icon picker.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R74R84CustomiseHomeTest
{
    private ActivityController<TopNavigationTest.Host> host;

    @Before
    public void setUp()
    {
        PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication()).edit().clear().commit();
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
    }

    private Dialog customise()
    {
        PreviewHomeRows.customise(host.get(), () -> {
        });
        ShadowLooper.idleMainLooper();
        return ShadowDialog.getLatestDialog();
    }

    private static View find(Dialog dialog, String tag)
    {
        return dialog.getWindow().getDecorView().findViewWithTag(tag);
    }

    private static void capture(Dialog dialog, String name) throws Exception
    {
        View decor = dialog.getWindow().getDecorView();
        WindowManager.LayoutParams at = dialog.getWindow().getAttributes();
        int width = at.width > 0 ? at.width : 800;
        int height = at.height > 0 ? at.height : 900;
        decor.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                      View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, width, height);
        PreviewPagesTest.capture(decor, name);
    }

    @Test
    public void r74TheButtonSitsHalfWayBetweenTheLastRowAndTheFoot()
    {
        // The 0.158.25 screenshot: 72 px above the button, 34 below; the button moves up 19 px.
        int offset = PreviewPages.customiseOffset(10, 62, 128, 128, 34);
        assertEquals(-19, offset);
        int above = 10 + 62 + offset;
        int below = 34 + (128 - 128) - offset;
        assertEquals(above, below);
    }

    @Test
    public void r75r84ThePanelIsSizedToItsContentAndBelowTheTopBar() throws Exception
    {
        Dialog panel = customise();
        WindowManager.LayoutParams at = panel.getWindow().getAttributes();
        int screen = host.get().getResources().getDisplayMetrics().widthPixels;
        assertTrue("narrower than the old 45% (" + at.width + ")", at.width < Math.round(screen * .45f));
        assertTrue("wide enough for its rows", at.width >= SupernovaStyle.dp(host.get(), FloatingPanel.MIN_WIDTH_DP));
        assertTrue("below the top bar", at.y >= TvLayout.heroTop(host.get()));
        assertEquals(TvLayout.sideMargin(host.get()), at.x);
        assertEquals(1000, FloatingPanel.fitted(1200, 32, 560, 1000));
        assertEquals(560, FloatingPanel.fitted(300, 32, 560, 1000));
        assertEquals(732, FloatingPanel.fitted(700, 32, 560, 1000));
        capture(panel, "r75-customise-home-sized");
        panel.dismiss();
    }

    /** #387: with the remote on a row, Move and Hide beside it, its second line is still whole. */
    @Test
    public void noRowsSecondLineIsCut()
    {
        Dialog panel = customise();
        int rows = 0;
        for (String[] row : HomeCustomisePanel.BUILT_IN)
        {
            View shown = find(panel, "home.customise.builtin:" + row[0]);
            if (shown == null)
            {
                continue;
            }
            rows++;
            java.util.ArrayList<View> lines = new java.util.ArrayList<>();
            shown.findViewsWithText(lines, row[2], View.FIND_VIEWS_WITH_TEXT);
            for (View line : lines)
            {
                if (line instanceof android.widget.TextView)
                {
                    android.text.Layout words = ((android.widget.TextView) line).getLayout();
                    assertEquals(row[2], 0, words.getEllipsisCount(0));
                }
            }
        }
        assertTrue("rows looked at: " + rows, rows > 3);
        panel.dismiss();
    }

    /** #402 (R473): with Android's own letters turned up, a name or its second line takes another line. */
    @Test
    public void withLargerLettersNoRowIsCutEither() throws Exception
    {
        for (float letters : new float[] {1.15f, 1.3f})
        {
            RuntimeEnvironment.setFontScale(letters);
            try
            {
                host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
                Dialog panel = customise();
                if (letters > 1.2f)
                {
                    capture(panel, "r473-customise-home-letters-130");
                }
                int looked = 0;
                for (String[] row : HomeCustomisePanel.BUILT_IN)
                {
                    View shown = find(panel, "home.customise.builtin:" + row[0]);
                    if (shown == null)
                    {
                        continue;
                    }
                    for (String tag : new String[] {"label", "second"})
                    {
                        android.widget.TextView text = shown.findViewWithTag(tag);
                        android.text.Layout words = text.getLayout();
                        int last = words.getLineCount() - 1;
                        assertEquals(text.getText() + " at " + letters, 0, words.getEllipsisCount(last));
                        int room = shown.getHeight() - ((View) text.getParent()).getHeight();
                        assertTrue(text.getText() + " has room above and below it: " + room,
                                   room >= SupernovaStyle.dp(host.get(), 7));
                        looked++;
                    }
                }
                assertTrue("lines looked at: " + looked, looked > 6);
                View heading = find(panel, "menu.heading");
                View words = ((ViewGroup) heading).getChildAt(1);
                assertTrue("the heading stands whole", words.getHeight() >= ((android.widget.TextView) words)
                    .getLayout().getHeight());
                panel.dismiss();
            }
            finally
            {
                RuntimeEnvironment.setFontScale(1f);
            }
        }
    }

    private static android.graphics.Bitmap drawn(String kind)
    {
        android.graphics.Bitmap picture =
                android.graphics.Bitmap.createBitmap(48, 48, android.graphics.Bitmap.Config.ARGB_8888);
        PreviewIcon icon = new PreviewIcon(kind);
        icon.setBounds(0, 0, 48, 48);
        icon.draw(new android.graphics.Canvas(picture));
        return picture;
    }

    /** R246: the panel and Home's heading draw the same icon for each, and the two rows' icons differ. */
    @Test
    public void r246TrendingAndPopularHaveTheirOwnIcons()
    {
        assertTrue("Trending is not the star", !drawn("trending").sameAs(drawn("star")));
        assertTrue("Popular is the star", drawn("popular").sameAs(drawn("star")));
    }

    @Test
    public void r76r77AnIconRedrawsWhenItsColourChanges()
    {
        PreviewIcon icon = new PreviewIcon("history");
        int[] redrawn = {0};
        icon.setCallback(new Drawable.Callback() {
            @Override
            public void invalidateDrawable(Drawable who)
            {
                redrawn[0]++;
            }

            @Override
            public void scheduleDrawable(Drawable who, Runnable what, long when)
            {
            }

            @Override
            public void unscheduleDrawable(Drawable who, Runnable what)
            {
            }
        });
        icon.setColorFilter(new android.graphics.PorterDuffColorFilter(0xff000000,
                                                                        android.graphics.PorterDuff.Mode.SRC_IN));
        assertEquals("black on focus", 1, redrawn[0]);
        icon.setColorFilter(new android.graphics.PorterDuffColorFilter(0xffffffff,
                                                                        android.graphics.PorterDuff.Mode.SRC_IN));
        assertEquals("white again when focus leaves", 2, redrawn[0]);
    }

    @Test
    public void r78MoveShowsTheArrowsWithoutMovingTheRow()
    {
        Dialog panel = customise();
        View row = find(panel, "home.customise.builtin:continue");
        assertNotNull(row);
        row.requestFocus();
        ShadowLooper.idleMainLooper();
        View arrows = row.findViewWithTag("move-arrows");
        assertNotNull("room kept for the arrows", arrows);
        assertEquals(View.INVISIBLE, arrows.getVisibility());
        int height = row.getHeight();
        int top = row.getTop();
        row.performClick();
        ShadowLooper.idleMainLooper();
        assertEquals(View.VISIBLE, arrows.getVisibility());
        assertEquals("no jump", 0f, row.getTranslationY(), 0.001f);
        assertEquals(height, row.getHeight());
        assertEquals(top, row.getTop());
        assertEquals("the label keeps its words", -1,
                     String.valueOf(((android.widget.TextView) row.findViewWithTag("label")).getText()).indexOf('⌃'));
        int size = arrows.getLayoutParams().width;
        assertEquals("icon-sized: 28 px at 1080p", SupernovaStyle.dp(host.get(), 14), size);
        panel.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER));
        panel.dismiss();
    }

    @Test
    public void r79OneFocusChangePerPress()
    {
        Dialog panel = customise();
        List<View> rows = new ArrayList<>();
        ViewGroup body = (ViewGroup) find(panel, "floating.panel");
        for (int i = 0; i < body.getChildCount(); i++)
            if (body.getChildAt(i).isFocusable())
                rows.add(body.getChildAt(i));
        // The panel scrolls below the top bar (R84): lay it out, then focus the last row so it is scrolled into view
        // before the presses, as on the TV.
        View decor = panel.getWindow().getDecorView();
        decor.requestLayout();
        ShadowLooper.idleMainLooper();
        rows.get(rows.size() - 1).requestFocus();
        decor.requestLayout();
        ShadowLooper.idleMainLooper();
        // As on the TV, the focused last row is scrolled into view (the test's window doesn't do it by itself).
        ((android.widget.ScrollView) body.getParent()).scrollTo(0, body.getHeight());
        ShadowLooper.idleMainLooper();
        ShadowLooper.idleMainLooper();
        rows.get(rows.size() - 1).requestFocus();
        ShadowLooper.idleMainLooper();
        List<View> changes = new ArrayList<>();
        panel.getWindow().getDecorView().getViewTreeObserver().addOnGlobalFocusChangeListener(
            (oldFocus, newFocus) -> changes.add(newFocus));
        for (int n = rows.size() - 1; n > 0; n--) {
            changes.clear();
            // Run 10: a test window isn't focused, so Android's own arrow-key move (done by the window, after the
            // views pass on the key) never runs here. The press is the views' handling plus that move.
            View before = panel.getWindow().getDecorView().findFocus();
            boolean handled =
                panel.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP));
            if (!handled && before != null)
            {
                View next = before.focusSearch(View.FOCUS_UP);
                if (next != null)
                    next.requestFocus(View.FOCUS_UP);
            }
            panel.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_UP));
            ShadowLooper.idleMainLooper();
            View now = panel.getWindow().getDecorView().findFocus();
            assertEquals("one change, row " + n + " of " + rows.size() + " (focus on row " + rows.indexOf(now)
                         + ", " + now + ", scroll " + ((View) body.getParent()).getScrollY() + ", body height "
                         + body.getHeight() + ")", 1, changes.size());
            assertEquals(rows.get(n - 1), changes.get(0));
        }
        panel.dismiss();
    }

    @Test
    public void r80TheKeyboardHasThePanelOutline() throws Exception
    {
        Dialog keyboard = PreviewTextInput.showLive(host.get(), "Row name", "New row", 900, typed -> {
        });
        ShadowLooper.idleMainLooper();
        View panel = ((ViewGroup) keyboard.getWindow().getDecorView().findViewById(android.R.id.content))
                         .getChildAt(0);
        assertEquals(SupernovaStyle.glass(host.get()).getClass(), panel.getBackground().getClass());
        capture(keyboard, "r80-keyboard-outline");
        keyboard.dismiss();
    }

    @Test
    public void r81r83AddARowHasDistinctIconsAndASmallerPicker() throws Exception
    {
        Dialog panel = customise();
        find(panel, "home.customise.add").performClick();
        ShadowLooper.idleMainLooper();
        Dialog settings = ShadowDialog.getLatestDialog();
        Set<String> kinds = new HashSet<>();
        List<String> all = new ArrayList<>();
        ViewGroup body = (ViewGroup) find(settings, "floating.panel");
        for (int i = 0; i < body.getChildCount(); i++) {
            View icon = body.getChildAt(i).findViewWithTag("icon");
            if (icon instanceof ImageView && ((ImageView) icon).getDrawable() instanceof PreviewIcon) {
                String kind = ReflectionHelpers.getField(((ImageView) icon).getDrawable(), "kind");
                all.add(kind);
                kinds.add(kind);
            }
        }
        assertEquals("no two alike: " + all, all.size(), kinds.size());
        assertTrue(all.contains("letter-t"));
        assertTrue(all.contains("shapes"));
        assertTrue(all.contains("hash-count"));
        find(settings, "home.row.icon").performClick();
        ShadowLooper.idleMainLooper();
        Dialog picker = ShadowDialog.getLatestDialog();
        WindowManager.LayoutParams at = picker.getWindow().getAttributes();
        assertEquals("R257: as wide as the panel it lies on", settings.getWindow().getDecorView().getWidth(), at.width);
        assertNotNull("it scrolls", find(picker, "icon.picker.scroll"));
        ViewGroup grid = (ViewGroup) find(picker, "icon.picker");
        assertNotNull("a row's icon can follow its genre", find(picker, "icon:" + IconPicker.AUTOMATIC));
        assertEquals("five across, under the first heading", IconPicker.COLUMNS,
                     ((ViewGroup) grid.getChildAt(2)).getChildCount());
        assertTrue("opens on its panel, below the top bar (R257)", at.y >= TvLayout.heroTop(host.get()));
        capture(picker, "r81-icon-picker");
        picker.dismiss();
        settings.dismiss();
        panel.dismiss();
    }
}
