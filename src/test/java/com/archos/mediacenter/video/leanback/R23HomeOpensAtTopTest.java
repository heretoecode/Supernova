package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import android.content.Context;
import androidx.preference.PreferenceManager;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * R23 (owner, 8 Dec: Home opened scrolled down, the hero's top under the bar): a cold start onto Home never restores
 * a remembered row, so Home opens at its top with focus on Home in the bar; the other pages still reopen on their
 * item within 30 minutes (P55).
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 28)
public class R23HomeOpensAtTopTest
{
    @Test
    public void aColdStartOntoHomeRestoresNoRow()
    {
        Context context = RuntimeEnvironment.getApplication();
        PreferenceManager.getDefaultSharedPreferences(context).edit().clear().commit();
        ReopenMemory.save(context, new ReopenMemory.Place(0, "home.row.continue", "card:3", 2, 0));
        assertNull("Home opens at its top", ReopenMemory.load(context));
    }

    @Test
    public void otherPagesStillReopenOnTheirItem()
    {
        Context context = RuntimeEnvironment.getApplication();
        PreferenceManager.getDefaultSharedPreferences(context).edit().clear().commit();
        ReopenMemory.save(context, new ReopenMemory.Place(1, "movies.grid", "card:12", 12, 0));
        ReopenMemory.Place place = ReopenMemory.load(context);
        assertNotNull(place);
        assertEquals(1, place.tab);
        assertEquals(12, place.position);
    }
}
