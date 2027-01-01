package br.com.virtuallab.motorprobe;

import android.app.Activity;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import java.io.File;
import java.io.FileOutputStream;

/** An ordinary app that uses what games use and writes down what it got. Read by SpaceChecks from the virtual space. */
public final class ProbeActivity extends Activity {
    private static final int FLAGS = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);

    static synchronized void note(Context context, String line) {
        android.util.Log.i("MotorProbe", line);
        try (FileOutputStream out = new FileOutputStream(new File(context.getFilesDir(), "probe.txt"), true)) { out.write((line + "\n").getBytes()); }
        catch (Exception e) { android.util.Log.e("MotorProbe", "note", e); }
    }

    private static String script(String storage) throws Exception {
        File folder = new File(storage, "Scripts"); String[] names = folder.list(); File file = new File(folder, "vgg-check.lua");
        if (names == null || !java.util.Arrays.asList(names).contains(file.getName())) return "missing";
        try (java.io.FileInputStream in = new java.io.FileInputStream(file)) { byte[] data = new byte[64]; return new String(data, 0, in.read(data)); }
    }
    private interface Check { String run() throws Exception; }
    private void check(String name, Check check) {
        try { note(this, name + "=" + check.run()); } catch (Throwable e) { note(this, name + "=ERROR " + e); }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (new File(getFilesDir(), "crash").delete()) throw new IllegalStateException("ProbeCrash");
        check("network", () -> network(this));
        check("callback", () -> {
            ConnectivityManager manager = (ConnectivityManager) getSystemService(CONNECTIVITY_SERVICE);
            ConnectivityManager.NetworkCallback callback = new ConnectivityManager.NetworkCallback();
            manager.registerDefaultNetworkCallback(callback); manager.unregisterNetworkCallback(callback); return "ok";
        });
        // Games open store links and catch this when there is no app for them.
        check("no app", () -> { try { startActivity(new Intent("br.com.virtuallab.NOBODY")); return "opened"; }
            catch (android.content.ActivityNotFoundException e) { return "caught"; } });
        // What the system refuses must reach the app as on any phone: it catches SecurityException, nothing else.
        check("refused", () -> { try { sendBroadcast(new Intent(Intent.ACTION_BOOT_COMPLETED)); return "sent"; } catch (SecurityException e) { return "caught"; } });
        check("app ops", () -> String.valueOf(((android.app.AppOpsManager) getSystemService(APP_OPS_SERVICE))
            .noteOpNoThrow(android.app.AppOpsManager.OPSTR_COARSE_LOCATION, android.os.Process.myUid(), getPackageName())));
        check("webview", () -> { android.webkit.WebView.getCurrentWebViewPackage(); new android.webkit.WebView(this).destroy(); return "ok"; });
        // Games check free space before downloading or unpacking.
        check("space", () -> { long java = getFilesDir().getUsableSpace(), system = new android.os.StatFs(getFilesDir().getPath()).getAvailableBytes();
            return (Math.abs(java - system) < 200_000_000L ? "ok " : "WRONG ") + java + " of " + system; });
        check("installs", () -> String.valueOf(getPackageManager().canRequestPackageInstalls()));
        check("obb", () -> java.util.Arrays.toString(getObbDir().list()) + " " + getObbDir());
        check("providers", () -> DocsProvider.order.toString());
        // GameGuardian looks for scripts by these paths.
        check("script", () -> script("/sdcard") + " " + script(android.os.Environment.getExternalStorageDirectory().getPath()) + " " + script("/storage/emulated/0"));
        // GameGuardian also asks what a path is, by every name the phone's storage has.
        check("attributes", () -> { StringBuilder all = new StringBuilder();
            for (String root : new String[]{"/sdcard", "/storage/emulated/0", android.os.Environment.getExternalStorageDirectory().getPath()}) {
                File file = new File(root, "Scripts/vgg-check.lua"), folder = file.getParentFile();
                all.append(file.isFile() && !file.isDirectory() && folder.isDirectory() && !folder.isFile() && !new File(folder, "none.lua").isFile() && folder.listFiles() != null ? "ok " : "WRONG ");
            }
            return all + (getFilesDir().isDirectory() && new File("/system/bin/sh").exists() ? "ok" : "WRONG"); });
        // The path GameGuardian is given must be short, work for native code too (a child process has no engine hooks) and take writes.
        check("storage", () -> {
            File root = android.os.Environment.getExternalStorageDirectory(), made = new File(root, "Scripts/vgg-dir/a");
            boolean dirs = made.isDirectory() || made.mkdirs();
            try (FileOutputStream out = new FileOutputStream(new File(made, "w.lua"))) { out.write("w".getBytes()); }
            Process cat = new ProcessBuilder("/system/bin/cat", root + "/Scripts/vgg-check.lua", root + "/Scripts/vgg-dir/a/w.lua").start();
            byte[] data = new byte[64]; int length = 0, n;
            while ((n = cat.getInputStream().read(data, length, data.length - length)) > 0) length += n;
            return (root.getPath().length() < 45 ? "short" : "LONG") + " " + dirs + " " + new String(data, 0, length) + " " + root + " files=" + getExternalFilesDir(null) + " cache=" + getExternalCacheDir();
        });
        check("play", () -> { try { return "version " + getPackageManager().getPackageInfo("com.android.vending", 0).versionName; }
            catch (android.content.pm.PackageManager.NameNotFoundException e) { return "absent"; } });
        check("installer", () -> String.valueOf(getPackageManager().getInstallerPackageName(getPackageName())));
        // Two actions with the same request code must stay two PendingIntents.
        check("broadcasts", () -> {
            PendingIntent a = PendingIntent.getBroadcast(this, 0, new Intent(this, ProbeReceiver.class).setAction("A"), FLAGS);
            PendingIntent b = PendingIntent.getBroadcast(this, 0, new Intent(this, ProbeReceiver.class).setAction("B"), FLAGS);
            a.send(this, 0, null, (intent, sent, code, data, extras) -> note(this, "finished=ok"), new Handler(Looper.getMainLooper()));
            return a.equals(b) ? "MIXED" : "distinct";
        });
        check("service", () -> { PendingIntent.getService(this, 0, new Intent(this, ProbeService.class).setAction("S"), FLAGS).send(); return "sent"; });
        JobScheduler jobs = (JobScheduler) getSystemService(JOB_SCHEDULER_SERVICE);
        ComponentName job = new ComponentName(this, ProbeJob.class);
        check("cancelled job", () -> {
            int result = jobs.schedule(new JobInfo.Builder(8, job).setMinimumLatency(4000).setOverrideDeadline(5000).build());
            jobs.cancel(8); return String.valueOf(result);
        });
        check("job", () -> String.valueOf(jobs.schedule(new JobInfo.Builder(7, job).setMinimumLatency(1).setOverrideDeadline(1000).build())));
        // Like a login that comes back from the browser: the answer is added when it is sent.
        new Handler(Looper.getMainLooper()).postDelayed(() -> check("return", () -> {
            PendingIntent.getActivity(this, 0, new Intent(this, ReturnActivity.class).putExtra("own", "1"), FLAGS)
                .send(this, 0, new Intent().putExtra("answer", "2").setData(Uri.parse("probe://back")));
            return "sent";
        }), 6000);
        new Handler(Looper.getMainLooper()).postDelayed(() -> check("top", () -> { TopActivity.open(getApplicationContext()); return "asked"; }), 12000);
    }

    /** Android only lets the app on screen read the clipboard. */
    @Override public void onWindowFocusChanged(boolean focus) {
        super.onWindowFocusChanged(focus);
        if (focus) check("paste", () -> { android.content.ClipData clip = ((android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).getPrimaryClip();
            return clip == null ? "nothing" : String.valueOf(clip.getItemAt(0).getText()); });
    }

    /** Also called by SpaceChecks' twin for the phone, so both answers use the same words. */
    static String network(Context context) {
        ConnectivityManager manager = (ConnectivityManager) context.getSystemService(CONNECTIVITY_SERVICE);
        NetworkInfo info = manager.getActiveNetworkInfo();
        Network network = manager.getActiveNetwork();
        NetworkCapabilities caps = network == null ? null : manager.getNetworkCapabilities(network);
        return "connected:" + (info != null && info.isConnected()) + " active:" + (network != null)
            + " validated:" + (caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED));
    }
}

