package br.com.virtuallab;

import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.content.res.*;
import android.os.*;
import android.view.*;
import dalvik.system.DexClassLoader;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.*;

/** Experimental local-Activity host, restricted to our ordinary separately-built fixture APK. */
final class GuestRuntime {
    static final String FIXTURE_PACKAGE = "br.com.virtuallab.fixture";
    private static Environment cached;

    static final class Environment {
        File apk, data, libraries;
        String hash, abi;
        PackageInfo info;
        Resources resources;
        DexClassLoader loader;
        Application application;
        final Instrumentation instrumentation = new Instrumentation();
        int nativeSeed;
    }
    static synchronized Environment prepare(Context context) throws Exception {
        File root = context.getDir("laboratory", Context.MODE_PRIVATE);
        File packages = new File(root, "packages"); mkdir(packages);
        File temporary = File.createTempFile("stage-", ".apk", packages);
        String hash;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream input = context.getAssets().open("laboratory.apk"); FileOutputStream output = new FileOutputStream(temporary)) {
                if (!temporary.setReadOnly()) throw new IOException("Cannot protect fixture APK");
                byte[] buffer = new byte[65536]; int length; long bytes = 0;
                while ((length = input.read(buffer)) != -1) {
                    if ((bytes += length) > 16L * 1024 * 1024) throw new IOException("Fixture exceeds size limit");
                    output.write(buffer, 0, length); digest.update(buffer, 0, length);
                }
                output.getFD().sync(); hash = hex(digest.digest());
            }
            File apk = new File(packages, hash + ".apk");
            if (apk.exists()) {
                if (!hash.equals(sha256(apk))) throw new IOException("Stored fixture hash mismatch");
            } else if (!temporary.renameTo(apk)) throw new IOException("Cannot publish fixture APK");
            if (cached != null && cached.hash.equals(hash)) return cached;
            PackageInfo info = context.getPackageManager().getPackageArchiveInfo(apk.getAbsolutePath(), PackageManager.GET_ACTIVITIES);
            if (info == null || !FIXTURE_PACKAGE.equals(info.packageName) || info.activities == null || info.activities.length != 1)
                throw new IOException("Unexpected fixture package or components");
            Environment env = new Environment(); env.apk = apk; env.hash = hash; env.info = info;
            env.data = new File(root, "data/" + FIXTURE_PACKAGE); mkdir(env.data);
            env.libraries = new File(root, "native/" + hash); mkdir(env.libraries);
            env.abi = extractLibrary(apk, env.libraries);
            ApplicationInfo app = info.applicationInfo;
            app.sourceDir = apk.getAbsolutePath(); app.publicSourceDir = apk.getAbsolutePath();
            app.dataDir = env.data.getAbsolutePath(); app.nativeLibraryDir = env.libraries.getAbsolutePath();
            app.uid = android.os.Process.myUid();
            env.resources = context.getPackageManager().getResourcesForApplication(app);
            env.loader = new DexClassLoader(apk.getAbsolutePath(), context.getCodeCacheDir().getAbsolutePath(),
                env.libraries.getAbsolutePath(), context.getClassLoader().getParent());
            GuestContext applicationContext = new GuestContext(context.getApplicationContext(), env);
            Class<?> applicationClass = env.loader.loadClass(app.className == null ? Application.class.getName() : app.className);
            env.application = Instrumentation.newApplication(applicationClass, applicationContext);
            env.instrumentation.callApplicationOnCreate(env.application);
            if (!Boolean.TRUE.equals(applicationClass.getMethod("ready").invoke(env.application)))
                throw new IOException("Application.onCreate was not observed");
            env.nativeSeed = (Integer)env.loader.loadClass(FIXTURE_PACKAGE + ".NativeSeed").getMethod("value").invoke(null);
            if (env.nativeSeed != 42) throw new IOException("Native seed mismatch");
            cached = env; return env;
        } finally { temporary.delete(); }
    }
    static Activity createActivity(Activity host, Environment env, Bundle restored) throws Exception {
        ActivityInfo info = env.info.activities[0];
        Class<?> type = env.loader.loadClass(info.name);
        if (type.getClassLoader() != env.loader || !Activity.class.isAssignableFrom(type))
            throw new IOException("Activity did not come from the fixture class loader");
        Context base = new GuestContext(host, env);
        Intent launch = new Intent(Intent.ACTION_MAIN).setComponent(new ComponentName(FIXTURE_PACKAGE, info.name));
        // Public API intended for local Activity tests: deliberately not a complete system Activity runtime.
        Activity guest = env.instrumentation.newActivity(type, base,
            host.getWindow().getAttributes().token, env.application, launch, info, "Laboratório", null, null, null);
        if (info.getThemeResource() != 0) guest.setTheme(info.getThemeResource());
        env.instrumentation.callActivityOnCreate(guest, restored);
        return guest;
    }
    static View takeContent(Activity guest) throws IOException {
        ViewGroup content = guest.findViewById(android.R.id.content);
        if (content == null || content.getChildCount() != 1) throw new IOException("Fixture did not create a single content root");
        View view = content.getChildAt(0); content.removeView(view); return view;
    }
    private static String extractLibrary(File apk, File folder) throws Exception {
        String[] candidates = android.os.Process.is64Bit() ? Build.SUPPORTED_64_BIT_ABIS : Build.SUPPORTED_32_BIT_ABIS;
        try (ZipFile zip = new ZipFile(apk)) {
            for (String abi : candidates) {
                ZipEntry entry = zip.getEntry("lib/" + abi + "/liblabseed.so");
                if (entry == null) continue;
                File library = new File(folder, "liblabseed.so");
                if (!library.exists()) {
                    File stage = File.createTempFile("seed-", ".so", folder);
                    try {
                        try (InputStream input = zip.getInputStream(entry); FileOutputStream output = new FileOutputStream(stage)) {
                            if (!stage.setReadOnly()) throw new IOException("Cannot protect native fixture");
                            byte[] buffer = new byte[16384]; int count; long total = 0;
                            while ((count = input.read(buffer)) != -1) {
                                if ((total += count) > 2L * 1024 * 1024) throw new IOException("Native fixture too large");
                                output.write(buffer, 0, count);
                            }
                            output.getFD().sync();
                        }
                        if (!stage.renameTo(library)) throw new IOException("Cannot publish native fixture");
                    } finally { stage.delete(); }
                }
                return abi;
            }
        }
        throw new IOException("Fixture does not contain a library for this process ABI");
    }
    static String sha256(File file) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream input = new FileInputStream(file)) {
            byte[] buffer = new byte[65536]; int count;
            while ((count = input.read(buffer)) != -1) digest.update(buffer, 0, count);
        }
        return hex(digest.digest());
    }
    private static String hex(byte[] bytes) {
        StringBuilder result = new StringBuilder(); for (byte value : bytes) result.append(String.format(Locale.ROOT, "%02x", value & 255)); return result.toString();
    }
    private static void mkdir(File folder) throws IOException {
        if (!folder.isDirectory() && !folder.mkdirs()) throw new IOException("Cannot create fixture storage");
    }
    private static final class GuestContext extends ContextWrapper {
        private final Environment env;
        private Resources.Theme theme;
        GuestContext(Context base, Environment env) { super(base); this.env = env; }
        @Override public Resources getResources() { return env.resources; }
        @Override public AssetManager getAssets() { return env.resources.getAssets(); }
        @Override public ClassLoader getClassLoader() { return env.loader; }
        @Override public String getPackageName() { return FIXTURE_PACKAGE; }
        @Override public ApplicationInfo getApplicationInfo() { return env.info.applicationInfo; }
        @Override public Context getApplicationContext() { return env.application == null ? this : env.application; }
        @Override public Resources.Theme getTheme() {
            if (theme == null) { theme = env.resources.newTheme(); theme.applyStyle(android.R.style.Theme_Material_NoActionBar, true); }
            return theme;
        }
        @Override public void setTheme(int resource) { getTheme().applyStyle(resource, true); }
        @Override public Object getSystemService(String name) {
            if (LAYOUT_INFLATER_SERVICE.equals(name)) return LayoutInflater.from(getBaseContext()).cloneInContext(this);
            return super.getSystemService(name);
        }
        @Override public File getDataDir() { return env.data; }
        @Override public File getFilesDir() { File file = new File(env.data, "files"); file.mkdirs(); return file; }
        @Override public File getCacheDir() { File file = new File(env.data, "cache"); file.mkdirs(); return file; }
        @Override public SharedPreferences getSharedPreferences(String name, int mode) {
            return getBaseContext().getSharedPreferences("vlguest." + FIXTURE_PACKAGE + "." + name, Context.MODE_PRIVATE);
        }
        @Override public File getFileStreamPath(String name) {
            if (name.contains("/") || name.equals("..")) throw new IllegalArgumentException("Invalid private file name");
            return new File(getFilesDir(), name);
        }
        @Override public FileInputStream openFileInput(String name) throws FileNotFoundException { return new FileInputStream(getFileStreamPath(name)); }
        @Override public FileOutputStream openFileOutput(String name, int mode) throws FileNotFoundException {
            return new FileOutputStream(getFileStreamPath(name), (mode & Context.MODE_APPEND) != 0);
        }
        @Override public boolean deleteFile(String name) { return getFileStreamPath(name).delete(); }
        @Override public String[] fileList() { String[] files = getFilesDir().list(); return files == null ? new String[0] : files; }
    }
}
