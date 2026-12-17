# Undertale AI Tablet (Sin Visión — Variables y Eventos del Juego)

Versión optimizada para **tablets Android** basada en el motor de `Undertale-target24.apk`, con una **IA local ultraligera (~26 KB)** que juega y aprende de tus partidas **sin procesar imágenes ni capturas de pantalla**.

## Cómo funciona la IA sin visión (máximo rendimiento)
En lugar de usar redes convolucionales sobre píxeles, el módulo nativo C++ (`app/src/main/cpp/undertale_telemetry.cpp`) se conecta en memoria a `libyoyo.so` (GameMaker VM) y extrae directamente **48 variables normalizadas en < 15 µs** cada fotograma:
- **Estado y eventos**: `Current_Room`, `global.inbattle`, `global.interact`, `global.myfight`, `global.mnfight`, `OBJ_WRITER` (diálogo activo), pulsos de daño recibido (`hp` delta) y cambio de sala.
- **Combate y Bullet-Hell**: posición del alma (`obj_heart`) normalizada dentro de la caja (`obj_lborder/rborder/uborder/dborder`), las **3 balas más cercanas** `(dx, dy, vx, vy)` y un **campo de repulsión analítico** calculado sobre todas las balas activas (`blt_parent`, `blt_parent_noborder`, `obj_sansbullet_parent`, etc.), además de `global.hp`, `global.maxhp`, `global.bmenuno`, `global.bmenucoord`, `global.monsterhp`, `global.mercymod`.
- **Exploración**: posición de `obj_mainchara`, puerta más cercana (`obj_doorparent`), punto de guardado/interactuable (`obj_savepoint`, `obj_interactable`) y sensores de obstáculos (`obj_solidparent`, `obj_readablesolid`).

### Modelo local y aprendizaje por imitación
- **Arquitectura**: MLP compacto con memoria temporal EMA (`48 -> 64 -> 48 -> 7` salidas: `UP, DOWN, LEFT, RIGHT, Z, X, C`) en C++ con `-O3 -ffast-math -mfpu=neon`.
- **Conocimiento inicial**: incluye `app/src/main/assets/default_undertale_brain.utbrain` pre-entrenado (97.1% en simulador de diálogo, menú de batalla, esquiva de balas y exploración) más una política *prior* híbrida para que sepa jugar desde el primer segundo.
- **Aprende de tus partidas**: en modo **Grabar (Tú)** o **Co-Piloto**, registra tus controles y variables en un buffer circular en memoria/disco (`undertale_human.utrec`), y al pulsar **Entrenar** ajusta los pesos localmente con AdamW + Focal BCE en segundo plano sin congelar el juego.
- **Portabilidad entre tablets**: con **Pasar IA** puedes exportar/importar el archivo `.utbrain` (~26 KB) para llevar tu IA entrenada de una tablet a otra.

## Cómo compilar en Android Studio
1. Abre la carpeta `UndertaleAITablet` en **Android Studio** (Hedgehog / Iguana / Jellyfish o superior).
2. Asegúrate de tener instalados en el **SDK Manager**:
   - **Android SDK Platform 34**
   - **NDK (Side by side)** y **CMake 3.22.1+** (para compilar `libundertale_ai.so`).
3. Conecta tu tablet Android por USB (con depuración USB activada) o usa **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
4. Nota de arquitectura: `libyoyo.so` del APK original es 32-bit ARM (`armeabi-v7a`), por lo que el proyecto compila para `armeabi-v7a` y usa `applicationId = "com.undertale.ai.tablet"` para poder instalarse junto al juego original sin conflictos.
