package it.home2love.telecomando;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.hardware.ConsumerIrManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

/**
 * Home2Love — Telecomando. Una finestra a tutto schermo con la pagina del telecomando (dal sito di casa)
 * e un ponte verso il trasmettitore a infrarossi del telefono. Il ponte risponde solo alle pagine del nostro sito.
 */
public class MainActivity extends Activity {
    static final String SITO = "marcocuccovillo-cpu.github.io";
    static final String PAGINA = "https://" + SITO + "/HomeDashboard/telecomando-tv.html";
    WebView web;
    ConsumerIrManager ir;
    volatile boolean fidata = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        ir = (ConsumerIrManager) getSystemService(Context.CONSUMER_IR_SERVICE);
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if (SITO.equals(u.getHost())) return false;
                startActivity(new Intent(Intent.ACTION_VIEW, u));   // link esterni: nel browser
                return true;
            }
            @Override
            public void onPageStarted(WebView v, String url, android.graphics.Bitmap f) {
                Uri u = Uri.parse(url);
                fidata = "https".equals(u.getScheme()) && SITO.equals(u.getHost());
            }
        });
        web.addJavascriptInterface(new Ponte(), "AndroidIR");
        web.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        setContentView(web);
        if (b != null) web.restoreState(b); else web.loadUrl(PAGINA);
    }

    @Override
    protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); web.saveState(b); }

    @Override
    public void onBackPressed() { if (web.canGoBack()) web.goBack(); else super.onBackPressed(); }

    class Ponte {
        @JavascriptInterface
        public boolean disponibile() { return fidata && ir != null && ir.hasIrEmitter(); }

        /** frequenza in Hz, schema in microsecondi (acceso, spento, acceso…) separati da virgole */
        @JavascriptInterface
        public boolean invia(int frequenza, String schema) {
            if (!fidata || ir == null || !ir.hasIrEmitter()) return false;
            try {
                String[] p = schema.split(",");
                int[] t = new int[p.length];
                for (int i = 0; i < p.length; i++) t[i] = Integer.parseInt(p[i].trim());
                ir.transmit(frequenza, t);
                return true;
            } catch (Exception e) { return false; }
        }

        @JavascriptInterface
        public void vibra(int ms) {
            Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (v == null) return;
            if (android.os.Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(Math.max(5, Math.min(200, ms)), VibrationEffect.DEFAULT_AMPLITUDE));
            else v.vibrate(Math.max(5, Math.min(200, ms)));
        }

        @JavascriptInterface
        public String versione() { return "1"; }
    }
}
