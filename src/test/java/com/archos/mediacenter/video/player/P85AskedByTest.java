package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * P85 (REVIEW_0158_18): holding Home closed the player; the reports did not say what closed it. The finish event now
 * names the caller. This proves the trail only, not the fix (P85 is "not proven" in DONE_CHECKLIST).
 */
public class P85AskedByTest
{
    @Test
    public void theFinishEventNamesWhoAsked()
    {
        String asked = closeFromHere();
        assertTrue(asked, asked.contains("P85AskedByTest.theFinishEventNamesWhoAsked"));
    }

    private static String closeFromHere()
    {
        return PlayerActivity.askedBy();
    }
}
