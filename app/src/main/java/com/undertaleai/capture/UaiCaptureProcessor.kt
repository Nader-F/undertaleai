package com.undertaleai.capture

import android.graphics.Bitmap
import com.undertaleai.core.telemetry.UaiDecoder
import com.undertaleai.core.telemetry.UaiPacket
import android.os.SystemClock

/**
 * Procesa los frames capturados por MediaProjection extrayendo el paquete de telemetría UAI.
 *
 * Es el puente entre el módulo de captura y el núcleo de telemetría. Toma un
 * [CaptureFrame] (bitmap de pantalla) y devuelve el [UaiPacket] decodificado, si lo hay.
 * No depende de OpenCV ni de Pillow: reutiliza [UaiDecoder] que trabaja sobre ARGB puro.
 */
class UaiCaptureProcessor(private val decoder: UaiDecoder = UaiDecoder()) {

    /** Resultado del procesamiento de un frame. */
    data class ProcessedFrame(
        /** Paquete UAI decodificado (null si no se detectó paquete válido en este frame). */
        val packet: UaiPacket?,
        /** Frame de captura original. */
        val captureFrame: CaptureFrame,
        /** Tiempo que tardó la decodificación en milisegundos. */
        val decodeTimeMs: Double
    )

    /**
     * Decodifica un frame de captura buscando el paquete UAI.
     * El origen del paquete se detecta automáticamente dentro del decodificador.
     */
    fun process(frame: CaptureFrame): ProcessedFrame {
        val start = SystemClock.elapsedRealtimeNanos()
        val packet: UaiPacket? = decoder.decode(frame.bitmap)
        val decodeTimeMs = (SystemClock.elapsedRealtimeNanos() - start) / 1_000_000.0
        return ProcessedFrame(packet, frame, decodeTimeMs)
    }
}
