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
 * Drafts and pre-releases are never offered.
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

    private static final Release NOTHING = new Release("", "");

    private UpdateChecker() { }

    static String installedVersion(Context context) {
        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            return info.versionName == null ? "" : info.versionName;
        } catch (Exception e) { return ""; }
    }

    /**
     * The latest public release. Null when the answer is unknown (no network, bad data), so the caller keeps what it
     * knew and tries again soon; a release with an empty version when GitHub answered that there is nothing to offer.
     */
    static Release latest() {
        try {
            HttpURLConnection connection = open(LATEST);
            try {
                connection.setRequestProperty("Accept", "application/vnd.github+json");
                int code = connection.getResponseCode();
                if (code == 404) return NOTHING;
                if (code == 200) {
                    JSONObject release;
                    try (InputStream input = connection.getInputStream()) { release = new JSONObject(read(input)); }
                    if (release.optBoolean("draft") || release.optBoolean("prerelease") || !hasApk(release)) return NOTHING;
                    String version = clean(release.optString("tag_name"));
                    return version.isEmpty() ? NOTHING : new Release(version, ownPage(release.optString("html_url")));
                }
            } finally { connection.disconnect(); }
        } catch (Exception | LinkageError ignored) { }
        try { return latestFromSite(); } catch (Exception | LinkageError e) { return null; }
    }

    /**
     * The API allows 60 anonymous requests an hour per address, and mobile networks share one address among many phones.
     * The site has no such limit: releases/latest redirects to the tag of the same release.
     */
    private static Release latestFromSite() throws java.io.IOException {
        String page = redirect(RELEASES_PAGE); String version = versionFromPage(page);
        if (version.isEmpty()) return null;
        String apk = "https://github.com/" + REPOSITORY + "/releases/download/v" + version + "/virtual-gg-" + version + ".apk";
        return redirect(apk) == null ? null : new Release(version, page);
    }

    /** Where the address redirects to; null when it does not. */
    private static String redirect(String address) throws java.io.IOException {
        HttpURLConnection connection = open(address);
        try {
            connection.setInstanceFollowRedirects(false); connection.setRequestMethod("HEAD");
            int code = connection.getResponseCode();
            return code >= 300 && code < 400 ? connection.getHeaderField("Location") : null;
        } finally { connection.disconnect(); }
    }

    private static HttpURLConnection open(String address) throws java.io.IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setConnectTimeout(TIMEOUT_MS); connection.setReadTimeout(TIMEOUT_MS);
        connection.setRequestProperty("User-Agent", "VirtualLab-Android");
        return connection;
    }

    /** Only ever open this project's own release pages. */
    private static String ownPage(String page) {
        return page.startsWith("https://github.com/" + REPOSITORY + "/releases/") ? page : RELEASES_PAGE;
    }

    /** "0.21.0" from ".../releases/tag/v0.21.0" of this project; empty for anything else. */
    static String versionFromPage(String page) {
        String prefix = "https://github.com/" + REPOSITORY + "/releases/tag/";
        return page != null && page.startsWith(prefix) ? clean(page.substring(prefix.length())) : "";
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

    /** Numeric dotted comparison: 0.16.0 > 0.15.10 > 0.15.2. Anything after the numbers ("-beta") is ignored. */
    static int compare(String a, String b) {
        String[] x = numbers(a), y = numbers(b);
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int order = new java.math.BigInteger(i < x.length ? x[i] : "0").compareTo(new java.math.BigInteger(i < y.length ? y[i] : "0"));
            if (order != 0) return order;
        }
        return 0;
    }
    private static String[] numbers(String version) {
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("^[vV]?(\\d+(?:\\.\\d+)*)").matcher(version == null ? "" : version.trim());
        return matcher.find() ? matcher.group(1).split("\\.") : new String[0];
    }
}
