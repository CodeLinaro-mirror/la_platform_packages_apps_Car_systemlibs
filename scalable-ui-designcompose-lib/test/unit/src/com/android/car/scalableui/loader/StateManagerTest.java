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

package com.android.car.scalableui.designcompose;

import static com.google.common.truth.Truth.assertThat;
import static com.google.common.truth.Truth.assertWithMessage;

import android.content.Context;
import android.util.Log;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.android.car.scalableui.manager.StateManager;
import com.android.car.scalableui.model.PanelState;
import com.android.car.scalableui.model.Variant;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.List;
import java.util.Optional;

@RunWith(AndroidJUnit4.class)
public class StateManagerTest {
    private static final String TAG = StateManagerTest.class.getSimpleName();

    private Context mContext;

    @Before
    public void setUp() {
        StateManager.clearStates();
        mContext = ApplicationProvider.getApplicationContext();
    }

    @Test
    public void testLoadDcfFile() {
        Log.i(TAG, "testLoadDcfFile");
        String docId = "cydzv1nh1pZBdFmZAbdFQU";
        String filename = "ScalableSystemUi.dcf";
        URL dcfFile = this.getClass().getClassLoader().getResource("src/resources/" + filename);
        assertWithMessage("DCF file " + filename).that(dcfFile).isNotNull();

        try {
            InputStream is = dcfFile.openStream();

            // Check that panels can be loaded from the document
            PanelStateDocLoader loader = new PanelStateDocLoader(mContext);
            List<PanelState> states = loader.loadPanelStates(is, docId);
            assertWithMessage("Failed to load panel states").that(states).isNotNull();
            assertThat(states.size()).isEqualTo(8);

            // Check that the PanelApp exists, and it has the appropriate variants
            Optional<PanelState> element =
                    states.stream().filter(e -> e.getId().equals("panel_app_grid")).findFirst();
            assertThat(element.isPresent()).isTrue();
            PanelState panelApp = element.get();
            assertThat(panelApp).isNotNull();
            assertThat(panelApp.getVariant("#app-grid=closed")).isNotNull();
            assertThat(panelApp.getVariant("#app-grid=drag_close")).isNotNull();
            assertThat(panelApp.getVariant("#app-grid=open")).isNotNull();

            // Check that the current variant is the open3 variant
            Variant closed = panelApp.getVariant("#app-grid=closed");
            assertThat(closed).isEqualTo(panelApp.getCurrentVariant());

            // Check the bounds of one of the variants
            assertThat((float) closed.getBounds().width()).isWithin(1f).of(1080.0f);
            assertThat((float) closed.getBounds().height()).isWithin(1f).of(749.0f);
            assertThat((float) closed.getBounds().left).isWithin(1f).of(0.0f);
            assertThat((float) closed.getBounds().top).isWithin(1f).of(1920.0f);

            // Check other properties of the variant
            assertThat(closed.isVisible()).isFalse();
            assertThat(closed.getAlpha()).isWithin(.01f).of(1.0f);
            assertThat(closed.getLayer()).isEqualTo(100);
        } catch (DocLoadException | IOException e) {
            assertWithMessage("Failed to load doc: " + e).fail();
        }
    }
}
