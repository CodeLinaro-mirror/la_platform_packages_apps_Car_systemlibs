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

package com.android.car.scalableui.api.model;

import static com.android.car.scalableui.api.model.PanelSpecKt.toImmutable;

import android.graphics.Insets;
import android.graphics.Rect;

import androidx.annotation.NonNull;

import com.android.car.scalableui.model.Corner;
import com.android.car.scalableui.model.Decor;
import com.android.car.scalableui.model.PanelControllerMetadata;
import com.android.car.scalableui.model.Restart;
import com.android.car.scalableui.model.Role;
import com.android.car.scalableui.model.Scale;
import com.android.car.scalableui.model.TaskBehavior;
import com.android.car.scalableui.panel.AnimatablePanel;

import java.util.Map;

/**
 * A headless animator panel to act as a target for custom XML animator property mutations.
 * Implements {@link com.android.car.scalableui.panel.AnimatablePanel} to expose only visual
 * layout properties.
 */
public class HeadlessAnimatorPanel implements AnimatablePanel {
    private final String mPanelId;

    private Rect mBounds;
    private Rect mSafeBounds;
    private Rect mTaskToolbarBounds;
    private int mLayer;
    private float mAlpha;
    private boolean mIsVisible;
    private Corner mCornerRadius;
    private Scale mScale;
    private int mGravity;
    private Insets mInsets;
    private boolean mCanFocusOnTransition;

    private int mDisplayId;
    private Role mRole;
    private Map<String, Decor> mDecors;
    private PanelControllerMetadata mPanelControllerMetadata;
    private TaskBehavior mTaskBehavior;
    private Restart mRestart;
    private String mTxName;

    /**
     * Constructs a new HeadlessAnimatorPanel.
     *
     * @param panelId     The unique identifier for the panel.
     * @param initialSpec The initial {@link PanelSpec} state.
     */
    public HeadlessAnimatorPanel(@NonNull String panelId, @NonNull PanelSpec initialSpec) {
        mPanelId = panelId;
        reset(initialSpec);
    }

    /**
     * Resets the visual properties of this headless panel to match a target {@link PanelSpec}.
     *
     * @param spec The {@link PanelSpec} to adapt from.
     */
    public void reset(@NonNull PanelSpec spec) {
        mBounds = spec.getBounds().toRect();
        mSafeBounds = spec.getSafeBounds().toRect();
        mTaskToolbarBounds = spec.getTaskToolbarBounds().toRect();
        mLayer = spec.getLayer();
        mAlpha = spec.getAlpha();
        mIsVisible = spec.isVisible();
        mCornerRadius = spec.getCornerRadius();
        mScale = spec.getScale();
        mGravity = spec.getGravity();
        mInsets = spec.getInsets();
        mCanFocusOnTransition = spec.getCanFocusOnTransition();

        mDisplayId = spec.getDisplayId();
        mRole = spec.getRole();
        mDecors = spec.getDecors();
        mPanelControllerMetadata = spec.getPanelControllerMetadata();
        mTaskBehavior = spec.getTaskBehavior();
        mRestart = spec.getRestart();
        mTxName = spec.getTxName();
    }

    /**
     * Converts this headless animator panel's current transient layout properties back into an
     * immutable {@link PanelSpec} record.
     *
     * @return The immutable {@link PanelSpec} reflecting the current state.
     */
    @NonNull
    public PanelSpec toPanelSpec() {
        return new PanelSpec(
                mPanelId,
                mDisplayId,
                mIsVisible,
                mIsVisible, // isTargetVisible defaults to isVisible
                mAlpha,
                mLayer,
                toImmutable(mBounds),
                toImmutable(mSafeBounds),
                mInsets,
                mCornerRadius,
                mScale,
                mGravity,
                toImmutable(mTaskToolbarBounds),
                mCanFocusOnTransition,
                mDecors,
                mRole,
                mPanelControllerMetadata,
                mTaskBehavior,
                mRestart,
                mTxName
        );
    }

    @NonNull
    @Override
    public String getPanelId() {
        return mPanelId;
    }

    @NonNull
    @Override
    public Rect getBounds() {
        return mBounds;
    }

    @Override
    public void setBounds(@NonNull Rect bounds) {
        mBounds.set(bounds);
    }

    @NonNull
    @Override
    public Rect getSafeBounds() {
        return mSafeBounds;
    }

    @Override
    public void setSafeBounds(@NonNull Rect safeBounds) {
        mSafeBounds.set(safeBounds);
    }

    @NonNull
    @Override
    public Rect getTaskToolbarBounds() {
        return mTaskToolbarBounds;
    }

    @Override
    public void setTaskToolbarBounds(@NonNull Rect taskToolbarBounds) {
        mTaskToolbarBounds.set(taskToolbarBounds);
    }

    @Override
    public float getAlpha() {
        return mAlpha;
    }

    @Override
    public void setAlpha(float alpha) {
        mAlpha = alpha;
    }

    @Override
    public boolean isVisible() {
        return mIsVisible;
    }

    @Override
    public void setVisibility(boolean visible) {
        mIsVisible = visible;
    }

    @NonNull
    @Override
    public Corner getCornerRadius() {
        return mCornerRadius;
    }

    @Override
    public void setCornerRadius(@NonNull Corner cornerRadius) {
        mCornerRadius = cornerRadius;
    }

    @NonNull
    @Override
    public Scale getScale() {
        return mScale;
    }

    @Override
    public void setScale(@NonNull Scale scale) {
        mScale = scale;
    }

    @Override
    public int getGravity() {
        return mGravity;
    }

    @Override
    public void setGravity(int gravity) {
        mGravity = gravity;
    }

    @Override
    public int getLayer() {
        return mLayer;
    }

    @Override
    public void setLayer(int layer) {
        mLayer = layer;
    }

    @NonNull
    @Override
    public Insets getInsets() {
        return mInsets;
    }

    @Override
    public void setInsets(@NonNull Insets insets) {
        mInsets = insets;
    }

    @Override
    public boolean canFocusOnTransition() {
        return mCanFocusOnTransition;
    }

    @Override
    public void setCanFocusOnTransition(boolean canFocusOnTransition) {
        mCanFocusOnTransition = canFocusOnTransition;
    }

    @Override
    public int getX1() {
        return mBounds.left;
    }

    @Override
    public void setX1(int x) {
        mBounds.left = x;
    }

    @Override
    public int getX2() {
        return mBounds.right;
    }

    @Override
    public void setX2(int x) {
        mBounds.right = x;
    }

    @Override
    public int getY1() {
        return mBounds.top;
    }

    @Override
    public void setY1(int y) {
        mBounds.top = y;
    }

    @Override
    public int getY2() {
        return mBounds.bottom;
    }

    @Override
    public void setY2(int y) {
        mBounds.bottom = y;
    }
}
