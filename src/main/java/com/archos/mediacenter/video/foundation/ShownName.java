package com.archos.mediacenter.video.foundation;

import java.util.regex.Pattern;

/**
 * The name of a drive, server or folder as the screen shows it: your own, in full (R338: only the diagnostics report
 * leaves them out). Just the login in an address stays off the screen, and what can't be drawn.
 */
public final class ShownName
{
    private static final Pattern LOGIN = Pattern.compile("(?<=://)[^/\\s]*@");
    private static final Pattern UNDRAWN = Pattern.compile("\\p{Cntrl}");
    private static final int LONGEST = 160;

    private ShownName()
    {
    }

    /** Empty for no name at all. */
    public static String of(String name)
    {
        if (name == null)
        {
            return "";
        }
        String shown = UNDRAWN.matcher(LOGIN.matcher(name).replaceAll("")).replaceAll(" ").trim();
        if (shown.length() <= LONGEST)
        {
            return shown;
        }
        // Never half of a letter that takes two places, such as an emoji
        return shown.substring(0, Character.isHighSurrogate(shown.charAt(LONGEST - 1)) ? LONGEST - 1 : LONGEST);
    }
}
