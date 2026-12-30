// Copyright 2026. Licensed under the Apache License, Version 2.0.
package com.archos.mediacenter.video.streaming;

import android.app.Activity;
import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.widget.Toast;
import androidx.leanback.widget.Action;
import androidx.leanback.widget.ObjectAdapter;
import androidx.leanback.widget.SparseArrayObjectAdapter;
import com.archos.mediacenter.video.R;
import com.archos.mediacenter.video.browser.adapters.object.*;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.PreviewDialog;
import com.archos.mediacenter.video.leanback.settings.SettingsActivity;
import com.archos.mediacenter.video.player.PrivateMode;
import com.archos.mediascraper.BaseTags;
import com.archos.mediascraper.EpisodeTags;
import java.lang.ref.WeakReference;
import java.util.*;
import java.util.concurrent.Future;

/** Adds at most a preferred provider and More to the existing Leanback action strip. */
public final class StreamingActions {
    private static final Map<ObjectAdapter, StreamingActions> BOUND = new WeakHashMap<>();
    /** The last answers shown, so a title opened again has its service button from its first picture (#305). */
    private static final Map<String, Answer> SHOWN = new LinkedHashMap<String, Answer>(32, .75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Answer> eldest) {
            return size() > 32;
        }
    };

    private static final class Answer {
        final String kind;
        final long id;
        final StreamingRepository.Availability found;

        Answer(String kind, long id, StreamingRepository.Availability found) {
            this.kind = kind;
            this.id = id;
            this.found = found;
        }
    }

    private final WeakReference<SparseArrayObjectAdapter> adapter;
    private final WeakReference<Activity> activity;
    private final Context app;
    private final int key;
    private final Handler main = new Handler(Looper.getMainLooper());
    private Future<?> task;
    private int generation;
    private Base item;
    private String signature = "";
    private boolean opening;
    private String lookupKind;
    private long lookupId;
    private String lookupCountry;
    private StreamingRepository.Availability lookupAvailability;

    static class StreamingAction extends Action {
        final Runnable click;

        StreamingAction(long id, String label, String detail, Runnable click) {
            super(id, label, detail);
            this.click = click;
        }
    }

    private StreamingActions(SparseArrayObjectAdapter adapter, Activity activity, int key) {
        this.adapter = new WeakReference<>(adapter);
        this.activity = new WeakReference<>(activity);
        this.app = activity.getApplicationContext();
        this.key = key;
    }

    public static void bind(SparseArrayObjectAdapter adapter, Context context, Base item, int key) {
        if (!StreamingRepository.LINKS_AVAILABLE || !(context instanceof Activity))
            return;
        StreamingActions controller = BOUND.get(adapter);
        if (controller == null) {
            controller = new StreamingActions(adapter, (Activity) context, key);
            BOUND.put(adapter, controller);
        }
        if (!(adapter.getPresenterSelector() instanceof StreamingActionPresenter.Selector))
            adapter.setPresenterSelector(new StreamingActionPresenter.Selector(adapter.getPresenterSelector()));
        String signature = StreamingRepository.country(context) + StreamingRepository.selected(context).toString()
            + StreamingRepository.preferred(context)
            + StreamingRepository.enabled(context)
            + PrivateMode.isActive();
        if (controller.item == item && signature.equals(controller.signature))
            return;
        controller.item = item;
        controller.signature = signature;
        controller.load();
    }

    public static void refresh(ObjectAdapter adapter) {
        StreamingActions controller = BOUND.get(adapter);
        if (controller != null)
            controller.load();
    }

    public static void cancel(ObjectAdapter adapter) {
        StreamingActions controller = BOUND.remove(adapter);
        if (controller != null) {
            controller.generation++;
            if (controller.task != null)
                controller.task.cancel(true);
            controller.main.removeCallbacksAndMessages(null);
        }
    }

    public static boolean isAvailableOffer(Action action) {
        return action instanceof StreamingActionPresenter.LogoAction;
    }

    public static boolean onClick(Action action) {
        if (!(action instanceof StreamingAction))
            return false;
        ((StreamingAction) action).click.run();
        return true;
    }

    private Activity active() {
        Activity a = activity.get();
        return a == null || a.isFinishing() || a.isDestroyed() ? null : a;
    }

    private void clear() {
        SparseArrayObjectAdapter a = adapter.get();
        if (a != null) {
            a.clear(key);
            a.clear(key + 1);
        }
    }

    private void action(int offset, String label, String detail, Runnable click) {
        SparseArrayObjectAdapter a = adapter.get();
        if (a != null && active() != null)
            a.set(key + offset, new StreamingAction(50000 + offset, label, detail, click));
    }

    private void setup() {
        Activity a = active();
        if (a != null)
            a.startActivity(new Intent(a, SettingsActivity.class).putExtra("show_streaming_settings", true));
    }

    private void load() {
        final int request = ++generation;
        opening = false;
        if (task != null)
            task.cancel(true);
        clear();
        if (item == null || PrivateMode.isActive()
            || !StreamingRepository.enabled(app))
            return;
        if (StreamingRepository.selected(app).isEmpty()) {
            action(0, app.getString(R.string.streaming_title), app.getString(R.string.streaming_select_providers),
                this::setup);
            return;
        }
        final String region = StreamingRepository.country(app);
        final Base target = item;
        Answer before = SHOWN.get(titleKey(target, region));
        if (before != null)
            show(before, target, region);
        // Conditional availability stays absent until a real offer or retry action exists.
        task = StreamingRepository.IO.submit(() -> {
            try {
                String kind = target instanceof Movie ? "movie" : "tv";
                long id;
                if (target instanceof Movie)
                    id = ((Movie) target).getOnlineId();
                else {
                    BaseTags tags = target.getFullScraperTags(app);
                    if (tags instanceof EpisodeTags)
                        tags = ((EpisodeTags) tags).getShowTags();
                    id = tags == null ? -1 : tags.getOnlineId();
                }
                if (id <= 0) {
                    main.post(() -> {
                        if (request == generation) {
                            clear();
                            action(0, app.getString(R.string.streaming_title),
                                app.getString(R.string.streaming_needs_metadata), this::setup);
                        }
                    });
                    return;
                }
                StreamingRepository.Availability result = StreamingRepository.load(
                    app, kind, id, region, target instanceof Episode ? ((Episode) target).getSeasonNumber() : -1);
                main.post(() -> {
                    if (request != generation || active() == null || !region.equals(StreamingRepository.country(app)))
                        return;
                    show(remember(target, app, kind, id, result), target, region);
                });
            } catch (Exception e) {
                main.post(() -> {
                    if (request == generation && active() != null && before == null) {
                        clear();
                        action(0, app.getString(R.string.streaming_retry),
                            app.getString(R.string.streaming_lookup_error), this::load);
                    }
                });
            }
        });
    }

    /** A film by its number online, which a new match changes; a show and an episode by their own in the library. */
    private static String titleKey(Base target, String region) {
        String which = target instanceof Movie ? "movie " + ((Movie) target).getOnlineId()
            : target instanceof Tvshow ? "show " + ((Tvshow) target).getTvshowId()
            : target instanceof Video ? "video " + ((Video) target).getId() : target.getName();
        return region + " " + which;
    }

    static Answer remember(Base target, Context context, String kind, long id, StreamingRepository.Availability found) {
        Answer answer = new Answer(kind, id, found);
        SHOWN.put(titleKey(target, StreamingRepository.country(context)), answer);
        return answer;
    }

    /** With StreamingRepository's own answers: the country or the services changed. */
    static void forget() {
        SHOWN.clear();
    }

    private void show(Answer answer, Base target, String region) {
        lookupKind = answer.kind;
        lookupId = answer.id;
        lookupCountry = region;
        lookupAvailability = answer.found;
        StreamingRepository.Availability result = answer.found;
        List<StreamingRepository.Offer> offers = StreamingRepository.filter(
            result, StreamingRepository.selected(app), StreamingRepository.preferred(app));
        if (offers.size() < 2)
            clear(1);
        if (offers.isEmpty()) {
            action(0, app.getString(R.string.streaming_title),
                app.getString(R.string.streaming_no_offers, region), this::setup);
            return;
        }
        StreamingRepository.Offer first = offers.get(0);
        SparseArrayObjectAdapter current = adapter.get();
        if (current != null)
            current.set(key, new StreamingActionPresenter.LogoAction(
                first.provider, () -> openOffer(first, result.watchUrl, target.getName())));
        if (offers.size() > 1)
            action(1, "•••", "",
                () -> more(offers.subList(1, offers.size()), result.watchUrl, target.getName(), region));
    }

    private void clear(int offset) {
        SparseArrayObjectAdapter a = adapter.get();
        if (a != null)
            a.clear(key + offset);
    }

    private void more(List<StreamingRepository.Offer> offers, String watchUrl, String title, String region) {
        Activity a = active();
        if (a == null)
            return;
        CharSequence[] labels = new CharSequence[offers.size()];
        for (int i = 0; i < offers.size(); i++)
            labels[i] = StreamingLinks.shown(offers.get(i).provider.name);
        String[] names = new String[labels.length];
        for (int i = 0; i < labels.length; i++)
            names[i] = labels[i].toString();
        Dialog dialog = PreviewDialog.choose(a,
            app.getString(R.string.streaming_more) + " · " + region + " · JustWatch", names, -1,
            i -> openOffer(offers.get(i), watchUrl, title));
        for (int i = 0; i < offers.size(); i++)
            PreviewProviderIcons.bindProvider(dialog, i, offers.get(i).provider, "provider.choice");
    }

    private void openOffer(StreamingRepository.Offer offer, String watchUrl, String title) {
        Diagnostics.event(
            "provider_handoff_requested", "provider_id", offer.provider.id);
        Activity a = active();
        if (a == null || opening)
            return;
        opening = true;
        final int request = generation;
        final String kind = lookupKind, country = lookupCountry;
        final long id = lookupId;
        final StreamingRepository.Availability availability = lookupAvailability;
        Toast.makeText(a, app.getString(R.string.streaming_open_provider,
                                         StreamingLinks.shown(offer.provider.name)), Toast.LENGTH_SHORT)
            .show();
        task = StreamingRepository.IO.submit(() -> {
            String link = availability == null
                ? ""
                : StreamingRepository.titleLink(app, kind, id, country, availability, offer.provider.id);
            String resolved = StreamingRepository.resolveTitleUrl(link);
            main.post(() -> {
                if (request != generation || active() == null)
                    return;
                opening = false;
                launchOffer(offer, resolved, watchUrl, title);
            });
        });
    }

    private void launchOffer(StreamingRepository.Offer offer, String url, String watchUrl, String title) {
        Activity a = active();
        if (a == null)
            return;
        if (StreamingRepository.safeWebUrl(url)) {
            // The one hand-off, as from More Like This and Search (R120).
            if (launchTitle(a, offer.provider.name, url, title))
                return;
            // Unknown services may still have an app for the link.
            if (packages(offer.provider.name).length == 0 && start(a, new Intent(Intent.ACTION_VIEW, Uri.parse(url))))
                return;
        }
        PreviewDialog.choose(a, StreamingLinks.shown(offer.provider.name),
            new String[] {
                app.getString(R.string.streaming_open_app), app.getString(R.string.streaming_watch_page),
                app.getString(android.R.string.cancel)
            },
            2, choice -> {
                if (choice == 1) {
                    openWeb(a, watchUrl);
                    return;
                }
                if (choice != 0)
                    return;
                for (String pkg : packages(offer.provider.name)) {
                    Intent launch = a.getPackageManager().getLeanbackLaunchIntentForPackage(pkg);
                    if (launch == null)
                        launch = a.getPackageManager().getLaunchIntentForPackage(pkg);
                    if (launch != null && start(a, launch))
                        return;
                }
                Toast.makeText(a, R.string.streaming_app_missing, Toast.LENGTH_LONG).show();
            });
    }

    private static String[] packages(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        if (n.contains("netflix"))
            return new String[] {
                "com.netflix.ninja", "com.netflix.mediaclient"
            };
        if (n.contains("amazon") || n.contains("prime video"))
            return new String[] {
                "com.amazon.amazonvideo.livingroom", "com.amazon.avod.thirdpartyclient"
            };
        if (n.contains("disney"))
            return new String[] {
                "com.disney.disneyplus"
            };
        if (n.contains("apple tv"))
            return new String[] {
                "com.apple.atve.androidtv.appletv"
            };
        if (n.contains("paramount"))
            return new String[] {
                "com.cbs.ca", "com.cbs.ott"
            };
        if (n.contains("now"))
            return new String[] {
                "com.bskyb.nowtv.beta"
            };
        return new String[0];
    }

    /** The title link for one app; Netflix's TV app also needs its hand-off source to open the title (D9). */
    /** P36: the app's own search with the title filled in: Android TV's search, then Google's search action. */
    static List<Intent> searchIntents(String title, String pkg) {
        List<Intent> intents = new ArrayList<>();
        if (TextUtils.isEmpty(title))
            return intents;
        intents.add(new Intent(Intent.ACTION_SEARCH).setPackage(pkg)
                        .putExtra(android.app.SearchManager.QUERY, title)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        intents.add(new Intent("com.google.android.gms.actions.SEARCH_ACTION").setPackage(pkg)
                        .putExtra(android.app.SearchManager.QUERY, title)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        return intents;
    }

    /**
     * R154, #285: the address for the report, without the "https://" that would hide it whole: host and path, long
     * parts as * and numbers as #, but Netflix's title number as it is (it names a title, not a person), e.g.
     * "netflix.com/title/80057281"; never its query.
     */
    public static String addressForm(android.net.Uri address) {
        if (address == null)
            return "none";
        String host = address.getHost() == null ? "" : address.getHost();
        boolean netflix = host.equals("netflix.com") || host.endsWith(".netflix.com");
        StringBuilder form = new StringBuilder(host.startsWith("www.") ? host.substring(4) : host);
        for (String part : address.getPathSegments()) {
            form.append('/');
            if (part.matches("[0-9]+"))
                form.append(netflix ? part : "#");
            else if (part.length() > 24 || part.matches(".*[0-9].*"))
                form.append('*');
            else
                form.append(part);
        }
        return form.toString();
    }

    /** The test titles of the services chosen in Settings, each with the service as chosen (#275). */
    public static List<TestTitle> testTitles(Context context) {
        List<TestTitle> found = new ArrayList<>();
        List<StreamingRepository.Provider> chosen = StreamingRepository.selectedCatalogue(context);
        for (String[] title : StreamingLinks.TEST_TITLES)
            for (StreamingRepository.Provider provider : chosen) {
                String[] apps = packages(provider.name);
                if (apps.length > 0 && Arrays.equals(apps, packages(title[0]))) {
                    found.add(new TestTitle(provider, title[1], Long.parseLong(title[2]), title[3]));
                    break;
                }
            }
        return found;
    }

    /** One row of "Test streaming links". */
    public record TestTitle(StreamingRepository.Provider provider, String kind, long id, String name) {
    }

    /** P36 (c) / R154: which way a launch went (title link, app search, front page), for the diagnostics. */
    private static void handoff(String provider, String how) {
        handoff(provider, how, null);
    }

    private static void handoff(String provider, String how, Uri address) {
        com.archos.mediacenter.video.diagnostics.Diagnostics.event("streaming_handoff", "provider", provider, "how",
                                                                  how, "address_form", addressForm(address));
    }

    /**
     * R120 / R154 (owner, 12 Dec): a title on a service opens that title in the service's app, from More Like This,
     * Search's streaming list or anywhere else: the title link from the service's table (or JustWatch's address),
     * then the app's search with the title, then the app; never only the front page when more is possible.
     * {@code knownLink} is the title's address on the service when the caller already has it, else "".
     */
    public static void openTitle(Activity activity, String service, String kind, long id, String title,
                                 String knownLink) {
        Context app = activity.getApplicationContext();
        Handler main = new Handler(Looper.getMainLooper());
        Diagnostics.event("provider_handoff_requested", "provider", service, "kind", kind);
        StreamingRepository.IO.submit(() -> {
            String link = knownLink == null ? "" : knownLink;
            if (link.isEmpty() && id > 0)
                link = lookUpLink(app, service, kind, id);
            String resolved = StreamingRepository.resolveTitleUrl(link);
            main.post(() -> {
                if (activity.isFinishing() || activity.isDestroyed())
                    return;
                if (!launchTitle(activity, service, resolved, title))
                    com.archos.mediacenter.video.leanback.PreviewNotice.show(
                        activity, "The " + StreamingLinks.shown(service) + " app isn't on this device", true);
            });
        });
    }

    private static String lookUpLink(Context app, String service, String kind, long id) {
        try {
            String country = StreamingRepository.country(app);
            StreamingRepository.Availability availability = StreamingRepository.load(app, kind, id, country);
            for (StreamingRepository.Offer offer : availability.offers)
                if (offer.provider.name.equalsIgnoreCase(service))
                    return StreamingRepository.titleLink(app, kind, id, country, availability, offer.provider.id);
        } catch (Exception unavailable) {
            // No link: the app's search with the title, then the app.
        }
        return "";
    }

    /** Tries the title link, then the app's search, then the app; false when the service's app isn't here. */
    static boolean launchTitle(Activity activity, String service, String url, String title) {
        if (StreamingLinks.takesTitles(service) && opensTitle(activity, service, url, title))
            return true;
        if (openApp(activity, service)) {
            handoff(service, StreamingLinks.APP_HOME);
            // R230: the home page only as the last resort, and it says so.
            com.archos.mediacenter.video.leanback.PreviewNotice.show(activity, homeNotice(service, title), false);
            return true;
        }
        return false;
    }

    private static boolean opensTitle(Activity activity, String service, String url, String title) {
        String link = StreamingLinks.forApp(service, url);
        if (StreamingRepository.safeWebUrl(link)) {
            for (String pkg : packages(service))
                // R230: then as an app link, which Android hands to the app that has verified the service's site.
                if (start(activity, titleIntent(link, pkg)) || start(activity, appLinkIntent(link, pkg))) {
                    handoff(service, StreamingLinks.TITLE_LINK, Uri.parse(link));
                    return true;
                }
        }
        for (String pkg : packages(service))
            for (Intent search : searchIntents(title, pkg))
                if (start(activity, search)) {
                    handoff(service, StreamingLinks.APP_SEARCH);
                    return true;
                }
        return false;
    }

    /** R230: what the notice says when a service's app could only be opened at its home page. */
    static String homeNotice(String service, String title) {
        String name = title == null || title.trim().isEmpty() ? "the title" : title.trim();
        return StreamingLinks.shown(service) + " opened at its home page: it wouldn't go straight to " + name;
    }

    /** R230: the title's address as a browsable app link for the service's own app. */
    static Intent appLinkIntent(String url, String pkg) {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage(pkg);
        intent.addCategory(Intent.CATEGORY_BROWSABLE);
        intent.addCategory(Intent.CATEGORY_DEFAULT);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return intent;
    }

    static Intent titleIntent(String url, String pkg) {
        // R154: the service's own title form (Netflix's ?source=30 in the address itself).
        String provider = pkg.startsWith("com.netflix") ? "Netflix" : "";
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(StreamingLinks.forApp(provider, url)))
                            .setPackage(pkg);
        if (pkg.startsWith("com.netflix"))
            intent.putExtra("source", "30");
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return intent;
    }

    /** Opens a service's own app at its start (a title with no file, RULES §18); false when it isn't installed. */
    public static boolean openApp(Activity activity, String providerName) {
        for (String pkg : packages(providerName)) {
            Intent launch = activity.getPackageManager().getLeanbackLaunchIntentForPackage(pkg);
            if (launch == null)
                launch = activity.getPackageManager().getLaunchIntentForPackage(pkg);
            if (launch != null && start(activity, launch))
                return true;
        }
        return false;
    }

    private static boolean start(Activity activity, Intent intent) {
        try {
            activity.startActivity(intent);
            // R154 / item 16: which app, which route and the address's form, never the full address.
            Diagnostics.event("provider_handoff_dispatched", "package", String.valueOf(intent.getPackage()),
                              "action", String.valueOf(intent.getAction()), "address_form",
                              addressForm(intent.getData()));
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            Diagnostics.error("provider_handoff_failed", e);
            return false;
        }
    }

    public static void openWeb(Activity a, String url) {
        if (!StreamingRepository.safeWebUrl(url) || !start(a, new Intent(Intent.ACTION_VIEW, Uri.parse(url))))
            Toast.makeText(a, R.string.streaming_browser_missing, Toast.LENGTH_LONG).show();
    }
}
