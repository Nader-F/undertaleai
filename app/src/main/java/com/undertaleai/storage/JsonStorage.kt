package com.undertaleai.storage

import android.content.Context
import com.undertaleai.learning.AttackPatternRecord
import com.undertaleai.learning.DecisionRecord
import com.undertaleai.learning.Experience
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Almacenamiento persistente de experiencias en JSON (archivo interno de la app).
 * Separado de la lógica de aprendizaje para poder versionar el formato.
 *
 * Mejoras Fase 4:
 *  - Persistencia de patrones de ataque
 *  - Persistencia de sesiones de juego
 *  - Persistencia de registros de decisiones
 *  - Persistencia de métricas de aprendizaje
 */
class JsonStorage(context: Context) {

    private val dir = File(context.filesDir, "experiences")
    private val VERSION = 2 // Incrementado en Fase 4

    init { dir.mkdirs() }

    // ========================================================================
    // Experiencias (Existente - Fase 3)
    // ========================================================================

    fun save(file: String, experiences: List<Experience>) {
        val arr = JSONArray()
        for (e in experiences) {
            val o = JSONObject()
            o.put("frame", e.frame)
            o.put("hx", e.hx)
            o.put("hy", e.hy)
            o.put("action", e.action)
            o.put("reward", e.reward)
            o.put("hp", e.hp)
            o.put("result", e.result)
            o.put("sessionId", e.sessionId)
            o.put("timestampNs", e.timestampNs)
            o.put("heartMode", e.heartMode)
            o.put("predictionConfidence", e.predictionConfidence)
            o.put("dangerCount", e.dangerCount)
            o.put("nearestDangerDist", e.nearestDangerDist)
            val hz = JSONArray()
            for (h in e.hazards) hz.put(JSONArray(listOf(h[0], h[1], h[2], h[3], h[4], h[5])))
            o.put("hazards", hz)
            arr.put(o)
        }
        val root = JSONObject().put("version", VERSION).put("count", experiences.size).put("items", arr)
        File(dir, file).writeText(root.toString())
    }

    fun load(file: String): List<Experience> {
        val f = File(dir, file)
        if (!f.exists()) return emptyList()
        val root = JSONObject(f.readText())
        val arr = root.getJSONArray("items")
        val out = ArrayList<Experience>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val hzArr = o.getJSONArray("hazards")
            val hazards = ArrayList<FloatArray>(hzArr.length())
            for (j in 0 until hzArr.length()) {
                val a = hzArr.getJSONArray(j)
                hazards.add(floatArrayOf(a.getDouble(0).toFloat(), a.getDouble(1).toFloat(),
                    a.getDouble(2).toFloat(), a.getDouble(3).toFloat(),
                    a.getDouble(4).toFloat(), a.getDouble(5).toFloat()))
            }
            out.add(Experience(
                o.getInt("frame"), o.getDouble("hx").toFloat(), o.getDouble("hy").toFloat(),
                hazards, o.getString("action"), o.getDouble("reward").toFloat(),
                o.getInt("hp"), o.getString("result"),
                sessionId = o.optString("sessionId", ""),
                timestampNs = o.optLong("timestampNs", 0),
                heartMode = o.optString("heartMode", "UNKNOWN"),
                predictionConfidence = o.optDouble("predictionConfidence", 0.0).toFloat(),
                dangerCount = o.optInt("dangerCount", 0),
                nearestDangerDist = o.optDouble("nearestDangerDist", -1.0).toFloat()
            ))
        }
        return out
    }

    // ========================================================================
    // Mejoras Fase 4: Persistencia de sesiones
    // ========================================================================

    /** Guarda metadatos de una sesión de juego. */
    fun saveSession(file: String, sessionId: String, startTimeNs: Long, endTimeNs: Long,
                    totalFrames: Int, totalRewards: Float, hpStart: Int, hpEnd: Int) {
        val root = JSONObject()
        root.put("sessionId", sessionId)
        root.put("startTimeNs", startTimeNs)
        root.put("endTimeNs", endTimeNs)
        root.put("totalFrames", totalFrames)
        root.put("totalRewards", totalRewards)
        root.put("hpStart", hpStart)
        root.put("hpEnd", hpEnd)
        root.put("version", VERSION)
        File(dir, file).writeText(root.toString())
    }

    /** Carga metadatos de una sesión (o null si no existe). */
    fun loadSession(file: String): Map<String, Any>? {
        val f = File(dir, file)
        if (!f.exists()) return null
        val root = JSONObject(f.readText())
        return mapOf(
            "sessionId" to root.optString("sessionId", ""),
            "startTimeNs" to root.optLong("startTimeNs", 0),
            "endTimeNs" to root.optLong("endTimeNs", 0),
            "totalFrames" to root.optInt("totalFrames", 0),
            "totalRewards" to root.optDouble("totalRewards", 0.0),
            "hpStart" to root.optInt("hpStart", 0),
            "hpEnd" to root.optInt("hpEnd", 0)
        )
    }

    // ========================================================================
    // Mejoras Fase 4: Persistencia de patrones de ataque
    // ========================================================================

    /** Guarda patrones de ataque reconocidos. */
    fun saveAttackPatterns(file: String, patterns: Map<String, Int>) {
        val arr = JSONArray()
        for ((pattern, count) in patterns) {
            val o = JSONObject()
            o.put("pattern", pattern)
            o.put("count", count)
            arr.put(o)
        }
        val root = JSONObject().put("version", VERSION).put("count", patterns.size).put("items", arr)
        File(dir, file).writeText(root.toString())
    }

    /** Carga patrones de ataque (o mapa vacío si no existe). */
    fun loadAttackPatterns(file: String): Map<String, Int> {
        val f = File(dir, file)
        if (!f.exists()) return emptyMap()
        val root = JSONObject(f.readText())
        val arr = root.getJSONArray("items")
        val out = mutableMapOf<String, Int>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out[o.getString("pattern")] = o.getInt("count")
        }
        return out
    }

    /** Guarda registros individuales de patrones de ataque. */
    fun saveAttackPatternRecords(file: String, records: List<AttackPatternRecord>) {
        val arr = JSONArray()
        for (r in records) {
            val o = JSONObject()
            o.put("pattern", r.patternDescription.lowercase())
            o.put("frame", r.frame)
            o.put("dangerCount", r.dangerCount)
            o.put("result", r.result)
            o.put("confidence", r.confidence.toDouble())
            o.put("sessionId", r.sessionId)
            o.put("timestampNs", r.timestampNs)
            arr.put(o)
        }
        val root = JSONObject().put("version", VERSION).put("count", records.size).put("items", arr)
        File(dir, file).writeText(root.toString())
    }

    /** Carga registros individuales de patrones de ataque (o lista vacía si no existe). */
    fun loadAttackPatternRecords(file: String): List<AttackPatternRecord> {
        val f = File(dir, file)
        if (!f.exists()) return emptyList()
        val root = JSONObject(f.readText())
        val arr = root.getJSONArray("items")
        val out = ArrayList<AttackPatternRecord>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(AttackPatternRecord(
                patternDescription = o.getString("pattern"),
                frame = o.getInt("frame"),
                dangerCount = o.getInt("dangerCount"),
                result = o.getString("result"),
                confidence = o.optDouble("confidence", 0.0).toFloat(),
                sessionId = o.optString("sessionId", ""),
                timestampNs = o.optLong("timestampNs", 0)
            ))
        }
        return out
    }

    // ========================================================================
    // Mejoras Fase 4: Persistencia de registros de decisiones
    // ========================================================================

    /** Guarda registros de decisiones para análisis posterior. */
    fun saveDecisionRecords(file: String, records: List<DecisionRecord>) {
        val arr = JSONArray()
        for (r in records) {
            val o = JSONObject()
            o.put("frame", r.frame)
            o.put("hx", r.hx)
            o.put("hy", r.hy)
            o.put("chosenAction", r.chosenAction)
            val altArr = JSONArray()
            for (a in r.alternativeActions) altArr.put(a)
            o.put("alternativeActions", altArr)
            o.put("dangerBefore", r.dangerBefore)
            o.put("dangerAfter", r.dangerAfter)
            o.put("reward", r.reward)
            o.put("heartMode", r.heartMode)
            o.put("sessionId", r.sessionId)
            o.put("timestampNs", r.timestampNs)
            arr.put(o)
        }
        val root = JSONObject().put("version", VERSION).put("count", records.size).put("items", arr)
        File(dir, file).writeText(root.toString())
    }

    /** Carga registros de decisiones (o lista vacía si no existe). */
    fun loadDecisionRecords(file: String): List<DecisionRecord> {
        val f = File(dir, file)
        if (!f.exists()) return emptyList()
        val root = JSONObject(f.readText())
        val arr = root.getJSONArray("items")
        val out = ArrayList<DecisionRecord>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val altArr = o.getJSONArray("alternativeActions")
            val alternatives = ArrayList<String>(altArr.length())
            for (j in 0 until altArr.length()) alternatives.add(altArr.getString(j))
            out.add(DecisionRecord(
                frame = o.getInt("frame"),
                hx = o.getDouble("hx").toFloat(),
                hy = o.getDouble("hy").toFloat(),
                chosenAction = o.getString("chosenAction"),
                alternativeActions = alternatives,
                dangerBefore = o.getDouble("dangerBefore").toFloat(),
                dangerAfter = o.getDouble("dangerAfter").toFloat(),
                reward = o.getDouble("reward").toFloat(),
                heartMode = o.getString("heartMode"),
                sessionId = o.getString("sessionId"),
                timestampNs = o.optLong("timestampNs", 0)
            ))
        }
        return out
    }

    /** Lista los archivos de experiencia disponibles en el directorio. */
    fun listExperienceFiles(): List<String> {
        return dir.listFiles()?.map { it.name } ?: emptyList()
    }

    /** Borra un archivo de experiencia específico. */
    fun deleteFile(file: String): Boolean {
        return File(dir, file).delete()
    }
}
