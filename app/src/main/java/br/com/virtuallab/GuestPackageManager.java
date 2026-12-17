package br.com.virtuallab;

import android.content.ComponentName;
import android.content.pm.PackageManager;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** SDK PackageManager adapter with component state confined to one copied package. */
@SuppressWarnings("deprecation")
final class GuestPackageManager extends PackageManager {
    private final PackageManager platform;
    private final String packageName;
    private final Set<String> components = new HashSet<>();
    private final ConcurrentHashMap<ComponentName, Integer> componentStates = new ConcurrentHashMap<>();

    GuestPackageManager(PackageManager platform, android.content.pm.PackageInfo info) {
        this.platform = platform;
        this.packageName = info.packageName;
        addComponents(info.activities);
        addComponents(info.receivers);
        addComponents(info.services);
        addComponents(info.providers);
    }

    private void addComponents(android.content.pm.ComponentInfo[] declared) {
        if (declared == null) return;
        for (android.content.pm.ComponentInfo component : declared) components.add(component.name);
    }

    private boolean owns(ComponentName component) {
        return component != null && packageName.equals(component.getPackageName());
    }

    @Override public void setComponentEnabledSetting(ComponentName component, int state, int flags) {
        if (!owns(component)) throw new SecurityException("A cópia só pode alterar seus próprios componentes");
        if (!components.contains(component.getClassName())) throw new IllegalArgumentException("Componente ausente no APK copiado");
        if (state < COMPONENT_ENABLED_STATE_DEFAULT || state > COMPONENT_ENABLED_STATE_DISABLED) {
            throw new IllegalArgumentException("Estado de componente inválido");
        }
        if (state == COMPONENT_ENABLED_STATE_DEFAULT) componentStates.remove(component);
        else componentStates.put(component, state);
    }

    @Override public int getComponentEnabledSetting(ComponentName component) {
        return owns(component) ? componentStates.getOrDefault(component, COMPONENT_ENABLED_STATE_DEFAULT)
            : platform.getComponentEnabledSetting(component);
    }

    boolean isEnabled(ComponentName component, boolean manifestDefault) {
        int state = getComponentEnabledSetting(component);
        return state == COMPONENT_ENABLED_STATE_DEFAULT ? manifestDefault : state == COMPONENT_ENABLED_STATE_ENABLED;
    }

    @Override public android.content.pm.InstallSourceInfo getInstallSourceInfo(String name)
            throws NameNotFoundException {
        return platform.getInstallSourceInfo(name);
    }

    // Read-only SDK methods use the normal Android service. Mutations outside copied
    // component state are unavailable to the guest.
    @Override public android.content.pm.PackageInfo getPackageInfo(java.lang.String arg0, int arg1) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getPackageInfo(arg0, arg1);
    }
    @Override public android.content.pm.PackageInfo getPackageInfo(android.content.pm.VersionedPackage arg0, int arg1) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getPackageInfo(arg0, arg1);
    }
    @Override public java.lang.String[] currentToCanonicalPackageNames(java.lang.String[] arg0) {
        return platform.currentToCanonicalPackageNames(arg0);
    }
    @Override public java.lang.String[] canonicalToCurrentPackageNames(java.lang.String[] arg0) {
        return platform.canonicalToCurrentPackageNames(arg0);
    }
    @Override public android.content.Intent getLaunchIntentForPackage(java.lang.String arg0) {
        return platform.getLaunchIntentForPackage(arg0);
    }
    @Override public android.content.Intent getLeanbackLaunchIntentForPackage(java.lang.String arg0) {
        return platform.getLeanbackLaunchIntentForPackage(arg0);
    }
    @Override public int[] getPackageGids(java.lang.String arg0) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getPackageGids(arg0);
    }
    @Override public int[] getPackageGids(java.lang.String arg0, int arg1) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getPackageGids(arg0, arg1);
    }
    @Override public int getPackageUid(java.lang.String arg0, int arg1) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getPackageUid(arg0, arg1);
    }
    @Override public android.content.pm.PermissionInfo getPermissionInfo(java.lang.String arg0, int arg1) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getPermissionInfo(arg0, arg1);
    }
    @Override public java.util.List<android.content.pm.PermissionInfo> queryPermissionsByGroup(java.lang.String arg0, int arg1) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.queryPermissionsByGroup(arg0, arg1);
    }
    @Override public android.content.pm.PermissionGroupInfo getPermissionGroupInfo(java.lang.String arg0, int arg1) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getPermissionGroupInfo(arg0, arg1);
    }
    @Override public java.util.List<android.content.pm.PermissionGroupInfo> getAllPermissionGroups(int arg0) {
        return platform.getAllPermissionGroups(arg0);
    }
    @Override public android.content.pm.ApplicationInfo getApplicationInfo(java.lang.String arg0, int arg1) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getApplicationInfo(arg0, arg1);
    }
    @Override public android.content.pm.ActivityInfo getActivityInfo(android.content.ComponentName arg0, int arg1) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getActivityInfo(arg0, arg1);
    }
    @Override public android.content.pm.ActivityInfo getReceiverInfo(android.content.ComponentName arg0, int arg1) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getReceiverInfo(arg0, arg1);
    }
    @Override public android.content.pm.ServiceInfo getServiceInfo(android.content.ComponentName arg0, int arg1) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getServiceInfo(arg0, arg1);
    }
    @Override public android.content.pm.ProviderInfo getProviderInfo(android.content.ComponentName arg0, int arg1) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getProviderInfo(arg0, arg1);
    }
    @Override public java.util.List<android.content.pm.PackageInfo> getInstalledPackages(int arg0) {
        return platform.getInstalledPackages(arg0);
    }
    @Override public java.util.List<android.content.pm.PackageInfo> getPackagesHoldingPermissions(java.lang.String[] arg0, int arg1) {
        return platform.getPackagesHoldingPermissions(arg0, arg1);
    }
    @Override public int checkPermission(java.lang.String arg0, java.lang.String arg1) {
        return platform.checkPermission(arg0, arg1);
    }
    @Override public boolean isPermissionRevokedByPolicy(java.lang.String arg0, java.lang.String arg1) {
        return platform.isPermissionRevokedByPolicy(arg0, arg1);
    }
    @Override public boolean addPermission(android.content.pm.PermissionInfo arg0) {
        throw new UnsupportedOperationException("Operação indisponível para a cópia");
    }
    @Override public boolean addPermissionAsync(android.content.pm.PermissionInfo arg0) {
        throw new UnsupportedOperationException("Operação indisponível para a cópia");
    }
    @Override public void removePermission(java.lang.String arg0) {
        throw new UnsupportedOperationException("Operação indisponível para a cópia");
    }
    @Override public int checkSignatures(java.lang.String arg0, java.lang.String arg1) {
        return platform.checkSignatures(arg0, arg1);
    }
    @Override public int checkSignatures(int arg0, int arg1) {
        return platform.checkSignatures(arg0, arg1);
    }
    @Override public java.lang.String[] getPackagesForUid(int arg0) {
        return platform.getPackagesForUid(arg0);
    }
    @Override public java.lang.String getNameForUid(int arg0) {
        return platform.getNameForUid(arg0);
    }
    @Override public java.util.List<android.content.pm.ApplicationInfo> getInstalledApplications(int arg0) {
        return platform.getInstalledApplications(arg0);
    }
    @Override public boolean isInstantApp() {
        return platform.isInstantApp();
    }
    @Override public boolean isInstantApp(java.lang.String arg0) {
        return platform.isInstantApp(arg0);
    }
    @Override public int getInstantAppCookieMaxBytes() {
        return platform.getInstantAppCookieMaxBytes();
    }
    @Override public byte[] getInstantAppCookie() {
        return platform.getInstantAppCookie();
    }
    @Override public void clearInstantAppCookie() {
        throw new UnsupportedOperationException("Operação indisponível para a cópia");
    }
    @Override public void updateInstantAppCookie(byte[] arg0) {
        throw new UnsupportedOperationException("Operação indisponível para a cópia");
    }
    @Override public java.lang.String[] getSystemSharedLibraryNames() {
        return platform.getSystemSharedLibraryNames();
    }
    @Override public java.util.List<android.content.pm.SharedLibraryInfo> getSharedLibraries(int arg0) {
        return platform.getSharedLibraries(arg0);
    }
    @Override public android.content.pm.ChangedPackages getChangedPackages(int arg0) {
        return platform.getChangedPackages(arg0);
    }
    @Override public android.content.pm.FeatureInfo[] getSystemAvailableFeatures() {
        return platform.getSystemAvailableFeatures();
    }
    @Override public boolean hasSystemFeature(java.lang.String arg0) {
        return platform.hasSystemFeature(arg0);
    }
    @Override public boolean hasSystemFeature(java.lang.String arg0, int arg1) {
        return platform.hasSystemFeature(arg0, arg1);
    }
    @Override public android.content.pm.ResolveInfo resolveActivity(android.content.Intent arg0, int arg1) {
        return platform.resolveActivity(arg0, arg1);
    }
    @Override public java.util.List<android.content.pm.ResolveInfo> queryIntentActivities(android.content.Intent arg0, int arg1) {
        return platform.queryIntentActivities(arg0, arg1);
    }
    @Override public java.util.List<android.content.pm.ResolveInfo> queryIntentActivityOptions(android.content.ComponentName arg0, android.content.Intent[] arg1, android.content.Intent arg2, int arg3) {
        return platform.queryIntentActivityOptions(arg0, arg1, arg2, arg3);
    }
    @Override public java.util.List<android.content.pm.ResolveInfo> queryBroadcastReceivers(android.content.Intent arg0, int arg1) {
        return platform.queryBroadcastReceivers(arg0, arg1);
    }
    @Override public android.content.pm.ResolveInfo resolveService(android.content.Intent arg0, int arg1) {
        return platform.resolveService(arg0, arg1);
    }
    @Override public java.util.List<android.content.pm.ResolveInfo> queryIntentServices(android.content.Intent arg0, int arg1) {
        return platform.queryIntentServices(arg0, arg1);
    }
    @Override public java.util.List<android.content.pm.ResolveInfo> queryIntentContentProviders(android.content.Intent arg0, int arg1) {
        return platform.queryIntentContentProviders(arg0, arg1);
    }
    @Override public android.content.pm.ProviderInfo resolveContentProvider(java.lang.String arg0, int arg1) {
        return platform.resolveContentProvider(arg0, arg1);
    }
    @Override public java.util.List<android.content.pm.ProviderInfo> queryContentProviders(java.lang.String arg0, int arg1, int arg2) {
        return platform.queryContentProviders(arg0, arg1, arg2);
    }
    @Override public android.content.pm.InstrumentationInfo getInstrumentationInfo(android.content.ComponentName arg0, int arg1) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getInstrumentationInfo(arg0, arg1);
    }
    @Override public java.util.List<android.content.pm.InstrumentationInfo> queryInstrumentation(java.lang.String arg0, int arg1) {
        return platform.queryInstrumentation(arg0, arg1);
    }
    @Override public android.graphics.drawable.Drawable getDrawable(java.lang.String arg0, int arg1, android.content.pm.ApplicationInfo arg2) {
        return platform.getDrawable(arg0, arg1, arg2);
    }
    @Override public android.graphics.drawable.Drawable getActivityIcon(android.content.ComponentName arg0) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getActivityIcon(arg0);
    }
    @Override public android.graphics.drawable.Drawable getActivityIcon(android.content.Intent arg0) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getActivityIcon(arg0);
    }
    @Override public android.graphics.drawable.Drawable getActivityBanner(android.content.ComponentName arg0) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getActivityBanner(arg0);
    }
    @Override public android.graphics.drawable.Drawable getActivityBanner(android.content.Intent arg0) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getActivityBanner(arg0);
    }
    @Override public android.graphics.drawable.Drawable getDefaultActivityIcon() {
        return platform.getDefaultActivityIcon();
    }
    @Override public android.graphics.drawable.Drawable getApplicationIcon(android.content.pm.ApplicationInfo arg0) {
        return platform.getApplicationIcon(arg0);
    }
    @Override public android.graphics.drawable.Drawable getApplicationIcon(java.lang.String arg0) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getApplicationIcon(arg0);
    }
    @Override public android.graphics.drawable.Drawable getApplicationBanner(android.content.pm.ApplicationInfo arg0) {
        return platform.getApplicationBanner(arg0);
    }
    @Override public android.graphics.drawable.Drawable getApplicationBanner(java.lang.String arg0) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getApplicationBanner(arg0);
    }
    @Override public android.graphics.drawable.Drawable getActivityLogo(android.content.ComponentName arg0) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getActivityLogo(arg0);
    }
    @Override public android.graphics.drawable.Drawable getActivityLogo(android.content.Intent arg0) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getActivityLogo(arg0);
    }
    @Override public android.graphics.drawable.Drawable getApplicationLogo(android.content.pm.ApplicationInfo arg0) {
        return platform.getApplicationLogo(arg0);
    }
    @Override public android.graphics.drawable.Drawable getApplicationLogo(java.lang.String arg0) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getApplicationLogo(arg0);
    }
    @Override public android.graphics.drawable.Drawable getUserBadgedIcon(android.graphics.drawable.Drawable arg0, android.os.UserHandle arg1) {
        return platform.getUserBadgedIcon(arg0, arg1);
    }
    @Override public android.graphics.drawable.Drawable getUserBadgedDrawableForDensity(android.graphics.drawable.Drawable arg0, android.os.UserHandle arg1, android.graphics.Rect arg2, int arg3) {
        return platform.getUserBadgedDrawableForDensity(arg0, arg1, arg2, arg3);
    }
    @Override public java.lang.CharSequence getUserBadgedLabel(java.lang.CharSequence arg0, android.os.UserHandle arg1) {
        return platform.getUserBadgedLabel(arg0, arg1);
    }
    @Override public java.lang.CharSequence getText(java.lang.String arg0, int arg1, android.content.pm.ApplicationInfo arg2) {
        return platform.getText(arg0, arg1, arg2);
    }
    @Override public android.content.res.XmlResourceParser getXml(java.lang.String arg0, int arg1, android.content.pm.ApplicationInfo arg2) {
        return platform.getXml(arg0, arg1, arg2);
    }
    @Override public java.lang.CharSequence getApplicationLabel(android.content.pm.ApplicationInfo arg0) {
        return platform.getApplicationLabel(arg0);
    }
    @Override public android.content.res.Resources getResourcesForActivity(android.content.ComponentName arg0) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getResourcesForActivity(arg0);
    }
    @Override public android.content.res.Resources getResourcesForApplication(android.content.pm.ApplicationInfo arg0) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getResourcesForApplication(arg0);
    }
    @Override public android.content.res.Resources getResourcesForApplication(java.lang.String arg0) throws android.content.pm.PackageManager.NameNotFoundException {
        return platform.getResourcesForApplication(arg0);
    }
    @Override public void verifyPendingInstall(int arg0, int arg1) {
        throw new UnsupportedOperationException("Operação indisponível para a cópia");
    }
    @Override public void extendVerificationTimeout(int arg0, int arg1, long arg2) {
        throw new UnsupportedOperationException("Operação indisponível para a cópia");
    }
    @Override public void setInstallerPackageName(java.lang.String arg0, java.lang.String arg1) {
        throw new UnsupportedOperationException("Operação indisponível para a cópia");
    }
    @Override public java.lang.String getInstallerPackageName(java.lang.String arg0) {
        return platform.getInstallerPackageName(arg0);
    }
    @Override public void addPackageToPreferred(java.lang.String arg0) {
        throw new UnsupportedOperationException("Operação indisponível para a cópia");
    }
    @Override public void removePackageFromPreferred(java.lang.String arg0) {
        throw new UnsupportedOperationException("Operação indisponível para a cópia");
    }
    @Override public java.util.List<android.content.pm.PackageInfo> getPreferredPackages(int arg0) {
        return platform.getPreferredPackages(arg0);
    }
    @Override public void addPreferredActivity(android.content.IntentFilter arg0, int arg1, android.content.ComponentName[] arg2, android.content.ComponentName arg3) {
        throw new UnsupportedOperationException("Operação indisponível para a cópia");
    }
    @Override public void clearPackagePreferredActivities(java.lang.String arg0) {
        throw new UnsupportedOperationException("Operação indisponível para a cópia");
    }
    @Override public int getPreferredActivities(java.util.List<android.content.IntentFilter> arg0, java.util.List<android.content.ComponentName> arg1, java.lang.String arg2) {
        return platform.getPreferredActivities(arg0, arg1, arg2);
    }
    @Override public void setApplicationEnabledSetting(java.lang.String arg0, int arg1, int arg2) {
        throw new UnsupportedOperationException("Operação indisponível para a cópia");
    }
    @Override public int getApplicationEnabledSetting(java.lang.String arg0) {
        return platform.getApplicationEnabledSetting(arg0);
    }
    @Override public boolean isSafeMode() {
        return platform.isSafeMode();
    }
    @Override public void setApplicationCategoryHint(java.lang.String arg0, int arg1) {
        throw new UnsupportedOperationException("Operação indisponível para a cópia");
    }
    @Override public android.content.pm.PackageInstaller getPackageInstaller() {
        return platform.getPackageInstaller();
    }
    @Override public boolean canRequestPackageInstalls() {
        return platform.canRequestPackageInstalls();
    }
}
