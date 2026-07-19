/*
 * Copyright (C) 2024 The Android Open Source Project.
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

import static android.view.Display.DEFAULT_DISPLAY;

import android.animation.Animator;
import android.annotation.FlaggedApi;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import com.android.car.scalableui.Flags;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Represents the state of a panel in the Scalable UI system.
 *
 * <p>A PanelState defines the different variants (layouts) that a panel can have, as well as the
 * transitions between those variants. It also manages the current variant and any running
 * animations.
 */
public class PanelState implements Cloneable {
    private static final String TAG = PanelState.class.getSimpleName();

    public static final String DEFAULT_ROLE = "DEFAULT";
    private static final boolean DEBUG = Build.IS_DEBUGGABLE;

    private String mDefaultVariant;
    private int mDisplayId;
    private boolean mIsMainDisplayConfig = false;

    private final String mId;
    @Nullable
    private Role mRole;
    private final List<Variant> mVariants = new ArrayList<>();
    private final List<Transition> mTransitions = new ArrayList<>();
    @Nullable
    private Restart mRestart;
    @Nullable
    private TaskBehavior mTaskBehavior;

    @Nullable
    private Animator mRunningAnimator;
    @Nullable
    private Variant mCurrentVariant;
    @Nullable
    private PanelControllerMetadata mPanelControllerMetadata;
    @Nullable
    private UxRestrictionsState mUxRestrictions;
    @Nullable
    private String mPendingControllerId;
    @PanelType
    private int mType;

    private final Map<String, PanelProperty> mProperties = new LinkedHashMap<>();

    /**
     * Constructor for PanelState.
     *
     * @param id   The ID of the panel.
     * @param type The type of the panel.
     */
    public PanelState(@NonNull String id, @PanelType int type) {
        mId = id;
        mType = type;
        mDisplayId = DEFAULT_DISPLAY;
    }

    /** Constructor to copy a PanelState */
    public PanelState(@NonNull PanelState other) {
        mId = other.mId;
        mType = other.mType;
        mRole = other.mRole;
        mDisplayId = other.mDisplayId;
        mIsMainDisplayConfig = other.mIsMainDisplayConfig;
        mDefaultVariant = other.mDefaultVariant;
        mVariants.addAll(other.mVariants);
        mTransitions.addAll(other.mTransitions);
        mRunningAnimator = other.mRunningAnimator;
        mCurrentVariant = other.mCurrentVariant;
        mPendingControllerId = other.mPendingControllerId;
        mRestart = other.mRestart;
        mTaskBehavior = other.mTaskBehavior;
        for (Map.Entry<String, PanelProperty> entry : other.mProperties.entrySet()) {
            mProperties.put(entry.getKey(), new PanelProperty(entry.getValue()));
        }
        mPanelControllerMetadata = other.mPanelControllerMetadata;
        mUxRestrictions = other.mUxRestrictions;
    }

    /** Returns id */
    @NonNull
    public String getId() {
        return mId;
    }

    @PanelType
    public int getType() {
        return mType;
    }

    /** Adds variant */
    public void addVariant(@NonNull Variant variant) {
        mVariants.add(variant);
    }

    /** Removes variant with given id */
    public void removeVariant(@NonNull String idOrName) {
        mVariants.removeIf(variant -> variant != null
                && (variant.getId().equals(idOrName) || variant.getIdName().equals(idOrName)));
    }

    /** Adds transition */
    public void addTransition(@NonNull Transition transition) {
        mTransitions.add(transition);
    }

    /** Adds restart */
    public void addRestart(@NonNull Restart restart) {
        mRestart = restart;
    }

    /** Returns restart */
    @Nullable
    public Restart getRestart() {
        return mRestart;
    }

    /** Returns all variants registered to this panel */
    @NonNull
    public List<Variant> getVariants() {
        return mVariants;
    }

    /** Returns all transitions registered to this panel */
    @NonNull
    public List<Transition> getTransitions() {
        return mTransitions;
    }

    /** Add task behavior */
    public void addTaskBehavior(@NonNull TaskBehavior taskBehavior) {
        mTaskBehavior = taskBehavior;
    }

    /** Returns task behavior */
    @Nullable
    public TaskBehavior getTaskBehavior() {
        return mTaskBehavior;
    }

    /** Returns current variant */
    @Nullable
    public Variant getCurrentVariant() {
        if (mCurrentVariant == null) {
            // Ensure mVariants is not empty before accessing
            if (!mVariants.isEmpty()) {
                mCurrentVariant = mVariants.get(0);
            }
        }
        return mCurrentVariant;
    }

    /** Returns variant with the given id */
    @Nullable
    public Variant getVariant(@NonNull String idOrName) {
        for (Variant variant : mVariants) {
            if (variant.getId().equals(idOrName) || variant.getIdName().equals(idOrName)) {
                return variant;
            }
        }
        return null;
    }



    /** Sets variant with the given id */
    public void setVariant(@NonNull String id) {
        setVariant(id, null);
    }

    /**
     * Sets role.
     *
     * @throws IllegalStateException If the role is default but the panel type is not TASK.
     */
    public void setRole(@Nullable Role role) {
        if (role != null && role.isDefault() && mType != PanelType.TASK) {
            throw new IllegalStateException(
                    "Only TASK panels can have a default role, found type: " + mType);
        }
        mRole = role;
    }

    /** Resets to the default variant */
    public void resetVariant() {
        setVariant(mDefaultVariant);
    }

    /**
     * Sets variant
     *
     * @param idOrName The ID or name of the variant to set.
     * @param event    The event that triggered the variant change.
     */
    public void setVariant(@NonNull String idOrName, @Nullable Event event) {
        for (Variant variant : mVariants) {
            if (variant != null
                    && (variant.getId().equals(idOrName) || variant.getIdName().equals(idOrName))) {
                if (DEBUG) Log.d(TAG, "setVariant,  " + variant);
                mCurrentVariant = variant;
                if (event != null) {
                    mCurrentVariant.updateFromEvent(event);
                }
                return;
            }
        }
    }

    /** Returns the role */
    @Nullable
    public Role getRole() {
        return mRole;
    }

    /** Returns the UX restrictions configuration for this panel state. */
    @Nullable
    public UxRestrictionsState getUxRestrictions() {
        return mUxRestrictions;
    }

    /** Sets the UX restrictions configuration for this panel state. */
    public void setUxRestrictions(@Nullable UxRestrictionsState uxRestrictions) {
        mUxRestrictions = uxRestrictions;
    }

    /** Returns true if this panel is a default panel (has default role). */
    public boolean isDefault() {
        return mRole != null && mRole.isDefault();
    }

    /** Returns true if animating */
    public boolean isAnimating() {
        return mRunningAnimator != null && mRunningAnimator.isRunning();
    }

    /** Called on animation start */
    public void onAnimationStart(@NonNull Animator animator) {
        if (mRunningAnimator != null) {
            mRunningAnimator.pause();
            mRunningAnimator.removeAllListeners();
        }
        mRunningAnimator = animator;
    }

    /** Called on animation end */
    public void onAnimationEnd() {
        mRunningAnimator = null;
    }

    /** Cancels running animation if any and removes all listeners. */
    public void cancelAnimation() {
        if (mRunningAnimator != null) {
            mRunningAnimator.removeAllListeners();
            mRunningAnimator.cancel();
            mRunningAnimator = null;
        }
    }

    /** Returns transition for the given event */
    @Nullable
    public Transition getTransition(@Nullable Event event) {
        return getTransition(event, getCurrentVariant());
    }

    /** Returns transition for the given event and from variant values */
    @Nullable
    public Transition getTransition(@Nullable Event event, @Nullable Variant fromVariant) {
        return getTransition(event, fromVariant, (pId, propId) -> {
            if (pId.equals(getId())) {
                return isPropertyActive(propId);
            }
            return false;
        });
    }

    /** Returns transition for the given event, from variant, and property provider */
    @Nullable
    public Transition getTransition(
            @Nullable Event event,
            @Nullable Variant fromVariant,
            @NonNull PanelPropertyProvider propertyProvider) {
        if (event == null) {
            return null;
        }
        // If both onEvent and fromVariant matches
        String currentVariantId = (fromVariant != null) ? fromVariant.getId() : null;
        Transition result = getTransitionInternal(event, currentVariantId, propertyProvider);

        if (result != null) {
            return result;
        }
        // If only onEvent matches
        return getTransitionInternal(event, propertyProvider);
    }

    @Nullable
    private Transition getTransitionInternal(
            @NonNull Event event,
            @Nullable String fromVariant,
            @NonNull PanelPropertyProvider propertyProvider) {
        for (Transition transition : mTransitions) {
            if (transition.getFromVariant() != null
                    && transition.getFromVariant().getId().equals(fromVariant)
                    && transition.isTriggeredBy(event, propertyProvider)) {
                return transition;
            }
        }
        return null;
    }

    @Nullable
    private Transition getTransitionInternal(
            @NonNull Event event,
            @NonNull PanelPropertyProvider propertyProvider) {
        for (Transition transition : mTransitions) {
            if (transition.getFromVariant() == null
                    && transition.isTriggeredBy(event, propertyProvider)) {
                return transition;
            }
        }
        return null;
    }

    /**
     * Returns the ID of the display the panel is associated with.
     *
     * @return The display ID.
     */
    public int getDisplayId() {
        return mDisplayId;
    }

    /**
     * Returns whether this panel state is associated with the main display configuration.
     *
     * @return {@code true} if this is the main display configuration, {@code false} otherwise.
     */
    @FlaggedApi(Flags.FLAG_SCALABLE_UI_MAIN_DISPLAY_CONFIG)
    public boolean isMainDisplayConfig() {
        return mIsMainDisplayConfig;
    }

    void setDefaultVariant(@Nullable String defaultVariant) {
        mDefaultVariant = defaultVariant;
    }

    void setDisplayId(int displayId) {
        mDisplayId = displayId;
    }

    @FlaggedApi(Flags.FLAG_SCALABLE_UI_MAIN_DISPLAY_CONFIG)
    public void setMainDisplayConfig(boolean isMainDisplayConfig) {
        mIsMainDisplayConfig = isMainDisplayConfig;
    }

    void setVariants(@NonNull List<Variant> variants) {
        mVariants.clear();
        mVariants.addAll(variants);
    }

    void setTransitions(@NonNull List<Transition> transitions) {
        mTransitions.clear();
        mTransitions.addAll(transitions);
    }

    @Nullable
    public PanelControllerMetadata getPanelControllerMetadata() {
        return mPanelControllerMetadata;
    }

    @VisibleForTesting
    void setPanelControllerMetadata(
            @Nullable PanelControllerMetadata panelControllerMetadata) {
        mPanelControllerMetadata = panelControllerMetadata;
    }

    @Nullable
    public String getPendingControllerId() {
        return mPendingControllerId;
    }

    private void setPendingControllerId(@Nullable String pendingControllerId) {
        mPendingControllerId = pendingControllerId;
    }

    @Override
    @NonNull
    public String toString() {
        return "PanelState{"
                + "mId='"
                + mId
                + '\''
                + ", mType="
                + mType
                + ", mRole="
                + mRole
                + ", mDefaultVariant='"
                + mDefaultVariant
                + '\''
                + ", mDisplayId="
                + mDisplayId
                + ", mIsMainDisplayConfig="
                + mIsMainDisplayConfig
                + ", mVariants="
                + mVariants.stream()
                .map(Variant::toString)
                .collect(Collectors.joining(", ", "[", "]"))
                + ", mRunningAnimator="
                + mRunningAnimator
                + ", mCurrentVariant="
                + (mCurrentVariant != null ? mCurrentVariant.getId() : "null")
                + ", mUxRestrictions="
                + mUxRestrictions
                + ", mProperties="
                + mProperties
                + '}';
    }

    /**
     * Adds a stateful property to the panel state.
     * @param property The property to add.
     */
    public void addProperty(@NonNull PanelProperty property) {
        mProperties.put(property.getId(), property);
    }

    /**
     * Returns all properties defined on this panel as an unmodifiable collection.
     * @return An encapsulated, read-only collection of properties.
     */
    @NonNull
    public Collection<PanelProperty> getProperties() {
        return Collections.unmodifiableCollection(mProperties.values());
    }

    /**
     * Checks if a specific property is currently active (evaluates to true).
     * @param id The ID of the property.
     * @return True if the property is active, false otherwise.
     */
    public boolean isPropertyActive(@NonNull String id) {
        PanelProperty property = mProperties.get(id);
        return property != null && property.isActive();
    }

    /**
     * Resets all properties to their default values.
     */
    public void resetProperties() {
        for (PanelProperty property : mProperties.values()) {
            property.reset();
        }
    }

    /**
     * Updates properties based on the given event.
     * @param event The event to process.
     * @return A list of PanelPropertyEvents representing changed properties.
     */
    @NonNull
    public List<PanelPropertyEvent> updateProperty(@NonNull Event event) {
        return updateProperty(event, null, null);
    }

    /**
     * Updates properties based on the given event, propagating prior and new state providers.
     *
     * <p>This method evaluates whether a property must be updated by inspecting the evaluation
     * outcomes emitted by the oldProvider and the newProvider, decoupled from localized property
     * changes.
     *
     * @param event The event to process.
     * @param oldProvider Provider for prior property states.
     * @param newProvider Provider for post-update property states.
     * @return A list of PanelPropertyEvents representing changed properties.
     */
    @NonNull
    public List<PanelPropertyEvent> updateProperty(
            @NonNull Event event,
            @Nullable PanelPropertyProvider oldProvider,
            @Nullable PanelPropertyProvider newProvider) {
        List<PanelPropertyEvent> changes = new ArrayList<>();
        for (PanelProperty property : mProperties.values()) {
            PanelPropertyEvent changeEvent = property.handleEvent(
                    event, oldProvider, newProvider);
            if (changeEvent != null) {
                changes.add(changeEvent);
            }
        }
        return changes;
    }

    /** Shorter version of {@link #toString()} */
    @NonNull
    public String toShortString() {
        return "PanelState{"
                + "\n\tmId='"
                + mId
                + "'"
                + "\n\tmType='"
                + mType
                + "'"
                + "\n\tmDisplayId="
                + mDisplayId
                + "\n\tmIsMainDisplayConfig="
                + mIsMainDisplayConfig
                + "\n\tmRunningAnimator="
                + mRunningAnimator
                + "\n\tmCurrentVariant="
                + (mCurrentVariant == null
                ? "null"
                : mCurrentVariant.toString().replaceAll("\\R", "\n\t"))
                + "\n\tmPanelControllerMetadata="
                + mPanelControllerMetadata
                + "\n\tmPendingControllerId='"
                + mPendingControllerId
                + "'"
                + '}';
    }

    @Override
    public PanelState clone() {
        try {
            // shallow copy is sufficient, mVariants and mTransitions might remain the same.
            PanelState clone = (PanelState) super.clone();

            return clone;
        } catch (CloneNotSupportedException e) {
            throw new AssertionError();
        }
    }

    /**
     * Checks if this {@code PanelState} matches another, determining if it can be reused.
     *
     * <p>A panel is considered matching/reusable if:
     * <ul>
     *   <li>It has the same {@code displayId}.
     *   <li>It is a {@link PanelType#TASK} or {@link PanelType#DECOR} panel with a matching ID.
     *   <li>For default panels, they match if they have the same ID and display.
     *   <li>It does not transition between a default role and a non-default role.
     *   <li>For {@link PanelType#DECOR} panels, they match if the panel ID and display are the
     *       same, regardless of panel controller metadata.
     *   <li>For {@link PanelType#TASK} panels, they require matching role and controller
     *       configurations.
     *   <li>Other panel types (e.g. system bars, HUNs) do not match and return {@code false}.
     * </ul>
     *
     * @param newState The new {@code PanelState} to compare with.
     * @return {@code true} if the panel states match; {@code false} otherwise.
     */
    public boolean matches(@NonNull PanelState newState) {
        // If it's not a TaskPanel or DecorPanel, it cannot be reused.
        if (mType != PanelType.TASK && mType != PanelType.DECOR) {
            return false;
        }
        if (mType != newState.mType) {
            return false;
        }
        if (mDisplayId != newState.mDisplayId) {
            return false;
        }
        if (!Objects.equals(mId, newState.mId)) {
            return false;
        }
        // Default panels with the same id and display can always be reused.
        if (isDefault() && newState.isDefault()) {
            return true;
        }
        // A panel cannot be reused if it transitions between default and non-default roles.
        if (isDefault() != newState.isDefault()) {
            return false;
        }
        // Decor panels can be reused if the panel ID is the same, regardless of panel controller.
        if (mType == PanelType.DECOR) {
            return true;
        }
        return isSameRole(newState) && isSameController(newState);
    }

    /**
     * Checks if this {@code PanelState} has the same role configuration as {@code newState}.
     *
     * @param newState The new {@code PanelState} to compare role configuration with.
     * @return {@code true} if roles match; {@code false} otherwise.
     */
    public boolean isSameRole(@NonNull PanelState newState) {
        return Objects.equals(mRole, newState.mRole);
    }

    /**
     * Checks if this {@code PanelState} has the same controller configuration as {@code newState}.
     *
     * @param newState The new {@code PanelState} to compare controller configuration with.
     * @return {@code true} if controller configurations match; {@code false} otherwise.
     */
    public boolean isSameController(@NonNull PanelState newState) {
        PanelControllerMetadata oldMeta = mPanelControllerMetadata;
        PanelControllerMetadata newMeta = newState.mPanelControllerMetadata;
        if (oldMeta != null && newMeta != null) {
            return Objects.equals(oldMeta, newMeta);
        }
        if (oldMeta == null && newMeta == null) {
            return Objects.equals(mPendingControllerId, newState.mPendingControllerId);
        }
        return false;
    }

    private final List<PendingTransition> mPendingTransitions = new ArrayList<>();

    /**
     * Adds a transition to be resolved later.
     *
     * @param builder       The transition builder.
     * @param toVariantId   The ID of the variant to transition to.
     * @param fromVariantId The ID of the variant to transition from (optional).
     */
    public void addPendingTransition(
            @NonNull Transition.Builder builder,
            @NonNull String toVariantId,
            @Nullable String fromVariantId) {
        mPendingTransitions.add(new PendingTransition(builder, toVariantId, fromVariantId));
    }

    /**
     * Resolves all pending transitions by finding their target variants.
     *
     * @throws IllegalStateException If a target variant cannot be found.
     */
    public void resolvePendingTransitions() {
        for (PendingTransition pending : mPendingTransitions) {
            Transition.Builder builder = pending.mBuilder;
            Variant toVariant = getVariant(pending.mToVariantId);
            if (toVariant == null) {
                throw new IllegalStateException(
                        "Failed to resolve ToVariant: "
                                + pending.mToVariantId
                                + " for panel: "
                                + mId);
            }
            builder.setToVariant(toVariant);
            if (pending.mFromVariantId != null) {
                Variant fromVariant = getVariant(pending.mFromVariantId);
                if (fromVariant == null) {
                    throw new IllegalStateException(
                            "Failed to resolve FromVariant: "
                                    + pending.mFromVariantId
                                    + " for panel: "
                                    + mId);
                }
                builder.setFromVariant(fromVariant);
            }
            Transition transition = builder.build();
            mTransitions.add(transition);
        }
        mPendingTransitions.clear();
    }

    /**
     * Resolves the pending controller metadata for this panel using the provided controller map.
     *
     * <p>If a {@code mPendingControllerId} has been set (e.g., during XML parsing when the
     * controller was referenced by ID but not yet parsed), this method will look up the
     * corresponding {@link PanelContgsrollerMetadata} in the {@code controllerMap} and associate it
     * with this panel.
     *
     * @param controllerMap A map of controller IDs to their corresponding metadata.
     */
    public void resolvePendingMetadata(
            @NonNull Map<String, PanelControllerMetadata> controllerMap) {
        if (getPendingControllerId() != null) {
            setPanelControllerMetadata(controllerMap.get(getPendingControllerId()));
        }
    }

    private static class PendingTransition {
        final Transition.Builder mBuilder;
        final String mToVariantId;
        final String mFromVariantId;

        PendingTransition(Transition.Builder builder, String toVariantId, String fromVariantId) {
            mBuilder = builder;
            mToVariantId = toVariantId;
            mFromVariantId = fromVariantId;
        }
    }

    /** Builder for {@link PanelState} objects. */
    public static class Builder {
        private String mId;
        @PanelType
        private int mType;
        private Role mRole;
        private String mDefaultVariant;
        private Integer mDisplayId;
        private Boolean mIsMainDisplayConfig;
        private List<Variant> mVariants = new ArrayList<>();
        private List<Transition> mTransitions = new ArrayList<>();
        private PanelControllerMetadata mPanelControllerMetadata;
        private String mPendingControllerId;
        private UxRestrictionsState mUxRestrictions;

        public Builder(@NonNull String id, @PanelType int type) {
            mId = id;
            mType = type;
        }

        public String getId() {
            return mId;
        }

        /** Sets role */
        public Builder setRole(@Nullable Role role) {
            mRole = role;
            return this;
        }

        /** Sets default variant */
        public Builder setDefaultVariant(@Nullable String defaultVariant) {
            mDefaultVariant = defaultVariant;
            return this;
        }

        /** Sets display id */
        public Builder setDisplayId(int displayId) {
            mDisplayId = displayId;
            return this;
        }

        /** Sets whether this panel state is associated with the main display configuration. */
        @FlaggedApi(Flags.FLAG_SCALABLE_UI_MAIN_DISPLAY_CONFIG)
        public Builder setMainDisplayConfig(boolean isMainDisplayConfig) {
            mIsMainDisplayConfig = isMainDisplayConfig;
            return this;
        }

        /** Adds a variant */
        public Builder addVariant(@NonNull Variant variant) {
            mVariants.add(variant);
            return this;
        }

        /** Adds a transitions */
        public Builder addTransition(@NonNull Transition transition) {
            mTransitions.add(transition);
            return this;
        }

        /** Sets variants */
        public Builder setVariants(@NonNull List<Variant> variants) {
            mVariants = new ArrayList<>(variants); // Defensive copy
            return this;
        }

        /** Sets transitions */
        public Builder setTransitions(@NonNull List<Transition> transitions) {
            mTransitions = new ArrayList<>(transitions); // Defensive copy
            return this;
        }

        public void setPanelControllerMetadata(PanelControllerMetadata panelControllerMetaData) {
            mPanelControllerMetadata = panelControllerMetaData;
        }

        /** Sets the pending controller ID. */
        public Builder setPendingControllerId(String pendingControllerId) {
            mPendingControllerId = pendingControllerId;
            return this;
        }

        /** Sets UX restrictions */
        public Builder setUxRestrictions(@Nullable UxRestrictionsState uxRestrictions) {
            mUxRestrictions = uxRestrictions;
            return this;
        }

        /** Returns the {@link PanelState} instance */
        @NonNull
        public PanelState build() {
            if (mRole != null && mRole.isDefault() && mType != PanelType.TASK) {
                throw new IllegalStateException(
                        "Only TASK panels can have a default role, found type: " + mType);
            }
            PanelState panelState = new PanelState(mId, mType);
            if (mRole != null) {
                panelState.setRole(mRole);
            }
            panelState.setDefaultVariant(mDefaultVariant);
            if (mDisplayId != null) {
                panelState.setDisplayId(mDisplayId);
            }
            if (Flags.scalableUiMainDisplayConfig() && mIsMainDisplayConfig != null) {
                panelState.setMainDisplayConfig(mIsMainDisplayConfig);
            }
            panelState.setVariants(mVariants);
            panelState.setTransitions(mTransitions);
            panelState.setPanelControllerMetadata(mPanelControllerMetadata);
            panelState.setPendingControllerId(mPendingControllerId);
            panelState.setUxRestrictions(mUxRestrictions);
            return panelState;
        }
    }
}
