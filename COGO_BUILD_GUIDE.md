# Compilar Katia Luminara OS desde Android con Code on the Go

Esta guía prepara el proyecto para compilarse desde un teléfono Android, sin PC.
La ruta utiliza Code on the Go (CoGo) y su complemento COTG NDK para producir la
biblioteca JNI de `llama.cpp`.

## Compatibilidad y requisitos

- Android 9 o superior. El proyecto requiere Android 11/API 30 o superior.
- Arquitectura ARM64 (`arm64-v8a`).
- CoGo recomienda aproximadamente 3.5 GB de almacenamiento libre y 1.5 GB de
  RAM libre como mínimo; 4 GB de RAM libre es lo recomendado por el proyecto.
- Para compilar `llama.cpp` se necesita espacio adicional temporal y conexión
  durante la descarga de dependencias.
- La aplicación final usa el modelo Qwen3-0.6B, descargado una sola vez desde
  la aplicación (aprox. 397 MB).

## Descargas necesarias en el teléfono

1. Instalar **Code on the Go** desde la página oficial:
   https://appdevforall.org/code-on-the-go/
2. Instalar el complemento **COTG NDK** desde el catálogo oficial de complementos
   de App Dev for All. Su código fuente y documentación están publicados en:
   https://github.com/appdevforall/addons/tree/main/cotg-ndk
3. Cuando el complemento lo solicite, descargar su paquete NDK desde la fuente
   indicada por el propio complemento. No instalar APKs o paquetes NDK enviados
   por terceros desconocidos.

No instales AndroidIDE: el proyecto original está archivado y no tiene soporte
oficial de NDK. Tampoco instales Termux por ahora; CoGo más su complemento es la
ruta preferida para esta configuración.

## Procedimiento de compilación

1. Extraer el ZIP del proyecto en el almacenamiento interno.
2. Abrir en CoGo la carpeta `android/` del proyecto.
3. Esperar a que termine la sincronización inicial de Gradle.
4. Abrir la pestaña/herramienta **C++ Compiler** del complemento COTG NDK.
5. Compilar el proyecto C++ que está en `app/src/main/cpp/` para `arm64-v8a`.
   El resultado esperado es:
   `app/src/main/jniLibs/arm64-v8a/libkatia_native.so`
6. Comprobar que el archivo existe y que no está vacío.
7. Volver a sincronizar Gradle o cerrar y volver a abrir el proyecto. El archivo
   Gradle de esta versión detecta la biblioteca precompilada y evita ejecutar
   de nuevo `externalNativeBuild`.
8. Ejecutar la variante `debug` desde CoGo y comprobar que se genera e instala
   el APK.

## Ruta alternativa

Si el complemento no puede compilar `llama.cpp` en el dispositivo, no continúes
probando paquetes aleatorios. Conserva el log de compilación y revisa el error.
La ruta de escritorio original sigue disponible mediante Android Studio, NDK
27.2.12479018 y CMake 3.22.1.

## Importante

Esta guía es una adaptación de compilación propuesta, no una compilación ya
validada. El complemento COTG NDK es un proyecto independiente y debemos
verificar su compatibilidad real con el `CMakeLists.txt` de esta app. No se ha
compilado ni instalado aún el APK en el Moto G20.
