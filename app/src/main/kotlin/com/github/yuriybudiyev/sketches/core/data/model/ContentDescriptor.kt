/*
 * MIT License
 *
 * Copyright (c) 2026 Yuriy Budiyev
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

package com.github.yuriybudiyev.sketches.core.data.model

import kotlinx.parcelize.IgnoredOnParcel
import kotlinx.parcelize.Parcelize
import android.os.Parcelable
import androidx.compose.runtime.Immutable

@Immutable
@Parcelize
class ContentDescriptor(
    val uri: String,
    val version: Long,
): Parcelable {

    @IgnoredOnParcel
    private val hash: Int

    @IgnoredOnParcel
    private val key: String

    init {
        var hash = 17
        hash = 31 * hash + uri.hashCode()
        hash = 31 * hash + version.hashCode()
        this.hash = hash
        this.key = "$uri/$version"
    }

    override fun equals(other: Any?): Boolean =
        when {
            other === this -> true
            other is ContentDescriptor ->
                other.hash == this.hash &&
                    other.uri == this.uri &&
                    other.version == this.version
            else -> false
        }

    override fun hashCode(): Int =
        hash

    override fun toString(): String =
        key
}
