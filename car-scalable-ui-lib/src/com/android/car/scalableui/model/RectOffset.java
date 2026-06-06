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

/**
 * Parent class for Rect-based offsets.
 */
public class RectOffset {

    /**
     * Implementable interface to support <Offset/> tags for rects.
     * @param <T> the type to be returned by the builder methods
     */
    public interface Builder<T extends Builder> {
        /**
         * Add left offset to current construct.
         */
        T addLeftOffset(int offset);

        /**
         * Add top offset to current construct.
         */
        T addTopOffset(int offset);

        /**
         * Add right offset to current construct.
         */
        T addRightOffset(int offset);

        /**
         * Add bottom offset to current construct.
         */
        T addBottomOffset(int offset);
    }
}
