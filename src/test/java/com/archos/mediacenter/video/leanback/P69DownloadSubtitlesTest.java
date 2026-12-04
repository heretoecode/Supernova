package com.archos.mediacenter.video.leanback;

import android.app.Activity;
import android.app.Dialog;
import android.view.KeyEvent;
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
import static org.junit.Assert.*;

/**
 * P69 (owner, 4 Dec 2026; mock-up refine-0158-19/tv/04): Download subtitles over Playback Settings. A Language
 * stepper at the top; rows read "Title · S1 E27" with pills; the release name shows only on the focused row.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 28, qualifiers = "w1920dp-h1080dp-land-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class P69DownloadSubtitlesTest {
    private static OpenSubtitlesSearchResult result(String id, String language, boolean hash, boolean sdh) {
        OpenSubtitlesSearchResult r = new OpenSubtitlesSearchResult(id, "The.Long.Tide.S01E27." + id + ".srt",
                                                                    language);
        org.robolectric.util.ReflectionHelpers.setField(r, "parent_title", "The Long Tide");
        org.robolectric.util.ReflectionHelpers.setField(r, "season_number", 1);
        org.robolectric.util.ReflectionHelpers.setField(r, "episode_number", 27);
        org.robolectric.util.ReflectionHelpers.setField(r, "release",
                                                        "The.Long.Tide.S01E27.1080p.WEB-DL.DDP5.1.H.264-" + id);
        org.robolectric.util.ReflectionHelpers.setField(r, "moviehash_match", hash);
        r.setHearingImpaired(sdh);
        return r;
    }

    @Test
    public void rowsReadTitleAndEpisodeWithPillsAndTheReleaseOnlyWhenFocused() throws Exception {
        Activity host = Robolectric.buildActivity(Activity.class).setup().get();
        List<OpenSubtitlesSearchResult> results = new ArrayList<>();
        results.add(result("NTb", "en", true, false));
        results.add(result("FLUX", "en", true, true));
        results.add(result("GRP", "en", false, false));
        results.add(result("FR1", "fr", false, false));
        Dialog dialog = SubtitleResultsPanel.show(host, results, r -> {});
        View decor = dialog.getWindow().getDecorView();
        decor.measure(View.MeasureSpec.makeMeasureSpec(1200, View.MeasureSpec.EXACTLY),
                      View.MeasureSpec.makeMeasureSpec(900, View.MeasureSpec.AT_MOST));
        decor.layout(0, 0, decor.getMeasuredWidth(), decor.getMeasuredHeight());
        TextView language = decor.findViewWithTag("subtitles.download.language.value");
        assertTrue(language.getText().toString(), language.getText().toString().contains("English"));
        ViewGroup first = decor.findViewWithTag("subtitles.result.0");
        assertTrue(first.hasFocus());
        TextView title = first.findViewWithTag("subtitles.result.title");
        assertEquals("The Long Tide · S1 E27", title.getText().toString());
        String said = first.getContentDescription().toString();
        assertTrue(said, said.contains("Best match") && said.contains("Matches your file"));
        assertTrue(((ViewGroup) decor.findViewWithTag("subtitles.result.1")).getContentDescription().toString()
                       .contains("SDH"));
        View release = first.findViewWithTag("subtitles.result.release");
        assertEquals("the focused row shows its release name", View.VISIBLE, release.getVisibility());
        View otherRelease = ((ViewGroup) decor.findViewWithTag("subtitles.result.1"))
                                .findViewWithTag("subtitles.result.release");
        assertEquals("other rows don't", View.GONE, otherRelease.getVisibility());
        assertNull("French waits behind the stepper", decor.findViewWithTag("subtitles.result.3"));
        PreviewPagesTest.capture(decor, "p69-download-subtitles");
        View header = decor.findViewWithTag("subtitles.download.language");
        header.requestFocus();
        header.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT));
        assertTrue(language.getText().toString().contains("French"));
        assertNotNull(decor.findViewWithTag("subtitles.result.3"));
        assertNull(decor.findViewWithTag("subtitles.result.0"));
        dialog.dismiss();
    }

    @Test
    public void okDownloadsStraightAway() {
        Activity host = Robolectric.buildActivity(Activity.class).setup().get();
        List<OpenSubtitlesSearchResult> results = new ArrayList<>();
        results.add(result("NTb", "en", false, false));
        OpenSubtitlesSearchResult[] got = {null};
        Dialog dialog = SubtitleResultsPanel.show(host, results, r -> got[0] = r);
        dialog.getWindow().getDecorView().findViewWithTag("subtitles.result.0").performClick();
        assertSame(results.get(0), got[0]);
    }
}
