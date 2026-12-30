package br.com.virtuallab;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** Same-signer instrumentation; all destructive checks use a separate test directory. */
public final class CatalogChecks extends Instrumentation {
    private int passed;
    private final StringBuilder output = new StringBuilder();
    /** With "-e step ..." runs the virtual-space checks instead (motor/testar_atualizacao.sh). */
    private String step;
    @Override public void onCreate(Bundle args) { super.onCreate(args); step = args == null ? null : args.getString("step"); start(); }
    @Override public void onStart() {
        if ("scripts".equals(step) || "files".equals(step)) { new ScriptChecks(this, step).run(); return; }
        if (step != null) { new SpaceChecks(this, step).run(); return; }
        File sandbox = new File(getTargetContext().getFilesDir(), "catalog-checks");
        try {
            wipe(sandbox); if (!sandbox.mkdirs()) throw new IOException("sandbox unavailable");
            Context isolated = new ContextWrapper(getTargetContext()) {
                @Override public File getFilesDir() { return sandbox; }
            };
            File original = new File(getTargetContext().getApplicationInfo().sourceDir);
            ApkCatalog store = new ApkCatalog(isolated);
            check(store.load().entries.isEmpty(), "empty catalog");
            ApkCatalog.ImportResult first = store.importApk(Uri.fromFile(original), new CancellationSignal());
            check(!first.duplicate && store.load().entries.size() == 1, "valid APK published");
            ApkCatalog.Snapshot fresh = new ApkCatalog(isolated).load();
            check(fresh.entries.size() == 1 && fresh.entries.get(0).id.equals(first.entry.id), "new store restores catalog");
            ApkCatalog.ImportResult duplicate = store.importApk(Uri.fromFile(original), new CancellationSignal());
            check(duplicate.duplicate && store.load().entries.size() == 1, "duplicate does not create another copy");
            File invalid = new File(sandbox, "invalid.apk");
            try (FileOutputStream stream = new FileOutputStream(invalid)) { stream.write("not an apk".getBytes(StandardCharsets.UTF_8)); }
            boolean rejected = false;
            try { store.importApk(Uri.fromFile(invalid), new CancellationSignal()); } catch (Exception expected) { rejected = true; }
            check(rejected && store.load().entries.size() == 1, "invalid APK rolls back without harming catalog");
            CancellationSignal cancellation = new CancellationSignal(); cancellation.cancel();
            boolean cancelled = false;
            try { store.importApk(Uri.fromFile(original), cancellation); } catch (InterruptedIOException expected) { cancelled = true; }
            check(cancelled && store.load().entries.size() == 1, "cancelled import does not publish");
            File root = new File(sandbox, "catalog-v1");
            File stage = new File(root, ".staging-interrupted"); stage.mkdir();
            File trash = new File(root, ".trash-interrupted"); trash.mkdir();
            try (FileOutputStream stream = new FileOutputStream(new File(stage, "base.apk"))) { stream.write(1); }
            check(store.load().entries.size() == 1 && !stage.exists() && !trash.exists(), "interrupted staging and trash recovered");
            File record = new File(new File(root, first.entry.id), "record.json"); record.setWritable(true);
            try (FileOutputStream stream = new FileOutputStream(record)) { stream.write("{}".getBytes(StandardCharsets.UTF_8)); }
            ApkCatalog.Snapshot damaged = store.load();
            check(damaged.entries.isEmpty() && damaged.damaged.size() == 1, "damaged record is reported");
            store.remove(first.entry.id);
            check(store.load().entries.isEmpty() && store.load().damaged.isEmpty() && original.isFile(), "removal preserves source APK");
            store.importApk(Uri.fromFile(original), new CancellationSignal());
            check(store.load().entries.size() == 1, "reimport after removal");
            java.util.List<InstalledApps.Item> installed = InstalledApps.list(getTargetContext());
            java.util.Set<String> packages = new java.util.HashSet<>();
            for (InstalledApps.Item item : installed) packages.add(item.packageName);
            check(packages.size() == installed.size() && packages.contains(getTargetContext().getPackageName()), "visible launcher apps unique and include host");
            ApkCatalog.ImportResult fromInstalled = store.importInstalled(getTargetContext().getPackageName(), new CancellationSignal());
            check(fromInstalled.duplicate && store.load().entries.size() == 1, "import installed host deduplicates existing APK");
            boolean missingRejected = false;
            try { store.importInstalled("invalid.missing.fixture", new CancellationSignal()); } catch (Exception expected) { missingRejected = true; }
            check(missingRejected && store.load().entries.size() == 1, "missing installed app does not change catalog");
            InstalledApps.Item divided = null;
            for (InstalledApps.Item item : installed) if (item.split) { divided = item; break; }
            if (divided != null) {
                ApkCatalog.ImportResult dividedImport = store.importInstalled(divided.packageName,new CancellationSignal());
                ApkCatalog.PackageFiles set = store.open(dividedImport.entry.id,true);
                check(set.files.size()==divided.splitCount+1,"split import preserves and verifies complete installed set");
                check(store.importInstalled(divided.packageName,new CancellationSignal()).duplicate,"split set deduplicates");
                File lost=set.files.get(1); File backup=new File(lost.getParentFile(),"lost.backup");
                check(lost.renameTo(backup),"split test stages missing part");
                boolean incomplete=false;try{store.open(dividedImport.entry.id,true);}catch(IOException expected){incomplete=true;}
                check(incomplete,"incomplete split set is rejected");
                backup.renameTo(lost);store.remove(dividedImport.entry.id);
            } else output.append("SKIP split app case: none visible in this environment\n");
            java.util.concurrent.CountDownLatch accessDone = new java.util.concurrent.CountDownLatch(1);
            java.util.concurrent.atomic.AtomicReference<String> accessReport = new java.util.concurrent.atomic.AtomicReference<>();
            java.util.concurrent.atomic.AtomicReference<AccessProbe> probe = new java.util.concurrent.atomic.AtomicReference<>();
            runOnMainSync(() -> {
                probe.set(new AccessProbe(getTargetContext(), (report, done) -> {
                    if (done) { accessReport.set(report); accessDone.countDown(); }
                }));
                probe.get().start();
            });
            boolean accessFinished = accessDone.await(40, java.util.concurrent.TimeUnit.SECONDS);
            if (!accessFinished) runOnMainSync(() -> probe.get().cancel());
            check(accessFinished && accessReport.get() != null, "native access diagnostics complete");
            check(accessReport.get().contains("Configuração do alvo restaurada: sim"), "native diagnostic restores original target configuration");
            output.append("\nNATIVE CAPABILITY REPORT\n").append(accessReport.get()).append('\n');
            boolean noFixtureCode = false;
            try { getTargetContext().getClassLoader().loadClass("br.com.virtuallab.fixture.CounterActivity"); }
            catch (ClassNotFoundException expected) { noFixtureCode = true; }
            check(noFixtureCode, "fixture Activity is not compiled into host classes");
            boolean fixtureAbsent = false;
            try { getTargetContext().getPackageManager().getPackageInfo("br.com.virtuallab.fixture", 0); }
            catch (android.content.pm.PackageManager.NameNotFoundException expected) { fixtureAbsent = true; }
            check(fixtureAbsent, "fixture APK is not installed in Android");
            String runId = LaboratoryRunner.launch(getTargetContext());
            long deadline = SystemClock.elapsedRealtime() + 20000;
            LaboratoryRunner.Result laboratory = null;
            while (SystemClock.elapsedRealtime() < deadline) {
                laboratory = LaboratoryRunner.lastResult(getTargetContext());
                if (laboratory != null && runId.equals(laboratory.runId) && !laboratory.running) break;
                Thread.sleep(100);
            }
            check(laboratory != null && runId.equals(laboratory.runId) && !laboratory.running && laboratory.success,
                "fixture Activity starts in guest: " + (laboratory == null ? "no result" : laboratory.summary));
            check(laboratory.details.contains("ClassLoader próprio: true") && laboratory.details.contains("Application.onCreate: confirmado")
                && laboratory.details.contains("JNI: 42") && laboratory.details.contains("Fixture instalada no Android: false")
                && laboratory.details.contains("Build sem depuração: true"), "guest proves separate code, Application, JNI and release build");
            output.append("\nLABORATORY RESULT\n").append(laboratory.details).append('\n');
            File sample = new File(getTargetContext().getCacheDir(),"generic-fixture.apk");
            try(InputStream in=getTargetContext().getAssets().open("laboratory.apk");FileOutputStream out=new FileOutputStream(sample)) {byte[] bytes=new byte[65536];int n;while((n=in.read(bytes))!=-1)out.write(bytes,0,n);}
            ApkCatalog actual=new ApkCatalog(getTargetContext());
            ApkCatalog.ImportResult imported=actual.importApk(Uri.fromFile(sample),new CancellationSignal());
            try {
                String genericId=GenericRunner.launch(getTargetContext(),imported.entry.id);
                GenericRunner.Result generic=null;deadline=SystemClock.elapsedRealtime()+20000;
                while(SystemClock.elapsedRealtime()<deadline) {generic=GenericRunner.lastResult(getTargetContext(),imported.entry.id);if(generic!=null && genericId.equals(generic.runId)&&!generic.running)break;Thread.sleep(100);}
                check(generic!=null && generic.success,"generic loader opens separately packaged ordinary Activity: "+(generic==null?"none":generic.details));
                check(generic.details.contains("ClassLoader próprio: true"),"generic guest uses its own code loader");
                output.append("\nGENERIC RESULT\n").append(generic.details).append('\n');
            } finally {if(!imported.duplicate)actual.remove(imported.entry.id);sample.delete();}
            if(packages.contains("com.cpuid.cpu_z")) {
                ApkCatalog.ImportResult cpu=actual.importInstalled("com.cpuid.cpu_z",new CancellationSignal());
                String testId=GenericRunner.launch(getTargetContext(),cpu.entry.id);
                GenericRunner.Result result=null;deadline=SystemClock.elapsedRealtime()+20000;
                while(SystemClock.elapsedRealtime()<deadline){result=GenericRunner.lastResult(getTargetContext(),cpu.entry.id);if(result!=null&&testId.equals(result.runId)&&!result.running)break;Thread.sleep(100);}
                output.append("\nCPU-Z EXPERIMENT (compatibility diagnostic)\n").append(result==null?"no result":result.summary+"\n"+result.details).append('\n');
            }
            Bundle result = new Bundle(); result.putString("stream", output + "\nPASSED " + passed + " checks\n");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable error) {
            Bundle result = new Bundle(); result.putString("stream", output + "\nFAILED: " + error + "\n");
            finish(Activity.RESULT_CANCELED, result);
        } finally { wipe(sandbox); }
    }
    private void check(boolean condition, String name) {
        if (!condition) throw new AssertionError(name);
        passed++; output.append("PASS ").append(name).append('\n');
    }
    private static void wipe(File file) {
        if (file.isDirectory()) { File[] children = file.listFiles(); if (children != null) for (File child : children) wipe(child); }
        file.delete();
    }
}
