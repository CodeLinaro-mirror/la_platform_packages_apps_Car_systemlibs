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

import android.animation.Animator;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Represents a set of transactions to be applied to panels. */
public class PanelTransaction {

    /** A map of panel IDs to panel {@link Transition}s. */
    private final HashMap<String, Transition> mTransactionMap;

    /** A map of panel IDs to panel {@link Animator}s. */
    private final HashMap<String, Animator> mAnimatorMap;

    private final HashSet<String> mLockedPanelIdSet;

    /** A set of panel ids whose animations should be merged with the next transaction. */
    private final HashSet<String> mMergeAnimationPanelIds = new HashSet<>();

    private final List<Event> mTransactionEvents;
    private final long mBuildTime;
    private boolean mHasWindowChanges;

    private Runnable mAnimationStartCallbackRunnable;
    private Runnable mAnimationEndCallbackRunnable;

    public PanelTransaction(
            Map<String, Transition> transactionMap,
            Map<String, Animator> animatorMap,
            Set<String> lockedPanelIdSet,
            List<Event> transactionEvents) {
        mTransactionMap = new HashMap<>(transactionMap);
        mAnimatorMap = new HashMap<>(animatorMap);
        mLockedPanelIdSet = new HashSet<>(lockedPanelIdSet);
        mTransactionEvents = new ArrayList<>(transactionEvents);
        mBuildTime = SystemClock.elapsedRealtime();
    }

    /** Returns a set of entries representing the transactions in this object. */
    @NonNull
    public Set<Map.Entry<String, Transition>> getPanelTransactionStates() {
        return mTransactionMap.entrySet();
    }

    /** Returns a set of entries representing the Animation for given panel. */
    @NonNull
    public Set<Map.Entry<String, Animator>> getAnimators() {
        return mAnimatorMap.entrySet();
    }

    /**
     * Returns a set of panel IDs which should not have visual change during this transaction.
     * TODO(b/422236430): remove once wm side makes layering stable.
     */
    @NonNull
    public Set<String> getLockedPanelIdSet() {
        return mLockedPanelIdSet;
    }

    /** Add panel id to set of panels that are to be merged with the next PanelTransaction. */
    public void addPanelIdToAnimationMerge(@NonNull String panelId) {
        mMergeAnimationPanelIds.add(panelId);
    }

    /** Check if a panel id should be merged with the next PanelTransaction. */
    public boolean shouldMergePanelAnimation(@NonNull String panelId) {
        return mMergeAnimationPanelIds.contains(panelId);
    }

    /** Returns the set of events that were sent in the creation of this transaction. */
    public List<Event> getTransactionEvents() {
        return mTransactionEvents;
    }

    /** Returns a timestamp of when this PanelTransaction was built. */
    public long getBuildTime() {
        return mBuildTime;
    }

    /**
     * Adds a {@link Runnable} to be executed when the animations are starting for this transaction.
     */
    void setAnimationStartCallbackRunnable(@NonNull Runnable runnable) {
        mAnimationStartCallbackRunnable = runnable;
    }

    /**
     * Adds a {@link Runnable} to be executed when the animations have finished for this
     * transaction.
     */
    void setAnimationEndCallbackRunnable(@NonNull Runnable runnable) {
        mAnimationEndCallbackRunnable = runnable;
    }

    /**
     * Get the {@link Runnable} to be executed when the animations are starting for this
     * transaction.
     */
    @Nullable
    public Runnable getAnimationStartCallbackRunnable() {
        return mAnimationStartCallbackRunnable;
    }

    /**
     * Get the {@link Runnable} to be executed when the animations have finished for this
     * transaction.
     */
    @Nullable
    public Runnable getAnimationEndCallbackRunnable() {
        return mAnimationEndCallbackRunnable;
    }

    /**
     * Retrieves the {@link Transition} state associated with the given panel ID.
     *
     * @param id The ID of the panel.
     */
    @Nullable
    public Transition getPanelTransactionState(@NonNull String id) {
        return mTransactionMap.get(id);
    }

    /**
     * Retrieves the {@link Animator} associated with the given panel ID.
     *
     * @param id The ID of the panel.
     * @return The {@link Animator} associated with the panel, or null if not found.
     */
    @Nullable
    @VisibleForTesting
    Animator getAnimator(@NonNull String id) {
        return mAnimatorMap.get(id);
    }

    /** Return if this Panel transaction contains any window change. */
    public boolean hasWindowChanges() {
        return mHasWindowChanges;
    }

    private void setHasWindowChanges(boolean hasWindowChanges) {
        mHasWindowChanges = hasWindowChanges;
    }

    /**
     * Merges two PanelTransactions into a new one.
     *
     * <p>If both transactions have transitions or animators for the same panel,
     * the second transaction's state/animator overrides the first one.
     *
     * <p>If both transactions have animation start/end callbacks, they are chained
     * to execute sequentially (t1 followed by t2).
     */
    @NonNull
    public static PanelTransaction merge(
            @NonNull PanelTransaction t1, @NonNull PanelTransaction t2) {
        PanelTransaction.Builder builder = new PanelTransaction.Builder();

        // 1. Merge Transitions
        for (Map.Entry<String, Transition> entry : t1.mTransactionMap.entrySet()) {
            String panelId = entry.getKey();
            if (!t2.hasStateForPanel(panelId)) {
                builder.addPanelTransaction(panelId, entry.getValue());
            }
        }
        for (Map.Entry<String, Transition> entry : t2.mTransactionMap.entrySet()) {
            builder.addPanelTransaction(entry.getKey(), entry.getValue());
        }

        // 2. Merge Animators
        for (Map.Entry<String, Animator> entry : t1.mAnimatorMap.entrySet()) {
            String panelId = entry.getKey();
            if (!t2.hasStateForPanel(panelId)) {
                builder.addAnimator(panelId, entry.getValue());
            }
        }
        for (Map.Entry<String, Animator> entry : t2.mAnimatorMap.entrySet()) {
            builder.addAnimator(entry.getKey(), entry.getValue());
        }

        // 3. Merge Locks
        for (String panelId : t1.mLockedPanelIdSet) {
            if (!t2.hasStateForPanel(panelId)) {
                builder.addLockedPanelId(panelId);
            }
        }
        for (String panelId : t2.mLockedPanelIdSet) {
            builder.addLockedPanelId(panelId);
        }

        List<Event> events = new ArrayList<>(t1.getTransactionEvents());
        events.addAll(t2.getTransactionEvents());
        builder.setTransactionEvents(events);

        builder.setHasWindowChanges(t1.hasWindowChanges() || t2.hasWindowChanges());

        Runnable start1 = t1.getAnimationStartCallbackRunnable();
        Runnable start2 = t2.getAnimationStartCallbackRunnable();
        if (start1 != null && start2 != null) {
            builder.setAnimationStartCallbackRunnable(() -> {
                start1.run();
                start2.run();
            });
        } else if (start1 != null) {
            builder.setAnimationStartCallbackRunnable(start1);
        } else if (start2 != null) {
            builder.setAnimationStartCallbackRunnable(start2);
        }

        Runnable end1 = t1.getAnimationEndCallbackRunnable();
        Runnable end2 = t2.getAnimationEndCallbackRunnable();
        if (end1 != null && end2 != null) {
            builder.setAnimationEndCallbackRunnable(() -> {
                end1.run();
                end2.run();
            });
        } else if (end1 != null) {
            builder.setAnimationEndCallbackRunnable(end1);
        } else if (end2 != null) {
            builder.setAnimationEndCallbackRunnable(end2);
        }

        PanelTransaction merged = builder.build();
        for (String panelId : t1.mMergeAnimationPanelIds) {
            if (!t2.hasStateForPanel(panelId)) {
                merged.addPanelIdToAnimationMerge(panelId);
            }
        }
        merged.mMergeAnimationPanelIds.addAll(t2.mMergeAnimationPanelIds);
        return merged;
    }

    private boolean hasStateForPanel(@NonNull String panelId) {
        return mTransactionMap.containsKey(panelId)
                || mAnimatorMap.containsKey(panelId)
                || mLockedPanelIdSet.contains(panelId);
    }

    /** Builder for {@link PanelTransaction}. */
    public static class Builder {
        private final HashMap<String, Transition> mTransactionMap;
        private final HashMap<String, Animator> mAnimatorMap;
        private Runnable mAnimationStartCallbackRunnable;
        private Runnable mAnimationEndCallbackRunnable;
        private boolean mHasWindowChanges = true;
        private Set<String> mLockedPanelIdSet;
        private List<Event> mTransactionEvents = new ArrayList<>();

        public Builder() {
            mTransactionMap = new HashMap<>();
            mAnimatorMap = new HashMap<>();
            mLockedPanelIdSet = new HashSet<>();
        }

        /**
         * Adds a {@link Transition} for the panel with the specified ID.
         *
         * @param id The ID of the panel.
         * @param transition The transition to apply to the panel.
         * @return The builder instance.
         */
        @NonNull
        public Builder addPanelTransaction(@NonNull String id, @NonNull Transition transition) {
            mTransactionMap.put(id, transition);
            return this;
        }

        /** Sets a flag indicating whether the object under construction has window changes. */
        @NonNull
        public Builder setHasWindowChanges(boolean hasWindowChanges) {
            mHasWindowChanges = hasWindowChanges;
            return this;
        }

        /**
         * Adds a {@link Animator} for the panel with the specified ID.
         *
         * @param id The ID of the panel.
         * @param animator The animator to apply to the panel.
         * @return The builder instance.
         */
        @NonNull
        public Builder addAnimator(@NonNull String id, @Nullable Animator animator) {
            mAnimatorMap.put(id, animator);
            return this;
        }

        /**
         * Adds a {@link Runnable} to be executed when the animations are starting for this
         * transaction.
         */
        @NonNull
        public Builder setAnimationStartCallbackRunnable(@NonNull Runnable runnable) {
            mAnimationStartCallbackRunnable = runnable;
            return this;
        }

        /**
         * Adds a {@link Runnable} to be executed when the animations have finished for this
         * transaction.
         */
        @NonNull
        public Builder setAnimationEndCallbackRunnable(@NonNull Runnable runnable) {
            mAnimationEndCallbackRunnable = runnable;
            return this;
        }

        /** Adds the ID of a panel that should remain unchanged during this transaction. */
        @NonNull
        public Builder addLockedPanelId(@NonNull String id) {
            mLockedPanelIdSet.add(id);
            return this;
        }

        /** Set's the events that were sent that led to the creation of this transaction. */
        @NonNull
        public Builder setTransactionEvents(@NonNull List<Event> events) {
            mTransactionEvents = events;
            return this;
        }

        /**
         * Builds the {@link PanelTransaction} object.
         *
         * @return The built {@link PanelTransaction} object.
         */
        @NonNull
        public PanelTransaction build() {
            PanelTransaction panelTransaction =
                    new PanelTransaction(
                            mTransactionMap, mAnimatorMap, mLockedPanelIdSet, mTransactionEvents);
            panelTransaction.setHasWindowChanges(mHasWindowChanges);
            if (mAnimationStartCallbackRunnable != null) {
                panelTransaction.setAnimationStartCallbackRunnable(mAnimationStartCallbackRunnable);
            }
            if (mAnimationEndCallbackRunnable != null) {
                panelTransaction.setAnimationEndCallbackRunnable(mAnimationEndCallbackRunnable);
            }
            return panelTransaction;
        }
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("[PanelTransaction:");

        if (!mTransactionMap.isEmpty()) {
            sb.append(" Transitions={");
            sb.append(" HasWindowChange= ").append(hasWindowChanges()).append(", ");
            boolean firstTransition = true;
            for (Map.Entry<String, Transition> entry : mTransactionMap.entrySet()) {
                if (!firstTransition) {
                    sb.append(", ");
                }
                sb.append(entry.getKey()).append("=").append(entry.getValue());
                firstTransition = false;
            }
            sb.append("}");
        }

        if (!mAnimatorMap.isEmpty()) {
            if (!mTransactionMap.isEmpty()) {
                sb.append(", ");
            }
            sb.append(" Animators={");
            boolean firstAnimator = true;
            for (Map.Entry<String, Animator> entry : mAnimatorMap.entrySet()) {
                if (!firstAnimator) {
                    sb.append(", ");
                }
                sb.append(entry.getKey()).append("=").append(entry.getValue());
                firstAnimator = false;
            }
            sb.append("}");
        }

        sb.append("]");
        return sb.toString();
    }
}
