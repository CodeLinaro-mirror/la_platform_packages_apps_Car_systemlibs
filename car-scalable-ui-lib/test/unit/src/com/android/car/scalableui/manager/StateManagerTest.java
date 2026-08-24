/*
 * Copyright (C) 2025 The Android Open Source Project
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

package com.android.car.scalableui.manager;

import static com.google.common.truth.Truth.assertThat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.graphics.Insets;
import android.graphics.Rect;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.android.car.scalableui.model.Corner;
import com.android.car.scalableui.model.Event;
import com.android.car.scalableui.model.KeyFrameVariant;
import com.android.car.scalableui.model.PanelProperty;
import com.android.car.scalableui.model.PanelPropertyEvent;
import com.android.car.scalableui.model.PanelPropertyExpression;
import com.android.car.scalableui.model.PanelState;
import com.android.car.scalableui.model.PanelTransaction;
import com.android.car.scalableui.model.PanelType;
import com.android.car.scalableui.model.Scale;
import com.android.car.scalableui.model.Transition;
import com.android.car.scalableui.model.Variant;
import com.android.car.scalableui.panel.Panel;
import com.android.car.scalableui.panel.PanelPool;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.Map;
import java.util.Set;

@RunWith(AndroidJUnit4.class)
public class StateManagerTest {
    private static final String TEST_PANEL_ID = "panel_id";
    private static final String TEST_PANEL_NAME = "panel_name";
    private static final String TO_VARIANT_ID = "TO_VARIANT_ID";
    private static final String FROM_VARIANT_ID = "FROM_VARIANT_ID";
    private static final String TO_VARIANT_2_ID = "TO_VARIANT_ID_2";
    private static final String FROM_VARIANT_2_ID = "FROM_VARIANT_ID_2";
    private static final Event TEST_EVENT = new Event.Builder("TEST_EVENT").build();
    private static final Event TEST_EVENT_2 = new Event.Builder("TEST_EVENT_2").build();

    @Before
    public void setUp() {
        StateManager.clearStates();
        StateManager.getInstance().clearPanelStateObservers();
    }

    @After
    public void cleanUp() {
        PanelPool.getInstance().clearPanels();
    }

    @Test
    public void testHandleEvent_withTransition() {
        PanelState panelState = spy(new PanelState(TEST_PANEL_ID, PanelType.TASK));
        when(panelState.getTransition(any(Event.class), any(), any()))
                .thenReturn(mock(Transition.class));
        Variant mockFromVariant = mock(Variant.class);
        when(panelState.getCurrentVariant()).thenReturn(mockFromVariant);
        Variant mockToVariant = mock(Variant.class);
        when(mockToVariant.getId()).thenReturn(TO_VARIANT_ID);
        panelState.addVariant(mockToVariant);
        StateManager.getInstance().getPanelStates().put(TEST_PANEL_ID, panelState);

        Panel mockPanel = mock(Panel.class);
        PanelPool.PanelCreatorDelegate delegate = mock(PanelPool.PanelCreatorDelegate.class);
        PanelPool.getInstance().setDelegate(delegate);
        when(delegate.createPanel(any(), anyInt())).thenReturn(mockPanel);
        Transition mockTransition = mock(Transition.class);
        when(mockTransition.getToVariant())
                .thenReturn(new Variant.Builder(TO_VARIANT_ID, TEST_PANEL_NAME).build());
        when(panelState.getTransition(any(Event.class), any(), any())).thenReturn(mockTransition);
        Animator mockAnimator = mock(Animator.class);
        when(mockTransition.getAnimator(any(Panel.class), any(Variant.class)))
                .thenReturn(mockAnimator);

        PanelTransaction panelTransaction = StateManager.handleEvent(TEST_EVENT);

        verify(panelState).setVariant(TO_VARIANT_ID, TEST_EVENT);
        verify(panelState).onAnimationStart(mockAnimator);
        verify(mockAnimator).removeAllListeners();
        verify(mockAnimator).addListener(any(AnimatorListenerAdapter.class));
        assertThat(panelTransaction.getAnimators()).hasSize(/* expectedSize= */ 1);
        assertThat(panelTransaction.getPanelTransactionStates()).hasSize(/* expectedSize= */ 1);
    }

    @Test
    public void testHandleEvent_withoutTransition() {
        PanelState panelState = spy(new PanelState(TEST_PANEL_ID, PanelType.TASK));
        when(panelState.getTransition(any(Event.class), any(), any())).thenReturn(null);
        StateManager.getInstance().getPanelStates().put(TEST_PANEL_ID, panelState);

        Panel mockPanel = mock(Panel.class);
        PanelPool.PanelCreatorDelegate delegate = mock(PanelPool.PanelCreatorDelegate.class);
        PanelPool.getInstance().setDelegate(delegate);
        when(delegate.createPanel(any(), anyInt())).thenReturn(mockPanel);

        StateManager.handleEvent(TEST_EVENT);

        // Verify that no state changes or animations are applied
        verify(panelState, never()).setVariant(any(String.class), any(Event.class));
        verify(mockPanel, never()).setBounds(any(Rect.class));
        verify(mockPanel, never()).setVisibility(any(Boolean.class));
        verify(mockPanel, never()).setAlpha(any(Float.class));
        verify(mockPanel, never()).setLayer(any(Integer.class));
    }

    @Test
    public void testHandleEvent_noVariantChange() {
        PanelState panelState = spy(new PanelState(TEST_PANEL_ID, PanelType.TASK));
        when(panelState.getTransition(any(Event.class), any(), any()))
                .thenReturn(mock(Transition.class));
        Variant mockFromVariant = mock(Variant.class);
        when(panelState.getCurrentVariant()).thenReturn(mockFromVariant);
        Variant mockToVariant = mock(Variant.class);
        when(mockToVariant.getId()).thenReturn(TO_VARIANT_ID);
        panelState.addVariant(mockToVariant);
        StateManager.getInstance().getPanelStates().put(TEST_PANEL_ID, panelState);

        Panel mockPanel = mock(Panel.class);
        PanelPool.PanelCreatorDelegate delegate = mock(PanelPool.PanelCreatorDelegate.class);
        PanelPool.getInstance().setDelegate(delegate);
        when(delegate.createPanel(any(), anyInt())).thenReturn(mockPanel);
        Transition mockTransition = mock(Transition.class);
        when(mockTransition.getToVariant()).thenReturn(mockFromVariant);
        when(panelState.getTransition(any(Event.class), any(), any())).thenReturn(mockTransition);
        Animator mockAnimator = mock(Animator.class);
        when(mockTransition.getAnimator(any(Panel.class), any(Variant.class)))
                .thenReturn(mockAnimator);

        PanelTransaction panelTransaction = StateManager.handleEvent(TEST_EVENT);

        verify(panelState, never()).setVariant(TO_VARIANT_ID, TEST_EVENT);
        verify(panelState, never()).onAnimationStart(mockAnimator);
        verify(mockAnimator, never()).removeAllListeners();
        verify(mockAnimator, never()).addListener(any(AnimatorListenerAdapter.class));
        assertThat(panelTransaction.getAnimators()).hasSize(/* expectedSize= */ 0);
        assertThat(panelTransaction.getPanelTransactionStates()).hasSize(/* expectedSize= */ 0);
    }

    @Test
    public void testHandleEvent_keyFrameVariant() {
        PanelState panelState = spy(new PanelState(TEST_PANEL_ID, PanelType.TASK));
        when(panelState.getTransition(any(Event.class), any(), any()))
                .thenReturn(mock(Transition.class));
        Variant mockFromVariant = mock(KeyFrameVariant.class);
        when(panelState.getCurrentVariant()).thenReturn(mockFromVariant);
        Variant mockToVariant = mock(Variant.class);
        when(mockToVariant.getId()).thenReturn(TO_VARIANT_ID);
        panelState.addVariant(mockToVariant);
        StateManager.getInstance().getPanelStates().put(TEST_PANEL_ID, panelState);

        Panel mockPanel = mock(Panel.class);
        PanelPool.PanelCreatorDelegate delegate = mock(PanelPool.PanelCreatorDelegate.class);
        PanelPool.getInstance().setDelegate(delegate);
        when(delegate.createPanel(any(), anyInt())).thenReturn(mockPanel);
        Transition mockTransition = mock(Transition.class);
        when(mockTransition.getToVariant()).thenReturn(mockToVariant);
        when(panelState.getTransition(any(Event.class), any(), any())).thenReturn(mockTransition);
        Animator mockAnimator = mock(Animator.class);
        when(mockTransition.getAnimator(any(Panel.class), any(Variant.class)))
                .thenReturn(mockAnimator);

        PanelTransaction panelTransaction = StateManager.handleEvent(TEST_EVENT);

        verify(panelState).setVariant(TO_VARIANT_ID, TEST_EVENT);
        verify(panelState).onAnimationStart(mockAnimator);
        verify(mockAnimator).removeAllListeners();
        verify(mockAnimator).addListener(any(AnimatorListenerAdapter.class));
        assertThat(panelTransaction.getAnimators()).hasSize(/* expectedSize= */ 1);
        assertThat(panelTransaction.getPanelTransactionStates()).hasSize(/* expectedSize= */ 1);
    }

    @Test
    public void testHandleEvent_withTransitionWithoutAnimation() {
        PanelState panelState = spy(new PanelState(TEST_PANEL_ID, PanelType.TASK));
        Variant mockFromVariant = mock(Variant.class);
        when(panelState.getCurrentVariant()).thenReturn(mockFromVariant);
        when(panelState.getTransition(any(Event.class), any(), any()))
                .thenReturn(mock(Transition.class));
        Variant mockVariant = mock(Variant.class);
        when(mockVariant.getId()).thenReturn(TO_VARIANT_ID);
        panelState.addVariant(mockVariant);
        StateManager.getInstance().getPanelStates().put(TEST_PANEL_ID, panelState);

        Panel mockPanel = mock(Panel.class);
        PanelPool.PanelCreatorDelegate delegate = mock(PanelPool.PanelCreatorDelegate.class);
        PanelPool.getInstance().setDelegate(delegate);
        when(delegate.createPanel(any(), anyInt())).thenReturn(mockPanel);
        Transition mockTransition = mock(Transition.class);
        when(mockTransition.getToVariant())
                .thenReturn(new Variant.Builder(TO_VARIANT_ID, TEST_PANEL_NAME).build());
        when(panelState.getTransition(any(Event.class), any(), any())).thenReturn(mockTransition);
        when(mockTransition.getAnimator(any(Panel.class), any(Variant.class))).thenReturn(null);

        StateManager.handleEvent(TEST_EVENT);

        verify(panelState).setVariant(TO_VARIANT_ID, TEST_EVENT);
    }

    @Test
    public void testHandleEvents_chainedEvents() {
        PanelState panelState = spy(new PanelState(TEST_PANEL_ID, PanelType.TASK));
        Transition transition1 = mock(Transition.class);
        when(transition1.getToVariant())
                .thenReturn(new Variant.Builder(TO_VARIANT_ID, TEST_PANEL_NAME).build());
        Animator mockAnimator = mock(Animator.class);
        when(transition1.getAnimator(any(Panel.class), any(Variant.class)))
                .thenReturn(mockAnimator);
        Transition transition2 = mock(Transition.class);
        Variant currentVariant = new Variant.Builder(TO_VARIANT_2_ID, TEST_PANEL_NAME).build();
        when(transition2.getToVariant()).thenReturn(currentVariant);
        Animator mockAnimator2 = mock(Animator.class);
        when(transition2.getAnimator(any(Panel.class), any(Variant.class)))
                .thenReturn(mockAnimator2);

        doReturn(transition1)
                .when(panelState)
                .getTransition(
                        argThat(event -> event.getId().equals(TEST_EVENT.getId())),
                        any(), any());
        doReturn(transition2)
                .when(panelState)
                .getTransition(
                        argThat(event -> event.getId().equals(TEST_EVENT_2.getId())),
                        any(), any());
        doReturn(transition2)
                .when(panelState)
                .getTransition(
                        argThat(event -> event.getId().equals(TEST_EVENT_2.getId())),
                        argThat(variant -> variant.getId().equals(TO_VARIANT_ID)),
                        any());

        when(panelState.getCurrentVariant()).thenReturn(currentVariant);
        Variant mockToVariant = mock(Variant.class);
        Variant mockToVariant2 = mock(Variant.class);
        when(mockToVariant.getId()).thenReturn(TO_VARIANT_ID);
        when(mockToVariant2.getId()).thenReturn(TO_VARIANT_2_ID);
        panelState.addVariant(mockToVariant);
        panelState.addVariant(mockToVariant2);
        StateManager.getInstance().getPanelStates().put(TEST_PANEL_ID, panelState);

        Panel mockPanel = mock(Panel.class);
        PanelPool.PanelCreatorDelegate delegate = mock(PanelPool.PanelCreatorDelegate.class);
        PanelPool.getInstance().setDelegate(delegate);
        when(delegate.createPanel(any(), anyInt())).thenReturn(mockPanel);

        PanelTransaction panelTransaction =
                StateManager.handleEvents(List.of(TEST_EVENT, TEST_EVENT_2));

        // Verify no transition occurs (since the combined transition is
        // TO_VARIANT_2 -> TO_VARIANT -> TO_VARIANT_2).
        verify(panelState, never()).setVariant(TO_VARIANT_ID, TEST_EVENT);
        verify(panelState, never()).onAnimationStart(mockAnimator);
        verify(mockAnimator, never()).removeAllListeners();
        verify(mockAnimator, never()).addListener(any(AnimatorListenerAdapter.class));
        assertThat(panelTransaction.getAnimators()).hasSize(/* expectedSize= */ 0);
        assertThat(panelTransaction.getPanelTransactionStates()).hasSize(/* expectedSize= */ 0);
    }

    @Test
    public void testHandleEvents_independentEvents() {
        PanelState panelState = spy(new PanelState(TEST_PANEL_ID, PanelType.TASK));
        Transition transition1 = mock(Transition.class);
        when(transition1.getToVariant())
                .thenReturn(new Variant.Builder(TO_VARIANT_ID, TEST_PANEL_NAME).build());
        Animator mockAnimator = mock(Animator.class);
        when(transition1.getAnimator(any(Panel.class), any(Variant.class)))
                .thenReturn(mockAnimator);
        doReturn(transition1)
                .when(panelState)
                .getTransition(
                        argThat(event -> event.getId().equals(TEST_EVENT.getId())),
                        any(), any());
        doReturn(null)
                .when(panelState)
                .getTransition(
                        argThat(event -> event.getId().equals(TEST_EVENT_2.getId())),
                        any(), any());
        doReturn(null)
                .when(panelState)
                .getTransition(
                        argThat(event -> event.getId().equals(TEST_EVENT_2.getId())),
                        argThat(variant -> variant.getId().equals(TO_VARIANT_ID)),
                        any());
        Variant mockFromVariant = mock(Variant.class);
        when(panelState.getCurrentVariant()).thenReturn(mockFromVariant);
        Variant mockToVariant = mock(Variant.class);
        Variant mockToVariant2 = mock(Variant.class);
        when(mockToVariant.getId()).thenReturn(TO_VARIANT_ID);
        when(mockToVariant2.getId()).thenReturn(TO_VARIANT_2_ID);
        panelState.addVariant(mockToVariant);
        panelState.addVariant(mockToVariant2);
        StateManager.getInstance().getPanelStates().put(TEST_PANEL_ID, panelState);

        Panel mockPanel = mock(Panel.class);
        PanelPool.PanelCreatorDelegate delegate = mock(PanelPool.PanelCreatorDelegate.class);
        PanelPool.getInstance().setDelegate(delegate);
        when(delegate.createPanel(any(), anyInt())).thenReturn(mockPanel);

        PanelTransaction panelTransaction =
                StateManager.handleEvents(List.of(TEST_EVENT, TEST_EVENT_2));

        // Verify only one transition occurs
        verify(panelState).setVariant(TO_VARIANT_ID, TEST_EVENT);
        verify(panelState).onAnimationStart(mockAnimator);
        verify(mockAnimator).removeAllListeners();
        verify(mockAnimator).addListener(any(AnimatorListenerAdapter.class));
        assertThat(panelTransaction.getAnimators()).hasSize(/* expectedSize= */ 1);
        assertThat(panelTransaction.getPanelTransactionStates()).hasSize(/* expectedSize= */ 1);
    }

    @Test
    public void testApplyState() {
        PanelState panelState = spy(new PanelState(TEST_PANEL_ID, PanelType.TASK));
        Variant mockFromVariant = mock(Variant.class);
        when(mockFromVariant.getId()).thenReturn(FROM_VARIANT_ID);
        when(panelState.getCurrentVariant()).thenReturn(mockFromVariant);
        Variant mockVariant = mock(Variant.class);
        when(mockVariant.getId()).thenReturn(TO_VARIANT_ID);
        panelState.addVariant(mockVariant);
        StateManager.getInstance().getPanelStates().put(TEST_PANEL_ID, panelState);
        PanelPool.PanelCreatorDelegate delegate = mock(PanelPool.PanelCreatorDelegate.class);
        PanelPool.getInstance().setDelegate(delegate);
        Panel mockPanel = mock(Panel.class);
        when(delegate.createPanel(any(), anyInt())).thenReturn(mockPanel);

        StateManager.applyState(panelState);

        verify(mockPanel).setBounds(mockVariant.getBounds());
        verify(mockPanel).setVisibility(mockVariant.isVisible());
        verify(mockPanel).setAlpha(mockVariant.getAlpha());
        verify(mockPanel).setLayer(mockVariant.getLayer());
        verify(mockPanel).setCanFocusOnTransition(mockVariant.canFocusOnTransition());
        verify(mockPanel).setDisplayId(0);
        verify(mockPanel).setCornerRadius(mockVariant.getCornerRadius());
    }

    @Test
    public void testHandlePanelReset() {
        final String testPanel1 = "testPanel1";
        final String testPanel2 = "testPanel2";

        PanelState panelState1 = spy(new PanelState(testPanel1, PanelType.TASK));
        PanelState panelState2 = spy(new PanelState(testPanel2, PanelType.TASK));
        StateManager.getInstance().getPanelStates().put(testPanel1, panelState1);
        StateManager.getInstance().getPanelStates().put(testPanel2, panelState2);

        Panel mockPanel1 = mock(Panel.class);
        Panel mockPanel2 = mock(Panel.class);
        PanelPool.PanelCreatorDelegate delegate = mock(PanelPool.PanelCreatorDelegate.class);
        PanelPool.getInstance().setDelegate(delegate);
        when(delegate.createPanel(testPanel1, PanelType.TASK)).thenReturn(mockPanel1);
        when(delegate.createPanel(testPanel2, PanelType.TASK)).thenReturn(mockPanel2);
        PanelPool.getInstance().getOrCreatePanel(testPanel1, PanelType.TASK);
        PanelPool.getInstance().getOrCreatePanel(testPanel2, PanelType.TASK);

        StateManager.handlePanelReset();

        verify(mockPanel1, times(/* wantedNumberOfInvocations= */ 1)).reset();
        verify(mockPanel2, times(/* wantedNumberOfInvocations= */ 1)).reset();
    }

    @Test
    public void testGetPanelState() {
        PanelState panelState = spy(new PanelState(TEST_PANEL_ID, PanelType.TASK));
        StateManager.getInstance().getPanelStates().put(TEST_PANEL_ID, panelState);

        PanelState retrievedPanelState = StateManager.getPanelState(TEST_PANEL_ID);

        assertThat(retrievedPanelState).isEqualTo(panelState);
    }

    @Test
    public void testPanelStateListener_withAnimation() {
        TestPanelStateObserver observer = new TestPanelStateObserver();
        StateManager.getInstance().addPanelStateObserver(observer);
        PanelState panelState = spy(new PanelState(TEST_PANEL_ID, PanelType.TASK));
        when(panelState.getTransition(any(Event.class), any(), any()))
                .thenReturn(mock(Transition.class));
        Variant mockFromVariant = mock(Variant.class);
        when(panelState.getCurrentVariant()).thenReturn(mockFromVariant);
        Variant mockVariant = mock(Variant.class);
        when(mockVariant.getId()).thenReturn(TO_VARIANT_ID);
        panelState.addVariant(mockVariant);
        StateManager.getInstance().getPanelStates().put(TEST_PANEL_ID, panelState);

        Panel mockPanel = mock(Panel.class);
        PanelPool.PanelCreatorDelegate delegate = mock(PanelPool.PanelCreatorDelegate.class);
        PanelPool.getInstance().setDelegate(delegate);
        when(delegate.createPanel(any(), anyInt())).thenReturn(mockPanel);
        Transition mockTransition = mock(Transition.class);
        when(mockTransition.getToVariant())
                .thenReturn(new Variant.Builder(TO_VARIANT_ID, TEST_PANEL_NAME).build());
        when(panelState.getTransition(any(Event.class), any(), any())).thenReturn(mockTransition);
        Animator mockAnimator = mock(Animator.class);
        when(mockTransition.getAnimator(any(Panel.class), any(Variant.class)))
                .thenReturn(mockAnimator);

        PanelTransaction panelTransaction = StateManager.handleEvent(TEST_EVENT);
        assertThat(panelTransaction.getAnimationStartCallbackRunnable()).isNotNull();
        assertThat(panelTransaction.getAnimationEndCallbackRunnable()).isNotNull();

        panelTransaction.getAnimationStartCallbackRunnable().run();
        assertThat(observer.mOnBeforePanelStateChangedCalled).isTrue();
        assertThat(observer.mOnPanelStateChangedCalled).isFalse();

        panelTransaction.getAnimationEndCallbackRunnable().run();
        assertThat(observer.mOnPanelStateChangedCalled).isTrue();
    }

    @Test
    public void testPanelStateListener_withoutAnimation() {
        TestPanelStateObserver observer = new TestPanelStateObserver();
        StateManager.getInstance().addPanelStateObserver(observer);
        PanelState panelState = spy(new PanelState(TEST_PANEL_ID, PanelType.TASK));
        when(panelState.getTransition(any(Event.class), any(), any()))
                .thenReturn(mock(Transition.class));
        Variant mockVariant = mock(Variant.class);
        when(mockVariant.getId()).thenReturn(TO_VARIANT_ID);
        panelState.addVariant(mockVariant);
        StateManager.getInstance().getPanelStates().put(TEST_PANEL_ID, panelState);

        Panel mockPanel = mock(Panel.class);
        PanelPool.PanelCreatorDelegate delegate = mock(PanelPool.PanelCreatorDelegate.class);
        PanelPool.getInstance().setDelegate(delegate);
        when(delegate.createPanel(any(), anyInt())).thenReturn(mockPanel);
        when(PanelPool.getInstance().getOrCreatePanel(anyString(), anyInt())).thenReturn(mockPanel);
        Transition mockTransition = mock(Transition.class);
        when(mockTransition.getToVariant())
                .thenReturn(new Variant.Builder(TO_VARIANT_ID, TEST_PANEL_NAME).build());
        when(panelState.getTransition(any(Event.class), any(), any())).thenReturn(mockTransition);
        when(mockTransition.getAnimator(any(Panel.class), any(Variant.class))).thenReturn(null);

        PanelTransaction panelTransaction = StateManager.handleEvent(TEST_EVENT);

        assertThat(panelTransaction.getAnimationStartCallbackRunnable()).isNull();
        assertThat(panelTransaction.getAnimationEndCallbackRunnable()).isNull();
    }

    @Test
    public void testReloadPanelState_updateReusablePanel() {
        // 1. Setup initial state
        PanelState oldPanelState = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        Variant fromVariant = new Variant.Builder(FROM_VARIANT_ID, "from_name").build();
        Variant toVariant = new Variant.Builder(TO_VARIANT_ID, "to_name").build();
        oldPanelState.addVariant(fromVariant);
        oldPanelState.addVariant(toVariant);
        oldPanelState.setVariant(TO_VARIANT_ID); // Current variant is "to"

        Panel mockOldPanel = mock(Panel.class);
        PanelPool.PanelCreatorDelegate delegate = mock(PanelPool.PanelCreatorDelegate.class);
        PanelPool.getInstance().setDelegate(delegate);
        when(delegate.createPanel(TEST_PANEL_ID, PanelType.TASK)).thenReturn(mockOldPanel);
        PanelPool.getInstance().getOrCreatePanel(TEST_PANEL_ID, PanelType.TASK);

        // 2. Setup new state for reload with same type and matching controller
        PanelState newPanelState = spy(new PanelState(TEST_PANEL_ID, PanelType.TASK));
        Variant newFromVariant = new Variant.Builder(FROM_VARIANT_ID, "from_name").build();
        Variant newToVariant = new Variant.Builder(TO_VARIANT_ID, "to_name").build();
        newPanelState.addVariant(newFromVariant);
        newPanelState.addVariant(newToVariant);
        Map<String, PanelState> newStates = Map.of(TEST_PANEL_ID, newPanelState);

        // 3. Add old state, then execute reload
        StateManager.addState(oldPanelState);
        StateManager.reloadPanelState(newStates);

        // 4. Verify the old panel was NOT destroyed, but reused and reset
        verify(mockOldPanel, never()).destroy();
        verify(mockOldPanel).reset();
        // Verify the new state's variant was set to match the old state's current variant
        verify(newPanelState).setVariant(TO_VARIANT_ID);
        // Verify the final state in the manager is the new one
        assertThat(StateManager.getPanelState(TEST_PANEL_ID)).isEqualTo(newPanelState);
        // Verify the current variant is preserved
        assertThat(StateManager.getPanelState(TEST_PANEL_ID).getCurrentVariant().getId())
                .isEqualTo(TO_VARIANT_ID);
    }

    @Test
    public void testReloadPanelState_recreateNonReusablePanel() {
        // 1. Setup initial state
        PanelState oldPanelState = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        Variant fromVariant = new Variant.Builder(FROM_VARIANT_ID, "from_name").build();
        Variant toVariant = new Variant.Builder(TO_VARIANT_ID, "to_name").build();
        oldPanelState.addVariant(fromVariant);
        oldPanelState.addVariant(toVariant);
        oldPanelState.setVariant(TO_VARIANT_ID);

        Panel mockOldPanel = mock(Panel.class);
        PanelPool.PanelCreatorDelegate delegate = mock(PanelPool.PanelCreatorDelegate.class);
        PanelPool.getInstance().setDelegate(delegate);
        when(delegate.createPanel(TEST_PANEL_ID, PanelType.TASK)).thenReturn(mockOldPanel);
        PanelPool.getInstance().getOrCreatePanel(TEST_PANEL_ID, PanelType.TASK);

        // 2. Setup new state with different panel type (TASK vs DECOR -> not reusable)
        PanelState newPanelState = spy(new PanelState(TEST_PANEL_ID, PanelType.DECOR));
        Variant newFromVariant = new Variant.Builder(FROM_VARIANT_ID, "from_name").build();
        Variant newToVariant = new Variant.Builder(TO_VARIANT_ID, "to_name").build();
        newPanelState.addVariant(newFromVariant);
        newPanelState.addVariant(newToVariant);
        Map<String, PanelState> newStates = Map.of(TEST_PANEL_ID, newPanelState);

        Panel mockNewPanel = mock(Panel.class);
        when(delegate.createPanel(TEST_PANEL_ID, PanelType.DECOR)).thenReturn(mockNewPanel);

        // 3. Add old state, then execute reload
        StateManager.addState(oldPanelState);
        StateManager.reloadPanelState(newStates);

        // 4. Verify the old panel was removed and destroyed, and new panel created & initialized
        verify(mockOldPanel).destroy();
        verify(mockNewPanel).init();
        assertThat(StateManager.getPanelState(TEST_PANEL_ID)).isEqualTo(newPanelState);
    }

    @Test
    public void testReloadPanelState_cancelsRunningAnimation() {
        PanelState oldPanelState = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        Variant fromVariant = new Variant.Builder(FROM_VARIANT_ID, "from_name").build();
        Variant toVariant = new Variant.Builder(TO_VARIANT_ID, "to_name").build();
        oldPanelState.addVariant(fromVariant);
        oldPanelState.addVariant(toVariant);
        oldPanelState.setVariant(FROM_VARIANT_ID);

        Animator mockAnimator = mock(Animator.class);
        oldPanelState.onAnimationStart(mockAnimator);

        StateManager.addState(oldPanelState);

        PanelState newPanelState = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        newPanelState.addVariant(fromVariant);
        newPanelState.addVariant(toVariant);
        Map<String, PanelState> newStates = Map.of(TEST_PANEL_ID, newPanelState);

        StateManager.reloadPanelState(newStates);

        verify(mockAnimator).removeAllListeners();
        verify(mockAnimator).cancel();
    }

    @Test
    public void testHandleEvents_propertyCascading() {
        Variant p1Open = new Variant.Builder("open", TEST_PANEL_NAME).build();
        PanelState panel1 = new PanelState.Builder("panel1", PanelType.TASK)
                .addVariant(p1Open)
                .setDefaultVariant("open")
                .build();

        PanelProperty prop1 = new PanelProperty.Builder()
                .setId("prop1")
                .setPanelId("panel1")
                .setDefaultValue(false)
                .addEnableEvent(TEST_EVENT)
                .build();
        panel1.addProperty(prop1);

        Variant p2Open = new Variant.Builder("open", TEST_PANEL_NAME).build();
        Variant p2Closed = new Variant.Builder("closed", TEST_PANEL_NAME).build();
        PanelState panel2 = new PanelState.Builder("panel2", PanelType.TASK)
                .addVariant(p2Open)
                .addVariant(p2Closed)
                .setDefaultVariant("open")
                .build();

        PanelPropertyEvent triggerEvent = new PanelPropertyEvent.Builder()
                .setProperty("panel1.prop1", "panel2")
                .build();

        Transition transition = new Transition.Builder(p2Open, p2Closed)
                .addEvent(triggerEvent)
                .setEnableCondition(PanelPropertyExpression.parse("panel1.prop1", "panel2"))
                .build();
        panel2.addTransition(transition);

        StateManager.getInstance().getPanelStates().put("panel1", panel1);
        StateManager.getInstance().getPanelStates().put("panel2", panel2);

        Panel mockPanel1 = mock(Panel.class);
        Panel mockPanel2 = mock(Panel.class);
        stubMockPanel(mockPanel1);
        stubMockPanel(mockPanel2);

        PanelPool.PanelCreatorDelegate delegate = mock(PanelPool.PanelCreatorDelegate.class);
        PanelPool.getInstance().setDelegate(delegate);
        when(delegate.createPanel(eq("panel1"), anyInt())).thenReturn(mockPanel1);
        when(delegate.createPanel(eq("panel2"), anyInt())).thenReturn(mockPanel2);

        StateManager.handleEvent(TEST_EVENT);

        assertTrue(panel1.isPropertyActive("prop1"));
        assertEquals("closed", panel2.getCurrentVariant().getId());
    }

    private static class TestPanelStateObserver implements StateManager.PanelStateObserver {
        private boolean mOnBeforePanelStateChangedCalled = false;
        private boolean mOnPanelStateChangedCalled = false;

        @Override
        public void onBeforePanelStateChanged(
                Set<String> changedPanelIds, Map<String, PanelState> panelStates) {
            mOnBeforePanelStateChangedCalled = true;
        }

        @Override
        public void onPanelStateChanged(
                Set<String> changedPanelIds, Map<String, PanelState> panelStates) {
            mOnPanelStateChangedCalled = true;
        }
    }

    private void stubMockPanel(Panel mockPanel) {
        when(mockPanel.getBounds()).thenReturn(new Rect());
        when(mockPanel.getCornerRadius()).thenReturn(Corner.DEFAULT_CORNER);
        when(mockPanel.getInsets()).thenReturn(Insets.NONE);
        when(mockPanel.getScale()).thenReturn(Scale.DEFAULT_SCALE);
        when(mockPanel.getTaskToolbarBounds()).thenReturn(new Rect());
    }
}
