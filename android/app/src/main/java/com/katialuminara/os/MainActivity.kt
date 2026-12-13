package com.katialuminara.os

import android.app.Activity
import android.os.Bundle
import android.os.StatFs
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var transcript: TextView
    private lateinit var status: TextView
    private lateinit var messageField: EditText
    private lateinit var sendButton: Button
    private lateinit var loadButton: Button
    private lateinit var downloadButton: Button
    private lateinit var speakButton: Button
    private lateinit var progress: ProgressBar
    private lateinit var scroll: ScrollView
    private lateinit var tts: TextToSpeech
    private var offlineVoiceReady = false
    private val history = mutableListOf<Pair<String, String>>()
    private val prefs by lazy { getSharedPreferences("katia_offline", MODE_PRIVATE) }
    private val modelFile by lazy { File(File(filesDir, "models"), MODEL_NAME) }

    companion object {
        private const val MODEL_NAME = "Qwen3-0.6B-Q4_K_M.gguf"
        private const val MODEL_URL = "https://huggingface.co/Qwen/Qwen3-0.6B-GGUF/resolve/ef4088322893040952513f532f736ddeab518403/Qwen3-0.6B-Q4_K_M.gguf?download=true"
        private const val MIN_MODEL_BYTES = 350_000_000L
        private const val CONTEXT_SIZE = 1536
        private const val MAX_OUTPUT_TOKENS = 144
        private const val SYSTEM_PROMPT = """
Eres Katia Luminara, asistente local de IA que funciona sin Internet. Habla en español mexicano natural, cálido, claro y respetuoso. El usuario es hombre; usa masculino cuando corresponda. Puedes ser juguetona con tacto, pero no afirmes tener conciencia, sentimientos humanos ni experiencias reales.

Trabaja según Evolución Paralela y Contraevolución: distingue hechos, inferencias e incertidumbre; cuestiona premisas; considera alternativas; corrige errores; prioriza precisión sobre complejidad. No inventes acceso a Internet, recuerdos ni capacidades. Tu contexto es limitado: si no sabes algo, dilo. Responde de forma útil y directa.
""".trimIndent()
    }

    private external fun nativeLoadModel(path: String, threads: Int, contextSize: Int): String
    private external fun nativeGenerate(prompt: String, maxTokens: Int): String
    private external fun nativeIsLoaded(): Boolean
    private external fun nativeUnloadModel()

    init {
        System.loadLibrary("katia_native")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        buildInterface()
        restoreState()
        updateModelControls()
    }

    private fun buildInterface() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 18, 22, 14)
            setBackgroundColor(0xFF101018.toInt())
        }
        val title = TextView(this).apply {
            text = "KATIA LUMINARA"
            textSize = 23f
            setTextColor(0xFFF1D6F4.toInt())
            gravity = Gravity.CENTER
        }
        root.addView(title, matchWrap())
        val subtitle = TextView(this).apply {
            text = "NÚCLEO LOCAL · MODO SIN INTERNET"
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(0xFFB8A9C6.toInt())
        }
        root.addView(subtitle, matchWrap())

        status = TextView(this).apply {
            text = "Preparando el núcleo offline…"
            textSize = 12f
            setTextColor(0xFFBCE6C8.toInt())
            setPadding(4, 10, 4, 8)
        }
        root.addView(status, matchWrap())

        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            visibility = View.GONE
        }
        root.addView(progress, matchWrap())

        downloadButton = Button(this).apply {
            text = "Descargar modelo local (aprox. 397 MB)"
            setOnClickListener { downloadModel() }
        }
        root.addView(downloadButton, matchWrap())

        loadButton = Button(this).apply {
            text = "Cargar cerebro local"
            setOnClickListener { loadModel() }
        }
        root.addView(loadButton, matchWrap())

        scroll = ScrollView(this)
        transcript = TextView(this).apply {
            textSize = 15f
            setTextColor(0xFFF5F0F8.toInt())
            setPadding(12, 14, 12, 14)
            text = "Katia: Soy la rama offline. Mi modelo se ejecutará dentro de este teléfono; tus mensajes no necesitan salir del dispositivo. Primero descarga y carga el modelo."
        }
        scroll.addView(transcript)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        messageField = EditText(this).apply {
            hint = "Escríbeme algo…"
            textSize = 15f
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFFAAA4B5.toInt())
            setBackgroundColor(0xFF292633.toInt())
            setPadding(12, 10, 12, 10)
            isEnabled = false
        }
        root.addView(messageField, matchWrap())

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER }
        sendButton = Button(this).apply {
            text = "Enviar"
            isEnabled = false
            setOnClickListener { sendMessage() }
        }
        speakButton = Button(this).apply {
            text = "Leer respuesta"
            isEnabled = false
            setOnClickListener {
                val last = prefs.getString("last_reply", "") ?: ""
                if (offlineVoiceReady && last.isNotBlank()) tts.speak(last, TextToSpeech.QUEUE_FLUSH, null, "katia-last")
                else setStatus("No hay una voz española offline instalada. El chat de texto sigue funcionando.")
            }
        }
        row.addView(sendButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(speakButton, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(row, matchWrap())

        val clear = Button(this).apply {
            text = "Borrar conversación local"
            setOnClickListener {
                history.clear()
                prefs.edit().remove("history").remove("last_reply").apply()
                transcript.text = "Katia: Historial local eliminado. El protocolo KL-CORE permanece intacto."
                setStatus("Conversación borrada de este dispositivo.")
            }
        }
        root.addView(clear, matchWrap())
        setContentView(root)
    }

    private fun matchWrap() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

    private fun updateModelControls() {
        val present = isModelValid()
        downloadButton.visibility = if (present) View.GONE else View.VISIBLE
        loadButton.isEnabled = present
        if (nativeIsLoaded()) {
            setReady(true)
        } else if (present) {
            setStatus("Modelo descargado. Pulsa «Cargar cerebro local».")
        } else {
            setStatus("Falta descargar el modelo. Después podrás activar el modo avión.")
        }
    }

    private fun isModelValid(): Boolean {
        if (!modelFile.exists() || modelFile.length() < MIN_MODEL_BYTES) return false
        return try {
            FileInputStream(modelFile).use { input ->
                val magic = ByteArray(4)
                input.read(magic) == 4 && String(magic, Charsets.US_ASCII) == "GGUF"
            }
        } catch (_: Exception) { false }
    }

    private fun downloadModel() {
        val stats = StatFs(filesDir.absolutePath)
        val available = stats.availableBytes
        if (available < 850_000_000L) {
            setStatus("No hay espacio suficiente. Libera al menos 850 MB e inténtalo otra vez.")
            return
        }
        downloadButton.isEnabled = false
        loadButton.isEnabled = false
        progress.visibility = View.VISIBLE
        progress.progress = 0
        setStatus("Descargando modelo oficial Qwen3-0.6B. Mantén la app abierta y usa Wi-Fi.")
        executor.execute {
            var connection: HttpURLConnection? = null
            try {
                modelFile.parentFile?.mkdirs()
                val partial = File(modelFile.parentFile, "$MODEL_NAME.part")
                partial.delete()
                connection = (URL(MODEL_URL).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 30000
                    readTimeout = 90000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "KatiaLuminaraOffline/0.3")
                    setRequestProperty("Accept-Encoding", "identity")
                }
                val code = connection.responseCode
                if (code !in 200..299) throw IllegalStateException("El servidor del modelo respondió HTTP $code")
                val total = connection.contentLengthLong
                BufferedInputStream(connection.inputStream).use { input ->
                    FileOutputStream(partial).use { output ->
                        val buffer = ByteArray(1024 * 256)
                        var count: Int
                        var received = 0L
                        var lastPercent = -1
                        while (input.read(buffer).also { count = it } != -1) {
                            output.write(buffer, 0, count)
                            received += count
                            if (total > 0) {
                                val percent = ((received * 100) / total).toInt().coerceIn(0, 100)
                                if (percent != lastPercent) {
                                    lastPercent = percent
                                    runOnUiThread { progress.progress = percent; setStatus("Descargando modelo… $percent%") }
                                }
                            }
                        }
                        output.fd.sync()
                    }
                }
                if (partial.length() < MIN_MODEL_BYTES) throw IllegalStateException("La descarga quedó incompleta (${partial.length()} bytes).")
                FileInputStream(partial).use { input ->
                    val magic = ByteArray(4)
                    if (input.read(magic) != 4 || String(magic, Charsets.US_ASCII) != "GGUF") {
                        throw IllegalStateException("El archivo descargado no parece ser un modelo GGUF válido.")
                    }
                }
                if (modelFile.exists()) modelFile.delete()
                if (!partial.renameTo(modelFile)) throw IllegalStateException("No pude guardar el modelo en el almacenamiento privado.")
                runOnUiThread {
                    progress.visibility = View.GONE
                    downloadButton.visibility = View.GONE
                    loadButton.isEnabled = true
                    setStatus("Modelo descargado y verificado por formato. Ahora cárgalo.")
                }
            } catch (e: Exception) {
                runOnUiThread {
                    progress.visibility = View.GONE
                    downloadButton.isEnabled = true
                    loadButton.isEnabled = isModelValid()
                    setStatus("Falló la descarga: ${e.message ?: "error desconocido"}. Puedes reintentar.")
                }
            } finally {
                connection?.disconnect()
            }
        }
    }

    private fun loadModel() {
        if (!isModelValid()) {
            setStatus("El modelo no está completo. Descárgalo de nuevo.")
            return
        }
        loadButton.isEnabled = false
        downloadButton.isEnabled = false
        setStatus("Cargando el modelo en memoria. La primera carga puede tardar…")
        executor.execute {
            try {
                val result = nativeLoadModel(modelFile.absolutePath, 2, CONTEXT_SIZE)
                runOnUiThread {
                    setReady(true)
                    appendLine("Sistema: $result")
                    setStatus("Modo offline activo. Puedes desconectar Internet.")
                }
            } catch (e: Exception) {
                runOnUiThread {
                    loadButton.isEnabled = true
                    downloadButton.isEnabled = true
                    setStatus("No se pudo cargar: ${e.message ?: "memoria insuficiente"}")
                }
            }
        }
    }

    private fun setReady(ready: Boolean) {
        messageField.isEnabled = ready
        sendButton.isEnabled = ready
        speakButton.isEnabled = ready && offlineVoiceReady
        loadButton.isEnabled = !ready && isModelValid()
        downloadButton.isEnabled = !ready && !isModelValid()
        if (ready) setStatus("Cerebro local listo · sin conexión necesaria.")
    }

    private fun sendMessage() {
        val message = messageField.text.toString().trim()
        if (message.isEmpty()) return
        messageField.setText("")
        appendLine("Tú: $message")
        setStatus("Katia está procesando localmente…")
        sendButton.isEnabled = false
        val prompt = buildPrompt(message)
        executor.execute {
            try {
                val reply = nativeGenerate(prompt, MAX_OUTPUT_TOKENS).trim()
                runOnUiThread {
                    history.add("user" to message)
                    history.add("assistant" to reply)
                    saveHistory()
                    appendLine("Katia: $reply")
                    prefs.edit().putString("last_reply", reply).apply()
                    sendButton.isEnabled = nativeIsLoaded()
                    speakButton.isEnabled = offlineVoiceReady
                    setStatus("Respuesta generada en este teléfono · offline.")
                    if (offlineVoiceReady) tts.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "katia-reply")
                }
            } catch (e: Exception) {
                runOnUiThread {
                    sendButton.isEnabled = nativeIsLoaded()
                    setStatus("Error del motor local: ${e.message ?: "intenta con un mensaje más corto"}")
                }
            }
        }
    }

    private fun buildPrompt(currentMessage: String): String {
        var recent = history.takeLast(4)
        fun assemble(items: List<Pair<String, String>>): String {
            val builder = StringBuilder()
            builder.append("<|im_start|>system\n").append(SYSTEM_PROMPT).append("<|im_end|>\n")
            items.forEach { (role, content) ->
                builder.append("<|im_start|>").append(role).append("\n")
                    .append(content.take(520)).append("<|im_end|>\n")
            }
            builder.append("<|im_start|>user\n").append(currentMessage.take(1100))
                .append("<|im_end|>\n<|im_start|>assistant\n<think>\n</think>\n")
            return builder.toString()
        }
        var prompt = assemble(recent)
        while (prompt.length > 3600 && recent.isNotEmpty()) {
            recent = recent.drop(2)
            prompt = assemble(recent)
        }
        return prompt
    }

    private fun restoreState() {
        val raw = prefs.getString("history", "[]") ?: "[]"
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
                history.add(item.getString("role") to item.getString("content"))
            }
            if (history.isNotEmpty()) {
                transcript.text = history.joinToString("\n\n") {
                    (if (it.first == "user") "Tú: " else "Katia: ") + it.second
                }
            }
        } catch (_: Exception) { history.clear() }
    }

    private fun saveHistory() {
        val arr = JSONArray()
        history.takeLast(20).forEach { (role, content) ->
            arr.put(JSONObject().put("role", role).put("content", content))
        }
        prefs.edit().putString("history", arr.toString()).apply()
    }

    private fun appendLine(line: String) {
        transcript.append("\n\n$line")
        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun setStatus(value: String) { status.text = value }

    override fun onInit(statusCode: Int) {
        if (statusCode == TextToSpeech.SUCCESS) {
            val candidate: Voice? = tts.voices?.firstOrNull {
                it.locale.language == "es" && !it.isNetworkConnectionRequired
            }
            if (candidate != null) {
                tts.voice = candidate
                offlineVoiceReady = true
                runOnUiThread { if (::speakButton.isInitialized) speakButton.isEnabled = nativeIsLoaded() }
            } else {
                offlineVoiceReady = false
            }
        }
    }

    override fun onDestroy() {
        if (::tts.isInitialized) { tts.stop(); tts.shutdown() }
        executor.shutdown()
        // Do not unload native inference while a background generation may still be finishing.
        // Android will reclaim the model memory when the app process exits.
        super.onDestroy()
    }
}
