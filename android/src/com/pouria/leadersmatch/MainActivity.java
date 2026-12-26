package com.pouria.leadersmatch;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

/**
 * پوستهٔ اندروید بازی «مچ رهبران جهان».
 * خودِ بازی یک صفحهٔ HTML داخل assets/game.html است و این کلاس فقط
 * آن را تمام‌صفحه در WebView نمایش می‌دهد و چند قابلیت بومی
 * (لرزش، بررسی به‌روزرسانی، خرید مایکت) را از طریق پل جاوااسکریپت
 * با نام window.AndroidGame در اختیار صفحه می‌گذارد.
 */
public class MainActivity extends Activity {

    private WebView webView;
    private MyketBilling billing;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // تمام‌صفحه، بدون نوار عنوان
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        hideSystemUi();

        webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);      // برای ذخیرهٔ پیشرفت بازی در localStorage
        settings.setDatabaseEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        // بازی فقط از فایل‌های داخل برنامه خوانده می‌شود؛ دسترسی فایل‌های دیگر لازم نیست
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(false);

        webView.setWebViewClient(new WebViewClient());
        webView.setWebChromeClient(new WebChromeClient());
        webView.addJavascriptInterface(new GameBridge(), "AndroidGame");
        setContentView(webView);

        billing = new MyketBilling();
        billing.init(this);

        webView.loadUrl("file:///android_asset/game.html");

        // بررسی خودکار به‌روزرسانی، فقط یک بار هنگام اجرای برنامه (بی‌صدا در صورت خطا)
        UpdateChecker.check(this, false);
    }

    private void hideSystemUi() {
        View decor = getWindow().getDecorView();
        decor.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            hideSystemUi();
        }
    }

    @Override
    public void onBackPressed() {
        // اول از خودِ بازی می‌پرسیم: اگر صفحهٔ داخلی (مثلاً وسط مرحله) باز است،
        // به خانه برگردد؛ تابع window.onAndroidBack در game.html باید true/false برگرداند.
        if (webView != null) {
            webView.evaluateJavascript(
                    "(function(){try{return (typeof window.onAndroidBack==='function' && window.onAndroidBack()) ? 'handled' : 'exit';}catch(e){return 'exit';}})()",
                    value -> {
                        if (value == null || !value.contains("handled")) {
                            finish();
                        }
                    });
        } else {
            finish();
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }

    /** پل بین جاوااسکریپت بازی و قابلیت‌های بومی اندروید: window.AndroidGame */
    public class GameBridge {

        /** لرزش کوتاه گوشی؛ ms مدت لرزش به میلی‌ثانیه است. */
        @JavascriptInterface
        public void vibrate(int ms) {
            try {
                Vibrator vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                if (vibrator == null || !vibrator.hasVibrator()) {
                    return;
                }
                int duration = Math.max(1, Math.min(ms, 1000));
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(
                            duration, VibrationEffect.DEFAULT_AMPLITUDE));
                } else {
                    //noinspection deprecation
                    vibrator.vibrate(duration);
                }
            } catch (Exception ignored) {
                // لرزش قابلیت حیاتی نیست؛ خطا نباید بازی را متوقف کند
            }
        }

        /** بررسی دستی یا خودکار به‌روزرسانی از گیت‌هاب. */
        @JavascriptInterface
        public void checkUpdate(boolean manual) {
            runOnUiThread(() -> UpdateChecker.check(MainActivity.this, manual));
        }

        /**
         * نام پکیج نصب‌کنندهٔ برنامه (مثلاً فروشگاه مایکت) یا رشتهٔ خالی در صورت خطا.
         * بازی از این مقدار برای جایزهٔ نصب از مایکت استفاده می‌کند.
         */
        @JavascriptInterface
        public String installerPackage() {
            try {
                PackageManager pm = getPackageManager();
                String installer;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    installer = pm.getInstallSourceInfo(getPackageName())
                            .getInstallingPackageName();
                } else {
                    //noinspection deprecation
                    installer = pm.getInstallerPackageName(getPackageName());
                }
                return installer == null ? "" : installer;
            } catch (Exception e) {
                return "";
            }
        }

        /** باز کردن یک نشانی اینترنتی در مرورگر گوشی. */
        @JavascriptInterface
        public void openUrl(String url) {
            if (url == null || url.isEmpty()) {
                return;
            }
            runOnUiThread(() -> {
                try {
                    Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this,
                            "باز کردن پیوند ممکن نشد", Toast.LENGTH_SHORT).show();
                }
            });
        }

        /** شروع خرید درون‌برنامه‌ای مایکت (فعلاً نسخهٔ آزمایشی/غیرفعال). */
        @JavascriptInterface
        public void buyProduct(String id) {
            runOnUiThread(() -> {
                if (billing != null) {
                    billing.purchase(id, null);
                } else {
                    Toast.makeText(MainActivity.this,
                            "پرداخت مایکت به‌زودی فعال می‌شود", Toast.LENGTH_SHORT).show();
                }
            });
        }
    }
}
