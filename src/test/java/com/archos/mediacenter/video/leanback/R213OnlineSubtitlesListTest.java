package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.app.Dialog;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.widget.TextView;

import com.archos.mediacenter.video.player.PreviewPlaybackMenusTest;
import com.archos.mediacenter.video.utils.OnlineSubtitles;
import com.archos.mediacenter.video.utils.OpenSubtitlesSearchResult;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.LooperMode;
import org.robolectric.shadows.ShadowDialog;

import static org.robolectric.Shadows.shadowOf;

/**
 * R213/R214 (owner, 0.159.2 walkthrough; 0.159.4): Download subtitles is one list from start to finish: Language
 * on top, "Searching OpenSubtitles…" inside it, the results filling the same list; with none, one quiet line and
 * focus on Language; no dialog and no other window at any step.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@LooperMode(LooperMode.Mode.PAUSED)
public class R213OnlineSubtitlesListTest
{
    private ActivityController<PreviewPlaybackMenusTest.TopNavigationTestHost> host;
    private final List<String> searched = new ArrayList<>();
    private List<OpenSubtitlesSearchResult> answer = new ArrayList<>();
    private String saved;

    private final OnlineSubtitlesList.Engine engine = new OnlineSubtitlesList.Engine()
    {
        @Override
        public OnlineSubtitles.Found search(String language)
        {
            searched.add(language);
            return new OnlineSubtitles.Found(answer, null, "The Long Tide · S1 E2");
        }

        @Override
        public OnlineSubtitles.Saved download(OpenSubtitlesSearchResult result,
                                              java.util.function.BooleanSupplier stop)
        {
            return new OnlineSubtitles.Saved("/storage/Films/The Long Tide.en.srt", null);
        }
    };

    @Before
    public void setUp()
    {
        OnlineSubtitlesList.work = Runnable::run;
        host = Robolectric.buildActivity(PreviewPlaybackMenusTest.TopNavigationTestHost.class).setup().visible();
    }

    @After
    public void tearDown()
    {
        OnlineSubtitlesList.work = command -> new Thread(command).start();
    }

    private SubtitleResultsPanel.Live open()
    {
        return OnlineSubtitlesList.open(host.get(), engine, Arrays.asList("en", "fr"), null, path -> saved = path);
    }

    private static OpenSubtitlesSearchResult result(String release)
    {
        OpenSubtitlesSearchResult item = new OpenSubtitlesSearchResult();
        item.setRelease(release);
        item.setLanguage("en");
        item.setMovieName("The Long Tide");
        return item;
    }

    /** #301: the switch's own search: each reading language in turn, the first list's best match. */
    @Test
    public void theSwitchTakesTheBestMatch()
    {
        answer = Arrays.asList(result("The.Long.Tide.1080p"), result("The.Long.Tide.720p"));
        List<OnlineSubtitles.Saved> ends = new ArrayList<>();
        OnlineSubtitlesList.best(engine, Arrays.asList("en", "fr"), ends::add);
        shadowOf(Looper.getMainLooper()).idle();
        assertEquals(Arrays.asList("en"), searched);
        assertEquals("/storage/Films/The Long Tide.en.srt", ends.get(0).path);
        answer = new ArrayList<>();
        searched.clear();
        OnlineSubtitlesList.best(engine, Arrays.asList("en", "fr"), ends::add);
        shadowOf(Looper.getMainLooper()).idle();
        assertEquals("the next language when the first has none", Arrays.asList("en", "fr"), searched);
        assertEquals("No subtitles found online", ends.get(1).problem);
        OnlineSubtitlesList.best(engine, Arrays.asList("en"), ends::add).run();
        shadowOf(Looper.getMainLooper()).idle();
        assertEquals("stopped: nothing more is said", 2, ends.size());
    }

    @Test
    public void theFirstFrameIsTheListSearchingInsideItself()
    {
        answer = Arrays.asList(result("The.Long.Tide.1080p"));
        SubtitleResultsPanel.Live live = open();
        View root = live.dialog.getWindow().getDecorView();
        assertEquals("English", live.languageShown());
        assertNotNull("the searching line is in the list", root.findViewWithTag("subtitles.download.status"));
        TextView message = root.findViewWithTag("subtitles.download.message");
        assertEquals("Searching OpenSubtitles…", message.getText().toString());
        shadowOf(Looper.getMainLooper()).idle();
        assertNull("the searching line gives way", root.findViewWithTag("subtitles.download.status"));
        assertNotNull("the results fill the same list", root.findViewWithTag("subtitles.result.0"));
        assertSame("no other window opened", live.dialog, ShadowDialog.getLatestDialog());
    }

    @Test
    public void noneFoundIsOneQuietLineWithFocusOnLanguage()
    {
        SubtitleResultsPanel.Live live = open();
        shadowOf(Looper.getMainLooper()).idle();
        View root = live.dialog.getWindow().getDecorView();
        TextView none = root.findViewWithTag(SubtitleResultsPanel.NONE_TAG);
        assertNotNull("the line in the list", none);
        assertEquals("No English subtitles found online", none.getText().toString());
        assertTrue("focus stays on Language", live.languageRow().hasFocus());
        assertSame("no dialog: the same list", live.dialog, ShadowDialog.getLatestDialog());
        assertTrue(live.showing());
    }

    @Test
    public void steppingTheLanguageSearchesItOnceTheRemoteRests()
    {
        SubtitleResultsPanel.Live live = open();
        shadowOf(Looper.getMainLooper()).idle();
        View row = live.languageRow();
        row.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT));
        assertEquals("French", live.languageShown());
        assertEquals("not yet: the remote may still be moving", Arrays.asList("en"), searched);
        shadowOf(Looper.getMainLooper()).idleFor(SubtitleResultsPanel.SEARCH_PAUSE_MS + 50, TimeUnit.MILLISECONDS);
        assertEquals(Arrays.asList("en", "fr"), searched);
        TextView none = live.dialog.getWindow().getDecorView().findViewWithTag(SubtitleResultsPanel.NONE_TAG);
        assertEquals("No French subtitles found online", none.getText().toString());
    }

    @Test
    public void okOnAResultSavesItAndCloses()
    {
        answer = Arrays.asList(result("The.Long.Tide.1080p"));
        SubtitleResultsPanel.Live live = open();
        shadowOf(Looper.getMainLooper()).idle();
        live.dialog.getWindow().getDecorView().findViewWithTag("subtitles.result.0").performClick();
        shadowOf(Looper.getMainLooper()).idle();
        assertEquals("/storage/Films/The Long Tide.en.srt", saved);
        assertTrue("the list closes", !live.showing());
    }

    @Test
    public void aProblemIsSaidInTheListToo()
    {
        OnlineSubtitlesList.Engine down = new OnlineSubtitlesList.Engine()
        {
            @Override
            public OnlineSubtitles.Found search(String language)
            {
                return new OnlineSubtitles.Found(new ArrayList<>(), "No network connection", null);
            }

            @Override
            public OnlineSubtitles.Saved download(OpenSubtitlesSearchResult result,
                                                  java.util.function.BooleanSupplier stop)
            {
                return null;
            }
        };
        SubtitleResultsPanel.Live live =
            OnlineSubtitlesList.open(host.get(), down, Arrays.asList("en"), null, path -> { });
        shadowOf(Looper.getMainLooper()).idle();
        TextView none = live.dialog.getWindow().getDecorView().findViewWithTag(SubtitleResultsPanel.NONE_TAG);
        assertEquals("No network connection", none.getText().toString());
        Dialog latest = ShadowDialog.getLatestDialog();
        assertSame(live.dialog, latest);
    }
}
