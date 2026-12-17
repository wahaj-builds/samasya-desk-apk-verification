package com.getcapacitor;

import android.net.Uri;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import androidx.savedstate.serialization.ClassDiscriminatorModeKt;
import androidx.webkit.JavaScriptReplyProxy;
import androidx.webkit.WebMessageCompat;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;

/* JADX INFO: loaded from: classes.dex */
public class MessageHandler {
    private Bridge bridge;
    private JavaScriptReplyProxy javaScriptReplyProxy;
    private WebView webView;

    @FunctionalInterface
    public interface Interceptor {
        void intercept(JSObject jSObject);
    }

    public MessageHandler(Bridge bridge, WebView webView) {
        this.bridge = bridge;
        this.webView = webView;
        if (WebViewFeature.isFeatureSupported("WEB_MESSAGE_LISTENER") && !bridge.getConfig().isUsingLegacyBridge()) {
            try {
                WebViewCompat.addWebMessageListener(webView, "androidBridge", bridge.getAllowedOriginRules(), new WebViewCompat.WebMessageListener() { // from class: com.getcapacitor.MessageHandler$$ExternalSyntheticLambda0
                    @Override // androidx.webkit.WebViewCompat.WebMessageListener
                    public final void onPostMessage(WebView webView2, WebMessageCompat webMessageCompat, Uri uri, boolean z, JavaScriptReplyProxy javaScriptReplyProxy) {
                        this.f$0.lambda$new$0(webView2, webMessageCompat, uri, z, javaScriptReplyProxy);
                    }
                });
                return;
            } catch (Exception unused) {
                webView.addJavascriptInterface(this, "androidBridge");
                return;
            }
        }
        webView.addJavascriptInterface(this, "androidBridge");
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0(WebView webView, WebMessageCompat webMessageCompat, Uri uri, boolean z, JavaScriptReplyProxy javaScriptReplyProxy) {
        if (z) {
            postMessage(webMessageCompat.getData());
            this.javaScriptReplyProxy = javaScriptReplyProxy;
        } else {
            Logger.warn("Plugin execution is allowed in Main Frame only");
        }
    }

    @JavascriptInterface
    public void postMessage(String str) {
        try {
            JSObject jSObject = new JSObject(str);
            String string = jSObject.getString(ClassDiscriminatorModeKt.CLASS_DISCRIMINATOR_KEY);
            if (string == null) {
                string = "message";
            }
            Interceptor callInterceptor = this.bridge.getCallInterceptor(string);
            if (callInterceptor != null) {
                callInterceptor.intercept(jSObject);
            }
        } catch (Exception e) {
            Logger.error("Post message error:", e);
        }
    }

    public void sendResponseMessage(PluginCall pluginCall, PluginResult pluginResult, PluginResult pluginResult2) {
        JavaScriptReplyProxy javaScriptReplyProxy;
        try {
            PluginResult pluginResult3 = new PluginResult();
            pluginResult3.put("save", pluginCall.isKeptAlive());
            pluginResult3.put("callbackId", pluginCall.getCallbackId());
            pluginResult3.put("pluginId", pluginCall.getPluginId());
            pluginResult3.put("methodName", pluginCall.getMethodName());
            if (pluginResult2 != null) {
                pluginResult3.put("success", false);
                pluginResult3.put("error", pluginResult2);
                Logger.debug("Sending plugin error: " + pluginResult3.toString());
            } else {
                pluginResult3.put("success", true);
                if (pluginResult != null) {
                    pluginResult3.put("data", pluginResult);
                }
            }
            boolean zEquals = pluginCall.getCallbackId().equals(PluginCall.CALLBACK_ID_DANGLING);
            Bridge bridge = this.bridge;
            if (!zEquals) {
                if (!bridge.getConfig().isUsingLegacyBridge() && WebViewFeature.isFeatureSupported("WEB_MESSAGE_LISTENER") && (javaScriptReplyProxy = this.javaScriptReplyProxy) != null) {
                    javaScriptReplyProxy.postMessage(pluginResult3.toString());
                } else {
                    legacySendResponseMessage(pluginResult3);
                }
            } else {
                bridge.getApp().fireRestoredResult(pluginResult3);
            }
        } catch (Exception e) {
            Logger.error("sendResponseMessage: error: " + e);
        }
        if (pluginCall.isKeptAlive()) {
            return;
        }
        pluginCall.release(this.bridge);
    }

    private void legacySendResponseMessage(PluginResult pluginResult) {
        final String str = "window.Capacitor.fromNative(" + pluginResult.toString() + ")";
        final WebView webView = this.webView;
        webView.post(new Runnable() { // from class: com.getcapacitor.MessageHandler$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                webView.evaluateJavascript(str, null);
            }
        });
    }

    private void callPluginMethod(String str, String str2, String str3, JSObject jSObject) {
        this.bridge.callPluginMethod(str2, str3, new PluginCall(this, str2, str, str3, jSObject));
    }
}
