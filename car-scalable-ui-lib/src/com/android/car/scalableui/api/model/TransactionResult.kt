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

/**
 * Represents the resolved outcome of a transition calculation.
 * Encapsulates the animation specs, surface-only updates, and window layout changes.
 */
data class TransactionResult(
    val specs: List<TransitionSpec>,
    val surfacePanelUpdates: List<PanelSpec>,
    val windowPanelUpdates: List<PanelSpec>,
    val otherPanelUpdates: List<PanelSpec> = emptyList()
)
