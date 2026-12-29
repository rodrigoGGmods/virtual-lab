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

/** -e step scripts: the editor on a real screen. Uses its own files and removes them. Screenshots go to files/script-checks. */
final class ScriptChecks {
    private static final String NAME = "vgg-editor-check.lua", BIG = "vgg-editor-big.lua";
    private final Instrumentation runner; private final StringBuilder output = new StringBuilder(); private int failures;
    ScriptChecks(Instrumentation runner) { this.runner = runner; }

    void run() {
        File folder = null; File files = runner.getTargetContext().getFilesDir();
        try {
            folder = ScriptStore.folder(runner.getTargetContext());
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
            if (folder != null) for (String name : new String[]{NAME, BIG}) { new File(folder, name).delete(); ScriptStore.removeDraft(files, name); }
        }
        Bundle result = new Bundle();
        result.putString(Instrumentation.REPORT_KEY_STREAMRESULT, "\nscripts: " + (failures == 0 ? "PASSED" : "FAILED") + "\n" + output);
        runner.finish(failures == 0 ? -1 : 1, result);
    }

    private ScriptEditorActivity open(String name) throws Exception {
        ScriptEditorActivity activity = (ScriptEditorActivity) runner.startActivitySync(new Intent(runner.getTargetContext(), ScriptEditorActivity.class)
            .putExtra(ScriptEditorActivity.NAME, name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        long begin = System.nanoTime();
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
