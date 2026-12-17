package br.com.virtuallab;
import android.content.*;
import android.content.pm.*;
import android.graphics.drawable.Drawable;
final class CatalogIcons {
 static Drawable load(Context context, ApkCatalog.Entry entry) {
  try {
   ApkCatalog.PackageFiles files = new ApkCatalog(context).open(entry.id, false);
   PackageManager pm = context.getPackageManager();
   PackageInfo info = pm.getPackageArchiveInfo(files.files.get(0).getAbsolutePath(), 0);
   if(info == null || info.applicationInfo == null) return null;
   files.apply(info.applicationInfo);
   return pm.getResourcesForApplication(info.applicationInfo).getDrawable(info.applicationInfo.icon, null);
  } catch(Exception error) { return null; }
 }
}
