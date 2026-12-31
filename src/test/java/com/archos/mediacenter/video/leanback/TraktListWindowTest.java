package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.utils.trakt.Trakt;
import com.archos.mediacenter.video.leanback.settings.TraktCodeFixture;
import com.archos.mediacenter.video.leanback.trakt.TraktFixture;
import com.archos.mediacenter.video.leanback.trakt.TraktLists;
import com.archos.mediacenter.video.leanback.trakt.TraktRows;
import com.archos.mediacenter.video.streaming.StreamingRepository;
import com.squareup.picasso.Picasso;

import org.json.JSONObject;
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
import org.robolectric.shadows.ShadowDialog;
import org.robolectric.util.ReflectionHelpers;

import java.util.Map;
import java.util.function.BooleanSupplier;

/** The Trakt list row (TRAKT_ROW.md, {@code tv-v4/01}–{@code 05}, {@code 03b}): its window, and the row on Home. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class TraktListWindowTest
{
    private static final String CLASSICS = "trakt.list:101";
    private Application app;
    private SharedPreferences preferences;
    private ActivityController<TopNavigationTest.Host> host;
    private PreviewPages pages;
    private TopNavigation navigation;

    @Before
    public void home() throws Exception
    {
        app = RuntimeEnvironment.getApplication();
        preferences = PreferenceManager.getDefaultSharedPreferences(app);
        preferences.edit().clear().putBoolean("supernova_onboarding_complete", true).commit();
        TraktRows.forgetAllBut(app, java.util.Set.of());
        PreviewAsyncFixtures.offlineTransport();
        TraktFixture.yourServices(app);
        TraktFixture.answering();
        TraktFixture.lists(app);
        TraktCodeFixture.answering("AB12-CD34");
        try
        {
            Picasso.get();
        }
        catch (IllegalStateException none)
        {
            Picasso.setSingletonInstance(new Picasso.Builder(app).build());
        }
    }

    @After
    public void close() throws Exception
    {
        Dialog latest = ShadowDialog.getLatestDialog();
        if (latest != null && latest.isShowing())
        {
            latest.dismiss();
        }
        if (host != null)
        {
            host.pause().stop().destroy();
        }
        TraktCodeFixture.forget();
        TraktFixture.forget();
        PreviewAsyncFixtures.drain();
    }

    private void open()
    {
        host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        pages = new PreviewPages(host.get(), (holder, item) -> {
        });
        navigation = new TopNavigation(host.get(), pages, pages::setTab, pages::atTop);
        host.get().setContentView(navigation);
        pages.setDiscovery(new PreviewDiscovery());
        pages.setSnapshot(Review0158Fixture.snapshot());
        settle();
    }

    private void settle()
    {
        Review0158Fixture.settle(navigation);
    }

    private Dialog window()
    {
        return ShadowDialog.getLatestDialog();
    }

    private View find(String tag)
    {
        return window().getWindow().getDecorView().findViewWithTag(tag);
    }

    /** #274: "On your services", its icon and its value are level with each other. */
    private void level(String value)
    {
        View row = find("trakt.services");
        TextView shown = row.findViewWithTag("fact");
        assertEquals(value, shown.getText().toString());
        assertEquals("the icon", middle(row, row.findViewWithTag("icon")), middle(row, row.findViewWithTag("label")), 2);
        assertEquals("the value", middle(row, shown), middle(row, row.findViewWithTag("label")), 2);
    }

    private static int middle(View row, View part)
    {
        int top = 0;
        for (View at = part; at != row; at = (View) at.getParent())
        {
            top += at.getTop();
        }
        return top + part.getHeight() / 2;
    }

    private String words(String tag)
    {
        View found = find(tag);
        assertNotNull(tag, found);
        return found instanceof TextView ? ((TextView) found).getText().toString() : "" + found.getContentDescription();
    }

    private String focused()
    {
        View focus = window().getCurrentFocus();
        return focus == null ? null : String.valueOf(focus.getTag());
    }

    private void until(String what, BooleanSupplier done) throws Exception
    {
        long limit = System.currentTimeMillis() + 60_000;
        while (!done.getAsBoolean())
        {
            assertTrue("Never happened: " + what, System.currentTimeMillis() < limit);
            Thread.sleep(10);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(20));
        }
        settle();
    }

    private void key(int key)
    {
        boolean taken = window().dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, key));
        int way = key == KeyEvent.KEYCODE_DPAD_LEFT ? View.FOCUS_LEFT
            : key == KeyEvent.KEYCODE_DPAD_RIGHT ? View.FOCUS_RIGHT : 0;
        // An arrow nothing takes moves the remote; on the TV the window does that, which this test has none of.
        if (!taken && way != 0)
        {
            View next = window().getCurrentFocus().focusSearch(way);
            assertNotNull(next);
            next.requestFocus();
        }
        window().dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, key));
        settle();
    }

    private void picture(String name) throws Exception
    {
        Review0158Fixture.saveWithDialog(navigation, name);
    }

    /** Customise Home, then its Trakt row, with the lists read. */
    private void openWindow() throws Exception
    {
        PreviewHomeRows.customise(host.get(), () -> pages.setSnapshot(Review0158Fixture.snapshot()));
        settle();
        View door = find("home.customise.trakt");
        assertNotNull("Add a Trakt list", door);
        door.requestFocus();
        settle();
        picture("trakt-01-customise-home");
        door.performClick();
        until("the lists", () -> find(CLASSICS) != null && find("trakt.list:201") != null);
    }

    private PreviewHomeRows.Row onHome()
    {
        for (PreviewHomeRows.Row row : new PreviewHomeRows(app).rows)
        {
            if (row.trakt())
            {
                return row;
            }
        }
        return null;
    }

    private static boolean reached(View view)
    {
        return view.isFocusable() && view.isShown();
    }

    @Test
    public void aListChosenIsLookedThroughAndBecomesARowOnHome() throws Exception
    {
        open();
        openWindow();
        assertEquals("The remote waits on the first list", CLASSICS, focused());
        assertEquals("Choose a list on the left.", words("trakt.list.name"));
        assertFalse("Nothing on the right takes the remote before a list is chosen", reached(find("trakt.add")));
        assertNotNull("Offered because you aren't signed in", find("trakt.signin"));
        assertNull("In both groups, shown once", secondOf("trakt.list:103"));
        level("Choose a list first");
        assertEquals("#276: a plain list, not Trakt's ticked circle", "list", ReflectionHelpers.getField(
            ((ImageView) find(CLASSICS).findViewWithTag("icon")).getDrawable(), "kind"));
        picture("trakt-02-add-a-trakt-list");
        key(KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals("Right leads nowhere yet", CLASSICS, focused());
        find(CLASSICS).performClick();
        until("the titles on your services", () -> words("trakt.services").contains("21 of 48"));
        assertTrue(words("trakt.services"), words("trakt.services").contains("Netflix 9 · Prime Video 7 · Disney+ 5"));
        assertEquals("trakt.add", focused());
        assertEquals("Christmas Classics", words("trakt.list.name"));
        assertEquals("by holly_j · 48 titles", words("trakt.list.line"));
        assertNull("Nothing is on Home until Add row", onHome());
        picture("trakt-04-list-chosen");
        key(KeyEvent.KEYCODE_DPAD_LEFT);
        assertEquals("Left goes back to the list", CLASSICS, focused());
        key(KeyEvent.KEYCODE_DPAD_RIGHT);
        assertEquals("trakt.add", focused());
        find("trakt.add").performClick();
        settle();
        assertFalse("The window closes onto Home, Customise Home closed", window().isShowing());
        PreviewHomeRows.Row row = onHome();
        assertEquals("Christmas Classics", row.name);
        assertEquals(101, row.list);
        assertEquals(20, row.maximum);
        until("the row's cards", () -> TraktRows.kept(app, row.id) != null);
        assertEquals("Twenty cards of the 21", 20, TraktRows.kept(app, row.id).streams().size());
        assertEquals(21, TraktRows.onYourServices(app, row.id));
    }

    private View secondOf(String tag)
    {
        View first = find(tag);
        assertNotNull(tag, first);
        android.view.ViewGroup parent = (android.view.ViewGroup) first.getParent();
        for (int i = parent.indexOfChild(first) + 1; i < parent.getChildCount(); i++)
        {
            if (tag.equals(parent.getChildAt(i).getTag()))
            {
                return parent.getChildAt(i);
            }
        }
        return null;
    }

    @Test
    public void typingFiltersTheListsAndBackKeepsTheWords() throws Exception
    {
        TraktFixture.answer("search/list?query=cosy+winter&page=1&limit=20",
                            TraktFixture.lists(TraktFixture.list(102, "Cosy Winter Films", "snowday", 36),
                                               TraktFixture.list(301, "Cosy Winter Mysteries", "tealeaf", 24)));
        open();
        openWindow();
        find("trakt.search").performClick();
        settle();
        assertEquals(View.VISIBLE, find("trakt.keyboard").getVisibility());
        ((TextView) find("trakt.search.words")).append("cosy winter");
        until("what matches", () -> find("trakt.list:301") != null);
        assertNotNull(Review0158Fixture.anyText(window().getWindow().getDecorView(), "2 Lists Match"));
        assertNull("The groups make way", find(CLASSICS));
        picture("trakt-03-typing");
        key(KeyEvent.KEYCODE_BACK);
        assertTrue("Back closes the keyboard only", window().isShowing());
        assertEquals(View.GONE, find("trakt.keyboard").getVisibility());
        assertEquals("trakt.search", focused());
        assertEquals("cosy winter", words("trakt.search.words"));
        find("trakt.search").performClick();
        ((TextView) find("trakt.search.words")).setText("");
        until("the groups again", () -> find(CLASSICS) != null);
    }

    @Test
    public void aPastedLinkFindsItsOneList() throws Exception
    {
        TraktFixture.answer("users/holly_j/lists/christmas-classics",
                            TraktFixture.list(101, "Christmas Classics", "holly_j", 48).toString());
        open();
        openWindow();
        find("trakt.search").performClick();
        ((TextView) find("trakt.search.words")).append("https://trakt.tv/users/holly_j/lists/christmas-classics");
        until("the list", () -> find(CLASSICS) != null && find("trakt.list:201") == null);
        assertNotNull(Review0158Fixture.anyText(window().getWindow().getDecorView(), "1 List Matches"));
    }

    @Test
    public void signingInHappensInPlaceAndTurnsNothingOn() throws Exception
    {
        TraktFixture.yours(Map.of(901L, "Rainy Sundays"));
        open();
        openWindow();
        find("trakt.signin").performClick();
        until("the code", () -> find("trakt.code") != null && "AB12-CD34".equals(words("trakt.code")));
        assertEquals("trakt.newcode", focused());
        assertEquals("Waiting for you to confirm · Back cancels", words("trakt.status"));
        assertNotNull("Trending stays below it", find(CLASSICS));
        picture("trakt-03b-sign-in-here");
        key(KeyEvent.KEYCODE_BACK);
        assertTrue(window().isShowing());
        assertNull(find("trakt.code"));
        assertEquals("Back on the row it came from", "trakt.signin", focused());
        find("trakt.signin").performClick();
        until("another code", () -> find("trakt.code") != null && "AB12-CD34".equals(words("trakt.code")));
        TraktCodeFixture.CONFIRMED.set(true);
        until("your lists", () -> find("trakt.list:901") != null);
        assertNull(find("trakt.code"));
        assertEquals("by you · 12 titles", ((TextView) Review0158Fixture.anyText(find("trakt.list:901"), "by you"))
                                               .getText().toString());
        assertEquals("made-up-token", Trakt.getAccessTokenFromPreferences(preferences));
        for (String key : new String[] {"trakt_live_scrobbling", "trakt_sync_collection", "trakt_sync_resume"})
        {
            assertFalse("Signing in never turns " + key + " on", preferences.getBoolean(key, false));
        }
        assertFalse("and Trakt hears nothing of what is watched", Trakt.isLiveScrobblingEnabled(preferences));
        preferences.edit().remove(Trakt.KEY_TRAKT_ACCESS_TOKEN).remove(Trakt.KEY_TRAKT_REFRESH_TOKEN).commit();
        Trakt.accountChanged();
    }

    /** Check 14: lists that arrived while the code was on screen ended the app. */
    @Test
    public void listsThatArriveWhileTheCodeIsShownJoinIt() throws Exception
    {
        TraktFixture.answering();
        open();
        PreviewHomeRows.customise(host.get(), () -> {
        });
        find("home.customise.trakt").performClick();
        until("both groups' answer", () -> find("trakt.again:trending") != null && find("trakt.again:popular") != null);
        find("trakt.signin").performClick();
        until("the code", () -> find("trakt.code") != null && "AB12-CD34".equals(words("trakt.code")));
        TraktFixture.lists(app);
        find("trakt.again:trending").performClick();
        until("the lists", () -> find(CLASSICS) != null);
        assertEquals("The code stays", "AB12-CD34", words("trakt.code"));
    }

    /** Check 14: a search that worked at the second try still said "0 Lists Match" above the lists it found. */
    @Test
    public void aSearchTriedAgainCountsWhatItFound() throws Exception
    {
        open();
        openWindow();
        find("trakt.search").performClick();
        ((TextView) find("trakt.search.words")).append("cosy winter");
        until("no answer", () -> find("trakt.again:search") != null);
        View all = window().getWindow().getDecorView();
        assertNull("Nothing is known yet", Review0158Fixture.anyText(all, "Lists Match"));
        TraktFixture.answer("search/list?query=cosy+winter&page=1&limit=20",
                            TraktFixture.lists(TraktFixture.list(102, "Cosy Winter Films", "snowday", 36),
                                               TraktFixture.list(301, "Cosy Winter Mysteries", "tealeaf", 24)));
        find("trakt.again:search").performClick();
        until("what matches", () -> find("trakt.list:301") != null);
        assertNotNull(Review0158Fixture.anyText(all, "2 Lists Match"));
    }

    @Test
    public void whenTraktCantBeReachedEachGroupOffersToTryAgain() throws Exception
    {
        TraktFixture.answering();
        open();
        PreviewHomeRows.customise(host.get(), () -> {
        });
        find("home.customise.trakt").performClick();
        until("both groups' answer", () -> find("trakt.again:trending") != null && find("trakt.again:popular") != null);
        TraktFixture.lists(app);
        find("trakt.again:trending").performClick();
        until("the lists", () -> find(CLASSICS) != null);
        assertNotNull(find("trakt.again:popular"));
        key(KeyEvent.KEYCODE_BACK);
        assertTrue("Back opens Customise Home again", window().isShowing());
        assertNotNull(find("home.customise.trakt"));
        assertTrue("on the row it came from", find("home.customise.trakt").isFocused());
    }

    @Test
    public void withNoServicesChosenItSaysWhereToChooseThem() throws Exception
    {
        preferences.edit().remove(StreamingRepository.PROVIDERS + "GB").commit();
        open();
        openWindow();
        find(CLASSICS).performClick();
        settle();
        assertTrue(words("trakt.services"), words("trakt.services").contains("No services chosen"));
        assertTrue(words("trakt.services"), words("trakt.services").contains("Settings › Services › Your services"));
    }

    // ---- the row on Home ----

    private PreviewHomeRows.Row aRow() throws Exception
    {
        PreviewHomeRows model = new PreviewHomeRows(app);
        PreviewHomeRows.Row row = new PreviewHomeRows.Row("trakt:made-up", "Christmas Classics");
        row.list = 101;
        row.listName = "Christmas Classics";
        row.listLine = "by holly_j · 48 titles";
        for (PreviewHomeRows.Row each : model.rows)
        {
            each.visible = "continue".equals(each.id) || "recent".equals(each.id);
        }
        int at = 0;
        while (!"continue".equals(model.rows.get(at).id))
        {
            at++;
        }
        model.rows.add(at + 1, row);
        model.save();
        TraktFixture.kept(app, row.id, new TraktLists.Named(101, row.listName, "holly_j", 48, false), 20);
        return row;
    }

    private View card(int tmdb, String kind)
    {
        return pages.findViewWithTag("stream:" + kind + ":" + tmdb);
    }

    @Test
    public void theRowShowsItsTitlesWithTheirServiceAndOpensThemThere() throws Exception
    {
        aRow();
        open();
        View first = card(9000, "movie");
        assertNotNull("The first title's card", first);
        first.requestFocus();
        settle();
        assertNotNull(Review0158Fixture.anyText(pages, "Christmas Classics"));
        assertNotNull(Review0158Fixture.anyText(pages, "21 on your services"));
        assertEquals("The Snow Globe Heist · 1990 · Movie · Netflix", "" + first.getContentDescription());
        Review0158Fixture.save(navigation, "trakt-05-home-row");
        Shadows.shadowOf(host.get()).clearNextStartedActivities();
        first.performClick();
        until("the service opened", () -> Shadows.shadowOf(host.get()).peekNextStartedActivity() != null
            || window() != null && window().isShowing());
    }

    @Test
    public void aTitleAddedToTheLibraryLeavesTheRowAndAnEmptyRowHides() throws Exception
    {
        PreviewHomeRows.Row row = aRow();
        open();
        assertNotNull(card(9001, "movie"));
        preferences.edit().putBoolean(StreamingRepository.ENABLED, false).commit();
        pages.setSnapshot(Review0158Fixture.snapshot());
        settle();
        assertNull("Where to watch is off: the row hides", Review0158Fixture.anyText(pages, "on your services"));
        preferences.edit().putBoolean(StreamingRepository.ENABLED, true).commit();
        PreviewLibraryLoader.Snapshot library = Review0158Fixture.snapshot();
        library.movies.get(0).onlineId = 9000;
        pages.setSnapshot(library);
        settle();
        assertNull("In the library now", card(9000, "movie"));
        assertNotNull(card(9001, "movie"));
        assertEquals("Still kept for the day it goes", 20, TraktRows.kept(app, row.id).streams().size());
    }

    /** R324: OK pressed twice on another list, and Home kept showing the old one. */
    @Test
    public void aListPressedTwiceStillChangesTheRow() throws Exception
    {
        aRow();
        open();
        card(9000, "movie").performLongClick();
        until("the lists", () -> window() != null && window().isShowing() && find("trakt.list:201") != null);
        find("trakt.list:201").performClick();
        find("trakt.list:201").performClick();
        window().dismiss();
        settle();
        assertEquals(201, onHome().list);
    }

    @Test
    public void aLongPressEditsTheRowAndCanDeleteIt() throws Exception
    {
        aRow();
        open();
        View first = card(9000, "movie");
        first.requestFocus();
        first.performLongClick();
        until("the window", () -> window() != null && window().isShowing() && find("trakt.row.delete") != null
            && find(CLASSICS) != null);
        assertNull("Already on Home", find("trakt.add"));
        assertEquals("Christmas Classics", words("trakt.list.name"));
        until("what it holds now", () -> words("trakt.services").contains("21 of 48"));
        picture("trakt-06-edit-row");
        find("trakt.row.delete").performClick();
        settle();
        Dialog asked = window();
        if (onHome() != null)
        {
            // A delete row asks first: its own button is the answer.
            View sure = find("trakt.row.delete");
            assertNotNull(asked.toString(), sure);
            sure.performClick();
            settle();
        }
        assertNull("Gone from Home", onHome());
    }

    @Test
    public void theRowComesBackFromABackupAsItWas() throws Exception
    {
        PreviewHomeRows.Row row = aRow();
        PreviewLibraryLoader.Snapshot library = Review0158Fixture.snapshot();
        JSONObject backup = HomeIntentCodec.export(app, library);
        HomeIntentCodec.validate(backup);
        assertTrue(backup.toString(), backup.toString().contains("\"list\":101"));
        preferences.edit().remove("preview_home_rows41").commit();
        HomeIntentCodec.Prepared prepared = HomeIntentCodec.prepare(app, backup, library);
        preferences.edit().putString("preview_home_rows41", prepared.rows).commit();
        PreviewHomeRows.Row back = onHome();
        assertEquals(row.id, back.id);
        assertEquals(row.name, back.name);
        assertEquals(101, back.list);
        assertEquals("by holly_j · 48 titles", back.listLine);
        assertEquals(20, back.maximum);
        assertFalse(back.yours);
    }

    @Test
    public void aListNamedLikeAnAddressStillMakesARowABackupCanHold()
    {
        assertEquals("Trakt list", TraktRowColumn.shortened("https://example.com/films"));
        assertEquals("Christmas Classics", TraktRowColumn.shortened(" Christmas Classics "));
        String longName = TraktRowColumn.shortened("A Very Long List Name That Goes On Well Past Forty Characters");
        assertTrue(longName, longName.length() <= 40 && longName.endsWith("…"));
    }
}
