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

package com.android.car.scalableui.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

/**
 * Represents the scale factor of a {@code Panel} in the X and Y dimensions.
 */
public class Scale {
    public static final float DEFAULT_SCALE_FACTOR = 1.0f;
    public static final Scale DEFAULT_SCALE = new Scale(DEFAULT_SCALE_FACTOR, DEFAULT_SCALE_FACTOR);

    private final float mScaleX;
    private final float mScaleY;

    public Scale(float scaleX, float scaleY) {
        mScaleX = scaleX;
        mScaleY = scaleY;
    }

    /** Returns the scale factor on the X axis. */
    public float getX() {
        return mScaleX;
    }

    /** Returns the scale factor on the Y axis. */
    public float getY() {
        return mScaleY;
    }

    @Override
    public String toString() {
        return "Scale{"
                + "mScaleX="
                + mScaleX
                + ", mScaleY="
                + mScaleY
                + '}';
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Scale other)) {
            return false;
        }
        return Float.compare(mScaleX, other.mScaleX) == 0
                && Float.compare(mScaleY, other.mScaleY) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(mScaleX, mScaleY);
    }

    /** Builder for {@link Scale} objects. */
    public static class Builder {
        @Nullable private Float mScaleX;
        @Nullable private Float mScaleY;

        public Builder() {}

        /** Sets the scale factor on the X axis. */
        public Builder setX(float scaleX) {
            mScaleX = scaleX;
            return this;
        }

        /** Sets the scale factor on the Y axis. */
        public Builder setY(float scaleY) {
            mScaleY = scaleY;
            return this;
        }

        /** Returns the {@link Scale} instance. */
        @NonNull
        public Scale build() {
            float scaleX = (mScaleX != null) ? mScaleX : DEFAULT_SCALE_FACTOR;
            float scaleY = (mScaleY != null) ? mScaleY : DEFAULT_SCALE_FACTOR;
            return new Scale(scaleX, scaleY);
        }
    }
}
