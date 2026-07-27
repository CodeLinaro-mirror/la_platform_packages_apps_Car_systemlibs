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
import static org.junit.Assert.assertNotEquals;

import android.content.ComponentName;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class RoleTest {

    @Test
    public void equalsAndHashCode_identicalDefaultRoles_returnsTrueAndMatchingHash() {
        Role role1 = new Role.Builder().setIsDefault(true).build();
        Role role2 = new Role.Builder().setIsDefault(true).build();

        assertEquals(role1, role2);
        assertEquals(role1.hashCode(), role2.hashCode());
    }

    @Test
    public void equalsAndHashCode_identicalLayoutRoles_returnsTrueAndMatchingHash() {
        Role role1 = new Role.Builder().setLayoutId(101).build();
        Role role2 = new Role.Builder().setLayoutId(101).build();

        assertEquals(role1, role2);
        assertEquals(role1.hashCode(), role2.hashCode());
    }

    @Test
    public void equalsAndHashCode_identicalPersistentActivitiesRoles_returnsTrueAndMatchingHash() {
        ComponentName component = new ComponentName("com.pkg", "com.pkg.Activity");
        Role role1 = new Role.Builder().addPersistentActivity(component).build();
        Role role2 = new Role.Builder().addPersistentActivity(component).build();

        assertEquals(role1, role2);
        assertEquals(role1.hashCode(), role2.hashCode());
    }

    @Test
    public void equals_differentRoles_returnsFalse() {
        Role defaultRole = new Role.Builder().setIsDefault(true).build();
        Role layoutRole = new Role.Builder().setLayoutId(101).build();
        Role diffLayoutRole = new Role.Builder().setLayoutId(102).build();
        Role activityRole = new Role.Builder()
                .addPersistentActivity(new ComponentName("com.pkg", "com.pkg.Activity1"))
                .build();
        Role diffActivityRole = new Role.Builder()
                .addPersistentActivity(new ComponentName("com.pkg", "com.pkg.Activity2"))
                .build();

        assertNotEquals(defaultRole, layoutRole);
        assertNotEquals(layoutRole, diffLayoutRole);
        assertNotEquals(activityRole, diffActivityRole);
        assertNotEquals(defaultRole, activityRole);
    }
}
