package com.getcapacitor;

import java.util.ArrayList;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/* JADX INFO: loaded from: classes.dex */
public class PluginCall {
    public static final String CALLBACK_ID_DANGLING = "-1";
    private final String callbackId;
    private final JSObject data;
    private boolean keepAlive = false;
    private final String methodName;
    private final MessageHandler msgHandler;
    private final String pluginId;

    public PluginCall(MessageHandler messageHandler, String str, String str2, String str3, JSObject jSObject) {
        this.msgHandler = messageHandler;
        this.pluginId = str;
        this.callbackId = str2;
        this.methodName = str3;
        this.data = jSObject;
    }

    public void successCallback(PluginResult pluginResult) {
        if (CALLBACK_ID_DANGLING.equals(this.callbackId)) {
            return;
        }
        this.msgHandler.sendResponseMessage(this, pluginResult, null);
    }

    public void resolve(JSObject jSObject) {
        this.msgHandler.sendResponseMessage(this, new PluginResult(jSObject), null);
    }

    public void resolve() {
        this.msgHandler.sendResponseMessage(this, null, null);
    }

    public void errorCallback(String str) {
        PluginResult pluginResult = new PluginResult();
        try {
            pluginResult.put("message", str);
        } catch (Exception e) {
            Logger.error(Logger.tags("Plugin"), e.toString(), null);
        }
        this.msgHandler.sendResponseMessage(this, null, pluginResult);
    }

    public void reject(String str, String str2, Exception exc, JSObject jSObject) {
        PluginResult pluginResult = new PluginResult();
        if (exc != null) {
            Logger.error(Logger.tags("Plugin"), str, exc);
        }
        try {
            pluginResult.put("message", str);
            pluginResult.put("code", str2);
            if (jSObject != null) {
                pluginResult.put("data", jSObject);
            }
        } catch (Exception e) {
            Logger.error(Logger.tags("Plugin"), e.getMessage(), e);
        }
        this.msgHandler.sendResponseMessage(this, null, pluginResult);
    }

    public void reject(String str, Exception exc, JSObject jSObject) {
        reject(str, null, exc, jSObject);
    }

    public void reject(String str, String str2, JSObject jSObject) {
        reject(str, str2, null, jSObject);
    }

    public void reject(String str, String str2, Exception exc) {
        reject(str, str2, exc, null);
    }

    public void reject(String str, JSObject jSObject) {
        reject(str, null, null, jSObject);
    }

    public void reject(String str, Exception exc) {
        reject(str, null, exc, null);
    }

    public void reject(String str, String str2) {
        reject(str, str2, null, null);
    }

    public void reject(String str) {
        reject(str, null, null, null);
    }

    public void unimplemented() {
        unimplemented("not implemented");
    }

    public void unimplemented(String str) {
        reject(str, "UNIMPLEMENTED", null, null);
    }

    public void unavailable() {
        unavailable("not available");
    }

    public void unavailable(String str) {
        reject(str, "UNAVAILABLE", null, null);
    }

    public String getPluginId() {
        return this.pluginId;
    }

    public String getCallbackId() {
        return this.callbackId;
    }

    public String getMethodName() {
        return this.methodName;
    }

    public JSObject getData() {
        return this.data;
    }

    public String getString(String str) {
        return getString(str, null);
    }

    public String getString(String str, String str2) {
        Object objOpt = this.data.opt(str);
        return (objOpt != null && (objOpt instanceof String)) ? (String) objOpt : str2;
    }

    public Integer getInt(String str) {
        return getInt(str, null);
    }

    public Integer getInt(String str, Integer num) {
        Object objOpt = this.data.opt(str);
        return (objOpt != null && (objOpt instanceof Integer)) ? (Integer) objOpt : num;
    }

    public Long getLong(String str) {
        return getLong(str, null);
    }

    public Long getLong(String str, Long l) {
        Object objOpt = this.data.opt(str);
        return (objOpt != null && (objOpt instanceof Long)) ? (Long) objOpt : l;
    }

    public Float getFloat(String str) {
        return getFloat(str, null);
    }

    public Float getFloat(String str, Float f) {
        Object objOpt = this.data.opt(str);
        if (objOpt != null) {
            if (objOpt instanceof Float) {
                return (Float) objOpt;
            }
            if (objOpt instanceof Double) {
                return Float.valueOf(((Double) objOpt).floatValue());
            }
            if (objOpt instanceof Integer) {
                return Float.valueOf(((Integer) objOpt).floatValue());
            }
        }
        return f;
    }

    public Double getDouble(String str) {
        return getDouble(str, null);
    }

    public Double getDouble(String str, Double d) {
        Object objOpt = this.data.opt(str);
        if (objOpt != null) {
            if (objOpt instanceof Double) {
                return (Double) objOpt;
            }
            if (objOpt instanceof Float) {
                return Double.valueOf(((Float) objOpt).doubleValue());
            }
            if (objOpt instanceof Integer) {
                return Double.valueOf(((Integer) objOpt).doubleValue());
            }
        }
        return d;
    }

    public Boolean getBoolean(String str) {
        return getBoolean(str, null);
    }

    public Boolean getBoolean(String str, Boolean bool) {
        Object objOpt = this.data.opt(str);
        return (objOpt != null && (objOpt instanceof Boolean)) ? (Boolean) objOpt : bool;
    }

    public JSObject getObject(String str) {
        return getObject(str, null);
    }

    public JSObject getObject(String str, JSObject jSObject) {
        Object objOpt = this.data.opt(str);
        if (objOpt != null && (objOpt instanceof JSONObject)) {
            try {
                return JSObject.fromJSONObject((JSONObject) objOpt);
            } catch (JSONException unused) {
            }
        }
        return jSObject;
    }

    public JSArray getArray(String str) {
        return getArray(str, null);
    }

    public JSArray getArray(String str, JSArray jSArray) {
        Object objOpt = this.data.opt(str);
        if (objOpt != null && (objOpt instanceof JSONArray)) {
            try {
                JSONArray jSONArray = (JSONArray) objOpt;
                ArrayList arrayList = new ArrayList();
                for (int i = 0; i < jSONArray.length(); i++) {
                    arrayList.add(jSONArray.get(i));
                }
                return new JSArray(arrayList.toArray());
            } catch (JSONException unused) {
            }
        }
        return jSArray;
    }

    public void setKeepAlive(Boolean bool) {
        this.keepAlive = bool.booleanValue();
    }

    public void release(Bridge bridge) {
        this.keepAlive = false;
        bridge.releaseCall(this);
    }

    public boolean isKeptAlive() {
        return this.keepAlive;
    }

    class PluginCallDataTypeException extends Exception {
        PluginCallDataTypeException(String str) {
            super(str);
        }
    }
}
