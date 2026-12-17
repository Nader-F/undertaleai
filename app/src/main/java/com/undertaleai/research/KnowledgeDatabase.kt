package com.undertaleai.research

import android.content.Context

/**
 * KnowledgeDatabase mantienido para compatibilidad con la API anterior.
 * Ahora delega en KnowledgeStorage (archivos JSON en lugar de Room).
 */
class KnowledgeDatabase @Suppress("UNUSED_PARAMETER") constructor(context: Context) {
    val storage = KnowledgeStorage(context)

    companion object {
        @Volatile private var INSTANCE: KnowledgeDatabase? = null

        fun getDatabase(context: Context): KnowledgeDatabase {
            return INSTANCE ?: synchronized(this) {
                KnowledgeDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        fun destroyInstance() {
            INSTANCE = null
        }
    }
}
