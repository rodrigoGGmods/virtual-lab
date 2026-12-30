package br.com.virtuallab;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.*;
import android.provider.OpenableColumns;
import android.system.ErrnoException;
import android.system.OsConstants;
import android.text.format.DateFormat;
import android.text.format.Formatter;
import android.view.*;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/** The Scripts folder of the virtual space in two tabs: Lua, and everything else. Layout and copy follow DESIGN.md "Scripts, editor .lua e um aviso por vez". */
public final class ScriptsActivity extends Activity {
    private static final int IMPORT = 1, EDIT = 2, EXPORT = 3;
    /** A copied file whose name is taken by a different script. */
    private static final class Conflict { final File temp; final String name; Conflict(File temp, String name) { this.temp = temp; this.name = name; } }

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private Button importButton, retry;
    private ProgressBar progress;
    private TextView status, listTitle, path;
    private LinearLayout root, header, tabs, where, failures, list;
    private Button luaTab, txtTab;
    private ScrollView scroll;
    private boolean importing, loaded, txt;
    private List<ScriptStore.Script> scripts = new ArrayList<>();
    private int folders;
    private String guestPath = "";
    /** File waiting for the place on the phone the person is choosing. */
    private String exporting;
    /** Conflicts still waiting for the dialog's answer. */
    private List<Conflict> pending;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) { txt = state.getBoolean("txt"); exporting = state.getString("exporting"); }
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        UiTheme.screen(this, root);
        header = new LinearLayout(this); header.setGravity(Gravity.CENTER_VERTICAL); header.setPadding(dp(8), dp(4), dp(20), dp(4));
        Button back = new Button(this); back.setText(R.string.back); UiTheme.button(back, UiTheme.QUIET); back.setOnClickListener(v -> finish());
        header.addView(back, new LinearLayout.LayoutParams(-2, -2));
        TextView title = new TextView(this); title.setText(R.string.scripts); UiTheme.text(title, 20, UiTheme.TEXT, true);
        LinearLayout.LayoutParams titleLayout = new LinearLayout.LayoutParams(0, -2, 1); titleLayout.leftMargin = dp(8); header.addView(title, titleLayout);
        root.addView(header);
        tabs = new LinearLayout(this); tabs.setBackground(UiTheme.shape(this, UiTheme.SURFACE, 13, false)); tabs.setPadding(dp(4), dp(4), dp(4), dp(4));
        luaTab = tab(false); txtTab = tab(true);

        scroll = new ScrollView(this); scroll.setFillViewport(true); root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        LinearLayout content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL); content.setPadding(dp(20), 0, dp(20), dp(24)); scroll.addView(content);
        importButton = new Button(this); importButton.setText(R.string.scripts_import); UiTheme.button(importButton, UiTheme.PRIMARY);
        importButton.setContentDescription(getString(R.string.scripts_import_desc)); importButton.setOnClickListener(v -> pick());
        content.addView(importButton, layout(-1, 12));
        LinearLayout statusRow = new LinearLayout(this); statusRow.setGravity(Gravity.CENTER_VERTICAL);
        progress = new ProgressBar(this); progress.setIndeterminateTintList(ColorStateList.valueOf(UiTheme.ACCENT));
        LinearLayout.LayoutParams progressLayout = new LinearLayout.LayoutParams(dp(24), dp(24)); progressLayout.rightMargin = dp(10); statusRow.addView(progress, progressLayout);
        status = new TextView(this); UiTheme.text(status, 14, UiTheme.MUTED, false); status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        statusRow.addView(status, new LinearLayout.LayoutParams(0, -2, 1)); content.addView(statusRow, layout(-1, 12));
        failures = new LinearLayout(this); failures.setOrientation(LinearLayout.VERTICAL); content.addView(failures);
        retry = new Button(this); retry.setText(R.string.retry); UiTheme.button(retry, UiTheme.SECONDARY); retry.setOnClickListener(v -> reload(true)); content.addView(retry, layout(-1, 8));

        where = card(content, 14, 14); where.setPadding(dp(16), dp(14), dp(16), dp(14));
        text(where, getString(R.string.scripts_where_title), 16, UiTheme.TEXT, true, 0);
        text(where, getString(R.string.scripts_where_text), 14, UiTheme.MUTED, false, 6);
        path = text(where, "", 14, UiTheme.TEXT, false, 8); path.setTypeface(Typeface.MONOSPACE); path.setTextIsSelectable(true);
        text(where, getString(R.string.scripts_where_long), 13, UiTheme.MUTED, false, 6);

        listTitle = text(content, getString(R.string.scripts_list_title), 20, UiTheme.TEXT, true, 4);
        list = new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL); content.addView(list, layout(-1, 12));
        arrange(); setContentView(root); say("", 0); retry.setVisibility(View.GONE); select(txt);
    }

    private Button tab(boolean value) {
        Button tab = new Button(this); UiTheme.button(tab, UiTheme.TAB); tab.setOnClickListener(v -> { if (txt != value) { select(value); scroll.scrollTo(0, 0); } });
        tab.setText(getString(value ? R.string.scripts_tab_txt : R.string.scripts_tab_lua, 0)); tabs.addView(tab, new LinearLayout.LayoutParams(0, -2, 1)); return tab;
    }
    /** Portrait: tabs under the title. Landscape: beside it, leaving the height to the list. */
    private void arrange() {
        if (tabs.getParent() != null) ((ViewGroup) tabs.getParent()).removeView(tabs);
        android.content.res.Configuration configuration = getResources().getConfiguration();
        if (configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE && configuration.fontScale <= 1.25f) { header.addView(tabs, new LinearLayout.LayoutParams(dp(280), -2)); return; }
        LinearLayout.LayoutParams own = new LinearLayout.LayoutParams(-1, -2); own.setMargins(dp(20), dp(4), dp(20), dp(8)); root.addView(tabs, 1, own);
    }
    @Override public void onConfigurationChanged(android.content.res.Configuration configuration) { super.onConfigurationChanged(configuration); if (tabs != null) arrange(); }
    @Override protected void onSaveInstanceState(Bundle state) { super.onSaveInstanceState(state); state.putBoolean("txt", txt); state.putString("exporting", exporting); }

    /** Shows one tab with what was already read. */
    private void select(boolean value) {
        txt = value; luaTab.setSelected(!txt); txtTab.setSelected(txt);
        listTitle.setText(txt ? R.string.scripts_txt_title : R.string.scripts_list_title);
        listTitle.setLayoutParams(layout(-1, txt ? 20 : 4)); // without the path card the title needs its own space
        if (loaded) show();
    }

    @Override protected void onResume() { super.onResume(); if (!importing && pending == null) reload(!loaded); }
    @Override protected void onDestroy() {
        // A running import finishes; only the screen updates stop. Files with an unanswered name conflict are dropped.
        List<Conflict> left = pending; pending = null;
        if (left != null) worker.execute(() -> discard(left));
        worker.shutdown(); super.onDestroy();
    }

    private void reload(boolean announce) {
        if (announce) { retry.setVisibility(View.GONE); say(getString(R.string.scripts_loading), UiTheme.MUTED); progress.setVisibility(View.VISIBLE); }
        run(() -> {
            try {
                File folder = ScriptStore.folder(this); List<ScriptStore.Script> found = ScriptStore.list(folder); int hidden = ScriptStore.folders(folder); String shown = ScriptStore.guestPath(this);
                ui(() -> { scripts = found; folders = hidden; guestPath = shown; if (announce) say("", 0); loaded = true; retry.setVisibility(View.GONE); if (!importing) importButton.setEnabled(true); show(); });
            } catch (IOException error) {
                ui(() -> { say(getString(R.string.scripts_folder_failed), UiTheme.DANGER); retry.setVisibility(View.VISIBLE); importButton.setEnabled(false);
                    loaded = false; list.removeAllViews(); });
            }
        });
    }

    private void show() {
        list.removeAllViews(); path.setText(guestPath);
        List<ScriptStore.Script> scripts = new ArrayList<>(); for (ScriptStore.Script script : this.scripts) if (script.lua != txt) scripts.add(script);
        int lua = txt ? this.scripts.size() - scripts.size() : scripts.size(), other = this.scripts.size() - lua;
        luaTab.setText(getString(R.string.scripts_tab_lua, lua)); luaTab.setContentDescription(getString(R.string.scripts_tab_lua_desc, lua));
        txtTab.setText(getString(R.string.scripts_tab_txt, other)); txtTab.setContentDescription(getString(R.string.scripts_tab_txt_desc, other));
        where.setVisibility(txt ? View.GONE : View.VISIBLE); // GameGuardian only runs the .lua ones
        if (scripts.isEmpty()) {
            LinearLayout empty = card(list, 0, 10); empty.setPadding(dp(20), dp(20), dp(20), dp(20)); empty.setBackground(UiTheme.shape(this, UiTheme.SURFACE, 20, false));
            text(empty, getString(txt ? R.string.scripts_txt_empty_title : R.string.scripts_empty_title), 20, UiTheme.TEXT, true, 0);
            text(empty, getString(txt ? R.string.scripts_txt_empty_text : R.string.scripts_empty_text), 14, UiTheme.MUTED, false, 8);
        }
        boolean stack = getResources().getConfiguration().fontScale > 1.25f;
        for (ScriptStore.Script script : scripts) {
            LinearLayout card = card(list, 0, 10); card.setOrientation(stack ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
            card.setGravity(stack ? Gravity.START : Gravity.CENTER_VERTICAL); card.setMinimumHeight(dp(72)); card.setPadding(dp(16), dp(12), dp(8), dp(12));
            card.setBackground(new android.graphics.drawable.RippleDrawable(ColorStateList.valueOf(0x1FFFFFFF), UiTheme.shape(this, UiTheme.SURFACE, 18, false), null));
            String details = Formatter.formatShortFileSize(this, script.size) + " · " + DateFormat.getDateFormat(this).format(new Date(script.modified))
                + (script.binary ? " · " + getString(script.lua ? R.string.scripts_compiled : R.string.scripts_not_text) : "");
            LinearLayout names = new LinearLayout(this); names.setOrientation(LinearLayout.VERTICAL); names.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            text(names, script.name, 16, UiTheme.TEXT, true, 0); text(names, details, 13, UiTheme.MUTED, false, 4);
            boolean tooLong = script.lua && ScriptStore.tooLong(guestPath, script.name);
            if (tooLong) { text(names, getString(R.string.scripts_name_long), 13, UiTheme.WARNING, false, 4); details += ". " + getString(R.string.scripts_name_long); }
            card.addView(names, stack ? new LinearLayout.LayoutParams(-1, -2) : new LinearLayout.LayoutParams(0, -2, 1));
            Button options = new Button(this); options.setText(R.string.scripts_options); UiTheme.button(options, UiTheme.QUIET);
            options.setContentDescription(getString(R.string.scripts_options_desc, script.name)); options.setOnClickListener(v -> options(script));
            card.addView(options, new LinearLayout.LayoutParams(-2, -2));
            card.setContentDescription(getString(R.string.scripts_item_desc, script.name, details));
            card.setAccessibilityDelegate(new View.AccessibilityDelegate() {
                @Override public void onInitializeAccessibilityNodeInfo(View host, AccessibilityNodeInfo info) { super.onInitializeAccessibilityNodeInfo(host, info); info.setClassName(Button.class.getName()); }
            });
            card.setOnClickListener(v -> open(script));
        }
        if (txt && folders > 0) text(list, getResources().getQuantityString(R.plurals.scripts_folders, folders, folders), 13, UiTheme.MUTED, false, 4);
    }

    private void options(ScriptStore.Script script) {
        List<CharSequence> names = new ArrayList<>(); List<Runnable> actions = new ArrayList<>();
        if (script.lua) { names.add(getString(R.string.scripts_copy_path)); actions.add(() -> copyPath(script)); }
        names.add(getString(R.string.scripts_rename)); actions.add(() -> rename(script));
        names.add(getString(R.string.editor_export)); actions.add(() -> export(script));
        android.text.SpannableString delete = new android.text.SpannableString(getString(R.string.scripts_delete));
        delete.setSpan(new android.text.style.ForegroundColorSpan(UiTheme.DANGER), 0, delete.length(), 0); names.add(delete); actions.add(() -> confirmDelete(script));
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(script.name).setItems(names.toArray(new CharSequence[0]), (d, which) -> actions.get(which).run())
            .setNegativeButton(R.string.cancel, null).create();
        dialog.show(); UiTheme.dialog(dialog);
    }

    /** Typing it by hand fails easily: the phone's keyboard turned "br" into "BR" in a real test. */
    private void copyPath(ScriptStore.Script script) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText(script.name, guestPath + "/" + script.name)); say(getString(R.string.scripts_path_copied), UiTheme.SUCCESS);
    }

    private void rename(ScriptStore.Script script) {
        EditText field = new EditText(this); UiTheme.text(field, 16, UiTheme.TEXT, false); field.setText(script.name); field.setContentDescription(getString(R.string.scripts_rename));
        field.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS); field.setBackgroundTintList(ColorStateList.valueOf(UiTheme.ACCENT));
        int dot = script.name.lastIndexOf('.'); field.setSelection(0, dot > 0 ? dot : script.name.length());
        FrameLayout frame = new FrameLayout(this); frame.setPadding(dp(20), dp(8), dp(20), 0); frame.addView(field);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(R.string.scripts_rename).setMessage(R.string.scripts_rename_hint).setView(frame)
            .setPositiveButton(R.string.scripts_rename, null).setNegativeButton(R.string.cancel, null).create();
        if (dialog.getWindow() != null) dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        dialog.show(); UiTheme.dialog(dialog); field.requestFocus();
        // Its own listener: a refused name keeps the dialog and what was typed.
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> { String typed = field.getText().toString();
            if (typed.trim().isEmpty()) return;
            run(() -> {
                try { String name = ScriptStore.rename(getFilesDir(), script.file, typed); ui(() -> { dialog.dismiss(); say("", 0); txt = !ScriptStore.isLua(name); select(txt); reload(false); }); }
                catch (ScriptStore.NameTaken taken) { ui(() -> { TextView message = dialog.findViewById(android.R.id.message); // Android's own error balloon covers the buttons
                    if (message != null) { message.setText(R.string.scripts_rename_exists); message.setTextColor(UiTheme.DANGER); message.announceForAccessibility(message.getText()); } }); }
                catch (IOException error) { ui(() -> { dialog.dismiss(); say(getString(R.string.scripts_rename_failed, script.name), UiTheme.DANGER); reload(false); }); }
            }); });
    }

    private void export(ScriptStore.Script script) {
        exporting = script.name;
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/octet-stream").putExtra(Intent.EXTRA_TITLE, script.name);
        try { startActivityForResult(intent, EXPORT); } catch (ActivityNotFoundException error) { exporting = null; say(getString(R.string.file_picker_unavailable), UiTheme.DANGER); }
    }
    private void exportTo(String name, Uri target) {
        run(() -> {
            try { ScriptStore.export(getContentResolver(), new File(ScriptStore.folder(this), name), target); ui(() -> say(getString(R.string.editor_exported), UiTheme.SUCCESS)); }
            catch (IOException | RuntimeException error) { ui(() -> say(getString(R.string.editor_export_failed), UiTheme.DANGER)); }
        });
    }

    private void open(ScriptStore.Script script) {
        if (script.binary) { inform(R.string.scripts_binary_title, R.string.scripts_binary_text); return; }
        if (script.size > ScriptStore.MAX_EDIT) { inform(R.string.scripts_large_title, R.string.scripts_large_text); return; }
        startActivityForResult(new Intent(this, ScriptEditorActivity.class).putExtra(ScriptEditorActivity.NAME, script.name), EDIT);
    }
    private void inform(int title, int message) {
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(title).setMessage(message).setPositiveButton(R.string.close, null).create();
        dialog.show(); UiTheme.dialog(dialog);
    }

    private void confirmDelete(ScriptStore.Script script) {
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(getString(R.string.scripts_delete_title, script.name)).setMessage(R.string.scripts_delete_message)
            .setPositiveButton(R.string.scripts_delete, (d, w) -> delete(script)).setNegativeButton(R.string.cancel, null).create();
        dialog.show(); UiTheme.dialog(dialog); dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(UiTheme.DANGER);
    }
    private void delete(ScriptStore.Script script) {
        run(() -> {
            boolean gone = script.file.delete() || !script.file.exists();
            if (gone) ScriptStore.removeDraft(getFilesDir(), script.name);
            ui(() -> { say(getString(gone ? R.string.scripts_deleted : R.string.scripts_delete_failed, script.name), gone ? UiTheme.SUCCESS : UiTheme.DANGER);
                listTitle.sendAccessibilityEvent(android.view.accessibility.AccessibilityEvent.TYPE_VIEW_FOCUSED); reload(false); });
        });
    }

    private void pick() {
        Intent picker = new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE).putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        try { startActivityForResult(picker, IMPORT); } catch (ActivityNotFoundException error) { say(getString(R.string.file_picker_unavailable), UiTheme.DANGER); }
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == EDIT && result == ScriptEditorActivity.FAILED && data != null) {
            String name = data.getStringExtra(ScriptEditorActivity.NAME); int reason = data.getIntExtra(ScriptEditorActivity.REASON, 0);
            if (reason == ScriptEditorActivity.REASON_BINARY) inform(R.string.scripts_binary_title, R.string.scripts_binary_text);
            else if (reason == ScriptEditorActivity.REASON_LARGE) inform(R.string.scripts_large_title, R.string.scripts_large_text);
            else { loaded = true; say(getString(R.string.editor_open_failed, name), UiTheme.DANGER); }
        }
        if (request == EXPORT) {
            String name = exporting; exporting = null;
            if (result == RESULT_OK && data != null && data.getData() != null && ScriptStore.isPlain(name)) exportTo(name, data.getData());
        }
        if (request != IMPORT || result != RESULT_OK || data == null) return;
        List<Uri> uris = new ArrayList<>(); ClipData clip = data.getClipData();
        if (clip != null) for (int i = 0; i < clip.getItemCount(); i++) { if (clip.getItemAt(i).getUri() != null) uris.add(clip.getItemAt(i).getUri()); }
        else if (data.getData() != null) uris.add(data.getData());
        if (!uris.isEmpty()) importAll(uris);
    }

    private void importAll(List<Uri> uris) {
        if (importing) return;
        importing = true; importButton.setEnabled(false); progress.setVisibility(View.VISIBLE);
        run(() -> {
            List<String> failed = new ArrayList<>(); List<Conflict> conflicts = new ArrayList<>(); Set<String> added = new HashSet<>(); int[] done = new int[2]; // .lua, .txt
            File folder = null;
            try { folder = ScriptStore.folder(this); ScriptStore.removeTemps(folder); } catch (IOException ignored) { }
            if (folder == null) { ui(() -> { importing = false; reload(true); }); return; }
            for (int i = 0; i < uris.size(); i++) {
                int number = i + 1; ui(() -> { say(getString(R.string.scripts_importing, number, uris.size()), UiTheme.MUTED); progress.setVisibility(View.VISIBLE); });
                String name = "?"; File temp = null;
                try {
                    String raw = displayName(uris.get(i)); name = raw; name = ScriptStore.safeName(raw);
                    int kind = ScriptStore.isLua(name) ? 0 : 1;
                    if (kind == 1 && !ScriptStore.isTxt(name)) { failed.add(getString(R.string.scripts_reason, name, getString(R.string.scripts_reason_not_lua))); continue; }
                    temp = ScriptStore.temp(folder);
                    try (InputStream input = getContentResolver().openInputStream(uris.get(i))) {
                        if (input == null) throw new IOException("no stream");
                        ScriptStore.copy(input, temp, ScriptStore.MAX_IMPORT);
                    }
                    File target = new File(folder, name);
                    if (target.exists() && ScriptStore.same(target, temp)) { done[kind]++; }
                    // Two files of the same selection are both new: number the second.
                    else if (added.contains(name.toLowerCase(Locale.ROOT))) { ScriptStore.move(temp, ScriptStore.freeName(folder, name)); done[kind]++; }
                    else if (target.exists() || named(conflicts, name)) { conflicts.add(new Conflict(temp, name)); temp = null; }
                    else { ScriptStore.move(temp, target); added.add(name.toLowerCase(Locale.ROOT)); done[kind]++; }
                } catch (Exception error) {
                    failed.add(getString(R.string.scripts_reason, name, getString(reason(error))));
                } finally { //noinspection ResultOfMethodCallIgnored
                    if (temp != null) temp.delete(); }
            }
            main.post(() -> {
                if (isDestroyed()) { discard(conflicts); return; }
                if (conflicts.isEmpty()) finishImport(done, failed); else { pending = conflicts; askConflicts(conflicts, done, failed); }
            });
        });
    }

    private static boolean named(List<Conflict> conflicts, String name) { for (Conflict conflict : conflicts) if (conflict.name.equalsIgnoreCase(name)) return true; return false; }
    private static void discard(List<Conflict> conflicts) { //noinspection ResultOfMethodCallIgnored
        for (Conflict conflict : conflicts) conflict.temp.delete(); }

    private void askConflicts(List<Conflict> conflicts, int[] done, List<String> failed) {
        progress.setVisibility(View.GONE); say("", 0);
        StringBuilder names = new StringBuilder(); int shown = Math.min(5, conflicts.size());
        for (int i = 0; i < shown; i++) { if (i > 0) names.append('\n'); names.append(conflicts.get(i).name); }
        if (conflicts.size() > shown) names.append('\n').append(getResources().getQuantityString(R.plurals.scripts_conflict_more, conflicts.size() - shown, conflicts.size() - shown));
        AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle(getResources().getQuantityString(R.plurals.scripts_conflict_title, conflicts.size(), conflicts.size()))
            .setMessage(getString(R.string.scripts_conflict_message, names))
            .setPositiveButton(R.string.scripts_keep_both, (d, w) -> resolve(conflicts, false, done, failed))
            .setNeutralButton(R.string.scripts_replace, (d, w) -> resolve(conflicts, true, done, failed))
            .setNegativeButton(R.string.scripts_skip, (d, w) -> skip(conflicts, done, failed))
            .setOnCancelListener(d -> skip(conflicts, done, failed)).create();
        dialog.show(); UiTheme.dialog(dialog); dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(UiTheme.DANGER);
    }
    private void skip(List<Conflict> conflicts, int[] done, List<String> failed) { pending = null; run(() -> discard(conflicts)); finishImport(done, failed); }
    private void resolve(List<Conflict> conflicts, boolean replace, int[] done, List<String> failed) {
        pending = null;
        run(() -> {
            Set<String> replaced = new HashSet<>();
            for (Conflict conflict : conflicts) {
                try {
                    File target = new File(conflict.temp.getParentFile(), conflict.name);
                    if (!replace || !replaced.add(conflict.name.toLowerCase(Locale.ROOT))) target = ScriptStore.freeName(conflict.temp.getParentFile(), conflict.name);
                    ScriptStore.move(conflict.temp, target); ScriptStore.removeDraft(getFilesDir(), target.getName()); done[ScriptStore.isLua(conflict.name) ? 0 : 1]++;
                } catch (IOException error) { failed.add(getString(R.string.scripts_reason, conflict.name, getString(reason(error)))); }
            }
            discard(conflicts); ui(() -> finishImport(done, failed));
        });
    }

    private void finishImport(int[] done, List<String> failed) {
        importing = false; importButton.setEnabled(true);
        int total = done[0] + done[1];
        say(total == 0 ? "" : getResources().getQuantityString(R.plurals.scripts_imported, total, total)
            + (done[0] > 0 && done[1] > 0 ? " " + getString(R.string.scripts_imported_split, done[0], done[1]) : ""), UiTheme.SUCCESS);
        if (total > 0 && done[txt ? 1 : 0] == 0) select(!txt); // nothing arrived in this tab: show where it went
        for (String line : failed) { TextView view = text(failures, line, 14, UiTheme.DANGER, false, 8); view.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE); }
        reload(false);
    }

    private String displayName(Uri uri) {
        try (Cursor cursor = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst() && cursor.getString(0) != null) return cursor.getString(0);
        } catch (RuntimeException ignored) { }
        return uri.getLastPathSegment();
    }
    private static int reason(Throwable error) {
        if (error instanceof ScriptStore.TooBig) return R.string.scripts_reason_too_big;
        for (Throwable cause = error; cause != null; cause = cause.getCause())
            if (cause instanceof ErrnoException && (((ErrnoException) cause).errno == OsConstants.ENOSPC || ((ErrnoException) cause).errno == OsConstants.EDQUOT)) return R.string.scripts_reason_space;
        return R.string.scripts_reason_read;
    }

    private void say(String message, int color) {
        progress.setVisibility(View.GONE); failures.removeAllViews();
        status.setText(message); if (!message.isEmpty()) status.setTextColor(color); status.setVisibility(message.isEmpty() ? View.GONE : View.VISIBLE);
        ((View) status.getParent()).setVisibility(message.isEmpty() ? View.GONE : View.VISIBLE);
    }
    private void run(Runnable action) { if (!worker.isShutdown()) worker.execute(action); }
    private void ui(Runnable action) { main.post(() -> { if (!isDestroyed()) action.run(); }); }
    private LinearLayout card(LinearLayout parent, int top, int bottom) {
        LinearLayout card = new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setBackground(UiTheme.shape(this, UiTheme.SURFACE, 18, false));
        LinearLayout.LayoutParams layout = layout(-1, top); layout.bottomMargin = dp(bottom); parent.addView(card, layout); return card;
    }
    private TextView text(LinearLayout parent, String value, int size, int color, boolean strong, int top) {
        TextView view = new TextView(this); view.setText(value); UiTheme.text(view, size, color, strong); parent.addView(view, layout(-1, top)); return view;
    }
    private LinearLayout.LayoutParams layout(int width, int top) { LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(width, -2); layout.topMargin = dp(top); return layout; }
    private int dp(int value) { return UiTheme.dp(this, value); }
}
