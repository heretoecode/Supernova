package com.archos.mediacenter.video.player;

import com.archos.mediacenter.utils.ISO639codes;
import java.util.Locale;

/** A subtitle track's language from its name or code; one copy for the player's screen and its service. */
final class SubtitleLanguages
{
    private static final String[] FORMATS = {"srt", "vtt", "smi", "sami"};

    private SubtitleLanguages()
    {
    }

    /** A file's kind ("SRT", "VTT") standing where its language should. */
    static boolean format(String lang)
    {
        if (lang == null)
            return false;
        for (String format : FORMATS)
        {
            if (format.equalsIgnoreCase(lang))
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Extract 2-letter ISO 639-1 language code from a language name or code string.
     * Uses ISO639codes utility to handle conversions from different code formats and also
     * recognizes language names localized for the device (for example French "Anglais").
     * Returns lowercase 2-letter code or empty string if unable to extract.
     */
    static String code(String languageStr)
    {
        if (languageStr == null || languageStr.isEmpty())
        {
            return "";
        }
        // Handle special cases for known subtitle formats (e.g. SRT, VTT)
        if (format(languageStr))
        {
            return languageStr.toLowerCase(Locale.ROOT);
        }
        // Use ISO639codes utility to convert any format (2-letter, 3-letter, or full name) to 2-letter code
        String code = ISO639codes.getISO6391ForLetterCode(languageStr);
        if (code != null && !code.isEmpty())
        {
            return code.toLowerCase(Locale.ROOT);
        }
        for (String iso6391 : Locale.getISOLanguages())
        {
            Locale locale = Locale.forLanguageTag(iso6391);
            if (languageStr.equalsIgnoreCase(locale.getDisplayLanguage()) ||
                languageStr.equalsIgnoreCase(locale.getDisplayLanguage(Locale.ENGLISH)))
            {
                return iso6391.toLowerCase(Locale.ROOT);
            }
        }
        // Fallback: if it's already a 2-letter code, use it
        if (languageStr.length() == 2 && !languageStr.contains(" "))
        {
            return languageStr.toLowerCase(Locale.ROOT);
        }
        // Last resort: return first 2 chars
        return languageStr.substring(0, Math.min(2, languageStr.length())).toLowerCase(Locale.ROOT);
    }
}
