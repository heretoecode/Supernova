package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import androidx.fragment.app.FragmentActivity;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.leanback.search.PreviewSearch;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;

/**
 * P107 (owner, 5 Dec, video): "Searching for "t"…" sat below the search box and the first heading lower still. The
 * right-hand column's first line now sits on the search box's centre line: within 4 px at 1080p (2 px at the test's
 * 960×540).
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P107SearchColumnLevelTest
{
    private static final int TOLERANCE_PX = 2;

    @Test
    public void theFirstHeadingSitsLevelWithTheSearchBox() throws Exception
    {
        PreferenceManager.getDefaultSharedPreferences(RuntimeEnvironment.getApplication()).edit()
            .putString("preview_search_recent", "Dune\nThe Long Field").commit();
        var host = Robolectric.buildActivity(FragmentActivity.class).setup().visible();
        try {
            PreviewSearch search = new PreviewSearch(host.get(), 0, null);
            host.get().setContentView(search);
            PreviewPagesTest.layout(search);
            View recent = ReflectionHelpers.getField(search, "recentLine");
            assertEquals(View.VISIBLE, recent.getVisibility());
            TextView heading = (TextView) ((android.view.ViewGroup) recent).getChildAt(0);
            assertLevel(search, heading, "Recent searches");
            PreviewPagesTest.capture(search, "p107-search-landing-level");
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void searchingForSitsLevelWithTheSearchBox() throws Exception
    {
        var host = Robolectric.buildActivity(FragmentActivity.class).setup().visible();
        try {
            PreviewSearch search = new PreviewSearch(host.get(), 0, null);
            host.get().setContentView(search);
            EditText query = ReflectionHelpers.getField(search, "query");
            query.setText("t");
            PreviewPagesTest.layout(search);
            TextView title = ReflectionHelpers.getField(search, "searchingTitle");
            View line = ReflectionHelpers.getField(search, "searchingLine");
            assertEquals(View.VISIBLE, line.getVisibility());
            assertLevel(search, title, "Searching for");
            PreviewPagesTest.capture(search, "p107-search-searching-level");
        } finally {
            host.pause().stop().destroy();
        }
    }

    private static void assertLevel(View page, TextView first, String what)
    {
        View box = ReflectionHelpers.getField(page, "searchBox");
        int boxCentre = top(page, box) + box.getHeight() / 2;
        int lineCentre = top(page, first)
                         + (first.getPaddingTop() + first.getHeight() - first.getPaddingBottom()) / 2;
        assertTrue(what + " at " + lineCentre + ", box centre " + boxCentre,
                   Math.abs(lineCentre - boxCentre) <= TOLERANCE_PX);
    }

    private static int top(View page, View view)
    {
        int[] at = new int[2];
        int[] origin = new int[2];
        view.getLocationInWindow(at);
        page.getLocationInWindow(origin);
        return at[1] - origin[1];
    }
}
