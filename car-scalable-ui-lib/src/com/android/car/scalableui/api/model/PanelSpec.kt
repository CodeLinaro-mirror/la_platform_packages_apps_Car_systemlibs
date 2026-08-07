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

package com.android.car.scalableui.api.model

import android.graphics.Insets
import android.graphics.Rect
import android.view.Gravity
import com.android.car.scalableui.model.Corner
import com.android.car.scalableui.model.Decor
import com.android.car.scalableui.model.PanelControllerMetadata
import com.android.car.scalableui.model.Restart
import com.android.car.scalableui.model.Role
import com.android.car.scalableui.model.Scale
import com.android.car.scalableui.model.TaskBehavior

/**
 * Represents the read-only visual properties of a panel at any given frame.
 *
 * @property txName The unique transaction session name (key)
 */
data class PanelSpec(
    val id: String,
    val displayId: Int,
    val isVisible: Boolean,
    val isTargetVisible: Boolean = isVisible,
    val alpha: Float,
    val layer: Int,
    val bounds: ImmutableRect = ImmutableRect.EMPTY,
    val safeBounds: ImmutableRect = ImmutableRect.EMPTY,
    val insets: Insets,
    val cornerRadius: Corner,
    val scale: Scale = Scale.DEFAULT_SCALE,
    val gravity: Int = Gravity.NO_GRAVITY,
    val taskToolbarBounds: ImmutableRect = ImmutableRect.EMPTY,
    val canFocusOnTransition: Boolean,
    val decors: Map<String, Decor> = emptyMap(),
    val role: Role? = null,
    val panelControllerMetadata: PanelControllerMetadata? = null,
    val taskBehavior: TaskBehavior? = null,
    val restart: Restart? = null,
    val txName: String? = null
)

// 1. Create an immutable representation
data class ImmutableRect(val left: Int, val top: Int, val right: Int, val bottom: Int) {
    companion object {
        val EMPTY = ImmutableRect(0, 0, 0, 0)
    }

    val isEmpty: Boolean
        get() = left >= right || top >= bottom

    val width: Int get() = right - left
    val height: Int get() = bottom - top

    fun toRect() = Rect(left, top, right, bottom)
}

// Extension functions for easy conversion
fun Rect.toImmutable() = ImmutableRect(left, top, right, bottom)

fun Rect?.toImmutableOrEmpty(): ImmutableRect {
    return this?.toImmutable() ?: ImmutableRect.EMPTY
}
