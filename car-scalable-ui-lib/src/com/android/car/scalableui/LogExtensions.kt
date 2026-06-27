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

package com.android.car.scalableui

import android.os.Build
import android.util.Log

val DEBUG = Build.IS_DEBUGGABLE
const val ANONYMOUS_CLASS_TAG = "AnonymousClass"

/**
 * Logs a debug message only in debuggable (userdebug/eng) builds.
 *
 * @param tag Optional custom TAG. If not provided, it falls back to the calling class's name.
 * @param message The message to log, evaluated lazily to save resources.
 */
inline fun Any.logD(tag: String? = null, message: () -> String) {
    if (DEBUG) {
        val resolvedTag =
            tag ?: this::class.java.simpleName.takeIf { it.isNotBlank() } ?: ANONYMOUS_CLASS_TAG
        Log.d(resolvedTag, message())
    }
}

/**
 * Logs an info message only in debuggable (userdebug/eng) builds.
 *
 * @param tag Optional custom TAG. If not provided, it falls back to the calling class's name.
 * @param message The message to log, evaluated lazily to save resources.
 */
inline fun Any.logI(tag: String? = null, message: () -> String) {
    if (DEBUG) {
        val resolvedTag =
            tag ?: this::class.java.simpleName.takeIf { it.isNotBlank() } ?: ANONYMOUS_CLASS_TAG
        Log.i(resolvedTag, message())
    }
}

/**
 * Logs a warning message.
 *
 * **Note:** In production (user) builds, to avoid performance overhead from reflection,
 * the automatic class name resolution is bypassed. If a [tag] is not explicitly provided,
 * it will fall back to [ANONYMOUS_CLASS_TAG].
 *
 * @param tag Optional custom TAG. If not provided, it falls back to the calling class's name in debug builds.
 * @param message The message to log, evaluated lazily to save resources.
 */
inline fun Any.logW(tag: String? = null, message: () -> String) {
    val resolvedTag = tag ?: if (DEBUG) {
        this::class.java.simpleName.takeIf { it.isNotBlank() } ?: ANONYMOUS_CLASS_TAG
    } else {
        ANONYMOUS_CLASS_TAG
    }

    Log.w(resolvedTag, message())
}

/**
 * Logs an error message.
 *
 * **Note:** In production (user) builds, to avoid performance overhead from reflection,
 * the automatic class name resolution is bypassed. If a [tag] is not explicitly provided,
 * it will fall back to [ANONYMOUS_CLASS_TAG]. Your crash reporting tool will still be able
 * to identify the source class via the stack trace if a [throwable] is passed.
 *
 * @param tag Optional custom TAG. If not provided, it falls back to the calling class's name in debug builds.
 * @param throwable Optional throwable to log with the error.
 * @param message The message to log, evaluated lazily to save resources.
 */
inline fun Any.logE(tag: String? = null, throwable: Throwable? = null, message: () -> String) {
    val resolvedTag = tag ?: if (DEBUG) {
        this::class.java.simpleName.takeIf { it.isNotBlank() } ?: ANONYMOUS_CLASS_TAG
    } else {
        ANONYMOUS_CLASS_TAG
    }

    if (throwable != null) {
        Log.e(resolvedTag, message(), throwable)
    } else {
        Log.e(resolvedTag, message())
    }
}
