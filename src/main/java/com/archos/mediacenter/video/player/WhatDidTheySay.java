package com.archos.mediacenter.video.player;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.utils.VideoMetadata;
import com.archos.mediacenter.video.utils.VideoUtils;

/**
 * "What did they say?" (#371; `ai-picks-v1/tv/04`): back ten seconds with the subtitles on, until the moment it was
 * asked; then they go off by themselves. The subtitle chosen for the video is never changed.
 */
final class WhatDidTheySay
{
    static final int BACK_MS = 10_000;
    static final String TAG = "player.what-did-they-say";
    private static final int EVERY_MS = 250;
    private static final int NOTICE_MS = 4_000;
    /** Gone further back than this, it isn't the same moment any more. */
    private static final int ELSEWHERE_MS = 5_000;

    /** What the player can do; tests answer for it. */
    interface Film
    {
        int position();

        /** Plays on from there. */
        void playFrom(int ms);

        /** A subtitle the viewer chose is on. */
        boolean reading();

        /** The track to read from, or -1 when the video has none. */
        int track();

        /** Shows this track, or -1 for none, without choosing it. */
        void show(int track);
    }

    private final Activity activity;
    private final Film film;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable watch = this::watch;
    private final Runnable gone = this::removeNotice;
    private TextView notice;
    private int until = -1;
    private int from;

    WhatDidTheySay(Activity activity, Film film)
    {
        this.activity = activity;
        this.film = film;
    }

    void ask()
    {
        int now = film.position();
        int back = Math.max(0, now - BACK_MS);
        String words = "Back " + Math.round((now - back) / 1000f) + " s";
        if (!film.reading())
        {
            int track = film.track();
            words += track < 0 ? " · no subtitles to show" : "";
            if (track >= 0)
            {
                until = Math.max(until, now);
                from = back;
                // First the track, then the way back, so that its lines are read on the way.
                film.show(track);
                words += " · subtitles on until " + time(until);
                handler.removeCallbacks(watch);
                handler.postDelayed(watch, EVERY_MS);
            }
        }
        film.playFrom(back);
        say(words);
        Diagnostics.event("what_did_they_say", "subtitles", until >= 0);
    }

    private void watch()
    {
        if (until < 0)
        {
            return;
        }
        if (film.reading())
        {
            // A subtitle has been chosen meanwhile: that one stays.
            until = -1;
            return;
        }
        int now = film.position();
        if (now > until || now < from - ELSEWHERE_MS)
        {
            off();
            return;
        }
        handler.postDelayed(watch, EVERY_MS);
    }

    private void off()
    {
        until = -1;
        film.show(-1);
    }

    /** Another video, or the player is going: nothing of it is left behind. */
    void stop()
    {
        handler.removeCallbacks(watch);
        handler.removeCallbacks(gone);
        if (until >= 0)
        {
            off();
        }
        removeNotice();
    }

    /** "42:10", "1:02:10". */
    static String time(int ms)
    {
        int seconds = ms / 1000;
        int hours = seconds / 3600;
        int minutes = seconds / 60 % 60;
        return hours > 0 ? String.format(java.util.Locale.UK, "%d:%02d:%02d", hours, minutes, seconds % 60)
                         : String.format(java.util.Locale.UK, "%d:%02d", minutes, seconds % 60);
    }

    /**
     * The track to read, in this order: the viewer's own language, the language being spoken, any at all; a full
     * one before one for the hard of hearing, and never one that only has the foreign parts while another is there.
     */
    static int choose(VideoMetadata.SubtitleTrack[] tracks, String[] languages, String own, String spoken)
    {
        int best = -1;
        int most = -1;
        for (int i = 0; i < tracks.length; i++)
        {
            if (tracks[i] == null)
            {
                continue;
            }
            String language = SubtitleLanguages.code(languages[i]);
            int worth = language.isEmpty() ? 0 : language.equals(SubtitleLanguages.code(own)) ? 8
                : language.equals(SubtitleLanguages.code(spoken)) ? 4 : 0;
            worth += forced(tracks[i]) ? 0 : 16;
            worth += HearingSubtitles.hearing(tracks[i]) ? 0 : 1;
            if (worth > most)
            {
                most = worth;
                best = i;
            }
        }
        return best;
    }

    private static boolean forced(VideoMetadata.SubtitleTrack track)
    {
        String named = (track.name + " " + (track.isExternal ? track.path : "")).toLowerCase(java.util.Locale.ROOT);
        return (track.disposition & VideoUtils.AV_DISPOSITION_FORCED) != 0 || named.contains("forced");
    }

    private void say(String words)
    {
        removeNotice();
        ViewGroup root = activity.findViewById(android.R.id.content);
        if (root == null)
        {
            return;
        }
        float px = activity.getResources().getDisplayMetrics().widthPixels / 1920f;
        notice = new TextView(activity);
        notice.setTag(TAG);
        notice.setText(words);
        notice.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, 26 * px);
        notice.setTextColor(SupernovaStyle.TEXT);
        notice.setSingleLine(true);
        notice.setGravity(Gravity.CENTER_VERTICAL);
        notice.setBackground(SupernovaStyle.pill(activity, 16.5f));
        notice.setPadding(Math.round(28 * px), 0, Math.round(28 * px), 0);
        PreviewIcon.apply(notice, "restart", 13);
        notice.setCompoundDrawablePadding(Math.round(14 * px));
        FrameLayout.LayoutParams at =
            new FrameLayout.LayoutParams(-2, Math.round(66 * px), Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        at.topMargin = Math.round(62 * px);
        root.addView(notice, at);
        handler.removeCallbacks(gone);
        handler.postDelayed(gone, NOTICE_MS);
    }

    private void removeNotice()
    {
        if (notice != null && notice.getParent() != null)
        {
            ((ViewGroup) notice.getParent()).removeView(notice);
        }
        notice = null;
    }
}
