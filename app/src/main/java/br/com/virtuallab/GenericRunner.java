package br.com.virtuallab;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.*;
import android.os.*;
import android.util.AtomicFile;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

final class GenericRunner {
    static final class Result {
        final boolean success, running;
        final String summary, details, runId;
        final long time;
        Result(boolean success, boolean running, String summary, String details, String runId) {
            this(success, running, summary, details, runId, System.currentTimeMillis());
        }
        private Result(boolean success, boolean running, String summary, String details, String runId, long time) {
            this.success = success; this.running = running; this.summary = summary;
            this.details = details; this.runId = runId; this.time = time;
        }
    }
    static void launch(Activity activity, String catalogId) { launch((Context)activity, catalogId); }
    static String launch(Context context, String catalogId) {
        String id = UUID.randomUUID().toString();
        write(context, catalogId, new Result(false, true, "Iniciando aplicativo da biblioteca…", "Aguardando o processo convidado.", id));
        Intent intent = new Intent(context, GenericHostActivity.class)
            .putExtra("catalogId", catalogId).putExtra("runId", id).putExtra("originPid", android.os.Process.myPid());
        if (!(context instanceof Activity)) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { context.startActivity(intent); }
        catch (RuntimeException error) { write(context, catalogId, new Result(false, false, "Não foi possível iniciar o aplicativo.", error.toString(), id)); }
        return id;
    }
    static Result lastResult(Context context, String catalogId) {
        AtomicFile file = file(context, catalogId);
        try {
            if (!file.getBaseFile().exists()) return null;
            if (file.getBaseFile().length() > 131072) throw new IOException("Result too large");
            JSONObject json = new JSONObject(new String(file.readFully(), StandardCharsets.UTF_8));
            Result result = new Result(json.getBoolean("success"), json.getBoolean("running"), json.getString("summary"),
                json.getString("details"), json.getString("runId"), json.getLong("time"));
            if (result.running && System.currentTimeMillis() - result.time > 30000)
                return new Result(false, false, "O laboratório não confirmou a inicialização.",
                    "Tempo excedido. O processo pode ter sido encerrado antes de responder.", result.runId, result.time);
            return result.success && Build.VERSION.SDK_INT >= 30 ? checkGuestExit(context, result) : result;
        } catch (Exception error) {
            return new Result(false, false, "Não foi possível ler o resultado do aplicativo.", error.toString(), "");
        }
    }
    static void write(Context context, String catalogId, Result result) {
        AtomicFile file = file(context, catalogId); FileOutputStream output = null;
        try {
            JSONObject json = new JSONObject();
            json.put("success", result.success); json.put("running", result.running);
            json.put("summary", result.summary); json.put("details", result.details);
            json.put("runId", result.runId); json.put("time", result.time);
            output = file.startWrite(); output.write(json.toString().getBytes(StandardCharsets.UTF_8)); file.finishWrite(output);
        } catch (Exception error) { if (output != null) file.failWrite(output); }
    }
    private static Result checkGuestExit(Context context, Result result) {
        java.util.regex.Matcher pidLine = java.util.regex.Pattern
            .compile("(?m)^PID convidado: ([0-9]+)$").matcher(result.details);
        if (!pidLine.find()) return result;
        try {
            int pid = Integer.parseInt(pidLine.group(1));
            ActivityManager manager = context.getSystemService(ActivityManager.class);
            if (manager == null) return result;
            String process = context.getPackageName() + ":app_guest";
            for (ApplicationExitInfo exit : manager.getHistoricalProcessExitReasons(
                    context.getPackageName(), pid, 4)) {
                if (!process.equals(exit.getProcessName()) || exit.getTimestamp() < result.time) continue;
                int reason = exit.getReason();
                if (reason == ApplicationExitInfo.REASON_CRASH || reason == ApplicationExitInfo.REASON_CRASH_NATIVE) {
                    String description = exit.getDescription();
                    return new Result(false, false, "O processo convidado encerrou após uma falha.",
                        result.details + "\n\nFalha registrada pelo Android"
                            + (description == null ? "." : ": " + description),
                        result.runId, result.time);
                }
                return result;
            }
        } catch (RuntimeException unavailable) {
            // A device may restrict access to exit history. Keep the recorded opening result.
        }
        return result;
    }

    private static String safeId(String id) { if (id == null || !id.matches("[a-f0-9]{64}")) throw new IllegalArgumentException("Invalid catalog ID"); return id; }
    private static AtomicFile file(Context context, String catalogId) { return new AtomicFile(new File(context.getFilesDir(), "app-result-" + safeId(catalogId) + ".json")); }
}
