/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.car.scalableui.loader.xml

import android.content.Context
import android.platform.test.annotations.EnableFlags
import android.platform.test.flag.junit.SetFlagsRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.car.scalableui.Flags
import com.android.car.scalableui.loader.xml.parser.ResourceValueParser
import com.android.car.scalableui.loader.xml.parser.SystemBarParser
import com.android.car.scalableui.loader.xml.parser.TransitionParser
import com.android.car.scalableui.loader.xml.parser.XmlChildParser
import com.android.car.scalableui.model.PanelState
import com.android.car.scalableui.model.Variant
import com.android.car.scalableui.unit.R
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException
import org.xmlpull.v1.XmlPullParserFactory

@RunWith(AndroidJUnit4::class)
class SystemBarParserTest {

    @get:Rule
    val mSetFlagsRule = SetFlagsRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    @Test
    fun parseSystemBar_withNegativeZOrder_throwsException() {
        val parser = context.resources.getXml(R.xml.system_bar_invalid_z_order)
        var eventType: Int = parser.eventType
        while (eventType == XmlPullParser.START_DOCUMENT || (eventType == XmlPullParser.TEXT &&
                    parser.isWhitespace())
        ) {
            eventType = parser.next()
        }
        val valueParser = ResourceValueParser()
        val registry = XmlParserRegistry()
        CoreParserModule().registerParsers(registry)

        val parserContext = ParserEnv(context, valueParser, registry)
        val systemBarParser = SystemBarParser()

        val exception = assertThrows(XmlPullParserException::class.java) {
            systemBarParser.parseTag(parserContext, parser)
        }

        assertThat(exception.message).contains("barZOrder must be a positive integer")
    }

    @Test
    fun parseSystemBar_setsContextDisplayId_forChildren() {
        val displayId = 2
        val parser = context.resources.getXml(R.xml.system_bar_top_test)
        var eventType: Int = parser.eventType
        while (eventType == XmlPullParser.START_DOCUMENT || (eventType == XmlPullParser.TEXT &&
                    parser.isWhitespace())
        ) {
            eventType = parser.next()
        }

        val valueParser = ResourceValueParser()
        val registry = XmlParserRegistry()
        CoreParserModule().registerParsers(registry)

        var capturedDisplayId = -1
        val childParser = object : XmlChildParser<PanelState> {
            override fun parse(
                context: ParserEnv,
                parser: XmlPullParser,
                parent: PanelState
            ) {
                capturedDisplayId = context.displayId
                var depth = 1
                while (depth > 0) {
                    when (parser.next()) {
                        XmlPullParser.END_TAG -> depth--
                        XmlPullParser.START_TAG -> depth++
                    }
                }
            }
        }

        val parserContext = ParserEnv(context, valueParser, registry)
        val systemBarParser = SystemBarParser()

        registry.registerChildParser(
            PanelState::class.java,
            TransitionParser.TRANSITIONS_TAG,
            childParser
        )

        systemBarParser.parseTag(parserContext, parser)

        assertThat(capturedDisplayId).isEqualTo(displayId)
    }

    @Test
    fun parseSystemBar_withResourceId_setsDefaultVariantIdName() {
        val xml = """
            <SystemBar id="top" defaultVariant="@id/variant1">
            </SystemBar>
        """.trimIndent()

        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(java.io.StringReader(xml))

        var eventType = parser.eventType
        while (eventType != XmlPullParser.START_TAG) {
            eventType = parser.next()
        }

        val valueParser = ResourceValueParser()
        val registry = XmlParserRegistry()

        val parserContext = ParserEnv(context, valueParser, registry)
        val systemBarParser = SystemBarParser()
        val panelState = systemBarParser.parseTag(parserContext, parser)

        assertThat(panelState).isNotNull()
        panelState.addVariant(
            Variant.Builder("variant1", "variant1").build()
        )
        panelState.resetVariant()
        assertThat(panelState.currentVariant?.idName).isEqualTo("variant1")
    }

    @Test
    fun parseSystemBar_withDragOpenNotification_true_parsesTrue() {
        val xml = """
            <SystemBar id="top" barZOrder="1" type="status" dragOpenNotification="true">
            </SystemBar>
        """.trimIndent()

        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(java.io.StringReader(xml))

        var eventType = parser.eventType
        while (eventType != XmlPullParser.START_TAG) {
            eventType = parser.next()
        }

        val valueParser = ResourceValueParser()
        val registry = XmlParserRegistry()

        val parserContext = ParserEnv(context, valueParser, registry)
        val systemBarParser = SystemBarParser()
        val panelState = systemBarParser.parseTag(parserContext, parser)

        assertThat(panelState).isNotNull()
        val configurations = panelState.panelControllerMetadata?.configurations
        assertThat(configurations).isNotNull()
        val dragOpenAttr = SystemBarParser.DRAG_OPEN_NOTIFICATION_ATTRIBUTE
        assertThat(configurations?.getBoolean(dragOpenAttr)).isTrue()
    }

    @Test
    fun parseSystemBar_withDragCloseNotification_true_parsesTrue() {
        val xml = """
            <SystemBar id="top" barZOrder="1" type="status" dragCloseNotification="true">
            </SystemBar>
        """.trimIndent()

        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(java.io.StringReader(xml))

        var eventType = parser.eventType
        while (eventType != XmlPullParser.START_TAG) {
            eventType = parser.next()
        }

        val valueParser = ResourceValueParser()
        val registry = XmlParserRegistry()

        val parserContext = ParserEnv(context, valueParser, registry)
        val systemBarParser = SystemBarParser()
        val panelState = systemBarParser.parseTag(parserContext, parser)

        assertThat(panelState).isNotNull()
        val configurations = panelState.panelControllerMetadata?.configurations
        assertThat(configurations).isNotNull()
        val dragCloseAttr = SystemBarParser.DRAG_CLOSE_NOTIFICATION_ATTRIBUTE
        assertThat(configurations?.getBoolean(dragCloseAttr)).isTrue()
    }

    @Test
    fun parseSystemBar_withoutDragOpenNotification_defaultsToFalse() {
        val xml = """
            <SystemBar id="top" barZOrder="1" type="status">
            </SystemBar>
        """.trimIndent()

        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(java.io.StringReader(xml))

        var eventType = parser.eventType
        while (eventType != XmlPullParser.START_TAG) {
            eventType = parser.next()
        }

        val valueParser = ResourceValueParser()
        val registry = XmlParserRegistry()

        val parserContext = ParserEnv(context, valueParser, registry)
        val systemBarParser = SystemBarParser()
        val panelState = systemBarParser.parseTag(parserContext, parser)

        assertThat(panelState).isNotNull()
        val configurations = panelState.panelControllerMetadata?.configurations
        assertThat(configurations).isNotNull()
        val dragOpenAttr = SystemBarParser.DRAG_OPEN_NOTIFICATION_ATTRIBUTE
        assertThat(configurations?.getBoolean(dragOpenAttr)).isFalse()
    }

    @Test
    fun parseSystemBar_withoutDragCloseNotification_defaultsToFalse() {
        val xml = """
            <SystemBar id="top" barZOrder="1" type="status">
            </SystemBar>
        """.trimIndent()

        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(java.io.StringReader(xml))

        var eventType = parser.eventType
        while (eventType != XmlPullParser.START_TAG) {
            eventType = parser.next()
        }

        val valueParser = ResourceValueParser()
        val registry = XmlParserRegistry()

        val parserContext = ParserEnv(context, valueParser, registry)
        val systemBarParser = SystemBarParser()
        val panelState = systemBarParser.parseTag(parserContext, parser)

        assertThat(panelState).isNotNull()
        val configurations = panelState.panelControllerMetadata?.configurations
        assertThat(configurations).isNotNull()
        val dragCloseAttr = SystemBarParser.DRAG_CLOSE_NOTIFICATION_ATTRIBUTE
        assertThat(configurations?.getBoolean(dragCloseAttr)).isFalse()
    }

    @Test
    @EnableFlags(Flags.FLAG_SCALABLE_UI_MAIN_DISPLAY_CONFIG)
    fun parseSystemBar_withoutDisplayId_defaultsToMain() {
        val xml = """
            <SystemBar id="test_id">
            </SystemBar>
        """.trimIndent()
        val mainDisplayId = 2

        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(java.io.StringReader(xml))

        // Advance to START_TAG
        var eventType = parser.eventType
        while (eventType != XmlPullParser.START_TAG) {
            eventType = parser.next()
        }

        val valueParser = ResourceValueParser()
        val registry = XmlParserRegistry()

        val parserContext = ParserEnv(context, valueParser, registry, mainDisplayId)
        val systemBarParser = SystemBarParser()
        val panelState = systemBarParser.parseTag(parserContext, parser)

        assertThat(panelState.displayId).isEqualTo(mainDisplayId)
        assertThat(panelState.isMainDisplayConfig).isFalse()
    }

    @Test
    @EnableFlags(Flags.FLAG_SCALABLE_UI_MAIN_DISPLAY_CONFIG)
    fun parseSystemBar_withExplicitMainDisplayId_setsMainDisplayConfig() {
        val xml = """
            <SystemBar id="test_id" displayId="MAIN">
            </SystemBar>
        """.trimIndent()
        val mainDisplayId = 2

        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(java.io.StringReader(xml))

        // Advance to START_TAG
        var eventType = parser.eventType
        while (eventType != XmlPullParser.START_TAG) {
            eventType = parser.next()
        }

        val valueParser = ResourceValueParser()
        val registry = XmlParserRegistry()

        val parserContext = ParserEnv(context, valueParser, registry, mainDisplayId)
        val systemBarParser = SystemBarParser()
        val panelState = systemBarParser.parseTag(parserContext, parser)

        assertThat(panelState.displayId).isEqualTo(mainDisplayId)
        assertThat(panelState.isMainDisplayConfig).isTrue()
    }

    @Test
    @EnableFlags(Flags.FLAG_SCALABLE_UI_MAIN_DISPLAY_CONFIG)
    fun parseSystemBar_withNumericDisplayId_setsDisplayId() {
        val xml = """
            <SystemBar id="test_id" displayId="10">
            </SystemBar>
        """.trimIndent()
        val mainDisplayId = 0

        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(java.io.StringReader(xml))

        // Advance to START_TAG
        var eventType = parser.eventType
        while (eventType != XmlPullParser.START_TAG) {
            eventType = parser.next()
        }

        val valueParser = ResourceValueParser()
        val registry = XmlParserRegistry()

        val parserContext = ParserEnv(context, valueParser, registry, mainDisplayId)
        val systemBarParser = SystemBarParser()
        val panelState = systemBarParser.parseTag(parserContext, parser)

        assertThat(panelState.displayId).isEqualTo(10)
        assertThat(panelState.isMainDisplayConfig).isFalse()
    }
}
