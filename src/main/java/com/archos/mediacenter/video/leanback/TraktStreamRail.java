package com.archos.mediacenter.video.leanback;

import android.app.Activity;
import android.content.Context;
import android.net.Uri;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;
import com.archos.mediacenter.video.leanback.details.PreviewLandscapeCard;
import com.archos.mediacenter.video.leanback.presenter.PreviewCardPresenter;
import com.archos.mediacenter.video.leanback.trakt.TraktRows;
import com.archos.mediacenter.video.leanback.trakt.TraktRows.Stream;
import com.archos.mediacenter.video.streaming.PreviewProviderIcons;
import com.archos.mediacenter.video.streaming.StreamingActions;
import com.archos.mediacenter.video.streaming.StreamingRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * The cards of a Trakt list row on Home (TRAKT_ROW.md {@code tv-v4/05}): the one row card with the title's picture and
 * its service's logo centred. OK opens the title in that service's app; a long press edits the row.
 */
final class TraktStreamRail extends RecyclerView.Adapter<TraktStreamRail.Holder>
{
    static final class Holder extends RecyclerView.ViewHolder
    {
        final PreviewLandscapeCard card;

        Holder(PreviewLandscapeCard card)
        {
            super(card);
            this.card = card;
        }
    }

    private final List<Stream> streams;
    private Runnable edit;

    TraktStreamRail(List<Stream> streams, Runnable edit)
    {
        this.streams = new ArrayList<>(streams);
        this.edit = edit;
        setHasStableIds(true);
    }

    /**
     * The titles {@code row} shows: those of its list you can stream and don't have, from its last check. None while
     * Where to watch is off. {@code checked} runs when the day's new check is done.
     */
    static List<Stream> titles(Context context, PreviewHomeRows.Row row, PreviewLibraryLoader.Snapshot library,
                               boolean loaded, Runnable checked)
    {
        List<Stream> shown = new ArrayList<>();
        if (!StreamingRepository.enabled(context))
        {
            return shown;
        }
        Set<String> owned = TraktListWindow.owned(library);
        if (loaded)
        {
            TraktRows.check(context, row.id, row.list, row.yours, row.maximum, owned, checked);
        }
        TraktRows.Found kept = TraktRows.kept(context, row.id);
        for (Stream stream : kept == null ? List.<Stream>of() : kept.streams())
        {
            if (!owned.contains(stream.kind() + ":" + stream.tmdb()) && shown.size() < row.maximum)
            {
                shown.add(stream);
            }
        }
        return shown;
    }

    /** Where to watch, your country or your services changed: Home's Trakt rows show other titles, or hide. */
    static boolean dependsOn(String key)
    {
        return key.equals(StreamingRepository.ENABLED) || key.equals("streaming_country")
            || key.startsWith("streaming_providers_");
    }

    /** New titles in place, so the card the remote is on stays where it is. */
    void update(List<Stream> next, Runnable edits)
    {
        edit = edits;
        List<Stream> old = new ArrayList<>(streams);
        streams.clear();
        streams.addAll(next);
        DiffUtil.calculateDiff(new DiffUtil.Callback()
        {
            @Override
            public int getOldListSize()
            {
                return old.size();
            }

            @Override
            public int getNewListSize()
            {
                return streams.size();
            }

            @Override
            public boolean areItemsTheSame(int a, int b)
            {
                return old.get(a).key().equals(streams.get(b).key());
            }

            @Override
            public boolean areContentsTheSame(int a, int b)
            {
                return Objects.equals(old.get(a), streams.get(b));
            }
        }).dispatchUpdatesTo(this);
    }

    /** Where a card is, by its tag; the first when it has gone. */
    static int position(List<Stream> streams, String tag, int before)
    {
        for (int i = 0; i < streams.size(); i++)
        {
            if (streams.get(i).key().equals(tag))
            {
                return i;
            }
        }
        return Math.min(before, Math.max(0, streams.size() - 1));
    }

    @Override
    public long getItemId(int position)
    {
        return streams.get(position).key().hashCode();
    }

    @Override
    public int getItemCount()
    {
        return streams.size();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type)
    {
        PreviewLandscapeCard card = new PreviewLandscapeCard(parent.getContext());
        card.setLayoutParams(cardSize(parent.getContext()));
        return new Holder(card);
    }

    /** The one row card's size on Home, with the gap after it. */
    static RecyclerView.LayoutParams cardSize(Context context)
    {
        RecyclerView.LayoutParams size = new RecyclerView.LayoutParams(
            PreviewDialog.dp(context, PreviewCardPresenter.Card.ROW_WIDTH_DP),
            PreviewDialog.dp(context,
                             PreviewCardPresenter.Card.ROW_PICTURE_DP + PreviewCardPresenter.Card.ROW_CAPTION_DP));
        size.rightMargin = PreviewDialog.dp(context, PreviewCardPresenter.Card.ROW_GAP_DP);
        return size;
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position)
    {
        Stream stream = streams.get(position);
        PreviewLandscapeCard card = holder.card;
        card.bind(stream.title(), stream.line(),
                  stream.picture().isEmpty() ? null : Uri.parse("https://image.tmdb.org/t/p/w780" + stream.picture()),
                  true, stream.tmdb(), "home.trakt", "landscape");
        PreviewProviderIcons.bindProvider(
            card.availability, new StreamingRepository.Provider(stream.service(), stream.serviceName(), stream.logo()),
            stream.tmdb(), "home.trakt");
        card.showServiceLogo();
        card.setTag(stream.key());
        card.setContentDescription(stream.title() + " · " + stream.line() + " · " + stream.serviceName());
        card.setOnClickListener(v -> {
            if (v.getContext() instanceof Activity)
            {
                StreamingActions.openTitle((Activity) v.getContext(), stream.serviceName(), stream.kind(),
                                           stream.tmdb(), stream.name(), "");
            }
        });
        card.setOnLongClickListener(v -> {
            edit.run();
            return true;
        });
    }

    @Override
    public void onViewRecycled(@NonNull Holder holder)
    {
        holder.card.release();
    }
}
