/*
 * Copyright (C) 2025 The Android Open Source Project.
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

import static com.android.car.scalableui.loader.xml.parser.SystemBarParser.BAR_Z_ORDER_ATTRIBUTE;
import static com.android.car.scalableui.loader.xml.parser.SystemBarParser.HIDE_FOR_KEYBOARD_ATTRIBUTE;
import static com.android.car.scalableui.loader.xml.parser.SystemBarParser.TYPE_ATTRIBUTE;

import static com.google.common.truth.Truth.assertThat;

import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.res.Resources;
import android.platform.test.annotations.EnableFlags;
import android.platform.test.flag.junit.CheckFlagsRule;
import android.platform.test.flag.junit.DeviceFlagsValueProvider;
import android.platform.test.flag.junit.SetFlagsRule;
import android.util.DisplayMetrics;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.android.car.scalableui.Flags;
import com.android.car.scalableui.loader.xml.XmlModelLoader;
import com.android.car.scalableui.unit.R;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Collections;

@RunWith(AndroidJUnit4.class)
public class PanelStateTest {

    @Rule
    public final CheckFlagsRule mCheckFlagsRule = DeviceFlagsValueProvider.createCheckFlagsRule();

    @Rule
    public final SetFlagsRule mSetFlagsRule = new SetFlagsRule();

    private static final String TEST_PANEL_ID = "TEST_PANEL_ID";
    private static final String VARIANT1 = "variant1";
    private static final String VARIANT2 = "variant2";
    private static final Event TEST_EVENT = new Event("TEST_EVENT");
    private static final Role DEFAULT_ROLE = new Role.Builder().setLayoutId(1).build();

    private Context mContext;

    @Before
    public void setUp() {
        mContext = ApplicationProvider.getApplicationContext();
    }

    @Test
    public void testPanelStateCreation() {
        PanelState panelState = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        assertThat(panelState.getId()).isEqualTo(TEST_PANEL_ID);
    }

    @Test
    public void testLoadFromXmlResource_taskPanel() {
        XmlModelLoader loader = new XmlModelLoader(mContext);
        PanelState panelState = loader.createPanelState(R.xml.task_panel_test);
        Role defaultRole = new Role.Builder().setIsDefault(true).build();
        panelState.setRole(defaultRole);

        assertThat(panelState.getId()).isEqualTo("panel_id");
        assertTrue(panelState.getRole().isDefault());
        assertThat(panelState.getType()).isEqualTo(PanelType.TASK);
        assertThat(panelState.getCurrentVariant().getId()).isEqualTo("@" + R.id.variant1);
        Variant variant2 = panelState.getVariant("@" + R.id.variant2);
        assertThat(variant2.getLayer()).isEqualTo(100);
        assertThat(variant2.getAlpha()).isEqualTo(0.8f);
        assertThat(variant2.getInsets()).isNotNull();
    }

    @Test
    public void testLoadFromXmlResource_decorPanel() {
        XmlModelLoader loader = new XmlModelLoader(mContext);
        PanelState panelState = loader.createPanelState(R.xml.decor_panel_test);

        assertThat(panelState.getId()).isEqualTo("panel_id");
        assertThat(panelState.getType()).isEqualTo(PanelType.DECOR);
        assertThat(panelState.getCurrentVariant().getId()).isEqualTo("@" + R.id.variant1);
        Variant variant2 = panelState.getVariant("@" + R.id.variant2);
        assertThat(variant2.getLayer()).isEqualTo(100);
        assertThat(variant2.getAlpha()).isEqualTo(0.8f);
        assertThat(variant2.getInsets()).isNotNull();
    }

    @Test
    public void testLoadFromXmlResource_systemBar_top() {
        XmlModelLoader loader = new XmlModelLoader(mContext);
        PanelState panelState = loader.createPanelState(R.xml.system_bar_top_test);

        DisplayMetrics displayMetrics = Resources.getSystem().getDisplayMetrics();
        assertThat(panelState.getId()).isEqualTo("top");
        assertThat(panelState.getRole()).isNull();
        assertThat(
                        panelState
                                .getPanelControllerMetadata()
                                .getConfigurations()
                                .getInt(BAR_Z_ORDER_ATTRIBUTE))
                .isEqualTo(11);
        assertThat(
                        panelState
                                .getPanelControllerMetadata()
                                .getConfigurations()
                                .getString(TYPE_ATTRIBUTE))
                .isEqualTo("status");
        assertThat(
                        panelState
                                .getPanelControllerMetadata()
                                .getConfigurations()
                                .getBoolean(HIDE_FOR_KEYBOARD_ATTRIBUTE))
                .isFalse();
        assertThat(panelState.getCurrentVariant().getBounds().top).isEqualTo(0);
        assertThat(panelState.getCurrentVariant().getBounds().left).isEqualTo(0);
        assertThat(panelState.getCurrentVariant().getBounds().right)
                .isEqualTo(displayMetrics.widthPixels);
        assertThat(panelState.getCurrentVariant().getBounds().bottom).isEqualTo(50);
        assertThat(panelState.getCurrentVariant().getId()).isEqualTo("@" + R.id.variant1);
        Variant variant2 = panelState.getVariant("@" + R.id.variant2);
        assertThat(variant2.getAlpha()).isEqualTo(1.0f);
        assertThat(variant2.getInsets()).isNotNull();
    }

    @Test
    public void testLoadFromXmlResource_systemBar_bottom() {
        XmlModelLoader loader = new XmlModelLoader(mContext);
        PanelState panelState = loader.createPanelState(R.xml.system_bar_bottom_test);

        DisplayMetrics displayMetrics = Resources.getSystem().getDisplayMetrics();
        assertThat(panelState.getId()).isEqualTo("bottom");
        assertThat(panelState.getRole()).isNull();
        assertThat(
                        panelState
                                .getPanelControllerMetadata()
                                .getConfigurations()
                                .getInt(BAR_Z_ORDER_ATTRIBUTE))
                .isEqualTo(0);
        assertThat(
                        panelState
                                .getPanelControllerMetadata()
                                .getConfigurations()
                                .getString(TYPE_ATTRIBUTE))
                .isEqualTo("navigation");
        assertThat(
                        panelState
                                .getPanelControllerMetadata()
                                .getConfigurations()
                                .getBoolean(HIDE_FOR_KEYBOARD_ATTRIBUTE))
                .isTrue();
        assertThat(panelState.getCurrentVariant().getBounds().top)
                .isEqualTo(displayMetrics.heightPixels - 50);
        assertThat(panelState.getCurrentVariant().getBounds().left).isEqualTo(0);
        assertThat(panelState.getCurrentVariant().getBounds().right)
                .isEqualTo(displayMetrics.widthPixels);
        assertThat(panelState.getCurrentVariant().getBounds().bottom)
                .isEqualTo(displayMetrics.heightPixels);
        assertThat(panelState.getCurrentVariant().getId()).isEqualTo("@" + R.id.variant1);
        Variant variant2 = panelState.getVariant("@" + R.id.variant2);
        assertThat(variant2.getAlpha()).isEqualTo(1.0f);
        assertThat(variant2.getInsets()).isNotNull();
    }

    @Test
    public void testLoadFromXmlResource_systemBar_left() {
        XmlModelLoader loader = new XmlModelLoader(mContext);
        PanelState panelState = loader.createPanelState(R.xml.system_bar_left_test);

        DisplayMetrics displayMetrics = Resources.getSystem().getDisplayMetrics();
        assertThat(panelState.getId()).isEqualTo("left");
        assertThat(panelState.getRole()).isNull();
        assertThat(
                        panelState
                                .getPanelControllerMetadata()
                                .getConfigurations()
                                .getInt(BAR_Z_ORDER_ATTRIBUTE))
                .isEqualTo(10);
        assertThat(
                        panelState
                                .getPanelControllerMetadata()
                                .getConfigurations()
                                .getString(TYPE_ATTRIBUTE))
                .isEqualTo("navigation");
        assertThat(
                        panelState
                                .getPanelControllerMetadata()
                                .getConfigurations()
                                .getBoolean(HIDE_FOR_KEYBOARD_ATTRIBUTE))
                .isFalse();
        assertThat(panelState.getCurrentVariant().getBounds().top).isEqualTo(0);
        assertThat(panelState.getCurrentVariant().getBounds().left).isEqualTo(0);
        assertThat(panelState.getCurrentVariant().getBounds().right).isEqualTo(50);
        assertThat(panelState.getCurrentVariant().getBounds().bottom)
                .isEqualTo(displayMetrics.heightPixels);
        assertThat(panelState.getCurrentVariant().getId()).isEqualTo("@" + R.id.variant1);
        Variant variant2 = panelState.getVariant("@" + R.id.variant2);
        assertThat(variant2.getAlpha()).isEqualTo(1.0f);
        assertThat(variant2.getInsets()).isNotNull();
    }

    @Test
    public void testLoadFromXmlResource_systemBar_right() {
        XmlModelLoader loader = new XmlModelLoader(mContext);
        PanelState panelState = loader.createPanelState(R.xml.system_bar_right_test);

        DisplayMetrics displayMetrics = Resources.getSystem().getDisplayMetrics();
        assertThat(panelState.getId()).isEqualTo("right");
        assertThat(panelState.getRole()).isNull();
        assertThat(
                        panelState
                                .getPanelControllerMetadata()
                                .getConfigurations()
                                .getInt(BAR_Z_ORDER_ATTRIBUTE))
                .isEqualTo(2);
        assertThat(
                        panelState
                                .getPanelControllerMetadata()
                                .getConfigurations()
                                .getString(TYPE_ATTRIBUTE))
                .isEqualTo("navigation");
        assertThat(
                        panelState
                                .getPanelControllerMetadata()
                                .getConfigurations()
                                .getBoolean(HIDE_FOR_KEYBOARD_ATTRIBUTE))
                .isFalse();
        assertThat(panelState.getCurrentVariant().getBounds().top).isEqualTo(0);
        assertThat(panelState.getCurrentVariant().getBounds().left)
                .isEqualTo(displayMetrics.widthPixels - 50);
        assertThat(panelState.getCurrentVariant().getBounds().right)
                .isEqualTo(displayMetrics.widthPixels);
        assertThat(panelState.getCurrentVariant().getBounds().bottom)
                .isEqualTo(displayMetrics.heightPixels);
        assertThat(panelState.getCurrentVariant().getId()).isEqualTo("@" + R.id.variant1);
        Variant variant2 = panelState.getVariant("@" + R.id.variant2);
        assertThat(variant2.getAlpha()).isEqualTo(1.0f);
        assertThat(variant2.getInsets()).isNotNull();
    }

    @Test(expected = IllegalStateException.class)

    public void testLoadFromXmlResource_systemBar_notAttachedToSideOfScreen() {
        XmlModelLoader loader = new XmlModelLoader(mContext);
        PanelState panelState = loader.createPanelState(R.xml.system_bar_invalid);
    }

    @Test
    public void testAddVariant() {
        PanelState panelState = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        Variant variant = new Variant(VARIANT1, "");
        panelState.addVariant(variant);
        assertThat(panelState.getVariant(VARIANT1)).isEqualTo(variant);
    }

    @Test
    public void testAddTransition() {
        PanelState panelState = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        Variant variant1 = new Variant(VARIANT1, "");
        Variant variant2 = new Variant(VARIANT2, "");

        Transition transition =
                new Transition(
                        variant1,
                        variant2,
                        Collections.singletonList(TEST_EVENT),
                        PanelPropertyExpression.EMPTY,
                        null,
                        0,
                        0,
                        null);
        panelState.addTransition(transition);
        panelState.addVariant(variant1);
        panelState.addVariant(variant2);
        panelState.setVariant(variant1.getId());

        assertThat(panelState.getTransition(TEST_EVENT)).isEqualTo(transition);
    }

    @Test
    public void testSetVariant() {
        PanelState panelState = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        Variant variant1 = new Variant(VARIANT1, "");
        Variant variant2 = new Variant(VARIANT2, "");
        panelState.addVariant(variant1);
        panelState.addVariant(variant2);

        panelState.setVariant(VARIANT2);
        assertThat(panelState.getCurrentVariant()).isEqualTo(variant2);
    }

    @Test
    public void testResetVariant() {
        PanelState panelState = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        Variant variant1 = new Variant(VARIANT1, "");
        Variant variant2 = new Variant(VARIANT2, "");
        panelState.addVariant(variant1);
        panelState.addVariant(variant2);
        panelState.setDefaultVariant(VARIANT1);

        panelState.setVariant(VARIANT2);
        panelState.resetVariant();
        assertThat(panelState.getCurrentVariant()).isEqualTo(variant1);
    }


    @Test
    public void testGetVariantByIdOrName() {
        PanelState panelState = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        Variant variant1 = new Variant("@+id/variant1", "variant1");
        panelState.addVariant(variant1);

        assertThat(panelState.getVariant("@+id/variant1")).isEqualTo(variant1);
        assertThat(panelState.getVariant("variant1")).isEqualTo(variant1);
        assertThat(panelState.getVariant("@id/variant1")).isNull();
    }

    @Test
    public void testSetVariantByIdOrName() {
        PanelState panelState = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        Variant variant1 = new Variant("@+id/variant1", "variant1");
        panelState.addVariant(variant1);

        panelState.setVariant("@+id/variant1");
        assertThat(panelState.getCurrentVariant()).isEqualTo(variant1);

        panelState.resetVariant();

        panelState.setVariant("variant1");
        assertThat(panelState.getCurrentVariant()).isEqualTo(variant1);
    }

    @Test
    @EnableFlags(Flags.FLAG_SCALABLE_UI_MAIN_DISPLAY_CONFIG)
    public void testSetMainDisplayConfig() {
        PanelState panelState = new PanelState.Builder(TEST_PANEL_ID, PanelType.TASK)
                .setMainDisplayConfig(true)
                .build();
        assertThat(panelState.isMainDisplayConfig()).isTrue();
    }

    @Test
    public void testCancelAnimation_cancelsAndCleansUpListeners() {
        PanelState state = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        android.animation.Animator mockAnimator =
                org.mockito.Mockito.mock(android.animation.Animator.class);
        state.onAnimationStart(mockAnimator);

        state.cancelAnimation();

        org.mockito.Mockito.verify(mockAnimator).removeAllListeners();
        org.mockito.Mockito.verify(mockAnimator).cancel();
        assertThat(state.isAnimating()).isFalse();
    }

    @Test
    public void testMatches_sameIdTypeAndController_returnsTrue() {
        PanelControllerMetadata metadata = PanelControllerMetadata.builder("ctrl1")
                .addConfiguration("ControllerName", "com.test.Controller")
                .build();

        PanelState state1 = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        state1.setPanelControllerMetadata(metadata);

        PanelState state2 = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        state2.setPanelControllerMetadata(metadata);

        assertThat(state1.matches(state2)).isTrue();
    }

    @Test
    public void testMatches_differentTypeOrController_returnsFalse() {
        PanelState state1 = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        PanelState state2 = new PanelState(TEST_PANEL_ID, PanelType.DECOR);

        assertThat(state1.matches(state2)).isFalse();
    }

    @Test
    public void testMatches_defaultPanelSameIdAndType_returnsTrue() {
        Role defaultRole = new Role.Builder().setIsDefault(true).build();
        PanelState state1 = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        state1.setRole(defaultRole);

        PanelState state2 = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        state2.setRole(defaultRole);

        assertThat(state1.matches(state2)).isTrue();
    }

    @Test
    public void testMatches_defaultRoleChanged_returnsFalse() {
        Role defaultRole = new Role.Builder().setIsDefault(true).build();
        Role nonDefaultRole = new Role.Builder().setIsDefault(false).build();

        PanelState state1 = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        state1.setRole(defaultRole);

        PanelState state2 = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        state2.setRole(nonDefaultRole);

        assertThat(state1.matches(state2)).isFalse();
    }

    @Test
    public void testMatches_defaultTaskPanel_returnsTrueRegardlessOfController() {
        Role defaultRole = new Role.Builder().setIsDefault(true).build();
        PanelControllerMetadata metadata1 = PanelControllerMetadata.builder("ctrl1")
                .addConfiguration("ControllerName", "com.test.Controller1")
                .build();
        PanelControllerMetadata metadata2 = PanelControllerMetadata.builder("ctrl2")
                .addConfiguration("ControllerName", "com.test.Controller2")
                .build();

        PanelState state1 = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        state1.setRole(defaultRole);
        state1.setPanelControllerMetadata(metadata1);

        PanelState state2 = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        state2.setRole(defaultRole);
        state2.setPanelControllerMetadata(metadata2);

        assertThat(state1.matches(state2)).isTrue();
    }

    @Test
    public void testMatches_nonDefaultTaskPanel_differentRole_returnsFalse() {
        Role role1 = new Role.Builder().setLayoutId(101).build();
        Role role2 = new Role.Builder().setLayoutId(102).build();
        PanelControllerMetadata metadata = PanelControllerMetadata.builder("ctrl1")
                .addConfiguration("ControllerName", "com.test.Controller1")
                .build();

        PanelState state1 = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        state1.setRole(role1);
        state1.setPanelControllerMetadata(metadata);

        PanelState state2 = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        state2.setRole(role2);
        state2.setPanelControllerMetadata(metadata);

        assertThat(state1.matches(state2)).isFalse();
    }

    @Test
    public void testMatches_nonDefaultTaskPanel_sameRoleAndController_returnsTrue() {
        Role role1 = new Role.Builder().setLayoutId(101).build();
        Role role2 = new Role.Builder().setLayoutId(101).build();
        PanelControllerMetadata metadata = PanelControllerMetadata.builder("ctrl1")
                .addConfiguration("ControllerName", "com.test.Controller1")
                .build();

        PanelState state1 = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        state1.setRole(role1);
        state1.setPanelControllerMetadata(metadata);

        PanelState state2 = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        state2.setRole(role2);
        state2.setPanelControllerMetadata(metadata);

        assertThat(state1.matches(state2)).isTrue();
    }

    @Test
    public void testMatches_decorPanelSameId_returnsTrue() {
        PanelState state1 = new PanelState(TEST_PANEL_ID, PanelType.DECOR);
        PanelState state2 = new PanelState(TEST_PANEL_ID, PanelType.DECOR);

        assertThat(state1.matches(state2)).isTrue();
    }

    @Test
    public void testMatches_taskPanelDifferentController_returnsFalse() {
        PanelControllerMetadata metadata1 = PanelControllerMetadata.builder("ctrl1")
                .addConfiguration("ControllerName", "com.test.Controller1")
                .build();
        PanelControllerMetadata metadata2 = PanelControllerMetadata.builder("ctrl2")
                .addConfiguration("ControllerName", "com.test.Controller2")
                .build();

        PanelState state1 = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        state1.setPanelControllerMetadata(metadata1);

        PanelState state2 = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        state2.setPanelControllerMetadata(metadata2);

        assertThat(state1.matches(state2)).isFalse();
    }

    @Test
    public void testMatches_systemBarOrHun_returnsFalse() {
        PanelState state1 = new PanelState(TEST_PANEL_ID, PanelType.SYSTEM_BAR);
        PanelState state2 = new PanelState(TEST_PANEL_ID, PanelType.SYSTEM_BAR);
        assertThat(state1.matches(state2)).isFalse();

        PanelState state3 = new PanelState(TEST_PANEL_ID, PanelType.HUN);
        PanelState state4 = new PanelState(TEST_PANEL_ID, PanelType.HUN);
        assertThat(state3.matches(state4)).isFalse();
    }

    @Test
    public void testMatches_differentDisplayId_returnsFalse() {
        // Default task panels with different displayIds
        Role defaultRole = new Role.Builder().setIsDefault(true).build();
        PanelState default1 = new PanelState.Builder(TEST_PANEL_ID, PanelType.TASK)
                .setRole(defaultRole)
                .setDisplayId(0)
                .build();
        PanelState default2 = new PanelState.Builder(TEST_PANEL_ID, PanelType.TASK)
                .setRole(defaultRole)
                .setDisplayId(1)
                .build();
        assertThat(default1.matches(default2)).isFalse();

        // Non-default task panels with different displayIds
        Role nonDefaultRole = new Role.Builder().setIsDefault(false).build();
        PanelState task1 = new PanelState.Builder(TEST_PANEL_ID, PanelType.TASK)
                .setRole(nonDefaultRole)
                .setDisplayId(0)
                .build();
        PanelState task2 = new PanelState.Builder(TEST_PANEL_ID, PanelType.TASK)
                .setRole(nonDefaultRole)
                .setDisplayId(1)
                .build();
        assertThat(task1.matches(task2)).isFalse();

        // Decor panels with different displayIds
        PanelState decor1 = new PanelState.Builder(TEST_PANEL_ID, PanelType.DECOR)
                .setDisplayId(0)
                .build();
        PanelState decor2 = new PanelState.Builder(TEST_PANEL_ID, PanelType.DECOR)
                .setDisplayId(1)
                .build();
        assertThat(decor1.matches(decor2)).isFalse();
    }

    @Test
    public void testBuild_nonTaskPanelWithDefaultRole_throwsIllegalStateException() {
        Role defaultRole = new Role.Builder().setIsDefault(true).build();
        org.junit.Assert.assertThrows(
                IllegalStateException.class,
                () -> new PanelState.Builder(TEST_PANEL_ID, PanelType.DECOR)
                        .setRole(defaultRole)
                        .build());
        org.junit.Assert.assertThrows(
                IllegalStateException.class,
                () -> new PanelState.Builder(TEST_PANEL_ID, PanelType.SYSTEM_BAR)
                        .setRole(defaultRole)
                        .build());
    }

    @Test
    public void testSetRole_nonTaskPanelWithDefaultRole_throwsIllegalStateException() {
        Role defaultRole = new Role.Builder().setIsDefault(true).build();
        PanelState state = new PanelState(TEST_PANEL_ID, PanelType.DECOR);
        org.junit.Assert.assertThrows(
                IllegalStateException.class,
                () -> state.setRole(defaultRole));
    }

    @Test
    public void testBuild_taskPanelWithDefaultRole_succeeds() {
        Role defaultRole = new Role.Builder().setIsDefault(true).build();
        PanelState state = new PanelState.Builder(TEST_PANEL_ID, PanelType.TASK)
                .setRole(defaultRole)
                .build();
        assertThat(state.isDefault()).isTrue();
    }

    @Test
    public void testPropertyManagementAndCopyConstructor() {
        PanelState panelState = new PanelState(TEST_PANEL_ID, PanelType.TASK);
        PanelProperty property = new PanelProperty.Builder()
                .setId("prop")
                .setPanelId(TEST_PANEL_ID)
                .build();
        panelState.addProperty(property);

        assertThat(panelState.getProperties()).hasSize(1);
        assertThat(panelState.isPropertyActive("prop")).isEqualTo(property.isActive());

        // Copy constructor
        PanelState copy = new PanelState(panelState);
        assertThat(copy.getProperties()).hasSize(1);
        assertThat(copy.isPropertyActive("prop")).isEqualTo(property.isActive());
    }
}
