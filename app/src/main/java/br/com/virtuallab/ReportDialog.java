package br.com.virtuallab;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Parcelable;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Preview before sending an error report (DESIGN.md "Nome Virtual GG e relatório de erro", point 4).
 * Shows the whole report; only the user's e-mail app sends it, when the user taps Send there.
 */
final class ReportDialog {
    private ReportDialog() { }

    /**
     * @param report      built by {@link ErrorReport#build}, with the user-note placeholder
     * @param onEmailOpen runs when the e-mail app was opened (the app cannot know if the mail was sent)
     */
    static void show(Activity activity, int title, ErrorReport.Type type, String error, String report, Runnable onEmailOpen) {
        int pad = UiTheme.dp(activity, 24);
        LinearLayout content = new LinearLayout(activity); content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(pad, UiTheme.dp(activity, 8), pad, UiTheme.dp(activity, 8));
        // Keeps the note field from taking focus (and opening the keyboard) when the dialog appears.
        content.setFocusable(true); content.setFocusableInTouchMode(true);

        add(content, text(activity, activity.getString(R.string.report_intro), 14, UiTheme.MUTED, false), 0);
        TextView to = text(activity, activity.getString(R.string.report_to, ErrorReport.DEVELOPER_EMAIL), 13, UiTheme.MUTED, false);
        to.setTextIsSelectable(true); add(content, to, 8);

        TextView noteLabel = text(activity, activity.getString(R.string.report_note_label), 14, UiTheme.TEXT, true);
        if (Build.VERSION.SDK_INT >= 28) noteLabel.setAccessibilityHeading(false);
        add(content, noteLabel, 16);
        EditText note = new EditText(activity);
        note.setId(View.generateViewId()); noteLabel.setLabelFor(note.getId());
        UiTheme.text(note, 16, UiTheme.TEXT, false);
        note.setHint(R.string.report_note_hint); note.setHintTextColor(UiTheme.MUTED);
        note.setBackground(UiTheme.shape(activity, UiTheme.SURFACE_RAISED, 13, true));
        int inner = UiTheme.dp(activity, 12); note.setPadding(inner, inner, inner, inner);
        note.setMinLines(3); note.setGravity(Gravity.TOP | Gravity.START);
        note.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
            | InputType.TYPE_TEXT_FLAG_AUTO_CORRECT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        note.setFilters(new InputFilter[]{new InputFilter.LengthFilter(1000)});
        add(content, note, 6);

        add(content, text(activity, activity.getString(R.string.report_privacy), 13, UiTheme.MUTED, false), 12);
        add(content, text(activity, activity.getString(R.string.report_content), 14, UiTheme.TEXT, true), 16);
        TextView body = text(activity, ErrorReport.withNote(report, null), 13, UiTheme.MUTED, false);
        body.setTypeface(Typeface.MONOSPACE); body.setTextIsSelectable(true);
        body.setBackground(UiTheme.shape(activity, UiTheme.SURFACE_RAISED, 13, false));
        body.setPadding(inner, inner, inner, inner);
        add(content, body, 6);

        ScrollView scroll = new ScrollView(activity); scroll.addView(content);
        AlertDialog dialog = new AlertDialog.Builder(activity)
            .setTitle(title)
            .setView(scroll)
            .setPositiveButton(R.string.report_send, (d, w) -> send(activity, type, error, ErrorReport.withNote(report, note.getText().toString()),
                note.getText().toString(), onEmailOpen))
            .setNegativeButton(R.string.cancel, null)
            .create();
        dialog.setCanceledOnTouchOutside(true);
        if (dialog.getWindow() != null) dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
            | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        dialog.show(); UiTheme.dialog(dialog);
        content.requestFocus();
    }

    private static void send(Activity activity, ErrorReport.Type type, String error, String report, String note, Runnable onEmailOpen) {
        Uri attachment = null;
        try { attachment = ErrorReport.save(activity, report); }
        catch (Exception ignored) { /* the whole report goes in the body instead */ }
        String subject = ErrorReport.subject(activity, type);
        String firstLine = firstErrorLine(type, error);
        List<Intent> targets = emailTargets(activity, ErrorReport.emailIntent(subject,
            ErrorReport.body(note, firstLine, attachment == null ? report : null), attachment), attachment);
        try {
            Intent start;
            if (targets.size() == 1) start = targets.get(0);
            else if (!targets.isEmpty()) {
                start = Intent.createChooser(targets.get(0), activity.getString(R.string.report_chooser));
                start.putExtra(Intent.EXTRA_INITIAL_INTENTS, targets.subList(1, targets.size()).toArray(new Parcelable[0]));
            } else {
                // E-mail app without attachment support: plain mailto with the whole report in the body.
                start = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + ErrorReport.DEVELOPER_EMAIL))
                    .putExtra(Intent.EXTRA_SUBJECT, subject).putExtra(Intent.EXTRA_TEXT, ErrorReport.body(note, firstLine, report));
                if (activity.getPackageManager().resolveActivity(start, 0) == null) { noEmailApp(activity, report); return; }
            }
            activity.startActivity(start);
            if (onEmailOpen != null) onEmailOpen.run();
        } catch (ActivityNotFoundException | SecurityException e) {
            noEmailApp(activity, report);
        }
    }

    /**
     * One explicit SEND intent per e-mail app (apps that open mailto:). The system chooser ignores a
     * mailto selector on recent Android, so the e-mail apps are found here and addressed directly.
     */
    private static List<Intent> emailTargets(Activity activity, Intent send, Uri attachment) {
        PackageManager pm = activity.getPackageManager();
        List<Intent> targets = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ResolveInfo mail : pm.queryIntentActivities(new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")), 0)) {
            String pkg = mail.activityInfo.packageName;
            if (!seen.add(pkg)) continue;
            Intent probe = new Intent(send).setPackage(pkg);
            ResolveInfo chosen = null;
            for (ResolveInfo candidate : pm.queryIntentActivities(probe, 0)) {
                if (candidate.activityInfo.name.equals(mail.activityInfo.name)) { chosen = candidate; break; }
                if (chosen == null) chosen = candidate;
            }
            if (chosen == null) continue;
            if (attachment != null) activity.grantUriPermission(pkg, attachment, Intent.FLAG_GRANT_READ_URI_PERMISSION);
            targets.add(new Intent(probe).setPackage(null).setComponent(new ComponentName(pkg, chosen.activityInfo.name)));
        }
        return targets;
    }

    /** For a crash the "error" is the recorded block; its exception line is the meaningful first line. */
    private static String firstErrorLine(ErrorReport.Type type, String error) {
        if (type != ErrorReport.Type.CRASH || error == null) return error;
        String[] parts = error.split("\n\n", 2);
        return parts.length == 2 ? parts[1] : error;
    }

    private static void noEmailApp(Activity activity, String report) {
        int pad = UiTheme.dp(activity, 24);
        LinearLayout content = new LinearLayout(activity); content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(pad, UiTheme.dp(activity, 8), pad, UiTheme.dp(activity, 8));
        add(content, text(activity, activity.getString(R.string.no_email_message), 16, UiTheme.MUTED, false), 0);
        TextView address = text(activity, ErrorReport.DEVELOPER_EMAIL, 16, UiTheme.TEXT, false);
        address.setTextIsSelectable(true); add(content, address, 12);
        ScrollView scroll = new ScrollView(activity); scroll.addView(content);
        AlertDialog dialog = new AlertDialog.Builder(activity)
            .setTitle(R.string.no_email_title)
            .setView(scroll)
            .setPositiveButton(R.string.copy_report, null)
            .setNegativeButton(R.string.close, null)
            .create();
        dialog.show(); UiTheme.dialog(dialog);
        // Copying keeps the dialog open, so the address stays on screen.
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            ClipboardManager clipboard = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard == null) return;
            clipboard.setPrimaryClip(ClipData.newPlainText("Virtual GG report", report));
            if (Build.VERSION.SDK_INT < 33) Toast.makeText(activity, R.string.report_copied, Toast.LENGTH_SHORT).show();
        });
    }

    private static TextView text(Context context, String value, int size, int color, boolean strong) {
        TextView view = new TextView(context); view.setText(value); UiTheme.text(view, size, color, strong); return view;
    }

    private static void add(LinearLayout parent, View child, int topDp) {
        LinearLayout.LayoutParams layout = new LinearLayout.LayoutParams(-1, -2);
        layout.topMargin = UiTheme.dp(parent.getContext(), topDp);
        parent.addView(child, layout);
    }
}
