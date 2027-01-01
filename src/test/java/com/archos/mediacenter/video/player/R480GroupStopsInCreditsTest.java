package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.app.Application;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.utils.videodb.IndexHelper;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import com.archos.mediacenter.video.leanback.ViewingHistory;
import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import java.util.List;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

/**
 * #409 (R480): a group left a film in its end credits, as most people do. It counted as watched for the group and for
 * none of the people in it.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class R480GroupStopsInCreditsTest
{
    private static final int LASTS = 5_400_000;
    private static final String FILM = "tmdb:movie:123";

    private Application app;
    private Person me;
    private Person alex;
    private Person jo;
    private Person together;

    @Before
    public void aGroupOfTwoAndJo()
    {
        app = RuntimeEnvironment.getApplication();
        People.reread();
        People people = People.of(app);
        me = people.user(Person.FIRST);
        alex = people.addPerson("Alex", "Rocket");
        jo = people.addPerson("Jo", "Flower");
        together = people.addGroup("Together", Person.GROUP_ICON, List.of(alex.id, me.id));
        PreferenceManager.getDefaultSharedPreferences(app).edit().putLong("supernova_viewer", together.id).commit();
    }

    private void leaveAt(int position) throws Exception
    {
        PlayerService service = Robolectric.buildService(PlayerService.class).get();
        Player player = mock(Player.class);
        when(player.isInPlaybackState()).thenReturn(true);
        when(player.isPaused()).thenReturn(true);
        when(player.getDuration()).thenReturn(LASTS);
        when(player.getCurrentPosition()).thenReturn(position);
        VideoDbInfo film = new VideoDbInfo();
        film.id = 42;
        film.scraperMovieId = "123";
        film.duration = LASTS;
        Class<?> type = Class.forName("com.archos.mediacenter.video.player.PlayerService$PlaybackSession");
        Object session = ReflectionHelpers.callConstructor(type);
        for (String set : new String[] {"startPositionApplied", "hasPlayed", "outputEstablished"})
        {
            ReflectionHelpers.setField(session, set, true);
        }
        ReflectionHelpers.setField(service, "mPlaybackSession", session);
        ReflectionHelpers.setField(service, "mIndexHelper", mock(IndexHelper.class));
        ReflectionHelpers.setField(service, "mVideoInfo", film);
        ReflectionHelpers.setField(service, "mPlayer", player);
        ReflectionHelpers.setField(service, "mPreferences", PreferenceManager.getDefaultSharedPreferences(app));
        ReflectionHelpers.setField(service, "mPlayerState", PlayerService.PlayerState.PAUSED);
        service.saveVideoStateIfReady();
        ViewingHistory.awaitWrites();
    }

    private boolean watched(Person who)
    {
        ViewingHistory.Record film = ViewingHistory.read(app, who.id).get(FILM);
        return film != null && film.completed;
    }

    @Test
    public void leftInTheCreditsItCountsForEveryMember() throws Exception
    {
        leaveAt(LASTS - 20_000);
        assertTrue("the group", watched(together));
        assertTrue("Alex", watched(alex));
        assertTrue("and Me", watched(me));
        assertFalse("Jo wasn't there", watched(jo));
    }

    @Test
    public void leftHalfWayItCountsForNobody() throws Exception
    {
        leaveAt(LASTS / 2);
        assertFalse(watched(together));
        assertFalse(watched(alex));
        assertFalse(watched(me));
    }
}
