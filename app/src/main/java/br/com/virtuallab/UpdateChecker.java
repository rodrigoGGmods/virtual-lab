package br.com.virtuallab;

import android.content.Context;
import android.content.pm.PackageInfo;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

/**
 * Asks GitHub for the latest public release of this project. Blocking: call from a worker thread.
 * Any failure (no network, rate limit, bad data) returns null so the screen stays silent.
 */
final class UpdateChecker {
    static final String REPOSITORY = "rodrigoGGmods/virtual-lab";
    static final String RELEASES_PAGE = "https://github.com/" + REPOSITORY + "/releases/latest";
    private static final String LATEST = "https://api.github.com/repos/" + REPOSITORY + "/releases/latest";
    private static final int TIMEOUT_MS = 8000;
    private static final int MAX_BYTES = 256 * 1024;

    static final class Release {
        final String version, page;
        Release(String version, String page) { this.version = version; this.page = page; }
    }

    private UpdateChecker() { }

    static String installedVersion(Context context) {
        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            return info.versionName == null ? "" : info.versionName;
        } catch (Exception e) { return ""; }
    }

    /** Returns the newer release, or null when up to date or unknown. */
    static Release newer(Context context) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(LATEST).openConnection();
            connection.setConnectTimeout(TIMEOUT_MS); connection.setReadTimeout(TIMEOUT_MS);
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            connection.setRequestProperty("User-Agent", "VirtualLab-Android");
            if (connection.getResponseCode() != 200) return null;
            JSONObject release;
            try (InputStream input = connection.getInputStream()) { release = new JSONObject(read(input)); }
            if (release.optBoolean("draft") || release.optBoolean("prerelease") || !hasApk(release)) return null;
            String version = clean(release.optString("tag_name"));
            String page = release.optString("html_url");
            // Only ever open this project's own release pages.
            if (!page.startsWith("https://github.com/" + REPOSITORY + "/releases/")) page = RELEASES_PAGE;
            if (version.isEmpty() || compare(version, clean(installedVersion(context))) <= 0) return null;
            return new Release(version, page);
        } catch (Exception | LinkageError e) {
            return null;
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private static boolean hasApk(JSONObject release) {
        org.json.JSONArray assets = release.optJSONArray("assets");
        if (assets == null) return false;
        for (int i = 0; i < assets.length(); i++) {
            JSONObject asset = assets.optJSONObject(i);
            if (asset != null && asset.optString("name").toLowerCase(java.util.Locale.ROOT).endsWith(".apk")) return true;
        }
        return false;
    }

    private static String read(InputStream input) throws java.io.IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream(); byte[] buffer = new byte[8192]; int n;
        while ((n = input.read(buffer)) > 0) {
            out.write(buffer, 0, n);
            if (out.size() > MAX_BYTES) throw new java.io.IOException("release too large");
        }
        return out.toString(StandardCharsets.UTF_8.name());
    }

    private static String clean(String tag) {
        String value = tag == null ? "" : tag.trim();
        if (value.startsWith("v") || value.startsWith("V")) value = value.substring(1);
        return value.matches("\\d+(\\.\\d+){0,3}") ? value : "";
    }

    /** Numeric dotted comparison: 0.16.0 > 0.15.10 > 0.15.2. */
    static int compare(String a, String b) {
        if (b.isEmpty()) return a.isEmpty() ? 0 : 1;
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int p = i < x.length ? Integer.parseInt(x[i]) : 0, q = i < y.length ? Integer.parseInt(y[i]) : 0;
            if (p != q) return Integer.compare(p, q);
        }
        return 0;
    }
}
