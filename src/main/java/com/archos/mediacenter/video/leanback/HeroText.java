package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

/**
 * One hero, one text block (RULES §14d, owner 21 Nov 2026; `home-v3/tv/01`–`05`): the same layout on Home and every
 * Details page. The block is **anchored to the bottom** so the buttons never move whatever the text: buttons 56 px
 * above the card's foot, the two-line description 40 px above them, the facts line 16 px above that, an optional
 * title line ("Season 2 · Episode 8 · Title") above it, the logo 24 px above, and the next-episode label 22 px above
 * the logo. Text and buttons start 64 px in. Pages add their pieces in this order; only what sits in them differs.
 */
public final class HeroText
{
    /** At 1080p; dp here are half (the Shield's 1080p is 960 dp wide). */
    static final int LEFT_PX = 64;
    static final int BUTTONS_FROM_FOOT_PX = 56;
    static final int DESCRIPTION_ABOVE_BUTTONS_PX = 40;
    static final int FACTS_ABOVE_DESCRIPTION_PX = 16;
    static final int TITLE_LINE_ABOVE_FACTS_PX = 10;
    static final int LOGO_ABOVE_TEXT_PX = 24;
    /** R238: the logo's box, 172 px tall at 1080p, the same on both heroes. */
    public static final int TITLE_BOX_PX = 172;
    /** R238: the block is 55 % of the card's width; the description stops at half the card. */
    static final float COPY_SHARE = .55f;
    static final float DESCRIPTION_SHARE = .50f;

    public final LinearLayout copy;
    private final Context context;
    private View label;
    private View logo;

    public HeroText(Context context, FrameLayout card)
    {
        this.context = context;
        copy = new LinearLayout(context);
        copy.setOrientation(LinearLayout.VERTICAL);
        copy.setTag("hero.text");
        copy.setClipChildren(false);
        copy.setPadding(px(LEFT_PX), px(36), px(48), px(BUTTONS_FROM_FOOT_PX));
        card.addView(copy, new FrameLayout.LayoutParams(-1, -1));
        // Everything below this spacer is pushed to the foot: the block grows upwards, the buttons stay put.
        copy.addView(new View(context), new LinearLayout.LayoutParams(1, 0, 1));
        copy.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener()
        {
            @Override
            public void onViewAttachedToWindow(View view)
            {
                view.getViewTreeObserver().addOnPreDrawListener(beforeEachPicture);
            }

            @Override
            public void onViewDetachedFromWindow(View view)
            {
                view.getViewTreeObserver().removeOnPreDrawListener(beforeEachPicture);
            }
        });
    }

    /**
     * R346: asked for only while the block is on screen. A window keeps whatever asks it, so a hero that had gone was
     * never let go of.
     */
    private final ViewTreeObserver.OnPreDrawListener beforeEachPicture = this::placeLabel;

    /**
     * P20 (RULES §14d): the label sits 22 px above the logo's visible top, not above its padded box. Checked before
     * each frame (the logo arrives late); when the gap changes the frame is skipped and laid out again.
     */
    private boolean placeLabel()
    {
        if (label == null || label.getVisibility() != View.VISIBLE || !(logo instanceof android.widget.TextView))
            return true;
        int inset = OfficialTitleArtwork.visibleTop((android.widget.TextView)logo);
        int margin = labelMargin(px(22), inset);
        LinearLayout.LayoutParams size = (LinearLayout.LayoutParams)label.getLayoutParams();
        if (size.bottomMargin == margin)
            return true;
        size.bottomMargin = margin;
        label.setLayoutParams(size);
        return false;
    }

    /** The label's bottom margin so its foot sits `gap` above the logo's visible top, `inset` into the logo's box. */
    static int labelMargin(int gap, int inset)
    {
        return gap - inset;
    }

    /**
     * R238 (owner, 18 Dec): one hero in fact, not only on paper. Home's sizes for both pages: the name in bold,
     * 30 down to 18 on two lines at most, at the foot of its box.
     */
    public static void styleTitle(android.widget.TextView title)
    {
        title.setTextSize(30);
        title.setTypeface(null, android.graphics.Typeface.BOLD);
        title.setMaxLines(2);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        title.setIncludeFontPadding(false);
        title.setGravity(android.view.Gravity.BOTTOM | android.view.Gravity.START);
        androidx.core.widget.TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(
            title, 18, 30, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
    }

    /** R238: the two-line description in Home's size, light, with Home's line spacing and shade. */
    public static void styleDescription(android.widget.TextView description)
    {
        Context c = description.getContext();
        description.setTextSize(16);
        description.setMaxLines(2);
        description.setIncludeFontPadding(false);
        description.setEllipsize(android.text.TextUtils.TruncateAt.END);
        description.setLineSpacing(PreviewDialog.dp(c, 2), 1);
        description.setTypeface(android.graphics.Typeface.create("sans-serif-light", android.graphics.Typeface.NORMAL));
        description.setShadowLayer(SharedMetadata.heroShadow(c), 0, PreviewDialog.dp(c, 1), 0xCC000000);
    }

    /** R238: the block's and the description's widths for a card this wide, the same on both heroes. */
    public static void fit(View copy, View description, int cardWidth)
    {
        copy.getLayoutParams().width = Math.round(cardWidth * COPY_SHARE);
        if (description != null)
            description.getLayoutParams().width = Math.round(cardWidth * DESCRIPTION_SHARE) - copy.getPaddingLeft();
    }

    private int px(int px1080)
    {
        return Math.round(px1080 / 2f * context.getResources().getDisplayMetrics().density);
    }

    /** The next-episode label, 22 px above the logo (RULES §14d). */
    public void label(View label, int heightPx)
    {
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-2, heightPx);
        size.bottomMargin = px(22);
        copy.addView(label, size);
        this.label = label;
    }

    /** The logo, or the name when there is no logo, inside its box. */
    public void logo(View logo, int widthPx, int heightPx)
    {
        copy.addView(logo, new LinearLayout.LayoutParams(widthPx, heightPx));
        this.logo = logo;
    }

    /** The optional title line ("Season 2 · Episode 8 · Title"), 24 px under the logo. */
    public void titleLine(View line)
    {
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, -2);
        size.topMargin = px(LOGO_ABOVE_TEXT_PX);
        copy.addView(line, size);
    }

    /** The facts line (Age rating · Year · Length · Genres); 24 px under the logo when there is no title line. */
    public void facts(View facts, boolean afterTitleLine)
    {
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, -2);
        size.topMargin = px(afterTitleLine ? TITLE_LINE_ABOVE_FACTS_PX : LOGO_ABOVE_TEXT_PX);
        copy.addView(facts, size);
    }

    /** Anything that belongs with the facts (badges, pills), directly under them. */
    public void withFacts(View extra)
    {
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, -2);
        size.topMargin = px(8);
        copy.addView(extra, size);
    }

    /** The two-line description, 16 px under the facts. */
    public void description(View description, int widthPx)
    {
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(widthPx, -2);
        size.topMargin = px(FACTS_ABOVE_DESCRIPTION_PX);
        copy.addView(description, size);
    }

    /** Something shown above the buttons only now and then (e.g. Match Metadata). */
    public void beforeButtons(View extra, int heightPx)
    {
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-2, heightPx);
        size.topMargin = px(16);
        copy.addView(extra, size);
    }

    /** The buttons, 40 px under the description and 56 px above the foot. */
    public void buttons(View buttons, int heightPx)
    {
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, heightPx);
        size.topMargin = px(DESCRIPTION_ABOVE_BUTTONS_PX);
        copy.addView(buttons, size);
    }
}
