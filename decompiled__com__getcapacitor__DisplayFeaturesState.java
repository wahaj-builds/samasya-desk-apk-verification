package com.getcapacitor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/* JADX INFO: loaded from: classes.dex */
final class DisplayFeaturesState {
    static final String CONTINUOUS = "continuous";
    static final String FOLDED = "folded";
    final String posture;
    final List<Segment> segments;

    static final class Fold {
        final int bottom;
        final boolean halfOpened;
        final int left;
        final int right;
        final boolean separating;
        final int top;
        final boolean vertical;

        Fold(int i, int i2, int i3, int i4, boolean z, boolean z2, boolean z3) {
            this.left = i;
            this.top = i2;
            this.right = i3;
            this.bottom = i4;
            this.vertical = z;
            this.separating = z2;
            this.halfOpened = z3;
        }
    }

    static final class Segment {
        final double height;
        final double left;
        final double top;
        final double width;

        Segment(double d, double d2, double d3, double d4) {
            this.left = d;
            this.top = d2;
            this.width = d3;
            this.height = d4;
        }
    }

    private DisplayFeaturesState(String str, List<Segment> list) {
        this.posture = str;
        this.segments = Collections.unmodifiableList(list);
    }

    static DisplayFeaturesState compute(Fold fold, int i, int i2, int i3, int i4, float f) {
        String str = (fold == null || !fold.halfOpened) ? CONTINUOUS : FOLDED;
        int i5 = i + i3;
        int i6 = i2 + i4;
        ArrayList arrayList = new ArrayList();
        if (fold != null && fold.separating && fold.vertical && fold.left > i && fold.right < i5) {
            arrayList.add(toCss(i, i2, fold.left, i6, i, i2, f));
            arrayList.add(toCss(fold.right, i2, i5, i6, i, i2, f));
        } else if (fold != null && fold.separating && !fold.vertical && fold.top > i2 && fold.bottom < i6) {
            arrayList.add(toCss(i, i2, i5, fold.top, i, i2, f));
            arrayList.add(toCss(i, fold.bottom, i5, i6, i, i2, f));
        } else {
            arrayList.add(toCss(i, i2, i5, i6, i, i2, f));
        }
        return new DisplayFeaturesState(str, arrayList);
    }

    private static Segment toCss(int i, int i2, int i3, int i4, int i5, int i6, float f) {
        return new Segment((i - i5) / f, (i2 - i6) / f, (i3 - i) / f, (i4 - i2) / f);
    }

    boolean hasSameLayout(DisplayFeaturesState displayFeaturesState) {
        if (!this.posture.equals(displayFeaturesState.posture) || this.segments.size() != displayFeaturesState.segments.size()) {
            return false;
        }
        if (this.segments.size() == 1) {
            return true;
        }
        for (int i = 0; i < this.segments.size(); i++) {
            Segment segment = this.segments.get(i);
            Segment segment2 = displayFeaturesState.segments.get(i);
            if (segment.left != segment2.left || segment.top != segment2.top || segment.width != segment2.width || segment.height != segment2.height) {
                return false;
            }
        }
        return true;
    }

    String toJson() {
        try {
            JSONArray jSONArray = new JSONArray();
            for (Segment segment : this.segments) {
                jSONArray.put(new JSONObject().put("left", segment.left).put("top", segment.top).put("width", segment.width).put("height", segment.height));
            }
            return new JSONObject().put("posture", this.posture).put("segments", jSONArray).toString();
        } catch (JSONException e) {
            throw new IllegalStateException("Unable to serialize display features state", e);
        }
    }
}
