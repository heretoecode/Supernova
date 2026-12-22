package com.archos.mediacenter.video.leanback.presenter;

import android.content.Context;
import android.net.Uri;

import com.squareup.picasso.Picasso;
import com.squareup.picasso.Request;
import com.squareup.picasso.RequestHandler;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

import okio.Okio;

/**
 * R270 (19 Dec report: 200 s of artwork file checks on the screen's own thread). Answers a card's request for its
 * picture ({@link CardPosters#request}) on the picture loader's own threads: the card-sized copy when there is one,
 * else the original, with the copy made for next time.
 */
public final class CardPosterRequestHandler extends RequestHandler
{
    private final Context context;

    public CardPosterRequestHandler(Context context)
    {
        this.context = context.getApplicationContext();
        CardPosters.handled(true);
    }

    @Override
    public boolean canHandleRequest(Request request)
    {
        return CardPosters.SCHEME.equals(request.uri.getScheme());
    }

    @Override
    public Result load(Request request, int networkPolicy) throws IOException
    {
        Uri original = CardPosters.original(request.uri);
        // The card fetches a missing file again from its source (ArtworkRecovery); ahead of a card it is left alone.
        if (ArtworkRecovery.missingLocal(original))
            throw new FileNotFoundException("Kept artwork is gone");
        int width = Integer.parseInt(request.uri.getQueryParameter("w"));
        int height = Integer.parseInt(request.uri.getQueryParameter("h"));
        Uri found = CardPosters.prefer(context, original, width, height);
        if (found.equals(original))
            CardPosters.make(context, original, width, height);
        return new Result(Okio.source(new File(found.getPath())), Picasso.LoadedFrom.DISK);
    }
}
