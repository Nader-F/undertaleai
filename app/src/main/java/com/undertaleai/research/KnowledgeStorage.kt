package com.undertaleai.research

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Almacenamiento simple basado en archivos JSON para la base de conocimiento.
 * Reemplaza a Room para evitar problemas con Kapt/Kotlin 2.0.
 */
class KnowledgeStorage(private val context: Context) {

    private val knowledgeDir = File(context.filesDir, "knowledge")
    private val sourcesDir = File(context.filesDir, "knowledge_sources")
    private val json = Json { ignoreUnknownKeys = true }

    init {
        knowledgeDir.mkdirs()
        sourcesDir.mkdirs()
    }

    // ==================== Entradas de conocimiento ====================

    suspend fun saveEntry(entry: GameKnowledgeEntry) {
        val file = File(knowledgeDir, "${entry.id}.json")
        file.writeText(json.encodeToString(entry))
    }

    suspend fun loadEntry(id: String): GameKnowledgeEntry? {
        val file = File(knowledgeDir, "$id.json")
        return if (file.exists()) {
            json.decodeFromString<GameKnowledgeEntry>(file.readText())
        } else null
    }

    suspend fun loadEntriesByGame(gameId: String): List<GameKnowledgeEntry> {
        return knowledgeDir.listFiles()
            ?.filter { it.extension == "json" }
            ?.mapNotNull { file ->
                try {
                    val entry = json.decodeFromString<GameKnowledgeEntry>(file.readText())
                    if (entry.gameId == gameId) entry else null
                } catch (e: Exception) {
                    null
                }
            } ?: emptyList()
    }

    suspend fun loadEntriesByTopic(gameId: String, topic: String): List<GameKnowledgeEntry> {
        return loadEntriesByGame(gameId).filter { it.topic == topic }
    }

    suspend fun deleteGameKnowledge(gameId: String) {
        knowledgeDir.listFiles()?.filter { it.extension == "json" }?.forEach { file ->
            try {
                val entry = json.decodeFromString<GameKnowledgeEntry>(file.readText())
                if (entry.gameId == gameId) file.delete()
            } catch (e: Exception) { /* ignore */ }
        }
    }

    // ==================== Fuentes ====================

    suspend fun saveSource(source: ResearchSource) {
        val file = File(sourcesDir, "${source.id}.json")
        file.writeText(json.encodeToString(source))
    }

    suspend fun loadSourcesByGame(gameId: String): List<ResearchSource> {
        return sourcesDir.listFiles()
            ?.filter { it.extension == "json" }
            ?.mapNotNull { file ->
                try {
                    val source = json.decodeFromString<ResearchSource>(file.readText())
                    if (source.gameId == gameId) source else null
                } catch (e: Exception) {
                    null
                }
            } ?: emptyList()
    }

    suspend fun deleteGameSources(gameId: String) {
        sourcesDir.listFiles()?.filter { it.extension == "json" }?.forEach { file ->
            try {
                val source = json.decodeFromString<ResearchSource>(file.readText())
                if (source.gameId == gameId) file.delete()
            } catch (e: Exception) { /* ignore */ }
        }
    }

    // ==================== Acceso combinado (compatibilidad con API anterior) ====================

    suspend fun saveAll(entries: List<GameKnowledgeEntry>, sources: List<ResearchSource>) {
        for (entry in entries) saveEntry(entry)
        for (source in sources) saveSource(source)
    }

    fun getKnowledgeDir(): File = knowledgeDir
    fun getSourcesDir(): File = sourcesDir
}

/** Instancia singleton del storage (se inicializa desde WebResearchModule). */
var KnowledgeStorageInstance: KnowledgeStorage? = null
