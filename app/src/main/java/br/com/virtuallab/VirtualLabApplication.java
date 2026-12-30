package br.com.virtuallab;

import android.app.Application;
import android.content.Context;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.app.configuration.ClientConfiguration;

/**
 * Starts the virtual-space engine only in the processes it owns: the main process, its service
 * process (":black") and the guest slots (":p0", ":p1"…). The laboratory's own isolated processes
 * (":guest", ":app_guest", probes) never load the engine.
 */
public final class VirtualLabApplication extends Application {
    private static boolean engine;
    private static Throwable engineFailure;
    private static Context app;
    /** Own processes whose crashes are recorded for the error report: main and the engine (":black"). Guests leave their steps instead (ErrorReport.GuestSteps). */
    private String reportProcess;

    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        app = this;
        String process = processName();
        String host = base.getPackageName();
        engine = process.equals(host) || process.equals(host + ":black") || process.matches(java.util.regex.Pattern.quote(host) + ":p\\d+");
        if (!engine) return;
        try {
            BlackBoxCore.get().doAttachBaseContext(base, new ClientConfiguration() {
                @Override public String getHostPackageName() { return host; }
                @Override public boolean isHideRoot() { return false; }
                @Override public boolean isUseVpnNetwork() { return false; }
                @Override public boolean isDisableFlagSecure() { return false; }
                @Override public String getLogSenderChatId() { return null; }
                // GameGuardian cuts the script path at 120 characters: "….lua" arrived as "….lu".
                @Override public boolean useShortStoragePath(String packageName, CharSequence label) {
                    return VirtualSpace.isGameGuardian(packageName, label == null ? null : label.toString());
                }
            });
        } catch (Throwable error) {
            engineFailure = error;
            android.util.Log.e("VirtualLab", "Motor do espaço virtual não iniciou", error);
        }
    }

    @Override public void onCreate() {
        super.onCreate();
        String process = processName();
        if (process.equals(getPackageName())) reportProcess = "main";
        else if (process.equals(getPackageName() + ":black")) reportProcess = "black";
        if (!engine || engineFailure != null) { if (reportProcess != null) ErrorReport.installCrashHandler(this, reportProcess); return; }
        try {
            BlackBoxCore.get().doCreate();
        } catch (Throwable error) {
            engineFailure = error;
            android.util.Log.e("VirtualLab", "Motor do espaço virtual não iniciou", error);
        }
        // After the engine, so our recorder runs first and then hands over to the engine's handler.
        if (reportProcess != null) ErrorReport.installCrashHandler(this, reportProcess);
        else if (engineFailure == null) BlackBoxCore.get().addAppLifecycleCallback(ErrorReport.installGuestSteps(this));
    }

    /** Localized text for code without a Context at hand (follows the phone language). */
    static String text(int id, Object... args) { return app.getString(id, args); }

    /** Null when the engine started in this process, otherwise the reason it did not. */
    static Throwable engineFailure() { return engine ? engineFailure : new IllegalStateException("processo sem motor"); }

    private static String processName() {
        if (android.os.Build.VERSION.SDK_INT >= 28) return Application.getProcessName();
        try (FileInputStream input = new FileInputStream("/proc/self/cmdline")) {
            byte[] buffer = new byte[256];
            int length = input.read(buffer);
            int end = 0;
            while (end < Math.max(length, 0) && buffer[end] != 0) end++;
            return new String(buffer, 0, end, StandardCharsets.UTF_8);
        } catch (IOException error) {
            return "";
        }
    }
}
