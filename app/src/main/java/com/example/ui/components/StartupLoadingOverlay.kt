package com.example.ui.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Movie
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R

private val StartupLoadingBlue = Color(0xFF00699B)
private const val STARTUP_LOADING_BLUE_INT = 0xFF00699B.toInt()

@Composable
fun StartupLoadingOverlay(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StartupLoadingBlue)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .testTag("startup_loading_page"),
        contentAlignment = Alignment.Center
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            AndroidView(
                factory = { ctx ->
                    ImageView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        setBackgroundColor(STARTUP_LOADING_BLUE_INT)
                        contentDescription = "Memuat aplikasi MonBer"
                        runCatching {
                            val source = ImageDecoder.createSource(ctx.resources, R.raw.monber_loading)
                            val drawable = ImageDecoder.decodeDrawable(source)
                            setImageDrawable(drawable)
                            if (drawable is AnimatedImageDrawable) {
                                drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                                drawable.start()
                            }
                        }
                    }
                },
                onRelease = { imageView ->
                    val drawable = imageView.drawable
                    if (drawable is AnimatedImageDrawable) {
                        drawable.stop()
                    }
                    imageView.setImageDrawable(null)
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AndroidView(
                factory = { ctx ->
                    LegacyGifView(ctx, R.raw.monber_loading).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        contentDescription = "Memuat aplikasi MonBer"
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Suppress("DEPRECATION")
private class LegacyGifView(
    context: Context,
    rawResId: Int
) : View(context) {
    private val movie: Movie? = runCatching {
        context.resources.openRawResource(rawResId).use { input ->
            Movie.decodeStream(input)
        }
    }.getOrNull()

    private var movieStartMs: Long = 0L

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(STARTUP_LOADING_BLUE_INT)
        val gif = movie ?: return
        val movieW = gif.width()
        val movieH = gif.height()
        if (movieW <= 0 || movieH <= 0 || width <= 0 || height <= 0) return

        val now = SystemClock.uptimeMillis()
        if (movieStartMs == 0L) {
            movieStartMs = now
        }
        val duration = gif.duration().takeIf { it > 0 } ?: 4000
        val relTime = ((now - movieStartMs) % duration).toInt()
        gif.setTime(relTime)

        val scale = minOf(width.toFloat() / movieW.toFloat(), height.toFloat() / movieH.toFloat())
        val dx = (width - movieW * scale) / 2f
        val dy = (height - movieH * scale) / 2f

        val saveCount = canvas.save()
        canvas.translate(dx, dy)
        canvas.scale(scale, scale)
        gif.draw(canvas, 0f, 0f)
        canvas.restoreToCount(saveCount)

        postInvalidateOnAnimation()
    }
}
