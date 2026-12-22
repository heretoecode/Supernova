package com.archos.mediacenter.video.player;

import static org.junit.Assert.assertEquals;

import android.app.Application;
import android.net.Uri;
import com.archos.environment.ArchosUtils;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import com.archos.mediaprovider.video.VideoStore;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ServiceController;
import org.robolectric.annotation.Config;
import org.robolectric.util.ReflectionHelpers;

/** 0.160.1 audit, area 3: the player and its engine. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 30)
public class A3PlayerTest
{
    /**
     * A film that isn't in the library makes the player listen for it to be added. It never stopped listening: each
     * such film left a dead player behind that woke on every library change and could write to the database.
     */
    @Test
    public void aClosedPlayerStopsListeningToTheLibrary()
    {
        ArchosUtils.setGlobalContext(RuntimeEnvironment.getApplication());
        ServiceController<PlayerService> controller = Robolectric.buildService(PlayerService.class).create();
        PlayerService service = controller.get();
        ReflectionHelpers.setField(service, "mVideoInfo", new VideoDbInfo(Uri.parse("smb://box/films/Quiet.mkv")));
        int before = listeners();
        service.requestIndexAndScrap();
        service.requestIndexAndScrap();
        assertEquals("listens once", before + 1, listeners());
        controller.destroy();
        assertEquals("and stops when closed", before, listeners());
    }

    private static int listeners()
    {
        return Shadows.shadowOf(RuntimeEnvironment.getApplication().getContentResolver())
            .getContentObservers(VideoStore.Video.Media.EXTERNAL_CONTENT_URI).size();
    }
}
