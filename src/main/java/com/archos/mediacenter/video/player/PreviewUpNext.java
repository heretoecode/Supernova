package com.archos.mediacenter.video.player;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import android.app.Activity;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.leanback.*;
import com.archos.mediacenter.utils.introdb.IntroSegments;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.squareup.picasso.NetworkPolicy;
import com.squareup.picasso.Picasso;

/** In-player presentation over the existing next-episode engine; never fabricates completion. */
final class PreviewUpNext {
    private final Activity activity;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView skipPill;
    private View skipOrigin;
    private UpNextCard panel;
    private long episodeId = -1;
    private boolean dismissed;
    private View previousFocus;
    private int consumeKeyUp = -1;

    /** The player's line of controls, which the Skip button stands on (#303). */
    interface ControlsLine {
        /** The line's right end and its buttons' top and foot, on the screen; where they will be while hidden. */
        android.graphics.Rect place();

        /** Leaves this much room at the line's right end: Settings moves in and the seek bar shortens. */
        void leaveRoom(int pixels);

        /** True while a held Left or Right is moving along the film. */
        boolean seeking();

        View settings();

        View bar();

        /** The remote is in use: the controls stay a while longer. */
        void inUse();
    }

    private final java.util.function.Supplier<ControlsLine> controls;
    private final java.util.function.BooleanSupplier busy;

    PreviewUpNext(Activity activity) {
        this(activity, () -> null, () -> false);
    }

    /** {@code busy}: a panel or another card is up, and the Up Next card waits for it. */
    PreviewUpNext(Activity activity, java.util.function.Supplier<ControlsLine> controls,
                  java.util.function.BooleanSupplier busy) {
        this.activity = activity;
        this.controls = controls;
        this.busy = busy;
        handler.post(tick);
    }

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            PlayerService service = PlayerService.sPlayerService;
            Player player = Player.sPlayer;
            if (service != null && player != null && service.getVideoInfo() != null)
                card(service, player);
            segmentPill(service);
            handler.postDelayed(this, 500);
        }
    };

    /**
     * #367, F5 (`finer-settings-v1/tv/09`): the card comes as the credits start, or, when nobody knows where they
     * do, the chosen time before the end. It says how long is left; the episode's own end starts the next one.
     */
    private void card(PlayerService service, Player player) {
        long current = service.getVideoInfo().id;
        if (current != episodeId) {
            remove();
            episodeId = current;
            dismissed = false;
        }
        long duration = player.getDuration();
        long position = player.getCurrentPosition();
        boolean due = duration > 0 && position >= from(service.creditsStartMs(), duration,
                                                       PlayerChoices.nextBeforeMs(activity));
        Episode next = due && !dismissed && PlayerChoices.nextCard(activity) ? service.previewAdjacentEpisode(1)
                                                                             : null;
        if (next == null) {
            remove();
            return;
        }
        if (panel == null && !busy.getAsBoolean())
            show(next, service);
        if (panel != null)
            panel.comesIn(service.previewAutoNextEnabled() ? Math.max(0, duration - position) : -1);
    }

    /** Where the card comes: at the credits, or that much before the end. */
    static long from(long creditsStart, long duration, long before) {
        return creditsStart > 0 ? creditsStart : Math.max(0, duration - before);
    }

    private void show(Episode next, PlayerService service) {
        removeSkip();
        panel = new UpNextCard(activity, next, () -> {
            dismissed = true;
            remove();
            service.previewNavigateEpisode(1);
        }, this::keepWatching);
        FrameLayout root = activity.findViewById(android.R.id.content);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
            ProgressBadge.px(activity, UpNextCard.WIDTH_PX), -2, Gravity.TOP | Gravity.END);
        params.topMargin = ProgressBadge.px(activity, UpNextCard.TOP_PX);
        params.rightMargin = ProgressBadge.px(activity, UpNextCard.RIGHT_PX);
        root.addView(panel, params);
        // With the controls up the remote is theirs; Up goes to the card.
        if (!PlayerController.isControlBarShowing()) {
            previousFocus = activity.getCurrentFocus();
            panel.take();
        }
    }

    /** The card goes and the credits roll on; the episode's end still starts the next one where that is chosen. */
    private void keepWatching() {
        dismissed = true;
        remove();
    }

    static final long SKIP_SHOWN_MS = 10_000;
    private SegmentPrompt skipPart;
    private long skipShownAt;
    private boolean skipDismissed, skipWithControls;
    /** #367, F6 (`10`): how long the button counts down before it skips by itself. */
    static final long SKIP_COUNTS_MS = 5_000;
    private boolean skipCounting;
    private long skipLooked;
    private TextView skipNote;
    private android.animation.ValueAnimator skipDrain;

    /**
     * The Skip button (#303, owner, 25 Dec 2026; PLAYER.md, `player-v16/tv/07`, `08`): the size of the other buttons,
     * at the far right of the controls' line whether they show or not, with the remote on it as it appears so one OK
     * skips. A thin line along its foot runs down for 10 seconds, then the button goes; it comes back with the
     * controls until the part ends, as the last stop on their line.
     */
    private void segmentPill(PlayerService service) {
        SegmentPrompt live = service == null ? null : service.segmentPrompt();
        long now = SystemClock.elapsedRealtime();
        if (live != null && (skipPart == null || live.target != skipPart.target)) {
            skipPart = live;
            skipShownAt = now;
            skipDismissed = false;
            skipCounting = live.counts;
        }
        Player player = Player.sPlayer;
        int position = player == null ? -1 : player.getCurrentPosition();
        // Inside the part only: rewinding to before it (or passing its end) takes the button away.
        boolean partRunning = skipPart != null && service != null && player != null &&
            service.segmentSkippingEnabled() && position >= skipPart.start && position < skipPart.target;
        // While the next episode is offered, skipping the credits is offered no more.
        if (!partRunning || panel != null) {
            skipPart = partRunning ? skipPart : null;
            removeSkip();
            return;
        }
        if (skipCounting && !player.isPlaying())
            skipShownAt += now - skipLooked;
        skipLooked = now;
        long left = (skipPart.counts ? SKIP_COUNTS_MS : SKIP_SHOWN_MS) - (now - skipShownAt);
        if (skipCounting && left <= 0) {
            skip(skipPart);
            return;
        }
        boolean fresh = left > 0 && !skipDismissed;
        boolean controls = PlayerController.isControlBarShowing();
        if (!fresh && !controls) {
            removeSkip();
            return;
        }
        if (skipPill == null)
            showSkip(service, fresh ? left : 0);
        if (skipWithControls != controls) {
            skipWithControls = controls;
            placeSkip();
            takeRemote();
        }
        count(left, player.isPlaying());
    }

    private String skipWords(SegmentPrompt part) {
        return PlayerService.introLabels(activity).get(part.type).toLowerCase(java.util.Locale.UK);
    }

    /** "Skip intro · 3", its bar standing still while the film does, and "Back keeps the intro" under it. */
    private void count(long left, boolean playing) {
        if (skipPill == null || !skipPart.counts)
            return;
        String words = "Skip " + skipWords(skipPart);
        skipPill.setText(skipCounting ? words + " · " + (left + 999) / 1000 : words);
        if (skipDrain != null && skipCounting != !skipDrain.isPaused() || skipDrain != null && !playing) {
            if (skipCounting && playing)
                skipDrain.resume();
            else
                skipDrain.pause();
        }
        if (skipNote != null)
            skipNote.setVisibility(skipCounting && !PlayerController.isControlBarShowing() ? View.VISIBLE
                                                                                         : View.GONE);
    }

    /** The remote has gone elsewhere: the button waits to be pressed, like any other. */
    private void stopCounting() {
        if (!skipCounting)
            return;
        skipCounting = false;
        if (skipDrain != null)
            skipDrain.cancel();
        if (skipPill != null && skipPill.getBackground() instanceof SkipCountdown) {
            SkipCountdown drain = (SkipCountdown)skipPill.getBackground();
            drain.fraction = 0f;
            drain.invalidateSelf();
            skipPill.setText("Skip " + skipWords(skipPart));
        }
        if (skipNote != null)
            skipNote.setVisibility(View.GONE);
    }

    /** The remote goes to the button as it appears, and as the controls come or go, but never in mid-seek. */
    private void takeRemote() {
        ControlsLine line = controls.get();
        if (skipPill != null && (line == null || !line.seeking()))
            skipPill.requestFocus();
    }

    private void showSkip(PlayerService service, long left) {
        removeSkip();
        SegmentPrompt part = skipPart;
        skipPill = new TextView(activity);
        skipPill.setTag("playback.segment.skip");
        skipPill.setText("Skip " + skipWords(part));
        skipPill.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, dp(13));
        skipPill.setIncludeFontPadding(false);
        skipPill.setGravity(Gravity.CENTER);
        skipPill.setSingleLine(true);
        skipPill.setPadding(dp(11), 0, dp(12), 0);
        PreviewIcon icon = new PreviewIcon("skip");
        icon.setBounds(0, 0, dp(12), dp(12));
        skipPill.setCompoundDrawables(icon, null, null, null);
        skipPill.setCompoundDrawablePadding(dp(6));
        SkipCountdown drain = new SkipCountdown(dp(10), dp(2));
        drain.fraction = left > 0 ? (float)left / (part.counts ? SKIP_COUNTS_MS : SKIP_SHOWN_MS) : 0f;
        skipPill.setBackground(drain);
        skipPill.setOnFocusChangeListener((v, focused) -> inkSkip((TextView) v, icon, focused));
        inkSkip(skipPill, icon, false);
        skipPill.setFocusable(true);
        skipPill.setFocusableInTouchMode(true);
        skipPill.setOnClickListener(v -> skip(part));
        if (left > 0) {
            skipDrain = android.animation.ValueAnimator.ofFloat(drain.fraction, 0f);
            skipDrain.setDuration(left);
            skipDrain.setInterpolator(new android.view.animation.LinearInterpolator());
            skipDrain.addUpdateListener(a -> {
                drain.fraction = (float)a.getAnimatedValue();
                drain.invalidateSelf();
            });
            skipDrain.start();
        }
        FrameLayout root = activity.findViewById(android.R.id.content);
        skipWithControls = PlayerController.isControlBarShowing();
        root.addView(skipPill, new FrameLayout.LayoutParams(-2, dp(30), Gravity.END | Gravity.TOP));
        if (part.counts) {
            skipNote = text("Back keeps the " + skipWords(part), 11);
            skipNote.setTextColor(SupernovaStyle.TEXT_SECONDARY);
            skipNote.setTag("playback.segment.note");
            skipNote.setVisibility(View.GONE);
            root.addView(skipNote, new FrameLayout.LayoutParams(-2, -2, Gravity.END | Gravity.TOP));
        }
        placeSkip();
        // It rides with the controls when they rise for the Chapters and Episodes cards.
        root.getViewTreeObserver().addOnPreDrawListener(follow);
        skipOrigin = activity.getCurrentFocus();
        takeRemote();
    }

    private static void inkSkip(TextView pill, PreviewIcon icon, boolean focused) {
        int ink = focused ? SupernovaStyle.FOCUS_TEXT : 0xFFFFFFFF;
        pill.setTextColor(ink);
        icon.setColorFilter(new android.graphics.PorterDuffColorFilter(ink, android.graphics.PorterDuff.Mode.SRC_IN));
    }

    private final ViewTreeObserver.OnPreDrawListener follow = () -> {
        if (skipPill != null && PlayerController.isControlBarShowing())
            placeSkip();
        return true;
    };

    /** On the controls' line, at its far right; the line makes room for it while it shows. */
    private void placeSkip() {
        if (skipPill == null)
            return;
        FrameLayout root = activity.findViewById(android.R.id.content);
        int[] at = new int[2];
        root.getLocationOnScreen(at);
        ControlsLine line = controls.get();
        android.graphics.Rect place = line == null ? null : line.place();
        int right = place == null ? dp(28) : Math.max(0, at[0] + root.getWidth() - place.right);
        int top = place == null ? root.getHeight() - dp(100) : place.top - at[1];
        FrameLayout.LayoutParams frame = (FrameLayout.LayoutParams)skipPill.getLayoutParams();
        int height = place == null ? dp(30) : place.height();
        if (frame.rightMargin != right || frame.height != height) {
            frame.rightMargin = right;
            frame.height = height;
            skipPill.setLayoutParams(frame);
        }
        skipPill.setTranslationY(top);
        if (skipNote != null) {
            FrameLayout.LayoutParams under = (FrameLayout.LayoutParams)skipNote.getLayoutParams();
            under.rightMargin = right;
            under.topMargin = height + dp(12);
            skipNote.setLayoutParams(under);
            skipNote.setTranslationY(top);
        }
        if (line != null) {
            if (skipPill.getWidth() == 0)
                skipPill.measure(0, 0);
            line.leaveRoom(Math.max(skipPill.getWidth(), skipPill.getMeasuredWidth()) + dp(12));
        }
    }

    private void skip(SegmentPrompt part) {
        Player player = Player.sPlayer;
        if (part != null && player != null && PlayerService.isSafeAutoSkipTarget(part.target, player.getDuration())) {
            Diagnostics.event("introdb_skip_used", "mode", skipCounting ? "button_or_count" : "button", "segment",
                              part.type.name(), "target_ms", part.target);
            player.seekTo((int)part.target);
        }
        skipPart = null;
        removeSkip();
    }

    /**
     * The button's box: white with the remote on it, the controls' dark glass without (RULES §19). The time left is a
     * thin line along its foot, which shortens; the box itself stands still (#303).
     */
    static final class SkipCountdown extends android.graphics.drawable.Drawable {
        private final android.graphics.Paint paint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        private final float radius;
        private final float line;
        private boolean focused;
        float fraction = 1f;

        SkipCountdown(float radius, float line) {
            this.radius = radius;
            this.line = line;
        }

        @Override
        public boolean isStateful() {
            return true;
        }

        @Override
        protected boolean onStateChange(int[] state) {
            boolean now = SupernovaStyle.focused(state);
            if (now == focused)
                return false;
            focused = now;
            invalidateSelf();
            return true;
        }

        @Override
        public void draw(android.graphics.Canvas canvas) {
            android.graphics.RectF box = new android.graphics.RectF(getBounds());
            paint.setColor(focused ? SupernovaStyle.FOCUS_FILL : 0xB8101216);
            canvas.drawRoundRect(box, radius, radius, paint);
            float left = Math.max(0f, Math.min(1f, fraction));
            if (left == 0f)
                return;
            float from = box.left + radius;
            float to = box.right - radius;
            float foot = box.bottom - line;
            paint.setColor(focused ? SupernovaStyle.FOCUS_TEXT : 0xFFFFFFFF);
            canvas.drawRoundRect(from, foot - line, from + (to - from) * left, foot, line / 2, line / 2, paint);
        }

        @Override
        public void setAlpha(int alpha) {
            paint.setAlpha(alpha);
        }

        @Override
        public void setColorFilter(android.graphics.ColorFilter filter) {
            paint.setColorFilter(filter);
        }

        @Override
        public int getOpacity() {
            return android.graphics.PixelFormat.TRANSLUCENT;
        }
    }

    private void removeSkip() {
        ControlsLine line = controls.get();
        if (line != null && skipPill != null)
            line.leaveRoom(0);
        if (skipDrain != null) {
            skipDrain.cancel();
            skipDrain = null;
        }
        if (skipPill != null) {
            boolean restore = skipPill.hasFocus();
            skipPill.getViewTreeObserver().removeOnPreDrawListener(follow);
            if (skipPill.getParent() instanceof ViewGroup)
                ((ViewGroup)skipPill.getParent()).removeView(skipPill);
            skipPill = null;
            if (skipNote != null && skipNote.getParent() instanceof ViewGroup)
                ((ViewGroup)skipNote.getParent()).removeView(skipNote);
            skipNote = null;
            if (restore && line != null && PlayerController.isControlBarShowing() && line.bar() != null)
                line.bar().requestFocus();
            else if (restore && skipOrigin != null)
                skipOrigin.requestFocus();
        }
        skipOrigin = null;
    }

    boolean cancelFocused() {
        if (panel == null || !panel.hasFocus())
            return false;
        keepWatching();
        return true;
    }

    boolean handleKey(KeyEvent event, Runnable showHud) {
        int key = event.getKeyCode();
        if (event.getAction() == KeyEvent.ACTION_UP && key == consumeKeyUp) {
            consumeKeyUp = -1;
            return true;
        }
        if (event.getAction() != KeyEvent.ACTION_DOWN)
            return false;
        if (skipPill != null) {
            if (skipPill.hasFocus()) {
                if (key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER) {
                    if (event.getRepeatCount() == 0)
                        skipPill.performClick();
                    consumeKeyUp = key;
                    return true;
                }
                if (PlayerController.isControlBarShowing())
                    return alongTheControls(key);
                if (key == KeyEvent.KEYCODE_DPAD_DOWN) {
                    // Down brings the controls up; the button stays where it is, and keeps the remote.
                    showHud.run();
                    skipWithControls = PlayerController.isControlBarShowing();
                    skipPill.post(() -> {
                        placeSkip();
                        takeRemote();
                    });
                    consumeKeyUp = key;
                    return true;
                }
                if (key == KeyEvent.KEYCODE_BACK || key == KeyEvent.KEYCODE_DPAD_UP ||
                    key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT) {
                    // Dismiss: the part plays; it comes back only with the controls.
                    skipDismissed = true;
                    stopCounting();
                    removeSkip();
                    consumeKeyUp = key;
                    return true;
                }
            } else if (key == KeyEvent.KEYCODE_DPAD_RIGHT && controls.get() != null &&
                       controls.get().settings() != null && controls.get().settings().hasFocus()) {
                controls.get().inUse();
                skipPill.requestFocus();
                consumeKeyUp = key;
                return true;
            }
        }
        if (panel == null)
            return false;
        if (!panel.hasFocus()) {
            if (key != KeyEvent.KEYCODE_DPAD_UP)
                return false;
            previousFocus = activity.getCurrentFocus();
            panel.take();
            consumeKeyUp = key;
            return true;
        }
        if (key == KeyEvent.KEYCODE_DPAD_LEFT || key == KeyEvent.KEYCODE_DPAD_RIGHT) {
            panel.beside(key == KeyEvent.KEYCODE_DPAD_RIGHT);
        } else if (key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER) {
            View on = panel.findFocus();
            if (event.getRepeatCount() == 0 && on != null)
                on.performClick();
        } else if (key == KeyEvent.KEYCODE_DPAD_DOWN) {
            panel.clearFocus();
            if (previousFocus != null)
                previousFocus.requestFocus();
            showHud.run();
        } else if (key == KeyEvent.KEYCODE_BACK) {
            cancelFocused();
        } else if (key != KeyEvent.KEYCODE_DPAD_UP)
            return false;
        consumeKeyUp = key;
        return true;
    }

    /** With the controls up the button is the last stop on their line; Back is theirs. */
    private boolean alongTheControls(int key) {
        ControlsLine line = controls.get();
        if (line == null || key != KeyEvent.KEYCODE_DPAD_LEFT && key != KeyEvent.KEYCODE_DPAD_RIGHT &&
            key != KeyEvent.KEYCODE_DPAD_UP && key != KeyEvent.KEYCODE_DPAD_DOWN)
            return false;
        line.inUse();
        stopCounting();
        if (key == KeyEvent.KEYCODE_DPAD_LEFT && line.settings() != null)
            line.settings().requestFocus();
        if (key == KeyEvent.KEYCODE_DPAD_DOWN && line.bar() != null)
            line.bar().requestFocus();
        consumeKeyUp = key;
        return true;
    }

    private TextView text(String value, int size) {
        TextView v = new TextView(activity);
        v.setText(value);
        v.setTextSize(size);
        v.setTextColor(0xffe7eff5);
        return v;
    }

    private int dp(int value) {
        return PreviewDialog.dp(activity, value);
    }

    private void remove() {
        boolean restore = panel != null && panel.hasFocus();
        if (panel != null && panel.getParent() instanceof ViewGroup)
            ((ViewGroup)panel.getParent()).removeView(panel);
        panel = null;
        if (restore && previousFocus != null && previousFocus.isAttachedToWindow())
            previousFocus.requestFocus();
        previousFocus = null;
    }

    void stop() {
        handler.removeCallbacksAndMessages(null);
        remove();
        removeSkip();
    }
}
