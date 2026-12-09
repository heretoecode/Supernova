package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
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
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.util.ReflectionHelpers;

/**
 * P100 and P104 (owner, 5 Dec, videos IMG_5836–5837), at the Shield's own size and density (960 × 540 dp, xhdpi):
 * a stray "Searching OpenSubtitles…" window flashed over the tabs before the results faded in; "Language" sat on its
 * own line with "English" floating above the list; the focused result was a tall block; rows were bare release names.
 * Now one panel from the first moment, its list saying "Searching OpenSubtitles…" and then holding the results;
 * "Language ‹ English ›" on one line; rows of normal height; titles from what is playing when the provider sends none.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P100P104DownloadSubtitlesTest
{
    private static OpenSubtitlesSearchResult result(String id, boolean hash, boolean sdh)
    {
        String file = "Three-Body.S01E27." + id + ".srt";
        OpenSubtitlesSearchResult r = new OpenSubtitlesSearchResult(id, file, "en");
        ReflectionHelpers.setField(r, "release", "Three-Body.S01E27.1080p.VIKI.WEB-DL.AAC2.0.H.264-" + id);
        ReflectionHelpers.setField(r, "moviehash_match", hash);
        r.setHearingImpaired(sdh);
        return r;
    }

    @Test
    public void onePanelSearchesThenHoldsTheResults() throws Exception
    {
        Activity host = Robolectric.buildActivity(Activity.class).setup().visible().get();
        SubtitleResultsPanel.Live live = SubtitleResultsPanel.open(host, "Searching OpenSubtitles…", () -> { });
        assertSame("the panel is the first and only window", live.dialog, ShadowDialog.getLatestDialog());
        View decor = live.dialog.getWindow().getDecorView();
        layout(decor);
        ViewGroup list = decor.findViewWithTag("subtitles.download.list");
        TextView message = decor.findViewWithTag("subtitles.download.message");
        assertNotNull("the wait is said inside the list", message);
        assertTrue(inside(message, list));
        assertEquals("Searching OpenSubtitles…", message.getText().toString());
        PreviewPagesTest.capture(decor, "p104-download-subtitles-searching");
        List<OpenSubtitlesSearchResult> results = new ArrayList<>();
        results.add(result("VIKI", true, false));
        results.add(result("SDH", true, true));
        results.add(result("GRP", false, false));
        live.results(results, "Three-Body · S1 E27", r -> { });
        assertSame("the same panel holds the results", live.dialog, ShadowDialog.getLatestDialog());
        layout(decor);
        assertNull("the searching line has gone", decor.findViewWithTag("subtitles.download.message"));
        ViewGroup first = decor.findViewWithTag("subtitles.result.0");
        TextView title = first.findViewWithTag("subtitles.result.title");
        assertEquals("never the bare release name", "Three-Body · S1 E27", title.getText().toString());
    }

    @Test
    public void languageIsOneRowAndResultRowsAreOfNormalHeight() throws Exception
    {
        Activity host = Robolectric.buildActivity(Activity.class).setup().visible().get();
        List<OpenSubtitlesSearchResult> results = new ArrayList<>();
        results.add(result("VIKI", true, false));
        results.add(result("SDH", true, true));
        results.add(result("GRP", false, false));
        SubtitleResultsPanel.Live live = SubtitleResultsPanel.open(host, null, null);
        live.results(results, "Three-Body · S1 E27", r -> { });
        View decor = live.dialog.getWindow().getDecorView();
        layout(decor);
        View header = decor.findViewWithTag("subtitles.download.language");
        TextView value = decor.findViewWithTag("subtitles.download.language.value");
        TextView label = (TextView) PreviewPagesTest.findText(header, "Language");
        assertEquals("English", value.getText().toString());
        assertEquals("Language and English share one centre line", centre(label), centre(value), 2);
        assertEquals("one line each", 1, label.getLineCount());
        assertEquals(1, value.getLineCount());
        ViewGroup first = decor.findViewWithTag("subtitles.result.0");
        ViewGroup second = decor.findViewWithTag("subtitles.result.1");
        assertTrue(first.hasFocus());
        View release = first.findViewWithTag("subtitles.result.release");
        assertEquals(View.VISIBLE, release.getVisibility());
        assertTrue("the focused row is not a tall block (" + first.getHeight() + " vs " + second.getHeight() + ")",
                   first.getHeight() <= second.getHeight() * 1.7f);
        TextView title = first.findViewWithTag("subtitles.result.title");
        assertTrue("the title whole inside its row", top(title) >= top(first)
                   && top(title) + title.getHeight() <= top(first) + first.getHeight());
        assertEquals("one line", 1, title.getLineCount());
        PreviewPagesTest.capture(decor, "p100-download-subtitles-shield-size");
        live.dismiss();
    }

    private static void layout(View decor)
    {
        decor.measure(View.MeasureSpec.makeMeasureSpec(decor.getWidth() > 0 ? decor.getWidth() : 1200,
                                                       View.MeasureSpec.EXACTLY),
                      View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.AT_MOST));
        decor.layout(0, 0, decor.getMeasuredWidth(), decor.getMeasuredHeight());
    }

    private static boolean inside(View view, View parent)
    {
        for (View at = view; at != null; at = at.getParent() instanceof View ? (View) at.getParent() : null)
            if (at == parent)
                return true;
        return false;
    }

    private static int top(View view)
    {
        int[] at = new int[2];
        view.getLocationInWindow(at);
        return at[1];
    }

    private static int centre(View view)
    {
        return top(view) + view.getHeight() / 2;
    }
}
