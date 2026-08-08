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

import android.animation.Animator
import android.animation.AnimatorSet
import android.animation.TimeInterpolator
import android.animation.ValueAnimator
import android.view.Gravity
import com.android.car.scalableui.model.GravityVariant
import com.android.car.scalableui.model.PanelState
import com.android.car.scalableui.model.Transition
import com.android.car.scalableui.panel.AnimatablePanel

/**
 * A lightweight holder for executing the animation logic of a single panel state transition.
 *
 * It encapsulates the starting and ending [PanelState], the animation timing parameters
 * (delay, duration, interpolator), and coordinates headless evaluation of any custom XML animators.
 *
 * @property panelId The unique identifier of the panel being animated.
 * @property startPanelState The initial panel configuration we are transitioning from.
 * @property endPanelState The final panel configuration we are transitioning to.
 * @property startDelay The delay in milliseconds before this panel's animation should begin.
 * @property duration The duration of this panel's animation in milliseconds.
 * @property interpolator The timing interpolator used to map linear progress to
 *                          transition progress.
 * @property transition The parsed transition schema config,
 *                      containing custom XML animators if defined.
 * @property interpolateNonAnimatedProperties If true, properties not explicitly animated by
 *                                              custom XML animators will still interpolate
 *                                              normally. If false, they remain static.
 */
data class TransitionSpec(
    val panelId: String,
    val startPanelState: PanelState, // The state we are animating from
    val endPanelState: PanelState, // The state we are animating to
    val startDelay: Long,
    val duration: Long,
    val interpolator: TimeInterpolator,
    val transition: Transition? = null,
    val interpolateNonAnimatedProperties: Boolean = false
) {
    private val startCurrentVariant =
        startPanelState.currentVariant
            ?: throw IllegalArgumentException("Start panel state has no current variant")
    private val endCurrentVariant =
        endPanelState.currentVariant
            ?: throw IllegalArgumentException("End panel state has no current variant")

    private val animatorClone: Animator? = transition?.customAnimator?.clone()
    private val virtualPanel: HeadlessAnimatorPanel? = animatorClone?.let {
        HeadlessAnimatorPanel(panelId, calculateSpecAtFraction(0f))
    }

    init {
        // Initialize the target once to avoid repeating reflection setup on each frame loop
        animatorClone?.let { animator ->
            virtualPanel?.let { target ->
                setAnimatorTarget(animator, target)
            }
        }
    }

    /**
     * Returns true if the start and end variants of this transition specify identical
     * visual states.
     *
     * Note that even if visual states are identical, an explicit custom animation could still be
     * applied via [transition].
     */
    fun isNoOp(): Boolean {
        val startGravity = if (startCurrentVariant is GravityVariant) {
            startCurrentVariant.gravity
        } else {
            Gravity.NO_GRAVITY
        }
        val endGravity = if (endCurrentVariant is GravityVariant) {
            endCurrentVariant.gravity
        } else {
            Gravity.NO_GRAVITY
        }

        return startCurrentVariant.bounds == endCurrentVariant.bounds &&
                startCurrentVariant.alpha == endCurrentVariant.alpha &&
                startCurrentVariant.cornerRadius == endCurrentVariant.cornerRadius &&
                startCurrentVariant.insets == endCurrentVariant.insets &&
                startCurrentVariant.isVisible == endCurrentVariant.isVisible &&
                startCurrentVariant.safeBounds == endCurrentVariant.safeBounds &&
                startCurrentVariant.layer == endCurrentVariant.layer &&
                startCurrentVariant.taskToolbarBounds == endCurrentVariant.taskToolbarBounds &&
                startCurrentVariant.scale == endCurrentVariant.scale &&
                startGravity == endGravity &&
                startCurrentVariant.decors == endCurrentVariant.decors
    }

    /**
     * Calculates and creates a new [PanelSpec] for a specific frame using raw elapsed timing.
     *
     * If a custom XML animator is configured, it will be evaluated headlessly on each frame tick
     * using the cached [HeadlessAnimatorPanel] target.
     *
     * @param currentPlayTime The absolute elapsed play time in milliseconds since the
     *                         transition started.
     * @return The computed [PanelSpec] representing the visual state of this frame.
     */
    fun calculateSpecAtTime(currentPlayTime: Long): PanelSpec {
        val rawFraction = if (duration == 0L) {
            1f
        } else {
            (currentPlayTime - startDelay).toFloat() / duration.toFloat()
        }
        val baseSpec = calculateSpecAtFraction(rawFraction.coerceIn(0f, 1f))

        val animator = animatorClone ?: return baseSpec
        val target = virtualPanel ?: return baseSpec

        // If configured, initialize with the interpolated baseSpec; otherwise, initialize with
        // the static starting frame spec
        val targetSpec = if (interpolateNonAnimatedProperties) {
            baseSpec
        } else {
            calculateSpecAtFraction(0f)
        }
        target.reset(targetSpec)

        // Drive animator currentPlayTime recursively
        val animatorPlayTime = (currentPlayTime - startDelay).coerceAtLeast(0L)
        setAnimatorPlayTime(animator, animatorPlayTime)

        return target.toPanelSpec().copy(isTargetVisible = endCurrentVariant.isVisible)
    }

    private fun setAnimatorTarget(animator: Animator, target: AnimatablePanel) {
        if (animator is AnimatorSet) {
            animator.childAnimations.forEach { child ->
                setAnimatorTarget(child, target)
            }
        } else {
            animator.setTarget(target)
        }
    }

    private fun setAnimatorPlayTime(animator: Animator, playTime: Long) {
        when (animator) {
            is AnimatorSet -> animator.currentPlayTime = playTime
            is ValueAnimator -> animator.currentPlayTime = playTime
            else -> throw IllegalArgumentException(
                "Unsupported animator type: ${animator::class.java.name}. " +
                        "Only ValueAnimator and AnimatorSet are supported."
            )
        }
    }

    /**
     * Calculates and creates a new [PanelSpec] for a specific frame using a pre-computed
     * interpolation fraction.
     *
     * @param rawFraction The progress fraction of the animation between 0.0f(start) and 1.0f(end).
     * @return The computed [PanelSpec] representing the interpolated visual state.
     */
    fun calculateSpecAtFraction(rawFraction: Float): PanelSpec {
        val fraction = interpolator.getInterpolation(rawFraction.coerceIn(0f, 1f))
        val spec = startCurrentVariant.interpolateTo(
            panelId,
            endCurrentVariant,
            fraction,
            endPanelState.displayId,
            endPanelState.role,
            endPanelState.restart,
            endPanelState.taskBehavior,
            endPanelState.panelControllerMetadata,
            null
        )
        return spec.copy(isTargetVisible = endCurrentVariant.isVisible)
    }
}
