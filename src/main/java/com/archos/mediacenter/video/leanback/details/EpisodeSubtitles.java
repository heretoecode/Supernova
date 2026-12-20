package com.archos.mediacenter.video.leanback.details;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;
import com.archos.mediacenter.video.browser.adapters.object.Episode;
import com.archos.mediacenter.video.browser.subtitlesmanager.SubtitleManager;
import com.archos.mediacenter.video.leanback.FloatingPanel;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.SharedMetadata;
import com.archos.mediacenter.video.leanback.OnlineSubtitlesList;
import com.archos.mediacenter.video.utils.VideoMetadata;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * R114 (owner, 12 Dec): an episode's long-press menu has Subtitles under Files &amp; Media, the same panel as a film's
 * More › Subtitles (DETAILS.md, `tv/08`): Built In · Subtitle Files · Online. Never NOVA's subtitle screens (R115,
 * R116): with no files the row says "None beside the video"; Find subtitles online opens the player's list.
 */
final class EpisodeSubtitles
{
    private EpisodeSubtitles()
    {
    }

    static void show(Activity activity, Episode episode)
    {
        Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            List<String> names = new ArrayList<>();
            try
            {
                List<SubtitleManager.SubtitleFile> found =
                    new SubtitleManager(activity, null).listLocalAndRemotesSubtitles(episode.getFileUri(), true);
                names = names(found);
            }
            catch (Exception unreadable)
            {
                // Shown as none beside the video.
            }
            List<String> beside = names;
            main.post(() -> {
                if (!activity.isFinishing())
                {
                    panel(activity, episode, beside);
                }
            });
        }, "episode-subtitle-files").start();
    }

    /** "English · Pilot.en.srt", or just the file name when no language is known. */
    static List<String> names(List<SubtitleManager.SubtitleFile> found)
    {
        List<String> names = new ArrayList<>();
        if (found == null)
        {
            return names;
        }
        for (SubtitleManager.SubtitleFile file : found)
        {
            String fileName = file.mFile == null ? "" : file.mFile.getName();
            String language = file.mName == null ? "" : file.mName;
            names.add(language.isEmpty() || language.equals(fileName) ? fileName : language + " · " + fileName);
        }
        return names;
    }

    /** The languages of the subtitle tracks inside the file, when it has been read. */
    static List<String> builtIn(Episode episode)
    {
        LinkedHashSet<String> languages = new LinkedHashSet<>();
        VideoMetadata data = episode.getMetadata();
        if (data != null)
        {
            for (int n = 0; n < data.getSubtitleTrackNb(); n++)
            {
                VideoMetadata.SubtitleTrack track = data.getSubtitleTrack(n);
                if (track != null && track.language != null && !track.language.trim().isEmpty())
                {
                    languages.add(track.language.trim());
                }
            }
        }
        return new ArrayList<>(languages);
    }

    private static void panel(Activity activity, Episode episode, List<String> beside)
    {
        FloatingPanel panel = new FloatingPanel(activity, "Subtitles");
        panel.heading("Built In");
        List<String> inside = builtIn(episode);
        List<TextView> builtIn = new ArrayList<>();
        if (inside.isEmpty())
        {
            builtIn.add(panel.opener("subtitles.builtin.none", "sub", "None in the file", "", () -> {
            }));
        }
        java.util.Set<String> named = new java.util.HashSet<>();
        for (String code : inside)
        {
            // R223: the language's name and flag (the codes are kept for the flags).
            String language = SharedMetadata.languageName(code);
            if (!named.add(language))
            {
                continue;
            }
            TextView value = panel.opener("subtitles.builtin:" + language, "language", language, "In the file", () -> {
            });
            FloatingPanel.flag(value, code);
            builtIn.add(value);
        }
        for (TextView value : builtIn)
        {
            View row = (View) value.getParent();
            row.setFocusable(false);
            hideChevron(row);
        }
        panel.heading("Subtitle Files");
        TextView[] files = {null};
        files[0] = panel.opener("subtitles.files", "file", "Subtitle files",
                                PreviewMoviePage.subtitleFilesValue(beside), () -> {
                if (beside.isEmpty())
                {
                    return;
                }
                String[] icons = new String[beside.size()];
                Arrays.fill(icons, "sub");
                PreviewDialog.menu(activity, (View) files[0].getParent(), "Subtitle files",
                                   beside.toArray(new String[0]), icons, -1, n -> {
                    });
            });
        if (beside.isEmpty())
        {
            hideChevron((View) files[0].getParent());
        }
        panel.heading("Online");
        // R214: the one Download subtitles list, on top of this panel in its place (R257).
        panel.opener("subtitles.online", "search", "Find subtitles online", "", () ->
            OnlineSubtitlesList.open(activity, episode.getFilePath(), episode.getName(), panel.place(),
                                     path -> panel.dismiss()));
        panel.show((View) files[0].getParent());
    }

    private static void hideChevron(View row)
    {
        View chevron = row.findViewWithTag("chevron");
        if (chevron != null)
        {
            chevron.setVisibility(View.GONE);
        }
    }
}
