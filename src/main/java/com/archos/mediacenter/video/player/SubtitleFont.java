package com.archos.mediacenter.video.player;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Build;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.utils.SubtitleFontsFolderSync;
import com.archos.mediacenter.video.utils.VideoPreferencesCommon;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * The font chosen in Settings for plain subtitles, as Android draws it: for the sample in Settings. The player's own
 * engine reads the same file and the same choice, "file name" or "file name#face.instance".
 */
public final class SubtitleFont
{
    /** What the player draws with when no font is chosen (Roboto Medium). */
    public static final Typeface USUAL = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private static final Logger log = LoggerFactory.getLogger(SubtitleFont.class);
    private static final int FVAR = 0x66766172;
    private static final int COLLECTION = 0x74746366;

    private SubtitleFont()
    {
    }

    /** Reads the font's file, so never on the main thread. */
    public static Typeface chosen(Context context)
    {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        String choice = prefs.getString(VideoPreferencesCommon.KEY_SUBTITLE_DEFAULT_FONT, null);
        String store = SubtitleFontsFolderSync.getFontsStorePath(context);
        if (choice == null || choice.isEmpty() || store == null)
        {
            return USUAL;
        }
        int hash = choice.lastIndexOf('#');
        File file = new File(store, hash < 0 ? choice : choice.substring(0, hash));
        if (!file.isFile())
        {
            return USUAL;
        }
        try
        {
            String[] which = hash < 0 ? new String[] {"0", "0"} : choice.substring(hash + 1).split("\\.");
            Typeface font = read(file, Integer.parseInt(which[0]), Integer.parseInt(which[1]));
            return font == null ? USUAL : font;
        }
        catch (IOException | RuntimeException unreadable)
        {
            log.warn("the chosen subtitle font can't be shown", unreadable);
            return USUAL;
        }
    }

    private static Typeface read(File file, int face, int instance) throws IOException
    {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O)
        {
            return Typeface.createFromFile(file);
        }
        Typeface.Builder font = new Typeface.Builder(file).setTtcIndex(face);
        String axes = instance > 0 ? axes(file, face, instance) : "";
        if (!axes.isEmpty())
        {
            font.setFontVariationSettings(axes);
        }
        return font.build();
    }

    /** Where a variable font's named instance (1 is the first) stands on each of its axes: "'wght' 700.0, …". */
    static String axes(File file, int face, int instance) throws IOException
    {
        try (RandomAccessFile font = new RandomAccessFile(file, "r"))
        {
            long start = 0;
            if (font.readInt() == COLLECTION)
            {
                font.seek(12 + 4L * face);
                start = font.readInt() & 0xFFFFFFFFL;
            }
            long table = table(font, start);
            if (table < 0)
            {
                return "";
            }
            font.seek(table + 4);
            long axes = table + font.readUnsignedShort();
            font.readUnsignedShort();
            int axisCount = font.readUnsignedShort();
            int axisSize = font.readUnsignedShort();
            int instances = font.readUnsignedShort();
            int instanceSize = font.readUnsignedShort();
            if (instance > instances)
            {
                return "";
            }
            StringBuilder settings = new StringBuilder();
            byte[] tag = new byte[4];
            for (int axis = 0; axis < axisCount; axis++)
            {
                font.seek(axes + (long) axis * axisSize);
                font.readFully(tag);
                font.seek(axes + (long) axisCount * axisSize + (instance - 1L) * instanceSize + 4 + 4L * axis);
                float value = font.readInt() / 65536f;
                settings.append(axis == 0 ? "" : ", ")
                    .append(String.format(Locale.ROOT, "'%s' %.3f", new String(tag, StandardCharsets.US_ASCII),
                                          value));
            }
            return settings.toString();
        }
    }

    private static long table(RandomAccessFile font, long start) throws IOException
    {
        font.seek(start + 4);
        int tables = font.readUnsignedShort();
        for (int index = 0; index < tables; index++)
        {
            font.seek(start + 12 + 16L * index);
            if (font.readInt() == FVAR)
            {
                font.readInt();
                return font.readInt() & 0xFFFFFFFFL;
            }
        }
        return -1;
    }
}
