/*
 * Copyright (C) 2025 The Android Open Source Project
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
import android.view.Gravity
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.car.scalableui.Flags
import com.android.car.scalableui.loader.xml.parser.HunPanelParser
import com.android.car.scalableui.loader.xml.parser.ResourceValueParser
import com.android.car.scalableui.model.Event
import com.android.car.scalableui.model.GravityVariant
import com.android.car.scalableui.model.HunState
import com.android.car.scalableui.unit.R
import com.google.common.truth.Truth.assertThat
import java.io.IOException
import java.io.StringReader
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException
import org.xmlpull.v1.XmlPullParserFactory

@RunWith(AndroidJUnit4::class)
class HunPanelParserTest {

    @get:Rule
    val mSetFlagsRule = SetFlagsRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    @Test
    @Throws(IOException::class, XmlPullParserException::class)
    fun parseHun_fromXmlResource_parsesCorrectly() {
        val parser = context.resources.getXml(R.xml.hun_panel_test)
        var eventType: Int = parser.getEventType()
        while (eventType == XmlPullParser.START_DOCUMENT || (eventType == XmlPullParser.TEXT &&
                    parser.isWhitespace())
        ) {
            eventType = parser.next()
        }
        val valueParser = ResourceValueParser()
        val registry = XmlParserRegistry()
        CoreParserModule().registerParsers(registry)

        val parserContext = ParserEnv(context, valueParser, registry)
        val hunTagParser = HunPanelParser()
        val hunState = hunTagParser.parseTag(parserContext, parser) as HunState

        assertThat(hunState).isNotNull()
        assertThat(hunState.id).isEqualTo("_Hun_Panel")
        assertThat(hunState.currentVariant?.idName).isEqualTo("variant2")

        val variant1 = hunState.getVariant("@" + R.id.variant1) as GravityVariant?
        assertThat(variant1).isNotNull()
        assertThat(variant1?.isVisible).isTrue()
        assertThat(variant1?.gravity).isEqualTo(Gravity.TOP)
        assertThat(variant1?.decors).isNotEmpty()

        val variant2 = hunState.getVariant("@" + R.id.variant2) as GravityVariant?
        assertThat(variant2).isNotNull()
        assertThat(variant2?.isVisible).isFalse()
        assertThat(variant2?.gravity).isEqualTo(Gravity.TOP)
        assertThat(variant2?.decors).isEmpty()

        val event1 = Event.Builder("event1").build()
        val transition1 = hunState.getTransition(event1)
        assertThat(transition1).isNotNull()
        assertThat(transition1?.toVariant?.idName).isEqualTo("variant1")

        val event2 = Event.Builder("event2").build()
        val transition2 = hunState.getTransition(event2)
        assertThat(transition2).isNotNull()
        assertThat(transition2?.toVariant?.idName).isEqualTo("variant2")
    }

    @Test
    fun parseHun_withResourceId_setsDefaultVariantIdName() {
        val xml = """
            <HunPanel id="_Hun_Panel" defaultVariant="@+id/variant1">
            </HunPanel>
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
        val hunTagParser = HunPanelParser()
        val hunState = hunTagParser.parseTag(parserContext, parser) as HunState

        assertThat(hunState).isNotNull()
        hunState.addVariant(GravityVariant.Builder("variant1", "variant1").build())
        hunState.resetVariant()
        assertThat(hunState.currentVariant?.idName).isEqualTo("variant1")
    }

    @Test
    @EnableFlags(Flags.FLAG_SCALABLE_UI_MAIN_DISPLAY_CONFIG)
    fun parseHun_withoutDisplayId_defaultsToMain() {
        val xml = """
            <HunPanel id="_Hun_Panel">
            </HunPanel>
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
        val hunTagParser = HunPanelParser()
        val hunState = hunTagParser.parseTag(parserContext, parser)

        assertThat(hunState.displayId).isEqualTo(mainDisplayId)
        assertThat(hunState.isMainDisplayConfig).isFalse()
    }

    @Test
    @EnableFlags(Flags.FLAG_SCALABLE_UI_MAIN_DISPLAY_CONFIG)
    fun parseHun_withExplicitMainDisplayId_setsMainDisplayConfig() {
        val xml = """
            <HunPanel id="_Hun_Panel" displayId="MAIN">
            </HunPanel>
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
        val hunTagParser = HunPanelParser()
        val hunState = hunTagParser.parseTag(parserContext, parser)

        assertThat(hunState.displayId).isEqualTo(mainDisplayId)
        assertThat(hunState.isMainDisplayConfig).isTrue()
    }

    @Test
    @EnableFlags(Flags.FLAG_SCALABLE_UI_MAIN_DISPLAY_CONFIG)
    fun parseHun_withNumericDisplayId_setsDisplayId() {
        val xml = """
            <HunPanel id="_Hun_Panel" displayId="10">
            </HunPanel>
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
        val hunTagParser = HunPanelParser()
        val hunState = hunTagParser.parseTag(parserContext, parser)

        assertThat(hunState.displayId).isEqualTo(10)
        assertThat(hunState.isMainDisplayConfig).isFalse()
    }
}
