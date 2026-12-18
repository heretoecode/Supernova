package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import androidx.appcompat.widget.AppCompatImageView;
import com.archos.mediacenter.video.diagnostics.ArtworkRequest;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.browser.adapters.object.*;
import com.squareup.picasso.Picasso;
import com.squareup.picasso.RequestCreator;
import java.util.*;

/** Fixed exposed-card composition from HOME §11. Neighbours are affordances, never focus peers. */
final class PreviewFeaturedCard extends FrameLayout {
    PreviewFeaturedCard(Context c, List<Entry> entries, int index, Runnable info, Runnable play) {
        this(c, entries, index, info, play, view -> info.run(), entry -> "Play");
    }

    /**
     * The Home hero, the same design as Details (page sheet HOME.md): logo artwork or the name, the metadata row, the
     * description on two lines (never the tagline), buttons fixed at the bottom left: Play (or "Resume S1 E5 · 16 min
     * left"), then More, which opens its menu beside the button.
     */
    private ImageView activeArt;
    private boolean activeBackdrop;

    PreviewFeaturedCard(Context c, List<Entry> entries, int index, Runnable info, Runnable play,
                        java.util.function.Consumer<View> more, java.util.function.Function<Entry, String> playLabel) {
        super(c);
        setClipChildren(false);
        setClipToPadding(false);
        setTag("semantic:home.featured");
        int current = entries.isEmpty() ? 0 : Math.floorMod(index, entries.size());
        Entry entry = entries.isEmpty() ? null : entries.get(current);
        for (int direction : new int[] {
            -1, 1
        })
            if (entries.size() > 1) {
                ImageView neighbour = art(c, entries.get(Math.floorMod(current + direction, entries.size())));
                neighbour.setAlpha(1f);
                neighbour.setTag(direction < 0 ? "semantic:featured.previous" : "semantic:featured.next");
                LayoutParams size = new LayoutParams(-1, -1);
                size.gravity = direction < 0 ? Gravity.LEFT : Gravity.RIGHT;
                addView(neighbour, size);
            }
        CinematicCard card = new CinematicCard(c);
        card.setTag("semantic:featured.active");
        rounded(card, c);
        card.setElevation(dp(8));
        addView(card, new LayoutParams(-1, -1, Gravity.CENTER));
        activeArt = art(c, entry);
        activeBackdrop = entry != null && entry.backdrop != null;
        card.addView(activeArt, new LayoutParams(-1, -1));
        card.addTextScrim(); // same readability shade as the Details hero

        // One hero, one text block (RULES §14d): the same anchored-to-the-foot layout as Details.
        HeroText block = new HeroText(c, card);
        block.copy.setTag("featured.copy");
        // The next-episode label above the logo (owner, 25 Nov; placement A), the same as on Details.
        TextView nextEpisode = NextEpisodeLabel.create(c);
        block.label(nextEpisode, dp(NextEpisodeLabel.LABEL_DP));
        TextView title = text(entry == null ? "" : PreviewPages.displayName(entry), 30);
        title.setTag("semantic:featured.title");
        // Cut-off titles (owner, 17 Dec 2026; 0.159.2 item 13): as on Details, a long title takes a second line and
        // comes down in size (30 to 18) before it would end in "…"; it was one line and cut short.
        title.setMaxLines(2);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        androidx.core.widget.TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
            title, 18, 30, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        title.setShadowLayer(dp(2), 0, dp(1), Color.BLACK);
        title.setTypeface(null, Typeface.BOLD);
        // Text and logo sit at the bottom of the title box, just above the metadata (0.155 notes #2).
        title.setGravity(Gravity.BOTTOM | Gravity.START);
        block.logo(title, -1, dp(86));
        boolean series = entry != null && (entry.media instanceof Tvshow || entry.media instanceof Episode);
        NextEpisodeLabel.bindCached(nextEpisode, title, dp(86), series ? entry.onlineId : 0);
        if (entry != null)
            OfficialTitleArtwork.bindStable(title, entry.media);
        else
            title.setForeground(new HomePlaceholder.Skeleton());
        TextView metadata = text("", 18);
        metadata.setMaxLines(2);
        metadata.setTag("semantic:featured.metadata");
        metadata.setPadding(0, dp(4), 0, dp(4));
        block.facts(metadata, false);
        LinearLayout badges = new LinearLayout(c);
        block.withFacts(badges);
        SharedMetadata.bindCard(metadata, badges,
            entry != null && entry.homeMetadata != null ? entry.homeMetadata : SharedMetadata.entry(c, entry, true),
            true);
        // Year · genre in Medium, pure white, with a firmer shadow (0.155 notes #1).
        metadata.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        metadata.setTextColor(Color.WHITE);
        metadata.setShadowLayer(dp(3), 0, dp(1), 0xF0000000);
        String plot = entry == null ? ""
            : entry.media instanceof Tvshow ? ((Tvshow) entry.media).getPlot()
            : entry.media instanceof Video ? ((Video) entry.media).getDescriptionBody()
                                            : "";
        if (plot == null)
            plot = "";
        TextView synopsis = text(plot, 16);
        // The description on two lines; no tagline anywhere (owner, 13 Nov 2026; RULES §14).
        synopsis.setMaxLines(2);
        synopsis.setLineSpacing(dp(2), 1);
        if (plot.trim().isEmpty())
            synopsis.setVisibility(GONE);
        synopsis.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        synopsis.setShadowLayer(SharedMetadata.heroShadow(c), 0, dp(1), 0xCC000000);
        synopsis.setTag("semantic:featured.synopsis");
        block.description(synopsis, -1);
        card.addTextPatch(title, metadata, synopsis);
        LinearLayout actions = new LinearLayout(c);
        actions.setClipChildren(false);
        block.buttons(actions, dp(44));
        // One button, More (owner, 19 Nov; HOME.md): its menu holds Details, Playback and This Title.
        TextView[] holder = {null};
        holder[0] = action("More", () -> more.accept(holder[0]));
        PreviewIcon.apply(holder[0], "more", 18);
        // The tag shared since 0.157 (Down-then-Up and the Details glide).
        holder[0].setTag("hero:info");
        actions.addView(holder[0], new LinearLayout.LayoutParams(-2, -1));
    }

    @Override
    protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w);
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            LayoutParams p = (LayoutParams) child.getLayoutParams();
            boolean active = "semantic:featured.active".equals(child.getTag());
            // RULES §14d: the card is the whole hero, 1816 × 820 at x 52; the next and previous artwork wait just
            // past its edges (loaded first, so a change never shows an empty frame).
            p.width = width;
            p.height = -1;
            p.gravity = (active ? Gravity.CENTER : p.gravity | Gravity.CENTER_VERTICAL);
            float gap = dp(12);
            if (!active)
                child.setTranslationX(
                    (p.gravity & Gravity.HORIZONTAL_GRAVITY_MASK) == Gravity.LEFT ? -width - gap : width + gap);
        }
        View active = findViewWithTag("semantic:featured.active");
        if (active instanceof ViewGroup) {
            View copy = active.findViewWithTag("featured.copy");
            copy.getLayoutParams().width = Math.round(width * .55f);
            // The synopsis stays in the left half of the card, clear of the brightest part of most artwork.
            View synopsis = active.findViewWithTag("semantic:featured.synopsis");
            if (synopsis != null)
                synopsis.getLayoutParams().width = Math.round(width * .50f) - copy.getPaddingLeft();
        }
        super.onMeasure(w, h);
    }

    private ImageView art(Context c, Entry e) {
        Uri uri = e == null ? null : e.backdrop != null ? e.backdrop : e.media.getPosterUri();
        boolean backdrop = e != null && e.backdrop != null;
        ImageView image = new AppCompatImageView(c) {
            private boolean detached;
            @Override
            protected void onAttachedToWindow() {
                super.onAttachedToWindow();
                if (detached && getDrawable() == null && uri != null)
                    loadArtwork(this, uri, backdrop);
                detached = false;
            }
            @Override
            protected void onDetachedFromWindow() {
                detached = true;
                super.onDetachedFromWindow();
            }
            private final Path mask = new Path();
            @Override
            protected void onDraw(Canvas canvas) {
                int saved = canvas.save();
                mask.reset();
                mask.addRoundRect(new RectF(0, 0, getWidth(), getHeight()), dp(12), dp(12),
                    Path.Direction.CW);
                canvas.clipPath(mask);
                super.onDraw(canvas);
                canvas.restoreToCount(saved);
            }
        };
        image.setScaleType(backdrop ? ImageView.ScaleType.CENTER_CROP : ImageView.ScaleType.FIT_CENTER);
        rounded(image, c);
        if (uri != null)
            loadArtwork(image, uri, backdrop);
        return image;
    }

    /**
     * R39 (owner, 10 Dec): hero artwork decoded at the hero's own size (1816 x 820 at 1080p), not 1920 x 1080, and the
     * same request everywhere (warm-up, window, card) so all three share one entry in the capped artwork cache.
     */
    static RequestCreator heroArtwork(Context context, Uri uri, boolean backdrop) {
        RequestCreator request = Picasso.get().load(uri).resize(TvLayout.heroWidth(context),
                                                                TvLayout.heroHeight(context));
        if (backdrop)
            request.centerCrop();
        else
            request.centerInside();
        return request;
    }

    private void loadArtwork(ImageView image, Uri uri, boolean backdrop) {
        RequestCreator request = heroArtwork(getContext(), uri, backdrop).noFade();
        ArtworkRequest.load(
            image, uri, 0, "home.featured", backdrop ? "backdrop" : "poster", request, true);
    }

    void resetMotion() {
        resetMotion(this);
    }

    private void resetMotion(View view) {
        view.animate().cancel();
        view.setTranslationX(0);
        view.setTranslationY(0);
        if (view instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++)
                resetMotion(((ViewGroup) view).getChildAt(i));
        requestLayout();
    }

    /** P102: the backdrop the hero is showing now, for Details' first frame; null for a poster or nothing yet. */
    android.graphics.drawable.Drawable shownBackdrop() {
        return activeBackdrop ? activeArt.getDrawable() : null;
    }

    /** R39: a card leaving the hero's window lets go of its pictures, not only its requests. */
    void releaseArtwork() {
        resetMotion();
        cancel(this);
        drop(this);
    }

    private void drop(View v) {
        if (v instanceof ImageView)
            ((ImageView) v).setImageDrawable(null);
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++)
                drop(((ViewGroup) v).getChildAt(i));
    }

    private void rounded(View v, Context c) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xff1b1d22);
        bg.setCornerRadius(dp(12));
        v.setBackground(bg);
        v.setClipToOutline(true);
    }

    private TextView text(String value, int size) {
        TextView t = new TextView(getContext());
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        t.setIncludeFontPadding(false);
        t.setShadowLayer(dp(3), 0, dp(1), Color.BLACK);
        t.setEllipsize(TextUtils.TruncateAt.END);
        return t;
    }

    private TextView action(String label, Runnable run) {
        TextView button = TvButton.create(getContext(), label, run, false);
        // R177 + R178: the hero's More rests as a thin white outline, in the one 66 px small-box shape.
        SupernovaStyle.applyArtworkButton(button);
        return button;
    }

    @Override
    protected void onDetachedFromWindow() {
        cancel(this);
        super.onDetachedFromWindow();
    }

    private void cancel(View v) {
        if (v instanceof ImageView)
            ArtworkRequest.cancel((ImageView) v);
        if (v instanceof ViewGroup)
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++)
                cancel(((ViewGroup) v).getChildAt(i));
    }

    private int dp(int n) {
        return PreviewDialog.dp(getContext(), n);
    }
}
