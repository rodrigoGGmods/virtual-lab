package br.com.virtuallab;

import android.content.Context;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import java.io.File;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import top.niunaijun.blackbox.BlackBoxCore;
import top.niunaijun.blackbox.core.GmsCore;
import top.niunaijun.blackbox.core.system.pm.BPackageManagerService;
import top.niunaijun.blackbox.core.system.pm.IBPackageManagerService;
import top.niunaijun.blackbox.entity.pm.InstallResult;

/**
 * Thin, blocking wrapper over the virtual-space engine. Call only from a worker thread.
 * Apps inside the space run with the Virtual Lab UID, which is what lets GameGuardian see them.
 */
final class VirtualSpace {
    static final int USER = 0;
    static final String GAME_GUARDIAN = "catch_.me_.if_.you_.can_";
    private static final long SERVICE_WAIT_MS = 15000;

    /** Activity that Google Play's license protection (PairIP) adds to an app's manifest. */
    static final String PLAY_LICENSE_PREFIX = "com.pairip.licensecheck.";

    static final class App {
        final String packageName, label, version;
        final boolean gameGuardian, playLicense;
        App(String packageName, String label, String version, boolean playLicense) {
            this.packageName = packageName; this.label = label; this.version = version;
            this.gameGuardian = isGameGuardian(packageName, label);
            this.playLicense = playLicense;
        }
    }

    private VirtualSpace() { }

    static boolean isGameGuardian(String packageName, String label) {
        if (GAME_GUARDIAN.equals(packageName)) return true;
        String plain = label == null ? "" : Normalizer.normalize(label, Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
        return plain.contains("gameguardian");
    }

    /**
     * Google Play license protection cannot succeed inside the space: Play only answers for the
     * UID it installed, and here the caller is the Virtual Lab. The app shows the license screen
     * and exits. We only detect it to warn the user; it is never bypassed.
     */
    static boolean hasPlayLicense(PackageInfo info) {
        if (info == null || info.activities == null) return false;
        for (ActivityInfo activity : info.activities)
            if (activity != null && activity.name != null && activity.name.startsWith(PLAY_LICENSE_PREFIX)) return true;
        return false;
    }

    /** For an app installed on the phone. Unknown counts as not protected. */
    static boolean hasPlayLicense(Context context, String packageName) {
        try { return hasPlayLicense(context.getPackageManager().getPackageInfo(packageName, PackageManager.GET_ACTIVITIES)); }
        catch (PackageManager.NameNotFoundException | RuntimeException e) { return false; }
    }

    /** For an APK file chosen by the user. */
    static boolean hasPlayLicense(Context context, File apk) {
        try { return hasPlayLicense(context.getPackageManager().getPackageArchiveInfo(apk.getAbsolutePath(), PackageManager.GET_ACTIVITIES)); }
        catch (RuntimeException e) { return false; }
    }

    /**
     * Right after a cold start the engine's package service may not answer yet; its client then
     * falls back to the system package list and reports any phone app as installed. Always wait
     * for the real service and ask it directly.
     */
    static IBPackageManagerService service() throws Exception {
        Throwable failure = VirtualLabApplication.engineFailure();
        if (failure != null) throw new IllegalStateException(VirtualLabApplication.text(R.string.err_engine, String.valueOf(failure)), failure);
        long deadline = System.currentTimeMillis() + SERVICE_WAIT_MS;
        IBPackageManagerService service = BlackBoxCore.getBPackageManager().getService();
        while ((service == null || !service.asBinder().isBinderAlive()) && System.currentTimeMillis() < deadline) {
            Thread.sleep(250);
            service = BlackBoxCore.getBPackageManager().getService();
        }
        if (service == null || !service.asBinder().isBinderAlive())
            throw new IllegalStateException(VirtualLabApplication.text(R.string.err_service_timeout));
        return service;
    }

    static List<App> list(Context context) throws Exception {
        IBPackageManagerService service = service();
        List<PackageInfo> packages = service.getInstalledPackages(0, USER);
        List<App> apps = new ArrayList<>();
        if (packages == null) return apps;
        PackageManager host = context.getPackageManager();
        for (PackageInfo info : packages) {
            // Google Play Services and friends are infrastructure for guests, not user apps: keep them off the list.
            if (isGoogleInfra(info.packageName)) continue;
            String label = info.packageName;
            ApplicationInfo app = info.applicationInfo;
            if (app != null) {
                try { CharSequence loaded = app.loadLabel(host); if (loaded != null) label = loaded.toString(); }
                catch (RuntimeException ignored) { }
            }
            apps.add(new App(info.packageName, label, info.versionName == null ? "" : info.versionName,
                playLicenseInSpace(context, service, info.packageName)));
        }
        Collections.sort(apps, (a, b) -> a.gameGuardian != b.gameGuardian ? (a.gameGuardian ? -1 : 1)
            : a.label.compareToIgnoreCase(b.label));
        return apps;
    }

    private static boolean playLicenseInSpace(Context context, IBPackageManagerService service, String packageName) {
        try {
            if (hasPlayLicense(service.getPackageInfo(packageName, PackageManager.GET_ACTIVITIES, USER))) return true;
        } catch (Exception | LinkageError ignored) { }
        return hasPlayLicense(context, packageName);
    }

    static Drawable icon(Context context, String packageName) {
        try {
            PackageInfo info = service().getPackageInfo(packageName, 0, USER);
            if (info != null && info.applicationInfo != null) return info.applicationInfo.loadIcon(context.getPackageManager());
        } catch (Exception | LinkageError ignored) { }
        return null;
    }

    static boolean contains(String packageName) throws Exception {
        return service().isInstalled(packageName, USER);
    }

    /** Adds an app that is installed on the phone; the engine reads its APK from the system. */
    static void addInstalled(String packageName) throws Exception {
        IBPackageManagerService service = service();
        if (service.isInstalled(packageName, USER)) return;
        ApplicationInfo phone = BlackBoxCore.getContext().getPackageManager().getApplicationInfo(packageName, 0);
        List<File> parts = new ArrayList<>();
        parts.add(new File(phone.sourceDir));
        if (phone.splitSourceDirs != null) for (String split : phone.splitSourceDirs) parts.add(new File(split));
        requireSupported(parts.toArray(new File[0]));
        check(BlackBoxCore.get().installPackageAsUser(packageName, USER), packageName, service);
    }

    /** Adds an APK file; the engine keeps its own copy. */
    static String addFile(Context context, File apk) throws Exception {
        PackageInfo archive = context.getPackageManager().getPackageArchiveInfo(apk.getAbsolutePath(), PackageManager.GET_META_DATA);
        if (archive == null) throw new IllegalArgumentException(VirtualLabApplication.text(R.string.err_not_apk));
        // The store's own mark on an app delivered in parts. With native code inside, someone already joined the parts.
        if (archive.applicationInfo != null && archive.applicationInfo.metaData != null
            && archive.applicationInfo.metaData.getBoolean("com.android.vending.splits.required") && !hasNativeCode(apk))
            throw new KnownLimit(VirtualLabApplication.text(R.string.err_split_missing));
        requireSupported(apk);
        IBPackageManagerService service = service();
        check(BlackBoxCore.get().installPackageAsUser(apk, USER), archive.packageName, service);
        return archive.packageName;
    }

    /** Something Virtual GG cannot do, explained to the person; not an error to report. */
    static final class KnownLimit extends Exception { KnownLimit(String text) { super(text); } }

    private static void requireSupported(File... parts) throws KnownLimit {
        if (!top.niunaijun.blackbox.utils.AbiUtils.isSupport(parts)) throw new KnownLimit(VirtualLabApplication.text(R.string.err_only_32bit));
    }

    private static boolean hasNativeCode(File apk) {
        try (java.util.zip.ZipFile zip = new java.util.zip.ZipFile(apk)) {
            for (java.util.Enumeration<? extends java.util.zip.ZipEntry> all = zip.entries(); all.hasMoreElements(); )
                if (all.nextElement().getName().startsWith("lib/")) return true;
        } catch (java.io.IOException ignored) { }
        return false;
    }

    private static void check(InstallResult result, String packageName, IBPackageManagerService service) throws Exception {
        if (result == null) throw new IllegalStateException(VirtualLabApplication.text(R.string.err_install_no_answer));
        if (!result.success) throw new IllegalStateException(result.msg == null ? VirtualLabApplication.text(R.string.err_install_refused) : result.msg);
        if (!service.isInstalled(packageName, USER))
            throw new IllegalStateException(VirtualLabApplication.text(R.string.err_install_not_registered));
    }

    /** The APK an app points to is no longer on the phone (removed, or being replaced by the store). Data is kept. */
    static final class OriginalMissing extends Exception { }

    static void launch(String packageName) throws Exception {
        ErrorReport.appOpening(BlackBoxCore.getContext(), packageName);
        // The store moves the APK on every update; the engine record must follow it before the app opens.
        int sync = service().syncWithSystem(packageName);
        if (sync == BPackageManagerService.SYNC_MISSING) throw new OriginalMissing();
        if (sync == BPackageManagerService.SYNC_FAILED) throw new IllegalStateException(VirtualLabApplication.text(R.string.err_sync_failed));
        // The store also updates its own services, and the space uses the phone's copy of them.
        if (gmsInstalled()) for (String google : new String[]{GmsCore.GMS_PKG, GmsCore.GSF_PKG, GmsCore.VENDING_PKG})
            if (service().isInstalled(google, USER)) service().syncWithSystem(google);
        if (!BlackBoxCore.get().launchApk(packageName, USER))
            throw new IllegalStateException(VirtualLabApplication.text(R.string.err_no_launcher));
    }

    static void remove(String packageName) throws Exception {
        service();
        BlackBoxCore.get().uninstallPackageAsUser(packageName, USER);
        ErrorReport.appRemoved(BlackBoxCore.getContext(), packageName);
    }

    // --- Google Play Services inside the space, for guests that require it (e.g. Modern Combat) ---

    private static boolean isGoogleInfra(String packageName) {
        try { return GmsCore.isGoogleAppOrService(packageName); } catch (Throwable e) { return false; }
    }

    /** True when the phone has Google Play Services to mirror into the space. */
    static boolean gmsSupported() {
        try { return BlackBoxCore.get().isSupportGms(); } catch (Throwable e) { return false; }
    }

    /** True when Google Play Services is already present inside the space. */
    static boolean gmsInstalled() {
        try { return BlackBoxCore.get().isInstallGms(USER); } catch (Throwable e) { return false; }
    }

    /** Copies Google Play Services (and Play/GSF) from the phone into the space. Blocking. */
    static void installGms() throws Exception {
        IBPackageManagerService service = service();
        check(BlackBoxCore.get().installGms(USER), GmsCore.GMS_PKG, service);
    }

    static void removeGms() throws Exception {
        service();
        BlackBoxCore.get().uninstallGms(USER);
    }
}
