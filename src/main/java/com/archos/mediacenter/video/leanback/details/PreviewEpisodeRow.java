package com.archos.mediacenter.video.leanback.details;

import android.app.Activity;
import android.net.Uri;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.leanback.HideSpoilers;
import com.archos.mediacenter.video.leanback.LibraryHealth;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.PreviewFocusRecycler;
import com.archos.mediacenter.video.leanback.PreviewSeriesJourney;
import com.archos.mediacenter.video.leanback.presenter.PreviewCardPresenter;
import com.archos.mediacenter.video.player.TitleBlockLine;
import com.archos.mediacenter.video.utils.WhileOnScreen;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

/** One season's row on Details' Episodes tab: recycled, so a long season doesn't ask for all its pictures at once. */
final class PreviewEpisodeRow extends PreviewFocusRecycler
{
    /** The card first in the row (DETAILS.md › Episodes tab): OK opens the season's page, long-press its menu. */
    static final class SeasonCard
    {
        final String name;
        final String line;
        final Uri poster;
        final Runnable open;
        final Consumer<View> menu;

        SeasonCard(String name, String line, Uri poster, Runnable open, Consumer<View> menu)
        {
            this.name = name;
            this.line = line;
            this.poster = poster;
            this.open = open;
            this.menu = menu;
        }
    }

    private static final int SEASON_CARD = 1;

    /** Its card's own number among the cards; an episode's is its number in the library. */
    private static final long SEASON_CARD_ID = -2;

    /** The season this row lists. */
    final int season;
    private final Activity activity;
    /** P3: the copies of an episode. */
    private final Function<Episode, List<Episode>> copies;
    private final List<Episode> episodes = new ArrayList<>();
    /** #364: what the row shows after its season's card: an {@link Episode}, or one that isn't here. */
    private final List<Object> shownHere = new ArrayList<>();
    /** What OK does on an episode that isn't here. */
    private Runnable ask;
    /** Null when no season's card leads the row. */
    private SeasonCard card;
    private int remembered;

    PreviewEpisodeRow(Activity activity, int season, Function<Episode, List<Episode>> copies)
    {
        super(activity);
        this.activity = activity;
        this.season = season;
        this.copies = copies;
        setLayoutManager(new LinearLayoutManager(activity, HORIZONTAL, false));
        setItemAnimator(null);
        setClipChildren(false);
        setClipToPadding(false);
        setPadding(PreviewDialog.dp(activity, 5), PreviewDialog.dp(activity, 6), PreviewDialog.dp(activity, 5),
                   PreviewDialog.dp(activity, 6));
        Cards cards = new Cards();
        cards.setHasStableIds(true);
        setAdapter(cards);
    }

    /**
     * What the row lists now. A card that stays is the same card, so the remote stays where it is (R359); when the
     * one under the remote goes, the remote first moves to the nearest that stays. False when none does.
     */
    boolean show(List<Episode> now, SeasonCard lead)
    {
        return show(now, lead, null, null);
    }

    /** {@code gap}: the episodes that aren't in the library, grey in their places; null when none are missing. */
    boolean show(List<Episode> now, SeasonCard lead, SeasonGap gap, Runnable request)
    {
        ask = request;
        List<Object> all = new ArrayList<>(now);
        for (SeasonGap.Missing missing : gap == null ? new ArrayList<SeasonGap.Missing>() : gap.missing)
        {
            all.add(missing);
        }
        all.sort(java.util.Comparator.comparingInt(PreviewEpisodeRow::number));
        Set<Long> stay = new HashSet<>();
        if (lead != null)
        {
            stay.add(SEASON_CARD_ID);
        }
        for (Object item : all)
        {
            stay.add(idOf(item));
        }
        boolean kept = !hasFocus() || stay.contains(idAt(remembered)) || focusNearest(stay);
        long stood = idAt(remembered);
        card = lead;
        episodes.clear();
        episodes.addAll(now);
        shownHere.clear();
        shownHere.addAll(all);
        int place = placeOf(stood);
        remembered = place >= 0 ? place : Math.max(0, Math.min(remembered, count() - 1));
        getAdapter().notifyDataSetChanged();
        return kept;
    }

    /** How many of its episodes are in the library. */
    int held()
    {
        return episodes.size();
    }

    private static int number(Object item)
    {
        return item instanceof Episode ? ((Episode) item).getEpisodeNumber() : ((SeasonGap.Missing) item).number;
    }

    /** An episode's number in the library; one that isn't there goes by its place in the season. */
    private static long idOf(Object item)
    {
        return item instanceof Episode ? ((Episode) item).getId() : -1000L - ((SeasonGap.Missing) item).number;
    }

    private boolean focusNearest(Set<Long> stay)
    {
        for (int away = 1; away < count(); away++)
        {
            for (int place : new int[] {remembered + away, remembered - away})
            {
                ViewHolder made = stay.contains(idAt(place)) ? findViewHolderForAdapterPosition(place) : null;
                if (made != null && made.itemView.requestFocus())
                {
                    return true;
                }
            }
        }
        return false;
    }

    /** 1 while the season's card leads the row. */
    private int lead()
    {
        return card == null ? 0 : 1;
    }

    private int count()
    {
        return shownHere.size() + lead();
    }

    /** The number of the card at this place; none outside the row. */
    private long idAt(int place)
    {
        if (place < 0 || place >= count())
        {
            return NO_ID;
        }
        return place < lead() ? SEASON_CARD_ID : idOf(shownHere.get(place - lead()));
    }

    private int placeOf(long id)
    {
        for (int place = 0; place < count(); place++)
        {
            if (idAt(place) == id)
            {
                return place;
            }
        }
        return -1;
    }

    /** What the card at this place is called: the tag it carries. */
    private String nameAt(int place)
    {
        return place < lead() ? "season-card" : "episode:" + idAt(place);
    }

    /** The season's episodes that are in the library. */
    List<Episode> localEpisodes()
    {
        return new ArrayList<>(episodes);
    }

    /** RULES §14d (one row everywhere): Home's row card, 400 × 225 at 1080p. */
    private int cardWidth()
    {
        return PreviewDialog.dp(getContext(), PreviewCardPresenter.Card.ROW_WIDTH_DP);
    }

    @Override
    public void requestChildFocus(View child, View focused)
    {
        super.requestChildFocus(child, focused);
        View item = findContainingItemView(focused);
        int place = item == null ? NO_POSITION : getChildAdapterPosition(item);
        if (place >= 0)
        {
            remembered = place;
        }
    }

    boolean focusEpisode(long id)
    {
        int place = placeOf(id);
        if (place < 0)
        {
            return false;
        }
        remembered = place;
        focusRemembered();
        return true;
    }

    /** The remote onto the card of this name; false while the row hasn't got it, or hasn't made it yet. */
    boolean focusCard(String name)
    {
        for (int place = 0; place < count(); place++)
        {
            if (nameAt(place).equals(name))
            {
                remembered = place;
                scrollToPosition(place);
                return rememberedTakesFocus();
            }
        }
        return false;
    }

    void focusRemembered()
    {
        if (count() == 0)
        {
            return;
        }
        scrollToPosition(remembered);
        if (rememberedTakesFocus())
        {
            return;
        }
        // Wait for the card itself, not an arbitrary time delay: off-screen cards do not exist yet.
        WhileOnScreen.beforePictures(this, this::rememberedTakesFocus);
        requestLayout();
    }

    /** False while the remembered card isn't made yet. */
    private boolean rememberedTakesFocus()
    {
        ViewHolder holder = findViewHolderForAdapterPosition(remembered);
        if (holder == null)
        {
            return false;
        }
        holder.itemView.requestFocus();
        return true;
    }

    @Override
    public View focusSearch(View focused, int direction)
    {
        View next = super.focusSearch(focused, direction);
        if (direction == FOCUS_LEFT || direction == FOCUS_RIGHT)
        {
            View cursor = next;
            while (cursor != null && cursor != this)
            {
                cursor = cursor.getParent() instanceof View ? (View) cursor.getParent() : null;
            }
            if (cursor == null)
            {
                return focused;
            }
        }
        return next;
    }

    private final class Cards extends RecyclerView.Adapter<ViewHolder>
    {
        @Override
        public int getItemCount()
        {
            return count();
        }

        @Override
        public long getItemId(int place)
        {
            return idAt(place);
        }

        @Override
        public int getItemViewType(int place)
        {
            return place < lead() ? SEASON_CARD : 0;
        }

        @Override
        public ViewHolder onCreateViewHolder(ViewGroup parent, int type)
        {
            PreviewLandscapeCard made = new PreviewLandscapeCard(activity);
            LayoutParams size = new LayoutParams(cardWidth(), -1);
            size.rightMargin = PreviewDialog.dp(activity, PreviewCardPresenter.Card.ROW_GAP_DP);
            made.setLayoutParams(size);
            return new ViewHolder(made)
            {
            };
        }

        @Override
        public void onBindViewHolder(ViewHolder holder, int place)
        {
            PreviewLandscapeCard shown = (PreviewLandscapeCard) holder.itemView;
            shown.setTag(nameAt(place));
            Object item = place < lead() ? null : shownHere.get(place - lead());
            shown.outside(item instanceof SeasonGap.Missing);
            if (place < lead())
            {
                shown.bindSeason(card.poster, card.name, card.line);
                actions(shown, card.open, card.menu);
            }
            else if (item instanceof Episode)
            {
                episode(shown, (Episode) item);
            }
            else
            {
                missing(shown, (SeasonGap.Missing) item);
            }
        }

        @Override
        public void onViewRecycled(ViewHolder holder)
        {
            ((PreviewLandscapeCard) holder.itemView).release();
        }
    }

    private void missing(PreviewLandscapeCard shown, SeasonGap.Missing episode)
    {
        boolean whole = episodes.isEmpty();
        shown.bind(whole ? "Episode " + episode.number : episode.number + " · Not in your library", episode.line, null, false, 0, "details.episodes",
                   "missing_episode");
        shown.progress.setVisibility(View.GONE);
        actions(shown, () -> {
            if (ask != null)
            {
                ask.run();
            }
        }, held -> {
        });
    }

    private void episode(PreviewLandscapeCard shown, Episode episode)
    {
        String length = episode.getDurationMs() > 0 ? TitleBlockLine.minutes(episode.getDurationMs()) + " min" : "";
        LibraryHealth.State state = LibraryHealth.state(activity, episode);
        Uri still = episode.getPictureUri();
        shown.bind(episode.getEpisodeNumber() + " · " + episode.getEpisodeName(),
                   state != LibraryHealth.State.AVAILABLE ? LibraryHealth.message(state)
                   : length + (PreviewSeriesJourney.completed(episode) ? " · Watched" : ""),
                   still != null ? still : episode.getPreviewBackdrop(), true, episode.getId(), "details.episodes",
                   "episode_still", still != null && HideSpoilers.hides(activity, episode));
        shown.progress.setProgress(PreviewCardPresenter.progress(episode.getResumeMs(), episode.getDurationMs()));
        shown.progress.setVisibility(episode.getResumeMs() > 0 ? View.VISIBLE : View.GONE);
        // Episodes (owner, 18 Nov 2026): OK plays the episode at once; long-press or Menu opens the same menu as
        // More, beside the card (PreviewEpisodeMenu).
        // P3 (owner, 27 Nov): an episode with more than one copy offers the same version menu as films.
        actions(shown, () -> PreviewEpisodeMenu.playChoosing(activity, shown, episode, copies.apply(episode)),
                held -> PreviewEpisodeMenu.show(activity, held, episode, localEpisodes()));
    }

    /** OK opens; holding it, or Menu, opens the card's own menu. */
    private static void actions(View shown, Runnable open, Consumer<View> menu)
    {
        shown.setOnClickListener(v -> open.run());
        shown.setOnLongClickListener(v -> {
            menu.accept(v);
            return true;
        });
        shown.setOnKeyListener((v, key, event) -> {
            if (key != KeyEvent.KEYCODE_MENU)
            {
                return false;
            }
            if (event.getAction() == KeyEvent.ACTION_UP)
            {
                menu.accept(v);
            }
            return true;
        });
    }
}
