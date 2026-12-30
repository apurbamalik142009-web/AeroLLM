package vtsen.hashnode.dev.newemptycomposeapp

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class InferenceMode { ONLINE_BYOK, OFFLINE_BYOM }

data class AttachmentPayload(
    val label: String,
    val isImage: Boolean = false,
    val base64Jpeg: String? = null,
    val extractedText: String? = null,
    val previewBitmap: Bitmap? = null
)

data class ChatMessage(
    val id: Long = System.currentTimeMillis() + (0..9999).random(),
    val role: String, // "user" | "assistant"
    val content: String,
    val attachmentLabel: String? = null,
    val isStreaming: Boolean = false
)

data class AeroUiState(
    val mode: InferenceMode = InferenceMode.ONLINE_BYOK,
    val provider: String = "gemini", // gemini | groq | openrouter | custom
    val apiKey: String = "",
    val baseUrl: String = "https://generativelanguage.googleapis.com/v1beta",
    val modelName: String = "gemini-2.5-flash",
    val offlineModelName: String = "",
    val offlineStatus: String = "No offline model loaded",
    val isOfflineReady: Boolean = false,
    val messages: List<ChatMessage> = emptyList(),
    val isGenerating: Boolean = false,
    val voiceReplyEnabled: Boolean = true,
    val isSpeaking: Boolean = false,
    val attachment: AttachmentPayload? = null,
    val error: String? = null
)

class AeroViewModel(private val appContext: Context) : ViewModel() {
    private val prefs = appContext.getSharedPreferences("aerollm_prefs_v2", Context.MODE_PRIVATE)
    private val chatFile = File(appContext.filesDir, "chat_history.json")
    private val offlineFile = File(appContext.filesDir, "offline_model.bin")

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(35, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    private var offlineLlm: LlmInference? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<AeroUiState> = _uiState.asStateFlow()

    init {
        initTts()
        if (_uiState.value.isOfflineReady && offlineLlm == null) {
            viewModelScope.launch(Dispatchers.IO) {
                tryInitOfflineEngine()
            }
        }
    }

    private fun initTts() {
        tts = TextToSpeech(appContext) { status ->
            ttsReady = status == TextToSpeech.SUCCESS
            if (ttsReady) {
                tts?.language = Locale.getDefault()
            }
        }
    }

    fun speak(text: String) {
        if (!_uiState.value.voiceReplyEnabled || !ttsReady || text.isBlank()) return
        val clean = text.take(1500)
        _uiState.update { it.copy(isSpeaking = true) }
        tts?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "aero_tts")
    }

    fun stopSpeaking() {
        tts?.stop()
        _uiState.update { it.copy(isSpeaking = false) }
    }

    fun toggleVoiceReply() {
        val next = !_uiState.value.voiceReplyEnabled
        if (!next) stopSpeaking()
        prefs.edit().putBoolean("voice_reply", next).commit()
        _uiState.update { it.copy(voiceReplyEnabled = next) }
    }

    private fun loadInitialState(): AeroUiState {
        val modeStr = prefs.getString("mode", InferenceMode.ONLINE_BYOK.name) ?: InferenceMode.ONLINE_BYOK.name
        val mode = runCatching { InferenceMode.valueOf(modeStr) }.getOrDefault(InferenceMode.ONLINE_BYOK)
        val savedModel = prefs.getString("offline_model_name", "") ?: ""
        val ready = savedModel.isNotBlank() && offlineFile.exists() && offlineFile.length() > 1024L
        val restoredMessages = loadChatHistory()

        return AeroUiState(
            mode = mode,
            provider = prefs.getString("provider", "gemini") ?: "gemini",
            apiKey = prefs.getString("api_key", "") ?: "",
            baseUrl = prefs.getString("base_url", "https://generativelanguage.googleapis.com/v1beta")
                ?: "https://generativelanguage.googleapis.com/v1beta",
            modelName = prefs.getString("model_name", "gemini-2.5-flash") ?: "gemini-2.5-flash",
            offlineModelName = savedModel,
            offlineStatus = if (ready) "Loaded: $savedModel" else "No offline model loaded",
            isOfflineReady = ready,
            messages = restoredMessages,
            voiceReplyEnabled = prefs.getBoolean("voice_reply", true)
        )
    }

    private fun loadChatHistory(): List<ChatMessage> {
        if (!chatFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(chatFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        ChatMessage(
                            id = o.optLong("id", i.toLong()),
                            role = o.optString("role", "user"),
                            content = o.optString("content", ""),
                            attachmentLabel = o.optString("attachment", null),
                            isStreaming = false
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun persistChatHistory(list: List<ChatMessage>) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val arr = JSONArray()
                list.takeLast(120).forEach { m ->
                    if (!m.isStreaming) {
                        arr.put(
                            JSONObject().apply {
                                put("id", m.id)
                                put("role", m.role)
                                put("content", m.content)
                                if (m.attachmentLabel != null) put("attachment", m.attachmentLabel)
                            }
                        )
                    }
                }
                chatFile.writeText(arr.toString())
            }
        }
    }

    fun setMode(mode: InferenceMode) {
        prefs.edit().putString("mode", mode.name).commit()
        _uiState.update { it.copy(mode = mode, error = null) }
    }

    fun saveApiSettings(provider: String, apiKey: String, baseUrl: String, modelName: String) {
        val cleanUrl = baseUrl.trim().trimEnd('/')
        val cleanKey = apiKey.trim()
        val cleanModel = modelName.trim().ifBlank { "gemini-2.5-flash" }
        prefs.edit()
            .putString("provider", provider)
            .putString("api_key", cleanKey)
            .putString("base_url", cleanUrl)
            .putString("model_name", cleanModel)
            .commit()

        _uiState.update {
            it.copy(
                provider = provider,
                apiKey = cleanKey,
                baseUrl = cleanUrl,
                modelName = cleanModel,
                error = null
            )
        }
    }

    fun clearChat() {
        stopSpeaking()
        _uiState.update { it.copy(messages = emptyList(), attachment = null, error = null) }
        persistChatHistory(emptyList())
    }

    fun clearAttachment() {
        _uiState.update { it.copy(attachment = null) }
    }

    fun attachImage(uri: Uri, displayName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val bytes = appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("Unable to read image")
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    ?: error("Invalid image file")
                val scaled = scaleBitmap(bitmap, 1024)
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
                val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                AttachmentPayload(
                    label = displayName.ifBlank { "Image" },
                    isImage = true,
                    base64Jpeg = b64,
                    previewBitmap = scaled
                )
            }.onSuccess { payload ->
                _uiState.update { it.copy(attachment = payload, error = null) }
            }.onFailure { e ->
                _uiState.update { it.copy(error = "Image error: ${e.message}") }
            }
        }
    }

    fun attachPdf(uri: Uri, displayName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val pfd: ParcelFileDescriptor = appContext.contentResolver.openFileDescriptor(uri, "r")
                    ?: error("Unable to open PDF")
                pfd.use { fd ->
                    val renderer = PdfRenderer(fd)
                    val pageCount = renderer.pageCount
                    val previews = mutableListOf<String>()
                    var firstBitmap: Bitmap? = null
                    val maxPages = minOf(pageCount, 3)
                    for (i in 0 until maxPages) {
                        val page = renderer.openPage(i)
                        val bmp = Bitmap.createBitmap(720, 1020, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        page.close()
                        if (i == 0) firstBitmap = bmp
                        val baos = ByteArrayOutputStream()
                        bmp.compress(Bitmap.CompressFormat.JPEG, 70, baos)
                        previews.add(Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP))
                    }
                    renderer.close()
                    AttachmentPayload(
                        label = "${displayName.ifBlank { "Document.pdf" }} ($pageCount pages)",
                        isImage = false,
                        base64Jpeg = previews.firstOrNull(),
                        extractedText = "PDF attached: $displayName, total pages: $pageCount. Rendered first $maxPages pages for visual inspection.",
                        previewBitmap = firstBitmap
                    )
                }
            }.onSuccess { payload ->
                _uiState.update { it.copy(attachment = payload, error = null) }
            }.onFailure { e ->
                _uiState.update { it.copy(error = "PDF error: ${e.message}") }
            }
        }
    }

    private fun scaleBitmap(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        if (w <= maxDim && h <= maxDim) return src
        val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
        return Bitmap.createScaledBitmap(src, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
    }

    fun loadOfflineModel(uri: Uri, displayName: String) {
        val lower = displayName.lowercase()
        if (lower.endsWith(".gguf")) {
            _uiState.update {
                it.copy(
                    offlineStatus = "MediaPipe does not support .gguf directly. Use .task or .bin",
                    isOfflineReady = false
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(offlineStatus = "Copying $displayName...", isOfflineReady = false) }
            try {
                withContext(Dispatchers.IO) {
                    val tempFile = File(appContext.filesDir, "offline_model.tmp")
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(tempFile).use { output -> input.copyTo(output) }
                    } ?: error("Unable to open selected file")

                    if (tempFile.length() < 1024L) {
                        tempFile.delete()
                        error("Model file is empty or corrupted")
                    }
                    if (offlineFile.exists()) offlineFile.delete()
                    tempFile.renameTo(offlineFile)
                    tryInitOfflineEngine()
                }
                prefs.edit().putString("offline_model_name", displayName).commit()
                _uiState.update {
                    it.copy(
                        offlineModelName = displayName,
                        offlineStatus = "Loaded: $displayName",
                        isOfflineReady = true,
                        error = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        offlineStatus = "Load failed: ${e.message ?: "Unknown error"}",
                        isOfflineReady = false
                    )
                }
            }
        }
    }

    private fun tryInitOfflineEngine() {
        offlineLlm?.close()
        offlineLlm = null
        if (!offlineFile.exists() || offlineFile.length() < 1024L) {
            error("Offline model file missing")
        }
        // Try GPU / LiteRT-compatible options first, then fallback to CPU
        val backends = listOf(
            LlmInference.Backend.GPU,
            LlmInference.Backend.CPU
        )
        var lastError: Throwable? = null
        for (backend in backends) {
            try {
                val options = LlmInference.LlmInferenceOptions.builder()
                    .setModelPath(offlineFile.absolutePath)
                    .setPreferredBackend(backend)
                    .setMaxTokens(1024)
                    .build()
                offlineLlm = LlmInference.createFromOptions(appContext, options)
                return
            } catch (t: Throwable) {
                lastError = t
            }
        }
        error("Failed to initialize offline session (GPU/CPU): ${lastError?.message ?: "Incompatible model signature"}")
    }

    fun sendMessage(prompt: String) {
        val stateSnapshot = _uiState.value
        val trimmed = prompt.trim()
        val currentAttachment = stateSnapshot.attachment
        if ((trimmed.isEmpty() && currentAttachment == null) || stateSnapshot.isGenerating) return

        val effectivePrompt = if (trimmed.isNotEmpty()) trimmed else "Analyze this attachment."
        val assistantId = System.currentTimeMillis() + 777

        _uiState.update { state ->
            state.copy(
                messages = state.messages +
                    ChatMessage(
                        role = "user",
                        content = effectivePrompt,
                        attachmentLabel = currentAttachment?.label
                    ) +
                    ChatMessage(id = assistantId, role = "assistant", content = "", isStreaming = true),
                attachment = null,
                isGenerating = true,
                error = null
            )
        }

        viewModelScope.launch {
            try {
                val reply = when (stateSnapshot.mode) {
                    InferenceMode.ONLINE_BYOK -> callOnlineApi(stateSnapshot, effectivePrompt, currentAttachment)
                    InferenceMode.OFFLINE_BYOM -> {
                        if (currentAttachment != null) {
                            "Offline MediaPipe text mode does not support image/PDF attachments directly. Switch to Online BYOK (Gemini) for vision/PDF."
                        } else {
                            callOfflineModel(effectivePrompt)
                        }
                    }
                }
                updateAssistantMessage(assistantId, reply, isStreaming = false)
                persistChatHistory(_uiState.value.messages)
                speak(reply)
            } catch (e: Exception) {
                val msg = "Error: ${e.message ?: "Request failed"}"
                updateAssistantMessage(assistantId, msg, isStreaming = false)
                persistChatHistory(_uiState.value.messages)
                _uiState.update { it.copy(error = msg) }
            } finally {
                _uiState.update { it.copy(isGenerating = false) }
            }
        }
    }

    private fun updateAssistantMessage(id: Long, text: String, isStreaming: Boolean) {
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map {
                    if (it.id == id) it.copy(content = text, isStreaming = isStreaming) else it
                }
            )
        }
    }

    private suspend fun callOnlineApi(
        state: AeroUiState,
        prompt: String,
        attachment: AttachmentPayload?
    ): String = withContext(Dispatchers.IO) {
        if (state.apiKey.isBlank()) error("API Key is missing. Open Settings to add a key.")

        return@withContext if (state.provider == "gemini") {
            val url = "${state.baseUrl}/models/${state.modelName}:generateContent?key=${state.apiKey}"
            val parts = JSONArray()
            val textToSend = if (attachment != null && !attachment.isImage && attachment.extractedText != null) {
                "${attachment.extractedText}\n\nUser question: $prompt"
            } else {
                prompt
            }
            parts.put(JSONObject().put("text", textToSend))
            if (attachment?.base64Jpeg != null) {
                parts.put(
                    JSONObject().put(
                        "inline_data",
                        JSONObject()
                            .put("mime_type", "image/jpeg")
                            .put("data", attachment.base64Jpeg)
                    )
                )
            }
            val bodyJson = JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", parts)))
            val req = Request.Builder()
                .url(url)
                .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                .build()
            httpClient.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) error("Gemini HTTP ${res.code}: $raw")
                val json = JSONObject(raw)
                json.optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    ?: raw
            }
        } else {
            val endpoint = when (state.provider) {
                "groq" -> "https://api.groq.com/openai/v1/chat/completions"
                "openrouter" -> "https://openrouter.ai/api/v1/chat/completions"
                else -> "${state.baseUrl}/chat/completions"
            }
            val contentText = if (attachment != null && !attachment.isImage && attachment.extractedText != null) {
                "${attachment.extractedText}\n\n$prompt"
            } else {
                prompt
            }
            val bodyJson = JSONObject().apply {
                put("model", state.modelName)
                put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", contentText)))
            }
            val req = Request.Builder()
                .url(endpoint)
                .addHeader("Authorization", "Bearer ${state.apiKey}")
                .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                .build()
            httpClient.newCall(req).execute().use { res ->
                val raw = res.body?.string().orEmpty()
                if (!res.isSuccessful) error("API HTTP ${res.code}: $raw")
                val json = JSONObject(raw)
                json.optJSONArray("choices")
                    ?.optJSONObject(0)
                    ?.optJSONObject("message")
                    ?.optString("content")
                    ?: raw
            }
        }
    }

    private suspend fun callOfflineModel(prompt: String): String = withContext(Dispatchers.IO) {
        if (offlineLlm == null) {
            tryInitOfflineEngine()
        }
        val instance = offlineLlm ?: error("Offline model not initialized.")
        instance.generateResponse(prompt)
    }

    override fun onCleared() {
        offlineLlm?.close()
        tts?.stop()
        tts?.shutdown()
        super.onCleared()
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val whiteScheme = lightColorScheme(
                primary = Color(0xFF111111),
                onPrimary = Color.White,
                primaryContainer = Color(0xFFEAF1FF),
                onPrimaryContainer = Color(0xFF0E2346),
                background = Color.White,
                onBackground = Color(0xFF111111),
                surface = Color.White,
                onSurface = Color(0xFF111111),
                surfaceVariant = Color(0xFFF5F6F8),
                onSurfaceVariant = Color(0xFF4A4E57),
                outline = Color(0xFFE2E6EE)
            )
            MaterialTheme(colorScheme = whiteScheme) {
                val context = LocalContext.current
                val vm: AeroViewModel = viewModel(
                    factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                            return AeroViewModel(context.applicationContext) as T
                        }
                    }
                )
                AeroWhiteScreen(vm = vm)
            }
        }
    }
}

@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: Boolean = false,
    content: @Composable RowScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, label = "liquidScale")

    val bgBrush = if (accent) {
        Brush.verticalGradient(listOf(Color(0xFF2B7BFF), Color(0xFF145CE6)))
    } else {
        Brush.verticalGradient(listOf(Color(0xCCFFFFFF), Color(0x99F1F4F9)))
    }
    val borderColor = if (accent) Color(0x66FFFFFF) else Color(0xB3FFFFFF)

    Box(
        modifier = modifier
            .scale(scale)
            .shadow(if (pressed) 2.dp else 8.dp, RoundedCornerShape(999.dp), ambientColor = Color(0x22000000))
            .clip(RoundedCornerShape(999.dp))
            .background(bgBrush)
            .border(BorderStroke(1.dp, borderColor), RoundedCornerShape(999.dp))
            .clickable(enabled = enabled, interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(
            LocalContentColor provides if (accent) Color.White else Color(0xFF141619)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, content = content)
        }
    }
}

@Composable
fun HelloWelcomeAnimation() {
    val infinite = rememberInfiniteTransition(label = "helloAnim")
    val pulse by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "helloPulse"
    )
    val sweep by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "helloSweep"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .scale(pulse),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(modifier = Modifier.size(width = 240.dp, height = 96.dp)) {
            val w = size.width
            val h = size.height
            val stroke = Stroke(width = 9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val brush = Brush.horizontalGradient(
                listOf(Color(0xFF111111), Color(0xFF2B7BFF), Color(0xFF111111))
            )

            // Stylized iPhone-inspired "hello" cursive strokes
            val hPath = Path().apply {
                moveTo(w * 0.10f, h * 0.18f)
                lineTo(w * 0.10f, h * 0.80f)
                moveTo(w * 0.10f, h * 0.56f)
                quadraticTo(w * 0.22f, h * 0.42f, w * 0.24f, h * 0.80f)
            }
            val ePath = Path().apply {
                moveTo(w * 0.31f, h * 0.64f)
                quadraticTo(w * 0.44f, h * 0.58f, w * 0.42f, h * 0.50f)
                quadraticTo(w * 0.31f, h * 0.48f, w * 0.31f, h * 0.66f)
                quadraticTo(w * 0.32f, h * 0.82f, w * 0.45f, h * 0.78f)
            }
            val l1Path = Path().apply {
                moveTo(w * 0.52f, h * 0.18f)
                lineTo(w * 0.52f, h * 0.80f)
            }
            val l2Path = Path().apply {
                moveTo(w * 0.61f, h * 0.18f)
                lineTo(w * 0.61f, h * 0.80f)
            }
            val oPath = Path().apply {
                addOval(androidx.compose.ui.geometry.Rect(w * 0.69f, h * 0.50f, w * 0.89f, h * 0.81f))
            }

            val alpha = sweep.coerceIn(0.35f, 1f)
            drawPath(hPath, brush = brush, style = stroke, alpha = alpha)
            drawPath(ePath, brush = brush, style = stroke, alpha = alpha)
            drawPath(l1Path, brush = brush, style = stroke, alpha = alpha)
            drawPath(l2Path, brush = brush, style = stroke, alpha = alpha)
            drawPath(oPath, brush = brush, style = stroke, alpha = alpha)
            drawCircle(
                color = Color(0xFF2B7BFF),
                radius = 5f,
                center = Offset(w * 0.93f, h * 0.77f),
                alpha = alpha
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "hello",
            fontSize = 22.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF5A606B)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AeroWhiteScreen(vm: AeroViewModel) {
    val state by vm.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var inputText by remember { mutableStateOf("") }
    var showApiDialog by remember { mutableStateOf(false) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var showVoiceOverlay by remember { mutableStateOf(false) }

    val modelPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "model.task"
            vm.loadOfflineModel(uri, name)
        }
    }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "image.jpg"
            vm.attachImage(uri, name)
        }
    }
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "document.pdf"
            vm.attachPdf(uri, name)
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val matches = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        val spoken = matches?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            vm.sendMessage(spoken)
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            }
            speechLauncher.launch(intent)
        } else {
            scope.launch { snackbarHostState.showSnackbar("Microphone permission required") }
        }
    }

    fun launchSpeechInput() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            }
            speechLauncher.launch(intent)
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    LaunchedEffect(state.messages.size, state.messages.lastOrNull()?.content?.length) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    Scaffold(
        containerColor = Color.White,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Surface(color = Color.White, shadowElevation = 1.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassButton(onClick = { showApiDialog = true }) {
                        Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("API Key", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AeroLLM", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        Text(
                            text = if (state.mode == InferenceMode.ONLINE_BYOK)
                                "${state.provider.uppercase()} • ${state.modelName}"
                            else
                                "Offline • ${state.offlineModelName.ifBlank { "No model" }}",
                            fontSize = 11.sp,
                            color = Color(0xFF646A75),
                            maxLines = 1
                        )
                    }
                    LiquidGlassButton(onClick = { vm.toggleVoiceReply() }) {
                        Icon(
                            if (state.voiceReplyEnabled) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff,
                            contentDescription = "TTS",
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    LiquidGlassButton(onClick = { vm.clearChat() }) {
                        Icon(Icons.Outlined.DeleteSweep, contentDescription = "Clear", modifier = Modifier.size(17.dp))
                    }
                }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                state.attachment?.let { att ->
                    Surface(
                        color = Color(0xFFF3F6FB),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Color(0xFFDCE4F2)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            att.previewBitmap?.let { bmp ->
                                Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(att.label, modifier = Modifier.weight(1f), fontSize = 13.sp, maxLines = 1)
                            IconButton(onClick = { vm.clearAttachment() }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Outlined.Close, contentDescription = "Remove", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // ChatGPT-style floating bottom bar with Liquid iOS buttons
                Surface(
                    color = Color(0xFFF8F9FB),
                    shape = RoundedCornerShape(28.dp),
                    shadowElevation = 6.dp,
                    border = BorderStroke(1.dp, Color(0xFFE6EAF0))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box {
                            LiquidGlassButton(
                                onClick = { showAttachMenu = true },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = "Attach", modifier = Modifier.size(20.dp))
                            }
                            DropdownMenu(expanded = showAttachMenu, onDismissRequest = { showAttachMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("Image / Vision") },
                                    leadingIcon = { Icon(Icons.Outlined.Image, null) },
                                    onClick = {
                                        showAttachMenu = false
                                        imagePicker.launch("image/*")
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("PDF Document") },
                                    leadingIcon = { Icon(Icons.Outlined.PictureAsPdf, null) },
                                    onClick = {
                                        showAttachMenu = false
                                        pdfPicker.launch(arrayOf("application/pdf"))
                                    }
                                )
                            }
                        }

                        Spacer(Modifier.width(6.dp))

                        TextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            modifier = Modifier.weight(1f),
                            placeholder = { Text("Ask AeroLLM", color = Color(0xFF7B818C)) },
                            maxLines = 4,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            )
                        )

                        LiquidGlassButton(
                            onClick = { launchSpeechInput() },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Rounded.Mic, contentDescription = "Mic", modifier = Modifier.size(19.dp))
                        }

                        Spacer(Modifier.width(6.dp))

                        val canSend = !state.isGenerating && (inputText.isNotBlank() || state.attachment != null)
                        if (canSend) {
                            LiquidGlassButton(
                                onClick = {
                                    val t = inputText
                                    inputText = ""
                                    vm.sendMessage(t)
                                },
                                accent = true,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Send", modifier = Modifier.size(20.dp))
                            }
                        } else {
                            LiquidGlassButton(
                                onClick = { showVoiceOverlay = true },
                                accent = true,
                                modifier = Modifier.size(42.dp)
                            ) {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = "Voice Mode", modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiquidGlassButton(
                    onClick = { vm.setMode(InferenceMode.ONLINE_BYOK) },
                    accent = state.mode == InferenceMode.ONLINE_BYOK
                ) {
                    Text("Online BYOK", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
                LiquidGlassButton(
                    onClick = { vm.setMode(InferenceMode.OFFLINE_BYOM) },
                    accent = state.mode == InferenceMode.OFFLINE_BYOM
                ) {
                    Text("Offline BYOM", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }

            if (state.mode == InferenceMode.OFFLINE_BYOM) {
                Surface(
                    color = Color(0xFFF6F8FB),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, Color(0xFFE3E8F0)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        LiquidGlassButton(
                            onClick = { modelPicker.launch(arrayOf("*/*")) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Select Model File (.task / .bin)", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(state.offlineStatus, fontSize = 12.sp, color = Color(0xFF4A505A))
                    }
                }
            }

            if (state.messages.isEmpty()) {
                Box(modifier = Modifier.weight(1f)) {
                    HelloWelcomeAnimation()
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(state.messages, key = { it.id }) { msg ->
                        val isUser = msg.role == "user"
                        Surface(
                            color = if (isUser) Color(0xFFEBF2FF) else Color(0xFFF6F7F9),
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, if (isUser) Color(0xFFD2E2FF) else Color(0xFFE8ECF2)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isUser) "You" else "AeroLLM",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF343A46)
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (!isUser && msg.content.isNotBlank()) {
                                            IconButton(
                                                onClick = { vm.speak(msg.content) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(Icons.Outlined.VolumeUp, contentDescription = "Speak", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        IconButton(
                                            onClick = {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("message", msg.content))
                                                scope.launch { snackbarHostState.showSnackbar("Copied") }
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                msg.attachmentLabel?.let { label ->
                                    Text(
                                        text = "Attachment: $label",
                                        fontSize = 11.sp,
                                        color = Color(0xFF1D63E8),
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                }
                                if (msg.isStreaming && msg.content.isBlank()) {
                                    Text("Thinking...", color = Color(0xFF646A75))
                                } else {
                                    Text(msg.content, color = Color(0xFF141619), lineHeight = 20.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showVoiceOverlay) {
        AlertDialog(
            onDismissRequest = {
                vm.stopSpeaking()
                showVoiceOverlay = false
            },
            containerColor = Color.White,
            title = { Text("Voice Mode") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEAF1FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(40.dp), tint = Color(0xFF1D63E8))
                    }
                    Text("Tap Speak to ask a question. Replies use free on-device TTS.", fontSize = 13.sp, color = Color(0xFF4A505A))
                }
            },
            confirmButton = {
                LiquidGlassButton(onClick = { launchSpeechInput() }, accent = true) {
                    Icon(Icons.Rounded.Mic, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Speak")
                }
            },
            dismissButton = {
                LiquidGlassButton(onClick = {
                    vm.stopSpeaking()
                    showVoiceOverlay = false
                }) {
                    Icon(Icons.Rounded.Stop, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Close")
                }
            }
        )
    }

    if (showApiDialog) {
        ApiSettingsDialog(
            state = state,
            onDismiss = { showApiDialog = false },
            onSave = { p, k, u, m ->
                vm.saveApiSettings(p, k, u, m)
                showApiDialog = false
            }
        )
    }
}

@Composable
fun ApiSettingsDialog(
    state: AeroUiState,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var provider by remember { mutableStateOf(state.provider) }
    var apiKey by remember { mutableStateOf(state.apiKey) }
    var baseUrl by remember { mutableStateOf(state.baseUrl) }
    var modelName by remember { mutableStateOf(state.modelName) }
    var revealKey by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text("API Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("gemini", "groq", "openrouter", "custom").forEach { p ->
                        FilterChip(
                            selected = provider == p,
                            onClick = {
                                provider = p
                                when (p) {
                                    "gemini" -> {
                                        baseUrl = "https://generativelanguage.googleapis.com/v1beta"
                                        modelName = "gemini-2.5-flash"
                                    }
                                    "groq" -> {
                                        baseUrl = "https://api.groq.com/openai/v1"
                                        modelName = "llama-3.3-70b-versatile"
                                    }
                                    "openrouter" -> {
                                        baseUrl = "https://openrouter.ai/api/v1"
                                        modelName = "meta-llama/llama-3.3-70b-instruct:free"
                                    }
                                }
                            },
                            label = { Text(p.replaceFirstChar { it.uppercase() }, fontSize = 11.sp) }
                        )
                    }
                }
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key") },
                    singleLine = true,
                    visualTransformation = if (revealKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        TextButton(onClick = { revealKey = !revealKey }) {
                            Text(if (revealKey) "Hide" else "Show")
                        }
                    }
                )
                OutlinedTextField(
                    value = modelName,
                    onValueChange = { modelName = it },
                    label = { Text("Model Name") },
                    singleLine = true
                )
                if (provider == "custom" || provider == "gemini") {
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text("Base URL") },
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            LiquidGlassButton(onClick = { onSave(provider, apiKey, baseUrl, modelName) }, accent = true) {
                Text("Save")
            }
        },
        dismissButton = {
            LiquidGlassButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
