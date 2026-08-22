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

package com.android.car.scalableui.loader.xml

import android.content.Context
import android.content.res.XmlResourceParser
import android.platform.test.annotations.EnableFlags
import android.platform.test.flag.junit.SetFlagsRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.car.scalableui.Flags
import com.android.car.scalableui.loader.xml.parser.PanelParser
import com.android.car.scalableui.loader.xml.parser.ResourceValueParser
import com.android.car.scalableui.loader.xml.parser.ValueParser
import com.android.car.scalableui.model.PanelState
import com.android.car.scalableui.model.PanelType
import com.android.car.scalableui.model.TaskBehavior
import com.google.common.truth.Truth.assertThat
import java.io.StringReader
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

@RunWith(AndroidJUnit4::class)
class PanelParserTest {

    @get:Rule
    val mSetFlagsRule = SetFlagsRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun parseTaskPanel_withStringController_setsPendingControllerId() {
        val xml = """
            <TaskPanel id="panel_id" controller="my_controller_id">
            </TaskPanel>
        """.trimIndent()

        val panelState = parsePanelState(xml)

        assertThat(panelState).isNotNull()
        assertThat(panelState.pendingControllerId).isEqualTo("my_controller_id")
    }

    @Test
    fun parseTaskPanel_withStringResourceController_setsPendingControllerId() {
        val xml = """
            <TaskPanel id="panel_id" controller="@string/default_config">
            </TaskPanel>
        """.trimIndent()

        val panelState = parsePanelState(xml)

        assertThat(panelState).isNotNull()
        // @string/default_config maps to "DEFAULT" in test/unit/res/values/strings.xml
        assertThat(panelState.pendingControllerId).isEqualTo("DEFAULT")
    }

    @Test
    fun parseTaskPanel_withIdController_setsPendingControllerId() {
        val xml = """
            <TaskPanel id="panel_id" controller="@id/my_controller_id">
            </TaskPanel>
        """.trimIndent()

        val panelState = parsePanelState(xml)

        assertThat(panelState).isNotNull()
        // @id/my_controller_id maps to "my_controller_id" in test/unit/res/values/ids.xml
        assertThat(panelState.pendingControllerId).isEqualTo("my_controller_id")
    }

    @Test
    fun parseTaskPanel_withTaskProperties_parsesTaskProperties() {
        val xml = """
            <TaskPanel id="panel_id">
                <TaskBehavior taskProperties="testProp" newTaskLaunchPolicy="testPolicy" />
            </TaskPanel>
        """.trimIndent()

        val panelState = parsePanelState(xml, registerCore = true)

        assertThat(panelState).isNotNull()
        assertThat(panelState.taskBehavior).isNotNull()
        assertThat(panelState.taskBehavior?.taskProperties).isEqualTo("testProp")
        assertThat(panelState.taskBehavior?.newTaskLaunchPolicy).isEqualTo("testPolicy")
    }

    @Test
    fun parseTaskPanel_withTaskBehavior_defaultClearBackStackPolicyIsOnHome() {
        val xml = """
            <TaskPanel id="panel_id">
                <TaskBehavior taskProperties="testProp" newTaskLaunchPolicy="testPolicy" />
            </TaskPanel>
        """.trimIndent()

        val panelState = parsePanelState(xml, registerCore = true)

        assertThat(panelState).isNotNull()
        assertThat(panelState.taskBehavior).isNotNull()
        assertThat(panelState.taskBehavior?.clearBackStackPolicy)
                .isEqualTo(TaskBehavior.CLEAR_BACK_STACK_POLICY_ON_HOME)
    }

    @Test
    fun parseTaskPanel_withTaskBehavior_parsesClearBackStackPolicyNever() {
        val xml = """
            <TaskPanel id="panel_id">
                <TaskBehavior taskProperties="testProp" newTaskLaunchPolicy="testPolicy" clearBackStackPolicy="NEVER" />
            </TaskPanel>
        """.trimIndent()

        val panelState = parsePanelState(xml, registerCore = true)

        assertThat(panelState).isNotNull()
        assertThat(panelState.taskBehavior).isNotNull()
        assertThat(panelState.taskBehavior?.clearBackStackPolicy)
                .isEqualTo(TaskBehavior.CLEAR_BACK_STACK_POLICY_NEVER)
    }

    @Test
    fun parseTaskPanel_withTaskBehavior_parsesClearBackStackPolicyOnHome() {
        val xml = """
            <TaskPanel id="panel_id">
                <TaskBehavior taskProperties="testProp" newTaskLaunchPolicy="testPolicy" clearBackStackPolicy="ON_HOME" />
            </TaskPanel>
        """.trimIndent()

        val panelState = parsePanelState(xml, registerCore = true)

        assertThat(panelState).isNotNull()
        assertThat(panelState.taskBehavior).isNotNull()
        assertThat(panelState.taskBehavior?.clearBackStackPolicy)
                .isEqualTo(TaskBehavior.CLEAR_BACK_STACK_POLICY_ON_HOME)
    }

    @Test
    fun parseTaskPanel_withTaskBehavior_parsesClearBackStackPolicyWheneverInvisible() {
        val xml = """
            <TaskPanel id="panel_id">
                <TaskBehavior taskProperties="testProp" newTaskLaunchPolicy="testPolicy" clearBackStackPolicy="WHENEVER_INVISIBLE" />
            </TaskPanel>
        """.trimIndent()

        val panelState = parsePanelState(xml, registerCore = true)

        assertThat(panelState).isNotNull()
        assertThat(panelState.taskBehavior).isNotNull()
        assertThat(panelState.taskBehavior?.clearBackStackPolicy)
                .isEqualTo(TaskBehavior.CLEAR_BACK_STACK_POLICY_WHENEVER_INVISIBLE)
    }

    @Test
    fun parseTaskPanel_withSafeBounds_parsesSafeBounds() {
        val xml = """
            <TaskPanel id="panel_id">
                <Variant id="var">
                    <Bounds left="0" top="0" right="100" bottom="100" />
                    <SafeBounds left="10" top="20" right="30" bottom="40" />
                </Variant>
            </TaskPanel>
        """.trimIndent()

        val panelState = parsePanelState(xml, registerCore = true)

        assertThat(panelState).isNotNull()
        val variant = panelState.getVariant("var")
        assertThat(variant).isNotNull()
        assertThat(variant!!.safeBounds).isEqualTo(android.graphics.Rect(10, 20, 30, 40))
    }

    @Test
    fun parseDecorPanel_parsesSuccessfully() {
        val xml = """
            <DecorPanel id="decor_panel_id">
            </DecorPanel>
        """.trimIndent()

        val panelState = parsePanelState(xml)

        assertThat(panelState).isNotNull()
        assertThat(panelState.id).isEqualTo("decor_panel_id")
        assertThat(panelState.type).isEqualTo(PanelType.DECOR)
    }

    @Test
    fun parseTaskPanel_withXmlController_closesParser() {
        val xml = """
            <TaskPanel id="panel_id" controller="@xml/my_controller">
            </TaskPanel>
        """.trimIndent()

        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))

        // Advance to START_TAG
        var eventType = parser.eventType
        while (eventType != XmlPullParser.START_TAG) {
            eventType = parser.next()
        }

        val mockValueParser = mock(ValueParser::class.java)
        val mockXmlParser = mock(XmlResourceParser::class.java)

        `when`(mockValueParser.parseString(context, "panel_id")).thenReturn("panel_id")
        `when`(
            mockValueParser.parseString(context, "@xml/my_controller")
        ).thenReturn("@xml/my_controller")
        `when`(
            mockValueParser.parseInteger(context, null, android.view.Display.DEFAULT_DISPLAY)
        ).thenReturn(android.view.Display.DEFAULT_DISPLAY)
        `when`(mockValueParser.parseXml(context, "@xml/my_controller")).thenReturn(mockXmlParser)

        // PanelControllerParser will fail to find the <Controller> tag, which tests the finally block
        `when`(mockXmlParser.eventType).thenReturn(XmlPullParser.START_DOCUMENT)
        `when`(mockXmlParser.next()).thenReturn(XmlPullParser.END_DOCUMENT)
        `when`(mockXmlParser.name).thenReturn("InvalidTag")

        val registry = XmlParserRegistry()
        CoreParserModule().registerParsers(registry)

        val parserContext = ParserEnv(context, mockValueParser, registry)
        val panelParser = PanelParser()

        try {
            panelParser.parseTag(parserContext, parser)
        } catch (e: Exception) {
            // Expected to fail parsing controller metadata since it's an empty mock document
        }

        verify(mockXmlParser).close()
    }

    @Test
    @EnableFlags(Flags.FLAG_SCALABLE_UI_MAIN_DISPLAY_CONFIG)
    fun parseTag_displayId_defaultToMain() {
        val xml = """
            <TaskPanel id="test_id">
            </TaskPanel>
        """.trimIndent()
        val mainDisplayId = 2

        val panelState = parsePanelState(xml, displayId = mainDisplayId)

        assertThat(panelState.displayId).isEqualTo(mainDisplayId)
        assertThat(panelState.isMainDisplayConfig).isFalse()
    }

    @Test
    @EnableFlags(Flags.FLAG_SCALABLE_UI_MAIN_DISPLAY_CONFIG)
    fun parseTag_displayId_explicitMain() {
        val xml = """
            <TaskPanel id="test_id" displayId="MAIN">
            </TaskPanel>
        """.trimIndent()
        val mainDisplayId = 2

        val panelState = parsePanelState(xml, displayId = mainDisplayId)

        assertThat(panelState.displayId).isEqualTo(mainDisplayId)
        assertThat(panelState.isMainDisplayConfig).isTrue()
    }

    @Test
    @EnableFlags(Flags.FLAG_SCALABLE_UI_MAIN_DISPLAY_CONFIG)
    fun parseTag_displayId_numericValue() {
        val xml = """
            <TaskPanel id="test_id" displayId="10">
            </TaskPanel>
        """.trimIndent()
        val mainDisplayId = 0

        val panelState = parsePanelState(xml, displayId = mainDisplayId)

        assertThat(panelState.displayId).isEqualTo(10)
        assertThat(panelState.isMainDisplayConfig).isFalse()
    }

    @Test
    fun parseVariant_withExplicitCorner_overridesDefaultCornerRadius() {
        val xml = """
            <TaskPanel id="panel_id">
                <Variant id="base">
                    <Corner radius="24dp" />
                </Variant>
                <Variant id="opened" parent="base" />
            </TaskPanel>
        """.trimIndent()

        val panelState = parsePanelState(xml, registerCore = true)

        val baseVariant = panelState.getVariant("base")!!
        val openedVariant = panelState.getVariant("opened")!!

        assertThat(baseVariant).isNotNull()
        assertThat(baseVariant.cornerRadius.topLeftRadius).isGreaterThan(0)
        assertThat(openedVariant).isNotNull()
        assertThat(openedVariant.cornerRadius.topLeftRadius)
            .isEqualTo(baseVariant.cornerRadius.topLeftRadius)
    }

    @Test
    fun parseVariant_withExplicitChild0Radius_overridesBaseCornerRadius() {
        val xml = """
            <TaskPanel id="panel_id">
                <Variant id="base">
                    <Corner radius="24dp" />
                </Variant>
                <Variant id="opened" parent="base">
                    <Corner radius="0dp" />
                </Variant>
            </TaskPanel>
        """.trimIndent()

        val panelState = parsePanelState(xml, registerCore = true)

        val baseVariant = panelState.getVariant("base")!!
        val openedVariant = panelState.getVariant("opened")!!

        assertThat(baseVariant).isNotNull()
        assertThat(baseVariant.cornerRadius.topLeftRadius).isGreaterThan(0)
        assertThat(openedVariant).isNotNull()
        assertThat(openedVariant.cornerRadius.topLeftRadius).isEqualTo(0)
    }

    @Test
    fun parseVariant_withIndividualCorners_inheritsIndividualCorners() {
        val xml = """
            <TaskPanel id="panel_id">
                <Variant id="base">
                    <Corner radius="10dp" topLeftRadius="5dp" bottomRightRadius="15dp" />
                </Variant>
                <Variant id="opened" parent="base" />
            </TaskPanel>
        """.trimIndent()

        val panelState = parsePanelState(xml, registerCore = true)

        val openedVariant = panelState.getVariant("opened")!!

        assertThat(openedVariant).isNotNull()
        assertThat(openedVariant.cornerRadius.topLeftRadius).isGreaterThan(0)
        assertThat(openedVariant.cornerRadius.bottomRightRadius)
            .isGreaterThan(openedVariant.cornerRadius.topLeftRadius)
    }

    private fun parsePanelState(
        xml: String,
        registerCore: Boolean = false,
        displayId: Int? = null
    ): PanelState {
        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))

        var eventType = parser.eventType
        while (eventType != XmlPullParser.START_TAG) {
            eventType = parser.next()
        }

        val valueParser = ResourceValueParser()
        val registry = XmlParserRegistry()
        if (registerCore) {
            CoreParserModule().registerParsers(registry)
        }

        val parserContext = if (displayId != null) {
            ParserEnv(context, valueParser, registry, displayId)
        } else {
            ParserEnv(context, valueParser, registry)
        }
        val panelParser = PanelParser()
        return panelParser.parseTag(parserContext, parser)
    }
}
