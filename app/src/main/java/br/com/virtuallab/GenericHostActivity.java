package br.com.virtuallab;

import android.app.*;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageItemInfo;
import android.os.*;
import android.view.*;
import java.io.*;

/** Private real Android Activity in :guest, hosting only the separately packaged laboratory Activity. */
public final class GenericHostActivity extends Activity {
    private GenericRuntime.Environment environment;
    private Activity guest;
    private boolean hostResumed, guestStarted, guestResumed;
    private int pendingChildResults;
    private String runId, catalogId, appLabel;
    private final java.util.ArrayDeque<GuestResult> pendingResults = new java.util.ArrayDeque<>();

    private static final class GuestResult {
        final int requestCode;
        final int resultCode;
        final Intent data;

        GuestResult(int requestCode, int resultCode, Intent data) {
            this.requestCode = requestCode;
            this.resultCode = resultCode;
            this.data = data;
        }
    }

    private String stage = "preparação";
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(UiTheme.BACKGROUND);
        getWindow().setNavigationBarColor(UiTheme.BACKGROUND);
        catalogId = getIntent().getStringExtra("catalogId");
        appLabel="Aplicativo da biblioteca";
        GenericErrorScreen.loading(this,appLabel);
        runId = getIntent().getStringExtra("runId");
        if (runId == null || catalogId == null || !catalogId.matches("[a-f0-9]{64}")) {
            finish();
            return;
        }
        getWindow().getDecorView().post(() -> boot(state));
    }
    private void boot(Bundle state) {
        if (isFinishing() || isDestroyed()) return;
        try {
            stage = "APK, recursos, Application e JNI";
            environment = GenericRuntime.prepare(this, catalogId);
            stage = "criação da Activity do APK";
            Bundle restored = state == null ? null : state.getBundle("guest");
            if (restored != null) restored.setClassLoader(environment.loader);
            Intent requested = getIntent().getParcelableExtra("guestIntent");
            guest = GenericRuntime.createActivity(this, environment, restored, requested, getIntent().getBooleanExtra("returnThroughWindowToken", false));
            stage = "conteúdo da Activity";
            setContentView(GenericRuntime.guestDecor(guest));
            environment.instrumentation.callActivityOnStart(guest); guestStarted = true;
            if (restored != null) environment.instrumentation.callActivityOnRestoreInstanceState(guest, restored);
            environment.instrumentation.callActivityOnPostCreate(guest, restored);
            deliverGuestResults();
            if (hostResumed) resumeGuest();
            int origin = getIntent().getIntExtra("originPid", -1), pid = android.os.Process.myPid();
            if (origin <= 0 || origin == pid) throw new IOException("Guest process is not distinct from caller");
            String details = "Pacote: " + environment.info.packageName + "\nActivity: " + guest.getClass().getName()
                + "\nClassLoader próprio: " + (guest.getClass().getClassLoader()==environment.loader)
                + "\nPID principal: " + origin + "\nPID convidado: " + pid + "\nABI: " + environment.abi
                + "\nServiços no manifesto base: " + declaredNames(environment.info.services)
                + "\nInstrumentação no manifesto base: " + declaredNames(environment.info.instrumentation)
                + "\nOrigem: conjunto privado do catálogo, hashes verificados.\nHost local experimental; navegação explícita e retorno de resultado pelo host.\nNão comprova GameGuardian ou Play Integrity.";
            GenericRunner.write(this, catalogId, new GenericRunner.Result(true,false,"Abriu no teste",details,runId));
        } catch (Throwable error) { fail(error, true); }
    }
    private static String declaredNames(PackageItemInfo[] components) {
        if (components == null || components.length == 0) return "nenhum";
        StringBuilder names = new StringBuilder();
        for (PackageItemInfo component : components) {
            if (names.length() > 0) names.append(", ");
            if (names.length() + component.name.length() > 4096) {
                names.append("…");
                break;
            }
            names.append(component.name);
        }
        return names.toString();
    }

    @Override public void startActivityFromChild(Activity child, Intent intent, int requestCode) {
        startActivityFromChild(child, intent, requestCode, null);
    }

    @Override public void startActivityFromChild(Activity child, Intent intent, int requestCode, Bundle options) {
        openGuestActivity(intent, requestCode);
    }

    void openGuestActivity(Intent intent) {
        openGuestActivity(intent, -1);
    }

    private void openGuestActivity(Intent intent, int requestCode) {
        if (GenericRuntime.resolveActivity(environment, intent.getComponent()) == null) {
            throw new ActivityNotFoundException("Destino precisa ser uma Activity explícita do APK copiado");
        }
        Intent next = new Intent(this, GenericHostActivity.class)
            .putExtra("catalogId", catalogId)
            .putExtra("runId", runId)
            .putExtra("originPid", getIntent().getIntExtra("originPid", -1))
            .putExtra("guestIntent", intent)
            .putExtra("returnThroughWindowToken", requestCode >= 0);
        if (requestCode < 0) {
            startActivity(next);
            return;
        }
        pendingChildResults++;
        try {
            startActivityForResult(next, requestCode);
        } catch (RuntimeException failure) {
            pendingChildResults--;
            throw failure;
        }
    }

    @Override public void finishFromChild(Activity child) {
        finish();
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (pendingChildResults > 0) pendingChildResults--;
        pendingResults.addLast(new GuestResult(requestCode, resultCode, data));
        try {
            deliverGuestResults();
            if (hostResumed) resumeGuest();
        } catch (Exception error) {
            fail(error, true);
        }
    }

    private void deliverGuestResults() throws ReflectiveOperationException {
        if (guest == null || pendingResults.isEmpty()) return;
        stage = "entrega de resultado para a Activity";
        // Invoke the protected SDK callback on the guest instance, including its override.
        java.lang.reflect.Method callback = Activity.class.getDeclaredMethod(
            "onActivityResult", int.class, int.class, Intent.class);
        callback.setAccessible(true);
        while (!pendingResults.isEmpty()) {
            GuestResult result = pendingResults.removeFirst();
            if (result.data != null) result.data.setExtrasClassLoader(environment.loader);
            callback.invoke(guest, result.requestCode, result.resultCode, result.data);
        }
    }

    private void resumeGuest() {
        if (guest != null && guestStarted && !guestResumed && pendingChildResults == 0) {
            stage = "onResume da Activity";
            environment.instrumentation.callActivityOnResume(guest); guestResumed = true;
        }
    }
    private void fail(Throwable error, boolean showScreen) {
        Throwable cause = error;
        while (cause.getCause() != null && cause.getCause() != cause) cause = cause.getCause();
        StringWriter stack = new StringWriter(); error.printStackTrace(new PrintWriter(stack));
        String details = "Etapa: " + stage + "\n" + stack;
        GenericRunner.write(this, catalogId, new GenericRunner.Result(false, false, "O carregador encontrou uma falha.", details, runId));
        if (showScreen && !isFinishing() && !isDestroyed()) GenericErrorScreen.show(this, appLabel, "O carregador encontrou uma falha.", "Etapa: " + stage + "\n" + cause);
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
