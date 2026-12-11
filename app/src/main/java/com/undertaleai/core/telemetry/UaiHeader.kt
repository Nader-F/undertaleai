package com.undertaleai.core.telemetry

/**
 * Cabecera de 25 palabras del paquete UAI (índices 0..24).
 * Los valores escalados se reconstruyen a unidades reales:
 *  - x, y        = word / 4
 *  - hspeed, vspeed = word / 64
 *  - sp          = word / 16
 *  - border[4]   = word (sin escalar)
 */
data class UaiHeader(
    val magic: Int,
    val version: Int,
    val hazardCount: Int,
    val frame: Int,
    val room: Int,
    val mnFight: Int,
    val myFight: Int,
    val bmEnUno: Int,
    val hp: Int,
    val maxHp: Int,
    val km: Int,
    val invc: Int,
    val x: Float,
    val y: Float,
    val hspeed: Float,
    val vspeed: Float,
    val movement: Int,
    val jumpStage: Int,
    val keys: Int,
    val sp: Float,
    val border: FloatArray,
    val turnTimer: Int
)
