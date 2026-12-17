package br.com.virtuallab;

import android.app.*;
import android.content.pm.PackageManager;
import android.os.*;
import android.view.*;
import java.io.*;

/** Private real Android Activity in :guest, hosting only the separately packaged laboratory Activity. */
public final class GuestHostActivity extends Activity {
    private GuestRuntime.Environment environment;
    private Activity guest;
    private boolean hostResumed, guestStarted, guestResumed;
    private String runId;
    private String stage = "preparação";
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(UiTheme.BACKGROUND);
        getWindow().setNavigationBarColor(UiTheme.BACKGROUND);
        runId = getIntent().getStringExtra("runId");
        if (runId == null) { finish(); return; }
        getWindow().getDecorView().post(() -> boot(state));
    }
    private void boot(Bundle state) {
        if (isFinishing() || isDestroyed()) return;
        try {
            stage = "APK, recursos, Application e JNI";
            environment = GuestRuntime.prepare(this);
            stage = "criação da Activity do APK";
            Bundle restored = state == null ? null : state.getBundle("guest");
            if (restored != null) restored.setClassLoader(environment.loader);
            guest = GuestRuntime.createActivity(this, environment, restored);
            stage = "conteúdo da Activity";
            setContentView(GuestRuntime.takeContent(guest));
            environment.instrumentation.callActivityOnStart(guest); guestStarted = true;
            if (hostResumed) resumeGuest();
            int origin = getIntent().getIntExtra("originPid", -1), pid = android.os.Process.myPid();
            if (origin <= 0 || origin == pid) throw new IOException("Guest process is not distinct from caller");
            boolean installed;
            try { getPackageManager().getPackageInfo(GuestRuntime.FIXTURE_PACKAGE, 0); installed = true; }
            catch (PackageManager.NameNotFoundException expected) { installed = false; }
            String details = "APK: " + environment.info.packageName + "\nActivity: " + guest.getClass().getName()
                + "\nOrigem: APK próprio separado, carregado do armazenamento privado"
                + "\nSHA-256: " + environment.hash
                + "\nClassLoader próprio: " + (guest.getClass().getClassLoader() == environment.loader)
                + "\nApplication.onCreate: confirmado\nJNI: " + environment.nativeSeed
                + "\nABI: " + environment.abi + "\nRecursos próprios: carregados"
                + "\nPID principal: " + origin + "\nPID convidado: " + pid + "\nUID real: " + android.os.Process.myUid()
                + "\nFixture instalada no Android: " + installed
                + "\nBuild sem depuração: " + ((getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) == 0)
                + "\n\nHost experimental de Activity local. Não oferece integração completa de serviços, componentes ou permissões de outros APKs."
                + "\nNão comprova suporte a GameGuardian ou jogos arbitrários.";
            LaboratoryRunner.write(this, new LaboratoryRunner.Result(true, false, "Aplicativo de laboratório carregado.", details, runId));
        } catch (Throwable error) { fail(error, true); }
    }
    private void resumeGuest() {
        if (guest != null && !guestResumed) {
            stage = "onResume da Activity";
            environment.instrumentation.callActivityOnResume(guest); guestResumed = true;
        }
    }
    private void fail(Throwable error, boolean showScreen) {
        Throwable cause = error;
        while (cause.getCause() != null && cause.getCause() != cause) cause = cause.getCause();
        StringWriter stack = new StringWriter(); error.printStackTrace(new PrintWriter(stack));
        String details = "Etapa: " + stage + "\n" + stack;
        LaboratoryRunner.write(this, new LaboratoryRunner.Result(false, false, "O carregador encontrou uma falha.", details, runId));
        if (showScreen && !isFinishing() && !isDestroyed()) GuestErrorScreen.show(this, "Etapa: " + stage + "\n" + cause);
    }
    @Override protected void onResume() {
        super.onResume(); hostResumed = true;
        try { resumeGuest(); } catch (Throwable error) { fail(error, true); }
    }
    @Override protected void onPause() {
        hostResumed = false;
        if (guestResumed) {
            try { environment.instrumentation.callActivityOnPause(guest); }
            catch (Throwable error) { fail(error, false); }
            guestResumed = false;
        }
        super.onPause();
    }
    @Override protected void onStop() {
        if (guestStarted) {
            try { environment.instrumentation.callActivityOnStop(guest); }
            catch (Throwable error) { fail(error, false); }
            guestStarted = false;
        }
        super.onStop();
    }
    @Override protected void onRestart() {
        super.onRestart();
        if (guest != null && !guestStarted) {
            try {
                environment.instrumentation.callActivityOnRestart(guest);
                environment.instrumentation.callActivityOnStart(guest); guestStarted = true;
            } catch (Throwable error) { fail(error, true); }
        }
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        if (guest != null) {
            try { Bundle nested = new Bundle(); environment.instrumentation.callActivityOnSaveInstanceState(guest, nested); state.putBundle("guest", nested); }
            catch (Throwable error) { fail(error, false); }
        }
        super.onSaveInstanceState(state);
    }
    @Override protected void onDestroy() {
        if (guest != null) {
            try { environment.instrumentation.callActivityOnDestroy(guest); }
            catch (Throwable error) { fail(error, false); }
        }
        guest = null; super.onDestroy();
    }
}
