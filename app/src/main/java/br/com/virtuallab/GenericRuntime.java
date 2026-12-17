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

/** Experimental local-Activity host, using a verified package snapshot. */
final class GenericRuntime {
    private static Environment cached;

    static final class Environment {
        File apk, data, libraries;
        String hash, abi, activityName;
        PackageInfo info;
        Resources resources;
        DexClassLoader loader;
        Application application;
        GuestPackageManager packages;
        final Instrumentation instrumentation = new Instrumentation();
    }
    static synchronized Environment prepare(Context context, String id) throws Exception {
        if (cached != null && cached.hash.equals(id)) return cached;
        ApkCatalog.PackageFiles files = new ApkCatalog(context).open(id, true);
        File apk = files.files.get(0);
        PackageInfo info = context.getPackageManager().getPackageArchiveInfo(apk.getAbsolutePath(), PackageManager.GET_ACTIVITIES | PackageManager.GET_RECEIVERS | PackageManager.GET_SERVICES
                | PackageManager.GET_PROVIDERS | PackageManager.GET_META_DATA | PackageManager.GET_INSTRUMENTATION
                | PackageManager.MATCH_DISABLED_COMPONENTS);
        if (info == null || info.activities == null) throw new IOException("APK sem Activity disponível");
        Environment env = new Environment(); env.apk = apk; env.hash = id; env.info = info;
        ApplicationInfo baseInfo = new ApplicationInfo(info.applicationInfo);
        baseInfo.sourceDir = apk.getAbsolutePath(); baseInfo.publicSourceDir = baseInfo.sourceDir;
        env.activityName = launcher(context.getPackageManager().getResourcesForApplication(baseInfo), info.packageName);
        ApplicationInfo app = files.apply(info.applicationInfo);
        if(app.minSdkVersion > Build.VERSION.SDK_INT) throw new IOException("Android mínimo incompatível");
        env.data = new File(context.getDir("app-guests", 0), "data/" + info.packageName); mkdir(env.data);
        env.libraries = new File(context.getDir("app-guests", 0), "native/" + id); mkdir(env.libraries);
        env.abi = extractLibraries(files.files, env.libraries);
        app.dataDir = env.data.getAbsolutePath(); app.nativeLibraryDir = env.libraries.getAbsolutePath(); app.uid = android.os.Process.myUid();
        env.resources = context.getPackageManager().getResourcesForApplication(app);
        StringBuilder dex = new StringBuilder(); for(File part: files.files) { if(dex.length()>0) dex.append(File.pathSeparator); dex.append(part.getAbsolutePath()); }
        env.loader = new DexClassLoader(dex.toString(), context.getCodeCacheDir().getAbsolutePath(), env.libraries.getAbsolutePath(), context.getClassLoader().getParent());
        env.packages = new GuestPackageManager(context.getPackageManager(), info);
        GuestContext base = new GuestContext(context.getApplicationContext(), env);
        Class<?> type = env.loader.loadClass(app.className == null ? Application.class.getName() : app.className);
        env.application = Instrumentation.newApplication(type, base);
        env.instrumentation.callApplicationOnCreate(env.application);
        cached = env; return env;
    }
    private static String launcher(Resources resources, String pkg) throws Exception {
        String ns = "http://schemas.android.com/apk/res/android";
            try(android.content.res.XmlResourceParser xml = resources.getAssets().openXmlResourceParser("AndroidManifest.xml")) {
                String selected=null, candidate=null, target=null; boolean main=false, category=false, base=false;
                for(int event=xml.next(); event!=org.xmlpull.v1.XmlPullParser.END_DOCUMENT; event=xml.next()) {
                    String tag=xml.getName();
                    if(event==org.xmlpull.v1.XmlPullParser.START_TAG) {
                        if("manifest".equals(tag)) { base=pkg.equals(xml.getAttributeValue(null,"package")) && android.text.TextUtils.isEmpty(xml.getAttributeValue(null,"split")); if(!base) break; }
                        if("property".equals(tag) && "android.content.PROPERTY_REQUIRE_SECURE_ENV".equals(xml.getAttributeValue(ns,"name")) && xml.getAttributeBooleanValue(ns,"value",false)) throw new SecurityException("Aplicativo exige ambiente seguro: execução virtual não suportada");
                        if("activity".equals(tag)||"activity-alias".equals(tag)) { candidate=xml.getAttributeValue(ns,"name"); target=xml.getAttributeValue(ns,"targetActivity"); main=false;category=false; }
                        if("action".equals(tag) && Intent.ACTION_MAIN.equals(xml.getAttributeValue(ns,"name"))) main=true;
                        if("category".equals(tag) && Intent.CATEGORY_LAUNCHER.equals(xml.getAttributeValue(ns,"name"))) category=true;
                    }
                    if(event==org.xmlpull.v1.XmlPullParser.END_TAG && ("activity".equals(tag)||"activity-alias".equals(tag))) {
                        if(main && category && selected==null) { String name=target==null?candidate:target; selected=name.startsWith(".")?pkg+name:name.contains(".")?name:pkg+"."+name; } candidate=null;
                    }
                }
                if(selected!=null)return selected;
            }
        throw new IOException("Activity de abertura não localizada no manifesto");
    }
    private static String extractLibraries(List<File> files, File folder) throws Exception {
        String[] candidates=android.os.Process.is64Bit()?Build.SUPPORTED_64_BIT_ABIS:Build.SUPPORTED_32_BIT_ABIS;
        boolean nativeCode=false;
        for(String abi:candidates) {
            boolean found=false;
            for(File file:files) try(ZipFile zip=new ZipFile(file)) {
                Enumeration<? extends ZipEntry> entries=zip.entries();
                while(entries.hasMoreElements()) {
                    ZipEntry entry=entries.nextElement(); String name=entry.getName();
                    if(name.startsWith("lib/") && name.endsWith(".so")) nativeCode=true;
                    String prefix="lib/"+abi+"/";
                    if(!name.startsWith(prefix)||!name.endsWith(".so")) continue;
                    String leaf=name.substring(prefix.length()); if(leaf.contains("/")||leaf.contains("..")) throw new IOException("Biblioteca inválida");
                    File out=new File(folder,leaf); if(out.exists()) { found=true;continue; }
                    try(InputStream input=zip.getInputStream(entry); FileOutputStream output=new FileOutputStream(out)) {
                        out.setReadOnly(); byte[] buffer=new byte[65536];int n;long size=0;
                        while((n=input.read(buffer))!=-1) { if((size+=n)>268435456L) throw new IOException("Biblioteca grande demais");output.write(buffer,0,n); } output.getFD().sync();
                    } found=true;
                }
            }
            if(found)return abi;
        }
        if(nativeCode)throw new IOException("Bibliotecas nativas incompatíveis com processo de 64 bits");
        return "Java";
    }
    static ActivityInfo resolveActivity(Environment env, ComponentName component) {
        if (component == null || !env.info.packageName.equals(component.getPackageName())) return null;
        for (ActivityInfo item : env.info.activities) {
            if (item.name.equals(component.getClassName()) && env.packages.isEnabled(component, item.enabled)) return item;
        }
        return null;
    }

    static Activity createActivity(Activity host, Environment env, Bundle restored, Intent requested, boolean returnThroughWindowToken) throws Exception {
        Intent launch = requested == null ? new Intent(Intent.ACTION_MAIN)
            .setComponent(new ComponentName(env.info.packageName, env.activityName)) : requested;
        ActivityInfo info = resolveActivity(env, launch.getComponent());
        if (info == null) throw new IOException("Activity não disponível no APK copiado");
        Class<?> type = env.loader.loadClass(info.name);
        if (type.getClassLoader() != env.loader || !Activity.class.isAssignableFrom(type))
            throw new IOException("Activity did not come from the guest class loader");
        Context base = new GuestContext(host, env);
        // Public API intended for local Activity tests: deliberately not a complete system Activity runtime.
        Activity guest = env.instrumentation.newActivity(type, base,
            host.getWindow().getAttributes().token, env.application, launch, info, "Laboratório", returnThroughWindowToken ? null : host, null, null);
        if (info.getThemeResource() != 0) guest.setTheme(info.getThemeResource());
        env.instrumentation.callActivityOnCreate(guest, restored);
        return guest;
    }
    static View guestDecor(Activity guest) throws IOException {
        View decor = guest.getWindow().getDecorView();
        if (decor.getParent() != null) throw new IOException("A janela convidada já possui um pai");
        return decor;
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
        if (!folder.isDirectory() && !folder.mkdirs()) throw new IOException("Cannot create guest storage");
    }
    private static final class GuestContext extends ContextWrapper {
        private final Environment env;
        private final Resources resources;
        private Resources.Theme theme;

        GuestContext(Context base, Environment env) {
            this(base, env, env.resources);
        }

        private GuestContext(Context base, Environment env, Resources resources) {
            super(base);
            this.env = env;
            this.resources = resources;
        }

        @Override public Context createConfigurationContext(Configuration override) {
            Context configuredBase = getBaseContext().createConfigurationContext(override);
            Configuration merged = new Configuration(resources.getConfiguration());
            merged.updateFrom(override);
            Resources configured = new Resources(resources.getAssets(), resources.getDisplayMetrics(), merged);
            return new GuestContext(configuredBase, env, configured);
        }
        @Override public void startActivity(Intent intent) {
            if (getBaseContext() instanceof GenericHostActivity) {
                ((GenericHostActivity) getBaseContext()).openGuestActivity(intent);
                return;
            }
            throw new UnsupportedOperationException("A abertura exige uma tela convidada ativa");
        }
        @Override public void startActivity(Intent intent, Bundle options) { startActivity(intent); }
        @Override public ComponentName startService(Intent intent) { throw new UnsupportedOperationException("Serviços ainda não virtualizados"); }
        @Override public ComponentName startForegroundService(Intent intent) { return startService(intent); }
        // A service unavailable to the guest follows Context.bindService's normal failure contract.
        @Override public boolean bindService(Intent intent, ServiceConnection connection, int flags) { return false; }
        @Override public boolean bindService(Intent intent, ServiceConnection connection, BindServiceFlags flags) { return false; }
        @Override public boolean bindService(Intent intent, int flags, java.util.concurrent.Executor executor, ServiceConnection connection) { return false; }
        @Override public boolean bindService(Intent intent, BindServiceFlags flags, java.util.concurrent.Executor executor, ServiceConnection connection) { return false; }
        @Override public void unbindService(ServiceConnection connection) { }
        @Override public void sendBroadcast(Intent intent) { throw new UnsupportedOperationException("Broadcast ainda não virtualizado"); }
        @Override public File getNoBackupFilesDir() { File f=new File(env.data,"no_backup");f.mkdirs();return f; }
        @Override public File getCodeCacheDir() { File f=new File(env.data,"code_cache");f.mkdirs();return f; }
        @Override public File getDatabasePath(String name) { if(name.contains("/")||name.equals(".."))throw new IllegalArgumentException();File dir=new File(env.data,"databases");dir.mkdirs();return new File(dir,name); }
        @Override public android.database.sqlite.SQLiteDatabase openOrCreateDatabase(String name,int mode,android.database.sqlite.SQLiteDatabase.CursorFactory factory) {return android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(getDatabasePath(name),factory);}
        @Override public android.database.sqlite.SQLiteDatabase openOrCreateDatabase(String name,int mode,android.database.sqlite.SQLiteDatabase.CursorFactory factory,android.database.DatabaseErrorHandler handler) {return android.database.sqlite.SQLiteDatabase.openOrCreateDatabase(getDatabasePath(name).getPath(),factory,handler);}
        @Override public boolean deleteDatabase(String name) { return android.database.sqlite.SQLiteDatabase.deleteDatabase(getDatabasePath(name)); }
        @Override public PackageManager getPackageManager() { return env.packages; }
        @Override public Resources getResources() { return resources; }
        @Override public AssetManager getAssets() { return resources.getAssets(); }
        @Override public ClassLoader getClassLoader() { return env.loader; }
        @Override public String getPackageName() { return env.info.packageName; }
        @Override public ApplicationInfo getApplicationInfo() { return env.info.applicationInfo; }
        @Override public Context getApplicationContext() { return env.application == null ? this : env.application; }
        @Override public Resources.Theme getTheme() {
            if (theme == null) { theme = resources.newTheme(); theme.applyStyle(env.info.applicationInfo.theme == 0 ? android.R.style.Theme_Material_NoActionBar : env.info.applicationInfo.theme, true); }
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
            return getBaseContext().getSharedPreferences("vlguest." + env.info.packageName + "." + name, Context.MODE_PRIVATE);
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
