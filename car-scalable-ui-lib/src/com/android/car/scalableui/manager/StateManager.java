/*
 * Copyright (C) 2024 The Android Open Source Project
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

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.os.Build;
import android.util.ArraySet;
import android.util.Log;
import android.util.Pair;

import androidx.annotation.GuardedBy;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import com.android.car.scalableui.metrics.MetricsHelper;
import com.android.car.scalableui.model.Event;
import com.android.car.scalableui.model.GravityVariant;
import com.android.car.scalableui.model.KeyFrameVariant;
import com.android.car.scalableui.model.PanelPropertyEvent;
import com.android.car.scalableui.model.PanelPropertyProvider;
import com.android.car.scalableui.model.PanelState;
import com.android.car.scalableui.model.PanelTransaction;
import com.android.car.scalableui.model.Transition;
import com.android.car.scalableui.model.Variant;
import com.android.car.scalableui.panel.Panel;
import com.android.car.scalableui.panel.PanelPool;
import com.android.internal.jank.InteractionJankMonitor;

import java.io.PrintWriter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Manages the state of UI panels. This class is responsible for loading panel definitions,
 * handling events that trigger state transitions, and applying visual updates to panels
 * based on their current state.
 */
public class StateManager {
    private static final String TAG = StateManager.class.getSimpleName();
    private static final boolean DEBUG = Build.IS_DEBUGGABLE;

    private static final StateManager sInstance = new StateManager();

    // While the mPanelStates map is thread-safe, this lock enforces that a single transaction
    // write operation is complete before the next one is started to prevent mixing of independent
    // transitions. It is not required to hold this for retrievals.
    private static final Object mPanelStatesWriteLock = new Object();

    private final Map<String, PanelState> mPanelStates = new ConcurrentHashMap<>();
    private final Map<String, PanelState> mPanelStatesSnapshot = new ConcurrentHashMap<>();

    private static final int MAX_PROPERTY_CASCADES = 10;
    private static final PanelPropertyProvider PROPERTY_PROVIDER = (pId, propId) -> {
        PanelState ps = getInstance().mPanelStates.get(pId);
        return ps != null && ps.isPropertyActive(propId);
    };

    private static final MetricsHelper sMetricsHelper = new MetricsHelper(
            InteractionJankMonitor.getInstance(),
            MetricsHelper.MetricsCujMapping.getInstance(PanelPool.getInstance()));

    @GuardedBy("mObservers")
    private final ArraySet<PanelStateObserverData> mObservers = new ArraySet<>();

    private StateManager() {
    }

    /** Clear all panel states. */
    public static void clearStates() {
        synchronized (mPanelStatesWriteLock) {
            cancelAllAnimations();
            getInstance().getPanelStates().clear();
        }
    }

    /**
     * Cancels any running animations on all current panel states.
     */
    private static void cancelAllAnimations() {
        for (PanelState state : getInstance().getPanelStates().values()) {
            if (state != null) {
                state.cancelAnimation();
            }
        }
    }

    /**
     * Get shallow copy of the current PanelStates {@link StateManager#mPanelStates}
     *
     * @return Snapshot of the current Map of PanelState.
     *
     */
    private static Map<String, PanelState> getCurrentPanelStatesCopy() {
        return getInstance().getPanelStates().entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> new PanelState(entry.getValue())
                ));
    }

    /**
     * Returns the singleton instance of the StateManager.
     *
     * @return The singleton instance of the StateManager.
     */
    public static StateManager getInstance() {
        return sInstance;
    }

    /**
     * Adds a new panel state definition.
     */
    public static void addState(@NonNull PanelState panelState) {
        synchronized (mPanelStatesWriteLock) {
            PanelState oldPanelState =
                    getInstance().getPanelStates().put(panelState.getId(), panelState);
            if (oldPanelState != null) {
                oldPanelState.cancelAnimation();
                if (DEBUG) {
                    Log.w(TAG,
                            "Previous PanelState with id=" + panelState.getId() + " got replaced");
                }
            }
        }
        applyState(panelState);
        Panel panel =
                PanelPool.getInstance().getOrCreatePanel(panelState.getId(), panelState.getType());
        panel.init();
    }

    /** See {@link #handleEvents} */
    public static PanelTransaction handleEvent(@NonNull Event event) {
        return handleEvents(Collections.singletonList(event));
    }

    /** See {@link #handleEvents} */
    public static PanelTransaction handleEvent(@NonNull Event event, boolean force) {
        return handleEvents(Collections.singletonList(event), force);
    }

    /** See {@link #handleEvents} */
    public static PanelTransaction handleEvents(List<Event> events) {
        return handleEvents(events, /* force= */ false);
    }

    /** See {@link #handleEvents} */
    public static PanelTransaction handleEvents(List<Event> events, boolean force) {
        return handleEvents(events, force, null);
    }

    /**
     * Handles one or more events by triggering state transitions for panels with matching
     * transitions. This method iterates through all registered panel definitions, checks if any
     * transitions are defined for the given events in the order of which the events are supplied,
     * and applies the transition (including animations) if found.
     *
     * @param events The events to be handled.
     * @param force If the transition should apply even if the variants are considered the same
     * @param previousTransaction The previous transaction's toVariant that should be considered as
     *                            the starting point for this transition (because of mis-ordered
     *                            transition execution).
     */
    public static PanelTransaction handleEvents(List<Event> events, boolean force,
            @Nullable PanelTransaction previousTransaction) {
        logIfDebuggable(() -> "handleEvents " + events);
        PanelTransaction.Builder panelTransactionBuilder = new PanelTransaction.Builder();

        if (events.isEmpty()) {
            // This shouldn't happen - there should always be at least one event provided.
            Log.e(TAG, "No events provided");
            return panelTransactionBuilder.build();
        }
        HashSet<String> changedPanelIds = new HashSet<>();
        List<Event> appliedEvents = new ArrayList<>();
        List<Event> effectiveEvents = new ArrayList<>(events);
        synchronized (mPanelStatesWriteLock) {
            Map<String, PanelState> preEventPanelStates = getCurrentPanelStatesCopy();
            getInstance().mPanelStatesSnapshot.clear();
            getInstance().mPanelStatesSnapshot.putAll(preEventPanelStates);

            boolean didPropertiesChange = updateProperties(
                    preEventPanelStates, getInstance().getPanelStates(), events);
            logIfDebuggable(() -> "Did properties change? " + didPropertiesChange);
            if (didPropertiesChange) {
                Map<String, PanelState> postEventPanelStates = getInstance().getPanelStates();
                PanelPropertyEvent propertyEvent = new PanelPropertyEvent.Builder()
                        .setPropertyProviders(
                                (pId, propId) -> {
                                    PanelState ps = preEventPanelStates.get(pId);
                                    return ps != null && ps.isPropertyActive(propId);
                                },
                                (pId, propId) -> {
                                    PanelState ps = postEventPanelStates.get(pId);
                                    return ps != null && ps.isPropertyActive(propId);
                                }
                        ).build();
                logIfDebuggable(() -> "Adding property event: " + propertyEvent);
                effectiveEvents.add(propertyEvent);
            }

            panelTransactionBuilder.setTransactionEvents(effectiveEvents);

            for (PanelState panelState : getInstance().getPanelStates().values()) {
                if (panelState == null) {
                    Log.e(TAG, "panel state is null");
                    continue;
                }

                Variant fromVariant = panelState.getCurrentVariant();
                Transition prevTransition = null;
                if (previousTransaction != null) {
                    prevTransition = previousTransaction.getPanelTransactionState(
                            panelState.getId());
                    if (prevTransition != null) {
                        fromVariant = prevTransition.getToVariant();
                    }
                }

                Pair<Transition, Event> toApply = getTransitionForEvents(
                        panelState, effectiveEvents, prevTransition, PROPERTY_PROVIDER);
                if (toApply == null) {
                    logIfDebuggable(() -> "No transition for " + panelState.getId());
                    panelTransactionBuilder.addLockedPanelId(panelState.getId());
                    continue;
                }
                Transition transition = toApply.first;
                Event appliedEvent = toApply.second;

                Panel panel = PanelPool.getInstance()
                        .getOrCreatePanel(panelState.getId(), panelState.getType());

                Variant toVariant = transition.getToVariant();

                if (fromVariant == null) {
                    logIfDebuggable(() -> "fromVariant is null for " + panel.getPanelId());
                    panelTransactionBuilder.addLockedPanelId(panelState.getId());
                    continue;
                } else if (toVariant == null) {
                    // This should never happen, but observe if there is a bad config, add the
                    // check for now and enforce in Transition later.
                    Log.e(TAG, "toVariant is null for " + panel.getPanelId() + ", transition="
                            + toVariant);
                    panelTransactionBuilder.addLockedPanelId(panelState.getId());
                    continue;
                } else if (!force && Objects.equals(fromVariant, toVariant)
                        && !(toVariant instanceof KeyFrameVariant)) {
                    // Fraction in KeyFrameVariant is not updated at this point, cannot use for
                    // comparison.
                    logIfDebuggable(
                            () -> "FromVariant is the same as toVariant, " + panelState.getId());
                    panelTransactionBuilder.addLockedPanelId(panelState.getId());
                    continue;
                }

                Animator animator = transition.getAnimator(panel, fromVariant);
                if (animator != null) {
                    // Update the internal state to the new variant and show the transition
                    // animation
                    panelState.onAnimationStart(animator);
                    animator.removeAllListeners();
                    panelState.setVariant(toVariant.getId(), appliedEvent);
                    animator.addListener(new AnimatorListenerAdapter() {
                        @Override
                        public void onAnimationEnd(Animator animation) {
                            super.onAnimationEnd(animation);
                            panelState.onAnimationEnd();
                            applyState(panelState);
                        }
                    });
                    logIfDebuggable(() -> "add animator for " + panelState.getId());
                    panelTransactionBuilder.addAnimator(panelState.getId(), animator);
                    changedPanelIds.add(panelState.getId());
                } else if (!panelState.isAnimating()) {
                    // Force apply the new state if there is no on going animation.
                    logIfDebuggable(() -> "No animator for " + panelState.getId());
                    panelState.setVariant(toVariant.getId(), appliedEvent);
                    applyState(panelState);
                    // Instantly apply both the before and after panel state change runnables for
                    // this particular panelId.
                    Map<String, PanelState> panelStatesCopy = getInstance().createPanelStateCopy();
                    getInstance().getBeforePanelStateChangeRunnable(Set.of(panelState.getId()),
                            panelStatesCopy).run();
                    getInstance().getAfterPanelStateChangeRunnable(Set.of(panelState.getId()),
                            panelStatesCopy).run();
                }
                logIfDebuggable(() ->
                        "add transition for " + panelState.getId() + " for event " + appliedEvent);
                if (toVariant instanceof KeyFrameVariant) {
                    panelTransactionBuilder.setHasWindowChanges(false);
                }
                panelTransactionBuilder.addPanelTransaction(panelState.getId(), transition);
                appliedEvents.add(appliedEvent);
            }
        }
        if (!changedPanelIds.isEmpty()) {
            // Store copy of existing panel state in case it changes prior to callback
            Map<String, PanelState> panelStatesCopy = getInstance().createPanelStateCopy();
            panelTransactionBuilder.setAnimationStartCallbackRunnable(
                    getInstance().getBeforePanelStateChangeRunnable(changedPanelIds,
                            panelStatesCopy));
            panelTransactionBuilder.setAnimationEndCallbackRunnable(
                    getInstance().getAfterPanelStateChangeRunnable(changedPanelIds,
                            panelStatesCopy));
        }
        PanelTransaction panelTransaction = panelTransactionBuilder.build();
        if (sMetricsHelper != null && !appliedEvents.isEmpty()) {
            sMetricsHelper.recordJankCuj(appliedEvents, panelTransaction.getAnimators(),
                    getInstance().mPanelStatesSnapshot, getInstance().getPanelStates());
        }
        return panelTransaction;
    }

    /**
     * Given a particular PanelState and a list of events to be applied (in order), return a
     * pairing of the Transition to be applied and the Event that is causing it to be applied or
     * return null if no Event is applying a Transition.
     */
    @Nullable
    private static Pair<Transition, Event> getTransitionForEvents(
            @NonNull PanelState state,
            @NonNull List<Event> events,
            @Nullable Transition prevTransition,
            @NonNull PanelPropertyProvider propertyProvider) {
        Transition transition = prevTransition;
        Event appliedEvent = null;
        for (Event event : events) {
            Transition newTransition;
            if (transition != null) {
                newTransition = state.getTransition(
                        event, transition.getToVariant(), propertyProvider);
            } else {
                newTransition = state.getTransition(
                        event, state.getCurrentVariant(), propertyProvider);
            }
            if (newTransition != null) {
                transition = newTransition;
                appliedEvent = event;
            }
        }
        if (transition == null || transition == prevTransition || appliedEvent == null) {
            return null;
        }
        return Pair.create(transition, appliedEvent);
    }

    /**
     * Applies the current state of a panel to the UI. This method updates the panel's
     * visual properties (bounds, visibility, alpha, layer) based on its current variant.
     *
     * @param panelState The panel data containing the current state information.
     */
    public static void applyState(@NonNull PanelState panelState) {
        Variant variant = panelState.getCurrentVariant();
        if (variant == null) {
            throw new IllegalStateException("PanelState has no current variant" + panelState);
        }
        String panelId = panelState.getId();
        Panel panel = PanelPool.getInstance().getOrCreatePanel(panelId, panelState.getType());
        panel.setRole(panelState.getRole());
        panel.setUxRestrictions(panelState.getUxRestrictions());
        panel.setBounds(variant.getBounds());
        panel.setVisibility(variant.isVisible());
        panel.setAlpha(variant.getAlpha());
        panel.setLayer(variant.getLayer());
        panel.setCanFocusOnTransition(variant.canFocusOnTransition());
        panel.setDisplayId(panelState.getDisplayId());
        panel.setInsets(variant.getInsets());
        panel.setScale(variant.getScale());
        panel.setCornerRadius(variant.getCornerRadius());
        if (variant instanceof GravityVariant) {
            panel.setGravity(((GravityVariant) variant).getGravity());
        }
        // KeyFrameVariant might not have safe bounds.
        if (!(variant instanceof KeyFrameVariant)) {
            panel.setSafeBounds(variant.getSafeBounds());
            panel.setTaskToolbarBounds(variant.getTaskToolbarBounds());
        }
        panel.setPanelControllerMetadata(panelState.getPanelControllerMetadata());
    }

    /**
     * Resets all the panels to their current state.
     */
    public static void handlePanelReset() {
        PanelPool.getInstance().forEach(Panel::reset);
    }

    /**
     * Reloads the {@link PanelState}.
     *
     * <p>This method evaluates each new panel state against existing ones. Reusable panels
     * (matching ID, type, and controller) are updated in-place, preserving the variant matching
     * the old panel state (or resetting to default variant if unavailable). Panels no longer
     * present in the new configuration are destroyed and removed. New or non-reusable panels
     * are created or recreated.
     *
     * @param newPanelStates The new map of panel states to load.
     */
    public static void reloadPanelState(@NonNull Map<String, PanelState> newPanelStates) {
        synchronized (mPanelStatesWriteLock) {
            cancelAllAnimations();
            Map<String, PanelState> currentStates = getInstance().getPanelStates();

            // 1. Delete panels that no longer exist in newPanelStates
            currentStates.keySet().removeIf(oldId -> {
                if (!newPanelStates.containsKey(oldId)) {
                    logIfDebuggable(() -> "Remove panel state and destroy panel " + oldId);
                    PanelPool.getInstance().removePanel(oldId);
                    return true;
                }
                return false;
            });

            // 2. Process newPanelStates: update reusable panels, or recreate/add new panels
            newPanelStates.forEach((id, newPanelState) -> {
                PanelState oldPanelState = currentStates.get(id);
                // TODO(b/546217897): If the task panel can be reused, audit its top tasks
                // to see if they should be routed to other panels (e.g. appgrid is in
                // default panel in smallland but in appgrid panel in largeport). This should
                // be done in handlePanelReset with task reparent.
                if (oldPanelState != null && oldPanelState.matches(newPanelState)) {
                    logIfDebuggable(() -> "Update reusable panel state for " + id);
                    Variant oldVariant = oldPanelState.getCurrentVariant();
                    if (oldVariant != null) {
                        Variant targetVariant = newPanelState.getVariant(oldVariant.getIdName());
                        if (targetVariant != null) {
                            newPanelState.setVariant(targetVariant.getId());
                        } else {
                            newPanelState.resetVariant();
                        }
                    }
                    currentStates.put(id, newPanelState);
                    applyState(newPanelState);
                } else {
                    logIfDebuggable(() -> "Create new panel for " + id);
                    if (oldPanelState != null) {
                        PanelPool.getInstance().removePanel(id);
                    }
                    addState(newPanelState);
                }
            });

            // Reset visual properties for panels
            handlePanelReset();
        }
    }

    /**
     * Retrieves a {@link PanelState} with the given id, or null if none is found.
     */
    @Nullable
    public static PanelState getPanelState(String id) {
        return getInstance().getPanelStates().getOrDefault(id, null);
    }

    /**
     * Dump all the current PanelStates to the output stream.
     */
    public static void dumpPanelStates(PrintWriter pw) {
        for (PanelState panelState : getInstance().getPanelStates().values()) {
            pw.println(panelState.toShortString());
        }
    }

    @VisibleForTesting
    Map<String, PanelState> getPanelStates() {
        return mPanelStates;
    }

    private static void logIfDebuggable(Supplier<String> msg) {
        if (DEBUG) {
            Log.d(TAG, msg.get());
        }
    }

    /**
     * Add an observer to the panel state
     *
     * @param observer the observer
     * @param panelIds the panel ids to observe
     */
    public void addPanelStateObserver(PanelStateObserver observer, String... panelIds) {
        synchronized (mObservers) {
            removePanelStateObserver(observer);
            mObservers.add(new PanelStateObserverData(observer, panelIds));
        }
    }

    /**
     * Remove a panel state observer
     */
    public void removePanelStateObserver(PanelStateObserver observer) {
        synchronized (mObservers) {
            mObservers.removeIf(element -> element.mObserver == observer);
        }
    }

    private Runnable getBeforePanelStateChangeRunnable(Set<String> changedPanelIds,
            Map<String, PanelState> panelStates) {
        return () -> notifyPanelStateChange(changedPanelIds, panelStates, /* before= */ true);
    }

    private Runnable getAfterPanelStateChangeRunnable(Set<String> changedPanelIds,
            Map<String, PanelState> panelStates) {
        return () -> notifyPanelStateChange(changedPanelIds, panelStates, /* before= */ false);
    }

    private void notifyPanelStateChange(Set<String> changedPanelIds,
            Map<String, PanelState> panelStates, boolean before) {
        try (ExecutorService executorService = Executors.newSingleThreadExecutor()) {
            executorService.execute(() -> {
                synchronized (mObservers) {
                    for (PanelStateObserverData data : mObservers) {
                        if (data.observesPanel(changedPanelIds)) {
                            if (before) {
                                data.mObserver.onBeforePanelStateChanged(changedPanelIds,
                                        panelStates);
                            } else {
                                data.mObserver.onPanelStateChanged(changedPanelIds,
                                        panelStates);
                            }
                        }
                    }
                }
            });
        }
    }

    private Map<String, PanelState> createPanelStateCopy() {
        Map<String, PanelState> panelStatesCopy = new HashMap<>();
        mPanelStates.forEach((key, value) -> {
            panelStatesCopy.put(key, new PanelState(value));
        });
        return panelStatesCopy;
    }

    @VisibleForTesting
    void clearPanelStateObservers() {
        synchronized (mObservers) {
            mObservers.clear();
        }
    }

    public interface PanelStateObserver {
        /**
         * Notify of a panel state change that has just started
         *
         * @param changedPanelIds the panelIds that are changing
         * @param toPanelStates   the panel states from after the change
         */
        void onBeforePanelStateChanged(@NonNull Set<String> changedPanelIds,
                @NonNull Map<String, PanelState> toPanelStates);

        /**
         * Notify of a panel state change that has finished
         *
         * @param changedPanelIds the panelIds that have changed
         * @param toPanelStates   the panel states from after the change
         */
        void onPanelStateChanged(@NonNull Set<String> changedPanelIds,
                @NonNull Map<String, PanelState> toPanelStates);
    }

    private static class PanelStateObserverData {
        final PanelStateObserver mObserver;
        final ArraySet<String> mPanelIds = new ArraySet<>();

        PanelStateObserverData(PanelStateObserver observer, String... panelIds) {
            mObserver = observer;
            mPanelIds.addAll(Arrays.asList(panelIds));
        }

        boolean observesPanel(Set<String> changedPanelIds) {
            if (mPanelIds.isEmpty()) {
                return true;
            }
            if (changedPanelIds.isEmpty()) {
                return false;
            }
            return !Collections.disjoint(mPanelIds, changedPanelIds);
        }
    }

    /**
     * Updates all property definitions across the given panel states against the given events,
     * cascading property change events up to a safe limit.
     */
    private static boolean updateProperties(
            @NonNull Map<String, PanelState> preEventPanelStates,
            @NonNull Map<String, PanelState> panelStates,
            @NonNull List<Event> initialEvents) {
        Deque<Event> eventsStack = new ArrayDeque<>(initialEvents);
        int iterations = 0;
        boolean anyPropertyChanged = false;

        PanelPropertyProvider oldProvider = (pId, propId) -> {
            PanelState ps = preEventPanelStates.get(pId);
            return ps != null && ps.isPropertyActive(propId);
        };
        PanelPropertyProvider newProvider = (pId, propId) -> {
            PanelState ps = panelStates.get(pId);
            return ps != null && ps.isPropertyActive(propId);
        };

        while (!eventsStack.isEmpty() && iterations < MAX_PROPERTY_CASCADES * panelStates.size()) {
            Event e = eventsStack.pop();
            for (PanelState panel : panelStates.values()) {
                for (PanelPropertyEvent pe : panel.updateProperty(e, oldProvider, newProvider)) {
                    eventsStack.push(pe);
                    anyPropertyChanged = true;
                }
            }
            iterations++;
        }
        return anyPropertyChanged;
    }
}
