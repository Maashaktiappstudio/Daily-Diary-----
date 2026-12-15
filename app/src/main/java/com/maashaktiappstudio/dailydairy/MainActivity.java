package com.maashaktiappstudio.dailydairy;

import android.content.Context;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private WebView webView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                // Intercept window.print() so Android PrintManager prints cleanly inside APK
                String printBridgeJs =
                    "window.print = function() {" +
                    "  if (window.AndroidPrintBridge && window.AndroidPrintBridge.printCurrentPage) {" +
                    "    window.AndroidPrintBridge.printCurrentPage();" +
                    "  }" +
                    "};";
                view.evaluateJavascript(printBridgeJs, null);
            }
        });

        webView.addJavascriptInterface(new PrintBridge(this, webView), "AndroidPrintBridge");
        webView.loadUrl("file:///android_asset/index.html");

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (webView != null) {
                    webView.evaluateJavascript(
                        "(function(){" +
                        "  var kOv = document.getElementById('khetiOverlay');" +
                        "  if (kOv && kOv.classList.contains('open')) {" +
                        "    var kFrame = document.getElementById('khetiFrame');" +
                        "    if (kFrame && kFrame.contentWindow) { kFrame.contentWindow.postMessage('kheti_handle_back', '*'); }" +
                        "    else { kOv.classList.remove('open'); }" +
                        "    return true;" +
                        "  }" +
                        "  return false;" +
                        "})();",
                        result -> {
                            if (!"true".equals(result)) {
                                if (webView.canGoBack()) {
                                    webView.goBack();
                                } else {
                                    finish();
                                }
                            }
                        }
                    );
                } else {
                    finish();
                }
            }
        });
    }

    public static class PrintBridge {
        private final AppCompatActivity activity;
        private final WebView targetWebView;

        public PrintBridge(AppCompatActivity activity, WebView webView) {
            this.activity = activity;
            this.targetWebView = webView;
        }

        @android.webkit.JavascriptInterface
        public void printCurrentPage() {
            activity.runOnUiThread(() -> {
                PrintManager printManager = (PrintManager) activity.getSystemService(Context.PRINT_SERVICE);
                if (printManager != null) {
                    String jobName = activity.getString(R.string.app_name) + " Report";
                    PrintDocumentAdapter adapter = targetWebView.createPrintDocumentAdapter(jobName);
                    printManager.print(jobName, adapter, new PrintAttributes.Builder().build());
                }
            });
        }
    }
}
