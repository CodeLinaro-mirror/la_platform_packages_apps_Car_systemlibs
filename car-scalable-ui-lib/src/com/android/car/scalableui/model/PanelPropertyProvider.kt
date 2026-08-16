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

package com.android.car.scalableui.model

/** Provider for looking up property active states. */
fun interface PanelPropertyProvider {
    /**
     * Returns true if the property identified by [panelId] and [propertyId] is active.
     *
     * @param panelId The unique identifier of the panel owning the property.
     * @param propertyId The unique identifier of the property to query.
     * @return `true` if the property evaluates to active, `false` otherwise.
     */
    fun isPropertyActive(panelId: String, propertyId: String): Boolean
}
