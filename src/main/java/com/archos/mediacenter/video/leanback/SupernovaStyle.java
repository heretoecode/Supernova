package com.archos.mediacenter.video.leanback;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.TextUtils;
import android.view.Gravity;
import android.text.SpannableStringBuilder;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.TypefaceSpan;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * The single source of truth for buttons, glass panels, row focus, tiles and menus
 * (docs/design/BUTTONS_GLASS_AND_MENUS_APPROVED_2026-11-02.md, approved by the owner on 2 Nov 2026).
 *
 * <p>Every screen takes these looks from here. No other class may define its own button fill, focus
 * outline, panel surface or menu styling; {@code SupernovaStyleConformanceTest} fails the build if one does.
 *
 * <p>Sizes are in dp. On a 1080p Shield (xhdpi, density 2) 1dp = 2px, so the spec's 1080p pixel values
 * are halved here (e.g. 3px focus outline = 1.5dp).
 */
public final class SupernovaStyle {
    private SupernovaStyle() {
    }

    // ---- tokens --------------------------------------------------------------------------------
    /** Glass: charcoal #16181C at 99% for every pop-up, menu and side panel (owner, 19 Nov 2026; RULES §11). */
    public static final int GLASS = 0xFC16181C;
    public static final int GLASS_EDGE = 0x38FFFFFF;
    /** P26 / RULES §11 (owner, 19 Nov): every pop-up, menu and side panel has a white outline at 70 %. */
    public static final int PANEL_EDGE = 0xB3FFFFFF;

    /** RULES §11: the panel outline is about 1.5 px at 1080p, never thinner than 1 px. */
    public static int panelEdgeWidth(android.content.Context c) {
        return Math.max(1, Math.round(1.5f * c.getResources().getDisplayMetrics().widthPixels / 1920f));
    }
    /** Resting button: black at 72%. */
    public static final int BUTTON_REST = 0xB8000000;
    /** Resting surface for buttons inside a panel: a lighter charcoal step so they show on the charcoal glass. */
    public static final int PANEL_REST = 0xFF2A2D33;
    public static final int DESTRUCTIVE = 0xFFFFA5A5;
    public static final int DESTRUCTIVE_ON_FOCUS = 0xFFB3261E;
    /** Faint fill marking the chosen row in a list whose focus travels separately. */
    public static final int ROW_SELECTED = 0x26FFFFFF;
    public static final int FOCUS_FILL = 0xFFF4F6FB;
    public static final int FOCUS_TEXT = 0xFF0B0D12;
    public static final int TEXT = Color.WHITE;
    public static final int TEXT_SECONDARY = 0xFFC9D3E6;
    /**
     * #325: under a heading whose first row can be selected; with the letters' own foot, they end about 19 px above
     * that row's focus box at 1080p. A heading over plain figures or pictures keeps its 26 px.
     */
    public static final int HEADING_OVER_ROW_DP = 5;
    /** #322: the same ink as the title; the smaller, thinner letters read as about three quarters of it. */
    public static final int TEXT_SECONDARY_ON_FOCUS = FOCUS_TEXT;
    /** #322: the empty part of a bar on the focused row, ink at 20 %; the used part is full ink. */
    public static final int BAR_EMPTY_ON_FOCUS = 0x330B0D12;
    /** Group headings and their lines: soft grey (0.154; was light blue). */
    public static final int HEADING = 0xFFB7BFCC;
    public static final int HEADING_LINE = 0x38FFFFFF;
    public static final int DISABLED_ALPHA = 102; // 40%

    /** Button and tile labels: Medium weight (Light strokes read as grey on a TV). */
    public static final Typeface LABEL = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    public static final float RADIUS_DP = 12f;
    /**
     * One shape for every small box (RULES §3, owner 18 Nov 2026; corners B): buttons, pills, chips and the focus
     * and open boxes in tabs and the top bar are 66 px high on a row (owner, 14 Dec, R178; was 52: the word now has
     * 22 px above, below and at the sides) with 20 px corners and about 22 px side padding (at 1080p). Rows, cards
     * and heroes keep their own corners.
     */
    public static final float SMALL_BOX_RADIUS_DP = 10f;
    public static final float SMALL_BOX_HEIGHT_DP = 33f;
    public static final float SMALL_BOX_SIDE_DP = 11f;
    public static final float PANEL_RADIUS_DP = 13f;
    public static final float ROW_FOCUS_STROKE_DP = 1.5f;
    /** Breathing room between a row's focus outline and its icon/text. */
    public static final float ROW_INSET_DP = 8f;
    /** Menu width = longest item + this much each side inside the focus outline. */
    public static final float MENU_ITEM_SPACE_DP = 12f;
    public static final float MENU_MIN_WIDTH_DP = 180f; // 360px at 1080p
    public static final float MENU_MAX_SCREEN_FRACTION = .40f;

    /** Which resting surface a button sits on. */
    public enum Surface {
        /** Small buttons on a page (HUD, toolbars, hero, details): black at rest. */
        STANDARD,
        /** Buttons inside a glass panel (e.g. panel tabs): a lighter charcoal at rest. */
        PANEL,
        /** Large boxed choices (e.g. the Settings grid): charcoal glass at rest. */
        TILE,
        /** Player HUD buttons over the picture (approved 0.156): charcoal glass with a faint edge, button corners. */
        HUD
    }

    public static int dp(Context c, float value) {
        return Math.round(value * c.getResources().getDisplayMetrics().density);
    }

    // ---- buttons and tiles ---------------------------------------------------------------------

    /** R177 (owner, 14 Dec; RULES §12): a hero button at rest is a thin white outline at 70%, nothing filled. */
    public static final int ON_ARTWORK_OUTLINE = 0xB3FFFFFF;

    /**
     * A button on artwork (Home More; Details Play / Resume, streaming, More): R177, at rest a thin white outline at
     * 70% with no fill, focused the white box; R178, the one small-box shape: 66 px tall, 22 px at the sides, 20 px
     * corners (they were about 87 px).
     */
    public static void applyArtworkButton(View view) {
        Context c = view.getContext();
        float radius = dp(c, SMALL_BOX_RADIUS_DP);
        StateListDrawable states = new ButtonStates();
        Drawable focused = new Box(FOCUS_FILL, 0, 0, radius, 0);
        // R205 (owner, 17 Dec; RULES §2): while the button's menu is open its window has lost focus, and the button
        // goes back to its resting outline, as the long-press does; the white box only in a window with focus.
        states.addState(new int[] {android.R.attr.state_focused, android.R.attr.state_window_focused}, focused);
        states.addState(new int[] {android.R.attr.state_pressed}, focused);
        states.addState(new int[] {-android.R.attr.state_enabled},
                        new Box(0, withAlpha(ON_ARTWORK_OUTLINE, DISABLED_ALPHA), Math.max(1, dp(c, 1)), radius, 0));
        states.addState(new int[] {}, new Box(0, ON_ARTWORK_OUTLINE, Math.max(1, dp(c, 1)), radius, 0));
        view.setBackground(states);
        applyContent(view, true);
        if (view instanceof TextView)
            restWhileMenuOpen((TextView) view);
        if (view instanceof TextView)
            smallBox((TextView) view);
    }

    /** R178: the one small-box shape for a button's words, 66 px tall with 22 px at the sides. */
    public static void smallBox(TextView button) {
        Context c = button.getContext();
        int side = dp(c, SMALL_BOX_SIDE_DP);
        button.setPadding(side, 0, side, 0);
        button.setMinimumHeight(0);
        button.setMinHeight(0);
        button.setHeight(dp(c, SMALL_BOX_HEIGHT_DP));
        button.setGravity(Gravity.CENTER);
    }

    /**
     * R205: the words and icon of an artwork button follow the same rule as its box: black on the white box only
     * while its window has focus, white on the outline once a menu has opened over it.
     */
    static ColorStateList artworkButtonContent() {
        return new ColorStateList(
            new int[][] {
                {android.R.attr.state_focused, android.R.attr.state_window_focused}, {android.R.attr.state_pressed},
                {-android.R.attr.state_enabled}, {}},
            new int[] {FOCUS_TEXT, FOCUS_TEXT, 0x66FFFFFF, TEXT});
    }

    private static void restWhileMenuOpen(TextView text) {
        if (Boolean.TRUE.equals(text.getTag(com.archos.mediacenter.video.R.id.supernova_secondary_text)))
            return;
        ColorStateList colours = artworkButtonContent();
        text.setTextColor(colours);
        Drawable[] relative = text.getCompoundDrawablesRelative();
        boolean useRelative = relative[0] != null || relative[2] != null;
        Drawable[] d = useRelative ? relative : text.getCompoundDrawables();
        for (int i = 0; i < 4; i++) {
            if (d[i] instanceof StateIcon) {
                Drawable inner = ((StateIcon) d[i]).icon();
                Drawable wrapped = new StateIcon(inner, colours);
                wrapped.setBounds(d[i].getBounds());
                d[i] = wrapped;
            }
        }
        if (useRelative)
            text.setCompoundDrawablesRelative(d[0], d[1], d[2], d[3]);
        else
            text.setCompoundDrawables(d[0], d[1], d[2], d[3]);
    }

    /** Rest: plain, no box that could read as focus; focused: the white box (RULES §3, §12). */
    public static void applyPlainButton(View view) {
        view.setBackground(button(view.getContext(), Surface.STANDARD, Color.TRANSPARENT));
        if (view instanceof TextView)
            centreOnLetters((TextView) view);
    }

    public static StateListDrawable button(Context c, Surface surface) {
        int rest = surface == Surface.STANDARD ? BUTTON_REST : surface == Surface.PANEL ? PANEL_REST : GLASS;
        return button(c, surface, rest);
    }

    private static StateListDrawable button(Context c, Surface surface, int rest) {
        float radius = dp(c, surface == Surface.TILE ? 11 : SMALL_BOX_RADIUS_DP);
        int edge = surface == Surface.TILE || surface == Surface.HUD ? 0x2EFFFFFF : 0;
        int edgeWidth = Math.max(1, dp(c, 1));
        if (surface == Surface.TILE) {
            rest = PreviewUtilityBackground.previewColour("SUPERNOVA_PREVIEW_TILE", rest);
            edge = PreviewUtilityBackground.previewColour("SUPERNOVA_PREVIEW_TILE_EDGE", edge);
            edgeWidth = PreviewUtilityBackground.previewNumber("SUPERNOVA_PREVIEW_TILE_EDGE_PX", edgeWidth);
        }
        StateListDrawable states = new ButtonStates();
        Drawable focused = new Box(FOCUS_FILL, 0, 0, radius, 0);
        states.addState(new int[] {android.R.attr.state_focused}, focused);
        states.addState(new int[] {android.R.attr.state_pressed}, focused);
        states.addState(new int[] {-android.R.attr.state_enabled},
                        new Box(withAlpha(rest, DISABLED_ALPHA), edge, dp(c, 1), radius, 0));
        states.addState(new int[] {android.R.attr.state_selected},
                        new Box(rest, Color.WHITE, Math.max(1, dp(c, 1)), radius, 0));
        states.addState(new int[] {}, new Box(rest, edge, edgeWidth, radius, 0));
        return states;
    }

    /** Text and icon colour that follows the button state: black on the white focus box, white otherwise. */
    public static ColorStateList buttonContent() {
        return new ColorStateList(
            new int[][] {
                {android.R.attr.state_focused}, {android.R.attr.state_pressed}, {-android.R.attr.state_enabled}, {}},
            new int[] {FOCUS_TEXT, FOCUS_TEXT, 0x66FFFFFF, TEXT});
    }

    /**
     * True when the view already uses the button text colours (white at rest, black on the white focus box), i.e.
     * it was styled as a button and any icon added later must follow focus too.
     */
    public static boolean usesButtonContent(TextView view) {
        ColorStateList colours = view.getTextColors();
        return colours != null && colours.isStateful() &&
            colours.getColorForState(new int[] {android.R.attr.state_focused}, 0) == FOCUS_TEXT &&
            colours.getDefaultColor() == TEXT || usesArtworkContent(view);
    }

    /** R205: the artwork button's colours (black only on the white box in a focused window). */
    static boolean usesArtworkContent(TextView view) {
        ColorStateList colours = view.getTextColors();
        int[] focusedWindow = {android.R.attr.state_enabled, android.R.attr.state_focused,
            android.R.attr.state_window_focused};
        int[] menuOpen = {android.R.attr.state_enabled, android.R.attr.state_focused};
        return colours != null && colours.isStateful() && colours.getColorForState(focusedWindow, 0) == FOCUS_TEXT
            && colours.getColorForState(menuOpen, 0) == TEXT;
    }

    /** Destructive action text (e.g. Delete): soft red at rest, deep red on the white focus box. */
    public static ColorStateList destructiveContent() {
        return new ColorStateList(new int[][] {{android.R.attr.state_focused}, {android.R.attr.state_pressed}, {}},
                                  new int[] {DESTRUCTIVE_ON_FOCUS, DESTRUCTIVE_ON_FOCUS, DESTRUCTIVE});
    }

    /** Colour for a label inside a button group: black while the group shows the focus box (activated). */
    public static ColorStateList groupLabelContent() {
        return new ColorStateList(new int[][] {{android.R.attr.state_activated}, {}}, new int[] {FOCUS_TEXT, TEXT});
    }

    /**
     * The button background. Android only passes a parent's state to children that asked for it before they
     * were added, but buttons are styled after their content exists. So whenever the box changes state it
     * refreshes the content that mirrors it: children copying the button's state, and group labels.
     */
    static final class ButtonStates extends StateListDrawable {
        @Override
        protected boolean onStateChange(int[] state) {
            boolean changed = super.onStateChange(state);
            Callback owner = getCallback();
            // Safety net for the global rule: a screen that later sets a flat text colour on a button would
            // be white on white when focused, so the state-following colours are restored.
            if (owner instanceof TextView)
                keepContentReadable((TextView)owner);
            if (owner instanceof ViewGroup) {
                boolean boxed = false;
                for (int s : state)
                    if (s == android.R.attr.state_focused || s == android.R.attr.state_pressed)
                        boxed = true;
                refreshContent((ViewGroup)owner, boxed);
            }
            return changed;
        }

        private static void keepContentReadable(TextView text) {
            if (text.getTextColors().isStateful())
                return;
            boolean secondary =
                Boolean.TRUE.equals(text.getTag(com.archos.mediacenter.video.R.id.supernova_secondary_text));
            text.setTextColor(secondary ? secondaryContent() : buttonContent());
        }

        private static void refreshContent(ViewGroup group, boolean boxed) {
            for (int i = 0; i < group.getChildCount(); i++) {
                View child = group.getChildAt(i);
                if (Boolean.TRUE.equals(child.getTag(com.archos.mediacenter.video.R.id.supernova_group_label))) {
                    child.setActivated(boxed);
                } else if (child.isDuplicateParentStateEnabled() && !group.addStatesFromChildren()) {
                    if (child instanceof TextView)
                        keepContentReadable((TextView)child);
                    child.refreshDrawableState();
                    if (child instanceof ViewGroup)
                        refreshContent((ViewGroup)child, boxed);
                }
            }
        }
    }

    /** Secondary text (e.g. a tile's description) that stays readable on both boxes. */
    public static ColorStateList secondaryContent() {
        return new ColorStateList(new int[][] {{android.R.attr.state_focused}, {android.R.attr.state_pressed}, {}},
                                  new int[] {TEXT_SECONDARY_ON_FOCUS, TEXT_SECONDARY_ON_FOCUS, TEXT_SECONDARY});
    }

    /**
     * Styles a text button: background, content colours (icons included), padding, one line.
     * Width follows the content — callers must not give buttons fixed widths or weights.
     */
    public static void styleButton(TextView view, Surface surface, boolean large) {
        Context c = view.getContext();
        view.setBackground(button(c, surface));
        view.setTextColor(buttonContent());
        view.setTypeface(LABEL);
        tintIcons(view);
        view.setAllCaps(false);
        view.setGravity(Gravity.CENTER);
        view.setSingleLine(true);
        view.setEllipsize(TextUtils.TruncateAt.END);
        int horizontal = dp(c, SMALL_BOX_SIDE_DP);
        int vertical = dp(c, large ? 6 : 4);
        view.setPadding(horizontal, vertical, horizontal, vertical);
        view.setMinimumHeight(dp(c, SMALL_BOX_HEIGHT_DP));
        view.setMinHeight(dp(c, SMALL_BOX_HEIGHT_DP));
        view.setCompoundDrawablePadding(dp(c, 7));
        centreOnLetters(view);
    }

    /**
     * Keeps a one-line box's text centred on its letters, not on the font's box (the 0.158 top bar fix, everywhere
     * from 0.158 part B): room kept for accents and descenders otherwise makes words sit low. Moves the text by
     * shifting padding from the bottom to the top (or back) after each layout; it settles after one pass.
     */
    public static void centreOnLetters(TextView view) {
        // The shift depends only on the font (not on the box's height), so it is set before the first layout and
        // only changed again if the text size changes: changing a TextView's padding throws its layout away.
        int[] applied = {0};
        applyLetterShift(view, applied);
        if (view.getTag(com.archos.mediacenter.video.R.id.supernova_letter_centre) != null)
            return;
        view.setTag(com.archos.mediacenter.video.R.id.supernova_letter_centre, Boolean.TRUE);
        view.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (!applyLetterShift((TextView) v, applied))
                return;
            // New padding throws the text's layout away: lay it out again at once, in the same place.
            v.measure(View.MeasureSpec.makeMeasureSpec(r - l, View.MeasureSpec.EXACTLY),
                      View.MeasureSpec.makeMeasureSpec(b - t, View.MeasureSpec.EXACTLY));
            v.layout(l, t, r, b);
        });
    }

    /** True when the padding changed. */
    private static boolean applyLetterShift(TextView text, int[] applied) {
        if ((text.getGravity() & Gravity.VERTICAL_GRAVITY_MASK) != Gravity.CENTER_VERTICAL)
            return false;
        int shift = Math.round(fontLetterShift(text));
        int change = shift - applied[0];
        if (change == 0)
            return false;
        int top = text.getPaddingTop() + change;
        int bottom = text.getPaddingBottom() - change;
        if (top < 0 || bottom < 0)
            return false;
        applied[0] = shift;
        text.setPadding(text.getPaddingLeft(), top, text.getPaddingRight(), bottom);
        return true;
    }

    /** How far to move a centred line so the middle of its letters ("H0"), not of the font's box, is centred. */
    static float fontLetterShift(TextView view) {
        android.graphics.Paint.FontMetrics metrics = view.getPaint().getFontMetrics();
        float boxCentre = view.getIncludeFontPadding() ? (metrics.top + metrics.bottom) / 2f
                                                       : (metrics.ascent + metrics.descent) / 2f;
        android.graphics.Rect letters = new android.graphics.Rect();
        view.getPaint().getTextBounds("H0", 0, 2, letters);
        return boxCentre - letters.exactCenterY();
    }

    /**
     * Makes a TextView's compound icons follow the text colour (white at rest, black on focus).
     * Works for the app's own icon drawables too, which ignore Android's tint lists.
     */
    /**
     * Paints a label's icons in the given ink. For a label inside a focusable row (the row has the focus, not the
     * label), so its icon turns black on the white focus box with the text (0.157 Shield review #20).
     */
    /**
     * #322: small thin letters never reach the full ink at 1080p, as the edges of a stroke are blended. A hairline
     * round the focused row's title brings them there; its width, and so every place in the row, stays.
     */
    public static void fullInk(TextView view, boolean focused) {
        view.getPaint().setStyle(focused ? Paint.Style.FILL_AND_STROKE : Paint.Style.FILL);
        view.getPaint().setStrokeWidth(focused ? view.getTextSize() * .02f : 0);
        view.invalidate();
    }

    /**
     * #378 (owner, 1 Jan 2027): the line under a row's name was too dim to read, though its colour was the right one:
     * most of so thin a letter is its blended edge. A hairline round it, focused or not, lets the colour be seen.
     */
    public static void secondLine(TextView view, boolean focused) {
        int ink = focused ? TEXT_SECONDARY_ON_FOCUS : TEXT_SECONDARY;
        if (view.getCurrentTextColor() != ink)
            view.setTextColor(ink);
        view.getPaint().setStyle(Paint.Style.FILL_AND_STROKE);
        view.getPaint().setStrokeWidth(view.getTextSize() * SECOND_LINE_HAIRLINE);
        view.invalidate();
    }

    private static final float SECOND_LINE_HAIRLINE = .02f;

    public static void inkIcons(TextView view, int ink) {
        Drawable[] sets = concat(view.getCompoundDrawables(), view.getCompoundDrawablesRelative());
        for (Drawable d : sets) {
            if (d == null)
                continue;
            Drawable icon = d instanceof StateIcon ? ((StateIcon) d).icon() : d;
            icon.setColorFilter(new PorterDuffColorFilter(ink, PorterDuff.Mode.SRC_IN));
        }
        view.invalidate();
    }

    private static Drawable[] concat(Drawable[] first, Drawable[] second) {
        Drawable[] all = new Drawable[first.length + second.length];
        System.arraycopy(first, 0, all, 0, first.length);
        System.arraycopy(second, 0, all, first.length, second.length);
        return all;
    }

    public static void tintIcons(TextView view) {
        // Icons may be attached start/end (relative) or left/right (absolute); the relative getter does not
        // report absolute ones, which left icons such as the Home hero's More Info white on the white box.
        Drawable[] relative = view.getCompoundDrawablesRelative();
        boolean useRelative = relative[0] != null || relative[2] != null;
        Drawable[] d = useRelative ? relative : view.getCompoundDrawables();
        boolean changed = false;
        boolean artwork = usesArtworkContent(view);
        for (int i = 0; i < 4; i++)
            if (isMonochromeIcon(d[i]) || followsOtherColours(d[i], artwork)) {
                Drawable bare = d[i] instanceof StateIcon ? ((StateIcon) d[i]).icon() : d[i];
                Drawable wrapped = new StateIcon(bare, artwork ? artworkButtonContent() : buttonContent());
                wrapped.setBounds(d[i].getBounds());
                d[i] = wrapped;
                changed = true;
            }
        if (!changed)
            return;
        if (useRelative)
            view.setCompoundDrawablesRelative(d[0], d[1], d[2], d[3]);
        else
            view.setCompoundDrawables(d[0], d[1], d[2], d[3]);
    }

    /**
     * R281: an icon already wrapped for the other kind of button. Details' tabs start as the hero's artwork buttons
     * and are then styled as ordinary ones; their icons kept the hero's colours and went white on the white box
     * whenever a window sat over the page.
     */
    private static boolean followsOtherColours(Drawable d, boolean artwork) {
        return d instanceof StateIcon && ((StateIcon) d).followsArtwork() != artwork;
    }

    /**
     * Turns any view into a button of the approved style: background, plus text and icon colours that
     * follow focus for the view and every child (children mirror the button's focused state).
     * Use this — never a bare {@link #button} background — so content can never be white on white.
     */
    public static void applyButton(View view, Surface surface) {
        view.setBackground(button(view.getContext(), surface));
        applyContent(view, true);
        if (view instanceof TextView)
            centreOnLetters((TextView) view);
    }

    /**
     * A button made of a group whose focusable child is an icon button, plus non-focusable labels
     * (e.g. the playback HUD's Settings and play/pause). The group shows the box; the focused icon and
     * the labels turn black on the white focus box. The group must take its state from its children.
     */
    public static void applyButtonGroup(ViewGroup group, Surface surface) {
        group.setAddStatesFromChildren(true);
        group.setBackground(button(group.getContext(), surface));
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof ImageView) {
                child.setBackgroundColor(Color.TRANSPARENT);
                ((ImageView)child).setImageTintList(buttonContent());
                Drawable d = ((ImageView)child).getDrawable();
                if (isMonochromeIcon(d))
                    ((ImageView)child).setImageDrawable(new StateIcon(d));
            } else if (child instanceof TextView && !child.isFocusable()) {
                // Not duplicateParentState: the group merges its children's states, so a label copying the
                // group's state would recurse. ButtonStates marks group labels activated instead.
                child.setDuplicateParentStateEnabled(false);
                child.setTag(com.archos.mediacenter.video.R.id.supernova_group_label, Boolean.TRUE);
                ((TextView)child).setTextColor(groupLabelContent());
                ((TextView)child).setTypeface(LABEL);
            }
        }
    }

    private static void applyContent(View view, boolean root) {
        if (!root)
            view.setDuplicateParentStateEnabled(true);
        if (view instanceof TextView) {
            TextView text = (TextView)view;
            boolean secondary =
                Boolean.TRUE.equals(text.getTag(com.archos.mediacenter.video.R.id.supernova_secondary_text));
            text.setTextColor(secondary ? secondaryContent() : buttonContent());
            if (!secondary)
                text.setTypeface(LABEL);
            tintIcons(text);
        } else if (view instanceof ImageView) {
            ImageView image = (ImageView)view;
            Drawable d = image.getDrawable();
            if (isMonochromeIcon(d))
                image.setImageDrawable(new StateIcon(d));
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup)view;
            for (int i = 0; i < group.getChildCount(); i++)
                applyContent(group.getChildAt(i), false);
        }
    }

    /**
     * True for single-colour line icons, which follow the button's content colour. Pictures (posters,
     * artwork, bitmaps) and flags keep their own colours and are never recoloured.
     */
    static boolean isMonochromeIcon(Drawable d) {
        if (d == null || d instanceof StateIcon)
            return false;
        if (d instanceof PreviewLanguageIcon || d instanceof BitmapDrawable)
            return false;
        return d instanceof PreviewIcon || d instanceof SubtitlePanelStyle.Icon || d instanceof ProviderMonogram ||
            d instanceof PreviewGenres.Icon || d instanceof VectorDrawable;
    }

    /**
     * Wraps any icon so it is drawn in the button's content colour for the current state
     * (white at rest, black on the white focus box). Delegates size and drawing to the icon.
     */
    public static final class StateIcon extends Drawable implements Drawable.Callback {
        private final Drawable icon;
        private final ColorStateList colours;
        private int current = 0;

        public StateIcon(Drawable icon) {
            this(icon, buttonContent());
        }

        /** R205: an icon that follows the given colours (an artwork button's, which also need window focus). */
        public StateIcon(Drawable icon, ColorStateList colours) {
            this.icon = icon;
            this.colours = colours;
            icon.setCallback(this);
            apply(colours.getDefaultColor());
        }

        public Drawable icon() {
            return icon;
        }

        /** True for the colours of a button on artwork, which are black only while its window has the focus (R205). */
        boolean followsArtwork() {
            int[] menuOpen = {android.R.attr.state_enabled, android.R.attr.state_focused};
            return colours.getColorForState(menuOpen, 0) == TEXT;
        }

        /** The colour the icon is drawn in right now (for tests). */
        public int colour() {
            return current;
        }

        private void apply(int colour) {
            if (colour != current) {
                current = colour;
                icon.setColorFilter(new PorterDuffColorFilter(colour, PorterDuff.Mode.SRC_IN));
            }
        }

        @Override
        public boolean isStateful() {
            return true;
        }

        @Override
        protected boolean onStateChange(int[] state) {
            int before = current;
            apply(colours.getColorForState(state, colours.getDefaultColor()));
            icon.setState(state);
            if (before != current) {
                invalidateSelf();
                return true;
            }
            return false;
        }

        @Override
        protected void onBoundsChange(Rect bounds) {
            icon.setBounds(bounds);
        }

        @Override
        public void draw(Canvas canvas) {
            icon.draw(canvas);
        }

        @Override
        public int getIntrinsicWidth() {
            return icon.getIntrinsicWidth();
        }

        @Override
        public int getIntrinsicHeight() {
            return icon.getIntrinsicHeight();
        }

        @Override
        public void setAlpha(int a) {
            icon.setAlpha(a);
        }

        @Override public void setColorFilter(ColorFilter f) { /* colour follows state only */
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }

        @Override
        public void invalidateDrawable(Drawable who) {
            invalidateSelf();
        }

        @Override
        public void scheduleDrawable(Drawable who, Runnable what, long when) {
            scheduleSelf(what, when);
        }

        @Override
        public void unscheduleDrawable(Drawable who, Runnable what) {
            unscheduleSelf(what);
        }
    }

    // ---- glass ---------------------------------------------------------------------------------

    /** The one material for every pop-up, menu, dialog and floating panel. */
    public static Drawable glass(Context c) {
        return glass(c, PANEL_RADIUS_DP);
    }

    /** The shared choice list's solid side panel (0.156): opaque charcoal with the panel edge. */
    public static Drawable solidPanel(Context c) {
        return new Box(0xFF16181C, GLASS_EDGE, Math.max(1, dp(c, 1)), dp(c, PANEL_RADIUS_DP), 0);
    }

    /**
     * RULES §11 (owner, 19 Nov 2026; P26): every pop-up, menu and side panel is charcoal at 99 % with a white outline
     * at 70 % (about 1.5 px at 1080p) and a dark shadow spreading outwards (black about 85 % at the edge, about 48 px).
     * The shadow shows wherever the panel's parent leaves room round it.
     */
    public static Drawable glass(Context c, float radiusDp) {
        return new Box(GLASS, PANEL_EDGE, panelEdgeWidth(c), dp(c, radiusDp), dp(c, PANEL_SHADOW_DP));
    }

    /** The same glass without a shadow, for a small notice over a film: round corners with nothing dark beside them. */
    public static Drawable pill(Context c, float radiusDp) {
        return new Box(GLASS, PANEL_EDGE, panelEdgeWidth(c), dp(c, radiusDp), 0);
    }

    /**
     * R82 (owner, 11 Dec, app-wide): the darkening of a panel behind another is drawn inside the panel's own rounded
     * shape, never as a rectangle (dark square corners showed outside the white outline). The one piece for every
     * panel, pop-up and menu.
     */
    public static Drawable behindShade(View panel, int colour) {
        float radius = panel.getBackground() instanceof Box ? ((Box) panel.getBackground()).radius()
                                                            : dp(panel.getContext(), PANEL_RADIUS_DP);
        return new RoundShade(colour, radius);
    }

    /** A panel that draws its own shadow inside its bounds says how far in its card stands (#290). */
    public interface ShadowRoom {
        android.graphics.Rect shadowRoom();

        float cardRadius();
    }

    /** The heading of a list opened from a panel (#291): the row's own icon and words, centred, a line either side. */
    public static LinearLayout listTitle(Context c, String icon, String words, int iconPx, float textPx) {
        LinearLayout heading = new LinearLayout(c);
        heading.setGravity(Gravity.CENTER);
        heading.setFocusable(false);
        heading.addView(headingLine(c), headingLineSize(c, false));
        android.widget.ImageView mark = new android.widget.ImageView(c);
        mark.setImageDrawable(new SubtitlePanelStyle.Icon(icon));
        mark.setColorFilter(HEADING);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(iconPx, iconPx);
        size.rightMargin = iconPx / 2;
        heading.addView(mark, size);
        TextView label = new TextView(c);
        label.setText(words);
        label.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, textPx);
        label.setTextColor(HEADING);
        label.setSingleLine(true);
        heading.addView(label);
        heading.addView(headingLine(c), headingLineSize(c, true));
        heading.setContentDescription(words);
        heading.setTag("list.title");
        return heading;
    }

    /** A rounded, filled shade (R82). */
    public static final class RoundShade extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float radius;

        RoundShade(int colour, float radius) {
            paint.setColor(colour);
            this.radius = radius;
        }

        public float radius() {
            return radius;
        }

        @Override
        public void draw(Canvas canvas) {
            canvas.drawRoundRect(new RectF(getBounds()), radius, radius, paint);
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
            invalidateSelf();
        }

        @Override
        public void setColorFilter(ColorFilter filter) {
            paint.setColorFilter(filter);
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /**
     * P94/P98 (0.158.20): a view whose background is a rounded panel is clipped to it, so nothing (the shadow, a row's
     * fill) shows in the square corners outside the outline. True when it was clipped.
     */
    public static boolean clipToRadius(View view) {
        if (view == null || !(view.getBackground() instanceof Box))
            return false;
        float radius = ((Box) view.getBackground()).radius();
        view.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline(View v, android.graphics.Outline outline) {
                outline.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radius);
            }
        });
        view.setClipToOutline(true);
        return true;
    }

    /** The panel shadow's reach: 48 px at 1080p. */
    public static final int PANEL_SHADOW_DP = 24;

    // ---- rows ----------------------------------------------------------------------------------

    /** Whether a drawable's state says the remote is on it, for one that draws its own box in the shared colours. */
    public static boolean focused(int[] state) {
        for (int one : state) {
            if (one == android.R.attr.state_focused) {
                return true;
            }
        }
        return false;
    }

    /** The white focus box on a plain row or heading, nothing at rest (RULES §3; D5, P5). */
    public static StateListDrawable focusFill(Context c, float radiusDp) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[] {android.R.attr.state_focused}, rounded(c, FOCUS_FILL, radiusDp));
        states.addState(new int[] {}, new ColorDrawable(Color.TRANSPARENT));
        return states;
    }

    /** Row focus: white outline, no fill change. Use with {@link #ROW_INSET_DP} padding inside the row. */
    public static StateListDrawable rowFocus(Context c) {
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[] {android.R.attr.state_focused}, rowFocusOutline(c));
        states.addState(new int[] {}, new ColorDrawable(Color.TRANSPARENT));
        return states;
    }

    /**
     * A clickable path chip (e.g. the file browser's path): no box at rest, the white focus box when focused.
     * Pair with {@link #buttonContent()} for its text and icon.
     */
    public static final int TAB_OPEN = 0xFF454B55;

    /** A plain filled rounded rectangle (no border, no states). */
    /** Information, not an action (RULES §3): the small-box shape outlined in soft white, nothing filled. */
    public static Drawable outline(Context c) {
        return new Box(0x00000000, 0xB3FFFFFF, Math.max(1, dp(c, 1)), dp(c, SMALL_BOX_RADIUS_DP), 0);
    }

    public static Drawable rounded(Context c, int colour, float radiusDp) {
        return new Box(colour, 0, 0, dp(c, radiusDp), 0);
    }

    /**
     * A page tab (Settings, 0.156): charcoal at rest, a lighter charcoal for the open tab, the white focus box
     * when focused. Pair with {@link #buttonContent()} for its text and icon.
     */
    public static StateListDrawable tab(Context c, boolean open) {
        StateListDrawable states = new ButtonStates();
        Drawable focused = new Box(FOCUS_FILL, 0, 0, dp(c, SMALL_BOX_RADIUS_DP), 0);
        states.addState(new int[] {android.R.attr.state_focused}, focused);
        states.addState(new int[] {android.R.attr.state_pressed}, focused);
        states.addState(new int[] {}, new Box(open ? TAB_OPEN : PANEL_REST, 0, 0, dp(c, SMALL_BOX_RADIUS_DP), 0));
        return states;
    }

    /** The row focus outline itself (white, rounded, no fill), e.g. for foreground focus on cards. */
    public static Drawable rowFocusOutline(Context c) {
        return new Box(Color.TRANSPARENT, Color.WHITE, Math.max(2, dp(c, ROW_FOCUS_STROKE_DP)), dp(c, RADIUS_DP), 0);
    }

    // ---- menus ---------------------------------------------------------------------------------

    /** A heading and what is said softly beside it: "Season 2", "3 of 8 episodes in your library" (#364). */
    public static CharSequence beside(String name, String quieter) {
        SpannableStringBuilder words = new SpannableStringBuilder(name + "   " + quieter);
        int from = name.length();
        words.setSpan(new RelativeSizeSpan(.75f), from, words.length(), 0);
        words.setSpan(new ForegroundColorSpan(TEXT_SECONDARY), from, words.length(), 0);
        words.setSpan(new TypefaceSpan("sans-serif"), from, words.length(), 0);
        return words;
    }

    /** Group heading text size: 28 px at 1080p, a little larger than rows' second lines (RULES §10). */
    public static final float GROUP_HEADING_SP = 14f;

    /** A group heading (R204: centred words between two lines); the caller's size is kept if larger than the rule's. */
    public static View groupHeading(Context c, String title, float textSizeSp) {
        return groupHeading(c, title, textSizeSp, headingIcon(title));
    }

    /**
     * R204 (owner, 17 Dec; replaces R189's "sentence case, white, on the left, with an icon, no lines", which made a
     * heading read as one more item): a heading in a menu or side panel is its words centred in Title Case, in the
     * soft heading grey, with a thin line on each side, as before commit 04f0260 (RULES §10). No icon: the lines say
     * "heading". {@code icon} is kept for callers and not drawn. It brings its own size: #279 (owner, 25 Dec), 32 px
     * from the group above to its capitals and 12 px from them to its own first row, so it reads as that row's.
     */
    public static View groupHeading(Context c, String title, float textSizeSp, String icon) {
        LinearLayout heading = new LinearLayout(c);
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.setFocusable(false);
        heading.setPadding(dp(c, ROW_INSET_DP), dp(c, 9), dp(c, ROW_INSET_DP), 0);
        heading.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(c, headingDp(c, false))));
        heading.addView(headingLine(c), headingLineSize(c, false));
        TextView label = new TextView(c);
        String words = titleCase(title);
        label.setText(words);
        label.setTextSize(Math.max(textSizeSp, GROUP_HEADING_SP));
        label.setTextColor(HEADING);
        label.setSingleLine(true);
        heading.addView(label);
        heading.addView(headingLine(c), headingLineSize(c, true));
        heading.setContentDescription(words);
        heading.setTag("menu.heading");
        return heading;
    }

    /** What a heading takes up in a menu, and what one that nothing stands above takes up (see {@link #topHeading}). */
    public static final int HEADING_DP = 32;
    public static final int TOP_HEADING_DP = 21;

    /** The first heading of a panel: the panel's own edge is all the room it needs above it. */
    public static View topHeading(View heading) {
        Context c = heading.getContext();
        heading.setPadding(dp(c, ROW_INSET_DP), 0, dp(c, ROW_INSET_DP), dp(c, 2));
        heading.getLayoutParams().height = dp(c, headingDp(c, true));
        return heading;
    }

    /** What a heading takes up; #402: more where Android's own text size is turned up, so its words stand whole. */
    static float headingDp(Context c, boolean top) {
        return (top ? TOP_HEADING_DP : HEADING_DP) * Math.max(1f, c.getResources().getConfiguration().fontScale);
    }

    private static View headingLine(Context c) {
        View line = new View(c);
        line.setBackgroundColor(HEADING_LINE);
        line.setTag("menu.heading.line");
        return line;
    }

    private static LinearLayout.LayoutParams headingLineSize(Context c, boolean afterText) {
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(0, Math.max(1, dp(c, .75f)), 1);
        if (afterText) {
            size.leftMargin = dp(c, 10);
        } else {
            size.rightMargin = dp(c, 10);
        }
        return size;
    }

    /** Sentence case for a heading: the first word as written, later words lower case unless in capitals (TV). */
    public static String sentence(String title) {
        if (title == null || title.isEmpty())
            return "";
        String[] words = title.trim().split(" ", -1);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            String word = words[i];
            boolean capitals = word.length() > 1 && word.equals(word.toUpperCase(java.util.Locale.ROOT))
                               && !word.equals(word.toLowerCase(java.util.Locale.ROOT));
            if (i > 0)
                out.append(' ');
            if (i == 0)
                out.append(word.isEmpty() ? word : Character.toUpperCase(word.charAt(0)) + word.substring(1));
            else
                out.append(capitals || word.isEmpty() ? word
                               : Character.toLowerCase(word.charAt(0)) + word.substring(1));
        }
        return out.toString();
    }

    /** Each group heading's own icon (RULES §5: every heading has one), from its words. */
    public static String headingIcon(String title) {
        String t = title == null ? "" : title.toLowerCase(java.util.Locale.ROOT);
        String[][] table = {
            {"playback", "play"}, {"picture", "video"}, {"speed", "speed"}, {"audio", "audio"},
            {"subtitle", "sub"}, {"associated", "sub"}, {"library", "library"}, {"files", "files"},
            {"selected", "check"}, {"shown", "eye"}, {"hidden", "eye-off"}, {"what to show", "filter"},
            {"how to show", "grid"}, {"quick", "time"}, {"own range", "edit"}, {"provider", "streaming"},
            {"names", "folder"}, {"clean", "delete"}, {"sort", "sort"}, {"restore", "history"},
            {"backup", "save"}, {"match", "search"}, {"this file", "file"}, {"genre", "genre"}};
        for (String[] pair : table)
            if (t.contains(pair[0]))
                return pair[1];
        return "list";
    }

    /** Each word starts with a capital ("files & media" becomes "Files & Media"); the rest is kept, so "TV" stays. */
    public static String titleCase(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        StringBuilder out = new StringBuilder(text.length());
        boolean start = true;
        for (int n = 0; n < text.length(); n++) {
            char ch = text.charAt(n);
            if (Character.isLetter(ch)) {
                // "Choose a Copy": the article stays small inside a heading.
                boolean article = ch == 'a' && n > 0 && n + 1 < text.length() && text.charAt(n + 1) == ' ';
                out.append(start && !article ? Character.toUpperCase(ch) : ch);
                start = false;
            } else {
                out.append(ch);
                start = Character.isWhitespace(ch) || ch == '-' || ch == '/';
            }
        }
        return out.toString();
    }

    /**
     * Menu width for the longest item: item + {@link #MENU_ITEM_SPACE_DP} each side inside the focus
     * outline + the panel's own horizontal padding; at least {@link #MENU_MIN_WIDTH_DP}, at most
     * {@link #MENU_MAX_SCREEN_FRACTION} of the screen. Longer items end in "…".
     */
    public static int menuWidth(Context c, int longestItemPx, int panelHorizontalPaddingPx) {
        int width = longestItemPx + 2 * dp(c, MENU_ITEM_SPACE_DP) + 2 * dp(c, ROW_INSET_DP) + panelHorizontalPaddingPx;
        int screen = c.getResources().getDisplayMetrics().widthPixels;
        return Math.max(dp(c, MENU_MIN_WIDTH_DP), Math.min(width, Math.round(screen * MENU_MAX_SCREEN_FRACTION)));
    }

    // ---- drawing -------------------------------------------------------------------------------

    static int withAlpha(int colour, int alpha) {
        return (colour & 0x00FFFFFF) | (Math.round(Color.alpha(colour) * alpha / 255f) << 24);
    }

    /**
     * Rounded fill with an optional outline and an optional soft shadow drawn outside the bounds
     * (so a focused box is exactly the size of a resting one).
     */
    /** Rounded box with optional outline and soft shadow; exposes its values so tests can check the shared style. */
    public static final class Box extends Drawable {
        private final int fill, edge, stroke, shadow;
        private final float radius;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private int alpha = 255;

        Box(int fill, int edge, int stroke, float radius, int shadow) {
            this.fill = fill;
            this.edge = edge;
            this.stroke = stroke;
            this.radius = radius;
            this.shadow = shadow;
        }

        public int fill() {
            return fill;
        }

        public int shadow() {
            return shadow;
        }

        public int edge() {
            return edge;
        }

        public float radius() {
            return radius;
        }

        @Override
        public void draw(Canvas canvas) {
            RectF r = new RectF(getBounds());
            if (shadow > 0) {
                // Many faint rings, outermost first, so the shade builds smoothly to about 85 % black at the edge
                // and nothing at the shadow's reach (no visible steps).
                paint.setStyle(Paint.Style.FILL);
                int rings = Math.max(8, Math.min(32, shadow / 2));
                int each = Math.round(255 * (1 - (float) Math.pow(0.15, 1.0 / rings)));
                for (int i = rings; i >= 1; i--) {
                    RectF s = new RectF(r);
                    float out = shadow * i / (float) rings;
                    s.inset(-out, -out);
                    paint.setColor(withAlpha(each << 24, alpha));
                    canvas.drawRoundRect(s, radius + out, radius + out, paint);
                }
            }
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(withAlpha(fill, alpha));
            canvas.drawRoundRect(r, radius, radius, paint);
            if (edge != 0 && stroke > 0) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(stroke);
                paint.setColor(withAlpha(edge, alpha));
                RectF e = new RectF(r);
                e.inset(stroke / 2f, stroke / 2f);
                canvas.drawRoundRect(e, Math.max(0, radius - stroke / 2f), Math.max(0, radius - stroke / 2f), paint);
            }
        }

        @Override
        public void setAlpha(int a) {
            alpha = a;
            invalidateSelf();
        }

        @Override
        public int getAlpha() {
            return alpha;
        }

        @Override
        public void setColorFilter(ColorFilter f) {
            paint.setColorFilter(f);
            invalidateSelf();
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }
}
