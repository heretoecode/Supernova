package com.archos.mediacenter.video.player;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import androidx.preference.PreferenceManager;

import com.archos.mediacenter.utils.trakt.Trakt;
import com.archos.mediacenter.utils.videodb.VideoDbInfo;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.FilmSpace;
import com.archos.mediacenter.video.leanback.FinishedCard;
import com.archos.mediacenter.video.leanback.PreviewNotice;
import com.archos.mediacenter.video.leanback.files.SpaceChoices;
import com.archos.mediacenter.video.people.Titles;
import com.uwetrottmann.trakt5.entities.MovieIds;
import com.uwetrottmann.trakt5.entities.SyncItems;
import com.uwetrottmann.trakt5.entities.SyncMovie;
import com.uwetrottmann.trakt5.enums.Rating;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/** #365, #368: the running player's film, for the card that comes as its credits start. */
final class EndOfFilm implements FilmEnds.Film
{
    private final PlayerActivity player;
    private final BooleanSupplier busy;

    EndOfFilm(PlayerActivity player, BooleanSupplier busy)
    {
        this.player = player;
        this.busy = busy;
    }

    private static VideoDbInfo film()
    {
        PlayerService service = PlayerService.sPlayerService;
        VideoDbInfo info = service == null ? null : service.getVideoInfo();
        boolean film = info != null && info.id > 0 && info.isScraped && !info.isShow;
        return film && !PrivateMode.isActive() ? info : null;
    }

    @Override
    public Object playing()
    {
        VideoDbInfo film = film();
        return film == null ? null : film.id;
    }

    @Override
    public boolean inCredits()
    {
        PlayerService service = PlayerService.sPlayerService;
        Player playing = Player.sPlayer;
        return service != null && playing != null && service.inCredits(playing.getCurrentPosition());
    }

    @Override
    public boolean busy()
    {
        return busy.getAsBoolean();
    }

    @Override
    public void leave()
    {
        player.finish();
    }

    @Override
    public void ask(Consumer<FilmEnds.Asked> ready)
    {
        VideoDbInfo film = film();
        if (film == null)
        {
            return;
        }
        Context app = player.getApplicationContext();
        new Thread(() -> {
            FilmEnds.Asked asked = null;
            try
            {
                asked = asked(app, film);
            }
            catch (RuntimeException unavailable)
            {
                Diagnostics.error("film_end_not_asked", unavailable);
            }
            FilmEnds.Asked found = asked;
            new Handler(Looper.getMainLooper()).post(() -> ready.accept(found));
        }, "film-ends").start();
    }

    private static FilmEnds.Asked asked(Context app, VideoDbInfo film)
    {
        boolean known = film.scraperMovieId != null && film.scraperMovieId.matches("[1-9]\\d{0,8}");
        boolean rates = known && Trakt.isTraktV2Enabled(app, PreferenceManager.getDefaultSharedPreferences(app));
        String title = Titles.of(film);
        FilmSpace space = FilmSpace.of(app, film.id, title);
        return new FilmEnds.Asked(film.scraperTitle, rates, space == null ? null : space.words,
                                  new FinishedCard.Answers()
        {
            @Override
            public void rated(int rating)
            {
                Diagnostics.event("rated", "place", "film_end");
                new Thread(() -> rate(app, Integer.parseInt(film.scraperMovieId), rating), "rate").start();
            }

            @Override
            public void remove()
            {
                space.remove();
            }

            @Override
            public void keep()
            {
                SpaceChoices.keep(app, title, true);
            }

            @Override
            public void askInAWeek()
            {
                SpaceChoices.askInAWeek(app, title, System.currentTimeMillis());
            }

            @Override
            public void done()
            {
            }
        });
    }

    private static void rate(Context app, int film, int rating)
    {
        SyncItems items = new SyncItems().movies(new SyncMovie().id(MovieIds.tmdb(film))
                                                     .rating(Rating.fromValue(rating)));
        if (new Trakt(app).markAs(Trakt.ACTION_RATE, items, false).status != Trakt.Status.SUCCESS)
        {
            new Handler(Looper.getMainLooper()).post(
                () -> PreviewNotice.show(app, "Trakt didn't answer, so your rating wasn't sent.", true));
        }
    }
}
