package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.utils.OpenSubtitlesSearchResult;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;

/**
 * R59 (owner, 11 Dec, screenshot 155640): the Download subtitles results pop-up had square dark corners outside its
 * outline and was about 1,400 px wide. Now clipped to its rounded shape and a little wider than its widest result
 * line (Best match included); the focused row's long file name scrolls (P123).
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R59DownloadResultsTest
{
    private static OpenSubtitlesSearchResult result(String id, boolean hash)
    {
        OpenSubtitlesSearchResult r = new OpenSubtitlesSearchResult(id, "Lantern.Bay.S01E04." + id + ".srt", "en");
        ReflectionHelpers.setField(r, "release",
                                   "Lantern.Bay.S01E04.The.Long.Way.Round.1080p.WEB-DL.DDP5.1.H.264-" + id);
        ReflectionHelpers.setField(r, "moviehash_match", hash);
        return r;
    }

    @Test
    public void thePanelIsClippedRoundAndALittleWiderThanBestMatch() throws Exception
    {
        Activity host = Robolectric.buildActivity(Activity.class).setup().visible().get();
        SubtitleResultsPanel.Live live = SubtitleResultsPanel.open(host, null, null);
        List<OpenSubtitlesSearchResult> results = new ArrayList<>();
        results.add(result("NTb", false));
        results.add(result("FLUX", false));
        live.results(results, "Lantern Bay · S1 E4", r -> { });
        int windowWidth = live.dialog.getWindow().getAttributes().width;
        View decor = live.dialog.getWindow().getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(windowWidth, View.MeasureSpec.EXACTLY),
                      View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.AT_MOST));
        decor.layout(0, 0, decor.getMeasuredWidth(), decor.getMeasuredHeight());
        ViewGroup panel = decor.findViewWithTag("subtitles.download");
        assertTrue("clipped to its rounded outline", panel.getClipToOutline());
        // P125: Searching… → results grows to its new size over 150 ms instead of jumping.
        assertTrue(GrowSmoothly.grows(panel));
        assertEquals(150, GrowSmoothly.DURATION_MS);
        int shadow = SupernovaStyle.dp(host, SupernovaStyle.PANEL_SHADOW_DP);
        assertTrue("narrower than the old 1,042 px (" + (windowWidth - 2 * shadow) + ")",
                   windowWidth - 2 * shadow < 1042);
        View pill = PreviewPagesTest.findText(decor.findViewWithTag("subtitles.result.0"), "Best match");
        int pillRight = left(pill) + pill.getWidth();
        int panelRight = left(panel) + panel.getWidth();
        int room = panelRight - pillRight;
        View titleView = decor.findViewWithTag("subtitles.result.title");
        assertTrue("a little room after Best match, not tight and not wide (" + room + " px; window " + windowWidth
                   + ", panel " + panel.getWidth() + " at " + left(panel) + ", pill right " + pillRight + ", title "
                   + titleView.getWidth() + " '" + ((android.widget.TextView) titleView).getText() + "')",
                   room >= 60 && room <= 220);
        ViewGroup first = decor.findViewWithTag("subtitles.result.0");
        ViewGroup second = decor.findViewWithTag("subtitles.result.1");
        assertTrue(first.hasFocus() || first.requestFocus());
        TextView release = first.findViewWithTag("subtitles.result.release");
        assertTrue("the focused row's file name scrolls", Marquee.scrolling(release));
        assertFalse(Marquee.scrolling((TextView) second.findViewWithTag("subtitles.result.release")));
        assertEquals(View.GONE, second.findViewWithTag("subtitles.result.release").getVisibility());
        PreviewPagesTest.capture(decor, "r59-download-results");
        live.dismiss();
    }

    /** Left edge within the decor, from the laid-out positions (the test's decor isn't attached to a window). */
    private static int left(View view)
    {
        int x = 0;
        for (View at = view; at != null; at = at.getParent() instanceof View ? (View) at.getParent() : null)
            x += at.getLeft();
        return x;
    }
}
