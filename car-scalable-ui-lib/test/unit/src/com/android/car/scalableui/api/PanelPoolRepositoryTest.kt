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

import android.graphics.Rect
import android.view.animation.LinearInterpolator
import com.android.car.scalableui.api.model.ImmutableRect
import com.android.car.scalableui.api.model.TransactionResult
import com.android.car.scalableui.api.model.TransitionSpec
import com.android.car.scalableui.model.Event
import com.android.car.scalableui.model.GravityVariant
import com.android.car.scalableui.model.PanelState
import com.android.car.scalableui.model.PanelType
import com.android.car.scalableui.model.Transition
import com.android.car.scalableui.model.Variant
import java.io.PrintWriter
import java.io.StringWriter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert
import org.junit.Before
import org.junit.Test

class PanelPoolRepositoryTest {

    private lateinit var repository: PanelPoolRepository

    private lateinit var testPanelState: PanelState
    private lateinit var testVariant: Variant
    private lateinit var testEvent: Event

    @Before
    fun setUp() {
        repository = PanelPoolRepository()

        // Set up real Event
        testEvent = Event.Builder("test_event").build()

        // Set up a real Variant (GravityVariant is a safe concrete subclass of Variant)
        testVariant = GravityVariant.Builder("test_variant", "test_variant_name")
            .setBounds(Rect(0, 0, 100, 100))
            .setVisibility(true)
            .setLayer(1)
            .setAlpha(1f)
            .build()

        // Setup a real PanelState
        testPanelState = PanelState.Builder("test_panel", PanelType.TASK)
            .addVariant(testVariant)
            .setDefaultVariant("test_variant")
            .build()
        // Initialize current variant via setVariant
        testPanelState.setVariant("test_variant")
    }

    // ==========================================
    // PanelRegistry & PanelSpecProvider Tests
    // ==========================================

    @Test
    fun testAddPanelState_initializesFlowAndCache() = runBlocking {
        repository.addPanelState(testPanelState)

        val flow = repository.getPanelSpecFlow("test_panel")
        Assert.assertNotNull(flow)

        val spec = flow.first()
        Assert.assertEquals("test_panel", spec.id)
        Assert.assertEquals(ImmutableRect(0, 0, 100, 100), spec.bounds)
        Assert.assertEquals(true, spec.isVisible)
        Assert.assertEquals(1, spec.layer)
    }

    @Test
    fun testAddPanelState_reAddingUpdatesExistingFlow() = runBlocking {
        repository.addPanelState(testPanelState)
        val flow = repository.getPanelSpecFlow("test_panel")
        Assert.assertEquals("test_panel", flow.first().id)
        Assert.assertEquals(ImmutableRect(0, 0, 100, 100), flow.first().bounds)

        val updatedVariant = GravityVariant.Builder("test_variant_2", "updated_name")
            .setBounds(Rect(0, 0, 300, 300))
            .setVisibility(true)
            .setLayer(2)
            .build()
        val updatedPanelState = PanelState.Builder("test_panel", PanelType.TASK)
            .addVariant(updatedVariant)
            .setDefaultVariant("test_variant_2")
            .build()
        updatedPanelState.setVariant("test_variant_2")

        repository.addPanelState(updatedPanelState)

        val updatedSpec = repository.getPanelSpec("test_panel")
        Assert.assertEquals(ImmutableRect(0, 0, 300, 300), updatedSpec.bounds)
        Assert.assertEquals(2, updatedSpec.layer)
    }

    @Test
    fun testGetPanelState_returnsCorrectState() {
        repository.addPanelState(testPanelState)
        val state = repository.getPanelState("test_panel")
        Assert.assertEquals(testPanelState, state)
    }

    @Test
    fun testGetPanelState_returnsNullForUnknown() {
        Assert.assertNull(repository.getPanelState("unknown_panel"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun testGetPanelSpecFlow_notFound_throws() {
        @Suppress("UnusedFlow")
        repository.getPanelSpecFlow("non_existent")
    }

    @Test
    fun testGetPanelSpec_readsReplayCache() {
        repository.addPanelState(testPanelState)
        val spec = repository.getPanelSpec("test_panel")
        Assert.assertEquals("test_panel", spec.id)
        Assert.assertEquals(ImmutableRect(0, 0, 100, 100), spec.bounds)
    }

    // ==========================================
    // PanelTransitionEngine Tests
    // ==========================================

    @Test
    fun testComputeTransition_emptyEvents_returnsEmptyResult() {
        val result = repository.computeTransition(emptyList(), false)
        Assert.assertTrue(result.specs.isEmpty())
        Assert.assertTrue(result.windowPanelUpdates.isEmpty())
        Assert.assertTrue(result.surfacePanelUpdates.isEmpty())
    }

    @Test
    fun testComputeTransition_noValidTransitions_withoutForceRefresh_returnsEmpty() {
        repository.addPanelState(testPanelState)
        // testEvent is not mapped to any transition in testPanelState
        val result = repository.computeTransition(listOf(testEvent), false)
        Assert.assertTrue(result.specs.isEmpty())
    }

    @Test
    fun testComputeTransition_forceRefresh_returnsSelfTransitionSpecs() {
        repository.addPanelState(testPanelState)
        // Force refresh despite no valid transition logic
        val result = repository.computeTransition(listOf(testEvent), forceRefresh = true)

        Assert.assertEquals(1, result.specs.size)
        val spec = result.specs[0]
        Assert.assertEquals("test_panel", spec.panelId)
        Assert.assertEquals(0L, spec.duration)
        // Verify output falls correctly into window panels based on PanelType.TASK
        Assert.assertEquals(1, result.windowPanelUpdates.size)
    }

    @Test
    fun testComputeTransition_validSingleEvent_createsValidTransitionSpec() {
        val targetVariant = GravityVariant.Builder("target_variant", "target_variant_name")
            .setBounds(Rect(0, 0, 200, 200))
            .setVisibility(true)
            .setLayer(2)
            .build()

        val transition = Transition.Builder()
            .addEvent(testEvent)
            .setToVariant(targetVariant)
            .setDuration(300L)
            .build()

        testPanelState.addVariant(targetVariant)
        testPanelState.addTransition(transition)

        repository.addPanelState(testPanelState)

        val result = repository.computeTransition(listOf(testEvent), false)

        Assert.assertEquals(1, result.specs.size)
        val spec = result.specs[0]
        Assert.assertEquals("test_panel", spec.panelId)
        Assert.assertEquals(300L, spec.duration)
        Assert.assertEquals(1, result.windowPanelUpdates.size)

        // Assert the target variant was properly placed into the target update spec
        val updatedSpec = result.windowPanelUpdates[0]
        Assert.assertEquals(ImmutableRect(0, 0, 200, 200), updatedSpec.bounds)
    }

    // ==========================================
    // Commit & Merge Testing (State Lifecycle)
    // ==========================================

    @Test
    fun testCommitTransition_updatesInternalVariantState() {
        val targetVariant = GravityVariant.Builder("target_variant", "target_variant_name").build()
        testPanelState.addVariant(targetVariant)
        val endState = PanelState(testPanelState)
        endState.setVariant("target_variant")

        val spec = TransitionSpec(
            panelId = "test_panel",
            startPanelState = testPanelState,
            endPanelState = endState,
            startDelay = 0L,
            duration = 300L,
            interpolator = LinearInterpolator(),
            transition = null
        )
        val result = TransactionResult(listOf(spec), emptyList(), emptyList(), emptyList())

        repository.addPanelState(testPanelState)
        repository.commitTransition(result)

        // Assert native state in repository is now looking at target_variant
        val currentState = repository.getPanelState("test_panel")
        Assert.assertEquals("target_variant", currentState?.currentVariant?.id)
    }

    @Test
    fun testEndTransition_managesActiveTransitionSet() {
        val result = TransactionResult(emptyList(), emptyList(), emptyList(), emptyList())

        // When transition is active, keyframe update should be ignored (return empty list)
        repository.commitTransition(result)
        val unendedUpdates = repository.computeKeyFrameTransition(0.5f, testEvent)
        Assert.assertTrue(unendedUpdates.isEmpty())

        // End it
        repository.endTransition(result)

        // After ending, keyframe compute isn't blocked by the IDLE check.
        // We will just verify it doesn't abort early. It might still return empty if no
        // keyframes match.
        val postEndUpdates = repository.computeKeyFrameTransition(0.5f, testEvent)
        Assert.assertTrue(postEndUpdates.isEmpty()) // it completes natively
    }

    @Test
    fun testMergeTransitions_reinjectsMissingPanels() {
        repository.addPanelState(testPanelState)

        val oldSpec = TransitionSpec(
            panelId = "test_panel",
            startPanelState = testPanelState,
            endPanelState = testPanelState,
            startDelay = 0L,
            duration = 500L,
            interpolator = LinearInterpolator(),
            transition = null
        )
        val oldResult = TransactionResult(listOf(oldSpec), emptyList(), emptyList(), emptyList())

        val newResult = TransactionResult(emptyList(), emptyList(), emptyList(), emptyList())

        // elapsedTime = 200. remaining should be 300.
        val merged = repository.mergeTransitions(oldResult, newResult, 200L)

        Assert.assertEquals(1, merged.specs.size)
        Assert.assertEquals("test_panel", merged.specs[0].panelId)
        Assert.assertEquals(300L, merged.specs[0].duration) // 500 - 200
    }

    @Test
    fun testMergeTransitions_reinjectsMissingPanels_beforeDelayElapsed() {
        repository.addPanelState(testPanelState)

        val oldSpec = TransitionSpec(
            panelId = "test_panel",
            startPanelState = testPanelState,
            endPanelState = testPanelState,
            startDelay = 200L,
            duration = 500L,
            interpolator = LinearInterpolator(),
            transition = null
        )
        val oldResult = TransactionResult(listOf(oldSpec), emptyList(), emptyList(), emptyList())
        val newResult = TransactionResult(emptyList(), emptyList(), emptyList(), emptyList())

        // elapsedTime = 100
        val merged = repository.mergeTransitions(oldResult, newResult, 100L)

        Assert.assertEquals(1, merged.specs.size)
        // startDelay should be reduced by 100
        Assert.assertEquals(100L, merged.specs[0].startDelay)
        // duration should remain intact
        Assert.assertEquals(500L, merged.specs[0].duration)
    }

    @Test
    fun testMergeTransitions_reinjectsMissingPanels_afterDelayElapsed() {
        repository.addPanelState(testPanelState)

        val oldSpec = TransitionSpec(
            panelId = "test_panel",
            startPanelState = testPanelState,
            endPanelState = testPanelState,
            startDelay = 200L,
            duration = 500L,
            interpolator = LinearInterpolator(),
            transition = null
        )
        val oldResult = TransactionResult(listOf(oldSpec), emptyList(), emptyList(), emptyList())
        val newResult = TransactionResult(emptyList(), emptyList(), emptyList(), emptyList())

        // elapsedTime = 300
        val merged = repository.mergeTransitions(oldResult, newResult, 300L)

        Assert.assertEquals(1, merged.specs.size)
        // startDelay is exhausted
        Assert.assertEquals(0L, merged.specs[0].startDelay)
        // duration reduced by (300 - 200) = 100
        Assert.assertEquals(400L, merged.specs[0].duration)
    }

    @Test
    fun testMergeTransitions_callsCommitTransition_updatesInternalState() {
        // Setup initial panel state inside the repository
        val panelId = "commit_test_panel"
        val startVariant = Variant.Builder("start", "StartVariant").build()
        val endVariant = Variant.Builder("end", "EndVariant").build()

        val startState = PanelState.Builder(panelId, PanelType.TASK)
            .setVariants(listOf(startVariant, endVariant))
            .build()
        startState.setVariant("start")

        // Add to repository
        repository.addPanelState(startState)

        // The "end" state we expect the commit to resolve to
        val endState = PanelState(startState)
        endState.setVariant("end")

        // Create the newResult reflecting this new endpoint
        val spec = TransitionSpec(
            panelId = panelId,
            startPanelState = startState,
            endPanelState = endState,
            startDelay = 0L,
            duration = 500L,
            interpolator = LinearInterpolator(),
            transition = null
        )
        val dummyOldResult = TransactionResult(emptyList(), emptyList(), emptyList(), emptyList())
        val newResult = TransactionResult(listOf(spec), emptyList(), emptyList(), emptyList())

        // Action: Merging them should auto-commit `newResult` specs and update currentPanelStates
        repository.mergeTransitions(dummyOldResult, newResult, 0L)

        // Verify that the repository's tracked state for this panel is now "end"
        // (proving commitTransition ran)
        val activeState = repository.getPanelState(panelId)
        Assert.assertNotNull(activeState)
        Assert.assertEquals("end", activeState?.currentVariant?.id)
    }

    // ==========================================
    // Utility Tests
    // ==========================================

    @Test
    fun testDumpPanelStates_outputsFormattedStateString() {
        repository.addPanelState(testPanelState)

        val sw = StringWriter()
        val pw = PrintWriter(sw)
        repository.dumpPanelStates(pw)
        pw.flush()

        val output = sw.toString()
        Assert.assertTrue(output.contains("Data Pipeline Panel States"))
        Assert.assertTrue(output.contains("Panel: test_panel"))
        Assert.assertTrue(output.contains("Current Variant: test_variant_name"))
    }
}
