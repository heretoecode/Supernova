package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.view.KeyEvent;
import android.view.View;
import android.widget.TextView;

import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.leanback.details.PreviewSeasonActivity;
import com.archos.mediacenter.video.leanback.details.PreviewShowActivity;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.streaming.StreamingRepository;
import com.archos.mediacenter.video.utils.DbUtils;
import com.archos.mediascraper.xml.MovieScraper3;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.util.ReflectionHelpers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;

import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.Protocol;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * A show's page and a season's page as their own activities put them there, over a real library (DETAILS.md): what is
 * on them, how it follows what was just watched, and where Back leads.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = CustomApplication.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class ShowPageTest
{
    private static final String FOLDER = "smb://nas/tv/Greenwood/Greenwood ";
    private static final String FIRST = FOLDER + "S01E01.mkv";
    private static final String SECOND = FOLDER + "S01E02.mkv";
    private static final String LATER = FOLDER + "S02E01.mkv";

    private Application app;
    private PeopleScreen page;
    /** What was asked for online, and what holds the answers back. */
    private final List<String> asked = Collections.synchronizedList(new ArrayList<>());
    private CountDownLatch answers = new CountDownLatch(0);

    @Before
    public void aShowOfTwoSeasons()
    {
        app = RuntimeEnvironment.getApplication();
        ArchosUtils.setGlobalContext(app);
        Shadows.shadowOf(app).grantPermissions("app.supernova.player.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION");
        PreferenceManager.getDefaultSharedPreferences(app).edit().clear().commit();
        PeopleScreen.ready();
        People.reread();
        PreviewLibraryLoader.cached = null;
        RealLibrary.empty();
        RealLibrary.folders("smb://nas/tv", "smb://nas/tv4k");
        RealLibrary.episode(FIRST, "Greenwood", 700, 1, 1);
        RealLibrary.episode(SECOND, "Greenwood", 700, 1, 2);
        RealLibrary.episode(LATER, "Greenwood", 700, 2, 1);
    }

    @After
    public void close() throws Exception
    {
        answers.countDown();
        if (page != null)
        {
            page.close();
        }
    }

    private void show() throws Exception
    {
        open(PreviewShowActivity.intent(app, RealLibrary.show(FIRST)), PreviewShowActivity.class, SECOND);
    }

    private void season(int number) throws Exception
    {
        open(new Intent(app, PreviewSeasonActivity.class).putExtra("show", RealLibrary.show(FIRST))
                 .putExtra("season", number), PreviewSeasonActivity.class, number == 1 ? FIRST : LATER);
    }

    /** The page, once the card of one of its episodes is there. */
    private void open(Intent intent, Class<? extends Activity> activity, String card) throws Exception
    {
        page = new PeopleScreen(Robolectric.buildActivity(activity, intent).setup().visible());
        page.waitFor(() -> page.find(episode(card)) != null);
    }

    private static String episode(String path)
    {
        return "episode:" + RealLibrary.number(path, "_id");
    }

    /** Down, with the last resort Android has for a key nobody takes. */
    private void down()
    {
        View window = page.activity().getWindow().getDecorView();
        View at = window.findFocus();
        if (!window.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN)))
        {
            View next = at.focusSearch(View.FOCUS_DOWN);
            assertNotNull("something is under " + at.getTag(), next);
            next.requestFocus();
        }
        window.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_DOWN));
        page.settle();
    }

    private String words(String tag)
    {
        return ((TextView) page.row(tag)).getText().toString();
    }

    /** What the player leaves behind of a finished video. */
    private void watched(String path)
    {
        LibraryActions.markWatched(app, RealLibrary.read(path), true);
    }

    /** R367 (DETAILS.md: a show or a season opens on Episodes). */
    @Test
    public void itOpensOnItsEpisodesAndDownLeadsToThem() throws Exception
    {
        show();
        assertTrue("the season's row is there, nothing pressed", page.row("season-card").isShown());
        page.row("action:Play").requestFocus();
        down();
        assertEquals("section:Episodes", page.focused());
    }

    /** R363: what was just watched, on a season's page. */
    @Test
    public void backFromThePlayerTheSeasonSaysWhatWasWatched() throws Exception
    {
        season(1);
        assertEquals("Play", words("action:Play"));
        assertEquals(0, page.count("Watched"));
        page.paused(true);
        watched(FIRST);
        page.paused(false);
        page.waitFor(() -> page.count("Watched") == 1);
        assertEquals("on the season's page Play goes on in that season", "Resume S1 E2", words("action:Play"));
        assertEquals("one card says so", 1, page.count("· Watched"));
    }

    /** R363, from the page's own menu: nothing has to be left and come back to. */
    @Test
    public void markedAsWatchedTheCardSaysSoAtOnce() throws Exception
    {
        season(1);
        page.row(episode(SECOND)).requestFocus();
        assertTrue(page.row(episode(SECOND)).performLongClick());
        page.settle();
        page.pressText("Mark as watched");
        page.waitFor(() -> page.count("· Watched") == 1);
        assertEquals("the remote stays on the card", episode(SECOND), page.focused());
    }

    /** R364 (DETAILS.md: from a tab's rows to the tabs, then to where Details was opened from). */
    @Test
    public void backGoesFromACardToTheTabsAndThenLeaves() throws Exception
    {
        show();
        page.row(episode(SECOND)).requestFocus();
        page.settle();
        page.activity().onBackPressed();
        page.settle();
        assertFalse("still here", page.activity().isFinishing());
        assertEquals("section:Episodes", page.focused());
        page.activity().onBackPressed();
        assertTrue(page.activity().isFinishing());
    }

    /** R365. */
    @Test
    public void moreLikeThisListsWhatIsInTheLibrary() throws Exception
    {
        RealLibrary.episode("smb://nas/tv/Harbour Lights/Harbour Lights S01E01.mkv", "Harbour Lights", 800, 1, 1);
        long other = RealLibrary.show("smb://nas/tv/Harbour Lights/Harbour Lights S01E01.mkv");
        show();
        page.waitFor(() -> page.find("related:s" + other) != null);
    }

    /** R368: on the show's own page too a second copy is no second episode, and OK asks which copy. */
    @Test
    public void twoCopiesOfAnEpisodeAreOneEpisodeWithAChoice() throws Exception
    {
        String copy = "smb://nas/tv4k/Greenwood/Greenwood S01E01 2160p.mkv";
        RealLibrary.episode(copy, "Greenwood", 700, 1, 1);
        show();
        assertEquals(1, page.count("3 Episodes"));
        assertEquals("one card for it", 1, (page.find(episode(copy)) == null ? 0 : 1)
            + (page.find(episode(FIRST)) == null ? 0 : 1));
        page.press(page.find(episode(copy)) == null ? episode(FIRST) : episode(copy));
        String name = PreviewVariants.shortName(app, RealLibrary.read(copy));
        assertEquals("both are offered, by their size", 2, Collections.frequency(page.onTop(), name));
    }

    @Test
    public void anEpisodeNumberedNoughtIsOnThePage() throws Exception
    {
        String pilot = FOLDER + "S01E00.mkv";
        RealLibrary.episode(pilot, "Greenwood", 700, 1, 0);
        season(1);
        assertNotNull("its card", page.find(episode(pilot)));
        assertEquals(1, page.count("3 Episodes"));
    }

    // With TMDB on the line.

    private void online(CountDownLatch held)
    {
        answers = held;
        PreferenceManager.getDefaultSharedPreferences(app).edit().putBoolean(StreamingRepository.ENABLED, true)
            .putStringSet(StreamingRepository.PROVIDERS + StreamingRepository.country(app), Set.of("8")).commit();
        Interceptor tmdb = chain -> {
            String path = chain.request().url().encodedPath();
            asked.add(path);
            try
            {
                answers.await();
            }
            catch (InterruptedException leaving)
            {
                throw new java.io.InterruptedIOException();
            }
            String answer = path.endsWith("/tv/700")
                ? "{\"id\":700,\"name\":\"Greenwood\",\"seasons\":[{\"season_number\":1},{\"season_number\":2}]}"
                : path.matches(".*/season/[0-9]+")
                ? "{\"season_number\":" + path.replaceFirst(".*/", "") + ",\"episodes\":[]}"
                : "{\"id\":700,\"results\":" + (path.endsWith("/providers") ? "{}" : "[]") + "}";
            return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200)
                .message("OK").body(ResponseBody.create(answer, MediaType.get("application/json"))).build();
        };
        // Supernova's own way there, and the one of NOVA's scraper.
        for (Object line : List.of(ReflectionHelpers.getStaticField(StreamingRepository.class, "HTTP"),
                                   ReflectionHelpers.callInstanceMethod(MovieScraper3.getTmdb(), "okHttpClient")))
        {
            ReflectionHelpers.setField(line, "interceptors", List.of(tmdb));
        }
    }

    /** R370: nothing of the library's waits for TMDB. */
    @Test
    public void theEpisodesDoNotWaitForTmdb() throws Exception
    {
        online(new CountDownLatch(1));
        show();
        assertNotNull(page.find(episode(LATER)));
        assertFalse("it was asked, and hasn't answered", asked.isEmpty());
    }

    /** R366: nobody reads those answers here, and More Like This stood behind them in the queue. */
    @Test
    public void noStreamingServiceIsAskedAboutEverySeason() throws Exception
    {
        online(new CountDownLatch(0));
        show();
        page.waitFor(() -> asked.stream().anyMatch(path -> path.endsWith("/recommendations")));
        page.pass(1000);
        assertEquals(List.of(), asked.stream().filter(path -> path.matches(".*/season/.*/providers")).toList());
    }

    /** What the page says of itself when nothing of it is left. */
    @Test
    public void aSeasonThatIsGoneCloses() throws Exception
    {
        season(2);
        page.paused(true);
        DbUtils.markAsHiddenByUser(app, RealLibrary.read(LATER));
        page.paused(false);
        page.waitFor(() -> page.activity().isFinishing());
    }
}
