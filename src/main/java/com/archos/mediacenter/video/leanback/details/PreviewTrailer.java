package com.archos.mediacenter.video.leanback.details;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.webkit.*;
import android.view.*;
import android.widget.*;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediascraper.ScraperTrailer;

/** Official embedded player, with an explicit fallback on devices without a WebView provider. */
public final class PreviewTrailer {
    /** P34: focus goes back to the item a video was opened from, once the window behind has focus again. */
    static void returnFocus(View cameFrom) {
        if (cameFrom == null)
            return;
        cameFrom.post(() -> {
            if (cameFrom.isAttachedToWindow() && cameFrom.isShown())
                cameFrom.requestFocus();
        });
    }

    private static volatile boolean warmed;

    /**
     * R271: the first web view loads the system's web engine, which held the screen for over a second when a trailer
     * was pressed. Details asks for it in the background once a page with trailers is up.
     */
    static void warm(Context context) {
        if (warmed)
            return;
        warmed = true;
        Context app = context.getApplicationContext();
        com.archos.mediacenter.video.data.BackgroundWork.run(() -> {
            try {
                WebSettings.getDefaultUserAgent(app);
            } catch (RuntimeException unavailable) {
                // No web engine on this device: show() says so and offers the YouTube app.
            }
        });
    }

    static boolean warmed() {
        return warmed;
    }

    public static void show(Activity activity, ScraperTrailer trailer) {
        if (!"YouTube".equals(trailer.mSite) || trailer.mVideoKey == null
            || !trailer.mVideoKey.matches("[A-Za-z0-9_-]{11}")) {
            Toast.makeText(activity, "This trailer format is not supported", Toast.LENGTH_LONG).show();
            return;
        }
        Uri fallback = Uri.parse("https://www.youtube.com/watch?v=" + trailer.mVideoKey);
        WebView web;
        try {
            web = new WebView(activity);
        } catch (RuntimeException unavailable) {
            PreviewDialog.choose(activity,
                "In-app trailers are unavailable on this device.", new String[] {
                    "Open YouTube", "Cancel"
                }, 0, n -> {
                    if (n == 0)
                        external(activity, fallback);
                });
            return;
        }
        web.getSettings().setMediaPlaybackRequiresUserGesture(false);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(false);
        web.getSettings().setAllowContentAccess(false);
        web.getSettings().setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String host = r.getUrl().getHost();
                return host == null || !(host.equals("www.youtube.com") || host.equals("www.youtube-nocookie.com"));
            }
        });
        // Trailers (D19, owner 17 Nov 2026): the video nearly full screen with a small margin round it, the page
        // blurred behind, no title bar, no buttons and no YouTube controls; the highest quality asked for; Back
        // closes.
        Dialog dialog = PreviewDialog.create(activity, "trailer");
        // P34 (owner, 27 Nov): Back from a trailer returns focus to the card that was played (RULES §16).
        View cameFrom = activity.getCurrentFocus();
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        FrameLayout layout = new FrameLayout(activity);
        layout.setBackgroundColor(0xff000000);
        web.setBackgroundColor(0xff000000);
        web.setLayerType(View.LAYER_TYPE_HARDWARE, null);
        web.setWebChromeClient(new WebChromeClient());
        web.setFocusable(false);
        web.setFocusableInTouchMode(false);
        layout.addView(web, new FrameLayout.LayoutParams(-1, -1));
        // DETAILS.md › Extras: a thin progress line at the foot, fed by the embedded player's own time.
        View progress = new View(activity);
        progress.setTag("trailer.progress");
        progress.setBackgroundColor(0xE6FFFFFF);
        progress.setPivotX(0);
        progress.setScaleX(0);
        layout.addView(progress, new FrameLayout.LayoutParams(-1, Math.max(2, dp(activity, 2)), Gravity.BOTTOM));
        web.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void progress(float fraction) {
                progress.post(() -> progress.setScaleX(Math.max(0f, Math.min(1f, fraction))));
            }
        }, "SupernovaTrailer");
        // P35 (owner, 27 Nov; DETAILS.md › Extras, `details-v3/tv/29`): a window two thirds of the screen each way
        // (1280 x 720 at 1080p), centred, with the artwork edge round it; everything behind blurred and dimmed, also
        // on Android 11 where the system blur doesn't exist (a softened snapshot of the page stands in for it).
        FrameLayout stage = new FrameLayout(activity);
        stage.setTag("trailer.stage");
        android.widget.ImageView behind = new android.widget.ImageView(activity);
        behind.setScaleType(android.widget.ImageView.ScaleType.FIT_XY);
        android.graphics.Bitmap soft = softSnapshot(activity);
        if (soft != null)
            behind.setImageBitmap(soft);
        behind.setForeground(new android.graphics.drawable.ColorDrawable(0xB3000000));
        stage.addView(behind, new FrameLayout.LayoutParams(-1, -1));
        int[] frame = window(activity.getResources().getDisplayMetrics().widthPixels,
                             activity.getResources().getDisplayMetrics().heightPixels);
        layout.setTag("trailer.window");
        // Rounded like every card (16 px at 1080p, as `details-v3/tv/29`), the video clipped to the same corners.
        layout.setForeground(new com.archos.mediacenter.video.leanback.ArtworkEdge(activity, WINDOW_RADIUS_DP, false));
        layout.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline(View view, android.graphics.Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(),
                                     WINDOW_RADIUS_DP * view.getResources().getDisplayMetrics().density);
            }
        });
        layout.setClipToOutline(true);
        stage.addView(layout, new FrameLayout.LayoutParams(frame[0], frame[1], Gravity.CENTER));
        dialog.setContentView(stage);
        dialog.setOnDismissListener(d -> {
            web.stopLoading();
            web.loadUrl("about:blank");
            web.onPause();
            layout.removeView(web);
            web.destroy();
            returnFocus(cameFrom);
        });
        dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED);
        dialog.show();
        Window window = dialog.getWindow();
        window.setBackgroundDrawableResource(android.R.color.transparent);
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        window.setDimAmount(.55f);
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND);
            window.getAttributes().setBlurBehindRadius(dp(activity, 24));
            window.setAttributes(window.getAttributes());
        }
        window.setDimAmount(0f);
        window.setGravity(Gravity.CENTER);
        window.getDecorView().setPadding(0, 0, 0, 0);
        window.setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
        web.loadDataWithBaseURL("https://" + activity.getPackageName() + "/",
            "<html style='height:100%'><body style='margin:0;background:#000;height:100%;overflow:hidden'>"
                + "<iframe id='trailer' width='100%' height='100%' src='https://www.youtube.com/embed/"
                + trailer.mVideoKey
                + "?playsinline=1&autoplay=1&controls=0&disablekb=1&fs=0&rel=0&modestbranding=1&iv_load_policy=3"
                + "&vq=hd1080&enablejsapi=1' frameborder='0' allow='autoplay; encrypted-media' ></iframe>"
                + PROGRESS_SCRIPT + "</body></html>",
            "text/html", "UTF-8", null);
    }

    /** Reads the embedded player's time twice a second and hands the share played to the progress line. */
    static final String PROGRESS_SCRIPT = "<script src='https://www.youtube.com/iframe_api'></script><script>"
        + "var player;function onYouTubeIframeAPIReady(){player=new YT.Player('trailer');"
        + "setInterval(function(){try{var d=player.getDuration();if(d>0)"
        + "SupernovaTrailer.progress(player.getCurrentTime()/d);}catch(e){}},500);}</script>";

    /** The largest 16:9 window that leaves {@code margin} round it on the screen. Pure, for tests. */
    static final int WINDOW_RADIUS_DP = 8;

    /** P35: the video window, two thirds of the screen each way at 16:9 (1280 x 720 at 1080p). Pure, for tests. */
    static int[] window(int screenWidth, int screenHeight) {
        int width = Math.round(screenWidth * 2f / 3f);
        int height = Math.round(width * 9f / 16f);
        if (height > Math.round(screenHeight * 2f / 3f)) {
            height = Math.round(screenHeight * 2f / 3f);
            width = Math.round(height * 16f / 9f);
        }
        return new int[] {width, height};
    }

    /** P35: the page behind, shrunk and grown again so it reads as blurred; null if it can't be drawn. */
    static android.graphics.Bitmap softSnapshot(Activity activity) {
        try {
            View page = activity.getWindow().getDecorView();
            if (page.getWidth() <= 0 || page.getHeight() <= 0)
                return null;
            int width = Math.max(1, page.getWidth() / 16);
            int height = Math.max(1, page.getHeight() / 16);
            android.graphics.Bitmap small =
                android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888);
            android.graphics.Canvas canvas = new android.graphics.Canvas(small);
            canvas.scale(width / (float)page.getWidth(), height / (float)page.getHeight());
            page.draw(canvas);
            return small;
        } catch (RuntimeException | OutOfMemoryError unavailable) {
            return null;
        }
    }

    static int[] size(int screenWidth, int screenHeight, int margin) {
        int width = Math.max(1, screenWidth - 2 * margin);
        int height = Math.round(width * 9f / 16f);
        if (height > screenHeight - 2 * margin) {
            height = Math.max(1, screenHeight - 2 * margin);
            width = Math.round(height * 16f / 9f);
        }
        return new int[] {width, height};
    }

    private static int dp(Activity a, int n) {
        return Math.round(n * a.getResources().getDisplayMetrics().density);
    }

    private static void external(Activity a, Uri uri) {
        try {
            a.startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(a, "No app available to open this trailer", Toast.LENGTH_LONG).show();
        }
    }
}
