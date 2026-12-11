package com.undertaleai.core.telemetry

/**
 * Paquete UAI completo: cabecera + lista de peligros + palabras crudas (para depuración).
 */
data class UaiPacket(
    val header: UaiHeader,
    val hazards: List<UaiHazard>,
    val rawWords: IntArray
) {
    val hazardCount: Int get() = hazards.size
}
