package com.undertaleai.core.telemetry

/**
 * Un peligro (hueso, blaster, proyectil, plataforma…) codificado en 7 palabras.
 *  - cls  = word低 byte
 *  - type = word高 byte
 *  - x, y = word / 4
 *  - vx, vy = word / 64
 *  - e1, e2 = enteros sin escalar (uso dependiente del tipo de peligro)
 */
data class UaiHazard(
    val cls: Int,
    val type: Int,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val e1: Int,
    val e2: Int
)
