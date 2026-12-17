package br.com.virtuallab;

import android.content.*;
import android.os.*;
import android.system.Os;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Four read-only checks against our private fixture; all transitions run on main. */
final class AccessProbe {
    interface Listener { void onResult(String report, boolean finished); }
    private final Context context;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private Listener listener;
    private final StringBuilder log = new StringBuilder();
    private final boolean[][] success = new boolean[2][2];
    private ServiceConnection targetConnection, readerConnection;
    private boolean targetBound, readerBound, active, readerPending;
    private Messenger target;
    private Bundle descriptor;
    private int phase, method, requestId;
    private Runnable timer;
    private final boolean releaseBuild;

    AccessProbe(Context context, Listener listener) {
        this.context = context.getApplicationContext(); this.listener = listener;
        releaseBuild = (context.getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) == 0;
    }
    void start() {
        if (active) return;
        active = true;
        log.append("P0 • leitura entre processos próprios\n")
            .append("Data: ").append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.ROOT).format(new Date()))
            .append("\nBuild sem depuração: ").append(releaseBuild ? "sim" : "não")
            .append("\nUID principal: ").append(android.os.Process.myUid()).append('\n');
        update(false);
        targetConnection = new ServiceConnection() {
            @Override public void onServiceConnected(ComponentName name, IBinder service) {
                if (!active) return;
                target = new Messenger(service); requestTarget(1);
            }
            @Override public void onServiceDisconnected(ComponentName name) {
                if (active) finish("INCONCLUSIVO: processo alvo desconectado.");
            }
            @Override public void onBindingDied(ComponentName name) {
                if (active) finish("INCONCLUSIVO: vínculo com o alvo terminou.");
            }
            @Override public void onNullBinding(ComponentName name) {
                if (active) finish("INCONCLUSIVO: alvo indisponível.");
            }
        };
        try {
            targetBound = context.bindService(new Intent(context, TargetService.class), targetConnection, Context.BIND_AUTO_CREATE);
            if (!targetBound) finish("INCONCLUSIVO: sistema recusou o alvo.");
            else armTimeout(() -> finish("INCONCLUSIVO: alvo não respondeu."));
        } catch (RuntimeException error) { finish("INCONCLUSIVO: " + error.getClass().getSimpleName()); }
    }
    private void requestTarget(int action) {
        clearTimeout();
        Message request = Message.obtain(null, action);
        request.replyTo = new Messenger(new Handler(Looper.getMainLooper(), reply -> {
            if (!active || reply.what != action) return true;
            clearTimeout(); descriptor = reply.getData();
            if (descriptor.getInt("uid", -1) != android.os.Process.myUid()
                    || descriptor.getInt("pid", -1) <= 0 || descriptor.getLong("address") == 0) {
                finish("INCONCLUSIVO: identidade do alvo inválida."); return true;
            }
            if (action == 3) {
                int original = descriptor.getInt("original", -2);
                boolean restored = descriptor.getInt("error") == 0 && descriptor.getInt("dumpable", -3) == original;
                log.append("\nConfiguração do alvo restaurada: ").append(restored ? "sim" : "não confirmada").append('\n');
                summarize(); return true;
            }
            if (descriptor.getInt("error") != 0 || descriptor.getInt("dumpable", -1) < 0) {
                finish("INCONCLUSIVO: configuração do alvo recusada, errno=" + descriptor.getInt("error"));
                return true;
            }
            log.append("\n").append(phase == 0 ? "PADRÃO (sem alteração)" : "COOPERATIVO (alvo autoriza dumpable=1)")
                .append("\nPID alvo: ").append(descriptor.getInt("pid"))
                .append(" • UID alvo: ").append(descriptor.getInt("uid"))
                .append("\nDumpable: ").append(descriptor.getInt("dumpable"))
                .append(" • Página: ").append(descriptor.getLong("pageSize")).append(" bytes\n");
            update(false); method = 0; startReader(); return true;
        }));
        try {
            target.send(request);
            armTimeout(() -> finish("INCONCLUSIVO: alvo não respondeu à configuração."));
        } catch (RemoteException error) { finish("INCONCLUSIVO: comunicação com alvo falhou."); }
    }
    private void startReader() {
        if (!active) return;
        final int current = ++requestId;
        readerPending = true;
        readerConnection = new ServiceConnection() {
            @Override public void onServiceConnected(ComponentName name, IBinder service) {
                if (!active || current != requestId || !readerPending) return;
                Message request = Message.obtain(null, current);
                Bundle args = new Bundle();
                args.putInt("pid", descriptor.getInt("pid"));
                args.putLong("address", descriptor.getLong("address"));
                args.putInt("method", method); request.setData(args);
                request.replyTo = new Messenger(new Handler(Looper.getMainLooper(), reply -> {
                    if (!active || current != requestId || !readerPending) return true;
                    Bundle result = reply.getData();
                    String text;
                    if (result.containsKey("failure")) text = "INCONCLUSIVO: " + result.getString("failure");
                    else {
                        boolean distinct = result.getInt("pid", -1) > 0
                            && result.getInt("pid") != descriptor.getInt("pid")
                            && result.getInt("uid", -1) == descriptor.getInt("uid");
                        boolean matches = result.getLong("bytes", -1) == 8
                            && result.getLong("value") == descriptor.getLong("expected");
                        success[phase][method] = distinct && matches;
                        text = (success[phase][method] ? "PASSOU: 8 bytes conferidos" : "NÃO PASSOU")
                            + " • bytes=" + result.getLong("bytes", -1)
                            + " • errno=" + result.getInt("error")
                            + " (" + Os.strerror(result.getInt("error")) + ")"
                            + "\nPID leitor: " + result.getInt("pid", -1)
                            + " • UID leitor: " + result.getInt("uid", -1);
                    }
                    completeReader(current, text); return true;
                }));
                try { new Messenger(service).send(request); }
                catch (RemoteException error) { completeReader(current, "INCONCLUSIVO: envio ao leitor falhou."); }
            }
            @Override public void onServiceDisconnected(ComponentName name) {
                completeReader(current, "INCONCLUSIVO: leitor encerrou; verificar diagnóstico nativo.");
            }
            @Override public void onBindingDied(ComponentName name) {
                completeReader(current, "INCONCLUSIVO: vínculo com leitor terminou.");
            }
            @Override public void onNullBinding(ComponentName name) {
                completeReader(current, "INCONCLUSIVO: leitor indisponível.");
            }
        };
        try {
            readerBound = context.bindService(new Intent(context, ReaderService.class), readerConnection, Context.BIND_AUTO_CREATE);
            if (!readerBound) completeReader(current, "INCONCLUSIVO: leitor não iniciou.");
            else armTimeout(() -> completeReader(current, "INCONCLUSIVO: leitor excedeu 8 segundos."));
        } catch (RuntimeException error) { completeReader(current, "INCONCLUSIVO: " + error.getClass().getSimpleName()); }
    }
    private void completeReader(int current, String result) {
        if (!active || !readerPending || current != requestId) return;
        readerPending = false; clearTimeout(); releaseReader();
        log.append(method == 0 ? "/proc/PID/mem: " : "process_vm_readv: ").append(result).append('\n');
        update(false);
        handler.postDelayed(() -> {
            if (!active) return;
            if (++method < 2) startReader();
            else if (phase == 0) { phase = 1; requestTarget(2); }
            else requestTarget(3);
        }, 200);
    }
    private void summarize() {
        boolean normal = success[0][0] || success[0][1];
        boolean cooperative = success[1][0] || success[1][1];
        String summary = normal ? "Leitura padrão comprovada entre nossas fixtures nesta configuração."
            : cooperative ? "Leitura comprovada somente com cooperação explícita do nosso alvo."
            : "Nenhuma leitura comprovada. Examinar erros e bloqueios antes de ampliar o motor.";
        finish("RESULTADO: " + summary + "\n\nNão comprova execução de APKs nem compatibilidade com GameGuardian."
            + "\nTeste somente de leitura, em processos e valor pertencentes a este aplicativo.");
    }
    private void update(boolean done) { if (listener != null) listener.onResult(log.toString(), done); }
    private void finish(String message) {
        if (!active) return;
        active = false; clearTimeout(); releaseReader();
        if (targetBound) { context.unbindService(targetConnection); targetBound = false; }
        log.append('\n').append(message);
        update(true); listener = null;
    }
    private void releaseReader() {
        if (readerBound) { context.unbindService(readerConnection); readerBound = false; }
    }
    private void armTimeout(Runnable action) { clearTimeout(); timer = action; handler.postDelayed(timer, 8000); }
    private void clearTimeout() { if (timer != null) handler.removeCallbacks(timer); timer = null; }
    void cancel() {
        listener = null;
        finish("Teste interrompido. A configuração temporária do alvo é restaurada ao desvincular.");
    }
}
