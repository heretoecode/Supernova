package com.archos.mediacenter.video.leanback.details;

import android.content.Context;

import com.archos.mediacenter.video.requests.EveryMinute;
import com.archos.mediacenter.video.requests.Requests;
import com.archos.mediacenter.video.requests.Seerr;
import com.archos.mediacenter.video.requests.SeerrTitle;

import java.util.Collections;
import java.util.List;

/**
 * #364: what Seerr knows of the title on a Details page, asked as the page opens and every minute while it is there: how
 * it stands, the seasons asked for, and the other films of its collection. Nothing is asked while Seerr isn't connected
 * or the feature is switched off.
 */
final class PageRequests
{
    /** One answer. */
    private static final class Answer
    {
        SeerrTitle title;
        List<SeerrTitle> films = Collections.emptyList();
    }

    private final Context context;
    private final Runnable changed;
    private final EveryMinute<Answer> clock;
    private String kind;
    private long id;
    private long collection;
    private boolean outside;
    private boolean there;
    private Answer last = new Answer();

    PageRequests(Context context, Runnable changed)
    {
        this.context = context.getApplicationContext();
        this.changed = changed;
        clock = new EveryMinute<>(this::read, this::told);
    }

    /** {@code outside}: the page of a title that isn't in the library, whose state is always wanted. */
    void of(String titleKind, long titleId, boolean isOutside)
    {
        if (titleId == id && titleKind.equals(kind) && isOutside == outside)
        {
            return;
        }
        kind = titleKind;
        id = titleId;
        outside = isOutside;
        collection = 0;
        last = new Answer();
        again();
    }

    /** The collection a film belongs to, once TMDB has said so. */
    void collection(long known)
    {
        if (known != collection)
        {
            collection = known;
            again();
        }
    }

    private boolean wanted()
    {
        return id > 0 && Seerr.connected(context) && (wantsTitle() || wantsFilms());
    }

    private boolean wantsTitle()
    {
        return outside || SeerrTitle.SHOW.equals(kind) && Requests.on(context, Requests.MISSING_EPISODES);
    }

    private boolean wantsFilms()
    {
        return collection > 0 && Requests.on(context, Requests.MISSING_FILMS);
    }

    private Answer read()
    {
        String titleKind = kind;
        long titleId = id;
        long of = collection;
        Answer answer = new Answer();
        answer.title = wantsTitle() ? Seerr.title(context, titleKind, titleId) : null;
        answer.films = wantsFilms() ? Seerr.collection(context, of) : Collections.emptyList();
        return answer;
    }

    private void told(Answer answer)
    {
        // A server that is silent for a moment takes nothing off the page.
        answer.title = answer.title == null ? last.title : answer.title;
        answer.films = answer.films.isEmpty() ? last.films : answer.films;
        last = answer;
        changed.run();
    }

    /** Something was requested or cancelled here. */
    void again()
    {
        clock.stop();
        if (there && wanted())
        {
            clock.start();
        }
    }

    void there(boolean shown)
    {
        there = shown;
        again();
    }

    SeerrTitle title()
    {
        return last.title;
    }

    List<SeerrTitle> films()
    {
        return last.films;
    }
}
