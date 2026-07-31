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
package com.android.car.scalableui.panel

import android.graphics.Insets
import android.graphics.Rect
import com.android.car.scalableui.model.Corner
import com.android.car.scalableui.model.PanelControllerMetadata
import com.android.car.scalableui.model.Scale

/**
 * Defines a contract for components that need to be notified about updates to a panel
 * or query the last known property of a panel.
 */
interface PanelUpdateConsumer {
    /**
     * Registers a callback to receive panel updates for a specific panel.
     *
     * @param panelId  The ID of the panel to register for.
     * @param callback The callback to be notified of future updates.
     */
    fun registerCallback(panelId: String, callback: PanelUpdateCallback)

    /**
     * Unregisters a previously registered callback for panel updates from all panels.
     *
     * @param callback The callback to remove.
     */
    fun unregisterCallback(callback: PanelUpdateCallback)

    /**
     * Unregisters a previously registered callback for a particular panel.
     *
     * @param panelId  The ID of the panel to unregister for.
     * @param callback The callback to remove.
     */
    fun unregisterCallback(panelId: String, callback: PanelUpdateCallback)

    /**
     * Returns the last known bounds for [panelId], or null if the panel has not been recorded.
     */
    fun getBounds(panelId: String): Rect?

    /**
     * Returns the last known task toolbar bounds for [panelId], an empty [Rect] if no toolbar
     * is present, or null if the panel has not been recorded.
     */
    fun getTaskToolbarBounds(panelId: String): Rect?

    /**
     * Returns the last known insets for [panelId], [Insets.NONE] if no custom insets are
     * configured, or null if the panel has not been recorded.
     */
    fun getInsets(panelId: String): Insets?

    /**
     * Returns the last known corner radius for [panelId], [Corner.DEFAULT_CORNER] if no custom
     * corner radius is configured, or null if the panel has not been recorded.
     */
    fun getCornerRadius(panelId: String): Corner?

    /**
     * Returns the last known alpha for [panelId], or null if the panel has not been recorded.
     */
    fun getAlpha(panelId: String): Float?

    /**
     * Returns the last known scale for [panelId], or null if the panel has not been recorded.
     */
    fun getScale(panelId: String): Scale?

    /**
     * Returns the last known visibility for [panelId], or null if the panel has not been recorded.
     */
    fun isVisible(panelId: String): Boolean?

    /**
     * Returns the last known gravity for [panelId], or null if the panel has not been recorded.
     */
    fun getGravity(panelId: String): Int?

    /**
     * Returns the last known display ID for [panelId], or null if the panel has not been recorded.
     */
    fun getDisplayId(panelId: String): Int?

    /**
     * Returns the last known controller metadata for [panelId], or null if the panel defines
     * no metadata or has not been recorded.
     */
    fun getPanelControllerMetadata(panelId: String): PanelControllerMetadata?

    /**
     * Callback interface for receiving notifications about panel updates.
     * Implementers can register instances of this callback using
     * [PanelUpdateConsumer.registerCallback].
     */
    interface PanelUpdateCallback {
        /** Called when the panel bounds are updated. */
        fun onBoundsChange(panelId: String, rect: Rect) {}

        /**
         * Called when the task toolbar bounds are updated, or with an empty [Rect] if no toolbar
         * is present.
         */
        fun onTaskToolbarBoundsChange(panelId: String, rect: Rect) {}

        /**
         * Called when the panel insets are updated, or with [Insets.NONE] if no custom
         * insets apply.
         */
        fun onInsetsChange(panelId: String, insets: Insets) {}

        /**
         * Called when the panel corner radius is updated, or with [Corner.DEFAULT_CORNER] if no
         * custom corner radius applies.
         */
        fun onCornerRadiusChange(panelId: String, radius: Corner) {}

        /** Called when the panel alpha is updated. */
        fun onAlphaChange(panelId: String, alpha: Float) {}

        /** Called when the panel scale is updated. */
        fun onScaleChange(panelId: String, scale: Scale) {}

        /** Called when the panel visibility is updated. */
        fun onVisibilityChange(panelId: String, isVisible: Boolean) {}

        /** Called when the panel gravity is updated. */
        fun onGravityChange(panelId: String, gravity: Int) {}

        /** Called when the panel display ID is updated. */
        fun onDisplayIdChange(panelId: String, displayId: Int) {}
    }
}
