package com.archos.mediacenter.video.leanback.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import com.archos.mediacenter.video.R;
import java.io.File;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/**
 * #396 (R467; owner, 1 Jan 2027): Interface language offered 29 languages and changed next to nothing. The setting is
 * taken out with the leftover translations; the languages of sound and subtitles stay.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "fr-rFR-w960dp-h540dp-land-xhdpi")
public class R467EnglishOnlyTest
{
    @Test
    public void noSettingOffersAnInterfaceLanguage()
    {
        for (int tab : SettingsLayout.TABS)
        {
            if (!SettingsLayout.has(tab))
            {
                continue;
            }
            for (String section : SettingsLayout.sections(tab))
            {
                List<String> keys = List.copyOf(SettingsLayout.keys(tab, section));
                assertFalse(section, keys.contains("ui_lang"));
                assertFalse(section + " has rows", keys.isEmpty());
            }
        }
    }

    @Test
    public void onAFrenchTelevisionTheWordsAreEnglish()
    {
        Context app = RuntimeEnvironment.getApplication();
        assertEquals("fr", app.getResources().getConfiguration().getLocales().get(0).getLanguage());
        assertEquals("Preferences", app.getString(R.string.preferences));
    }

    @Test
    public void noTranslationIsLeftBehind()
    {
        for (File folder : new File("res").listFiles())
        {
            boolean words = new File(folder, "strings.xml").exists();
            assertTrue(folder.getName(), !words || folder.getName().equals("values"));
        }
    }
}
