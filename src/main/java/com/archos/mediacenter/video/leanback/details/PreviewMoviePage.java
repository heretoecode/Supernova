package com.archos.mediacenter.video.leanback.details;

import android.app.*;
import android.content.*;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Parcelable;
import android.os.SystemClock;
import android.text.TextUtils;
import android.text.format.Formatter;
import android.util.TypedValue;
import android.view.*;
import android.view.ViewParent;
import android.widget.*;
import androidx.appcompat.widget.AppCompatImageView;
import androidx.core.os.BundleCompat;
import androidx.core.widget.TextViewCompat;
import androidx.leanback.widget.*;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.browser.adapters.object.*;
import com.archos.mediacenter.video.diagnostics.ArtworkRequest;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.*;
import com.archos.mediacenter.video.leanback.LibraryChoices;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.*;
import com.archos.mediacenter.video.leanback.files.TitleCopy;
import com.archos.mediacenter.video.leanback.people.GuestNotice;
import com.archos.mediacenter.video.leanback.people.TagsList;
import com.archos.mediacenter.video.leanback.presenter.PreviewCardPresenter;
import com.archos.mediacenter.video.leanback.search.TitleMenu;
import com.archos.mediacenter.video.leanback.tvshow.TvshowActionAdapter;
import com.archos.mediacenter.video.metadata.OmdbSupplement;
import com.archos.mediacenter.video.people.Titles;
import com.archos.mediacenter.video.people.UserViews;
import com.archos.mediacenter.video.player.PlayerActivity;
import com.archos.mediacenter.video.player.TitleBlockLine;
import com.archos.mediacenter.video.streaming.StreamingActionPresenter;
import com.archos.mediacenter.video.streaming.StreamingActions;
import com.archos.mediacenter.video.streaming.StreamingRepository;
import com.archos.mediacenter.video.streaming.PreviewProviderIcons;
import com.archos.mediacenter.video.utils.PlayUtils;
import com.archos.mediacenter.video.utils.SubtitleDiscovery;
import com.archos.mediacenter.video.utils.VideoMetadata;
import com.archos.mediacenter.video.utils.WhileOnScreen;
import com.archos.mediascraper.*;
import com.squareup.picasso.Callback;
import com.squareup.picasso.NetworkPolicy;
import com.squareup.picasso.RequestCreator;
import com.squareup.picasso.Picasso;
import java.io.File;
import java.text.NumberFormat;
import java.util.*;
import java.util.SortedMap;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.*;
import org.json.JSONArray;
import org.json.JSONObject;

/** Presentation over the existing details fragment: playback, edits and deletion keep native handlers. */
public final class PreviewMoviePage extends ScrollView {
    private final LinearLayout body, cast, crew, details, related, trailers;
    private final ConnectedDetailsPanel sectionFrame;
    private final WholeRows reading;
    private final LinearLayout heroPage, tabBar, information;
    private final CinematicCard detailsCard;
    private final ImageView cardArtwork;
    private final FrameLayout lower;
    private final List<TextView> sectionTabs = new ArrayList<>();
    private String activeSection = "Details";
    private String boundTitle = "";
    private int versionCount;
    private final List<PreviewEpisodeRow> episodeRows = new ArrayList<>();
    private final List<PreviewLandscapeCard> landscapeCards = new ArrayList<>(), extraCards = new ArrayList<>();
    private final TextView title, meta, plot, heroLine, play, trailer, context, moreButton, matchMetadata;
    private final LinearLayout pills;
    /** #364: what Seerr knows of this title; the button and the pill of one that isn't in the library. */
    private final PageRequests requests;
    private TextView outsideButton;
    private com.archos.mediacenter.video.leanback.requests.StatePill outsidePill;
    /** Next-episode label above the logo (owner, 25 Nov; placement A; BRIEF_0158_B › Next episode on the hero). */
    private final TextView nextEpisode;
    private final LinearLayout providerActions;
    private TextView versions;
    private java.util.function.Consumer<View> chooseVersions = anchor -> {
    };
    private Dialog moreDialog;
    private final Map<Integer, Action> moreRows = new HashMap<>();
    private ObjectAdapter observedActions;
    private final StreamingActionPresenter providerPresenter =
        new StreamingActionPresenter();
    private final List<Presenter.ViewHolder> providerHolders = new ArrayList<>();
    private final ObjectAdapter.DataObserver actionObserver = new ObjectAdapter.DataObserver() {
        public void onChanged() {
            renderProviders();
        }
        public void onItemRangeChanged(int start, int count) {
            renderProviders();
        }
        public void onItemRangeInserted(int start, int count) {
            renderProviders();
        }
        public void onItemRangeRemoved(int start, int count) {
            renderProviders();
        }
    };
    private final Supplier<ObjectAdapter> actions;
    private final Consumer<Action> action;
    private Video movie;
    private Tvshow show;
    private int seasonNumber = -1;
    private boolean compactCard;
    private SharedMetadata.Facts latestSummary;
    private Runnable showPlay;
    private LinearLayout episodes;
    private BaseTags tags;
    private final Map<String, ImageView> portraits = new HashMap<>();
    private List<ScraperTrailer> trailerList = Collections.emptyList();
    private Snapshot snapshot;
    private PreviewDetailsData.Result enrichment;
    private Future<?> enrichmentTask;
    private String enrichmentKey = "";
    private int enrichmentGeneration;
    private JSONObject remoteDetails;
    private String remoteKind;
    private long remoteId;
    private final List<Presenter.ViewHolder> cards = new ArrayList<>();
    private PreviewDetailsData.Result pendingEnrichment;
    private int pendingEnrichmentGeneration;
    private boolean enrichmentDeliveryScheduled;
    private final Runnable deliverEnrichment = () -> {
        enrichmentDeliveryScheduled = false;
        PreviewDetailsData.Result result = pendingEnrichment;
        pendingEnrichment = null;
        if (result != null)
            applyEnrichment(result, pendingEnrichmentGeneration);
    };

    /** Cached sections completed within one frame enter as one coherent update. Slow I/O never blocks Back. */
    private void enqueueEnrichment(PreviewDetailsData.Result result, int generation) {
        if (generation != enrichmentGeneration)
            return;
        if (pendingEnrichmentGeneration != generation)
            pendingEnrichment = null;
        pendingEnrichmentGeneration = generation;
        pendingEnrichment = PreviewDetailsData.merge(pendingEnrichment, result);
        if (!enrichmentDeliveryScheduled) {
            enrichmentDeliveryScheduled = true;
            postOnAnimation(deliverEnrichment);
        }
    }

    private String informationSignature = "", peopleSignature = "", receptionSignature = "";
    private DetailsBlueprintPanel informationPanel;
    private Picasso artworkLoader;
    private String artworkUri, failedArtworkUri;
    private boolean artworkReady;
    private long openedAt, artworkRetryAfter;
    private final PreviewCardPresenter presenter = new PreviewCardPresenter(PreviewCardPresenter.Style.CONTINUE);

    public PreviewMoviePage(Context c, Supplier<ObjectAdapter> actions, Consumer<Action> action) {
        super(c);
        // R360: what a page keeps while Android has taken it away is kept under its name.
        setId(R.id.details_page);
        WhileOnScreen.beforeEachPicture(this, () -> {
            comeBack();
            return true;
        });
        setBackground(new PreviewUtilityBackground(c));
        this.actions = actions;
        this.action = action;
        setFillViewport(true);
        setVerticalScrollBarEnabled(false);
        setFocusable(false);
        setFocusableInTouchMode(false);
        setSmoothScrollingEnabled(false);
        setClipToPadding(false);
        setClipChildren(false);
        body = new LinearLayout(c);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(0, 0, 0, dp(24));
        body.setClipChildren(false);
        addView(body);
        heroPage = new LinearLayout(c);
        heroPage.setOrientation(LinearLayout.VERTICAL);
        heroPage.setPadding(0, dp(24), 0, 0);
        heroPage.setClipChildren(false);
        body.addView(heroPage, new LinearLayout.LayoutParams(-1, dp(488)));
        detailsCard = new CinematicCard(c);
        detailsCard.setTag("semantic:details.card");
        heroPage.addView(detailsCard, new LinearLayout.LayoutParams(-1, 0, 1));
        cardArtwork = new ImageView(c);
        cardArtwork.setScaleType(ImageView.ScaleType.CENTER_CROP);
        detailsCard.addView(cardArtwork, new FrameLayout.LayoutParams(-1, -1));
        detailsCard.addTextScrim();
        // One hero, one text block (RULES §14d): the same anchored-to-the-foot layout as Home's hero.
        com.archos.mediacenter.video.leanback.HeroText heroText =
            new com.archos.mediacenter.video.leanback.HeroText(c, detailsCard);
        heroText.copy.setTag("details.copy");
        nextEpisode = NextEpisodeLabel.create(c);
        heroText.label(nextEpisode, dp(NextEpisodeLabel.LABEL_DP));
        title = text("", 30);
        // R238 (owner, 18 Dec): Home's hero in fact: the same name style, box, sizes and widths.
        com.archos.mediacenter.video.leanback.HeroText.styleTitle(title);
        heroText.logo(title, -1, titleBox());
        // R220 / R242: no name as a stand-in while the logo loads; the logo fades in, or the name once there is none.
        OfficialTitleArtwork.quietWhileLoading(title);
        // The optional title line ("Season 2 · Episode 8 · Title") sits above the facts line (RULES §14d).
        context = text("", 13);
        context.setTextColor(0xffe1e9ef);
        context.setMaxLines(1);
        context.setEllipsize(TextUtils.TruncateAt.END);
        heroText.titleLine(context);
        meta = text("", 18);
        meta.setTag("details.hero.facts");
        // R238: Home's facts line padding.
        meta.setPadding(0, dp(4), 0, dp(4));
        meta.setSingleLine(true);
        meta.setEllipsize(TextUtils.TruncateAt.END);
        heroText.facts(meta, true);
        pills = new LinearLayout(c);
        pills.setVisibility(GONE);
        heroText.withFacts(pills);
        heroPeople = new com.archos.mediacenter.video.leanback.people.HeroPeople(c, this::titleKey);
        heroText.withFacts(heroPeople);
        // The full synopsis feeds the Details tab; the card itself shows the hero line (tagline, else a
        // two-line synopsis), the same as the Home hero (owner, 3 Nov 2026).
        plot = text("", 14);
        plot.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int d) {
            }

            public void onTextChanged(CharSequence s, int a, int b, int d) {
            }

            public void afterTextChanged(android.text.Editable e) {
                updateHeroLine();
            }
        });
        heroLine = text("", 16);
        heroLine.setTag("details.hero.line");
        com.archos.mediacenter.video.leanback.HeroText.styleDescription(heroLine);
        heroText.description(heroLine, Math.min(dp(440), getResources().getDisplayMetrics().widthPixels - dp(84)));
        matchMetadata = button("Match Metadata", () -> {
            Action match = matchingAction();
            if (match != null && !GuestNotice.locks(getContext()))
                action.accept(match);
        });
        matchMetadata.setVisibility(GONE);
        heroText.beforeButtons(matchMetadata, dp(38));
        LinearLayout buttons = new LinearLayout(c);
        buttons.setTag("details.actions");
        buttons.setClipChildren(false);
        heroText.buttons(buttons, -2);
        trailer = button("Play Trailer", this::chooseTrailer);
        trailer.setVisibility(GONE);
        requests = new PageRequests(c, this::requestsChanged);
        play = button("Play", this::play);
        buttons.addView(play);
        providerActions = new LinearLayout(c);
        providerActions.setClipChildren(false);
        buttons.addView(providerActions);
        moreButton = button("More", this::more);
        margin(buttons, moreButton);
        versions = button("Versions", () -> chooseVersions.accept(versions));
        versions.setVisibility(GONE);
        tabBar = new PreviewToolbar(c);
        tabBar.setClipChildren(false);
        LinearLayout.LayoutParams tabsSize = new LinearLayout.LayoutParams(-1, dp(44));
        tabsSize.topMargin = dp(14);
        sectionFrame = new ConnectedDetailsPanel(c);
        LinearLayout.LayoutParams sectionSize = new LinearLayout.LayoutParams(-1, dp(220));
        sectionSize.topMargin = TAB_GAP;
        body.addView(sectionFrame, sectionSize);
        ((PreviewToolbar)tabBar).setConnected(true);
        tabBar.setPadding(0, 0, 0, 0);
        tabsSize.topMargin = 0;
        sectionFrame.addView(tabBar, tabsSize);
        episodes = section("Episodes");
        cast = section("Cast");
        crew = section("Crew");
        details = section("Details");
        related = section("More Like This");
        trailers = section("Extras");
        lower = new FrameLayout(c);
        lower.setClipChildren(false);
        reading = new WholeRows(c, PreviewMoviePage::isTabHeading);
        reading.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> revealContentFocus());
        reading.setTag("details.reading.overflow");
        reading.setPadding(0, dp(6), 0, dp(8));
        reading.addView(lower, new ScrollView.LayoutParams(-1, -2));
        sectionFrame.addView(reading, new LinearLayout.LayoutParams(-1, 0, 1));
        information = new LinearLayout(c);
        information.setOrientation(LinearLayout.HORIZONTAL);
        lower.addView(information, new FrameLayout.LayoutParams(-1, -1));
        for (LinearLayout section : new LinearLayout[] {cast, crew, details}) {
            View wrapper = (View)section.getParent();
            body.removeView(wrapper);
            if (section == details) {
                wrapper.setPadding(0, 0, 0, 0);
                details.setPadding(0, 0, 0, 0);
                information.addView(wrapper, new LinearLayout.LayoutParams(-1, -1));
                details.setLayoutParams(new LinearLayout.LayoutParams(-1, -1));
            }
        }
        for (LinearLayout section : new LinearLayout[] {episodes, related, trailers}) {
            View wrapper = (View)section.getParent();
            body.removeView(wrapper);
            lower.addView(wrapper, new FrameLayout.LayoutParams(-1, -2));
        }
        ((View)cast.getParent()).setVisibility(GONE);
        ((View)crew.getParent()).setVisibility(GONE);
        rebuildTabs();
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int available = View.MeasureSpec.getSize(heightSpec);
        if (available > 0 && heroPage != null) {
            int viewport = Math.max(0, available - getPaddingTop() - getPaddingBottom());
            boolean compact = viewport < dp(380);
            compactCard = compact;
            // H1 (owner's 0.158 review): the Home hero's size and place, 1776 x 820 at 1080p, its top at the same
            // height as Home's, so going from the Home hero into Details the card stays put.
            int heroTop = compact ? dp(12) : Math.max(0, TvLayout.heroTop(getContext()) - getPaddingTop());
            int heroCard = compact ? Math.max(dp(160), viewport - dp(110)) : TvLayout.heroHeight(getContext());
            int heroHeight = heroTop + heroCard + dp(12);
            heroPage.setPadding(0, heroTop, 0, 0);
            LinearLayout.LayoutParams cardSize = (LinearLayout.LayoutParams) detailsCard.getLayoutParams();
            cardSize.width = compact ? -1 : TvLayout.heroWidth(getContext());
            // R183 (owner, 14 Dec: Details' card measured 843 px tall): exactly the one hero height, 820 at 1080p.
            cardSize.height = compact ? 0 : heroCard;
            cardSize.weight = compact ? 1 : 0;
            cardSize.gravity = Gravity.CENTER_HORIZONTAL;
            // DT3: heroPage is as wide as the screen, so the hero sits inside its parent's bounds (never clipped).
            cardSize.leftMargin = compact ? pageMargin() : 0;
            cardSize.rightMargin = compact ? pageMargin() : 0;
            LinearLayout.LayoutParams tabs = (LinearLayout.LayoutParams)tabBar.getLayoutParams();
            tabs.topMargin = 0;
            int cardHeight = heroHeight - heroPage.getPaddingTop() - heroPage.getPaddingBottom() - dp(12);
            ViewGroup copy = detailsCard.findViewWithTag("details.copy");
            if (compact) {
                copy.setPadding(dp(24), dp(8), dp(24), dp(8));
                copy.getLayoutParams().width = -1;
                title.getLayoutParams().width = Math.round(
                    (View.MeasureSpec.getSize(widthSpec) - 2 * pageMargin()) * .49f);
                title.getLayoutParams().height = Math.max(dp(40), Math.round(cardHeight * .24f));
                title.setMaxLines(1);
                TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(title, 18, 24, 1,
                                                                           TypedValue.COMPLEX_UNIT_SP);
                LinearLayout.LayoutParams synopsis = (LinearLayout.LayoutParams)heroLine.getLayoutParams();
                synopsis.topMargin = dp(4);
            } else {
                // R238 (owner, 18 Dec): Home's hero exactly: its 64 px inset, box, sizes and widths (HeroText);
                // only the buttons differ. The block's padding is HeroText's own, not re-set here.
                copy.setPadding(heroPx(64), heroPx(36), heroPx(48), heroPx(56));
                title.getLayoutParams().width = -1;
                title.setMaxLines(2);
                TextViewCompat.setAutoSizeTextTypeUniformWithConfiguration(title, 18, 30, 1,
                                                                           TypedValue.COMPLEX_UNIT_SP);
                com.archos.mediacenter.video.leanback.HeroText.fit(copy, heroLine, cardSize.width);
            }
            heroLine.getLayoutParams().height = -2;
            View actions = detailsCard.findViewWithTag("details.actions");
            actions.setPadding(0, compact ? dp(3) : 0, 0, compact ? dp(3) : 0);
            if (latestSummary != null)
                bindSummary();
            // Navigation measures the stage twice. Resolve before child measurement,
            // not from an intermediate layout size, so the lower-content teaser stays visible.
            if (heroPage.getLayoutParams().height != heroHeight)
                heroPage.getLayoutParams().height = heroHeight;
            // R179 (owner, 14 Dec): the line exactly 12 px under the boxes, as under every tab row (it was 22).
            tabBar.getLayoutParams().height = dp(Math.round(SupernovaStyle.SMALL_BOX_HEIGHT_DP)) + tabGap()
                + LiftedPenLine.height(getContext());
            // R233 (owner, 18 Dec): the tab words' top 44 px under the hero's foot, Home's first heading's place.
            ((LinearLayout.LayoutParams)sectionFrame.getLayoutParams()).topMargin = TAB_GAP;
            // The frame runs from where the tabs land (under the bar and the hero's foot) to 4 % above the foot; a tab
            // of rows runs to the foot itself, under its fade (#320).
            int foot = activeSection.equals("Details") ? Math.round(available * .04f) : 0;
            sectionFrame.getLayoutParams().height = Math.max(dp(90), available - tabAnchor(available) - foot);
            if (lower != null)
                lower.getLayoutParams().height =
                    activeSection.equals("Details")
                        ? Math.max(1, sectionFrame.getLayoutParams().height - tabBar.getLayoutParams().height -
                                          reading.getPaddingTop() - reading.getPaddingBottom())
                        : LayoutParams.WRAP_CONTENT;
        }
        // DT3 (BRIEF_0158_C item 12): every container from the page down to the rows is as wide as the screen; the
        // 4 % margin is padding on the innermost containers (tabs, Details text, section content), so no parent is
        // ever narrower than the hero or a row it holds and nothing can be cut at the sides.
        body.setPadding(0, 0, 0, activeSection.equals("Details") ? Math.round(available * .04f) : 0);
        applyPageMargins();
        super.onMeasure(widthSpec, heightSpec);
        // Resolve provider geometry during measurement so the first rendered frame matches Play.
        // R178: exactly Play's height (the one 66 px small box); the old 44 dp floor made it taller.
        int actionHeight = play.getMeasuredHeight() > 0 ? play.getMeasuredHeight()
                                                        : dp(Math.round(SupernovaStyle.SMALL_BOX_HEIGHT_DP));
        boolean changed = false;
        for (int n = 0; n < providerActions.getChildCount(); n++) {
            View provider = providerActions.getChildAt(n);
            ViewGroup.LayoutParams size = provider.getLayoutParams();
            if (size.height != actionHeight) {
                size.height = actionHeight;
                provider.setLayoutParams(size);
                changed = true;
            }
        }
        if (changed)
            super.onMeasure(widthSpec, heightSpec);
    }

    @Override
    protected void onScrollChanged(int left, int top, int oldLeft, int oldTop) {
        super.onScrollChanged(left, top, oldLeft, oldTop);
        ViewParent parent = getParent();
        while (parent != null) {
            if (parent instanceof TopNavigation) {
                // DETAILS.md › Behind the top bar: the bar stays over the dimmed, fading content (never hidden).
                ((TopNavigation)parent).setDetailsScrolled(top > 0);
                ((TopNavigation)parent).setDetailsExpanded(false);
                break;
            }
            parent = parent.getParent();
        }
        fadeHeroButtonsUnderBar();
        invalidate();
    }

    /**
     * R122 (owner, 114319–114402: "Play ··· More" sharp behind the top bar's words): the hero's buttons fade out as
     * they pass up under the bar, so behind it they are never legible, only the dimmed page is.
     */
    private void fadeHeroButtonsUnderBar() {
        View actions = findViewWithTag("details.actions");
        if (actions == null || actions.getHeight() == 0)
            return;
        Rect place = new Rect();
        actions.getDrawingRect(place);
        offsetDescendantRectToMyCoords(actions, place);
        int top = place.top - getScrollY();
        int bottom = place.bottom - getScrollY();
        float alpha = heroButtonsAlpha(top, bottom,
                                       com.archos.mediacenter.video.leanback.TvLayout.heroTop(getContext()));
        if (actions.getAlpha() != alpha)
            actions.setAlpha(alpha);
    }

    /** R122: whole below the bar, none once the row reaches it, in between as it slides under. Pure, for tests. */
    static float heroButtonsAlpha(int top, int bottom, int barBottom) {
        if (top >= barBottom)
            return 1f;
        if (bottom <= barBottom)
            return 0f;
        return (bottom - barBottom) / (float)Math.max(1, bottom - top);
    }

    /** Reuse the real title/logo; no second asynchronous request or focus target. */
    @Override
    protected void dispatchDraw(Canvas canvas) {
        // DETAILS.md (21 Nov): no title or logo is repeated when scrolled; content runs on behind the top bar.
        float progress = 0;
        int content = canvas.save();
        if (progress > 0)
            canvas.clipRect(0, getScrollY() + Math.round(getHeight() / 6f) * progress, getWidth(),
                            getScrollY() + getHeight());
        super.dispatchDraw(canvas);
        canvas.restoreToCount(content);
        if (title == null || title.getWidth() == 0 || title.getHeight() == 0)
            return;
        if (progress <= 0)
            return;
        float scale = Math.min(dp(220) / (float)title.getWidth(), dp(40) / (float)title.getHeight());
        int saved = canvas.save();
        canvas.translate(body.getPaddingLeft(), getScrollY() + Math.round(getHeight() * .04f));
        canvas.scale(scale, scale);
        int layer = canvas.saveLayerAlpha(0, 0, title.getWidth(), title.getHeight(), Math.round(255 * progress));
        title.draw(canvas);
        canvas.restoreToCount(layer);
        canvas.restoreToCount(saved);
    }

    static float compactTitleProgress(int scroll, int titleBottom, int transition) {
        return Math.max(0f, Math.min(1f, (scroll - titleBottom) / (float)Math.max(1, transition)));
    }

    @Override
    protected int computeScrollDeltaToGetChildRectOnScreen(Rect rect) {
        Rect safe = new Rect(rect);
        if (heroPage != null && rect.top >= heroPage.getBottom() - dp(44))
            safe.top -= dp(48);
        return super.computeScrollDeltaToGetChildRectOnScreen(safe);
    }

    public static final long TAB_SETTLE_MS = 8000;

    /** One master order, each tab shown or hidden, never moved (owner, 12 Nov 2026; notes §29). */
    private static final List<String> TABS = Arrays.asList("Details", "Episodes", "Extras", "More Like This");

    private final Runnable settleTabs = this::rebuildTabs;

    private List<String> tabsWithSomethingToShow() {
        List<String> labels = new ArrayList<>();
        labels.add("Details");
        if (show != null || movie instanceof Episode && (!episodesKnown || !episodeRows.isEmpty())
            || "tv".equals(remoteKind))
            labels.add("Episodes");
        // Tabs never pop in (RULES §4): while the title's data is still arriving the whole set is drawn; a tab
        // that is still empty once it has had time to load hides (the rest close up).
        long settling = everythingKnown() ? 0 : openedAt + TAB_SETTLE_MS - SystemClock.elapsedRealtime();
        removeCallbacks(settleTabs);
        if (settling > 0)
            postDelayed(settleTabs, settling);
        if (hasPlayableExtras() || settling > 0 && !(enrichment != null && enrichment.extrasLoaded))
            labels.add("Extras");
        if (!landscapeCards.isEmpty() || settling > 0 && !(enrichment != null && enrichment.relatedLoaded))
            labels.add("More Like This");
        return labels;
    }

    /**
     * Shows the tabs that have something to show, hides the rest. A tab that stays is the same tab, so the remote
     * stays on it; one that hides under the remote first hands it to the tab that opens (R358).
     */
    private void rebuildTabs() {
        List<String> labels = tabsWithSomethingToShow();
        List<String> shown = new ArrayList<>();
        for (TextView tab : sectionTabs)
            shown.add(sectionOf(tab));
        String open = labels.contains(activeSection) ? activeSection : labels.get(0);
        if (labels.equals(shown) && tabOf(open).isSelected())
            return;
        for (String label : labels)
            if (!shown.contains(label))
                addTab(label);
        for (TextView tab : new ArrayList<>(sectionTabs)) {
            if (labels.contains(sectionOf(tab)))
                continue;
            if (tab.isFocused())
                tabOf(open).requestFocus();
            sectionTabs.remove(tab);
            tabBar.removeView(tab);
        }
        showSection(open, false);
    }

    private static String sectionOf(TextView tab) {
        return String.valueOf(tab.getTag()).substring("section:".length());
    }

    private TextView tabOf(String label) {
        for (TextView tab : sectionTabs)
            if (sectionOf(tab).equals(label))
                return tab;
        return null;
    }

    /** The open tab, whether or not the remote is on it. */
    private TextView openTab() {
        TextView open = tabOf(activeSection);
        return open != null || sectionTabs.isEmpty() ? open : sectionTabs.get(0);
    }

    private void addTab(String label) {
        int place = 0;
        while (place < sectionTabs.size() && TABS.indexOf(sectionOf(sectionTabs.get(place))) < TABS.indexOf(label))
            place++;
        TextView tab = button(label, () -> showSection(label, true));
        // R27 (owner, 10 Dec): the one tab row's words: Files' size and regular weight (was 12 sp).
        tab.setTextSize(com.archos.mediacenter.video.leanback.PageTabs.TEXT_SP * TvLayout.scale(getContext()));
        tab.setSingleLine(true);
        PreviewIcon.apply(tab,
                          label.equals("Details")    ? "info"
                          : label.equals("Extras")   ? "play"
                          : label.equals("Episodes") ? "tv"
                                                     : "recommendation",
                          Math.round(com.archos.mediacenter.video.leanback.PageTabs.ICON
                                     * TvLayout.scale(getContext())));
        tab.setCompoundDrawablePadding(Math.round(PreviewDialog.dp(getContext(),
            com.archos.mediacenter.video.leanback.PageTabs.ICON_GAP_DP) * TvLayout.scale(getContext())));
        tab.setTag("section:" + label);
        tab.setContentDescription(label);
        // Approved global button style: tab icons follow the text colour (white at rest, black on the white focus box).
        SupernovaStyle.applyButton(tab, SupernovaStyle.Surface.STANDARD);
        tab.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL));
        tab.setBackground(null);
        // P15: no tab is wider than its icon and word (the Details tab had a minimum width, so its icon sat far
        // from its word). P16/P17: every tab is the small box (RULES §3), at the top of the row, with a clear gap
        // above the line.
        // A Button's default style keeps it at least 88 dp wide, which spread the short "Details" tab out.
        tab.setMinWidth(0);
        tab.setMinimumWidth(0);
        // P73 (REVIEW_0158_18): the hero buttons' 9 px top and bottom padding left 8 px of a 26 px box for the
        // letters, cutting their feet off. The tab is the small box: side padding only, letters centred.
        tab.setIncludeFontPadding(false);
        tab.setPadding(dp(Math.round(SupernovaStyle.SMALL_BOX_SIDE_DP)), 0,
                       dp(Math.round(SupernovaStyle.SMALL_BOX_SIDE_DP)), 0);
        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(-2, dp(Math.round(SupernovaStyle.SMALL_BOX_HEIGHT_DP)));
        lp.gravity = Gravity.TOP;
        // R180: boxes 16 px apart, as on every tab row.
        lp.rightMargin = com.archos.mediacenter.video.leanback.PageTabs.boxGap(getContext());
        tabBar.addView(tab, place, lp);
        tab.setForeground(null);
        if (Build.VERSION.SDK_INT >= 26)
            tab.setDefaultFocusHighlightEnabled(false);
        if (TvLayout.width(getContext()) < 780) {
            tab.setTextSize(10 * TvLayout.scale(getContext()));
            tab.setPadding(dp(8), 0, dp(8), 0);
        }
        tab.setOnFocusChangeListener((v, focused) -> {
            if (focused)
                showSection(label, false);
            post(this::paintSectionTabs);
            sectionFrame.invalidate();
        });
        sectionTabs.add(place, tab);
    }

    /** The one tab look (PageTabs, #321): white where the remote is, the open tab's soft grey box otherwise. */
    private void paintSectionTabs() {
        for (TextView tab : sectionTabs) {
            boolean focused = tab.isFocused();
            boolean open = ("section:" + activeSection).equals(tab.getTag());
            tab.setBackground(com.archos.mediacenter.video.leanback.PageTabs.box(getContext(), focused, open));
            int ink = com.archos.mediacenter.video.leanback.PageTabs.ink(focused, open);
            tab.setTextColor(ink);
            SupernovaStyle.inkIcons(tab, ink);
        }
        sectionFrame.invalidate();
    }

    /**
     * On a tab the page scrolls so the hero's foot (about 56 px at 1080p) peeks out under the top bar (112 px) above
     * the tabs (DETAILS.md › Whole page); nothing of the title or logo is repeated.
     */
    private int expandedScrollTarget() {
        if (sectionFrame == null || sectionFrame.getHeight() <= 0)
            return Math.max(0, sectionFrame.getTop() + getPaddingTop() - Math.round(getHeight() / 6f));
        Rect frame = new Rect(0, 0, sectionFrame.getWidth(), sectionFrame.getHeight());
        offsetDescendantRectToMyCoords(sectionFrame, frame);
        return Math.max(0, frame.top - tabAnchor(getHeight()));
    }

    /** Where the tab frame's top lands on screen once a tab is open: the bar, the hero's foot, the frame's margin. */
    private int tabAnchor(int height) {
        return Math.round((TOP_BAR_PX_1080P + HERO_FOOT_PX_1080P) * height / 1080f) + TAB_GAP;
    }

    /** R233: no extra gap above the tab row (it was 22 dp); the hero's own 12 dp foot gap is Home's. */
    static final int TAB_GAP = 0;

    /** The top bar's height and the hero foot left showing on a tab, at 1080p. */
    static final int TOP_BAR_PX_1080P = 112;
    static final int HERO_FOOT_PX_1080P = 56;

    /** Each tab's reading position and last focused item, so going back returns there (focus audit F4, F5). */
    private final java.util.Map<String, Integer> readingBySection = new java.util.HashMap<>();
    private final java.util.Map<String, View> focusBySection = new java.util.HashMap<>();
    private boolean watchingSections, switchingSection;

    private void watchSections() {
        if (watchingSections)
            return;
        watchingSections = true;
        WhileOnScreen.focusMoves(this, (before, after) -> {
            if (!switchingSection && after != null && inside(after, lower))
                focusBySection.put(activeSection, after);
        });
    }

    private boolean focusRemembered(String label) {
        View last = focusBySection.get(label);
        return last != null && last.isAttachedToWindow() && last.isShown() && last.requestFocus();
    }

    private void showSection(String label, boolean enter) {
        watchSections();
        switchingSection = true;
        try {
            switchSection(label, enter);
        } finally {
            switchingSection = false;
            paintSectionTabs();
        }
    }

    private void switchSection(String label, boolean enter) {
        Diagnostics.uiState("details", label, "details", "none", "none",
                                                                     movie != null  ? movie.getId()
                                                                     : show != null ? show.getTvshowId()
                                                                                    : remoteId);
        if (!activeSection.equals(label)) {
            readingBySection.put(activeSection, reading.getScrollY());
            Integer offset = readingBySection.get(label);
            reading.scrollTo(0, offset == null ? 0 : offset);
            if (offset != null && offset > 0)
                reading.post(() -> reading.scrollTo(0, offset));
        }
        activeSection = label;
        reading.rows(label.equals("Episodes") ? episodes : label.equals("Extras") ? trailers
                     : label.equals("More Like This") ? related : null);
        lower.getLayoutParams().height =
            label.equals("Details") ? LayoutParams.MATCH_PARENT : LayoutParams.WRAP_CONTENT;
        lower.requestLayout();
        for (LinearLayout section : new LinearLayout[] {episodes, related, trailers})
            ((View)section.getParent())
                .setVisibility(label.equals(section == episodes  ? "Episodes"
                                            : section == related ? "More Like This"
                                                                 : "Extras")
                                   ? VISIBLE
                                   : GONE);
        information.setVisibility(label.equals("Details") ? VISIBLE : GONE);
        for (TextView tab : sectionTabs) {
            boolean selected = ("section:" + label).equals(tab.getTag());
            tab.setSelected(selected);
            if (selected) {
                ((PreviewToolbar)tabBar).setSelectedSegment(tab);
                sectionFrame.selected(tab);
            }
        }
        if (enter) {
            scrollTo(0, expandedScrollTarget());
            if (focusRemembered(label))
                return;
            if (label.equals("Episodes"))
                focusNextEpisode();
            else if (label.equals("Extras") && !extraCards.isEmpty())
                extraCards.get(0).requestFocus();
            else if (!label.equals("Details"))
                lower.requestFocus();
        }
    }

    /** The remote's row stands whole on the page after it is laid out anew (WholeRows). */
    private void revealContentFocus() {
        View focused = findFocus();
        if (focused == null || !inside(focused, lower))
            return;
        Rect rect = new Rect(0, 0, focused.getWidth(), focused.getHeight());
        lower.offsetDescendantRectToMyCoords(focused, rect);
        reading.requestChildRectangleOnScreen(lower, rect, true);
    }

    /** Down into the Episodes tab: onto the episode Play would play, else the first card. */
    private void focusNextEpisode() {
        if (outsideButton != null && !episodeRows.isEmpty()) {
            episodeRows.get(0).focusRemembered();
            return;
        }
        Video toPlay = next != null ? next : movie;
        if (toPlay != null)
            for (PreviewEpisodeRow row : episodeRows)
                if (row.focusEpisode(toPlay.getId()))
                    return;
        if (!episodeRows.isEmpty())
            episodeRows.get(0).focusRemembered();
    }

    public boolean atTop() {
        View focused = findFocus();
        return getScrollY() == 0 && focused != null && inside(focused, heroPage) && !inside(focused, tabBar);
    }

    /**
     * R242 (owner, 18 Dec: 1.3 s with nothing focused): Play (or Resume) has the focus in the page's first frame, set
     * just before it is drawn, and again once it is on screen in case the window took it back.
     */
    public void focusInFirstFrame() {
        WhileOnScreen.beforeNextPicture(this, () -> {
            if (findFocus() == null)
                focusPrimary();
        });
        post(() -> {
            if (findFocus() == null)
                focusPrimary();
        });
    }

    public void focusPrimary() {
        if (outsideButton != null)
            outsideButton.requestFocus();
        else if (play.getVisibility() == VISIBLE)
            play.requestFocus();
        else if (trailer.getVisibility() == VISIBLE)
            trailer.requestFocus();
        else if (!providerActions.requestFocus() && !sectionTabs.isEmpty())
            openTab().requestFocus();
    }

    public void setVersions(int count, java.util.function.Consumer<View> choose) {
        chooseVersions = choose;
        versions.setText("Versions (" + count + ")");
        versionCount = count;
        versions.setVisibility(count > 1 && movie != null ? VISIBLE : GONE);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() != KeyEvent.ACTION_DOWN)
            return super.dispatchKeyEvent(event);
        // Whoever holds the remote decides where it goes from here.
        wanted = null;
        View focused = findFocus();
        int key = event.getKeyCode();
        String tag = focused == null ? "" : String.valueOf(focused.getTag());
        if (focused == play && key == KeyEvent.KEYCODE_DPAD_UP && matchMetadata.getVisibility() == VISIBLE) {
            matchMetadata.requestFocus();
            return true;
        }
        if (focused == matchMetadata) {
            if (key == KeyEvent.KEYCODE_DPAD_DOWN) {
                play.requestFocus();
                return true;
            }
            if (key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT)
                return true;
        }
        if (focused == play && key == KeyEvent.KEYCODE_DPAD_LEFT)
            return true;
        if (focused == play && key == KeyEvent.KEYCODE_DPAD_RIGHT) {
            if (providerActions.getChildCount() > 0)
                providerActions.getChildAt(0).requestFocus();
            else
                moreButton.requestFocus();
            return true;
        }
        if (focused != null && inside(focused, providerActions)) {
            if (key == KeyEvent.KEYCODE_DPAD_LEFT) {
                if (play.getVisibility() == VISIBLE)
                    play.requestFocus();
                return true;
            }
            if (key == KeyEvent.KEYCODE_DPAD_RIGHT) {
                if (moreButton.getVisibility() == VISIBLE)
                    moreButton.requestFocus();
                return true;
            }
        }
        if (focused == versions && key == KeyEvent.KEYCODE_DPAD_LEFT) {
            play.requestFocus();
            return true;
        }
        if (focused == versions && key == KeyEvent.KEYCODE_DPAD_RIGHT) {
            moreButton.requestFocus();
            return true;
        }
        if (focused == moreButton && key == KeyEvent.KEYCODE_DPAD_LEFT) {
            if (providerActions.getChildCount() > 0)
                providerActions.getChildAt(0).requestFocus();
            else if (play.getVisibility() == VISIBLE)
                play.requestFocus();
            return true;
        }
        if (focused == moreButton && key == KeyEvent.KEYCODE_DPAD_RIGHT)
            return true;
        if (tag.startsWith("section:")) {
            if (key == KeyEvent.KEYCODE_DPAD_UP) {
                focusPrimary();
                scrollTo(0, 0);
                // The taller Details tab can pull the page down again while focus settles: back to the top after.
                post(() -> scrollTo(0, 0));
                return true;
            }
            if (key == KeyEvent.KEYCODE_DPAD_DOWN) {
                // #317: the Details tab is all on the page, and nothing on it takes the remote: it stays where it is.
                // #364: but for the faces, where they open their people's pages.
                if (activeSection.equals("Details")) {
                    scrollTo(0, expandedScrollTarget());
                    View face = DetailsPeopleGrid.open(getContext()) ? DetailsPeopleGrid.first(lower) : null;
                    if (face != null)
                        face.requestFocus();
                } else
                    showSection(tag.substring(8), true);
                return true;
            }
            if ((key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER) &&
                activeSection.equals("Details"))
                return true;
        } else if (focused != null && inside(focused, heroPage) && key == KeyEvent.KEYCODE_DPAD_DOWN) {
            // R367: down to the tab whose page is showing, not the first one, which would turn the page.
            if (!sectionTabs.isEmpty()) {
                openTab().requestFocus();
                return true;
            }
        } else if (focused != null && focused.getParent() instanceof DetailsPeopleGrid &&
                   key >= KeyEvent.KEYCODE_DPAD_UP && key <= KeyEvent.KEYCODE_DPAD_RIGHT) {
            View next = key == KeyEvent.KEYCODE_DPAD_LEFT    ? DetailsPeopleGrid.beside(focused, -1)
                        : key == KeyEvent.KEYCODE_DPAD_RIGHT ? DetailsPeopleGrid.beside(focused, 1)
                                                             : null;
            if (key == KeyEvent.KEYCODE_DPAD_UP)
                focusSectionTab();
            else if (next != null)
                next.requestFocus();
            return true;
        } else if (focused != null && (key == KeyEvent.KEYCODE_DPAD_UP || key == KeyEvent.KEYCODE_DPAD_DOWN)) {
            if (inside(focused, trailers)) {
                View rail = focused;
                while (rail.getParent() != trailers && rail.getParent() instanceof View)
                    rail = (View)rail.getParent();
                int index = trailers.indexOfChild(rail), next = index + (key == KeyEvent.KEYCODE_DPAD_UP ? -2 : 2);
                if (next < 0)
                    focusSectionTab();
                else if (next < trailers.getChildCount() && trailers.getChildAt(next) instanceof HorizontalScrollView) {
                    ViewGroup row = (ViewGroup)((HorizontalScrollView)trailers.getChildAt(next)).getChildAt(0);
                    View remembered = row.getTag() instanceof View ? (View)row.getTag() : row.getChildAt(0);
                    if (remembered != null)
                        remembered.requestFocus();
                }
                return true;
            }

            if (focused instanceof GapRow) {
                int above = episodes.indexOfChild(focused) - 1;
                int place = episodeRows.indexOf(episodes.getChildAt(above))
                    + (key == KeyEvent.KEYCODE_DPAD_UP ? 0 : 1);
                if (place < episodeRows.size())
                    episodeRows.get(place).focusRemembered();
                return true;
            }
            for (int i = 0; i < episodeRows.size(); i++)
                if (inside(focused, episodeRows.get(i))) {
                    int rowPosition = episodes.indexOfChild(episodeRows.get(i));
                    View heading = rowPosition > 0 ? episodes.getChildAt(rowPosition - 1) : null;
                    if (key == KeyEvent.KEYCODE_DPAD_UP && heading != null && heading.isFocusable()) {
                        heading.requestFocus();
                        return true;
                    }
                    int next = i + (key == KeyEvent.KEYCODE_DPAD_UP ? -1 : 1);
                    GapRow under = gapUnder(key == KeyEvent.KEYCODE_DPAD_UP ? next : i);
                    if (under != null) {
                        under.requestFocus();
                        return true;
                    }
                    if (next >= 0 && next < episodeRows.size())
                        episodeRows.get(next).focusRemembered();
                    else if (next < 0)
                        focusSectionTab();
                    return true;
                }
            if (key == KeyEvent.KEYCODE_DPAD_UP && getScrollY() > 0) {
                View next = focused.focusSearch(FOCUS_UP);
                if (next == null || !inside(next, lower)) {
                    focusSectionTab();
                    return true;
                }
            }
        }
        return super.dispatchKeyEvent(event);
    }

    private void focusSectionTab() {
        TextView open = openTab();
        if (open == null)
            return;
        open.requestFocus();
        reading.scrollTo(0, 0);
        scrollTo(0, expandedScrollTarget());
    }

    /** Back from among a tab's cards goes to the tab first (DETAILS.md; R364); false where Back leaves the page. */
    boolean back() {
        if (!inside(findFocus(), lower))
            return false;
        focusSectionTab();
        return true;
    }

    /**
     * What the remote stood on has gone and Android looks for somewhere to put it: with the page scrolled down to its
     * tabs, the open one, which turns no page; else the title's own first button.
     */
    @Override
    protected boolean onRequestFocusInDescendants(int direction, Rect from) {
        if (from == null && getScrollY() > 0 && openTab() != null && openTab().requestFocus())
            return true;
        // A title without a match has a button above Play; OK on a page just opened still plays (health check 19).
        if (from == null && matchMetadata.getVisibility() == VISIBLE && play.getVisibility() == VISIBLE)
            return play.requestFocus();
        return super.onRequestFocusInDescendants(direction, from);
    }

    /** Where the remote stood when Android took the page away; null once it is there again (R360). */
    private DetailsPlace wanted;
    private long wantedUntil;
    /** What it stood on may come later than the page; after this long the remote stays where it then is. */
    static final long COME_BACK_MS = 10000;
    private static final String VIEW = "details_view";

    private DetailsPlace place() {
        if (wanted != null)
            return wanted;
        View focused = findFocus();
        int season = -1;
        for (PreviewEpisodeRow row : episodeRows)
            if (row.hasFocus())
                season = row.season;
        return new DetailsPlace(boundTitle, activeSection, focused == null ? null : focused.getTag(), season);
    }

    @Override
    protected Parcelable onSaveInstanceState() {
        Bundle kept = new Bundle();
        kept.putParcelable(VIEW, super.onSaveInstanceState());
        place().into(kept);
        return kept;
    }

    @Override
    protected void onRestoreInstanceState(Parcelable state) {
        Bundle kept = (Bundle)state;
        super.onRestoreInstanceState(BundleCompat.getParcelable(kept, VIEW, Parcelable.class));
        wanted = DetailsPlace.from(kept);
        wantedUntil = SystemClock.elapsedRealtime() + COME_BACK_MS;
    }

    /** Before each picture, until the remote is back where it stood (R360): the page fills as its data arrives. */
    private void comeBack() {
        if (wanted == null)
            return;
        boolean below = wanted.belowTheTitle();
        boolean known = boundTitle.equals(wanted.title);
        boolean open = known && tabOf(wanted.section) != null;
        if (open && !activeSection.equals(wanted.section))
            showSection(wanted.section, false);
        scrollTo(0, below && open ? expandedScrollTarget() : 0);
        if (known && !open || standsAgain(open) || SystemClock.elapsedRealtime() > wantedUntil)
            wanted = null;
        else if (below && open && !openTab().isFocused())
            openTab().requestFocus();
    }

    /** The remote onto what it stood on, once that is there to stand on. */
    private boolean standsAgain(boolean open) {
        if (!open)
            return false;
        if (wanted.item == null)
            return true;
        for (PreviewEpisodeRow row : episodeRows)
            if (row.season == wanted.season)
                return row.focusCard(String.valueOf(wanted.item));
        View item = findViewWithTag(wanted.item);
        return item != null && item.isShown() && item.isFocusable() && item.requestFocus();
    }

    private boolean inside(View child, View parent) {
        while (child != null) {
            if (child == parent)
                return true;
            child = child.getParent() instanceof View ? (View)child.getParent() : null;
        }
        return false;
    }

    private int dp(int n) {
        return Math.round(n * getResources().getDisplayMetrics().density);
    }

    private TextView text(String s, int size) {
        TextView t = new TextView(getContext());
        t.setText(s);
        t.setTextColor(Color.WHITE);
        t.setTextSize(size);
        t.setIncludeFontPadding(false);
        t.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        return t;
    }

    private TextView button(String s, Runnable run) {
        TextView t = TvButton.create(getContext(), s, run, false);
        t.setTag("action:" + s);
        Diagnostics.semantic(
            t, "details.action." + s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "."));
        PreviewIcon.apply(t, s, 16);
        t.setGravity(Gravity.CENTER);
        t.setFocusable(true);
        t.setFocusableInTouchMode(true);
        // R177 + R178: hero buttons rest as a thin white outline, in the one 66 px small-box shape.
        SupernovaStyle.applyArtworkButton(t);
        t.setOnClickListener(v -> run.run());
        return t;
    }

    private void margin(LinearLayout row, View view) {
        LinearLayout.LayoutParams lp =
            new LinearLayout.LayoutParams(-2, dp(Math.round(SupernovaStyle.SMALL_BOX_HEIGHT_DP)));
        lp.leftMargin = dp(18);
        row.addView(view, lp);
    }

    /** P17: the clear gap between a focused tab's box and the line under the tabs, about 12 px at 1080p. */
    int tabGap() {
        return com.archos.mediacenter.video.leanback.PageTabs.lineGap(getContext());
    }

    /**
     * P39 (owner, 30 Nov: "2 Seasons · 20 Episodes", then "1 Season · 10 Episodes"): a show in the library counts only
     * what the library holds, from the first frame; while the library's count isn't ready it shows nothing (0), never
     * TMDB's totals. A streaming title that isn't in the library shows TMDB's. Pure, for tests.
     */
    static int libraryCount(boolean inLibrary, int snapshotCount, int showCount, int tmdbCount) {
        if (!inLibrary)
            return Math.max(0, tmdbCount);
        if (snapshotCount >= 0)
            return snapshotCount;
        return Math.max(0, showCount);
    }

    /** A length in 1080p pixels, scaled to this screen. */
    int px1080(int pixels) {
        return Math.round(pixels * getResources().getDisplayMetrics().widthPixels / 1920f);
    }

    /**
     * P18 (owner, 27 Nov; RULES §5): one rule for every tab's headings. No heading carries its own top padding, so
     * the first one sits the same distance below the tab line on every tab; 64 px above each later heading and 26 px
     * from a heading to its cards (at 1080p), counting the row's own padding.
     */
    void spaceHeadings(LinearLayout content) {
        boolean first = true;
        for (int i = 0; i < content.getChildCount(); i++) {
            View child = content.getChildAt(i);
            if (!isTabHeading(child))
                continue;
            View previous = i > 0 ? content.getChildAt(i - 1) : null;
            View next = i + 1 < content.getChildCount() ? content.getChildAt(i + 1) : null;
            child.setPadding(child.getPaddingLeft(), 0, child.getPaddingRight(), 0);
            LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams)child.getLayoutParams();
            lp.topMargin = first ? 0 : Math.max(0, px1080(64) - (previous == null ? 0 : previous.getPaddingBottom()));
            lp.bottomMargin = Math.max(0, px1080(26) - (next == null ? 0 : next.getPaddingTop()));
            child.setLayoutParams(lp);
            first = false;
        }
    }

    private static boolean isTabHeading(View view) {
        if (view.getTag() instanceof String && ((String)view.getTag()).startsWith("related.heading:"))
            return true;
        return view instanceof TextView && !view.isFocusable();
    }

    /** The page's side margin: 4 % of the screen's width (RULES: the safe margin). */
    private int pageMargin() {
        return Math.round(getResources().getDisplayMetrics().widthPixels * .04f);
    }

    /**
     * Where a section's content starts: R231 (owner, 18 Dec) the one 52 px side margin, the tabs' and Home's (it was
     * the 4 % margin plus 8 dp, 106–112 px on the Shield).
     */
    private int rowSide() {
        return TvLayout.sideMargin(getContext());
    }

    /** DT3: the margins live on the innermost containers; their parents all span the screen. */
    private void applyPageMargins() {
        // R181 (owner, 14 Dec): the tab row and its line on the one side margin, the top bar's edges (were at 4 %).
        int margin = TvLayout.sideMargin(getContext());
        LinearLayout.LayoutParams tabs = (LinearLayout.LayoutParams)tabBar.getLayoutParams();
        if (tabs.leftMargin != margin || tabs.rightMargin != margin) {
            tabs.leftMargin = margin;
            tabs.rightMargin = margin;
        }
        sectionFrame.setEdgeInset(margin);
        int side = rowSide();
        // The fact panels have a 6 dp inner padding: their words, not their boxes, start on the margin.
        int facts = side - dp(6);
        if (information != null && information.getPaddingLeft() != facts)
            information.setPadding(facts, information.getPaddingTop(), facts, information.getPaddingBottom());
        for (LinearLayout content : new LinearLayout[] {episodes, related, trailers})
            if (content != null && content.getPaddingLeft() != side)
                content.setPadding(side, content.getPaddingTop(), side, content.getPaddingBottom());
    }

    private LinearLayout section(String name) {
        LinearLayout section = new LinearLayout(getContext());
        section.setOrientation(LinearLayout.VERTICAL);
        // DT3 (owner, 18 Nov 2026): no invisible frame. A grown card and its ring may reach past the row's sides,
        // and rows run off the page's edges (D6), so neither the section nor its content clips its children.
        section.setClipChildren(false);
        section.setClipToPadding(false);
        section.setPadding(0, dp(10), 0, dp(8));
        TextView label = text(name, 16);
        label.setTextColor(0xff9ed4f7);
        section.addView(label);
        if (name.equals("More Like This") || name.equals("Details") || name.equals("Episodes") || name.equals("Extras"))
            label.setVisibility(GONE);
        LinearLayout content = new LinearLayout(getContext());
        content.setOrientation(LinearLayout.VERTICAL);
        content.setClipChildren(false);
        content.setClipToPadding(false);
        content.setPadding(rowSide(), dp(6), rowSide(), 0);
        content.setTag("details.section.content");
        section.addView(content);
        body.addView(section);
        return content;
    }

    /** Another title from here on; it opens on its most useful tab (RULES §14b). */
    private void freshTitle(String identity, String opensOn) {
        if (identity.equals(boundTitle))
            return;
        boundTitle = identity;
        providerSignature = "";
        openedAt = SystemClock.elapsedRealtime();
        activeSection = opensOn;
        readingBySection.clear();
        focusBySection.clear();
        reading.scrollTo(0, 0);
        scrollTo(0, 0);
        enrichmentGeneration++;
        if (enrichmentTask != null)
            enrichmentTask.cancel(true);
        enrichmentTask = null;
        enrichmentKey = "";
        enrichment = null;
        plot.setText("");
        for (PreviewLandscapeCard card : landscapeCards)
            card.release();
        landscapeCards.clear();
        for (PreviewLandscapeCard card : extraCards)
            card.release();
        extraCards.clear();
        related.removeAllViews();
        trailers.removeAllViews();
        episodes.removeAllViews();
        episodeRows.clear();
        movie = null;
        show = null;
        series = null;
        episodesKnown = false;
        given = null;
        next = null;
        tags = null;
        remoteDetails = null;
        remoteKind = null;
        remoteId = 0;
        latestSummary = null;
        informationSignature = peopleSignature = receptionSignature = summarySignature = "";
        informationPanel = null;
        artworkUri = null;
        failedArtworkUri = null;
        artworkRetryAfter = 0;
        artworkReady = false;
        if (artworkLoader != null)
            artworkLoader.cancelRequest(cardArtwork);
        cardArtwork.setImageDrawable(null);
        cast.removeAllViews();
        crew.removeAllViews();
        portraits.clear();
        trailerList = Collections.emptyList();
    }

    public void bind(Video value) {
        seasonNumber = -1;
        freshTitle("video:" + value.getId() + ":" + (value instanceof Movie ? ((Movie)value).getOnlineId() : 0),
                   "Details");
        movie = value;
        com.archos.mediacenter.video.data.ConnectionAhead.forFile(value == null ? null : value.getFileUri());
        SubtitleDiscovery.details(getContext(), value, library());
        title.setText(movie instanceof Episode
                          ? safe(((Episode)movie).getShowName()) + " — " + safe(((Episode)movie).getEpisodeName())
                          : movie.getName());
        OfficialTitleArtwork.bind(title, value, false);
        // R220 / R242: from Home's hero, the logo Home shows is in the first frame (nothing swaps).
        OfficialTitleArtwork.adopt(title, HeroHandOff.takeLogo("video:" + value.getId()));
        if (plot.length() == 0 || !safe(movie.getDescriptionBody()).isEmpty())
            plot.setText(HideSpoilers.description(getContext(), movie, movie.getDescriptionBody()));
        if (!movie.hasScraperData()) {
            if (safe(movie.getName()).isEmpty())
                title.setText(movie.getFilenameNonCryptic());
            plot.setText("Not matched · Synopsis unavailable");
        }
        play.setText(PlayWords.of(movie));
        // P102: from the Home hero, the picture Home already shows is on the card in the first frame.
        Drawable handed = HeroHandOff.take("video:" + value.getId(), getResources());
        if (handed != null && cardArtwork.getDrawable() == null)
            cardArtwork.setImageDrawable(handed);
        if (movie.getPreviewBackdrop() != null)
            cardArtwork(movie.getPreviewBackdrop());
        if (series == null)
            listEpisodes();
        renderDetails();
        rebuildTabs();
        requestEnrichment();
    }

    /** R292: the picture behind the title, asked for on a worker: the file here, or its address when not here yet. */
    static Uri backdrop(BaseTags tags, List<ScraperImage> backdrops) {
        ScraperImage chosen = tags == null ? null : tags.getDefaultBackdrop();
        if (chosen == null && backdrops != null && !backdrops.isEmpty())
            chosen = backdrops.get(0);
        if (chosen == null)
            return null;
        File file = chosen.getLargeFileF();
        if (file != null && file.exists())
            return Uri.fromFile(file);
        return chosen.getLargeUrl() == null ? null : Uri.parse(chosen.getLargeUrl());
    }

    /** What was found on a worker, the picture ({@link #backdrop}) included. */
    public void setTags(BaseTags value, List<ScraperTrailer> videos, Uri picture) {
        View oldCast = cast.findFocus(), oldCrew = crew.findFocus();
        Object castKey = oldCast == null ? null : oldCast.getTag(), crewKey = oldCrew == null ? null : oldCrew.getTag();
        int oldY = getScrollY();
        if (value != null)
            tags = value;
        if (videos != null && !videos.isEmpty())
            trailerList = videos;
        if (picture != null) {
            cardArtwork(picture);
            if (movie != null)
                movie.setPreviewBackdrop(picture.toString());
        }
        if (enrichment == null || enrichment.credits == null) {
            portraits.clear();
            cast.removeAllViews();
            LinearLayout people = new DetailsPeopleGrid(getContext());
            cast.addView(people, new LinearLayout.LayoutParams(-1, -1));
            crew.removeAllViews();
            LinearLayout crewPeople = new DetailsPeopleGrid(getContext());
            crew.addView(crewPeople, new LinearLayout.LayoutParams(-1, -1));
            if (tags != null) {
                for (Map.Entry<String, String> person : tags.getActors().entrySet()) {
                    if (people.getChildCount() >= 8)
                        break;
                    person(people, person.getKey(), person.getValue());
                }
                if (tags.getDirectors() != null)
                    for (String name : tags.getDirectors())
                        if (!safe(name).isEmpty() && crewPeople.getChildCount() < 8)
                            person(crewPeople, name, "Director");
                if (tags.getWriters() != null)
                    for (String name : tags.getWriters())
                        if (!safe(name).isEmpty() && crewPeople.getChildCount() < 8)
                            person(crewPeople, name, "Writer");
            }
        }
        trailer.setVisibility(GONE);
        renderExtras();
        rebuildTabs();
        PreviewPeople.load(getContext().getApplicationContext(), tags, new HashMap<>(portraits));
        renderEnrichedPeople();
        renderDetails();
        renderRelated();
        requestEnrichment();
        restoreRowFocus(cast, castKey, oldY);
        restoreRowFocus(crew, crewKey, oldY);
    }

    public void setSnapshot(Snapshot value) {
        // R365: asked before the library was known, More Like This left out what is yours and on no service.
        if (askedWithoutLibrary)
            enrichmentKey = "";
        snapshot = value;
        renderDetails("indexed_snapshot");
        renderRelated();
        requestEnrichment();
    }

    /** The library as far as this page knows it: what it was given, else what is in memory; null before either. */
    private Snapshot library() {
        return snapshot != null ? snapshot : PreviewLibraryLoader.memoryCache();
    }

    private boolean askedWithoutLibrary;

    /** The show whose episodes are listed: a show's page's own, a season's, or the one an episode is of. */
    private Tvshow series;
    /** On an episode's own page: the show it is of as the library had it last, kept from one episode to the next. */
    private ShowFiles around;
    private boolean episodesKnown;

    /** An episode's own page lists its show's episodes too; null when the library can't tell just now. */
    void setEpisodes(ShowFiles found) {
        if (found != null && found.same(around) && series != null)
            return;
        around = found != null ? found : around;
        episodesKnown = true;
        listEpisodes();
        rebuildTabs();
    }

    private void listEpisodes() {
        if (!(movie instanceof Episode) || around == null || !around.holds(movie.getId()))
            return;
        series = around.show;
        episodesKnown = true;
        setSeasons(bySeason(around.files));
    }

    private static Map<Integer, List<Episode>> bySeason(List<Entry> files) {
        Map<Integer, List<Episode>> seasons = new TreeMap<>();
        for (Entry file : files) {
            Episode episode = (Episode)file.media;
            seasons.computeIfAbsent(episode.getSeasonNumber(), number -> new ArrayList<>()).add(episode);
        }
        return seasons;
    }

    /** What its files say of their tracks, for the Details tab's sums (#318). */
    private final TracksWanted tracks = new TracksWanted(this, () -> renderDetails("tracks_read"));
    /** The library's files of this show, as its page was given them; null on a page that wasn't. */
    private List<Entry> given;
    /** The episode of a show, or a season of it, that Play plays. */
    private Episode next;

    /** The library's files of this show (on a season's page, of the season) as they are now, and what Play plays. */
    public void setFiles(List<Entry> files, PreviewSeriesJourney.Selection toPlay) {
        given = files;
        next = toPlay.episode == null ? null : (Episode)toPlay.episode.media;
        play.setText(toPlay.started && next != null ? PlayWords.goOn(next) : "Play");
        setSeasons(bySeason(files));
        renderDetails("library_files");
    }

    /** The show's files (on a season's page, the season's): what was given, else what the library has. */
    private List<Entry> files() {
        if (given != null)
            return given;
        List<Entry> found = new ArrayList<>();
        Snapshot library = library();
        if (library != null && show != null)
            for (Entry entry : library.episodes)
                if (entry.show == show.getTvshowId() &&
                    (seasonNumber < 0 || ((Episode)entry.media).getSeasonNumber() == seasonNumber))
                    found.add(entry);
        return found;
    }

    /** How many different episodes those files are: a second copy is no second episode. */
    private int episodeCount() {
        Set<String> each = new HashSet<>();
        for (Entry file : files())
            each.add(((Episode)file.media).getSeasonNumber() + ":" + ((Episode)file.media).getEpisodeNumber());
        return each.size();
    }

    private int seasonCount() {
        Set<Integer> each = new HashSet<>();
        for (Entry file : files())
            each.add(((Episode)file.media).getSeasonNumber());
        return each.size();
    }

    private void renderDetails() {
        renderDetails("information_refresh");
    }

    /** The description in two lines (one on a compact card); never the tagline (D10, page sheet). */
    private void updateHeroLine() {
        if (heroLine == null)
            return;
        heroLine.setText(plot.getText());
        heroLine.setMaxLines(compactCard ? 1 : 2);
        heroLine.setVisibility(heroLine.length() == 0 ? GONE : VISIBLE);
    }

    /** R238: the logo's box, Home's (HeroText.TITLE_BOX_PX at 1080p). */
    private int titleBox() {
        return heroPx(com.archos.mediacenter.video.leanback.HeroText.TITLE_BOX_PX);
    }

    /** Pixels at 1080p to this screen's (the Shield's 1080p is 960 dp wide). */
    private int heroPx(int px1080) {
        return Math.round(px1080 / 2f * getResources().getDisplayMetrics().density);
    }

    /**
     * Shows or hides the next-episode label. Its line is taken from the title box above the facts line, so the facts
     * line and the buttons never move (placement A).
     */
    private void bindNextEpisode(JSONObject enriched) {
        boolean series = show != null || movie instanceof Episode || "tv".equals(remoteKind);
        String words = !series || enriched == null ? null
            : NextEpisodeLabel.words(enriched,
                                     enrichment == null ? null : NextEpisodeLabel.airDates(enrichment.episodes.values()),
                                     java.time.LocalDate.now());
        NextEpisodeLabel.show(nextEpisode, words);
        int box = titleBox() - (words == null ? 0 : NextEpisodeLabel.lineHeight(getContext()));
        ViewGroup.LayoutParams size = title.getLayoutParams();
        if (size != null && size.height != box) {
            size.height = box;
            title.setLayoutParams(size);
        }
    }

    private void renderDetails(String reason) {
        updateHeroLine();
        int previous = details.getChildCount();
        View focused = details.findFocus();
        Object focusKey = focused == null ? null : focused.getTag();
        int oldY = getScrollY();
        observeActions();
        if (movie == null && show == null && remoteDetails == null)
            return;
        String synopsis = String.valueOf(plot.getText());
        LinearLayout panels = new LinearLayout(getContext());
        LinearLayout key = factPanel(panels, "Key Information"), reception = factPanel(panels, "Reception"),
                     technical =
                         factPanel(panels, remoteDetails != null ? "Streaming Availability" : "Technical Information");
        JSONObject enriched = enrichment != null ? enrichment.details : remoteDetails;
        bindNextEpisode(enriched);
        Episode selectedEpisode = movie instanceof Episode ? (Episode)movie : null;
        JSONObject episodeFacts =
            selectedEpisode != null && enrichment != null
                ? PreviewDetailsFacts.episode(enrichment.episodes, selectedEpisode.getSeasonNumber(),
                                              selectedEpisode.getEpisodeNumber())
                : null;
        long episodeDate = selectedEpisode == null ? 0 : selectedEpisode.getEpisodeDate();
        if (episodeDate <= 0 && tags instanceof EpisodeTags && ((EpisodeTags)tags).getAired() != null)
            episodeDate = ((EpisodeTags)tags).getAired().getTime();
        if (movie != null && !movie.hasScraperData())
            fact(key, "Metadata", "Not matched");
        // R54 (owner, 11 Dec: three genre orders on the way into Details): one order everywhere, the one Home and
        // the library pages show (the library's, as TMDB gave it); the database tags and the live TMDB answer only
        // fill in when the library has none, and a line once drawn for this title is never reordered.
        String genre = "";
        Snapshot genreLibrary = library();
        if (genreLibrary != null)
            for (Entry entry : movie != null ? genreLibrary.technical : genreLibrary.shows)
                if (movie != null && entry.media instanceof Video &&
                        ((Video)entry.media).getId() == movie.getId() ||
                    show != null && entry.show == show.getTvshowId()) {
                    genre = safe(entry.genres).replace("|", ", ").replaceAll("\\s*,\\s*", ", ");
                    break;
                }
        if (safe(genre).isEmpty() && tags instanceof VideoTags)
            genre = ((VideoTags)tags).getGenresFormatted();
        if (safe(genre).isEmpty() && tags instanceof EpisodeTags) {
            ShowTags parent = ((EpisodeTags)tags).getShowTags();
            if (parent != null)
                genre = parent.getGenresFormatted();
        }
        if (safe(genre).isEmpty() && enriched != null)
            genre = jsonNames(enriched.optJSONArray("genres"), "name");
        genre = GenreOrder.keep(boundTitle, genre);
        // Title line under the logo, the same as the player: "Season 2 · Episode 8 · We Don't Talk Anymore". Only an
        // episode has one; a season's name leads its facts line (DETAILS.md, `details-v3/tv/25`).
        context.setText(selectedEpisode == null ? "" : episodeTitleLine(selectedEpisode));
        context.setVisibility(selectedEpisode == null ? GONE : VISIBLE);
        int year = movie instanceof Movie ? ((Movie)movie).getYear() : show != null ? show.getYear() : 0;
        if (selectedEpisode != null)
            year = episodeDate > 0 ? PreviewDetailsFacts.dateYear(episodeDate) : PreviewDetailsFacts.year(episodeFacts);
        else if (year <= 0 || seasonNumber >= 0)
            year = PreviewDetailsFacts.year(enriched);
        if (year > 0)
            fact(key, "Year", String.valueOf(year));
        long runtime = movie == null ? 0 : TitleBlockLine.minutes(movie.getDurationMs());
        if (runtime <= 0 && selectedEpisode != null && tags instanceof EpisodeTags)
            runtime = tags.getRuntime(TimeUnit.MINUTES);
        if (runtime <= 0) {
            JSONObject runtimeFacts = selectedEpisode != null ? episodeFacts : enriched;
            if (runtimeFacts != null)
                runtime = runtimeFacts.optLong("runtime");
        }
        if (runtime > 0 && (movie != null || "movie".equals(remoteKind)))
            fact(key, "Runtime", SharedMetadata.runtime(runtime));
        else if (movie == null) {
            String episodeRuntime = PreviewDetailsFacts.episodeRuntimes(enriched);
            // TMDB often leaves a show's runtime empty: take it from its episodes instead (D15).
            if (episodeRuntime.isEmpty() && enrichment != null)
                episodeRuntime = PreviewDetailsFacts.typicalRuntime(enrichment.episodes.values());
            if (!episodeRuntime.isEmpty())
                fact(key, "Runtime", "Episodes · " + episodeRuntime);
        }
        if (enriched != null && (show != null || "tv".equals(remoteKind)) && selectedEpisode == null)
            fact(key, "Created by", jsonNames(enriched.optJSONArray("created_by"), "name"));

        String certificate =
            selectedEpisode == null && seasonNumber < 0 && enrichment != null
                ? SharedMetadata.certificate(enrichment.classification, StreamingRepository.country(getContext()))
                : "";
        // P103: the country's rating Home shows, from the same kept ratings, before anything stored.
        if (safe(certificate).isEmpty() && selectedEpisode == null && seasonNumber < 0)
            certificate = badge(keptRating.of(getContext(), ratingKind(), metadataIdentity()));
        // The show's rating, else its first episode's (D11, notes §29); a movie's own stored rating last.
        if (safe(certificate).isEmpty() && selectedEpisode == null && seasonNumber < 0 && keptRating.known())
            certificate = storedRating();

        fact(key, "Age rating", certificate);
        fact(key, "Genres", genre);
        String studios = tags instanceof MovieTags  ? ((MovieTags)tags).getStudiosFormatted()
                         : tags instanceof ShowTags ? ((ShowTags)tags).getStudiosFormatted()
                         : tags instanceof EpisodeTags && ((EpisodeTags)tags).getShowTags() != null
                             ? ((EpisodeTags)tags).getShowTags().getStudiosFormatted()
                             : "";
        if (safe(studios).isEmpty() && enriched != null)
            studios = jsonNames(
                enriched.optJSONArray(show != null || "tv".equals(remoteKind) ? "networks" : "production_companies"),
                "name");
        fact(key, "Studio / Network", studios);
        float rating = selectedEpisode != null  ? (tags instanceof EpisodeTags ? ((EpisodeTags)tags).getRating()
                                                                               : selectedEpisode.getEpisodeRating())
                       : movie instanceof Movie ? ((Movie)movie).getRating()
                       : show == null           ? 0
                                                : show.getRating();
        if (seasonNumber >= 0)
            rating = 0;
        if (rating <= 0 && selectedEpisode != null)
            rating = selectedEpisode.getEpisodeRating();
        boolean tmdbRating = episodeFacts != null && episodeFacts.optDouble("vote_average", 0) > 0 ||
                             selectedEpisode == null && enriched != null && enriched.optDouble("vote_average", 0) > 0;
        if (episodeFacts != null && episodeFacts.optDouble("vote_average", 0) > 0)
            rating = (float)episodeFacts.optDouble("vote_average", 0);
        if (enriched != null && !(movie instanceof Episode) && enriched.optDouble("vote_average", 0) > 0)
            rating = (float)enriched.optDouble("vote_average");
        if (rating > 0 && rating <= 10)
            fact(reception, tmdbRating ? "TMDB Rating" : "Indexed Rating",
                 String.format(Locale.UK, tmdbRating ? "%.1f / 10" : "%.1f", rating));
        if (selectedEpisode != null)
            fact(key, "Air date",
                 episodeDate > 0        ? PreviewDetailsFacts.date(episodeDate)
                 : episodeFacts == null ? ""
                                        : episodeFacts.optString("air_date"));
        if (enriched != null) {
            if (selectedEpisode == null)
                fact(key, "Release / first air date",
                     enriched.optString("release_date", enriched.optString("first_air_date")));
            fact(key, selectedEpisode != null ? "Series original title" : "Original title",
                 enriched.optString("original_title", enriched.optString("original_name")));
            if (show != null || "tv".equals(remoteKind)) {
                fact(key, "Last air date", enriched.optString("last_air_date"));
                fact(key, "Status", NextEpisodeLabel.status(enriched, java.time.LocalDate.now()));
            }
            fact(key, "Countries", jsonNames(enriched.optJSONArray("production_countries"), "name"));
            JSONObject collection = enriched.optJSONObject("belongs_to_collection");
            if (collection != null)
                fact(key, "Collection", collection.optString("name"));
            for (String field : new String[] {"budget", "revenue"})
                if (enriched.optLong(field) > 0)
                    fact(key, field.equals("budget") ? "Budget (TMDb)" : "Box office (TMDb)",
                         SharedMetadata.money(enriched.optLong(field)));
            if (enriched.optLong("vote_count") > 0 && !(movie instanceof Episode))
                fact(reception, "TMDb votes",
                     NumberFormat.getIntegerInstance().format(enriched.optLong("vote_count")));
            if (episodeFacts != null && episodeFacts.optLong("vote_count") > 0)
                fact(reception, "TMDb votes",
                     NumberFormat.getIntegerInstance().format(episodeFacts.optLong("vote_count")));
        }
        if (movie != null) {
            if (movie.getMeasuredWidth() > 0 && movie.getMeasuredHeight() > 0)
                fact(technical, "Resolution", movie.getMeasuredWidth() + " × " + movie.getMeasuredHeight());
            fact(technical, "Video codec", PreviewMediaInfo.format(movie.getCalculatedVideoFormat()));
            fact(technical, "Audio", PreviewMediaInfo.format(movie.getCalculatedBestAudioFormat()));
            fact(technical, "Dynamic range", PreviewVariants.dynamicRange(getContext(), movie));
            fact(technical, "Source", source(movie.getFileUri()));
            if (movie.getSize() > 0)
                fact(technical, "File size",
                     Formatter.formatShortFileSize(getContext(), movie.getSize()));
            fact(technical, "Selected file", movie.getFilenameNonCryptic());
            fact(technical, "Location", EpisodeFiles.location(getContext(), movie.getFileUri()));
            String filename = movie.getFilenameNonCryptic();
            int extension = filename == null ? -1 : filename.lastIndexOf('.');
            if (extension >= 0 && filename.length() - extension <= 6)
                fact(technical, "Container", filename.substring(extension + 1).toUpperCase(Locale.ROOT));
            if (movie.getMetadata() != null) {
                VideoMetadata data = movie.getMetadata();
                VideoMetadata.VideoTrack video = data.getVideoTrack();
                if (video != null) {
                    if (video.bitRate > 0)
                        fact(technical, "Video bitrate", video.bitRate + " kb/s");
                    if (video.fpsScale > 0)
                        fact(technical, "Frame rate",
                             String.format(Locale.UK, "%.3f fps", video.fpsRate / (double)video.fpsScale));
                }
                LinkedHashSet<String> subtitles = new LinkedHashSet<>();
                LinkedHashSet<String> audioTracks = new LinkedHashSet<>();
                for (int n = 0; n < data.getAudioTrackNb(); n++) {
                    VideoMetadata.AudioTrack track = data.getAudioTrack(n);
                    if (track != null) {
                        String format = PreviewMediaInfo.audioTrack(track.format, track.channels, track.sampleRate);
                        if (!format.isEmpty())
                            audioTracks.add(format);
                    }
                }
                fact(technical, "Audio tracks", TextUtils.join("\n", audioTracks));
                // R124 (owner, 114319: Video, HDR, Audio languages and Subtitles Unknown on a film that plays): the
                // file's details read when Details opens fill what the library hasn't recorded yet.
                LinkedHashSet<String> audioLanguages = new LinkedHashSet<>();
                for (int n = 0; n < data.getAudioTrackNb(); n++) {
                    VideoMetadata.AudioTrack track = data.getAudioTrack(n);
                    if (track != null && !safe(track.language).isEmpty())
                        audioLanguages.add(SharedMetadata.languageName(track.language));
                }
                fact(technical, "Audio languages", TextUtils.join(", ", audioLanguages));
                if (video != null) {
                    Map<String, String> sofar = DetailsBlueprintPanel.facts(technical);
                    if (safe(sofar.get("Video codec")).isEmpty())
                        fact(technical, "Video codec", PreviewMediaInfo.format(safe(video.format)));
                    if (safe(sofar.get("Dynamic range")).isEmpty())
                        fact(technical, "Dynamic range", rangeFromFile(video.dynamicRange(), video.format));
                }
                for (int n = 0; n < data.getSubtitleTrackNb(); n++) {
                    VideoMetadata.SubtitleTrack track = data.getSubtitleTrack(n);
                    if (track != null && !safe(track.language).isEmpty())
                        subtitles.add(SharedMetadata.languageName(track.language));
                }
                fact(technical, "Subtitles", TextUtils.join(", ", subtitles));
                // R223: the panel keeps the codes, for the flags; each is named by the one language-name step.
                LinkedHashSet<String> codes = new LinkedHashSet<>();
                for (int n = 0; n < data.getSubtitleTrackNb(); n++) {
                    VideoMetadata.SubtitleTrack track = data.getSubtitleTrack(n);
                    if (track != null && !safe(track.language).isEmpty())
                        codes.add(track.language.trim());
                }
                builtInSubtitles = new ArrayList<>(codes);
            }
        } else if (show != null) {
            if (given != null || library() != null) {
                List<Entry> held = files();
                tracks.of(held);
                Set<String> audioFormats = new TreeSet<>(), containers = new TreeSet<>();
                long firstAdded = Long.MAX_VALUE;
                for (Entry entry : held) {
                    if (!entry.audio.isEmpty())
                        audioFormats.add(entry.audio);
                    if (!entry.container.isEmpty())
                        containers.add(entry.container);
                    if (entry.added > 0)
                        firstAdded = Math.min(firstAdded, entry.added);
                }
                fact(technical, "Resolution", EpisodeFiles.resolution(held));
                fact(technical, "File formats", EpisodeFiles.video(held));
                fact(technical, "Dynamic range", EpisodeFiles.range(held));
                fact(technical, "Frame rate", EpisodeFiles.frameRate(held));
                fact(technical, "Audio languages", EpisodeFiles.languages(held, TrackFacts.AUDIO));
                fact(technical, "Subtitles", EpisodeFiles.languages(held, TrackFacts.SUBTITLES));
                fact(technical, "Library size", EpisodeFiles.size(getContext(), held));
                fact(technical, "Location", EpisodeFiles.location(getContext(), held, seasonNumber >= 0));
                fact(technical, "Audio", TextUtils.join(", ", audioFormats));
                fact(technical, "Container", TextUtils.join(", ", containers));
                if (firstAdded != Long.MAX_VALUE)
                    fact(technical, "Added",
                         new java.text.SimpleDateFormat("d MMM yyyy", Locale.UK)
                             .format(new Date(firstAdded * 1000L)));
            }
        } else {
            fact(technical, "Region", StreamingRepository.country(getContext()));
            if (observedActions != null)
                for (int n = 0; n < observedActions.size(); n++) {
                    Object item = observedActions.get(n);
                    if (item instanceof Action &&
                        StreamingActions.isAvailableOffer((Action)item))
                        fact(technical, "Available on", String.valueOf(((Action)item).getLabel1()));
                }
        }
        if (enriched != null) {
            fact(key, "Language", jsonNames(enriched.optJSONArray("spoken_languages"), "english_name"));
            fact(key, "Alternative names",
                 PreviewDetailsFacts.alternativeNames(enrichment == null ? null : enrichment.alternatives,
                                                      StreamingRepository.country(getContext())));
        }
        if (movie != null) {
            Snapshot local = library();
            if (local != null)
                for (Entry entry : local.technical)
                    if (entry.media instanceof Video && ((Video)entry.media).getId() == movie.getId() &&
                        entry.added > 0) {
                        fact(technical, "Added",
                             new java.text.SimpleDateFormat("d MMM yyyy", Locale.UK)
                                 .format(new Date(entry.added * 1000L)));
                        break;
                    }
        }
        // Each technical fact has its own row on the Details tab (v20), so nothing is merged here.
        Map<String, String> technicalFacts = DetailsBlueprintPanel.facts(technical);
        Map<String, String> keyFacts = DetailsBlueprintPanel.facts(key), receptionFacts =
                                                                             DetailsBlueprintPanel.facts(reception);
        if (LibraryChoices.hidesRatings(getContext(), selectedEpisode != null ? selectedEpisode
                                                                              : movie != null ? movie : show))
            receptionFacts.put(DetailsBlueprintPanel.HIDDEN, "");
        // DETAILS.md › Details tab: each kind's own rows.
        String kind = DetailsKindFacts.kind(selectedEpisode != null, movie != null, seasonNumber, show != null,
                                            remoteKind);
        DetailsKindFacts.add(kind, keyFacts, technicalFacts, enriched, episodeFacts,
                             enrichment == null ? null : enrichment.episodes,
                             selectedEpisode != null ? selectedEpisode.getSeasonNumber() : seasonNumber,
                             selectedEpisode != null ? selectedEpisode.getEpisodeNumber() : 0, episodeCount());
        OmdbSupplement.Ratings supplied =
            enrichment != null && selectedEpisode == null && seasonNumber < 0
                ? enrichment.supplementary
                : OmdbSupplement.Ratings.EMPTY;
        String receptionKey = new TreeMap<>(receptionFacts).toString() + supplied.countsSignature();
        for (int slot = 0; slot < 4; slot++)
            receptionKey += "|" + supplied.value(slot);
        String signature = synopsis + new TreeMap<>(keyFacts) + new TreeMap<>(technicalFacts) +
                           new TreeMap<>(receptionFacts) + supplied.countsSignature();
        for (int slot = 0; slot < 4; slot++)
            signature += "|" + supplied.value(slot);
        if (!signature.equals(informationSignature)) {
            informationSignature = signature;
            Diagnostics.uiRebuild(details, "details.information", reason,
                                                                           previous, 1, false);
            if (informationPanel != null && receptionKey.equals(receptionSignature)) {
                informationPanel.updateText(synopsis, keyFacts, technicalFacts);
            } else {
                DetailsBlueprintPanel blueprint = new DetailsBlueprintPanel(
                    getContext(), kind, synopsis, keyFacts, technicalFacts, receptionFacts, cast, crew, supplied);
                details.removeAllViews();
                details.addView(blueprint, new LinearLayout.LayoutParams(-1, -1));
                informationPanel = blueprint;
                receptionSignature = receptionKey;
            }
            Diagnostics.event(
                "details_information_ready", "media_id", diagnosticMedia(), "elapsed_ms",
                SystemClock.elapsedRealtime() - openedAt);
        }
        reception.setVisibility(reception.getChildCount() > 1 ? VISIBLE : GONE);
        technical.setVisibility(technical.getChildCount() > 1 ? VISIBLE : GONE);
        ((View)details.getParent()).setVisibility(VISIBLE);
        SharedMetadata.Facts summary = new SharedMetadata.Facts();
        summary.certificate = selectedEpisode == null ? safe(certificate) : "";
        summary.year = SharedMetadata.join(seasonNumber >= 0 ? seasonName(seasonNumber) : "",
                                           year > 0 ? String.valueOf(year) : "");
        summary.genres = safe(genre);
        summary.rating = tmdbRating ? rating : 0;
        JSONObject votesSource = selectedEpisode == null ? enriched : episodeFacts;
        summary.votes = votesSource == null ? 0 : votesSource.optLong("vote_count");
        if (show != null || "tv".equals(remoteKind)) {
            if (seasonNumber >= 0) {
                summary.context = SharedMetadata.count(episodeCount(), "episode");
            } else {
                Entry local = given == null ? libraryShow() : null;
                int seasonCount = libraryCount(show != null,
                                               given != null ? seasonCount() : local != null ? local.seasons : -1,
                                               show == null ? 0 : show.getSeasonCount(),
                                               enriched == null ? 0 : enriched.optInt("number_of_seasons"));
                int episodeCount = libraryCount(show != null,
                                                given != null ? episodeCount() : local != null ? local.episodes : -1,
                                                show == null ? 0 : show.getEpisodeCount(),
                                                enriched == null ? 0 : enriched.optInt("number_of_episodes"));
                summary.context = SharedMetadata.join(SharedMetadata.count(seasonCount, "season"),
                                                      SharedMetadata.count(episodeCount, "episode"));
            }
        } else
            summary.context = SharedMetadata.runtime(runtime);
        if (movie != null)
            summary.technical.addAll(SharedMetadata.technical(getContext(), movie));
        latestSummary = summary;
        bindSummary();
        if (focused != null && !focused.hasFocus())
            restoreRowFocus(details, focusKey, oldY);
    }

    private String summarySignature = "";

    private void bindSummary() {
        SharedMetadata.Facts summary = latestSummary.copy();
        if (compactCard && movie instanceof Episode) {
            Episode episode = (Episode)movie;
            summary.context = SharedMetadata.join("S" + episode.getSeasonNumber() + " E" + episode.getEpisodeNumber(),
                                                  summary.context);
            context.setVisibility(GONE);
        } else
            context.setVisibility(movie instanceof Episode ? VISIBLE : GONE);
        SharedMetadata.Facts cardSummary = SharedMetadata.cardFacts(summary, false);
        String signature = compactCard + "|" + SharedMetadata.primary(cardSummary) + cardSummary.technical;
        if (!signature.equals(summarySignature)) {
            summarySignature = signature;
            SharedMetadata.bindCard(meta, pills, summary, false);
            heroPeople.show();
        }
        updateHeroLine();
    }

    private static String jsonNames(JSONArray values, String key) {
        if (values == null)
            return "";
        List<String> names = new ArrayList<>();
        for (int n = 0; n < values.length(); n++) {
            JSONObject item = values.optJSONObject(n);
            if (item != null && !item.optString(key).isEmpty())
                names.add(item.optString(key));
        }
        return TextUtils.join(", ", names);
    }

    private LinearLayout factPanel(LinearLayout panels, String name) {
        LinearLayout panel = new LinearLayout(getContext());
        panel.setTag("semantic:details.panel." + name.toLowerCase(Locale.ROOT).replace(' ', '.'));
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(6), dp(6), dp(6), dp(6));
        panel.setBackground(PreviewDialog.surface(getContext(), false));
        panel.setFocusable(false);
        panel.setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(0, -2, 1);
        size.rightMargin = dp(8);
        panels.addView(panel, size);
        panel.addView(text(name, 15));
        return panel;
    }

    private void fact(LinearLayout panel, String label, String value) {
        if (value == null || value.trim().isEmpty())
            return;
        // Dates in words, never numbers (D14, RULES §6): "2015-06-24" → "24 June 2015".
        value = PreviewDetailsFacts.words(value);
        LinearLayout row = new LinearLayout(getContext());
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setContentDescription(label + ": " + value);
        TextView name = text(label, 12), content = text(value.replace("\n", ", "), 13);
        name.setTextColor(0xffb9c7d2);
        name.setSingleLine(false);
        content.setSingleLine(false);
        row.addView(name, new LinearLayout.LayoutParams(0, -2, .44f));
        LinearLayout.LayoutParams valueSize = new LinearLayout.LayoutParams(0, -2, .56f);
        valueSize.leftMargin = dp(8);
        row.addView(content, valueSize);
        panel.addView(row);
    }

    /** A gentle shade over a backdrop that is too bright behind the text (calmer hero backdrops, first version). */
    private void calmBackdrop() {
        Drawable shown = cardArtwork.getDrawable();
        if (!(shown instanceof android.graphics.drawable.BitmapDrawable))
            return;
        android.graphics.Bitmap bitmap = ((android.graphics.drawable.BitmapDrawable)shown).getBitmap();
        if (bitmap == null || bitmap.isRecycled())
            return;
        android.graphics.Bitmap small = android.graphics.Bitmap.createScaledBitmap(bitmap, 96, 54, true);
        int[] pixels = new int[96 * 54];
        small.getPixels(pixels, 0, 96, 0, 0, 96, 54);
        if (small != bitmap)
            small.recycle();
        boolean shade = BackdropCalm.needsShade(BackdropCalm.leftBrightness(pixels, 96, 54));
        cardArtwork.setColorFilter(shade ? 0x40000000 : 0, android.graphics.PorterDuff.Mode.SRC_ATOP);
    }

    private void cardArtwork(Uri uri) {
        if (uri == null || uri.toString().equals(artworkUri) ||
            uri.toString().equals(failedArtworkUri) && SystemClock.elapsedRealtime() < artworkRetryAfter)
            return;
        artworkUri = uri.toString();
        PagePictures.again(cardArtwork, () -> {
            artworkUri = null;
            cardArtwork(uri);
        });
        String identity = boundTitle, requested = artworkUri;
        artworkLoader = Picasso.get();
        // Owner report (notes #9): no flat card while the backdrop loads. First show the copy the Home hero already
        // decoded (same Picasso key: hero size, centre-crop; memory/disk only), then load the full-size image with
        // whatever is showing as its placeholder, so the card never goes blank and the sharp one fades in.
        int heroWidth = Math.round(960 * getResources().getDisplayMetrics().density),
            heroHeight = Math.round(540 * getResources().getDisplayMetrics().density);
        RequestCreator quick = artworkLoader.load(uri)
            .resize(heroWidth, heroHeight)
            .centerCrop()
            .networkPolicy(NetworkPolicy.OFFLINE)
            .noFade();
        // Keep whatever is already showing while the quick copy is looked up; never blank the card.
        Drawable showing = cardArtwork.getDrawable();
        if (showing != null)
            quick.placeholder(showing);
        else
            quick.noPlaceholder();
        quick.into(cardArtwork, new Callback() {
                public void onSuccess() {
                    // Decide the shade on the first copy, so the picture does not darken a moment later.
                    calmBackdrop();
                    fullArtwork(uri, identity, requested);
                }
                public void onError(Exception error) {
                    fullArtwork(uri, identity, requested);
                }
            });
    }

    private void fullArtwork(Uri uri, String identity, String requested) {
        if (!identity.equals(boundTitle) || !requested.equals(artworkUri))
            return;
        Drawable showing = cardArtwork.getDrawable();
        RequestCreator full = artworkLoader.load(uri).fit().centerCrop();
        // With a copy already showing, the sharp one replaces it without a second fade (0.157 Shield review #6).
        if (showing != null)
            full.placeholder(showing).noFade();
        else
            full.noPlaceholder();
        full.into(
            cardArtwork, new Callback() {
                public void onSuccess() {
                    if (!identity.equals(boundTitle) || !requested.equals(artworkUri))
                        return;
                    artworkReady = true;
                    failedArtworkUri = null;
                    calmBackdrop();
                    Diagnostics.event(
                        "details_artwork_ready", "media_id", diagnosticMedia(), "elapsed_ms",
                        SystemClock.elapsedRealtime() - openedAt);
                }
                public void onError(Exception error) {
                    if (identity.equals(boundTitle) && requested.equals(artworkUri)) {
                        artworkUri = null;
                        failedArtworkUri = requested;
                        artworkRetryAfter = SystemClock.elapsedRealtime() + 30000;
                        Diagnostics.event("details_artwork_unavailable",
                                                                                   "media_id", diagnosticMedia());
                    }
                }
            });
    }

    private void observeActions() {
        ObjectAdapter next = actions.get();
        if (next != observedActions) {
            if (observedActions != null)
                observedActions.unregisterObserver(actionObserver);
            observedActions = next;
            if (next != null)
                next.registerObserver(actionObserver);
            renderProviders();
        }
    }

    private void renderProviders() {
        refreshMoreRows();
        matchMetadata.setVisibility(movie != null && !movie.hasScraperData() && matchingAction() != null ? VISIBLE
                                                                                                         : GONE);
        moreButton.setVisibility(remoteDetails == null || outsideButton != null ? VISIBLE : GONE);
        View focused = providerActions.findFocus();
        Object focusKey = focused == null ? null : focused.getTag();
        // The hero's buttons are rebuilt only when what they offer changes; rebuilding the same buttons on every
        // data update made them flicker while the page loaded (0.157 Shield review #6).
        String signature = providerSignature();
        if (signature.equals(providerSignature) && providerActions.getChildCount() > 0)
            return;
        providerSignature = signature;
        for (Presenter.ViewHolder holder : providerHolders)
            providerPresenter.onUnbindViewHolder(holder);
        providerHolders.clear();
        // R358: held meanwhile by Play, or Android would hand the remote to the top bar.
        if (focused != null)
            play.requestFocus();
        providerActions.removeAllViews();
        if (observedActions == null)
            return;
        List<Action> offers = new ArrayList<>(), extraOptions = new ArrayList<>();
        for (int i = 0; i < observedActions.size(); i++) {
            Object item = observedActions.get(i);
            if (item instanceof Action &&
                StreamingActions.isAvailableOffer((Action)item))
                offers.add((Action)item);
            else if (item instanceof Action && "•••".contentEquals(((Action)item).getLabel1()))
                extraOptions.add((Action)item);
        }
        play.setVisibility(remoteDetails == null ? VISIBLE : GONE);
        if (!offers.isEmpty()) {
            Action offer = offers.get(0);
            // Approved 2 Nov 2026: provider name + one generic "open externally" icon, same size and style as Resume/More.
            String provider =
                offer instanceof StreamingActionPresenter.LogoAction
                    ? ((StreamingActionPresenter.LogoAction)offer).provider.name
                    : String.valueOf(offer.getLabel1());
            TextView open = button(com.archos.mediacenter.video.streaming.StreamingLinks.pill(provider),
                                   () -> action.accept(offer));
            PreviewIcon.apply(open, "external", 16);
            SupernovaStyle.tintIcons(open);
            open.setTag(offer.getId());
            open.setContentDescription("Open " + com.archos.mediacenter.video.streaming.StreamingLinks.shown(provider));
            // R178: the same 66 px small box as Play and More (it wrapped its icon at 88 px).
            LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(-2, dp(Math.round(SupernovaStyle.SMALL_BOX_HEIGHT_DP)));
            lp.leftMargin = dp(18);
            providerActions.addView(open, lp);
        }
        if (focused != null) {
            View replacement = focusKey == null ? null : providerActions.findViewWithTag(focusKey);
            if (replacement != null)
                replacement.requestFocus();
            else if (providerActions.getChildCount() > 0)
                providerActions.getChildAt(0).requestFocus();
            else
                play.requestFocus();
        }
    }

    private String providerSignature = "";

    /** What the hero's provider buttons show: the offers' ids and names, in order. */
    private String providerSignature() {
        if (observedActions == null)
            return "none";
        StringBuilder key = new StringBuilder(remoteDetails == null ? "local" : "remote");
        for (int i = 0; i < observedActions.size(); i++) {
            Object item = observedActions.get(i);
            if (item instanceof Action && StreamingActions.isAvailableOffer((Action) item))
                key.append('|').append(((Action) item).getId()).append(':').append(((Action) item).getLabel1());
        }
        return key.toString();
    }

    private Action matchingAction() {
        ObjectAdapter adapter = actions.get();
        if (adapter != null)
            for (int i = 0; i < adapter.size(); i++) {
                Object item = adapter.get(i);
                if (item instanceof Action && ((Action)item).getId() == VideoActionAdapter.ACTION_SCRAP)
                    return (Action)item;
            }
        return null;
    }

    static String episodeTitleLine(Episode episode) {
        String line = "Season " + episode.getSeasonNumber() + " · Episode " + episode.getEpisodeNumber();
        String name = episode.getEpisodeName();
        return name == null || name.trim().isEmpty() ? line : line + " · " + name.trim();
    }

    private void pill(String value) {
        if (value == null || value.isEmpty())
            return;
        TextView label = text(value, 10);
        label.setSingleLine(true);
        label.setPadding(dp(6), dp(3), dp(6), dp(3));
        GradientDrawable badge = new GradientDrawable();
        badge.setColor(0x50142634);
        badge.setCornerRadius(dp(3));
        badge.setStroke(dp(1), 0xff648196);
        label.setBackground(badge);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.rightMargin = dp(6);
        pills.addView(label, lp);
    }

    private void person(LinearLayout row, String name, String role) {
        person(row, name, role, 0);
    }

    /** {@code id}: TMDB's number of the person, 0 where it isn't known. */
    private void person(LinearLayout row, String name, String role, long id) {
        if (row.getChildCount() >= 8)
            return;
        LinearLayout cell = new LinearLayout(getContext());
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);
        cell.setFocusable(false);
        cell.setTag("person:" + name + ":" + role);
        cell.setContentDescription(name + ", " + role);
        // Portrait cards, 2:3 like TMDB's photos, rounded with the artwork edge; initials when there is no photo
        // (owner, 14 Nov 2026; details-background/21). Never circles.
        ImageView portrait = new AppCompatImageView(getContext());
        portrait.setImageDrawable(new PersonInitials(name));
        portrait.setScaleType(ImageView.ScaleType.CENTER_CROP);
        portrait.setBackground(new ColorDrawable(0xff2a2d33));
        portrait.setOutlineProvider(new ViewOutlineProvider() {
            @Override
            public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(4));
            }
        });
        portrait.setClipToOutline(true);
        portrait.setForeground(new com.archos.mediacenter.video.leanback.ArtworkEdge(getContext(), 4, false));
        portraits.put(name, portrait);
        cell.addView(portrait, new LinearLayout.LayoutParams(dp(40), dp(60)));
        if (DetailsPeopleGrid.open(getContext())) {
            // #364: OK on a face opens that person's page; focused it grows and has the white ring, as artwork does.
            cell.setFocusable(true);
            cell.setFocusableInTouchMode(true);
            cell.setOnFocusChangeListener((v, focused) -> {
                portrait.setScaleX(focused ? 1.1f : 1);
                portrait.setScaleY(focused ? 1.1f : 1);
                portrait.setForeground(
                    new com.archos.mediacenter.video.leanback.ArtworkEdge(getContext(), 4, focused));
            });
            cell.setOnClickListener(v -> getContext().startActivity(
                com.archos.mediacenter.video.leanback.requests.PersonActivity.intent(getContext(), id, name)));
        }
        boolean first = true;
        for (String value : new String[] {name, safe(role)}) {
            TextView text = text(value, first ? 10 : 9);
            text.setTag(first ? "person.name" : "person.role");
            text.setGravity(Gravity.CENTER);
            text.setEllipsize(TextUtils.TruncateAt.END);
            if (first) {
                // R232 (owner, 18 Dec: "Michael C…"): the name on up to two lines, the box always two lines tall so
                // the role sits at the same height on every card; only a name too long for two lines ends in "…".
                text.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
                text.setMaxLines(2);
                text.setMinLines(2);
            } else {
                text.setSingleLine(true);
            }
            text.setTextColor(first ? Color.WHITE : SupernovaStyle.TEXT_SECONDARY);
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, -2);
            size.topMargin = first ? dp(8) : dp(2);
            cell.addView(text, size);
            first = false;
        }
        row.addView(cell, new LinearLayout.LayoutParams(-1, -1));
    }

    private void renderEnrichedPeople() {
        if (enrichment == null || enrichment.credits == null)
            return;
        String signature = enrichment.credits.toString();
        if (signature.equals(peopleSignature))
            return;
        peopleSignature = signature;
        for (String section : new String[] {"cast", "crew"}) {
            JSONArray values = enrichment.credits.optJSONArray(section);
            if (values == null)
                continue;
            LinearLayout target = section.equals("cast") ? cast : crew;
            View focused = target.findFocus();
            Object focusKey = focused == null ? null : focused.getTag();
            int y = getScrollY();
            LinearLayout people = new DetailsPeopleGrid(getContext());
            Set<String> seen = new HashSet<>();
            for (int n = 0; n < values.length() && people.getChildCount() < 8; n++) {
                JSONObject value = values.optJSONObject(n);
                if (value == null)
                    continue;
                String name = value.optString("name"),
                       role = value.optString(section.equals("cast") ? "character" : "job");
                if (name.isEmpty() ||
                    section.equals("crew") && !Arrays
                                                   .asList("Director", "Writer", "Screenplay", "Story", "Creator",
                                                           "Producer", "Executive Producer", "Original Music Composer",
                                                           "Director of Photography", "Editor")
                                                   .contains(role))
                    continue;
                if (!seen.add(value.optLong("id") + ":" + name))
                    continue;
                long personId = value.optLong("id");
                person(people, name, role, personId);
                Diagnostics.semantic(
                    people.getChildAt(people.getChildCount() - 1),
                    "details." + section + (personId > 0 ? ".person." + personId : ".slot." + n));
                ImageView portrait = portraits.get(name);
                String path = value.optString("profile_path");
                if (portrait != null && path.matches("/[A-Za-z0-9._-]+")) {
                    Uri uri = Uri.parse("https://image.tmdb.org/t/p/w185" + path);
                    com.archos.mediacenter.video.leanback.search.PersonPhotos.remember(getContext(), name,
                                                                                       uri.toString());
                    ArtworkRequest.load(
                        portrait, uri, diagnosticMedia(), "details." + section, "portrait",
                        () -> Picasso.get()
                            .load(uri)
                            .fit()
                            .centerCrop()
                            .placeholder(new PersonInitials(name))
                            .error(new PersonInitials(name)),
                        true);
                }
            }
            target.removeAllViews();
            target.addView(people, new LinearLayout.LayoutParams(-1, -1));
            restoreRowFocus(target, focusKey, y);
        }
    }

    public void bindShow(Tvshow value, Runnable playAction) {
        freshTitle("show:" + value.getTvshowId() + ":" + seasonNumber, "Episodes");
        show = value;
        series = value;
        SubtitleDiscovery.details(getContext(), value, library());
        showPlay = playAction;
        OfficialTitleArtwork.bind(title, value, false);
        OfficialTitleArtwork.adopt(title, HeroHandOff.takeLogo("show:" + value.getTvshowId()));
        title.setText(value.getName());
        // R54: a show from the Home hero shows the hero's picture in the first frame too (only films did).
        Drawable handed = HeroHandOff.take("show:" + value.getTvshowId(), getResources());
        if (handed != null && cardArtwork.getDrawable() == null)
            cardArtwork.setImageDrawable(handed);
        if (seasonNumber < 0 && (plot.length() == 0 || !safe(value.getPlot()).isEmpty()))
            plot.setText(value.getPlot());
        rebuildTabs();
        renderDetails();
        requestEnrichment();
    }

    public void bindSeason(Tvshow value, int number, List<Episode> local, Runnable playAction) {
        seasonNumber = number;
        bindShow(value, playAction);
        setSeasons(Collections.singletonMap(number, local));
        Uri art = seasonArtwork(value, local);
        if (art != null)
            cardArtwork(art);
        requestEnrichment();
    }

    /** R3 (owner, 18 Nov 2026): a season page shows the show's backdrop, else an episode's picture, else the poster. */
    static Uri seasonArtwork(Tvshow value, List<Episode> local) {
        com.archos.mediascraper.ShowTags tags = value.getShowTags();
        ScraperImage backdrop = tags == null ? null : tags.getDefaultBackdrop();
        if (backdrop != null) {
            File file = backdrop.getLargeFileF();
            if (file != null && file.exists())
                return Uri.fromFile(file);
            if (backdrop.getLargeUrl() != null)
                return Uri.parse(backdrop.getLargeUrl());
        }
        for (Episode episode : local)
            if (episode.getPreviewBackdrop() != null)
                return episode.getPreviewBackdrop();
        for (Episode episode : local)
            if (episode.getPictureUri() != null)
                return episode.getPictureUri();
        return value.getPosterUri();
    }

    /** P3 (owner, 27 Nov): the copies of each episode, by its logical key. */
    private final Map<String, List<Episode>> episodeCopies = new HashMap<>();

    /** P3: every copy of this episode (just itself when it has one). */
    List<Episode> copiesOf(Episode episode) {
        Entry entry = new Entry(episode, 0, series == null ? 0 : series.getTvshowId(), "");
        List<Episode> copies = episodeCopies.get(PreviewVariants.logicalKey(entry));
        return copies == null || copies.isEmpty() ? Collections.singletonList(episode) : copies;
    }

    /**
     * The library's episodes, season by season (on a season's page, its own). What stays is kept as it is, with the
     * remote on it: a show is read again each time its page is back in front (R359).
     */
    public void setSeasons(Map<Integer, List<Episode>> values) {
        given(values);
        episodeCopies.clear();
        SortedMap<Integer, List<Episode>> seasons = new TreeMap<>();
        for (Map.Entry<Integer, List<Episode>> season : values.entrySet()) {
            int number = season.getKey();
            List<Episode> listed = number < 0 || seasonNumber >= 0 && number != seasonNumber
                                       ? Collections.emptyList()
                                       : eachOnce(season.getValue());
            if (!listed.isEmpty())
                seasons.put(number, listed);
        }
        gaps = gaps(seasons);
        for (int number : gaps.keySet())
            seasons.putIfAbsent(number, new ArrayList<>());
        // A single-season show has no season page: its heading is plain and the episodes are listed here
        // (owner, 12 Nov 2026; notes §29).
        boolean seasonPages = seasonNumber < 0 && series != null && seasons.tailMap(1).size() > 1;
        PreviewEpisodeRow lost = null;
        for (int number : seasons.keySet()) {
            PreviewEpisodeRow row = rowOf(number);
            if (row == null)
                row = addRow(number);
            List<Episode> listed = seasons.get(number);
            SeasonGap gap = gaps.get(number);
            if (!row.show(listed, seasonPages && !listed.isEmpty() ? seasonCard(number, listed) : null, gap,
                          () -> requestSeason(number)))
                lost = row;
            if (under(row, gap))
                lost = row;
        }
        for (PreviewEpisodeRow row : new ArrayList<>(episodeRows)) {
            if (seasons.containsKey(row.season))
                continue;
            int place = episodeRows.indexOf(row);
            if (row.hasFocus())
                lost = place + 1 < episodeRows.size() ? episodeRows.get(place + 1)
                       : place > 0                    ? episodeRows.get(place - 1)
                                                      : row;
            under(row, null);
            episodeRows.remove(row);
            episodes.removeViews(episodes.indexOfChild(row) - 1, 2);
        }
        spaceHeadings(episodes);
        if (lost != null) {
            focusSectionTab();
            if (episodeRows.contains(lost))
                lost.focusRemembered();
        }
    }

    /**
     * Each episode once, in order; its other copies are kept for the version menu (P3). One that can't be reached
     * stays on the page and says so, as a title does on the library's pages, unless another copy of it can be.
     */
    private List<Episode> eachOnce(List<Episode> files) {
        List<Entry> copies = new ArrayList<>();
        for (Episode file : files) {
            Entry copy = new Entry(file, 0, series == null ? 0 : series.getTvshowId(), "");
            copies.add(copy);
            episodeCopies.computeIfAbsent(PreviewVariants.logicalKey(copy), k -> new ArrayList<>()).add(file);
        }
        SortedMap<Integer, Episode> each = new TreeMap<>();
        for (Entry entry : PreviewVariants.logicalChoices(copies)) {
            Episode episode = (Episode)entry.media;
            if (episode.getEpisodeNumber() >= 0)
                each.putIfAbsent(episode.getEpisodeNumber(), episode);
        }
        return new ArrayList<>(each.values());
    }

    private PreviewEpisodeRow rowOf(int season) {
        for (PreviewEpisodeRow row : episodeRows)
            if (row.season == season)
                return row;
        return null;
    }

    /** DETAILS.md › Episodes tab: one row per season, in order, under a plain heading (not focusable). */
    private PreviewEpisodeRow addRow(int season) {
        int place = 0;
        while (place < episodeRows.size() && episodeRows.get(place).season < season)
            place++;
        TextView heading = rowHeading(text(seasonName(season), 16));
        PreviewIcon.apply(heading, "tv", 16);
        int at = place < episodeRows.size() ? episodes.indexOfChild(episodeRows.get(place)) - 1
                                            : episodes.getChildCount();
        episodes.addView(heading, at);
        PreviewEpisodeRow row = new PreviewEpisodeRow((Activity)getContext(), season, this::copiesOf);
        // DT3 (D6): the row runs off the page's edges; its padding keeps the first card where it was.
        int side = rowSide();
        LinearLayout.LayoutParams rowSize = new LinearLayout.LayoutParams(-1, railHeight());
        rowSize.leftMargin = -side;
        rowSize.rightMargin = -side;
        row.setPadding(side, dp(ROW_ROOM_DP), side, dp(ROW_ROOM_DP));
        episodes.addView(row, at + 1, rowSize);
        episodeRows.add(place, row);
        return row;
    }

    public static String source(Uri uri) {
        if (uri == null)
            return "Unknown";
        String scheme = uri.getScheme();
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
        if (host.equals("put.io") || host.endsWith(".put.io"))
            return "Put.io";
        if (scheme == null || scheme.equals("file") || scheme.equals("content"))
            return "Local storage";
        if (scheme.equals("smb"))
            return "NAS / SMB";
        if (scheme.equals("webdav") || scheme.equals("webdavs") || scheme.equals("dav") || scheme.equals("davs"))
            return "WebDAV";
        if (scheme.equals("http") || scheme.equals("https"))
            return "Network / HTTP(S)";
        return "Network / " + scheme.toUpperCase(Locale.ROOT);
    }

    /** R124: the file's own dynamic range; a read video track with no HDR flag is SDR, an unread one says nothing. */
    static String rangeFromFile(String range, String format) {
        if (range != null && !range.isEmpty())
            return range;
        return format == null || format.trim().isEmpty() ? "" : "SDR";
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }

    private void renderRelated() {
        View focused = related.findFocus();
        Object focusKey = focused == null ? null : focused.getTag();
        int oldY = getScrollY();
        for (PreviewLandscapeCard card : landscapeCards)
            card.release();
        landscapeCards.clear();
        related.removeAllViews();
        relatedGroups.clear();
        relatedProviders.clear();
        if (movie == null && show == null && remoteDetails == null)
            return;
        boolean television = show != null || "tv".equals(remoteKind);
        Entry selected = remoteDetails != null
                             ? null
                             : new Entry(show != null ? show : movie, 0, show == null ? 0 : show.getTvshowId(),
                                         tags instanceof VideoTags ? ((VideoTags)tags).getGenresFormatted()
                                                                   : context.getText().toString());
        Map<Long, Entry> local = new HashMap<>();
        Snapshot library = library();
        if (library != null)
            for (Entry entry : television ? library.shows : library.movies)
                if (entry.onlineId > 0)
                    local.putIfAbsent(entry.onlineId, entry);
        // Users and tags: what is somebody else's isn't recommended here; Search still finds it.
        Set<Long> others = UserViews.othersOnline(getContext(), library, television);
        Set<String> shown = new HashSet<>();
        for (com.archos.mediacenter.video.requests.SeerrTitle film : collection())
            shown.add("id:" + film.id);
        if (enrichment != null)
            for (PreviewDetailsData.Remote recommendation : enrichment.related) {
                if (landscapeCards.size() >= 12)
                    break;
                long id = recommendation.title.optLong("id");
                if (others.contains(id) || shown.contains("id:" + id))
                    continue;
                Entry entry = local.get(id);
                if (entry != null) {
                    addLocalRecommendation(entry);
                    shown.add("id:" + id);
                    shown.add(entry.key());
                } else if (recommendation.provider != null) {
                    JSONObject value = recommendation.title;
                    String name = value.optString("title", value.optString("name"));
                    String backdrop = value.optString("backdrop_path");
                    PreviewLandscapeCard card = new PreviewLandscapeCard(getContext());
                    card.bind(
                        name,
                        value.optString("release_date", value.optString("first_air_date")).replaceFirst("-.*$", ""),
                        backdrop.matches("/[A-Za-z0-9._-]+") ? Uri.parse("https://image.tmdb.org/t/p/w780" + backdrop)
                                                             : null,
                        true, id, "details.related", "landscape");
                    card.setTag("remote:" + id);
                    Diagnostics.semantic(card, "details.related.remote." + id);
                    card.setContentDescription(name + " · " + recommendation.provider.name);
                    // A title on a service opens that service's app straight away, never a Supernova page (D8);
                    // R120: on the title itself where the service allows, never only the app's front page.
                    String service = recommendation.provider.name;
                    String relatedKind = television ? "tv" : "movie";
                    card.setOnClickListener(v -> {
                        if (getContext() instanceof Activity)
                            com.archos.mediacenter.video.streaming.StreamingActions.openTitle(
                                (Activity)getContext(), service, relatedKind, id, name, "");
                    });
                    addRecommendation(card, recommendation.provider);
                    shown.add("id:" + id);
                }
            }
        // None while the library was read as another user: someone else pressed Play here a moment ago.
        Snapshot theirs = library == null ? null : UserViews.of(getContext(), library);
        if (theirs != null)
            for (Entry entry : PreviewDiscovery.similar(selected, theirs)) {
                if (landscapeCards.size() >= 12)
                    break;
                if (television ? !(entry.media instanceof Tvshow) : !(entry.media instanceof Movie))
                    continue;
                if (shown.contains(entry.key()) || entry.onlineId > 0 && shown.contains("id:" + entry.onlineId))
                    continue;
                addLocalRecommendation(entry);
                shown.add(entry.key());
                if (entry.onlineId > 0)
                    shown.add("id:" + entry.onlineId);
            }
        layoutRelatedRows();
        restoreRowFocus(related, focusKey, oldY);
        rebuildTabs();
    }

    private void addLocalRecommendation(Entry entry) {
        PreviewLandscapeCard card = new PreviewLandscapeCard(getContext());
        card.bind(PreviewPages.displayName(entry), entry.year() > 0 ? String.valueOf(entry.year()) : "",
                  entry.backdrop != null ? entry.backdrop : entry.media.getPosterUri(), true,
                  entry.media instanceof Video    ? ((Video)entry.media).getId()
                  : entry.media instanceof Tvshow ? ((Tvshow)entry.media).getTvshowId()
                                                  : 0,
                  "details.related", "landscape");
        card.setTag("related:" + entry.key());
        Diagnostics.semantic(card, "details.related." + entry.key());
        card.setOnClickListener(v
                                -> new VideoViewClickedListener((Activity)getContext())
                                       .onItemClicked(new Presenter.ViewHolder(v), entry.media, null, null));
        card.setOnLongClickListener(v -> relatedMenu(entry, v));
        card.setOnKeyListener((v, key, event) -> {
            if (key != KeyEvent.KEYCODE_MENU)
                return false;
            return event.getAction() != KeyEvent.ACTION_UP || relatedMenu(entry, v);
        });
        addRecommendation(card, null);
    }

    /** Hold OK, or Menu, on a title of yours: Playback, then its watch status and Tags (DETAILS.md, USERS_TAGS.md). */
    private boolean relatedMenu(Entry entry, View card) {
        Activity activity = (Activity)getContext();
        List<Entry> episodes = TitleMenu.episodes(activity, entry.media instanceof Tvshow ? (Tvshow)entry.media : null);
        LibraryItemMenu.show(activity, card, TitleMenu.of(activity, entry.media, episodes));
        return true;
    }

    /**
     * The season card first in each row (DETAILS.md, `tv/26`): the season's poster, "Season 1", "10 episodes · 2
     * watched" ("not started" / "all watched"), "Open season ›"; OK opens the season page. Not on single-season shows
     * or a season page's own Episodes tab (the caller decides).
     */
    private PreviewEpisodeRow.SeasonCard seasonCard(int number, List<Episode> listed) {
        int watched = 0;
        Uri poster = null;
        for (Episode episode : listed) {
            if (PreviewSeriesJourney.completed(episode))
                watched++;
            if (poster == null)
                poster = episode.getPosterUri();
        }
        if (poster == null)
            poster = series.getPosterUri();
        int total = listed.size();
        String state = watched == 0 ? "not started" : watched >= total ? "all watched" : watched + " watched";
        String line = total + (total == 1 ? " episode · " : " episodes · ") + state;
        long shown = series.getTvshowId();
        return new PreviewEpisodeRow.SeasonCard(
            seasonName(number), line, poster,
            () -> getContext().startActivity(PreviewSeasonActivity.intent(getContext(), shown, number)),
            card -> seasonMenu(card, number, listed, false));
    }

    /** The show as the library's pages know it; null when they don't. */
    private Entry libraryShow() {
        Snapshot library = library();
        if (library != null && show != null)
            for (Entry entry : library.shows)
                if (entry.show == show.getTvshowId())
                    return entry;
        return null;
    }

    /** The subtitle tracks inside the file, by language, from its media information. */
    private List<String> builtInSubtitles = new ArrayList<>();
    private Runnable subtitleFiles;

    /** R214: Find subtitles online, given where the Subtitles panel sits and what to do once a file is saved. */
    private java.util.function.BiConsumer<android.graphics.Rect, Runnable> subtitlesOnline;

    /** What Subtitle Files and Find subtitles online open (the hosting fragment's choosers). */
    public void setSubtitleActions(Runnable files,
                                   java.util.function.BiConsumer<android.graphics.Rect, Runnable> online) {
        subtitleFiles = files;
        subtitlesOnline = online;
    }

    /** R115: the subtitle files found beside the video ("English · Film.en.srt"), null while still looking. */
    private java.util.function.Supplier<List<String>> subtitleFileNames;

    public void setSubtitleFiles(java.util.function.Supplier<List<String>> names) {
        subtitleFileNames = names;
    }

    /** R115: the Subtitle files row's words: "None beside the video" when there are none. Pure, for tests. */
    static String subtitleFilesValue(List<String> names) {
        if (names == null)
            return "Looking…";
        if (names.isEmpty())
            return NONE_BESIDE;
        return names.size() == 1 ? "1 beside the video" : names.size() + " beside the video";
    }

    static final String NONE_BESIDE = "None beside the video";

    /**
     * More › Subtitles (DETAILS.md, `tv/08`): the side panel with Built In (the file's own tracks; chosen in the
     * player) · Subtitle Files (the files beside the video) · Online (Find subtitles online opens on top).
     */
    /** More › Subtitles, from the fragment (a route that once opened NOVA's subtitle wizard). */
    public void showSubtitles() {
        subtitlesPanel();
    }

    private void subtitlesPanel() {
        com.archos.mediacenter.video.leanback.FloatingPanel panel =
            new com.archos.mediacenter.video.leanback.FloatingPanel(getContext(), "Subtitles");
        panel.heading("Built In");
        List<TextView> builtIn = new ArrayList<>();
        if (builtInSubtitles.isEmpty())
            builtIn.add(panel.opener("subtitles.builtin.none", "sub", "None in the file", "", () -> {
            }));
        java.util.Set<String> named = new java.util.HashSet<>();
        for (String code : builtInSubtitles) {
            String language = SharedMetadata.languageName(code);
            if (!named.add(language))
                continue;
            TextView value = panel.opener("subtitles.builtin:" + language, "language", language, "In the file", () -> {
            });
            com.archos.mediacenter.video.leanback.FloatingPanel.flag(value, code);
            builtIn.add(value);
        }
        // The file's own tracks are information here (they are chosen in the player): no ›, not focusable.
        for (TextView value : builtIn) {
            View row = (View)value.getParent();
            row.setFocusable(false);
            View chevron = row.findViewWithTag("chevron");
            if (chevron != null)
                chevron.setVisibility(GONE);
        }
        panel.heading("Subtitle Files");
        // R115 (owner, 114141): never NOVA's old "Choose Subtitles" pop-up. With none the row says so, has no › and OK
        // does nothing; with files OK opens their list on top of the panel.
        List<String> names = subtitleFileNames == null ? null : subtitleFileNames.get();
        TextView[] filesRow = {null};
        filesRow[0] = panel.opener("subtitles.files", "file", "Subtitle files", subtitleFilesValue(names), () -> {
            List<String> found = subtitleFileNames == null ? null : subtitleFileNames.get();
            if (found == null || found.isEmpty())
                return;
            String[] icons = new String[found.size()];
            java.util.Arrays.fill(icons, "sub");
            com.archos.mediacenter.video.leanback.PreviewDialog.menu(
                getContext(), (View)filesRow[0].getParent(), "Subtitle files", found.toArray(new String[0]), icons, -1,
                n -> {
                });
        });
        TextView files = filesRow[0];
        if (names != null && names.isEmpty()) {
            View chevron = ((View)files.getParent()).findViewWithTag("chevron");
            if (chevron != null)
                chevron.setVisibility(GONE);
        }
        panel.heading("Online");
        // R214 (owner, video 11:29:43): the one Download subtitles list opens on top of this panel, in its place
        // (R257), searching inside itself; once a file is saved the panel closes with it.
        panel.opener("subtitles.online", "search", "Find subtitles online", "", () -> {
            if (subtitlesOnline != null)
                subtitlesOnline.accept(panel.place(), panel::dismiss);
        });
        panel.show((View)files.getParent());
    }

    /** RULES §14d (one row everywhere): Home's row card, 400 × 225 at 1080p, 40 px apart. */
    /** #320: room above and below a row's cards, for a grown card and its ring: the same on every tab. */
    private static final int ROW_ROOM_DP = 10;

    private int railHeight() {
        return extraCardWidth() * 9 / 16 + 2 * dp(ROW_ROOM_DP);
    }

    private int extraCardWidth() {
        return dp(PreviewCardPresenter.Card.ROW_WIDTH_DP);
    }

    private int rowGap() {
        return dp(PreviewCardPresenter.Card.ROW_GAP_DP);
    }

    /** More Like This, grouped: null = In your library, else the service the titles are on. */
    private final Map<String, List<PreviewLandscapeCard>> relatedGroups = new LinkedHashMap<>();
    private final Map<String, StreamingRepository.Provider> relatedProviders = new HashMap<>();
    private static final String IN_LIBRARY = "";

    private void addRecommendation(PreviewLandscapeCard card, StreamingRepository.Provider provider) {
        String group = provider == null ? IN_LIBRARY : provider.name;
        if (provider != null)
            relatedProviders.put(group, provider);
        relatedGroups.computeIfAbsent(group, key -> new ArrayList<>()).add(card);
        landscapeCards.add(card);
    }

    /** #364: the film's collection, when it has more than one film. */
    private List<com.archos.mediacenter.video.requests.SeerrTitle> collection() {
        List<com.archos.mediacenter.video.requests.SeerrTitle> films = requests.films();
        return films.size() > 1 && !(movie instanceof Episode) && show == null ? films : Collections.emptyList();
    }

    /**
     * #364 (DISCOVER_REQUEST.md, `tv/07`): In This Collection first, the films here as usual, the others grey with the
     * state pill under them.
     */
    private void collectionRow() {
        List<com.archos.mediacenter.video.requests.SeerrTitle> films = collection();
        filmsShown = filmsFingerprint();
        if (films.isEmpty())
            return;
        com.archos.mediacenter.video.requests.InLibrary library =
            com.archos.mediacenter.video.requests.InLibrary.of(library());
        int here = 0;
        for (com.archos.mediacenter.video.requests.SeerrTitle film : films)
            here += library.has(film) ? 1 : 0;
        JSONObject of = enrichment == null || enrichment.details == null
            ? null : enrichment.details.optJSONObject("belongs_to_collection");
        String name = of == null ? "" : of.optString("name");
        TextView heading = rowHeading(text("", 16));
        heading.setText(SupernovaStyle.beside("In This Collection", (name.isEmpty() ? "" : name + " · ") + here + " of "
            + films.size() + " in your library"));
        PreviewIcon.apply(heading, "layers", 16);
        related.addView(heading);
        HorizontalScrollView rail = new MarginRail(getContext());
        rail.setFocusable(false);
        rail.setDescendantFocusability(FOCUS_AFTER_DESCENDANTS);
        rail.setHorizontalScrollBarEnabled(false);
        rail.setClipChildren(false);
        rail.setClipToPadding(false);
        int side = rowSide();
        rail.setPadding(side, dp(ROW_ROOM_DP), side, dp(ROW_ROOM_DP));
        LinearLayout row = new LinearLayout(getContext());
        row.setClipChildren(false);
        row.setClipToPadding(false);
        rail.addView(row);
        int room = here == films.size()
            ? 0 : com.archos.mediacenter.video.leanback.requests.PilledCard.room(getContext());
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, railHeight() + room);
        size.leftMargin = -side;
        size.rightMargin = -side;
        related.addView(rail, size);
        for (com.archos.mediacenter.video.requests.SeerrTitle film : films) {
            com.archos.mediacenter.video.leanback.requests.PilledCard card =
                com.archos.mediacenter.video.leanback.requests.PilledCard.of(
                    (Activity)getContext(), film, library,
                    com.archos.mediacenter.video.leanback.requests.PilledCard.where(film, library));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(extraCardWidth(), -2);
            lp.rightMargin = rowGap();
            row.addView(card, lp);
            card.along(row);
            landscapeCards.add(card.card);
        }
    }

    /**
     * DT5 (owner, 18 Nov 2026; review-0157-2/01 2): More Like This in rows like Episodes and Extras: In your library
     * first, then one row per service, the top of Your services first, each heading with the service's colour logo.
     */
    private void layoutRelatedRows() {
        collectionRow();
        List<String> order = new ArrayList<>(relatedGroups.keySet());
        List<String> yours = new ArrayList<>(StreamingRepository.selected(getContext()));
        order.sort((a, b) -> Integer.compare(groupRank(a, yours), groupRank(b, yours)));
        int side = rowSide();
        for (String group : order) {
            LinearLayout heading = new LinearLayout(getContext());
            heading.setGravity(Gravity.CENTER_VERTICAL);
            heading.setPadding(0, 0, 0, 0);
            StreamingRepository.Provider provider = relatedProviders.get(group);
            if (provider != null) {
                ImageView logo = new ImageView(getContext());
                logo.setTag("related.heading.logo");
                PreviewProviderIcons.bindProvider(logo, provider, 0, "details.related");
                // R121: the whole logo at the heading's height, as wide as it needs.
                logo.setAdjustViewBounds(true);
                LinearLayout.LayoutParams logoSize = new LinearLayout.LayoutParams(-2, dp(22));
                logoSize.rightMargin = dp(8);
                // P74 (REVIEW_0158_18): the 22 px logo made this heading taller than Episodes' and Extras' (their
                // icon is 16 px), so "On Disney Plus" and its cards sat lower. The logo overhangs by 3 px each way
                // and the heading is exactly as tall as a plain one.
                logoSize.topMargin = -dp(3);
                logoSize.bottomMargin = -dp(3);
                heading.setClipChildren(false);
                heading.setClipToPadding(false);
                heading.addView(logo, logoSize);
            }
            TextView words = rowHeading(text(group.equals(IN_LIBRARY) ? "In Your Library" : "On " + com.archos.mediacenter.video.streaming.StreamingLinks.shown(group), 16));
            if (provider == null)
                PreviewIcon.apply(words, "library", 16);
            heading.addView(words);
            heading.setTag("related.heading:" + (group.equals(IN_LIBRARY) ? "library" : group));
            related.addView(heading);
            HorizontalScrollView rail = new MarginRail(getContext());
            rail.setFocusable(false);
            rail.setDescendantFocusability(FOCUS_AFTER_DESCENDANTS);
            rail.setHorizontalScrollBarEnabled(false);
            rail.setClipChildren(false);
            rail.setClipToPadding(false);
            rail.setPadding(side, dp(ROW_ROOM_DP), side, dp(ROW_ROOM_DP));
            LinearLayout row = new LinearLayout(getContext());
            row.setClipChildren(false);
            row.setClipToPadding(false);
            rail.addView(row);
            LinearLayout.LayoutParams railSize =
                new LinearLayout.LayoutParams(-1, railHeight());
            railSize.leftMargin = -side;
            railSize.rightMargin = -side;
            related.addView(rail, railSize);
            for (PreviewLandscapeCard card : relatedGroups.get(group)) {
                LinearLayout.LayoutParams lp =
                    new LinearLayout.LayoutParams(extraCardWidth(), extraCardWidth() * 9 / 16);
                lp.rightMargin = rowGap();
                row.addView(card, lp);
                rowKeys(card, row);
            }
        }
        spaceHeadings(related);
    }

    /** In your library first, then services in the order of Your services, then any others. */
    private int groupRank(String group, List<String> yours) {
        if (group.equals(IN_LIBRARY))
            return -1;
        StreamingRepository.Provider provider = relatedProviders.get(group);
        int at = provider == null ? -1 : yours.indexOf(String.valueOf(provider.id));
        return at < 0 ? Integer.MAX_VALUE : at;
    }

    /** The online facts arrive in helpings: a tab waits for its own, not for the first of them. */
    private boolean everythingKnown() {
        return enrichment != null && enrichment.extrasLoaded && enrichment.relatedLoaded;
    }

    private boolean hasPlayableExtras() {
        for (ScraperTrailer e : trailerList)
            if ("YouTube".equals(e.mSite) && e.mVideoKey != null && e.mVideoKey.matches("[A-Za-z0-9_-]{11}"))
                return true;
        return false;
    }

    private void renderExtras() {
        View focused = trailers.findFocus();
        Object focusKey = focused == null ? null : focused.getTag();
        int y = getScrollY();
        for (PreviewLandscapeCard old : extraCards)
            old.release();
        extraCards.clear();
        trailers.removeAllViews();
        Map<String, List<ScraperTrailer>> categories = new LinkedHashMap<>();
        for (String category : new String[] {"Trailers", "Teasers", "Behind the Scenes", "Featurettes", "Interviews",
                                             "Clips", "Other Videos"})
            categories.put(category, new ArrayList<>());
        Set<String> seen = new HashSet<>();
        for (ScraperTrailer extra : trailerList) {
            if (!"YouTube".equals(extra.mSite) || extra.mVideoKey == null ||
                !extra.mVideoKey.matches("[A-Za-z0-9_-]{11}") || !seen.add(extra.mVideoKey))
                continue;
            String type = "";
            if (enrichment != null)
                for (PreviewDetailsData.Extra value : enrichment.extras)
                    if (value.key.equals(extra.mVideoKey)) {
                        type = value.type;
                        break;
                    }
            if (type.isEmpty()) {
                String name = safe(extra.mName).toLowerCase(Locale.ROOT);
                type = name.contains("trailer")      ? "Trailer"
                       : name.contains("teaser")     ? "Teaser"
                       : name.contains("featurette") ? "Featurette"
                       : name.contains("interview")  ? "Interview"
                                                     : "Video";
            }
            String category = type.equals("Trailer")             ? "Trailers"
                              : type.equals("Teaser")            ? "Teasers"
                              : type.equals("Behind the Scenes") ? "Behind the Scenes"
                              : type.equals("Featurette")        ? "Featurettes"
                              : type.equals("Interview")         ? "Interviews"
                              : type.equals("Clip")              ? "Clips"
                                                                 : "Other Videos";
            categories.get(category).add(extra);
        }
        for (Map.Entry<String, List<ScraperTrailer>> category : categories.entrySet()) {
            if (category.getValue().isEmpty())
                continue;
            TextView heading = rowHeading(text(category.getKey(), 16));
            // DT5: one row design: every row heading has its icon (Trailers a play mark, the rest film).
            PreviewIcon.apply(heading, category.getKey().equals("Trailers") ? "play" : "film", 16);
            heading.setPadding(0, 0, 0, 0);
            trailers.addView(heading);
            HorizontalScrollView rail = new MarginRail(getContext());
            rail.setFocusable(false);
            rail.setFocusableInTouchMode(false);
            rail.setDescendantFocusability(FOCUS_AFTER_DESCENDANTS);
            rail.setHorizontalScrollBarEnabled(false);
            rail.setClipChildren(false);
            rail.setClipToPadding(false);
            // DT3 (D6): Extras rows run off the page's edges too; the padding keeps the first card where it was.
            int side = rowSide();
            rail.setPadding(side, dp(ROW_ROOM_DP), side, dp(ROW_ROOM_DP));
            LinearLayout row = new LinearLayout(getContext());
            row.setClipChildren(false);
            row.setClipToPadding(false);
            rail.addView(row);
            LinearLayout.LayoutParams railSize = new LinearLayout.LayoutParams(-1, railHeight());
            railSize.leftMargin = -side;
            railSize.rightMargin = -side;
            trailers.addView(rail, railSize);
            PreviewTrailer.warm(getContext());
            for (ScraperTrailer extra : category.getValue()) {
                PreviewLandscapeCard card = new PreviewLandscapeCard(getContext());
                card.bindVideo(safe(extra.mName),
                               PreviewExtraDuration.label(PreviewExtraDuration.cached(getContext(), extra.mVideoKey)),
                               extra.mVideoKey, diagnosticMedia());
                card.setTag("extra:" + extra.mVideoKey);
                card.showYouTubeMark();
                Diagnostics.semantic(card, "details.extra." + extra.mVideoKey);
                card.setOnClickListener(v -> PreviewTrailer.show((Activity)getContext(), extra));
                View.OnFocusChangeListener focus = card.getOnFocusChangeListener();
                card.setOnFocusChangeListener((v, active) -> {
                    if (focus != null)
                        focus.onFocusChange(v, active);
                    if (active) {
                        row.setTag(card);
                        PreviewExtraDuration.request(card, extra.mVideoKey);
                        post(this::revealContentFocus);
                    }
                });
                // One card size everywhere (D7, RULES §14d): Home's row card, the same as Episodes, 16:9.
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(extraCardWidth(),
                                                                             extraCardWidth() * 9 / 16);
                lp.setMargins(0, 0, rowGap(), 0);
                row.addView(card, lp);
                extraCards.add(card);
                rowKeys(card, row);
            }
        }
        spaceHeadings(trailers);
        restoreRowFocus(trailers, focusKey, y);
    }

    /**
     * #364 (DISCOVER_REQUEST.md, frames `03` and `05`): the page of a title that isn't in the library: how it stands is
     * its first button and its pill; then Trailer and More.
     */
    void outside() {
        outsideButton = button("Request", this::pressOutside);
        outsideButton.setTag("outside.request");
        LinearLayout buttons = (LinearLayout)play.getParent();
        buttons.addView(outsideButton, 0);
        trailer.setText("Trailer");
        margin(buttons, trailer);
        buttons.removeView(moreButton);
        margin(buttons, moreButton);
        outsidePill = new com.archos.mediacenter.video.leanback.requests.StatePill(getContext());
        outsidePill.setTag("outside.pill");
        LinearLayout copy = (LinearLayout)heroPeople.getParent();
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-2, px1080(
            com.archos.mediacenter.video.leanback.requests.StatePill.HEIGHT_PX));
        size.topMargin = px1080(12);
        copy.addView(outsidePill, copy.indexOfChild(heroPeople) + 1, size);
        showOutside();
    }

    private void showOutside() {
        com.archos.mediacenter.video.requests.SeerrTitle known = requests.title();
        com.archos.mediacenter.video.requests.TitleState state =
            known == null ? com.archos.mediacenter.video.requests.TitleState.UNKNOWN : known.state;
        outsideButton.setText(OutsideWords.button(known));
        PreviewIcon.apply(outsideButton, com.archos.mediacenter.video.leanback.requests.StatePill.icon(state.kind), 16);
        SupernovaStyle.tintIcons(outsideButton);
        if (state.onItsWay())
            outsidePill.show(state);
        else
            outsidePill.show("cloud", "Not in your library");
    }

    private void pressOutside() {
        com.archos.mediacenter.video.requests.SeerrTitle known = requests.title();
        if (known == null)
            return;
        if (known.state.free() || known.show() && known.seasons.stream().anyMatch(season -> season.free()))
            com.archos.mediacenter.video.leanback.requests.Requesting.start((Activity)getContext(), known,
                                                                            requests::again);
        else if (!known.requests.isEmpty())
            cancelMenu(outsideButton, known.requests);
    }

    /** Beside what was asked for: taking it back. */
    private void cancelMenu(View anchor, List<Integer> asked) {
        PreviewDialog.menu(getContext(), anchor, "Request", new String[] {"Cancel request"}, new String[] {"close"},
                           -1, n -> com.archos.mediacenter.video.leanback.requests.Requesting.cancel(
                               (Activity)getContext(), asked, requests::again));
    }

    private void requestSeason(int number) {
        com.archos.mediacenter.video.requests.SeerrTitle known = requests.title();
        SeasonGap gap = gaps.get(number);
        if (known == null || gap == null)
            return;
        View row = episodes.findViewWithTag("gap:" + number);
        if (!gap.state.isEmpty()) {
            List<Integer> asked = known.requestsOf(number);
            if (!asked.isEmpty() && row != null)
                cancelMenu(row, asked);
            return;
        }
        Activity activity = (Activity)getContext();
        if (gap.whole())
            com.archos.mediacenter.video.leanback.requests.Requesting.season(activity, known, number, requests::again);
        else
            com.archos.mediacenter.video.leanback.requests.Requesting.rest(activity, known, number, gap.numbers(),
                                                                           requests::again);
    }

    /** #364: the seasons as the library has them, kept to lay them out again when Seerr or TMDB has said more. */
    private Map<Integer, List<Episode>> seasonsGiven = Collections.emptyMap();
    private SortedMap<Integer, SeasonGap> gaps = new TreeMap<>();

    private void given(Map<Integer, List<Episode>> values) {
        seasonsGiven = values;
    }

    /** What is missing, where the page knows enough to say so; on a season's page, of that season. */
    private SortedMap<Integer, SeasonGap> gaps(Map<Integer, List<Episode>> seasons) {
        if (requests.title() == null || enrichment == null || movie != null)
            return new TreeMap<>();
        Map<Integer, Set<Integer>> here = new HashMap<>();
        for (Map.Entry<Integer, List<Episode>> season : seasons.entrySet())
            for (Episode episode : season.getValue())
                here.computeIfAbsent(season.getKey(), none -> new HashSet<>()).add(episode.getEpisodeNumber());
        SortedMap<Integer, SeasonGap> found =
            SeasonGap.of(requests.title(), enrichment.episodes, here, java.time.LocalDate.now());
        if (seasonNumber >= 0)
            found.keySet().retainAll(Collections.singleton(seasonNumber));
        return found;
    }

    /** The line under a season's cards that asks for what isn't here; true when one that had the remote went. */
    private boolean under(PreviewEpisodeRow row, SeasonGap gap) {
        int at = episodes.indexOfChild(row);
        TextView heading = (TextView)episodes.getChildAt(at - 1);
        String beside = gap == null ? complete(row) : gap.heading();
        heading.setText(beside.isEmpty() ? seasonName(row.season) : SupernovaStyle.beside(seasonName(row.season), beside));
        View next = episodes.getChildAt(at + 1);
        GapRow line = next instanceof GapRow ? (GapRow)next : null;
        if (gap == null) {
            boolean focused = line != null && line.isFocused();
            if (line != null)
                episodes.removeView(line);
            return focused;
        }
        if (line == null) {
            line = new GapRow(getContext());
            int number = row.season;
            line.setOnClickListener(v -> requestSeason(number));
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, GapRow.height(getContext()));
            size.topMargin = px1080(14);
            episodes.addView(line, at + 1, size);
        }
        line.show(gap);
        return false;
    }

    /** "6 of 6 episodes" beside a season that is all here, once the seasons beside it say what they lack. */
    private String complete(PreviewEpisodeRow row) {
        int held = row.held();
        return gaps.isEmpty() || row.season < 1 || held == 0 ? "" : held + " of " + held + " episodes";
    }

    private GapRow gapUnder(int row) {
        if (row < 0 || row >= episodeRows.size())
            return null;
        View next = episodes.getChildAt(episodes.indexOfChild(episodeRows.get(row)) + 1);
        return next instanceof GapRow ? (GapRow)next : null;
    }

    private static long collectionId(JSONObject film) {
        JSONObject collection = film.optJSONObject("belongs_to_collection");
        return collection == null ? 0 : collection.optLong("id");
    }

    private String identityKind() {
        return remoteDetails != null ? remoteKind : show != null || movie instanceof Episode ? "tv" : "movie";
    }

    /** Seerr has answered, or something was asked for here. */
    private void requestsChanged() {
        if (outsideButton != null)
            showOutside();
        if (requests.title() != null && movie == null) {
            setSeasons(seasonsGiven);
            rebuildTabs();
        }
        if (!requests.films().isEmpty() && !filmsShown.equals(filmsFingerprint()))
            renderRelated();
    }

    private String filmsShown = "";

    private String filmsFingerprint() {
        StringBuilder text = new StringBuilder();
        for (com.archos.mediacenter.video.requests.SeerrTitle film : requests.films())
            text.append(film.id).append(film.state.words()).append('|');
        return text.toString();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (requests != null)
            requests.there(visibility == VISIBLE);
    }

    public void bindRemote(JSONObject details, String kind, long id) {
        freshTitle(kind + ":" + id, "Details");
        remoteDetails = details;
        remoteKind = kind;
        remoteId = id;
        title.setText(details.optString("title", details.optString("name")));
        OfficialTitleArtwork.bindRemote(title, kind, id);
        plot.setText(details.optString("overview"));
        String backdrop = details.optString("backdrop_path");
        if (backdrop.matches("/[A-Za-z0-9._-]+"))
            cardArtwork(Uri.parse("https://image.tmdb.org/t/p/w1280" + backdrop));
        play.setVisibility(GONE);
        renderDetails();
        requestEnrichment();
    }

    private String firstPaintTitle = "";

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (!boundTitle.isEmpty() && !boundTitle.equals(firstPaintTitle)) {
            firstPaintTitle = boundTitle;
            Diagnostics.event(
                "details_first_paint", "media_id", diagnosticMedia(), "elapsed_ms",
                SystemClock.elapsedRealtime() - openedAt);
        }
    }

    private long diagnosticMedia() {
        return movie != null ? movie.getId() : show != null ? show.getTvshowId() : remoteId;
    }

    private long metadataIdentity() {
        if (remoteDetails != null)
            return remoteId;
        if (movie instanceof Movie)
            return ((Movie)movie).getOnlineId();
        if (tags instanceof EpisodeTags && ((EpisodeTags)tags).getShowTags() != null)
            return ((EpisodeTags)tags).getShowTags().getOnlineId();
        if (show != null && show.getShowTags() != null)
            return show.getShowTags().getOnlineId();
        Snapshot library = library();
        if (library != null)
            for (Entry entry : show != null ? library.shows : library.episodes)
                if (show != null && entry.show == show.getTvshowId() ||
                    movie != null && entry.media instanceof Video && ((Video)entry.media).getId() == movie.getId())
                    return entry.onlineId;
        return 0;
    }

    private void requestEnrichment() {
        long id = metadataIdentity();
        String kind = remoteDetails != null ? remoteKind : show != null || movie instanceof Episode ? "tv" : "movie";
        if (id <= 0)
            return;
        String key = kind + ":" + id + ":" + seasonNumber + ":" + Locale.getDefault().toLanguageTag();
        if (key.equals(enrichmentKey))
            return;
        if (!enrichmentKey.isEmpty()) {
            enrichment = null;
            peopleSignature = "";
        }
        enrichmentKey = key;
        requests.of(kind, id, remoteDetails != null);
        if (seasonNumber < 0)
            PreviewEnrichmentQueue.enqueue(getContext(), kind, id, PreviewEnrichmentQueue.FOREGROUND);
        int generation = ++enrichmentGeneration;
        if (enrichmentTask != null)
            enrichmentTask.cancel(true);
        Set<Long> local = new HashSet<>();
        Snapshot library = library();
        askedWithoutLibrary = library == null;
        if (library != null)
            for (Entry e : kind.equals("movie") ? library.movies : library.shows)
                local.add(e.onlineId);
        Context app = getContext().getApplicationContext();
        final int requestedSeason = seasonNumber;
        enrichmentTask = PreviewDetailsData.IO.submit(() -> {
            long start = SystemClock.elapsedRealtime();
            String operation = Diagnostics.operation("details_enrichment");
            try (Diagnostics.OperationScope ignored =
                     Diagnostics.operationScope(operation)) {
                if (requestedSeason < 0) {
                    PreviewDetailsData.Result core = PreviewDetailsData.cachedCore(app, kind, id);
                    if (core != null)
                        post(() -> enqueueEnrichment(core, generation));
                    Diagnostics.event(
                        "details_core_cache_ready", "media_id", id, "elapsed_ms",
                        SystemClock.elapsedRealtime() - start, "cached", core != null);
                }
                PreviewDetailsData.Result cached = requestedSeason >= 0
                                                       ? PreviewDetailsData.cachedSeason(app, id, requestedSeason)
                                                       : PreviewDetailsData.cached(app, kind, id, local);
                if (cached != null)
                    post(() -> enqueueEnrichment(cached, generation));
                Consumer<PreviewDetailsData.Result> progress =
                    partial -> post(() -> enqueueEnrichment(partial, generation));
                PreviewDetailsData.Result result =
                    requestedSeason >= 0 ? PreviewDetailsData.loadSeason(app, id, requestedSeason, progress)
                                         : PreviewDetailsData.load(app, kind, id, local, progress);
                post(() -> enqueueEnrichment(result, generation));
            } catch (Exception error) {
                Diagnostics.event(
                    "details_enrichment_unavailable", "operation_id", operation, "media_id", id, "failure_category",
                    error.getClass().getSimpleName());
                post(() -> {
                    if (generation == enrichmentGeneration)
                        enrichmentKey = "";
                });
            } finally {
                Diagnostics.event(
                    "details_enrichment", "operation_id", operation, "elapsed_ms",
                    SystemClock.elapsedRealtime() - start);
                Diagnostics.finishOperation(operation, "details_enrichment",
                                                                                     start);
            }
        });
    }

    private void applyEnrichment(PreviewDetailsData.Result result, int generation) {
        if (generation != enrichmentGeneration)
            return;
        PreviewDetailsData.Result old = enrichment;
        if (enrichment == null && remoteDetails != null) {
            enrichment = new PreviewDetailsData.Result();
            enrichment.details = remoteDetails;
        }
        enrichment = PreviewDetailsData.merge(enrichment, result);
        if (enrichment.details != null && !enrichment.details.optString("overview").isEmpty() &&
            (seasonNumber >= 0 || plot.length() == 0 || movie != null && !movie.hasScraperData()))
            plot.setText(enrichment.details.optString("overview"));
        if (artworkUri == null && !artworkReady && enrichment.details != null) {
            String path = enrichment.details.optString("backdrop_path");
            if (path.matches("/[A-Za-z0-9._-]+"))
                cardArtwork(Uri.parse("https://image.tmdb.org/t/p/w1280" + path));
        }
        if (old == null || !PreviewDetailsData.same(old.credits, enrichment.credits))
            renderEnrichedPeople();
        if (!PreviewDetailsData.sameInformation(old, enrichment, movie instanceof Episode))
            renderDetails();
        if (!relatedFingerprint(old).equals(relatedFingerprint(enrichment)))
            renderRelated();
        if (enrichment.details != null && "movie".equals(identityKind()))
            requests.collection(collectionId(enrichment.details));
        if (requests.title() != null && !enrichment.episodes.keySet().equals(
                old == null ? Collections.emptySet() : old.episodes.keySet()))
            setSeasons(seasonsGiven);
        if (!extrasFingerprint(old).equals(extrasFingerprint(enrichment))) {
            List<ScraperTrailer> extras = new ArrayList<>();
            for (PreviewDetailsData.Extra e : enrichment.extras)
                extras.add(new ScraperTrailer(ScraperTrailer.Type.SHOW_TRAILER, e.name, e.key, "YouTube", ""));
            if (enrichment.extrasLoaded || !extras.isEmpty())
                trailerList = extras;
            renderExtras();
            rebuildTabs();
            if (outsideButton != null)
                trailer.setVisibility(primaryTrailer() == null ? GONE : VISIBLE);
        }
    }

    private static String extrasFingerprint(PreviewDetailsData.Result result) {
        if (result == null)
            return "";
        StringBuilder text = new StringBuilder().append(result.extrasLoaded);
        for (PreviewDetailsData.Extra e : result.extras)
            text.append(e.key).append(e.name).append(e.type);
        return text.toString();
    }

    private static String relatedFingerprint(PreviewDetailsData.Result result) {
        if (result == null)
            return "";
        StringBuilder text = new StringBuilder().append(result.relatedLoaded);
        for (PreviewDetailsData.Remote e : result.related)
            text.append(e.title).append(e.provider == null ? 0 : e.provider.id);
        return text.toString();
    }

    private void rowKeys(View card, LinearLayout row) {
        card.setOnKeyListener((v, key, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN ||
                key != KeyEvent.KEYCODE_DPAD_LEFT && key != KeyEvent.KEYCODE_DPAD_RIGHT)
                return false;
            int next = row.indexOfChild(v) + (key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1);
            if (next >= 0 && next < row.getChildCount())
                row.getChildAt(next).requestFocus();
            return true;
        });
    }

    private void restoreRowFocus(ViewGroup area, Object key, int y) {
        if (key == null)
            return;
        View requested = area.findViewWithTag(key), target = requested;
        boolean fallback = false;
        if (target == null || !target.isShown() || !target.isFocusable()) {
            fallback = true;
            target = null;
            for (View candidate : area.getFocusables(View.FOCUS_FORWARD))
                if (candidate.isShown() && candidate.getTag() != null) {
                    target = candidate;
                    break;
                }
        }
        if (target == null)
            target = openTab();
        boolean success = target != null && target.requestFocus();
        Diagnostics.focusRestored(requested, findFocus(), fallback, success);
        scrollTo(0, y);
        final View restored = target;
        post(() -> {
            if (restored != null && restored.hasFocus())
                scrollTo(0, y);
        });
    }

    private java.util.function.Consumer<View> playVersions;

    /** R5: with two or more files for one title, Play opens the versions menu beside it. */
    public void setPlayVersions(java.util.function.Consumer<View> chooser) {
        playVersions = chooser;
    }

    public void play() {
        if (playVersions != null && versionCount > 1 && movie != null) {
            playVersions.accept(play);
            return;
        }
        if (showPlay != null) {
            showPlay.run();
            return;
        }
        ObjectAdapter adapter = actions.get();
        if (adapter == null)
            return;
        for (int id : new int[] {VideoActionAdapter.ACTION_RESUME, VideoActionAdapter.ACTION_LOCAL_RESUME,
                                 VideoActionAdapter.ACTION_PLAY, VideoActionAdapter.ACTION_PLAY_FROM_BEGIN,
                                 VideoActionAdapter.ACTION_REMOTE_RESUME})
            for (int i = 0; i < adapter.size(); i++) {
                Object item = adapter.get(i);
                if (item instanceof Action && ((Action)item).getId() == id) {
                    action.accept((Action)item);
                    return;
                }
            }
    }

    /**
     * A row heading on the tabs (RULES §26; P45 found them larger and lighter than the design): white, 32 px at 1080p,
     * medium weight, with its icon.
     */
    static TextView rowHeading(TextView heading) {
        heading.setTextColor(0xFFFFFFFF);
        heading.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        return heading;
    }

    private static String titleStyle(String label) {
        StringBuilder out = new StringBuilder();
        for (String word : label.split(" ")) {
            if (out.length() > 0)
                out.append(' ');
            if (!word.isEmpty())
                out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }

    private void refreshMoreRows() {
        if (moreDialog == null || !moreDialog.isShowing())
            return;
        for (Map.Entry<Integer, Action> row : moreRows.entrySet()) {
            Action current = PreviewMoreActions.current(actions.get(), row.getValue(), show != null);
            if (current != null)
                PreviewDialog.updateLabel(moreDialog, row.getKey(), titleStyle(String.valueOf(current.getLabel1())));
        }
    }

    private static boolean isRemoveFromLibrary(Action a) {
        long id = a.getId();
        return id == VideoActionAdapter.ACTION_UNINDEX ||
            id == TvshowActionAdapter.ACTION_UNINDEX;
    }

    /**
     * A season's menu (DETAILS.md; R332): beside More on its own page, or beside its card on the show's page. Users
     * and tags belong to the whole show, as they do in an episode's menu.
     */
    private void seasonMenu(View anchor, int number, List<Episode> listed, boolean ownPage) {
        List<String> labels = new ArrayList<>();
        List<String> icons = new ArrayList<>();
        List<Runnable> commands = new ArrayList<>();
        if (ownPage) {
            // 0.159.4: the Details tab, never NOVA's old "Subtitles and artwork" box.
            moreItem(labels, icons, commands, "Series details", "details", () -> showSection("Details", true));
            moreItem(labels, icons, commands, "Episodes", "list", () -> showSection("Episodes", true));
            restart(labels, icons, commands);
        }
        String title = titleKey();
        if (title != null) {
            moreItem(labels, icons, commands, "— Library", null, null);
            moreItem(labels, icons, commands, TagsList.ofTheShow(getContext()), TagsList.ICON,
                     TagsList.opener(getContext(), title));
        }
        if (!listed.isEmpty() && series != null) {
            long shown = series.getTvshowId();
            moreItem(labels, icons, commands, "— Files & Media", null, null);
            moreItem(labels, icons, commands, "Delete season", "delete",
                     () -> Deletion.ofSeason((Activity)getContext(), shown, number, seasonName(number)));
        }
        if (labels.isEmpty())
            return;
        GuestNotice.lock(getContext(), labels, commands, "Delete season");
        PreviewDialog.menu(getContext(), anchor, seasonName(number), labels.toArray(new String[0]),
                           icons.toArray(new String[0]), -1, n -> {
                               if (commands.get(n) != null)
                                   commands.get(n).run();
                           });
    }

    /** Starts again what Play would go on with: the film, the episode, or a show's or season's own (#304). */
    private void restart(List<String> labels, List<String> icons, List<Runnable> commands) {
        Video begun = movie != null ? movie : next;
        if (begun == null || !PreviewSeriesJourney.resumable(begun) || !(getContext() instanceof Activity))
            return;
        String name = "Restart movie";
        if (movie instanceof Episode)
            name = "Restart episode";
        else if (begun instanceof Episode)
            name = "Restart S" + ((Episode)begun).getSeasonNumber() + " E" + ((Episode)begun).getEpisodeNumber();
        moreItem(labels, icons, commands, "— Playback", null, null);
        moreItem(labels, icons, commands, name, "history",
                 () -> PlayUtils.startVideo((Activity)getContext(), begun, PlayerActivity.RESUME_NO, false, -1, null,
                                            -1));
    }

    private static String seasonName(int number) {
        return number == 0 ? "Specials" : "Season " + number;
    }

    private void more() {
        if (seasonNumber >= 0) {
            // R4 (owner, 18 Nov 2026): the Details More menu beside its button, with Delete season.
            List<Episode> listed = new ArrayList<>();
            for (PreviewEpisodeRow row : episodeRows)
                listed.addAll(row.localEpisodes());
            seasonMenu(moreButton, seasonNumber, listed, true);
            return;
        }
        // The More menu (page sheet DETAILS.md; D1, D2): beside More, an icon per item, groups Playback · Library ·
        // Files & Media, then TMDB page set apart at the foot. Only what makes sense for this title.
        ObjectAdapter adapter = actions.get();
        moreRows.clear();
        List<String> labels = new ArrayList<>();
        List<String> icons = new ArrayList<>();
        List<Runnable> commands = new ArrayList<>();
        Action watched = null;
        Action unindex = null;
        Action delete = null;
        Action fixShow = null;
        for (int i = 0; adapter != null && i < adapter.size(); i++) {
            if (!(adapter.get(i) instanceof Action))
                continue;
            Action a = (Action)adapter.get(i);
            if (PreviewMoreActions.watched(a, show != null))
                watched = a;
            else if (isRemoveFromLibrary(a))
                unindex = a;
            else if (show != null && a.getId() == TvshowActionAdapter.ACTION_CHANGE_INFO)
                fixShow = a;
            else if (show == null && a.getId() == VideoActionAdapter.ACTION_DELETE ||
                     show != null && a.getId() == TvshowActionAdapter.ACTION_DELETE)
                delete = a;
        }
        if (outsideButton != null) {
            outsideMore(labels, icons, commands);
            return;
        }
        restart(labels, icons, commands);
        if (watched != null || movie != null || unindex != null || fixShow != null) {
            moreItem(labels, icons, commands, "— Library", null, null);
            if (watched != null) {
                Action toggle = watched;
                long id = watched.getId();
                boolean markWatched = id == VideoActionAdapter.ACTION_MARK_AS_WATCHED ||
                                      id == TvshowActionAdapter.ACTION_MARK_SHOW_AS_WATCHED;
                if (markWatched)
                    moreItem(labels, icons, commands, "Mark as watched", "check", () -> action.accept(toggle));
                // R245: a started film or episode has both; a watched one only the reset.
                if (!markWatched || movie != null && movie.getResumeMs() > 0)
                    moreItem(labels, icons, commands, LibraryItemMenu.RESET, LibraryItemMenu.RESET_ICON,
                             () -> action.accept(markWatched
                                 ? new Action(VideoActionAdapter.ACTION_MARK_AS_NOT_WATCHED, LibraryItemMenu.RESET)
                                 : toggle));
            }
            String title = titleKey();
            if (title != null)
                moreItem(labels, icons, commands, TagsList.label(getContext(), title), TagsList.ICON,
                         TagsList.opener(getContext(), title));
            if (movie != null) {
                moreItem(labels, icons, commands, "Fix match", "edit",
                         () -> getContext().startActivity(new android.content.Intent(
                             getContext(), com.archos.mediacenter.video.leanback.scrapping
                                               .FixMatchActivity.class)
                             .putExtra(com.archos.mediacenter.video.leanback.scrapping.FixMatchActivity
                                           .EXTRA_VIDEO, movie)));
            }
            if (movie == null && fixShow != null) {
                // DT8 (D2): Fix match in More for a TV show too, through the show's own match action.
                Action fix = fixShow;
                moreItem(labels, icons, commands, "Fix match", "edit", () -> action.accept(fix));
            }
            if (unindex != null) {
                Action remove = unindex;
                moreItem(labels, icons, commands, "Remove from library", "remove library",
                         () -> action.accept(remove));
            }
        }
        moreItem(labels, icons, commands, "— Files & Media", null, null);
        TitleCopy.addTo(labels, icons, commands, getContext(), movie != null ? movie : show,
                        seasonNumber >= 0 || next == null ? seasonNumber : next.getSeasonNumber());
        if (show != null)
            SeriesCopies.addTo(labels, icons, commands, getContext(), metadataIdentity(), show.getName(), artworkUri);
        if (movie != null)
            moreItem(labels, icons, commands, "Subtitles", "sub",
                     this::subtitlesPanel);
        moreItem(labels, icons, commands, "Artwork", "appearance", artworkPanel);
        moreItem(labels, icons, commands, "Full description", "synopsis", this::fullDescription);
        if (delete != null && movie != null) {
            // The approved delete warning (DETAILS.md tv/21, tv/28; LIBRARY.md): versions, Clean Up, Keep file first.
            moreItem(labels, icons, commands, "Delete file", "delete",
                     () -> Deletion.onDetails((Activity)getContext(), movie));
        }
        moreCode(labels, icons, commands);
        GuestNotice.lock(getContext(), labels, commands, "Fix match", "Remove from library", "Delete file", "Artwork");
        showMore(labels, icons, commands);
    }

    /** #364: nothing of it is here to copy, tag or delete: taking the request back, and reading about it. */
    private void outsideMore(List<String> labels, List<String> icons, List<Runnable> commands) {
        com.archos.mediacenter.video.requests.SeerrTitle known = requests.title();
        if (known != null && !known.requests.isEmpty()) {
            List<Integer> asked = known.requests;
            moreItem(labels, icons, commands, "Cancel request", "close",
                     () -> com.archos.mediacenter.video.leanback.requests.Requesting.cancel(
                         (Activity)getContext(), asked, requests::again));
        }
        moreItem(labels, icons, commands, "Full description", "synopsis", this::fullDescription);
        moreCode(labels, icons, commands);
        showMore(labels, icons, commands);
    }

    private void moreCode(List<String> labels, List<String> icons, List<Runnable> commands) {
        String tmdb = tmdbPage();
        if (tmdb != null) {
            moreItem(labels, icons, commands, "— ", null, null);
            moreItem(labels, icons, commands, "TMDB page QR code", "external",
                     () -> PreviewTmdbCode.show(getContext(), tmdb));
        }
    }

    private void showMore(List<String> labels, List<String> icons, List<Runnable> commands) {
        Dialog dialog = PreviewDialog.menu(getContext(), moreButton, "More", labels.toArray(new String[0]),
                                           icons.toArray(new String[0]), -1, n -> {
                                               if (commands.get(n) != null)
                                                   commands.get(n).run();
                                           });
        moreDialog = dialog;
        dialog.setOnDismissListener(d -> {
            if (moreDialog == dialog) {
                moreDialog = null;
                moreRows.clear();
            }
        });
    }

    private final com.archos.mediacenter.video.leanback.people.HeroPeople heroPeople;

    /** Users and tags: this title's name where they are kept; null for one that isn't in the library. */
    private String titleKey() {
        if (movie == null && show == null)
            return null;
        long online = metadataIdentity();
        if (movie instanceof Movie)
            return Titles.movie(online, movie.getFilePath());
        return online > 0 ? Titles.show(online, null) : Titles.of(show != null ? show : movie);
    }

    private static void moreItem(List<String> labels, List<String> icons, List<Runnable> commands, String label,
                                 String icon, Runnable command) {
        labels.add(label);
        icons.add(icon);
        commands.add(command);
    }

    private Runnable artworkPanel;

    /** More › Artwork opens the side panel (D3); supplied by the Details screen, which knows the pictures. */
    public void setArtworkPanel(Runnable panel) {
        artworkPanel = panel;
    }

    /** The hero shows {@code uri} while the Artwork panel is on it; null shows the kept picture again (D3). */
    public void previewArtwork(Uri uri) {
        Uri shown = uri != null ? uri : artworkUri == null ? null : Uri.parse(artworkUri);
        if (cardArtwork == null || shown == null)
            return;
        try {
            com.squareup.picasso.Picasso.get().load(shown).fit().centerCrop().noFade().into(cardArtwork);
        } catch (RuntimeException unavailable) {
            // No picture loader in this process.
        }
    }

    /** Full description (R224): the title and its facts as a heading, then the text, easier to read. */
    private void fullDescription() {
        PreviewDialog.readDescription(getContext(), String.valueOf(title.getText()), meta.getText(),
                                      String.valueOf(plot.getText()));
    }

    /** P103: "movie" or "tv", for the kept ratings Home and Details share. */
    private String ratingKind() {
        if (remoteDetails != null)
            return "tv".equals(remoteKind) ? "tv" : "movie";
        return movie != null ? "movie" : "tv";
    }

    /**
     * R203 (owner, 17 Dec: "I don't need the text and where we're getting it from"): the badge and the Details tab
     * show the rating alone, on the chosen country's scale (P126); never "From the DE rating 12".
     */
    static String badge(com.archos.mediacenter.video.metadata.AgeRatingFallback.Rating rating) {
        if (rating == null)
            return "";
        return rating.rating;
    }

    private final KeptRating keptRating = new KeptRating(this::renderDetails);

    private String storedRating() {
        if (movie instanceof Movie)
            return safe(((Movie)movie).getContentRating());
        if (movie != null)
            return "";
        if (show == null)
            return "";
        if (!safe(show.getContentRating()).isEmpty())
            return show.getContentRating();
        Snapshot local = library();
        if (local == null)
            return "";
        Episode first = null;
        for (Entry entry : local.episodes) {
            if (!(entry.media instanceof Episode) || safe(((Episode)entry.media).getContentRating()).isEmpty())
                continue;
            Episode episode = (Episode)entry.media;
            if (entry.show != show.getTvshowId())
                continue;
            boolean earlier = first == null || episode.getSeasonNumber() < first.getSeasonNumber() ||
                              episode.getSeasonNumber() == first.getSeasonNumber() &&
                                  episode.getEpisodeNumber() < first.getEpisodeNumber();
            if (earlier)
                first = episode;
        }
        return first == null ? "" : first.getContentRating();
    }

    /** The title's TMDB page, when its TMDB number is known. */
    private String tmdbPage() {
        JSONObject data = enrichment != null && enrichment.details != null ? enrichment.details : remoteDetails;
        long id = data == null ? 0 : data.optLong("id", 0);
        if (id <= 0 && movie instanceof Movie)
            id = ((Movie)movie).getOnlineId();
        if (id <= 0)
            return null;
        boolean television = show != null || movie instanceof Episode || "tv".equals(remoteKind);
        return "https://www.themoviedb.org/" + (television ? "tv/" : "movie/") + id;
    }

    private ScraperTrailer primaryTrailer() {
        ScraperTrailer best = null;
        int score = 0;
        for (ScraperTrailer t : trailerList) {
            if (!"YouTube".equals(t.mSite) || t.mVideoKey == null || !t.mVideoKey.matches("[A-Za-z0-9_-]{11}"))
                continue;
            String name = t.mName == null ? "" : t.mName.toLowerCase(Locale.ROOT);
            if (!name.contains("trailer") || name.contains("fan") || name.contains("reaction"))
                continue;
            int rank = (name.contains("official") ? 4 : 1) + (name.contains("main") ? 2 : 0) +
                       (name.contains("teaser") ? -1 : 0);
            if (rank > score) {
                score = rank;
                best = t;
            }
        }
        return best;
    }

    private void chooseTrailer() {
        ScraperTrailer t = primaryTrailer();
        if (t != null)
            PreviewTrailer.show((Activity)getContext(), t);
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(deliverEnrichment);
        pendingEnrichment = null;
        enrichmentDeliveryScheduled = false;
        ViewParent shell = getParent();
        while (shell != null) {
            if (shell instanceof TopNavigation) {
                ((TopNavigation)shell).setDetailsExpanded(false);
                break;
            }
            shell = shell.getParent();
        }
        enrichmentGeneration++;
        if (enrichmentTask != null)
            enrichmentTask.cancel(true);
        if (artworkLoader != null)
            artworkLoader.cancelRequest(cardArtwork);
        if (observedActions != null) {
            observedActions.unregisterObserver(actionObserver);
            observedActions = null;
        }
        for (Presenter.ViewHolder h : providerHolders)
            providerPresenter.onUnbindViewHolder(h);
        providerHolders.clear();
        for (Presenter.ViewHolder h : cards)
            presenter.onUnbindViewHolder(h);
        cards.clear();
        for (PreviewLandscapeCard card : landscapeCards)
            card.release();
        landscapeCards.clear();
        for (PreviewLandscapeCard card : extraCards)
            card.release();
        extraCards.clear();
        super.onDetachedFromWindow();
    }
}
