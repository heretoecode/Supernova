package com.archos.mediacenter.video.streaming;

import java.io.IOException;

/** Tests in other packages: one network read through the real request path. */
public final class StreamingRepositoryAccess
{
    /** The services chosen in Settings. */
    static void choose(android.content.Context context, int provider)
    {
        StreamingRepository.prefs(context).edit()
            .putStringSet(StreamingRepository.PROVIDERS + StreamingRepository.country(context),
                          java.util.Set.of(Integer.toString(provider)))
            .commit();
    }

    private StreamingRepositoryAccess()
    {
    }

    public static String get(String url, okhttp3.OkHttpClient client) throws IOException
    {
        return StreamingRepository.get(url, 2 * 1024 * 1024, "", client);
    }
}
