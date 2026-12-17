package com.undertaleai.research

/**
 * Entrada de conocimiento estructurado sobre un juego.
 * Almacenada como JSON en el almacenamiento interno de la app.
 */
data class GameKnowledgeEntry(
    val id: String, // gameId::topic::hash
    val gameId: String,
    val topic: String, // MECHANICS, CONTROLS, ENEMIES, MAPS, OBJECTIVES, STRATEGIES, FILE_STRUCTURE
    val content: String, // JSON estructurado
    val sourceUrl: String,
    val sourceTitle: String,
    val confidence: Float, // 0-1
    val timestamp: Long,
    val verified: Boolean = false
)

/** Fuente de investigación utilizada. */
data class ResearchSource(
    val id: String, // URL hash
    val gameId: String,
    val url: String,
    val title: String,
    val topic: String,
    val retrievedAt: Long,
    val contentHash: String,
    val relevanceScore: Float
)

enum class KnowledgeTopic {
    MECHANICS, CONTROLS, ENEMIES, MAPS, OBJECTIVES, STRATEGIES, FILE_STRUCTURE
}

data class KnowledgeAnswer(
    val answer: String,
    val sources: List<ResearchSource>,
    val confidence: Float
)
