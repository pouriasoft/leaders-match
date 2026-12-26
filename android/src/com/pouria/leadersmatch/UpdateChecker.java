package com.pouria.leadersmatch;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * بررسی به‌روزرسانی از آخرین ریلیز گیت‌هاب.
 *
 * نکتهٔ مهم: این بررسی بدون توکن انجام می‌شود، پس مخزن
 * pouriasoft/leaders-match باید عمومی (public) باشد تا هم خواندن
 * ریلیز و هم دانلود فایل APK برای همه ممکن باشد؛ در غیر این صورت
 * یک مخزن عمومی جداگانه فقط برای ریلیزها لازم است.
 */
public final class UpdateChecker {

    public static final String GITHUB_OWNER = "pouriasoft";
    public static final String GITHUB_REPO = "leaders-match";
    public static final String CURRENT_VERSION = "1.0";

    private UpdateChecker() {
    }

    /**
     * @param manual اگر true باشد (کاربر خودش دکمه را زده) نتیجهٔ منفی هم با پیام نشان داده می‌شود؛
     *               اگر false باشد (بررسی خودکار هنگام اجرا) در صورت نبود نسخهٔ جدید یا خطا سکوت می‌کند.
     */
    public static void check(final Activity activity, final boolean manual) {
        new Thread(() -> {
            String tag = null;
            String apkUrl = null;
            boolean networkError = false;
            try {
                String apiUrl = "https://api.github.com/repos/" + GITHUB_OWNER + "/"
                        + GITHUB_REPO + "/releases/latest";
                HttpURLConnection conn = (HttpURLConnection) new URL(apiUrl).openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                conn.setRequestProperty("User-Agent", "LeadersMatch-Android/" + CURRENT_VERSION);
                conn.setRequestProperty("Accept", "application/vnd.github+json");

                int code = conn.getResponseCode();
                if (code == 200) {
                    String json = readAll(conn.getInputStream());
                    tag = extractJsonString(json, "tag_name");
                    apkUrl = extractApkUrl(json);
                } else if (code != 404) {
                    // 404 یعنی هنوز ریلیزی منتشر نشده؛ خطای شبکه حساب نمی‌شود
                    networkError = true;
                }
                conn.disconnect();
            } catch (Exception e) {
                networkError = true;
            }

            final String fTag = tag;
            final String fApkUrl = apkUrl;
            final boolean fNetworkError = networkError;

            activity.runOnUiThread(() -> {
                if (activity.isFinishing()) {
                    return;
                }
                String latest = normalizeVersion(fTag);
                if (latest != null && compareVersions(latest, CURRENT_VERSION) > 0) {
                    showUpdateDialog(activity, latest, fApkUrl);
                } else if (manual) {
                    String message = fNetworkError
                            ? "بررسی به‌روزرسانی ممکن نشد؛ اتصال اینترنت را بررسی کنید"
                            : "به‌روزرسانی تازه‌ای پیدا نشد";
                    Toast.makeText(activity, message, Toast.LENGTH_SHORT).show();
                }
                // در حالت خودکار و بدون نسخهٔ جدید: سکوت
            });
        }).start();
    }

    private static void showUpdateDialog(final Activity activity, String version,
                                         final String apkUrl) {
        new AlertDialog.Builder(activity)
                .setTitle("نسخه جدید آماده است")
                .setMessage("نسخه " + version + " بازی «مچ رهبران جهان» منتشر شده است. "
                        + "با نصب آن روی همین نسخه، پیشرفت بازی شما حفظ می‌شود.")
                .setPositiveButton("دانلود", (dialog, which) -> {
                    String url = apkUrl;
                    if (url == null || url.isEmpty()) {
                        // اگر فایل APK در ریلیز نبود، صفحهٔ ریلیزها باز می‌شود
                        url = "https://github.com/" + GITHUB_OWNER + "/" + GITHUB_REPO
                                + "/releases/latest";
                    }
                    try {
                        activity.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
                    } catch (Exception e) {
                        Toast.makeText(activity, "باز کردن پیوند دانلود ممکن نشد",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("بعداً", null)
                .show();
    }

    private static String readAll(InputStream in) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(in, StandardCharsets.UTF_8))) {
            char[] buffer = new char[4096];
            int n;
            while ((n = reader.read(buffer)) != -1) {
                sb.append(buffer, 0, n);
            }
        }
        return sb.toString();
    }

    /** خواندن سادهٔ مقدار رشته‌ای یک کلید از JSON، بدون کتابخانهٔ خارجی. */
    private static String extractJsonString(String json, String key) {
        if (json == null) {
            return null;
        }
        String needle = "\"" + key + "\"";
        int i = json.indexOf(needle);
        if (i < 0) {
            return null;
        }
        i = json.indexOf(':', i + needle.length());
        if (i < 0) {
            return null;
        }
        i = json.indexOf('"', i);
        if (i < 0) {
            return null;
        }
        int end = json.indexOf('"', i + 1);
        if (end < 0) {
            return null;
        }
        return json.substring(i + 1, end);
    }

    /** پیدا کردن اولین نشانی دانلود فایل .apk در میان assetهای ریلیز. */
    private static String extractApkUrl(String json) {
        if (json == null) {
            return null;
        }
        String needle = "\"browser_download_url\"";
        int from = 0;
        while (true) {
            int i = json.indexOf(needle, from);
            if (i < 0) {
                return null;
            }
            String url = extractJsonString(json.substring(i), "browser_download_url");
            if (url != null && url.toLowerCase().endsWith(".apk")) {
                return url;
            }
            from = i + needle.length();
        }
    }

    /** حذف پیشوند v از برچسب ریلیز، مثلاً v1.1 ← 1.1 */
    private static String normalizeVersion(String tag) {
        if (tag == null) {
            return null;
        }
        String v = tag.trim();
        if (v.startsWith("v") || v.startsWith("V")) {
            v = v.substring(1);
        }
        return v.isEmpty() ? null : v;
    }

    /** مقایسهٔ عددی نسخه‌ها به شکل 1.2.3؛ خروجی مثبت یعنی a جدیدتر از b است. */
    static int compareVersions(String a, String b) {
        String[] pa = a.split("\\.");
        String[] pb = b.split("\\.");
        int len = Math.max(pa.length, pb.length);
        for (int i = 0; i < len; i++) {
            int na = i < pa.length ? parseNumber(pa[i]) : 0;
            int nb = i < pb.length ? parseNumber(pb[i]) : 0;
            if (na != nb) {
                return na - nb;
            }
        }
        return 0;
    }

    private static int parseNumber(String s) {
        StringBuilder digits = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isDigit(c)) {
                digits.append(c);
            } else {
                break;
            }
        }
        if (digits.length() == 0) {
            return 0;
        }
        try {
            return Integer.parseInt(digits.toString());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
