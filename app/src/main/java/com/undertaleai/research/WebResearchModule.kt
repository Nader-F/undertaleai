package com.undertaleai.research

import android.content.Context
import com.undertaleai.game.AttackPattern
import com.undertaleai.game.ControlConfig
import com.undertaleai.game.ControlScheme
import com.undertaleai.game.DangerType
import com.undertaleai.game.DetectionConfig
import com.undertaleai.game.DetectionMethod
import com.undertaleai.game.GameProfile
import com.undertaleai.game.Objective
import com.undertaleai.game.ObjectiveType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Módulo de investigación en Internet.
 *
 * Permite al agente investigar juegos nuevos extrayendo información de:
 *  - Documentación oficial
 *  - Wikis y guías
 *  - Mecánicas y reglas
 *  - Controles
 *  - Enemigos y ataques
 *  - Mapas y niveles
 *  - Objetivos y progresión
 *  - Estrategias y condiciones de victoria
 *
 * LIMITACIONES:
 *  - Solo usa fuentes públicas
 *  - No inicia sesión en cuentas de usuario
 *  - No almacena contraseñas ni claves API en texto plano
 *  - Respeta límites de datos configurados por el usuario
 *  - Solo consulta dominios autorizados
 */
class WebResearchModule @Suppress("UNUSED_PARAMETER") constructor(
    private val context: Context,
    private val searchEngine: SearchEngine,
    private val contentExtractor: ContentExtractor,
    private val knowledgeBuilder: KnowledgeBuilder,
    private val sourceTracker: SourceTracker,
    private val storage: KnowledgeStorage
) {

    private val MAX_SOURCES_DEFAULT = 20

    /**
     * Investiga un juego y construye un GameProfile estructurado.
     *
     * @param gameId ID del juego a investigar
     * @param queries Lista de consultas de búsqueda
     * @param maxSources Número máximo de fuentes a consultar
     * @return Resultado con el GameProfile generado o error
     */
    suspend fun researchGame(
        gameId: String,
        queries: List<String>,
        maxSources: Int = MAX_SOURCES_DEFAULT
    ): ResearchResult {
        return withContext(Dispatchers.Default) {
            val sources = mutableListOf<ResearchSource>()
            val entries = mutableListOf<GameKnowledgeEntry>()

            try {
                for (query in queries) {
                    if (sources.size >= maxSources) break

                    // 1. Buscar en Internet
                    val searchResults = searchEngine.search(query, maxSources - sources.size)

                    // 2. Extraer contenido de cada resultado
                    for (result in searchResults) {
                        if (sources.size >= maxSources) break

                        val extracted = contentExtractor.extract(result.url, result.title)
                        if (extracted == null) continue

                        // 3. Registrar fuente
                        val source = ResearchSource(
                            id = result.url.hashCode().toString(),
                            gameId = gameId,
                            url = result.url,
                            title = result.title,
                            topic = classifyTopic(extracted.content),
                            retrievedAt = System.currentTimeMillis(),
                            contentHash = extracted.content.hashCode().toString(),
                            relevanceScore = result.relevanceScore
                        )
                        sources.add(source)

                        // 4. Estructurar conocimiento
                        val entry = knowledgeBuilder.buildEntry(
                            gameId = gameId,
                            source = source,
                            content = extracted.content
                        )
                        entries.add(entry)
                    }
                }

                // 5. Guardar en almacenamiento local (JSON)
                storage.saveAll(entries, sources)

                // 6. Construir GameProfile
                val profile = buildGameProfile(gameId, entries)

                ResearchResult.Success(
                    profile = profile,
                    sources = sources,
                    entries = entries
                )
            } catch (e: Exception) {
                ResearchResult.Error(message = "Error investigando juego: ${e.message}", exception = e)
            }
        }
    }

    /** Consulta conocimiento estructurado sobre un juego. */
    suspend fun queryKnowledge(gameId: String, question: String): KnowledgeAnswer {
        val entries = storage.loadEntriesByGame(gameId)
        val sources = storage.loadSourcesByGame(gameId)

        // Búsqueda simple por palabras clave
        val relevantEntries = entries.filter { entry ->
            entry.content.lowercase().contains(question.lowercase()) ||
            entry.topic.lowercase().contains(question.lowercase())
        }

        val answer = if (relevantEntries.isNotEmpty()) {
            relevantEntries.first().content
        } else {
            "No se encontró información sobre esta consulta para el juego $gameId."
        }

        return KnowledgeAnswer(
            answer = answer,
            sources = sources,
            confidence = if (relevantEntries.isNotEmpty()) 0.7f else 0.1f
        )
    }

    /** Lista todas las fuentes utilizadas para un juego. */
    suspend fun getSources(gameId: String): List<ResearchSource> {
        return storage.loadSourcesByGame(gameId)
    }

    /** Clasifica el tema de un contenido extraído. */
    private fun classifyTopic(content: String): String {
        val lower = content.lowercase()
        return when {
            lower.contains("control") || lower.contains("button") || lower.contains("key") -> KnowledgeTopic.CONTROLS.name
            lower.contains("enemy") || lower.contains("boss") || lower.contains("attack") -> KnowledgeTopic.ENEMIES.name
            lower.contains("map") || lower.contains("level") || lower.contains("room") -> KnowledgeTopic.MAPS.name
            lower.contains("objective") || lower.contains("goal") || lower.contains("win") -> KnowledgeTopic.OBJECTIVES.name
            lower.contains("strategy") || lower.contains("tip") || lower.contains("guide") -> KnowledgeTopic.STRATEGIES.name
            lower.contains("file") || lower.contains("format") || lower.contains("structure") -> KnowledgeTopic.FILE_STRUCTURE.name
            else -> KnowledgeTopic.MECHANICS.name
        }
    }

    /** Construye un GameProfile a partir de las entradas de conocimiento. */
    private fun buildGameProfile(gameId: String, entries: List<GameKnowledgeEntry>): GameProfile {
        val topics = entries.groupBy { it.topic }

        return GameProfile(
            gameId = gameId,
            detectionConfig = DetectionConfig(
                method = DetectionMethod.VISION,
                confidenceThreshold = 0.6f
            ),
            controlConfig = ControlConfig(),
            objectives = topics["OBJECTIVES"]?.map { entry ->
                Objective(
                    id = entry.id,
                    description = entry.content,
                    type = ObjectiveType.SURVIVE
                )
            } ?: emptyList(),
            knownPatterns = topics["ENEMIES"]?.map { entry ->
                AttackPattern(
                    id = entry.id,
                    description = entry.content,
                    dangerTypes = setOf(DangerType.OTHER),
                    typicalPositions = emptyList(),
                    confidence = entry.confidence
                )
            } ?: emptyList()
        )
    }
}

/** Resultado de investigación. */
sealed class ResearchResult {
    data class Success(
        val profile: GameProfile,
        val sources: List<ResearchSource>,
        val entries: List<GameKnowledgeEntry>
    ) : ResearchResult()
    data class Error(val message: String, val exception: Exception? = null) : ResearchResult()
}

/** Resultado de búsqueda. */
data class SearchResult(
    val url: String,
    val title: String,
    val snippet: String,
    val relevanceScore: Float
)

/** Contenido extraído de una página web. */
data class ExtractedContent(
    val url: String,
    val title: String,
    val content: String,
    val wordCount: Int
)

// ==================== INTERFACES ====================

/** Motor de búsqueda (implementación real haría llamadas HTTP). */
interface SearchEngine {
    suspend fun search(query: String, maxResults: Int): List<SearchResult>
}

/** Extrae contenido de páginas web. */
interface ContentExtractor {
    suspend fun extract(url: String, title: String): ExtractedContent?
}

/** Construye entradas de conocimiento a partir de contenido extraído. */
interface KnowledgeBuilder {
    fun buildEntry(gameId: String, source: ResearchSource, content: String): GameKnowledgeEntry
}

/** Rastrea y gestiona fuentes de investigación. */
interface SourceTracker {
    fun trackSource(source: ResearchSource)
    fun getTrackedSources(gameId: String): List<ResearchSource>
}
