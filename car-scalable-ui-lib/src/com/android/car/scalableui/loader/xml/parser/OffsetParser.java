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
import com.android.car.scalableui.model.Bounds;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.IOException;

/** Parser for {@code <Offset>} embedded tags under bounds. */
public class OffsetParser implements XmlChildParser<Bounds.Builder> {

    public static final String OFFSET_TAG = "Offset";
    public static final String LEFT_ATTRIBUTE = "left";
    public static final String TOP_ATTRIBUTE = "top";
    public static final String RIGHT_ATTRIBUTE = "right";
    public static final String BOTTOM_ATTRIBUTE = "bottom";

    private static final AttributeMap<Bounds.Builder> ATTRIBUTES =
            AttributeMap.<Bounds.Builder>builder()
                    .add(
                            LEFT_ATTRIBUTE,
                            (env, value, builder) -> {
                                Integer v =
                                        ParserUtils.parseDimensionPixelSize(
                                                env.getContext(),
                                                env.getValueParser(),
                                                value,
                                                env.getDisplayId(),
                                                true);
                                if (v != null) {
                                    builder.addLeftOffset(v);
                                }
                            })
                    .add(
                            TOP_ATTRIBUTE,
                            (env, value, builder) -> {
                                Integer v =
                                        ParserUtils.parseDimensionPixelSize(
                                                env.getContext(),
                                                env.getValueParser(),
                                                value,
                                                env.getDisplayId(),
                                                false);
                                if (v != null) {
                                    builder.addTopOffset(v);
                                }
                            })
                    .add(
                            RIGHT_ATTRIBUTE,
                            (env, value, builder) -> {
                                Integer v =
                                        ParserUtils.parseDimensionPixelSize(
                                                env.getContext(),
                                                env.getValueParser(),
                                                value,
                                                env.getDisplayId(),
                                                true);
                                if (v != null) {
                                    builder.addRightOffset(v);
                                }
                            })
                    .add(
                            BOTTOM_ATTRIBUTE,
                            (env, value, builder) -> {
                                Integer v =
                                        ParserUtils.parseDimensionPixelSize(
                                                env.getContext(),
                                                env.getValueParser(),
                                                value,
                                                env.getDisplayId(),
                                                false);
                                if (v != null) {
                                    builder.addBottomOffset(v);
                                }
                            })
                    .build();

    @Override
    public void parse(
            @NonNull ParserEnv env,
            @NonNull XmlPullParser parser,
            @NonNull Bounds.Builder builder)
            throws XmlPullParserException, IOException {
        parser.require(XmlPullParser.START_TAG, null, OFFSET_TAG);

        ATTRIBUTES.parse(env, parser, builder);

        while (parser.next() != XmlPullParser.END_TAG) {
            XmlPullParserHelper.throwIfUnknownTag(parser);
        }
    }
}
