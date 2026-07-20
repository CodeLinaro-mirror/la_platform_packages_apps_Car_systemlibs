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

package com.android.car.scalableui.model

import androidx.annotation.VisibleForTesting
import java.util.Collections

/** Represents a stateful property of a panel that evaluates to true/false. */
class PanelProperty {
    val id: String
    val panelId: String
    val defaultValue: Boolean
    val displayId: Int

    /** The immutable, unmodifiable list of [Event] conditions that enable this property. */
    val enableEvents: List<Event>

    /** The immutable, unmodifiable list of [Event] conditions that disable this property. */
    val disableEvents: List<Event>

    /** The current active state of the property. */
    var isActive: Boolean

    private constructor(builder: Builder) {
        id = requireNotNull(builder.id) { "Property ID must be set" }
        panelId = requireNotNull(builder.panelId) { "Panel ID must be set" }
        defaultValue = builder.defaultValue
        displayId = builder.displayId
        isActive = defaultValue
        enableEvents = Collections.unmodifiableList(builder.enableEvents.toList())
        disableEvents = Collections.unmodifiableList(builder.disableEvents.toList())
    }

    /**
     * Copy constructor to instantiate an independent, immutable-list duplicate of a
     * [PanelProperty].
     */
    constructor(other: PanelProperty) {
        id = other.id
        panelId = other.panelId
        defaultValue = other.defaultValue
        displayId = other.displayId
        isActive = other.isActive
        enableEvents = Collections.unmodifiableList(other.enableEvents.toList())
        disableEvents = Collections.unmodifiableList(other.disableEvents.toList())
    }

    /** Resets the property state back to its predefined [defaultValue]. */
    fun reset() {
        isActive = defaultValue
    }

    /**
     * Handles an incoming event and updates the property state without property providers.
     *
     * This method is intended for simple event evaluation or testing where transition
     * expressions do not need to be evaluated against property providers.
     *
     * @param event The [Event] to evaluate.
     * @return A [PanelPropertyEvent] if the active state transitioned, or `null` otherwise.
     */
    @VisibleForTesting
    fun handleEvent(event: Event): PanelPropertyEvent? {
        return handleEvent(event, oldProvider = null, newProvider = null)
    }

    /**
     * Handles an incoming [Event], resolving transition rules and updating the internal
     * [isActive] state.
     *
     * @param event The [Event] triggered.
     * @param oldProvider The [PanelPropertyProvider] state snapshot captured prior to handling.
     * @param newProvider The [PanelPropertyProvider] state snapshot captured post-handling.
     * @return A populated [PanelPropertyEvent] containing the transition state, or `null` if the
     *         state remained unchanged.
     */
    fun handleEvent(
        event: Event,
        oldProvider: PanelPropertyProvider?,
        newProvider: PanelPropertyProvider?
    ): PanelPropertyEvent? {
        val oldState = isActive
        var handled = false

        // 1. Disable events take absolute precedence
        for (disableEvent in disableEvents) {
            if (event.isMatch(disableEvent)) {
                isActive = false
                handled = true
                break
            }
        }

        // 2. Enable events evaluate iff no disable conditions were satisfied
        if (!handled) {
            for (enableEvent in enableEvents) {
                if (event.isMatch(enableEvent)) {
                    isActive = true
                    break
                }
            }
        }

        if (oldState != isActive) {
            return PanelPropertyEvent.Builder(PanelPropertyEvent.PROPERTY_CHANGED_EVENT_ID)
                .setProperty(id, panelId)
                .setPropertyProviders(oldProvider, newProvider)
                .apply { addApplicableDisplay(displayId) }
                .build()
        }

        return null
    }

    override fun toString(): String {
        return "PanelProperty(id='$id', panelId='$panelId', defaultValue=$defaultValue, " +
            "displayId=$displayId, isActive=$isActive)"
    }

    /** Builder pattern implementation for [PanelProperty] instantiation. */
    class Builder {
        internal var id: String? = null
        internal var panelId: String? = null
        internal var defaultValue: Boolean = false
        internal var displayId: Int = 0
        internal val enableEvents: MutableList<Event> = ArrayList()
        internal val disableEvents: MutableList<Event> = ArrayList()

        /** Assigns the unique property identifier. */
        fun setId(id: String): Builder {
            this.id = requireNotNull(id) { "id must not be null" }
            return this
        }

        /** Assigns the identifier of the Panel encapsulating this property. */
        fun setPanelId(panelId: String): Builder {
            this.panelId = requireNotNull(panelId) { "panelId must not be null" }
            return this
        }

        /** Sets the default active evaluation state upon object initialization or resets. */
        fun setDefaultValue(defaultValue: Boolean): Builder {
            this.defaultValue = defaultValue
            return this
        }

        /** Restricts or targets this property to a specific display ID. */
        fun setDisplayId(displayId: Int): Builder {
            this.displayId = displayId
            return this
        }

        /** Adds a triggering [Event] condition that activates (`true`) this property. */
        fun addEnableEvent(event: Event): Builder {
            this.enableEvents.add(requireNotNull(event) { "Enable event must not be null" })
            return this
        }

        /** Adds a triggering [Event] condition that deactivates (`false`) this property. */
        fun addDisableEvent(event: Event): Builder {
            this.disableEvents.add(requireNotNull(event) { "Disable event must not be null" })
            return this
        }

        /** Validates and materializes a fully immutable [PanelProperty] instance. */
        fun build(): PanelProperty {
            requireNotNull(id) { "Property ID must be set" }
            requireNotNull(panelId) { "Panel ID must be set" }
            return PanelProperty(this)
        }
    }
}
