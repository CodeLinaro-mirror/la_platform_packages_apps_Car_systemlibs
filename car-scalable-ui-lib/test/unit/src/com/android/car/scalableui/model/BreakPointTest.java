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

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class BreakPointTest {

    @Test
    public void equalsAndHashCode_identicalBreakPoints_returnsTrueAndMatchingHash() {
        BreakPoint bp1 = new BreakPoint.Builder(100, "EVENT_A")
                .addStartOffset(20)
                .addEndOffset(10)
                .build();
        BreakPoint bp2 = new BreakPoint.Builder(110, "EVENT_A").build();

        assertEquals(bp1, bp2);
        assertEquals(bp1.hashCode(), bp2.hashCode());
    }

    @Test
    public void equals_differentPointOrEvent_returnsFalse() {
        BreakPoint bp1 = new BreakPoint.Builder(100, "EVENT_A").build();
        BreakPoint bp2 = new BreakPoint.Builder(200, "EVENT_A").build();
        BreakPoint bp3 = new BreakPoint.Builder(100, "EVENT_B").build();

        assertNotEquals(bp1, bp2);
        assertNotEquals(bp1, bp3);
    }
}
