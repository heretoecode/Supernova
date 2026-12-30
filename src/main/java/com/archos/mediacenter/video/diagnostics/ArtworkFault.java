package com.archos.mediacenter.video.diagnostics;

import java.io.FileNotFoundException;
import java.io.InterruptedIOException;
import java.net.ConnectException;
import java.net.SocketException;
import java.net.UnknownHostException;
import javax.net.ssl.SSLException;

/** #336: why a picture could not be shown, in words. Never its address or its name. Pure. */
final class ArtworkFault
{
    private ArtworkFault()
    {
    }

    /** {@code source} is "network" or "local" (a kept file). */
    static String words(Throwable error, String source)
    {
        boolean kept = "local".equals(source);
        for (Throwable cause = error; cause != null; cause = cause.getCause() == cause ? null : cause.getCause())
        {
            String said = String.valueOf(cause.getMessage());
            if (cause instanceof OutOfMemoryError || said.contains("OutOfMemory") || said.contains("too large"))
                return "too big to decode";
            if (said.matches("HTTP (404|410)\\b.*"))
                return "the server had none (404)";
            if (said.matches("HTTP \\d{3}\\b.*"))
                return "the server refused (" + said.substring(5, 8) + ")";
            if (cause instanceof FileNotFoundException)
                return kept ? "no artwork file" : "the server had none";
            if (cause instanceof UnknownHostException || cause instanceof ConnectException
                || cause instanceof SocketException || cause instanceof SSLException)
                return "the address failed (no connection)";
            if (cause instanceof InterruptedIOException)
                return "the server took too long";
            if (said.contains("decode") || said.contains("Unrecognized type"))
                return kept ? "the kept file is not a picture" : "what came was not a picture";
        }
        return error == null ? "not known" : "not known (" + error.getClass().getSimpleName() + ")";
    }
}
