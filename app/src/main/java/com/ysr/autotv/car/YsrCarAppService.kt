package com.ysr.autotv.car

import android.annotation.SuppressLint
import android.app.Presentation
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.os.Bundle
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.car.app.AppManager
import androidx.car.app.CarAppService
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.Session
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarColor
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.car.app.validation.HostValidator
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.ysr.autotv.model.DefaultChannels

class YsrCarAppService : CarAppService() {
    override fun createHostValidator(): HostValidator {
        return HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
    }

    override fun onCreateSession(): Session {
        return object : Session() {
            override fun onCreateScreen(intent: Intent): Screen {
                return CarMediaSurfaceScreen(carContext)
            }
        }
    }
}

enum class CarMediaMode { LIVE_TV, YOUTUBE }

class CarMediaSurfaceScreen(carContext: CarContext) : Screen(carContext), SurfaceCallback {

    private var virtualDisplay: VirtualDisplay? = null
    private var presentation: CarMediaPresentation? = null
    private var currentMode = CarMediaMode.LIVE_TV
    private var currentChannelIndex = 0

    init {
        carContext.getCarService(AppManager::class.java).setSurfaceCallback(this)
    }

    override fun onGetTemplate(): Template {
        val actionStrip = ActionStrip.Builder()
            .addAction(
                Action.Builder()
                    .setTitle(if (currentMode == CarMediaMode.LIVE_TV) "YouTube" else "Canli TV")
                    .setBackgroundColor(CarColor.PRIMARY)
                    .setOnClickListener {
                        currentMode = if (currentMode == CarMediaMode.LIVE_TV) CarMediaMode.YOUTUBE else CarMediaMode.LIVE_TV
                        presentation?.switchMode(currentMode)
                        invalidate()
                    }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setTitle("CH+")
                    .setOnClickListener {
                        if (currentMode == CarMediaMode.LIVE_TV) {
                            currentChannelIndex = (currentChannelIndex + 1) % DefaultChannels.list.size
                            presentation?.playChannel(DefaultChannels.list[currentChannelIndex].url)
                        }
                    }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setTitle("CH-")
                    .setOnClickListener {
                        if (currentMode == CarMediaMode.LIVE_TV) {
                            currentChannelIndex = if (currentChannelIndex - 1 < 0) DefaultChannels.list.lastIndex else currentChannelIndex - 1
                            presentation?.playChannel(DefaultChannels.list[currentChannelIndex].url)
                        }
                    }
                    .build()
            )
            .build()

        return NavigationTemplate.Builder()
            .setActionStrip(actionStrip)
            .build()
    }

    override fun onSurfaceAvailable(surfaceContainer: SurfaceContainer) {
        val surface = surfaceContainer.surface ?: return
        val width = surfaceContainer.width
        val height = surfaceContainer.height
        val dpi = surfaceContainer.dpi

        releaseDisplay()

        val displayManager = carContext.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        virtualDisplay = displayManager.createVirtualDisplay(
            "YsrAutoDisplay",
            width,
            height,
            dpi,
            surface,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY
        )

        virtualDisplay?.display?.let { display ->
            presentation = CarMediaPresentation(carContext, display, currentMode, currentChannelIndex)
            presentation?.show()
        }
    }

    override fun onSurfaceDestroyed(surfaceContainer: SurfaceContainer) {
        releaseDisplay()
    }

    override fun onVisibleAreaChanged(visibleArea: Rect) {}

    override fun onStableAreaChanged(stableArea: Rect) {}

    override fun onScroll(distanceX: Float, distanceY: Float) {
        presentation?.dispatchTouchScroll(distanceX, distanceY)
    }

    override fun onClick(x: Float, y: Float) {
        presentation?.dispatchTap(x, y)
    }

    private fun releaseDisplay() {
        presentation?.dismiss()
        presentation = null
        virtualDisplay?.release()
        virtualDisplay = null
    }
}

@OptIn(UnstableApi::class)
class CarMediaPresentation(
    context: Context,
    display: android.view.Display,
    private var initialMode: CarMediaMode,
    private var initialChannelIndex: Int
) : Presentation(context, display) {

    private lateinit var rootLayout: FrameLayout
    private var exoPlayer: ExoPlayer? = null
    private var playerView: PlayerView? = null
    private var webView: WebView? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        rootLayout = FrameLayout(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(android.graphics.Color.BLACK)
        }
        setContentView(rootLayout)

        switchMode(initialMode)
    }

    fun switchMode(mode: CarMediaMode) {
        rootLayout.removeAllViews()
        if (mode == CarMediaMode.LIVE_TV) {
            webView?.onPause()
            setupExoPlayer()
            playChannel(DefaultChannels.list[initialChannelIndex].url)
        } else {
            exoPlayer?.pause()
            setupWebView()
        }
    }

    private fun setupExoPlayer() {
        if (exoPlayer == null) {
            exoPlayer = ExoPlayer.Builder(context).build().apply {
                playWhenReady = true
            }
            playerView = PlayerView(context).apply {
                player = exoPlayer
                useController = false
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            }
        }
        playerView?.let { rootLayout.addView(it) }
    }

    fun playChannel(url: String) {
        exoPlayer?.setMediaItem(MediaItem.fromUri(url))
        exoPlayer?.prepare()
        exoPlayer?.play()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        if (webView == null) {
            webView = WebView(context).apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                webViewClient = WebViewClient()
                webChromeClient = WebChromeClient()
                loadUrl("https://m.youtube.com")
            }
        }
        webView?.onResume()
        webView?.let { rootLayout.addView(it) }
    }

    fun dispatchTap(x: Float, y: Float) {
        val now = android.os.SystemClock.uptimeMillis()
        val down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, x, y, 0)
        val up = MotionEvent.obtain(now, now + 50, MotionEvent.ACTION_UP, x, y, 0)
        rootLayout.dispatchTouchEvent(down)
        rootLayout.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()
    }

    fun dispatchTouchScroll(dx: Float, dy: Float) {
        webView?.scrollBy(dx.toInt(), dy.toInt())
    }

    override fun onStop() {
        super.onStop()
        exoPlayer?.release()
        exoPlayer = null
        webView?.destroy()
        webView = null
    }
}
