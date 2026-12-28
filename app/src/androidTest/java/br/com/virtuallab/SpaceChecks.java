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
        Bundle result = new Bundle();
        result.putString(Instrumentation.REPORT_KEY_STREAMRESULT, "\n" + step + ": " + (passed ? "PASSED" : "FAILED") + "\n" + output);
        runner.finish(passed ? -1 : 1, result);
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
