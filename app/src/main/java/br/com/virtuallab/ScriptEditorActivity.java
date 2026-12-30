package br.com.virtuallab;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.*;
import android.text.TextUtils;
import android.view.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.io.*;
import java.util.concurrent.*;

/** Reads and edits one file of the Scripts folder: Lua with colors, anything else as plain text. Layout and copy follow DESIGN.md "Scripts, editor .lua e um aviso por vez". */
public final class ScriptEditorActivity extends Activity {
    static final String NAME = "name", REASON = "reason";
    private static final String RELOADED = "reloaded";
    static final int FAILED = RESULT_FIRST_USER, REASON_BINARY = 1, REASON_LARGE = 2;
    private static final int EXPORT = 1;

    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private String name;
    private File file;
    private ScriptStore.Document document;
    /** Text now on disk. */
    private String saved = "";
    private boolean lua, started, dirty, saving, savedNow, hinted, changing;
    /** Asked for while a save was running. */
    private Runnable queued;
    private LinearLayout root, bars, names, tools, band;
    private HorizontalScrollView toolStrip;
    private Button back, action, undo, redo, wrap, export;
    private TextView title, state, bandText;
    private CodeEditor code;

    @Override protected void onCreate(Bundle restored) {
        super.onCreate(restored);
        name = getIntent().getStringExtra(NAME);
        try {
            if (!ScriptStore.isPlain(name)) throw new IOException("name");
            lua = ScriptStore.isLua(name);
            file = new File(ScriptStore.folder(this), name);
        } catch (IOException error) { fail(0); return; }
        root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); UiTheme.screen(this, root);
        bars = new LinearLayout(this); bars.setOrientation(LinearLayout.VERTICAL); root.addView(bars);
        back = button(R.string.back, UiTheme.QUIET, v -> leave());
        action = button(R.string.editor_edit, UiTheme.SECONDARY, v -> { if (code.editing()) save(null); else edit(true); }); action.setEnabled(false);
        names = new LinearLayout(this); names.setOrientation(LinearLayout.VERTICAL);
        title = new TextView(this); UiTheme.text(title, 16, UiTheme.TEXT, true); title.setText(name); title.setContentDescription(name); title.setEllipsize(TextUtils.TruncateAt.MIDDLE);
        title.setFocusable(true); names.addView(title);
        state = new TextView(this); UiTheme.text(state, 13, UiTheme.MUTED, false); state.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        LinearLayout.LayoutParams stateLayout = new LinearLayout.LayoutParams(-1, -2); stateLayout.topMargin = dp(2); names.addView(state, stateLayout);
        tools = new LinearLayout(this); tools.setPadding(dp(4), 0, dp(4), 0);
        undo = tool(R.string.editor_undo, v -> code.undo()); redo = tool(R.string.editor_redo, v -> code.redo());
        wrap = tool(R.string.editor_wrap, v -> setWrap(!wrap.isSelected(), true)); export = tool(R.string.editor_export, v -> export());
        wrap.setTextColor(new android.content.res.ColorStateList(new int[][]{{android.R.attr.state_selected}, {}}, new int[]{UiTheme.ACCENT, UiTheme.TEXT}));
        export.setContentDescription(getString(R.string.editor_export_desc)); export.setEnabled(false);
        toolStrip = new HorizontalScrollView(this); toolStrip.setHorizontalScrollBarEnabled(false); toolStrip.addView(tools);
        band = new LinearLayout(this); band.setGravity(Gravity.CENTER_VERTICAL); band.setBackgroundColor(UiTheme.SURFACE); band.setPadding(dp(12), dp(4), dp(4), dp(4)); band.setVisibility(View.GONE);
        bandText = new TextView(this); UiTheme.text(bandText, 14, UiTheme.MUTED, false); bandText.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        band.addView(bandText, new LinearLayout.LayoutParams(0, -2, 1));
        band.addView(button(R.string.close, UiTheme.QUIET, v -> band.setVisibility(View.GONE))); root.addView(band);
        code = new CodeEditor(this, lua); code.setContentDescription(getString(lua ? R.string.editor_code_desc : R.string.editor_text_desc, name)); code.setVisibility(View.INVISIBLE);
        code.setListener(new CodeEditor.Listener() {
            @Override public void onTextEdited() { if (!changing) edited(); }
            @Override public void onSaveShortcut() { save(null); }
        });
        root.addView(code, new LinearLayout.LayoutParams(-1, 0, 1));
        arrange(); setContentView(root);
        SharedPreferences prefs = getSharedPreferences("editor", 0);
        setWrap(prefs.getBoolean(lua ? "wrap" : "wrap_text", !lua || getResources().getConfiguration().fontScale > 1.25f), false);
        load();
    }

    @Override public void onConfigurationChanged(Configuration configuration) { super.onConfigurationChanged(configuration); if (bars != null) arrange(); }

    /** Portrait: bar and tools. Landscape: one line, leaving the height to the code. Large font: name on its own line. */
    private void arrange() {
        for (View view : new View[]{back, names, action, toolStrip}) if (view.getParent() != null) ((ViewGroup) view.getParent()).removeView(view);
        bars.removeAllViews();
        Configuration configuration = getResources().getConfiguration();
        boolean wide = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE, large = configuration.fontScale > 1.25f;
        title.setMaxLines(wide ? 1 : 2); toolStrip.setBackgroundColor(wide ? UiTheme.BACKGROUND : UiTheme.SURFACE);
        LinearLayout top = new LinearLayout(this); top.setGravity(Gravity.CENTER_VERTICAL); top.setMinimumHeight(dp(56)); top.setPadding(dp(8), wide ? 0 : dp(4), dp(8), wide ? 0 : dp(4)); bars.addView(top);
        top.addView(back, new LinearLayout.LayoutParams(-2, -2));
        if (large && !wide) {
            top.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
            LinearLayout.LayoutParams own = new LinearLayout.LayoutParams(-1, -2); own.setMargins(dp(16), 0, dp(16), dp(8)); bars.addView(names, own);
        } else { LinearLayout.LayoutParams side = new LinearLayout.LayoutParams(0, -2, 1); side.setMargins(dp(4), 0, dp(8), 0); top.addView(names, side); }
        if (wide) top.addView(toolStrip, new LinearLayout.LayoutParams(0, -2, 1.4f)); else bars.addView(toolStrip, new LinearLayout.LayoutParams(-1, -2));
        top.addView(action, new LinearLayout.LayoutParams(-2, -2));
    }

    private void load() {
        File drafts = getFilesDir();
        worker.execute(() -> {
            try {
                byte[] data = ScriptStore.read(file);
                if (ScriptStore.binary(data, data.length)) { ui(() -> fail(REASON_BINARY)); return; }
                ScriptStore.Document opened = ScriptStore.decode(data); ScriptStore.Draft draft = opened.utf8 ? ScriptStore.draft(drafts, name) : null;
                ui(() -> show(opened, draft));
            } catch (ScriptStore.TooBig big) { ui(() -> fail(REASON_LARGE)); } catch (IOException error) { ui(() -> fail(0)); }
        });
    }

    private void show(ScriptStore.Document opened, ScriptStore.Draft draft) {
        document = opened; saved = opened.text;
        boolean recovered = draft != null && !draft.text.equals(opened.text);
        changing = true; code.load(recovered ? draft.text : opened.text); changing = false;
        code.setVisibility(View.VISIBLE); action.setEnabled(true);
        if (recovered) {
            document.digest = draft.baseDigest; // changed meanwhile? saving then asks first
            dirty = true; edit(false); message(R.string.editor_recovered, UiTheme.WARNING);
        } else if (!opened.utf8) { action.setVisibility(View.GONE); message(R.string.editor_encoding, UiTheme.WARNING); }
        else if (getIntent().getBooleanExtra(RELOADED, false)) message(R.string.editor_reloaded, UiTheme.MUTED);
        getIntent().removeExtra(RELOADED);
        render();
        title.post(() -> title.sendAccessibilityEvent(android.view.accessibility.AccessibilityEvent.TYPE_VIEW_FOCUSED));
    }

    private void edit(boolean keyboard) {
        code.startEditing(); UiTheme.button(action, UiTheme.PRIMARY); render(); code.requestFocus();
        if (keyboard) code.post(() -> ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(code, 0));
    }
    private void edited() { savedNow = false; dirty = !code.content().equals(saved); render(); }

    private void render() {
        boolean editing = code.editing();
        action.setText(editing ? R.string.editor_save : R.string.editor_edit); action.setEnabled(document != null && (!editing || dirty && !saving));
        undo.setVisibility(editing ? View.VISIBLE : View.GONE); redo.setVisibility(editing ? View.VISIBLE : View.GONE);
        undo.setEnabled(code.canUndo()); redo.setEnabled(code.canRedo()); export.setEnabled(document != null && !dirty && !saving);
        int text = R.string.editor_reading, color = UiTheme.MUTED;
        if (saving) text = R.string.editor_saving;
        else if (dirty) { text = R.string.editor_unsaved; color = UiTheme.WARNING; }
        else if (savedNow) { text = R.string.editor_saved; color = UiTheme.SUCCESS; }
        else if (editing) text = R.string.editor_editing;
        String shown = getString(text); if (document != null && code.colorsOff()) shown += " · " + getString(R.string.editor_no_highlight);
        if (!shown.contentEquals(state.getText())) state.setText(shown);
        state.setTextColor(color);
    }

    private void setWrap(boolean on, boolean remember) {
        wrap.setSelected(on); code.setWrap(on);
        if (remember) getSharedPreferences("editor", 0).edit().putBoolean(lua ? "wrap" : "wrap_text", on).apply();
    }

    private void save(Runnable then) { save(then, false); }
    private void save(Runnable then, boolean replace) {
        if (saving && then != null) { queued = then; return; }
        if (document == null || saving || !dirty) return;
        saving = true; render(); String text = code.content(); ScriptStore.Document base = document;
        worker.execute(() -> {
            try {
                byte[] data = ScriptStore.encode(text, base.crlf, base.bom);
                if (data.length > ScriptStore.MAX_EDIT) { ui(() -> { stopped(); message(R.string.editor_too_large, UiTheme.DANGER); }); return; }
                // When replacing, what is there no longer matters: it may even be too large to read.
                if (!replace && !onDisk().equals(base.digest)) { ui(() -> { stopped(); askReplace(then); }); return; }
                ScriptStore.write(file, data); ScriptStore.removeDraft(getFilesDir(), name);
                String digest = ScriptStore.digest(data);
                ui(() -> { saving = false; base.digest = digest; saved = text; dirty = !code.content().equals(saved); savedNow = !dirty;
                    if (band.getVisibility() == View.VISIBLE) band.setVisibility(View.GONE);
                    if (!hinted) { hinted = true; message(lua ? R.string.editor_saved_hint : R.string.editor_saved_hint_text, UiTheme.MUTED); }
                    Runnable next = queued != null ? queued : then; queued = null; render();
                    if (next != null) { if (dirty) save(next); else next.run(); } });
            } catch (IOException error) { ui(() -> { stopped(); message(R.string.editor_save_failed, UiTheme.DANGER); }); }
        });
    }
    private void stopped() { saving = false; queued = null; render(); }
    /** What the file is now: "" when it is gone, never equal to what was opened when it is too large. */
    private String onDisk() throws IOException {
        if (!file.isFile()) return "";
        try { return ScriptStore.digest(ScriptStore.read(file)); } catch (ScriptStore.TooBig big) { return "large"; }
    }
    private void askReplace(Runnable then) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this).setTitle(R.string.editor_changed_title).setMessage(R.string.editor_changed_message)
            .setPositiveButton(R.string.scripts_replace, (d, w) -> save(then, true)).setNegativeButton(R.string.cancel, null);
        if (file.isFile()) builder.setNeutralButton(R.string.editor_open_new, (d, w) -> { dirty = false; ScriptStore.removeDraft(getFilesDir(), name); reload(); });
        AlertDialog dialog = builder.create();
        dialog.show(); UiTheme.dialog(dialog); dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(UiTheme.DANGER);
    }
    /** A new screen, not a new text in this one: undo steps of the old text do not fit the new one. */
    private void reload() { getIntent().putExtra(RELOADED, true); recreate(); }

    /** Back from GameGuardian: a script may have saved the file again. With changes pending, saving asks. */
    @Override protected void onStart() {
        super.onStart();
        if (!started) { started = true; return; }
        if (document == null || dirty || saving) return;
        ScriptStore.Document shown = document; String digest = shown.digest;
        worker.execute(() -> {
            try { if (onDisk().equals(digest)) return; } catch (IOException error) { return; }
            ui(() -> { if (!dirty && !saving && !isFinishing() && document == shown && digest.equals(shown.digest)) reload(); });
        });
    }

    private void export() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/octet-stream").putExtra(Intent.EXTRA_TITLE, name);
        try { startActivityForResult(intent, EXPORT); } catch (ActivityNotFoundException error) { message(R.string.file_picker_unavailable, UiTheme.DANGER); }
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != EXPORT || result != RESULT_OK || data == null || data.getData() == null || file == null) return;
        Uri target = data.getData();
        worker.execute(() -> {
            try {
                ScriptStore.export(getContentResolver(), file, target); ui(() -> message(R.string.editor_exported, UiTheme.SUCCESS));
            } catch (IOException | RuntimeException error) { ui(() -> message(R.string.editor_export_failed, UiTheme.DANGER)); }
        });
    }

    @Override public void onBackPressed() { leave(); }
    private void leave() {
        if (!dirty) { finish(); return; }
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(R.string.editor_exit_title).setMessage(getString(R.string.editor_exit_message, name))
            .setPositiveButton(R.string.editor_save, (d, w) -> save(this::finish))
            .setNeutralButton(R.string.editor_discard, (d, w) -> { dirty = false; ScriptStore.removeDraft(getFilesDir(), name); finish(); })
            .setNegativeButton(R.string.editor_keep, null).create();
        dialog.show(); UiTheme.dialog(dialog); dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setTextColor(UiTheme.DANGER);
    }
    /** Android may close the app from here on: keep the changes apart from the real file. */
    @Override protected void onStop() {
        super.onStop();
        if (document == null || isFinishing()) return;
        if (!dirty) { ScriptStore.removeDraft(getFilesDir(), name); return; }
        try { ScriptStore.saveDraft(getFilesDir(), name, code.content(), document.digest); } catch (IOException ignored) { }
    }
    @Override protected void onDestroy() { if (code != null) code.close(); worker.shutdown(); super.onDestroy(); }

    private void fail(int reason) { setResult(FAILED, new Intent().putExtra(NAME, name).putExtra(REASON, reason)); finish(); }
    private void message(int text, int color) { bandText.setText(text); bandText.setTextColor(color); band.setVisibility(View.VISIBLE); }
    private void ui(Runnable action) { main.post(() -> { if (!isDestroyed()) action.run(); }); }
    private Button button(int text, int kind, View.OnClickListener click) { Button button = new Button(this); button.setText(text); UiTheme.button(button, kind); button.setOnClickListener(click); return button; }
    private Button tool(int text, View.OnClickListener click) {
        Button button = button(text, UiTheme.QUIET, click); button.setTextSize(14); button.setSingleLine(true);
        // The shared disabled style is a filled box, which in this strip would stand out more than the enabled tools.
        button.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x1FFFFFFF), null, UiTheme.shape(this, UiTheme.TEXT, 13, false)));
        button.setTextColor(new android.content.res.ColorStateList(new int[][]{{-android.R.attr.state_enabled}, {}}, new int[]{UiTheme.LINE, UiTheme.TEXT})); tools.addView(button, new LinearLayout.LayoutParams(-2, -2)); return button;
    }
    private int dp(int value) { return UiTheme.dp(this, value); }
}
