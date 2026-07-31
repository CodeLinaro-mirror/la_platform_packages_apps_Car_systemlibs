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

import static com.android.car.scalableui.api.model.PanelSpecKt.toImmutable;

import android.animation.Animator;
import android.animation.FloatEvaluator;
import android.animation.IntEvaluator;
import android.animation.RectEvaluator;
import android.animation.ValueAnimator;
import android.graphics.Insets;
import android.graphics.Rect;
import android.os.Build;
import android.util.Log;
import android.view.Gravity;
import android.view.animation.Interpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.android.car.scalableui.api.model.PanelSpec;
import com.android.car.scalableui.loader.xml.parser.BoundsParser;
import com.android.car.scalableui.panel.AnimatablePanel;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Represents a specific visual state or variant of a {@code Panel}.
 *
 * <p>This class defines the visual properties of a {@code Panel}, such as its bounds, visibility,
 * layer, and alpha. It also provides methods for creating animations to transition between
 * different variants.
 */
public class Variant {
    private static final String TAG = Variant.class.getSimpleName();
    private static final boolean DEBUG = Build.IS_DEBUGGABLE;

    private final FloatEvaluator mFloatEvaluator = new FloatEvaluator();
    private final RectEvaluator mRectEvaluator = new RectEvaluator();
    private final IntEvaluator mIntEvaluator = new IntEvaluator();

    @NonNull protected String mId;

    public String mIdName;
    private float mAlpha;
    private boolean mIsVisible;
    private int mLayer;
    private boolean mCanFocusOnTransition;
    private Corner mCornerRadius;
    @NonNull private Rect mBounds;
    @NonNull private Rect mSafeBounds;
    @NonNull private Insets mInsets;
    @NonNull private final Map<String, Decor> mDecors;
    @NonNull private Rect mTaskToolbarBounds;
    @NonNull private Scale mScale;

    /**
     * Constructs a Variant object with the specified ID. This constructor is package-private and is
     * intended to be used by the VariantBuilder.
     *
     * @param id The ID of the variant.
     * @param idName The name of res ID of this variant.
     */
    Variant(@NonNull String id, String idName) {
        this.mId = id;
        this.mIdName = idName;

        mBounds = new Rect();
        mSafeBounds = new Rect();
        mTaskToolbarBounds = new Rect();
        mIsVisible = Visibility.DEFAULT_VISIBILITY;
        mLayer = Layer.DEFAULT_LAYER;
        mCanFocusOnTransition = Focus.DEFAULT_FOCUS_ON_TRANSITION;
        mAlpha = Alpha.DEFAULT_ALPHA;
        mCornerRadius = Corner.DEFAULT_CORNER;
        mInsets = Insets.NONE;
        mScale = Scale.DEFAULT_SCALE;
        mDecors = new HashMap<>();
    }

    /**
     * Constructs a Variant object with the specified ID and base variant. Package private
     * constructor, designed to be invoked by the builder.
     *
     * <p>If a base variant is provided, the new variant inherits its visual properties.
     *
     * @param id The ID of the variant.
     * @param base The optional base variant to inherit properties from.
     */
    Variant(@NonNull String id, @NonNull Variant base, String idName) {
        this(id, idName);
        mBounds = new Rect(base.getBounds());
        mSafeBounds = new Rect(base.getSafeBounds());
        mIsVisible = base.isVisible();
        mLayer = base.getLayer();
        mCanFocusOnTransition = base.canFocusOnTransition();
        mAlpha = base.getAlpha();
        mCornerRadius = base.getCornerRadius();
        mInsets = base.getInsets();
        mScale = base.getScale();
        mDecors.putAll(base.getDecors());
    }

    /**
     * Returns the ID of the variant.
     *
     * @return The ID of the variant.
     */
    @NonNull
    public String getId() {
        return mId;
    }

    /** Returns the res ID name of the variant. */
    @NonNull
    public String getIdName() {
        return mIdName;
    }

    /**
     * Creates an animator to transition from the current state of a panel to this variant.
     *
     * @param panel The panel to animate.
     * @param toVariant The target variant to animate to.
     * @param duration The duration of the animation.
     * @param interpolator The interpolator to use for the animation.
     * @return An animator that animates the panel's properties to the target variant.
     */
    @Nullable
    public Animator getAnimator(
            @NonNull AnimatablePanel panel,
            @NonNull Variant toVariant,
            long duration,
            long delay,
            @Nullable Interpolator interpolator) {
        if (toVariant instanceof KeyFrameVariant) {
            return null;
        } else {
            float fromAlpha = panel.getAlpha();
            float toAlpha = toVariant.getAlpha();
            Corner fromCornerRadius = panel.getCornerRadius();
            Corner toCornerRadius = toVariant.getCornerRadius() != null
                    ? toVariant.getCornerRadius() : Corner.DEFAULT_CORNER;
            Rect fromBounds = new Rect(panel.getBounds());
            Rect toBounds = new Rect(toVariant.getBounds());
            boolean isVisible = panel.isVisible() || toVariant.isVisible();
            int layer = toVariant.getLayer();
            boolean canFocusOnTransition = toVariant.canFocusOnTransition();
            Rect fromInsets = panel.getInsets().toRect();
            Rect toInsets = toVariant.getInsets().toRect();
            Scale fromScale = panel.getScale();
            Scale toScale = toVariant.getScale();
            Rect fromTaskToolbarBounds = new Rect(panel.getTaskToolbarBounds());
            Rect toTaskToolbarBounds = new Rect(toVariant.getTaskToolbarBounds());
            ValueAnimator valueAnimator = ValueAnimator.ofFloat(0, 1);
            valueAnimator.setDuration(duration);
            valueAnimator.setStartDelay(delay);
            valueAnimator.setInterpolator(interpolator);
            Corner.Builder builder = new Corner.Builder();
            valueAnimator.addUpdateListener(
                    animator -> {
                        panel.setVisibility(isVisible);
                        panel.setLayer(layer);
                        panel.setCanFocusOnTransition(canFocusOnTransition);
                        float fraction = animator.getAnimatedFraction();
                        Rect bounds = mRectEvaluator.evaluate(fraction, fromBounds, toBounds);
                        panel.setBounds(bounds);
                        float alpha = mFloatEvaluator.evaluate(fraction, fromAlpha, toAlpha);
                        panel.setAlpha(alpha);
                        builder.setTopLeftRadius(
                                mIntEvaluator.evaluate(
                                        fraction,
                                        fromCornerRadius.getTopLeftRadius(),
                                        toCornerRadius.getTopLeftRadius()));
                        builder.setTopRightRadius(
                                mIntEvaluator.evaluate(
                                        fraction,
                                        fromCornerRadius.getTopRightRadius(),
                                        toCornerRadius.getTopRightRadius()));
                        builder.setBottomLeftRadius(
                                mIntEvaluator.evaluate(
                                        fraction,
                                        fromCornerRadius.getBottomLeftRadius(),
                                        toCornerRadius.getBottomLeftRadius()));
                        builder.setBottomRightRadius(
                                mIntEvaluator.evaluate(
                                        fraction,
                                        fromCornerRadius.getBottomRightRadius(),
                                        toCornerRadius.getBottomRightRadius()));
                        panel.setCornerRadius(builder.build());
                        Rect insets = mRectEvaluator.evaluate(fraction, fromInsets, toInsets);
                        panel.setInsets(Insets.of(insets));
                        float sx = mFloatEvaluator.evaluate(
                                fraction, fromScale.getX(), toScale.getX());
                        float sy = mFloatEvaluator.evaluate(
                                fraction, fromScale.getY(), toScale.getY());
                        panel.setScale(new Scale(sx, sy));
                        Rect taskToolbarBounds =
                                mRectEvaluator.evaluate(
                                        fraction, fromTaskToolbarBounds, toTaskToolbarBounds);
                        panel.setTaskToolbarBounds(taskToolbarBounds);
                        if (DEBUG) {
                            Log.d(TAG, "Panel updated: " + panel);
                        }
                    });
            return valueAnimator;
        }
    }

    /**
     * Converts the Variant properties to an immutable {@link PanelSpec}.
     */
    @NonNull
    public PanelSpec toPanelSpec(
            @NonNull String panelId,
            int displayId,
            @Nullable Role role,
            @Nullable Restart restart,
            @Nullable TaskBehavior taskBehavior,
            @Nullable PanelControllerMetadata panelControllerMetadata,
            @Nullable String txName) {
        int gravity = Gravity.NO_GRAVITY;
        if (this instanceof GravityVariant) {
            gravity = ((GravityVariant) this).getGravity();
        }
        return new PanelSpec(
                panelId,
                displayId,
                this.isVisible(),
                this.isVisible(),
                this.getAlpha(),
                this.getLayer(),
                toImmutable(this.getBounds()),
                toImmutable(this.getSafeBounds()),
                this.getInsets(),
                this.getCornerRadius() != null ? this.getCornerRadius() : Corner.DEFAULT_CORNER,
                this.getScale(),
                gravity,
                toImmutable(this.getTaskToolbarBounds()),
                this.canFocusOnTransition(),
                this.getDecors(),
                role,
                panelControllerMetadata,
                taskBehavior,
                restart,
                txName
        );
    }

    /**
     * Interpolates between this variant and the target variant at the given fraction.
     * Returns a new {@link PanelSpec} representing the intermediate state.
     */
    @NonNull
    public PanelSpec interpolateTo(
            @NonNull String panelId,
            @NonNull Variant toVariant,
            float fraction,
            int displayId,
            @Nullable Role role,
            @Nullable Restart restart,
            @Nullable TaskBehavior taskBehavior,
            @Nullable PanelControllerMetadata panelControllerMetadata,
            @Nullable String txName) {
        if (toVariant instanceof KeyFrameVariant) {
            return fraction >= 1.0f
                    ? toVariant.toPanelSpec(
                            panelId, displayId, role, restart, taskBehavior,
                            panelControllerMetadata, txName)
                    : this.toPanelSpec(
                            panelId, displayId, role, restart, taskBehavior,
                            panelControllerMetadata, txName);
        }

        float fromAlpha = this.getAlpha();
        float toAlpha = toVariant.getAlpha();
        Corner fromCornerRadius =
                this.getCornerRadius() != null ? this.getCornerRadius() : Corner.DEFAULT_CORNER;
        Corner toCornerRadius =
                toVariant.getCornerRadius() != null
                        ? toVariant.getCornerRadius()
                        : Corner.DEFAULT_CORNER;
        Rect fromBounds = this.getBounds();
        Rect toBounds = toVariant.getBounds();
        boolean isVisible = this.isVisible() || toVariant.isVisible();
        int layer = toVariant.getLayer();
        boolean canFocusOnTransition = toVariant.canFocusOnTransition();
        Rect fromInsets = this.getInsets().toRect();
        Rect toInsets = toVariant.getInsets().toRect();
        Scale fromScale = this.getScale();
        Scale toScale = toVariant.getScale();
        Rect fromTaskToolbarBounds = this.getTaskToolbarBounds();
        Rect toTaskToolbarBounds = toVariant.getTaskToolbarBounds();

        Rect bounds = mRectEvaluator.evaluate(fraction, fromBounds, toBounds);
        float alpha = mFloatEvaluator.evaluate(fraction, fromAlpha, toAlpha);

        Corner.Builder cornerBuilder = new Corner.Builder();
        cornerBuilder.setTopLeftRadius(
                mIntEvaluator.evaluate(
                        fraction,
                        fromCornerRadius.getTopLeftRadius(),
                        toCornerRadius.getTopLeftRadius()));
        cornerBuilder.setTopRightRadius(
                mIntEvaluator.evaluate(
                        fraction,
                        fromCornerRadius.getTopRightRadius(),
                        toCornerRadius.getTopRightRadius()));
        cornerBuilder.setBottomLeftRadius(
                mIntEvaluator.evaluate(
                        fraction,
                        fromCornerRadius.getBottomLeftRadius(),
                        toCornerRadius.getBottomLeftRadius()));
        cornerBuilder.setBottomRightRadius(
                mIntEvaluator.evaluate(
                        fraction,
                        fromCornerRadius.getBottomRightRadius(),
                        toCornerRadius.getBottomRightRadius()));

        Rect insetsRect = mRectEvaluator.evaluate(fraction, fromInsets, toInsets);
        float sx = mFloatEvaluator.evaluate(fraction, fromScale.getX(), toScale.getX());
        float sy = mFloatEvaluator.evaluate(fraction, fromScale.getY(), toScale.getY());
        Rect taskToolbarBounds =
                mRectEvaluator.evaluate(fraction, fromTaskToolbarBounds, toTaskToolbarBounds);

        int gravity = Gravity.NO_GRAVITY;
        if (toVariant instanceof GravityVariant) {
            gravity = ((GravityVariant) toVariant).getGravity();
        } else if (this instanceof GravityVariant) {
            gravity = fraction >= 1.0f ? Gravity.NO_GRAVITY : ((GravityVariant) this).getGravity();
        }

        return new PanelSpec(
                panelId,
                displayId,
                fraction >= 1.0f ? toVariant.isVisible() : isVisible,
                toVariant.isVisible(),
                alpha,
                layer,
                toImmutable(bounds),
                toImmutable(mRectEvaluator.evaluate(fraction, this.getSafeBounds(),
                        toVariant.getSafeBounds())),
                Insets.of(insetsRect),
                cornerBuilder.build(),
                new Scale(sx, sy),
                gravity,
                toImmutable(taskToolbarBounds),
                canFocusOnTransition,
                toVariant.getDecors(),
                role,
                panelControllerMetadata,
                taskBehavior,
                restart,
                txName
        );
    }

    /**
     * Returns whether the variant is visible.
     *
     * @return True if the variant is visible, false otherwise.
     */
    public boolean isVisible() {
        return mIsVisible;
    }

    /**
     * Sets the visibility of the variant.
     *
     * @param isVisible True if the variant should be visible, false otherwise.
     */
    protected void setVisibility(boolean isVisible) {
        this.mIsVisible = isVisible;
    }

    /**
     * Returns the layer of the variant.
     *
     * @return The layer of the variant.
     */
    public int getLayer() {
        return mLayer;
    }

    /**
     * Returns the focus on transition state.
     *
     * @return Whether focus on transition is allowed.
     */
    public boolean canFocusOnTransition() {
        return mCanFocusOnTransition;
    }

    /**
     * Sets the layer of the variant.
     *
     * @param layer The layer value to set.
     */
    protected void setLayer(int layer) {
        mLayer = layer;
    }

    /**
     * Sets focus on transition value
     *
     * @param focusOnTransition The focus value to set.
     */
    protected void setCanFocusOnTransition(boolean focusOnTransition) {
        mCanFocusOnTransition = focusOnTransition;
    }

    /**
     * Returns the alpha of the variant.
     *
     * @return The alpha of the variant.
     */
    public float getAlpha() {
        return mAlpha;
    }

    /**
     * Sets the alpha of the variant.
     *
     * @param alpha The alpha value to set.
     */
    protected void setAlpha(float alpha) {
        mAlpha = alpha;
    }

    /**
     * Returns the bounds of the variant.
     *
     * @return The bounds of the variant.
     */
    @NonNull
    public Rect getBounds() {
        return mBounds;
    }

    /**
     * Sets the bounds of the variant.
     *
     * @param bounds The bounds to set.
     */
    protected void setBounds(@NonNull Rect bounds) {
        mBounds = bounds;
    }

    /**
     * Returns the safe bounds of the variant.
     *
     * @return The safe bounds of the variant.
     */
    @NonNull
    public Rect getSafeBounds() {
        return mSafeBounds;
    }

    /**
     * Sets the safe bounds of the variant.
     *
     * @param safeBounds The bounds to set.
     */
    protected void setSafeBounds(@NonNull Rect safeBounds) {
        mSafeBounds = safeBounds;
    }

    @NonNull
    public Rect getTaskToolbarBounds() {
        return mTaskToolbarBounds;
    }

    protected void setTaskToolbarBounds(@NonNull Rect taskToolbarBounds) {
        mTaskToolbarBounds = taskToolbarBounds;
    }

    /**
     * Returns the corner radius of the variant.
     *
     * @return The corner radius of the variant.
     */
    public Corner getCornerRadius() {
        return mCornerRadius;
    }

    /**
     * Sets the corner radius of the variant.
     *
     * @param radius The corner radius to set.
     */
    protected void setCornerRadius(Corner radius) {
        mCornerRadius = radius;
    }

    /**
     * @return {@link Insets}.
     */
    @NonNull
    public Insets getInsets() {
        return mInsets;
    }

    /** Sets insets. This is essentially the panel's insets. */
    protected void setInsets(@NonNull Insets insets) {
        mInsets = insets;
    }

    /**
     * Gets the scale of the variant.
     *
     * @return The {@link Scale} of the variant.
     */
    @NonNull
    public Scale getScale() {
        return mScale;
    }

    /**
     * Sets the scale of the variant.
     *
     * @param scale The scale to set.
     */
    protected void setScale(@NonNull Scale scale) {
        mScale = scale;
    }

    protected void setDecors(@NonNull Set<Decor> decors) {
        mDecors.clear();
        decors.forEach(
                decor -> {
                    mDecors.put(decor.getId(), decor);
                });
    }

    /**
     * Update the variant with data from an event.
     *
     * @param event the event that was executed.
     */
    protected void updateFromEvent(@Nullable Event event) {
        // no-op
    }

    @Override
    @NonNull
    public String toString() {
        String decorString =
                mDecors.isEmpty()
                        ? "empty"
                        : mDecors.entrySet().stream()
                                .map(entry -> entry.getKey() + "=" + entry.getValue())
                                .collect(Collectors.joining(" , "));

        return "Variant{"
                + "\n\tmId="
                + mId
                + "\n\tmIdName="
                + mIdName
                + "\n\tmAlpha="
                + mAlpha
                + "\n\tmIsVisible="
                + mIsVisible
                + "\n\tmLayer="
                + mLayer
                + "\n\tmCanFocusOnTransition="
                + mCanFocusOnTransition
                + "\n\tmBounds="
                + mBounds
                + "\n\tmSafeBounds="
                + mSafeBounds
                + "\n\tmTaskToolbarBounds="
                + mTaskToolbarBounds
                + "\n\tmCornerRadius="
                + mCornerRadius
                + "\n\tmInsets="
                + mInsets
                + "\n\tmScale="
                + mScale
                + "\n\tmDecors="
                + decorString
                + '}';
    }

    /** Returns a map of id to {@code Decor} pair. */
    @NonNull
    public Map<String, Decor> getDecors() {
        return mDecors;
    }

    /**
     * Checks if this variant has the same critical structural properties as the provided variant.
     *
     * <p>The properties compared in this method are limited to structural properties
     * like visibility, layer, and alpha.
     *
     * <p>Geometry properties (bounds, safe bounds, toolbar bounds, scale) are excluded from this
     * check because they can be updated in-place via window transitions during config changes.
     * Properties like corner radius and insets are also excluded because they can be updated
     * without window transactions.
     *
     * @param variant The variant to compare against.
     * @return {@code true} if the critical structural properties match; {@code false} otherwise.
     */
    public boolean matches(Variant variant) {
        return Float.compare(mAlpha, variant.mAlpha) == 0
                && mIsVisible == variant.mIsVisible
                && mLayer == variant.mLayer
                && Objects.equals(mId, variant.mId)
                && Objects.equals(mIdName, variant.mIdName);
    }

    /**
     * Compares two lists of variants to determine if they represent the same set of critical visual
     * states.
     *
     * <p>This method verifies that both lists have the same size and that every variant in the new
     * list has a corresponding variant in the old list (matched by ID name) that satisfies {@link
     * #matches(Variant)}.
     *
     * <p>The comparison focuses on structural properties (visibility, layer, alpha), while ignoring
     * geometry changes (bounds, scale) and visual refinements (corner radius, insets) which can be
     * updated in-place. The comparison is order-independent.
     *
     * @param oldVariants The list of original variants.
     * @param newVariants The list of new variants to compare against.
     * @return {@code true} if both lists contain the same set of critical variants; {@code false}
     * otherwise.
     */
    public static boolean matchesVariantList(
            @NonNull List<Variant> oldVariants, @NonNull List<Variant> newVariants) {
        if (oldVariants.size() != newVariants.size()) {
            return false;
        }

        // Use IdName as the key for the map since id is android resource id and may change after
        // asset update.
        Map<String, Variant> oldVariantsMap =
                oldVariants.stream()
                        .collect(
                                Collectors.toMap(
                                        Variant::getIdName,
                                        variant -> variant,
                                        (existing, replacement) -> existing));
        for (Variant variant : newVariants) {
            if (!oldVariantsMap.containsKey(variant.getIdName())) {
                return false;
            } else {
                Variant oldVariant = oldVariantsMap.get(variant.getIdName());
                if (!oldVariant.matches(variant)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Builder for {@link Variant} objects. */
    public static class Builder {
        @NonNull protected String mId;
        @NonNull protected String mIdName;
        @Nullable protected Float mAlpha;
        @Nullable protected Boolean mIsVisible;
        @Nullable protected Integer mLayer;
        @Nullable protected Boolean mCanFocusOnTransition;
        @Nullable protected Rect mBounds;
        @Nullable protected Rect mSafeBounds;
        @Nullable protected Rect mTaskToolbarBounds;
        @Nullable protected Corner mCornerRadius;
        @Nullable protected Insets mInsets;
        @Nullable protected Scale mScale;
        @Nullable protected Variant mParent;
        @Nullable protected String mParentId;
        @NonNull protected Set<Decor> mDecors;
        @Nullable protected String mPanelId;

        public Builder(@NonNull String id, @NonNull String idName) {
            mId = id;
            mDecors = new HashSet<>();
            mIdName = idName;
        }

        /** Sets the panel ID this variant belongs to. */
        public Builder setPanelId(@Nullable String panelId) {
            mPanelId = panelId;
            return this;
        }

        /** Gets the panel ID this variant belongs to. */
        @Nullable
        public String getPanelId() {
            return mPanelId;
        }

        /** Sets alpha */
        public Builder setAlpha(@Nullable Float alpha) {
            mAlpha = alpha;
            return this;
        }

        /** Sets visibility */
        public Builder setVisibility(@Nullable Boolean isVisible) {
            mIsVisible = isVisible;
            return this;
        }

        /** Sets layer */
        public Builder setLayer(@Nullable Integer layer) {
            mLayer = layer;
            return this;
        }

        /** Sets focus allowed on transition */
        public Builder setCanFocusOnTransition(@Nullable Boolean canFocusOnTransition) {
            mCanFocusOnTransition = canFocusOnTransition;
            return this;
        }

        /** Sets bounds */
        public Builder setBounds(@NonNull Rect bounds) {
            mBounds = bounds;
            return this;
        }

        /**
         * Sets safe bounds. This is an area generally not overlapped by display cutouts or insets
         * for display compatibility apps to be drawn within.
         */
        public Builder setSafeBounds(@NonNull Rect safeBounds) {
            mSafeBounds = safeBounds;
            return this;
        }

        /** Sets TaskToolBar bounds. This is an area used to show TaskToolBar. */
        public Builder setTaskToolbarBounds(@NonNull Rect taskToolbarBounds) {
            mTaskToolbarBounds = taskToolbarBounds;
            return this;
        }

        /** Sets corner radius */
        public Builder setCornerRadius(@NonNull Corner cornerRadius) {
            mCornerRadius = cornerRadius;
            return this;
        }

        /** Sets insets */
        public Builder setInsets(@NonNull Insets insets) {
            mInsets = insets;
            return this;
        }

        /** Sets scale */
        public Builder setScale(@NonNull Scale scale) {
            mScale = scale;
            return this;
        }

        /** Sets the parent variant for this variant. */
        public Builder setParent(@Nullable Variant parent) {
            mParent = parent;
            return this;
        }

        /** Sets the parent variant id for this variant. */
        public Builder setParentId(@Nullable String parentId) {
            mParentId = parentId;
            return this;
        }

        /** Adds decor */
        public Builder addDecor(Decor decor) {
            mDecors.add(decor);
            return this;
        }

        /**
         * Builds the instance of the variant.
         *
         * @param panelState the panel state to resolve the parent variant from
         */
        @Nullable
        public Variant build(@NonNull PanelState panelState) {
            if (mParentId != null) {
                mParent = panelState.getVariant(mParentId);
            }
            return build();
        }

        /**
         * Populates the given variant with the properties configured in this builder.
         *
         * @param variant the variant to populate
         */
        protected void populate(@NonNull Variant variant) {
            if (mAlpha != null) {
                variant.setAlpha(mAlpha);
            }
            if (mIsVisible != null) {
                variant.setVisibility(mIsVisible);
            }
            if (mLayer != null) {
                variant.setLayer(mLayer);
            }
            if (mCanFocusOnTransition != null) {
                variant.setCanFocusOnTransition(mCanFocusOnTransition);
            }
            if (mBounds != null) {
                variant.setBounds(new Rect(mBounds)); // Defensive copy
            }
            if (mSafeBounds != null) {
                Rect safeBounds = new Rect(mSafeBounds); // Defensive copy
                if (variant.getBounds() != null) {
                    reconcileInnerBounds(safeBounds, variant.getBounds(),
                            BoundsParser.SAFE_BOUNDS_TAG);
                }
                variant.setSafeBounds(safeBounds);
            } else if (mBounds != null) {
                variant.setSafeBounds(new Rect(mBounds)); // Defensive copy
            }
            if (mTaskToolbarBounds != null) {
                Rect toolbarBounds = new Rect(mTaskToolbarBounds); // Defensive copy
                if (variant.getBounds() != null) {
                    reconcileInnerBounds(toolbarBounds, variant.getBounds(),
                            BoundsParser.TASK_TOOLBAR_BOUNDS_TAG);
                }
                if (variant.getSafeBounds() != null) {
                    alignToolbarWithSafeBounds(toolbarBounds, variant.getSafeBounds());
                }
                variant.setTaskToolbarBounds(toolbarBounds);
            }
            if (mCornerRadius != null) {
                variant.setCornerRadius(mCornerRadius);
            }
            if (mInsets != null) {
                variant.setInsets(
                        Insets.of(mInsets.left, mInsets.top, mInsets.right, mInsets.bottom));
            }
            if (mScale != null) {
                variant.setScale(mScale);
            }
            if (!mDecors.isEmpty()) {
                variant.setDecors(mDecors);
            }
        }

        /** Returns the {@link Variant} instance */
        @NonNull
        public Variant build() {
            Variant variant;
            if (mParent != null) {
                variant = new Variant(mId, mParent, mIdName);
            } else {
                variant = new Variant(mId, mIdName);
            }
            populate(variant);
            return variant;
        }

        /**
         * Reconciles the Task Toolbar bounds to align flush against the Safe Region bounds if they
         * physically overlap.
         *
         * <p>When Android parses Panel geometries defined using density-independent pixels (dp),
         * independent coordinate rounding can cause a Task Toolbar and a Safe Region to overlap
         * by exactly one pixel. If this occurs, this method finds the overlapping edge (top,
         * bottom, left, or right) and automatically snaps the toolbar's boundary to sit perfectly
         * flush against the Safe Region without throwing an exception or altering fundamental
         * usable panel space.
         *
         * @param toolbarBounds The Task Toolbar Rect to reconcile.
         * @param safeBounds The Safe Region Rect to align against.
         */
        private static void alignToolbarWithSafeBounds(@NonNull Rect toolbarBounds,
                @NonNull Rect safeBounds) {
            if (!Rect.intersects(safeBounds, toolbarBounds)) {
                return;
            }
            Log.w(TAG, "Reconciling taskToolbarBounds " + toolbarBounds
                    + " to align with safeBounds " + safeBounds);
            if (toolbarBounds.top < safeBounds.top && toolbarBounds.bottom > safeBounds.top) {
                toolbarBounds.bottom = safeBounds.top;
            } else if (toolbarBounds.bottom > safeBounds.bottom
                    && toolbarBounds.top < safeBounds.bottom) {
                toolbarBounds.top = safeBounds.bottom;
            } else if (toolbarBounds.left < safeBounds.left
                    && toolbarBounds.right > safeBounds.left) {
                toolbarBounds.right = safeBounds.left;
            } else if (toolbarBounds.right > safeBounds.right
                    && toolbarBounds.left < safeBounds.right) {
                toolbarBounds.left = safeBounds.right;
            }
        }

        /**
         * Reconciles internal bounds (such as SafeBounds or TaskToolbarBounds) to fit perfectly
         * within their overarching parent container bounds while preserving their exact original
         * width and height.
         *
         * <p>When Android parses Panel geometries defined using density-independent pixels (dp),
         * independent rounding of top/bottom or left/right coordinates across different starting
         * positions (e.g., open vs. closed states) can introduce an off-by-one pixel discrepancy.
         * If this discrepancy causes an internal safe region to extend past the overarching parent
         * task, system Window Management strict containment checks completely abort compatibility
         * safe region overrides.
         *
         * <p>This method prevents these layout rejections by auditing fundamental size
         * compatibility and shifting/translating the entire inner box upwards or sideways to absorb
         * any overhang.
         *
         * @param inner The internal Rect to reconcile (e.g., SafeBounds).
         * @param parent The overarching parent container Rect (e.g., total variant Bounds).
         * @param name The descriptive name of the inner bounds (used for error logging).
         * @throws IllegalStateException If the inner box is fundamentally larger than the parent.
         */
        private static void reconcileInnerBounds(@NonNull Rect inner, @NonNull Rect parent,
                @NonNull String name) {
            if (parent.contains(inner)) {
                return;
            }

            int origWidth = inner.width();
            int origHeight = inner.height();

            if (origWidth > parent.width() || origHeight > parent.height()) {
                throw new IllegalStateException("Cannot reconcile " + name + " " + inner
                        + " to fit inside bounds " + parent
                        + " while preserving original dimensions ("
                        + origWidth + "x" + origHeight + ")");
            }

            if (inner.right > parent.right) {
                inner.offset(parent.right - inner.right, 0);
            }
            if (inner.left < parent.left) {
                inner.offset(parent.left - inner.left, 0);
            }

            if (inner.bottom > parent.bottom) {
                inner.offset(0, parent.bottom - inner.bottom);
            }
            if (inner.top < parent.top) {
                inner.offset(0, parent.top - inner.top);
            }

            if (!parent.contains(inner)) {
                throw new IllegalStateException("Failed to contain " + name + " " + inner
                        + " inside " + parent);
            }

            Log.w(TAG, "Reconciled " + name + " to " + inner + " (preserved "
                    + origWidth + "x" + origHeight + ")");
        }
    }
}
