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
import android.graphics.Rect;
import android.util.Xml;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.android.car.scalableui.loader.xml.CoreParserModule;
import com.android.car.scalableui.loader.xml.ParserEnv;
import com.android.car.scalableui.loader.xml.XmlParserRegistry;
import com.android.car.scalableui.model.Bounds;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

@RunWith(AndroidJUnit4.class)
public class BoundsParserTest {

    private ParserEnv mContext;
    private BoundsParser mParser;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        XmlParserRegistry registry = new XmlParserRegistry();
        new CoreParserModule().registerParsers(registry);
        mContext = new ParserEnv(context, new ResourceValueParser(), registry);
        mParser = new BoundsParser();
    }

    @Test
    public void parse_onlyAttributes_succeeds() throws Exception {
        String xml = "<Bounds left=\"10\" top=\"20\" right=\"30\" bottom=\"40\" "
                + "leftOffset=\"5\" topOffset=\"5\" rightOffset=\"5\" bottomOffset=\"5\" />";

        XmlPullParser parser = createParser(xml);
        parser.nextTag();

        Bounds bounds = mParser.parseTag(mContext, parser);
        Rect rect = bounds.getRect();

        assertThat(rect.left).isEqualTo(15); // 10 + 5
        assertThat(rect.top).isEqualTo(25);  // 20 + 5
        assertThat(rect.right).isEqualTo(25); // 30 - 5
        assertThat(rect.bottom).isEqualTo(35); // 40 - 5
    }

    @Test
    public void parse_onlyNestedOffsets_succeeds() throws Exception {
        String xml =
                """
                <Bounds left="10" top="20" right="30" bottom="40">
                    <Offset left="5" top="2" right="1" bottom="3"/>
                    <Offset left="3" top="4" right="4" bottom="2"/>
                </Bounds>""";

        XmlPullParser parser = createParser(xml);
        parser.nextTag();

        Bounds bounds = mParser.parseTag(mContext, parser);
        Rect rect = bounds.getRect();

        assertThat(rect.left).isEqualTo(18); // 10 + 5 + 3
        assertThat(rect.top).isEqualTo(26);  // 20 + 2 + 4
        assertThat(rect.right).isEqualTo(25); // 30 - 1 - 4
        assertThat(rect.bottom).isEqualTo(35); // 40 - 3 - 2
    }

    @Test
    public void parse_mixedAttributesAndNestedOffsets_succeeds() throws Exception {
        String xml =
                """
                <Bounds left="10" top="20" right="30" bottom="40" leftOffset="10">
                    <Offset left="5" top="5" right="5" bottom="5"/>
                </Bounds>""";

        XmlPullParser parser = createParser(xml);
        parser.nextTag();

        Bounds bounds = mParser.parseTag(mContext, parser);
        Rect rect = bounds.getRect();

        assertThat(rect.left).isEqualTo(25); // 10 + 10 + 5
        assertThat(rect.top).isEqualTo(25);  // 20 + 5
        assertThat(rect.right).isEqualTo(25); // 30 - 5
        assertThat(rect.bottom).isEqualTo(35); // 40 - 5
    }

    private XmlPullParser createParser(String xml) throws XmlPullParserException, IOException {
        XmlPullParser parser = Xml.newPullParser();
        parser.setInput(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)), null);
        return parser;
    }
}
