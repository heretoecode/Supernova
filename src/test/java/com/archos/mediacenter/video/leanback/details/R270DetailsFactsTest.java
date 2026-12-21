package com.archos.mediacenter.video.leanback.details;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.os.Looper;

import com.archos.mediacenter.video.streaming.StreamingRepository;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Locale;

/** R270: Details' age rating is read in the background, and unchanged information costs no copying or text. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class R270DetailsFactsTest
{
    @Test
    public void theAgeRatingIsReadInTheBackgroundThenThePageDrawsAgain() throws Exception
    {
        Application app = RuntimeEnvironment.getApplication();
        long id = 7301;
        JSONObject release = new JSONObject().put("certification", "15");
        JSONObject country = new JSONObject().put("iso_3166_1", StreamingRepository.country(app))
            .put("release_dates", new JSONArray().put(release));
        JSONObject data = new JSONObject().put("results", new JSONArray().put(country));
        File folder = new File(app.getFilesDir(), "preview-metadata");
        folder.mkdirs();
        String name = "movie_" + id + "_release_dates_" + Locale.getDefault().toLanguageTag() + ".json";
        Files.write(new File(folder, name).toPath(),
                    new JSONObject().put("data", data).toString().getBytes(StandardCharsets.UTF_8));
        int[] drawn = {0};
        KeptRating kept = new KeptRating(() -> drawn[0]++);
        assertNull("the page doesn't wait", kept.of(app, "movie", id));
        assertFalse("and shows no older rating meanwhile", kept.known());
        for (int i = 0; i < 200 && drawn[0] == 0; i++)
        {
            Thread.sleep(10);
            Shadows.shadowOf(Looper.getMainLooper()).idle();
        }
        assertEquals("the page draws its facts again, once", 1, drawn[0]);
        assertTrue(kept.known());
        assertNotNull(kept.of(app, "movie", id));
        assertEquals("15", kept.of(app, "movie", id).rating);
        assertEquals(1, drawn[0]);
    }

    @Test
    public void nothingNewMeansNoCopy() throws Exception
    {
        JSONObject known = new JSONObject().put("title", "A Made-up Film").put("runtime", 104);
        JSONObject again = new JSONObject(known.toString());
        assertSame("the same facts: the same object", known, PreviewDetailsData.mergeFields(known, again));
        JSONObject more = PreviewDetailsData.mergeFields(known, new JSONObject().put("runtime", 105).put("title", ""));
        assertEquals(105, more.getInt("runtime"));
        assertEquals("an empty answer never erases", "A Made-up Film", more.getString("title"));
        assertEquals("what was kept is never changed", 104, known.getInt("runtime"));
    }

    @Test
    public void onlyRealChangesDrawAgain() throws Exception
    {
        PreviewDetailsData.Result old = new PreviewDetailsData.Result();
        old.details = new JSONObject().put("title", "A Made-up Film");
        old.episodes.put(1, new JSONArray().put(new JSONObject().put("episode_number", 1)));
        PreviewDetailsData.Result now = PreviewDetailsData.copy(old);
        assertTrue(PreviewDetailsData.sameInformation(old, now, true));
        assertTrue(PreviewDetailsData.sameEpisodes(old, now));
        assertFalse("the first answer always draws", PreviewDetailsData.sameInformation(null, now, false));
        assertFalse(PreviewDetailsData.sameEpisodes(null, now));
        now.episodes.put(2, new JSONArray());
        assertTrue(PreviewDetailsData.sameInformation(old, now, false));
        assertFalse(PreviewDetailsData.sameInformation(old, now, true));
        assertFalse(PreviewDetailsData.sameEpisodes(old, now));
    }
}
