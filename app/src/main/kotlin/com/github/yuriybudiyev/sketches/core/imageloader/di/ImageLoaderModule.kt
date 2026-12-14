/*
 * MIT License
 *
 * Copyright (c) 2024 Yuriy Budiyev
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

package com.github.yuriybudiyev.sketches.core.imageloader.di

import javax.inject.Singleton
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.sync.Semaphore
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import coil3.ImageLoader
import coil3.decode.BitmapFactoryDecoder
import coil3.decode.StaticImageDecoder
import coil3.disk.DiskCache
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.imageDecoderEnabled
import coil3.request.CachePolicy
import coil3.request.allowHardware
import coil3.request.allowRgb565
import coil3.request.bitmapConfig
import coil3.request.maxBitmapSize
import coil3.serviceLoaderEnabled
import coil3.svg.SvgDecoder
import coil3.video.VideoFrameDecoder
import com.github.yuriybudiyev.sketches.core.imageloader.components.ContentDescriptorKeyer
import com.github.yuriybudiyev.sketches.core.imageloader.components.ContentDescriptorMapper
import com.github.yuriybudiyev.sketches.core.imageloader.components.FallbackDecoderInterceptor
import com.github.yuriybudiyev.sketches.core.imageloader.components.cache.LocalCacheInterceptor
import com.github.yuriybudiyev.sketches.core.imageloader.components.cache.imageMemoryCache
import com.github.yuriybudiyev.sketches.core.imageloader.executor.ImageLoaderExecutor
import com.github.yuriybudiyev.sketches.core.platform.memory.getMaxBitmapSize
import okio.Path.Companion.toPath

@Module
@InstallIn(SingletonComponent::class)
object ImageLoaderModule {

    @Provides
    @Singleton
    fun provideImageLoader(
        @ApplicationContext
        context: Context,
    ): ImageLoader {
        val availableProcessors = Runtime.getRuntime().availableProcessors()
        val imageLoaderDispatcher = ImageLoaderExecutor(availableProcessors * 2).asCoroutineDispatcher()
        return ImageLoader.Builder(context)
            .coroutineContext(imageLoaderDispatcher)
            .serviceLoaderEnabled(false)
            .memoryCache(null)
            .diskCache(null)
            .memoryCachePolicy(CachePolicy.DISABLED)
            .diskCachePolicy(CachePolicy.DISABLED)
            .maxBitmapSize(context.getMaxBitmapSize())
            .bitmapConfig(Bitmap.Config.HARDWARE)
            .allowHardware(true)
            .allowRgb565(false)
            .imageDecoderEnabled(false)
            .components {
                add(SvgDecoder.Factory(renderToBitmap = true))
                add(VideoFrameDecoder.Factory())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    add(AnimatedImageDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
                val bitmapDecoderSemaphore = Semaphore(availableProcessors)
                val bitmapFactoryDecoderFactory = BitmapFactoryDecoder.Factory(bitmapDecoderSemaphore)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    add(StaticImageDecoder.Factory(bitmapDecoderSemaphore))
                    add(FallbackDecoderInterceptor(bitmapFactoryDecoderFactory))
                }
                add(bitmapFactoryDecoderFactory)
                add(
                    LocalCacheInterceptor(
                        memoryCache = context.imageMemoryCache,
                        diskCache = DiskCache.Builder()
                            .cleanupCoroutineContext(imageLoaderDispatcher)
                            .directory(context.cacheDir.resolve("images").absolutePath.toPath())
                            .maxSizeBytes(536870912L)
                            .build(),
                    ),
                )
                add(ContentDescriptorMapper())
                add(ContentDescriptorKeyer())
            }
            .build()
    }
}
