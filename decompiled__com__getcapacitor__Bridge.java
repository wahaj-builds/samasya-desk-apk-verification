package com.getcapacitor;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.view.View;
import android.webkit.ServiceWorkerClient;
import android.webkit.ServiceWorkerController;
import android.webkit.ValueCallback;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContract;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.pm.PackageInfoCompat;
import androidx.fragment.app.Fragment;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;
import com.getcapacitor.android.R;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.plugin.CapacitorCookies;
import com.getcapacitor.plugin.CapacitorHttp;
import com.getcapacitor.plugin.SystemBars;
import com.getcapacitor.util.HostMask;
import com.getcapacitor.util.InternalUtils;
import com.getcapacitor.util.PermissionHelper;
import com.getcapacitor.util.WebColor;
import java.io.File;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONException;

/* JADX INFO: loaded from: classes.dex */
public class Bridge {
    private static final String BUNDLE_LAST_PLUGIN_CALL_METHOD_NAME_KEY = "capacitorLastActivityPluginMethod";
    private static final String BUNDLE_LAST_PLUGIN_ID_KEY = "capacitorLastActivityPluginId";
    private static final String BUNDLE_PLUGIN_CALL_BUNDLE_KEY = "capacitorLastPluginCallBundle";
    private static final String BUNDLE_PLUGIN_CALL_OPTIONS_SAVED_KEY = "capacitorLastPluginCallOptions";
    public static final String CAPACITOR_CONTENT_START = "/_capacitor_content_";
    public static final String CAPACITOR_FILE_START = "/_capacitor_file_";
    public static final String CAPACITOR_HTTPS_SCHEME = "https";
    public static final String CAPACITOR_HTTP_INTERCEPTOR_START = "/_capacitor_http_interceptor_";
    public static final String CAPACITOR_HTTP_INTERCEPTOR_URL_PARAM = "u";
    public static final String CAPACITOR_HTTP_SCHEME = "http";
    public static final int DEFAULT_ANDROID_WEBVIEW_VERSION = 60;
    public static final int DEFAULT_HUAWEI_WEBVIEW_VERSION = 10;
    public static final String DEFAULT_WEB_ASSET_DIR = "public";
    private static final List<String> DISABLEABLE_PLUGINS = Arrays.asList("CapacitorCookies", "CapacitorHttp", "SystemBars");
    private static final String LAST_BINARY_VERSION_CODE = "lastBinaryVersionCode";
    private static final String LAST_BINARY_VERSION_NAME = "lastBinaryVersionName";
    private static final String MINIMUM_ANDROID_WEBVIEW_ERROR = "System WebView is not supported";
    public static final int MINIMUM_ANDROID_WEBVIEW_VERSION = 55;
    public static final int MINIMUM_HUAWEI_WEBVIEW_VERSION = 10;
    private static final String PERMISSION_PREFS_NAME = "PluginPermStates";
    private Set<String> allowedOriginRules;
    private App app;
    private HostMask appAllowNavigationMask;
    private String appUrl;
    private String appUrlConfig;
    private ArrayList<String> authorities;
    private Boolean canInjectJS;
    private CapConfig config;
    private final AppCompatActivity context;
    private DisplayFeatures displayFeatures;
    private final Fragment fragment;
    private final HandlerThread handlerThread;
    private final List<Class<? extends Plugin>> initialPlugins;
    private Uri intentUri;
    private Map<String, MessageHandler.Interceptor> interceptors;
    private WebViewLocalServer localServer;
    private String localUrl;
    private ArrayList<String> miscJSFileInjections;
    private final MessageHandler msgHandler;
    private PluginCall pluginCallForLastActivity;
    private final List<Plugin> pluginInstances;
    private Map<String, PluginHandle> plugins;
    private RouteProcessor routeProcessor;
    private Map<String, PluginCall> savedCalls;
    private Map<String, LinkedList<String>> savedPermissionCallIds;
    private ServerPath serverPath;
    private Handler taskHandler;
    private final WebView webView;
    private BridgeWebViewClient webViewClient;
    private volatile boolean webViewDestroyed;
    private List<WebViewListener> webViewListeners;

    static /* synthetic */ void lambda$triggerJSEvent$2(String str) {
    }

    static /* synthetic */ void lambda$triggerJSEvent$3(String str) {
    }

    private Bridge(AppCompatActivity appCompatActivity, ServerPath serverPath, Fragment fragment, WebView webView, List<Class<? extends Plugin>> list, List<Plugin> list2, CapConfig capConfig) {
        this.allowedOriginRules = new HashSet();
        this.authorities = new ArrayList<>();
        this.miscJSFileInjections = new ArrayList<>();
        this.canInjectJS = true;
        this.webViewDestroyed = false;
        HandlerThread handlerThread = new HandlerThread("CapacitorPlugins");
        this.handlerThread = handlerThread;
        this.taskHandler = null;
        this.plugins = new HashMap();
        this.interceptors = new HashMap();
        this.savedCalls = new HashMap();
        this.savedPermissionCallIds = new HashMap();
        this.webViewListeners = new ArrayList();
        this.app = new App();
        this.serverPath = serverPath;
        this.context = appCompatActivity;
        this.fragment = fragment;
        this.webView = webView;
        this.webViewClient = new BridgeWebViewClient(this);
        this.initialPlugins = list;
        this.pluginInstances = list2;
        handlerThread.start();
        this.taskHandler = new Handler(handlerThread.getLooper());
        capConfig = capConfig == null ? CapConfig.loadDefault(getActivity()) : capConfig;
        this.config = capConfig;
        Logger.init(capConfig);
        initWebView();
        setAllowedOriginRules();
        this.msgHandler = new MessageHandler(this, webView);
        this.intentUri = appCompatActivity.getIntent().getData();
        registerAllPlugins();
        loadWebView();
    }

    private void setAllowedOriginRules() {
        String[] allowNavigation = this.config.getAllowNavigation();
        this.allowedOriginRules.add(getScheme() + "://" + getHost());
        if (getServerUrl() != null) {
            this.allowedOriginRules.add(getServerUrl());
        }
        if (allowNavigation != null) {
            for (String str : allowNavigation) {
                boolean zStartsWith = str.startsWith("http");
                Set<String> set = this.allowedOriginRules;
                if (!zStartsWith) {
                    set.add("https://" + str);
                } else {
                    set.add(str);
                }
            }
            this.authorities.addAll(Arrays.asList(allowNavigation));
        }
        this.appAllowNavigationMask = HostMask.Parser.parse(allowNavigation);
    }

    public App getApp() {
        return this.app;
    }

    private void loadWebView() {
        JSInjector jSInjector;
        String string;
        boolean zIsHTML5Mode = this.config.isHTML5Mode();
        JSInjector jSInjector2 = getJSInjector();
        String string2 = Uri.parse(this.appUrl).buildUpon().path(null).fragment(null).clearQuery().build().toString();
        if (this.config.isDisplayFeaturesPolyfillEnabled()) {
            installDisplayFeatures(string2);
        }
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            jSInjector = jSInjector2;
            break;
        }
        Iterator it = Arrays.asList(this.allowedOriginRules, Collections.singleton(string2)).iterator();
        while (true) {
            if (!it.hasNext()) {
                jSInjector = jSInjector2;
                break;
            }
            try {
                WebViewCompat.addDocumentStartJavaScript(this.webView, jSInjector2.getScriptString(), (Set) it.next());
                jSInjector = null;
                break;
            } catch (IllegalArgumentException unused) {
                Logger.warn("Invalid url, using fallback");
            }
        }
        WebViewLocalServer webViewLocalServer = new WebViewLocalServer(this.context, this, jSInjector, this.authorities, zIsHTML5Mode);
        this.localServer = webViewLocalServer;
        webViewLocalServer.hostAssets(DEFAULT_WEB_ASSET_DIR);
        Logger.debug("Loading app at " + this.appUrl);
        this.webView.setWebChromeClient(new BridgeWebChromeClient(this));
        this.webView.setWebViewClient(this.webViewClient);
        if (this.config.isResolveServiceWorkerRequests()) {
            ServiceWorkerController.getInstance().setServiceWorkerClient(new ServiceWorkerClient() { // from class: com.getcapacitor.Bridge.1
                @Override // android.webkit.ServiceWorkerClient
                public WebResourceResponse shouldInterceptRequest(WebResourceRequest webResourceRequest) {
                    return Bridge.this.getLocalServer().shouldInterceptRequest(webResourceRequest);
                }
            });
        }
        if (!isDeployDisabled() && !isNewBinary() && (string = getContext().getSharedPreferences(com.getcapacitor.plugin.WebView.WEBVIEW_PREFS_NAME, 0).getString(com.getcapacitor.plugin.WebView.CAP_SERVER_PATH, null)) != null && !string.isEmpty() && new File(string).exists()) {
            setServerBasePath(string);
        }
        if (!isMinimumWebViewInstalled()) {
            String errorUrl = getErrorUrl();
            if (errorUrl != null) {
                this.webView.loadUrl(errorUrl);
                return;
            }
            Logger.error(MINIMUM_ANDROID_WEBVIEW_ERROR);
        }
        ServerPath serverPath = this.serverPath;
        if (serverPath != null) {
            ServerPath.PathType type = serverPath.getType();
            ServerPath.PathType pathType = ServerPath.PathType.ASSET_PATH;
            ServerPath serverPath2 = this.serverPath;
            if (type == pathType) {
                setServerAssetPath(serverPath2.getPath());
                return;
            } else {
                setServerBasePath(serverPath2.getPath());
                return;
            }
        }
        this.webView.loadUrl(this.appUrl);
    }

    public boolean isMinimumWebViewInstalled() {
        PackageInfo currentWebViewPackage = WebView.getCurrentWebViewPackage();
        Matcher matcher = Pattern.compile("(\\d+)").matcher(currentWebViewPackage.versionName);
        if (matcher.find()) {
            int i = Integer.parseInt(matcher.group(0));
            boolean zEquals = currentWebViewPackage.packageName.equals("com.huawei.webview");
            CapConfig capConfig = this.config;
            if (zEquals) {
                return i >= capConfig.getMinHuaweiWebViewVersion();
            }
            if (i >= capConfig.getMinWebViewVersion()) {
                return true;
            }
        }
        return false;
    }

    static boolean isLocalFilePath(String str) {
        if (str != null) {
            return str.startsWith(CAPACITOR_FILE_START) || str.startsWith(CAPACITOR_CONTENT_START);
        }
        return false;
    }

    static boolean isInternalProxyPath(String str) {
        if (isLocalFilePath(str)) {
            return true;
        }
        return str != null && str.startsWith(CAPACITOR_HTTP_INTERCEPTOR_START);
    }

    public boolean launchIntent(Uri uri) {
        Boolean boolShouldOverrideLoad;
        if (isInternalProxyPath(uri.getPath())) {
            return true;
        }
        Iterator<Map.Entry<String, PluginHandle>> it = this.plugins.entrySet().iterator();
        while (it.hasNext()) {
            Plugin pluginHandle = it.next().getValue().getInstance();
            if (pluginHandle != null && (boolShouldOverrideLoad = pluginHandle.shouldOverrideLoad(uri)) != null) {
                return boolShouldOverrideLoad.booleanValue();
            }
        }
        if (uri.getScheme().equals("data") || uri.getScheme().equals("blob") || isAllowedOrigin(uri)) {
            return false;
        }
        try {
            getContext().startActivity(new Intent("android.intent.action.VIEW", uri));
        } catch (ActivityNotFoundException unused) {
        }
        return true;
    }

    boolean isAllowedOrigin(Uri uri) {
        Uri uri2 = Uri.parse(this.appUrl);
        if (uri != null) {
            return (uri2.getHost().equals(uri.getHost()) && uri2.getScheme().equals(uri.getScheme())) || this.appAllowNavigationMask.matches(uri.getHost());
        }
        return false;
    }

    boolean isTrustedOrigin(Uri uri) {
        return isTrustedOrigin(Uri.parse(this.appUrl), this.appAllowNavigationMask, uri);
    }

    static boolean isTrustedOrigin(Uri uri, HostMask hostMask, Uri uri2) {
        if (uri2 != null && uri2.getHost() != null) {
            if (uri.getScheme().equals(uri2.getScheme()) && uri.getHost().equals(uri2.getHost()) && effectivePort(uri) == effectivePort(uri2)) {
                return true;
            }
            if ("https".equals(uri2.getScheme()) && hostMask.matches(uri2.getHost())) {
                return true;
            }
        }
        return false;
    }

    private static int effectivePort(Uri uri) {
        if (uri.getPort() != -1) {
            return uri.getPort();
        }
        if ("https".equals(uri.getScheme())) {
            return 443;
        }
        return "http".equals(uri.getScheme()) ? 80 : -1;
    }

    private boolean isNewBinary() {
        String string;
        String str;
        SharedPreferences sharedPreferences = getContext().getSharedPreferences(com.getcapacitor.plugin.WebView.WEBVIEW_PREFS_NAME, 0);
        String string2 = sharedPreferences.getString(LAST_BINARY_VERSION_CODE, null);
        String string3 = sharedPreferences.getString(LAST_BINARY_VERSION_NAME, null);
        try {
            PackageInfo packageInfo = InternalUtils.getPackageInfo(getContext().getPackageManager(), getContext().getPackageName());
            string = Integer.toString((int) PackageInfoCompat.getLongVersionCode(packageInfo));
            try {
                str = packageInfo.versionName != null ? packageInfo.versionName : "";
            } catch (Exception e) {
                e = e;
                Logger.error("Unable to get package info", e);
            }
        } catch (Exception e2) {
            e = e2;
            string = "";
        }
        if (string.equals(string2) && str.equals(string3)) {
            return false;
        }
        SharedPreferences.Editor editorEdit = sharedPreferences.edit();
        editorEdit.putString(LAST_BINARY_VERSION_CODE, string);
        editorEdit.putString(LAST_BINARY_VERSION_NAME, str);
        editorEdit.putString(com.getcapacitor.plugin.WebView.CAP_SERVER_PATH, "");
        editorEdit.apply();
        return true;
    }

    private Plugin cordova() {
        PluginHandle plugin = getPlugin("__CordovaPlugin");
        if (plugin != null) {
            return plugin.getInstance();
        }
        return null;
    }

    public boolean shouldKeepRunning() {
        Object objCordova = cordova();
        if (objCordova instanceof CordovaBridgeConfig) {
            return ((CordovaBridgeConfig) objCordova).shouldKeepRunning();
        }
        return false;
    }

    public boolean isDeployDisabled() {
        Object objCordova = cordova();
        if (objCordova instanceof CordovaBridgeConfig) {
            return ((CordovaBridgeConfig) objCordova).isDeployDisabled();
        }
        return false;
    }

    public void handleAppUrlLoadError(Exception exc) {
        if (exc instanceof SocketTimeoutException) {
            Logger.error("Unable to load app. Ensure the server is running at " + this.appUrl + ", or modify the appUrl setting in capacitor.config.json (make sure to npx cap copy after to commit changes).", exc);
        }
    }

    public boolean isDevMode() {
        return (getActivity().getApplicationInfo().flags & 2) != 0;
    }

    public Context getContext() {
        return this.context;
    }

    public AppCompatActivity getActivity() {
        return this.context;
    }

    public Fragment getFragment() {
        return this.fragment;
    }

    public WebView getWebView() {
        return this.webView;
    }

    public Uri getIntentUri() {
        return this.intentUri;
    }

    public String getScheme() {
        return this.config.getAndroidScheme();
    }

    public String getHost() {
        return this.config.getHostname();
    }

    public String getServerUrl() {
        return this.config.getServerUrl();
    }

    public String getErrorUrl() {
        String errorPath = this.config.getErrorPath();
        if (errorPath == null || errorPath.trim().isEmpty()) {
            return null;
        }
        return (getScheme() + "://" + getHost()) + "/" + errorPath;
    }

    public String getAppUrl() {
        return this.appUrl;
    }

    public CapConfig getConfig() {
        return this.config;
    }

    public MessageHandler.Interceptor getCallInterceptor(String str) {
        return this.interceptors.get(str);
    }

    public void registerInterceptor(String str, MessageHandler.Interceptor interceptor) {
        this.interceptors.put(str, interceptor);
    }

    public void reset() {
        this.savedCalls = new HashMap();
        Iterator<PluginHandle> it = this.plugins.values().iterator();
        while (it.hasNext()) {
            it.next().getInstance().removeAllListeners();
        }
    }

    private void initWebView() {
        WebSettings settings = this.webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setGeolocationEnabled(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setJavaScriptCanOpenWindowsAutomatically(true);
        if (this.config.isMixedContentAllowed()) {
            settings.setMixedContentMode(0);
        }
        String appendedUserAgentString = this.config.getAppendedUserAgentString();
        if (appendedUserAgentString != null) {
            settings.setUserAgentString(settings.getUserAgentString() + " " + appendedUserAgentString);
        }
        String overriddenUserAgentString = this.config.getOverriddenUserAgentString();
        if (overriddenUserAgentString != null) {
            settings.setUserAgentString(overriddenUserAgentString);
        }
        String backgroundColor = this.config.getBackgroundColor();
        if (backgroundColor != null) {
            try {
                this.webView.setBackgroundColor(WebColor.parseColor(backgroundColor));
            } catch (IllegalArgumentException unused) {
                Logger.debug("WebView background color not applied");
            }
        }
        settings.setDisplayZoomControls(false);
        settings.setBuiltInZoomControls(this.config.isZoomableWebView());
        if (this.config.isInitialFocus()) {
            this.webView.requestFocusFromTouch();
        }
        WebView.setWebContentsDebuggingEnabled(this.config.isWebContentsDebuggingEnabled());
        this.appUrlConfig = getServerUrl();
        String host = getHost();
        this.authorities.add(host);
        String scheme = getScheme();
        String str = scheme + "://" + host;
        this.localUrl = str;
        if (this.appUrlConfig != null) {
            try {
                URL url = new URL(this.appUrlConfig);
                this.authorities.add(url.getAuthority());
                this.localUrl = url.getProtocol() + "://" + url.getAuthority();
                this.appUrl = this.appUrlConfig;
            } catch (Exception e) {
                Logger.error("Provided server url is invalid: " + e.getMessage());
                return;
            }
        } else {
            this.appUrl = str;
            if (!scheme.equals("http") && !scheme.equals("https")) {
                this.appUrl += "/";
            }
        }
        String startPath = this.config.getStartPath();
        if (startPath == null || startPath.trim().isEmpty()) {
            return;
        }
        this.appUrl += startPath;
    }

    private void registerAllPlugins() {
        registerPlugin(CapacitorCookies.class);
        registerPlugin(com.getcapacitor.plugin.WebView.class);
        registerPlugin(CapacitorHttp.class);
        registerPlugin(SystemBars.class);
        Iterator<Class<? extends Plugin>> it = this.initialPlugins.iterator();
        while (it.hasNext()) {
            registerPlugin(it.next());
        }
        Iterator<Plugin> it2 = this.pluginInstances.iterator();
        while (it2.hasNext()) {
            registerPluginInstance(it2.next());
        }
    }

    public void registerPlugins(Class<? extends Plugin>[] clsArr) {
        for (Class<? extends Plugin> cls : clsArr) {
            registerPlugin(cls);
        }
    }

    public void registerPluginInstances(Plugin[] pluginArr) {
        for (Plugin plugin : pluginArr) {
            registerPluginInstance(plugin);
        }
    }

    public void registerPlugin(Class<? extends Plugin> cls) {
        String strPluginId = pluginId(cls);
        if (strPluginId == null) {
            return;
        }
        if (isDisabled(strPluginId)) {
            Logger.debug("Not registering disabled plugin: " + strPluginId);
            return;
        }
        try {
            this.plugins.put(strPluginId, new PluginHandle(this, cls));
        } catch (InvalidPluginException unused) {
            logInvalidPluginException(cls);
        } catch (PluginLoadException e) {
            logPluginLoadException(cls, e);
        }
    }

    /* JADX WARN: Multi-variable type inference failed */
    public void registerPluginInstance(Plugin plugin) {
        Class<?> cls = plugin.getClass();
        String strPluginId = pluginId(cls);
        if (strPluginId == null) {
            return;
        }
        if (isDisabled(strPluginId)) {
            Logger.debug("Not registering disabled plugin: " + strPluginId);
            return;
        }
        try {
            this.plugins.put(strPluginId, new PluginHandle(this, plugin));
        } catch (InvalidPluginException unused) {
            logInvalidPluginException(cls);
        }
    }

    private boolean isDisabled(String str) {
        return DISABLEABLE_PLUGINS.contains(str) && this.config.getPluginConfiguration(str).getBoolean("disabled", false);
    }

    private String pluginId(Class<? extends Plugin> cls) {
        String strPluginName = pluginName(cls);
        String simpleName = cls.getSimpleName();
        if (strPluginName == null) {
            return null;
        }
        if (strPluginName.equals("")) {
            strPluginName = simpleName;
        }
        Logger.debug("Registering plugin instance: " + strPluginName);
        return strPluginName;
    }

    private String pluginName(Class<? extends Plugin> cls) {
        CapacitorPlugin capacitorPlugin = (CapacitorPlugin) cls.getAnnotation(CapacitorPlugin.class);
        if (capacitorPlugin == null) {
            Logger.error("Plugin doesn't have the @CapacitorPlugin annotation. Please add it");
            return null;
        }
        return capacitorPlugin.name();
    }

    private void logInvalidPluginException(Class<? extends Plugin> cls) {
        Logger.error("Plugin " + cls.getName() + " is invalid. Ensure the @CapacitorPlugin annotation exists on the plugin class and the class extends Plugin");
    }

    private void logPluginLoadException(Class<? extends Plugin> cls, Exception exc) {
        Logger.error("Plugin " + cls.getName() + " failed to load", exc);
    }

    public PluginHandle getPlugin(String str) {
        return this.plugins.get(str);
    }

    @Deprecated
    public PluginHandle getPluginWithRequestCode(int i) {
        for (PluginHandle pluginHandle : this.plugins.values()) {
            CapacitorPlugin pluginAnnotation = pluginHandle.getPluginAnnotation();
            if (pluginAnnotation != null) {
                for (int i2 : pluginAnnotation.requestCodes()) {
                    if (i2 == i) {
                        return pluginHandle;
                    }
                }
            }
        }
        return null;
    }

    public void callPluginMethod(String str, final String str2, final PluginCall pluginCall) {
        try {
            final PluginHandle plugin = getPlugin(str);
            if (plugin == null) {
                Logger.error("unable to find plugin : " + str);
                pluginCall.errorCallback("unable to find plugin : " + str);
            } else {
                if (Logger.shouldLog()) {
                    Logger.verbose("callback: " + pluginCall.getCallbackId() + ", pluginId: " + plugin.getId() + ", methodName: " + str2 + ", methodData: " + pluginCall.getData().toString());
                }
                this.taskHandler.post(new Runnable() { // from class: com.getcapacitor.Bridge$$ExternalSyntheticLambda0
                    @Override // java.lang.Runnable
                    public final void run() {
                        this.f$0.lambda$callPluginMethod$0(plugin, str2, pluginCall);
                    }
                });
            }
        } catch (Exception e) {
            Logger.error(Logger.tags("callPluginMethod"), "error : " + e, null);
            pluginCall.errorCallback(e.toString());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$callPluginMethod$0(PluginHandle pluginHandle, String str, PluginCall pluginCall) {
        try {
            pluginHandle.invoke(str, pluginCall);
            if (pluginCall.isKeptAlive()) {
                saveCall(pluginCall);
            }
        } catch (InvalidPluginMethodException | PluginLoadException e) {
            Logger.error("Unable to execute plugin method", e);
        } catch (Exception e2) {
            Logger.error("Serious error executing plugin", e2);
            throw new RuntimeException(e2);
        }
    }

    public void eval(final String str, final ValueCallback<String> valueCallback) {
        new Handler(this.context.getMainLooper()).post(new Runnable() { // from class: com.getcapacitor.Bridge$$ExternalSyntheticLambda1
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$eval$1(str, valueCallback);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$eval$1(String str, ValueCallback valueCallback) {
        this.webView.evaluateJavascript(str, valueCallback);
    }

    public void logToJs(String str, String str2) {
        eval("window.Capacitor.logJs(\"" + str + "\", \"" + str2 + "\")", null);
    }

    public void logToJs(String str) {
        logToJs(str, "log");
    }

    public void triggerJSEvent(String str, String str2) {
        eval("window.Capacitor.triggerEvent(\"" + str + "\", \"" + str2 + "\")", new ValueCallback() { // from class: com.getcapacitor.Bridge$$ExternalSyntheticLambda2
            @Override // android.webkit.ValueCallback
            public final void onReceiveValue(Object obj) {
                Bridge.lambda$triggerJSEvent$2((String) obj);
            }
        });
    }

    public void triggerJSEvent(String str, String str2, String str3) {
        eval("window.Capacitor.triggerEvent(\"" + str + "\", \"" + str2 + "\", " + str3 + ")", new ValueCallback() { // from class: com.getcapacitor.Bridge$$ExternalSyntheticLambda4
            @Override // android.webkit.ValueCallback
            public final void onReceiveValue(Object obj) {
                Bridge.lambda$triggerJSEvent$3((String) obj);
            }
        });
    }

    public void triggerWindowJSEvent(String str) {
        triggerJSEvent(str, "window");
    }

    public void triggerWindowJSEvent(String str, String str2) {
        triggerJSEvent(str, "window", str2);
    }

    public void triggerDocumentJSEvent(String str) {
        triggerJSEvent(str, "document");
    }

    public void triggerDocumentJSEvent(String str, String str2) {
        triggerJSEvent(str, "document", str2);
    }

    public void execute(Runnable runnable) {
        this.taskHandler.post(runnable);
    }

    public void executeOnMainThread(Runnable runnable) {
        new Handler(this.context.getMainLooper()).post(runnable);
    }

    public void saveCall(PluginCall pluginCall) {
        this.savedCalls.put(pluginCall.getCallbackId(), pluginCall);
    }

    public PluginCall getSavedCall(String str) {
        if (str == null) {
            return null;
        }
        return this.savedCalls.get(str);
    }

    PluginCall getPluginCallForLastActivity() {
        PluginCall pluginCall = this.pluginCallForLastActivity;
        this.pluginCallForLastActivity = null;
        return pluginCall;
    }

    void setPluginCallForLastActivity(PluginCall pluginCall) {
        this.pluginCallForLastActivity = pluginCall;
    }

    public void releaseCall(PluginCall pluginCall) {
        releaseCall(pluginCall.getCallbackId());
    }

    public void releaseCall(String str) {
        this.savedCalls.remove(str);
    }

    protected PluginCall getPermissionCall(String str) {
        LinkedList<String> linkedList = this.savedPermissionCallIds.get(str);
        return getSavedCall(linkedList != null ? linkedList.poll() : null);
    }

    protected void savePermissionCall(PluginCall pluginCall) {
        if (pluginCall != null) {
            if (!this.savedPermissionCallIds.containsKey(pluginCall.getPluginId())) {
                this.savedPermissionCallIds.put(pluginCall.getPluginId(), new LinkedList<>());
            }
            this.savedPermissionCallIds.get(pluginCall.getPluginId()).add(pluginCall.getCallbackId());
            saveCall(pluginCall);
        }
    }

    public <I, O> ActivityResultLauncher<I> registerForActivityResult(ActivityResultContract<I, O> activityResultContract, ActivityResultCallback<O> activityResultCallback) {
        Fragment fragment = this.fragment;
        if (fragment != null) {
            return fragment.registerForActivityResult(activityResultContract, activityResultCallback);
        }
        return this.context.registerForActivityResult(activityResultContract, activityResultCallback);
    }

    private JSInjector getJSInjector() {
        try {
            String globalJS = JSExport.getGlobalJS(this.context, this.config.isLoggingEnabled(), isDevMode(), this.config.getPluginConfiguration("CapacitorCookies").isPatchEnabled(), this.config.getPluginConfiguration("CapacitorHttp").isPatchEnabled());
            String bridgeJS = JSExport.getBridgeJS(this.context);
            String pluginJS = JSExport.getPluginJS(this.plugins.values());
            String cordovaJS = JSExport.getCordovaJS(this.context);
            String cordovaPluginJS = JSExport.getCordovaPluginJS(this.context);
            String cordovaPluginsFileJS = JSExport.getCordovaPluginsFileJS(this.context);
            String str = "window.WEBVIEW_SERVER_URL = '" + this.localUrl + "';";
            String miscFileJS = JSExport.getMiscFileJS(this.miscJSFileInjections, this.context);
            this.miscJSFileInjections = new ArrayList<>();
            this.canInjectJS = false;
            return new JSInjector(globalJS, bridgeJS, pluginJS, cordovaJS, cordovaPluginJS, cordovaPluginsFileJS, str, miscFileJS);
        } catch (Exception e) {
            Logger.error("Unable to export Capacitor JS. App will not function!", e);
            return null;
        }
    }

    private void installDisplayFeatures(String str) {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            try {
                WebViewCompat.addDocumentStartJavaScript(this.webView, JSExport.getDisplayFeaturesJS(this.context), Collections.singleton(str));
                this.displayFeatures = new DisplayFeatures(this.context, this.webView);
                return;
            } catch (JSExportException | IllegalArgumentException e) {
                Logger.error("Unable to install the Display Features polyfill", e);
                return;
            }
        }
        Logger.warn("Display Features polyfill not installed: this WebView does not support document start scripts");
    }

    public void injectScriptBeforeLoad(String str) {
        if (this.canInjectJS.booleanValue()) {
            this.miscJSFileInjections.add(str);
        }
    }

    public void restoreInstanceState(Bundle bundle) {
        String string = bundle.getString(BUNDLE_LAST_PLUGIN_ID_KEY);
        String string2 = bundle.getString(BUNDLE_LAST_PLUGIN_CALL_METHOD_NAME_KEY);
        String string3 = bundle.getString(BUNDLE_PLUGIN_CALL_OPTIONS_SAVED_KEY);
        if (string != null) {
            if (string3 != null) {
                try {
                    this.pluginCallForLastActivity = new PluginCall(this.msgHandler, string, PluginCall.CALLBACK_ID_DANGLING, string2, new JSObject(string3));
                } catch (JSONException e) {
                    Logger.error("Unable to restore plugin call, unable to parse persisted JSON object", e);
                }
            }
            Bundle bundle2 = bundle.getBundle(BUNDLE_PLUGIN_CALL_BUNDLE_KEY);
            PluginHandle plugin = getPlugin(string);
            if (bundle2 != null && plugin != null) {
                plugin.getInstance().restoreState(bundle2);
            } else {
                Logger.error("Unable to restore last plugin call");
            }
        }
    }

    public void saveInstanceState(Bundle bundle) {
        PluginHandle plugin;
        Logger.debug("Saving instance state!");
        PluginCall pluginCall = this.pluginCallForLastActivity;
        if (pluginCall == null || (plugin = getPlugin(pluginCall.getPluginId())) == null) {
            return;
        }
        Bundle bundleSaveInstanceState = plugin.getInstance().saveInstanceState();
        if (bundleSaveInstanceState != null) {
            bundle.putString(BUNDLE_LAST_PLUGIN_ID_KEY, pluginCall.getPluginId());
            bundle.putString(BUNDLE_LAST_PLUGIN_CALL_METHOD_NAME_KEY, pluginCall.getMethodName());
            bundle.putString(BUNDLE_PLUGIN_CALL_OPTIONS_SAVED_KEY, pluginCall.getData().toString());
            bundle.putBundle(BUNDLE_PLUGIN_CALL_BUNDLE_KEY, bundleSaveInstanceState);
            return;
        }
        Logger.error("Couldn't save last " + pluginCall.getPluginId() + "'s Plugin " + pluginCall.getMethodName() + " call");
    }

    boolean onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        if (getPluginWithRequestCode(i) == null) {
            Logger.debug("Unable to find a Capacitor plugin to handle permission requestCode, trying Cordova plugins " + i);
            PluginHandle plugin = getPlugin("__CordovaPlugin");
            if (plugin != null) {
                Plugin pluginHandle = plugin.getInstance();
                pluginHandle.handleRequestPermissionsResult(i, strArr, iArr);
                return pluginHandle.hasDefinedRequiredPermissions();
            }
        }
        return false;
    }

    protected boolean validatePermissions(Plugin plugin, PluginCall pluginCall, Map<String, Boolean> map) {
        SharedPreferences sharedPreferences = getContext().getSharedPreferences(PERMISSION_PREFS_NAME, 0);
        for (Map.Entry<String, Boolean> entry : map.entrySet()) {
            String key = entry.getKey();
            if (entry.getValue().booleanValue()) {
                if (sharedPreferences.getString(key, null) != null) {
                    SharedPreferences.Editor editorEdit = sharedPreferences.edit();
                    editorEdit.remove(key);
                    editorEdit.apply();
                }
            } else {
                SharedPreferences.Editor editorEdit2 = sharedPreferences.edit();
                if (ActivityCompat.shouldShowRequestPermissionRationale(getActivity(), key)) {
                    editorEdit2.putString(key, PermissionState.PROMPT_WITH_RATIONALE.toString());
                } else {
                    editorEdit2.putString(key, PermissionState.DENIED.toString());
                }
                editorEdit2.apply();
            }
        }
        String[] strArr = (String[]) map.keySet().toArray(new String[0]);
        if (PermissionHelper.hasDefinedPermissions(getContext(), strArr)) {
            return true;
        }
        StringBuilder sb = new StringBuilder("Missing the following permissions in AndroidManifest.xml:\n");
        for (String str : PermissionHelper.getUndefinedPermissions(getContext(), strArr)) {
            sb.append(str + "\n");
        }
        pluginCall.reject(sb.toString());
        return false;
    }

    protected Map<String, PermissionState> getPermissionStates(Plugin plugin) {
        PermissionState permissionStateByState;
        HashMap map = new HashMap();
        CapacitorPlugin pluginAnnotation = plugin.getPluginHandle().getPluginAnnotation();
        if (pluginAnnotation != null) {
            for (Permission permission : pluginAnnotation.permissions()) {
                if (permission.strings().length == 0 || (permission.strings().length == 1 && permission.strings()[0].isEmpty())) {
                    String strAlias = permission.alias();
                    if (!strAlias.isEmpty() && ((PermissionState) map.get(strAlias)) == null) {
                        map.put(strAlias, PermissionState.GRANTED);
                    }
                } else {
                    for (String str : permission.strings()) {
                        String strAlias2 = permission.alias().isEmpty() ? str : permission.alias();
                        if (ActivityCompat.checkSelfPermission(getContext(), str) == 0) {
                            permissionStateByState = PermissionState.GRANTED;
                        } else {
                            PermissionState permissionState = PermissionState.PROMPT;
                            String string = getContext().getSharedPreferences(PERMISSION_PREFS_NAME, 0).getString(str, null);
                            permissionStateByState = string != null ? PermissionState.byState(string) : permissionState;
                        }
                        PermissionState permissionState2 = (PermissionState) map.get(strAlias2);
                        if (permissionState2 == null || permissionState2 == PermissionState.GRANTED) {
                            map.put(strAlias2, permissionStateByState);
                        }
                    }
                }
            }
            return map;
        }
        Logger.warn(String.format("getPermissionStates: missing @CapacitorPlugin annotation for plugin %s", plugin.getPluginHandle().getId()));
        return map;
    }

    boolean onActivityResult(int i, int i2, Intent intent) {
        PluginHandle pluginWithRequestCode = getPluginWithRequestCode(i);
        if (pluginWithRequestCode == null || pluginWithRequestCode.getInstance() == null) {
            Logger.debug("Unable to find a Capacitor plugin to handle requestCode, trying Cordova plugins " + i);
            PluginHandle plugin = getPlugin("__CordovaPlugin");
            if (plugin == null) {
                return false;
            }
            Plugin pluginHandle = plugin.getInstance();
            pluginHandle.handleOnActivityResult(i, i2, intent);
            return pluginHandle.hasRequiredPermissions();
        }
        pluginWithRequestCode.getInstance().handleOnActivityResult(i, i2, intent);
        return true;
    }

    public void onNewIntent(Intent intent) {
        Iterator<PluginHandle> it = this.plugins.values().iterator();
        while (it.hasNext()) {
            it.next().getInstance().handleOnNewIntent(intent);
        }
    }

    public void onConfigurationChanged(Configuration configuration) {
        Iterator<PluginHandle> it = this.plugins.values().iterator();
        while (it.hasNext()) {
            it.next().getInstance().handleOnConfigurationChanged(configuration);
        }
    }

    public void onRestart() {
        Iterator<PluginHandle> it = this.plugins.values().iterator();
        while (it.hasNext()) {
            it.next().getInstance().handleOnRestart();
        }
    }

    public void onStart() {
        DisplayFeatures displayFeatures = this.displayFeatures;
        if (displayFeatures != null) {
            displayFeatures.start();
        }
        Iterator<PluginHandle> it = this.plugins.values().iterator();
        while (it.hasNext()) {
            it.next().getInstance().handleOnStart();
        }
    }

    public void onResume() {
        Iterator<PluginHandle> it = this.plugins.values().iterator();
        while (it.hasNext()) {
            it.next().getInstance().handleOnResume();
        }
    }

    public void onPause() {
        Iterator<PluginHandle> it = this.plugins.values().iterator();
        while (it.hasNext()) {
            it.next().getInstance().handleOnPause();
        }
    }

    public void onStop() {
        DisplayFeatures displayFeatures = this.displayFeatures;
        if (displayFeatures != null) {
            displayFeatures.stop();
        }
        Iterator<PluginHandle> it = this.plugins.values().iterator();
        while (it.hasNext()) {
            it.next().getInstance().handleOnStop();
        }
    }

    public void onDestroy() {
        Iterator<PluginHandle> it = this.plugins.values().iterator();
        while (it.hasNext()) {
            it.next().getInstance().handleOnDestroy();
        }
        this.handlerThread.quitSafely();
        destroyWebViewWhenDetached();
    }

    public void onDetachedFromWindow() {
        destroyWebView();
    }

    private void destroyWebViewWhenDetached() {
        if (!this.webView.isAttachedToWindow()) {
            destroyWebView();
        } else {
            this.webView.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() { // from class: com.getcapacitor.Bridge.2
                @Override // android.view.View.OnAttachStateChangeListener
                public void onViewAttachedToWindow(View view) {
                }

                @Override // android.view.View.OnAttachStateChangeListener
                public void onViewDetachedFromWindow(View view) {
                    view.removeOnAttachStateChangeListener(this);
                    Bridge.this.destroyWebView();
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void destroyWebView() {
        if (this.webViewDestroyed) {
            return;
        }
        this.webViewDestroyed = true;
        this.webView.removeAllViews();
        this.webView.destroy();
    }

    public String getServerBasePath() {
        return this.localServer.getBasePath();
    }

    public void setServerBasePath(String str) {
        this.localServer.hostFiles(str);
        this.webView.post(new Runnable() { // from class: com.getcapacitor.Bridge$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$setServerBasePath$4();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setServerBasePath$4() {
        this.webView.loadUrl(this.appUrl);
    }

    public void setServerAssetPath(String str) {
        this.localServer.hostAssets(str);
        this.webView.post(new Runnable() { // from class: com.getcapacitor.Bridge$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$setServerAssetPath$5();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setServerAssetPath$5() {
        this.webView.loadUrl(this.appUrl);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$reload$6() {
        this.webView.loadUrl(this.appUrl);
    }

    public void reload() {
        this.webView.post(new Runnable() { // from class: com.getcapacitor.Bridge$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$reload$6();
            }
        });
    }

    public String getLocalUrl() {
        return this.localUrl;
    }

    public WebViewLocalServer getLocalServer() {
        return this.localServer;
    }

    public HostMask getAppAllowNavigationMask() {
        return this.appAllowNavigationMask;
    }

    public Set<String> getAllowedOriginRules() {
        return this.allowedOriginRules;
    }

    public BridgeWebViewClient getWebViewClient() {
        return this.webViewClient;
    }

    public void setWebViewClient(BridgeWebViewClient bridgeWebViewClient) {
        this.webViewClient = bridgeWebViewClient;
        this.webView.setWebViewClient(bridgeWebViewClient);
    }

    List<WebViewListener> getWebViewListeners() {
        return this.webViewListeners;
    }

    void setWebViewListeners(List<WebViewListener> list) {
        this.webViewListeners = list;
    }

    RouteProcessor getRouteProcessor() {
        return this.routeProcessor;
    }

    void setRouteProcessor(RouteProcessor routeProcessor) {
        this.routeProcessor = routeProcessor;
    }

    ServerPath getServerPath() {
        return this.serverPath;
    }

    public void addWebViewListener(WebViewListener webViewListener) {
        this.webViewListeners.add(webViewListener);
    }

    public void removeWebViewListener(WebViewListener webViewListener) {
        this.webViewListeners.remove(webViewListener);
    }

    public static class Builder {
        private AppCompatActivity activity;
        private Fragment fragment;
        private RouteProcessor routeProcessor;
        private ServerPath serverPath;
        private Bundle instanceState = null;
        private CapConfig config = null;
        private List<Class<? extends Plugin>> plugins = new ArrayList();
        private List<Plugin> pluginInstances = new ArrayList();
        private final List<WebViewListener> webViewListeners = new ArrayList();

        public Builder(AppCompatActivity appCompatActivity) {
            this.activity = appCompatActivity;
        }

        public Builder(Fragment fragment) {
            this.activity = (AppCompatActivity) fragment.getActivity();
            this.fragment = fragment;
        }

        public Builder setInstanceState(Bundle bundle) {
            this.instanceState = bundle;
            return this;
        }

        public Builder setConfig(CapConfig capConfig) {
            this.config = capConfig;
            return this;
        }

        public Builder setPlugins(List<Class<? extends Plugin>> list) {
            this.plugins = list;
            return this;
        }

        public Builder addPlugin(Class<? extends Plugin> cls) {
            this.plugins.add(cls);
            return this;
        }

        public Builder addPlugins(List<Class<? extends Plugin>> list) {
            Iterator<Class<? extends Plugin>> it = list.iterator();
            while (it.hasNext()) {
                addPlugin(it.next());
            }
            return this;
        }

        public Builder addPluginInstance(Plugin plugin) {
            this.pluginInstances.add(plugin);
            return this;
        }

        public Builder addPluginInstances(List<Plugin> list) {
            this.pluginInstances.addAll(list);
            return this;
        }

        public Builder addWebViewListener(WebViewListener webViewListener) {
            this.webViewListeners.add(webViewListener);
            return this;
        }

        public Builder addWebViewListeners(List<WebViewListener> list) {
            Iterator<WebViewListener> it = list.iterator();
            while (it.hasNext()) {
                addWebViewListener(it.next());
            }
            return this;
        }

        public Builder setRouteProcessor(RouteProcessor routeProcessor) {
            this.routeProcessor = routeProcessor;
            return this;
        }

        public Builder setServerPath(ServerPath serverPath) {
            this.serverPath = serverPath;
            return this;
        }

        public Bridge create() {
            Fragment fragment = this.fragment;
            WebView webView = (WebView) (fragment != null ? fragment.getView().findViewById(R.id.webview) : this.activity.findViewById(R.id.webview));
            final Bridge bridge = new Bridge(this.activity, this.serverPath, this.fragment, webView, this.plugins, this.pluginInstances, this.config);
            if (webView instanceof CapacitorWebView) {
                ((CapacitorWebView) webView).setBridge(bridge);
            }
            bridge.setWebViewListeners(this.webViewListeners);
            bridge.setRouteProcessor(this.routeProcessor);
            if (this.instanceState != null) {
                PluginHandle plugin = bridge.getPlugin("__CordovaPlugin");
                if (plugin != null) {
                    plugin.getInstance().restoreState(this.instanceState);
                }
                bridge.restoreInstanceState(this.instanceState);
            }
            bridge.registerInterceptor("message", new MessageHandler.Interceptor() { // from class: com.getcapacitor.Bridge$Builder$$ExternalSyntheticLambda0
                @Override // com.getcapacitor.MessageHandler.Interceptor
                public final void intercept(JSObject jSObject) {
                    Bridge.Builder.lambda$create$0(bridge, jSObject);
                }
            });
            bridge.registerInterceptor("js.error", new MessageHandler.Interceptor() { // from class: com.getcapacitor.Bridge$Builder$$ExternalSyntheticLambda1
                @Override // com.getcapacitor.MessageHandler.Interceptor
                public final void intercept(JSObject jSObject) {
                    Logger.error("JavaScript Error: " + jSObject.toString());
                }
            });
            return bridge;
        }

        static /* synthetic */ void lambda$create$0(Bridge bridge, JSObject jSObject) {
            try {
                String string = jSObject.getString("callbackId");
                String string2 = jSObject.getString("pluginId");
                String string3 = jSObject.getString("methodName");
                JSObject jSObject2 = jSObject.getJSObject("options", new JSObject());
                Logger.verbose(Logger.tags("Plugin"), "To native (Capacitor plugin): callbackId: " + string + ", pluginId: " + string2 + ", methodName: " + string3);
                bridge.callPluginMethod(string2, string3, new PluginCall(bridge.msgHandler, string2, string, string3, jSObject2));
            } catch (JSONException e) {
                Logger.error(e.getMessage());
            }
        }
    }
}
