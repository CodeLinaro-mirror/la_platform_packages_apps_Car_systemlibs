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

package com.android.car.scalableui.model;

import android.animation.Animator;
import android.util.Log;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.Interpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.android.car.scalableui.panel.AnimatablePanel;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Represents a transition between two {@link Variant}s in the Scalable UI system.
 *
 * <p>A Transition defines the animation that should be used to transition from one variant to
 * another in response to an event. It can optionally specify a specific "from" variant, a "to"
 * variant, an event trigger, and a custom animator.
 */
public class Transition {
    public static final long DEFAULT_DURATION = 300;
    private static final String TAG = Transition.class.getSimpleName();
    private static final boolean DEBUG = Log.isLoggable(TAG, Log.VERBOSE);

    @Nullable private final Variant mFromVariant;
    @NonNull private final Variant mToVariant;
    @NonNull private final List<Event> mEvents;
    @NonNull private final PanelPropertyExpression mEnableCondition;
    @Nullable private final Animator mAnimator;
    @NonNull private final Interpolator mInterpolator;
    private final long mDuration;
    private final long mDelay;

    /**
     * Constructor for Transition. Package-private; use the Builder.
     *
     * @param fromVariant The variant to transition from (can be null).
     * @param toVariant The variant to transition to.
     * @param events The events that trigger the transition.
     * @param animator A custom animator to use for the transition (can be null).
     * @param defaultDuration The default duration of the transition.
     * @param defaultInterpolator The default interpolator to use for the transition.
     */
    Transition(
            @Nullable Variant fromVariant,
            @NonNull Variant toVariant,
            @NonNull List<Event> events,
            @NonNull PanelPropertyExpression enableCondition,
            @Nullable Animator animator,
            long defaultDuration,
            long delay,
            @Nullable Interpolator defaultInterpolator) {
        mFromVariant = fromVariant;
        mToVariant = toVariant;
        mEnableCondition = enableCondition;
        mAnimator = animator;
        mEvents = events;
        mDelay = delay;
        mDuration = defaultDuration >= 0 ? defaultDuration : DEFAULT_DURATION;
        mInterpolator =
                defaultInterpolator != null
                        ? defaultInterpolator
                        : new AccelerateDecelerateInterpolator();
    }

    /**
     * Returns the "from" variant of the transition.
     *
     * @return The "from" variant, or null if not specified.
     */
    @Nullable
    public Variant getFromVariant() {
        return mFromVariant;
    }

    /**
     * Returns the "to" variant of the transition.
     *
     * @return The "to" variant.
     */
    @NonNull
    public Variant getToVariant() {
        return mToVariant;
    }

    /**
     * Returns the animator for the transition.
     *
     * <p>If a custom animator was provided, it is cloned and returned. Otherwise, a default
     * animator will be created to transition from "from" variant to "to" variant with the default
     * duration and interpolator.
     *
     * @param panel The panel to apply the animation to.
     * @param fromVariant The actual "from" variant of the transition.
     * @return The animator for the transition.
     */
    @Nullable
    public Animator getAnimator(@NonNull AnimatablePanel panel, @NonNull Variant fromVariant) {
        if (DEBUG) {
            Log.d(
                    TAG,
                    "panel="
                            + panel.getPanelId()
                            + "fromVariant="
                            + fromVariant
                            + ", toVariant"
                            + mToVariant);
        }
        if (Objects.equals(fromVariant.getId(), mToVariant.getId())) {
            return null;
        }

        if (mAnimator != null) {
            Animator animator = this.mAnimator.clone();
            animator.setTarget(panel);
            return animator;
        }
        return fromVariant.getAnimator(
                panel, mToVariant, mDuration, mDelay, mInterpolator);
    }

    /**
     * Returns the custom animator if configured.
     */
    @Nullable
    public Animator getCustomAnimator() {
        return mAnimator;
    }

    /**
     * Returns the list of events that trigger this transition.
     */
    @NonNull
    public List<Event> getEvents() {
        return mEvents;
    }

    /**
     * Returns true if the event triggers the transition.
     *
     * @return The event that is checked against the transition.
     */
    public boolean isTriggeredBy(Event event, @NonNull PanelPropertyProvider propertyProvider) {
        if (!mEnableCondition.evaluate(propertyProvider)) {
            return false;
        }

        for (Event e : mEvents) {
            if (event.isMatch(e)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns the enable condition expression gating this transition.
     *
     * @return The {@link PanelPropertyExpression} instance.
     */
    @NonNull
    public PanelPropertyExpression getEnableCondition() {
        return mEnableCondition;
    }

    /**
     * Returns the duration of the transition.
     *
     * @return The duration in milliseconds.
     */
    public long getDuration() {
        return mDuration;
    }

    /**
     * Returns the delay of the transition.
     *
     * @return The delay in milliseconds.
     */
    public long getDelay() {
        return mDelay;
    }

    /**
     * Returns the interpolator used for the transition.
     *
     * @return The {@link Interpolator} instance.
     */
    public Interpolator getInterpolator() {
        return mInterpolator;
    }

    @Override
    @NonNull
    public String toString() {
        return "Transition{"
                + "mFromVariant="
                + (mFromVariant != null ? mFromVariant : "null")
                + ", mToVariant="
                + (mToVariant != null ? mToVariant : "null")
                + ", mEvents="
                + mEvents
                + ", mAnimator="
                + mAnimator
                + ", mInterpolator="
                + mInterpolator
                + ", mDuration="
                + mDuration
                + ", mDelay="
                + mDelay
                + ", mEnableCondition="
                + mEnableCondition
                + '}';
    }

    /** Builder for {@link Transition} objects. */
    public static class Builder {
        @Nullable private Variant mFromVariant; // Now nullable
        @NonNull private Variant mToVariant;
        @NonNull private List<Event> mEvents;
        @NonNull private PanelPropertyExpression mEnableCondition = PanelPropertyExpression.EMPTY;
        @Nullable private Animator mAnimator;
        @Nullable private Interpolator mInterpolator;
        @Nullable private Long mDuration; // Use boxed type Long
        private long mDelay;

        public Builder(@Nullable Variant fromVariant, @NonNull Variant toVariant) {
            mFromVariant = fromVariant;
            mToVariant = toVariant;
            mEvents = new ArrayList<>();
        }

        /** Creates a builder with no variants set initially. */
        public Builder() {
            mEvents = new ArrayList<>();
        }

        /** Sets from variant */
        public Builder setFromVariant(@Nullable Variant fromVariant) {
            mFromVariant = fromVariant; // Accept null
            return this;
        }

        /** Sets to variant */
        public Builder setToVariant(@NonNull Variant toVariant) {
            mToVariant = toVariant;
            return this;
        }

        /** Adds to the list of events that can trigger this transition */
        public Builder addEvents(@NonNull List<Event> events) {
            mEvents.addAll(events);
            return this;
        }

        /** Adds an event that can trigger this transition */
        public Builder addEvent(@NonNull Event event) {
            mEvents.add(event);
            return this;
        }

        /** Sets enable condition expression */
        public Builder setEnableCondition(@NonNull PanelPropertyExpression enableCondition) {
            mEnableCondition = enableCondition;
            return this;
        }

        /** Sets animator */
        public Builder setAnimator(@Nullable Animator animator) {
            mAnimator = animator;
            return this;
        }

        /** Sets default duration */
        public Builder setDuration(long duration) {
            mDuration = duration;
            return this;
        }

        /** Sets delay */
        public Builder setDelay(long delay) {
            mDelay = delay;
            return this;
        }

        /** Sets default interpolator */
        public Builder setInterpolator(@Nullable Interpolator interpolator) {
            mInterpolator = interpolator;
            return this;
        }

        /** Returns the {@link Transition} instance */
        @NonNull
        public Transition build() {
            if (mToVariant == null) {
                throw new IllegalStateException("ToVariant must be set for a Transition.");
            }
            return new Transition(
                    mFromVariant,
                    mToVariant,
                    mEvents,
                    mEnableCondition,
                    mAnimator,
                    mDuration != null ? mDuration : DEFAULT_DURATION,
                    mDelay,
                    mInterpolator);
        }
    }
}
