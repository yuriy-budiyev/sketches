/*
 * MIT License
 *
 * Copyright (c) 2027 Yuriy Budiyev
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

@file:Suppress("unused")

package com.github.yuriybudiyev.sketches.core.ui.utils

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DoubleState
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.IntState
import androidx.compose.runtime.LongState
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember

/**
 * Specialized [androidx.compose.runtime.rememberUpdatedState] that avoids autoboxing.
 */
@Composable
fun rememberUpdatedIntState(newValue: Int): IntState =
    remember {
        mutableIntStateOf(newValue)
    }.apply {
        intValue = newValue
    }

/**
 * Specialized [androidx.compose.runtime.rememberUpdatedState] that avoids autoboxing.
 */
@Composable
fun rememberUpdatedLongState(newValue: Long): LongState =
    remember {
        mutableLongStateOf(newValue)
    }.apply {
        longValue = newValue
    }

/**
 * Specialized [androidx.compose.runtime.rememberUpdatedState] that avoids autoboxing.
 */
@Composable
fun rememberUpdatedFloatState(newValue: Float): FloatState =
    remember {
        mutableFloatStateOf(newValue)
    }.apply {
        floatValue = newValue
    }

/**
 * Specialized [androidx.compose.runtime.rememberUpdatedState] that avoids autoboxing.
 */
@Composable
fun rememberUpdatedDoubleState(newValue: Double): DoubleState =
    remember {
        mutableDoubleStateOf(newValue)
    }.apply {
        doubleValue = newValue
    }
