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
 * Parent class for linear-based offsets.
 */
public class LinearOffset {

    /**
     * Implementable interface to support <Offset/> tags for linear applications.
     * @param <T> the type to be returned by the builder methods
     */
    public interface Builder<T extends Builder> {
        /**
         * Add start offset to current construct.
         */
        T addStartOffset(int offset);

        /**
         * Add end offset to current construct.
         */
        T addEndOffset(int offset);
    }
}
