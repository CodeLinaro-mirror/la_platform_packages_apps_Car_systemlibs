/*
 * Copyright (C) 2025 The Android Open Source Project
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
package com.android.car.scalableui.loader.xml;

import static android.view.Display.DEFAULT_DISPLAY;

import android.content.Context;
import android.content.res.XmlResourceParser;
import android.util.Log;
import android.util.Xml;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.android.car.scalableui.Flags;
import com.android.car.scalableui.loader.xml.parser.ResourceValueParser;
import com.android.car.scalableui.loader.xml.parser.TagParser;
import com.android.car.scalableui.loader.xml.parser.ValueParser;
import com.android.car.scalableui.model.Action;
import com.android.car.scalableui.model.ExternalConfig;
import com.android.car.scalableui.model.PanelState;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.FileInputStream;
import java.io.IOException;
import java.util.List;

/** Loads {@link PanelState} from an xml resource. */
public class XmlModelLoader {
    private static final String TAG = XmlModelLoader.class.getSimpleName();

    private final Context mContext;
    private final XmlParserRegistry mRegistry;
    private final ParserEnv mParserEnv;

    public XmlModelLoader(Context context) {
        this(context, new CoreParserModule());
    }

    public XmlModelLoader(Context context, ParserModule... modules) {
        this(context, new ResourceValueParser(), modules);
    }

    public XmlModelLoader(Context context, ValueParser valueParser, ParserModule... modules) {
        mContext = context;
        mRegistry = new XmlParserRegistry();
        registerParsers(modules);
        mParserEnv = new ParserEnv(mContext, valueParser, mRegistry);
    }

    private void registerParsers(ParserModule... modules) {
        for (ParserModule module : modules) {
            module.registerParsers(mRegistry);
        }
    }

    /** Creates a {@link PanelState} using the given xml resource */
    @Nullable
    public PanelState createPanelState(int resourceId) {
        return createPanelState(resourceId, DEFAULT_DISPLAY);
    }

    /**
     * Creates a {@link PanelState} using the given xml resource and main display ID.
     *
     * @param resourceId    The ID of the xml resource to parse.
     * @param mainDisplayId The ID of the main display to be used during parsing.
     * @return A {@link PanelState} if parsing is successful, {@code null} otherwise.
     */
    @Nullable
    public PanelState createPanelState(int resourceId, int mainDisplayId) {
        int displayId = Flags.scalableUiMainDisplayConfig() ? mainDisplayId : DEFAULT_DISPLAY;
        try (XmlResourceParser parser = mContext.getResources().getXml(resourceId)) {
            ParserEnv envWithDisplay = mParserEnv.withDisplayId(displayId);
            Object result = parseXml(parser, envWithDisplay);
            if (result instanceof PanelState) {
                return (PanelState) result;
            } else {
                Log.e(TAG, "Parsed object is not a PanelState: " + result);
                return null;
            }
        } catch (XmlPullParserException | IOException e) {
            Log.e(TAG, "Error parsing xml", e);
            return null;
        }
    }

    /** Creates a list of {@link Action}s using the given xml resource */
    @Nullable
    @SuppressWarnings("unchecked")
    public List<Action> createActions(int resourceId) {
        try (XmlResourceParser parser = mContext.getResources().getXml(resourceId)) {
            Object result = parseXml(parser, mParserEnv);
            if (result instanceof List) {
                return (List<Action>) result;
            } else {
                Log.e(TAG, "Parsed object is not a List<Action>: " + result);
                return null;
            }
        } catch (XmlPullParserException | IOException e) {
            Log.e(TAG, "Error parsing xml", e);
            return null;
        }
    }

    /** Creates an {@link ExternalConfig} using the given xml resource */
    @Nullable
    public ExternalConfig createExternalConfig(int resourceId) {
        try (XmlResourceParser parser = mContext.getResources().getXml(resourceId)) {
            return toExternalConfig(parseXml(parser, mParserEnv));
        } catch (XmlPullParserException | IOException e) {
            Log.e(TAG, "Error parsing xml resource: " + resourceId, e);
            return null;
        }
    }

    /** Creates an {@link ExternalConfig} using the given xml file path */
    @Nullable
    public ExternalConfig createExternalConfig(@NonNull String filePath) {
        try (FileInputStream fis = new FileInputStream(filePath)) {
            XmlPullParser parser = Xml.newPullParser();
            parser.setInput(fis, null);
            return toExternalConfig(parseXml(parser, mParserEnv));
        } catch (XmlPullParserException | IOException e) {
            Log.e(TAG, "Error parsing xml file: " + filePath, e);
            return null;
        }
    }

    @Nullable
    private ExternalConfig toExternalConfig(Object parsedObject) {
        if (parsedObject == null) {
            return null;
        }
        if (parsedObject instanceof ExternalConfig) {
            return (ExternalConfig) parsedObject;
        } else {
            Log.e(TAG, "Parsed object is not an ExternalConfig: "
                    + parsedObject.getClass().getName());
            return null;
        }
    }

    @Nullable
    private Object parseXml(@NonNull XmlPullParser parser, @NonNull ParserEnv env)
            throws XmlPullParserException, IOException {
        // Consume any START_DOCUMENT, COMMENT, or whitespace events
        int eventType = parser.getEventType();
        while (eventType == XmlPullParser.START_DOCUMENT
                || eventType == XmlPullParser.COMMENT
                || (eventType == XmlPullParser.TEXT && parser.isWhitespace())) {
            eventType = parser.next();
        }

        if (eventType != XmlPullParser.START_TAG) {
            throw new XmlPullParserException(
                    "Unrecognized tag at the beginning: " + parser.getName());
        }

        String tagName = parser.getName();
        TagParser<?> tagParser = mRegistry.getParser(tagName);
        if (tagParser != null) {
            return tagParser.parseTag(env, parser);
        } else {
            throw new XmlPullParserException("No parser registered for tag: " + tagName);
        }
    }
}
