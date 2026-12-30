package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import android.net.Uri;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.CustomApplication;
import com.archos.mediacenter.video.player.PlayerActivity;
import com.archos.mediacenter.video.leanback.details.PreviewSeasonActivity;
import com.archos.mediacenter.video.leanback.details.PreviewShowActivity;
import com.archos.mediacenter.video.leanback.details.VideoDetailsActivity;
import com.archos.mediacenter.video.leanback.details.VideoDetailsFragment;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.streaming.StreamingRepository;
import com.archos.mediacenter.video.utils.DbUtils;
import com.archos.mediaprovider.video.SupernovaLibraryPolicy;
import com.archos.mediascraper.xml.MovieScraper3;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowChoreographer;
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
 * A show's page, a season's and an episode's own as their activities put them there, over a real library
 * (DETAILS.md): what is on them, how it follows what was just watched, and where Back leads.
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

    private static final String FILM = "smb://nas/films/The Far Shore (2003).mkv";
    private static final long MINUTE = 60_000;

    private Application app;
    private ActivityController<? extends Activity> started;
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
        RealLibrary.folders("smb://nas/tv", "smb://nas/tv4k", "smb://attic/tv", "smb://nas/films");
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

    /** The page of a film, or of an episode by itself. */
    private void title(String path)
    {
        started = Robolectric.buildActivity(VideoDetailsActivity.class, new Intent(app, VideoDetailsActivity.class)
                                                .putExtra(VideoDetailsFragment.EXTRA_VIDEO, RealLibrary.read(path)));
        page = new PeopleScreen(started.setup().visible());
    }

    /** An episode's own page, on the tab with its show's episodes. */
    private void episodeByItself(String path) throws Exception
    {
        title(path);
        remoteOn("section:Episodes");
        page.waitFor(() -> page.find(episode(path)) != null);
    }

    /** The page, once the card of one of its episodes is there. */
    private void open(Intent intent, Class<? extends Activity> activity, String card) throws Exception
    {
        started = Robolectric.buildActivity(activity, intent);
        page = new PeopleScreen(started.setup().visible());
        page.waitFor(() -> page.find(episode(card)) != null);
    }

    /** R436: NOVA's own Details page used to be built behind the one you see, at every opening. */
    @Test
    public void aTitleIsOnePageWithNothingBuiltBehindIt() throws Exception
    {
        title(FIRST);
        page.waitFor(() -> page.find("section:Episodes") != null);
        List<String> behind = new ArrayList<>();
        ofLeanback(started.get().findViewById(android.R.id.content), behind);
        assertEquals(Collections.emptyList(), behind);
    }

    private static void ofLeanback(View view, List<String> found)
    {
        if (view.getClass().getName().startsWith("androidx.leanback."))
        {
            found.add(view.getClass().getSimpleName());
        }
        if (view instanceof ViewGroup)
        {
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
            {
                ofLeanback(((ViewGroup) view).getChildAt(i), found);
            }
        }
    }

    /** Android ended the page to have its memory, and makes it again from what it had written down. */
    private void madeAgain()
    {
        // Robolectric gives the new page the window's focus before its first frame, so that one can't wait.
        ShadowChoreographer.setPaused(false);
        started.recreate();
        ShadowChoreographer.setPaused(true);
        page = new PeopleScreen(started);
    }

    /** A scan found nobody there. */
    private void switchedOff(String folder)
    {
        app.getSharedPreferences(SupernovaLibraryPolicy.HEALTH, 0).edit()
            .putLong("offline:" + SupernovaLibraryPolicy.canonical(Uri.parse(folder)), 1).commit();
    }

    private void remoteOn(String tag)
    {
        assertTrue(page.row(tag).requestFocus());
        page.settle();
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

    /** R411: Fix match on a show makes it another show; its page closed, "no longer in the library". */
    @Test
    public void aShowMatchedAnewStaysOpenAsWhatItIsNow() throws Exception
    {
        show();
        long before = RealLibrary.show(FIRST);
        RealLibrary.matched(FIRST, "Greenwood Falls", 701, 1, 1);
        RealLibrary.matched(SECOND, "Greenwood Falls", 701, 1, 2);
        RealLibrary.matched(LATER, "Greenwood Falls", 701, 2, 1);
        assertNotEquals("the library has it as another show", before, RealLibrary.show(FIRST));
        started.pause().resume();
        page.waitFor(() -> page.count("Greenwood Falls") > 0);
        assertFalse(started.get().isFinishing());
        assertNotNull(page.find(episode(SECOND)));
        madeAgain();
        page.waitFor(() -> page.find(episode(SECOND)) != null);
        assertFalse("it is found again when Android had ended it", started.get().isFinishing());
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

    /** R401 (`details-v3/tv/25`): its name leads the facts and has no line of its own; only its row is headed so. */
    @Test
    public void aSeasonsNameLeadsItsFacts() throws Exception
    {
        season(1);
        assertEquals("Season 1 · 2 episodes · Drama", words("details.hero.facts"));
        assertEquals(1, Collections.frequency(page.onTop(), "Season 1"));
    }

    /** R364 (DETAILS.md: from a tab's rows to the tabs, then to where Details was opened from). */
    @Test
    public void backGoesFromACardToTheTabsAndThenLeaves() throws Exception
    {
        show();
        page.row(episode(SECOND)).requestFocus();
        page.settle();
        page.leave();
        page.settle();
        assertFalse("still here", page.activity().isFinishing());
        assertEquals("section:Episodes", page.focused());
        page.leave();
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
        assertEquals(1, page.count("3 episodes"));
        assertEquals("one card for it", 1, (page.find(episode(copy)) == null ? 0 : 1)
            + (page.find(episode(FIRST)) == null ? 0 : 1));
        page.press(page.find(episode(copy)) == null ? episode(FIRST) : episode(copy));
        assertTrue(page.onTop().toString(), page.onTop().contains("Choose a Copy"));
        long offered = page.onTop().stream().filter(words -> words.endsWith(" · nas")).count();
        assertEquals("both are offered, and where each is: " + page.onTop(), 2, offered);
    }

    @Test
    public void anEpisodeNumberedNoughtIsOnThePage() throws Exception
    {
        String pilot = FOLDER + "S01E00.mkv";
        RealLibrary.episode(pilot, "Greenwood", 700, 1, 0);
        season(1);
        assertNotNull("its card", page.find(episode(pilot)));
        assertEquals(1, page.count("3 episodes"));
    }

    /** What the remote stood on has gone: it is on the card beside it, not in the top bar. */
    @Test
    public void whenItsEpisodeGoesTheRemoteIsOnTheOneBesideIt() throws Exception
    {
        season(1);
        remoteOn(episode(SECOND));
        String gone = episode(SECOND);
        DbUtils.markAsHiddenByUser(app, RealLibrary.read(SECOND));
        page.waitFor(() -> page.find(gone) == null);
        assertEquals(episode(FIRST), page.focused());
    }

    // An episode's own page.

    /** DETAILS.md, Four kinds: it opens on Details and has the Episodes tab too, with its whole show on it. */
    @Test
    public void anEpisodesOwnPageListsItsWholeShow() throws Exception
    {
        title(SECOND);
        assertEquals("it opens on Play", "action:Play", page.focused());
        assertNotNull("and on Details", page.text("Key information"));
        page.close();
        episodeByItself(SECOND);
        assertTrue(page.row(episode(FIRST)).isShown());
        assertTrue(page.row(episode(LATER)).isShown());
        assertEquals("a card for each season", 2, page.count("not started"));
        down();
        assertEquals("the remote is on this very episode", episode(SECOND), page.focused());
        page.leave();
        page.settle();
        assertEquals("section:Episodes", page.focused());
    }

    @Test
    public void whatIsMarkedOnAnEpisodesOwnPageShowsAtOnce() throws Exception
    {
        episodeByItself(SECOND);
        remoteOn(episode(FIRST));
        assertTrue(page.row(episode(FIRST)).performLongClick());
        page.settle();
        page.pressText("Mark as watched");
        page.waitFor(() -> page.count("· Watched") == 1);
        assertEquals("the remote stays on the card", episode(FIRST), page.focused());
    }

    // With a server switched off.

    /** A title whose server is off stays on the library's pages and says so; its episodes left an empty tab. */
    @Test
    public void withTheirServerOffTheEpisodesStayAndSaySo() throws Exception
    {
        switchedOff("smb://nas/tv");
        show();
        assertEquals(3, page.count("Source offline"));
    }

    /** P3 (REVIEW_0158_12): a copy that can't be played is greyed, saying why, and never stands for the episode. */
    @Test
    public void aCopyThatCannotBeReachedIsGreyedInTheChoice() throws Exception
    {
        String better = "smb://nas/tv4k/Greenwood/Greenwood S01E01 2160p.mkv";
        String away = "smb://attic/tv/Greenwood/Greenwood S01E01.mkv";
        RealLibrary.episode(better, "Greenwood", 700, 1, 1);
        RealLibrary.episode(away, "Greenwood", 700, 1, 1);
        switchedOff("smb://attic/tv");
        show();
        assertEquals("the episode can be played", 0, page.count("Source offline"));
        page.press(page.find(episode(better)) == null ? episode(FIRST) : episode(better));
        List<String> copies = page.onTop().stream().filter(words -> words.contains("GB")).toList();
        assertEquals(String.valueOf(copies), 3, copies.size());
        assertTrue(copies.get(2), copies.get(2).endsWith("source offline — unavailable"));
        assertFalse(copies.get(1), copies.get(1).endsWith("unavailable"));
    }

    // What Play says (R373; DETAILS.md, Hero).

    @Test
    public void aFilmLeftHalfWaySaysHowMuchIsLeft() throws Exception
    {
        RealLibrary.film(FILM, "The Far Shore", 101);
        RealLibrary.stopped(FILM, 100 * MINUTE, 58 * MINUTE);
        title(FILM);
        page.waitFor(() -> words("action:Play").startsWith("Resume"));
        assertEquals("Resume · 42 min left", words("action:Play"));
    }

    @Test
    public void aShowSaysWhichEpisodeAndHowMuchOfItIsLeft() throws Exception
    {
        RealLibrary.stopped(SECOND, 47 * MINUTE, 16 * MINUTE);
        show();
        page.waitFor(() -> words("action:Play").startsWith("Resume"));
        assertEquals("Resume S1 E2 · 31 min left", words("action:Play"));
    }

    /** #304 (owner, 25 Dec): an episode begun, and no way in the show's More menu to start it again. */
    @Test
    public void moreStartsTheEpisodeAgain() throws Exception
    {
        RealLibrary.stopped(SECOND, 47 * MINUTE, 16 * MINUTE);
        show();
        page.waitFor(() -> words("action:Play").startsWith("Resume"));
        page.press("action:More");
        page.waitFor(page::dialogShowing);
        assertNotNull(page.text("Restart S1 E2"));
        page.picture("details-more-restart-episode");
        page.pressText("Restart S1 E2");
        page.waitFor(() -> Shadows.shadowOf(app).peekNextStartedActivity() != null);
        Intent player = Shadows.shadowOf(app).getNextStartedActivity();
        assertEquals("from the start", PlayerActivity.RESUME_NO, player.getIntExtra(PlayerActivity.RESUME, -5));
        assertEquals(String.valueOf(RealLibrary.number(SECOND, "_id")), player.getData().getLastPathSegment());
    }

    @Test
    public void aSeasonOffersItTooAndNothingBegunOffersNothing() throws Exception
    {
        show();
        page.press("action:More");
        page.waitFor(page::dialogShowing);
        assertNull("nothing to start again", page.text("Restart S1 E1"));
        page.close();
        RealLibrary.stopped(SECOND, 47 * MINUTE, 16 * MINUTE);
        season(1);
        page.waitFor(() -> words("action:Play").startsWith("Resume"));
        page.press("action:More");
        page.waitFor(page::dialogShowing);
        assertNotNull(page.text("Restart S1 E2"));
    }

    // Made again (R360; RULES §16, Reopening).

    @Test
    public void madeAgainAShowsPageHasTheRemoteOnTheSameCard() throws Exception
    {
        show();
        remoteOn(episode(LATER));
        madeAgain();
        page.waitFor(() -> episode(LATER).equals(page.focused()));
    }

    @Test
    public void madeAgainAnEpisodesPageIsOnTheSameTabAndCard() throws Exception
    {
        episodeByItself(SECOND);
        remoteOn(episode(LATER));
        madeAgain();
        page.waitFor(() -> episode(LATER).equals(page.focused()));
    }

    @Test
    public void madeAgainAFilmsPageHasTheRemoteOnTheSameButton() throws Exception
    {
        RealLibrary.film(FILM, "The Far Shore", 101);
        title(FILM);
        page.waitFor(() -> page.find("action:More") != null);
        remoteOn("action:More");
        madeAgain();
        page.waitFor(() -> "action:More".equals(page.focused()));
        page.pass(3000);
        assertEquals("and it stays there", "action:More", page.focused());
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
