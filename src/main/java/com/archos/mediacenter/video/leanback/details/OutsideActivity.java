package com.archos.mediacenter.video.leanback.details;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.leanback.widget.ArrayObjectAdapter;

import com.archos.mediacenter.video.browser.adapters.object.Base;
import com.archos.mediacenter.video.data.LibraryChanges;
import com.archos.mediacenter.video.leanback.LeanbackActivity;
import com.archos.mediacenter.video.leanback.PageBack;
import com.archos.mediacenter.video.leanback.PreviewLibraryLoader;
import com.archos.mediacenter.video.leanback.PreviewNotice;
import com.archos.mediacenter.video.leanback.TopNavigation;
import com.archos.mediacenter.video.leanback.requests.TitlePages;
import com.archos.mediacenter.video.requests.EveryMinute;
import com.archos.mediacenter.video.requests.InLibrary;
import com.archos.mediacenter.video.streaming.StreamingRepository;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * #364 (DISCOVER_REQUEST.md, frames `03` and `05`): the Details of a film or show that isn't in the library: the one
 * Details page with Request first. Once it has arrived, its own page in the library takes this one's place.
 */
public final class OutsideActivity extends LeanbackActivity
{
    private static final String KIND = "supernova_kind";
    private static final String ID = "supernova_tmdb";
    private static final String NAME = "supernova_name";
    private static final String BACKDROP = "supernova_backdrop";

    private final ExecutorService library = Executors.newSingleThreadExecutor();
    private PreviewMoviePage page;
    private String kind;
    private long id;
    private int libraryRead = -1;

    public static Intent intent(Context context, String kind, long id, String name, String backdrop)
    {
        return new Intent(context, OutsideActivity.class).putExtra(KIND, kind).putExtra(ID, id).putExtra(NAME, name)
            .putExtra(BACKDROP, backdrop);
    }

    @Override
    protected void onCreate(Bundle saved)
    {
        super.onCreate(saved);
        kind = getIntent().getStringExtra(KIND);
        id = getIntent().getLongExtra(ID, 0);
        if (id <= 0 || !"movie".equals(kind) && !"tv".equals(kind))
        {
            finish();
            return;
        }
        page = new PreviewMoviePage(this, ArrayObjectAdapter::new, action -> {
        });
        TopNavigation navigation = new TopNavigation(this, page, tab -> TopNavigation.leave(this, tab), page::atTop);
        navigation.selectOrigin();
        setContentView(navigation);
        PageBack.ask(this, page::back);
        page.outside();
        // What the card before knew of it is there in the first frame; the rest follows.
        page.bindRemote(known(), kind, id);
        page.focusInFirstFrame();
        Context app = getApplicationContext();
        EveryMinute.once(() -> details(app), details -> {
            if (isFinishing() || isDestroyed())
            {
                return;
            }
            if (details == null)
            {
                PreviewNotice.show(this, "Its details can't be reached just now", true);
                return;
            }
            page.bindRemote(details, kind, id);
        });
    }

    private JSONObject known()
    {
        try
        {
            String name = getIntent().getStringExtra(NAME);
            return new JSONObject().put("id", id).put("title", name == null ? "" : name)
                .put("backdrop_path", getIntent().getStringExtra(BACKDROP));
        }
        catch (JSONException never)
        {
            throw new IllegalStateException(never);
        }
    }

    private JSONObject details(Context app)
    {
        try
        {
            return StreamingRepository.metadata(app, kind, id, "");
        }
        catch (Exception unavailable)
        {
            return null;
        }
    }

    @Override
    public void onResume()
    {
        super.onResume();
        if (page == null || LibraryChanges.unchangedSince(libraryRead))
        {
            return;
        }
        libraryRead = LibraryChanges.version();
        PreviewLibraryLoader.whole(this, library, whole -> {
            if (isFinishing() || isDestroyed())
            {
                return;
            }
            Base here = InLibrary.of(whole).media(kind, id);
            if (here != null)
            {
                TitlePages.open(this, here);
                finish();
                return;
            }
            page.setSnapshot(whole);
        });
    }

    @Override
    protected void onDestroy()
    {
        library.shutdownNow();
        super.onDestroy();
    }
}
