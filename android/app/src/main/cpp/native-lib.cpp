#include <jni.h>
#include <android/log.h>
#include <llama.h>
#include <algorithm>
#include <cstdint>
#include <mutex>
#include <string>
#include <vector>

#define LOG_TAG "KatiaOffline"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace {
std::mutex g_mutex;
llama_model *g_model = nullptr;
llama_context *g_context = nullptr;
const llama_vocab *g_vocab = nullptr;
bool g_backend_ready = false;

void throwJava(JNIEnv *env, const char *message) {
    jclass cls = env->FindClass("java/lang/IllegalStateException");
    if (cls) env->ThrowNew(cls, message);
}

std::string fromJava(JNIEnv *env, jstring value) {
    if (!value) return {};
    const char *chars = env->GetStringUTFChars(value, nullptr);
    if (!chars) return {};
    std::string result(chars);
    env->ReleaseStringUTFChars(value, chars);
    return result;
}
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_katialuminara_os_MainActivity_nativeIsLoaded(JNIEnv *, jobject) {
    std::lock_guard<std::mutex> guard(g_mutex);
    return g_model && g_context ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_katialuminara_os_MainActivity_nativeLoadModel(JNIEnv *env, jobject, jstring path, jint threads, jint contextSize) {
    std::lock_guard<std::mutex> guard(g_mutex);
    const std::string modelPath = fromJava(env, path);
    if (modelPath.empty()) {
        throwJava(env, "La ruta del modelo está vacía.");
        return nullptr;
    }
    if (g_context) { llama_free(g_context); g_context = nullptr; }
    if (g_model) { llama_model_free(g_model); g_model = nullptr; }
    if (!g_backend_ready) { llama_backend_init(); g_backend_ready = true; }

    llama_model_params modelParams = llama_model_default_params();
    modelParams.n_gpu_layers = 0;
    modelParams.use_mmap = true;
    modelParams.use_mlock = false;
    g_model = llama_model_load_from_file(modelPath.c_str(), modelParams);
    if (!g_model) {
        throwJava(env, "No pude abrir el GGUF. Verifica que la descarga esté completa y sea compatible.");
        return nullptr;
    }

    llama_context_params contextParams = llama_context_default_params();
    contextParams.n_ctx = static_cast<uint32_t>(std::max(512, std::min(2048, static_cast<int>(contextSize))));
    contextParams.n_batch = 128;
    contextParams.n_threads = std::max(1, std::min(4, static_cast<int>(threads)));
    contextParams.n_threads_batch = contextParams.n_threads;
    g_context = llama_init_from_model(g_model, contextParams);
    if (!g_context) {
        llama_model_free(g_model); g_model = nullptr;
        throwJava(env, "El modelo abrió, pero no pude crear el contexto. Prueba con un contexto menor.");
        return nullptr;
    }
    g_vocab = llama_model_get_vocab(g_model);
    return env->NewStringUTF("Modelo local cargado correctamente.");
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_katialuminara_os_MainActivity_nativeGenerate(JNIEnv *env, jobject, jstring promptValue, jint maxTokensValue) {
    std::lock_guard<std::mutex> guard(g_mutex);
    if (!g_model || !g_context || !g_vocab) {
        throwJava(env, "Primero debes cargar el modelo local.");
        return nullptr;
    }
    const std::string prompt = fromJava(env, promptValue);
    if (prompt.empty()) {
        throwJava(env, "El prompt está vacío.");
        return nullptr;
    }

    llama_kv_self_clear(g_context);
    std::vector<llama_token> tokens(std::max<size_t>(prompt.size() + 8, 64));
    int32_t tokenCount = llama_tokenize(g_vocab, prompt.c_str(), static_cast<int32_t>(prompt.size()),
                                        tokens.data(), static_cast<int32_t>(tokens.size()), true, true);
    if (tokenCount < 0) {
        tokens.resize(static_cast<size_t>(-tokenCount) + 8);
        tokenCount = llama_tokenize(g_vocab, prompt.c_str(), static_cast<int32_t>(prompt.size()),
                                   tokens.data(), static_cast<int32_t>(tokens.size()), true, true);
    }
    if (tokenCount <= 0 || tokenCount > static_cast<int32_t>(tokens.size())) {
        throwJava(env, "No pude tokenizar el mensaje.");
        return nullptr;
    }
    tokens.resize(static_cast<size_t>(tokenCount));

    // Prefill in small batches to keep peak memory modest on entry-level phones.
    for (size_t offset = 0; offset < tokens.size();) {
        const int32_t count = static_cast<int32_t>(std::min<size_t>(128, tokens.size() - offset));
        llama_batch batch = llama_batch_get_one(tokens.data() + offset, count);
        const int rc = llama_decode(g_context, batch);
        if (rc != 0) {
            throwJava(env, "El prompt supera la memoria/contexto disponible. Reduce el historial.");
            return nullptr;
        }
        offset += static_cast<size_t>(count);
    }

    llama_sampler_chain_params samplerParams = llama_sampler_chain_default_params();
    llama_sampler *sampler = llama_sampler_chain_init(samplerParams);
    llama_sampler_chain_add(sampler, llama_sampler_init_top_k(40));
    llama_sampler_chain_add(sampler, llama_sampler_init_top_p(0.90f, 1));
    llama_sampler_chain_add(sampler, llama_sampler_init_temp(0.70f));
    llama_sampler_chain_add(sampler, llama_sampler_init_dist(LLAMA_DEFAULT_SEED));

    std::string output;
    const int maxTokens = std::max(16, std::min(220, static_cast<int>(maxTokensValue)));
    for (int i = 0; i < maxTokens; ++i) {
        const llama_token token = llama_sampler_sample(sampler, g_context, -1);
        if (llama_vocab_is_eog(g_vocab, token)) break;
        llama_sampler_accept(sampler, token);

        char piece[256];
        int32_t pieceSize = llama_token_to_piece(g_vocab, token, piece, sizeof(piece), 0, true);
        if (pieceSize < 0) {
            std::vector<char> larger(static_cast<size_t>(-pieceSize) + 1);
            pieceSize = llama_token_to_piece(g_vocab, token, larger.data(), static_cast<int32_t>(larger.size()), 0, true);
            if (pieceSize > 0) output.append(larger.data(), static_cast<size_t>(pieceSize));
        } else if (pieceSize > 0) {
            output.append(piece, static_cast<size_t>(pieceSize));
        }

        llama_batch next = llama_batch_get_one(const_cast<llama_token *>(&token), 1);
        if (llama_decode(g_context, next) != 0) break;
    }
    llama_sampler_free(sampler);

    // Keep the visible answer clean if the model unexpectedly emits a thinking block.
    const std::string closeThink = "</think>";
    const size_t thinkEnd = output.find(closeThink);
    if (thinkEnd != std::string::npos) output.erase(0, thinkEnd + closeThink.size());
    while (!output.empty() && (output.front() == '\n' || output.front() == '\r' || output.front() == ' ')) output.erase(output.begin());
    if (output.empty()) output = "No pude generar una respuesta. Inténtalo de nuevo con un mensaje más corto.";
    return env->NewStringUTF(output.c_str());
}

extern "C" JNIEXPORT void JNICALL
Java_com_katialuminara_os_MainActivity_nativeUnloadModel(JNIEnv *, jobject) {
    std::lock_guard<std::mutex> guard(g_mutex);
    if (g_context) { llama_free(g_context); g_context = nullptr; }
    if (g_model) { llama_model_free(g_model); g_model = nullptr; }
    g_vocab = nullptr;
}
