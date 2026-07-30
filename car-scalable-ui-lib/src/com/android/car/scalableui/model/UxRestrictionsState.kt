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

/**
 * Encapsulates UX restriction policies for a panel parsed from Scalable UI XML resources.
 * This class contains no dependencies on android.car.
 */
data class UxRestrictionsState(
    val restrictionsByState: Map<Int, DrivingStateRestrictions> = emptyMap()
) {
    data class DrivingStateRestrictions(
        val restrictions: Int,
        val requiresDistractionOptimization: Boolean
    )

    companion object {
        const val DRIVING_STATE_UNKNOWN = -1
        const val DRIVING_STATE_PARKED = 0
        const val DRIVING_STATE_IDLING = 1
        const val DRIVING_STATE_MOVING = 2

        const val UX_RESTRICTIONS_BASELINE = 0
        const val UX_RESTRICTIONS_NO_DIALPAD = 0x1
        const val UX_RESTRICTIONS_NO_FILTERING = 0x2
        const val UX_RESTRICTIONS_LIMIT_STRING_LENGTH = 0x4
        const val UX_RESTRICTIONS_NO_KEYBOARD = 0x8
        const val UX_RESTRICTIONS_NO_VIDEO = 0x10
        const val UX_RESTRICTIONS_LIMIT_CONTENT = 0x20
        const val UX_RESTRICTIONS_NO_SETUP = 0x40
        const val UX_RESTRICTIONS_NO_TEXT_MESSAGE = 0x80
        const val UX_RESTRICTIONS_NO_VOICE_TRANSCRIPTION = 0x100
        const val UX_RESTRICTIONS_FULLY_RESTRICTED = 0x1FF
    }
}
