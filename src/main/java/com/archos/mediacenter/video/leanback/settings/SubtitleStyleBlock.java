package com.archos.mediacenter.video.leanback.settings;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.preference.PreferenceManager;
import com.archos.mediacenter.video.data.BackgroundWork;
import com.archos.mediacenter.video.leanback.PreviewNotice;
import com.archos.mediacenter.video.leanback.SharedThreePanel;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.player.SubtitleFont;
import com.archos.mediacenter.video.player.SubtitleManager;
import com.archos.mediacenter.video.player.SubtitleStyleControls;
import com.archos.mediacenter.video.utils.VideoPreferencesCommon;
import java.util.ArrayList;
import java.util.List;

/**
 * Settings › Audio & Subtitles › Style (mock-up settings/08–09): a live sample line and the subtitle style
 * controls the player's Playback Settings has (size, colour, vertical position, outline, background, opacity).
 * Left and Right change a value; OK steps forward. Saved exactly as the player saves them.
 */
final class SubtitleStyleBlock extends LinearLayout
{
    private final SubtitleManager style;
    private final SharedPreferences prefs;
    private final TextView sample;
    private final FrameLayout.LayoutParams sampleSize;
    private final FrameLayout stage;
    private final List<Runnable> bindings = new ArrayList<>();
    /** The sample is in the font chosen above it, and follows it. */
    private final SharedPreferences.OnSharedPreferenceChangeListener fontChanged = (saved, key) -> {
        if (VideoPreferencesCommon.KEY_SUBTITLE_DEFAULT_FONT.equals(key)
            || VideoPreferencesCommon.KEY_SUBTITLE_FONTS_FOLDER.equals(key))
        {
            readFont();
        }
    };

    SubtitleStyleBlock(Context context)
    {
        super(context);
        setOrientation(VERTICAL);
        prefs = PreferenceManager.getDefaultSharedPreferences(context);
        if (SubtitleStyleControls.playerActive()) {
            style = null;
            sample = null;
            sampleSize = null;
            stage = null;
            TextView note = SharedThreePanel.text(context,
                "A video is open. Change the subtitle style in its Playback Settings, where you can see it.", 14);
            note.setTextColor(SupernovaStyle.TEXT_SECONDARY);
            note.setPadding(dp(11), dp(8), dp(11), dp(12));
            addView(note);
            return;
        }
        style = SubtitleStyleControls.detached(context);
        stage = new FrameLayout(context);
        stage.setBackground(SupernovaStyle.rounded(context, 0xFF0B0D12, 10));
        sample = new TextView(context);
        sample.setText("This is how your subtitles look.");
        sample.setGravity(Gravity.CENTER);
        sample.setTag("settings.subtitle.sample");
        sample.setTypeface(SubtitleFont.USUAL);
        sampleSize = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        stage.addView(sample, sampleSize);
        LayoutParams stageSize = new LayoutParams(-1, dp(120));
        stageSize.bottomMargin = dp(8);
        addView(stage, stageSize);
        presets();
        action("preview", "eye", "Preview", "Your style, full screen, over a film", () ->
            SubtitlePreview.show(getContext(), style, this::stepped));
        // R130 (owner, 12 Dec; `settings-0158-25/tv/03`): the standard Settings row, each with its own icon, second
        // lines without full stops; Outline and Background are switches.
        stepper("size", "letter-t", "Text size", "Small, medium or large",
            d -> SubtitleStyleControls.step(SubtitleStyleControls.SIZES, get("size"), d),
            () -> SubtitlePresets.sizeName(get("size")));
        stepper("colour", "appearance", "Text colour", "White, yellow, cyan, green or pink",
            d -> SubtitleStyleControls.step(SubtitleStyleControls.COLOURS, get("colour"), d),
            () -> SubtitlePresets.colourName(get("colour")));
        stepper("position", "arrow-up", "Vertical position", "Right raises the subtitles, Left lowers them",
            d -> get("position") + d * SubtitleStyleControls.POSITION_STEP,
            () -> SubtitleStyleControls.positionName(get("position")));
        stepper("outline", "formatting", "Outline", "A dark edge round each letter", d -> 1 - get("outline"),
            null);
        stepper("background", "layers", "Background", "A dark box behind the words", d -> 1 - get("background"),
            null);
        stepper("opacity", "eye", "Background opacity", "How solid the box is",
            d -> SubtitleStyleControls.step(SubtitleStyleControls.OPACITY, get("opacity"), d),
            () -> SubtitleStyleControls.nameOf(SubtitleStyleControls.OPACITY, SubtitleStyleControls.OPACITY_NAMES,
                                               get("opacity"), "Custom"));
        action("save", "plus", "Save these as a preset", "Becomes My own; changing a row also switches to My own",
               this::save);
        refresh();
    }

    @Override
    protected void onAttachedToWindow()
    {
        super.onAttachedToWindow();
        prefs.registerOnSharedPreferenceChangeListener(fontChanged);
        readFont();
    }

    @Override
    protected void onDetachedFromWindow()
    {
        prefs.unregisterOnSharedPreferenceChangeListener(fontChanged);
        super.onDetachedFromWindow();
    }

    private void readFont()
    {
        if (sample == null)
            return;
        Context app = getContext().getApplicationContext();
        BackgroundWork.run(() -> {
            Typeface font = SubtitleFont.chosen(app);
            sample.post(() -> sample.setTypeface(font));
        });
    }

    private int get(String key)
    {
        return SubtitleStyleControls.get(style, key);
    }

    /** The full-screen preview changed a row (`finer-settings-v1/tv/11`). */
    private void stepped(String key, int value)
    {
        change(key, value);
    }

    private void change(String key, int value)
    {
        SharedPreferences.Editor editor = prefs.edit();
        SubtitleStyleControls.set(style, editor, key, value);
        editor.apply();
        SubtitlePresets.changed(prefs, style);
        refresh();
    }

    private void stepper(String key, String icon, String name, String detail, StyleRow.Next next, StyleRow.Name current)
    {
        StyleRow row = new StyleRow(getContext(), icon, name, detail, direction -> change(key, next.value(direction)),
                                    current, () -> get(key) != 0);
        row.setTag("settings.subtitle." + key);
        bindings.add(row::paint);
        addView(row, new LayoutParams(-1, -2));
    }

    /** #367 (`ideas-v1/tv/10`): the presets, in one row of chips; Left and Right move along them. */
    private void presets()
    {
        StyleChips chips = new StyleChips(getContext(), "layers", "Style", "A preset sets all the rows below at once",
                                          SubtitlePresets.LABELS);
        chips.setTag("settings.subtitle.style");
        bindings.add(() -> chips.show(SubtitlePresets.shown(prefs, style)));
        chips.onStep(direction -> {
            SubtitlePresets.use(prefs, style,
                                SubtitlePresets.next(prefs, SubtitlePresets.shown(prefs, style), direction));
            refresh();
        });
        addView(chips, new LayoutParams(-1, -2));
    }

    private void action(String key, String icon, String name, String detail, Runnable run)
    {
        StyleRow row = new StyleRow(getContext(), icon, name, detail, direction -> {
            if (direction == 0)
            {
                run.run();
            }
        }, () -> "preview".equals(key) ? "›" : "", null);
        row.setTag("settings.subtitle." + key);
        bindings.add(row::paint);
        addView(row, new LayoutParams(-1, -2));
    }

    private void save()
    {
        SubtitlePresets.save(prefs, style);
        refresh();
        PreviewNotice.show(getContext(), "Saved as My own", false);
    }

    /** The sample shows size, colour, position, outline and background as they will look. */
    private void refresh()
    {
        for (Runnable binding : bindings)
            binding.run();
        if (sample == null)
            return;
        int size = get("size");
        sample.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12 + size * 0.12f);
        sample.setTextColor(get("colour"));
        if (get("outline") != 0)
            sample.setShadowLayer(3f, 0f, 0f, Color.BLACK);
        else
            sample.setShadowLayer(0f, 0f, 0f, Color.TRANSPARENT);
        if (get("background") != 0) {
            GradientDrawable box = new GradientDrawable();
            box.setColor(Color.argb(Math.max(0, Math.min(255, get("opacity"))), 0, 0, 0));
            box.setCornerRadius(dp(3));
            sample.setBackground(box);
        } else {
            sample.setBackground(null);
        }
        sample.setPadding(dp(6), dp(2), dp(6), dp(2));
        int percent = Math.max(0, Math.min(90, get("position")));
        sampleSize.bottomMargin = Math.round(dp(120) * 0.8f * percent / 100f) + dp(6);
        sample.setLayoutParams(sampleSize);
    }

    private int dp(int value)
    {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
