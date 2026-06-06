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

import androidx.annotation.NonNull;

import com.android.car.scalableui.loader.xml.ParserEnv;
import com.android.car.scalableui.loader.xml.XmlPullParserHelper;
import com.android.car.scalableui.model.Scale;
import com.android.car.scalableui.model.Variant;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.IOException;

/** Parser for {@link Scale} tag. */
public class ScaleParser implements XmlChildParser<Variant.Builder> {

    public static final String SCALE_TAG = "Scale";
    public static final String SCALE_X_ATTRIBUTE = "scaleX";
    public static final String SCALE_Y_ATTRIBUTE = "scaleY";

    private static final AttributeMap<Scale.Builder> ATTRIBUTES =
            AttributeMap.<Scale.Builder>builder()
                    .addFloat(SCALE_X_ATTRIBUTE, (builder, value) -> builder.setX(value))
                    .addFloat(SCALE_Y_ATTRIBUTE, (builder, value) -> builder.setY(value))
                    .build();

    @Override
    public void parse(
            @NonNull ParserEnv env,
            @NonNull XmlPullParser parser,
            @NonNull Variant.Builder builder)
            throws XmlPullParserException, IOException {
        parser.require(XmlPullParser.START_TAG, null, SCALE_TAG);

        Scale.Builder scaleBuilder = new Scale.Builder();
        ATTRIBUTES.parse(env, parser, scaleBuilder);

        while (parser.next() != XmlPullParser.END_TAG) {
            XmlPullParserHelper.throwIfUnknownTag(parser);
        }

        builder.setScale(scaleBuilder.build());
    }
}
