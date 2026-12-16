# Estado de compilación

- Código fuente: v0.3.1 Offline Alpha.
- Flujo de CI: GitHub Actions, Ubuntu 24.04, JDK 17, Gradle 8.9, Android SDK 35, NDK 27.2.12479018 y CMake 3.22.1.
- Resultado APK: **compilado**. La corrida #5 de "Build Katia Luminara APK" (2026-12-13) terminó con éxito y generó el artefacto `katia-luminara-v0.3.2-debug-apk` (aprox. 15.2 MB), tras cuatro corridas fallidas el mismo día.
- Retención del artefacto: 7 días desde la corrida que lo generó (el de la corrida #5 caduca aprox. el 2026-12-20). Descargar el APK antes de que caduque o publicar un Release con el APK adjunto.
- Validación en Moto G20: **pendiente** (instalar el APK, descargar el modelo y probar conversación offline).
- No declarar esta versión funcional hasta que supere pruebas en el dispositivo.
