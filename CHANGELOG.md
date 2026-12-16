# Changelog

## v0.3.1 · 2026-12-13

- Añadida guía de compilación móvil con Code on the Go + COTG NDK.
- Gradle ahora puede empaquetar una biblioteca JNI precompilada desde `app/src/main/jniLibs/arm64-v8a/`, evitando una segunda compilación CMake durante el build APK.
- Se conserva la ruta original Android Studio + NDK para escritorio.
- APK debug compilado con éxito en GitHub Actions (corrida #5, 2026-12-13), tras corregir `const val SYSTEM_PROMPT` a `val` en `MainActivity.kt`; artefacto `katia-luminara-v0.3.2-debug-apk` (aprox. 15.2 MB).
- Pendiente: instalar y probar en el Moto G20; publicar un Release con el APK adjunto.

## v0.3.0 · Offline Alpha

- Se cambia la prioridad de la rama Android a conversación local.
- Se retira la configuración de servidor remoto de la interfaz activa.
- Se integra `llama.cpp` como motor nativo JNI para Android arm64-v8a.
- Se añade descarga inicial del modelo Qwen3-0.6B Q4_K_M (aprox. 397 MB).
- Se añade comprobación básica del archivo GGUF antes de cargarlo.
- Se añade inferencia local con contexto inicial de 1536 tokens y salida máxima de 144 tokens.
- Se conserva el historial en almacenamiento privado local.
- La lectura de voz solo se habilita con voz española TTS instalada y declarada offline.
- Se omite dictado por voz para no depender de un reconocedor potencialmente remoto.
- Se conserva v0.2 bajo `legacy_v0.2/` como referencia, sin uso en el modo offline.
- Pendiente: instalar en Moto G20, medir RAM/velocidad/temperatura y probar modo avión.

## v0.2.0 · 2026-12-13

- Gateway Python local, llama.cpp remoto en VM y plan de Oracle Cloud. Esta rama queda archivada.
