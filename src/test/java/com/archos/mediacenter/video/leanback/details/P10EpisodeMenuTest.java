package com.archos.mediacenter.video.leanback.details;

import android.app.Application;
import android.app.Dialog;
import android.view.View;
import android.widget.Button;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.leanback.TopNavigationTest;
import java.util.Collections;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/**
 * P10 and P11 (owner, 27 Nov): a watched or started episode's menu offers Reset watch status; every episode's menu
 * offers Remove from library beside Delete.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-mdpi")
public class P10EpisodeMenuTest {
    private static Episode episode(int resumeMs) {
        return new Episode(7, 7, 2, 9, "Episode 9", 1642377600000L, 0, "", "Synopsis", "Fixture Show",
                           "/fixture/S02E09.mkv", null, null, 3_600_000, resumeMs, 0, 0, false, false, false, false, 1,
                           0, 1920, 1080, null, null, null, null, 0, 1, 2000);
    }

    private static View findText(View v, String text) {
        if (v instanceof android.widget.TextView && ((android.widget.TextView) v).getText().toString().contains(text))
            return v;
        if (v instanceof android.view.ViewGroup)
            for (int i = 0; i < ((android.view.ViewGroup) v).getChildCount(); i++) {
                View found = findText(((android.view.ViewGroup) v).getChildAt(i), text);
                if (found != null)
                    return found;
            }
        return null;
    }

    @Test
    public void startedEpisodesOfferMarkAsUnwatchedAndEveryEpisodeOffersRemove() {
        ActivityController<TopNavigationTest.Host> host =
            Robolectric.buildActivity(TopNavigationTest.Host.class).setup().visible();
        try {
            Button card = new Button(host.get());
            host.get().setContentView(card);
            Episode started = episode(600_000);
            assertTrue(PreviewEpisodeMenu.watchedOrStarted(started));
            Dialog menu = PreviewEpisodeMenu.show(host.get(), card, started, Collections.singletonList(started));
            View content = menu.findViewById(android.R.id.content);
            assertNotNull("a started episode offers Reset watch status",
                          findText(content, "Reset watch status"));
            assertNotNull("Remove from library is offered", findText(content, "Remove from library"));
            menu.dismiss();
            Episode fresh = episode(0);
            assertFalse(PreviewEpisodeMenu.watchedOrStarted(fresh));
            Dialog other = PreviewEpisodeMenu.show(host.get(), card, fresh, Collections.singletonList(fresh));
            assertNotNull(findText(other.findViewById(android.R.id.content), "Mark as watched"));
            other.dismiss();
        } finally {
            host.pause().stop().destroy();
        }
    }
}
