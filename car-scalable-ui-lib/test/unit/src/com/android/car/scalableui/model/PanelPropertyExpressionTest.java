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

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.when;

import androidx.test.filters.SmallTest;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.JUnit4;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

@SmallTest
@RunWith(JUnit4.class)
public class PanelPropertyExpressionTest {

    private static final String PANEL_ID = "test_panel";

    @Mock
    private PanelPropertyProvider mProvider;

    @Before
    public void setUp() {
        MockitoAnnotations.initMocks(this);
    }

    @Test
    public void testSingleProperty_true() {
        when(mProvider.isPropertyActive(PANEL_ID, "prop")).thenReturn(true);
        PanelPropertyExpression expr = PanelPropertyExpression.parse("prop", PANEL_ID);
        assertTrue(expr.evaluate(mProvider));
    }

    @Test
    public void testSingleProperty_false() {
        when(mProvider.isPropertyActive(PANEL_ID, "prop")).thenReturn(false);
        PanelPropertyExpression expr = PanelPropertyExpression.parse("prop", PANEL_ID);
        assertFalse(expr.evaluate(mProvider));
    }

    @Test
    public void testNotProperty_true() {
        when(mProvider.isPropertyActive(PANEL_ID, "prop")).thenReturn(false);
        PanelPropertyExpression expr = PanelPropertyExpression.parse("-prop", PANEL_ID);
        assertTrue(expr.evaluate(mProvider));
    }

    @Test
    public void testNotProperty_false() {
        when(mProvider.isPropertyActive(PANEL_ID, "prop")).thenReturn(true);
        PanelPropertyExpression expr = PanelPropertyExpression.parse("-prop", PANEL_ID);
        assertFalse(expr.evaluate(mProvider));
    }

    @Test
    public void testAndExpression_true() {
        when(mProvider.isPropertyActive(PANEL_ID, "prop1")).thenReturn(true);
        when(mProvider.isPropertyActive(PANEL_ID, "prop2")).thenReturn(true);
        PanelPropertyExpression expr = PanelPropertyExpression.parse("prop1,prop2", PANEL_ID);
        assertTrue(expr.evaluate(mProvider));
    }

    @Test
    public void testAndExpression_false() {
        when(mProvider.isPropertyActive(PANEL_ID, "prop1")).thenReturn(true);
        when(mProvider.isPropertyActive(PANEL_ID, "prop2")).thenReturn(false);
        PanelPropertyExpression expr = PanelPropertyExpression.parse("prop1,prop2", PANEL_ID);
        assertFalse(expr.evaluate(mProvider));
    }

    @Test
    public void testOrExpression_true() {
        when(mProvider.isPropertyActive(PANEL_ID, "prop1")).thenReturn(false);
        when(mProvider.isPropertyActive(PANEL_ID, "prop2")).thenReturn(true);
        PanelPropertyExpression expr = PanelPropertyExpression.parse("prop1|prop2", PANEL_ID);
        assertTrue(expr.evaluate(mProvider));
    }

    @Test
    public void testOrExpression_false() {
        when(mProvider.isPropertyActive(PANEL_ID, "prop1")).thenReturn(false);
        when(mProvider.isPropertyActive(PANEL_ID, "prop2")).thenReturn(false);
        PanelPropertyExpression expr = PanelPropertyExpression.parse("prop1|prop2", PANEL_ID);
        assertFalse(expr.evaluate(mProvider));
    }

    @Test
    public void complexExpression_parentheses() {
        // (prop1 | prop2) , -prop3
        when(mProvider.isPropertyActive(PANEL_ID, "prop1")).thenReturn(true);
        when(mProvider.isPropertyActive(PANEL_ID, "prop2")).thenReturn(false);
        when(mProvider.isPropertyActive(PANEL_ID, "prop3")).thenReturn(false);

        PanelPropertyExpression expr =
                PanelPropertyExpression.parse("(prop1|prop2),-prop3", PANEL_ID);
        assertTrue(expr.evaluate(mProvider));
    }

    @Test
    public void parse_dotNotation_resolvesExternalPanelId() {
        String externalPanel = "external_panel";
        String externalProp = "external_property";
        when(mProvider.isPropertyActive(externalPanel, externalProp)).thenReturn(true);

        PanelPropertyExpression expr = PanelPropertyExpression.parse(
                externalPanel + "." + externalProp, PANEL_ID);

        assertTrue(expr.evaluate(mProvider));
    }

    @Test
    public void parse_dotNotation_supportsComplexExpressions() {
        String externalPanel = "external_panel";
        String externalProp = "external_property";

        // Evaluate: local_prop1 AND NOT external_panel.external_property
        when(mProvider.isPropertyActive(PANEL_ID, "local_prop1")).thenReturn(true);
        when(mProvider.isPropertyActive(externalPanel, externalProp)).thenReturn(false);

        PanelPropertyExpression expr = PanelPropertyExpression.parse(
                "local_prop1,-" + externalPanel + "." + externalProp, PANEL_ID);

        assertTrue(expr.evaluate(mProvider));
    }
}
