package com.undertaleai.capture

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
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
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import java.nio.ByteBuffer

/**
 * Servicio de captura de pantalla con MediaProjection.
 *
 * Flujo:
 *  1. MainActivity obtiene el permiso (createScreenCaptureIntent) y llama a start().
 *  2. El servicio crea el MediaProjection, un ImageReader y un VirtualDisplay.
 *  3. Cada frame se convierte a Bitmap y se entrega al [listener].
 *  4. Se mide FPS y latencia (captureTimeNanos -> entrega).
 *
 * IMPORTANTE: MediaProjection requiere que el usuario autorice la captura (diálogo del sistema).
 * La captura real solo puede verificarse compilando e instalando la app (fase posterior).
 */
class ScreenCaptureService : Service() {

    companion object {
        const val ACTION_START = "com.undertaleai.START_CAPTURE"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_DATA = "data"
        const val CHANNEL_ID = "capture"
        const val ONGOING_NOTIFICATION_ID = 1

        @Volatile
        var instance: ScreenCaptureService? = null
            private set

        private val listeners = java.util.concurrent.CopyOnWriteArrayList<Listener>()

        fun addListener(l: Listener) { listeners.add(l) }
        fun removeListener(l: Listener) { listeners.remove(l) }
    }

    interface Listener {
        fun onFrame(frame: CaptureFrame)
        fun onCaptureStopped()
    }

    private var projection: MediaProjection? = null
    private var projectionCallback: MediaProjection.Callback? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private val handler = Handler(Looper.getMainLooper())

    // Configuración de captura (actualizable desde Settings)
    @Volatile
    var captureWidth: Int = 0
    @Volatile
    var captureHeight: Int = 0
    @Volatile
    var targetFps: Int = 30
    @Volatile
    var downscaleEnabled: Boolean = true

    // Métricas
    @Volatile
    var frameCount: Long = 0
        private set
    @Volatile
    var lastFps: Float = 0f
        private set
    @Volatile
    var lastLatencyMs: Double = 0.0
        private set
    private var fpsWindowStart = 0L
    private var fpsFrames = 0L
    private var lastFrameTime = 0L

    /** Aplica nueva configuración de captura (llamar desde Settings) */
    fun updateCaptureConfig(width: Int, height: Int, fps: Int, downscale: Boolean) {
        captureWidth = width
        captureHeight = height
        targetFps = fps
        downscaleEnabled = downscale
        // Reiniciar captura si ya está activa
        if (projection != null) {
            restartCapture()
        }
    }

    private fun restartCapture() {
        virtualDisplay?.release()
        imageReader?.close()
        val w = if (downscaleEnabled) captureWidth else resources.displayMetrics.widthPixels
        val h = if (downscaleEnabled) captureHeight else resources.displayMetrics.heightPixels
        val dpi = resources.displayMetrics.densityDpi
        imageReader = ImageReader.newInstance(w, h, PixelFormat.RGBA_8888, 2).also { reader ->
            reader.setOnImageAvailableListener({ r -> onImage(r.acquireLatestImage()) }, handler)
        }
        virtualDisplay = projection?.createVirtualDisplay(
            "UndertaleAI",
            w, h, dpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader?.surface, null, handler
        )
        fpsWindowStart = SystemClock.elapsedRealtime()
        frameCount = 0
        fpsFrames = 0
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val code = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
                val data = intent.getParcelableExtra<android.content.Intent>(EXTRA_DATA)
                startCapture(code, data)
            }
        }
        return START_NOT_STICKY
    }

    private fun startCapture(resultCode: Int, data: android.content.Intent?) {
        if (data == null) { stopSelf(); return }
        startForeground(ONGOING_NOTIFICATION_ID, buildNotification())

        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val mp = mpm.getMediaProjection(resultCode, data)
        if (mp == null) { stopSelf(); return }
        val callback = object : MediaProjection.Callback() {
            override fun onStop() { onCaptureStopped() }
        }
        projectionCallback = callback
        mp.registerCallback(callback, handler)
        projection = mp

        // Usar resolución configurada o nativa
        val displayW = resources.displayMetrics.widthPixels
        val displayH = resources.displayMetrics.heightPixels
        val w = if (downscaleEnabled && captureWidth > 0) captureWidth else displayW
        val h = if (downscaleEnabled && captureHeight > 0) captureHeight else displayH
        val dpi = resources.displayMetrics.densityDpi

        imageReader = ImageReader.newInstance(
            w, h, PixelFormat.RGBA_8888, 2
        ).also { reader ->
            reader.setOnImageAvailableListener({ r -> onImage(r.acquireLatestImage()) }, handler)
        }

        virtualDisplay = projection?.createVirtualDisplay(
            "UndertaleAI",
            w, h, dpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader?.surface, null, handler
        )
        fpsWindowStart = SystemClock.elapsedRealtime()
        frameCount = 0
        fpsFrames = 0
        lastFrameTime = 0
    }

    private fun onImage(image: Image?) {
        if (image == null) return
        val now = SystemClock.elapsedRealtime()
        
        // Frame rate limiting
        val frameIntervalMs = 1000 / targetFps
        if (now - lastFrameTime < frameIntervalMs) {
            image.close()
            return
        }
        lastFrameTime = now

        val start = SystemClock.elapsedRealtimeNanos()
        try {
            val plane = image.planes[0]
            val buffer: ByteBuffer = plane.buffer
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            val w = image.width
            val h = image.height
            val pixels = IntArray(w * h)
            if (pixelStride == 4 && rowStride == w * 4) {
                // Copia directa RGBA_8888 -> ARGB (Android es little-endian: RGBA en memoria = ARGB en Int)
                buffer.rewind()
                buffer.asIntBuffer().get(pixels)
            } else {
                // Conversión con padding de fila
                val rowBytes = w * pixelStride
                val tmp = ByteArray(rowBytes)
                for (y in 0 until h) {
                    buffer.position(y * rowStride)
                    buffer.get(tmp, 0, rowBytes)
                    for (x in 0 until w) {
                        val i = x * pixelStride
                        val r = tmp[i].toInt() and 0xFF
                        val g = tmp[i + 1].toInt() and 0xFF
                        val b = tmp[i + 2].toInt() and 0xFF
                        pixels[y * w + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                    }
                }
            }
            val bitmap = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
            val latency = SystemClock.elapsedRealtimeNanos() - start
            frameCount++
            fpsFrames++
            val elapsed = now - fpsWindowStart
            if (elapsed >= 1000) {
                lastFps = fpsFrames * 1000f / elapsed
                fpsFrames = 0
                fpsWindowStart = now
            }
            lastLatencyMs = latency / 1_000_000.0
            val f = CaptureFrame(bitmap, w, h, start, latency)
            listeners.forEach { it.onFrame(f) }
        } finally {
            image.close()
        }
    }

    private fun onCaptureStopped() {
        listeners.forEach { it.onCaptureStopped() }
        cleanup()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun cleanup() {
        virtualDisplay?.release(); virtualDisplay = null
        imageReader?.close(); imageReader = null
        val cb = projectionCallback
        if (cb != null) projection?.unregisterCallback(cb)
        projectionCallback = null
        projection = null
    }

    override fun onDestroy() {
        cleanup()
        instance = null
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        val mgr = getSystemService(NotificationManager::class.java)
        val ch = NotificationChannel(CHANNEL_ID, "Captura", NotificationManager.IMPORTANCE_LOW)
        mgr.createNotificationChannel(ch)
    }

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Undertale AI")
            .setContentText("Capturando pantalla…")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .build()
}
