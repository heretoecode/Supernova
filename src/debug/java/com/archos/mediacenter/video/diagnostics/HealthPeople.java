package com.archos.mediacenter.video.diagnostics;

import android.content.Context;
import android.content.Intent;

import com.archos.mediacenter.video.people.People;
import com.archos.mediacenter.video.people.Person;
import com.archos.mediacenter.video.people.UserSwitch;
import com.archos.mediacenter.video.people.Viewer;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Users and tags for the checks (the test expansion): made, given titles and changed the way the pages do it, and told
 * as the app keeps them. The menus themselves are gone through by checks 2, 5 and 29.
 */
final class HealthPeople
{
    private static final String FILE = "health-people.json";

    private HealthPeople()
    {
    }

    /** One step: {@code who} is a user's or tag's number, {@code words} a name, a title's key, or members. */
    static JSONObject step(Context context, Intent asked) throws JSONException, IOException
    {
        String what = asked.getStringExtra("what");
        String words = asked.getStringExtra("words");
        String number = asked.getStringExtra("who");
        long who = number == null ? -1 : Long.parseLong(number);
        boolean on = !"off".equals(asked.getStringExtra("on"));
        People people = People.of(context);
        switch (what)
        {
            case "user":
                return made(people.addPerson(words, Person.PERSON_ICON).id);
            case "group":
                return made(people.addGroup(words, Person.GROUP_ICON, numbers(asked.getStringExtra("members"))).id);
            case "guest":
                return made(people.addGuest().id);
            case "tag":
                return made(people.addTag(words, "Bookmark", who < 0 ? Person.FIRST : who).id);
            case "give":
                people.giveTo(List.of(words), who, on);
                break;
            case "label":
                people.tag(List.of(words), who, on);
                break;
            case "watch_as":
                UserSwitch.to(context, who, null);
                break;
            case "delete":
                people.delete(who, Person.FIRST, java.util.Set.of());
                break;
            case "delete_tag":
                people.deleteTag(who);
                break;
            default:
                return written(context, people);
        }
        return new JSONObject().put("done", true);
    }

    private static JSONObject made(long id) throws JSONException
    {
        return new JSONObject().put("id", id);
    }

    private static List<Long> numbers(String listed)
    {
        List<Long> all = new ArrayList<>();
        for (String one : listed.split(","))
            all.add(Long.parseLong(one));
        return all;
    }

    private static JSONObject written(Context context, People people) throws JSONException, IOException
    {
        JSONArray users = new JSONArray();
        for (Person person : people.users())
            users.put(new JSONObject()
                          .put("id", person.id)
                          .put("name", person.name)
                          .put("kind", person.kind)
                          .put("members", new JSONArray(person.members)));
        JSONObject told = new JSONObject().put("now", Viewer.id(context)).put("users", users).put("kept",
                                                                                              people.export());
        try (FileOutputStream file = context.openFileOutput(FILE, Context.MODE_PRIVATE))
        {
            file.write(told.toString().getBytes(StandardCharsets.UTF_8));
        }
        return new JSONObject().put("now", Viewer.id(context)).put("users", users.length());
    }
}
