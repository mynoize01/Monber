package com.example.ui.components

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import android.view.ViewGroup
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R

private val StartupLoadingBlue = Color(0xFF00699A)

@Composable
fun StartupLoadingOverlay(
    modifier: Modifier = Modifier
) {
    var isFirstFrameRendered by remember { mutableStateOf(false) }
    val videoAlpha by animateFloatAsState(
        targetValue = if (isFirstFrameRendered) 1f else 0f,
        animationSpec = tween(durationMillis = 120),
        label = "startup_video_alpha"
    )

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
        AndroidView(
            factory = { ctx ->
                var mediaPlayer: MediaPlayer? = null
                var videoSurface: Surface? = null
                var videoWidth = 0
                var videoHeight = 0

                fun updateFitCenterMatrix(view: TextureView) {
                    if (videoWidth <= 0 || videoHeight <= 0 || view.width <= 0 || view.height <= 0) return
                    val viewW = view.width.toFloat()
                    val viewH = view.height.toFloat()
                    val videoRatio = videoWidth.toFloat() / videoHeight.toFloat()
                    val viewRatio = viewW / viewH

                    val scaleX: Float
                    val scaleY: Float
                    if (videoRatio > viewRatio) {
                        scaleX = 1f
                        scaleY = viewRatio / videoRatio
                    } else {
                        scaleX = videoRatio / viewRatio
                        scaleY = 1f
                    }

                    val matrix = Matrix()
                    matrix.setScale(scaleX, scaleY, viewW / 2f, viewH / 2f)
                    view.setTransform(matrix)
                }

                fun releasePlayer() {
                    runCatching {
                        mediaPlayer?.stop()
                    }
                    runCatching {
                        mediaPlayer?.reset()
                        mediaPlayer?.release()
                    }
                    mediaPlayer = null
                    runCatching {
                        videoSurface?.release()
                    }
                    videoSurface = null
                }

                TextureView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    isOpaque = false
                    contentDescription = "Memuat aplikasi MonBer"
                    addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                        updateFitCenterMatrix(v as TextureView)
                    }
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(
                            surfaceTexture: SurfaceTexture,
                            width: Int,
                            height: Int
                        ) {
                            releasePlayer()
                            val surface = Surface(surfaceTexture)
                            videoSurface = surface
                            runCatching {
                                val afd = ctx.resources.openRawResourceFd(R.raw.monber_loading_kecil)
                                val player = MediaPlayer()
                                mediaPlayer = player
                                player.setSurface(surface)
                                afd.use {
                                    player.setDataSource(it.fileDescriptor, it.startOffset, it.length)
                                }
                                player.isLooping = true
                                player.setVolume(0f, 0f)
                                player.setOnVideoSizeChangedListener { _, vw, vh ->
                                    videoWidth = vw
                                    videoHeight = vh
                                    updateFitCenterMatrix(this@apply)
                                }
                                player.setOnInfoListener { _, what, _ ->
                                    if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                                        post { isFirstFrameRendered = true }
                                        true
                                    } else {
                                        false
                                    }
                                }
                                player.setOnPreparedListener { mp ->
                                    videoWidth = mp.videoWidth
                                    videoHeight = mp.videoHeight
                                    updateFitCenterMatrix(this@apply)
                                    mp.start()
                                }
                                player.setOnErrorListener { _, _, _ ->
                                    post { isFirstFrameRendered = false }
                                    true
                                }
                                player.prepareAsync()
                            }.onFailure {
                                releasePlayer()
                            }
                        }

                        override fun onSurfaceTextureSizeChanged(
                            surfaceTexture: SurfaceTexture,
                            width: Int,
                            height: Int
                        ) {
                            updateFitCenterMatrix(this@apply)
                        }

                        override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                            releasePlayer()
                            return true
                        }

                        override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) {
                            if (!isFirstFrameRendered) {
                                post { isFirstFrameRendered = true }
                            }
                        }
                    }
                    tag = Runnable { releasePlayer() }
                }
            },
            onRelease = { textureView ->
                (textureView.tag as? Runnable)?.run()
                textureView.surfaceTextureListener = null
            },
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = videoAlpha }
        )
    }
}
