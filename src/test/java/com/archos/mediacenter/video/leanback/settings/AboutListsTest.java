package com.archos.mediacenter.video.leanback.settings;

import android.app.Application;
import com.archos.mediacenter.video.about.AboutCredits;
import com.archos.mediacenter.video.about.NovaBase;
import java.io.File;
import java.io.FileInputStream;
import java.nio.file.Files;
import java.util.Arrays;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/** `settings-v3/tv/18`, `19`: the words in About's lists, worked out without the screen. */
@RunWith(RobolectricTestRunner.class)
@Config(application = Application.class, sdk = 28)
public class AboutListsTest {
    @Test
    public void licencesReadShort() {
        assertEquals("Apache 2.0", AboutLists.shortLicence("Apache-2.0"));
        assertEquals("LGPL 2.1", AboutLists.shortLicence("LGPL-2.1-or-later"));
        assertEquals("MIT", AboutLists.shortLicence("MIT"));
        assertEquals("BSD 3-Clause", AboutLists.shortLicence("BSD-3-Clause AND ISC"));
        assertEquals("Apache 2.0", AboutLists.shortLicence("Apache-2.0 OR EPL-1.0"));
        assertEquals("GPL 2.0", AboutLists.shortLicence("GPL-2.0-only WITH Classpath-exception-2.0"));
        assertEquals("Service terms", AboutLists.shortLicence("Service terms; not an open-source software licence"));
    }

    /** R263: hard line breaks, indented or not, carry the paragraph on; only a blank line or a list item starts one. */
    @Test
    public void licenceTextIsReflowed() {
        String text = "4. Redistribution. You may reproduce\n   copies of the Work\n\n     (b) You must cause any\n"
            + "         modified files to carry prominent notices\n         stating that You changed the files;\n"
            + "     (c) You must retain\n\nTitle\n-----\nWords  with   gaps";
        assertEquals(Arrays.asList("4. Redistribution. You may reproduce copies of the Work",
                                   "(b) You must cause any modified files to carry prominent notices stating that You "
                                       + "changed the files;",
                                   "(c) You must retain", "Title", "Words with gaps"),
                     AboutLists.paragraphs(text));
    }

    /** R266: every part in the list has a plain line of its own, short enough to show whole. */
    @Test
    public void everyComponentHasAPlainLine() throws Exception {
        try (FileInputStream in = new FileInputStream("assets/" + AboutCredits.ASSET)) {
            for (AboutCredits.Entry entry : SettingsAboutPage.components(AboutCredits.read(in))) {
                String line = AboutLists.componentLine(entry.name, entry.role);
                assertNotEquals(entry.name + " has no plain line", entry.role, line);
                assertTrue(entry.name + ": " + line, line.length() <= 52);
            }
        }
    }

    /** R267: the NOVA version is written once; no page or credit types its own. */
    @Test
    public void theNovaVersionIsOneValue() throws Exception {
        assertTrue(SettingsAboutPage.NOVA_LINE.endsWith(NovaBase.VERSION));
        assertEquals("NOVA " + NovaBase.VERSION, NovaBase.fill("NOVA {nova}"));
        for (String file : new String[] {
                 "assets/foundation/credits.json",
                 "src/main/java/com/archos/mediacenter/video/foundation/FoundationAboutWorkspace.java",
                 "src/main/java/com/archos/mediacenter/video/leanback/settings/SettingsAboutPage.java"}) {
            String source = new String(Files.readAllBytes(new File(file).toPath()), "UTF-8");
            assertFalse(file, source.matches("(?s).*NOVA (Video Player )?6\\.\\d.*"));
        }
    }

    @Test
    public void componentsFallIntoTheirGroups() {
        assertEquals("Player", AboutLists.group("FFmpeg", "Shared media libraries"));
        assertEquals("Player", AboutLists.group("dav1d", "Shared AV1 decoder"));
        assertEquals("Subtitles and Fonts", AboutLists.group("HarfBuzz", "Static subtitle text shaping"));
        assertEquals("Network", AboutLists.group("jcifs-ng", "Runtime software support for jcifs-ng."));
        assertEquals("Network", AboutLists.group("okhttp-android", "HTTP requests for metadata and network services."));
        assertEquals("Android", AboutLists.group("leanback", "Android TV navigation, lifecycle and controls."));
        assertEquals("Other", AboutLists.group("gson", "Runtime software support for gson."));
    }

    @Test
    public void servicesSayWhatTheyGive() {
        assertEquals("Details, pictures, cast", AboutLists.serviceLine("TMDB", "Film metadata"));
        assertEquals("Something new", AboutLists.serviceLine("Newcomer", "Something new"));
        assertEquals("themoviedb.org", AboutLists.site("https://www.themoviedb.org/documentation/api"));
        assertEquals("trakt.tv", AboutLists.site("https://trakt.tv"));
    }
}
