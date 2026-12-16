package com.archos.mediacenter.video.leanback;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;
import android.content.Context;
import android.graphics.Color;
import android.widget.ImageView;
import android.widget.LinearLayout;
import com.archos.mediacenter.video.utils.VideoPreferencesCommon;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/**
 * R129 + R131 (owner, 12 Dec; RULES §9): letter tiles for Abkhazian, Aragonese, Asturian, Interlingua and Toki Pona,
 * and a placeholder on every country in Where to watch. Every language in the app's lists and every country now has
 * a flag; this test fails on any one missing.
 */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28, qualifiers = "w960dp-h540dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class R129R131FlagsTest
{
    @Test
    public void everyLanguageInTheAppsListsHasAFlag() throws Exception
    {
        Context c = RuntimeEnvironment.getApplication();
        List<String> missing = new ArrayList<>();
        for (String list : new String[] {
                 field("OPENSUBTITLES_LANGUAGES"), VideoPreferencesCommon.TMDB_LANGUAGES,
                 VideoPreferencesCommon.UI_LANGUAGES})
        {
            for (String code : list.split("\\|"))
            {
                if (!hasFlag(c, PreviewLanguageIcon.providerCode(code)))
                {
                    missing.add(code);
                }
            }
        }
        assertEquals("Languages with no flag: " + missing, 0, missing.size());
    }

    @Test
    public void theReportedOnesGetTheirOwnFlags()
    {
        assertEquals("Abkhazia's own flag", "GE-AB", PreviewLanguageIcon.country("ab"));
        assertEquals("Aragon's own flag", "ES-AR", PreviewLanguageIcon.country("an"));
        assertEquals("Asturias' own flag", "ES-AS", PreviewLanguageIcon.country("at"));
        assertEquals("Asturias' own flag", "ES-AS", PreviewLanguageIcon.country("ast"));
        assertEquals("Interlingua's own flag", "L-IA", PreviewLanguageIcon.country("ia"));
        assertEquals("Toki Pona's sun", "L-TP", PreviewLanguageIcon.country("tp"));
    }

    @Test
    public void everyCountryHasItsOwnFlag() throws Exception
    {
        Context c = RuntimeEnvironment.getApplication();
        List<String> missing = new ArrayList<>();
        for (String country : Locale.getISOCountries())
        {
            String code = PreviewLanguageIcon.countryCode(country);
            if (!country.equals(PreviewLanguageIcon.country(code)) || !hasFlag(c, code))
            {
                missing.add(country);
            }
        }
        assertEquals("Countries with no flag: " + missing, 0, missing.size());
        assertEquals("A country is never read as a language (GB, not Gaelic)", "GB",
                     PreviewLanguageIcon.country(PreviewLanguageIcon.countryCode("gb")));
        LinearLayout row = new LinearLayout(c);
        row.setBackgroundColor(Color.BLACK);
        String[] shown = {"ab", "an", "at", "ia", "tp", "kw", "@GB", "@FR", "@JP", "@BR"};
        for (String code : shown)
        {
            ImageView flag = new ImageView(c);
            flag.setImageDrawable(new PreviewLanguageIcon(c, code));
            row.addView(flag, new LinearLayout.LayoutParams(72, 72));
        }
        row.measure(android.view.View.MeasureSpec.makeMeasureSpec(720, android.view.View.MeasureSpec.EXACTLY),
                    android.view.View.MeasureSpec.makeMeasureSpec(72, android.view.View.MeasureSpec.EXACTLY));
        row.layout(0, 0, 720, 72);
        PreviewPagesTest.capture(row, "r129-r131-flags");
    }

    private static boolean hasFlag(Context c, String code)
    {
        String key = PreviewLanguageIcon.country(code);
        if (key.isEmpty())
        {
            return false;
        }
        int id = c.getResources().getIdentifier(PreviewLanguageIcon.resourceName(key), "drawable", c.getPackageName());
        return id != 0;
    }

    private static String field(String name) throws Exception
    {
        Field field = VideoPreferencesCommon.class.getDeclaredField(name);
        field.setAccessible(true);
        return (String) field.get(null);
    }
}
