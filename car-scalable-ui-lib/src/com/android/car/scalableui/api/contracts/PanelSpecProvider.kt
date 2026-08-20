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

package com.android.car.scalableui.api.contracts

import com.android.car.scalableui.api.model.PanelSpec
import java.io.PrintWriter
import kotlinx.coroutines.flow.Flow

/**
 * Exposes a read-only view of visual panel specifications to rendering clients.
 *
 * This interface is consumed by UI presenters, layout managers, and debug tools
 * to observe real-time layout configurations (bounds, alpha, visibility, safe areas)
 * without exposing the ability to mutate state or calculate transitions.
 */
interface PanelSpecProvider {
    /**
     * Returns a reactive [Flow] to collect updates to the visual properties ([PanelSpec])
     * of the specified panel.
     *
     * @param panelId The unique identifier of the target panel.
     * @throws IllegalArgumentException if the panel id is not registered.
     */
    @Throws(IllegalArgumentException::class)
    fun getPanelSpecFlow(panelId: String): Flow<PanelSpec>

    /**
     * Returns the current [PanelSpec] for a panel synchronously.
     *
     * @param panelId The unique identifier of the target panel.
     * @return The current specification.
     * @throws IllegalArgumentException if the panel id is not registered.
     */
    @Throws(IllegalArgumentException::class)
    fun getPanelSpec(panelId: String): PanelSpec

    /**
     * Dumps the current registry of panel states and active specs to the provided print writer.
     */
    fun dumpPanelStates(pw: PrintWriter)
}
