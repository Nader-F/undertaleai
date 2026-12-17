package com.undertaleai.game

/**
 * Registro de adaptadores de juegos.
 *
 * Permite registrar adaptadores y buscarlos por ID de juego o nombre de paquete.
 * Cada adapter se auto-registra al inicializarse.
 *
 * Uso:
 *   GameRegistry.register(undertaleAdapter)
 *   val adapter = GameRegistry.get("undertale")
 *   val adapter = GameRegistry.findByPackage("com.companyname.empty")
 */
object GameRegistry {

    private val adapters = mutableMapOf<String, GameAdapter>()
    private val byPackage = mutableMapOf<String, GameAdapter>()

    /** Registra un adapter. Devuelve true si se registró (false si ya existía). */
    fun register(adapter: GameAdapter): Boolean {
        if (adapters.containsKey(adapter.gameId)) return false
        adapters[adapter.gameId] = adapter
        byPackage[adapter.packageName] = adapter
        return true
    }

    /** Obtiene un adapter por su ID de juego. */
    fun get(gameId: String): GameAdapter? = adapters[gameId]

    /** Obtiene un adapter por el nombre del paquete Android del juego. */
    fun findByPackage(packageName: String): GameAdapter? = byPackage[packageName]

    /** Lista todos los adaptadores registrados. */
    fun all(): List<GameAdapter> = adapters.values.toList()

    /** Verifica si hay un adapter registrado para un juego dado. */
    fun isRegistered(gameId: String): Boolean = adapters.containsKey(gameId)

    /** Limpia el registro (para pruebas). */
    fun clear() {
        adapters.clear()
        byPackage.clear()
    }
}

/**
 * Mixin para auto-registro de adaptadores.
 * Los adaptadores pueden incluir esto en su init block.
 */
fun GameAdapter.selfRegister() = GameRegistry.register(this)
