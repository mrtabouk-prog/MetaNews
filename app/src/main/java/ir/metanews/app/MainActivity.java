package ir.metanews.app;

import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.webkit.*;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import com.adivery.sdk.AdiveryBannerAdView;
import com.adivery.sdk.BannerSize;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    private WebView web;
    private WebView reader;
    private LinearLayout readerBox;
    private FrameLayout content;
    private AdiveryBannerAdView banner;
    private final ExecutorService pool = Executors.newFixedThreadPool(3);

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        if (App.adsEnabled()) {
            banner = new AdiveryBannerAdView(this);
            banner.setPlacementId(App.BANNER_ID);
            banner.setBannerSize(BannerSize.BANNER);
            banner.setVisibility(View.GONE);
            root.addView(banner, new LinearLayout.LayoutParams(-1, -2));
        }
        content = new FrameLayout(this);
        content.addView(web, new FrameLayout.LayoutParams(-1, -1));
        root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        web.addJavascriptInterface(new Bridge(), "Android");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                open(r.getUrl().toString());
                return true;
            }
        });
        web.loadUrl("file:///android_asset/index.html");
    }

    private void open(String url) {
        if (!url.startsWith("https://") && !url.startsWith("http://")) return;
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))); }
        catch (Exception ignored) { }
    }

    private void showBanner(boolean show) {
        if (banner == null) return;
        banner.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) banner.loadAd();
    }

    private void openReader(String url) {
        if (!url.startsWith("https://") || readerBox != null) return;
        readerBox = new LinearLayout(this);
        readerBox.setOrientation(LinearLayout.VERTICAL);
        readerBox.setBackgroundColor(Color.WHITE);
        Button close = new Button(this);
        close.setText("بازگشت به خلاصه‌ی خبر");
        close.setOnClickListener(v -> closeReader());
        readerBox.addView(close, new LinearLayout.LayoutParams(-1, -2));
        final ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        readerBox.addView(bar, new LinearLayout.LayoutParams(-1, -2));
        reader = new WebView(this);
        reader.getSettings().setJavaScriptEnabled(true);
        reader.getSettings().setDomStorageEnabled(true);
        reader.getSettings().setAllowFileAccess(false);
        reader.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String scheme = r.getUrl().getScheme();
                return !"https".equals(scheme) && !"http".equals(scheme);
            }
        });
        reader.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView v, int p) {
                bar.setProgress(p);
                bar.setVisibility(p < 100 ? View.VISIBLE : View.GONE);
            }
        });
        readerBox.addView(reader, new LinearLayout.LayoutParams(-1, 0, 1));
        content.addView(readerBox, new FrameLayout.LayoutParams(-1, -1));
        reader.loadUrl(url);
    }

    private void closeReader() {
        if (readerBox == null) return;
        content.removeView(readerBox);
        reader.destroy();
        reader = null;
        readerBox = null;
    }

    @Override
    public void onBackPressed() {
        if (reader != null) {
            if (reader.canGoBack()) reader.goBack(); else closeReader();
            return;
        }
        web.evaluateJavascript("window.handleBack()", r -> { if (!"true".equals(r)) finish(); });
    }

    @Override
    protected void onDestroy() { closeReader(); pool.shutdownNow(); web.destroy(); super.onDestroy(); }

    private class Bridge {
        @JavascriptInterface
        public void fetch(final int id, final String url) {
            pool.execute(() -> {
                String body = "";
                boolean ok = false;
                HttpURLConnection c = null;
                try {
                    URL u = new URL(url);
                    String h = u.getHost();
                    if (!u.getProtocol().equals("https") || !(h.equals("yjc.ir") || h.equals("www.yjc.ir")))
                        throw new IOException("blocked");
                    c = (HttpURLConnection) u.openConnection();
                    c.setConnectTimeout(15000);
                    c.setReadTimeout(15000);
                    c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) MetaNews/2.0");
                    if (c.getResponseCode() == 200) {
                        try (InputStream in = c.getInputStream()) {
                            ByteArrayOutputStream out = new ByteArrayOutputStream();
                            byte[] buf = new byte[8192];
                            int n;
                            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                            body = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
                            ok = true;
                        }
                    }
                } catch (Exception ignored) {
                } finally {
                    if (c != null) c.disconnect();
                }
                final String js = "window.onNative(" + id + "," + ok + ",'" + body + "')";
                runOnUiThread(() -> { if (!isDestroyed()) web.evaluateJavascript(js, null); });
            });
        }
        @JavascriptInterface
        public void article(final boolean open) { runOnUiThread(() -> showBanner(open)); }
        @JavascriptInterface
        public void openFull(final String url) { runOnUiThread(() -> openReader(url)); }
        @JavascriptInterface
        public void openUrl(final String url) { runOnUiThread(() -> open(url)); }
        @JavascriptInterface
        public boolean systemDark() {
            return (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                    == Configuration.UI_MODE_NIGHT_YES;
        }
        @JavascriptInterface
        public void bars(final boolean dark) {
            runOnUiThread(() -> {
                int color = Color.parseColor(dark ? "#10141C" : "#F4F5F7");
                getWindow().setStatusBarColor(color);
                View d = getWindow().getDecorView();
                int light = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                d.setSystemUiVisibility(dark ? 0 : light);
            });
        }
    }
}
