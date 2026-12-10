package com.rouzai.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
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
import android.util.DisplayMetrics
import android.view.WindowManager
import java.util.concurrent.atomic.AtomicBoolean

/** Captures screen frames after Android consent. Current stage validates frames, not game objects. */
class ScreenVisionService : Service() {
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    private var thread: HandlerThread? = null
    private var handler: Handler? = null
    private val busy = AtomicBoolean(false)
    private var frames = 0L
    private var lastWrite = 0L

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel("rouz_vision", "ROUZ AI Vision", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        startForeground(4103, makeNotification("Ожидание видеопотока"))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, 0) ?: 0
        val data = if (Build.VERSION.SDK_INT >= 33) intent?.getParcelableExtra(EXTRA_DATA, Intent::class.java)
            else @Suppress("DEPRECATION") intent?.getParcelableExtra(EXTRA_DATA)
        if (resultCode == 0 || data == null) {
            saveStatus("permission_missing")
            stopSelf()
            return START_NOT_STICKY
        }
        startCapture(resultCode, data)
        return START_NOT_STICKY
    }

    private fun startCapture(resultCode: Int, data: Intent) {
        if (projection != null) return
        try {
            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = manager.getMediaProjection(resultCode, data)
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            (getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
            val width = metrics.widthPixels.coerceAtLeast(1)
            val height = metrics.heightPixels.coerceAtLeast(1)
            thread = HandlerThread("RouzVision").also { it.start() }
            handler = Handler(thread!!.looper)
            reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
            reader!!.setOnImageAvailableListener({ source ->
                val frame = source.acquireLatestImage() ?: return@setOnImageAvailableListener
                if (busy.compareAndSet(false, true)) {
                    try { inspectFrame(frame) } finally { frame.close(); busy.set(false) }
                } else frame.close()
            }, handler)
            projection!!.registerCallback(object : MediaProjection.Callback() {
                override fun onStop() {
                    saveStatus("stopped_by_system")
                    stopCapture()
                    stopSelf()
                }
            }, handler)
            display = projection!!.createVirtualDisplay(
                "ROUZ-AI-Screen", width, height, metrics.densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader!!.surface, null, handler
            )
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putInt("vision_width", width).putInt("vision_height", height).putLong("vision_frames", 0L).apply()
            saveStatus("capturing")
            notifyStatus("Захват экрана активен")
        } catch (_: Exception) {
            saveStatus("capture_error")
            notifyStatus("Ошибка захвата экрана")
            stopCapture()
            stopSelf()
        }
    }

    private fun inspectFrame(frame: Image) {
        frames++
        val buffer = frame.planes.firstOrNull()?.buffer ?: return
        val bytes = ByteArray(minOf(buffer.remaining(), 4096))
        buffer.get(bytes)
        var sum = 0L
        var count = 0
        var i = 0
        while (i + 2 < bytes.size) {
            val r = bytes[i].toInt() and 255
            val g = bytes[i + 1].toInt() and 255
            val b = bytes[i + 2].toInt() and 255
            sum += (r * 299L + g * 587L + b * 114L) / 1000L
            count++
            i += 4
        }
        val now = System.currentTimeMillis()
        if (now - lastWrite > 1000L) {
            lastWrite = now
            getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putLong("vision_frames", frames)
                .putLong("vision_last_frame", now)
                .putLong("vision_luminance", if (count > 0) sum / count else 0L)
                .apply()
            notifyStatus("Кадров получено: $frames")
        }
    }

    private fun saveStatus(value: String) {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString("vision_status", value).apply()
    }

    private fun stopCapture() {
        display?.release(); display = null
        reader?.setOnImageAvailableListener(null, null)
        reader?.close(); reader = null
        projection?.stop(); projection = null
        thread?.quitSafely(); thread = null; handler = null
        saveStatus("stopped")
    }

    private fun makeNotification(message: String): Notification {
        val builder = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, "rouz_vision")
            else @Suppress("DEPRECATION") Notification.Builder(this)
        return builder.setContentTitle("ROUZ AI — зрение").setContentText(message)
            .setSmallIcon(android.R.drawable.ic_menu_view).setOngoing(true).build()
    }

    private fun notifyStatus(message: String) {
        getSystemService(NotificationManager::class.java).notify(4103, makeNotification(message))
    }

    override fun onDestroy() { stopCapture(); super.onDestroy() }
    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_DATA = "projection_data"
        const val PREFS = "rouz_settings"
    }
}
