# Dependencias y licencias · v0.3 offline

| Componente | Función | Licencia / coste | Uso en ejecución |
|---|---|---|---|
| Kotlin / Android SDK | App e interfaz | Herramientas gratuitas; revisar términos de cada versión | Local |
| Android NDK / CMake | Compilar JNI y motor nativo | Herramientas gratuitas | No |
| llama.cpp `b5214` | Inferencia GGUF en C/C++ | MIT | Local, dentro del proceso |
| Qwen3-0.6B Q4_K_M GGUF | Modelo lingüístico | Apache 2.0, según repositorio oficial | Local, archivo privado de la app |
| Android TextToSpeech | Voz opcional | Motor instalado en el dispositivo; disponibilidad offline depende de la voz | Local si la voz está marcada como offline |

## Red y privacidad
- La app conserva permiso `INTERNET` únicamente para descargar el archivo GGUF opcionalmente.
- No hay servidor remoto, endpoint de chat, API key, SDK de IA comercial ni telemetría en la ruta de conversación.
- El prompt y el historial se procesan localmente y se guardan en preferencias privadas de la app.
- Para verificarlo, instala el modelo, activa modo avión y prueba el chat.

## Revisión de licencias
- llama.cpp: https://github.com/ggml-org/llama.cpp/blob/b5214/LICENSE
- Modelo: https://huggingface.co/Qwen/Qwen3-0.6B-GGUF
- Licencia del modelo base: Apache 2.0.
- Los pesos y el motor son proyectos de terceros libres; no son código escrito desde cero por Katia Luminara. La app, la integración JNI, el flujo local, la interfaz y el protocolo KL-CORE son parte de este proyecto.
