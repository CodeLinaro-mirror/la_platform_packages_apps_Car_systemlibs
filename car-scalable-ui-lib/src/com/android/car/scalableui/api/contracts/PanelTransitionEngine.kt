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
import com.android.car.scalableui.api.model.TransactionResult
import com.android.car.scalableui.model.Event

/**
 * Calculates state machine transitions and updates active panel specifications.
 *
 * This interface is consumed by transition orchestrators and state machine controllers
 * to process incoming events and drive frame-by-frame animation progress.
 */
interface PanelTransitionEngine {
    /**
     * Computes transitions for a list of events sequentially.
     *
     * The engine simulates events in order. If a panel is affected by multiple events,
     * the target variant of the previous event is used as the starting variant of the next event.
     *
     * @param events The list of [Event]s to evaluate.
     * @param forceRefresh If true, any panel that did not have an active transition triggered
     *                     by [events] will have a 0-duration transition generated using its current
     *                     active state to force a layout re-sync.
     * @return A [TransactionResult] containing the aggregated calculations for layout transitions.
     */
    fun computeTransition(events: List<Event>, forceRefresh: Boolean = false): TransactionResult

    /**
     * Convenience method to compute transitions for a single event.
     *
     * @see [computeTransition]
     */
    fun computeTransition(event: Event, forceRefresh: Boolean = false): TransactionResult

    /**
     * Commits the calculated [TransactionResult] to the repository, updating the active variants.
     *
     * Note: This updates the logical state of the Panel but does not update the specs
     * to its final state. It is up to the client to forward this state using [updatePanelSpec].
     */
    fun commitTransition(result: TransactionResult)

    /**
     * Signals that the client has completed all visual animations
     * associated with the [TransactionResult].
     * The engine will transition back to the IDLE state.
     */
    fun endTransition(result: TransactionResult)

    /**
     * Merges a new transition result into an ongoing in-flight transition.
     *
     * Instead of calling [endTransition] separately on both the [oldResult] and
     * the [newResult], this method combines them and returns a single, merged
     * [TransactionResult]. The client should then call [endTransition] only once
     * using the newly returned merged result when the combined animations complete.
     *
     * Note: This method internally calls [commitTransition] on the newly merged
     * result to update the repository's active variants before returning it.
     *
     * @param oldResult The ongoing transition result that is currently in-flight.
     * @param newResult The new transition result to be merged.
     * @param elapsedTime The time elapsed since the [oldResult] transition started.
     * @return A new merged [TransactionResult] that encapsulates both transitions.
     */
    fun mergeTransitions(
        oldResult: TransactionResult,
        newResult: TransactionResult,
        elapsedTime: Long
    ): TransactionResult

    /**
     * Updates dragging frame fractions for keyframe-linked transition animations.
     * Returns a list of PanelSpecs containing surface updates for the new fractional states.
     */
    fun computeKeyFrameTransition(fraction: Float, event: Event): List<PanelSpec>

    /**
     * Updates the flow specification for a panel during progress frames.
     */
    fun updatePanelSpec(panelId: String, newSpec: PanelSpec)
}
