package com.archos.mediacenter.video.leanback.presenter;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.leanback.widget.BaseCardView;
import androidx.leanback.widget.Presenter;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.browser.adapters.object.*;
import com.archos.mediacenter.video.diagnostics.ArtworkTrace;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.HideSpoilers;
import com.archos.mediacenter.video.leanback.LibraryHealth;
import com.archos.mediacenter.video.leanback.PagePictures;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.ArtworkEdge;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.adapter.object.Box;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.squareup.picasso.Callback;
import com.squareup.picasso.Picasso;
import com.squareup.picasso.RequestCreator;
import java.util.Calendar;
import java.util.Objects;

/** Lightweight experimental cards: existing library objects and click actions are preserved. */
public final class PreviewCardPresenter extends Presenter {
    /** A library poster card's picture: 140 x 210 dp (the card grows to the grid's column width when laid out). */
    public static final int POSTER_WIDTH_DP = 140;
    public static final int POSTER_HEIGHT_DP = 210;

    public enum Style {
        POSTER, CONTINUE, CATEGORY, LIST,
        /** Home row cards: 16:9 at 400 × 225 px (1080p), the caption box under the picture (page sheet HOME.md). */
        ROW
    }

    private final Style style;

    public PreviewCardPresenter(Style style) {
        this.style = style;
    }

    public static int progress(long resume, long duration) {
        return resume <= 0 || duration <= 0 ? 0 : (int) Math.min(100, 100d * resume / duration);
    }

    public static final class Card extends BaseCardView {
        /** 400 to 440 px wide when focused. */
        public static final float FOCUS_SCALE = 1.08f;
        /** Library posters: the whole card (artwork and caption) grows about 8% (page sheet LIBRARY.md). */
        public static final float POSTER_FOCUS_SCALE = 1.08f;
        /** The library poster's caption box: three lines under the artwork (`library-pages/27`). */
        /** About 100 px at 1080p, the three lines spread evenly (owner, 19 Nov; caption-spacing After). */
        public static final int POSTER_CAPTION_DP = 50;
        /** The caption box's charcoal grey (lighter than the page, darker than a focus box). */
        /** Solid #141619 (owner, 19 Nov, judged on the TV, rows-captions/tv/10 E; was #23262C). */
        public static final int POSTER_CAPTION_FILL = 0xFF141619;
        /** One row card size everywhere: 400 × 225 px at 1080p (focused 440 × 248); caption box under it. */
        public static final int ROW_WIDTH_DP = 200;
        public static final int ROW_PICTURE_DP = 113;
        /** Row design A (RULES §14c, owner 19 Nov): the title and one line sit over the artwork; no box under it. */
        public static final int ROW_CAPTION_DP = 0;
        /** RULES §14d (owner, 21 Nov): a focused row card grows 8% (432 × 243) and cards sit 40 px apart. */
        public static final int ROW_GAP_DP = 20;
        public final ImageView image;
        final TextView title, subtitle;
        /** Library posters: the line that follows the sort, and the tick on a watched title. */
        TextView third;
        ImageView tick;
        final LinearLayout caption;
        final ProgressBar progress;
        final Style style;
        boolean hasArtwork;
        Uri requestedArtwork, preferredArtwork;
        boolean blurredArtwork;
        Object boundItem;
        long diagnosticMediaId;
        int artworkGeneration;
        ArtworkTrace artworkTrace;
        public boolean artworkReady = true;
        final int width, height;

        public Card(Context c, Style style) {
            super(c);
            this.style = style;
            // Android TV's logical viewport is normally 960 x 540 dp.
            width = dp(style == Style.ROW ? ROW_WIDTH_DP : style == Style.LIST ? 860 : style == Style.CONTINUE ? 172
                : style == Style.CATEGORY ? 174 : POSTER_WIDTH_DP);
            height = dp(style == Style.ROW ? ROW_PICTURE_DP : style == Style.LIST ? 62
                : style == Style.CONTINUE ? 105 : style == Style.CATEGORY ? 86 : POSTER_HEIGHT_DP);
            setFocusable(true);
            setFocusableInTouchMode(true);
            setCardType(CARD_TYPE_MAIN_ONLY);
            setBackgroundColor(Color.TRANSPARENT);
            setClipChildren(false);
            setClipToPadding(false);
            FrameLayout body = new FrameLayout(c) {
                private final Path clip = new Path();
                @Override
                protected void dispatchDraw(Canvas canvas) {
                    int saved = canvas.save();
                    float inset = .5f * getResources().getDisplayMetrics().density;
                    clip.reset();
                    clip.addRoundRect(new RectF(inset, inset, getWidth() - inset, getHeight() - inset),
                        dp(6), dp(6), Path.Direction.CW);
                    canvas.clipPath(clip);
                    super.dispatchDraw(canvas);
                    canvas.restoreToCount(saved);
                }
            };
            GradientDrawable outline = new GradientDrawable();
            outline.setColor(0xc00b1b29);
            outline.setCornerRadius(dp(6));
            body.setBackground(outline);
            body.setClipToOutline(false);
            BaseCardView.LayoutParams bp = new BaseCardView.LayoutParams(width, height);
            bp.viewType = BaseCardView.LayoutParams.VIEW_TYPE_MAIN;
            if (style == Style.POSTER)
                bp.height += dp(POSTER_CAPTION_DP);
            if (style == Style.ROW)
                bp.height += dp(ROW_CAPTION_DP);
            bp.width = width;
            addView(body, bp);
            image = new ImageView(c);
            image.setScaleType(ImageView.ScaleType.CENTER_CROP);
            body.addView(image,
                new FrameLayout.LayoutParams(style == Style.LIST ? dp(112) : -1,
                    style == Style.POSTER || style == Style.ROW ? height : -1));
            // R175: a poster's three caption lines are spread evenly over the panel (PosterCaption).
            caption = style == Style.POSTER ? new PosterCaption(c) : new LinearLayout(c);
            caption.setOrientation(LinearLayout.VERTICAL);
            caption.setPadding(dp(8), dp(style == Style.POSTER ? 2 : 16), dp(8),
                dp(style == Style.POSTER ? 3
                        : style == Style.CONTINUE ? 10
                                                  : 7));
            caption.setBackground(
                new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[] {
                    0x00101e2c, 0xee101e2c
                }));
            title = new TextView(c);
            title.setTextColor(Color.WHITE);
            title.setTextSize(13);
            title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            title.setMaxLines(style == Style.CONTINUE ? 1 : 2);
            if (rowCard()) {
                // Row design A (RULES §14c): title and one soft line over the artwork's foot on a dark fade.
                caption.setGravity(Gravity.BOTTOM);
                title.setLines(1);
                title.setTextSize(12);
                title.setIncludeFontPadding(false);
                caption.setPadding(dp(10), dp(22), dp(10), dp(8));
                deeperShade(false);
            }
            if (style == Style.POSTER) {
                // Poster and caption are one card (owner, 13 Nov; RULES §14): a charcoal-grey box under the
                // artwork, the title the only bright line.
                caption.setGravity(Gravity.CENTER_VERTICAL);
                title.setLines(1);
                // R175 (owner, 13 Dec; RULES §14): a size up: title 24 px at 1080p (was 22), lines two and three 20.
                title.setTextSize(PosterCaption.TITLE_SP);
                title.setIncludeFontPadding(false);
                caption.setPadding(dp(7), dp(3), dp(7), dp(3));
                caption.setBackgroundColor(POSTER_CAPTION_FILL);
            }
            title.setEllipsize(TextUtils.TruncateAt.END);
            caption.addView(title, new LinearLayout.LayoutParams(-1, -2));
            subtitle = new TextView(c);
            subtitle.setTextSize(style == Style.POSTER ? PosterCaption.LINE_SP : 11);
            subtitle.setTextColor(0xffa4b6c7);
            subtitle.setIncludeFontPadding(false);
            subtitle.setSingleLine(true);
            subtitle.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams secondSize = new LinearLayout.LayoutParams(-1, -2);
            if (rowCard()) {
                // #320: about 10 px between the title's letters and the second line's (Details' cards had 4).
                secondSize.topMargin = dp(4);
                subtitle.setTextSize(10);
                subtitle.setTextColor(0xFFDCE3EE);
            }
            if (style == Style.POSTER) {
                secondSize.topMargin = dp(3);
                subtitle.setTextColor(SupernovaStyle.TEXT_SECONDARY);
            }
            caption.addView(subtitle, secondSize);
            if (style == Style.POSTER) {
                third = new TextView(c);
                third.setTextSize(PosterCaption.LINE_SP);
                third.setTextColor(SupernovaStyle.TEXT_SECONDARY);
                third.setIncludeFontPadding(false);
                third.setSingleLine(true);
                third.setEllipsize(TextUtils.TruncateAt.END);
                LinearLayout.LayoutParams thirdSize = new LinearLayout.LayoutParams(-1, -2);
                thirdSize.topMargin = dp(3);
                caption.addView(third, thirdSize);
                tick = new ImageView(c);
                tick.setImageDrawable(new WatchedTick());
                tick.setVisibility(View.GONE);
                FrameLayout.LayoutParams tickSize = new FrameLayout.LayoutParams(dp(16), dp(16),
                    Gravity.TOP | Gravity.END);
                tickSize.setMargins(0, dp(7), dp(7), 0);
                body.addView(tick, tickSize);
            }
            FrameLayout.LayoutParams captionParams =
                new FrameLayout.LayoutParams(-1, -2, style == Style.LIST ? Gravity.CENTER_VERTICAL : Gravity.BOTTOM);
            if (style == Style.POSTER)
                captionParams.height = dp(POSTER_CAPTION_DP);
            if (style == Style.ROW)
                captionParams.height = FrameLayout.LayoutParams.WRAP_CONTENT;
            if (style == Style.LIST) {
                caption.setPadding(0, 0, 0, 0);
                title.setSingleLine(true);
                title.setTextSize(15);
                captionParams.leftMargin = dp(120);
                captionParams.rightMargin = dp(30);
                caption.setBackground(null);
                TextView arrow = new TextView(c);
                arrow.setText("›");
                arrow.setTextColor(0xffa4b6c7);
                arrow.setTextSize(24);
                arrow.setGravity(Gravity.CENTER);
                body.addView(arrow, new FrameLayout.LayoutParams(dp(28), -1, Gravity.RIGHT));
            }
            body.addView(caption, captionParams);
            progress = new ProgressBar(c, null, android.R.attr.progressBarStyleHorizontal);
            progress.setMax(100);
            progress.setProgressTintList(
                ColorStateList.valueOf(0xFFFFFFFF)); // A6: no blue (RULES)
            progress.setProgressBackgroundTintList(ColorStateList.valueOf(0xff627386));
            FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(-1, dp(3), Gravity.BOTTOM);
            // Inset in the caption, never touching the ring (sheet).
            pp.setMargins(dp(8), 0, dp(8), dp(style == Style.POSTER || rowCard() ? 4 : 5));
            body.addView(progress, pp);
            progress.setVisibility(View.GONE);
            setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
            updateFocus();
        }

        @Override
        protected void drawableStateChanged() {
            super.drawableStateChanged();
            if (caption != null)
                updateFocus();
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            if (View.MeasureSpec.getMode(widthSpec) == View.MeasureSpec.EXACTLY
                && View.MeasureSpec.getSize(widthSpec) > 0)
                getChildAt(0).getLayoutParams().width = View.MeasureSpec.getSize(widthSpec);
            if (style == Style.POSTER) {
                int w = getChildAt(0).getLayoutParams().width;
                int poster = Math.round(w * 1.5f);
                getChildAt(0).getLayoutParams().height = poster + dp(POSTER_CAPTION_DP);
                image.getLayoutParams().height = poster;
            }
            super.onMeasure(widthSpec, heightSpec);
        }

        private int dp(int n) {
            return PreviewDialog.dp(getContext(), n);
        }

        /** #320: one row card everywhere: Home's, and the ones on Details' tabs. */
        private boolean rowCard() {
            return style == Style.ROW || style == Style.CONTINUE;
        }

        /** The dark fade under a row card's words; deeper over a picture that has words of its own. */
        public void deeperShade(boolean deeper) {
            int[] shade = deeper ? new int[] {0x00000000, 0xE6000000, 0xFF000000}
                                 : new int[] {0x00000000, 0xB3000000, 0xE6000000};
            caption.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, shade));
        }

        public TextView titleView() {
            return title;
        }

        public TextView subtitleView() {
            return subtitle;
        }

        public ProgressBar progressView() {
            return progress;
        }

        public void setLandscapeAspect(float ratio) {
            if (style == Style.CONTINUE && ratio > 0) {
                View body = getChildAt(0);
                body.getLayoutParams().height = Math.round(body.getLayoutParams().width / ratio);
            }
        }

        void updateFocus() {
            setPresentationFocus(showsFocus());
        }

        /**
         * R113 (owner, 12 Dec): a card held inside another (Details' landscape cards) takes its focus from its holder.
         * Every redraw of state (as when a long-press menu opens and the page's window loses focus) asked the inner
         * card, which is never focused itself, and the ring went while the menu was open.
         */
        boolean showsFocus() {
            if (isFocused())
                return true;
            return !isFocusable() && getParent() instanceof View && ((View) getParent()).isFocused();
        }

        public void setPresentationFocus(boolean focused) {
            if (focused)
                Diagnostics.focusedMedia(diagnosticMediaId);
            View unit = getChildAt(0);
            setForeground(null);
            // The artwork edge at rest, the thick white ring when focused (RULES §14).
            ArtworkEdge edge = new ArtworkEdge(getContext(), 6, focused);
            // R174: on a poster the shade stays over the artwork, never over the caption panel.
            if (style == Style.POSTER)
                edge.shadeAbove(dp(POSTER_CAPTION_DP));
            unit.setForeground(edge);
            // Cheap GPU alpha keeps Shield scrolling fluid. Captions are never softened.
            image.setAlpha(1f);
            // One row card size: 400 × 225, focused 440 × 248 (RULES §14).
            float scale = focused ? (style == Style.POSTER ? POSTER_FOCUS_SCALE : FOCUS_SCALE) : 1f;
            unit.animate().scaleX(scale).scaleY(scale).setDuration(140).start();
            title.setTextColor(style == Style.POSTER || rowCard() || focused ? Color.WHITE : 0xffc0ccd6);
            // Poster names remain accessible without permanently covering the artwork.
            caption.setVisibility(View.VISIBLE);
        }
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent) {
        return new ViewHolder(new Card(parent.getContext(), style));
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, Object item) {
        Card c = (Card) holder.view;
        c.diagnosticMediaId = item instanceof Video ? ((Video) item).getId()
            : item instanceof Tvshow ? ((Tvshow) item).getTvshowId()
                                                    : 0;
        Object identity = item instanceof Video ? "video:" + ((Video) item).getId()
            : item instanceof Tvshow ? "show:" + ((Tvshow) item).getTvshowId()
                                                : item;
        boolean sameItem = Objects.equals(identity, c.boundItem);
        c.boundItem = identity;
        Diagnostics.event("artwork_bind", "same_item", sameItem, "style",
            style.name(), "media_id", c.diagnosticMediaId, "reason", sameItem ? "metadata_rebind" : "identity_changed");
        if (!sameItem) {
            if (c.artworkTrace != null)
                c.artworkTrace.cancelled();
            Picasso.get().cancelRequest(c.image);
            c.image.setImageDrawable(null);
            c.requestedArtwork = null;
            c.artworkGeneration++;
        }
        c.artworkReady = true;
        c.hasArtwork = false;
        c.subtitle.setText("");
        c.subtitle.setVisibility(View.GONE);
        c.progress.setProgress(0);
        c.progress.setVisibility(View.GONE);
        Uri uri = null;
        boolean landscape = false;
        // Settings › Library › Hide spoilers: only an episode's own picture is blurred, never the show's.
        boolean spoiler = false;
        c.subtitle.setTextColor(0xffa4b6c7);
        if (item instanceof Box) {
            Box box = (Box) item;
            c.title.setText(box.getName());
            if (box.getBoxId() == Box.ID.DOCUMENTARIES)
                c.image.setImageResource(R.drawable.preview_documentaries);
            else if (box.getBitmap() != null)
                c.image.setImageBitmap(box.getBitmap());
            else if (box.getIconResId() > 0)
                c.image.setImageResource(box.getIconResId());
            c.hasArtwork = true;
        } else if (item instanceof Base) {
            Base b = (Base) item;
            c.title.setText(b.getName());
            uri = b.getPosterUri();
            if (item instanceof Video) {
                Video v = (Video) item;
                if ((style == Style.CONTINUE || style == Style.ROW || style == Style.LIST) && v.getPreviewBackdrop() != null) {
                    uri = v.getPreviewBackdrop();
                    landscape = true;
                }
                if (TextUtils.isEmpty(b.getName()))
                    c.title.setText(v.getFilenameNonCryptic());
                if (v instanceof Episode) {
                    Episode e = (Episode) v;
                    c.title.setText(e.getShowName());
                    c.subtitle.setText((v.getResumeMs() > 0 ? "Resume · " : "Up Next · ") + "S" + e.getSeasonNumber()
                        + " E" + e.getEpisodeNumber());
                    c.subtitle.setVisibility(View.VISIBLE);
                    if ((style == Style.CONTINUE || style == Style.ROW || style == Style.LIST) && e.getPictureUri() != null) {
                        uri = e.getPictureUri();
                        landscape = true;
                        spoiler = HideSpoilers.hides(c.getContext(), e);
                    }
                }
                if (style == Style.CONTINUE || style == Style.ROW || style == Style.LIST) {
                    c.progress.setVisibility(v.getResumeMs() > 0 ? View.VISIBLE : View.GONE);
                    c.progress.setProgress(progress(v.getResumeMs(), v.getDurationMs()));
                }
            }
        }
        c.setContentDescription(c.title.getText() + (c.subtitle.length() == 0 ? "" : ", " + c.subtitle.getText()));
        if ((style == Style.POSTER || style == Style.LIST) && item instanceof Base) {
            int year = item instanceof Movie ? ((Movie) item).getYear()
                : item instanceof Tvshow ? ((Tvshow) item).getYear()
                                             : 0;
            String detail = year >= 1800 && year <= Calendar.getInstance().get(Calendar.YEAR) + 5
                ? String.valueOf(year)
                : "";
            // An end year / ongoing marker needs reliable series-status metadata.
            if (item instanceof Tvshow) {
                Tvshow t = (Tvshow) item;
                if (t.getSeasonCount() > 0)
                    detail += (detail.isEmpty() ? "" : " · ") + t.getSeasonCount()
                        + (t.getSeasonCount() == 1 ? " season" : " seasons");
                if (t.getEpisodeCount() > 0)
                    detail += (detail.isEmpty() ? "" : " · ") + t.getEpisodeCount()
                        + (t.getEpisodeCount() == 1 ? " episode" : " episodes");
            }
            c.subtitle.setText(detail);
            c.subtitle.setVisibility(detail.isEmpty() ? View.INVISIBLE : View.VISIBLE);
        }
        c.setContentDescription(c.title.getText() + (c.subtitle.length() == 0 ? "" : ", " + c.subtitle.getText()));
        if (c.preferredArtwork != null && (style == Style.CONTINUE || style == Style.ROW || style == Style.LIST)) {
            uri = c.preferredArtwork;
            landscape = true;
            spoiler = false;
        }
        // D21: a poster whose kept file was replaced earlier goes straight to the replacement.
        uri = ArtworkRecovery.resolve(uri);
        // R24: a library poster reads its card-sized copy when it has one; R72: Home's row cards too.
        final Uri original = uri;
        final boolean sizedCopy = style == Style.POSTER || style == Style.ROW || style == Style.CONTINUE;
        if (sizedCopy)
            uri = CardPosters.request(uri, c.width, c.height);
        c.hasArtwork |= uri != null;
        c.updateFocus();
        boolean letterbox = style == Style.POSTER || (style == Style.CONTINUE || style == Style.ROW || style == Style.LIST) && !landscape;
        c.image.setScaleType(letterbox ? ImageView.ScaleType.FIT_CENTER : ImageView.ScaleType.CENTER_CROP);
        if (uri == null && c.requestedArtwork != null) {
            if (c.artworkTrace != null)
                c.artworkTrace.cancelled();
            Picasso.get().cancelRequest(c.image);
            c.requestedArtwork = null;
            c.artworkGeneration++;
            c.image.setImageDrawable(null);
            PagePictures.again(c.image, null);
        }
        final boolean blurred = spoiler;
        if (uri != null && (!uri.equals(c.requestedArtwork) || blurred != c.blurredArtwork)) {
            c.requestedArtwork = uri;
            c.blurredArtwork = blurred;
            final int generation = ++c.artworkGeneration;
            c.artworkReady = false;
            final long mediaId = item instanceof Video ? ((Video) item).getId()
                : item instanceof Tvshow ? ((Tvshow) item).getTvshowId()
                                                       : 0;
            final String surface = style == Style.CONTINUE || style == Style.ROW ? "home.row"
                : style == Style.LIST ? "library.list"
                : item instanceof Movie ? "movies.grid"
                                                           : "tv.grid";
            if (c.artworkTrace != null)
                c.artworkTrace.cancelled();
            final ArtworkTrace trace =
                new ArtworkTrace(mediaId, surface,
                    style == Style.POSTER ? "poster" : "landscape",
                    Diagnostics.sourceType(original));
            c.artworkTrace = trace;
            RequestCreator request;
            if (style == Style.POSTER) {
                request = posterRequest(uri, c.width, c.height);
            } else if (style == Style.ROW || style == Style.CONTINUE) {
                request = rowRequest(uri, c.width, c.height, letterbox);
            } else {
                request = Picasso.get().load(uri).resize(
                    style == Style.LIST ? Math.round(112 * c.getResources().getDisplayMetrics().density) : c.width,
                    c.height);
                if (letterbox)
                    request.centerInside();
                else
                    request.centerCrop();
            }
            final long asked = android.os.SystemClock.uptimeMillis();
            final com.archos.mediacenter.video.browser.adapters.object.Base recoverable =
                item instanceof com.archos.mediacenter.video.browser.adapters.object.Base
                    ? (com.archos.mediacenter.video.browser.adapters.object.Base) item
                    : null;
            // P37 (c): a library poster whose picture arrives after its card fades in (Picasso fades only what
            // wasn't already in memory); other cards keep their instant swap.
            // R24: no fade for a poster that arrives within 100 ms of its card; only a genuinely late one fades.
            HideSpoilers.guard(request, blurred);
            request.noPlaceholder();
            request.noFade();
            PagePictures.again(c.image, () -> request.into(c.image));
            request.into(c.image, new Callback() {
                @Override
                public void onSuccess() {
                    if (generation == c.artworkGeneration) {
                        c.artworkReady = true;
                        trace.ready("picasso_unspecified");
                        if (sizedCopy && lateFade(android.os.SystemClock.uptimeMillis() - asked)) {
                            c.image.setAlpha(0f);
                            c.image.animate().alpha(1f).setDuration(LATE_FADE_MS).start();
                        }
                    }
                }
                @Override
                public void onError(Exception error) {
                    if (generation != c.artworkGeneration)
                        return;
                    c.artworkReady = true;
                    c.requestedArtwork = null;
                    c.hasArtwork = c.image.getDrawable() != null;
                    c.updateFocus();
                    trace.failed(error, c.hasArtwork);
                    // D8: the kept file is gone; fetch it again from its source instead of leaving it blank.
                    ArtworkRecovery.recover(c.getContext(), recoverable, original, found -> {
                        if (generation != c.artworkGeneration || !c.isAttachedToWindow())
                            return;
                        c.requestedArtwork = found;
                        RequestCreator again = Picasso.get().load(found).resize(
                            style == Style.LIST ? Math.round(112 * c.getResources().getDisplayMetrics().density)
                                                : c.width,
                            c.height);
                        if (letterbox)
                            again.centerInside();
                        else
                            again.centerCrop();
                        HideSpoilers.guard(again, blurred);
                        again.noPlaceholder().noFade();
                        PagePictures.again(c.image, () -> again.into(c.image));
                        again.into(c.image, new Callback() {
                            @Override
                            public void onSuccess() {
                                c.hasArtwork = true;
                                c.updateFocus();
                            }

                            @Override
                            public void onError(Exception ignored) {
                            }
                        });
                    });
                }
            });
        }
    }

    /** R24: a poster that arrives later than this after its card asked for it fades in; sooner, it simply shows. */
    static final long LATE_MS = 100;
    static final long LATE_FADE_MS = 200;

    static boolean lateFade(long waitedMs) {
        return waitedMs > LATE_MS;
    }

    /**
     * R24: the one request a library poster makes, so a load-ahead fills the same memory entry the card then reads:
     * the card's size, letterboxed, in the lighter colour format (posters have no transparency).
     */
    static RequestCreator posterRequest(Uri uri, int width, int height) {
        return Picasso.get().load(uri).resize(width, height).centerInside().config(Bitmap.Config.RGB_565);
    }

    /**
     * R72: the one request a Home row card makes (the R24 cure for Home): the card's size, cropped for a landscape
     * picture and letterboxed for a poster, so a load-ahead fills the memory entry the card then reads.
     */
    static RequestCreator rowRequest(Uri uri, int width, int height, boolean letterbox) {
        RequestCreator request = Picasso.get().load(uri).resize(width, height);
        if (letterbox)
            request.centerInside();
        else
            request.centerCrop();
        return request;
    }

    private static Uri artworkOfShow(PreviewLibraryLoader.Entry entry) {
        boolean episode = entry.media instanceof Episode;
        return entry.backdrop != null || !episode ? entry.backdrop : ((Video) entry.media).getPreviewBackdrop();
    }

    /** R72: the picture a Home row card shows for an entry, as the card picks it; null when it has none. */
    static Uri rowArtwork(PreviewLibraryLoader.Entry entry, boolean[] landscape) {
        return rowArtwork(entry, landscape, false);
    }

    private static Uri rowArtwork(PreviewLibraryLoader.Entry entry, boolean[] landscape, boolean ofShow) {
        landscape[0] = false;
        if (!(entry.media instanceof Base))
            return null;
        Uri uri = ((Base) entry.media).getPosterUri();
        if (entry.media instanceof Video && ((Video) entry.media).getPreviewBackdrop() != null) {
            uri = ((Video) entry.media).getPreviewBackdrop();
            landscape[0] = true;
        }
        if (entry.media instanceof Episode && ((Episode) entry.media).getPictureUri() != null) {
            uri = ((Episode) entry.media).getPictureUri();
            landscape[0] = true;
        }
        Uri chosen = ofShow ? artworkOfShow(entry) : entry.backdrop;
        if (chosen != null) {
            uri = chosen;
            landscape[0] = true;
        }
        return ArtworkRecovery.resolve(uri);
    }

    /**
     * R72: loads a Home row card's picture ahead of its card (the next cards along, both ways, and the next row
     * down), at the card's size, into memory, and makes its card-sized copy if it has none.
     */
    public static void loadRowAhead(Context context, PreviewLibraryLoader.Entry entry) {
        loadRowAhead(context, entry, false);
    }

    public static void loadRowAhead(Context context, PreviewLibraryLoader.Entry entry, boolean ofShow) {
        if (context == null || entry == null)
            return;
        boolean[] landscape = new boolean[1];
        Uri uri = rowArtwork(entry, landscape, ofShow);
        if (uri == null)
            return;
        int width = PreviewDialog.dp(context, Card.ROW_WIDTH_DP);
        int height = PreviewDialog.dp(context, Card.ROW_PICTURE_DP);
        Uri card = CardPosters.request(uri, width, height);
        boolean spoiler = (ofShow ? artworkOfShow(entry) : entry.backdrop) == null && entry.media instanceof Episode
            && ((Episode) entry.media).getPictureUri() != null && HideSpoilers.hides(context, entry.media);
        HideSpoilers
            .guard(rowRequest(card, width, height, !landscape[0]).priority(Picasso.Priority.LOW), spoiler)
            .fetch();
    }

    /**
     * R24: loads a library poster ahead of its card (the rows below the screen), at the card's size, into memory, and
     * makes its card-sized copy if it has none.
     */
    public static void loadAhead(Context context, PreviewLibraryLoader.Entry entry) {
        if (context == null || entry == null || !(entry.media instanceof Base))
            return;
        Uri uri = ArtworkRecovery.resolve(((Base) entry.media).getPosterUri());
        if (uri == null)
            return;
        int width = PreviewDialog.dp(context, POSTER_WIDTH_DP);
        int height = PreviewDialog.dp(context, POSTER_HEIGHT_DP);
        Uri card = CardPosters.request(uri, width, height);
        posterRequest(card, width, height).priority(Picasso.Priority.LOW).fetch();
    }

    /** The artwork's frame, for a poster's marks. */
    public static FrameLayout artwork(ViewHolder holder) {
        return (FrameLayout) ((Card) holder.view).getChildAt(0);
    }

    /**
     * A library poster's caption (RULES §14; `library-pages/27`): line two the size or progress, line three follows
     * the sort. Its corner is {@code PosterMarks}'.
     */
    public static void bindLibraryCaption(ViewHolder holder, String second, String third, boolean watched) {
        Card c = (Card) holder.view;
        if (c.style != Style.POSTER)
            return;
        c.subtitle.setText(second == null ? "" : second);
        c.subtitle.setVisibility(View.VISIBLE);
        c.subtitle.setTextColor(SupernovaStyle.TEXT_SECONDARY);
        c.third.setText(third == null ? "" : third);
        c.third.setVisibility(View.VISIBLE);
        // The corner badge (RULES §14c): no bar, no separate tick.
        c.progress.setVisibility(View.GONE);
        c.tick.setVisibility(View.GONE);
        StringBuilder words = new StringBuilder(c.title.getText());
        if (second != null && !second.isEmpty())
            words.append(", ").append(second);
        if (third != null && !third.isEmpty())
            words.append(", ").append(third);
        if (watched)
            words.append(", watched");
        c.setContentDescription(words);
    }

    /** Row design A with the corner badge (RULES §14c): {@code fraction} watched so far, or the tick. */
    public static void bindRowCaption(ViewHolder holder, String line, float fraction, boolean watched) {
        Card c = (Card) holder.view;
        if (c.style != Style.ROW)
            return;
        c.subtitle.setText(line == null ? "" : line);
        c.subtitle.setVisibility(View.VISIBLE);
        c.progress.setVisibility(View.GONE);
        badge(c, fraction, watched);
        String words = c.title.getText() + (line == null || line.isEmpty() ? "" : ", " + line);
        c.setContentDescription(watched ? words + ", watched" : words);
    }

    private static void badge(Card c, float fraction, boolean watched) {
        com.archos.mediacenter.video.leanback.ProgressBadge.apply(
            (FrameLayout) c.getChildAt(0), fraction, watched,
            com.archos.mediacenter.video.leanback.ProgressBadge.SIZE_PX_1080);
    }

    /** The tick on a watched poster: a white disc with a dark tick (`library-pages/27`). */
    static final class WatchedTick extends android.graphics.drawable.Drawable {
        private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);

        @Override
        public void draw(Canvas canvas) {
            android.graphics.Rect b = getBounds();
            float r = Math.min(b.width(), b.height()) / 2f;
            paint.setStyle(android.graphics.Paint.Style.FILL);
            paint.setColor(0xF2FFFFFF);
            canvas.drawCircle(b.exactCenterX(), b.exactCenterY(), r, paint);
            paint.setStyle(android.graphics.Paint.Style.STROKE);
            paint.setStrokeWidth(r * .18f);
            paint.setStrokeCap(android.graphics.Paint.Cap.ROUND);
            paint.setStrokeJoin(android.graphics.Paint.Join.ROUND);
            paint.setColor(SupernovaStyle.FOCUS_TEXT);
            Path tick = new Path();
            tick.moveTo(b.left + r * .55f, b.top + r * 1.02f);
            tick.lineTo(b.left + r * .88f, b.top + r * 1.35f);
            tick.lineTo(b.left + r * 1.48f, b.top + r * .7f);
            canvas.drawPath(tick, paint);
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter filter) {
            paint.setColorFilter(filter);
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }
    }

    public void bindEntry(ViewHolder holder, PreviewLibraryLoader.Entry entry) {
        bindEntry(holder, entry, false);
    }

    /** #367, F20: {@code ofShow} puts the show's picture on an episode's card, where it has one. */
    public void bindEntry(ViewHolder holder, PreviewLibraryLoader.Entry entry, boolean ofShow) {
        Card card = (Card) holder.view;
        card.preferredArtwork = ofShow ? artworkOfShow(entry) : entry.backdrop;
        try {
            onBindViewHolder(holder, entry.media);
            bindSecondary(holder, entry);
        } finally {
            card.preferredArtwork = null;
        }
    }

    public static void bindSecondary(
        ViewHolder holder, PreviewLibraryLoader.Entry entry) {
        Card c = (Card) holder.view;
        if (entry.media instanceof Video) {
            LibraryHealth.State state =
                LibraryHealth.state(c.getContext(), (Video) entry.media);
            if (state != LibraryHealth.State.AVAILABLE) {
                c.subtitle.setText(LibraryHealth.message(state));
                c.subtitle.setVisibility(View.VISIBLE);
                c.setContentDescription(c.title.getText() + ", " + c.subtitle.getText());
                return;
            }
        }
        if (entry.secondary != null && !entry.secondary.isEmpty()) {
            c.subtitle.setText(entry.secondary);
            c.subtitle.setVisibility(View.VISIBLE);
            c.subtitle.setTextColor(0xffd6e2ec);
            c.setContentDescription(c.title.getText() + ", " + entry.secondary);
        }
    }

    @Override
    public void onUnbindViewHolder(ViewHolder holder) {
        Card c = (Card) holder.view;
        if (c.artworkTrace != null)
            c.artworkTrace.cancelled();
        c.artworkTrace = null;
        Picasso.get().cancelRequest(c.image);
        c.requestedArtwork = null;
        c.boundItem = null;
        c.artworkGeneration++;
        c.image.setImageDrawable(null);
        c.setContentDescription(null);
        c.title.setText("");
        c.subtitle.setText("");
        c.progress.setProgress(0);
    }
}
