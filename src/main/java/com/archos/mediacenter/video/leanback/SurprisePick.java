package com.archos.mediacenter.video.leanback;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Typeface;
import android.net.Uri;
import android.text.SpannableStringBuilder;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.archos.mediacenter.video.browser.adapters.object.Tvshow;
import com.archos.mediacenter.video.browser.adapters.object.Video;
import com.archos.mediacenter.video.data.BackgroundWork;
import com.archos.mediacenter.video.diagnostics.ArtworkRequest;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.presenter.ArtworkRecovery;
import com.archos.mediacenter.video.leanback.presenter.CardPosters;
import com.squareup.picasso.Picasso;

import java.util.Random;
import java.util.function.Consumer;

/** The title Surprise me came up with (#371; `ai-picks-v1/tv/02`): Play it, ask for Another, or read its Details. */
final class SurprisePick
{
    /** At 1080p: a 1200 px window, a poster of 420 × 630 px and 32 px round them. */
    private static final int WIDTH_DP = 600;
    private static final int POSTER_WIDTH_DP = 210;
    private static final int POSTER_HEIGHT_DP = 315;
    private static final int CORNER_DP = 8;
    private static final int ROUND_DP = 16;
    private static final float DIM = .55f;
    private static final int PLOT_LINES = 5;

    private final Context context;
    private final SurpriseMe wishes;
    private final Dialog dialog;
    private final ImageView poster;
    private final TextView title;
    private final TextView facts;
    private final TextView plot;
    private final TextView why;
    private final TextView another;
    private final TextView foot;
    private final String page;
    private Entry entry;

    private SurprisePick(Context context, SurpriseMe wishes, String page, Consumer<Entry> play,
                         Consumer<Entry> details)
    {
        this.context = context;
        this.wishes = wishes;
        this.page = page;
        dialog = PreviewDialog.create(context, "surprise.pick");
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout window = new LinearLayout(context);
        window.setTag("surprise.window");
        window.setBackground(SupernovaStyle.glass(context));
        int round = dp(ROUND_DP);
        window.setPadding(round, round, round, round);
        FrameLayout picture = new FrameLayout(context);
        int corner = dp(CORNER_DP);
        picture.setOutlineProvider(new ViewOutlineProvider()
        {
            @Override
            public void getOutline(View view, Outline outline)
            {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), corner);
            }
        });
        picture.setClipToOutline(true);
        poster = new androidx.appcompat.widget.AppCompatImageView(context);
        poster.setTag("surprise.poster");
        poster.setScaleType(ImageView.ScaleType.FIT_CENTER);
        picture.addView(poster, new FrameLayout.LayoutParams(-1, -1));
        picture.setForeground(new ArtworkEdge(context, CORNER_DP, false));
        window.addView(picture, new LinearLayout.LayoutParams(dp(POSTER_WIDTH_DP), dp(POSTER_HEIGHT_DP)));
        LinearLayout words = new LinearLayout(context);
        words.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams beside = new LinearLayout.LayoutParams(0, -2, 1);
        beside.leftMargin = dp(18);
        beside.topMargin = dp(4);
        window.addView(words, beside);
        text(words, "surprise.lead", 12, SupernovaStyle.TEXT_SECONDARY, 0).setText("Tonight, how about…");
        title = text(words, "surprise.title", 27, Color.WHITE, 3);
        title.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        facts = text(words, "surprise.facts", 13, Color.WHITE, 7);
        facts.setMaxLines(2);
        plot = text(words, "surprise.plot", 13, SupernovaStyle.TEXT, 10);
        plot.setLineSpacing(dp(3), 1);
        plot.setMaxLines(PLOT_LINES);
        plot.setEllipsize(TextUtils.TruncateAt.END);
        why = text(words, "surprise.why", 11, SupernovaStyle.TEXT_SECONDARY, 10);
        LinearLayout buttons = new LinearLayout(context);
        buttons.setClipChildren(false);
        LinearLayout.LayoutParams under = new LinearLayout.LayoutParams(-1, -2);
        under.topMargin = dp(14);
        words.addView(buttons, under);
        words.setClipChildren(false);
        button(buttons, "surprise.play", "Play", "play", () -> leave(play));
        another = button(buttons, "surprise.another", "Another", "refresh", this::another);
        button(buttons, "surprise.details", "Details", "info", () -> leave(details));
        foot = text(words, "surprise.foot", 11, SupernovaStyle.TEXT_SECONDARY, 10);
        dialog.setContentView(window);
    }

    static Dialog show(Context context, SurpriseMe wishes, Entry first, String page, Consumer<Entry> play,
                       Consumer<Entry> details)
    {
        SurprisePick made = new SurprisePick(context, wishes, page, play, details);
        made.bind(first);
        made.open();
        return made.dialog;
    }

    private void open()
    {
        dialog.show();
        Window window = dialog.getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.setDimAmount(DIM);
        WindowManager.LayoutParams at = window.getAttributes();
        at.gravity = Gravity.CENTER;
        at.width = dp(WIDTH_DP);
        at.height = WindowManager.LayoutParams.WRAP_CONTENT;
        window.setAttributes(at);
        dialog.findViewById(android.R.id.content).findViewWithTag("surprise.play").requestFocus();
    }

    private void bind(Entry next)
    {
        entry = next;
        long now = System.currentTimeMillis();
        title.setText(PreviewPages.displayName(next));
        facts(SharedMetadata.known(context, next));
        Context app = context.getApplicationContext();
        BackgroundWork.read(() -> SharedMetadata.entry(app, next, true), found -> {
            if (entry == next)
            {
                facts(found);
            }
        });
        String told = next.media instanceof Tvshow ? ((Tvshow) next.media).getPlot()
            : next.media instanceof Video ? ((Video) next.media).getDescriptionBody() : "";
        told = HideSpoilers.description(context, next.media, told);
        plot.setText(told);
        plot.setVisibility(told == null || told.trim().isEmpty() ? View.GONE : View.VISIBLE);
        why.setText(wishes.why(next, now));
        why.setVisibility(why.length() == 0 ? View.GONE : View.VISIBLE);
        boolean more = !wishes.fitting(now).isEmpty();
        another.setVisibility(more ? View.VISIBLE : View.GONE);
        foot.setText((more ? "Another never repeats a title this evening" : "Nothing else that fits this evening")
                         + ". Back returns to " + page + ".");
        picture(next.media.getPosterUri());
    }

    /** "12 2021 · 1 h 48 min · Drama, Mystery · ★ 7.6". */
    private void facts(SharedMetadata.Facts found)
    {
        SharedMetadata.Facts card = SharedMetadata.cardFacts(found, true);
        if (!LibraryChoices.ageRatings(context))
        {
            card.certificate = "";
        }
        SpannableStringBuilder line = new SpannableStringBuilder(SharedMetadata.primary(card));
        String stars = TonightRows.stars(context, entry);
        if (!stars.isEmpty())
        {
            line.append(line.length() == 0 ? "" : " · ").append(stars);
        }
        facts.setText(line);
    }

    private void picture(Uri from)
    {
        Uri uri = ArtworkRecovery.resolve(from);
        if (uri == null)
        {
            ArtworkRequest.cancel(poster);
            poster.setImageDrawable(PreviewIcon.of("video"));
            return;
        }
        int width = dp(POSTER_WIDTH_DP);
        int height = dp(POSTER_HEIGHT_DP);
        ArtworkRequest.load(poster, uri, 0, "surprise", "poster",
                            Picasso.get().load(CardPosters.request(uri, width, height)).resize(width, height)
                                .centerInside());
    }

    private void another()
    {
        Entry next = wishes.pick(System.currentTimeMillis(), new Random());
        if (next == null)
        {
            return;
        }
        bind(next);
        if (another.getVisibility() != View.VISIBLE)
        {
            ((View) another.getParent()).findViewWithTag("surprise.play").requestFocus();
        }
    }

    private void leave(Consumer<Entry> with)
    {
        dialog.dismiss();
        with.accept(entry);
    }

    private TextView text(LinearLayout into, String tag, float size, int colour, int above)
    {
        TextView text = new TextView(context);
        text.setTag(tag);
        text.setTextSize(size);
        text.setTextColor(colour);
        LinearLayout.LayoutParams at = new LinearLayout.LayoutParams(-1, -2);
        at.topMargin = dp(above);
        into.addView(text, at);
        return text;
    }

    private TextView button(LinearLayout into, String tag, String name, String icon, Runnable pressed)
    {
        TextView button = new TextView(context);
        button.setTag(tag);
        button.setText(name);
        button.setTextSize(14);
        button.setSingleLine(true);
        button.setGravity(Gravity.CENTER);
        button.setFocusable(true);
        button.setFocusableInTouchMode(true);
        SupernovaStyle.applyButton(button, SupernovaStyle.Surface.PANEL);
        int side = dp(SupernovaStyle.SMALL_BOX_SIDE_DP);
        button.setPadding(side, 0, side, 0);
        PreviewIcon.apply(button, icon, 14);
        button.setOnClickListener(view -> pressed.run());
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-2, dp(SupernovaStyle.SMALL_BOX_HEIGHT_DP));
        size.leftMargin = into.getChildCount() == 0 ? 0 : dp(8);
        into.addView(button, size);
        return button;
    }

    private int dp(float value)
    {
        return SupernovaStyle.dp(context, value);
    }
}
