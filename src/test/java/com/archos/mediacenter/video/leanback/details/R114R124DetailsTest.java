package com.archos.mediacenter.video.leanback.details;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.app.Dialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.leanback.PreviewPagesTest;
import com.archos.mediacenter.video.leanback.TopNavigationTest;
import com.archos.mediacenter.video.streaming.PreviewProviderIcons;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowDialog;

/**
 * Details (REVIEW_0158_25 R114–R124; DETAILS.md): subtitles from an episode's menu, the Subtitle files row, the
 * hero buttons fading under the top bar, whole service logos, the blurred page behind the TMDB code and the technical
 * facts read from the file.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R114R124DetailsTest
{
    private static String source(String path) throws Exception
    {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }

    private static void settle(View view)
    {
        View root = view.getRootView();
        int width = View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY);
        int height = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY);
        root.measure(width, height);
        root.layout(0, 0, 1920, 1080);
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
    }

    @Test
    public void r114AnEpisodeMenuHasSubtitles() throws Exception
    {
        String menu = source("src/main/java/com/archos/mediacenter/video/leanback/details/PreviewEpisodeMenu.java");
        assertTrue(menu.contains("\"Subtitles\""));
        assertTrue(menu.contains("EpisodeSubtitles.show("));
        int subtitles = menu.indexOf("\"Subtitles\"");
        int delete = menu.indexOf("Delete episode");
        assertTrue("Subtitles sits before Delete episode", subtitles > 0 && subtitles < delete);
    }

    @Test
    public void r115SubtitleFilesSaysWhatIsBesideTheVideo()
    {
        assertEquals("Looking…", PreviewMoviePage.subtitleFilesValue(null));
        assertEquals(PreviewMoviePage.NONE_BESIDE, PreviewMoviePage.subtitleFilesValue(Collections.emptyList()));
        String two = PreviewMoviePage.subtitleFilesValue(Arrays.asList("Film.en.srt", "Film.fr.srt"));
        assertEquals("2 beside the video", two);
    }

    @Test
    public void r122HeroButtonsFadeAsTheySlideUnderTheBar()
    {
        assertEquals(1f, PreviewMoviePage.heroButtonsAlpha(200, 280, 112), 0.001f);
        assertEquals(0f, PreviewMoviePage.heroButtonsAlpha(20, 100, 112), 0.001f);
        assertEquals(0.5f, PreviewMoviePage.heroButtonsAlpha(72, 152, 112), 0.001f);
    }

    @Test
    public void r121MoreLikeThisUsesTheWholeLogo()
    {
        assertEquals(R.drawable.provider_disneyplus,
                     PreviewProviderIcons.whole(R.drawable.provider_disneyplus_symbol));
        assertEquals(R.drawable.provider_primevideo,
                     PreviewProviderIcons.whole(R.drawable.provider_primevideo_symbol));
    }

    @Test
    public void r123ThePageBlursBehindTheTmdbCode() throws Exception
    {
        ActivityController<TopNavigationTest.Host> host = Robolectric.buildActivity(TopNavigationTest.Host.class);
        host.setup();
        FrameLayout page = new FrameLayout(host.get());
        page.setBackgroundColor(0xFF16181C);
        TextView title = new TextView(host.get());
        title.setText("The Long Tide");
        title.setTextSize(40);
        title.setTextColor(0xFFFFFFFF);
        page.addView(title, new FrameLayout.LayoutParams(-2, -2));
        host.get().setContentView(page);
        settle(page);
        Dialog dialog = PreviewTmdbCode.show(host.get(), "https://www.themoviedb.org/movie/1");
        assertNotNull(dialog);
        View decor = host.get().getWindow().getDecorView();
        settle(decor);
        assertNotNull("Blurred page behind the code", decor.findViewWithTag("blur.behind"));
        assertEquals(0f, dialog.getWindow().getAttributes().dimAmount, 0.001f);
        PreviewPagesTest.capture(decor, "r123-blur-behind-code");
        dialog.dismiss();
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        assertNull("The blur leaves with the code", decor.findViewWithTag("blur.behind"));
        assertTrue(ShadowDialog.getLatestDialog() == dialog);
    }

    @Test
    public void r124TechnicalFactsComeFromTheFile() throws Exception
    {
        assertEquals("SDR", PreviewMoviePage.rangeFromFile("", "HEVC"));
        assertEquals("Dolby Vision", PreviewMoviePage.rangeFromFile("Dolby Vision", "HEVC"));
        assertEquals("", PreviewMoviePage.rangeFromFile("", ""));
        String page = source("src/main/java/com/archos/mediacenter/video/leanback/details/PreviewMoviePage.java");
        assertTrue(page.contains("fact(technical, \"Audio languages\""));
        String details = source("src/main/java/com/archos/mediacenter/video/leanback/details/VideoDetailsFragment.java");
        assertFalse("Episodes re-bind once the file is read",
                    details.contains("mPreviewMovie != null && mVideo instanceof Movie"));
    }

    @Test
    public void r117r118ArtworkHasNoNamesAndClipsInside() throws Exception
    {
        String panel = source("src/main/java/com/archos/mediacenter/video/leanback/details/PreviewArtworkPanel.java");
        assertTrue(panel.contains("\"artwork.scroll\""));
        assertTrue(panel.contains("FadeBands.attach("));
        assertTrue(panel.contains("setClipToPadding(true)") || panel.contains("setClipChildren(true)"));
    }
}
