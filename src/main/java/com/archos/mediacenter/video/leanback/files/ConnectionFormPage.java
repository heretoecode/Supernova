package com.archos.mediacenter.video.leanback.files;

import com.archos.mediacenter.video.leanback.TvLayout;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.preference.PreferenceManager;

import com.archos.filecorelibrary.connections.DraftConnectionTest;
import com.archos.filecorelibrary.samba.NetworkCredentialsDatabase;
import com.archos.mediacenter.video.data.ConnectionForm;
import com.archos.mediacenter.video.diagnostics.Diagnostics;
import com.archos.mediacenter.video.leanback.KeyboardInput;
import com.archos.mediacenter.video.leanback.PreviewIcon;
import com.archos.mediacenter.video.leanback.PreviewKeyboard;
import com.archos.mediacenter.video.leanback.SupernovaStyle;
import com.archos.mediacenter.video.leanback.filebrowsing.ConnectionTestWords;
import com.archos.mediacenter.video.leanback.filebrowsing.SavedConnection;

import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

/**
 * The connection form as a page in the Connections tab (page sheet FILES.md; mock-up files-review-0157-1/04, 2;
 * F32, F34, F39): Type chips SMB · WebDAV · SFTP · FTP, the fields following the type, the one keyboard on the page
 * (RULES §15), then Test connection · Save and browse. Back leaves without saving.
 */
public final class ConnectionFormPage extends LinearLayout
{
    static final String[] TYPES = {"SMB", "WebDAV", "SFTP", "FTP"};
    static final ConnectionForm.Kind[] KINDS = {
        ConnectionForm.Kind.SMB, ConnectionForm.Kind.WEBDAV, ConnectionForm.Kind.SFTP, ConnectionForm.Kind.FTP
    };

    private static final int NAME = 0;
    private static final int ADDRESS = 1;
    private static final int PORT = 2;
    private static final int FOLDER = 3;
    private static final int USER = 4;
    private static final int PASSWORD = 5;
    private static final String[] LABELS = {"Name", "Address", "Port", "Folder", "Username", "Password"};

    private final String[] values = {"", "", "", "", "", ""};
    private final TextView[] shown = new TextView[LABELS.length];
    private final LinearLayout fields;
    private final TextView title;
    private final TextView help;
    private final TextView status;
    private final KeyboardInput buffer;
    private final PreviewKeyboard keyboard;
    private final BiConsumer<Uri, String> saved;
    private int type = 1;
    private boolean encryption = true;
    private boolean remember = true;
    /** Scanning rules (owner, 4 Dec; `scanning-rules/tv/04`): this connection's Look for videos, an index. */
    private int lookFor;
    private boolean showPassword;
    private boolean nameTouched;
    private int editing = -1;
    /** R236: the row last typed into, where Back from the keyboard returns. */
    private int lastEdited = -1;
    private String before = "";
    private Uri editingUri;
    private DraftConnectionTest.Job test;
    /** The saved connection being edited and its folders' rows; null for a new one, whose one folder is typed. */
    private FilesPage.Connection connection;
    private ConnectionFolders folders;
    /** The folder that wanted the login (#392): it is browsed once the login is saved; null otherwise. */
    private Uri signingInTo;

    private static final int GAP_DP = 24;

    /** {@code saved} gets the new connection's address and name once it is saved (then it is browsed). */
    public ConnectionFormPage(Context context, BiConsumer<Uri, String> saved)
    {
        super(context);
        this.saved = saved;
        setOrientation(HORIZONTAL);
        int side = TvLayout.sideMargin(getContext());
        setPadding(side, dp(20), side, 0);
        setClipChildren(false);
        LinearLayout left = new LinearLayout(context);
        left.setOrientation(VERTICAL);
        title = text("New connection", 20, Color.WHITE);
        title.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        left.addView(title);
        ScrollView scroll = new ScrollView(context);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setClipToPadding(false);
        fields = new LinearLayout(context);
        fields.setOrientation(VERTICAL);
        // FL4 (owner, 18 Nov 2026): the whole form on one screen, Remember password, Test and Save included.
        fields.setPadding(0, dp(6), 0, dp(8));
        scroll.addView(fields);
        // A connection with several folders is longer than the screen: the arrows stand in the gap before the keyboard.
        FrameLayout list = new FrameLayout(context);
        list.setClipChildren(false);
        left.setClipChildren(false);
        list.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
        FrameLayout.LayoutParams arrows = new FrameLayout.LayoutParams(dp(GAP_DP), -1, Gravity.END);
        arrows.rightMargin = -dp(GAP_DP);
        list.addView(new ScrollArrows(context, scroll, dp(GAP_DP)), arrows);
        left.addView(list, new LayoutParams(-1, 0, 1));
        addView(left, new LayoutParams(0, -1, 0.48f));
        LinearLayout right = new LinearLayout(context);
        right.setOrientation(VERTICAL);
        right.setPadding(dp(GAP_DP), dp(34), 0, 0);
        buffer = new KeyboardInput(context);
        buffer.setVisibility(GONE);
        right.addView(buffer);
        keyboard = new PreviewKeyboard(context, buffer, null);
        keyboard.setActions(this::finishEditing, this::cancelEditing);
        right.addView(keyboard, new LayoutParams(-1, -2));
        help = text("", 14, SupernovaStyle.TEXT_SECONDARY);
        help.setSingleLine(false);
        LayoutParams helpSize = new LayoutParams(-1, -2);
        helpSize.topMargin = dp(16);
        right.addView(help, helpSize);
        status = text("", 15, Color.WHITE);
        status.setSingleLine(false);
        LayoutParams statusSize = new LayoutParams(-1, -2);
        statusSize.topMargin = dp(12);
        right.addView(status, statusSize);
        addView(right, new LayoutParams(0, -1, 0.52f));
        buffer.addTextChangedListener(new TextWatcher()
        {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after)
            {
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count)
            {
            }

            @Override
            public void afterTextChanged(Editable text)
            {
                if (editing >= 0)
                {
                    values[editing] = text.toString();
                    if (editing == NAME)
                    {
                        nameTouched = true;
                    }
                    if (editing == ADDRESS && !nameTouched)
                    {
                        values[NAME] = suggestedName(values[ADDRESS]);
                    }
                    refreshValues();
                }
            }
        });
        build();
    }

    /** A new connection, optionally from a device found on the network (address and type filled in). */
    public void startNew(Uri found)
    {
        editingUri = null;
        lookFor = 0;
        title.setText(crumb("New connection"));
        if (found != null)
        {
            int index = SavedConnection.protocolIndex(found.getScheme());
            type = index == 0 ? 0 : index == 3 ? 2 : index >= 4 ? 3 : index >= 1 ? 1 : 0;
            values[ADDRESS] = found.getHost() == null ? "" : found.getHost();
            values[NAME] = suggestedName(values[ADDRESS]);
        }
        build();
    }

    /** "Connections  ›  Edit · Seedbox": where you came from, quieter. */
    private static CharSequence crumb(String here)
    {
        String way = "Connections  ›  ";
        android.text.SpannableString words = new android.text.SpannableString(way + here);
        words.setSpan(new android.text.style.ForegroundColorSpan(SupernovaStyle.TEXT_SECONDARY), 0, way.length(), 0);
        return words;
    }

    /** The connection being edited, or null for a new one. */
    FilesPage.Connection edited()
    {
        return connection;
    }

    /** A saved connection with all of its folders (P61). */
    void startEdit(FilesPage.Connection saved)
    {
        connection = saved;
        folders = new ConnectionFolders(getContext(), new FolderRows(), saved);
        startEdit(saved.root, saved.name);
    }

    /** A folder asked for its login (#392): only that is missing, so the remote starts there. */
    void signIn(Uri folder)
    {
        signingInTo = folder;
        title.setText(crumb(com.archos.mediacenter.video.player.LoginCheck.words(values[NAME])));
        build();
        focusFirst();
    }

    /** The folder to browse once the login is saved, or null when nobody asked for one. */
    Uri signingInTo()
    {
        return signingInTo;
    }

    /** The remote on the first thing to fill in. */
    void focusFirst()
    {
        int first = signingInTo == null ? NAME : values[USER].isEmpty() ? USER : PASSWORD;
        View field = findViewWithTag("files.form.field:" + LABELS[first]);
        if (field != null)
        {
            field.requestFocus();
        }
    }

    /** Add a folder, from Top Folders: straight to choosing it. */
    void addFolder()
    {
        folders.choose(-1);
    }

    /** What the folders' rows need of this form. */
    private final class FolderRows implements ConnectionFolders.Form
    {
        @Override
        public LinearLayout row(String label)
        {
            return formRow(label);
        }

        @Override
        public void add(View row)
        {
            line();
            fields.addView(row, new LayoutParams(-1, dp(ROW_DP)));
        }

        @Override
        public void style(LinearLayout row, boolean focused)
        {
            restyle(row, focused);
        }

        @Override
        public Uri server()
        {
            String wrong = wrongAddress();
            if (wrong != null)
            {
                status.setText(wrong);
                return null;
            }
            Uri typed = address("/");
            // The library's own spelling of the server, so that a folder's videos are found under it.
            boolean same = ConnectionIdentity.key(typed).equals(
                ConnectionIdentity.key(editingUri.buildUpon().path("/").build()));
            return same ? editingUri.buildUpon().path("/").build() : typed;
        }

        @Override
        public String name()
        {
            return values[NAME].trim();
        }

        @Override
        public String[] login()
        {
            return new String[] {values[USER], values[PASSWORD]};
        }

        @Override
        public void rebuild(String focused)
        {
            ConnectionFormPage.this.rebuild(focused);
        }
    }

    /** The saved connection's form, filled in (F32); the password stays hidden. */
    public void startEdit(Uri uri, String name)
    {
        editingUri = uri;
        title.setText(crumb("Edit · " + name));
        int index = SavedConnection.protocolIndex(uri.getScheme());
        type = index == 0 ? 0 : index == 3 ? 2 : index >= 4 ? 3 : 1;
        encryption = index == 1 || index == 5 || index == 3;
        values[NAME] = name;
        nameTouched = true;
        values[ADDRESS] = uri.getHost() == null ? "" : uri.getHost();
        values[PORT] = uri.getPort() > 0 ? String.valueOf(uri.getPort()) : "";
        values[FOLDER] = uri.getPath() == null ? "" : uri.getPath();
        lookFor = lookForIndex(PreferenceManager.getDefaultSharedPreferences(getContext())
                                   .getString(lookForKey(uri), "settings"));
        try
        {
            NetworkCredentialsDatabase.Credential credential =
                NetworkCredentialsDatabase.getInstance().getCredential(uri.toString());
            values[USER] = credential == null ? "" : credential.getUsername();
            values[PASSWORD] = credential == null ? "" : credential.getPassword();
            remember = credential == null ? remembersLogin(uri) : !credential.isTemporary();
        }
        catch (RuntimeException unavailable)
        {
            values[USER] = "";
            values[PASSWORD] = "";
        }
        build();
    }

    /** The address as a URI authority: an IPv6 address in brackets, so the port can follow it. */
    static String authority(String address, int port)
    {
        String host = com.archos.filecorelibrary.NetworkHost.forUri(address.trim()).toLowerCase(Locale.ROOT);
        return host + (port < 0 ? "" : ":" + port);
    }

    /** One plain message for an address the form can't use (NOVA 694fc34). */
    static String addressRefused(String address)
    {
        if (com.archos.filecorelibrary.NetworkHost.isScopedIPv6(address))
        {
            return "This IPv6 address names a network interface (the part after %). Enter it without that part.";
        }
        return "That isn't a server name or IP address Supernova can use. Check it and try again.";
    }

    /** "webdav.put.io" → "Put.io"; an address → itself (F52: the name is suggested from the address). */
    static String suggestedName(String address)
    {
        String host = address == null ? "" : address.trim().toLowerCase(Locale.ROOT);
        if (host.isEmpty())
        {
            return "";
        }
        if (host.matches("[0-9a-f.:\\[\\]]+") && host.contains(":") || host.matches("[0-9.]+"))
        {
            return host;
        }
        String[] parts = host.split("\\.");
        if (parts.length >= 2)
        {
            String main = parts[parts.length - 2];
            String ending = parts[parts.length - 1];
            if (main.length() <= 3 && parts.length >= 3)
            {
                main = parts[parts.length - 3];
                ending = parts[parts.length - 2] + "." + ending;
            }
            if (ending.equals("local") || ending.equals("lan") || ending.equals("home"))
            {
                return capital(main);
            }
            return capital(main) + "." + ending;
        }
        return capital(host);
    }

    private static String capital(String word)
    {
        return word.isEmpty() ? word : word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1);
    }

    /** The help line for the chosen type. */
    static String helpLine(int type)
    {
        switch (type)
        {
            case 0:
                return "SMB: shared folders on a Windows PC, Mac or NAS.";
            case 1:
                return "WebDAV: online storage such as Put.io, or a server that shares over the web. "
                    + "Leave Encryption on unless your server only offers plain HTTP.";
            case 2:
                return "SFTP: folders on a computer or server you reach with a login.";
            default:
                return "FTP: folders on an FTP server. Leave Encryption on unless your server only offers plain FTP.";
        }
    }

    /** The encryption switch's words follow the type; SMB and SFTP have none (F39). */
    static String encryptionLabel(int type)
    {
        if (type == 1)
        {
            return "Encryption (HTTPS)";
        }
        return type == 3 ? "Encryption (FTPS)" : null;
    }

    /** Row height: 32 (was 46) so every row, the switches and both buttons fit on one 1080p screen (FL4). */
    static final int ROW_DP = 32;
    /**
     * The names' column: the values start after it. A longer name takes the room it needs (R283: "Remember password"
     * lost its last letter), which only the switch rows have, whose switch sits at the far right.
     */
    static final int LABEL_DP = 166;

    private void build()
    {
        fields.removeAllViews();
        help.setText(helpLine(type) + (folders == null ? ""
            : "\nEach folder is looked in on its own; Add a folder for another one. Back leaves without saving."));
        typeRow();
        // Encryption straight under Type, always (FILES.md, tv/12): a switch for WebDAV and FTP; greyed for the
        // others, saying why, and focus skips it. Rows never jump when the type changes.
        String switchLabel = encryptionLabel(type);
        if (switchLabel != null)
        {
            toggle(switchLabel, () -> encryption, () -> {
                encryption = !encryption;
                refreshValues();
            });
        }
        else
        {
            greyedEncryption();
        }
        field(NAME);
        field(ADDRESS);
        field(PORT);
        if (folders == null)
        {
            field(FOLDER);
        }
        else
        {
            shown[FOLDER] = null;
            folders.rows();
        }
        field(USER);
        field(PASSWORD);
        toggle("Remember password", () -> remember, () -> remember = !remember);
        lookForRow();
        LinearLayout buttons = new LinearLayout(getContext());
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        buttons.addView(button("Test connection", "health", this::testConnection));
        LayoutParams gap = new LayoutParams(-2, -2);
        gap.leftMargin = dp(12);
        String save = signingInTo != null ? "Sign in and browse" : folders == null ? "Save and browse" : "Save";
        buttons.addView(button(save, "Save".equals(save) ? "check" : "right", this::save), gap);
        LayoutParams buttonsSize = new LayoutParams(-1, -2);
        buttonsSize.topMargin = dp(10);
        fields.addView(buttons, buttonsSize);
        refreshValues();
    }

    static String lookForKey(Uri uri)
    {
        return com.archos.mediaprovider.video.ScanRules.CONNECTION_PREFIX
            + com.archos.mediaprovider.video.SupernovaLibraryPolicy.canonical(uri);
    }

    public static int lookForIndex(String stored)
    {
        String[] values = com.archos.mediaprovider.video.ScanRules.CONNECTION_VALUES;
        for (int i = 0; i < values.length; i++)
        {
            if (values[i].equals(stored))
            {
                return i;
            }
        }
        return 0;
    }

    /** "As in Settings · every 6 hours" names what Settings says now; the other choices as they are. */
    public static String lookForLabel(int index, String settingsChoice)
    {
        String[] names = com.archos.mediaprovider.video.ScanRules.CONNECTION_NAMES;
        if (index != 0)
        {
            return names[index];
        }
        int hours = com.archos.mediacenter.video.scanning.LookForNewVideos.hours(settingsChoice);
        String what = hours == 0 ? "only when you ask" : hours == 24 ? "daily" : "every " + hours + " hours";
        return names[0] + " · " + what;
    }

    /** Look for videos: ‹ value › stepped with Left / Right (RULES §8), saved with the connection. */
    private void lookForRow()
    {
        LinearLayout row = formRow("Look for videos");
        row.setTag("files.form.lookfor");
        TextView value = text("", 17, Color.WHITE);
        value.setTag("files.form.lookfor.value");
        value.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        row.addView(value, new LayoutParams(0, -2, 1));
        Runnable show = () -> {
            String settings = PreferenceManager.getDefaultSharedPreferences(getContext())
                .getString(com.archos.mediacenter.video.scanning.LookForNewVideos.KEY,
                           com.archos.mediacenter.video.scanning.LookForNewVideos.DEFAULT);
            value.setText("‹   " + lookForLabel(lookFor, settings) + "   ›");
            value.setTextColor(row.isFocused() ? SupernovaStyle.FOCUS_TEXT : Color.WHITE);
            row.setContentDescription("Look for videos, " + lookForLabel(lookFor, settings));
        };
        row.setOnKeyListener((view, key, event) -> {
            if (event.getAction() != KeyEvent.ACTION_DOWN)
            {
                return false;
            }
            if (key != KeyEvent.KEYCODE_DPAD_LEFT && key != KeyEvent.KEYCODE_DPAD_RIGHT)
            {
                return false;
            }
            int next = lookFor + (key == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1);
            if (next >= 0 && next < com.archos.mediaprovider.video.ScanRules.CONNECTION_VALUES.length)
            {
                lookFor = next;
                show.run();
            }
            return true;
        });
        row.setOnFocusChangeListener((view, focused) -> {
            restyle(row, focused);
            show.run();
        });
        show.run();
        line();
        fields.addView(row, new LayoutParams(-1, dp(ROW_DP)));
    }

    /** The four kinds with their lines (FILES.md, tv/12c). */
    static final String[] TYPE_LINES = {
        "Shared folders on a Windows PC, Mac or NAS", "Cloud storage and web servers",
        "A computer or server you sign in to over SSH", "Older file servers; FTPS when encrypted"};

    /** Type first: its value and ›; OK opens a short menu under the row with the four kinds, the current ticked. */
    private void typeRow()
    {
        LinearLayout row = formRow("Type");
        row.setTag("files.form.type");
        TextView value = text(TYPES[type], 17, Color.WHITE);
        row.addView(value, new LayoutParams(0, -2, 1));
        TextView chevron = text("›", 18, Color.WHITE);
        row.addView(chevron, new LayoutParams(-2, -2));
        row.setContentDescription("Type, " + TYPES[type]);
        row.setOnClickListener(view -> {
            String[] labels = new String[TYPES.length];
            for (int index = 0; index < TYPES.length; index++)
            {
                labels[index] = TYPES[index] + " · " + TYPE_LINES[index];
            }
            com.archos.mediacenter.video.leanback.PreviewDialog.menu(getContext(), row, "Type", labels,
                               new String[] {"network", "cloud", "settings.nodes", "folder"}, type, this::chooseType);
        });
        styleRow(row);
        fields.addView(row, new LayoutParams(-1, dp(ROW_DP)));
    }

    /** A kind chosen in the Type menu: the form follows it, focus back on Type. */
    public void chooseType(int index)
    {
        if (index < 0 || index >= TYPES.length || index == type)
        {
            return;
        }
        type = index;
        encryption = true;
        rebuild("files.form.type");
    }

    /**
     * The rows again, with the remote on this one. It waits on the rows' own column meanwhile: with its row gone, it
     * would be sent to the first tab, which would open.
     */
    private void rebuild(String focused)
    {
        fields.setFocusable(true);
        fields.setFocusableInTouchMode(true);
        fields.requestFocus();
        build();
        View row = fields.findViewWithTag(focused);
        if (row != null)
        {
            row.requestFocus();
        }
        fields.setFocusable(false);
    }

    /** "Always on with SFTP" / "Set by the server" (SMB), greyed, not focusable. */
    static String encryptionReason(int type)
    {
        return type == 2 ? "Always on with SFTP" : "Set by the server";
    }

    private void greyedEncryption()
    {
        LinearLayout row = formRow("Encryption");
        row.setTag("files.form.switch:Encryption");
        row.setFocusable(false);
        row.setFocusableInTouchMode(false);
        TextView reason = text(encryptionReason(type), 15, SupernovaStyle.TEXT_SECONDARY);
        row.addView(reason, new LayoutParams(0, -2, 1));
        row.setAlpha(.5f);
        row.setContentDescription("Encryption, " + encryptionReason(type));
        line();
        fields.addView(row, new LayoutParams(-1, dp(ROW_DP)));
    }

    private void field(int which)
    {
        LinearLayout row = formRow(LABELS[which]);
        TextView value = text("", 17, Color.WHITE);
        value.setSingleLine(true);
        value.setEllipsize(TextUtils.TruncateAt.END);
        // What is typed here, the password above all, never goes in the diagnostics report.
        Diagnostics.semantic(value, "private.credential");
        row.addView(value, new LayoutParams(0, -2, 1));
        shown[which] = value;
        row.setTag("files.form.field:" + LABELS[which]);
        if (which == PASSWORD)
        {
            TextView eye = text("", 16, Color.WHITE);
            PreviewIcon.apply(eye, "eye", 16);
            row.addView(eye, new LayoutParams(dp(28), -2));
            row.setOnKeyListener((view, key, event) -> {
                if (key == KeyEvent.KEYCODE_DPAD_RIGHT && event.getAction() == KeyEvent.ACTION_DOWN)
                {
                    // Right shows or hides what was typed (the eye; RULES §15).
                    showPassword = !showPassword;
                    PreviewIcon.apply(eye, showPassword ? "eye-off" : "eye", 16);
                    refreshValues();
                    return true;
                }
                return false;
            });
        }
        row.setOnClickListener(view -> startEditing(which));
        styleRow(row);
        line();
        fields.addView(row, new LayoutParams(-1, dp(ROW_DP)));
    }

    private void toggle(String label, java.util.function.BooleanSupplier on, Runnable flip)
    {
        LinearLayout row = formRow(label);
        row.setTag("files.form.switch:" + label);
        row.addView(new View(getContext()), new LayoutParams(0, 1, 1));
        // R161 (owner, 12 Dec): a switch, the same one as Settings' rows, not an On/Off word.
        androidx.appcompat.widget.SwitchCompat state = new androidx.appcompat.widget.SwitchCompat(getContext());
        state.setTag("files.form.switch.state:" + label);
        state.setFocusable(false);
        state.setClickable(false);
        com.archos.mediacenter.video.leanback.settings.PreviewSettings.styleSwitch(state);
        row.addView(state, new LayoutParams(-2, dp(30)));
        Runnable show = () -> {
            boolean value = on.getAsBoolean();
            state.setChecked(value);
            com.archos.mediacenter.video.leanback.settings.PreviewSettings.focusSwitch(state, row.isFocused());
            row.setContentDescription(label + ", " + (value ? "On" : "Off"));
        };
        row.setOnClickListener(view -> {
            flip.run();
            show.run();
        });
        row.setOnFocusChangeListener((view, focused) -> {
            restyle(row, focused);
            show.run();
        });
        show.run();
        line();
        fields.addView(row, new LayoutParams(-1, dp(ROW_DP)));
    }

    private LinearLayout formRow(String label)
    {
        LinearLayout row = new LinearLayout(getContext());
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), 0, dp(14), 0);
        row.setFocusable(true);
        row.setFocusableInTouchMode(true);
        row.setDescendantFocusability(FOCUS_BLOCK_DESCENDANTS);
        row.setContentDescription(label);
        TextView name = text(label, 16, SupernovaStyle.TEXT_SECONDARY);
        // Every row has an icon (FILES.md).
        PreviewIcon.apply(name, rowIcon(label), 14);
        name.setTag("form.name");
        name.setMinWidth(dp(LABEL_DP));
        row.addView(name, new LayoutParams(-2, -2));
        return row;
    }

    static String rowIcon(String label)
    {
        if (label.startsWith("Encryption"))
        {
            return "settings.radio";
        }
        switch (label)
        {
            case "":
            case "Folders":
                return "folder";
            case "Add a folder":
                return "plus";
            case "Type":
                return "network";
            case "Name":
                return "rename";
            case "Address":
                return "source";
            case "Port":
                return "settings.nodes";
            case "Folder":
                return "folder";
            case "Username":
                return "people";
            case "Password":
                return "eye";
            case "Remember password":
                return "save";
            case "Look for videos":
                return "scan";
            default:
                return "info";
        }
    }

    private void styleRow(LinearLayout row)
    {
        row.setOnFocusChangeListener((view, focused) -> restyle(row, focused));
        restyle(row, false);
    }

    private void restyle(LinearLayout row, boolean focused)
    {
        row.setBackground(focused ? box(SupernovaStyle.FOCUS_FILL, 10) : null);
        for (int index = 0; index < row.getChildCount(); index++)
        {
            if (row.getChildAt(index) instanceof TextView)
            {
                TextView child = (TextView) row.getChildAt(index);
                boolean label = index == 0;
                child.setTextColor(focused ? SupernovaStyle.FOCUS_TEXT
                    : label ? SupernovaStyle.TEXT_SECONDARY : Color.WHITE);
                SupernovaStyle.inkIcons(child, focused ? SupernovaStyle.FOCUS_TEXT : Color.WHITE);
            }
        }
    }

    private void line()
    {
        if (fields.getChildCount() == 0)
        {
            return;
        }
        View line = new View(getContext());
        line.setBackgroundColor(FilesPage.LINE);
        fields.addView(line, new LayoutParams(-1, Math.max(1, dp(1))));
    }

    private void refreshValues()
    {
        for (int which = 0; which < shown.length; which++)
        {
            if (shown[which] == null)
            {
                continue;
            }
            String value = values[which];
            if (which == PASSWORD && !showPassword)
            {
                value = value.replaceAll(".", "•");
            }
            if (which == PORT && value.isEmpty())
            {
                value = defaultPort() + " · the usual port";
            }
            if (which == FOLDER && value.isEmpty())
            {
                value = "/ (the whole share)";
            }
            shown[which].setText(value);
        }
    }

    private int defaultPort()
    {
        return ConnectionForm.transport(KINDS[type], encryption, 0, encryption).port();
    }

    private void startEditing(int which)
    {
        editing = which;
        lastEdited = which;
        before = values[which];
        buffer.setText(values[which]);
        buffer.setSelection(buffer.getText().length());
        keyboard.focusLastKey();
    }

    private void finishEditing()
    {
        int done = editing >= 0 ? editing : lastEdited;
        editing = -1;
        View row = done < 0 ? null : fields.findViewWithTag("files.form.field:" + LABELS[done]);
        if (row != null)
        {
            row.requestFocus();
        }
    }

    private void cancelEditing()
    {
        if (editing >= 0)
        {
            values[editing] = before;
            refreshValues();
        }
        finishEditing();
    }

    /**
     * True while the remote is on the keyboard: Back returns to the field instead of leaving the form. R211 (owner,
     * 17 Dec: typing was lost several times): Back keeps what was typed.
     */
    public boolean back()
    {
        // R236 (owner, 18 Dec: Back while typing a user name left the form): while the remote is anywhere on the
        // keyboard, Back closes the keyboard only and returns to the row being typed into.
        View focus = findFocus();
        boolean onKeyboard = focus != null && isInside(keyboard, focus);
        if (editing >= 0 || onKeyboard)
        {
            finishEditing();
            return true;
        }
        if (test != null)
        {
            test.close();
            test = null;
        }
        return false;
    }

    private static boolean isInside(View parent, View child)
    {
        for (View v = child; v != null; v = v.getParent() instanceof View ? (View) v.getParent() : null)
        {
            if (v == parent)
            {
                return true;
            }
        }
        return false;
    }

    private int protocolIndex()
    {
        switch (type)
        {
            case 0:
                return 0;
            case 1:
                return encryption ? 1 : 2;
            case 2:
                return 3;
            default:
                return encryption ? 5 : 4;
        }
    }

    private void testConnection()
    {
        String address = values[ADDRESS].trim();
        if (address.isEmpty())
        {
            status.setText("Enter the server name or address first.");
            return;
        }
        int port;
        try
        {
            port = values[PORT].isEmpty() ? -1 : Integer.parseInt(values[PORT].trim());
        }
        catch (NumberFormatException wrong)
        {
            status.setText("Enter a port between 1 and 65535.");
            return;
        }
        if (test != null)
        {
            test.close();
        }
        status.setText("Testing " + address + "…");
        List<String> paths = folders == null ? List.of(path(values[FOLDER])) : folders.paths();
        test(address, port, paths, new java.util.ArrayList<>());
    }

    private static String path(String typed)
    {
        return typed.startsWith("/") ? typed : "/" + typed;
    }

    /** Each folder in turn; the words come when all have answered, or at once when the server doesn't. */
    private void test(String address, int port, List<String> paths, List<DraftConnectionTest.Result> results)
    {
        char[] password = values[PASSWORD].toCharArray();
        // Step 5 (NOVA de01f7a): an IPv6 address is tested bare, with or without the brackets typed.
        try (DraftConnectionTest.Draft draft = new DraftConnectionTest.Draft(
                 SavedConnection.type(protocolIndex()), com.archos.filecorelibrary.NetworkHost.normalize(address),
                 port, paths.get(results.size()), values[USER], password))
        {
            test = DraftConnectionTest.start(getContext(), draft, this::post, result -> {
                test = null;
                results.add(result);
                boolean goesOn = result.succeeded() || result.field == DraftConnectionTest.Field.FOLDER;
                if (goesOn && !result.cancelled && results.size() < paths.size())
                {
                    test(address, port, paths, results);
                    return;
                }
                status.setText(ConnectionFolders.tested(
                    paths, results, editingUri != null && FilesPageData.switchedOff(getContext(), editingUri)));
            });
        }
        catch (RuntimeException failed)
        {
            status.setText("The test could not start: " + failed.getMessage());
        }
        finally
        {
            java.util.Arrays.fill(password, '\0');
        }
    }

    /** Saves the login and the connection (it joins the library), then browses it (F34). */
    private void save()
    {
        String wrong = wrongAddress();
        if (wrong != null)
        {
            status.setText(wrong);
            return;
        }
        List<Uri> inLibrary = LibraryChanges.inLibrary(getContext());
        List<Uri> wanted = new java.util.ArrayList<>();
        List<Uri> gone = new java.util.ArrayList<>();
        for (String folder : folders == null ? List.of(path(values[FOLDER])) : folders.paths())
        {
            Uri before = folders == null ? editingUri : folders.saved(wanted.size());
            // P2: a place already in the library keeps the library's own spelling, so reconnecting re-links, never
            // copies.
            Uri uri = ConnectionIdentity.preferExisting(inLibrary, address(folder));
            if (before != null && ConnectionIdentity.key(before).equals(ConnectionIdentity.key(uri)))
            {
                uri = before;
            }
            else if (before != null)
            {
                gone.add(before);
            }
            wanted.add(uri);
        }
        if (folders != null)
        {
            gone.addAll(folders.replaced());
        }
        gone.removeAll(wanted);
        try
        {
            wanted.forEach(this::saveLogin);
        }
        catch (RuntimeException failed)
        {
            status.setText("The login could not be saved.");
            return;
        }
        boolean off = editingUri != null && FilesPageData.switchedOff(getContext(), editingUri);
        boolean changed = LibraryChanges.apply(getContext(), selection -> {
            gone.forEach(selection::remove);
            for (Uri uri : wanted)
            {
                // A folder that was the connection's already stays as it is, left out ones included.
                if (connection == null || !connection.folders.contains(uri))
                {
                    selection.include(uri);
                }
            }
        });
        if (!changed)
        {
            status.setText("The connection could not be saved. Try again in a moment.");
            return;
        }
        for (Uri folder : gone)
        {
            // Its server's password goes too, unless another folder still needs it: nothing here offers Undo.
            RemovedLogins.removed(getContext(), folder);
            RemovedLogins.settled(getContext(), folder);
        }
        if (off)
        {
            FilesPageData.switchOff(getContext(), gone, false);
            FilesPageData.switchOff(getContext(), wanted, true);
        }
        android.content.SharedPreferences.Editor rules =
            PreferenceManager.getDefaultSharedPreferences(getContext()).edit();
        for (Uri uri : wanted)
        {
            rules.putString(lookForKey(uri), com.archos.mediaprovider.video.ScanRules.CONNECTION_VALUES[lookFor]);
        }
        rules.apply();
        if (signingInTo != null && !wanted.contains(signingInTo))
        {
            signingInTo = wanted.get(0);
        }
        String name = values[NAME].trim().isEmpty() ? suggestedName(values[ADDRESS].trim()) : values[NAME].trim();
        FilesPageData.rename(getContext(), wanted.get(0), name);
        values[PASSWORD] = "";
        saved.accept(wanted.get(0), name);
    }

    /** What is wrong with the address or the port, or null when both will do. */
    private String wrongAddress()
    {
        String address = values[ADDRESS].trim();
        if (address.isEmpty() || address.contains("/") || address.contains("@") || address.contains("?"))
        {
            return "Enter a server name or IP address, without a protocol or a login.";
        }
        // Step 5 (NOVA de01f7a, 694fc34): IPv6 and long host names are accepted; a refused one says why, once.
        if (!com.archos.filecorelibrary.NetworkHost.isValid(address))
        {
            return addressRefused(address);
        }
        int port = port();
        return port == -1 || port >= 1 && port <= 65535 ? null : "Enter a port between 1 and 65535.";
    }

    /** The port typed, -1 for the usual one, 0 for something that is no number. */
    private int port()
    {
        try
        {
            return values[PORT].isEmpty() ? -1 : Integer.parseInt(values[PORT].trim());
        }
        catch (NumberFormatException wrong)
        {
            return 0;
        }
    }

    /** A folder on the server the form describes. */
    private Uri address(String folder)
    {
        android.content.SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
        String scheme = new String[] {
            preferences.getBoolean("pref_smbj", true) ? "smbj" : "smb", "webdavs", "webdav",
            preferences.getBoolean("pref_sshj", true) ? "sshj" : "sftp", "ftp", "ftps"
        }[protocolIndex()];
        return new Uri.Builder().scheme(scheme).encodedAuthority(authority(values[ADDRESS].trim(), port())).path(folder)
            .build();
    }

    private void saveLogin(Uri uri)
    {
        NetworkCredentialsDatabase database = NetworkCredentialsDatabase.getInstance();
        boolean web = protocolIndex() == 1 || protocolIndex() == 2;
        boolean anonymous = web && values[USER].isEmpty() && values[PASSWORD].isEmpty();
        NetworkCredentialsDatabase.Credential credential = new NetworkCredentialsDatabase.Credential(
            anonymous ? "anonymous" : values[USER], values[PASSWORD], uri.toString(), "", !remember);
        logins().edit().putBoolean(loginKey(uri), remember).apply();
        if (remember)
        {
            database.saveCredential(credential);
        }
        else
        {
            database.useWithoutSaving(credential);
        }
    }

    /** Whether the last login typed for this folder was to be kept, so that asking again doesn't quietly keep it. */
    private boolean remembersLogin(Uri uri)
    {
        return logins().getBoolean(loginKey(uri), true);
    }

    private android.content.SharedPreferences logins()
    {
        return getContext().getSharedPreferences("supernova_logins", Context.MODE_PRIVATE);
    }

    /** Never the address itself. */
    private static String loginKey(Uri uri)
    {
        return "remember_" + Integer.toHexString(ConnectionIdentity.key(uri).hashCode());
    }

    private TextView button(String label, String icon, Runnable action)
    {
        TextView button = text(label, 16, Color.WHITE);
        button.setPadding(dp(14), dp(8), dp(14), dp(8));
        button.setFocusable(true);
        button.setFocusableInTouchMode(true);
        button.setTag("files.form.button:" + label);
        PreviewIcon.apply(button, icon, 14);
        button.setOnFocusChangeListener((view, focused) -> {
            button.setTextColor(focused ? SupernovaStyle.FOCUS_TEXT : Color.WHITE);
            SupernovaStyle.inkIcons(button, focused ? SupernovaStyle.FOCUS_TEXT : Color.WHITE);
            button.setBackground(focused ? box(SupernovaStyle.FOCUS_FILL, 10) : null);
        });
        button.setOnClickListener(view -> action.run());
        return button;
    }

    private TextView text(String value, float size, int colour)
    {
        TextView view = new TextView(getContext());
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(colour);
        view.setSingleLine(true);
        return view;
    }

    private GradientDrawable box(int colour, int radius)
    {
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(dp(radius));
        shape.setColor(colour);
        return shape;
    }

    private int dp(float value)
    {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
