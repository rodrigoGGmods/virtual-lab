package br.com.virtuallab;

import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.net.Uri;
import android.os.Build;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Error reports for the developer (DESIGN.md "Nome Virtual GG e relatório de erro").
 * Nothing is ever sent by itself: the report is built on request, shown in full to the user, and only
 * leaves the phone through the user's own e-mail app. The report text is fixed English.
 * Not collected: accounts, user e-mail, IMEI, serial, Android ID, phone number, location, files.
 */
final class ErrorReport {
    static final String DEVELOPER_EMAIL = "labslabs1299@gmail.com";
    static final String FILE_NAME = "virtual-gg-report.txt";
    private static final String AUTHORITY = "br.com.virtuallab.reports";
    private static final int LOG_LINES = 500;
    private static final int MAX_LOG_CHARS = 200_000;
    private static final long LAST_CRASH_DAYS_MS = 7L * 24 * 60 * 60 * 1000;

    enum Type {
        CRASH("crash", "crash report"), ACTION("action error", "error report"), USER("user report", "problem report");
        final String label, subject;
        Type(String label, String subject) { this.label = label; this.subject = subject; }
    }

    private ErrorReport() { }

    // ---- Crash capture (own processes only: main and ":black") ----

    private static File crashFile(Context context) { return new File(context.getFilesDir(), "reports/last-crash.txt"); }
    private static SharedPreferences prefs(Context context) { return context.getSharedPreferences("reports", 0); }

    /** Records an unexpected crash so the next launch can offer to send it, then chains to the previous handler. */
    static void installCrashHandler(Context context, String process) {
        Context app = context.getApplicationContext() != null ? context.getApplicationContext() : context;
        Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            try {
                File file = crashFile(app);
                //noinspection ResultOfMethodCallIgnored
                file.getParentFile().mkdirs();
                String text = "When: " + iso(System.currentTimeMillis()) + "\nProcess: " + process + "\nThread: " + thread.getName()
                    + "\nApp: " + UpdateChecker.installedVersion(app) + "\n\n" + stack(error);
                try (OutputStream out = new FileOutputStream(file)) { out.write(text.getBytes(StandardCharsets.UTF_8)); }
            } catch (Throwable ignored) { }
            if (previous != null) previous.uncaughtException(thread, error);
        });
    }

    /** Identifier (file time) of the latest crash, or 0. */
    private static long crashId(Context context) { File file = crashFile(context); return file.isFile() ? file.lastModified() : 0; }

    private static String crashText(Context context) {
        try { return new String(java.nio.file.Files.readAllBytes(crashFile(context).toPath()), StandardCharsets.UTF_8); }
        catch (Exception e) { return null; }
    }

    /** The latest crash if it was neither dismissed nor handed to an e-mail app, else null. */
    static String pendingCrash(Context context) {
        long id = crashId(context);
        if (id == 0 || prefs(context).getLong("handledCrash", 0) == id) return null;
        return crashText(context);
    }

    /** "Descartar" or the e-mail app opened: this crash never shows a card again. */
    static void markCrashHandled(Context context) { prefs(context).edit().putLong("handledCrash", crashId(context)).apply(); }

    /** Last crash for user reports, kept 7 days even when dismissed. */
    private static String recentCrash(Context context) {
        long id = crashId(context);
        if (id == 0) return null;
        if (System.currentTimeMillis() - id > LAST_CRASH_DAYS_MS) {
            //noinspection ResultOfMethodCallIgnored
            crashFile(context).delete();
            return null;
        }
        return crashText(context);
    }

    // ---- Report ----

    /** Builds the report (without the user note). Blocking: reads the log. Call from a worker thread. */
    static String build(Context context, Type type, String error) {
        StringBuilder out = new StringBuilder();
        out.append("Virtual GG report\n");
        out.append("Type: ").append(type.label).append('\n');
        out.append("When: ").append(iso(System.currentTimeMillis())).append('\n');
        String versionCode = "?";
        try { PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0); versionCode = String.valueOf(info.versionCode); }
        catch (Exception ignored) { }
        out.append("App: Virtual GG ").append(UpdateChecker.installedVersion(context)).append(" (").append(versionCode).append("), ")
            .append(context.getPackageName()).append('\n');
        out.append("Device: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n');
        out.append("Android: ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
        out.append("ABI: ").append(String.join(", ", Build.SUPPORTED_ABIS)).append("; process ")
            .append(android.os.Process.is64Bit() ? "64-bit" : "32-bit").append('\n');
        out.append("Language: ").append(Locale.getDefault().toLanguageTag()).append('\n');
        try {
            List<VirtualSpace.App> apps = VirtualSpace.list(context);
            out.append("Apps in virtual space (").append(apps.size()).append("):\n");
            for (VirtualSpace.App app : apps)
                out.append("  ").append(app.label).append(" - ").append(app.packageName).append(" - ").append(app.version)
                    .append(app.playLicense ? " - Google Play license" : "").append('\n');
        } catch (Throwable e) { out.append("Apps in virtual space: (unavailable: ").append(e.getClass().getSimpleName()).append(")\n"); }
        out.append("\nUser note:\n").append(NOTE_MARK).append("\n\n");
        out.append("Error:\n").append(error == null || error.trim().isEmpty() ? "none" : error.trim()).append("\n\n");
        if (type == Type.USER) {
            String crash = recentCrash(context);
            if (crash != null) out.append("Last crash:\n").append(crash.trim()).append("\n\n");
        }
        out.append("Recent process exits (from Android):\n").append(exits(context)).append('\n');
        out.append("Recent app log (last ").append(LOG_LINES).append(" lines):\n").append(log());
        return redact(out.toString());
    }

    private static final String NOTE_MARK = "\u0000NOTE\u0000";

    /** Final text: the note typed in the preview replaces the placeholder (the preview shows "-"). */
    static String withNote(String report, String note) {
        String value = note == null || note.trim().isEmpty() ? "-" : redact(note.trim());
        return report.replace(NOTE_MARK, value);
    }

    private static final Pattern EMAIL = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
    private static final Pattern SECRET = Pattern.compile(
        "(?i)\\b(token|password|passwd|auth|authorization|cookie|session)(\\s*[=:]\\s*|\"\\s*:\\s*\"?)([^\\s,;\"&]+)");

    /** Conservative masking, same in the preview and the attachment. */
    static String redact(String text) {
        String masked = EMAIL.matcher(text).replaceAll("[email]");
        return SECRET.matcher(masked).replaceAll("$1$2[redacted]");
    }

    /**
     * Why Android ended our processes (engine ":black", guests ":pN"): memory pressure, native crash, frozen screen,
     * battery manager... Android 11+ keeps this for the app's own processes, so it also explains what happened yesterday.
     */
    private static String exits(Context context) {
        if (Build.VERSION.SDK_INT < 30) return "  (needs Android 11)\n";
        try {
            android.app.ActivityManager manager = (android.app.ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            StringBuilder text = new StringBuilder();
            for (android.app.ApplicationExitInfo exit : manager.getHistoricalProcessExitReasons(context.getPackageName(), 0, 25))
                text.append("  ").append(iso(exit.getTimestamp())).append(' ').append(exit.getProcessName())
                    .append(" reason=").append(exitReason(exit.getReason())).append(" status=").append(exit.getStatus())
                    .append(" importance=").append(exit.getImportance()).append(" pss=").append(exit.getPss() / 1024).append("MB")
                    .append(exit.getDescription() == null ? "" : " " + exit.getDescription()).append('\n');
            return text.length() == 0 ? "  none\n" : text.toString();
        } catch (Throwable e) { return "  (unavailable: " + e.getClass().getSimpleName() + ")\n"; }
    }

    private static String exitReason(int reason) {
        String[] names = {"UNKNOWN", "EXIT_SELF", "SIGNALED", "LOW_MEMORY", "CRASH", "CRASH_NATIVE", "ANR", "INITIALIZATION_FAILURE",
            "PERMISSION_CHANGE", "EXCESSIVE_RESOURCE_USAGE", "USER_REQUESTED", "USER_STOPPED", "DEPENDENCY_DIED", "OTHER", "FREEZER",
            "PACKAGE_STATE_CHANGE", "PACKAGE_UPDATED"};
        return reason >= 0 && reason < names.length ? names[reason] : String.valueOf(reason);
    }

    /** Up to 0.18.0 the engine copied the whole log to Download/logs, without a limit. Deletes only those files of ours. */
    static void removeOldLogCopies(Context context) {
        if (Build.VERSION.SDK_INT < 29 || prefs(context).getBoolean("logCopiesRemoved", false)) return;
        try {
            int removed = context.getContentResolver().delete(android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                "owner_package_name=? AND relative_path=? AND _display_name LIKE ?",
                new String[]{context.getPackageName(), "Download/logs/", context.getPackageName() + "_logcat%"});
            android.util.Log.i("VirtualLab", "Old log copies removed: " + removed);
            prefs(context).edit().putBoolean("logCopiesRemoved", true).apply();
        } catch (RuntimeException e) { android.util.Log.w("VirtualLab", "Old log copies not removed", e); }
    }

    /** Last lines of this app's own log (Android only lets an app read its own UID). */
    private static String log() {
        StringBuilder text = new StringBuilder();
        Process process = null;
        try {
            process = new ProcessBuilder("logcat", "-d", "-v", "threadtime", "-t", String.valueOf(LOG_LINES))
                .redirectErrorStream(true).start();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    text.append(line).append('\n');
                    if (text.length() > MAX_LOG_CHARS) { text.append("[truncated]\n"); break; }
                }
            }
        } catch (Throwable e) {
            return "(log unavailable: " + e.getClass().getSimpleName() + ")\n";
        } finally {
            if (process != null) process.destroy();
        }
        return text.length() == 0 ? "(log unavailable: empty)\n" : text.toString();
    }

    /** Saves the report as the attachment and returns its content URI. */
    static Uri save(Context context, String report) throws Exception {
        File folder = new File(context.getCacheDir(), "reports");
        //noinspection ResultOfMethodCallIgnored
        folder.mkdirs();
        File file = new File(folder, FILE_NAME);
        try (OutputStream out = new FileOutputStream(file)) { out.write(report.getBytes(StandardCharsets.UTF_8)); }
        return androidx.core.content.FileProvider.getUriForFile(context, AUTHORITY, file);
    }

    static String subject(Context context, Type type) { return "Virtual GG " + UpdateChecker.installedVersion(context) + " - " + type.subject; }

    /** Short English body; the long log only goes in the attachment (or truncated here when there is none). */
    static String body(String note, String error, String fullReportIfNoAttachment) {
        String firstLine = error == null || error.trim().isEmpty() ? "none" : error.trim().split("\n", 2)[0];
        StringBuilder body = new StringBuilder()
            .append("User note: ").append(note == null || note.trim().isEmpty() ? "-" : redact(note.trim())).append('\n')
            .append("Error: ").append(redact(firstLine)).append('\n')
            .append("Device: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL)
            .append(", Android ").append(Build.VERSION.RELEASE).append('\n');
        if (fullReportIfNoAttachment == null) body.append("Full report attached: ").append(FILE_NAME).append('\n');
        else {
            String full = fullReportIfNoAttachment.length() > 100_000 ? fullReportIfNoAttachment.substring(0, 100_000) + "\n[truncated]" : fullReportIfNoAttachment;
            body.append('\n').append(full);
        }
        return body.toString();
    }

    /** SEND intent addressed to the developer; ReportDialog points it at each e-mail app. */
    static Intent emailIntent(String subject, String body, Uri attachment) {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_EMAIL, new String[]{DEVELOPER_EMAIL});
        send.putExtra(Intent.EXTRA_SUBJECT, subject);
        send.putExtra(Intent.EXTRA_TEXT, body);
        if (attachment != null) {
            send.putExtra(Intent.EXTRA_STREAM, attachment);
            send.setClipData(ClipData.newRawUri("", attachment));
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        }
        return send;
    }

    static String stack(Throwable error) {
        StringWriter writer = new StringWriter();
        error.printStackTrace(new PrintWriter(writer));
        return writer.toString();
    }

    private static String iso(long time) { return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.ROOT).format(new Date(time)); }
}
