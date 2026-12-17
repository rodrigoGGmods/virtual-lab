package br.com.virtuallab;

import android.content.*;
import android.content.pm.*;
import java.text.Collator;
import java.util.*;

/** Visible launcher apps only; no QUERY_ALL_PACKAGES permission or external inventory export. */
final class InstalledApps {
    static final class Item {
        final String packageName, label, version;
        final boolean split;
        final int splitCount;
        Item(String packageName, String label, String version, int splitCount) {
            this.packageName = packageName; this.label = label; this.version = version;
            this.splitCount = splitCount; this.split = splitCount > 0;
        }
    }
    static android.graphics.drawable.Drawable icon(Context context, String packageName) {
        try { return context.getPackageManager().getApplicationIcon(packageName); }
        catch (Exception error) { return null; }
    }
    static List<Item> list(Context context) {
        PackageManager manager = context.getPackageManager();
        Intent launcher = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        Map<String, Item> unique = new HashMap<>();
        for (ResolveInfo resolved : manager.queryIntentActivities(launcher, 0)) {
            if (resolved.activityInfo == null) continue;
            String name = resolved.activityInfo.packageName;
            if (unique.containsKey(name)) continue;
            try {
                PackageInfo info = manager.getPackageInfo(name, 0);
                ApplicationInfo app = info.applicationInfo;
                if (app == null || !app.enabled) continue;
                String label = manager.getApplicationLabel(app).toString().replaceAll("[\\p{Cntrl}]", " ");
                if (label.length() > 256) label = label.substring(0, 256);
                int count = app.splitSourceDirs == null ? 0 : app.splitSourceDirs.length;
                unique.put(name, new Item(name, label, info.versionName == null ? "sem nome" : info.versionName, count));
            } catch (PackageManager.NameNotFoundException | SecurityException ignored) { }
        }
        List<Item> result = new ArrayList<>(unique.values());
        Collator order = Collator.getInstance();
        result.sort((a, b) -> { int label = order.compare(a.label, b.label); return label != 0 ? label : a.packageName.compareTo(b.packageName); });
        return result;
    }
}
