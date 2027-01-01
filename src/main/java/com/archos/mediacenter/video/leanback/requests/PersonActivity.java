package com.archos.mediacenter.video.leanback.requests;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import com.archos.mediacenter.video.leanback.LeanbackActivity;
import com.archos.mediacenter.video.leanback.TopNavigation;

/** #364: a person's page (DISCOVER_REQUEST.md, `tv/08`), from Cast and Crew and from People in Search. */
public final class PersonActivity extends LeanbackActivity
{
    private static final String ID = "supernova_person";
    private static final String NAME = "supernova_person_name";
    private PersonPage page;

    /** {@code id}: TMDB's number, 0 where only the name is known. */
    public static Intent intent(Context context, long id, String name)
    {
        return new Intent(context, PersonActivity.class).putExtra(ID, id).putExtra(NAME, name);
    }

    @Override
    protected void onCreate(Bundle saved)
    {
        super.onCreate(saved);
        page = new PersonPage(this, getIntent().getLongExtra(ID, 0), getIntent().getStringExtra(NAME));
        TopNavigation navigation = new TopNavigation(this, page, tab -> TopNavigation.leave(this, tab), page::atTop);
        navigation.selectOrigin();
        setContentView(navigation);
        page.setOnScrollChangeListener((view, x, y, oldX, oldY) -> navigation.setScrollOffset(y));
        page.requestFocus();
    }

    @Override
    public void onResume()
    {
        super.onResume();
        page.there(true);
    }

    @Override
    public void onPause()
    {
        page.there(false);
        super.onPause();
    }
}
