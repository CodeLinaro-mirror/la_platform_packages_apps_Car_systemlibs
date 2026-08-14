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
package com.android.car.scalableui.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

@RunWith(AndroidJUnit4.class)
public class PanelControllerMetadataTest {

    @Test
    public void builder_addConfiguration_multipleValuesYieldsList() {
        PanelControllerMetadata.Builder builder = PanelControllerMetadata.builder("testId");
        builder.addConfiguration("ControllerName", "com.test.Controller");

        builder.addConfiguration("TEST_KEY", "value1");
        builder.addConfiguration("TEST_KEY", "value2");
        builder.addConfiguration("TEST_KEY", "value3");

        PanelControllerMetadata metadata = builder.build();

        List<String> list = metadata.getListConfiguration("TEST_KEY");
        assertNotNull(list);
        assertEquals(3, list.size());
        assertEquals("value1", list.get(0));
        assertEquals("value2", list.get(1));
        assertEquals("value3", list.get(2));
    }

    @Test
    public void builder_addConfiguration_singleValueYieldsStringButListIsStillAccessible() {
        PanelControllerMetadata.Builder builder = PanelControllerMetadata.builder("testId");
        builder.addConfiguration("ControllerName", "com.test.Controller");
        builder.addConfiguration("TEST_KEY", "value1");

        PanelControllerMetadata metadata = builder.build();

        assertEquals("value1", metadata.getStringConfiguration("TEST_KEY"));

        List<String> list = metadata.getListConfiguration("TEST_KEY");
        assertNotNull(list);
        assertEquals(1, list.size());
        assertEquals("value1", list.get(0));
    }

    @Test
    public void getListConfiguration_missingKey_returnsEmptyList() {
        PanelControllerMetadata metadata = PanelControllerMetadata.builder("testId").build();

        List<String> list = metadata.getListConfiguration("NON_EXISTENT_KEY");
        assertNotNull(list);
        assertEquals(0, list.size());
    }

    @Test
    public void equalsAndHashCode_identicalMetadata_returnsTrueAndMatchingHash() {
        PanelControllerMetadata metadata1 = PanelControllerMetadata.builder("testId")
                .addConfiguration("ControllerName", "com.test.Controller")
                .addConfiguration("TEST_KEY", "value1")
                .build();

        PanelControllerMetadata metadata2 = PanelControllerMetadata.builder("testId")
                .addConfiguration("ControllerName", "com.test.Controller")
                .addConfiguration("TEST_KEY", "value1")
                .build();

        assertEquals(metadata1, metadata2);
        assertEquals(metadata1.hashCode(), metadata2.hashCode());
    }

    @Test
    public void equalsAndHashCode_identicalMetadataWithBreakPoints_returnsTrueAndMatchingHash() {
        BreakPoint bp1 = new BreakPoint.Builder(100, "EVENT_A").build();
        BreakPoint bp2 = new BreakPoint.Builder(100, "EVENT_A").build();

        PanelControllerMetadata metadata1 = PanelControllerMetadata.builder("testId")
                .addBreakPoint(bp1)
                .build();
        PanelControllerMetadata metadata2 = PanelControllerMetadata.builder("testId")
                .addBreakPoint(bp2)
                .build();

        assertEquals(metadata1, metadata2);
        assertEquals(metadata1.hashCode(), metadata2.hashCode());
    }

    @Test
    public void equalsAndHashCode_bundleWithArrayValues_returnsTrueAndMatchingHash() {
        android.os.Bundle bundle1 = new android.os.Bundle();
        bundle1.putStringArray("ARRAY_KEY", new String[]{"val1", "val2"});
        bundle1.putIntArray("INT_ARRAY_KEY", new int[]{1, 2, 3});

        android.os.Bundle bundle2 = new android.os.Bundle();
        bundle2.putStringArray("ARRAY_KEY", new String[]{"val1", "val2"});
        bundle2.putIntArray("INT_ARRAY_KEY", new int[]{1, 2, 3});

        PanelControllerMetadata metadata1 = new PanelControllerMetadata(
                "testId", java.util.List.of(), bundle1);
        PanelControllerMetadata metadata2 = new PanelControllerMetadata(
                "testId", java.util.List.of(), bundle2);

        assertEquals(metadata1, metadata2);
        assertEquals(metadata1.hashCode(), metadata2.hashCode());
    }

    @Test
    public void equals_differentBreakPoints_returnsFalse() {
        BreakPoint bp1 = new BreakPoint.Builder(100, "EVENT_A").build();
        BreakPoint bp2 = new BreakPoint.Builder(200, "EVENT_A").build();

        PanelControllerMetadata metadata1 = PanelControllerMetadata.builder("testId")
                .addBreakPoint(bp1)
                .build();
        PanelControllerMetadata metadata2 = PanelControllerMetadata.builder("testId")
                .addBreakPoint(bp2)
                .build();

        org.junit.Assert.assertNotEquals(metadata1, metadata2);
    }
}
