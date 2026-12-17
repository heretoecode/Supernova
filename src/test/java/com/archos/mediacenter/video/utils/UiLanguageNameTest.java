package com.archos.mediacenter.video.utils;

import java.util.Locale;
import org.junit.Test;
import static org.junit.Assert.*;

/** Owner report 2 Nov 2026: the interface-language list showed the raw code "kmr (Turkey)". */
public class UiLanguageNameTest {
    @Test public void kurmanjiShowsAReadableName() {
        String name = VideoPreferencesCommon.uiLanguageName(Locale.forLanguageTag("kmr-TR"));
        assertTrue(name, name.startsWith("Kurmanji"));
        assertFalse(name, name.startsWith("kmr"));
    }

    /** R136 (owner, 12 Dec): native names start with a capital ("français" read as lower case). */
    @Test public void namedLanguagesStartWithACapital() {
        assertEquals("Français", VideoPreferencesCommon.uiLanguageName(Locale.forLanguageTag("fr")));
        assertEquals("Español", VideoPreferencesCommon.uiLanguageName(Locale.forLanguageTag("es")));
        assertEquals("Same as the TV", VideoPreferencesCommon.SAME_AS_THE_TV);
    }
}
