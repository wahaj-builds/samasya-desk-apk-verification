package com.getcapacitor;

import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import android.util.TypedValue;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/* JADX INFO: loaded from: classes.dex */
public class AndroidProtocolHandler {
    static final /* synthetic */ boolean $assertionsDisabled = false;
    private List<File> appStorageRoots;
    private Context context;

    public AndroidProtocolHandler(Context context) {
        this.context = context;
    }

    public InputStream openAsset(String str) throws IOException {
        return this.context.getAssets().open(str, 2);
    }

    public InputStream openResource(Uri uri) {
        List<String> pathSegments = uri.getPathSegments();
        String str = pathSegments.get(pathSegments.size() - 2);
        String str2 = pathSegments.get(pathSegments.size() - 1).split("\\.")[0];
        try {
            if (this.context.getApplicationContext() != null) {
                this.context = this.context.getApplicationContext();
            }
            int fieldId = getFieldId(this.context, str, str2);
            if (getValueType(this.context, fieldId) == 3) {
                return this.context.getResources().openRawResource(fieldId);
            }
            Logger.error("Asset not of type string: " + uri);
            return null;
        } catch (ClassNotFoundException | IllegalAccessException | NoSuchFieldException e) {
            Logger.error("Unable to open resource URL: " + uri, e);
            return null;
        }
    }

    private static int getFieldId(Context context, String str, String str2) throws IllegalAccessException, NoSuchFieldException, ClassNotFoundException {
        return context.getClassLoader().loadClass(context.getPackageName() + ".R$" + str).getField(str2).getInt(null);
    }

    public InputStream openFile(String str) throws IOException {
        return new FileInputStream(new File(str.replace(Bridge.CAPACITOR_FILE_START, "")));
    }

    public InputStream openBasePathFile(String str, String str2) throws IOException {
        String canonicalPath = new File(str).getCanonicalPath();
        File canonicalFile = new File(str2).getCanonicalFile();
        String path = canonicalFile.getPath();
        if (!path.equals(canonicalPath)) {
            if (!canonicalPath.endsWith(File.separator)) {
                canonicalPath = canonicalPath + File.separator;
            }
            if (!path.startsWith(canonicalPath)) {
                throw new FileNotFoundException("File is outside of the base path: " + str2);
            }
        }
        return new FileInputStream(canonicalFile);
    }

    public InputStream openRoutedFile(String str, String str2) throws IOException {
        for (String str3 : str.split("/")) {
            if (str3.equals("..")) {
                throw new FileNotFoundException("Parent-directory segment in request path: " + str);
            }
        }
        return openFile(str2);
    }

    public InputStream openProxiedFile(String str) throws IOException {
        if (str.startsWith(Bridge.CAPACITOR_FILE_START)) {
            str = str.substring(Bridge.CAPACITOR_FILE_START.length());
        }
        File canonicalFile = new File(str).getCanonicalFile();
        if (!isInAllowedLocation(canonicalFile)) {
            throw new IOException("Path is outside the locations served by the file proxy: " + str);
        }
        return new FileInputStream(canonicalFile);
    }

    private boolean isInAllowedLocation(File file) throws IOException {
        String path = file.getPath();
        Iterator<File> it = getAllowedRoots().iterator();
        while (it.hasNext()) {
            String canonicalPath = it.next().getCanonicalPath();
            if (path.equals(canonicalPath) || path.startsWith(canonicalPath + File.separator)) {
                return true;
            }
        }
        return false;
    }

    private List<File> getAppStorageRoots() {
        List<File> list = this.appStorageRoots;
        if (list != null) {
            return list;
        }
        ArrayList arrayList = new ArrayList();
        addIfNotNull(arrayList, this.context.getFilesDir());
        addIfNotNull(arrayList, this.context.getCacheDir());
        this.appStorageRoots = arrayList;
        return arrayList;
    }

    private List<File> getAllowedRoots() {
        ArrayList arrayList = new ArrayList(getAppStorageRoots());
        addIfNotNull(arrayList, Environment.getExternalStorageDirectory());
        ArrayList<File> arrayList2 = new ArrayList();
        for (File file : this.context.getExternalFilesDirs(null)) {
            arrayList2.add(file);
        }
        for (File file2 : this.context.getExternalCacheDirs()) {
            arrayList2.add(file2);
        }
        for (File file3 : arrayList2) {
            if (file3 != null) {
                arrayList.add(file3);
                String path = file3.getPath();
                int iIndexOf = path.indexOf("/Android/");
                if (iIndexOf > 0) {
                    arrayList.add(new File(path.substring(0, iIndexOf)));
                }
            }
        }
        return arrayList;
    }

    private static void addIfNotNull(List<File> list, File file) {
        if (file != null) {
            list.add(file);
        }
    }

    public InputStream openContentUrl(Uri uri) throws IOException {
        Integer numValueOf = Integer.valueOf(uri.getPort());
        String str = uri.getScheme() + "://" + uri.getHost();
        if (numValueOf.intValue() != -1) {
            str = str + ":" + numValueOf;
        }
        try {
            return this.context.getContentResolver().openInputStream(Uri.parse(uri.toString().replace(str + Bridge.CAPACITOR_CONTENT_START, "content:/")));
        } catch (RuntimeException e) {
            Logger.error("Unable to open content URL: " + uri, e);
            return null;
        }
    }

    private static int getValueType(Context context, int i) {
        TypedValue typedValue = new TypedValue();
        context.getResources().getValue(i, typedValue, true);
        return typedValue.type;
    }
}
