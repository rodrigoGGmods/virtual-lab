package br.com.virtuallab;

import android.annotation.TargetApi;
import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/**
 * Which app inside the space closed by itself, and why. Each guest process leaves "run-PID" (who it is, since when,
 * whether it closed its screens, whether its main thread failed); Android 11+ adds the reason of every close.
 */
final class GuestExits {
    /** A close worth telling the person about. */
    static final class Exit {
        final String packageName; final ExitPolicy.Kind kind; final long time;
        Exit(String packageName, ExitPolicy.Kind kind, long time) { this.packageName = packageName; this.kind = kind; this.time = time; }
    }

    /** What a guest process left written. */
    static final class Run {
        final String packageName, process; final long start; final boolean closed, failed;
        Run(String text) {
            String[] lines = text.split("\n"), first = lines[0].split("\\|");
            packageName = first[0]; process = first[1]; start = Long.parseLong(first[2]);
            boolean closed = false, failed = false;
            for (String line : lines) { if (line.equals("closed")) closed = true; else if (line.equals("opened")) closed = false; else if (line.equals("failed")) failed = true; }
            this.closed = closed; this.failed = failed;
        }
    }

    private GuestExits() { }

    private static File folder(Context context) { return new File(context.getFilesDir(), "reports"); }
    static File runFile(File reports, int pid) { return new File(reports, "run-" + pid + ".txt"); }
    private static SharedPreferences prefs(Context context) { return context.getSharedPreferences("reports", 0); }

    /** The run of that process at that moment; numbers are reused, so it must have started before. */
    static Run run(Context context, int pid, long endedAt) {
        try {
            Run run = new Run(new String(Files.readAllBytes(runFile(folder(context), pid).toPath()), StandardCharsets.UTF_8));
            return run.start <= endedAt ? run : null;
        } catch (Exception e) { return null; }
    }

    /** The latest close not yet answered, or null. Blocking: call from a worker. */
    static Exit pending(Context context) {
        SharedPreferences prefs = prefs(context);
        long seen = prefs.getLong("guestExitSeen", 0);
        if (seen == 0) { prefs.edit().putLong("guestExitSeen", System.currentTimeMillis()).apply(); return null; }
        clean(context);
        Exit latest = null;
        try {
            for (Exit exit : Build.VERSION.SDK_INT >= 30 ? fromAndroid(context) : fromFiles(context))
                if (exit.time > seen && (latest == null || exit.time > latest.time)) latest = exit;
            if (latest != null && !VirtualSpace.contains(latest.packageName)) return null; // removed since
        } catch (Exception | LinkageError e) { android.util.Log.w("VirtualLab", "Closes of guests not read", e); return null; }
        return latest;
    }

    static void handled(Context context, Exit exit) { prefs(context).edit().putLong("guestExitSeen", exit.time).apply(); }

    @TargetApi(30)
    private static List<Exit> fromAndroid(Context context) {
        List<Exit> exits = new ArrayList<>();
        ActivityManager manager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        for (ApplicationExitInfo info : manager.getHistoricalProcessExitReasons(context.getPackageName(), 0, 0)) {
            if (!info.getProcessName().matches(".*:p\\d+")) continue;
            Run run = run(context, info.getPid(), info.getTimestamp());
            if (run == null || !run.process.equals(run.packageName)) continue; // unknown, or a helper process of the app
            ExitPolicy.Kind kind = ExitPolicy.kind(info.getReason(), info.getStatus(), info.getImportance(), info.getTimestamp() - run.start, run.closed);
            if (kind != ExitPolicy.Kind.NONE) exits.add(new Exit(run.packageName, kind, info.getTimestamp()));
        }
        return exits;
    }

    /** Before Android 11 only the app's own recorded error is known. */
    private static List<Exit> fromFiles(Context context) throws Exception {
        List<Exit> exits = new ArrayList<>();
        File[] files = folder(context).listFiles((dir, name) -> name.matches("run-\\d+\\.txt"));
        if (files != null) for (File file : files) {
            Run run = new Run(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8));
            if (run.failed && run.process.equals(run.packageName)) exits.add(new Exit(run.packageName, ExitPolicy.Kind.ERROR, file.lastModified()));
        }
        return exits;
    }

    /** Android's record of a native crash, in text (Android 12+). */
    @TargetApi(30)
    static String nativeCalls(ApplicationExitInfo exit) {
        if (Build.VERSION.SDK_INT < 31) return "";
        try (InputStream in = exit.getTraceInputStream()) {
            if (in == null) return "";
            ByteArrayOutputStream all = new ByteArrayOutputStream(); byte[] buffer = new byte[16384];
            for (int n; (n = in.read(buffer)) > 0 && all.size() < 4_000_000; ) all.write(buffer, 0, n);
            return Tombstone.describe(all.toByteArray());
        } catch (Exception e) { return "      (trace unavailable: " + e.getClass().getSimpleName() + ")\n"; }
    }

    /** Old runs: nothing useful after a week, and there is one file per process number. */
    static void clean(Context context) {
        File[] files = folder(context).listFiles((dir, name) -> name.startsWith("run-") || name.startsWith("app-"));
        if (files != null) for (File file : files)
            //noinspection ResultOfMethodCallIgnored
            if (System.currentTimeMillis() - file.lastModified() > 7L * 24 * 60 * 60 * 1000) file.delete();
    }
}
