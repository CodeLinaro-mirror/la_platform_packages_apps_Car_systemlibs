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

package com.android.car.scalableui.model;

import static com.google.common.truth.Truth.assertThat;

import static org.mockito.Mockito.mock;

import android.animation.Animator;

import org.junit.Test;

import java.util.Arrays;
import java.util.Map;

public class PanelTransactionTest {

    private static final String TEST_PANEL_ID = "TEST_PANEL_ID";
    private static final String TEST_PANEL_ID_2 = "TEST_PANEL_ID_2";

    @Test
    public void testSetPanelTransaction() {
        Transition mockTransition = mock(Transition.class);
        PanelTransaction transaction =
                new PanelTransaction.Builder()
                        .addPanelTransaction(TEST_PANEL_ID, mockTransition)
                        .build();

        // Check if the transaction is added correctly
        assertThat(transaction.getPanelTransactionStates()).hasSize(1);
        Map.Entry<String, Transition> entry =
                transaction.getPanelTransactionStates().iterator().next();
        assertThat(entry.getKey()).isEqualTo(TEST_PANEL_ID);
        assertThat(entry.getValue()).isEqualTo(mockTransition);
    }

    @Test
    public void testGetPanelTransactionStates() {
        PanelTransaction transaction =
                new PanelTransaction.Builder()
                        .addPanelTransaction(TEST_PANEL_ID, mock(Transition.class))
                        .addPanelTransaction(TEST_PANEL_ID_2, mock(Transition.class))
                        .build();

        // Check if the correct number of transactions are returned
        assertThat(transaction.getPanelTransactionStates()).hasSize(/* expectedSize= */ 2);
    }

    @Test
    public void testSetAnimator() {
        Animator mockAnimator = mock(Animator.class);
        PanelTransaction transaction =
                new PanelTransaction.Builder().addAnimator(TEST_PANEL_ID, mockAnimator).build();

        // Check if the animator is added correctly
        assertThat(transaction.getAnimators()).hasSize(/* expectedSize= */ 1);
        Map.Entry<String, Animator> entry = transaction.getAnimators().iterator().next();
        assertThat(entry.getKey()).isEqualTo(TEST_PANEL_ID);
        assertThat(entry.getValue()).isEqualTo(mockAnimator);
    }

    @Test
    public void testGetAnimators() {
        PanelTransaction transaction =
                new PanelTransaction.Builder()
                        .addAnimator(TEST_PANEL_ID, mock(Animator.class))
                        .addAnimator(TEST_PANEL_ID_2, mock(Animator.class))
                        .build();

        // Check if the correct number of animators are returned
        assertThat(transaction.getAnimators()).hasSize(/* expectedSize= */ 2);
    }

    @Test
    public void testGetPanelTransactionState_existingId() {
        Transition mockTransition = mock(Transition.class);
        PanelTransaction transaction =
                new PanelTransaction.Builder()
                        .addPanelTransaction(TEST_PANEL_ID, mockTransition)
                        .build();

        assertThat(transaction.getPanelTransactionState(TEST_PANEL_ID)).isEqualTo(mockTransition);
    }

    @Test
    public void testGetPanelTransactionState_nonExistingId() {
        PanelTransaction transaction = new PanelTransaction.Builder().build();
        assertThat(transaction.getPanelTransactionState("NON_EXISTING_ID")).isNull();
    }

    @Test
    public void testMerge_combinesTransitionsFromBothTransactions() {
        Transition t1Transition = mock(Transition.class);
        Transition t2Transition = mock(Transition.class);
        PanelTransaction t1 = new PanelTransaction.Builder()
                .addPanelTransaction(TEST_PANEL_ID, t1Transition)
                .build();
        PanelTransaction t2 = new PanelTransaction.Builder()
                .addPanelTransaction(TEST_PANEL_ID_2, t2Transition)
                .build();

        PanelTransaction merged = PanelTransaction.merge(t1, t2);

        assertThat(merged.getPanelTransactionStates()).hasSize(2);
        assertThat(merged.getPanelTransactionState(TEST_PANEL_ID)).isEqualTo(t1Transition);
        assertThat(merged.getPanelTransactionState(TEST_PANEL_ID_2)).isEqualTo(t2Transition);
    }

    @Test
    public void testMerge_secondTransactionTransitionsOverrideFirst() {
        Transition t1Transition = mock(Transition.class);
        Transition t2Transition = mock(Transition.class);
        PanelTransaction t1 = new PanelTransaction.Builder()
                .addPanelTransaction(TEST_PANEL_ID, t1Transition)
                .build();
        PanelTransaction t2 = new PanelTransaction.Builder()
                .addPanelTransaction(TEST_PANEL_ID, t2Transition)
                .build();

        PanelTransaction merged = PanelTransaction.merge(t1, t2);

        assertThat(merged.getPanelTransactionStates()).hasSize(1);
        assertThat(merged.getPanelTransactionState(TEST_PANEL_ID)).isEqualTo(t2Transition);
    }

    @Test
    public void testMerge_combinesAnimatorsFromBothTransactions() {
        Animator t1Animator = mock(Animator.class);
        Animator t2Animator = mock(Animator.class);
        PanelTransaction t1 = new PanelTransaction.Builder()
                .addAnimator(TEST_PANEL_ID, t1Animator)
                .build();
        PanelTransaction t2 = new PanelTransaction.Builder()
                .addAnimator(TEST_PANEL_ID_2, t2Animator)
                .build();

        PanelTransaction merged = PanelTransaction.merge(t1, t2);

        assertThat(merged.getAnimators()).hasSize(2);
        assertThat(merged.getAnimator(TEST_PANEL_ID)).isEqualTo(t1Animator);
        assertThat(merged.getAnimator(TEST_PANEL_ID_2)).isEqualTo(t2Animator);
    }

    @Test
    public void testMerge_discardsFirstAnimatorIfSecondHasTransition() {
        Animator t1Animator = mock(Animator.class);
        PanelTransaction t1 = new PanelTransaction.Builder()
                .addAnimator(TEST_PANEL_ID, t1Animator)
                .build();
        Transition t2Transition = mock(Transition.class);
        PanelTransaction t2 = new PanelTransaction.Builder()
                .addPanelTransaction(TEST_PANEL_ID, t2Transition)
                .build();

        PanelTransaction merged = PanelTransaction.merge(t1, t2);

        assertThat(merged.getAnimators()).isEmpty();
        assertThat(merged.getPanelTransactionState(TEST_PANEL_ID)).isEqualTo(t2Transition);
    }

    @Test
    public void testMerge_secondAnimatorOverridesFirst() {
        Animator t1Animator = mock(Animator.class);
        Animator t2Animator = mock(Animator.class);
        PanelTransaction t1 = new PanelTransaction.Builder()
                .addAnimator(TEST_PANEL_ID, t1Animator)
                .build();
        PanelTransaction t2 = new PanelTransaction.Builder()
                .addAnimator(TEST_PANEL_ID, t2Animator)
                .build();

        PanelTransaction merged = PanelTransaction.merge(t1, t2);

        assertThat(merged.getAnimators()).hasSize(1);
        assertThat(merged.getAnimator(TEST_PANEL_ID)).isEqualTo(t2Animator);
    }

    @Test
    public void testMerge_combinesLockedPanelsFromBothTransactions() {
        PanelTransaction t1 = new PanelTransaction.Builder()
                .addLockedPanelId(TEST_PANEL_ID)
                .build();
        PanelTransaction t2 = new PanelTransaction.Builder()
                .addLockedPanelId(TEST_PANEL_ID_2)
                .build();

        PanelTransaction merged = PanelTransaction.merge(t1, t2);

        assertThat(merged.getLockedPanelIdSet()).containsExactly(TEST_PANEL_ID, TEST_PANEL_ID_2);
    }

    @Test
    public void testMerge_unlocksPanelIfSecondTransactionHasTransition() {
        PanelTransaction t1 = new PanelTransaction.Builder()
                .addLockedPanelId(TEST_PANEL_ID)
                .build();
        PanelTransaction t2 = new PanelTransaction.Builder()
                .addPanelTransaction(TEST_PANEL_ID, mock(Transition.class))
                .build();

        PanelTransaction merged = PanelTransaction.merge(t1, t2);

        assertThat(merged.getLockedPanelIdSet()).isEmpty();
    }

    @Test
    public void testMerge_concatenatesEventsFromBothTransactions() {
        Event e1 = mock(Event.class);
        Event e2 = mock(Event.class);
        PanelTransaction t1 = new PanelTransaction.Builder()
                .setTransactionEvents(Arrays.asList(e1))
                .build();
        PanelTransaction t2 = new PanelTransaction.Builder()
                .setTransactionEvents(Arrays.asList(e2))
                .build();

        PanelTransaction merged = PanelTransaction.merge(t1, t2);

        assertThat(merged.getTransactionEvents()).containsExactly(e1, e2).inOrder();
    }

    @Test
    public void testMerge_hasNoWindowChangesIfBothTransactionsHaveNoWindowChanges() {
        PanelTransaction t1 = new PanelTransaction.Builder().setHasWindowChanges(false).build();
        PanelTransaction t2 = new PanelTransaction.Builder().setHasWindowChanges(false).build();

        PanelTransaction merged = PanelTransaction.merge(t1, t2);

        assertThat(merged.hasWindowChanges()).isFalse();
    }

    @Test
    public void testMerge_hasWindowChangesIfFirstTransactionHasWindowChanges() {
        PanelTransaction t1 = new PanelTransaction.Builder().setHasWindowChanges(true).build();
        PanelTransaction t2 = new PanelTransaction.Builder().setHasWindowChanges(false).build();

        PanelTransaction merged = PanelTransaction.merge(t1, t2);

        assertThat(merged.hasWindowChanges()).isTrue();
    }

    @Test
    public void testMerge_hasWindowChangesIfSecondTransactionHasWindowChanges() {
        PanelTransaction t1 = new PanelTransaction.Builder().setHasWindowChanges(false).build();
        PanelTransaction t2 = new PanelTransaction.Builder().setHasWindowChanges(true).build();

        PanelTransaction merged = PanelTransaction.merge(t1, t2);

        assertThat(merged.hasWindowChanges()).isTrue();
    }

    @Test
    public void testMerge_chainsAnimationCallbacksSequentially() {
        boolean[] callbackRunOrder = new boolean[4]; // [start1, start2, end1, end2]
        Runnable start1 = () -> callbackRunOrder[0] = true;
        Runnable start2 = () -> {
            if (callbackRunOrder[0]) {
                callbackRunOrder[1] = true;
            }
        };
        Runnable end1 = () -> callbackRunOrder[2] = true;
        Runnable end2 = () -> {
            if (callbackRunOrder[2]) {
                callbackRunOrder[3] = true;
            }
        };

        PanelTransaction t1 = new PanelTransaction.Builder()
                .setAnimationStartCallbackRunnable(start1)
                .setAnimationEndCallbackRunnable(end1)
                .build();
        PanelTransaction t2 = new PanelTransaction.Builder()
                .setAnimationStartCallbackRunnable(start2)
                .setAnimationEndCallbackRunnable(end2)
                .build();

        PanelTransaction merged = PanelTransaction.merge(t1, t2);

        merged.getAnimationStartCallbackRunnable().run();
        assertThat(callbackRunOrder[0]).isTrue();
        assertThat(callbackRunOrder[1]).isTrue();

        merged.getAnimationEndCallbackRunnable().run();
        assertThat(callbackRunOrder[2]).isTrue();
        assertThat(callbackRunOrder[3]).isTrue();
    }

    @Test
    public void testMerge_combinesMergeAnimationFlagsFromBothTransactions() {
        PanelTransaction t1 = new PanelTransaction.Builder().build();
        t1.addPanelIdToAnimationMerge(TEST_PANEL_ID);
        PanelTransaction t2 = new PanelTransaction.Builder().build();
        t2.addPanelIdToAnimationMerge(TEST_PANEL_ID_2);

        PanelTransaction merged = PanelTransaction.merge(t1, t2);

        assertThat(merged.shouldMergePanelAnimation(TEST_PANEL_ID)).isTrue();
        assertThat(merged.shouldMergePanelAnimation(TEST_PANEL_ID_2)).isTrue();
        assertThat(merged.shouldMergePanelAnimation("OTHER_PANEL")).isFalse();
    }

    @Test
    public void testMerge_secondTransactionLockOverridesFirstTransactionTransition() {
        PanelTransaction t1 = new PanelTransaction.Builder()
                .addPanelTransaction(TEST_PANEL_ID, mock(Transition.class))
                .addAnimator(TEST_PANEL_ID, mock(Animator.class))
                .build();
        PanelTransaction t2 = new PanelTransaction.Builder()
                .addLockedPanelId(TEST_PANEL_ID)
                .build();

        PanelTransaction merged = PanelTransaction.merge(t1, t2);

        assertThat(merged.getPanelTransactionState(TEST_PANEL_ID)).isNull();
        assertThat(merged.getAnimators()).isEmpty();
        assertThat(merged.getLockedPanelIdSet()).containsExactly(TEST_PANEL_ID);
    }

    @Test
    public void testMerge_secondTransactionAnimatorOverridesFirstTransactionLock() {
        PanelTransaction t1 = new PanelTransaction.Builder()
                .addLockedPanelId(TEST_PANEL_ID)
                .build();
        Animator t2Animator = mock(Animator.class);
        PanelTransaction t2 = new PanelTransaction.Builder()
                .addAnimator(TEST_PANEL_ID, t2Animator)
                .build();

        PanelTransaction merged = PanelTransaction.merge(t1, t2);

        assertThat(merged.getLockedPanelIdSet()).isEmpty();
        assertThat(merged.getAnimator(TEST_PANEL_ID)).isEqualTo(t2Animator);
    }

    @Test
    public void testMerge_secondTransactionAnimatorOverridesFirstTransactionTransition() {
        PanelTransaction t1 = new PanelTransaction.Builder()
                .addPanelTransaction(TEST_PANEL_ID, mock(Transition.class))
                .build();
        Animator t2Animator = mock(Animator.class);
        PanelTransaction t2 = new PanelTransaction.Builder()
                .addAnimator(TEST_PANEL_ID, t2Animator)
                .build();

        PanelTransaction merged = PanelTransaction.merge(t1, t2);

        assertThat(merged.getPanelTransactionState(TEST_PANEL_ID)).isNull();
        assertThat(merged.getAnimator(TEST_PANEL_ID)).isEqualTo(t2Animator);
    }

    @Test
    public void testMerge_secondTransactionStateOverridesFirstTransactionMergeAnimationFlag() {
        PanelTransaction t1 = new PanelTransaction.Builder().build();
        t1.addPanelIdToAnimationMerge(TEST_PANEL_ID);
        PanelTransaction t2 = new PanelTransaction.Builder()
                .addPanelTransaction(TEST_PANEL_ID, mock(Transition.class))
                .build();

        PanelTransaction merged = PanelTransaction.merge(t1, t2);

        assertThat(merged.shouldMergePanelAnimation(TEST_PANEL_ID)).isFalse();
    }
}
