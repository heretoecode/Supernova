package com.archos.mediacenter.video.leanback.settings;

import android.content.SharedPreferences;
import android.graphics.Color;

import com.archos.mediacenter.video.player.SubtitleManager;
import com.archos.mediacenter.video.player.SubtitleStyleControls;

import java.util.Arrays;

/**
 * #367 (`ideas-v1/tv/10`): Settings › Subtitles › Style. A preset sets size, colour, position, outline, background
 * and its opacity at once. Whatever none of them is, is My own: the saved preset, or the last look made by hand.
 * The font stays as chosen.
 */
final class SubtitlePresets
{
    /** The chip in use; what {@link #shown} says when the look still is that preset's. */
    static final String CHOSEN = "supernova_subtitle_style";
    /** "Save these as a preset". */
    static final String SAVED = "supernova_subtitle_style_own";
    /** The last look made by changing a row, so trying a preset loses nothing. */
    static final String BY_HAND = "supernova_subtitle_style_by_hand";

    static final String OWN = "own";
    static final String[] NAMES = {"standard", "large", "gentle", "cinema", OWN};
    static final String[] LABELS = {"Standard", "Large", "Gentle for HDR", "Cinema", "My own"};
    /** About 70 % white, as Gentler in HDR shows it. */
    static final int SOFT_WHITE = SubtitleManager.gentle(Color.WHITE);

    private static final String[] PARTS = {"size", "colour", "position", "outline", "background", "opacity"};
    private static final int YELLOW = SubtitleStyleControls.COLOURS[1];
    private static final int USUAL_SIZE = 12;
    private static final int[][] LOOKS = {
        {USUAL_SIZE, Color.WHITE, 5, 0, 0, 128},
        {SubtitleStyleControls.SIZES[2], Color.WHITE, 5, 0, 0, 128},
        {USUAL_SIZE, SOFT_WHITE, 5, 0, 0, 128},
        {USUAL_SIZE, YELLOW, 0, 0, 0, 128},
    };

    private SubtitlePresets()
    {
    }

    /** "Small" … "Large", and the size a new installation has. */
    static String sizeName(int size)
    {
        return size == USUAL_SIZE ? "Standard"
                                  : SubtitleStyleControls.nameOf(SubtitleStyleControls.SIZES,
                                                                 SubtitleStyleControls.SIZE_NAMES, size, "Custom");
    }

    static String colourName(int colour)
    {
        return colour == SOFT_WHITE ? "Soft white"
                                    : SubtitleStyleControls.nameOf(SubtitleStyleControls.COLOURS,
                                                                   SubtitleStyleControls.COLOUR_NAMES, colour,
                                                                   "Custom");
    }

    /** Which chip is filled. */
    static int shown(SharedPreferences prefs, SubtitleManager style)
    {
        int[] now = look(style);
        int chosen = Arrays.asList(NAMES).indexOf(prefs.getString(CHOSEN, NAMES[0]));
        if (chosen >= 0 && same(look(prefs, chosen), now))
        {
            return chosen;
        }
        for (int i = 0; i < LOOKS.length; i++)
        {
            if (same(LOOKS[i], now))
            {
                return i;
            }
        }
        return NAMES.length - 1;
    }

    /** The next chip along; My own is passed over while there is nothing of the owner's to show. */
    static int next(SharedPreferences prefs, int from, int direction)
    {
        int next = Math.floorMod(from + direction, NAMES.length);
        return look(prefs, next) == null ? Math.floorMod(next + direction, NAMES.length) : next;
    }

    static void use(SharedPreferences prefs, SubtitleManager style, int preset)
    {
        int[] look = look(prefs, preset);
        if (look == null)
        {
            return;
        }
        SharedPreferences.Editor editor = prefs.edit();
        for (int i = 0; i < PARTS.length; i++)
        {
            SubtitleStyleControls.set(style, editor, PARTS[i], look[i]);
        }
        editor.putString(CHOSEN, NAMES[preset]).apply();
    }

    /** A row was changed by hand: the look becomes My own, unless it happens to be a preset's. */
    static void changed(SharedPreferences prefs, SubtitleManager style)
    {
        int shown = shown(prefs, style);
        SharedPreferences.Editor editor = prefs.edit().putString(CHOSEN, NAMES[shown]);
        if (OWN.equals(NAMES[shown]))
        {
            editor.putString(BY_HAND, written(look(style)));
        }
        editor.apply();
    }

    static void save(SharedPreferences prefs, SubtitleManager style)
    {
        prefs.edit().putString(SAVED, written(look(style))).putString(CHOSEN, OWN).apply();
    }

    private static int[] look(SubtitleManager style)
    {
        int[] look = new int[PARTS.length];
        for (int i = 0; i < PARTS.length; i++)
        {
            look[i] = SubtitleStyleControls.get(style, PARTS[i]);
        }
        return look;
    }

    private static int[] look(SharedPreferences prefs, int preset)
    {
        if (preset < LOOKS.length)
        {
            return LOOKS[preset];
        }
        int[] saved = read(prefs.getString(SAVED, ""));
        return saved != null ? saved : read(prefs.getString(BY_HAND, ""));
    }

    /** The box's opacity only counts when there is a box. */
    private static boolean same(int[] one, int[] other)
    {
        if (one == null)
        {
            return false;
        }
        int counted = one[4] == 0 && other[4] == 0 ? PARTS.length - 1 : PARTS.length;
        for (int i = 0; i < counted; i++)
        {
            if (one[i] != other[i])
            {
                return false;
            }
        }
        return true;
    }

    private static String written(int[] look)
    {
        StringBuilder text = new StringBuilder();
        for (int part : look)
        {
            text.append(text.length() == 0 ? "" : ",").append(part);
        }
        return text.toString();
    }

    private static int[] read(String text)
    {
        String[] parts = text.split(",");
        if (parts.length != PARTS.length)
        {
            return null;
        }
        int[] look = new int[parts.length];
        try
        {
            for (int i = 0; i < parts.length; i++)
            {
                look[i] = Integer.parseInt(parts[i]);
            }
        }
        catch (NumberFormatException damaged)
        {
            return null;
        }
        return look;
    }
}
