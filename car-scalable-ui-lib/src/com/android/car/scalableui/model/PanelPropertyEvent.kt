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

import java.util.Collections

/** Event representing a state change within a [PanelProperty]. */
class PanelPropertyEvent private constructor(
    builder: Builder
) : Event(builder.mId, builder.mTokens, builder.mApplicableDisplays) {

    /** Returns the underlying [PanelPropertyExpression] associated with this event, or `null`. */
    val property: PanelPropertyExpression? = builder.propertyExpression

    private val oldPropertyProvider: PanelPropertyProvider? = builder.oldPropertyProvider
    private val newPropertyProvider: PanelPropertyProvider? = builder.newPropertyProvider

    override fun isMatch(otherEvent: Event?): Boolean {
        if (otherEvent !is PanelPropertyEvent) {
            return false
        }

        // Validate explicit Event ID parity and applicable-display intersections.
        if (mId != otherEvent.mId) {
            return false
        }

        if (mApplicableDisplays.isNotEmpty() &&
            Collections.disjoint(mApplicableDisplays, otherEvent.mApplicableDisplays)) {
            return false
        }

        val transExpr = otherEvent.property ?: return true

        if (oldPropertyProvider != null && transExpr.evaluate(oldPropertyProvider)) {
            return false
        }

        if (newPropertyProvider != null && transExpr.evaluate(newPropertyProvider)) {
            return true
        }

        return false
    }

    override fun toString(): String {
        return "PanelPropertyEvent{" +
            "super=${super.toString()}, " +
            "mPropertyExpression=$property, " +
            "panelId='$panelId'}"
    }

    /** Builder pattern implementation for [PanelPropertyEvent]. */
    class Builder : Event.Builder {
        internal var propertyExpression: PanelPropertyExpression? = null
        internal var oldPropertyProvider: PanelPropertyProvider? = null
        internal var newPropertyProvider: PanelPropertyProvider? = null

        /** Default constructor initializing with [PROPERTY_CHANGED_EVENT_ID]. */
        constructor() : super(PROPERTY_CHANGED_EVENT_ID)

        /** Initializing constructor accepting a custom Event ID. */
        constructor(eventId: String) : super(eventId)

        override fun setPanelId(panelId: String): Builder {
            super.setPanelId(panelId)
            return this
        }

        /**
         * Sets the [PanelPropertyExpression] for this event, parsed from a raw string query.
         *
         * @param expression The string-encoded property expression (e.g. `panel.property`).
         * @param panelId The contextual parent Panel identifier.
         * @return This builder instance for invocation chaining.
         */
        fun setProperty(expression: String, panelId: String): Builder {
            propertyExpression = PanelPropertyExpression.parse(expression, panelId)
            setPanelId(panelId)
            return this
        }

        /**
         * Attaches the prior and active [PanelPropertyProvider] snapshots to contextually evaluate
         * state transitions.
         *
         * @param oldPropertyProvider The [PanelPropertyProvider] snapshot before handling the trigger event.
         * @param newPropertyProvider The [PanelPropertyProvider] snapshot after handling the trigger event.
         * @return This builder instance for invocation chaining.
         */
        fun setPropertyProviders(
            oldPropertyProvider: PanelPropertyProvider?,
            newPropertyProvider: PanelPropertyProvider?
        ): Builder {
            this.oldPropertyProvider = oldPropertyProvider
            this.newPropertyProvider = newPropertyProvider
            return this
        }

        override fun build(): PanelPropertyEvent {
            return PanelPropertyEvent(this)
        }
    }

    companion object {
        /** Reserved Event ID string triggered upon Panel Property state transitions. */
        const val PROPERTY_CHANGED_EVENT_ID = "_System_OnPropertyChanged"
    }
}
