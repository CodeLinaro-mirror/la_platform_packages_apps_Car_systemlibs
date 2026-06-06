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
import com.android.car.scalableui.model.LinearOffset;
import com.android.car.scalableui.model.RectOffset;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.IOException;

/**
 * Parser for {@code <Offset>} embedded tags under supporting tags (bounds, insets,
 * and breakpoints).
 */
public class OffsetParser {

    public static final String OFFSET_TAG = "Offset";
    public static final String LEFT_ATTRIBUTE = "left";
    public static final String TOP_ATTRIBUTE = "top";
    public static final String RIGHT_ATTRIBUTE = "right";
    public static final String BOTTOM_ATTRIBUTE = "bottom";
    public static final String START_ATTRIBUTE = "start";
    public static final String END_ATTRIBUTE = "end";

    private static final AttributeMap<RectOffset.Builder> RECT_ATTRIBUTES =
            AttributeMap.<RectOffset.Builder>builder()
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

    private static final AttributeMap<LinearOffset.Builder> LINEAR_ATTRIBUTES =
            AttributeMap.<LinearOffset.Builder>builder()
                    .add(
                            START_ATTRIBUTE,
                            (env, value, builder) -> {
                                Integer v =
                                        ParserUtils.parseDimensionPixelSize(
                                                env.getContext(),
                                                env.getValueParser(),
                                                value,
                                                env.getDisplayId(),
                                                true);
                                if (v != null) {
                                    builder.addStartOffset(v);
                                }
                            })
                    .add(
                            END_ATTRIBUTE,
                            (env, value, builder) -> {
                                Integer v =
                                        ParserUtils.parseDimensionPixelSize(
                                                env.getContext(),
                                                env.getValueParser(),
                                                value,
                                                env.getDisplayId(),
                                                false);
                                if (v != null) {
                                    builder.addEndOffset(v);
                                }
                            })
                    .build();

    /** Parser for rect-based offsets */
    public static class ForRect implements XmlChildParser<RectOffset.Builder> {
        @Override
        public void parse(
                @NonNull ParserEnv env,
                @NonNull XmlPullParser parser,
                @NonNull RectOffset.Builder builder)
                throws XmlPullParserException, IOException {

            parser.require(XmlPullParser.START_TAG, null, OFFSET_TAG);
            RECT_ATTRIBUTES.parse(env, parser, builder);

            while (parser.next() != XmlPullParser.END_TAG) {
                XmlPullParserHelper.throwIfUnknownTag(parser);
            }
        }
    }

    /** Parser for linear-based offsets */
    public static class ForLinear implements XmlChildParser<LinearOffset.Builder> {
        @Override
        public void parse(
                @NonNull ParserEnv env,
                @NonNull XmlPullParser parser,
                @NonNull LinearOffset.Builder builder)
                throws XmlPullParserException, IOException {

            parser.require(XmlPullParser.START_TAG, null, OFFSET_TAG);
            LINEAR_ATTRIBUTES.parse(env, parser, builder);

            while (parser.next() != XmlPullParser.END_TAG) {
                XmlPullParserHelper.throwIfUnknownTag(parser);
            }
        }
    }
}
