package com.getcapacitor;

import android.content.Context;
import android.util.AttributeSet;
import android.view.KeyEvent;
import android.view.inputmethod.BaseInputConnection;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.webkit.WebView;

/* JADX INFO: loaded from: classes.dex */
public class CapacitorWebView extends WebView {
    private Bridge bridge;
    private BaseInputConnection capInputConnection;

    public CapacitorWebView(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
    }

    public void setBridge(Bridge bridge) {
        this.bridge = bridge;
    }

    @Override // android.webkit.WebView, android.view.View
    public InputConnection onCreateInputConnection(EditorInfo editorInfo) {
        CapConfig capConfigLoadDefault;
        Bridge bridge = this.bridge;
        if (bridge != null) {
            capConfigLoadDefault = bridge.getConfig();
        } else {
            capConfigLoadDefault = CapConfig.loadDefault(getContext());
        }
        if (capConfigLoadDefault.isInputCaptured()) {
            BaseInputConnection baseInputConnection = this.capInputConnection;
            if (baseInputConnection != null) {
                return baseInputConnection;
            }
            BaseInputConnection baseInputConnection2 = new BaseInputConnection(this, false);
            this.capInputConnection = baseInputConnection2;
            return baseInputConnection2;
        }
        return super.onCreateInputConnection(editorInfo);
    }

    @Override // android.webkit.WebView, android.view.ViewGroup, android.view.View
    public boolean dispatchKeyEvent(KeyEvent keyEvent) {
        if (keyEvent.getAction() == 2) {
            evaluateJavascript("document.activeElement.value = document.activeElement.value + '" + keyEvent.getCharacters() + "';", null);
            return false;
        }
        return super.dispatchKeyEvent(keyEvent);
    }
}
