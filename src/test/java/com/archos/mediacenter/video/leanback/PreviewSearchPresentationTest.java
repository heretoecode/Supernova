package com.archos.mediacenter.video.leanback;

import android.app.Application;
import android.os.Bundle;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.search.PreviewSearch;
import com.squareup.picasso.Picasso;
import java.util.List;
import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;
import org.robolectric.util.ReflectionHelpers;

/** Checks search focus restoration, initial keyboard focus and retained diagnostic entry tokens. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
public class PreviewSearchPresentationTest {
    @Before
    public void isolatePreviewTransport() {
        PreviewAsyncFixtures.offlineTransport();
    }

    @After
    public void drainPreviewWorkers() throws Exception {
        PreviewAsyncFixtures.drain();
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @SuppressWarnings({
        "rawtypes", "unchecked"
    })
    public void actualResultClickRetainsDiagnosticEntryTokenUntilWindowReturns() throws Exception {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        Diagnostics.setEnabled(host.get(), true);
        try {
            try {
                Picasso.get();
            } catch (IllegalStateException missing) {
                Picasso.setSingletonInstance(
                    new Picasso.Builder(host.get().getApplicationContext()).build());
            }
            PreviewSearch search = new PreviewSearch(host.get(), 0, null);
            TopNavigation shell = new TopNavigation(host.get(), search, n -> {
            }, search::atTop);
            host.get().setContentView(shell);
            var video = new Movie(1234, "/private-search-file",
                "Private search result", 0, "", 2024, 0, "", null, 1000, 0, 0, 0, false, false, false, false, 0, 0,
                1920, 1080, null, null, null, null, 0, 1, 1000, 0);
            Class<?> result = Class.forName(PreviewSearch.class.getName() + "$Result");
            var constructor = result.getDeclaredConstructor(
                Video.class, String.class);
            constructor.setAccessible(true);
            List items = ReflectionHelpers.getField(search, "items");
            items.add(constructor.newInstance(video, ""));
            RecyclerView results =
                ReflectionHelpers.getField(search, "results");
            results.setVisibility(View.VISIBLE);
            // R153: the results sit in the library half of the split, shown once the lists are refreshed.
            ReflectionHelpers.callInstanceMethod(search, "refreshLists");
            PreviewPagesTest.layout(shell);
            View opener = results.findViewHolderForAdapterPosition(0).itemView;
            assertTrue(opener.requestFocus());
            opener.performClick();
            assertNotNull(Shadows.shadowOf(host.get()).getNextStartedActivity());
            search.onWindowFocusChanged(false);
            search.onWindowFocusChanged(true);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            search.onWindowFocusChanged(true);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            assertSame(opener, search.findFocus());
            PreviewPagesTest.layout(shell);
            PreviewPagesTest.capture(shell, "search-populated-return-focused");
            Object flight = ReflectionHelpers.getStaticField(
                Diagnostics.class, "FLIGHT");
            var snapshot = flight.getClass().getDeclaredMethod("snapshot", long.class);
            snapshot.setAccessible(true);
            String evidence = (String) snapshot.invoke(flight, SystemClock.elapsedRealtime());
            String token = null;
            int entries = 0, returns = 0;
            for (String line : evidence.split("\n")) {
                if (line.isEmpty())
                    continue;
                JSONObject row = new JSONObject(line);
                if ("search.details".equals(row.optString("flow"))) {
                    entries++;
                    token = row.getString("operation_id");
                    assertEquals("semantic:search.result.video.1234", row.getString("opener"));
                }
            }
            assertNotNull(token);
            for (String line : evidence.split("\n")) {
                if (line.isEmpty())
                    continue;
                JSONObject row = new JSONObject(line);
                if (token.equals(row.optString("operation_id")) && "focus_restoration".equals(row.optString("event"))) {
                    returns++;
                    assertTrue(row.getBoolean("success"));
                    assertFalse(row.getBoolean("fallback"));
                    assertEquals("semantic:search.result.video.1234", row.getString("restored"));
                    assertFalse(line.contains("Private search"));
                    assertFalse(line.contains("private-search-file"));
                }
            }
            assertEquals(1, entries);
            assertEquals(1, returns);
        } finally {
            Diagnostics.setEnabled(host.get(), false);
            host.pause().stop().destroy();
        }
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    public void emptySearchHasNonFocusableQueryAndStartsOnT() throws Exception {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            PreviewSearch search = new PreviewSearch(host.get(), 0, null);
            TopNavigation nav = new TopNavigation(host.get(), search, n -> {
            }, search::atTop);
            host.get().setContentView(nav);
            PreviewPagesTest.layout(nav);
            search.focusQuery();
            assertTrue(search.findViewWithTag("semantic:keyboard:T").hasFocus());
            EditText query = findQuery(search);
            assertNotNull(query);
            assertTrue(query.getFocusables(View.FOCUS_DOWN).isEmpty());
            assertTrue(query.isCursorVisible());
            assertEquals("Movies, TV shows, people…", query.getHint().toString());
            assertNotNull(search.findViewWithTag("semantic:keyboard:Caps Lock"));
            assertEquals("⇧",
                ((TextView) search.findViewWithTag("semantic:keyboard:Caps Lock")).getText().toString());
            View done = search.findViewWithTag("semantic:keyboard:Done");
            assertEquals("Search keeps the keyboard up, so no Done row", View.GONE,
                ((View) done.getParent()).getVisibility());
            assertNotNull(PreviewPagesTest.findText(search, "What you can search"));
            assertNull(PreviewPagesTest.findText(search, "Shift"));
            PreviewPagesTest.capture(nav, "search-empty-next");
        } finally {
            host.pause().stop().destroy();
        }
    }

    @Test
    public void savedKeyboardFocusSurvivesSurfaceRecreation() {
        var host = Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            Bundle state = new Bundle();
            state.putString("preview_search_key", "P");
            state.putString("preview_search_query", "");
            PreviewSearch search = new PreviewSearch(host.get(), 0, state);
            host.get().setContentView(search);
            PreviewPagesTest.layout(search);
            search.focusQuery();
            assertTrue(search.findViewWithTag("semantic:keyboard:P").hasFocus());
            Bundle saved = new Bundle();
            search.save(saved);
            assertEquals("P", saved.getString("preview_search_key"));
            assertEquals("", saved.getString("preview_search_query"));
        } finally {
            host.pause().stop().destroy();
        }
    }

    private static EditText findQuery(View view) {
        if (view instanceof EditText)
            return (EditText) view;
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
                EditText found = findQuery(((ViewGroup) view).getChildAt(i));
                if (found != null)
                    return found;
            }
        return null;
    }
}
