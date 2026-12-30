package br.com.virtuallab;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

/** -e step scripts: the Lua editor on a real screen; -e step files: text files and the two tabs. Uses its own files and removes them. Screenshots go to files/script-checks. */
final class ScriptChecks {
    private static final String NAME = "vgg-editor-check.lua", BIG = "vgg-editor-big.lua", TEXT = "vgg-editor-check.txt", LONG = "vgg-um-nome-de-script-comprido-demais-para-caber-no-campo-do-gameguardian-102.lua";
    private final Instrumentation runner; private final StringBuilder output = new StringBuilder(); private int failures; private final String step;
    ScriptChecks(Instrumentation runner, String step) { this.runner = runner; this.step = step; }

    void run() {
        File folder = null; File files = runner.getTargetContext().getFilesDir();
        try {
            folder = ScriptStore.folder(runner.getTargetContext());
            if (step.equals("files")) { text(folder, files); tabs(folder); return; }
            File file = new File(folder, NAME), big = new File(folder, BIG);
            String start = "local a = 1\r\nif a then\r\n    gg.toast(\"oi\")\r\nend\r\n";
            ScriptStore.write(file, start.getBytes(StandardCharsets.UTF_8)); ScriptStore.removeDraft(files, NAME);

            ScriptEditorActivity editor = open(NAME); CodeEditor code = code(editor);
            expect(!code.onCheckIsTextEditor() && button(editor, R.string.editor_edit) != null, "opens read-only");
            shot(editor, "read");
            click(editor, R.string.editor_edit);
            int line = code.content().indexOf("(\"oi\")") + 6;
            main(() -> { code.setSelection(line); code.getText().insert(line, "\n"); });
            expect(code.content().contains("(\"oi\")\n    \nend"), "Enter repeats the indentation");
            main(() -> code.getText().insert(code.getSelectionStart(), "gg.sleep(5)"));
            String typed = code.content();
            click(editor, R.string.editor_undo); expect(!code.content().equals(typed), "undo"); click(editor, R.string.editor_redo); expect(code.content().equals(typed), "redo");
            expect(read(file).equals(start), "nothing written before Save"); shot(editor, "edit");

            main(() -> runner.callActivityOnPause(editor)); main(() -> runner.callActivityOnStop(editor));
            expect(ScriptStore.draft(files, NAME) != null, "unsaved changes kept when the app leaves the screen");
            main(editor::finish); Thread.sleep(3000);
            // finish() with changes pending does not touch the draft: same as the process being closed by Android.
            ScriptEditorActivity again = open(NAME); CodeEditor code2 = code(again);
            expect(code2.content().equals(typed) && button(again, R.string.editor_save).isEnabled(), "changes recovered"); shot(again, "recovered");
            click(again, R.string.editor_save); Thread.sleep(2500);
            expect(read(file).equals(typed.replace("\n", "\r\n")), "saved, line endings kept"); expect(ScriptStore.draft(files, NAME) == null, "draft removed after saving");

            main(() -> code2.getText().insert(0, "x"));
            ScriptStore.write(file, "outro".getBytes()); click(again, R.string.editor_save); Thread.sleep(2500);
            expect(read(file).equals("outro"), "a file changed outside is not overwritten without asking");
            main(again::finish); ScriptStore.removeDraft(files, NAME); Thread.sleep(1500);

            StringBuilder text = new StringBuilder(); for (int i = 0; text.length() < 250_000; i++) text.append("local v").append(i).append(" = gg.getValues({{address = ").append(i).append(", flags = gg.TYPE_DWORD}})\n");
            ScriptStore.write(big, text.toString().getBytes());
            ScriptEditorActivity large = open(BIG); CodeEditor code3 = code(large);
            expect(code3.content().contentEquals(text), "250 KB opens"); click(large, R.string.editor_edit);
            long[] time = new long[1]; main(() -> { long now = System.nanoTime(); for (int i = 0; i < 10; i++) code3.getText().insert(120_000, "x"); time[0] = (System.nanoTime() - now) / 10_000_000; });
            note("one key in 250 KB: " + time[0] + " ms on this device");
            long plain = System.nanoTime(); main(() -> { android.widget.EditText bare = new android.widget.EditText(large); bare.setHorizontallyScrolling(true); bare.setText(text); bare.measure(View.MeasureSpec.makeMeasureSpec(720, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(1200, View.MeasureSpec.EXACTLY)); });
            note("Android's own text field with the same file: " + (System.nanoTime() - plain) / 1_000_000 + " ms");
            main(() -> { code3.setSelection(125_000); code3.bringPointIntoView(125_000); }); Thread.sleep(3000); shot(large, "big");
            click(large, R.string.editor_wrap); Thread.sleep(3000); shot(large, "wrap"); click(large, R.string.editor_wrap);
            main(() -> large.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE)); Thread.sleep(6000);
            expect(code(large) == code3 && code3.canUndo(), "turning the phone keeps text and undo"); shot(large, "landscape");
            main(large::finish);
        } catch (Throwable error) { failures++; note("FAILED " + ErrorReport.stack(error)); }
        finally {
            //noinspection ResultOfMethodCallIgnored
            if (folder != null) for (String name : new String[]{NAME, BIG, TEXT, LONG, "vgg-renamed.txt", "vgg-other.json"}) { new File(folder, name).delete(); ScriptStore.removeDraft(files, name); }
            Bundle result = new Bundle();
            result.putString(Instrumentation.REPORT_KEY_STREAMRESULT, "\n" + step + ": " + (failures == 0 ? "PASSED" : "FAILED") + "\n" + output);
            runner.finish(failures == 0 ? -1 : 1, result);
        }
    }

    /** What a script saved for itself: plain text, and never an old version on screen. */
    private void text(File folder, File files) throws Exception {
        File file = new File(folder, TEXT); ScriptStore.write(file, "  valor = 1\r\nlocal end\r\n".getBytes()); ScriptStore.removeDraft(files, TEXT);
        ScriptEditorActivity editor = open(TEXT); CodeEditor code = code(editor);
        expect(!code.colorsOff() && code.getText().getSpans(0, code.length(), android.text.style.CharacterStyle.class).length == 0, "a .txt has no Lua colors and no warning about it");
        click(editor, R.string.editor_edit); main(() -> { code.setSelection(11); code.getText().insert(11, "\n"); });
        expect(code.content().startsWith("  valor = 1\n\nlocal"), "Enter adds no spaces to a .txt");
        click(editor, R.string.editor_save); Thread.sleep(2500); expect(read(file).equals("  valor = 1\r\n\r\nlocal end\r\n"), ".txt saved, line endings kept"); shot(editor, "text");

        // A script saves the file again while another app is on screen.
        ScriptStore.write(file, "do script".getBytes()); ScriptEditorActivity fresh = again(editor, true);
        expect(fresh != editor && code(fresh).content().equals("do script"), "back in the editor, the new version is shown"); shot(fresh, "reloaded");
        // The same with changes pending: keep them, ask when saving, and let the file be too large to read by then.
        click(fresh, R.string.editor_edit); CodeEditor kept = code(fresh); main(() -> kept.getText().insert(0, "meu ")); ScriptStore.write(file, new byte[ScriptStore.MAX_EDIT + 10]);
        ScriptEditorActivity same = again(fresh, false); expect(same == fresh && kept.content().equals("meu do script"), "pending changes are kept");
        java.lang.reflect.Method save = ScriptEditorActivity.class.getDeclaredMethod("save", Runnable.class, boolean.class); save.setAccessible(true);
        main(() -> { try { save.invoke(fresh, null, true); } catch (Exception e) { throw new IllegalStateException(e); } }); Thread.sleep(2500);
        expect(read(file).equals("meu do script"), "Replace works over a file that grew too large");
        StringBuilder huge = new StringBuilder(); while (huge.length() <= ScriptStore.MAX_EDIT) huge.append("0123456789012345678901234567890123456789\n");
        main(() -> kept.getText().append(huge)); click(fresh, R.string.editor_save); Thread.sleep(3000);
        expect(read(file).equals("meu do script"), "a text over the limit is refused, the file stays"); shot(fresh, "too-large");
        main(() -> { runner.callActivityOnStop(fresh); fresh.finish(); }); Thread.sleep(1500); ScriptStore.removeDraft(files, TEXT);
    }
    /** Leaves the screen and comes back, as when going to GameGuardian. Returns the editor then on screen. */
    private ScriptEditorActivity again(ScriptEditorActivity editor, boolean another) throws Exception {
        Activity[] opened = new Activity[1]; android.app.Application app = (android.app.Application) runner.getTargetContext().getApplicationContext();
        android.app.Application.ActivityLifecycleCallbacks watch = new android.app.Application.ActivityLifecycleCallbacks() {
            @Override public void onActivityCreated(Activity activity, Bundle state) { }
            @Override public void onActivityStarted(Activity activity) { } @Override public void onActivityResumed(Activity activity) { if (activity instanceof ScriptEditorActivity && activity != editor) opened[0] = activity; } @Override public void onActivityPaused(Activity activity) { }
            @Override public void onActivityStopped(Activity activity) { } @Override public void onActivitySaveInstanceState(Activity activity, Bundle state) { } @Override public void onActivityDestroyed(Activity activity) { }
        };
        app.registerActivityLifecycleCallbacks(watch);
        main(() -> { runner.callActivityOnPause(editor); runner.callActivityOnStop(editor); }); Thread.sleep(500);
        main(() -> { runner.callActivityOnStart(editor); runner.callActivityOnResume(editor); });
        for (int i = 0; i < (another ? 300 : 60) && opened[0] == null; i++) Thread.sleep(100);
        app.unregisterActivityLifecycleCallbacks(watch); Activity next = opened[0];
        if (next == null) return editor;
        for (int i = 0; i < 100 && code(next).getVisibility() != View.VISIBLE; i++) Thread.sleep(100);
        Thread.sleep(500); return (ScriptEditorActivity) next;
    }

    private void tabs(File folder) throws Exception {
        ScriptStore.write(new File(folder, NAME), "gg.alert(1)".getBytes()); ScriptStore.write(new File(folder, LONG), "gg.alert(1)".getBytes()); ScriptStore.write(new File(folder, "vgg-other.json"), "{}".getBytes());
        ScriptsActivity screen = (ScriptsActivity) runner.startActivitySync(new Intent(runner.getTargetContext(), ScriptsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        View all = screen.getWindow().getDecorView();
        for (int i = 0; i < 200 && says(all, NAME) == null; i++) Thread.sleep(100);
        Thread.sleep(800);
        expect(says(all, NAME) != null && says(all, TEXT) == null, "Lua tab lists only .lua");
        TextView path = says(all, "/sd0/Scripts"); expect(path != null, "the card shows the path GameGuardian uses: " + (path == null ? "" : path.getText()));
        expect(says(all, screen.getString(R.string.scripts_name_long)) != null, "a name GameGuardian would cut is pointed out"); shot(screen, "tab-lua");
        Button txt = (Button) says(all, "Txt ("); main(txt::performClick); Thread.sleep(800);
        expect(txt.isSelected() && says(all, TEXT) != null && says(all, "vgg-other.json") != null && says(all, NAME) == null, "Txt tab lists the others"); shot(screen, "tab-txt");
        main(() -> screen.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE)); Thread.sleep(5000);
        expect(txt.isSelected() && txt.isShown() && says(all, TEXT) != null, "turning the phone keeps the tab"); shot(screen, "tab-landscape");
        main(screen::finish);
    }
    private static TextView says(View view, String text) {
        if (view instanceof TextView && ((TextView) view).getText().toString().contains(text)) return (TextView) view;
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) { TextView found = says(((ViewGroup) view).getChildAt(i), text); if (found != null) return found; }
        return null;
    }

    private ScriptEditorActivity open(String name) throws Exception {
        long started = System.nanoTime(); ScriptEditorActivity activity = (ScriptEditorActivity) runner.startActivitySync(new Intent(runner.getTargetContext(), ScriptEditorActivity.class)
            .putExtra(ScriptEditorActivity.NAME, name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        long begin = started;
        for (int i = 0; i < 400 && code(activity).getVisibility() != View.VISIBLE; i++) Thread.sleep(100);
        runner.waitForIdleSync(); note(name + " on screen in " + (System.nanoTime() - begin) / 1_000_000 + " ms on this device");
        Thread.sleep(1500); return activity;
    }
    private void main(Runnable action) { Throwable[] thrown = new Throwable[1];
        runner.runOnMainSync(() -> { try { action.run(); } catch (Throwable e) { thrown[0] = e; } });
        if (thrown[0] != null) throw new IllegalStateException(thrown[0]); }
    private void click(Activity activity, int text) { Button button = button(activity, text); if (button == null || !button.isEnabled()) throw new IllegalStateException("no button " + activity.getString(text)); main(button::performClick); }
    private static CodeEditor code(Activity activity) { return (CodeEditor) find(activity.getWindow().getDecorView(), null); }
    private static Button button(Activity activity, int text) { return (Button) find(activity.getWindow().getDecorView(), activity.getString(text)); }
    private static View find(View view, String text) {
        if (text == null ? view instanceof CodeEditor : view instanceof Button && text.contentEquals(((TextView) view).getText())) return view;
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) { View found = find(((ViewGroup) view).getChildAt(i), text); if (found != null) return found; }
        return null;
    }
    private void shot(Activity activity, String name) throws Exception {
        Bitmap[] image = new Bitmap[1];
        main(() -> { View view = activity.getWindow().getDecorView(); image[0] = Bitmap.createBitmap(view.getWidth(), view.getHeight(), Bitmap.Config.ARGB_8888); view.draw(new android.graphics.Canvas(image[0])); });
        File folder = new File(runner.getTargetContext().getFilesDir(), "script-checks");
        //noinspection ResultOfMethodCallIgnored
        folder.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(folder, name + ".png"))) { image[0].compress(Bitmap.CompressFormat.PNG, 100, out); }
    }
    private static String read(File file) throws Exception { return new String(ScriptStore.read(file), StandardCharsets.UTF_8); }
    private void expect(boolean ok, String what) { note((ok ? "ok   " : "FAIL ") + what); if (!ok) failures++; }
    private void note(String line) { output.append("  ").append(line).append('\n'); }
}
