package com.undertaleai.vision.tracking

import com.undertaleai.vision.Danger
import com.undertaleai.vision.DangerType
import kotlin.math.hypot

/**
 * Un objeto rastreado a través de múltiples fotogramas.
 *
 * Conserva identidad estable para que la misma detección no se cuente como objetos
 * distintos en cada fotograma, permitiendo estimar velocidad y detectar peligros
 * que desaparecen temporalmente.
 */
data class TrackedObject(
    /** Identificador único del objeto dentro de la sesión de tracking. */
    val id: Int,
    /** Tipo de peligro (BONE, BLASTER, OTHER). */
    val type: DangerType,
    /** Posición actual X. */
    val x: Float,
    /** Posición actual Y. */
    val y: Float,
    /** Posición X del fotograma anterior (null si no hay histórico). */
    val prevX: Float?,
    /** Posición Y del fotograma anterior (null si no hay histórico). */
    val prevY: Float?,
    /** Velocidad estimada en X (píxeles por fotograma). */
    val vx: Float,
    /** Velocidad estimada en Y (píxeles por fotograma). */
    val vy: Float,
    /** Tamaño estimado del objeto (diámetro o lado, en píxeles). */
    val size: Float,
    /** Confianza de la última detección (0..1). */
    val confidence: Float,
    /** Número de fotogramas consecutivos sin detección de este objeto. */
    val framesMissing: Int,
    /** Número total de fotogramas en los que se ha visto este objeto. */
    val framesSeen: Int
) {
    /** Distancia desde el centro del objeto hasta una posición dada. */
    fun distanceTo(px: Float, py: Float): Float = hypot((x - px).toDouble(), (y - py).toDouble()).toFloat()

    /** El objeto se considera activo si ha sido visto recientemente. */
    fun isActive(maxMissing: Int): Boolean = framesMissing <= maxMissing
}

/**
 * Rastreador temporal de objetos visuales.
 *
 * Asocia detecciones de un fotograma con objetos rastreados existentes usando proximidad
 * y tipo. Objetos no asociados se marcan como faltantes y se eliminan tras superar
 * [maxMissingFrames]. Nuevas detecciones no asociadas crean nuevos objetos.
 */
class ObjectTracker(
    /** Distancia máxima (píxeles) para asociar una detección con un objeto existente. */
    private val associationDistance: Float = 40f,
    /** Máximo de fotogramas que un objeto puede estar ausente antes de eliminarse. */
    private val maxMissingFrames: Int = 5,
    /** Distancia máxima para considerar que dos detecciones son el mismo objeto */
    private val maxAssociationDistance: Float = 40f
) {

    private var nextId = 0
    private val trackedObjects = mutableMapOf<Int, TrackedObject>()

    /** Todos los objetos rastreados actualmente (incluyendo los que faltan). */
    val allObjects: List<TrackedObject> get() = trackedObjects.values.toList()

    /** Solo los objetos activos (no han superado maxMissingFrames). */
    val activeObjects: List<TrackedObject> get() =
        trackedObjects.values.filter { it.isActive(maxMissingFrames) }

    /** Peligros activos como lista plana [Danger]. */
    val activeDangers: List<Danger> get() =
        activeObjects.map { obj ->
            Danger(obj.x, obj.y, obj.type, obj.confidence)
        }

    /**
     * Actualiza el tracker con las detecciones del fotograma actual.
     *
     * @param dangers peligros detectados en el frame actual
     * @param timestampNs marca de tiempo del frame (reservada para futuro)
     */
    fun update(dangers: List<Danger>, timestampNs: Long = System.currentTimeMillis() * 1_000_000) {
        val remaining = dangers.toMutableList()
        val updated = mutableMapOf<Int, TrackedObject>()

        // 1. Asociar cada detección con el objeto existente más cercano del mismo tipo
        for (danger in remaining) {
            val bestMatch = trackedObjects.values
                .filter { it.type == danger.type }
                .filter { it.isActive(maxMissingFrames) }
                .minByOrNull { obj ->
                    obj.distanceTo(danger.x, danger.y)
                }

            if (bestMatch != null && bestMatch.distanceTo(danger.x, danger.y) <= maxAssociationDistance) {
                // Actualizar objeto existente con nueva posición
                val vx = if (bestMatch.prevX != null) danger.x - bestMatch.prevX!! else 0f
                val vy = if (bestMatch.prevY != null) danger.y - bestMatch.prevY!! else 0f
                val smoothedVx = (bestMatch.vx * 0.7f + vx * 0.3f)
                val smoothedVy = (bestMatch.vy * 0.7f + vy * 0.3f)
                updated[bestMatch.id] = TrackedObject(
                    id = bestMatch.id,
                    type = danger.type,
                    x = danger.x,
                    y = danger.y,
                    prevX = bestMatch.x,
                    prevY = bestMatch.y,
                    vx = smoothedVx,
                    vy = smoothedVy,
                    size = bestMatch.size * 0.5f + (danger.confidence * 20f) * 0.5f,
                    confidence = danger.confidence,
                    framesMissing = 0,
                    framesSeen = bestMatch.framesSeen + 1
                )
            } else {
                // Nueva detección no asociada: crear objeto
                val newId = nextId++
                updated[newId] = TrackedObject(
                    id = newId,
                    type = danger.type,
                    x = danger.x,
                    y = danger.y,
                    prevX = null,
                    prevY = null,
                    vx = 0f,
                    vy = 0f,
                    size = danger.confidence * 20f,
                    confidence = danger.confidence,
                    framesMissing = 0,
                    framesSeen = 1
                )
            }
        }

        // 2. Incrementar framesMissing para objetos no actualizados y conservar los activos
        for ((id, obj) in trackedObjects) {
            if (!updated.containsKey(id)) {
                if (obj.framesMissing < maxMissingFrames) {
                    updated[id] = obj.copy(
                        framesMissing = obj.framesMissing + 1,
                        confidence = obj.confidence * 0.8f // degradar confianza por no ver
                    )
                }
                // Si supera maxMissingFrames, se elimina del mapa
            }
        }

        trackedObjects.clear()
        trackedObjects.putAll(updated)
    }

    /** Obtiene peligros activos como lista de [Danger]. */
    fun getActiveDangers(): List<Danger> = activeDangers

    /** Obtiene objetos activos como lista de [TrackedObject]. */
    fun getActiveObjects(): List<TrackedObject> = activeObjects

    /** Limpia todo el estado del tracker. */
    fun reset() {
        trackedObjects.clear()
        nextId = 0
    }

    /** Cantidad de objetos actualmente rastreados (activos). */
    val count: Int get() = activeObjects.size
}

/**
 * Datos de peligro enriquecidos con información de tracking.
 */
data class TrackedDanger(
    val x: Float,
    val y: Float,
    val type: DangerType,
    val confidence: Float,
    val vx: Float,
    val vy: Float,
    val framesSeen: Int,
    val framesMissing: Int,
    val size: Float,
    val id: Int
) {
    fun toDanger(): Danger = Danger(x, y, type, confidence)
}
