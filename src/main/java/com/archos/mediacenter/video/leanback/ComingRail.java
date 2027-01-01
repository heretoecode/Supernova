package com.archos.mediacenter.video.leanback;

import android.app.Activity;
import android.content.Context;
import android.net.Uri;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.preference.PreferenceManager;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.archos.mediacenter.video.leanback.details.PreviewLandscapeCard;
import com.archos.mediacenter.video.leanback.presenter.PreviewCardPresenter;
import com.archos.mediacenter.video.leanback.requests.TitlePages;
import com.archos.mediacenter.video.requests.Coming;
import com.archos.mediacenter.video.requests.EveryMinute;
import com.archos.mediacenter.video.requests.Requests;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * #364: the cards of Home › Coming to Your Library (DISCOVER_REQUEST.md, `tv/09`): what is downloading with how much of
 * it has come, then what is next, quieter. OK opens the title's page.
 */
final class ComingRail extends RecyclerView.Adapter<ComingRail.Holder>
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

    /** What the servers last said, asked while Home is in front; kept, so the row is there as Home opens again. */
    static final class News
    {
        private static final int MOST = 15;
        private static List<Coming> last = Collections.emptyList();

        private final Context context;
        private final EveryMinute<List<Coming>> clock;

        News(Context context, Runnable changed)
        {
            this.context = context.getApplicationContext();
            clock = new EveryMinute<>(() -> Coming.read(this.context, days(this.context)), found -> {
                List<Coming> shown = new ArrayList<>(found.subList(0, Math.min(MOST, found.size())));
                if (!shown.toString().equals(last.toString()))
                {
                    last = shown;
                    changed.run();
                }
            });
        }

        void there(boolean homeInFront)
        {
            if (homeInFront && wanted(context) && PreferenceManager.getDefaultSharedPreferences(context)
                    .getBoolean(Requests.COMING, true))
            {
                clock.start();
            }
            else
            {
                clock.stop();
            }
        }

        List<Coming> titles()
        {
            return wanted(context) ? last : Collections.emptyList();
        }

        static boolean wanted(Context context)
        {
            return Requests.waitsFor(context, Requests.COMING) == null;
        }

        private static int days(Context context)
        {
            return Integer.parseInt(PreferenceManager.getDefaultSharedPreferences(context)
                                        .getString(Requests.COMING_DAYS, "7"));
        }

        static void forget()
        {
            last = Collections.emptyList();
        }
    }

    private final List<Coming> titles;

    ComingRail(List<Coming> titles)
    {
        this.titles = new ArrayList<>(titles);
        setHasStableIds(true);
    }

    static String tag(Coming title)
    {
        return "coming:" + title.key();
    }

    /** New words in place, so the card the remote is on stays where it is. */
    void update(List<Coming> next)
    {
        List<Coming> old = new ArrayList<>(titles);
        titles.clear();
        titles.addAll(next);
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
                return titles.size();
            }

            @Override
            public boolean areItemsTheSame(int a, int b)
            {
                return old.get(a).key().equals(titles.get(b).key());
            }

            @Override
            public boolean areContentsTheSame(int a, int b)
            {
                return old.get(a).toString().equals(titles.get(b).toString());
            }

            @Override
            public Object getChangePayload(int a, int b)
            {
                // The same card says it, rather than another in its place.
                return Boolean.TRUE;
            }
        }).dispatchUpdatesTo(this);
    }

    /** Where a card is, by its tag; the place it had when it has gone. */
    static int position(List<Coming> titles, String tag, int before)
    {
        for (int i = 0; i < titles.size(); i++)
        {
            if (tag(titles.get(i)).equals(tag))
            {
                return i;
            }
        }
        return Math.min(before, Math.max(0, titles.size() - 1));
    }

    @Override
    public long getItemId(int position)
    {
        return titles.get(position).key().hashCode();
    }

    @Override
    public int getItemCount()
    {
        return titles.size();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type)
    {
        PreviewLandscapeCard card = new PreviewLandscapeCard(parent.getContext());
        card.setLayoutParams(TraktStreamRail.cardSize(parent.getContext()));
        return new Holder(card);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position)
    {
        Coming title = titles.get(position);
        PreviewLandscapeCard card = holder.card;
        card.bind(title.name, title.line, title.artwork.isEmpty() ? null : Uri.parse(title.artwork), false, title.id,
                  "home.coming", "backdrop");
        card.coming(title.percent);
        card.setTag(tag(title));
        card.setOnClickListener(v -> {
            if (v.getContext() instanceof Activity)
            {
                TitlePages.open((Activity) v.getContext(), title.kind, title.id, title.name, title.backdrop());
            }
        });
    }

    @Override
    public void onViewRecycled(@NonNull Holder holder)
    {
        holder.card.release();
    }
}
