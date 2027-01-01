package com.archos.mediacenter.video.leanback.settings;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import com.archos.mediacenter.video.leanback.FloatingPanel;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.PreviewNotice;
import com.archos.mediacenter.video.leanback.PreviewTextInput;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.requests.MediaServer;
import com.archos.mediacenter.video.requests.SeerrUser;
import com.archos.mediacenter.video.requests.ServerAnswer;
import com.archos.mediacenter.video.requests.ServerClient;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * #363: Settings › Services › Seerr, and the same for Sonarr and Radarr (DISCOVER_REQUEST.md, mock-up
 * `discover-request-v1/tv/11`): Address · API key · Test, then for Seerr Request as and Ask before requesting, and
 * Disconnect, which asks first. A new address or key is tested by itself once both are there.
 */
final class ServerPanel
{
    /** Each question on a thread of its own: a server that doesn't answer never holds up the next address typed. */
    private static final ExecutorService WORKERS = Executors.newCachedThreadPool(task -> {
        Thread thread = new Thread(task, "SupernovaServerPanel");
        thread.setDaemon(true);
        return thread;
    });
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final int WIDTH_DP = 410;
    static final String ASKING = "Asking…";
    static final String NOT_TESTED = "Not tested yet";

    private final Context context;
    private final MediaServer server;
    private final Runnable closed;
    private final FloatingPanel panel;
    private final TextView address;
    private final TextView key;
    private final View test;
    /** What there is only once something is typed: who asks, whether to ask first, and Disconnect. */
    private final View[] later;
    private TextView user;
    /** Another panel takes this one's place: the page isn't told yet. */
    private boolean leaving;
    private int question;

    private ServerPanel(Context context, MediaServer server, Runnable closed)
    {
        this.context = context;
        this.server = server;
        this.closed = closed;
        panel = new FloatingPanel(context, server.label);
        panel.fixedWidth(WIDTH_DP);
        panel.dimPage();
        panel.onClosed(() -> {
            question++;
            if (!leaving)
            {
                closed.run();
            }
        });
        panel.words("server.title", server.label, 18, Color.WHITE, 9);
        panel.words("server.line", line(server), 12, SupernovaStyle.TEXT_SECONDARY, 5)
            .setPadding(0, 0, 0, panel.dp(6));
        address = panel.opener("server.address", "link", "Address",
                               "Its web address or Tailscale address, with the port", "", this::typeAddress);
        key = panel.opener("server.key", "key", "API key", server.label + " › Settings › General › API key", "",
                           this::typeKey);
        test = panel.choice("server.test", "refresh", "Test", NOT_TESTED, false, this::test);
        ((ImageView) test.findViewWithTag("tick")).setImageDrawable(PreviewIcon.of("ringed-tick"));
        int from = panel.body.getChildCount();
        if (server == MediaServer.SEERR)
        {
            panel.line();
            user = panel.opener("server.as", "person", "Request as", "Seerr's user the requests are sent as", "",
                                this::users);
            panel.toggle("server.ask", "check", "Ask before requesting",
                         "One more OK, showing what will be requested", server.asksFirst(context),
                         on -> server.askFirst(context, on));
        }
        panel.line();
        panel.action("server.disconnect", "delete", "Disconnect " + server.label, this::disconnect);
        later = new View[panel.body.getChildCount() - from];
        for (int i = 0; i < later.length; i++)
        {
            later[i] = panel.body.getChildAt(from + i);
        }
        values();
        String said = server.said(context);
        say(said.isEmpty() ? NOT_TESTED : said, said.startsWith("Connected"));
    }

    /** With the remote on Address the first time, and on Test once it is connected. */
    static void show(Context context, MediaServer server, Runnable closed)
    {
        ServerPanel shown = new ServerPanel(context, server, closed);
        shown.panel.show(server.connected(context) ? shown.test : (View) shown.address.getParent());
    }

    private static String line(MediaServer server)
    {
        switch (server)
        {
            case SEERR:
                return "Your Seerr server: requests go to it, and it passes them to Sonarr and Radarr.";
            case SONARR:
                return "Your Sonarr server, which looks after your TV shows.";
            default:
                return "Your Radarr server, which looks after your films.";
        }
    }

    private void values()
    {
        String where = server.address(context);
        put(address, "Address", where.isEmpty() ? "Not set" : MediaServer.shortened(where));
        put(key, "API key", server.hasKey(context) ? server.maskedKey(context) : "Not set");
        if (user != null)
        {
            put(user, "Request as", server.requestAsName(context));
        }
        boolean some = !where.isEmpty() || server.hasKey(context);
        boolean connected = server.connected(context);
        for (int i = 0; i < later.length; i++)
        {
            boolean disconnect = i >= later.length - 2;
            later[i].setVisibility(connected || disconnect && some ? View.VISIBLE : View.GONE);
        }
    }

    private static void put(TextView value, String label, String words)
    {
        value.setText(words);
        boolean key = label.equals("API key") && !words.equals("Not set");
        ((View) value.getParent()).setContentDescription(label + ", " + (key ? "saved" : words));
    }

    /** Under Test: what it said, and the tick when it answered. */
    private void say(String words, boolean answered)
    {
        TextView second = test.findViewWithTag("second");
        second.setSingleLine(false);
        second.setMaxLines(2);
        second.setText(words);
        FloatingPanel.tick(test, answered);
        test.setSelected(false);
        test.setContentDescription("Test, " + words);
    }

    private void typeAddress()
    {
        String before = server.address(context);
        type(address, "Address", before, typed -> typed, typed -> {
            if (!typed.trim().equals(before))
            {
                server.setAddress(context, typed);
                values();
                changed(() -> {
                });
            }
        });
    }

    /** What is typed shows as dots and its last four; the key there already stays when nothing is typed. */
    private void typeKey()
    {
        type(key, "API key", "", typed -> typed.isEmpty() ? server.maskedKey(context) : MediaServer.mask(typed),
             typed -> {
                 if (!typed.trim().isEmpty())
                 {
                     put(key, "API key", MediaServer.mask(typed.trim()));
                     // Sealing asks the Keystore: with the test, off the main thread.
                     changed(() -> server.setApiKey(context, typed));
                 }
             });
    }

    private void type(TextView value, String label, String before, UnaryOperator<String> shown,
                      Consumer<String> done)
    {
        String[] now = {before};
        View row = (View) value.getParent();
        Dialog keyboard = PreviewTextInput.showLiveOver(context, label, before, row, typed -> {
            now[0] = typed;
            value.setText(shown.apply(typed));
        });
        keyboard.setOnDismissListener(gone -> {
            values();
            done.accept(now[0]);
        });
    }

    private void changed(Runnable first)
    {
        say(ASKING, false);
        ask(() -> {
            first.run();
            boolean both = !server.address(context).isEmpty() && server.hasKey(context);
            return both ? ServerClient.test(context, server) : null;
        }, this::tested);
    }

    private void test()
    {
        if (server.address(context).isEmpty() || !server.hasKey(context))
        {
            question++;
            say(server.address(context).isEmpty() ? "Needs its address first" : "Needs its API key first", false);
            return;
        }
        say(ASKING, false);
        ask(() -> ServerClient.test(context, server), this::tested);
    }

    private void tested(ServerAnswer answer)
    {
        if (answer == null)
        {
            say(NOT_TESTED, false);
        }
        else
        {
            say(answer.good() ? answer.text : answer.problem, answer.good());
        }
        values();
        panel.refit();
    }

    /** Asked on a worker, told on the main thread, unless the panel has closed or asked something else since. */
    private <T> void ask(Supplier<T> what, Consumer<T> told)
    {
        int mine = ++question;
        WORKERS.execute(() -> {
            T answer = what.get();
            MAIN.post(() -> {
                if (mine == question)
                {
                    told.accept(answer);
                }
            });
        });
    }

    /** Seerr's own users, the chosen one ticked; "Me" is whoever the key belongs to. */
    private void users()
    {
        put(user, "Request as", ASKING);
        ask(() -> SeerrUser.all(context), found -> {
            values();
            if (found == null)
            {
                PreviewNotice.show(context, "Seerr didn't say who its users are", true);
                return;
            }
            choose(found);
        });
    }

    private void choose(List<SeerrUser> found)
    {
        FloatingPanel list = new FloatingPanel(context, "Request as");
        list.under((View) user.getParent());
        int now = server.requestAs(context);
        View[] chosen = {null};
        View me = list.choice("server.user.0", "person", "Me", "Whoever the API key belongs to", now == 0, () -> {
            server.requestAs(context, 0, "Me");
            list.dismiss();
            values();
        });
        chosen[0] = me;
        for (SeerrUser one : found)
        {
            View row = list.choice("server.user." + one.id, "person", one.name, null, now == one.id, () -> {
                server.requestAs(context, one.id, one.name);
                list.dismiss();
                values();
            });
            chosen[0] = now == one.id ? row : chosen[0];
        }
        list.show(chosen[0]);
    }

    /** Asks first; Back and Keep lead to the panel again. */
    private void disconnect()
    {
        leaving = true;
        panel.dismiss();
        FloatingPanel sure = new FloatingPanel(context, "Disconnect " + server.label);
        sure.fixedWidth(WIDTH_DP);
        sure.dimPage();
        boolean[] gone = {false};
        sure.onClosed(() -> {
            if (gone[0])
            {
                closed.run();
            }
            else
            {
                show(context, server, closed);
            }
        });
        sure.words("server.disconnect.title", "Disconnect " + server.label + "?", 18, Color.WHITE, 9);
        sure.words("server.disconnect.line", "Supernova forgets its address and API key. Nothing changes on "
                                                 + server.label + ".", 14, Color.WHITE, 9);
        sure.show(sure.foot("server.disconnect.choice", new String[] {"Keep it", "Disconnect"},
                            new String[] {null, "delete"}, which -> {
                                if (which == 1)
                                {
                                    gone[0] = true;
                                    server.disconnect(context);
                                }
                                sure.dismiss();
                            }));
    }
}
