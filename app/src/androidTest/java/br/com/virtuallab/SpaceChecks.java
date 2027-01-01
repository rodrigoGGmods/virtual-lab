package br.com.virtuallab;

import android.app.ActivityManager;
import android.app.Instrumentation;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.os.Bundle;
import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

/**
 * Virtual-space regression checks for apps that change on the phone while they are in the space. Steps are driven by
 * motor/testar_atualizacao.sh, because an app update has to come from outside. Each run starts with a new engine service.
 * -e step engine | crash: with motorfixture installed, checks from inside the space what games ask the engine for.
 * -e step add | open | update (opens, waits for the phone's copy to change, opens again) | reopen | damage | state
 */
final class SpaceChecks {
    static final String GUEST = "br.com.virtuallab.fixture";
    private final StringBuilder output = new StringBuilder();
    private final Instrumentation runner;
    private final String step;

    SpaceChecks(Instrumentation runner, String step) { this.runner = runner; this.step = step; }

    void run() {
        boolean passed = false;
        try {
            File root = new File(runner.getTargetContext().getDataDir(), "blackbox/data");
            File save = new File(root, "user/0/" + GUEST + "/files/save-check");
            if ("obb".equals(step)) { obb(); finish(true); return; }
            if ("engine".equals(step) || "crash".equals(step)) {
                if ("engine".equals(step)) engine(root); else crash(root);
                finish(true);
                return;
            }
            if ("add".equals(step)) {
                VirtualSpace.addInstalled(GUEST);
                if (!save.createNewFile()) throw new IllegalStateException("could not write the save marker");
            }
            else if ("damage".equals(step)) {
                // What a system update can do: the record was written by another Android and no longer reads back.
                File record = new File(root, "app/" + GUEST + "/package.conf");
                try (FileOutputStream out = new FileOutputStream(record)) { out.write(new byte[]{1, 2, 3, 4, 5, 6, 7, 8}); }
            }
            else if ("open".equals(step)) open();
            else if ("update".equals(step)) {
                open();
                long before = phone().lastUpdateTime;
                note("waiting for update");
                for (int i = 0; i < 240 && phoneTime() <= before; i++) Thread.sleep(500);
                Thread.sleep(8000);
                note("phone copy changed: " + (phoneTime() > before));
                open();
            } else if ("reopen".equals(step)) {
                open();
                for (ActivityManager.RunningAppProcessInfo process : processes())
                    if (process.processName.contains(":p")) android.os.Process.killProcess(process.pid);
                Thread.sleep(3000);
                note("after kill: " + guest());
                open();
            }
            note("in space: " + VirtualSpace.contains(GUEST));
            note("save kept: " + save.isFile());
            passed = VirtualSpace.contains(GUEST) && save.isFile();
        } catch (Throwable error) { note("FAILED " + ErrorReport.stack(error)); }
        finish(passed);
    }

    private void finish(boolean passed) {
        Bundle result = new Bundle();
        result.putString(Instrumentation.REPORT_KEY_STREAMRESULT, "\n" + step + ": " + (passed ? "PASSED" : "FAILED") + "\n" + output);
        runner.finish(passed ? -1 : 1, result);
    }

    private static final String PROBE = "br.com.virtuallab.motorprobe";

    private void expect(boolean ok, String what) { note((ok ? "ok   " : "FAIL ") + what); if (!ok) failures++; }
    private int failures;

    private String probe(File root) throws Exception {
        VirtualSpace.addInstalled(PROBE);
        File result = new File(root, "user/0/" + PROBE + "/files/probe.txt");
        //noinspection ResultOfMethodCallIgnored
        result.delete();
        VirtualSpace.launch(PROBE);
        String text = "";
        for (int i = 0; i < 150; i++) {
            Thread.sleep(1000);
            if (result.isFile()) text = new String(java.nio.file.Files.readAllBytes(result.toPath()));
            if (text.contains("returned ") && text.contains("job ran 7") && text.contains("service started") && text.contains("top done")) break;
        }
        Thread.sleep(6000); // the cancelled job would run by now
        return new String(java.nio.file.Files.readAllBytes(result.toPath()));
    }

    private void engine(File root) throws Exception {
        File script = new File(ScriptStore.folder(runner.getTargetContext()), "vgg-check.lua");
        ScriptStore.write(script, "gg.alert(1)".getBytes());
        runner.runOnMainSync(() -> ((android.content.ClipboardManager) runner.getTargetContext().getSystemService(Context.CLIPBOARD_SERVICE))
            .setPrimaryClip(android.content.ClipData.newPlainText("path", "/sd0/Scripts/a.lua")));
        String got = probe(root);
        //noinspection ResultOfMethodCallIgnored
        script.delete();
        note(got.trim().replace("\n", "\n  "));
        android.net.ConnectivityManager net = (android.net.ConnectivityManager) runner.getTargetContext().getSystemService(Context.CONNECTIVITY_SERVICE);
        android.net.NetworkInfo info = net.getActiveNetworkInfo();
        android.net.NetworkCapabilities caps = net.getActiveNetwork() == null ? null : net.getNetworkCapabilities(net.getActiveNetwork());
        String phone = "network=connected:" + (info != null && info.isConnected()) + " active:" + (net.getActiveNetwork() != null)
            + " validated:" + (caps != null && caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED));
        expect(got.contains(phone), "network state is the phone's: " + phone);
        expect(got.contains("callback=ok"), "network callback");
        expect(got.contains("no app=caught"), "app can catch that nothing opens its link");
        expect(got.contains("refused=") && !got.contains("refused=ERROR"), "what the system refuses does not crash the app");
        expect(got.contains("app ops=0"), "permission check by AppOps");
        expect(got.contains("space=ok"), "free space is the phone's");
        expect(got.contains("installs=false"), "apps inside do not inherit the permission to install");
        expect(got.contains("webview=ok"), "WebView opens");
        expect(got.contains("providers=EarlyProvider "), "providers start in the order the app asked for");
        expect(got.contains("top new intent"), "open screen receives the new intent");
        expect(got.contains("top reopened"), "closed screen opens again");
        expect(got.contains("script=gg.alert(1) gg.alert(1) gg.alert(1)"), "imported script is found at /sdcard/Scripts");
        expect(got.contains("attributes=ok ok ok ok"), "a script is a file and Scripts a folder by every path");
        expect(got.contains("paste=/sd0/Scripts/a.lua"), "a path copied in Virtual GG can be pasted inside the space");
        expect(got.contains("storage=short true gg.alert(1)w "), "GameGuardian gets a short storage path that also works outside Java");
        expect(!got.contains("files=null") && !got.contains("cache=null"), "the app's own shared folders exist");
        expect(new File(ScriptStore.folder(runner.getTargetContext()), "vgg-dir/a/w.lua").isFile(), "what it writes there lands in the same folder");
        expect(got.contains("play=absent"), "no invented Play Store");
        expect(got.contains("installer=null"), "installer not claimed to be Google Play");
        expect(got.contains("broadcasts=distinct") && got.contains("received A") && !got.contains("received B"), "each PendingIntent keeps its action");
        expect(got.contains("finished=ok"), "sender is told when it was delivered");
        expect(got.contains("service started S"), "PendingIntent starts the app's service");
        expect(got.contains("returned own=1 answer=2 data=probe://back"), "answer added on send reaches the screen");
        expect(got.contains("\njob=1") && got.contains("job ran 7"), "scheduled job runs");
        expect(got.contains("cancelled job=1") && !got.contains("job ran 8"), "cancelled job does not run");
        // Same file name for every import: the previous APK's answer must not be reused.
        File apk = new File(runner.getTargetContext().getCacheDir(), "abi-check.apk"), split = new File(runner.getTargetContext().getCacheDir(), "abi-split.apk");
        zip(apk, "lib/armeabi-v7a/libgame.so");
        boolean only32 = supported(apk);
        zip(apk, "lib/" + android.os.Build.SUPPORTED_64_BIT_ABIS[0] + "/libgame.so");
        expect(!only32 && supported(apk), "32-bit APK refused, then 64-bit APK with the same name accepted");
        zip(apk, "classes.dex"); zip(split, "lib/armeabi-v7a/libgame.so");
        expect(supported(apk) && !supported(apk, split), "32-bit native part found in a split");
        if (failures > 0) throw new IllegalStateException(failures + " checks failed");
    }
    private static boolean supported(File... apks) { return top.niunaijun.blackbox.utils.AbiUtils.isSupport(apks); }
    private static void zip(File file, String entry) throws Exception {
        try (java.util.zip.ZipOutputStream out = new java.util.zip.ZipOutputStream(new FileOutputStream(file))) {
            out.putNextEntry(new java.util.zip.ZipEntry(entry)); out.write(1); out.closeEntry();
        }
    }

    /** Can this process read the OBB folder of an app on the phone, and does the copy reach the space? */
    private void obb() throws Exception {
        Context context = runner.getTargetContext();
        VirtualSpace.addInstalled(PROBE);
        File space = top.niunaijun.blackbox.core.env.BEnvironment.getExternalObbDir(PROBE, VirtualSpace.USER);
        String name = "main.1." + PROBE + ".obb";
        //noinspection ResultOfMethodCallIgnored
        new File(space, name).delete();
        File phone = new File("/sdcard/Android/obb/" + PROBE);
        note("storage=" + ObbFiles.storageAllowed(context) + " install=" + ObbFiles.installAllowed(context)
            + " root=" + (new File("/sdcard/Android/obb").list() != null) + " phone=" + java.util.Arrays.toString(phone.list()));
        int copied = ObbFiles.sync(context, PROBE, percent -> note("copied " + percent + "%"));
        note("copied files: " + copied + ", in the space: " + java.util.Arrays.toString(space.list()));
        if (ObbFiles.allowed(context)) expect(copied == 1 && new File(space, name).length() == new File(phone, name).length()
            && ObbFiles.sync(context, PROBE, null) == 0, "allowed: the game's file is copied once");
        else expect(copied == 0, "not allowed: nothing is touched");
        if (failures > 0) throw new IllegalStateException(failures + " checks failed");
    }

    /** The report has to say which app failed, where, and why. */
    private void crash(File root) throws Exception {
        VirtualSpace.addInstalled(PROBE);
        File files = new File(root, "user/0/" + PROBE + "/files");
        //noinspection ResultOfMethodCallIgnored
        files.mkdirs();
        if (!new File(files, "crash").createNewFile()) throw new IllegalStateException("could not ask for the crash");
        VirtualSpace.launch(PROBE);
        String last = "";
        for (int i = 0; i < 60 && !last.contains("ProbeCrash"); i++) {
            Thread.sleep(1000);
            String report = ErrorReport.build(runner.getTargetContext(), ErrorReport.Type.USER, null);
            last = report.substring(report.indexOf("Last app opened"), report.indexOf("User note"));
        }
        note(last.length() > 1500 ? last.substring(0, 1500) : last);
        expect(last.contains(PROBE) && last.contains("open requested") && last.contains("process started"), "report names the app and its steps");
        expect(last.contains("error in thread main") && last.contains("ProbeCrash"), "report has the app's own error");
        if (failures > 0) throw new IllegalStateException(failures + " checks failed");
    }

    private void open() throws Exception {
        VirtualSpace.launch(GUEST);
        for (int i = 0; i < 120 && !guest().contains("Proxy"); i++) Thread.sleep(500);
        Thread.sleep(6000);
        String guest = guest();
        note("opened: " + guest);
        if (!guest.contains("Proxy") || !guest.contains(":p")) throw new IllegalStateException("guest is not on screen");
    }

    /** Own guest processes and the top screens of our tasks. */
    private String guest() {
        StringBuilder text = new StringBuilder();
        for (ActivityManager.RunningAppProcessInfo process : processes())
            if (process.processName.contains(":p")) text.append(process.processName.substring(process.processName.indexOf(':'))).append('/').append(process.pid).append(' ');
        ActivityManager manager = (ActivityManager) runner.getTargetContext().getSystemService(Context.ACTIVITY_SERVICE);
        List<ActivityManager.RunningTaskInfo> tasks = manager.getRunningTasks(1);
        if (!tasks.isEmpty() && tasks.get(0).topActivity != null) text.append("top=").append(tasks.get(0).topActivity.getShortClassName());
        return text.toString();
    }
    private List<ActivityManager.RunningAppProcessInfo> processes() {
        return ((ActivityManager) runner.getTargetContext().getSystemService(Context.ACTIVITY_SERVICE)).getRunningAppProcesses();
    }
    private PackageInfo phone() throws Exception { return runner.getTargetContext().getPackageManager().getPackageInfo(GUEST, 0); }
    private long phoneTime() { try { return phone().lastUpdateTime; } catch (Exception e) { return 0; } }
    private void note(String text) {
        output.append("  ").append(text).append('\n');
        android.util.Log.i("SpaceChecks", step + ": " + text);
    }
}
