package vtsen.hashnode.dev.newemptycomposeapp

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.text.format.DateUtils
import android.util.Base64
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val DEFAULT_GEMINI_MODEL = "gemini-2.5-flash"
private const val IMAGE_DIR_NAME = "chat_images"

// ---- Theme colors ----------------------------------------------------------

data class AeroColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val onBackground: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val primary: Color,
    val userBubble: Color,
    val assistantBubble: Color,
    val inputBg: Color,
    val chipBg: Color,
    val divider: Color,
    val danger: Color,
    val errorBg: Color,
    val errorText: Color,
    val attachMenuBg: Color,
    val pendingChipBg: Color,
)

val LightAeroColors = AeroColors(
    isDark = false,
    background = Color.White,
    surface = Color.White,
    surfaceVariant = Color(0xFFF4F6FA),
    onBackground = Color(0xFF111318),
    onSurface = Color(0xFF0F172A),
    onSurfaceVariant = Color(0xFF6B7280),
    primary = Color(0xFF1D6BFF),
    userBubble = Color(0xFFEAF1FF),
    assistantBubble = Color(0xFFF4F6FA),
    inputBg = Color(0xFFF3F5F9),
    chipBg = Color(0xFFF4F5F8),
    divider = Color(0xFFE5E9F0),
    danger = Color(0xFFDC2626),
    errorBg = Color(0xFFFFF1F2),
    errorText = Color(0xFF9F1239),
    attachMenuBg = Color(0xFFF8FAFC),
    pendingChipBg = Color(0xFFF1F5F9),
)

val DarkAeroColors = AeroColors(
    isDark = true,
    background = Color(0xFF0F172A),
    surface = Color(0xFF1E293B),
    surfaceVariant = Color(0xFF334155),
    onBackground = Color(0xFFF1F5F9),
    onSurface = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF94A3B8),
    primary = Color(0xFF60A5FA),
    userBubble = Color(0xFF1E3A8A),
    assistantBubble = Color(0xFF1E293B),
    inputBg = Color(0xFF1E293B),
    chipBg = Color(0xFF1E293B),
    divider = Color(0xFF334155),
    danger = Color(0xFFF87171),
    errorBg = Color(0xFF7F1D1D),
    errorText = Color(0xFFFCA5A5),
    attachMenuBg = Color(0xFF1E293B),
    pendingChipBg = Color(0xFF334155),
)

val LocalAeroColors = compositionLocalOf { LightAeroColors }

// ---- Data models -----------------------------------------------------------

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: String,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val attachmentName: String? = null,
    val attachmentType: String? = null,
    val imageBase64: String? = null,
)

data class ChatSession(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val messages: List<ChatMessage> = emptyList(),
    val isPinned: Boolean = false,
    val notebook: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
)

data class ApiConfig(
    val provider: String = "Gemini",
    val apiKey: String = "",
    val modelName: String = DEFAULT_GEMINI_MODEL,
    val baseUrl: String = "https://generativelanguage.googleapis.com",
)

data class Preset(
    val id: String,
    val label: String,
    val systemPrompt: String,
)

val DEFAULT_PRESETS = listOf(
    Preset("general", "General", ""),
    Preset(
        "coding",
        "Coding Helper",
        "You are an expert programming assistant. Provide clean, working code with brief explanations. Prefer concise answers and include error handling where relevant."
    ),
    Preset(
        "creative",
        "Creative Writer",
        "You are a creative writing assistant. Write vivid, engaging prose with strong imagery. Vary sentence length for rhythm."
    ),
    Preset(
        "translator",
        "Translator",
        "You are a professional translator. Translate text accurately while preserving tone and nuance. If the target language is unclear, ask the user."
    ),
)

data class AeroUiState(
    val mode: String = "ONLINE",
    val apiConfig: ApiConfig = ApiConfig(),
    val offlineModelPath: String? = null,
    val offlineModelName: String? = null,
    val sessions: List<ChatSession> = emptyList(),
    val activeSessionId: String = "",
    val isGenerating: Boolean = false,
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val ttsEnabled: Boolean = false,
    val ttsLanguage: String = "en-US",
    val isDarkMode: Boolean = false,
    val activePresetId: String = "general",
    val voiceConversationMode: Boolean = false,
    val searchQuery: String = "",
    val notebooks: List<String> = listOf("General", "Book"),
    val activeNotebookFilter: String? = null,
    val showApiSettingsDialog: Boolean = false,
    val showHistorySettingsSheet: Boolean = false,
    val showDrawer: Boolean = false,
    val selectedDrawerTab: String = "Chats",
    val editingMessageId: String? = null,
    val errorBanner: String? = null,
    val streamTick: Int = 0,
)

// ---- ViewModel -------------------------------------------------------------

class AeroViewModel : ViewModel() {
    private val prefsName = "aero_llm_prefs_v2"
    private val _uiState = MutableStateFlow(AeroUiState())
    val uiState: StateFlow<AeroUiState> = _uiState.asStateFlow()

    private val client = OkHttpClient.Builder()
        .connectTimeout(45, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    private var offlineEngine: LlmInference? = null
    private val engineLock = Mutex()
    private var currentJob: Job? = null
    private var tts: TextToSpeech? = null

    fun initApp(context: Context) {
        if (tts == null) {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _uiState.update { it.copy(isSpeaking = true) }
                        }

                        override fun onDone(utteranceId: String?) {
                            _uiState.update { it.copy(isSpeaking = false) }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _uiState.update { it.copy(isSpeaking = false) }
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            _uiState.update { it.copy(isSpeaking = false) }
                        }
                    })
                }
            }
        }
        if (_uiState.value.sessions.isNotEmpty()) return

        val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val savedModel = prefs.getString("modelName", DEFAULT_GEMINI_MODEL) ?: DEFAULT_GEMINI_MODEL
        val config = ApiConfig(
            provider = prefs.getString("provider", "Gemini") ?: "Gemini",
            apiKey = prefs.getString("apiKey", "") ?: "",
            modelName = if (savedModel == "gemini-3.5-flash-lite" || savedModel == "gemini-2.5-flash") {
                DEFAULT_GEMINI_MODEL
            } else savedModel,
            baseUrl = prefs.getString("baseUrl", "https://generativelanguage.googleapis.com")
                ?: "https://generativelanguage.googleapis.com",
        )
        val mode = prefs.getString("mode", "ONLINE") ?: "ONLINE"
        val offlinePath = prefs.getString("offlinePath", null)
        val offlineName = prefs.getString("offlineName", null)
        val sessionsJson = prefs.getString("sessions_json", null)
        val loadedSessions = parseSessions(sessionsJson)
        val initialSessions = if (loadedSessions.isEmpty()) listOf(ChatSession(title = "New chat")) else loadedSessions
        val activeId = prefs.getString("active_session_id", null)
            ?.takeIf { id -> initialSessions.any { it.id == id } }
            ?: initialSessions.first().id
        val notebooks = runCatching {
            val arr = JSONArray(prefs.getString("notebooks_json", null).orEmpty())
            val list = List(arr.length()) { arr.getString(it) }
            if (list.isEmpty()) AeroUiState().notebooks else list
        }.getOrDefault(AeroUiState().notebooks)
        val isDark = prefs.getBoolean("dark_mode", false)
        val ttsLang = prefs.getString("tts_language", "en-US") ?: "en-US"
        val preset = prefs.getString("active_preset", "general") ?: "general"
        val voiceConv = prefs.getBoolean("voice_convo", false)

        _uiState.value = AeroUiState(
            mode = mode,
            apiConfig = config,
            offlineModelPath = offlinePath,
            offlineModelName = offlineName,
            sessions = initialSessions,
            activeSessionId = activeId,
            notebooks = notebooks,
            isDarkMode = isDark,
            ttsLanguage = ttsLang,
            activePresetId = preset,
            voiceConversationMode = voiceConv,
        )

        applyTtsLanguage(ttsLang)

        viewModelScope.launch(Dispatchers.IO) {
            val hasImages = initialSessions.any { s ->
                s.messages.any { it.attachmentType == "image" || it.attachmentType == "camera" }
            }
            if (!hasImages) return@launch
            val imageMap = HashMap<String, String>()
            initialSessions.forEach { s ->
                s.messages.forEach { m ->
                    if (m.attachmentType == "image" || m.attachmentType == "camera") {
                        loadImageBase64(context, m.id)?.let { imageMap[m.id] = it }
                    }
                }
            }
            if (imageMap.isEmpty()) return@launch
            withContext(Dispatchers.Main) {
                _uiState.update { st ->
                    st.copy(sessions = st.sessions.map { session ->
                        session.copy(messages = session.messages.map { msg ->
                            val loaded = imageMap[msg.id]
                            if (msg.imageBase64.isNullOrBlank() && loaded != null) msg.copy(imageBase64 = loaded) else msg
                        })
                    })
                }
            }
        }

        if (!offlinePath.isNullOrBlank()) {
            loadOfflineModel(context, Uri.parse(offlinePath), offlineName ?: "Model", silent = true)
        }
    }

    private fun applyTtsLanguage(langTag: String) {
        val locale = when (langTag) {
            "bn-BD" -> Locale("bn", "BD")
            "hi-IN" -> Locale("hi", "IN")
            else -> Locale.US
        }
        runCatching { tts?.language = locale }
    }

    fun setListening(listening: Boolean) {
        _uiState.update { it.copy(isListening = listening) }
    }

    fun toggleDarkMode(context: Context) {
        _uiState.update { it.copy(isDarkMode = !it.isDarkMode) }
        persist(context)
    }

    fun setTtsLanguage(context: Context, langTag: String) {
        _uiState.update { it.copy(ttsLanguage = langTag) }
        applyTtsLanguage(langTag)
        persist(context)
    }

    fun setPreset(context: Context, presetId: String) {
        _uiState.update { it.copy(activePresetId = presetId) }
        persist(context)
    }

    fun toggleVoiceConversation(context: Context) {
        _uiState.update { it.copy(voiceConversationMode = !it.voiceConversationMode) }
        persist(context)
    }

    private fun persist(context: Context) {
        val st = _uiState.value
        viewModelScope.launch(Dispatchers.IO) {
            st.sessions.forEach { session ->
                session.messages.forEach { msg ->
                    val b64 = msg.imageBase64
                    if (!b64.isNullOrBlank() && (msg.attachmentType == "image" || msg.attachmentType == "camera")) {
                        saveImageBase64(context, msg.id, b64)
                    }
                }
            }
        }
        val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("mode", st.mode)
            .putString("provider", st.apiConfig.provider)
            .putString("apiKey", st.apiConfig.apiKey)
            .putString("modelName", st.apiConfig.modelName)
            .putString("baseUrl", st.apiConfig.baseUrl)
            .putString("offlinePath", st.offlineModelPath)
            .putString("offlineName", st.offlineModelName)
            .putString("active_session_id", st.activeSessionId)
            .putString("sessions_json", serializeSessions(st.sessions))
            .putString("notebooks_json", JSONArray(st.notebooks).toString())
            .putBoolean("dark_mode", st.isDarkMode)
            .putString("tts_language", st.ttsLanguage)
            .putString("active_preset", st.activePresetId)
            .putBoolean("voice_convo", st.voiceConversationMode)
            .apply()
    }

    fun setMode(context: Context, mode: String) {
        _uiState.update { it.copy(mode = mode, errorBanner = null) }
        persist(context)
    }

    fun toggleTts() {
        _uiState.update {
            val next = !it.ttsEnabled
            if (!next) {
                tts?.stop()
                it.copy(ttsEnabled = next, isSpeaking = false)
            } else it.copy(ttsEnabled = next)
        }
    }

    fun openApiSettings(open: Boolean) { _uiState.update { it.copy(showApiSettingsDialog = open) } }
    fun openHistorySettings(open: Boolean) { _uiState.update { it.copy(showHistorySettingsSheet = open) } }
    fun openDrawer(open: Boolean) { _uiState.update { it.copy(showDrawer = open) } }
    fun setDrawerTab(tab: String) { _uiState.update { it.copy(selectedDrawerTab = tab) } }
    fun setSearchQuery(q: String) { _uiState.update { it.copy(searchQuery = q) } }
    fun setNotebookFilter(nb: String?) { _uiState.update { it.copy(activeNotebookFilter = nb) } }

    fun addNotebook(context: Context, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        _uiState.update {
            if (it.notebooks.contains(clean)) it.copy(activeNotebookFilter = clean)
            else it.copy(notebooks = it.notebooks + clean, activeNotebookFilter = clean)
        }
        persist(context)
    }

    fun setSessionNotebook(context: Context, sessionId: String, notebook: String?) {
        _uiState.update { st ->
            st.copy(sessions = st.sessions.map { s ->
                if (s.id == sessionId) s.copy(notebook = notebook, updatedAt = System.currentTimeMillis()) else s
            })
        }
        persist(context)
    }

    fun saveApiConfig(context: Context, config: ApiConfig) {
        _uiState.update { it.copy(apiConfig = config, showApiSettingsDialog = false, errorBanner = null) }
        persist(context)
    }

    private fun stopGeneration() {
        currentJob?.cancel()
        currentJob = null
        _uiState.update { st ->
            st.copy(
                isGenerating = false,
                sessions = st.sessions.map { s ->
                    s.copy(messages = s.messages.filterNot { it.role == "assistant" && it.text.isEmpty() })
                },
            )
        }
    }

    fun createNewChat(context: Context, notebook: String? = null) {
        stopGeneration()
        val targetNotebook = notebook ?: _uiState.value.activeNotebookFilter
        val newSession = ChatSession(title = "New chat", notebook = targetNotebook)
        _uiState.update { st ->
            val kept = st.sessions.filter { it.messages.isNotEmpty() || it.isPinned }
            st.copy(
                sessions = listOf(newSession) + kept,
                activeSessionId = newSession.id,
                editingMessageId = null,
                errorBanner = null,
                showDrawer = false,
            )
        }
        persist(context)
    }

    fun selectSession(context: Context, sessionId: String) {
        if (sessionId != _uiState.value.activeSessionId) stopGeneration()
        _uiState.update {
            it.copy(
                activeSessionId = sessionId,
                editingMessageId = null,
                errorBanner = null,
                showDrawer = false,
                showHistorySettingsSheet = false,
            )
        }
        persist(context)
    }

    fun togglePinSession(context: Context, sessionId: String) {
        _uiState.update { st ->
            st.copy(sessions = st.sessions.map {
                if (it.id == sessionId) it.copy(isPinned = !it.isPinned) else it
            })
        }
        persist(context)
    }

    fun deleteSession(context: Context, sessionId: String) {
        if (sessionId == _uiState.value.activeSessionId) stopGeneration()
        val toDelete = _uiState.value.sessions.firstOrNull { it.id == sessionId }
        toDelete?.messages?.forEach { msg ->
            if (msg.attachmentType == "image" || msg.attachmentType == "camera") {
                deleteImageFile(context, msg.id)
            }
        }
        _uiState.update { st ->
            val remaining = st.sessions.filterNot { it.id == sessionId }
            val safeSessions = if (remaining.isEmpty()) listOf(ChatSession(title = "New chat")) else remaining
            val nextActive = if (st.activeSessionId == sessionId) safeSessions.first().id else st.activeSessionId
            st.copy(sessions = safeSessions, activeSessionId = nextActive)
        }
        persist(context)
    }

    fun clearAllHistory(context: Context) {
        stopGeneration()
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val dir = File(context.filesDir, IMAGE_DIR_NAME)
                if (dir.exists()) dir.listFiles()?.forEach { it.delete() }
            }
        }
        val fresh = ChatSession(title = "New chat")
        _uiState.update {
            it.copy(sessions = listOf(fresh), activeSessionId = fresh.id, errorBanner = null)
        }
        persist(context)
    }

    fun startEditMessage(messageId: String) { _uiState.update { it.copy(editingMessageId = messageId) } }
    fun cancelEditMessage() { _uiState.update { it.copy(editingMessageId = null) } }

    fun regenerateLastResponse(context: Context) {
        val st = _uiState.value
        val active = st.sessions.firstOrNull { it.id == st.activeSessionId } ?: return
        // Find the last user message
        val lastUser = active.messages.lastOrNull { it.role == "user" } ?: return
        // Replace from that user message (sendPrompt will remove the rest)
        sendPrompt(
            context = context,
            promptText = lastUser.text,
            attachmentName = lastUser.attachmentName,
            attachmentType = lastUser.attachmentType,
            imageBase64 = lastUser.imageBase64,
            replaceFromMessageId = lastUser.id,
        )
    }

    private fun buildSystemPrompt(): String {
        val presetId = _uiState.value.activePresetId
        return DEFAULT_PRESETS.firstOrNull { it.id == presetId }?.systemPrompt.orEmpty()
    }

    private fun createOfflineOptions(modelPath: String): LlmInference.LlmInferenceOptions {
        val builder = LlmInference.LlmInferenceOptions.builder()
            .setModelPath(modelPath)
            .setMaxTokens(1024)
        try {
            val backendClass = Class.forName("com.google.mediapipe.tasks.genai.llminference.LlmInference\$Backend")
            val cpuEnum = backendClass.enumConstants?.firstOrNull { (it as? Enum<*>)?.name == "CPU" }
            if (cpuEnum != null) {
                val setPreferred = builder.javaClass.getMethod("setPreferredBackend", backendClass)
                setPreferred.invoke(builder, cpuEnum)
            }
        } catch (_: Throwable) { }
        return builder.build()
    }

    fun loadOfflineModel(context: Context, uri: Uri, displayName: String, silent: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val localFile = File(context.filesDir, "models/$displayName")
                localFile.parentFile?.mkdirs()
                if (!silent || !localFile.exists() || localFile.length() == 0L) {
                    val input = context.contentResolver.openInputStream(uri)
                        ?: error("Cannot open the selected file")
                    val tempFile = File.createTempFile("model_", ".tmp", localFile.parentFile)
                    try {
                        input.use { source -> tempFile.outputStream().use { output -> source.copyTo(output) } }
                        if (!tempFile.renameTo(localFile)) {
                            tempFile.copyTo(localFile, overwrite = true)
                            tempFile.delete()
                        }
                    } finally { tempFile.delete() }
                }
                val options = createOfflineOptions(localFile.absolutePath)
                engineLock.withLock {
                    offlineEngine?.close()
                    offlineEngine = null
                    offlineEngine = LlmInference.createFromOptions(context.applicationContext, options)
                }
                withContext(Dispatchers.Main) {
                    _uiState.update {
                        it.copy(
                            offlineModelPath = localFile.absolutePath,
                            offlineModelName = displayName,
                            errorBanner = null,
                        )
                    }
                    persist(context)
                    if (!silent) Toast.makeText(context, "Loaded: $displayName", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    val stillLoaded = offlineEngine != null
                    _uiState.update {
                        it.copy(
                            offlineModelName = if (stillLoaded) it.offlineModelName else null,
                            offlineModelPath = if (stillLoaded) it.offlineModelPath else null,
                            errorBanner = if (silent) null else "Model load note: ${e.message ?: "Unsupported format for MediaPipe"}",
                        )
                    }
                    persist(context)
                }
            }
        }
    }

    fun sendPrompt(
        context: Context,
        promptText: String,
        attachmentName: String? = null,
        attachmentType: String? = null,
        imageBase64: String? = null,
        pdfContext: String? = null,
        replaceFromMessageId: String? = null,
    ) {
        val trimmed = promptText.trim()
        if (trimmed.isEmpty() && attachmentName == null) return

        stopGeneration()
        val stateSnapshot = _uiState.value
        val activeId = stateSnapshot.activeSessionId.ifEmpty { stateSnapshot.sessions.first().id }

        val userMsg = ChatMessage(
            role = "user",
            text = trimmed.ifEmpty { "Analyze attached $attachmentName" },
            attachmentName = attachmentName,
            attachmentType = attachmentType,
            imageBase64 = imageBase64,
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val assistantPlaceholder = ChatMessage(id = assistantMsgId, role = "assistant", text = "")

        _uiState.update { st ->
            val updatedSessions = st.sessions.map { session ->
                if (session.id != activeId) return@map session
                val baseMsgs = if (replaceFromMessageId != null) {
                    val idx = session.messages.indexOfFirst { it.id == replaceFromMessageId }
                    if (idx >= 0) session.messages.take(idx) else session.messages
                } else session.messages
                val newTitle = if (session.title == "New chat" && trimmed.isNotEmpty()) trimmed.take(36) else session.title
                val assignedNotebook = session.notebook ?: st.activeNotebookFilter
                session.copy(
                    title = newTitle,
                    notebook = assignedNotebook,
                    messages = baseMsgs + userMsg + assistantPlaceholder,
                    updatedAt = System.currentTimeMillis(),
                )
            }
            st.copy(sessions = updatedSessions, isGenerating = true, editingMessageId = null, errorBanner = null)
        }

        currentJob = viewModelScope.launch(Dispatchers.IO) {
            val st = _uiState.value
            val fullPrompt = if (!pdfContext.isNullOrBlank()) {
                "${userMsg.text}\n\n[Attached Document: $attachmentName]\n$pdfContext"
            } else userMsg.text

            if (st.mode == "OFFLINE") {
                try {
                    val sysPrompt = buildSystemPrompt()
                    val promptWithSys = if (sysPrompt.isNotBlank()) "$sysPrompt\n\n$fullPrompt" else fullPrompt
                    val response = engineLock.withLock { offlineEngine?.generateResponse(promptWithSys) }
                    ensureActive()
                    if (response == null) {
                        val msg = "Offline BYOM: No compatible model loaded. Select a model file to run locally."
                        finishAssistantMessage(context, activeId, assistantMsgId, msg, isError = true)
                    } else streamLocal(context, activeId, assistantMsgId, response)
                } catch (e: CancellationException) { throw e }
                catch (e: Exception) {
                    ensureActive()
                    finishAssistantMessage(context, activeId, assistantMsgId, "Offline error: ${e.message}", isError = true)
                }
                return@launch
            }

            val cfg = st.apiConfig
            if (cfg.apiKey.isBlank()) {
                val msg = "Error: API Key is missing. Open Settings to add a key."
                finishAssistantMessage(context, activeId, assistantMsgId, msg, isError = true)
                return@launch
            }

            try {
                val sysPrompt = buildSystemPrompt()
                when (cfg.provider.lowercase(Locale.ROOT)) {
                    "gemini" -> callGeminiStream(cfg, fullPrompt, imageBase64, sysPrompt) { partial ->
                        updateAssistantText(activeId, assistantMsgId, partial)
                    }
                    else -> callOpenAiStream(cfg, fullPrompt, imageBase64, sysPrompt) { partial ->
                        updateAssistantText(activeId, assistantMsgId, partial)
                    }
                }
                ensureActive()
                val finalText = _uiState.value.sessions.firstOrNull { it.id == activeId }
                    ?.messages?.firstOrNull { it.id == assistantMsgId }?.text.orEmpty()
                finishAssistantMessage(context, activeId, assistantMsgId, finalText, isError = false)
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                ensureActive()
                finishAssistantMessage(context, activeId, assistantMsgId, "Error: ${e.message ?: "Request failed"}", isError = true)
            }
        }
    }

    private suspend fun streamLocal(context: Context, sessionId: String, messageId: String, fullText: String) {
        val chunkSize = 18
        var index = 0
        try {
            while (index < fullText.length) {
                index = (index + chunkSize).coerceAtMost(fullText.length)
                val partial = fullText.substring(0, index)
                withContext(Dispatchers.Main) { updateAssistantText(sessionId, messageId, partial) }
                kotlinx.coroutines.delay(14)
            }
        } catch (e: CancellationException) {
            updateAssistantText(sessionId, messageId, fullText)
            persist(context)
            throw e
        }
        withContext(Dispatchers.Main) { finishAssistantMessage(context, sessionId, messageId, fullText, isError = false) }
    }

    private fun updateAssistantText(sessionId: String, messageId: String, text: String) {
        _uiState.update { st ->
            st.copy(
                streamTick = st.streamTick + 1,
                sessions = st.sessions.map { s ->
                    if (s.id != sessionId) s else s.copy(
                        messages = s.messages.map { m -> if (m.id == messageId) m.copy(text = text) else m }
                    )
                }
            )
        }
    }

    private fun finishAssistantMessage(
        context: Context, sessionId: String, messageId: String, text: String, isError: Boolean,
    ) {
        _uiState.update { st ->
            st.copy(
                isGenerating = false,
                errorBanner = if (isError) text else null,
                sessions = st.sessions.map { s ->
                    if (s.id != sessionId) s else s.copy(
                        updatedAt = System.currentTimeMillis(),
                        messages = s.messages.map { m -> if (m.id == messageId) m.copy(text = text) else m }
                    )
                }
            )
        }
        persist(context)
        if (!isError && _uiState.value.ttsEnabled && text.isNotBlank()) {
            tts?.speak(text.take(1500), TextToSpeech.QUEUE_FLUSH, null, "aero_tts")
        }
    }

    private suspend fun executeStream(request: Request, onPartial: (String) -> Unit): String =
        suspendCancellableCoroutine { cont ->
            val call: Call = client.newCall(request)
            cont.invokeOnCancellation { runCatching { call.cancel() } }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isActive) cont.resumeWithException(e)
                }
                override fun onResponse(call: Call, response: Response) {
                    response.use { resp ->
                        if (!resp.isSuccessful) {
                            val raw = runCatching { resp.body?.string().orEmpty() }.getOrDefault("")
                            if (cont.isActive) cont.resumeWithException(IOException("HTTP ${resp.code}: $raw"))
                            return@use
                        }
                        val body = resp.body ?: run {
                            if (cont.isActive) cont.resumeWithException(IOException("Empty response body"))
                            null
                        }
                        if (body == null) return@use
                        val fullText = StringBuilder()
                        try {
                            val reader: BufferedReader = body.source().inputStream().bufferedReader()
                            while (true) {
                                if (cont.isCancelled) { call.cancel(); break }
                                val line = reader.readLine() ?: break
                                if (line.isBlank()) continue
                                if (!line.startsWith("data:")) continue
                                val payload = line.removePrefix("data:").trim()
                                if (payload == "[DONE]") break
                                val delta = extractDeltaText(payload)
                                if (!delta.isNullOrEmpty()) {
                                    fullText.append(delta)
                                    onPartial(fullText.toString())
                                }
                            }
                        } catch (e: IOException) {
                            if (cont.isActive) cont.resumeWithException(e)
                            return@use
                        }
                        if (cont.isActive) cont.resume(fullText.toString())
                    }
                }
            })
        }

    private fun extractDeltaText(payload: String): String? {
        return try {
            val json = JSONObject(payload)
            json.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("delta")?.optString("content")
                ?.takeIf { it.isNotEmpty() }
                ?: json.optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")
                    ?.optJSONArray("parts")?.let { parts ->
                        buildString {
                            for (i in 0 until parts.length()) append(parts.optJSONObject(i)?.optString("text").orEmpty())
                        }.takeIf { it.isNotEmpty() }
                    }
        } catch (_: Exception) { null }
    }

    private suspend fun callGeminiStream(
        cfg: ApiConfig, prompt: String, imageBase64: String?, systemPrompt: String,
        onPartial: (String) -> Unit,
    ): String {
        val base = cfg.baseUrl.trimEnd('/')
        val url = "$base/v1beta/models/${cfg.modelName.trim()}:streamGenerateContent?alt=sse&key=${cfg.apiKey.trim()}"
        val parts = JSONArray().apply {
            put(JSONObject().put("text", prompt))
            if (!imageBase64.isNullOrBlank()) {
                put(JSONObject().put("inline_data",
                    JSONObject().put("mime_type", "image/jpeg").put("data", imageBase64)))
            }
        }
        val contents = JSONArray().put(JSONObject().put("parts", parts))
        val bodyJson = JSONObject().put("contents", contents)
        if (systemPrompt.isNotBlank()) {
            bodyJson.put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", systemPrompt))))
        }
        val req = Request.Builder().url(url).post(bodyJson.toString().toRequestBodyJson()).build()
        return executeStream(req, onPartial)
    }

    private suspend fun callOpenAiStream(
        cfg: ApiConfig, prompt: String, imageBase64: String?, systemPrompt: String,
        onPartial: (String) -> Unit,
    ): String {
        val base = cfg.baseUrl.trimEnd('/')
        val url = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
        val userContent: Any = if (!imageBase64.isNullOrBlank()) {
            JSONArray().apply {
                put(JSONObject().put("type", "text").put("text", prompt))
                put(JSONObject().put("type", "image_url").put("image_url",
                    JSONObject().put("url", "data:image/jpeg;base64,$imageBase64")))
            }
        } else prompt
        val messages = JSONArray()
        if (systemPrompt.isNotBlank()) {
            messages.put(JSONObject().put("role", "system").put("content", systemPrompt))
        }
        messages.put(JSONObject().put("role", "user").put("content", userContent))
        val bodyJson = JSONObject().put("model", cfg.modelName.trim()).put("stream", true).put("messages", messages)
        val req = Request.Builder().url(url)
            .addHeader("Authorization", "Bearer ${cfg.apiKey.trim()}")
            .post(bodyJson.toString().toRequestBodyJson()).build()
        return executeStream(req, onPartial)
    }

    private fun String.toRequestBodyJson() =
        okhttp3.RequestBody.create("application/json; charset=utf-8".toMediaType(), this)

    private fun serializeSessions(sessions: List<ChatSession>): String {
        val arr = JSONArray()
        sessions.forEach { s ->
            val msgs = JSONArray()
            s.messages.forEach { m ->
                msgs.put(JSONObject().put("id", m.id).put("role", m.role).put("text", m.text)
                    .put("timestamp", m.timestamp)
                    .put("attachmentName", m.attachmentName ?: JSONObject.NULL)
                    .put("attachmentType", m.attachmentType ?: JSONObject.NULL))
            }
            arr.put(JSONObject().put("id", s.id).put("title", s.title).put("isPinned", s.isPinned)
                .put("notebook", s.notebook ?: JSONObject.NULL).put("updatedAt", s.updatedAt).put("messages", msgs))
        }
        return arr.toString()
    }

    private fun parseSessions(raw: String?): List<ChatSession> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val msgsArr = obj.optJSONArray("messages") ?: JSONArray()
                val msgs = (0 until msgsArr.length()).map { j ->
                    val m = msgsArr.getJSONObject(j)
                    ChatMessage(
                        id = m.optString("id", UUID.randomUUID().toString()),
                        role = m.optString("role", "user"),
                        text = m.optString("text", ""),
                        timestamp = m.optLong("timestamp", System.currentTimeMillis()),
                        attachmentName = m.optString("attachmentName").takeUnless { it == "null" || it.isBlank() },
                        attachmentType = m.optString("attachmentType").takeUnless { it == "null" || it.isBlank() },
                    )
                }
                ChatSession(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    title = obj.optString("title", "New chat"),
                    isPinned = obj.optBoolean("isPinned", false),
                    notebook = obj.optString("notebook").takeUnless { it == "null" || it.isBlank() },
                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                    messages = msgs,
                )
            }
        } catch (_: Exception) { emptyList() }
    }

    private fun saveImageBase64(context: Context, messageId: String, base64: String) {
        runCatching {
            val dir = File(context.filesDir, IMAGE_DIR_NAME).apply { mkdirs() }
            File(dir, "$messageId.b64").writeText(base64)
        }
    }

    private fun loadImageBase64(context: Context, messageId: String): String? {
        return runCatching {
            val file = File(File(context.filesDir, IMAGE_DIR_NAME), "$messageId.b64")
            if (file.exists() && file.length() > 0) file.readText() else null
        }.getOrNull()
    }

    private fun deleteImageFile(context: Context, messageId: String) {
        runCatching {
            val file = File(File(context.filesDir, IMAGE_DIR_NAME), "$messageId.b64")
            if (file.exists()) file.delete()
        }
    }

    override fun onCleared() {
        super.onCleared()
        tts?.shutdown()
        offlineEngine?.close()
    }
}

// ---- App root --------------------------------------------------------------

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AeroAppRoot() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AeroAppRoot(vm: AeroViewModel = viewModel()) {
    val context = LocalContext.current
    val state by vm.uiState.collectAsState()
    LaunchedEffect(Unit) { vm.initApp(context) }

    val colors = if (state.isDarkMode) DarkAeroColors else LightAeroColors

    val activeSession = state.sessions.firstOrNull { it.id == state.activeSessionId }
        ?: state.sessions.firstOrNull() ?: ChatSession(title = "New chat")

    var inputText by remember { mutableStateOf("") }
    var editingTargetId by remember { mutableStateOf<String?>(null) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var pendingAttachmentName by remember { mutableStateOf<String?>(null) }
    var pendingAttachmentType by remember { mutableStateOf<String?>(null) }
    var pendingImageBase64 by remember { mutableStateOf<String?>(null) }
    var pendingPdfText by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val inputFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var focusInputRequest by remember { mutableStateOf(0) }

    LaunchedEffect(focusInputRequest) {
        if (focusInputRequest > 0) {
            kotlinx.coroutines.delay(250)
            inputFocus.requestFocus()
            keyboard?.show()
        }
    }

    LaunchedEffect(state.activeSessionId) {
        if (editingTargetId != null) { editingTargetId = null; inputText = "" }
    }

    fun startNewChat() {
        inputText = ""; editingTargetId = null
        pendingAttachmentName = null; pendingAttachmentType = null
        pendingImageBase64 = null; pendingPdfText = null; showAttachMenu = false
        vm.createNewChat(context, state.activeNotebookFilter)
        focusInputRequest++
    }

    val listState = rememberLazyListState()

    LaunchedEffect(activeSession.messages.size, state.streamTick) {
        if (activeSession.messages.isNotEmpty()) {
            listState.animateScrollToItem(activeSession.messages.lastIndex)
        }
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            val base64 = uriToBase64Jpeg(context, it)
            pendingAttachmentName = queryFileName(context, it) ?: "image.jpg"
            pendingAttachmentType = "image"; pendingImageBase64 = base64; pendingPdfText = null
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            val name = queryFileName(context, it) ?: "document.pdf"
            val text = readPdfOrText(context, it)
            pendingAttachmentName = name; pendingAttachmentType = "pdf"
            pendingPdfText = text; pendingImageBase64 = null
            if (text.isBlank()) {
                Toast.makeText(context, "Could not extract text from this file.", Toast.LENGTH_LONG).show()
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok && pendingCameraUri != null) {
            val base64 = uriToBase64Jpeg(context, pendingCameraUri!!)
            pendingAttachmentName = "photo_${System.currentTimeMillis()}.jpg"
            pendingAttachmentType = "camera"; pendingImageBase64 = base64; pendingPdfText = null
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            val uri = createTempImageUri(context); pendingCameraUri = uri; cameraLauncher.launch(uri)
        } else Toast.makeText(context, "Camera permission required", Toast.LENGTH_SHORT).show()
    }

    val modelFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { vm.loadOfflineModel(context, it, queryFileName(context, it) ?: "model.bin") }
    }

    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        vm.setListening(false)
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
            }
        }
    }

    fun launchVoiceInput() {
        vm.setListening(true)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        }
        val launched = runCatching { speechLauncher.launch(intent) }.isSuccess
        if (!launched) {
            vm.setListening(false)
            Toast.makeText(context, "Voice input is not available on this device", Toast.LENGTH_SHORT).show()
        }
    }

    // Voice conversation auto-continue
    val wasSpeaking = remember { mutableStateOf(false) }
    LaunchedEffect(state.isSpeaking) {
        if (wasSpeaking.value && !state.isSpeaking && state.voiceConversationMode
            && !state.isGenerating && !state.isListening && state.ttsEnabled) {
            launchVoiceInput()
        }
        wasSpeaking.value = state.isSpeaking
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    LaunchedEffect(state.showDrawer) {
        if (state.showDrawer) drawerState.open() else drawerState.close()
    }
    LaunchedEffect(drawerState.targetValue) {
        vm.openDrawer(drawerState.targetValue == DrawerValue.Open)
    }

    CompositionLocalProvider(LocalAeroColors provides colors) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = true,
            drawerContent = {
                GeminiStyleDrawer(
                    state = state,
                    onDismiss = { vm.openDrawer(false) },
                    onNewChat = { startNewChat() },
                    onSelectTab = { vm.setDrawerTab(it) },
                    onSearchChange = { vm.setSearchQuery(it) },
                    onSelectNotebook = { vm.setNotebookFilter(it) },
                    onAddNotebook = {
                        if (it.isBlank()) Toast.makeText(context, "Enter a notebook name", Toast.LENGTH_SHORT).show()
                        else vm.addNotebook(context, it)
                    },
                    onSelectSession = { vm.selectSession(context, it) },
                    onTogglePin = { vm.togglePinSession(context, it) },
                    onMoveSessionToNotebook = { sid, nb -> vm.setSessionNotebook(context, sid, nb) },
                    onOpenSettings = { vm.openDrawer(false); vm.openHistorySettings(true) },
                )
            },
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize().background(colors.background)
                    .statusBarsPadding().navigationBarsPadding(),
                containerColor = colors.background,
                topBar = {
                    Column(modifier = Modifier.fillMaxWidth().background(colors.background)
                        .padding(horizontal = 14.dp, vertical = 8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                GlassCircleButton(Icons.Default.Menu, "Menu") { vm.openDrawer(true) }
                                Spacer(Modifier.width(8.dp))
                                GlassPillButton(Icons.Default.Key, "API Key") { vm.openApiSettings(true) }
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        val logoRes = context.resources.getIdentifier("aero_logo", "drawable", context.packageName)
                                        if (logoRes != 0) {
                                            Image(painter = painterResource(id = logoRes),
                                                contentDescription = "AeroLLM Logo",
                                                modifier = Modifier.size(20.dp).clip(CircleShape),
                                                contentScale = ContentScale.Crop)
                                            Spacer(Modifier.width(6.dp))
                                        }
                                        Text("AeroLLM", fontWeight = FontWeight.Bold, fontSize = 17.sp,
                                            color = colors.onBackground, maxLines = 1)
                                    }
                                    Text(
                                        text = if (state.mode == "ONLINE")
                                            "${state.apiConfig.provider.uppercase()} • ${state.apiConfig.modelName}"
                                        else "Offline • ${state.offlineModelName ?: "No model"}",
                                        fontSize = 11.sp, color = colors.onSurfaceVariant,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GlassCircleButton(
                                    icon = if (state.isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = "Toggle theme",
                                ) { vm.toggleDarkMode(context) }
                                GlassCircleButton(
                                    icon = if (state.ttsEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                                    contentDescription = "TTS",
                                    tint = if (state.ttsEnabled) colors.primary else colors.onBackground,
                                ) { vm.toggleTts() }
                                GlassCircleButton(Icons.Default.Settings, "Settings & History") {
                                    vm.openHistorySettings(true)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            ModeChip("Online BYOK", state.mode == "ONLINE") { vm.setMode(context, "ONLINE") }
                            ModeChip("Offline BYOM", state.mode == "OFFLINE") { vm.setMode(context, "OFFLINE") }
                            Spacer(Modifier.weight(1f))
                            GlassCircleButton(Icons.Default.AddComment, "New Chat", tint = colors.primary) { startNewChat() }
                        }
                        // Preset chips
                        Spacer(Modifier.height(8.dp))
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            DEFAULT_PRESETS.forEach { p ->
                                FilterChip(
                                    selected = state.activePresetId == p.id,
                                    onClick = { vm.setPreset(context, p.id) },
                                    label = { Text(p.label, fontSize = 12.sp) },
                                )
                            }
                        }
                        if (state.mode == "OFFLINE") {
                            Spacer(Modifier.height(8.dp))
                            Surface(shape = RoundedCornerShape(22.dp), color = colors.surfaceVariant,
                                border = BorderStroke(1.dp, colors.divider),
                                modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally) {
                                    Surface(shape = RoundedCornerShape(18.dp), color = colors.surface,
                                        shadowElevation = 2.dp,
                                        modifier = Modifier.fillMaxWidth().clickable { modelFilePicker.launch(arrayOf("*/*")) }) {
                                        Text("Select Model File (.task / .bin / .gguf / .tflite)",
                                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp)
                                                .align(Alignment.CenterHorizontally),
                                            fontWeight = FontWeight.Medium, fontSize = 13.sp,
                                            color = colors.onSurface)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(state.offlineModelName?.let { "Loaded: $it" } ?: "No offline model loaded",
                                        fontSize = 12.sp, color = colors.onSurfaceVariant)
                                    Spacer(Modifier.height(2.dp))
                                    Text("Use official MediaPipe .task models (e.g. Gemma 3 1B)",
                                        fontSize = 10.sp, color = colors.onSurfaceVariant)
                                }
                            }
                        }
                        state.errorBanner?.let { err ->
                            Spacer(Modifier.height(6.dp))
                            Surface(color = colors.errorBg, shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()) {
                                Text(err, color = colors.errorText, fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
                            }
                        }
                    }
                },
                bottomBar = {
                    Column(modifier = Modifier.fillMaxWidth().background(colors.background)
                        .imePadding().padding(horizontal = 14.dp, vertical = 10.dp)) {
                        if (editingTargetId != null) {
                            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically) {
                                Text("Editing message...", fontSize = 12.sp, color = colors.primary)
                                Text("Cancel", fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.clickable {
                                        editingTargetId = null; inputText = ""; vm.cancelEditMessage()
                                    })
                            }
                        }
                        if (pendingAttachmentName != null) {
                            Surface(shape = RoundedCornerShape(14.dp), color = colors.pendingChipBg,
                                modifier = Modifier.padding(bottom = 8.dp)) {
                                Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AttachFile, null, modifier = Modifier.size(16.dp),
                                        tint = colors.onSurface)
                                    Spacer(Modifier.width(6.dp))
                                    Text(pendingAttachmentName!!, fontSize = 12.sp, maxLines = 1,
                                        overflow = TextOverflow.Ellipsis, color = colors.onSurface)
                                    Spacer(Modifier.width(8.dp))
                                    Icon(Icons.Default.Close, "Remove",
                                        modifier = Modifier.size(16.dp).clickable {
                                            pendingAttachmentName = null; pendingAttachmentType = null
                                            pendingImageBase64 = null; pendingPdfText = null
                                        }, tint = colors.onSurface)
                                }
                            }
                        }
                        AnimatedVisibility(visible = showAttachMenu) {
                            Surface(shape = RoundedCornerShape(18.dp), color = colors.attachMenuBg,
                                shadowElevation = 6.dp, border = BorderStroke(1.dp, colors.divider),
                                modifier = Modifier.padding(bottom = 8.dp)) {
                                Column(modifier = Modifier.padding(6.dp)) {
                                    AttachmentMenuRow(Icons.Default.PhotoCamera, "Take Photo (Camera)") {
                                        showAttachMenu = false
                                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                            val uri = createTempImageUri(context); pendingCameraUri = uri; cameraLauncher.launch(uri)
                                        } else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                    AttachmentMenuRow(Icons.Default.PhotoLibrary, "Image / Vision") {
                                        showAttachMenu = false; imagePicker.launch("image/*")
                                    }
                                    AttachmentMenuRow(Icons.Default.PictureAsPdf, "PDF Document") {
                                        showAttachMenu = false; pdfPicker.launch(arrayOf("application/pdf", "text/plain"))
                                    }
                                }
                            }
                        }
                        GlassInputPillBar(
                            value = inputText,
                            onValueChange = { inputText = it },
                            isGenerating = state.isGenerating,
                            focusRequester = inputFocus,
                            onPlusClick = { showAttachMenu = !showAttachMenu },
                            onMicClick = { launchVoiceInput() },
                            onSendOrVoiceClick = {
                                if (inputText.isNotBlank() || pendingAttachmentName != null) {
                                    val targetEdit = editingTargetId
                                    vm.sendPrompt(
                                        context = context, promptText = inputText,
                                        attachmentName = pendingAttachmentName, attachmentType = pendingAttachmentType,
                                        imageBase64 = pendingImageBase64, pdfContext = pendingPdfText,
                                        replaceFromMessageId = targetEdit,
                                    )
                                    inputText = ""; editingTargetId = null
                                    pendingAttachmentName = null; pendingAttachmentType = null
                                    pendingImageBase64 = null; pendingPdfText = null
                                    showAttachMenu = false
                                } else vm.toggleTts()
                            },
                        )
                    }
                },
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    if (activeSession.messages.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                            contentAlignment = Alignment.Center) {
                            ChatGptVoiceOrb(
                                isActive = state.isListening || state.isSpeaking || state.isGenerating,
                                isListening = state.isListening,
                                isSpeaking = state.isSpeaking,
                                onClick = { launchVoiceInput() },
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(activeSession.messages, key = { it.id }) { msg ->
                                ChatBubbleWithMenu(
                                    message = msg,
                                    isLastAssistant = msg.id == activeSession.messages.lastOrNull()?.id && msg.role == "assistant",
                                    onEditUserPrompt = {
                                        editingTargetId = msg.id; inputText = msg.text; vm.startEditMessage(msg.id)
                                    },
                                    onShare = { text ->
                                        val si = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text)
                                        }
                                        context.startActivity(Intent.createChooser(si, "Share"))
                                    },
                                    onCopy = { text ->
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("AeroLLM", text))
                                        Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                                    },
                                    onRegenerate = { vm.regenerateLastResponse(context) },
                                    onCopyFullChat = {
                                        val full = activeSession.messages.joinToString("\n\n") { m ->
                                            val who = if (m.role == "user") "You" else "AeroLLM"
                                            "$who: ${m.text}"
                                        }
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("AeroLLM chat", full))
                                        Toast.makeText(context, "Full chat copied", Toast.LENGTH_SHORT).show()
                                    },
                                    onShareFullChat = {
                                        val full = activeSession.messages.joinToString("\n\n") { m ->
                                            val who = if (m.role == "user") "You" else "AeroLLM"
                                            "$who: ${m.text}"
                                        }
                                        val si = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"; putExtra(Intent.EXTRA_TEXT, full)
                                        }
                                        context.startActivity(Intent.createChooser(si, "Share chat"))
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.showApiSettingsDialog) {
        UnchangedApiSettingsDialog(
            initial = state.apiConfig,
            onDismiss = { vm.openApiSettings(false) },
            onSave = { vm.saveApiConfig(context, it) },
        )
    }

    if (state.showHistorySettingsSheet) {
        ModalBottomSheet(onDismissRequest = { vm.openHistorySettings(false) },
            containerColor = colors.background) {
            HistoryAndSettingsSheet(
                state = state,
                onSelectSession = { vm.selectSession(context, it) },
                onTogglePin = { vm.togglePinSession(context, it) },
                onDeleteSession = { vm.deleteSession(context, it) },
                onClearAll = { vm.clearAllHistory(context) },
                onOpenApiSettings = { vm.openHistorySettings(false); vm.openApiSettings(true) },
                onSetTtsLanguage = { vm.setTtsLanguage(context, it) },
                onToggleVoiceConversation = { vm.toggleVoiceConversation(context) },
            )
        }
    }
}

// ---- Orb -------------------------------------------------------------------

@Composable
fun ChatGptVoiceOrb(isActive: Boolean, isListening: Boolean, isSpeaking: Boolean, onClick: () -> Unit) {
    val colors = LocalAeroColors.current
    val transition = rememberInfiniteTransition(label = "orb_anim")
    val pulse by transition.animateFloat(
        0.94f, 1.06f,
        infiniteRepeatable(tween(if (isActive) 900 else 2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "orb_pulse",
    )
    val swirl by transition.animateFloat(
        0f, 360f,
        infiniteRepeatable(tween(if (isActive) 3200 else 9000, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "orb_swirl",
    )
    val ringPulse by transition.animateFloat(
        1f, 1.32f,
        infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "orb_ring",
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)) {
        Box(modifier = Modifier.size(210.dp).padding(12.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width; val h = size.height
                val center = Offset(w / 2f, h / 2f)
                val baseRadius = w * 0.42f * pulse
                drawCircle(brush = Brush.radialGradient(
                    colors = listOf(Color(0x552563EB), Color(0x221D6BFF), Color.Transparent),
                    center = center, radius = baseRadius * 1.45f),
                    radius = baseRadius * 1.45f, center = center)
                if (isActive) drawCircle(color = Color(0x441D6BFF), radius = baseRadius * ringPulse,
                    center = center, style = Stroke(width = 3.dp.toPx()))
                drawCircle(brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF60A5FA), Color(0xFF1D6BFF), Color(0xFF1E40AF)),
                    center = Offset(center.x - baseRadius * 0.25f, center.y - baseRadius * 0.3f),
                    radius = baseRadius * 1.5f),
                    radius = baseRadius, center = center)
                rotate(degrees = swirl, pivot = center) {
                    drawCircle(Color(0x55FFFFFF), baseRadius * 0.55f,
                        Offset(center.x + cos(0.6f) * baseRadius * 0.35f, center.y + sin(0.6f) * baseRadius * 0.18f))
                    drawCircle(Color(0x44DBEAFE), baseRadius * 0.48f,
                        Offset(center.x - cos(0.4f) * baseRadius * 0.42f, center.y + sin(0.4f) * baseRadius * 0.25f))
                    drawCircle(Color(0x66E0F2FE), baseRadius * 0.36f,
                        Offset(center.x + cos(PI * 0.9).toFloat() * baseRadius * 0.38f,
                            center.y - sin(PI * 0.4).toFloat() * baseRadius * 0.22f))
                    drawCircle(Color(0x88FFFFFF), baseRadius * 0.22f,
                        Offset(center.x + baseRadius * 0.34f, center.y - baseRadius * 0.32f))
                }
                drawCircle(Color(0x66FFFFFF), baseRadius, center,
                    style = Stroke(width = 2.dp.toPx()))
            }
            Text("Hello", fontSize = 42.sp, fontWeight = FontWeight.Bold, color = Color.White,
                letterSpacing = 1.sp,
                style = TextStyle(shadow = Shadow(Color(0x55000000), Offset(0f, 4f), 12f)))
        }
        Spacer(Modifier.height(14.dp))
        val statusText = when {
            isListening -> "Listening..."
            isSpeaking -> "Speaking..."
            else -> "How can I help you today?"
        }
        Text(statusText, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = colors.onBackground)
        Spacer(Modifier.height(6.dp))
        Text("Tap the orb or mic to speak, or type below",
            fontSize = 12.sp, color = colors.onSurfaceVariant)
    }
}

// ---- Input bar -------------------------------------------------------------

@Composable
fun GlassInputPillBar(
    value: String, onValueChange: (String) -> Unit, isGenerating: Boolean,
    focusRequester: FocusRequester, onPlusClick: () -> Unit, onMicClick: () -> Unit,
    onSendOrVoiceClick: () -> Unit,
) {
    val colors = LocalAeroColors.current
    Surface(shape = RoundedCornerShape(36.dp),
        color = colors.inputBg.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, colors.surface.copy(alpha = 0.9f)),
        shadowElevation = 8.dp, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically) {
            GlossyBubbleButton(44.dp,
                Brush.verticalGradient(listOf(Color.White, Color(0xFFE2E8F0))),
                Icons.Default.Add, Color(0xFF1E293B), onPlusClick)
            TextField(
                value = value, onValueChange = onValueChange,
                placeholder = { Text("Ask AeroLLM", color = colors.onSurfaceVariant, fontSize = 15.sp) },
                modifier = Modifier.weight(1f).padding(horizontal = 4.dp).focusRequester(focusRequester),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    cursorColor = colors.primary,
                    focusedTextColor = colors.onSurface,
                    unfocusedTextColor = colors.onSurface,
                ),
                singleLine = false, maxLines = 4,
            )
            GlossyBubbleButton(42.dp,
                Brush.verticalGradient(listOf(Color.White, Color(0xFFE2E8F0))),
                Icons.Default.Mic, Color(0xFF1E293B), onMicClick)
            Spacer(Modifier.width(6.dp))
            val showSend = value.isNotBlank() && !isGenerating
            GlossyBubbleButton(46.dp,
                Brush.verticalGradient(listOf(Color(0xFF4F93FF), Color(0xFF0055FF))),
                if (showSend) Icons.AutoMirrored.Filled.Send else Icons.Default.GraphicEq,
                Color.White, onSendOrVoiceClick)
        }
    }
}

// ---- Buttons ---------------------------------------------------------------

@Composable
fun GlossyBubbleButton(
    size: androidx.compose.ui.unit.Dp, brush: Brush,
    icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, onClick: () -> Unit,
) {
    Box(modifier = Modifier.size(size).shadow(4.dp, CircleShape).clip(CircleShape)
        .background(brush).clickable(onClick = onClick),
        contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun GlassCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector, contentDescription: String,
    tint: Color = LocalAeroColors.current.onBackground, onClick: () -> Unit,
) {
    val colors = LocalAeroColors.current
    Surface(shape = CircleShape, color = colors.surfaceVariant, shadowElevation = 3.dp,
        modifier = Modifier.size(40.dp).clickable(onClick = onClick)) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
fun GlassPillButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit,
) {
    val colors = LocalAeroColors.current
    Surface(shape = RoundedCornerShape(24.dp), color = colors.surfaceVariant, shadowElevation = 3.dp,
        modifier = Modifier.clickable(onClick = onClick)) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.onBackground)
            Spacer(Modifier.width(6.dp))
            Text(label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.onBackground)
        }
    }
}

@Composable
fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalAeroColors.current
    Surface(shape = RoundedCornerShape(24.dp),
        color = if (selected) colors.primary else colors.chipBg,
        shadowElevation = if (selected) 4.dp else 1.dp,
        modifier = Modifier.clickable(onClick = onClick)) {
        Text(label, color = if (selected) Color.White else colors.onBackground,
            fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp))
    }
}

@Composable
fun AttachmentMenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit,
) {
    val colors = LocalAeroColors.current
    Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, fontSize = 14.sp, color = colors.onSurface)
    }
}

// ---- Markdown rendering ----------------------------------------------------

fun parseSimpleMarkdown(text: String): AnnotatedString {
    return buildAnnotatedString {
        var i = 0
        while (i < text.length) {
            // Bold **...**
            if (text.startsWith("**", i)) {
                val end = text.indexOf("**", i + 2)
                if (end > 0) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                    append(text.substring(i + 2, end))
                    pop()
                    i = end + 2
                    continue
                }
            }
            // Inline code `...`
            if (text[i] == '`') {
                val end = text.indexOf('`', i + 1)
                if (end > 0) {
                    pushStyle(SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = Color(0x222D6BFF),
                    ))
                    append(text.substring(i + 1, end))
                    pop()
                    i = end + 1
                    continue
                }
            }
            // Italic *...*
            if (text[i] == '*' && (i == 0 || text[i - 1] != '*')) {
                val end = text.indexOf('*', i + 1)
                if (end > i + 1 && (end + 1 >= text.length || text[end + 1] != '*')) {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(text.substring(i + 1, end))
                    pop()
                    i = end + 1
                    continue
                }
            }
            append(text[i])
            i++
        }
    }
}

// ---- Chat bubble -----------------------------------------------------------

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun ChatBubbleWithMenu(
    message: ChatMessage,
    isLastAssistant: Boolean,
    onEditUserPrompt: () -> Unit,
    onShare: (String) -> Unit,
    onCopy: (String) -> Unit,
    onRegenerate: () -> Unit,
    onCopyFullChat: () -> Unit,
    onShareFullChat: () -> Unit,
) {
    val colors = LocalAeroColors.current
    var showMenu by remember { mutableStateOf(false) }
    var selectMode by remember { mutableStateOf(false) }
    val isUser = message.role == "user"
    val timeLabel = remember(message.timestamp) {
        val pattern = if (DateUtils.isToday(message.timestamp)) "'Today', hh:mm a" else "dd MMM, hh:mm a"
        SimpleDateFormat(pattern, Locale.US).format(Date(message.timestamp))
    }

    Box(modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart) {
        Column(horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
            Surface(shape = RoundedCornerShape(20.dp),
                color = if (isUser) colors.userBubble else colors.assistantBubble,
                modifier = Modifier.widthIn(max = 310.dp).combinedClickable(
                    onClick = { if (selectMode) selectMode = false },
                    onLongClick = { showMenu = true },
                )) {
                Column(modifier = Modifier.padding(12.dp)) {
                    if (message.attachmentName != null) {
                        Text("[${message.attachmentType ?: "file"}] ${message.attachmentName}",
                            fontSize = 11.sp, color = colors.primary,
                            modifier = Modifier.padding(bottom = 4.dp))
                    }
                    if (!message.imageBase64.isNullOrBlank()) {
                        val bmp = remember(message.imageBase64) {
                            runCatching {
                                val bytes = Base64.decode(message.imageBase64, Base64.DEFAULT)
                                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                            }.getOrNull()
                        }
                        if (bmp != null) {
                            Text("Image attached", fontSize = 11.sp, color = colors.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 4.dp))
                        }
                    }
                    if (selectMode) {
                        SelectionContainer {
                            Text(parseSimpleMarkdown(message.text), fontSize = 14.sp, color = colors.onSurface)
                        }
                    } else {
                        Text(parseSimpleMarkdown(message.text), fontSize = 14.sp, color = colors.onSurface)
                    }
                }
            }
            if (isLastAssistant && !message.text.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(shape = RoundedCornerShape(10.dp), color = colors.surfaceVariant,
                        modifier = Modifier.clickable { onRegenerate() }) {
                        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Refresh, null,
                                modifier = Modifier.size(14.dp), tint = colors.primary)
                            Spacer(Modifier.width(4.dp))
                            Text("Regenerate", fontSize = 11.sp, color = colors.primary)
                        }
                    }
                }
            }
            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false },
                containerColor = colors.surface) {
                Text(timeLabel, fontSize = 11.sp, color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
                DropdownMenuItem(text = { Text("Copy", color = colors.onSurface) },
                    leadingIcon = { Icon(Icons.Default.ContentCopy, null, tint = colors.onSurface) },
                    onClick = { showMenu = false; onCopy(message.text) })
                DropdownMenuItem(text = { Text("Select text", color = colors.onSurface) },
                    leadingIcon = { Icon(Icons.Default.TextFields, null, tint = colors.onSurface) },
                    onClick = { showMenu = false; selectMode = true })
                if (isUser) {
                    DropdownMenuItem(text = { Text("Edit message", color = colors.onSurface) },
                        leadingIcon = { Icon(Icons.Default.Edit, null, tint = colors.onSurface) },
                        onClick = { showMenu = false; onEditUserPrompt() })
                }
                DropdownMenuItem(text = { Text("Share prompt", color = colors.onSurface) },
                    leadingIcon = { Icon(Icons.Default.Share, null, tint = colors.onSurface) },
                    onClick = { showMenu = false; onShare(message.text) })
                DropdownMenuItem(text = { Text("Copy full chat", color = colors.onSurface) },
                    leadingIcon = { Icon(Icons.Default.FileCopy, null, tint = colors.onSurface) },
                    onClick = { showMenu = false; onCopyFullChat() })
                DropdownMenuItem(text = { Text("Share full chat", color = colors.onSurface) },
                    leadingIcon = { Icon(Icons.Default.IosShare, null, tint = colors.onSurface) },
                    onClick = { showMenu = false; onShareFullChat() })
            }
        }
    }
}

// ---- Drawer ----------------------------------------------------------------

@Composable
fun GeminiStyleDrawer(
    state: AeroUiState,
    onDismiss: () -> Unit,
    onNewChat: () -> Unit,
    onSelectTab: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectNotebook: (String?) -> Unit,
    onAddNotebook: (String) -> Unit,
    onSelectSession: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onMoveSessionToNotebook: (String, String?) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colors = LocalAeroColors.current
    var newNotebookText by remember { mutableStateOf("") }
    val filteredSessions = state.sessions.filter { s ->
        val matchQuery = state.searchQuery.isBlank() ||
            s.title.contains(state.searchQuery, ignoreCase = true) ||
            s.messages.any { it.text.contains(state.searchQuery, ignoreCase = true) }
        val matchNb = state.activeNotebookFilter == null || s.notebook == state.activeNotebookFilter
        matchQuery && matchNb
    }.sortedWith(compareByDescending<ChatSession> { it.isPinned }.thenByDescending { it.updatedAt })

    ModalDrawerSheet(drawerContainerColor = colors.background, modifier = Modifier.width(310.dp)) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text("AeroLLM", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = colors.onBackground)
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, null, tint = colors.onBackground) }
            }
            DrawerItem(Icons.Default.AddComment, "New chat") { onNewChat() }
            OutlinedTextField(
                value = state.searchQuery, onValueChange = onSearchChange,
                placeholder = { Text("Search chats", fontSize = 13.sp, color = colors.onSurfaceVariant) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = colors.onSurfaceVariant) },
                singleLine = true, shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = colors.onSurface, unfocusedTextColor = colors.onSurface,
                    focusedBorderColor = colors.primary, unfocusedBorderColor = colors.divider,
                ),
            )
            DrawerItem(Icons.Default.PhotoLibrary, "Images") { onSelectTab("Images") }
            DrawerItem(Icons.Default.CollectionsBookmark, "Library") { onSelectTab("Library") }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = colors.divider)
            Text("Notebooks", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.onSurfaceVariant)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(selected = state.activeNotebookFilter == null,
                    onClick = { onSelectNotebook(null) }, label = { Text("All") })
                state.notebooks.forEach { nb ->
                    FilterChip(selected = state.activeNotebookFilter == nb,
                        onClick = { onSelectNotebook(nb) }, label = { Text(nb) })
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newNotebookText, onValueChange = { newNotebookText = it },
                    placeholder = { Text("New notebook", fontSize = 12.sp, color = colors.onSurfaceVariant) },
                    singleLine = true, modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = colors.onSurface, unfocusedTextColor = colors.onSurface,
                        focusedBorderColor = colors.primary, unfocusedBorderColor = colors.divider,
                    ),
                )
                IconButton(onClick = {
                    if (newNotebookText.isNotBlank()) { onAddNotebook(newNotebookText); newNotebookText = "" }
                    else onAddNotebook("")
                }) { Icon(Icons.Default.Add, "Add notebook", tint = colors.onBackground) }
            }
            Spacer(Modifier.height(8.dp))
            Text("Recent", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.onSurfaceVariant)
            if (filteredSessions.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 16.dp),
                    contentAlignment = Alignment.TopStart) {
                    Text(
                        text = if (state.activeNotebookFilter == null) "No chats yet."
                        else "No chats in \"${state.activeNotebookFilter}\" yet.\nTap New chat or move a chat here.",
                        fontSize = 12.sp, color = colors.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(filteredSessions, key = { it.id }) { session ->
                        var showNbMenu by remember(session.id) { mutableStateOf(false) }
                        val isSelected = session.id == state.activeSessionId
                        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) colors.userBubble else Color.Transparent)
                            .clickable { onSelectSession(session.id) }
                            .padding(horizontal = 10.dp, vertical = 8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(session.title, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = colors.onBackground, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onTogglePin(session.id) },
                                    modifier = Modifier.size(28.dp)) {
                                    Icon(
                                        imageVector = if (session.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                        contentDescription = "Pin chat",
                                        tint = if (session.isPinned) colors.primary else colors.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Box {
                                Text(session.notebook ?: "No notebook", fontSize = 11.sp,
                                    color = colors.primary,
                                    modifier = Modifier.clip(RoundedCornerShape(6.dp))
                                        .clickable { showNbMenu = true }
                                        .padding(horizontal = 4.dp, vertical = 2.dp))
                                DropdownMenu(expanded = showNbMenu,
                                    onDismissRequest = { showNbMenu = false },
                                    containerColor = colors.surface) {
                                    DropdownMenuItem(text = { Text("Unassigned", color = colors.onSurface) },
                                        onClick = { showNbMenu = false; onMoveSessionToNotebook(session.id, null) })
                                    state.notebooks.forEach { nb ->
                                        DropdownMenuItem(text = { Text(nb, color = colors.onSurface) },
                                            onClick = { showNbMenu = false; onMoveSessionToNotebook(session.id, nb) })
                                    }
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = colors.divider)
            Row(modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenSettings).padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text("History & Settings", fontWeight = FontWeight.Medium, color = colors.onBackground)
                Icon(Icons.Default.Settings, contentDescription = null, tint = colors.onBackground)
            }
        }
    }
}

@Composable
private fun DrawerItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit,
) {
    val colors = LocalAeroColors.current
    Row(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
        .clickable(onClick = onClick).padding(vertical = 10.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = colors.onBackground)
        Spacer(Modifier.width(12.dp))
        Text(label, fontSize = 14.sp, color = colors.onBackground)
    }
}

// ---- Settings sheet --------------------------------------------------------

@Composable
fun HistoryAndSettingsSheet(
    state: AeroUiState,
    onSelectSession: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onClearAll: () -> Unit,
    onOpenApiSettings: () -> Unit,
    onSetTtsLanguage: (String) -> Unit,
    onToggleVoiceConversation: () -> Unit,
) {
    val colors = LocalAeroColors.current
    val totalMessages = state.sessions.sumOf { it.messages.size }
    val totalChats = state.sessions.size

    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically) {
            Text("Settings & History", fontWeight = FontWeight.Bold, fontSize = 18.sp,
                color = colors.onBackground)
            TextButton(onClick = onOpenApiSettings) { Text("API Settings") }
        }

        // Statistics card
        Surface(shape = RoundedCornerShape(12.dp), color = colors.surfaceVariant,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Row(modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$totalChats", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = colors.primary)
                    Text("Chats", fontSize = 11.sp, color = colors.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$totalMessages", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = colors.primary)
                    Text("Messages", fontSize = 11.sp, color = colors.onSurfaceVariant)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${state.notebooks.size}", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = colors.primary)
                    Text("Notebooks", fontSize = 11.sp, color = colors.onSurfaceVariant)
                }
            }
        }

        // TTS language
        Text("TTS Language", fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
            color = colors.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("en-US" to "English", "bn-BD" to "Bangla", "hi-IN" to "Hindi").forEach { (tag, label) ->
                FilterChip(
                    selected = state.ttsLanguage == tag,
                    onClick = { onSetTtsLanguage(tag) },
                    label = { Text(label, fontSize = 12.sp) },
                )
            }
        }

        // Voice conversation toggle
        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Voice Conversation", fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                    color = colors.onBackground)
                Text("Auto-start mic after TTS ends", fontSize = 11.sp, color = colors.onSurfaceVariant)
            }
            Switch(checked = state.voiceConversationMode, onCheckedChange = { onToggleVoiceConversation() })
        }

        Spacer(Modifier.height(4.dp))
        LazyColumn(modifier = Modifier.heightIn(max = 280.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.sessions, key = { it.id }) { s ->
                Surface(shape = RoundedCornerShape(12.dp), color = colors.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.clickable { onSelectSession(s.id) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.title, fontWeight = FontWeight.SemiBold, maxLines = 1,
                                overflow = TextOverflow.Ellipsis, color = colors.onSurface)
                            val nbLabel = s.notebook?.let { " • $it" } ?: ""
                            Text("${s.messages.size} messages$nbLabel", fontSize = 11.sp,
                                color = colors.onSurfaceVariant)
                        }
                        IconButton(onClick = { onTogglePin(s.id) }) {
                            Icon(if (s.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                contentDescription = "Pin",
                                tint = if (s.isPinned) colors.primary else colors.onSurfaceVariant)
                        }
                        IconButton(onClick = { onDeleteSession(s.id) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = colors.danger)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = onClearAll, modifier = Modifier.fillMaxWidth()) {
            Text("Clear All History", color = colors.danger)
        }
        Spacer(Modifier.height(18.dp))
    }
}

// ---- API settings dialog ---------------------------------------------------

@Composable
fun UnchangedApiSettingsDialog(initial: ApiConfig, onDismiss: () -> Unit, onSave: (ApiConfig) -> Unit) {
    val colors = LocalAeroColors.current
    var provider by remember { mutableStateOf(initial.provider) }
    var apiKey by remember { mutableStateOf(initial.apiKey) }
    var modelName by remember { mutableStateOf(initial.modelName) }
    var baseUrl by remember { mutableStateOf(initial.baseUrl) }
    var showKey by remember { mutableStateOf(false) }
    val providers = listOf("Gemini", "Groq", "Openrouter", "Custom")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("API Settings", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = colors.onSurface) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    providers.forEach { p ->
                        FilterChip(
                            selected = provider.equals(p, ignoreCase = true),
                            onClick = {
                                provider = p
                                when (p) {
                                    "Gemini" -> { modelName = DEFAULT_GEMINI_MODEL; baseUrl = "https://generativelanguage.googleapis.com" }
                                    "Groq" -> { modelName = "openai/gpt-oss-20b"; baseUrl = "https://api.groq.com/openai/v1" }
                                    "Openrouter" -> { modelName = "openrouter/auto"; baseUrl = "https://openrouter.ai/api/v1" }
                                }
                            },
                            label = { Text(p, maxLines = 1) },
                        )
                    }
                }
                OutlinedTextField(
                    value = apiKey, onValueChange = { apiKey = it },
                    label = { Text("API Key") },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = { TextButton(onClick = { showKey = !showKey }) { Text(if (showKey) "Hide" else "Show") } },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(value = modelName, onValueChange = { modelName = it },
                    label = { Text("Model Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = baseUrl, onValueChange = { baseUrl = it },
                    label = { Text("Base URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(ApiConfig(
                    provider = provider,
                    apiKey = apiKey.trim(),
                    modelName = modelName.trim().ifBlank { DEFAULT_GEMINI_MODEL },
                    baseUrl = baseUrl.trim().ifBlank { "https://generativelanguage.googleapis.com" },
                ))
            }, colors = ButtonDefaults.buttonColors(containerColor = colors.primary)) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

// ---- Helpers ---------------------------------------------------------------

private fun queryFileName(context: Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
    }.getOrNull()
}

private fun uriToBase64Jpeg(context: Context, uri: Uri): String? {
    return runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1600) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return@runCatching null
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 78, out)
        Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }.getOrNull()
}

private fun readPdfOrText(context: Context, uri: Uri): String {
    return runCatching {
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching ""
        val isPdf = bytes.size >= 4 && bytes[0] == '%'.code.toByte() &&
            bytes[1] == 'P'.code.toByte() && bytes[2] == 'D'.code.toByte() && bytes[3] == 'F'.code.toByte()
        if (isPdf) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                val pdfText = extractPdfTextApi35(context, uri)
                if (pdfText.isNotBlank()) return@runCatching pdfText.take(12000)
            }
            return@runCatching extractPdfTextFallback(bytes).take(12000)
        }
        val head = bytes.take(1024)
        val looksBinary = head.any { b -> val c = b.toInt(); c == 0 || (c in 1..8) }
        if (looksBinary) "" else String(bytes, Charsets.UTF_8).take(8000)
    }.getOrDefault("")
}

@RequiresApi(Build.VERSION_CODES.VANILLA_ICE_CREAM)
private fun extractPdfTextApi35(context: Context, uri: Uri): String {
    return runCatching {
        val pfd: ParcelFileDescriptor = context.contentResolver.openFileDescriptor(uri, "r")
            ?: return@runCatching ""
        pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
                val sb = StringBuilder()
                val pageCount = minOf(renderer.pageCount, 20)
                for (i in 0 until pageCount) {
                    renderer.openPage(i).use { page ->
                        val text = page.textContents?.joinToString("\n").orEmpty()
                        if (text.isNotBlank()) sb.append(text).append("\n\n")
                    }
                }
                sb.toString().trim()
            }
        }
    }.getOrDefault("")
}

private fun extractPdfTextFallback(bytes: ByteArray): String {
    return runCatching {
        val sb = StringBuilder()
        val raw = String(bytes, Charsets.ISO_8859_1)
        val regex = Regex("""\(([^()\\]{2,})\)""")
        regex.findAll(raw).forEach { match ->
            val piece = match.groupValues[1].replace("\\(", "(").replace("\\)", ")").replace("\\\\", "\\")
            if (piece.any { it.isLetterOrDigit() }) sb.append(piece).append(" ")
            if (sb.length > 6000) return@runCatching sb.toString()
        }
        sb.toString().trim()
    }.getOrDefault("")
}

private fun createTempImageUri(context: Context): Uri {
    val dir = File(context.cacheDir, "images").apply { mkdirs() }
    val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
