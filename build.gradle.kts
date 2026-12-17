// Proyecto UndertaleAI — build raíz.
// No compila APK en esta fase; deja la configuración lista para una compilación futura.
plugins {
    id("com.android.application") version "8.11.1" apply false // Fase 5: AGP 8.11 soporta compileSdk 36 (8.5.2 llegaba a API 35)
    id("org.jetbrains.kotlin.android") version "2.0.20" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.20" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.0.20" apply false
}
