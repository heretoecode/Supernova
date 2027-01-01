package com.archos.mediacenter.video.leanback.settings;

import android.app.Dialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.data.BackgroundWork;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.ProgressBadge;
import com.archos.mediacenter.video.leanback.SharedThreePanel;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.player.SubtitleFont;
import com.archos.mediacenter.video.player.SubtitleManager;
import com.archos.mediacenter.video.player.SubtitleStyleControls;
import com.squareup.picasso.NetworkPolicy;
import com.squareup.picasso.Picasso;

/**
 * #367, F19 (`finer-settings-v1/tv/11`): the subtitle style full screen over a film of the library, as large and as
 * high as it will be in the player. Text size and position change here too; As in HDR shows Gentler in HDR. Back
 * returns to its row.
 */
final class SubtitlePreview
{
    interface Changed
    {
        void to(String key, int value);
    }

    static final String PAGE = "settings.subtitle.preview.page";
    static final String LINE = "settings.subtitle.preview.line";

    /** Roboto's line is this much taller than its letters' size, and the engine measures the line. */
    private static final float LINE_TO_SIZE = 1.17f;
    private static final float REFERENCE_LINES = 720;
    private static final float FULL_HD = 1080;

    private final Context context;
    private final SubtitleManager style;
    private final SharedPreferences prefs;
    private final Changed changed;
    private final TextView line;
    private final FrameLayout.LayoutParams at = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER);
    private boolean hdr;

    private SubtitlePreview(Context context, SubtitleManager style, Changed changed)
    {
        this.context = context;
        this.style = style;
        this.changed = changed;
        prefs = PreferenceManager.getDefaultSharedPreferences(context);
        line = new TextView(context);
    }

    static Dialog show(Context context, SubtitleManager style, Changed changed)
    {
        return new SubtitlePreview(context, style, changed).open();
    }

    private Dialog open()
    {
        FrameLayout page = new FrameLayout(context);
        page.setTag(PAGE);
        page.setBackground(dusk());
        page.addView(still(), new FrameLayout.LayoutParams(-1, -1));
        line.setTag(LINE);
        line.setText("I didn’t think you’d come back.");
        line.setGravity(Gravity.CENTER);
        line.setIncludeFontPadding(false);
        line.setTypeface(SubtitleFont.USUAL);
        page.addView(line, at);
        FrameLayout.LayoutParams corner = new FrameLayout.LayoutParams(px(620), -2);
        corner.setMargins(px(52), px(52), 0, 0);
        LinearLayout panel = panel();
        page.addView(panel, corner);
        Dialog dialog = PreviewDialog.create(context, "subtitle preview");
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(page);
        Window window = dialog.getWindow();
        window.setBackgroundDrawable(new ColorDrawable(Color.BLACK));
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
        draw();
        readFont();
        dialog.show();
        panel.getChildAt(1).requestFocus();
        return dialog;
    }

    private LinearLayout panel()
    {
        LinearLayout panel = new LinearLayout(context);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(SupernovaStyle.glass(context));
        panel.setPadding(px(14), px(14), px(14), px(18));
        TextView heading = SharedThreePanel.text(context, "Preview", 14);
        heading.setTypeface(SupernovaStyle.LABEL);
        heading.setPadding(px(18), px(8), px(18), px(8));
        panel.addView(heading);
        row(panel, "size", "letter-t", "Text size", "",
            direction -> change("size", SubtitleStyleControls.step(SubtitleStyleControls.SIZES, get("size"), direction)),
            () -> SubtitlePresets.sizeName(get("size")));
        row(panel, "position", "arrow-up", "Vertical position", "",
            direction -> change("position", get("position") + direction * SubtitleStyleControls.POSITION_STEP),
            () -> SubtitleStyleControls.positionName(get("position")));
        row(panel, "hdr", "sparkle", "As in HDR", "See how Gentler in HDR looks", direction -> {
            hdr = !hdr;
            draw();
        }, null);
        TextView note = SharedThreePanel.text(context, "Left and Right change the setting; Back returns to Settings",
                                              11);
        note.setTextColor(SupernovaStyle.TEXT_SECONDARY);
        note.setPadding(px(18), px(12), px(18), px(4));
        panel.addView(note);
        return panel;
    }

    private void row(LinearLayout panel, String key, String icon, String name, String detail,
                     java.util.function.IntConsumer step, StyleRow.Name value)
    {
        StyleRow[] made = new StyleRow[1];
        made[0] = new StyleRow(context, icon, name, detail, direction -> {
            step.accept(direction);
            made[0].paint();
        }, value, () -> hdr);
        made[0].setTag("settings.subtitle.preview." + key);
        made[0].setMinimumHeight(px(66));
        made[0].paint();
        panel.addView(made[0], new LinearLayout.LayoutParams(-1, -2));
    }

    private int get(String key)
    {
        return SubtitleStyleControls.get(style, key);
    }

    private void change(String key, int value)
    {
        changed.to(key, value);
        draw();
    }

    /** The line as the player's engine will draw it: its size and height are shares of the screen's. */
    private void draw()
    {
        boolean gentle = hdr && prefs.getBoolean(SubtitleManager.KEY_GENTLE, true);
        int height = context.getResources().getDisplayMetrics().heightPixels;
        float size = style.getFontSizePt() * height / REFERENCE_LINES / LINE_TO_SIZE;
        line.setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
        line.setTextColor(gentle ? SubtitleManager.gentle(get("colour")) : get("colour"));
        boolean outline = get("outline") != 0;
        float edge = height / FULL_HD * (outline ? 4 : 3);
        float soft = gentle ? edge * 2 : edge;
        line.setShadowLayer(soft, outline ? 0 : edge / 2, outline ? 0 : edge / 2, Color.BLACK);
        if (get("background") != 0)
        {
            line.setBackgroundColor(Color.argb(Math.max(0, Math.min(255, get("opacity"))), 0, 0, 0));
        }
        else
        {
            line.setBackground(null);
        }
        at.bottomMargin = style.pixelsUp(height);
        line.setLayoutParams(at);
    }

    private void readFont()
    {
        Context app = context.getApplicationContext();
        BackgroundWork.run(() -> {
            Typeface font = SubtitleFont.chosen(app);
            line.post(() -> line.setTypeface(font));
        });
    }

    /** A film of the library, where its picture is already on this device. */
    private ImageView still()
    {
        ImageView still = new ImageView(context);
        still.setScaleType(ImageView.ScaleType.CENTER_CROP);
        PreviewLibraryLoader.Snapshot library = PreviewLibraryLoader.cached;
        if (library == null)
        {
            return still;
        }
        for (PreviewLibraryLoader.Entry film : library.movies)
        {
            Uri picture = film.media instanceof Video ? ((Video) film.media).getPreviewBackdrop() : null;
            if (picture != null)
            {
                Picasso.get().load(picture).networkPolicy(NetworkPolicy.OFFLINE).resize(1920, 1080).centerCrop()
                    .onlyScaleDown().noFade().into(still);
                break;
            }
        }
        return still;
    }

    private GradientDrawable dusk()
    {
        GradientDrawable dusk = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                                                     new int[] {0xFF3B5A6B, 0xFF32475C, 0xFF0A0F16, 0xFF000000});
        dusk.setGradientType(GradientDrawable.RADIAL_GRADIENT);
        dusk.setGradientCenter(.6f, .4f);
        dusk.setGradientRadius(context.getResources().getDisplayMetrics().widthPixels * .6f);
        return dusk;
    }

    private int px(int at1080)
    {
        return ProgressBadge.px(context, at1080);
    }
}
