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

import android.content.Context
import android.util.Xml
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.car.scalableui.loader.xml.CoreParserModule
import com.android.car.scalableui.loader.xml.ParserEnv
import com.android.car.scalableui.loader.xml.XmlParserRegistry
import com.android.car.scalableui.model.PanelState
import com.android.car.scalableui.model.PanelType
import com.android.car.scalableui.model.UxRestrictionsState.Companion.DRIVING_STATE_IDLING
import com.android.car.scalableui.model.UxRestrictionsState.Companion.DRIVING_STATE_MOVING
import com.android.car.scalableui.model.UxRestrictionsState.Companion.DRIVING_STATE_PARKED
import com.android.car.scalableui.model.UxRestrictionsState.Companion.UX_RESTRICTIONS_BASELINE
import com.android.car.scalableui.model.UxRestrictionsState.Companion.UX_RESTRICTIONS_FULLY_RESTRICTED
import com.android.car.scalableui.model.UxRestrictionsState.Companion.UX_RESTRICTIONS_NO_DIALPAD
import com.android.car.scalableui.model.UxRestrictionsState.Companion.UX_RESTRICTIONS_NO_KEYBOARD
import com.android.car.scalableui.model.UxRestrictionsState.Companion.UX_RESTRICTIONS_NO_VIDEO
import com.android.car.scalableui.unit.R
import com.google.common.truth.Truth.assertThat
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException

/**
 * Unit tests verifying that [CarUxRestrictionsParser] correctly parses explicit
 * UX restrictions from native Scalable UI XML layouts without false positives, rejects
 * configurations on non-TaskPanels, and returns an empty state when restrictions are omitted.
 */
@RunWith(AndroidJUnit4::class)
class CarUxRestrictionsParserTest {

    private lateinit var context: Context
    private lateinit var parserEnv: ParserEnv
    private lateinit var parser: CarUxRestrictionsParser

    companion object {
        private const val TEST_PANEL_ID = "TEST_PANEL_1"
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val registry = XmlParserRegistry()
        CoreParserModule().registerParsers(registry)
        parserEnv = ParserEnv(context, ResourceValueParser(), registry)
        parser = CarUxRestrictionsParser()
    }

    @Test
    fun parse_outsideTaskPanel_throwsXmlPullParserException() {
        val xml = "<UxRestrictions><DrivingState state=\"moving\">" +
                "<Restrictions uxr=\"no_video\"/></DrivingState></UxRestrictions>"
        val xmlParser = createParser(xml)
        xmlParser.nextTag()
        val decorPanel = PanelState("decor_panel", PanelType.DECOR)

        assertThrows(XmlPullParserException::class.java) {
            parser.parse(parserEnv, xmlParser, decorPanel)
        }
    }

    @Test
    fun parse_validTaskPanelWithDrivingStates_populatesUxRestrictionsState() {
        val xml = "<UxRestrictions>" +
                "<DrivingState state=\"moving\">" +
                "<Restrictions uxr=\"no_video\" requiresDistractionOptimization=\"true\"/>" +
                "</DrivingState>" +
                "<DrivingState state=\"idling\">" +
                "<Restrictions uxr=\"no_keyboard\" requiresDistractionOptimization=\"false\"/>" +
                "</DrivingState>" +
                "</UxRestrictions>"
        val xmlParser = createParser(xml)
        xmlParser.nextTag()
        val taskPanel = PanelState(TEST_PANEL_ID, PanelType.TASK)

        parser.parse(parserEnv, xmlParser, taskPanel)

        val uxRestrictions = taskPanel.uxRestrictions
        assertThat(uxRestrictions).isNotNull()
        val movingRule = uxRestrictions!!.restrictionsByState[DRIVING_STATE_MOVING]
        assertThat(movingRule).isNotNull()
        assertThat(movingRule!!.restrictions).isEqualTo(UX_RESTRICTIONS_NO_VIDEO)
        assertThat(movingRule.requiresDistractionOptimization).isTrue()
        val idlingRule = uxRestrictions.restrictionsByState[DRIVING_STATE_IDLING]
        assertThat(idlingRule).isNotNull()
        assertThat(idlingRule!!.restrictions).isEqualTo(UX_RESTRICTIONS_NO_KEYBOARD)
        assertThat(idlingRule.requiresDistractionOptimization).isFalse()
    }

    @Test
    fun parse_emptyRestrictionsTag_returnsDefaultRestrictions() {
        val xml = "<TaskPanel id=\"$TEST_PANEL_ID\"><UxRestrictions></UxRestrictions></TaskPanel>"

        val uxRestrictions = parser.parseRestrictionsFromString(xml)

        assertThat(uxRestrictions.restrictionsByState).isEmpty()
    }

    @Test
    fun parse_withoutUxRestrictions_returnsEmptyState() {
        val xml = "<TaskPanel id=\"$TEST_PANEL_ID\"></TaskPanel>"

        val uxRestrictions = parser.parseRestrictionsFromString(xml)

        assertThat(uxRestrictions.restrictionsByState).isEmpty()
    }

    @Test
    fun parse_withFullyRestricted_mapsAllRestrictionsCorrectly() {
        val xml = "<TaskPanel id=\"$TEST_PANEL_ID\">" +
                "<UxRestrictions>" +
                "<DrivingState state=\"moving\">" +
                "<Restrictions uxr=\"fully_restricted\" " +
                "requiresDistractionOptimization=\"true\"/>" +
                "</DrivingState>" +
                "</UxRestrictions>" +
                "</TaskPanel>"

        val uxRestrictions = parser.parseRestrictionsFromString(xml)

        val movingRule = uxRestrictions.restrictionsByState[DRIVING_STATE_MOVING]
        assertThat(movingRule).isNotNull()
        assertThat(movingRule!!.restrictions).isEqualTo(UX_RESTRICTIONS_FULLY_RESTRICTED)
        assertThat(movingRule.requiresDistractionOptimization).isTrue()
    }

    @Test
    fun parse_drivingStateWithTokenMasks_correctlyCalculatesBitmask() {
        val xml = "<TaskPanel id=\"$TEST_PANEL_ID\">" +
                "<UxRestrictions>" +
                "<DrivingState state=\"moving\">" +
                "<Restrictions uxr=\"no_video|no_keyboard, no_dialpad\" " +
                "requiresDistractionOptimization=\"true\"/>" +
                "</DrivingState>" +
                "</UxRestrictions>" +
                "</TaskPanel>"

        val uxRestrictions = parser.parseRestrictionsFromString(xml)

        val movingRule = uxRestrictions.restrictionsByState[DRIVING_STATE_MOVING]
        assertThat(movingRule).isNotNull()
        val expectedMask = UX_RESTRICTIONS_NO_VIDEO or
                UX_RESTRICTIONS_NO_KEYBOARD or
                UX_RESTRICTIONS_NO_DIALPAD
        assertThat(movingRule!!.restrictions).isEqualTo(expectedMask)
    }

    @Test
    fun parse_drivingStateWithHexMask_correctlyParsesHex() {
        val xml = "<TaskPanel id=\"$TEST_PANEL_ID\">" +
                "<UxRestrictions>" +
                "<DrivingState state=\"moving\">" +
                "<Restrictions uxr=\"0x1F\" requiresDistractionOptimization=\"true\"/>" +
                "</DrivingState>" +
                "</UxRestrictions>" +
                "</TaskPanel>"

        val uxRestrictions = parser.parseRestrictionsFromString(xml)

        val movingRule = uxRestrictions.restrictionsByState[DRIVING_STATE_MOVING]
        assertThat(movingRule).isNotNull()
        assertThat(movingRule!!.restrictions).isEqualTo(0x1F)
    }

    @Test
    fun parse_drivingStateWithDecimalMask_correctlyParsesDecimal() {
        val xml = "<TaskPanel id=\"$TEST_PANEL_ID\">" +
                "<UxRestrictions>" +
                "<DrivingState state=\"moving\">" +
                "<Restrictions uxr=\"511\" requiresDistractionOptimization=\"true\"/>" +
                "</DrivingState>" +
                "</UxRestrictions>" +
                "</TaskPanel>"

        val uxRestrictions = parser.parseRestrictionsFromString(xml)

        val movingRule = uxRestrictions.restrictionsByState[DRIVING_STATE_MOVING]
        assertThat(movingRule).isNotNull()
        assertThat(movingRule!!.restrictions).isEqualTo(511)
    }

    @Test
    fun parse_allThreeDrivingStates_populatesAllStates() {
        val xml = "<TaskPanel id=\"$TEST_PANEL_ID\">" +
                "<UxRestrictions>" +
                "<DrivingState state=\"moving\">" +
                "<Restrictions uxr=\"fully_restricted\"/></DrivingState>" +
                "<DrivingState state=\"idling\">" +
                "<Restrictions uxr=\"no_keyboard\"/></DrivingState>" +
                "<DrivingState state=\"parked\"><Restrictions uxr=\"baseline\"/></DrivingState>" +
                "</UxRestrictions>" +
                "</TaskPanel>"

        val uxRestrictions = parser.parseRestrictionsFromString(xml)

        assertThat(uxRestrictions.restrictionsByState).hasSize(3)
        assertThat(uxRestrictions.restrictionsByState[DRIVING_STATE_MOVING]!!.restrictions)
                .isEqualTo(UX_RESTRICTIONS_FULLY_RESTRICTED)
        assertThat(uxRestrictions.restrictionsByState[DRIVING_STATE_IDLING]!!.restrictions)
                .isEqualTo(UX_RESTRICTIONS_NO_KEYBOARD)
        assertThat(uxRestrictions.restrictionsByState[DRIVING_STATE_PARKED]!!.restrictions)
                .isEqualTo(UX_RESTRICTIONS_BASELINE)
    }

    @Test
    fun parse_missingRestrictionsChildTag_skipsDrivingStateGracefully() {
        val xml = "<TaskPanel id=\"$TEST_PANEL_ID\">" +
                "<UxRestrictions>" +
                "<DrivingState state=\"moving\"></DrivingState>" +
                "</UxRestrictions>" +
                "</TaskPanel>"

        val uxRestrictions = parser.parseRestrictionsFromString(xml)

        assertThat(uxRestrictions.restrictionsByState).isEmpty()
    }

    @Test
    fun parse_fromXmlResource_populatesUxRestrictions() {
        val xmlParser = context.resources.getXml(R.xml.task_panel_with_uxr_test)
        var eventType = xmlParser.eventType
        while (eventType == XmlPullParser.START_DOCUMENT ||
            (eventType == XmlPullParser.TEXT && xmlParser.isWhitespace)
        ) {
            eventType = xmlParser.next()
        }
        val panelParser = PanelParser()

        val panelState = panelParser.parseTag(parserEnv, xmlParser) as PanelState

        assertThat(panelState.uxRestrictions).isNotNull()
        val movingRule = panelState.uxRestrictions!!.restrictionsByState[DRIVING_STATE_MOVING]
        assertThat(movingRule).isNotNull()
        assertThat(movingRule!!.restrictions).isEqualTo(UX_RESTRICTIONS_NO_VIDEO)
        assertThat(movingRule.requiresDistractionOptimization).isTrue()
        val idlingRule = panelState.uxRestrictions!!.restrictionsByState[DRIVING_STATE_IDLING]
        assertThat(idlingRule).isNotNull()
        assertThat(idlingRule!!.restrictions).isEqualTo(UX_RESTRICTIONS_NO_KEYBOARD)
        assertThat(idlingRule.requiresDistractionOptimization).isFalse()
    }

    private fun createParser(xml: String): XmlPullParser {
        val pullParser = Xml.newPullParser()
        pullParser.setInput(ByteArrayInputStream(xml.toByteArray(StandardCharsets.UTF_8)), null)
        return pullParser
    }
}
