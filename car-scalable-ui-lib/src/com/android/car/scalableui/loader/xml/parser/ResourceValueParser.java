/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.car.scalableui.loader.xml.parser;

import android.animation.Animator;
import android.animation.AnimatorInflater;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import android.util.Log;
import android.util.TypedValue;
import android.view.animation.AnimationUtils;
import android.view.animation.Interpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.xmlpull.v1.XmlPullParser;

import java.util.Arrays;
import java.util.List;

/**
 * ValueParser that resolves Android resources (e.g., @string/foo, ?attr/oemColorPrimary).
 * Extends {@link BaseValueParser} to handle literals when not a reference.
 */
public class ResourceValueParser extends BaseValueParser {
    private static final String TAG = ResourceValueParser.class.getSimpleName();
    private static final int MAX_ATTRIBUTE_DEREFERENCE_DEPTH = 10;

    @FunctionalInterface
    private interface ResourceLoader<T> {
        T load(Resources resources, int resId) throws Resources.NotFoundException;
    }

    @Nullable
    private <T> T resolveResource(
            @NonNull Context context,
            @Nullable String value,
            @Nullable String defType,
            @NonNull ResourceLoader<T> loader) {
        if (value != null && value.startsWith("@")) {
            int resId = getResourceId(context, value, defType);
            if (resId != 0) {
                try {
                    return loader.load(context.getResources(), resId);
                } catch (Resources.NotFoundException e) {
                    Log.w(TAG, "Resource not found for: " + value, e);
                }
            }
        }
        return null;
    }

    @Override
    public boolean parseBoolean(@NonNull Context context, @NonNull String value) {
        Boolean res = resolveResource(context, value, "bool", Resources::getBoolean);
        return res != null ? res : super.parseBoolean(context, value);
    }

    @Override
    public boolean parseBoolean(
            @NonNull Context context, @Nullable String value, boolean defValue) {
        Boolean res = resolveResource(context, value, "bool", Resources::getBoolean);
        return res != null ? res : super.parseBoolean(context, value, defValue);
    }

    @Override
    public int parseColor(@NonNull Context context, @NonNull String value) {
        TypedValue outValue = resolveReference(context, value, "color");
        if (outValue != null) {
            if (outValue.type >= TypedValue.TYPE_FIRST_COLOR_INT
                    && outValue.type <= TypedValue.TYPE_LAST_COLOR_INT) {
                return outValue.data;
            }
            if (outValue.resourceId != 0) {
                try {
                    return context.getColor(outValue.resourceId);
                } catch (Resources.NotFoundException e) {
                    // Fall back to super.parseColor or outValue.data if the resource ID cannot
                    // be resolved as a color.
                }
            }
            if (outValue.type == TypedValue.TYPE_STRING && outValue.string != null) {
                return super.parseColor(context, outValue.string.toString());
            }
            return outValue.data;
        }
        return super.parseColor(context, value);
    }

    @Override
    public String parseString(@NonNull Context context, @NonNull String value) {
        String res = resolveResource(context, value, "string", (resources, id) -> {
            if ("string".equals(resources.getResourceTypeName(id))) {
                return context.getString(id);
            }
            return null;
        });
        return res != null ? res : super.parseString(context, value);
    }

    @NonNull
    @Override
    public List<String> parseStringArray(@NonNull Context context, @Nullable String value) {
        List<String> res = resolveResource(context, value, "array", (resources, id) -> {
            String[] array = resources.getStringArray(id);
            return array != null ? Arrays.asList(array) : null;
        });
        return res != null ? res : super.parseStringArray(context, value);
    }

    @Override
    public int parseInteger(@NonNull Context context, @Nullable String value, int defValue) {
        Integer res = resolveResource(context, value, "integer", Resources::getInteger);
        return res != null ? res : super.parseInteger(context, value, defValue);
    }

    @Override
    public float parseFloat(@NonNull Context context, @Nullable String value, float defValue) {
        if (value != null) {
            TypedValue outValue = resolveReference(context, value, "dimen");
            if (outValue != null) {
                if (outValue.type == TypedValue.TYPE_FLOAT) {
                    return outValue.getFloat();
                } else if (outValue.type == TypedValue.TYPE_DIMENSION) {
                    return TypedValue.complexToDimension(
                            outValue.data, context.getResources().getDisplayMetrics());
                } else if (outValue.type >= TypedValue.TYPE_FIRST_INT
                        && outValue.type <= TypedValue.TYPE_LAST_INT) {
                    return (float) outValue.data;
                } else if (outValue.type == TypedValue.TYPE_STRING && outValue.string != null) {
                    return super.parseFloat(context, outValue.string.toString(), defValue);
                }
            }
        }
        return super.parseFloat(context, value, defValue);
    }

    @Override
    public int parseDimensionPixelSize(
            @NonNull Context context, @Nullable String value, int defValue) {
        if (value != null) {
            TypedValue outValue = resolveReference(context, value, "dimen");
            if (outValue != null) {
                if (outValue.type == TypedValue.TYPE_DIMENSION) {
                    return TypedValue.complexToDimensionPixelSize(
                            outValue.data, context.getResources().getDisplayMetrics());
                }
                if (outValue.type >= TypedValue.TYPE_FIRST_INT
                        && outValue.type <= TypedValue.TYPE_LAST_INT) {
                    return outValue.data;
                }
                if (outValue.type == TypedValue.TYPE_STRING && outValue.string != null) {
                    return super.parseDimensionPixelSize(
                            context, outValue.string.toString(), defValue);
                }
            }
        }
        return super.parseDimensionPixelSize(context, value, defValue);
    }

    @Override
    public int parseResourceId(@NonNull Context context, @Nullable String value, int defValue) {
        Integer resId = resolveResource(context, value, null, (resources, id) -> id);
        return resId != null ? resId : super.parseResourceId(context, value, defValue);
    }

    @Nullable
    @Override
    public Drawable parseDrawable(@NonNull Context context, @Nullable String value) {
        Drawable res = resolveResource(
                context, value, "drawable", (resources, id) -> context.getDrawable(id));
        return res != null ? res : super.parseDrawable(context, value);
    }

    @Nullable
    @Override
    public Interpolator parseInterpolator(@NonNull Context context, @Nullable String value) {
        Interpolator res = resolveResource(
                context, value, "interpolator",
                (resources, id) -> AnimationUtils.loadInterpolator(context, id));
        return res != null ? res : super.parseInterpolator(context, value);
    }

    @Nullable
    @Override
    public Animator parseAnimator(@NonNull Context context, @Nullable String value) {
        Animator res = resolveResource(
                context, value, "animator",
                (resources, id) -> AnimatorInflater.loadAnimator(context, id));
        return res != null ? res : super.parseAnimator(context, value);
    }

    @Nullable
    @Override
    public XmlPullParser parseXml(@NonNull Context context, @Nullable String value) {
        XmlPullParser res = resolveResource(context, value, "xml", (resources, id) -> {
            if ("xml".equals(resources.getResourceTypeName(id))) {
                return resources.getXml(id);
            }
            return null;
        });
        return res != null ? res : super.parseXml(context, value);
    }

    @Nullable
    private TypedValue resolveReference(
            @NonNull Context context, @Nullable String value, @Nullable String defType) {
        if (value == null || value.length() < 2) {
            return null;
        }
        TypedValue outValue = new TypedValue();
        try {
            if (value.startsWith("?")) {
                int attrId = getAttrId(context, value);
                if (!resolveThemeAttribute(context, attrId, outValue)) {
                    return null;
                }
            } else if (value.startsWith("@")) {
                int resId = getResourceId(context, value, defType);
                if (resId == 0) {
                    return null;
                }
                context.getResources().getValue(resId, outValue, true);
            } else {
                return null;
            }

            int depth = MAX_ATTRIBUTE_DEREFERENCE_DEPTH;
            while (outValue.type == TypedValue.TYPE_ATTRIBUTE && depth-- > 0) {
                if (!resolveThemeAttribute(context, outValue.data, outValue)) {
                    return null;
                }
            }
            return outValue.type != TypedValue.TYPE_ATTRIBUTE ? outValue : null;
        } catch (Resources.NotFoundException e) {
            Log.w(TAG, "Resource not found for: " + value, e);
            return null;
        }
    }

    private boolean resolveThemeAttribute(
            @NonNull Context context, int attrId, @NonNull TypedValue outValue) {
        Resources.Theme theme = context.getTheme();
        if (theme == null || attrId == 0) {
            return false;
        }
        if (theme.resolveAttribute(attrId, outValue, true)) {
            return true;
        }
        // Fallback: If attrId is from an RRO package, resolve via entry name in host context
        try {
            String attrEntryName = context.getResources().getResourceEntryName(attrId);
            int mappedAttrId = getAttrId(context, attrEntryName);
            if (mappedAttrId != 0 && mappedAttrId != attrId) {
                return theme.resolveAttribute(mappedAttrId, outValue, true);
            }
        } catch (Resources.NotFoundException e) {
            // Attribute ID does not exist in host package resources; return false.
        }
        return false;
    }

    private int getResourceId(
            @NonNull Context context, @Nullable String value, @Nullable String defType) {
        if (value == null || value.isEmpty()) {
            return 0;
        }
        try {
            String name = stripPrefixes(value, defType);
            int numericId = parseNumericId(name);
            if (numericId != 0) {
                return numericId;
            }
            Resources res = context.getResources();
            String pkg = context.getPackageName();
            int resId = res.getIdentifier(name, defType, pkg);
            if (resId == 0 && defType != null) {
                resId = res.getIdentifier(name, null, pkg);
            }
            return resId;
        } catch (Exception e) {
            Log.w(TAG, "Failed to resolve resource: " + value, e);
            return 0;
        }
    }

    private int getAttrId(@NonNull Context context, @Nullable String value) {
        if (value == null || value.isEmpty()) {
            return 0;
        }
        try {
            String name = stripPrefixes(value, "attr");
            int numericId = parseNumericId(name);
            if (numericId != 0) {
                return numericId;
            }
            Resources res = context.getResources();
            int attrId = res.getIdentifier(name, "attr", context.getPackageName());
            if (attrId == 0) {
                attrId = res.getIdentifier(name, null, context.getPackageName());
            }
            return attrId;
        } catch (Exception e) {
            Log.w(TAG, "Failed to resolve attribute: " + value, e);
            return 0;
        }
    }

    private static String stripPrefixes(@NonNull String value, @Nullable String defType) {
        String name = value;
        if (name.startsWith("@") || name.startsWith("?")) {
            name = name.substring(1);
        }
        if (name.startsWith("*")) {
            name = name.substring(1);
        }
        if (defType != null && name.startsWith(defType + "/")) {
            name = name.substring(defType.length() + 1);
        }
        return name;
    }

    private static int parseNumericId(@NonNull String name) {
        if (name.isEmpty()) {
            return 0;
        }
        try {
            if (name.startsWith("0x") || name.startsWith("0X")) {
                return (int) Long.decode(name).longValue();
            }
            char first = name.charAt(0);
            if (first >= '0' && first <= '9') {
                return (int) Long.parseLong(name);
            }
        } catch (NumberFormatException e) {
            // String is not a numeric resource ID; return 0 to indicate non-numeric name.
        }
        return 0;
    }
}
