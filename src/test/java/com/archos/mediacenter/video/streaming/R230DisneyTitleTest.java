package com.archos.mediacenter.video.streaming;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/**
 * R230 (owner, 18 Dec): Disney+ opened at its home page, not the title. A third form is tried first, the title's
 * address as a browsable app link for the service's app; the home page is the last resort and says so.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class R230DisneyTitleTest
{
    @Test
    public void theTitlesAddressGoesToTheAppAsABrowsableLink()
    {
        String address = "https://www.disneyplus.com/series/made-up-series/1a2b3c";
        Intent link = StreamingActions.appLinkIntent(address, "com.disney.disneyplus");
        assertEquals(Intent.ACTION_VIEW, link.getAction());
        assertEquals(address, link.getDataString());
        assertEquals("com.disney.disneyplus", link.getPackage());
        assertTrue(link.hasCategory(Intent.CATEGORY_BROWSABLE));
    }

    @Test
    public void theHomePageSaysSo()
    {
        assertEquals("Disney Plus opened at its home page: it wouldn't go straight to The Long Tide",
                     StreamingActions.homeNotice("Disney Plus", "The Long Tide"));
    }
}
