package com.archos.mediacenter.video.about;

/**
 * R267 (owner, 19 Dec): the NOVA version Supernova has taken changes from, in one place. Every NOVA check
 * (docs/0.159/NOVA_CHECKS.md) that brings something in sets it; About and the credits read it from here.
 */
public final class NovaBase
{
    public static final String VERSION = "6.6.16";
    /** Stands for {@link #VERSION} in the credits file (assets/foundation/credits.json). */
    private static final String PLACE = "{nova}";

    private NovaBase()
    {
    }

    /** Words from the credits file with the version put in. Pure. */
    public static String fill(String words)
    {
        return words == null ? null : words.replace(PLACE, VERSION);
    }
}
