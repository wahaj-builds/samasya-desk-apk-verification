package com.getcapacitor;

import android.app.Activity;
import android.graphics.Rect;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebView;
import androidx.core.content.ContextCompat;
import androidx.core.util.Consumer;
import androidx.window.java.layout.WindowInfoTrackerCallbackAdapter;
import androidx.window.layout.DisplayFeature;
import androidx.window.layout.FoldingFeature;
import androidx.window.layout.WindowInfoTracker;
import androidx.window.layout.WindowLayoutInfo;

/* JADX INFO: loaded from: classes.dex */
class DisplayFeatures {
    static final String NATIVE_INTERFACE_NAME = "__osDisplayFeaturesNative";
    private final Activity activity;
    private DisplayFeaturesState current;
    private FoldingFeature foldingFeature;
    private final Consumer<WindowLayoutInfo> layoutInfoListener = new Consumer() { // from class: com.getcapacitor.DisplayFeatures$$ExternalSyntheticLambda0
        @Override // androidx.core.util.Consumer
        public final void accept(Object obj) {
            this.f$0.onWindowLayoutInfo((WindowLayoutInfo) obj);
        }
    };
    private volatile String state;
    private final WebView webView;
    private final View.OnLayoutChangeListener webViewLayoutListener;
    private final WindowInfoTrackerCallbackAdapter windowInfoTracker;

    /* JADX INFO: Access modifiers changed from: private */
    public /* synthetic */ void lambda$new$0(View view, int i, int i2, int i3, int i4, int i5, int i6, int i7, int i8) {
        refresh();
    }

    DisplayFeatures(Activity activity, WebView webView) {
        View.OnLayoutChangeListener onLayoutChangeListener = new View.OnLayoutChangeListener() { // from class: com.getcapacitor.DisplayFeatures$$ExternalSyntheticLambda1
            @Override // android.view.View.OnLayoutChangeListener
            public final void onLayoutChange(View view, int i, int i2, int i3, int i4, int i5, int i6, int i7, int i8) {
                this.f$0.lambda$new$0(view, i, i2, i3, i4, i5, i6, i7, i8);
            }
        };
        this.webViewLayoutListener = onLayoutChangeListener;
        this.activity = activity;
        this.webView = webView;
        this.windowInfoTracker = new WindowInfoTrackerCallbackAdapter(WindowInfoTracker.getOrCreate(activity));
        DisplayFeaturesState displayFeaturesStateCompute = compute();
        this.current = displayFeaturesStateCompute;
        this.state = displayFeaturesStateCompute.toJson();
        webView.addJavascriptInterface(this, NATIVE_INTERFACE_NAME);
        webView.addOnLayoutChangeListener(onLayoutChangeListener);
    }

    @JavascriptInterface
    public String getState() {
        return this.state;
    }

    void start() {
        WindowInfoTrackerCallbackAdapter windowInfoTrackerCallbackAdapter = this.windowInfoTracker;
        Activity activity = this.activity;
        windowInfoTrackerCallbackAdapter.addWindowLayoutInfoListener(activity, ContextCompat.getMainExecutor(activity), this.layoutInfoListener);
    }

    void stop() {
        this.windowInfoTracker.removeWindowLayoutInfoListener(this.layoutInfoListener);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void onWindowLayoutInfo(WindowLayoutInfo windowLayoutInfo) {
        this.foldingFeature = null;
        for (DisplayFeature displayFeature : windowLayoutInfo.getDisplayFeatures()) {
            if (displayFeature instanceof FoldingFeature) {
                this.foldingFeature = (FoldingFeature) displayFeature;
                break;
            }
        }
        refresh();
    }

    private void refresh() {
        DisplayFeaturesState displayFeaturesStateCompute = compute();
        if (displayFeaturesStateCompute.hasSameLayout(this.current)) {
            return;
        }
        this.current = displayFeaturesStateCompute;
        this.state = displayFeaturesStateCompute.toJson();
        this.webView.evaluateJavascript("window.__osDisplayFeatures && window.__osDisplayFeatures.update(" + this.state + ")", null);
    }

    private DisplayFeaturesState compute() {
        int[] iArr = new int[2];
        this.webView.getLocationInWindow(iArr);
        return DisplayFeaturesState.compute(toFold(this.foldingFeature), iArr[0], iArr[1], this.webView.getWidth(), this.webView.getHeight(), this.activity.getResources().getDisplayMetrics().density);
    }

    private static DisplayFeaturesState.Fold toFold(FoldingFeature foldingFeature) {
        boolean z;
        boolean z2;
        if (foldingFeature == null) {
            return null;
        }
        Rect bounds = foldingFeature.getBounds();
        int i = bounds.left;
        int i2 = bounds.top;
        int i3 = bounds.right;
        int i4 = bounds.bottom;
        if (foldingFeature.getOrientation() == FoldingFeature.Orientation.VERTICAL) {
            z = true;
            z2 = true;
        } else {
            z = true;
            z2 = false;
        }
        return new DisplayFeaturesState.Fold(i, i2, i3, i4, z2, foldingFeature.isSeparating(), foldingFeature.getState() == FoldingFeature.State.HALF_OPENED ? z : false);
    }
}
