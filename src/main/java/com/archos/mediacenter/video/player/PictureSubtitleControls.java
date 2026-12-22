package com.archos.mediacenter.video.player;

import android.content.SharedPreferences;

/**
 * Where picture subtitles (PGS from Blu-ray, VobSub from DVD) sit and how big they are (0.159.6; NOVA 13545901,
 * 820bef1). Their size and place are drawn into the disc, so these move and scale them from there and are kept apart
 * from the text style: changing one never touches the other.
 */
final class PictureSubtitleControls
{
    static final String KEY_POSITION = "pref_play_subtitle_gfx_vpos_key";
    static final String KEY_SIZE = "picture_subtitle_size_percent";
    /** Percent of the way to the top (100) or the bottom (-100) of the picture's room; 0 is as the disc has it. */
    static final int POSITION_STEP = 5;
    static final int[] SIZES = {50, 75, 100, 125, 150, 200, 250, 300};
    static final String[] SIZE_NAMES = {"50%", "75%", "100%", "125%", "150%", "200%", "250%", "300%"};

    private int position;
    private int size = 100;

    void restore(SharedPreferences prefs)
    {
        position = checkedPosition(prefs.getInt(KEY_POSITION, 0));
        size = checkedSize(prefs.getInt(KEY_SIZE, 100));
    }

    int position()
    {
        return position;
    }

    int size()
    {
        return size;
    }

    void setPosition(SharedPreferences prefs, int value)
    {
        position = checkedPosition(value);
        prefs.edit().putInt(KEY_POSITION, position).apply();
    }

    void setSize(SharedPreferences prefs, int value)
    {
        size = checkedSize(value);
        prefs.edit().putInt(KEY_SIZE, size).apply();
    }

    static int checkedPosition(int value)
    {
        return Math.max(-100, Math.min(100, Math.round(value / (float)POSITION_STEP) * POSITION_STEP));
    }

    static int checkedSize(int value)
    {
        return Math.max(SIZES[0], Math.min(SIZES[SIZES.length - 1], value));
    }

    /** "Original", "Raised 20%", "Lowered 20%", "Top", "Bottom": the text row's words. */
    static String positionName(int value)
    {
        int checked = checkedPosition(value);
        if (checked == 0)
            return "Original";
        if (checked == 100)
            return "Top";
        if (checked == -100)
            return "Bottom";
        return checked > 0 ? "Raised " + checked + "%" : "Lowered " + -checked + "%";
    }
}
