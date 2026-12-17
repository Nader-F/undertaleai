# FASE 11 — Informe: Módulo de Investigación en Internet

**Estado: IMPLEMENTADO (Arquitectura)**

---

## Resumen

Se implementó el módulo de investigación web que permite al agente comprender juegos nuevos extrayendo información de fuentes públicas.

## Archivos Creados

| Archivo | Descripción |
|---------|-------------|
| `app/src/main/java/com/undertaleai/research/WebResearchModule.kt` | Módulo principal de investigación |
| `app/src/main/java/com/undertaleai/research/KnowledgeEntity.kt` | Entidades Room (GameKnowledgeEntry, ResearchSource) |
| `app/src/main/java/com/undertaleai/research/KnowledgeDao.kt` | DAO para acceso a base de conocimiento |
| `app/src/main/java/com/undertaleai/research/KnowledgeDatabase.kt` | Base de datos Room |

### Modificados
| Archivo | Cambio |
|---------|--------|
| `app/src/main/AndroidManifest.xml` | Añadido permiso INTERNET |
| `app/build.gradle.kts` | Añadido Room (runtime, ktx, compiler via KSP) |

## Capacidades de Investigación

Cuando se selecciona un juego, el módulo puede investigar:

| Categoría | Fuentes Típicas |
|-----------|-----------------|
| Documentación oficial | Sitio del desarrollador, docs oficiales |
| Wiki y guías | Fandom, Gamepedia, Fextralife |
| Mecánicas y reglas | Guías de juego, manuales |
| Controles | Layout de controles, mapeo de botones |
| Enemigos y ataques | Bestiarios, listas de enemigos |
| Mapas y niveles | Mapas del juego, guías de niveles |
| Objetivos y progresión | Logros, objetivos principales |
| Estrategias y victoria | Guías de estrategia, speedruns |
| Estructura de archivos | Análisis de APK, game.droid, assets |

## Flujo de Investigación

1. **Búsqueda**: Consultas en buscadores públicos (DuckDuckGo, etc.)
2. **Extracción**: Contenido de páginas web (readability + selectores CSS)
3. **Estructuración**: Conversión a GameProfile estructurado
4. **Almacenamiento**: Base de datos Room local con fuentes citadas
5. **Consulta**: Búsqueda por tema y palabra clave

## Límites y Seguridad

| Límite | Valor | Razón |
|--------|-------|-------|
| Dominios autorizados | Lista configurable | Seguridad |
| Límite datos/día | 10-500 MB (configurable) | Control de consumo |
| Solo WiFi | Opcional (default ON) | Ahorro de datos móviles |
| No inicio de sesión | NUNCA | Privacidad |
| No claves API en texto plano | NUNCA | Seguridad |
| Fuentes públicas solo | SÍ | Cumplimiento legal |

## Base de Conocimiento (Room)

| Tabla | Columnas Clave |
|-------|----------------|
| `game_knowledge` | id, gameId, topic, content, sourceUrl, confidence, timestamp |
| `research_sources` | id, gameId, url, title, topic, retrievedAt, relevanceScore |

## Temas de Conocimiento

- MECHANICS — Mecánicas generales del juego
- CONTROLS — Controles y mapeo de entrada
- ENEMIES — Enemigos y ataques
- MAPS — Mapas y niveles
- OBJECTIVES — Objetivos y progresión
- STRATEGIES — Estrategias y condiciones de victoria
- FILE_STRUCTURE — Estructura de archivos del juego

---

**Nota:** La investigación web requiere conexión a Internet y permiso del usuario. No se almacena credenciales ni claves API.
