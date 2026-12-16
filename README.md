# Katia Luminara OS · v0.3.1 Offline Alpha

**Prioridad de esta versión: conversación local en el Motorola, sin servidor y sin Internet durante la inferencia.**

## Estado
- APK debug compilado con éxito en GitHub Actions (corrida #5, 2026-12-13). Detalle en `BUILD_STATUS.md`.
- Cambios por versión en `CHANGELOG.md`.
- Pendiente: instalar y probar en el Moto G20, y publicar un Release con el APK adjunto.

## Qué incluye
- App Android nativa con chat local.
- Motor `llama.cpp` integrado como biblioteca nativa JNI, compilado para `arm64-v8a`.
- Modelo Qwen3-0.6B Q4_K_M descargable una sola vez desde la propia app (aprox. 397 MB).
- Historial local persistente.
- Prompt de identidad compacto derivado del protocolo KL-CORE v3.0.
- Lectura de respuestas únicamente si el teléfono tiene una voz española TTS instalada y marcada como offline.
- Sin backend, sin claves API, sin llamadas a proveedores de IA y sin conexión remota de chat.

## Cómo funciona
1. Instala la app.
2. Con Wi-Fi, pulsa `Descargar modelo local` y espera a que termine el archivo de unos 397 MB.
3. Pulsa `Cargar cerebro local`. La carga puede tardar y consumir memoria.
4. Envía un mensaje de prueba.
5. Activa modo avión y vuelve a conversar. El chat debe seguir funcionando.

El permiso de Internet existe solamente para la descarga inicial del modelo. El camino de inferencia no contiene solicitudes de red.

## Límites conocidos
- Esta es una alfa de texto local, no una versión con la capacidad de un modelo en la nube.
- El Moto G20 tiene recursos limitados. El modelo de 0.6B y el contexto corto son una primera hipótesis de compatibilidad, no una garantía de velocidad.
- La voz offline depende de que Android ya tenga una voz española descargada. No se fuerza reconocimiento de voz porque el servicio estándar puede depender de Internet.
- El APK debug ya compiló en GitHub Actions (corrida #5, 2026-12-13); aún no se ha probado en el teléfono físico.
- La primera compilación necesita Internet para descargar el código fuente fijado de llama.cpp. La app terminada no necesita Internet para conversar.

## Compilar
- **Desde un teléfono:** consulta `COGO_BUILD_GUIDE.md` para la ruta experimental con Code on the Go y su complemento COTG NDK.
- **Desde una computadora:** requisitos JDK 17+, Android SDK 35, Android NDK 27.2.12479018 y CMake 3.22.1. Abre `android/` en Android Studio y compila la variante debug. CMake obtiene `llama.cpp` desde el tag fijado `b5214`.

## Archivos
- `android/`: aplicación y motor nativo.
- `OFFLINE_MOBILE_PLAN.md`: plan de validación en el Moto G20.
- `DEPENDENCIES_AND_LICENSES.md`: inventario de componentes y licencias.
- `KL-CORE_v3.0.md`: protocolo de continuidad del proyecto.
- `legacy_v0.2/`: backend y scripts de nube de la versión anterior, conservados como referencia pero no utilizados por esta app offline.

## Obtener un APK sin computadora
El flujo de compilación en GitHub Actions ya generó un APK debug: la corrida #5 de "Build Katia Luminara APK" (2026-12-13) terminó con éxito y dejó el artefacto `katia-luminara-v0.3.2-debug-apk` (aprox. 15.2 MB). Consulta `GITHUB_BUILD_GUIDE.md`. El artefacto de Actions caduca (retención de 90 días); queda pendiente publicar un Release con el APK adjunto para descarga permanente. Es un APK debug, no una versión de producción firmada.
