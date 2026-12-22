package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** Another app asks Supernova to play from a place, in whichever way it says so (0.160.5, coverage). */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28, application = Application.class)
public class ExternalResumeIntentTest
{
    @Test public void everyWayOfSayingThePlaceIsUnderstood()
    {
        for (String name : new String[] {"startfrom", "position", "resume_position", "floating_player_position"})
        {
            assertEquals(name, 61_000, ExternalResumeIntent.readLaunchPosition(new Intent().putExtra(name, 61_000)));
            assertEquals(name, 61_000, ExternalResumeIntent.readLaunchPosition(new Intent().putExtra(name, 61_000L)));
            assertTrue(ExternalResumeIntent.hasValidLaunchPosition(new Intent().putExtra(name, 61_000)));
        }
    }

    @Test public void theFloatingPlayersPlaceComesFirstThenTheUsualOrder()
    {
        Intent all = new Intent()
            .putExtra("resume_position", 4000)
            .putExtra("position", 3000)
            .putExtra("startfrom", 2000)
            .putExtra("floating_player_position", 1000);
        assertEquals(1000, ExternalResumeIntent.readLaunchPosition(all));
        all.removeExtra("floating_player_position");
        assertEquals(2000, ExternalResumeIntent.readLaunchPosition(all));
        all.putExtra("startfrom", 0);
        assertEquals(3000, ExternalResumeIntent.readLaunchPosition(all));
        all.putExtra("position", -1);
        assertEquals(4000, ExternalResumeIntent.readLaunchPosition(all));
    }

    @Test public void nonsenseIsNoPlace()
    {
        assertEquals(-1, ExternalResumeIntent.readLaunchPosition(null));
        assertEquals(-1, ExternalResumeIntent.readLaunchPosition(new Intent()));
        assertEquals(-1, ExternalResumeIntent.readLaunchPosition(new Intent().putExtra("position", "61000")));
        assertEquals("longer than any film", -1,
                     ExternalResumeIntent.readLaunchPosition(new Intent().putExtra("position", 1L << 40)));
        assertFalse(ExternalResumeIntent.hasValidLaunchPosition(new Intent().putExtra("position", 0)));
    }

    /** "From the start" is an order too: it must not be taken for a launch that says nothing. */
    @Test public void theStartIsStillAPlace()
    {
        assertTrue(ExternalResumeIntent.hasPositionExtra(new Intent().putExtra("position", 0)));
        assertFalse(ExternalResumeIntent.hasPositionExtra(new Intent()));
        assertFalse(ExternalResumeIntent.hasPositionExtra(null));
    }

    @Test public void theLogNeverHoldsLoginsOrAddresses()
    {
        Bundle headers = new Bundle();
        headers.putString("Authorization", "Bearer harbour");
        Intent launch = new Intent(Intent.ACTION_VIEW, Uri.parse("https://anna:harbour@films.test/a.mkv?token=harbour"))
            .putExtra("headers", headers)
            .putExtra("token", "harbour")
            .putExtra("position", 61_000)
            .putExtra("startfrom", "harbour");
        String line = ExternalResumeIntent.describeForTrace(launch);
        assertFalse(line, line.contains("harbour"));
        assertFalse(line, line.contains("films.test"));
        assertEquals("action=android.intent.action.VIEW dataScheme=https extras=[headers(Bundle), "
                         + "position(Integer)=61000, startfrom(String)=<invalid>, token(String)]",
                     line);
        assertEquals("intent=null", ExternalResumeIntent.describeForTrace(null));
    }
}
