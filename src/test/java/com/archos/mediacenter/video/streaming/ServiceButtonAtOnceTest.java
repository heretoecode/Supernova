package com.archos.mediacenter.video.streaming;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.app.Application;
import android.os.Looper;

import androidx.leanback.widget.Action;
import androidx.leanback.widget.SparseArrayObjectAdapter;

import com.archos.mediacenter.video.browser.adapters.object.Movie;
import com.archos.mediacenter.video.leanback.PreviewAsyncFixtures;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;

import java.util.List;

/** #305: a title opened again has its service button from the first picture; it used to come a moment later. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class ServiceButtonAtOnceTest
{
    @Before
    public void offline()
    {
        PreviewAsyncFixtures.offlineTransport();
    }

    @After
    public void drain() throws Exception
    {
        StreamingActions.forget();
        PreviewAsyncFixtures.drain();
    }

    private static Movie film(long online)
    {
        return new Movie(1, "/fixture/film", "Film", 0, "", 2026, 7, "", null, 100000, 0, 0, 0, false, false, false,
                         false, online, 1, 1920, 1080, "AAC", null, null, null, 0, 1, 1000, 0);
    }

    private static boolean offered(SparseArrayObjectAdapter actions)
    {
        Object first = actions.lookup(8);
        return first instanceof Action && StreamingActions.isAvailableOffer((Action) first);
    }

    @Test
    public void whatWasFoundBeforeIsThereAtOnce()
    {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        androidx.preference.PreferenceManager.getDefaultSharedPreferences(activity).edit()
            .putBoolean(StreamingRepository.ENABLED, true).commit();
        StreamingRepositoryAccess.choose(activity, 8);
        SparseArrayObjectAdapter actions = new SparseArrayObjectAdapter();
        StreamingActions.bind(actions, activity, film(77), 8);
        assertFalse("nothing is known the first time", offered(actions));
        StreamingRepository.Availability netflix = new StreamingRepository.Availability(
            List.of(new StreamingRepository.Offer(new StreamingRepository.Provider(8, "Netflix"), "flatrate")), "");
        StreamingActions.remember(film(77), activity, "movie", 77, netflix);
        SparseArrayObjectAdapter again = new SparseArrayObjectAdapter();
        StreamingActions.bind(again, activity, film(77), 8);
        assertTrue("there before anything is looked up", offered(again));
        SparseArrayObjectAdapter other = new SparseArrayObjectAdapter();
        StreamingActions.bind(other, activity, film(78), 8);
        assertFalse("a new match asks afresh", offered(other));
        StreamingActions.cancel(actions);
        StreamingActions.cancel(again);
        StreamingActions.cancel(other);
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }
}
