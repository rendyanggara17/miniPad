package dev.vulcanlauncher.share

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.util.DisplayMetrics
import android.view.Display
import android.widget.Toast
import dev.vulcanlauncher.EntryActivity
import dev.vulcanlauncher.R
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Screen-share session foreground service. Started only from the explicit Settings → Screen share action after the
 * system MediaProjection consent dialog returns OK. Keeps one VirtualDisplay → ImageReader → JPEG pipeline while a
 * browser viewer is connected, serves the local-only viewer and manual clipboard bridge from [ScreenShareServer], and
 * ends capture immediately on Stop/revoke/onDestroy. Nothing is persisted or uploaded anywhere.
 */
class ScreenShareService : Service() {
    companion object {
        private const val CHANNEL_ID = "minipad_screen_share"
        private const val NOTIFICATION_ID = 4201
        private const val ACTION_START = "dev.vulcanlauncher.share.action.START"
        private const val ACTION_STOP = "dev.vulcanlauncher.share.action.STOP"
        private const val EXTRA_RESULT_CODE = "resultCode"
        private const val EXTRA_RESULT_DATA = "resultData"
        private const val FRAME_INTERVAL_MS = 80L
        private const val MAX_SHARE_DIMENSION = 1280

        @Volatile private var instance: ScreenShareService? = null

        /** Local viewer URLs while sharing is active; empty otherwise. */
        @Volatile
        var activeUrls: List<String> = emptyList()
            private set

        /** True between tapping Start and the service either publishing a URL or failing. */
        @Volatile
        var isStarting: Boolean = false
            private set

        /** The most recent clipboard text received from the browser for this session (in memory only). */
        @Volatile
        var lastBrowserClipboard: String? = null
            private set

        /** Why the last start attempt failed, cleared on the next start or explicit stop. */
        @Volatile
        var lastError: String? = null
            private set

        /** Settings screen refreshes when the live share state changes. Invoked on the main thread. */
        var listener: (() -> Unit)? = null

        private val main = Handler(Looper.getMainLooper())

        private fun notifyState() {
            main.post { listener?.invoke() }
        }

        fun start(context: Context, resultCode: Int, data: Intent) {
            if (instance != null || isStarting) return
            isStarting = true
            lastError = null
            lastBrowserClipboard = null
            activeUrls = emptyList()
            notifyState()
            val intent =
                Intent(context, ScreenShareService::class.java)
                    .setAction(ACTION_START)
                    .putExtra(EXTRA_RESULT_CODE, resultCode)
                    .putExtra(EXTRA_RESULT_DATA, data)
            runCatching { context.startForegroundService(intent) }
                .onFailure {
                    isStarting = false
                    lastError = context.getString(R.string.share_failed_start)
                    notifyState()
                }
        }

        fun stop(context: Context) {
            isStarting = false
            lastError = null
            lastBrowserClipboard = null
            activeUrls = emptyList()
            notifyState()
            runCatching { context.stopService(Intent(context, ScreenShareService::class.java)) }
        }

        /** Copies [text] into the viewer's "Load from tablet" slot. False when no session is active. */
        fun sendTabletClipboard(text: String): Boolean {
            val server = instance?.server ?: return false
            server.publishTabletClipboard(text)
            return true
        }
    }

    @Volatile private var server: ScreenShareServer? = null
    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var screenWidth = 0
    private var screenHeight = 0
    private var screenDensity = 0
    private var captureListenerAttached = false
    private var destroying = false
    private val processing = AtomicBoolean(false)
    @Volatile private var lastPublishAt = 0L
    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var captureThread: HandlerThread
    private lateinit var captureHandler: Handler

    private val frameListener = ImageReader.OnImageAvailableListener { reader -> drainLatestFrame(reader) }

    private fun drainLatestFrame(reader: ImageReader) {
        val image =
            try {
                reader.acquireLatestImage()
            } catch (_: Exception) {
                null
            } ?: return
        try {
            val now = android.os.SystemClock.elapsedRealtime()
            if (now - lastPublishAt < FRAME_INTERVAL_MS || !processing.compareAndSet(false, true)) return
            lastPublishAt = now
            try {
                val jpeg = imageToJpeg(image)
                if (jpeg != null) server?.publishFrame(jpeg)
            } finally {
                processing.set(false)
            }
        } finally {
            runCatching { image.close() }
        }
    }

    private val projectionCallback =
        object : MediaProjection.Callback() {
            override fun onStop() {
                mainHandler.post { if (!destroying) stopSelf() }
            }
        }

    override fun onCreate() {
        super.onCreate()
        instance = this
        captureThread = HandlerThread("minipad-share-capture").apply { start() }
        captureHandler = Handler(captureThread.looper)
        createChannel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                // Android requires startForegroundService callers to show the foreground notification promptly, before
                // the MediaProjection handshake and local server setup below.
                startForegroundCompat(buildNotification(getString(R.string.share_notification_starting), null))
                if (server != null) return START_NOT_STICKY
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                val data =
                    if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                    else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(EXTRA_RESULT_DATA) as? Intent
                    }
                if (resultCode != Activity.RESULT_OK || data == null) {
                    fail(getString(R.string.share_failed_start))
                    return START_NOT_STICKY
                }
                startProjection(resultCode, data)
            }
            else -> stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun startProjection(resultCode: Int, data: Intent) {
        val manager = getSystemService(MediaProjectionManager::class.java)
        val mediaProjection =
            runCatching { manager?.getMediaProjection(resultCode, data) }.getOrNull()
                ?: return fail(getString(R.string.share_failed_start))
        projection = mediaProjection
        // Android 14+ requires the callback registered before the first (and only) createVirtualDisplay.
        runCatching { mediaProjection.registerCallback(projectionCallback, mainHandler) }
        val metrics = realMetrics()
        screenWidth = metrics.widthPixels
        screenHeight = metrics.heightPixels
        screenDensity = metrics.densityDpi
        val reader =
            runCatching { ImageReader.newInstance(screenWidth, screenHeight, PixelFormat.RGBA_8888, 2) }.getOrNull()
                ?: return fail(getString(R.string.share_failed_start))
        imageReader = reader
        val display =
            runCatching {
                mediaProjection.createVirtualDisplay(
                    "MiniPadShare",
                    screenWidth,
                    screenHeight,
                    screenDensity,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                    reader.surface,
                    null,
                    captureHandler,
                )
            }
                .getOrNull() ?: return fail(getString(R.string.share_failed_start))
        virtualDisplay = display
        val shareServer =
            runCatching {
                ScreenShareServer(
                    onBrowserClipboard = { text -> mainHandler.post { onBrowserClipboard(text) } },
                    onViewersChanged = { count -> mainHandler.post { updateCaptureListener(count) } },
                )
            }
                .getOrNull() ?: return fail(getString(R.string.share_failed_start))
        server = shareServer
        shareServer.start()
        val urls = localShareUrls(shareServer.port, shareServer.token)
        if (urls.isEmpty()) return fail(getString(R.string.share_no_wifi))
        activeUrls = urls
        isStarting = false
        lastError = null
        updateNotification()
        notifyState()
    }

    private fun onBrowserClipboard(text: String) {
        lastBrowserClipboard = text
        runCatching {
            getSystemService(ClipboardManager::class.java)
                ?.setPrimaryClip(ClipData.newPlainText(getString(R.string.share_clip_label), text))
        }
        runCatching { Toast.makeText(this, R.string.share_clipboard_received, Toast.LENGTH_SHORT).show() }
        notifyState()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        mainHandler.post {
            if (destroying || virtualDisplay == null) return@post
            resizeCapture()
        }
    }

    /**
     * Keeps the VirtualDisplay's mirrored frame at the current display rotation without creating a second projection.
     */
    private fun resizeCapture() {
        val metrics = realMetrics()
        if (metrics.widthPixels == screenWidth && metrics.heightPixels == screenHeight) return
        val display = virtualDisplay ?: return
        screenWidth = metrics.widthPixels
        screenHeight = metrics.heightPixels
        screenDensity = metrics.densityDpi
        val oldReader = imageReader
        val nextReader =
            runCatching { ImageReader.newInstance(screenWidth, screenHeight, PixelFormat.RGBA_8888, 2) }.getOrNull()
                ?: return
        imageReader = nextReader
        captureListenerAttached = false
        runCatching {
            display.resize(screenWidth, screenHeight, screenDensity)
            display.setSurface(nextReader.surface)
        }
            .onFailure {
                nextReader.close()
                oldReader?.let { imageReader = it }
                return
            }
        runCatching { oldReader?.setOnImageAvailableListener(null, null) }
        runCatching { oldReader?.close() }
        updateCaptureListener(if (server?.hasViewers() == true) 1 else 0)
    }

    /** Registers the ImageReader callback only while at least one browser viewer is connected. */
    private fun updateCaptureListener(viewerCount: Int) {
        val reader = imageReader ?: return
        if (viewerCount > 0) {
            if (captureListenerAttached) return
            runCatching {
                reader.setOnImageAvailableListener(frameListener, captureHandler)
                captureListenerAttached = true
                // A static screen may already have a queued frame with no new frame coming; publish it right away.
                captureHandler.post { if (captureListenerAttached && imageReader === reader) drainLatestFrame(reader) }
            }
        } else {
            if (!captureListenerAttached) return
            runCatching { reader.setOnImageAvailableListener(null, null) }
            captureListenerAttached = false
        }
    }

    private fun imageToJpeg(image: Image): ByteArray? {
        val plane = image.planes.firstOrNull() ?: return null
        val buffer = plane.buffer
        val pixelStride = plane.pixelStride
        val rowStride = plane.rowStride
        if (pixelStride <= 0) return null
        val paddedWidth = image.width + (rowStride - pixelStride * image.width) / pixelStride
        if (paddedWidth <= 0) return null
        val padded = Bitmap.createBitmap(paddedWidth, image.height, Bitmap.Config.ARGB_8888)
        buffer.rewind()
        padded.copyPixelsFromBuffer(buffer)
        val full =
            if (paddedWidth == image.width) padded
            else Bitmap.createBitmap(padded, 0, 0, image.width, image.height).also { padded.recycle() }
        // Keep JPEG encoding and Wi-Fi bandwidth light on a 1600x2560 tablet; the viewer page is desktop-sized.
        val longest = maxOf(full.width, full.height)
        val frame =
            if (longest > MAX_SHARE_DIMENSION) {
                val scale = MAX_SHARE_DIMENSION.toFloat() / longest
                val scaled =
                    Bitmap.createScaledBitmap(
                        full,
                        maxOf(1, (full.width * scale).toInt()),
                        maxOf(1, (full.height * scale).toInt()),
                        true,
                    )
                if (scaled !== full) full.recycle()
                scaled
            } else full
        return try {
            val out = ByteArrayOutputStream()
            if (frame.compress(Bitmap.CompressFormat.JPEG, 62, out)) out.toByteArray() else null
        } finally {
            frame.recycle()
        }
    }

    @Suppress("DEPRECATION")
    private fun realMetrics(): DisplayMetrics {
        val fallback = resources.displayMetrics
        val display = getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY)
        if (display == null) return DisplayMetrics().apply { setTo(fallback) }
        return DisplayMetrics().also { runCatching { display.getRealMetrics(it) } }.takeIf { it.widthPixels > 0 }
            ?: fallback
    }

    private fun fail(message: String) {
        isStarting = false
        lastError = message
        activeUrls = emptyList()
        notifyState()
        stopSelf()
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= 29)
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        else startForeground(NOTIFICATION_ID, notification)
    }

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel =
            NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.share_channel_name),
                    NotificationManager.IMPORTANCE_LOW,
                )
                .apply {
                    description = getString(R.string.share_channel_desc)
                    setShowBadge(false)
                }
        manager.createNotificationChannel(channel)
    }

    private fun updateNotification() {
        val url = activeUrls.firstOrNull() ?: return
        runCatching {
            getSystemService(NotificationManager::class.java)
                ?.notify(NOTIFICATION_ID, buildNotification(getString(R.string.share_notification_active), url))
        }
    }

    private fun buildNotification(text: String, url: String?): Notification {
        val stop =
            PendingIntent.getService(
                this,
                0,
                Intent(this, ScreenShareService::class.java).setAction(ACTION_STOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val open =
            PendingIntent.getActivity(
                this,
                1,
                Intent(this, EntryActivity::class.java).setAction(EntryActivity.ACTION_OPEN_SCREEN_SHARE),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val builder =
            Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_view)
                .setContentTitle(getString(R.string.share_notification_title))
                .setContentText(text)
                .setOngoing(true)
                .setContentIntent(open)
                .setCategory(Notification.CATEGORY_SERVICE)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setOnlyAlertOnce(true)
                .addAction(
                    Notification.Action.Builder(
                            android.R.drawable.ic_menu_close_clear_cancel,
                            getString(R.string.share_stop),
                            stop,
                        )
                        .build(),
                )
        if (url != null) builder.setStyle(Notification.BigTextStyle().bigText(url))
        return builder.build()
    }

    override fun onDestroy() {
        destroying = true
        val currentServer = server
        server = null
        runCatching { currentServer?.close() }
        runCatching { imageReader?.setOnImageAvailableListener(null, null) }
        runCatching { imageReader?.close() }
        imageReader = null
        captureListenerAttached = false
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        val currentProjection = projection
        projection = null
        runCatching { currentProjection?.unregisterCallback(projectionCallback) }
        runCatching { currentProjection?.stop() }
        if (::captureThread.isInitialized) captureThread.quitSafely()
        activeUrls = emptyList()
        isStarting = false
        if (instance === this) instance = null
        runCatching { stopForegroundCompat() }
        super.onDestroy()
        notifyState()
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE)
        else {
            @Suppress("DEPRECATION") stopForeground(true)
        }
    }
}
