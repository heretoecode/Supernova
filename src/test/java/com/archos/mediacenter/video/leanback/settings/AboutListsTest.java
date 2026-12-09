package com.archos.mediacenter.video.leanback.settings;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

/** `settings-v3/tv/18`, `19`: the words in About's lists, worked out without the screen. */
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
