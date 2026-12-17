package br.com.virtuallab;

import android.app.Activity;
import android.content.*;
import android.os.*;
import android.util.AtomicFile;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

final class LaboratoryRunner {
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
    static void launch(Activity activity) { launch((Context)activity); }
    static String launch(Context context) {
        String id = UUID.randomUUID().toString();
        write(context, new Result(false, true, "Iniciando o aplicativo de laboratório…", "Aguardando o processo convidado.", id));
        Intent intent = new Intent(context, GuestHostActivity.class)
            .putExtra("runId", id).putExtra("originPid", android.os.Process.myPid());
        if (!(context instanceof Activity)) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { context.startActivity(intent); }
        catch (RuntimeException error) { write(context, new Result(false, false, "Não foi possível iniciar o laboratório.", error.toString(), id)); }
        return id;
    }
    static Result lastResult(Context context) {
        AtomicFile file = file(context);
        try {
            if (!file.getBaseFile().exists()) return null;
            if (file.getBaseFile().length() > 131072) throw new IOException("Result too large");
            JSONObject json = new JSONObject(new String(file.readFully(), StandardCharsets.UTF_8));
            Result result = new Result(json.getBoolean("success"), json.getBoolean("running"), json.getString("summary"),
                json.getString("details"), json.getString("runId"), json.getLong("time"));
            if (result.running && System.currentTimeMillis() - result.time > 30000)
                return new Result(false, false, "O laboratório não confirmou a inicialização.",
                    "Tempo excedido. O processo pode ter sido encerrado antes de responder.", result.runId, result.time);
            return result;
        } catch (Exception error) {
            return new Result(false, false, "Não foi possível ler o resultado do laboratório.", error.toString(), "");
        }
    }
    static void write(Context context, Result result) {
        AtomicFile file = file(context); FileOutputStream output = null;
        try {
            JSONObject json = new JSONObject();
            json.put("success", result.success); json.put("running", result.running);
            json.put("summary", result.summary); json.put("details", result.details);
            json.put("runId", result.runId); json.put("time", result.time);
            output = file.startWrite(); output.write(json.toString().getBytes(StandardCharsets.UTF_8)); file.finishWrite(output);
        } catch (Exception error) { if (output != null) file.failWrite(output); }
    }
    private static AtomicFile file(Context context) { return new AtomicFile(new File(context.getFilesDir(), "laboratory-result.json")); }
}
