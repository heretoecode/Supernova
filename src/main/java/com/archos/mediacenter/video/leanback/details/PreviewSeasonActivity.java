package com.archos.mediacenter.video.leanback.details;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.leanback.widget.ArrayObjectAdapter;

import com.archos.mediacenter.video.leanback.PreviewLibraryLoader.Entry;
import com.archos.mediacenter.video.leanback.PreviewSeriesJourney;

import java.util.List;

/** One season's Details (DETAILS.md; `tv/14`, `tv/25`): the shared Details Card over that season's files. */
public final class PreviewSeasonActivity extends ShowPageActivity
{
    private static final String EXTRA_SHOW = "show";
    private static final String EXTRA_SEASON = "season";

    /** The intent that opens a season's page. */
    static Intent intent(Context context, long show, int season)
    {
        return new Intent(context, PreviewSeasonActivity.class)
            .putExtra(EXTRA_SHOW, show)
            .putExtra(EXTRA_SEASON, season);
    }

    @Override
    protected void onCreate(Bundle saved)
    {
        super.onCreate(saved);
        long show = getIntent().getLongExtra(EXTRA_SHOW, 0);
        int season = getIntent().getIntExtra(EXTRA_SEASON, -1);
        if (show <= 0 || season < 0)
        {
            close(goneWords());
            return;
        }
        open(show, season, null);
    }

    @Override
    PreviewMoviePage makePage()
    {
        return new PreviewMoviePage(this, ArrayObjectAdapter::new, action -> {
        }, null, uri -> {
        });
    }

    @Override
    void bind(ShowFiles found)
    {
        page.bindSeason(found.show, getIntent().getIntExtra(EXTRA_SEASON, -1), found.episodes(), this::play);
    }

    @Override
    PreviewSeriesJourney.Selection toPlay(List<Entry> files)
    {
        return PreviewSeriesJourney.inSeason(files);
    }

    @Override
    String goneWords()
    {
        return "This season is no longer in the library";
    }
}
