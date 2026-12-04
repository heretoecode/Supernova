package com.archos.mediacenter.video.streaming;

import java.io.IOException;

/** Tests in other packages: one network read through the real request path. */
public final class StreamingRepositoryAccess
{
    private StreamingRepositoryAccess()
    {
    }

    public static String get(String url, okhttp3.OkHttpClient client) throws IOException
    {
        return StreamingRepository.get(url, 2 * 1024 * 1024, "", client);
    }
}
