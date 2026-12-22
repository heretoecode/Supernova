package com.archos.mediacenter.video.leanback.details;

import android.app.Application;
import androidx.leanback.widget.Action;
import androidx.leanback.widget.ArrayObjectAdapter;
import com.archos.mediacenter.video.leanback.tvshow.TvshowActionAdapter;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/** Checks Details menu actions use current watched state and distinct movie and TV namespaces. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class PreviewMoreActionsTest {
    @Test
    public void watchedCommandResolvesLatestStateWhileMenuStaysOpen() {
        ArrayObjectAdapter actions = new ArrayObjectAdapter();
        Action original = new Action(VideoActionAdapter.ACTION_MARK_AS_WATCHED, "Mark watched");
        actions.add(original);
        assertSame(original, PreviewMoreActions.current(actions, original, false));
        Action updated = new Action(VideoActionAdapter.ACTION_MARK_AS_NOT_WATCHED, "Mark unwatched");
        actions.clear();
        actions.add(updated);
        assertSame(updated, PreviewMoreActions.current(actions, original, false));
        actions.clear();
        assertNull(PreviewMoreActions.current(actions, original, false));
    }
    @Test
    public void translatedLabelsCannotRestoreRemovedActions() {
        for (int id : new int[] {VideoActionAdapter.ACTION_RESUME, VideoActionAdapter.ACTION_PLAY,
                 VideoActionAdapter.ACTION_LIST_EPISODES, VideoActionAdapter.ACTION_UNSCRAP,
                 VideoActionAdapter.ACTION_ADD_TO_LIST})
            assertEquals(-1, PreviewMoreActions.group(new Action(id, "Libellé traduit"), false));
        assertEquals(1, PreviewMoreActions.group(new Action(VideoActionAdapter.ACTION_SCRAP, "Modifier"), false));
        assertEquals(3, PreviewMoreActions.group(new Action(VideoActionAdapter.ACTION_DELETE, "Supprimer"), false));
    }
    @Test
    public void televisionAndMovieActionNamespacesRemainDistinct() {
        assertEquals(
            -1, PreviewMoreActions.group(new Action(TvshowActionAdapter.ACTION_MORE_DETAILS, "Details"), true));
        assertEquals(
            1, PreviewMoreActions.group(new Action(TvshowActionAdapter.ACTION_MARK_SHOW_AS_WATCHED, "Vu"), true));
        assertEquals(3, PreviewMoreActions.group(new Action(TvshowActionAdapter.ACTION_DELETE, "Supprimer"), true));
        assertEquals(-1, PreviewMoreActions.group(new Action(VideoActionAdapter.ACTION_PLAY, "Play"), false));
    }
}
