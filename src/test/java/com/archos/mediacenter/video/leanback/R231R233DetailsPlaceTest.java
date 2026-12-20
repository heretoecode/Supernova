package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.leanback.widget.ArrayObjectAdapter;

import com.archos.mediacenter.video.leanback.details.PreviewMoviePage;
import com.squareup.picasso.Picasso;

import java.util.ArrayList;
import java.util.List;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * R231 (owner, 18 Dec): everything under Details' tabs starts on the 52 px margin, as the tabs and Home do (it was at
 * 106–112 px). R233: the tab words' top 44 px below the hero's foot, where Home's first heading sits (it was 91 px).
 * Measured at 1080p's half (960 × 540 px); a made-up title.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R231R233DetailsPlaceTest
{
    @Before
    public void offline()
    {
        PreviewAsyncFixtures.offlineTransport();
        try {
            Picasso.get();
        } catch (IllegalStateException e) {
            Picasso.setSingletonInstance(new Picasso.Builder(RuntimeEnvironment.getApplication()).build());
        }
    }

    @After
    public void drain() throws Exception
    {
        PreviewAsyncFixtures.drain();
    }

    @Test
    public void theDetailsTabStartsOnTheMarginAndTheTabsSitWhereHomesHeadingDoes() throws Exception
    {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            PreviewMoviePage page = new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {
            }, () -> {
            }, uri -> {
            });
            TopNavigation shell = new TopNavigation(host.get(), page, i -> {
            }, page::atTop);
            host.get().setContentView(shell);
            page.bindRemote(new JSONObject().put("title", "The Long Tide").put("overview", "A made-up film.")
                                .put("runtime", 115).put("vote_average", 7.1).put("vote_count", 1200),
                            "movie", 0);
            PreviewPagesTest.layout(shell);
            float scale = shell.getResources().getDisplayMetrics().widthPixels / 1920f;
            int margin = Math.round(52 * scale);
            List<String> off = new ArrayList<>();
            for (String heading : new String[] {"Reception", "Cast"}) {
                TextView words = find(page, heading);
                assertNotNull(heading + " in " + texts(page, new ArrayList<>()), words);
                int left = screen(words).left;
                if (Math.abs(left - margin) > Math.round(10 * scale))
                    off.add(heading + " at " + Math.round(left / scale) + " px");
            }
            assertEquals("R231: on the 52 px margin", List.of(), off);
            View card = page.findViewWithTag("semantic:details.card");
            TextView tab = find(page, "Details");
            assertNotNull(tab);
            int foot = screen(card).bottom;
            int words = screen(tab).top + tab.getTotalPaddingTop() + Math.round(
                tab.getPaint().getFontMetrics().bottom - tab.getPaint().getFontMetrics().descent);
            float gap = (screen(tab).top + tab.getHeight() / 2f - foot) / scale;
            assertEquals("R233: the tab words' middle 57 px under the hero's foot (Home's heading)", 57, gap, 6);
            PreviewPagesTest.capture(shell, "r231-r233-details-place");
        } finally {
            host.pause().stop().destroy();
        }
    }

    /** R221 (owner, 18 Dec): Reception ends on the same line as Key information and Technical information. */
    @Test
    public void receptionEndsWithTheOtherColumns() throws Exception
    {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            PreviewMoviePage page = new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {
            }, () -> {
            }, uri -> {
            });
            TopNavigation shell = new TopNavigation(host.get(), page, i -> {
            }, page::atTop);
            host.get().setContentView(shell);
            page.bindRemote(new JSONObject().put("title", "The Long Tide").put("runtime", 115), "movie", 0);
            PreviewPagesTest.layout(shell);
            View reception = page.findViewWithTag("semantic:details.panel.reception");
            View key = page.findViewWithTag("semantic:details.panel.key.information");
            View technical = page.findViewWithTag("semantic:details.panel.technical.information");
            assertNotNull(reception);
            assertNotNull(key);
            int tallest = Math.max(screen(key).bottom, screen(technical).bottom);
            assertEquals("all three columns end on one line", tallest, screen(reception).bottom, 2);
            View first = page.findViewWithTag("details.reception.slot.0");
            View last = page.findViewWithTag("details.reception.slot.1");
            assertEquals("the rows share the height", first.getHeight(), last.getHeight(), 2);
            PreviewPagesTest.capture(shell, "r221-reception-columns");
        } finally {
            host.pause().stop().destroy();
        }
    }

    /** R232 (owner, 18 Dec): cast names on up to two lines; the role at the same height on every card. */
    @Test
    public void castNamesTakeTwoLinesAndRolesLineUp() throws Exception
    {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            PreviewMoviePage page = new PreviewMoviePage(host.get(), ArrayObjectAdapter::new, a -> {
            }, () -> {
            }, uri -> {
            });
            host.get().setContentView(page);
            android.widget.LinearLayout row = new android.widget.LinearLayout(host.get());
            for (String[] person : new String[][] {{"Alexandra Montgomery-Whitfield", "Captain"}, {"Ann Lee", "Cook"}})
                org.robolectric.util.ReflectionHelpers.callInstanceMethod(page, "person",
                    org.robolectric.util.ReflectionHelpers.ClassParameter.from(android.widget.LinearLayout.class, row),
                    org.robolectric.util.ReflectionHelpers.ClassParameter.from(String.class, person[0]),
                    org.robolectric.util.ReflectionHelpers.ClassParameter.from(String.class, person[1]));
            host.get().setContentView(row);
            PreviewPagesTest.layout(row);
            TextView longName = row.getChildAt(0).findViewWithTag("person.name");
            TextView shortName = row.getChildAt(1).findViewWithTag("person.name");
            assertEquals(2, longName.getMaxLines());
            assertEquals("the long name whole", 0, longName.getLayout().getEllipsisCount(longName.getLineCount() - 1));
            View roleA = row.getChildAt(0).findViewWithTag("person.role");
            View roleB = row.getChildAt(1).findViewWithTag("person.role");
            assertEquals("the role at one height", screen(roleA).top, screen(roleB).top);
            assertEquals(2, shortName.getMinLines());
        } finally {
            host.pause().stop().destroy();
        }
    }

    private static TextView find(View root, String text)
    {
        if (root instanceof TextView && text.contentEquals(((TextView) root).getText()) && root.isShown())
            return (TextView) root;
        if (root instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) root).getChildCount(); i++) {
                TextView found = find(((ViewGroup) root).getChildAt(i), text);
                if (found != null)
                    return found;
            }
        return null;
    }

    private static List<String> texts(View root, List<String> found)
    {
        if (root instanceof TextView && root.isShown())
            found.add(String.valueOf(((TextView) root).getText()));
        if (root instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) root).getChildCount(); i++)
                texts(((ViewGroup) root).getChildAt(i), found);
        return found;
    }

    private static Rect screen(View view)
    {
        int[] at = new int[2];
        view.getLocationOnScreen(at);
        return new Rect(at[0], at[1], at[0] + view.getWidth(), at[1] + view.getHeight());
    }
}
