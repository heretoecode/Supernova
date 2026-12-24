package com.archos.mediacenter.video.leanback.details;

import static org.junit.Assert.assertEquals;

import android.app.Application;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** The words on an episode's menu (owner, 18 Nov 2026; OWNER_NOTES §2). */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class PreviewEpisodeMenuTest
{
    @Test
    public void wording()
    {
        Episode third = new Episode(103, 7, 1, 3, "Made-up Episode 3", 0, 0, "", "", "A Long Made-up Series Name",
                                    "/TV/s1e3.mkv", null, null, 1800000, 0, 0, 0, false, false, false, false, 1, 0,
                                    1920, 1080, null, null, null, null, 0, 1, 1000);
        assertEquals("Episode 3 · Made-up Episode 3", PreviewEpisodeMenu.name(third));
    }
}
