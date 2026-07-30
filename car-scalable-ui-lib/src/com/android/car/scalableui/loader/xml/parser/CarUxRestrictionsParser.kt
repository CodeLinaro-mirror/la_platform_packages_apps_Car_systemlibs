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

package com.android.car.scalableui.loader.xml.parser

import android.util.Log
import com.android.car.scalableui.loader.xml.ParserEnv
import com.android.car.scalableui.loader.xml.XmlPullParserHelper
import com.android.car.scalableui.model.PanelState
import com.android.car.scalableui.model.PanelType
import com.android.car.scalableui.model.UxRestrictionsState
import com.android.car.scalableui.model.UxRestrictionsState.Companion.DRIVING_STATE_IDLING
import com.android.car.scalableui.model.UxRestrictionsState.Companion.DRIVING_STATE_MOVING
import com.android.car.scalableui.model.UxRestrictionsState.Companion.DRIVING_STATE_PARKED
import com.android.car.scalableui.model.UxRestrictionsState.Companion.DRIVING_STATE_UNKNOWN
import com.android.car.scalableui.model.UxRestrictionsState.Companion.UX_RESTRICTIONS_BASELINE
import com.android.car.scalableui.model.UxRestrictionsState.Companion.UX_RESTRICTIONS_FULLY_RESTRICTED
import com.android.car.scalableui.model.UxRestrictionsState.Companion.UX_RESTRICTIONS_LIMIT_CONTENT
import com.android.car.scalableui.model.UxRestrictionsState.Companion.UX_RESTRICTIONS_LIMIT_STRING_LENGTH
import com.android.car.scalableui.model.UxRestrictionsState.Companion.UX_RESTRICTIONS_NO_DIALPAD
import com.android.car.scalableui.model.UxRestrictionsState.Companion.UX_RESTRICTIONS_NO_FILTERING
import com.android.car.scalableui.model.UxRestrictionsState.Companion.UX_RESTRICTIONS_NO_KEYBOARD
import com.android.car.scalableui.model.UxRestrictionsState.Companion.UX_RESTRICTIONS_NO_SETUP
import com.android.car.scalableui.model.UxRestrictionsState.Companion.UX_RESTRICTIONS_NO_TEXT_MESSAGE
import com.android.car.scalableui.model.UxRestrictionsState.Companion.UX_RESTRICTIONS_NO_VIDEO
import com.android.car.scalableui.model.UxRestrictionsState.Companion.UX_RESTRICTIONS_NO_VOICE_TRANSCRIPTION
import java.io.IOException
import java.io.StringReader
import java.util.Locale
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException
import org.xmlpull.v1.XmlPullParserFactory

/**
 * Parser responsible for extracting [UxRestrictionsState] from Scalable UI XML resources or
 * strings.
 */
class CarUxRestrictionsParser : XmlChildParser<PanelState> {

    companion object {
        private val TAG = CarUxRestrictionsParser::class.java.simpleName
        const val TAG_UX_RESTRICTIONS = "UxRestrictions"
        private const val TAG_DRIVING_STATE = "DrivingState"
        private const val TAG_RESTRICTIONS = "Restrictions"
        private const val ATTR_STATE = "state"
        private const val ATTR_UXR = "uxr"
        private const val ATTR_REQUIRES_OPT = "requiresDistractionOptimization"

        private const val STATE_MOVING = "moving"
        private const val STATE_IDLING = "idling"
        private const val STATE_PARKED = "parked"

        private const val TOKEN_FULLY_RESTRICTED = "fully_restricted"
        private const val TOKEN_NO_VIDEO = "no_video"
        private const val TOKEN_NO_KEYBOARD = "no_keyboard"
        private const val TOKEN_NO_DIALPAD = "no_dialpad"
        private const val TOKEN_NO_FILTERING = "no_filtering"
        private const val TOKEN_LIMIT_STRING_LENGTH = "limit_string_length"
        private const val TOKEN_LIMIT_CONTENT = "limit_content"
        private const val TOKEN_NO_SETUP = "no_setup"
        private const val TOKEN_NO_TEXT_MESSAGE = "no_text_message"
        private const val TOKEN_NO_VOICE_TRANSCRIPTION = "no_voice_transcription"
        private const val TOKEN_BASELINE = "baseline"
        private const val HEX_PREFIX = "0x"
    }

    @Throws(XmlPullParserException::class, IOException::class)
    override fun parse(env: ParserEnv, parser: XmlPullParser, parent: PanelState) {
        if (parent.type != PanelType.TASK) {
            throw XmlPullParserException(
                "<$TAG_UX_RESTRICTIONS> is only supported within <TaskPanel>"
            )
        }
        val uxRestrictionsState = parseUxRestrictions(parser)
        if (uxRestrictionsState.restrictionsByState.isNotEmpty()) {
            parent.uxRestrictions = uxRestrictionsState
        }
    }

    /**
     * Parses UX restrictions from an XML string.
     *
     * @param xml XML layout string.
     * @return Parsed [UxRestrictionsState].
     */
    fun parseRestrictionsFromString(xml: String): UxRestrictionsState {
        return try {
            val factory = XmlPullParserFactory.newInstance()
            val parser = factory.newPullParser()
            parser.setInput(StringReader(xml))
            while (parser.next() != XmlPullParser.END_DOCUMENT) {
                if (parser.eventType == XmlPullParser.START_TAG &&
                    TAG_UX_RESTRICTIONS == parser.name
                ) {
                    return parseUxRestrictions(parser)
                }
            }
            UxRestrictionsState()
        } catch (e: Exception) {
            when (e) {
                is XmlPullParserException, is IOException, is IllegalArgumentException -> {
                    Log.e(TAG, "Failed to parse UX restrictions from string.", e)
                    UxRestrictionsState()
                }
                else -> throw e
            }
        }
    }

    @Throws(XmlPullParserException::class, IOException::class)
    fun parseUxRestrictions(parser: XmlPullParser): UxRestrictionsState {
        parser.require(XmlPullParser.START_TAG, null, TAG_UX_RESTRICTIONS)

        val restrictionsMap = mutableMapOf<Int, UxRestrictionsState.DrivingStateRestrictions>()

        while (parser.next() != XmlPullParser.END_TAG) {
            if (parser.eventType != XmlPullParser.START_TAG) {
                continue
            }
            val name = parser.name
            if (TAG_DRIVING_STATE == name) {
                parseDrivingState(parser, restrictionsMap)
            } else {
                XmlPullParserHelper.throwIfUnknownTag(parser)
            }
        }
        return UxRestrictionsState(restrictionsMap)
    }

    @Throws(XmlPullParserException::class, IOException::class)
    private fun parseDrivingState(
        parser: XmlPullParser,
        restrictionsMap: MutableMap<Int, UxRestrictionsState.DrivingStateRestrictions>
    ): Boolean {
        parser.require(XmlPullParser.START_TAG, null, TAG_DRIVING_STATE)
        val stateStr = parser.getAttributeValue(null, ATTR_STATE)
        val drivingState = mapDrivingState(stateStr)

        var hasRestrictionsTag = false
        var uxr = UX_RESTRICTIONS_FULLY_RESTRICTED
        var reqOpt = true

        while (parser.next() != XmlPullParser.END_TAG) {
            if (parser.eventType != XmlPullParser.START_TAG) {
                continue
            }
            if (TAG_RESTRICTIONS == parser.name) {
                hasRestrictionsTag = true
                val uxrStr = parser.getAttributeValue(null, ATTR_UXR)
                if (uxrStr != null) {
                    uxr = mapUxRestrictions(uxrStr)
                }
                val optStr = parser.getAttributeValue(null, ATTR_REQUIRES_OPT)
                reqOpt = if (optStr != null) {
                    optStr.toBoolean()
                } else {
                    uxr != UX_RESTRICTIONS_BASELINE
                }
                while (parser.next() != XmlPullParser.END_TAG) {
                    if (parser.eventType != XmlPullParser.START_TAG) {
                        continue
                    }
                    XmlPullParserHelper.throwIfUnknownTag(parser)
                }
            } else {
                XmlPullParserHelper.throwIfUnknownTag(parser)
            }
        }

        if (drivingState == DRIVING_STATE_UNKNOWN) {
            Log.w(TAG, "Skipping unrecognized driving state: $stateStr")
            return false
        }

        if (!hasRestrictionsTag) {
            Log.w(
                TAG,
                "Skipping <DrivingState state=\"$stateStr\">: missing <Restrictions> subtag."
            )
            return false
        }

        restrictionsMap[drivingState] =
            UxRestrictionsState.DrivingStateRestrictions(uxr, reqOpt)
        return true
    }

    private fun mapDrivingState(state: String?): Int {
        if (STATE_MOVING.equals(state, ignoreCase = true)) {
            return DRIVING_STATE_MOVING
        } else if (STATE_IDLING.equals(state, ignoreCase = true)) {
            return DRIVING_STATE_IDLING
        } else if (STATE_PARKED.equals(state, ignoreCase = true)) {
            return DRIVING_STATE_PARKED
        }
        Log.w(TAG, "Unknown driving state: $state")
        return DRIVING_STATE_UNKNOWN
    }

    private fun mapUxRestrictions(uxr: String?): Int {
        if (uxr.isNullOrEmpty()) {
            return UX_RESTRICTIONS_BASELINE
        }

        try {
            if (uxr.startsWith(HEX_PREFIX, ignoreCase = true)) {
                return uxr.substring(HEX_PREFIX.length).toInt(16)
            }
            return uxr.toInt()
        } catch (_: NumberFormatException) {
            // Not a numeric bitmask, parse string tokens below
        }

        var result = 0
        val tokens = uxr.split(',', '|')
        for (token in tokens) {
            val key = token.trim().lowercase(Locale.ROOT)
            if (key.isEmpty()) {
                continue
            }
            result = result or when (key) {
                TOKEN_FULLY_RESTRICTED -> UX_RESTRICTIONS_FULLY_RESTRICTED
                TOKEN_NO_VIDEO -> UX_RESTRICTIONS_NO_VIDEO
                TOKEN_NO_KEYBOARD -> UX_RESTRICTIONS_NO_KEYBOARD
                TOKEN_NO_DIALPAD -> UX_RESTRICTIONS_NO_DIALPAD
                TOKEN_NO_FILTERING -> UX_RESTRICTIONS_NO_FILTERING
                TOKEN_LIMIT_STRING_LENGTH -> UX_RESTRICTIONS_LIMIT_STRING_LENGTH
                TOKEN_LIMIT_CONTENT -> UX_RESTRICTIONS_LIMIT_CONTENT
                TOKEN_NO_SETUP -> UX_RESTRICTIONS_NO_SETUP
                TOKEN_NO_TEXT_MESSAGE -> UX_RESTRICTIONS_NO_TEXT_MESSAGE
                TOKEN_NO_VOICE_TRANSCRIPTION -> UX_RESTRICTIONS_NO_VOICE_TRANSCRIPTION
                TOKEN_BASELINE -> UX_RESTRICTIONS_BASELINE
                else -> {
                    Log.w(TAG, "Unknown UX restriction token: $token")
                    0
                }
            }
        }
        return result
    }
}
