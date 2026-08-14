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
package com.android.car.scalableui.panel;

import android.content.Context;
import android.view.SurfaceControl;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.android.car.scalableui.model.PanelControllerMetadata;
import com.android.car.scalableui.model.Role;
import com.android.car.scalableui.model.UxRestrictionsState;

import java.io.PrintWriter;

/**
 * Represents a rectangular panel that can be displayed on the screen.
 * Extends {@link AnimatablePanel} for visual layout animations and defines lifecycle,
 * display, and window management properties.
 */
public interface Panel extends AnimatablePanel {
    /**
     * Sets the role of this panel. The role of a panel can be used to identify its purpose or
     * function.
     *
     * @param role The new role of this panel.
     */
    void setRole(@Nullable Role role);

    /** Gets the role value of this panel. */
    @Nullable
    Role getRole();

    /** Gets the UX restrictions configuration of this panel. */
    @Nullable
    default UxRestrictionsState getUxRestrictions() {
        return null;
    }

    /** Sets the UX restrictions configuration of this panel. */
    default void setUxRestrictions(@Nullable UxRestrictionsState uxRestrictions) {}

    /** Sets the display ID of the panel. */
    void setDisplayId(int displayId);

    /** Gets the display ID of the panel. */
    int getDisplayId();

    /** Initializes the panel. */
    void init();

    /** Reset the panel. */
    void reset();

    /**
     * @return The associated leash {@link SurfaceControl}
     */
    @Nullable
    default SurfaceControl getLeash() {
        return null;
    }

    /**
     * @return The Panel's Context
     */
    Context getContext();

    /** Gets the {@link PanelControllerMetadata} */
    @Nullable
    PanelControllerMetadata getPanelControllerMetadata();

    /** Sets the {@link PanelControllerMetadata} */
    void setPanelControllerMetadata(@Nullable PanelControllerMetadata panelControllerMetadata);

    /** Gets the {@link PanelUpdatePublisher} */
    @Nullable
    default PanelUpdatePublisher getPanelUpdateObserver() {
        return null;
    }

    /** Refresh the panel theme. */
    void refreshTheme();

    /** Returns true if the panel is ready for content placement or interaction. */
    // TODO(b/449706119): Other panel implementations (e.g. DecorPanel) should override and
    // implement this function separately based on their specific readiness state.
    default boolean isReady() {
        return true;
    }

    /** Destroys the panel. */
    void destroy();

    /** Dumps the panel details to the provided {@link PrintWriter}. */
    void dump(@NonNull PrintWriter pw);
}
