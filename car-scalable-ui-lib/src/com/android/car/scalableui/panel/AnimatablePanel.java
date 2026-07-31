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

package com.android.car.scalableui.panel;

import android.graphics.Insets;
import android.graphics.Rect;

import androidx.annotation.NonNull;

import com.android.car.scalableui.model.Corner;
import com.android.car.scalableui.model.Scale;

/**
 * Interface defining the animatable properties of a panel.
 * Custom XML animators and default transition interpolators interact with panels
 * exclusively through this restricted interface.
 */
public interface AnimatablePanel {
    /** Returns the ID of the panel. */
    @NonNull
    String getPanelId();

    /**
     * Gets the bounding rectangle of this panel.
     *
     * <p><b>Note for XML Animators:</b> {@link android.animation.ObjectAnimator} cannot animate
     * {@link Rect} properties without an explicit {@link android.animation.TypeEvaluator}. For
     * custom XML animations, animate {@link #getX1()}, {@link #getY1()}, {@link #getX2()}, and
     * {@link #getY2()} independently as integers instead.
     *
     * @return The bounding rectangle.
     */
    @NonNull
    Rect getBounds();

    /**
     * Sets the bounding rectangle of this panel.
     *
     * <p><b>Note for XML Animators:</b> For XML {@code <objectAnimator>}, prefer animating
     * {@link #getX1()}, {@link #getY1()}, {@link #getX2()}, and {@link #getY2()} independently.
     *
     * @param bounds The new bounding rectangle.
     */
    void setBounds(@NonNull Rect bounds);

    /**
     * Gets safe bounds. This is an area generally not overlapped by display cutouts or insets for
     * display compatibility apps to be drawn within.
     *
     * @return The bounding safe rectangle.
     */
    @NonNull
    Rect getSafeBounds();

    /**
     * Sets safe bounds. This is an area generally not overlapped by display cutouts or insets for
     * display compatibility apps to be drawn within.
     *
     * @param safeBounds The new bounding safe rectangle.
     */
    void setSafeBounds(@NonNull Rect safeBounds);

    /**
     * Gets the bounds of the task toolbar associated with this panel.
     *
     * @return The bounding rectangle of the task toolbar.
     */
    @NonNull
    Rect getTaskToolbarBounds();

    /**
     * Sets the bounds of the task toolbar associated with this panel.
     *
     * @param bounds The new bounding rectangle for the task toolbar.
     */
    void setTaskToolbarBounds(@NonNull Rect bounds);

    /**
     * Gets the alpha value of this panel. The alpha value is a float between 0.0 (fully
     * transparent) and 1.0 (fully opaque).
     *
     * @return The alpha value of this panel.
     */
    float getAlpha();

    /**
     * Sets the alpha value of this panel.
     *
     * @param alpha The new alpha value.
     */
    void setAlpha(float alpha);

    /**
     * Checks if this panel is visible.
     *
     * @return True if the panel is visible, false otherwise.
     */
    boolean isVisible();

    /**
     * Sets the visibility of this panel.
     *
     * @param isVisible True if the panel should be visible, false otherwise.
     */
    void setVisibility(boolean isVisible);

    /**
     * Alias setter for {@link android.animation.ObjectAnimator} property "visible" compatibility.
     *
     * @param visible True if the panel should be visible, false otherwise.
     */
    default void setVisible(boolean visible) {
        setVisibility(visible);
    }

    /**
     * Alias getter for {@link android.animation.ObjectAnimator} property "visibility"
     * compatibility.
     *
     * @return True if the panel is visible, false otherwise.
     */
    default boolean getVisibility() {
        return isVisible();
    }

    /**
     * Gets the radius for all four corners of this panel.
     *
     * @return The corner radius
     */
    @NonNull
    Corner getCornerRadius();

    /**
     * Sets the radius for all four corners of this panel.
     *
     * @param radius The corner radius
     */
    void setCornerRadius(@NonNull Corner radius);

    /**
     * Gets the scale of this panel.
     *
     * @return The {@link Scale} of this panel.
     */
    @NonNull
    default Scale getScale() {
        return Scale.DEFAULT_SCALE;
    }

    /**
     * Sets the scale of this panel.
     *
     * @param scale The new {@link Scale}.
     */
    default void setScale(@NonNull Scale scale) {}

    /**
     * Gets the gravity of this panel.
     *
     * @return The gravity of this panel.
     */
    int getGravity();

    /**
     * Sets the gravity of this panel.
     *
     * @param gravity The gravity of this panel.
     */
    void setGravity(int gravity);

    /**
     * Gets the layer of this panel. Panels with higher layer values are drawn on top of panels with
     * lower layer values.
     *
     * @return The layer of this panel.
     */
    int getLayer();

    /**
     * Sets the layer of this panel.
     *
     * @param layer The new layer of this panel.
     */
    void setLayer(int layer);

    /**
     * Gets the {@link Insets} of this panel.
     *
     * @return The {@link Insets}
     */
    @NonNull
    Insets getInsets();

    /**
     * Sets the {@link Insets} of this panel.
     *
     * @param insets The new {@link Insets}.
     */
    void setInsets(@NonNull Insets insets);

    /**
     * Returns the focus on transition state.
     *
     * @return Whether focus on transition is allowed.
     */
    boolean canFocusOnTransition();

    /**
     * Sets focus on transition value.
     *
     * @param focusOnTransition The focus value to set.
     */
    void setCanFocusOnTransition(boolean focusOnTransition);

    /**
     * Gets the x-coordinate of the left edge of this panel.
     *
     * <p>This integer property can be animated directly in an XML {@code <objectAnimator>}
     * using {@code android:propertyName="x1"}.
     *
     * @return The x-coordinate of the left edge.
     */
    int getX1();

    /**
     * Sets the x-coordinate of the left edge of this panel.
     *
     * @param x The new x-coordinate of the left edge.
     */
    void setX1(int x);

    /**
     * Gets the x-coordinate of the right edge of this panel.
     *
     * <p>This integer property can be animated directly in an XML {@code <objectAnimator>}
     * using {@code android:propertyName="x2"}.
     *
     * @return The x-coordinate of the right edge.
     */
    int getX2();

    /**
     * Sets the x-coordinate of the right edge of this panel.
     *
     * @param x The new x-coordinate of the right edge.
     */
    void setX2(int x);

    /**
     * Gets the y-coordinate of the top edge of this panel.
     *
     * <p>This integer property can be animated directly in an XML {@code <objectAnimator>}
     * using {@code android:propertyName="y1"}.
     *
     * @return The y-coordinate of the top edge.
     */
    int getY1();

    /**
     * Sets the y-coordinate of the top edge of this panel.
     *
     * @param y The new y-coordinate of the top edge.
     */
    void setY1(int y);

    /**
     * Gets the y-coordinate of the bottom edge of this panel.
     *
     * <p>This integer property can be animated directly in an XML {@code <objectAnimator>}
     * using {@code android:propertyName="y2"}.
     *
     * @return The y-coordinate of the bottom edge.
     */
    int getY2();

    /**
     * Sets the y-coordinate of the bottom edge of this panel.
     *
     * @param y The new y-coordinate of the bottom edge.
     */
    void setY2(int y);
}
