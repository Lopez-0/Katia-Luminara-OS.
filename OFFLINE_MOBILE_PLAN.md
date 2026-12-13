# Katia Luminara OS · Offline mobile engine

## Goal
A text-first local assistant that can load and run its language model entirely on the phone after a one-time download. During inference, the app does not contact a server or send conversation data over the network.

## Device target
Motorola Moto G20, Android 11 (API 30). The exact free RAM and storage must be measured on the phone. The initial build targets the 64-bit `arm64-v8a` ABI. If the installed Android reports a 32-bit runtime, this build will not install and must be rebuilt for that ABI.

## First model
- Qwen3-0.6B Q4_K_M GGUF.
- Source: https://huggingface.co/Qwen/Qwen3-0.6B-GGUF
- Pinned repository revision: `ef4088322893040952513f532f736ddeab518403`.
- Reported file size: approximately 397 MB.
- Model license: Apache 2.0, per the Hugging Face model repository.
- The model is a compact local language model, not equivalent to GPT-6 or a cloud-scale model.

## Runtime
- `llama.cpp`, MIT license.
- Pinned source tag: `b5214`.
- Built for Android `arm64-v8a` using the Android NDK and CMake.
- CPU-only, two inference threads, initial context 1536 tokens, output limit 144 tokens.

## Offline guarantees and caveats
- The model is downloaded once from Hugging Face. After successful download and load, airplane mode can be enabled and text inference remains local.
- The app has Internet permission solely for the optional model download. The chat path has no HTTP client, backend URL, API key, telemetry, or cloud fallback.
- The model file is checked for minimum size and the `GGUF` magic header. This is a format/integrity sanity check, not a cryptographic checksum verification.
- Voice output is enabled only if Android exposes a Spanish TTS voice marked as not requiring a network connection. The voice is supplied by the device's installed TTS engine, not bundled in this app. Text chat is the guaranteed offline path.
- Offline speech recognition is not yet included. Android's generic speech-recognition intent can use a remote service, so it is deliberately omitted rather than pretending it is offline.
- Inference speed, memory use, temperature, battery drain, and stability must be measured on the actual Moto G20. If the process is killed, reduce context to 1024 or output length to 96.

## Build requirements
Android SDK 35, Android NDK 27.2.12479018, CMake 3.22.1, JDK 17, Gradle via Android Gradle Plugin 8.7.3. The build fetches the pinned llama.cpp source from GitHub once; runtime inference is offline.

## Test protocol
1. Install the debug APK and download the model over Wi-Fi.
2. Load the model while the phone is cool and preferably charging.
3. Ask a short Spanish question and confirm a local response.
4. Enable airplane mode and repeat the same test.
5. Confirm no network access is needed for chat, then measure response time and thermal behavior.
6. Test restart: close and reopen the app, load the model again, and verify local history restoration.

## Not yet complete
- No APK has been built or installed in this environment because Android SDK/NDK are unavailable here.
- No inference benchmark has been run on the actual phone.
- Offline speech-to-text, voice-pack bundling, semantic long-term memory, streaming tokens, model cancellation, and power-aware background handling remain future work.
