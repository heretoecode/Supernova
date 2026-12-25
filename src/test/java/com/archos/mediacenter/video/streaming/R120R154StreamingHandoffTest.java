package com.archos.mediacenter.video.streaming;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.content.Intent;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

/**
 * Streaming hand-off (REVIEW_0158_25 R120, R154): a per-service link table with Netflix's {@code ?source=30} in the
 * address itself, one hand-off for More Like This and Search that tries the title before the app's front page, the
 * honest "Open <service>" pill, and "Test streaming links" in Settings › Diagnostics.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class R120R154StreamingHandoffTest
{
    private static String source(String path) throws Exception
    {
        return new String(Files.readAllBytes(Paths.get(path)), StandardCharsets.UTF_8);
    }

    @Test
    public void r154NetflixGetsItsSourceInTheAddress()
    {
        assertEquals("https://www.netflix.com/title/80057281?source=30",
                     StreamingLinks.forApp("Netflix", "https://www.netflix.com/gb/title/80057281?trackId=1"));
        String disney = "https://www.disneyplus.com/series/the-mandalorian/3jLIGMDYINqD";
        assertEquals("Unknown forms pass through unchanged", disney, StreamingLinks.forApp("Disney Plus", disney));
        assertEquals("", StreamingLinks.forApp("Netflix", null));
        Intent intent = StreamingActions.titleIntent("https://www.netflix.com/title/80057281", "com.netflix.ninja");
        assertEquals("https://www.netflix.com/title/80057281?source=30", intent.getDataString());
    }

    @Test
    public void r154ThePillPromisesOnlyWhatTheHandOffDoes()
    {
        assertEquals("Netflix", StreamingLinks.pill("Netflix"));
        assertEquals("Open Disney Plus", StreamingLinks.pill("Disney Plus"));
        assertEquals("the owner's Shield, 25 Dec", "Amazon Prime Video", StreamingLinks.pill("Amazon Prime Video"));
        assertEquals("Open MGM Plus Amazon Channel", StreamingLinks.pill("MGM Plus Amazon Channel"));
    }

    @Test
    public void r120ATitleOpensByItsLinkBeforeTheAppsFrontPage()
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        assertTrue(StreamingActions.launchTitle(activity, "Netflix", "https://www.netflix.com/title/80057281",
                                                "Stranger Things"));
        Intent sent = Shadows.shadowOf(activity).getNextStartedActivity();
        assertNotNull(sent);
        assertEquals(Intent.ACTION_VIEW, sent.getAction());
        assertEquals("https://www.netflix.com/title/80057281?source=30", sent.getDataString());
        assertTrue(StreamingActions.launchTitle(activity, "Apple TV Plus", "", "Ted Lasso"));
        Intent search = Shadows.shadowOf(activity).getNextStartedActivity();
        assertEquals("No title link: the app's own search with the title", Intent.ACTION_SEARCH, search.getAction());
        assertEquals("com.apple.atve.androidtv.appletv", search.getPackage());
    }

    /** #275: its app answered the address with "No application can handle…" before it opened. */
    @Test
    public void disneyIsOnlyEverOpened()
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        android.content.ComponentName home = new android.content.ComponentName("com.disney.disneyplus", "Home");
        org.robolectric.shadows.ShadowPackageManager installed = Shadows.shadowOf(activity.getPackageManager());
        installed.addActivityIfNotPresent(home);
        android.content.IntentFilter launcher = new android.content.IntentFilter(Intent.ACTION_MAIN);
        launcher.addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        installed.addIntentFilterForActivity(home, launcher);
        assertTrue(StreamingActions.launchTitle(activity, "Disney Plus", "https://www.disneyplus.com/series/a/b",
                                                "The Mandalorian"));
        Intent sent = Shadows.shadowOf(activity).getNextStartedActivity();
        assertEquals(Intent.ACTION_MAIN, sent.getAction());
        assertEquals("com.disney.disneyplus", sent.getComponent().getPackageName());
        assertEquals("nothing before or after it", null, Shadows.shadowOf(activity).getNextStartedActivity());
    }

    /** #275: only what is chosen in Settings, each as it was chosen, so its own logo shows. */
    @Test
    public void theTestListsTheChosenServicesOnly() throws Exception
    {
        android.content.Context app = org.robolectric.RuntimeEnvironment.getApplication();
        assertTrue(StreamingActions.testTitles(app).isEmpty());
        StreamingRepository.prefs(app).edit()
            .putStringSet(StreamingRepository.PROVIDERS + StreamingRepository.country(app), new java.util.HashSet<>(java.util.List.of("9", "337", "999")))
            .putString("streaming_catalogue_" + StreamingRepository.country(app),
                       "[{\"id\":8,\"name\":\"Netflix\"},{\"id\":9,\"name\":\"Amazon Prime Video\"},"
                           + "{\"id\":337,\"name\":\"Disney Plus\"},{\"id\":999,\"name\":\"Small Service\"}]")
            .commit();
        java.util.List<StreamingActions.TestTitle> rows = StreamingActions.testTitles(app);
        assertEquals(2, rows.size());
        assertEquals("Amazon Prime Video", rows.get(0).provider().name);
        assertEquals(9, rows.get(0).provider().id);
        assertEquals("The Mandalorian", rows.get(1).name());
    }

    @Test
    public void r120r154DetailsSearchAndSettingsUseTheOneHandOff() throws Exception
    {
        String details = source("src/main/java/com/archos/mediacenter/video/leanback/details/PreviewMoviePage.java");
        assertTrue(details.contains("StreamingActions.openTitle("));
        assertFalse("More Like This never opens only the app", details.contains("StreamingActions.openApp("));
        String search = source("src/main/java/com/archos/mediacenter/video/leanback/search/PreviewSearch.java");
        assertTrue(search.contains("StreamingActions.openTitle("));
        assertTrue(search.contains("StreamingLinks.pill(title.service)"));
        String settings = source(
            "src/main/java/com/archos/mediacenter/video/leanback/settings/PreviewSettings.java");
        assertTrue(settings.contains("\"Test streaming links\""));
        String actions = source("src/main/java/com/archos/mediacenter/video/streaming/StreamingActions.java");
        assertTrue("The report records the route and the address's form",
                   actions.contains("\"how\",") && actions.contains("\"address_form\", addressForm(address)"));
    }
}
