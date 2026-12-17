package com.archos.mediacenter.video.leanback.details;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import com.archos.mediacenter.video.metadata.AgeRatingFallback;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * R203 (owner, 17 Dec; Wild Scandinavia's Details read "12 · From the DE rating 12"): the badge shows the rating
 * only, converted to the UK scale (P126); no "From the … rating" anywhere on a page.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = android.app.Application.class, sdk = 28)
public class R203AgeBadgeTest
{
    @Test
    public void aShowWithOnlyAGermanRatingShowsTwelveAlone() throws Exception
    {
        JSONObject german = new JSONObject().put("iso_3166_1", "DE").put("rating", "12");
        JSONObject data = new JSONObject().put("results", new JSONArray().put(german));
        AgeRatingFallback.Rating rating = AgeRatingFallback.choose(data, "GB", null, true);
        assertEquals("12", PreviewMoviePage.badge(rating));
        assertEquals("", PreviewMoviePage.badge(null));
    }

    @Test
    public void noPageSaysWhereTheRatingCameFrom() throws Exception
    {
        String details = new String(Files.readAllBytes(Paths.get(
            "src/main/java/com/archos/mediacenter/video/leanback/details/PreviewMoviePage.java")),
            StandardCharsets.UTF_8);
        assertFalse(details.contains(".source()"));
        assertFalse(details.contains("withSource"));
    }
}
