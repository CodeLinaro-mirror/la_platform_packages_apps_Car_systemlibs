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

package com.android.car.scalableui.api

import android.graphics.Insets
import android.view.Gravity
import android.view.animation.LinearInterpolator
import com.android.car.scalableui.api.contracts.PanelRegistry
import com.android.car.scalableui.api.contracts.PanelSpecProvider
import com.android.car.scalableui.api.contracts.PanelTransitionEngine
import com.android.car.scalableui.api.model.PanelSpec
import com.android.car.scalableui.api.model.TransactionResult
import com.android.car.scalableui.api.model.TransitionSpec
import com.android.car.scalableui.api.model.toImmutableOrEmpty
import com.android.car.scalableui.logD
import com.android.car.scalableui.logW
import com.android.car.scalableui.model.Corner
import com.android.car.scalableui.model.Event
import com.android.car.scalableui.model.GravityVariant
import com.android.car.scalableui.model.KeyFrameVariant
import com.android.car.scalableui.model.PanelState
import com.android.car.scalableui.model.PanelType
import com.android.car.scalableui.model.Scale
import com.android.car.scalableui.model.Transition
import com.android.car.scalableui.model.Variant
import java.io.PrintWriter
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Repository for managing panel states and exposing visual specs.
 * Natively executes the state machine and math engine.
 */
class PanelPoolRepository : PanelSpecProvider,
    PanelRegistry,
    PanelTransitionEngine {

    private val currentPanelStates = ConcurrentHashMap<String, PanelState>()
    private val panelSpecFlows = ConcurrentHashMap<String, MutableSharedFlow<PanelSpec>>()
    private val activeTransitions = Collections.newSetFromMap(
        ConcurrentHashMap<TransactionResult, Boolean>()
    )

    override fun addPanelState(panelState: PanelState) {
        val id = panelState.id
        currentPanelStates[id] = panelState

        val initialSpec = createSpec(panelState, panelState.currentVariant)

        val flow = panelSpecFlows.getOrPut(id) {
            MutableSharedFlow(
                replay = 1,
                onBufferOverflow = BufferOverflow.DROP_OLDEST
            )
        }
        flow.tryEmit(initialSpec)
        logD(
            TAG
        ) {
            "PanelId: $id setting Flow with Metadata available : " +
                    "${initialSpec.panelControllerMetadata != null}"
        }
    }

    override fun getPanelSpecFlow(panelId: String): Flow<PanelSpec> {
        return panelSpecFlows[panelId]?.asSharedFlow()
            ?: throw IllegalArgumentException("Panel $panelId not found")
    }

    override fun getPanelSpec(panelId: String): PanelSpec {
        val flow = panelSpecFlows[panelId]
            ?: throw IllegalArgumentException("Panel $panelId not found")
        return flow.replayCache.lastOrNull()
            ?: throw IllegalStateException("Panel $panelId has no emitted spec")
    }

    override fun updatePanelSpec(panelId: String, newSpec: PanelSpec) {
        panelSpecFlows[panelId]?.tryEmit(newSpec)
    }

    override fun computeKeyFrameTransition(fraction: Float, event: Event): List<PanelSpec> {
        if (activeTransitions.isNotEmpty()) {
            logW(TAG) { "Ignoring KeyFrame update: state machine is not IDLE." }
            return emptyList()
        }
        val surfaceUpdates = mutableListOf<PanelSpec>()
        currentPanelStates.forEach { (panelId, panelState) ->
            val transition = panelState.getTransition(event) ?: return@forEach
            val variant = transition.toVariant

            if (variant is KeyFrameVariant) {
                // Mutate the real state in repository
                panelState.setVariant(variant.id, event)

                // Calculate the new spec at this fraction to push to flow
                val endState = PanelState(panelState).apply {
                    setVariant(variant.id, event)
                }

                // In a KeyFrameTransition, the startPanelState and endPanelState are identical.
                // We do not expose this TransitionSpec to clients; it is constructed solely to
                // calculate the state at the given fraction and return a resolved PanelSpec.
                val transitionSpec = TransitionSpec(
                    panelId = panelId,
                    startPanelState = panelState,
                    endPanelState = endState,
                    startDelay = 0,
                    duration = 0,
                    interpolator = LinearInterpolator()
                )

                val newSpec = transitionSpec.calculateSpecAtFraction(fraction)

                // Add completely resolved fractional target to surface batch
                surfaceUpdates.add(newSpec)
            }
        }
        return surfaceUpdates
    }

    /**
     * Returns the synchronous panel state, if populated.
     */
    fun getPanelState(id: String): PanelState? {
        return currentPanelStates[id]
    }

    private fun createSpec(state: PanelState, variant: Variant?): PanelSpec {
        return PanelSpec(
            id = state.id,
            displayId = state.displayId,
            isVisible = variant?.isVisible ?: false,
            alpha = variant?.alpha ?: 1f,
            layer = variant?.layer ?: 0,
            bounds = variant?.bounds.toImmutableOrEmpty(),
            safeBounds = variant?.safeBounds.toImmutableOrEmpty(),
            insets = variant?.insets ?: Insets.NONE,
            cornerRadius = variant?.cornerRadius ?: Corner.DEFAULT_CORNER,
            gravity = if (variant is GravityVariant) variant.gravity else Gravity.NO_GRAVITY,
            taskToolbarBounds = variant?.taskToolbarBounds.toImmutableOrEmpty(),
            canFocusOnTransition = variant?.canFocusOnTransition() ?: false,
            decors = variant?.decors ?: emptyMap(),
            role = state.role,
            panelControllerMetadata = state.panelControllerMetadata,
            taskBehavior = state.taskBehavior,
            restart = state.restart,
            scale = variant?.scale ?: Scale.DEFAULT_SCALE
        )
    }

    override fun computeTransition(event: Event, forceRefresh: Boolean): TransactionResult {
        return computeTransition(listOf(event), forceRefresh)
    }

    override fun computeTransition(events: List<Event>, forceRefresh: Boolean): TransactionResult {
        if (events.isEmpty()) {
            return TransactionResult(
                emptyList(),
                emptyList(),
                emptyList(),
                emptyList()
            )
        }

        val affectedWindowPanelSpecs = mutableListOf<PanelSpec>()
        val affectedSurfacePanelSpecs = mutableListOf<PanelSpec>()
        val transitionSpecs = mutableListOf<TransitionSpec>()
        val otherPanelUpdates = mutableListOf<PanelSpec>()

        fun appendTargetSpec(type: Int, spec: PanelSpec) {
            when (type) {
                PanelType.TASK -> affectedWindowPanelSpecs.add(spec)
                PanelType.DECOR -> affectedSurfacePanelSpecs.add(spec)
                else -> otherPanelUpdates.add(spec)
            }
        }

        currentPanelStates.forEach { (panelId, panelState) ->
            var simulatedState = PanelState(panelState)
            var finalTransition: Transition? = null

            for (event in events) {
                val transition = simulatedState.getTransition(event)
                if (transition != null) {
                    finalTransition = transition
                    simulatedState = PanelState(simulatedState).apply {
                        setVariant(transition.toVariant.id, event)
                    }
                }
            }

            if (finalTransition == null) {
                if (forceRefresh) {
                    val variant = panelState.currentVariant
                    if (variant != null) {
                        val spec = TransitionSpec(
                            panelId = panelId,
                            startPanelState = panelState,
                            endPanelState = panelState,
                            startDelay = 0,
                            duration = 0,
                            interpolator = LinearInterpolator()
                        )
                        transitionSpecs.add(spec)
                        val targetSpec = createSpec(panelState, variant)
                        appendTargetSpec(panelState.type, targetSpec)
                    }
                }
                return@forEach
            }

            val variant = finalTransition.toVariant
            val affectedState = simulatedState

            val targetSpec = createSpec(affectedState, variant)

            val delay = finalTransition.delay
            val duration = finalTransition.duration
            val lastSpec = getPanelSpec(panelId)
            val actualStartPanelState = createInFlightState(lastSpec, panelState)

            val interpolator = finalTransition.interpolator ?: LinearInterpolator()

            val spec = TransitionSpec(
                panelId = panelId,
                startPanelState = actualStartPanelState,
                endPanelState = affectedState,
                startDelay = delay,
                duration = duration,
                interpolator = interpolator,
                transition = finalTransition
            )

            transitionSpecs.add(spec)

            appendTargetSpec(panelState.type, targetSpec)
        }

        val result = TransactionResult(
            specs = transitionSpecs,
            surfacePanelUpdates = affectedSurfacePanelSpecs,
            windowPanelUpdates = affectedWindowPanelSpecs,
            otherPanelUpdates = otherPanelUpdates
        )
        return result
    }

    override fun commitTransition(result: TransactionResult) {
        activeTransitions.add(result)

        result.specs.forEach { spec ->
            currentPanelStates[spec.panelId]?.let { oldState ->
                val newState = PanelState(oldState).apply {
                    val variant = spec.endPanelState.currentVariant
                    val variantName = variant?.idName ?: variant?.id
                    if (variantName != null) {
                        setVariant(variantName)
                    }
                }
                // Update the logical state tracking here, but intentionally do not
                // call updatePanelSpec() to forward the specs yet.
                currentPanelStates[spec.panelId] = newState
            }
        }
    }

    private fun createInFlightState(
        lastSpec: PanelSpec,
        baseStartPanelState: PanelState
    ): PanelState {
        val activeVariant = currentPanelStates[lastSpec.id]?.currentVariant
        val originalVariantId = activeVariant?.id ?: ""
        val originalVariantIdName = activeVariant?.idName ?: ""
        val inFlightVariant = GravityVariant.Builder(
            originalVariantId,
            originalVariantIdName
        ).apply {
            setPanelId(lastSpec.id)
            setVisibility(lastSpec.isVisible)
            setAlpha(lastSpec.alpha)
            setLayer(lastSpec.layer)
            setBounds(lastSpec.bounds.toRect())
            setSafeBounds(lastSpec.safeBounds.toRect())
            setInsets(lastSpec.insets)
            setCornerRadius(lastSpec.cornerRadius)
            setScale(lastSpec.scale)
            setGravity(lastSpec.gravity)
            setTaskToolbarBounds(lastSpec.taskToolbarBounds.toRect())
            setCanFocusOnTransition(lastSpec.canFocusOnTransition)
            lastSpec.decors.values.forEach { addDecor(it) }
        }.build()

        return PanelState(baseStartPanelState).apply {
            removeVariant(originalVariantId)
            addVariant(inFlightVariant)
            setVariant(originalVariantId)
        }
    }

    override fun mergeTransitions(
        oldResult: TransactionResult,
        newResult: TransactionResult,
        elapsedTime: Long
    ): TransactionResult {
        val adjustedSpecs = newResult.specs.map { spec ->
            val lastSpec = getPanelSpec(spec.panelId)
            val adjustedStart = createInFlightState(lastSpec, spec.startPanelState)
            spec.copy(startPanelState = adjustedStart)
        }.toMutableList()

        // Inject any panel that was animating in the old job but is missing from the new
        // incoming transition
        oldResult.specs.forEach { oldSpec ->
            if (newResult.specs.none { it.panelId == oldSpec.panelId }) {
                val lastSpec = getPanelSpec(oldSpec.panelId)
                val adjustedStart = createInFlightState(lastSpec, oldSpec.startPanelState)
                // Adjust delay and duration dynamically based on elapsed time so the ongoing
                // animation linearly continues instead of restarting the loop
                val newStartDelay: Long
                val newDuration: Long
                if (elapsedTime < oldSpec.startDelay) {
                    newStartDelay = oldSpec.startDelay - elapsedTime
                    newDuration = oldSpec.duration
                } else {
                    newStartDelay = 0L
                    newDuration = maxOf(0L, oldSpec.duration - (elapsedTime - oldSpec.startDelay))
                }

                adjustedSpecs.add(oldSpec.copy(
                    startPanelState = adjustedStart,
                    startDelay = newStartDelay,
                    duration = newDuration
                ))
            }
        }

        val adjustedWCT = newResult.windowPanelUpdates.toMutableList()
        val adjustedSurface = newResult.surfacePanelUpdates.toMutableList()
        val adjustedOther = newResult.otherPanelUpdates.toMutableList()

        fun appendMissing(
            oldList: List<PanelSpec>?,
            newList: List<PanelSpec>,
            destination: MutableList<PanelSpec>
        ) {
            oldList?.forEach { oldTargetSpec ->
                if (newList.none { it.id == oldTargetSpec.id }) {
                    destination.add(oldTargetSpec)
                }
            }
        }

        appendMissing(oldResult.windowPanelUpdates, newResult.windowPanelUpdates, adjustedWCT)
        appendMissing(oldResult.surfacePanelUpdates, newResult.surfacePanelUpdates, adjustedSurface)
        appendMissing(oldResult.otherPanelUpdates, newResult.otherPanelUpdates, adjustedOther)

        val mergedResult = newResult.copy(
            specs = adjustedSpecs,
            windowPanelUpdates = adjustedWCT,
            surfacePanelUpdates = adjustedSurface,
            otherPanelUpdates = adjustedOther
        )
        // Auto-commit mergedResult
        commitTransition(mergedResult)
        // Previous Transitions is Auto-Closed
        endTransition(oldResult)
        return mergedResult
    }

    override fun endTransition(result: TransactionResult) {
        val removed = activeTransitions.remove(result)
        if (!removed) {
            logW(TAG) { "endTransition called for a transition that was not active." }
        }
    }

    override fun dumpPanelStates(pw: PrintWriter) {
        pw.println("Data Pipeline Panel States (from PanelPoolRepository):")
        currentPanelStates.forEach { (id, state) ->
            pw.println("Panel: $id")
            val variantName =
                state.currentVariant?.mIdName ?: "None"
            pw.println("  Current Variant: $variantName")
            pw.println("  Bounds: ${state.currentVariant?.bounds}")
            pw.println("  Visible: ${state.currentVariant?.isVisible}")
        }
    }

    companion object {
        private const val TAG = "PanelPoolRepository"
    }
}
