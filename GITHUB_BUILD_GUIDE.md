# Obtener el APK gratis con GitHub Actions

Este proyecto incluye `.github/workflows/android-apk.yml`. GitHub compila el APK en una máquina Linux temporal; no compila en el Motorola.

La primera compilación exitosa fue la corrida #5 del 2026-12-13, tras cuatro corridas fallidas el mismo día. El artefacto generado se llama `katia-luminara-v0.3.2-debug-apk`.

## Requisitos
- Una cuenta de GitHub.
- Crear un repositorio **público** para que el uso de runners estándar sea gratuito y sin consumir la cuota mensual de minutos.
- Subir el contenido de este proyecto al repositorio, conservando la carpeta `.github` (algunos gestores de archivos ocultan carpetas cuyo nombre empieza con punto).

No se necesitan claves API, tarjeta, servidor propio ni publicar el modelo GGUF. El APK descarga el modelo desde el repositorio oficial de Qwen cuando se ejecuta por primera vez.

## Ejecutar
1. Abre el repositorio en GitHub.
2. Entra en **Actions** y habilita los workflows si GitHub lo solicita.
3. Selecciona **Build Katia Luminara APK**.
4. Pulsa **Run workflow**.
5. Espera a que termine el trabajo. Si falla, abre el trabajo y conserva el log completo del primer paso rojo para corregirlo.
6. En la página de la ejecución, baja a **Artifacts** y descarga `katia-luminara-v0.3.2-debug-apk`.
7. Extrae el ZIP del artefacto. Instala `app-debug.apk` en Android y compara su SHA-256 con `SHA256SUMS.txt` si tienes una herramienta de hash.

## Privacidad y costes
- El repositorio público hace visible el código fuente. No subir datos personales, contraseñas, tokens ni claves.
- GitHub documenta que los runners estándar son gratuitos para repositorios públicos. Mantén el repositorio público y no selecciones runners de mayor tamaño.
- Los artefactos de Actions caducan a los 90 días en este workflow; descarga el APK a tiempo o publícalo en un Release.
- Este flujo no firma una versión de producción. Produce un APK `debug` para pruebas e instalación manual.

## Límite importante
El workflow ya demostró que el código compila (corrida #5, 2026-12-13), pero eso no basta para llamar funcional al APK: falta probarlo en el Moto G20, incluida una prueba en modo avión después de descargar el modelo.
