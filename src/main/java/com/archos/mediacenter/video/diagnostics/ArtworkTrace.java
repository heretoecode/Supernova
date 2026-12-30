package com.archos.mediacenter.video.diagnostics;

import android.os.SystemClock;

/** Safe artwork lifecycle shared by bitmap routes; never accepts an artwork URL or title. */
public final class ArtworkTrace {
    private final String operation, surface, type, source;
    private final long media, started = SystemClock.elapsedRealtime();
    private boolean ended;
    private String reason = "";
    public ArtworkTrace(long media, String surface, String type, String source) {
        this.media = Math.max(0, media);
        this.surface = Diagnostics.uiLabel(surface);
        this.type = Diagnostics.uiLabel(type);
        this.source = Diagnostics.uiLabel(source);
        operation = Diagnostics.operation("artwork");
        emit("artwork_request", "unknown", "none", false, false);
    }
    public synchronized void ready(String cache) {
        if (ended)
            return;
        ended = true;
        emit("artwork_ready", cache, "none", false, false);
    }
    /** #336: with the reason in words, not only the failure's own name. */
    public synchronized void failed(Throwable error, boolean retained) {
        if (ended)
            return;
        ended = true;
        reason = ArtworkFault.words(error, source);
        emit("artwork_failed", "unknown", error == null ? "unknown" : error.getClass().getSimpleName(), retained,
             retained);
    }
    public synchronized void fallback(String category) {
        if (ended)
            return;
        ended = true;
        emit("artwork_fallback", "unknown", category, true, true);
    }
    public synchronized void cancelled() {
        if (ended)
            return;
        ended = true;
        emit("artwork_cancelled", "unknown", "superseded", false, false);
    }
    /** R243: true once the request has its answer (ready, failed, fallback or cancelled). */
    public synchronized boolean isEnded() {
        return ended;
    }
    public String operationId() {
        return operation;
    }
    private void emit(
        String event, String cache, String failure, boolean fallbackAttempted, boolean fallbackSucceeded) {
        Diagnostics.event(event, "operation_id", operation, "media_id", media, "surface", surface, "artwork_type", type,
            "source", source, "cache_layer", Diagnostics.uiLabel(cache), "failure_category",
            Diagnostics.uiLabel(failure), "elapsed_ms", SystemClock.elapsedRealtime() - started, "fallback_attempted",
            fallbackAttempted, "fallback_succeeded", fallbackSucceeded, "reason", reason);
        if (ended)
            Diagnostics.finishOperation(operation, "artwork", started);
    }
}
