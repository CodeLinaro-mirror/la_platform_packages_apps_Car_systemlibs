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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.test.filters.SmallTest;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;

@SmallTest
@RunWith(JUnit4.class)
public class PanelPropertyTest {

    private static final String PROPERTY_ID = "test_property";
    private static final String PANEL_ID = "test_panel";
    private static final int DISPLAY_ID = 0;

    @Test
    public void testPropertyCreation() {
        PanelProperty property = new PanelProperty.Builder()
                .setId(PROPERTY_ID)
                .setPanelId(PANEL_ID)
                .setDisplayId(DISPLAY_ID)
                .setDefaultValue(false)
                .build();

        assertEquals(PROPERTY_ID, property.getId());
        assertEquals(PANEL_ID, property.getPanelId());
        assertEquals(DISPLAY_ID, property.getDisplayId());
        assertFalse(property.getDefaultValue());
        assertFalse(property.isActive());
    }

    @Test
    public void testCopyConstructor() {
        PanelProperty original = new PanelProperty.Builder()
                .setId(PROPERTY_ID)
                .setPanelId(PANEL_ID)
                .setDisplayId(DISPLAY_ID)
                .setDefaultValue(true)
                .build();
        original.setActive(false);

        PanelProperty copy = new PanelProperty(original);
        assertEquals(original.getId(), copy.getId());
        assertEquals(original.getPanelId(), copy.getPanelId());
        assertEquals(original.getDisplayId(), copy.getDisplayId());
        assertTrue(copy.getDefaultValue());
        assertFalse(copy.isActive()); // State should match active state of original, not default
    }

    @Test
    public void testHandleEvent_enable() {
        Event enableEvent = new Event.Builder("ENABLE_EVENT").build();
        PanelProperty property = new PanelProperty.Builder()
                .setId(PROPERTY_ID)
                .setPanelId(PANEL_ID)
                .setDisplayId(DISPLAY_ID)
                .setDefaultValue(false)
                .addEnableEvent(enableEvent)
                .build();

        PanelPropertyEvent change = property.handleEvent(enableEvent);
        assertNotNull(change);
        assertTrue(property.isActive());
        assertEquals(PanelPropertyEvent.PROPERTY_CHANGED_EVENT_ID, change.getId());
    }

    @Test
    public void testHandleEvent_disable() {
        Event disableEvent = new Event.Builder("DISABLE_EVENT").build();
        PanelProperty property = new PanelProperty.Builder()
                .setId(PROPERTY_ID)
                .setPanelId(PANEL_ID)
                .setDisplayId(DISPLAY_ID)
                .setDefaultValue(true)
                .addDisableEvent(disableEvent)
                .build();

        PanelPropertyEvent change = property.handleEvent(disableEvent);
        assertNotNull(change);
        assertFalse(property.isActive());
    }

    @Test
    public void testHandleEvent_noChange_returnsNull() {
        Event enableEvent = new Event.Builder("ENABLE_EVENT").build();
        PanelProperty property = new PanelProperty.Builder()
                .setId(PROPERTY_ID)
                .setPanelId(PANEL_ID)
                .setDisplayId(DISPLAY_ID)
                .setDefaultValue(true) // Already true
                .addEnableEvent(enableEvent)
                .build();

        PanelPropertyEvent change = property.handleEvent(enableEvent);
        assertNull(change); // Value didn't change, should return null
        assertTrue(property.isActive());
    }

    @Test
    public void testHandleEvent_disableTakesPriority() {
        Event triggerEvent = new Event.Builder("TRIGGER_EVENT").build();
        PanelProperty property = new PanelProperty.Builder()
                .setId(PROPERTY_ID)
                .setPanelId(PANEL_ID)
                .setDisplayId(DISPLAY_ID)
                .setDefaultValue(true)
                .addEnableEvent(triggerEvent)
                .addDisableEvent(triggerEvent) // Same event triggers both
                .build();

        // If the same event triggers both, disable should take priority
        property.handleEvent(triggerEvent);
        assertFalse(property.isActive());
    }

    @Test
    public void testHandleEvent_disableTakesPriority_initialFalse() {
        Event triggerEvent = new Event.Builder("TRIGGER_EVENT").build();
        PanelProperty property = new PanelProperty.Builder()
                .setId(PROPERTY_ID)
                .setPanelId(PANEL_ID)
                .setDisplayId(DISPLAY_ID)
                .setDefaultValue(false)
                .addEnableEvent(triggerEvent)
                .addDisableEvent(triggerEvent)
                .build();

        PanelPropertyEvent change = property.handleEvent(triggerEvent);
        assertNull(change);
        assertFalse(property.isActive());
    }

    @Test(expected = UnsupportedOperationException.class)
    public void testGetEnableEvents_returnsUnmodifiableList() {
        PanelProperty property = new PanelProperty.Builder()
                .setId(PROPERTY_ID)
                .setPanelId(PANEL_ID)
                .build();
        property.getEnableEvents().add(new Event.Builder("EVENT").build());
    }

    @Test(expected = UnsupportedOperationException.class)
    public void testGetDisableEvents_returnsUnmodifiableList() {
        PanelProperty property = new PanelProperty.Builder()
                .setId(PROPERTY_ID)
                .setPanelId(PANEL_ID)
                .build();
        property.getDisableEvents().add(new Event.Builder("EVENT").build());
    }

    @Test
    public void testBuilder_addEnableAndDisableEvents() {
        Event enableEvent = new Event.Builder("ENABLE_ACTION").build();
        Event disableEvent = new Event.Builder("DISABLE_ACTION").build();

        PanelProperty property = new PanelProperty.Builder()
                .setId(PROPERTY_ID)
                .setPanelId(PANEL_ID)
                .addEnableEvent(enableEvent)
                .addDisableEvent(disableEvent)
                .build();

        assertEquals(1, property.getEnableEvents().size());
        assertEquals(enableEvent, property.getEnableEvents().get(0));

        assertEquals(1, property.getDisableEvents().size());
        assertEquals(disableEvent, property.getDisableEvents().get(0));
    }
}
