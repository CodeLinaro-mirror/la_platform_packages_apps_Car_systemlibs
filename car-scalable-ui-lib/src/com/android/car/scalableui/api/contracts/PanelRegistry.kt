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

import com.android.car.scalableui.model.PanelState

/**
 * Configures the initial registry of panel configurations inside the repository.
 *
 * This interface is consumed by bootloaders and configuration setups to register
 * panel specifications and load variant defaults, keeping configurations isolated from
 * runtime layout update loops.
 */
interface PanelRegistry {
    /**
     * Registers a new [PanelState] definition in the repository and initializes its spec flow.
     *
     * @param panelState The initial state definition, containing default variants and transitions.
     */
    fun addPanelState(panelState: PanelState)
}
