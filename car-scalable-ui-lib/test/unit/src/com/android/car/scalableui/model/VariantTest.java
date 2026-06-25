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

import static com.google.common.truth.Truth.assertThat;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.animation.Animator;
import android.graphics.Insets;
import android.graphics.Rect;
import android.view.animation.Interpolator;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.android.car.scalableui.panel.Panel;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class VariantTest {
    private static final String VARIANT_ID = "VARIANT_ID";

    @Test
    public void testVariantCreation_withBaseVariant() {
        Variant base = new Variant(VARIANT_ID, "");
        base.setBounds(new Rect(10, 20, 30, 40));
        base.setVisibility(false);
        base.setLayer(5);
        base.setCanFocusOnTransition(false);
        base.setAlpha(0.5f);
        base.setCornerRadius(new Corner.Builder().setRadius(2).build());
        base.setScale(new Scale(1.5f, 2.5f));

        Variant variant = new Variant(VARIANT_ID, base, "");

        assertThat(variant.getId()).isEqualTo(VARIANT_ID);
        assertThat(variant.getBounds()).isEqualTo(new Rect(10, 20, 30, 40));
        assertThat(variant.isVisible()).isFalse();
        assertThat(variant.getLayer()).isEqualTo(5);
        assertThat(variant.canFocusOnTransition()).isEqualTo(false);
        assertThat(variant.getAlpha()).isEqualTo(0.5f);
        assertThat(variant.getCornerRadius()).isEqualTo(new Corner.Builder().setRadius(2).build());
        assertThat(variant.getScale()).isEqualTo(new Scale(1.5f, 2.5f));
    }

    @Test
    public void testVariantCreation_withoutBaseVariant() {
        Variant variant = new Variant(VARIANT_ID, "");

        assertThat(variant.getId()).isEqualTo(VARIANT_ID);
        assertThat(variant.getBounds()).isEqualTo(new Rect()); // Default Rect
        assertThat(variant.isVisible()).isTrue(); // Default Visibility
        assertThat(variant.getLayer()).isEqualTo(0); // Default Layer
        assertThat(variant.canFocusOnTransition()).isEqualTo(true); // Default focus
        assertThat(variant.getAlpha()).isEqualTo(1.0f); // Default Alpha
        assertThat(variant.getCornerRadius()).isEqualTo(Corner.DEFAULT_CORNER); // Default Corner
        assertThat(variant.getScale()).isEqualTo(Scale.DEFAULT_SCALE); // Default Scale
    }

    @Test
    public void testGetAnimator() {
        final String toVariantId = "toVariantId";
        final String fromVariantId = "fromVariantId";
        Panel panel = mock(Panel.class);
        when(panel.getInsets()).thenReturn(mock(Insets.class));
        when(panel.getTaskToolbarBounds()).thenReturn(new Rect());
        Variant fromVariant = new Variant(fromVariantId, "");
        Variant toVariant = new Variant(toVariantId, "");
        Interpolator interpolator = mock(Interpolator.class);

        Animator animator = fromVariant.getAnimator(panel, toVariant, 1000, 0, interpolator);

        assertThat(animator).isNotNull();
    }

    @Test
    public void testMatches() {
        Variant variant1 =
                new Variant.Builder(VARIANT_ID, "variantName")
                        .setAlpha(0.5f)
                        .setVisibility(true)
                        .setLayer(1)
                        .setBounds(new Rect(0, 0, 100, 100))
                        .setSafeBounds(new Rect(10, 10, 90, 90))
                        .setTaskToolbarBounds(new Rect(0, 0, 100, 20))
                        .setScale(new Scale(1.0f, 1.0f))
                        .build();

        Variant variant2 =
                new Variant.Builder(VARIANT_ID, "variantName")
                        .setAlpha(0.5f)
                        .setVisibility(true)
                        .setLayer(1)
                        .setBounds(new Rect(0, 0, 100, 100))
                        .setSafeBounds(new Rect(10, 10, 90, 90))
                        .setTaskToolbarBounds(new Rect(0, 0, 100, 20))
                        .setScale(new Scale(1.0f, 1.0f))
                        .build();

        // Identical variants should match
        assertThat(variant1.matches(variant2)).isTrue();

        Variant variantWithDiffBounds =
                new Variant.Builder(VARIANT_ID, "variantName")
                        .setAlpha(0.5f)
                        .setVisibility(true)
                        .setLayer(1)
                        .setBounds(new Rect(10, 10, 110, 110)) // Different bounds
                        .setSafeBounds(new Rect(20, 20, 100, 100)) // Different safe bounds
                        .setTaskToolbarBounds(new Rect(10, 10, 110, 30)) // Different toolbar bounds
                        .setScale(new Scale(1.5f, 1.5f)) // Different scale
                        .build();

        // Variants with different bounds/scale should still match (ignored in comparison)
        assertThat(variant1.matches(variantWithDiffBounds)).isTrue();

        Variant variantWithDiffAlpha =
                new Variant.Builder(VARIANT_ID, "variantName")
                        .setAlpha(0.8f) // Different alpha
                        .setVisibility(true)
                        .setLayer(1)
                        .setBounds(new Rect(0, 0, 100, 100))
                        .setSafeBounds(new Rect(10, 10, 90, 90))
                        .setTaskToolbarBounds(new Rect(0, 0, 100, 20))
                        .build();

        // Different alpha should cause mismatch
        assertThat(variant1.matches(variantWithDiffAlpha)).isFalse();

        Variant variantWithDiffVisibility =
                new Variant.Builder(VARIANT_ID, "variantName")
                        .setAlpha(0.5f)
                        .setVisibility(false) // Different visibility
                        .setLayer(1)
                        .setBounds(new Rect(0, 0, 100, 100))
                        .build();

        // Different visibility should cause mismatch
        assertThat(variant1.matches(variantWithDiffVisibility)).isFalse();
    }

    @Test
    public void testBuilder_reconcilesOverhangingSafeBounds_preservesDimensions() {
        Variant variant =
                new Variant.Builder(VARIANT_ID, "variantName")
                        .setBounds(new Rect(14, 1920, 1066, 2743))
                        .setSafeBounds(new Rect(14, 1987, 1066, 2744)) // 757px tall, 1px overhang
                        .build();

        // Shift up by 1px to fit perfectly inside bounds while preserving 757px height
        assertThat(variant.getSafeBounds()).isEqualTo(new Rect(14, 1986, 1066, 2743));
    }

    @Test(expected = IllegalStateException.class)
    public void testBuilder_throwsException_whenSafeBoundsLargerThanContainer() {
        new Variant.Builder(VARIANT_ID, "variantName")
                .setBounds(new Rect(0, 0, 100, 100))
                .setSafeBounds(new Rect(0, 0, 100, 101)) // Fundamentally larger than container
                .build();
    }

    @Test
    public void testBuilder_alignsTaskToolbar_whenOverlapsSafeBounds() {
        Variant variant =
                new Variant.Builder(VARIANT_ID, "variantName")
                        .setBounds(new Rect(0, 0, 100, 100))
                        .setSafeBounds(new Rect(0, 50, 100, 100))
                        .setTaskToolbarBounds(new Rect(0, 40, 100, 51)) // Overlaps by 1px
                        .build();

        // The toolbar's bottom should be automatically aligned flush against safeBounds.top (50)
        assertThat(variant.getTaskToolbarBounds()).isEqualTo(new Rect(0, 40, 100, 50));
    }

    @Test
    public void testBuilder_alignsTaskToolbar_whenOverlapsSafeBoundsFromBelow() {
        Variant variant =
                new Variant.Builder(VARIANT_ID, "variantName")
                        .setBounds(new Rect(0, 0, 100, 100))
                        .setSafeBounds(new Rect(0, 0, 100, 50))
                        .setTaskToolbarBounds(new Rect(0, 49, 100, 60)) // Overlaps by 1px
                        .build();

        assertThat(variant.getTaskToolbarBounds()).isEqualTo(new Rect(0, 50, 100, 60));
    }

    @Test
    public void testBuilder_allowsAdjacentSafeBoundsAndTaskToolbar() {
        Variant variant =
                new Variant.Builder(VARIANT_ID, "variantName")
                        .setBounds(new Rect(0, 0, 100, 100))
                        .setTaskToolbarBounds(new Rect(0, 0, 100, 40))
                        .setSafeBounds(new Rect(0, 40, 100, 100)) // Adjacent, not overlapping
                        .build();

        assertThat(variant.getTaskToolbarBounds()).isEqualTo(new Rect(0, 0, 100, 40));
        assertThat(variant.getSafeBounds()).isEqualTo(new Rect(0, 40, 100, 100));
    }
}

