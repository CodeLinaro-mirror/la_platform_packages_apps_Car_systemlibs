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

import android.animation.ValueAnimator
import android.graphics.Rect
import android.view.animation.LinearInterpolator
import com.android.car.scalableui.model.Event
import com.android.car.scalableui.model.GravityVariant
import com.android.car.scalableui.model.PanelState
import com.android.car.scalableui.model.PanelType
import com.android.car.scalableui.model.Transition
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@RunWith(JUnit4::class)
class TransitionSpecTest {

    private fun createBaseVariant(id: String = "test_variant"): GravityVariant {
        return GravityVariant.Builder(id, "test_name")
            .setBounds(Rect(0, 0, 100, 100))
            .setVisibility(true)
            .setLayer(1)
            .setAlpha(1f)
            .build()
    }

    private fun createBaseState(variant: GravityVariant): PanelState {
        val state = PanelState.Builder("test_panel", PanelType.TASK)
            .addVariant(variant)
            .setDefaultVariant(variant.id)
            .build()
        state.setVariant(variant.id)
        return state
    }

    @Test(expected = IllegalArgumentException::class)
    fun init_throwsException_whenStartVariantIsNull() {
        val startState = PanelState.Builder("test_panel", PanelType.TASK).build()
        val endState = createBaseState(createBaseVariant())

        TransitionSpec(
            panelId = "test_panel",
            startPanelState = startState,
            endPanelState = endState,
            startDelay = 0L,
            duration = 300L,
            interpolator = LinearInterpolator()
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun init_throwsException_whenEndVariantIsNull() {
        val startState = createBaseState(createBaseVariant())
        val endState = PanelState.Builder("test_panel", PanelType.TASK).build()

        TransitionSpec(
            panelId = "test_panel",
            startPanelState = startState,
            endPanelState = endState,
            startDelay = 0L,
            duration = 300L,
            interpolator = LinearInterpolator()
        )
    }

    @Test
    fun isNoOp_returnsTrue_whenStatesAreIdentical() {
        val variant1 = createBaseVariant("var1")
        val variant2 = createBaseVariant("var2") // identical properties

        val spec = TransitionSpec(
            panelId = "test_panel",
            startPanelState = createBaseState(variant1),
            endPanelState = createBaseState(variant2),
            startDelay = 0L,
            duration = 300L,
            interpolator = LinearInterpolator()
        )

        assertThat(spec.isNoOp()).isTrue()
    }

    @Test
    fun isNoOp_returnsFalse_whenBoundsChange() {
        val variant1 = createBaseVariant("var1")
        val variant2 = GravityVariant.Builder("var2", "var2_name")
            .setBounds(Rect(0, 0, 200, 200)) // changed
            .setVisibility(true)
            .setLayer(1)
            .setAlpha(1f)
            .build()

        val spec = TransitionSpec(
            panelId = "test_panel",
            startPanelState = createBaseState(variant1),
            endPanelState = createBaseState(variant2),
            startDelay = 0L,
            duration = 300L,
            interpolator = LinearInterpolator()
        )

        assertThat(spec.isNoOp()).isFalse()
    }

    @Test
    fun calculateSpecAtFraction_appliesInterpolatorToFraction() {
        val variant1 = createBaseVariant("var1")
        val variant2 = GravityVariant.Builder("var2", "var2_name")
            .setBounds(Rect(0, 0, 200, 200))
            .setVisibility(true)
            .setLayer(1)
            .setAlpha(0f) // crossfade
            .build()

        // Use an interpolator that strictly squares the input
        val customInterpolator = android.view.animation.Interpolator { input -> input * input }

        val spec = TransitionSpec(
            panelId = "test_panel",
            startPanelState = createBaseState(variant1),
            endPanelState = createBaseState(variant2),
            startDelay = 0L,
            duration = 100L,
            interpolator = customInterpolator
        )

        // At 0.5f time, the interpolated fraction should be 0.25f (0.5^2)
        val resultSpec = spec.calculateSpecAtFraction(0.5f)

        // Bounds interpolation: start (100) -> end (200). 100 + (100 * 0.25) = 125
        assertThat(resultSpec.bounds).isEqualTo(Rect(0, 0, 125, 125))

        // Alpha interpolation: start (1f) -> end (0f). 1 - (1 * 0.25) = 0.75f
        assertThat(resultSpec.alpha).isEqualTo(0.75f)
    }

    @Test
    fun calculateSpecAtTime_handlesZeroDuration() {
        val variant1 = createBaseVariant("var1")
        val variant2 = GravityVariant.Builder("var2", "var2_name")
            .setBounds(Rect(0, 0, 200, 200))
            .setVisibility(true)
            .setLayer(1)
            .setAlpha(1f)
            .build()

        val spec = TransitionSpec(
            panelId = "test_panel",
            startPanelState = createBaseState(variant1),
            endPanelState = createBaseState(variant2),
            startDelay = 0L,
            duration = 0L, // Zero duration natively skips animation
            interpolator = LinearInterpolator()
        )

        val resultSpec = spec.calculateSpecAtTime(0L)
        // Since duration is 0, it should instantly spit out the end state bounds (fraction=1f)
        assertThat(resultSpec.bounds).isEqualTo(Rect(0, 0, 200, 200))
    }

    @Test
    fun calculateSpecAtTime_coercesFraction() {
        val variant1 = createBaseVariant("var1")
        val variant2 = GravityVariant.Builder("var2", "var2_name")
            .setBounds(Rect(0, 0, 200, 200))
            .setVisibility(true)
            .setLayer(1)
            .setAlpha(1f)
            .build()

        val spec = TransitionSpec(
            panelId = "test_panel",
            startPanelState = createBaseState(variant1),
            endPanelState = createBaseState(variant2),
            startDelay = 50L,
            duration = 100L,
            interpolator = LinearInterpolator()
        )

        // Try getting it before startDelay
        val earlySpec = spec.calculateSpecAtTime(0L)
        assertThat(earlySpec.bounds).isEqualTo(Rect(0, 0, 100, 100)) // Coerces fraction to 0f

        // Try getting it completely after the duration finishes
        val lateSpec = spec.calculateSpecAtTime(500L)
        assertThat(lateSpec.bounds).isEqualTo(Rect(0, 0, 200, 200)) // Coerces fraction to 1f
    }

    @Test
    fun calculateSpecAtTime_doesNotCrash_whenAdvancingPlayTime() {
        val variant1 = createBaseVariant("var1")
        val variant2 = createBaseVariant("var2")

        val valueAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 500L
        }
        val customTransition = Transition.Builder()
            .setToVariant(variant2)
            .addEvent(Event.Builder("test_event").build())
            .setAnimator(valueAnimator)
            .build()

        val spec = TransitionSpec(
            panelId = "test_panel",
            startPanelState = createBaseState(variant1),
            endPanelState = createBaseState(variant2),
            startDelay = 0L,
            duration = 500L,
            interpolator = LinearInterpolator(),
            transition = customTransition
        )

        // Fast-forward to 250ms playTime
        val specResult = spec.calculateSpecAtTime(250L)

        // Verify the spec is computed and properties are active without NPEs during animator logic
        assertThat(specResult).isNotNull()
    }
}
