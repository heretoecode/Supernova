package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Snapshot;
import com.archos.mediacenter.video.leanback.presenter.PreviewCardPresenter;
import com.archos.mediacenter.video.player.PlayerActivity;
import com.squareup.picasso.Picasso;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.List;

/** #367, Settings › Library: what its finer choices do on Home, on the posters and in the evening. Made-up titles. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class LibraryChoices0163Test
{
    private static final long DAY = 24 * 60 * 60;
    private Application app;
    private SharedPreferences prefs;
    private Snapshot library;

    @Before
    public void setUp()
    {
        app = RuntimeEnvironment.getApplication();
        PreviewAsyncFixtures.offlineTransport();
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException missing)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(app).build());
        }
        prefs = PreferenceManager.getDefaultSharedPreferences(app);
        prefs.edit().clear().commit();
        library = Review0158Fixture.snapshot();
    }

    private List<String> titles(String row)
    {
        PreviewHomeRows home = new PreviewHomeRows(app);
        PreviewHomeRows.Row wanted = home.rows.stream().filter(r -> r.id.equals(row)).findFirst().get();
        List<String> names = new ArrayList<>();
        new HomeRowTitles(home, library, new PreviewDiscovery()).of(wanted)
            .forEach(entry -> names.add(PreviewPages.displayName(entry)));
        return names;
    }

    /** F20: in seconds as the library keeps them; never, unless asked. */
    @Test
    public void whatNobodyTouchedForSoLongLeavesContinueWatching()
    {
        long now = System.currentTimeMillis() / 1000;
        library.continuingMovies.get(0).playedAt = now - 100 * DAY;
        library.continuingShows.get(0).playedAt = now - 5 * DAY;
        assertEquals(2, titles("continue").size());
        prefs.edit().putString(LibraryChoices.CONTINUE_DROP, "6").commit();
        assertEquals(2, titles("continue").size());
        prefs.edit().putString(LibraryChoices.CONTINUE_DROP, "3").commit();
        assertEquals(1, titles("continue").size());
        assertFalse(titles("recent").contains("Anora"));
        library.continuingShows.get(0).playedAt = 0;
        assertEquals("no date, no dropping", 1, titles("continue").size());
    }

    /** F21: as it always was, or with the watched ones too; what is in Continue Watching is there once. */
    @Test
    public void recentlyAddedWithAndWithoutTheWatched()
    {
        Entry begun = library.recent.stream().filter(e -> PreviewPages.displayName(e).equals("Flow")).findFirst().get();
        begun.started = true;
        assertFalse(titles("recent").contains("Flow"));
        prefs.edit().putBoolean(LibraryChoices.RECENT_UNWATCHED, false).commit();
        assertTrue(titles("recent").contains("Flow"));
        assertFalse("it is in Continue Watching", titles("recent").contains("Anora"));
    }

    /** F23: a film until it is watched, a show until its last episode is. */
    @Test
    public void ratingsWaitForTheTitle()
    {
        Object unwatched = library.movies.get(0).media;
        Object watched = library.movies.get(2).media;
        assertFalse(LibraryChoices.hidesRatings(app, unwatched));
        prefs.edit().putBoolean(LibraryChoices.HIDE_RATINGS, true).commit();
        assertTrue(LibraryChoices.hidesRatings(app, unwatched));
        assertFalse(LibraryChoices.hidesRatings(app, watched));
        assertTrue(LibraryChoices.hidesRatings(app, library.shows.get(0).media));
        assertFalse("outside the library there is nothing to have watched", LibraryChoices.hidesRatings(app, null));
    }

    /** F24. */
    @Test
    public void theAgeBadgeGoesFromTheCards()
    {
        SharedMetadata.Facts facts = new SharedMetadata.Facts();
        facts.certificate = "15";
        facts.year = "2024";
        TextView line = new TextView(app);
        android.widget.LinearLayout badges = new android.widget.LinearLayout(app);
        SharedMetadata.bindCard(line, badges, facts, true);
        assertEquals("15 2024", line.getText().toString());
        prefs.edit().putBoolean(LibraryChoices.AGE_RATINGS, false).commit();
        SharedMetadata.bindCard(line, badges, facts, true);
        assertEquals("2024", line.getText().toString());
    }

    private static Entry show(int id, String name, int seasons, int episodes, int watched)
    {
        Entry entry = new Entry(new Tvshow(id, name, null, seasons, episodes, watched, "/fixture/" + id), id, id,
                                "Drama");
        entry.seasons = seasons;
        entry.episodes = episodes;
        return entry;
    }

    /** Frame `06`: a count, a tick and a corner; each goes with its switch. */
    @Test
    public void thePostersCarryTheirMarks() throws Exception
    {
        List<Entry> shows = List.of(show(1, "Tidelands", 2, 16, 12), show(2, "Harbour Lights", 3, 30, 30),
                                    show(3, "Copper Coast", 1, 8, 0), show(4, "Paper Moon", 1, 6, 0),
                                    show(5, "North Window", 2, 20, 8), show(6, "Snowline", 1, 10, 10));
        FrameLayout page = new FrameLayout(app);
        page.setBackgroundColor(Color.BLACK);
        PreviewCardPresenter posters = new PreviewCardPresenter(PreviewCardPresenter.Style.POSTER);
        FrameLayout[] art = new FrameLayout[shows.size()];
        for (int i = 0; i < art.length; i++)
        {
            PreviewCardPresenter.ViewHolder card = posters.onCreateViewHolder(page);
            posters.bindEntry(card, shows.get(i));
            PreviewCardPresenter.bindLibraryCaption(card, LibraryPageModel.secondLine(shows.get(i), null), "",
                                                    LibraryPageModel.watched(shows.get(i)));
            art[i] = PreviewCardPresenter.artwork(card);
            PosterMarks.bind(art[i], shows.get(i), Math.round(100 * LibraryPageModel.badge(shows.get(i))));
            ((PreviewCardPresenter.Card) card.view).image.setImageDrawable(new ColorDrawable(0xFF31405E + i * 0x1A0A00));
            FrameLayout.LayoutParams at = new FrameLayout.LayoutParams(-2, -2);
            at.leftMargin = 52 + i * 308;
            at.topMargin = 60;
            page.addView(card.view, at);
        }
        page.measure(View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(660, View.MeasureSpec.EXACTLY));
        page.layout(0, 0, 1920, 660);
        PreviewPagesTest.capture(page, "finer-posters");
        assertEquals("4 episodes left", says(art[0]));
        assertEquals("Watched", says(art[1]));
        assertEquals("Not started", says(art[2]));
        assertEquals("12 episodes left", says(art[4]));
        prefs.edit().putBoolean(PosterMarks.UNWATCHED, false).putBoolean(PosterMarks.WATCHED, false)
            .putBoolean(PosterMarks.LEFT, false).commit();
        for (int i = 0; i < art.length; i++)
        {
            PosterMarks.bind(art[i], shows.get(i), Math.round(100 * LibraryPageModel.badge(shows.get(i))));
        }
        assertEquals("how far, as before", "75% watched", says(art[0]));
        assertNull(says(art[1]));
        assertNull(says(art[2]));
    }

    private static String says(FrameLayout poster)
    {
        View mark = poster.findViewWithTag(ProgressBadge.TAG);
        return mark == null || mark.getVisibility() != View.VISIBLE ? null
            : String.valueOf(mark.getContentDescription());
    }

    /** F25: over midnight, at its strength; off by itself when the morning comes. */
    @Test
    public void theEveningGoesOverMidnight()
    {
        assertEquals("off until it is chosen", 0, EveningMode.tint(prefs, 23 * 60));
        prefs.edit().putBoolean(EveningMode.KEY, true).commit();
        int gentle = EveningMode.tint(prefs, 23 * 60);
        assertTrue(gentle != 0);
        assertEquals(gentle, EveningMode.tint(prefs, 21 * 60));
        assertEquals(gentle, EveningMode.tint(prefs, 3 * 60));
        assertEquals(0, EveningMode.tint(prefs, 7 * 60));
        assertEquals(0, EveningMode.tint(prefs, 20 * 60 + 59));
        prefs.edit().putString(EveningMode.STRENGTH, EveningMode.STRONG).commit();
        int strong = EveningMode.tint(prefs, 3 * 60);
        assertTrue(Color.red(strong) < Color.red(gentle));
        assertTrue("warmer: less blue than red", Color.blue(gentle) < Color.red(gentle));
        assertTrue(EveningMode.within(600, 540, 660));
        assertFalse(EveningMode.within(700, 540, 660));
        assertEquals(21 * 60, EveningMode.minutes("never", 21 * 60));
    }

    /** Black stays black, white turns to the tint, and what isn't drawn isn't there. */
    @Test
    public void thePageIsMultipliedOnce()
    {
        Bitmap drawn = Bitmap.createBitmap(3, 1, Bitmap.Config.ARGB_8888);
        drawn.setPixel(0, 0, Color.BLACK);
        drawn.setPixel(1, 0, Color.WHITE);
        new EveningMode.Warmth(0xFFD0CABA).draw(new Canvas(drawn));
        assertEquals(Color.BLACK, drawn.getPixel(0, 0));
        assertEquals(0xFFD0CABA, drawn.getPixel(1, 0));
        assertEquals(Color.TRANSPARENT, drawn.getPixel(2, 0));
    }

    @Test
    public void aPageIsWarmAndThePlayerNever()
    {
        prefs.edit().putBoolean(EveningMode.KEY, true).putString(EveningMode.FROM, "00:00")
            .putString(EveningMode.UNTIL, "23:59").commit();
        ActivityController<Activity> page = Robolectric.buildActivity(Activity.class).create();
        EveningMode.dress(page.get(), page.get().getWindow());
        assertNotNull(page.get().getWindow().getDecorView().getForeground());
        PlayerActivity player = Robolectric.buildActivity(PlayerActivity.class).get();
        ActivityController<Activity> over = Robolectric.buildActivity(Activity.class).create();
        EveningMode.dress(new android.view.ContextThemeWrapper(player, 0), over.get().getWindow());
        assertNull(over.get().getWindow().getDecorView().getForeground());
        prefs.edit().putBoolean(EveningMode.KEY, false).commit();
        EveningMode.dress(page.get(), page.get().getWindow());
        assertNull(page.get().getWindow().getDecorView().getForeground());
    }
}
