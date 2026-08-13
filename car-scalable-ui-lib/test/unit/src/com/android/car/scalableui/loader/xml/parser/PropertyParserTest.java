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

package com.android.car.scalableui.loader.xml.parser;

import static com.google.common.truth.Truth.assertThat;

import android.content.Context;
import android.util.Xml;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.android.car.scalableui.loader.xml.ParserEnv;
import com.android.car.scalableui.loader.xml.XmlParserRegistry;
import com.android.car.scalableui.model.PanelProperty;
import com.android.car.scalableui.model.PanelPropertyEvent;
import com.android.car.scalableui.model.PanelState;
import com.android.car.scalableui.model.PanelType;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.xmlpull.v1.XmlPullParser;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collection;

@RunWith(AndroidJUnit4.class)
public class PropertyParserTest {

    private ParserEnv mEnv;
    private PropertyParser mParser;
    private PanelState mPanelState;

    @Before
    public void setUp() {
        Context androidContext = ApplicationProvider.getApplicationContext();
        XmlParserRegistry registry = new XmlParserRegistry();
        registry.registerParser(EventParser.EVENT_TAG, new EventParser());
        mEnv = new ParserEnv(androidContext, new ResourceValueParser(), registry);
        mParser = new PropertyParser();
        mPanelState = new PanelState("test_panel", PanelType.SYSTEM_BAR);
    }

    @Test
    public void parse_validProperty_succeeds() throws Exception {
        String xml = "<Property id=\"open\" defaultValue=\"false\">\n"
                + "    <Enable>\n"
                + "        <Event id=\"test_event_enable\"/>\n"
                + "    </Enable>\n"
                + "    <Disable>\n"
                + "        <Event id=\"test_event_disable\"/>\n"
                + "    </Disable>\n"
                + "</Property>";

        XmlPullParser xmlParser = createParser(xml);
        xmlParser.nextTag(); // Move to start tag

        mParser.parse(mEnv, xmlParser, mPanelState);

        Collection<PanelProperty> properties = mPanelState.getProperties();
        assertThat(properties).hasSize(1);
        PanelProperty property = properties.iterator().next();
        assertThat(property.getId()).isEqualTo("open");
        assertThat(property.getDefaultValue()).isFalse();

        assertThat(property.getEnableEvents()).hasSize(1);
        assertThat(property.getEnableEvents().get(0).getId()).isEqualTo("test_event_enable");

        assertThat(property.getDisableEvents()).hasSize(1);
        assertThat(property.getDisableEvents().get(0).getId()).isEqualTo("test_event_disable");
    }

    @Test
    public void parse_propertyWithResourceId_succeeds() throws Exception {
        String xml = "<Property id=\"@+id/my_property\" defaultValue=\"true\">\n"
                + "    <Enable>\n"
                + "        <Event id=\"test_event_enable\"/>\n"
                + "    </Enable>\n"
                + "</Property>";

        XmlPullParser xmlParser = createParser(xml);
        xmlParser.nextTag();

        mParser.parse(mEnv, xmlParser, mPanelState);

        Collection<PanelProperty> properties = mPanelState.getProperties();
        assertThat(properties).hasSize(1);
        PanelProperty property = properties.iterator().next();
        assertThat(property.getId()).isEqualTo("my_property");
        assertThat(property.getDefaultValue()).isTrue();
    }

    @Test
    public void parse_onConditionWithResourceIds_normalizesExpression() throws Exception {
        String xml = "<Property id=\"@id/my_property\" defaultValue=\"false\">\n"
                + "    <Enable onCondition=\"@id/my_panel.@id/other_property\"/>\n"
                + "    <Disable onCondition=\"-@id/other_panel.@id/prop1, @id/prop2\"/>\n"
                + "</Property>";

        XmlPullParser xmlParser = createParser(xml);
        xmlParser.nextTag();

        mParser.parse(mEnv, xmlParser, mPanelState);

        PanelProperty property = mPanelState.getProperties().iterator().next();
        assertThat(property.getId()).isEqualTo("my_property");

        assertThat(property.getEnableEvents()).hasSize(1);
        PanelPropertyEvent enableEvent = (PanelPropertyEvent) property.getEnableEvents().get(0);
        assertThat(enableEvent.getProperty()).isNotNull();

        assertThat(property.getDisableEvents()).hasSize(1);
        PanelPropertyEvent disableEvent = (PanelPropertyEvent) property.getDisableEvents().get(0);
        assertThat(disableEvent.getProperty()).isNotNull();
    }

    @Test
    public void parse_emptyOnCondition_ignoresCondition() throws Exception {
        String xml = "<Property id=\"my_property\">\n"
                + "    <Enable onCondition=\"   \"/>\n"
                + "</Property>";
        XmlPullParser xmlParser = createParser(xml);
        xmlParser.nextTag();

        mParser.parse(mEnv, xmlParser, mPanelState);

        PanelProperty property = mPanelState.getProperties().iterator().next();
        assertThat(property.getEnableEvents()).isEmpty();
    }

    private XmlPullParser createParser(String xml) throws Exception {
        XmlPullParser parser = Xml.newPullParser();
        parser.setInput(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)), null);
        return parser;
    }
}
