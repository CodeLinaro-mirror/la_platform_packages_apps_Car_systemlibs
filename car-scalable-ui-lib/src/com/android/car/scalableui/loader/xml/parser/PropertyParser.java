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

import static com.android.car.scalableui.loader.xml.parser.EventParser.EVENT_TAG;
import static com.android.car.scalableui.loader.xml.parser.ParserUtils.getIdName;
import static com.android.car.scalableui.loader.xml.parser.ParserUtils.getNormalizedCondition;

import androidx.annotation.NonNull;

import com.android.car.scalableui.loader.xml.ParserEnv;
import com.android.car.scalableui.loader.xml.XmlPullParserHelper;
import com.android.car.scalableui.model.Event;
import com.android.car.scalableui.model.PanelProperty;
import com.android.car.scalableui.model.PanelPropertyEvent;
import com.android.car.scalableui.model.PanelState;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.IOException;

/**
 * Parser for {@link PanelProperty} elements inside a Panel or DecorPanel.
 */
public class PropertyParser implements XmlChildParser<PanelState> {
    public static final String PROPERTY_TAG = "Property";
    public static final String ENABLE_TAG = "Enable";
    public static final String DISABLE_TAG = "Disable";

    private static final String ID_ATTRIBUTE = "id";
    private static final String DEFAULT_VALUE_ATTRIBUTE = "defaultValue";
    private static final String ON_CONDITION_ATTRIBUTE = "onCondition";

    private static final AttributeMap<PanelProperty.Builder> PROPERTY_ATTRIBUTES =
            AttributeMap.<PanelProperty.Builder>builder()
                    .add(
                            ID_ATTRIBUTE,
                            (env, value, builder) ->
                                    builder.setId(getIdName(env.getContext(), value)))
                    .addBoolean(
                            DEFAULT_VALUE_ATTRIBUTE,
                            PanelProperty.Builder::setDefaultValue)
                    .build();

    @Override
    public void parse(
            @NonNull ParserEnv env, @NonNull XmlPullParser parser, @NonNull PanelState parent)
            throws IOException, XmlPullParserException {
        parser.require(XmlPullParser.START_TAG, null, PROPERTY_TAG);

        PanelProperty.Builder propertyBuilder = new PanelProperty.Builder();
        propertyBuilder.setPanelId(parent.getId());
        PROPERTY_ATTRIBUTES.parse(env, parser, propertyBuilder);

        while (parser.next() != XmlPullParser.END_TAG) {
            if (parser.getEventType() != XmlPullParser.START_TAG) {
                continue;
            }

            if (parser.getName().equals(ENABLE_TAG)) {
                parseEnableOrDisable(env, parser, propertyBuilder, parent.getId(),
                        parent.getDisplayId(), /* isEnable= */ true);
            } else if (parser.getName().equals(DISABLE_TAG)) {
                parseEnableOrDisable(env, parser, propertyBuilder, parent.getId(),
                        parent.getDisplayId(), /* isEnable= */ false);
            } else {
                XmlPullParserHelper.throwIfUnknownTag(parser);
            }
        }

        propertyBuilder.setDisplayId(parent.getDisplayId());
        parent.addProperty(propertyBuilder.build());
    }

    private void parseEnableOrDisable(
            @NonNull ParserEnv env,
            @NonNull XmlPullParser parser,
            @NonNull PanelProperty.Builder builder,
            @NonNull String panelId,
            int displayId,
            boolean isEnable)
            throws IOException, XmlPullParserException {
        String expectedTag = isEnable ? ENABLE_TAG : DISABLE_TAG;
        parser.require(XmlPullParser.START_TAG, null, expectedTag);

        String onConditionAttr = parser.getAttributeValue(null, ON_CONDITION_ATTRIBUTE);
        if (onConditionAttr != null) {
            String normalizedCondition =
                    getNormalizedCondition(env.getContext(), onConditionAttr).trim();
            if (!normalizedCondition.isEmpty()) {
                Event event = new PanelPropertyEvent.Builder(
                        PanelPropertyEvent.PROPERTY_CHANGED_EVENT_ID)
                        .setProperty(normalizedCondition, panelId)
                        .addApplicableDisplay(displayId)
                        .build();
                if (isEnable) {
                    builder.addEnableEvent(event);
                } else {
                    builder.addDisableEvent(event);
                }
            }
        }

        while (parser.next() != XmlPullParser.END_TAG) {
            if (parser.getEventType() != XmlPullParser.START_TAG) {
                continue;
            }

            if (parser.getName().equals(EVENT_TAG)) {
                TagParser<Event> eventParser = env.getRegistry().getParser(EVENT_TAG);
                if (eventParser != null) {
                    Event event = eventParser.parseTag(env, parser);
                    if (isEnable) {
                        builder.addEnableEvent(event);
                    } else {
                        builder.addDisableEvent(event);
                    }
                } else {
                    XmlPullParserHelper.throwIfUnknownTag(parser);
                }
            } else {
                XmlPullParserHelper.throwIfUnknownTag(parser);
            }
        }
    }
}
