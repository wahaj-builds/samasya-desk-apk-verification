package com.getcapacitor.plugin;

import android.R;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.res.Configuration;
import android.util.TypedValue;
import android.view.View;
import android.view.Window;
import android.webkit.ValueCallback;
import androidx.core.graphics.Insets;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.webkit.WebViewCompat;
import com.getcapacitor.JSObject;
import com.getcapacitor.Logger;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.WebViewListener;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/* JADX INFO: loaded from: classes.dex */
@CapacitorPlugin
public class SystemBars extends Plugin {
    static final String BAR_GESTURE_BAR = "NavigationBar";
    static final String BAR_STATUS_BAR = "StatusBar";
    static final String INSETS_HANDLING_CSS = "css";
    static final String INSETS_HANDLING_DISABLE = "disable";
    static final String INSETS_HANDLING_NATIVE = "native";
    static final String STYLE_DARK = "DARK";
    static final String STYLE_DEFAULT = "DEFAULT";
    static final String STYLE_LIGHT = "LIGHT";
    private static final Pattern WEBVIEW_MAJOR_VERSION_PATTERN = Pattern.compile("\\d+");
    private static final int WEBVIEW_VERSION_WITH_SAFE_AREA_FIX = 140;
    static final String viewportMetaJSFunction = "function capacitorSystemBarsCheckMetaViewport() {\n    const meta = document.querySelectorAll(\"meta[name=viewport]\");\n    if (meta.length == 0) {\n        return false;\n    }\n    // get the last found meta viewport tag\n    const metaContent = meta[meta.length - 1].content;\n    return metaContent.includes(\"viewport-fit=cover\");\n}\ncapacitorSystemBarsCheckMetaViewport();\n";
    private WebViewListener webViewListener;
    private String insetsHandling = INSETS_HANDLING_NATIVE;
    private boolean hasViewportCover = false;
    private String currentStatusBarStyle = STYLE_DEFAULT;
    private String currentGestureBarStyle = STYLE_DEFAULT;

    private void warnAboutUnsupportedConfigurationValues() {
        boolean z = this.bridge.getConfig().getPluginConfiguration("Keyboard").getBoolean("resizeOnFullScreen", false);
        if (INSETS_HANDLING_DISABLE.equals(this.insetsHandling) || !z) {
            return;
        }
        Logger.warn("SystemBars", "You should omit `Keyboard.resizeOnFullScreen` in your `capacitor.config.json`. Other values can lead to unexpected behavior.");
    }

    @Override // com.getcapacitor.Plugin
    public void load() {
        super.load();
        initSystemBars();
    }

    @Override // com.getcapacitor.Plugin
    protected void handleOnStart() {
        super.handleOnStart();
        if (!INSETS_HANDLING_DISABLE.equals(this.insetsHandling) && this.webViewListener == null) {
            this.webViewListener = new AnonymousClass1();
            getBridge().addWebViewListener(this.webViewListener);
        }
    }

    /* JADX INFO: renamed from: com.getcapacitor.plugin.SystemBars$1, reason: invalid class name */
    class AnonymousClass1 extends WebViewListener {
        AnonymousClass1() {
        }

        @Override // com.getcapacitor.WebViewListener
        public void onPageCommitVisible(android.webkit.WebView webView, String str) {
            super.onPageCommitVisible(webView, str);
            SystemBars.this.bridge.getWebView().evaluateJavascript(SystemBars.viewportMetaJSFunction, new ValueCallback() { // from class: com.getcapacitor.plugin.SystemBars$1$$ExternalSyntheticLambda0
                @Override // android.webkit.ValueCallback
                public final void onReceiveValue(Object obj) {
                    this.f$0.lambda$onPageCommitVisible$0((String) obj);
                }
            });
        }

        /* JADX INFO: Access modifiers changed from: private */
        public /* synthetic */ void lambda$onPageCommitVisible$0(String str) {
            SystemBars.this.hasViewportCover = str.equals("true");
            SystemBars.this.bridge.getWebView().requestApplyInsets();
        }
    }

    @Override // com.getcapacitor.Plugin
    protected void handleOnConfigurationChanged(Configuration configuration) {
        super.handleOnConfigurationChanged(configuration);
        getActivity().getWindow().getDecorView().post(new Runnable() { // from class: com.getcapacitor.plugin.SystemBars$$ExternalSyntheticLambda7
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$handleOnConfigurationChanged$0();
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$handleOnConfigurationChanged$0() {
        setStyle(this.currentGestureBarStyle, BAR_GESTURE_BAR);
        setStyle(this.currentStatusBarStyle, BAR_STATUS_BAR);
    }

    private void initSystemBars() {
        this.hasViewportCover = "cover".equals(getConfig().getString("initialViewportFitValueHint", ""));
        final String upperCase = getConfig().getString("style", STYLE_DEFAULT).toUpperCase(Locale.US);
        final boolean z = getConfig().getBoolean("hidden", false);
        String string = getConfig().getString("insetsHandling", INSETS_HANDLING_NATIVE);
        if (INSETS_HANDLING_CSS.equals(string) || INSETS_HANDLING_DISABLE.equals(string) || INSETS_HANDLING_NATIVE.equals(string)) {
            this.insetsHandling = string;
        } else {
            Logger.warn("SystemBars", "Unknown insetsHandling value '" + string + "'. Falling back to 'native'.");
            this.insetsHandling = INSETS_HANDLING_NATIVE;
        }
        warnAboutUnsupportedConfigurationValues();
        initWindowInsetsListener();
        getBridge().executeOnMainThread(new Runnable() { // from class: com.getcapacitor.plugin.SystemBars$$ExternalSyntheticLambda4
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$initSystemBars$1(upperCase, z);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$initSystemBars$1(String str, boolean z) {
        setStyle(str, "");
        setHidden(z, "");
    }

    @PluginMethod
    public void setStyle(final PluginCall pluginCall) {
        final String string = pluginCall.getString("bar", "");
        final String string2 = pluginCall.getString("style", STYLE_DEFAULT);
        getBridge().executeOnMainThread(new Runnable() { // from class: com.getcapacitor.plugin.SystemBars$$ExternalSyntheticLambda3
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$setStyle$2(string2, string, pluginCall);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$setStyle$2(String str, String str2, PluginCall pluginCall) {
        setStyle(str, str2);
        pluginCall.resolve();
    }

    @PluginMethod
    public void getStyle(final PluginCall pluginCall) {
        final String string = pluginCall.getString("bar", BAR_STATUS_BAR);
        getBridge().executeOnMainThread(new Runnable() { // from class: com.getcapacitor.plugin.SystemBars$$ExternalSyntheticLambda5
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$getStyle$3(string, pluginCall);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$getStyle$3(String str, PluginCall pluginCall) {
        JSObject jSObject = new JSObject();
        jSObject.put("style", str.equals(BAR_GESTURE_BAR) ? this.currentGestureBarStyle : this.currentStatusBarStyle);
        pluginCall.resolve(jSObject);
    }

    @PluginMethod
    public void show(final PluginCall pluginCall) {
        final String string = pluginCall.getString("bar", "");
        getBridge().executeOnMainThread(new Runnable() { // from class: com.getcapacitor.plugin.SystemBars$$ExternalSyntheticLambda0
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$show$4(string, pluginCall);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$show$4(String str, PluginCall pluginCall) {
        setHidden(false, str);
        pluginCall.resolve();
    }

    @PluginMethod
    public void hide(final PluginCall pluginCall) {
        final String string = pluginCall.getString("bar", "");
        getBridge().executeOnMainThread(new Runnable() { // from class: com.getcapacitor.plugin.SystemBars$$ExternalSyntheticLambda6
            @Override // java.lang.Runnable
            public final void run() {
                this.f$0.lambda$hide$5(string, pluginCall);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$hide$5(String str, PluginCall pluginCall) {
        setHidden(true, str);
        pluginCall.resolve();
    }

    @PluginMethod
    public void setAnimation(PluginCall pluginCall) {
        pluginCall.resolve();
    }

    private void initWindowInsetsListener() {
        if (INSETS_HANDLING_DISABLE.equals(this.insetsHandling)) {
            return;
        }
        ViewCompat.setOnApplyWindowInsetsListener(getActivity().getWindow().getDecorView(), new OnApplyWindowInsetsListener() { // from class: com.getcapacitor.plugin.SystemBars$$ExternalSyntheticLambda1
            @Override // androidx.core.view.OnApplyWindowInsetsListener
            public final WindowInsetsCompat onApplyWindowInsets(View view, WindowInsetsCompat windowInsetsCompat) {
                return this.f$0.lambda$initWindowInsetsListener$6(view, windowInsetsCompat);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ WindowInsetsCompat lambda$initWindowInsetsListener$6(View view, WindowInsetsCompat windowInsetsCompat) {
        boolean z = getWebViewMajorVersion().intValue() >= WEBVIEW_VERSION_WITH_SAFE_AREA_FIX && this.hasViewportCover;
        Insets insets = windowInsetsCompat.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
        Insets insets2 = windowInsetsCompat.getInsets(WindowInsetsCompat.Type.ime());
        boolean z2 = (getActivity().getWindow().getAttributes().softInputMode & 240) == 48;
        boolean z3 = !z2 && windowInsetsCompat.isVisible(WindowInsetsCompat.Type.ime());
        if (z) {
            view.setPadding(0, 0, 0, z3 ? insets2.bottom : 0);
            WindowInsetsCompat windowInsetsCompatBuild = withoutOverlayingKeyboard(new WindowInsetsCompat.Builder(windowInsetsCompat).setInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout(), Insets.of(insets.left, insets.top, insets.right, getBottomInset(insets, insets2, z3))), z2).build();
            injectSafeAreaCSS(windowInsetsCompatBuild);
            return windowInsetsCompatBuild;
        }
        view.setPadding(insets.left, insets.top, insets.right, z3 ? insets2.bottom : insets.bottom);
        WindowInsetsCompat windowInsetsCompatBuild2 = withoutOverlayingKeyboard(new WindowInsetsCompat.Builder(windowInsetsCompat).setInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout(), Insets.of(0, 0, 0, 0)), z2).build();
        injectSafeAreaCSS(windowInsetsCompatBuild2);
        return windowInsetsCompatBuild2;
    }

    private WindowInsetsCompat.Builder withoutOverlayingKeyboard(WindowInsetsCompat.Builder builder, boolean z) {
        return !z ? builder : builder.setInsets(WindowInsetsCompat.Type.ime(), Insets.NONE).setVisible(WindowInsetsCompat.Type.ime(), false);
    }

    private void injectSafeAreaCSS(WindowInsetsCompat windowInsetsCompat) {
        if (INSETS_HANDLING_CSS.equals(this.insetsHandling)) {
            Insets insets = windowInsetsCompat.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            float f = getActivity().getResources().getDisplayMetrics().density;
            final int cssPixels = toCssPixels(insets.top, f);
            final int cssPixels2 = toCssPixels(insets.right, f);
            final int cssPixels3 = toCssPixels(insets.bottom, f);
            final int cssPixels4 = toCssPixels(insets.left, f);
            getBridge().executeOnMainThread(new Runnable() { // from class: com.getcapacitor.plugin.SystemBars$$ExternalSyntheticLambda2
                @Override // java.lang.Runnable
                public final void run() {
                    this.f$0.lambda$injectSafeAreaCSS$7(cssPixels, cssPixels2, cssPixels3, cssPixels4);
                }
            });
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$injectSafeAreaCSS$7(int i, int i2, int i3, int i4) {
        if (this.bridge == null || this.bridge.getWebView() == null) {
            return;
        }
        this.bridge.getWebView().evaluateJavascript(String.format(Locale.US, "try {\n  document.documentElement.style.setProperty(\"--safe-area-inset-top\", \"%dpx\");\n  document.documentElement.style.setProperty(\"--safe-area-inset-right\", \"%dpx\");\n  document.documentElement.style.setProperty(\"--safe-area-inset-bottom\", \"%dpx\");\n  document.documentElement.style.setProperty(\"--safe-area-inset-left\", \"%dpx\");\n} catch(e) { console.error('Error injecting safe area CSS:', e); }\n", Integer.valueOf(i), Integer.valueOf(i2), Integer.valueOf(i3), Integer.valueOf(i4)), null);
    }

    static int toCssPixels(int i, float f) {
        return (int) Math.ceil(i / f);
    }

    private void setStyle(String str, String str2) {
        String upperCase = str.toUpperCase(Locale.US);
        if (!upperCase.equals(STYLE_DARK) && !upperCase.equals(STYLE_LIGHT)) {
            upperCase = STYLE_DEFAULT;
        }
        String styleForTheme = upperCase.equals(STYLE_DEFAULT) ? getStyleForTheme() : upperCase;
        Window window = getActivity().getWindow();
        WindowInsetsControllerCompat insetsController = WindowCompat.getInsetsController(window, window.getDecorView());
        if (str2.isEmpty() || str2.equals(BAR_STATUS_BAR)) {
            this.currentStatusBarStyle = upperCase;
            insetsController.setAppearanceLightStatusBars(!styleForTheme.equals(STYLE_DARK));
        }
        if (str2.isEmpty() || str2.equals(BAR_GESTURE_BAR)) {
            this.currentGestureBarStyle = upperCase;
            insetsController.setAppearanceLightNavigationBars(!styleForTheme.equals(STYLE_DARK));
        }
        getActivity().getWindow().getDecorView().setBackgroundColor(getThemeColor(getContext(), R.attr.windowBackground));
    }

    private void setHidden(boolean z, String str) {
        Window window = getActivity().getWindow();
        WindowInsetsControllerCompat insetsController = WindowCompat.getInsetsController(window, window.getDecorView());
        if (z) {
            if (str.isEmpty()) {
                insetsController.hide(WindowInsetsCompat.Type.systemBars());
                return;
            } else if (str.equals(BAR_STATUS_BAR)) {
                insetsController.hide(WindowInsetsCompat.Type.statusBars());
                return;
            } else {
                if (str.equals(BAR_GESTURE_BAR)) {
                    insetsController.hide(WindowInsetsCompat.Type.navigationBars());
                    return;
                }
                return;
            }
        }
        if (str.isEmpty()) {
            insetsController.show(WindowInsetsCompat.Type.systemBars());
        } else if (str.equals(BAR_STATUS_BAR)) {
            insetsController.show(WindowInsetsCompat.Type.statusBars());
        } else if (str.equals(BAR_GESTURE_BAR)) {
            insetsController.show(WindowInsetsCompat.Type.navigationBars());
        }
    }

    private String getStyleForTheme() {
        if ((getActivity().getResources().getConfiguration().uiMode & 48) != 32) {
            return STYLE_LIGHT;
        }
        return STYLE_DARK;
    }

    public int getThemeColor(Context context, int i) {
        TypedValue typedValue = new TypedValue();
        context.getTheme().resolveAttribute(i, typedValue, true);
        return typedValue.data;
    }

    private Integer getWebViewMajorVersion() {
        PackageInfo currentWebViewPackage = WebViewCompat.getCurrentWebViewPackage(getContext());
        return Integer.valueOf(currentWebViewPackage != null ? parseWebViewMajorVersion(currentWebViewPackage.versionName) : 0);
    }

    static int parseWebViewMajorVersion(String str) {
        if (str == null) {
            return 0;
        }
        Matcher matcher = WEBVIEW_MAJOR_VERSION_PATTERN.matcher(str);
        if (!matcher.find()) {
            return 0;
        }
        try {
            return Integer.parseInt(matcher.group());
        } catch (NumberFormatException unused) {
            return 0;
        }
    }

    private int getBottomInset(Insets insets, Insets insets2, boolean z) {
        if (z) {
            return Math.max(0, insets.bottom - insets2.bottom);
        }
        return insets.bottom;
    }
}
