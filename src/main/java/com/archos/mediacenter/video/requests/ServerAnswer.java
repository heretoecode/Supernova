package com.archos.mediacenter.video.requests;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** What one of the owner's servers answered: its text, or in plain words why there is none. */
public final class ServerAnswer
{
    public final int status;
    public final String text;
    /** Null when it went well. Holds no address and no key. */
    public final String problem;
    /** Where it says it is instead: another place on the same server. */
    final String moved;

    ServerAnswer(int status, String text, String problem, String moved)
    {
        this.status = status;
        this.text = text;
        this.problem = problem;
        this.moved = moved;
    }

    public boolean good()
    {
        return problem == null;
    }

    /** Never null: a list, or anything else that isn't one thing, is an empty one. */
    public JSONObject object()
    {
        try
        {
            return new JSONObject(text);
        }
        catch (JSONException other)
        {
            return new JSONObject();
        }
    }

    public JSONArray list()
    {
        try
        {
            return new JSONArray(text);
        }
        catch (JSONException other)
        {
            return new JSONArray();
        }
    }
}
