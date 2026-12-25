package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.utils.VideoPreferencesCommon;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/** R437: an order by title asks once whether "The" and "A" count, not at every comparison of two titles. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public final class R437OrderOfThousandsTest
{
    private static final int FILMS = 500;

    /** An app that counts how often its settings are asked for. */
    private static final class Counting extends ContextWrapper
    {
        private int asked;

        Counting(Context app)
        {
            super(app);
        }

        @Override
        public SharedPreferences getSharedPreferences(String name, int mode)
        {
            asked++;
            return super.getSharedPreferences(name, mode);
        }
    }

    @Test
    public void theSettingIsReadOnceForAWholeOrder()
    {
        Counting app = new Counting(RuntimeEnvironment.getApplication());
        PreferenceManager.getDefaultSharedPreferences(app).edit()
            .putBoolean(VideoPreferencesCommon.KEY_SORT_IGNORE_ARTICLES, true).commit();
        List<Entry> films = new ArrayList<>(BigLibrary.of(FILMS, 0, 0).movies);
        films.get(7).sortTitle = "Aardvark, The";
        PreviewLibraryColumns columns = new PreviewLibraryColumns(app, false);
        columns.setSort(PreviewLibraryColumns.Column.TITLE, true);
        app.asked = 0;
        List<Entry> ordered = columns.sort(films);
        assertEquals(FILMS, ordered.size());
        assertEquals("Aardvark, The", ordered.get(0).sortTitle);
        assertEquals("Film 1", PreviewPages.displayName(ordered.get(1)));
        assertTrue("asked " + app.asked + " times", app.asked <= 2);
    }
}
