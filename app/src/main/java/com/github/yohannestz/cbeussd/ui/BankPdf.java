package com.github.yohannestz.cbeussd.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import com.github.yohannestz.cbeussd.bank.Result;
import com.github.yohannestz.cbeussd.bank.Scheme;
import com.github.yohannestz.cbeussd.data.Prefs;
import com.github.yohannestz.cbeussd.ussd.Dialer;

import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

/**
 * Gets the bank's own PDF of a payment, unseen. The bank's page builds the PDF inside the browser, so there is no file to fetch:
 * this opens the link the bank texted behind our own page, presses its download button and keeps the file that comes out.
 */
final class BankPdf {
    private static final int LIMIT = 12 * 1024 * 1024;
    private static final long PATIENCE = 60_000;
    /** Catches the finished file, then waits for the button or for the page to give up. */
    private static final String SCRIPT = "(function(id){if(window.__ussd)return;window.__ussd=1;"
            + "var make=URL.createObjectURL;URL.createObjectURL=function(b){try{var r=new FileReader();"
            + "r.onload=function(){Ussd.file(String(r.result))};r.readAsDataURL(b)}catch(e){}return make.call(URL,b)};"
            + "var t=setInterval(function(){var b=[].slice.call(document.querySelectorAll('button')).filter(function(x){return /download pdf/i.test(x.textContent)&&!x.disabled})[0];"
            // Never keeps a receipt of another payment.
            + "if(b){clearInterval(t);if(!id||document.body.innerText.indexOf(id)>=0)b.click();else Ussd.failed()}"
            + "else if(/not found|invalid|try again|too many|missing/i.test(document.body.innerText)){clearInterval(t);Ussd.failed()}},400)})";

    private final Context app;
    private final FrameLayout behind;
    private final Consumer<Uri> done;
    private final String name;
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Runnable late = () -> finish(null, "too slow");
    private WebView web;

    /**
     * @param behind gets the invisible browser as its lowest child
     * @param done gets the saved file, or null
     */
    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"}) // Only the bank's own site is ever loaded.
    BankPdf(FrameLayout behind, Scheme scheme, String link, Result r, Consumer<Uri> done) {
        this.behind = behind;
        this.done = done;
        app = behind.getContext().getApplicationContext();
        name = "CBE-" + (r.reference.isEmpty() ? String.valueOf(r.time) : r.reference) + ".pdf";
        String host = Prefs.text("host"), site = Dialer.debug(app) && !host.isEmpty() ? host : scheme.link;
        web = new WebView(behind.getContext());
        web.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        web.setFocusable(false);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);
        web.addJavascriptInterface(new Page(), "Ussd");
        web.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest q) { return !q.getUrl().toString().startsWith(site); }
            @Override public void onPageFinished(WebView v, String url) { v.evaluateJavascript(SCRIPT + "('" + r.reference.replaceAll("[^A-Za-z0-9]", "") + "')", null); }
            @Override public void onReceivedError(WebView v, WebResourceRequest q, WebResourceError e) { if (q.isForMainFrame()) main.post(() -> finish(null, "no connection")); }
        });
        behind.addView(web, 0, new FrameLayout.LayoutParams(Ui.MATCH, Ui.MATCH));
        web.loadUrl(site + link.substring(scheme.link.length()));
        main.postDelayed(late, PATIENCE);
    }

    private void finish(Uri u, String why) {
        if (web == null) return;
        if (u == null) Log.i("BankPdf", "None: " + why); else Log.i("BankPdf", "Saved");
        cancel();
        done.accept(u);
    }

    /** Nothing about the receipt stays behind in the browser. */
    void cancel() {
        if (web == null) return;
        main.removeCallbacks(late);
        behind.removeView(web);
        web.stopLoading();
        web.clearCache(true);
        web.destroy();
        web = null;
    }

    /** What the page may tell us. Called on the browser's thread. */
    private final class Page {
        @JavascriptInterface public void failed() { main.post(() -> finish(null, "refused, or another payment")); }

        @JavascriptInterface
        public void file(String data) {
            int at = data.indexOf(',');
            if (at < 0 || data.length() > LIMIT) return;
            byte[] b;
            try {
                b = Base64.decode(data.substring(at + 1), Base64.DEFAULT);
            } catch (IllegalArgumentException e) {
                return;
            }
            if (b.length < 5 || !new String(b, 0, 5, StandardCharsets.US_ASCII).equals("%PDF-")) return;
            main.post(() -> {
                if (web == null) return; // Cancelled, or a second copy.
                Uri u = Receipt.savePdf(app, b, name);
                finish(u, "not saved");
            });
        }
    }
}
