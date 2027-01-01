package br.com.virtuallab;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.StatFs;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import top.niunaijun.blackbox.core.env.BEnvironment;

/**
 * Big game files (OBB) that Google Play saves next to the app, in Android/obb/PACKAGE. Inside the space Google Play does
 * not deliver them, so they are copied from the game installed on the phone. Since Android 11 that folder only opens to
 * apps the person allowed to install apps, and only with the storage permission; the phone's files are never changed.
 */
final class ObbFiles {
    /** Play's own naming: main.VERSION.PACKAGE.obb and patch.VERSION.PACKAGE.obb. */
    private static final Pattern NAME = Pattern.compile("(main|patch)\\.(\\d+)\\.([A-Za-z][A-Za-z0-9_.]*)\\.obb");
    private static final String PART = ".vggpart";
    private static final long SPARE = 300L * 1024 * 1024;

    interface Progress { void at(int percent); }

    static final class NoSpace extends Exception {
        final long needed;
        NoSpace(long needed) { super("needs " + needed + " bytes"); this.needed = needed; }
    }

    private ObbFiles() { }

    /** Package an OBB file belongs to, from its name, or null. */
    static String packageOf(String fileName) {
        Matcher match = NAME.matcher(fileName == null ? "" : fileName);
        return match.matches() ? match.group(3) : null;
    }

    private static File phoneFolder(String packageName) {
        return new File(android.os.Environment.getExternalStorageDirectory(), "Android/obb/" + packageName);
    }
    private static File spaceFolder(String packageName) { return BEnvironment.getExternalObbDir(packageName, VirtualSpace.USER); }

    static boolean storageAllowed(Context context) {
        return context.checkSelfPermission(android.Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED;
    }
    static boolean installAllowed(Context context) {
        return Build.VERSION.SDK_INT < 30 || context.getPackageManager().canRequestPackageInstalls();
    }
    static boolean allowed(Context context) { return storageAllowed(context) && installAllowed(context); }

    /** Allowed is not enough on Android 11+: a process started before that keeps seeing the folder closed. */
    static boolean readable(Context context) {
        return allowed(context) && (Build.VERSION.SDK_INT < 30 || phoneFolder("").list() != null);
    }

    /** For the report: files on the phone / in the space. */
    static String describe(Context context, String packageName) {
        String[] phone = phoneFolder(packageName).list(), space = spaceFolder(packageName).list();
        return (readable(context) ? "phone " + (phone == null ? 0 : phone.length) : "phone not readable") + ", space " + (space == null ? 0 : space.length);
    }

    /** Files of the phone's game that the space lacks or has in another size. */
    static List<File> missing(File phone, File space) {
        List<File> missing = new ArrayList<>();
        File[] files = phone.listFiles();
        if (files != null) for (File file : files) {
            if (!file.isFile() || !file.getName().endsWith(".obb")) continue;
            if (new File(space, file.getName()).length() != file.length()) missing.add(file);
        }
        return missing;
    }

    /** Brings the game's files up to date. Blocking. Returns how many were copied. */
    static int sync(Context context, String packageName, Progress progress) throws IOException, NoSpace {
        if (!allowed(context)) return 0;
        return sync(phoneFolder(packageName), spaceFolder(packageName), packageName, progress);
    }

    static synchronized int sync(File phone, File space, String packageName, Progress progress) throws IOException, NoSpace {
        List<File> missing = missing(phone, space);
        if (missing.isEmpty()) return 0;
        long total = 0, done = 0;
        for (File file : missing) total += file.length();
        prepare(space, total);
        for (File file : missing) {
            try (InputStream in = new FileInputStream(file)) { done = copy(in, new File(space, file.getName()), file.length(), done, total, progress); }
        }
        // A new version of the game brings new names; the copies of the old ones would only take space.
        File[] copies = space.listFiles();
        if (copies != null) for (File copy : copies)
            //noinspection ResultOfMethodCallIgnored
            if (packageName.equals(packageOf(copy.getName())) && !new File(phone, copy.getName()).isFile()) copy.delete();
        return missing.size();
    }

    /** An .obb file the person picked, for a game that did not come from the phone. */
    static void importFile(InputStream in, String name, long length, Progress progress) throws IOException, NoSpace {
        File space = spaceFolder(packageOf(name));
        prepare(space, Math.max(length, 0));
        copy(in, new File(space, name), length, 0, length, progress);
    }

    private static void prepare(File space, long needed) throws IOException, NoSpace {
        if (!space.isDirectory() && !space.mkdirs() && !space.isDirectory()) throw new IOException("folder not created");
        File[] old = space.listFiles((dir, name) -> name.endsWith(PART));
        if (old != null) for (File file : old)
            //noinspection ResultOfMethodCallIgnored
            file.delete(); // a copy that was cut
        long free = free(space);
        if (free >= 0 && free < needed + SPARE) throw new NoSpace(needed + SPARE);
    }
    private static long free(File folder) {
        try { return new StatFs(folder.getPath()).getAvailableBytes(); } catch (RuntimeException e) { return -1; }
    }

    /** Under a temporary name until complete: the game must never find half a file. */
    private static long copy(InputStream in, File target, long length, long done, long total, Progress progress) throws IOException {
        File part = new File(target.getPath() + PART);
        long start = done;
        try {
            try (OutputStream out = new FileOutputStream(part)) {
                byte[] buffer = new byte[1024 * 1024]; int percent = -1;
                for (int n; (n = in.read(buffer)) > 0; ) {
                    out.write(buffer, 0, n); done += n;
                    int now = total <= 0 ? -1 : (int) Math.min(100, done * 100 / total);
                    if (now != percent && progress != null) progress.at(percent = now);
                }
            }
            if (length > 0 && done - start != length) throw new IOException("copy is incomplete");
            //noinspection ResultOfMethodCallIgnored
            target.delete();
            if (!part.renameTo(target)) throw new IOException("copy not finished");
            return done;
        } finally {
            //noinspection ResultOfMethodCallIgnored
            part.delete();
        }
    }
}
