package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.net.Uri;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.preference.PreferenceManager;

import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.Tag;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/** #371 (AI_PICKS.md 01 to 03): Surprise me on a library page, and Home's three rows for a free evening. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class SurpriseMe0163Test
{
    private static final long NOW = System.currentTimeMillis();
    private static final String PLOT = "A lighthouse keeper's daughter returns to the island the year the lamp goes "
        + "dark, and finds her father kept more than the light.";

    @Rule public final TemporaryFolder folder = new TemporaryFolder();
    private final Application app = RuntimeEnvironment.getApplication();
    private final Snapshot library = new Snapshot();
    private PeopleScreen page;
    private int colour;

    @Before
    public void aLibrary() throws Exception
    {
        ArchosUtils.setGlobalContext(app);
        PreferenceManager.getDefaultSharedPreferences(app).edit().clear().commit();
        PeopleScreen.ready();
        People.reread();
        SurpriseMe.chance = new Random(1);
        film("Blue Harbour", 108, 7.6f, 21, "Drama|Mystery", 0);
        film("Late Trains", 101, 7.3f, 40, "Drama", 0);
        film("Paper Moon Rising", 102, 8.1f, 800, "Comedy", 0);
        film("Snowline", 115, 7.0f, 30, "Thriller", 0);
        film("Holly Lane", 85, 6.1f, 12, "Comedy", 0);
        film("North Window", 88, 6.4f, 50, "Drama", 0);
        film("The Long Crossing", 171, 8.4f, 900, "Adventure", 0);
        film("Half Seen", 99, 8.0f, 60, "Drama", 20);
        film("Trailer Reel", 3, 9.0f, 70, "Drama", 0);
        film("Twelve Oaks", 120, 7.9f, 70, "Drama", 0);
        show("Quiet Shore", 7.9f, 700);
    }

    @After
    public void close() throws Exception
    {
        if (page != null)
        {
            page.close();
        }
    }

    private void film(String name, int minutes, float rating, int daysAgo, String genres, int resumeMinutes)
        throws Exception
    {
        int id = library.movies.size() + 1;
        Movie film = new Movie(id, "/storage/Films/" + name + ".mkv", name, id, PLOT, 2015 + id, rating, "",
                               picture(name), minutes * 60_000, resumeMinutes * 60_000, 0, 0, false, false, false,
                               false, id, 0, 1920, 1080, "", null, null, null, 0, 1, 1000, 0);
        Entry entry = new Entry(film, TimeUnit.MILLISECONDS.toSeconds(NOW - TimeUnit.DAYS.toMillis(daysAgo)), 0,
                                genres);
        entry.started = resumeMinutes > 0;
        library.movies.add(entry);
        library.recent.add(entry);
        library.technical.add(entry);
    }

    private void show(String name, float rating, int daysAgo)
    {
        Tvshow show = new Tvshow(40, name, null, 1, 8, 0, false, false, PLOT, "", "", 2021, rating, "", 0, "");
        library.shows.add(new Entry(show, TimeUnit.MILLISECONDS.toSeconds(NOW - TimeUnit.DAYS.toMillis(daysAgo)),
                                    40, "Drama"));
    }

    private Uri picture(String name) throws Exception
    {
        int[] colours = {0xff4b3a78, 0xff7a6122, 0xff24506e, 0xff6e2848, 0xff2d5a2d, 0xff7a3a28};
        Bitmap drawn = Bitmap.createBitmap(420, 630, Bitmap.Config.ARGB_8888);
        Paint paint = new Paint();
        paint.setShader(new LinearGradient(0, 0, 0, 630, colours[colour++ % colours.length], 0xff10141c,
                                           Shader.TileMode.CLAMP));
        new Canvas(drawn).drawRect(0, 0, 420, 630, paint);
        File file = folder.newFile(name + ".png");
        try (FileOutputStream out = new FileOutputStream(file))
        {
            drawn.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        return Uri.fromFile(file);
    }

    private static List<String> names(List<Entry> entries)
    {
        List<String> names = new ArrayList<>();
        for (Entry entry : entries)
        {
            names.add(PreviewPages.displayName(entry));
        }
        return names;
    }

    private List<String> row(String id, long now)
    {
        return names(TonightRows.of(id, library, now));
    }

    // 03 Home's rows.

    @Test
    public void tonightIsUnwatchedWellRatedAndOverInTwoHours()
    {
        assertEquals(Set.of("Blue Harbour", "Late Trains", "Paper Moon Rising", "Snowline"),
                     new HashSet<>(row(TonightRows.TONIGHT, NOW)));
        assertEquals("the same all evening", row(TonightRows.TONIGHT, NOW), row(TonightRows.TONIGHT, NOW));
        Set<List<String>> orders = new HashSet<>();
        for (int day = 0; day < 10; day++)
        {
            orders.add(row(TonightRows.TONIGHT, NOW + TimeUnit.DAYS.toMillis(day)));
        }
        assertTrue("another day, another order", orders.size() > 3);
    }

    @Test
    public void theEveningGoesOnPastMidnight()
    {
        java.util.Calendar late = java.util.Calendar.getInstance();
        late.set(2027, java.util.Calendar.MARCH, 5, 23, 30, 0);
        long before = late.getTimeInMillis();
        long after = before + TimeUnit.HOURS.toMillis(2);
        assertEquals(TonightRows.evening(before), TonightRows.evening(after));
        assertFalse(TonightRows.evening(before) == TonightRows.evening(before + TimeUnit.HOURS.toMillis(7)));
    }

    @Test
    public void shortFilmsNewestFirstAndGemsBestFirst()
    {
        assertEquals("no trailers", List.of("Holly Lane", "North Window"), row(TonightRows.SHORT, NOW));
        assertEquals(List.of("The Long Crossing", "Paper Moon Rising", "Quiet Shore"), row(TonightRows.GEMS, NOW));
    }

    @Test
    public void theRowsStandOnHomeAndCanBeHidden() throws Exception
    {
        page = new PeopleScreen("home", library);
        page.down();
        page.settle();
        for (String heading : new String[] {"Something for Tonight", "Under 90 Minutes", "Hidden Gems"})
        {
            reach(heading);
            assertNotNull(heading, Review0158Fixture.anyText(page.pages, heading));
        }
        assertNotNull(Review0158Fixture.anyText(page.pages, "never opened, in your library over a year"));
        page.down();
        page.settle();
        page.picture("ai-picks-03-home-rows");
        PreviewHomeRows rows = new PreviewHomeRows(app);
        for (PreviewHomeRows.Row row : rows.rows)
        {
            if (TonightRows.is(row.id))
            {
                row.visible = false;
            }
        }
        rows.save();
        page.pages.setSnapshot(library);
        page.settle();
        assertNull(Review0158Fixture.anyText(page.pages, "Hidden Gems"));
    }

    private void reach(String heading)
    {
        for (int press = 0; press < 12 && Review0158Fixture.anyText(page.pages, heading) == null; press++)
        {
            page.down();
            page.settle();
        }
    }

    @Test
    public void aHomeArrangedBeforeKeepsItsOrderAndGetsTheRowsAfterTheFirst() throws Exception
    {
        PreferenceManager.getDefaultSharedPreferences(app).edit().putString(
            "preview_home_rows41", "[{\"id\":\"recent\",\"name\":\"\"},{\"id\":\"continue\",\"name\":\"\"},"
                + "{\"id\":\"coming\",\"name\":\"\"},{\"id\":\"watchnext\",\"name\":\"\"}]").commit();
        List<String> order = new ArrayList<>();
        for (PreviewHomeRows.Row row : new PreviewHomeRows(app).rows)
        {
            order.add(row.id);
        }
        assertEquals(List.of("recent", "continue", "coming", "tonight", "short", "gems", "watchnext"),
                     order.subList(0, 7));
    }

    @Test
    public void aCardSaysHowLongHowGoodAndSinceWhen()
    {
        Entry first = library.movies.get(0);
        assertEquals("1 h 48 min · ★ 7.6", TonightRows.line(app, TonightRows.TONIGHT, first));
        assertEquals("1 h 48 min", TonightRows.line(app, TonightRows.SHORT, first));
        assertTrue(TonightRows.line(app, TonightRows.GEMS, first).startsWith("★ 7.6 · added 20"));
        PreferenceManager.getDefaultSharedPreferences(app).edit().putBoolean(LibraryChoices.HIDE_RATINGS, true)
            .commit();
        assertEquals("1 h 48 min", TonightRows.line(app, TonightRows.TONIGHT, first));
    }

    // 01 and 02 Surprise me.

    private SurpriseMe films(Context context)
    {
        return new SurpriseMe(context, library, all -> all.movies);
    }

    @Test
    public void theWishesNarrowWhatFits()
    {
        SurpriseMe wishes = films(app);
        assertEquals("Half Seen was begun", 9, wishes.fitting(NOW).size());
        wishes.unwatched = false;
        assertEquals(10, wishes.fitting(NOW).size());
        wishes.genre = "Drama";
        wishes.length = 2;
        wishes.rating = 3;
        assertEquals(Set.of("Blue Harbour", "Late Trains", "Half Seen", "Trailer Reel"),
                     new HashSet<>(names(wishes.fitting(NOW))));
        assertEquals("Drama · under 2 hours · rated 7 or more · added 3 weeks ago",
                     wishes.why(library.movies.get(0), NOW));
    }

    @Test
    public void nothingIsOfferedTwiceInOneEvening()
    {
        SurpriseMe wishes = films(app);
        wishes.rating = 4;
        Set<String> offered = new HashSet<>();
        for (Entry next = wishes.pick(NOW, new Random(1)); next != null; next = wishes.pick(NOW, new Random(1)))
        {
            assertTrue(offered.add(PreviewPages.displayName(next)));
            wishes = wishes.again(library);
        }
        assertEquals(Set.of("Paper Moon Rising", "The Long Crossing", "Trailer Reel"), offered);
        assertEquals("tomorrow they may come round again", 3,
                     wishes.fitting(NOW + TimeUnit.DAYS.toMillis(1)).size());
    }

    @Test
    public void forSomebodyElseOrForATag()
    {
        People people = People.of(app);
        Person alex = people.addPerson("Alex", "Rocket");
        Tag cosy = people.addTag("Cosy", "Heart", Person.FIRST);
        List<String> titles = PeopleScreen.names(library.movies);
        people.giveTo(titles.subList(0, 9), Person.FIRST, true);
        people.tag(titles.subList(4, 6), cosy.id, true);
        SurpriseMe wishes = films(app);
        wishes.user = alex.id;
        assertEquals("what belongs to somebody else isn't Alex's", List.of("Twelve Oaks"), names(wishes.pool()));
        wishes.user = 0;
        wishes.tag = cosy.id;
        assertEquals(List.of("Holly Lane", "North Window"), names(wishes.pool()));
    }

    @Test
    public void fromTheToolbarToAPickAndOnToAnother() throws Exception
    {
        People.of(app).addPerson("Alex", "Rocket");
        page = new PeopleScreen("movies", library);
        page.press("control:surprise");
        assertEquals("Pick one · 9 fit", words("surprise.pick.0"));
        View length = page.row("surprise.length");
        length.requestFocus();
        page.remote(android.view.KeyEvent.KEYCODE_DPAD_RIGHT);
        page.remote(android.view.KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals("Pick one · 7 fit", words("surprise.pick.0"));
        page.picture("ai-picks-01-surprise-me");
        page.press("surprise.genre");
        page.pressText("Mystery · 1 title");
        assertEquals("Pick one · 1 fit", words("surprise.pick.0"));
        page.press("surprise.pick.0");
        assertEquals("Blue Harbour", words("surprise.title"));
        assertEquals("Unwatched · Mystery · under 2 hours · added 3 weeks ago", words("surprise.why"));
        assertEquals("nothing else fits", View.GONE, page.row("surprise.another").getVisibility());
        page.back();
        page.press("control:surprise");
        assertEquals("the wishes are kept", "Pick one · 0 fit", words("surprise.pick.0"));
        page.press("surprise.genre");
        page.pressText("Any genre");
        page.press("surprise.pick.0");
        String first = words("surprise.title");
        page.waitFor(() -> ((android.widget.ImageView) page.row("surprise.poster")).getDrawable() != null);
        page.still();
        page.picture("ai-picks-02-the-pick");
        page.press("surprise.another");
        assertFalse(first.equals(words("surprise.title")));
    }

    private String words(String tag)
    {
        return ((TextView) page.row(tag)).getText().toString();
    }

    /** Documentaries and the like have a button to their right; the new one still fits. */
    @Test
    public void theToolbarHasRoomForIt() throws Exception
    {
        page = new PeopleScreen("movies", library);
        View button = page.row("control:surprise");
        int[] at = new int[2];
        button.getLocationInWindow(at);
        assertTrue(at[0] + button.getWidth() < 1920 - 100);
        assertTrue(((ViewGroup) button.getParent()).getHeight() < 120);
        page.still();
        page.picture("ai-picks-toolbar");
    }
}
