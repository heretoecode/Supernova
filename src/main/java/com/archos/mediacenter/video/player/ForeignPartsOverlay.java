package com.archos.mediacenter.video.player;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import androidx.preference.PreferenceManager;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Subtitles › Also translate other languages (Experimental, on by default; owner decided 3 Dec 2026): a subtitle file
 * beside the video, or a forced track inside it (#191), that holds only the foreign parts is shown on screen together with the
 * chosen subtitle, so lines spoken in another language are translated even when the chosen subtitle leaves them out.
 * The native engine draws one subtitle track at a time, so this file is read and timed here, above the chosen one.
 */
public final class ForeignPartsOverlay
{
    public static final String KEY = "supernova_translate_other_languages";
    static final String TAG = "player.foreign-parts";
    private static final Executor WORKER = Executors.newSingleThreadExecutor();
    private static final Pattern TIME = Pattern.compile(
        "(\\d{1,2}):(\\d{2}):(\\d{2})[,.](\\d{1,3})\\s*-->\\s*(\\d{1,2}):(\\d{2}):(\\d{2})[,.](\\d{1,3})");
    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<Cue> cues;
    private final LongSupplier position;
    private final TextView text;
    private final FrameLayout layer;
    private boolean running;

    /** One timed line. */
    static final class Cue
    {
        final long start;
        final long end;
        final String words;

        Cue(long start, long end, String words)
        {
            this.start = start;
            this.end = end;
            this.words = words;
        }
    }

    private ForeignPartsOverlay(ViewGroup root, List<Cue> cues, LongSupplier position)
    {
        this.cues = cues;
        this.position = position;
        Context c = root.getContext();
        text = new TextView(c);
        text.setTag(TAG);
        text.setTextColor(Color.WHITE);
        text.setTextSize(22);
        text.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        text.setShadowLayer(6, 0, 0, Color.BLACK);
        text.setGravity(Gravity.CENTER_HORIZONTAL);
        layer = new FrameLayout(c);
        layer.setClickable(false);
        layer.setFocusable(false);
        FrameLayout.LayoutParams at = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        at.bottomMargin = Math.round(root.getResources().getDisplayMetrics().heightPixels * .24f);
        layer.addView(text, at);
        root.addView(layer, new ViewGroup.LayoutParams(-1, -1));
    }

    static boolean enabled(Context context)
    {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        return prefs.getBoolean(KEY, true);
    }

    /**
     * Shows the overlay when the setting is on and the video has foreign parts ({@link ForeignParts}). The folder and
     * the files are read on a worker (a big folder on a USB drive held the first picture up); {@code ready} is told
     * on the screen's thread, and only when there is something to show and the video is still {@code wanted}.
     */
    static void start(ViewGroup root, Uri video, ForeignParts.Chosen chosen, LongSupplier position,
                      BooleanSupplier wanted, Consumer<ForeignPartsOverlay> ready)
    {
        if (root == null || video == null || !enabled(root.getContext()))
        {
            return;
        }
        Context app = root.getContext().getApplicationContext();
        WORKER.execute(() -> {
            List<Cue> cues = ForeignParts.of(app, video, chosen);
            if (cues.isEmpty())
            {
                return;
            }
            new Handler(Looper.getMainLooper()).post(() -> {
                if (!wanted.getAsBoolean())
                {
                    return;
                }
                ForeignPartsOverlay overlay = new ForeignPartsOverlay(root, cues, position);
                overlay.run();
                ready.accept(overlay);
            });
        });
    }

    /** What a subtitle file says; nothing for one that can't be read. */
    static List<Cue> lines(File file)
    {
        try
        {
            return parseSrt(read(file));
        }
        catch (java.io.IOException unreadable)
        {
            return List.of();
        }
    }

    private static String read(File file) throws java.io.IOException
    {
        try (java.io.InputStream in = new java.io.FileInputStream(file))
        {
            java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) != -1)
            {
                bytes.write(buffer, 0, n);
            }
            return new String(bytes.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    /** A .srt beside the video whose name starts with the video's and says forced or foreign. */
    static File find(File video)
    {
        return find(video.getParentFile(), video.getName());
    }

    /** The same in another folder, where Supernova keeps what it downloaded. */
    static File find(File folder, String name)
    {
        File[] files = folder == null ? null : folder.listFiles();
        if (files == null)
        {
            return null;
        }
        int dot = name.lastIndexOf('.');
        String base = (dot > 0 ? name.substring(0, dot) : name).toLowerCase(Locale.ROOT);
        for (File file : files)
        {
            String lower = file.getName().toLowerCase(Locale.ROOT);
            if (lower.endsWith(".srt") && lower.startsWith(base) && foreignParts(lower.substring(base.length())))
            {
                return file;
            }
        }
        return null;
    }

    /** Whether the part of a subtitle's name after the video's says it holds only the foreign parts. Pure. */
    static boolean foreignParts(String rest)
    {
        return rest.contains("forced") || rest.contains("foreign");
    }

    /** SubRip cues in time order. Pure. */
    static List<Cue> parseSrt(String body)
    {
        List<Cue> found = new ArrayList<>();
        String[] blocks = body.replace("\r", "").replace("\uFEFF", "").split("\n\\s*\n");
        for (String block : blocks)
        {
            String[] lines = block.trim().split("\n");
            for (int i = 0; i < lines.length; i++)
            {
                Matcher time = TIME.matcher(lines[i]);
                if (!time.find())
                {
                    continue;
                }
                StringBuilder words = new StringBuilder();
                for (int j = i + 1; j < lines.length; j++)
                {
                    if (words.length() > 0)
                    {
                        words.append('\n');
                    }
                    words.append(lines[j].replaceAll("<[^>]+>", "").trim());
                }
                if (words.length() > 0)
                {
                    found.add(new Cue(millis(time, 1), millis(time, 5), words.toString()));
                }
                break;
            }
        }
        Collections.sort(found, (a, b) -> Long.compare(a.start, b.start));
        return found;
    }

    private static long millis(Matcher time, int from)
    {
        String fraction = time.group(from + 3);
        long ms = Long.parseLong(fraction) * (fraction.length() == 1 ? 100 : fraction.length() == 2 ? 10 : 1);
        return ((Long.parseLong(time.group(from)) * 60 + Long.parseLong(time.group(from + 1))) * 60
                + Long.parseLong(time.group(from + 2))) * 1000 + ms;
    }

    /** The words on screen at this moment, or "". Pure. */
    static String at(List<Cue> cues, long ms)
    {
        StringBuilder shown = new StringBuilder();
        for (Cue cue : cues)
        {
            if (cue.start > ms)
            {
                break;
            }
            if (ms < cue.end)
            {
                if (shown.length() > 0)
                {
                    shown.append('\n');
                }
                shown.append(cue.words);
            }
        }
        return shown.toString();
    }

    private void run()
    {
        running = true;
        tick();
    }

    private void tick()
    {
        if (!running)
        {
            return;
        }
        String words = at(cues, position.getAsLong());
        if (!words.contentEquals(text.getText()))
        {
            text.setText(words);
        }
        main.postDelayed(this::tick, 200);
    }

    void stop()
    {
        running = false;
        main.removeCallbacksAndMessages(null);
        if (layer.getParent() instanceof ViewGroup)
        {
            ((ViewGroup) layer.getParent()).removeView(layer);
        }
    }
}
