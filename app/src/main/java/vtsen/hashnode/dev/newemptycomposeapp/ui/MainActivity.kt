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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
import java.security.KeyStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val DEFAULT_GEMINI_MODEL = "gemini-2.5-flash"
private const val IMAGE_DIR_NAME = "chat_images"
private const val MAX_IMAGES = 5
private const val APP_DISPLAY_NAME = "Ayqoryn"

// ---- Book Reading Theme Colors ---------------------------------------------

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
    val highlightBg: Color,
)

// Warm Paper - Light Book Mode
val LightAeroColors = AeroColors(
    isDark = false,
    background = Color(0xFFF8F5EE),
    surface = Color(0xFFFDFBF6),
    surfaceVariant = Color(0xFFEFE8D8),
    onBackground = Color(0xFF2C2C2C),
    onSurface = Color(0xFF2C2C2C),
    onSurfaceVariant = Color(0xFF6B6259),
    primary = Color(0xFF3B6EA5),
    userBubble = Color(0xFFEFE8D8),
    assistantBubble = Color(0xFFF2EBDD),
    inputBg = Color(0xFFF0E8D8),
    chipBg = Color(0xFFEFE8D8),
    divider = Color(0xFFD9CFBA),
    danger = Color(0xFFB91C1C),
    errorBg = Color(0xFFFEE2E2),
    errorText = Color(0xFF991B1B),
    attachMenuBg = Color(0xFFFDFBF6),
    pendingChipBg = Color(0xFFEFE8D8),
    highlightBg = Color(0x66FFD54F),
)

// Warm Brown-Black - Dark Book Mode
val DarkAeroColors = AeroColors(
    isDark = true,
    background = Color(0xFF1A1612),
    surface = Color(0xFF24201B),
    surfaceVariant = Color(0xFF332D26),
    onBackground = Color(0xFFE8DFCF),
    onSurface = Color(0xFFE8DFCF),
    onSurfaceVariant = Color(0xFFA89B87),
    primary = Color(0xFFC9A87C),
    userBubble = Color(0xFF3A3228),
    assistantBubble = Color(0xFF2A251F),
    inputBg = Color(0xFF24201B),
    chipBg = Color(0xFF332D26),
    divider = Color(0xFF4A4034),
    danger = Color(0xFFF87171),
    errorBg = Color(0xFF450A0A),
    errorText = Color(0xFFFCA5A5),
    attachMenuBg = Color(0xFF24201B),
    pendingChipBg = Color(0xFF332D26),
    highlightBg = Color(0x66C9A87C),
)

val LocalAeroColors = compositionLocalOf { LightAeroColors }

// ---- Simple Keystore Encryption (No external dependency) -------------------

object ApiKeyCrypto {
    private const val ALIAS = "aero_llm_api_key_alias"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey

        val keyGen = KeyGenerator.getInstance("AES", "AndroidKeyStore")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val spec = android.security.keystore.KeyGenParameterSpec.Builder(
                ALIAS,
                android.security.keystore.KeyProperties.PURPOSE_ENCRYPT or
                    android.security.keystore.KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(android.security.keystore.KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(android.security.keystore.KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGen.init(spec)
        }
        return keyGen.generateKey()
    }

    fun encrypt(plain: String): String? {
        if (plain.isBlank()) return ""
        return runCatching {
            val key = getOrCreateKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            val combined = ByteArray(1 + iv.size + encrypted.size)
            combined[0] = iv.size.toByte()
            System.arraycopy(iv, 0, combined, 1, iv.size)
            System.arraycopy(encrypted, 0, combined, 1 + iv.size, encrypted.size)
            Base64.encodeToString(combined, Base64.NO_WRAP)
        }.getOrNull()
    }

    fun decrypt(encoded: String): String? {
        if (encoded.isBlank()) return ""
        return runCatching {
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.isEmpty()) return@runCatching ""
            val ivLen = combined[0].toInt()
            if (ivLen <= 0 || 1 + ivLen > combined.size) return@runCatching null
            val iv = combined.copyOfRange(1, 1 + ivLen)
            val encrypted = combined.copyOfRange(1 + ivLen, combined.size)
            val key = getOrCreateKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            val spec = GCMParameterSpec(128, iv)
            cipher.init(Cipher.DECRYPT_MODE, key, spec)
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        }.getOrNull()
    }
}

// ---- Data models -----------------------------------------------------------

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: String, // "user" | "assistant"
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val attachmentName: String? = null,
    val attachmentType: String? = null, // "image" | "pdf" | "camera" | "images"
    val imageBase64: String? = null, // legacy single image
    val imageBase64List: List<String> = emptyList(),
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
    val isDownloadingModel: Boolean = false,
    val downloadProgress: Int = 0,
    val sessions: List<ChatSession> = emptyList(),
    val activeSessionId: String = "",
    val isGenerating: Boolean = false,
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val speakingMessageId: String? = null,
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
    val showDownloadModelDialog: Boolean = false,
    val showDrawer: Boolean = false,
    val selectedDrawerTab: String = "Chats", // "Chats" | "Images" | "Library"
    val editingMessageId: String? = null,
    val errorBanner: String? = null,
    val streamTick: Int = 0,
    // ---- Hybrid Translator state ----
    val translationTargetLang: String = "bn", // "bn" | "en" | "hi"
    val autoTranslateAssistant: Boolean = false,
    val translatedTexts: Map<String, String> = emptyMap(), // messageId -> translated text
    val translatingIds: Set<String> = emptySet(), // messageIds currently translating
    val translationError: String? = null,
)

// ---- Hybrid Translator helper (ONLINE -> API, OFFLINE -> ML Kit) ----------

object TranslationHelper {
    // ML Kit language code mapping
    fun mlKitCode(langTag: String): String = when (langTag.lowercase(Locale.ROOT)) {
        "bn", "bn-bd" -> TranslateLanguage.BENGALI
        "hi", "hi-in" -> TranslateLanguage.HINDI
        "en", "en-us" -> TranslateLanguage.ENGLISH
        "ur" -> TranslateLanguage.URDU
        "ar" -> TranslateLanguage.ARABIC
        "fr" -> TranslateLanguage.FRENCH
        "es" -> TranslateLanguage.SPANISH
        "de" -> TranslateLanguage.GERMAN
        "zh" -> TranslateLanguage.CHINESE
        "ja" -> TranslateLanguage.JAPANESE
        else -> TranslateLanguage.ENGLISH
    }

    fun languageLabel(langTag: String): String = when (langTag.lowercase(Locale.ROOT)) {
        "bn", "bn-bd" -> "Bangla"
        "hi", "hi-in" -> "Hindi"
        "en", "en-us" -> "English"
        "ur" -> "Urdu"
        "ar" -> "Arabic"
        "fr" -> "French"
        "es" -> "Spanish"
        "de" -> "German"
        "zh" -> "Chinese"
        "ja" -> "Japanese"
        else -> "English"
    }

    // Offline ML Kit translator (model download handled internally by ML Kit)
    suspend fun translateOffline(text: String, targetLang: String): String {
        val clean = text.trim()
        if (clean.isEmpty()) return ""
        val target = mlKitCode(targetLang)
        return suspendCancellableCoroutine { cont ->
            val options = TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.ENGLISH)
                .setTargetLanguage(target)
                .build()
            val translator: Translator = Translation.getClient(options)
            translator.downloadModelIfNeeded()
                .addOnSuccessListener {
                    translator.translate(clean)
                        .addOnSuccessListener { translated ->
                            translator.close()
                            if (cont.isActive) cont.resume(translated)
                        }
                        .addOnFailureListener { e ->
                            translator.close()
                            if (cont.isActive) cont.resumeWithException(e)
                        }
                }
                .addOnFailureListener { e ->
                    translator.close()
                    if (cont.isActive) cont.resumeWithException(e)
                }
        }
    }
}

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

    // Robust TTS state
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ttsInitPending = false
    private val ttsPendingActions = mutableListOf<() -> Unit>()

    fun initApp(context: Context) {
        ensureTtsInitialized(context.applicationContext)
        if (_uiState.value.sessions.isNotEmpty()) return

        val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val savedModel = prefs.getString("modelName", DEFAULT_GEMINI_MODEL) ?: DEFAULT_GEMINI_MODEL

        val legacyKey = prefs.getString("apiKey", null)
        val encKey = prefs.getString("apiKey_enc", null)
        val resolvedKey = when {
            !encKey.isNullOrBlank() -> ApiKeyCrypto.decrypt(encKey) ?: legacyKey ?: ""
            !legacyKey.isNullOrBlank() -> {
                val enc = ApiKeyCrypto.encrypt(legacyKey)
                if (!enc.isNullOrBlank()) {
                    prefs.edit().putString("apiKey_enc", enc).remove("apiKey").apply()
                }
                legacyKey
            }
            else -> ""
        }

        val config = ApiConfig(
            provider = prefs.getString("provider", "Gemini") ?: "Gemini",
            apiKey = resolvedKey,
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

        // ==== Reopen -> always start with a fresh New chat (ChatGPT-style) ====
        val freshSession = ChatSession(title = "New chat")
        val keptSessions = loadedSessions.filter { it.messages.isNotEmpty() || it.isPinned }
        val initialSessions = listOf(freshSession) + keptSessions
        val activeId = freshSession.id

        val notebooks = runCatching {
            val arr = JSONArray(prefs.getString("notebooks_json", null).orEmpty())
            val list = List(arr.length()) { arr.getString(it) }
            if (list.isEmpty()) AeroUiState().notebooks else list
        }.getOrDefault(AeroUiState().notebooks)
        val isDark = prefs.getBoolean("dark_mode", false)
        val ttsLang = prefs.getString("tts_language", "en-US") ?: "en-US"
        val preset = prefs.getString("active_preset", "general") ?: "general"
        val voiceConv = prefs.getBoolean("voice_convo", false)
        val ttsOn = prefs.getBoolean("tts_enabled", false) || voiceConv
        val transLang = prefs.getString("trans_lang", "bn") ?: "bn"
        val autoTrans = prefs.getBoolean("auto_translate", false)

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
            ttsEnabled = ttsOn,
            translationTargetLang = transLang,
            autoTranslateAssistant = autoTrans,
        )

        applyTtsLanguage(ttsLang)

        viewModelScope.launch(Dispatchers.IO) {
            val hasImages = initialSessions.any { s ->
                s.messages.any {
                    it.attachmentType in listOf("image", "camera", "images") ||
                        it.imageBase64 != null || it.imageBase64List.isNotEmpty()
                }
            }
            if (!hasImages) return@launch
            val imageMap = HashMap<String, List<String>>()
            initialSessions.forEach { s ->
                s.messages.forEach { m ->
                    if (m.attachmentType in listOf("image", "camera", "images") ||
                        m.imageBase64 != null || m.imageBase64List.isNotEmpty()
                    ) {
                        val loaded = loadImagesBase64(context, m.id)
                        if (loaded.isNotEmpty()) imageMap[m.id] = loaded
                    }
                }
            }
            if (imageMap.isEmpty()) return@launch
            withContext(Dispatchers.Main) {
                _uiState.update { st ->
                    st.copy(sessions = st.sessions.map { session ->
                        session.copy(messages = session.messages.map { msg ->
                            val loaded = imageMap[msg.id]
                            if (msg.imageBase64List.isEmpty() && !loaded.isNullOrEmpty()) {
                                msg.copy(
                                    imageBase64List = loaded,
                                    imageBase64 = loaded.firstOrNull(),
                                    attachmentType = if (msg.attachmentType == null) "image" else msg.attachmentType,
                                )
                            } else msg
                        })
                    })
                }
            }
        }

        if (!offlinePath.isNullOrBlank()) {
            loadOfflineModel(context, Uri.parse(offlinePath), offlineName ?: "Model", silent = true)
        }
    }

    private fun ensureTtsInitialized(context: Context, onReady: (() -> Unit)? = null) {
        if (ttsReady && tts != null) {
            onReady?.invoke()
            return
        }
        if (onReady != null) {
            ttsPendingActions.add(onReady)
        }
        if (ttsInitPending) return
        ttsInitPending = true
        val appCtx = context.applicationContext
        runCatching { tts?.shutdown() }
        tts = TextToSpeech(appCtx) { status ->
            ttsInitPending = false
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                applyTtsLanguage(_uiState.value.ttsLanguage)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        _uiState.update { st ->
                            val matches = utteranceId == null ||
                                st.speakingMessageId == null ||
                                st.speakingMessageId == utteranceId
                            if (matches) st.copy(isSpeaking = true) else st
                        }
                    }

                    override fun onDone(utteranceId: String?) {
                        _uiState.update { st ->
                            if (st.speakingMessageId == utteranceId || utteranceId == null) {
                                st.copy(isSpeaking = false, speakingMessageId = null)
                            } else st
                        }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _uiState.update { st ->
                            if (st.speakingMessageId == utteranceId || utteranceId == null) {
                                st.copy(isSpeaking = false, speakingMessageId = null)
                            } else st
                        }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        _uiState.update { st ->
                            if (st.speakingMessageId == utteranceId || utteranceId == null) {
                                st.copy(isSpeaking = false, speakingMessageId = null)
                            } else st
                        }
                    }

                    override fun onStop(utteranceId: String?, interrupted: Boolean) {
                        _uiState.update { st ->
                            if (st.speakingMessageId == utteranceId || utteranceId == null) {
                                st.copy(isSpeaking = false, speakingMessageId = null)
                            } else st
                        }
                    }
                })
                val actions = ttsPendingActions.toList()
                ttsPendingActions.clear()
                actions.forEach { it() }
            } else {
                ttsReady = false
                ttsPendingActions.clear()
            }
        }
    }

    private fun applyTtsLanguage(langTag: String) {
        val locale = when (langTag) {
            "bn-BD" -> Locale("bn", "BD")
            "hi-IN" -> Locale("hi", "IN")
            else -> Locale.US
        }
        val res = runCatching { tts?.setLanguage(locale) }.getOrNull()
        if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
            runCatching { tts?.setLanguage(Locale.US) }
        }
    }

    private fun speakText(
        context: Context,
        text: String,
        messageId: String? = null,
        flush: Boolean = true,
    ) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val utteranceId = messageId ?: "aero_tts_${System.currentTimeMillis()}"
        val appCtx = context.applicationContext
        viewModelScope.launch(Dispatchers.Main) {
            ensureTtsInitialized(appCtx) {
                applyTtsLanguage(_uiState.value.ttsLanguage)
                _uiState.update { it.copy(isSpeaking = true, speakingMessageId = messageId) }
                val params = Bundle().apply {
                    putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, utteranceId)
                }
                val maxLen = TextToSpeech.getMaxSpeechInputLength().coerceAtLeast(1000)
                val chunk = if (clean.length > maxLen) clean.substring(0, maxLen - 1) else clean
                val status = tts?.speak(
                    chunk,
                    if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
                    params,
                    utteranceId
                )
                if (status == TextToSpeech.ERROR) {
                    ttsReady = false
                    _uiState.update { it.copy(isSpeaking = false, speakingMessageId = null) }
                }
            }
        }
    }

    fun speakMessage(context: Context, messageId: String, text: String) {
        if (_uiState.value.isSpeaking && _uiState.value.speakingMessageId == messageId) {
            stopSpeaking()
        } else {
            speakText(context, text, messageId = messageId, flush = true)
        }
    }

    fun stopSpeaking() {
        _uiState.update { it.copy(isSpeaking = false, speakingMessageId = null) }
        viewModelScope.launch(Dispatchers.Main) {
            runCatching { tts?.stop() }
        }
    }

    fun stopTts() {
        stopSpeaking()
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
        ensureTtsInitialized(context.applicationContext) {
            applyTtsLanguage(langTag)
        }
        persist(context)
    }

    fun setPreset(context: Context, presetId: String) {
        _uiState.update { it.copy(activePresetId = presetId) }
        persist(context)
    }

    fun toggleVoiceConversation(context: Context) {
        val next = !_uiState.value.voiceConversationMode
        if (next) {
            ensureTtsInitialized(context.applicationContext)
            _uiState.update {
                it.copy(
                    voiceConversationMode = true,
                    ttsEnabled = true,
                )
            }
        } else {
            _uiState.update { it.copy(voiceConversationMode = false) }
        }
        persist(context)
    }

    fun openDownloadModelDialog(open: Boolean) {
        _uiState.update { it.copy(showDownloadModelDialog = open) }
    }

    // ---- Hybrid Translation API ----
    fun setTranslationTargetLang(context: Context, lang: String) {
        _uiState.update { it.copy(translationTargetLang = lang, translationError = null) }
        persist(context)
    }

    fun setAutoTranslateAssistant(context: Context, enabled: Boolean) {
        _uiState.update { it.copy(autoTranslateAssistant = enabled, translationError = null) }
        persist(context)
    }

    fun clearTranslation(messageId: String) {
        _uiState.update { st ->
            st.copy(
                translatedTexts = st.translatedTexts - messageId,
                translatingIds = st.translatingIds - messageId,
            )
        }
    }

    fun translateMessage(context: Context, messageId: String, targetLangOverride: String? = null) {
        val st = _uiState.value
        val targetLang = targetLangOverride ?: st.translationTargetLang
        val allMessages = st.sessions.flatMap { it.messages }
        val msg = allMessages.firstOrNull { it.id == messageId } ?: return
        val text = msg.text.trim()
        if (text.isEmpty()) return

        if (st.translatingIds.contains(messageId)) return
        _uiState.update {
            it.copy(
                translatingIds = it.translatingIds + messageId,
                translationError = null,
            )
        }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val translated = if (st.mode == "OFFLINE") {
                    TranslationHelper.translateOffline(text, targetLang)
                } else {
                    translateOnline(st.apiConfig, text, targetLang)
                }
                if (translated.isBlank()) throw IOException("Empty translation result")
                withContext(Dispatchers.Main) {
                    _uiState.update { s ->
                        s.copy(
                            translatedTexts = s.translatedTexts + (messageId to translated),
                            translatingIds = s.translatingIds - messageId,
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _uiState.update { s ->
                        s.copy(
                            translatingIds = s.translatingIds - messageId,
                            translationError = "Translation failed: ${e.message ?: "Unknown error"}",
                        )
                    }
                }
            }
        }
    }

    private suspend fun translateOnline(cfg: ApiConfig, text: String, targetLang: String): String {
        val langLabel = TranslationHelper.languageLabel(targetLang)
        val prompt = "Translate the following text to $langLabel. Output ONLY the translation, no explanations, no quotes:\n\n$text"
        val sb = StringBuilder()
        val onPartial: (String) -> Unit = { partial -> sb.setLength(0); sb.append(partial) }
        when (cfg.provider.lowercase(Locale.ROOT)) {
            "gemini" -> callGeminiStream(cfg, prompt, emptyList(), "") { onPartial(it) }
            else -> callOpenAiStream(cfg, prompt, emptyList(), "") { onPartial(it) }
        }
        return sb.toString().trim()
    }

    private fun persist(context: Context) {
        val st = _uiState.value
        viewModelScope.launch(Dispatchers.IO) {
            st.sessions.forEach { session ->
                session.messages.forEach { msg ->
                    val imgs = effectiveImages(msg)
                    if (imgs.isNotEmpty()) {
                        saveImagesBase64(context, msg.id, imgs)
                    }
                }
            }
        }
        val encryptedKey = ApiKeyCrypto.encrypt(st.apiConfig.apiKey) ?: ""
        val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        prefs.edit()
            .putString("mode", st.mode)
            .putString("provider", st.apiConfig.provider)
            .putString("apiKey_enc", encryptedKey)
            .remove("apiKey")
            .putString("modelName", st.apiConfig.modelName)
            .putString("baseUrl", st.apiConfig.baseUrl)
            .putString("offlinePath", st.offlineModelPath)
            .putString("offlineName", st.offlineModelName)
            .putString("sessions_json", serializeSessions(st.sessions))
            .putString("notebooks_json", JSONArray(st.notebooks).toString())
            .putBoolean("dark_mode", st.isDarkMode)
            .putString("tts_language", st.ttsLanguage)
            .putBoolean("tts_enabled", st.ttsEnabled)
            .putString("active_preset", st.activePresetId)
            .putBoolean("voice_convo", st.voiceConversationMode)
            .putString("trans_lang", st.translationTargetLang)
            .putBoolean("auto_translate", st.autoTranslateAssistant)
            .apply()
    }

    fun setMode(context: Context, mode: String) {
        _uiState.update { it.copy(mode = mode, errorBanner = null) }
        persist(context)
    }

    fun toggleTts(context: Context) {
        val currentlyEnabled = _uiState.value.ttsEnabled
        if (currentlyEnabled) {
            _uiState.update {
                it.copy(
                    ttsEnabled = false,
                    voiceConversationMode = false,
                    isSpeaking = false,
                    speakingMessageId = null,
                )
            }
            viewModelScope.launch(Dispatchers.Main) {
                runCatching { tts?.stop() }
            }
        } else {
            _uiState.update { it.copy(ttsEnabled = true) }
            ensureTtsInitialized(context.applicationContext)
        }
        persist(context)
    }

    fun cancelGeneration() {
        stopGeneration()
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
        stopSpeaking()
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
                selectedDrawerTab = "Chats",
            )
        }
        persist(context)
    }

    fun selectSession(context: Context, sessionId: String) {
        if (sessionId != _uiState.value.activeSessionId) {
            stopGeneration()
            stopSpeaking()
        }
        _uiState.update {
            it.copy(
                activeSessionId = sessionId,
                editingMessageId = null,
                errorBanner = null,
                showDrawer = false,
                showHistorySettingsSheet = false,
                selectedDrawerTab = "Chats",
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
        if (sessionId == _uiState.value.activeSessionId) {
            stopGeneration()
            stopSpeaking()
        }
        val toDelete = _uiState.value.sessions.firstOrNull { it.id == sessionId }
        toDelete?.messages?.forEach { msg ->
            deleteImageFiles(context, msg.id)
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
        stopSpeaking()
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val dir = File(context.filesDir, IMAGE_DIR_NAME)
                if (dir.exists()) dir.listFiles()?.forEach { it.delete() }
            }
        }
        val fresh = ChatSession(title = "New chat")
        _uiState.update {
            it.copy(
                sessions = listOf(fresh),
                activeSessionId = fresh.id,
                errorBanner = null,
                selectedDrawerTab = "Chats",
                translatedTexts = emptyMap(),
                translatingIds = emptySet(),
            )
        }
        persist(context)
    }

    fun startEditMessage(messageId: String) { _uiState.update { it.copy(editingMessageId = messageId) } }
    fun cancelEditMessage() { _uiState.update { it.copy(editingMessageId = null) } }

    fun regenerateLastResponse(context: Context) {
        stopSpeaking()
        val st = _uiState.value
        val active = st.sessions.firstOrNull { it.id == st.activeSessionId } ?: return
        val lastUser = active.messages.lastOrNull { it.role == "user" } ?: return
        sendPrompt(
            context = context,
            promptText = lastUser.text,
            attachmentName = lastUser.attachmentName,
            attachmentType = lastUser.attachmentType,
            imageBase64List = effectiveImages(lastUser),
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

    fun downloadOfflineModel(context: Context, url: String, fileName: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank()) {
            Toast.makeText(context, "Please enter a model URL", Toast.LENGTH_SHORT).show()
            return
        }
        val safeName = fileName.trim().ifBlank {
            cleanUrl.substringAfterLast("/").substringBefore("?").ifBlank { "model.task" }
        }
        _uiState.update { it.copy(isDownloadingModel = true, downloadProgress = 0, errorBanner = null) }

        viewModelScope.launch(Dispatchers.IO) {
            try {
                val modelsDir = File(context.filesDir, "models").apply { mkdirs() }
                val targetFile = File(modelsDir, safeName)
                val tempFile = File.createTempFile("dl_", ".tmp", modelsDir)
                val request = Request.Builder().url(cleanUrl).build()
                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val body = resp.body ?: error("Empty body")
                    val total = body.contentLength()
                    body.byteStream().use { input ->
                        tempFile.outputStream().use { output ->
                            val buf = ByteArray(8192)
                            var read: Int
                            var sum = 0L
                            var lastPct = -1
                            while (input.read(buf).also { read = it } != -1) {
                                output.write(buf, 0, read)
                                sum += read
                                if (total > 0) {
                                    val pct = ((sum * 100) / total).toInt().coerceIn(0, 100)
                                    if (pct != lastPct) {
                                        lastPct = pct
                                        _uiState.update { it.copy(downloadProgress = pct) }
                                    }
                                }
                            }
                        }
                    }
                }
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
                withContext(Dispatchers.Main) {
                    _uiState.update { it.copy(isDownloadingModel = false, showDownloadModelDialog = false, downloadProgress = 100) }
                    Toast.makeText(context, "Downloaded: $safeName", Toast.LENGTH_SHORT).show()
                }
                loadOfflineModel(context, Uri.fromFile(targetFile), safeName, silent = false)
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    _uiState.update {
                        it.copy(
                            isDownloadingModel = false,
                            downloadProgress = 0,
                            errorBanner = "Download failed: ${e.message ?: "Unknown error"}",
                        )
                    }
                }
            }
        }
    }

    fun loadOfflineModel(context: Context, uri: Uri, displayName: String, silent: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val localFile = File(context.filesDir, "models/$displayName")
                localFile.parentFile?.mkdirs()
                val isDirectFile = uri.scheme.isNullOrBlank() || uri.scheme == "file"
                if (isDirectFile) {
                    val srcPath = uri.path ?: ""
                    val srcFile = File(srcPath)
                    if (srcFile.exists() && srcFile.absolutePath != localFile.absolutePath) {
                        srcFile.copyTo(localFile, overwrite = true)
                    } else if (!localFile.exists() || localFile.length() == 0L) {
                        error("Model file not found at $srcPath")
                    }
                } else if (!silent || !localFile.exists() || localFile.length() == 0L) {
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
        imageBase64List: List<String> = emptyList(),
        pdfContext: String? = null,
        replaceFromMessageId: String? = null,
    ) {
        val trimmed = promptText.trim()
        val combinedImages = (imageBase64List + listOfNotNull(imageBase64)).distinct().take(MAX_IMAGES)
        if (trimmed.isEmpty() && attachmentName == null && combinedImages.isEmpty()) return

        stopGeneration()
        stopSpeaking()
        val stateSnapshot = _uiState.value
        val activeId = stateSnapshot.activeSessionId.ifEmpty { stateSnapshot.sessions.first().id }

        val userMsg = ChatMessage(
            role = "user",
            text = trimmed.ifEmpty { "Analyze attached ${attachmentName ?: "file"}" },
            attachmentName = attachmentName,
            attachmentType = attachmentType ?: if (combinedImages.isNotEmpty()) {
                if (combinedImages.size > 1) "images" else "image"
            } else null,
            imageBase64 = combinedImages.firstOrNull(),
            imageBase64List = combinedImages,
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
                        val msg = "Offline BYOM: No compatible model loaded. Select or download a model file."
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
                    "gemini" -> callGeminiStream(cfg, fullPrompt, combinedImages, sysPrompt) { partial ->
                        updateAssistantText(activeId, assistantMsgId, partial)
                    }
                    else -> callOpenAiStream(cfg, fullPrompt, combinedImages, sysPrompt) { partial ->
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
                delay(14)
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
        if (!isError && text.isNotBlank()) {
            if (_uiState.value.ttsEnabled) {
                speakText(context, text.take(3500), messageId = messageId, flush = true)
            }
            // ==== Auto-translate assistant answer (Hybrid) ====
            if (_uiState.value.autoTranslateAssistant) {
                translateMessage(context, messageId)
            }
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
        cfg: ApiConfig, prompt: String, imageBase64List: List<String>, systemPrompt: String,
        onPartial: (String) -> Unit,
    ): String {
        val base = cfg.baseUrl.trimEnd('/')
        val url = "$base/v1beta/models/${cfg.modelName.trim()}:streamGenerateContent?alt=sse&key=${cfg.apiKey.trim()}"
        val parts = JSONArray().apply {
            put(JSONObject().put("text", prompt))
            imageBase64List.take(MAX_IMAGES).forEach { b64 ->
                put(
                    JSONObject().put(
                        "inline_data",
                        JSONObject().put("mime_type", "image/jpeg").put("data", b64)
                    )
                )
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
        cfg: ApiConfig, prompt: String, imageBase64List: List<String>, systemPrompt: String,
        onPartial: (String) -> Unit,
    ): String {
        val base = cfg.baseUrl.trimEnd('/')
        val url = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
        val userContent: Any = if (imageBase64List.isNotEmpty()) {
            JSONArray().apply {
                put(JSONObject().put("type", "text").put("text", prompt))
                imageBase64List.take(MAX_IMAGES).forEach { b64 ->
                    put(
                        JSONObject().put("type", "image_url").put(
                            "image_url",
                            JSONObject().put("url", "data:image/jpeg;base64,$b64")
                        )
                    )
                }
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
                msgs.put(
                    JSONObject()
                        .put("id", m.id)
                        .put("role", m.role)
                        .put("text", m.text)
                        .put("timestamp", m.timestamp)
                        .put("attachmentName", m.attachmentName ?: JSONObject.NULL)
                        .put("attachmentType", m.attachmentType ?: JSONObject.NULL)
                        .put("imageCount", effectiveImages(m).size)
                )
            }
            arr.put(
                JSONObject()
                    .put("id", s.id)
                    .put("title", s.title)
                    .put("isPinned", s.isPinned)
                    .put("notebook", s.notebook ?: JSONObject.NULL)
                    .put("updatedAt", s.updatedAt)
                    .put("messages", msgs)
            )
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
                    val legacyImg = m.optString("imageBase64").takeUnless { it == "null" || it.isBlank() }
                    ChatMessage(
                        id = m.optString("id", UUID.randomUUID().toString()),
                        role = m.optString("role", "user"),
                        text = m.optString("text", ""),
                        timestamp = m.optLong("timestamp", System.currentTimeMillis()),
                        attachmentName = m.optString("attachmentName").takeUnless { it == "null" || it.isBlank() },
                        attachmentType = m.optString("attachmentType").takeUnless { it == "null" || it.isBlank() },
                        imageBase64 = legacyImg,
                        imageBase64List = listOfNotNull(legacyImg),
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

    private fun saveImagesBase64(context: Context, messageId: String, list: List<String>) {
        runCatching {
            val dir = File(context.filesDir, IMAGE_DIR_NAME).apply { mkdirs() }
            list.take(MAX_IMAGES).forEachIndexed { idx, b64 ->
                File(dir, "${messageId}_$idx.b64").writeText(b64)
            }
        }
    }

    private fun loadImagesBase64(context: Context, messageId: String): List<String> {
        return runCatching {
            val dir = File(context.filesDir, IMAGE_DIR_NAME)
            val result = mutableListOf<String>()
            for (idx in 0 until MAX_IMAGES) {
                val f = File(dir, "${messageId}_$idx.b64")
                if (f.exists() && f.length() > 0) {
                    result.add(f.readText())
                } else break
            }
            if (result.isEmpty()) {
                val legacy = File(dir, "$messageId.b64")
                if (legacy.exists() && legacy.length() > 0) result.add(legacy.readText())
            }
            result
        }.getOrDefault(emptyList())
    }

    private fun deleteImageFiles(context: Context, messageId: String) {
        runCatching {
            val dir = File(context.filesDir, IMAGE_DIR_NAME)
            File(dir, "$messageId.b64").delete()
            for (idx in 0 until MAX_IMAGES) {
                File(dir, "${messageId}_$idx.b64").delete()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ttsReady = false
        offlineEngine?.close()
    }
}

private fun effectiveImages(msg: ChatMessage): List<String> {
    val list = msg.imageBase64List.toMutableList()
    if (list.isEmpty() && !msg.imageBase64.isNullOrBlank()) list.add(msg.imageBase64)
    return list.distinct().take(MAX_IMAGES)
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
    var pendingImages by remember { mutableStateOf<List<String>>(emptyList()) }
    var pendingImageNames by remember { mutableStateOf<List<String>>(emptyList()) }
    var pendingPdfText by remember { mutableStateOf<String?>(null) }
    var pendingCameraUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var jumpToMessageId by remember { mutableStateOf<String?>(null) }

    // Search match calculation for current chat
    val searchMatches = remember(activeSession.messages, state.searchQuery) {
        if (state.searchQuery.isBlank()) emptyList()
        else activeSession.messages.mapIndexedNotNull { index, msg ->
            val textMatch = msg.text.contains(state.searchQuery, ignoreCase = true)
            val attachMatch = msg.attachmentName?.contains(state.searchQuery, ignoreCase = true) == true
            if (textMatch || attachMatch) index to msg.id else null
        }
    }
    var currentMatchIndex by rememberSaveable(state.searchQuery, activeSession.id) { mutableStateOf(0) }

    LaunchedEffect(searchMatches, state.searchQuery, activeSession.id) {
        if (searchMatches.isNotEmpty()) {
            currentMatchIndex = 0
            if (state.searchQuery.isNotBlank()) {
                jumpToMessageId = searchMatches.first().second
            }
        } else {
            currentMatchIndex = 0
        }
    }

    val inputFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var focusInputRequest by remember { mutableStateOf(0) }

    LaunchedEffect(focusInputRequest) {
        if (focusInputRequest > 0) {
            delay(250)
            inputFocus.requestFocus()
            keyboard?.show()
        }
    }

    LaunchedEffect(state.activeSessionId) {
        if (editingTargetId != null) { editingTargetId = null; inputText = "" }
    }

    fun clearPendingAttachments() {
        pendingAttachmentName = null
        pendingAttachmentType = null
        pendingImages = emptyList()
        pendingImageNames = emptyList()
        pendingPdfText = null
    }

    fun startNewChat() {
        inputText = ""; editingTargetId = null
        clearPendingAttachments()
        showAttachMenu = false
        vm.createNewChat(context, state.activeNotebookFilter)
        focusInputRequest++
    }

    val listState = rememberLazyListState()

    LaunchedEffect(activeSession.messages.size, state.streamTick) {
        if (activeSession.messages.isNotEmpty() && jumpToMessageId == null) {
            listState.animateScrollToItem(activeSession.messages.lastIndex)
        }
    }

    LaunchedEffect(jumpToMessageId, activeSession.id) {
        val target = jumpToMessageId ?: return@LaunchedEffect
        val idx = activeSession.messages.indexOfFirst { it.id == target }
        if (idx >= 0) {
            listState.animateScrollToItem(idx)
        }
        jumpToMessageId = null
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) {
            val limited = uris.take(MAX_IMAGES)
            if (uris.size > MAX_IMAGES) {
                Toast.makeText(context, "Maximum $MAX_IMAGES images allowed", Toast.LENGTH_SHORT).show()
            }
            val newImages = limited.mapNotNull { uriToBase64Jpeg(context, it) }
            val newNames = limited.mapIndexed { idx, uri ->
                queryFileName(context, uri) ?: "image_${pendingImages.size + idx + 1}.jpg"
            }
            if (newImages.isNotEmpty()) {
                pendingImages = (pendingImages + newImages).take(MAX_IMAGES)
                pendingImageNames = (pendingImageNames + newNames).take(MAX_IMAGES)
                pendingAttachmentName = if (pendingImages.size > 1) {
                    "${pendingImages.size} images"
                } else {
                    pendingImageNames.firstOrNull() ?: "image.jpg"
                }
                pendingAttachmentType = if (pendingImages.size > 1) "images" else "image"
                pendingPdfText = null
            }
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let {
            val name = queryFileName(context, it) ?: "document.pdf"
            val text = readPdfOrText(context, it)
            pendingAttachmentName = name; pendingAttachmentType = "pdf"
            pendingPdfText = text; pendingImages = emptyList(); pendingImageNames = emptyList()
            if (text.isBlank()) {
                Toast.makeText(context, "Could not extract text from this file.", Toast.LENGTH_LONG).show()
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok && pendingCameraUri != null) {
            if (pendingImages.size >= MAX_IMAGES) {
                Toast.makeText(context, "Maximum $MAX_IMAGES images allowed", Toast.LENGTH_SHORT).show()
            } else {
                val base64 = uriToBase64Jpeg(context, pendingCameraUri!!)
                if (base64 != null) {
                    pendingImages = pendingImages + base64
                    pendingImageNames = pendingImageNames + "photo_${System.currentTimeMillis()}.jpg"
                    pendingAttachmentName = if (pendingImages.size > 1) {
                        "${pendingImages.size} images"
                    } else {
                        pendingImageNames.firstOrNull() ?: "photo.jpg"
                    }
                    pendingAttachmentType = if (pendingImages.size > 1) "images" else "camera"
                    pendingPdfText = null
                }
            }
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
                if (vm.uiState.value.voiceConversationMode) {
                    // Live voice conversation: auto-send spoken text
                    vm.sendPrompt(context = context, promptText = spoken)
                } else {
                    inputText = if (inputText.isBlank()) spoken else "$inputText $spoken"
                }
            }
        }
    }

    fun launchVoiceInput() {
        vm.stopSpeaking()
        vm.setListening(true)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
        }
        val launched = runCatching { speechLauncher.launch(intent) }.isSuccess
        if (!launched) {
            vm.setListening(false)
            Toast.makeText(context, "Voice input is not available on this device", Toast.LENGTH_SHORT).show()
        }
    }

    fun handleOrbTap() {
        when {
            state.isSpeaking -> {
                vm.stopSpeaking()
                if (state.voiceConversationMode) {
                    launchVoiceInput()
                }
            }
            state.isGenerating -> {
                vm.cancelGeneration()
            }
            state.isListening -> {
                // System speech dialog handles its own cancel; no-op here
            }
            else -> launchVoiceInput()
        }
    }

    // Auto-continue loop when TTS finishes in Voice Conversation mode
    val wasSpeaking = remember { mutableStateOf(false) }
    LaunchedEffect(state.isSpeaking) {
        if (wasSpeaking.value && !state.isSpeaking) {
            val snap = vm.uiState.value
            if (snap.voiceConversationMode && !snap.isGenerating && !snap.isListening && snap.ttsEnabled) {
                delay(350)
                val after = vm.uiState.value
                if (after.voiceConversationMode && !after.isGenerating && !after.isListening && after.ttsEnabled) {
                    launchVoiceInput()
                }
            }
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
                    onSelectPreset = { vm.setPreset(context, it) },
                    onOpenSettings = { vm.openDrawer(false); vm.openHistorySettings(true) },
                )
            },
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize().background(colors.background)
                    .statusBarsPadding().navigationBarsPadding(),
                containerColor = colors.background,
                topBar = {
                    Column(
                        modifier = Modifier.fillMaxWidth().background(colors.background)
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                GlassCircleButton(Icons.Default.Menu, "Menu") { vm.openDrawer(true) }
                                Spacer(Modifier.width(8.dp))
                                GlassPillButton(Icons.Default.Key, "API Key") { vm.openApiSettings(true) }
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        val logoRes = context.resources.getIdentifier("aero_logo", "drawable", context.packageName)
                                        if (logoRes != 0) {
                                            Image(
                                                painter = painterResource(id = logoRes),
                                                contentDescription = "Ayqoryn Logo",
                                                modifier = Modifier.size(20.dp).clip(CircleShape),
                                                contentScale = ContentScale.Crop
                                            )
                                            Spacer(Modifier.width(6.dp))
                                        }
                                        Text(
                                            "Ayqoryn",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 17.sp,
                                            color = colors.onBackground,
                                            maxLines = 1
                                        )
                                    }
                                    Text(
                                        text = if (state.mode == "ONLINE")
                                            "${state.apiConfig.provider.uppercase()} • ${state.apiConfig.modelName}"
                                        else "Offline • ${state.offlineModelName ?: "No model"}",
                                        fontSize = 11.sp,
                                        color = colors.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                // NOTE: top-bar TTS (sound) button intentionally removed
                                // (kept only per-message Read-aloud button below answers)
                                GlassCircleButton(Icons.Default.Settings, "Settings & History") {
                                    vm.openHistorySettings(true)
                                }
                            }
                        }

                        if (state.mode == "OFFLINE") {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = colors.surfaceVariant,
                                border = BorderStroke(1.dp, colors.divider),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = colors.surface,
                                            shadowElevation = 2.dp,
                                            modifier = Modifier.weight(1f).clickable {
                                                modelFilePicker.launch(arrayOf("*/*"))
                                            }
                                        ) {
                                            Text(
                                                "Select Model File",
                                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 13.sp,
                                                color = colors.onSurface,
                                                maxLines = 1
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = colors.primary,
                                            modifier = Modifier.clickable {
                                                vm.openDownloadModelDialog(true)
                                            }
                                        ) {
                                            Text(
                                                if (state.isDownloadingModel) "${state.downloadProgress}%" else "Download",
                                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 14.dp),
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 13.sp,
                                                color = Color.White
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        state.offlineModelName?.let { "Loaded: $it" } ?: "No offline model loaded",
                                        fontSize = 12.sp,
                                        color = colors.onSurfaceVariant
                                    )
                                    Text(
                                        "Use official MediaPipe .task models (e.g. Gemma 3 1B)",
                                        fontSize = 10.sp,
                                        color = colors.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        state.errorBanner?.let { err ->
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                color = colors.errorBg,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    err,
                                    color = colors.errorText,
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                },
                bottomBar = {
                    Column(
                        modifier = Modifier.fillMaxWidth().background(colors.background)
                            .imePadding().padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        if (editingTargetId != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Editing message...", fontSize = 12.sp, color = colors.primary)
                                Text(
                                    "Cancel",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurfaceVariant,
                                    modifier = Modifier.clickable {
                                        editingTargetId = null; inputText = ""; vm.cancelEditMessage()
                                    }
                                )
                            }
                        }

                        if (pendingImages.isNotEmpty() || pendingAttachmentName != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (pendingImages.isNotEmpty()) {
                                    pendingImages.forEachIndexed { idx, _ ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = colors.pendingChipBg
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Default.PhotoLibrary,
                                                    null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = colors.primary
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    pendingImageNames.getOrNull(idx) ?: "Image ${idx + 1}",
                                                    fontSize = 12.sp,
                                                    color = colors.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.widthIn(max = 110.dp)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Icon(
                                                    Icons.Default.Close,
                                                    "Remove image",
                                                    modifier = Modifier.size(16.dp).clickable {
                                                        pendingImages = pendingImages.filterIndexed { i, _ -> i != idx }
                                                        pendingImageNames = pendingImageNames.filterIndexed { i, _ -> i != idx }
                                                        if (pendingImages.isEmpty() && pendingPdfText == null) {
                                                            pendingAttachmentName = null
                                                            pendingAttachmentType = null
                                                        } else if (pendingImages.isNotEmpty()) {
                                                            pendingAttachmentName = "${pendingImages.size} images"
                                                            pendingAttachmentType = if (pendingImages.size > 1) "images" else "image"
                                                        }
                                                    },
                                                    tint = colors.onSurface
                                                )
                                            }
                                        }
                                    }
                                    if (pendingImages.size < MAX_IMAGES) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = colors.surfaceVariant,
                                            modifier = Modifier.clickable { imagePicker.launch("image/*") }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.Add, null, modifier = Modifier.size(14.dp), tint = colors.primary)
                                                Spacer(Modifier.width(4.dp))
                                                Text("Add image (${pendingImages.size}/$MAX_IMAGES)", fontSize = 11.sp, color = colors.onSurfaceVariant)
                                            }
                                        }
                                    }
                                } else if (pendingAttachmentName != null) {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = colors.pendingChipBg
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.AttachFile, null, modifier = Modifier.size(16.dp), tint = colors.onSurface)
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                pendingAttachmentName!!,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = colors.onSurface,
                                                modifier = Modifier.widthIn(max = 160.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Icon(
                                                Icons.Default.Close,
                                                "Remove",
                                                modifier = Modifier.size(16.dp).clickable { clearPendingAttachments() },
                                                tint = colors.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(visible = showAttachMenu) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = colors.attachMenuBg,
                                shadowElevation = 6.dp,
                                border = BorderStroke(1.dp, colors.divider),
                                modifier = Modifier.padding(bottom = 8.dp)
                            ) {
                                Column(modifier = Modifier.padding(6.dp)) {
                                    AttachmentMenuRow(Icons.Default.PhotoCamera, "Take Photo (Camera)") {
                                        showAttachMenu = false
                                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                            val uri = createTempImageUri(context); pendingCameraUri = uri; cameraLauncher.launch(uri)
                                        } else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                    AttachmentMenuRow(Icons.Default.PhotoLibrary, "Select Images (up to $MAX_IMAGES)") {
                                        showAttachMenu = false; imagePicker.launch("image/*")
                                    }
                                    AttachmentMenuRow(Icons.Default.PictureAsPdf, "PDF / Text Document") {
                                        showAttachMenu = false; pdfPicker.launch(arrayOf("application/pdf", "text/plain"))
                                    }
                                }
                            }
                        }

                        // Compact Live Voice Bar when chat has messages
                        if (activeSession.messages.isNotEmpty() &&
                            (state.voiceConversationMode || state.isListening || state.isSpeaking ||
                                (state.isGenerating && state.voiceConversationMode))
                        ) {
                            val voiceStatus = when {
                                state.isListening -> "Live Voice: Listening..."
                                state.isGenerating -> "Live Voice: Thinking..."
                                state.isSpeaking -> "Live Voice: Speaking..."
                                else -> "Live Voice: Ready"
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.surfaceVariant,
                                border = BorderStroke(1.dp, colors.divider),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                                    .clickable {
                                        when {
                                            state.isSpeaking -> {
                                                vm.stopSpeaking()
                                                if (state.voiceConversationMode) launchVoiceInput()
                                            }
                                            state.isGenerating -> vm.cancelGeneration()
                                            state.isListening -> Unit
                                            else -> launchVoiceInput()
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.GraphicEq,
                                            null,
                                            tint = colors.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            voiceStatus,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.onSurface
                                        )
                                    }
                                    Text(
                                        text = when {
                                            state.isSpeaking || state.isGenerating -> "Tap to interrupt"
                                            state.isListening -> "Listening"
                                            else -> "Tap to speak"
                                        },
                                        fontSize = 11.sp,
                                        color = colors.primary
                                    )
                                }
                            }
                        }

                        GlassInputPillBar(
                            value = inputText,
                            onValueChange = { inputText = it },
                            isGenerating = state.isGenerating,
                            isListening = state.isListening,
                            focusRequester = inputFocus,
                            onPlusClick = { showAttachMenu = !showAttachMenu },
                            onMicClick = { handleOrbTap() },
                            onSendOrVoiceClick = {
                                if (inputText.isNotBlank() || pendingImages.isNotEmpty() || pendingAttachmentName != null) {
                                    val targetEdit = editingTargetId
                                    vm.sendPrompt(
                                        context = context,
                                        promptText = inputText,
                                        attachmentName = pendingAttachmentName,
                                        attachmentType = pendingAttachmentType,
                                        imageBase64List = pendingImages,
                                        pdfContext = pendingPdfText,
                                        replaceFromMessageId = targetEdit,
                                    )
                                    inputText = ""; editingTargetId = null
                                    clearPendingAttachments()
                                    showAttachMenu = false
                                } else vm.toggleTts(context)
                            },
                        )
                    }
                },
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    if (activeSession.messages.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ChatGptVoiceOrb(
                                isListening = state.isListening,
                                isThinking = state.isGenerating,
                                isSpeaking = state.isSpeaking,
                                voiceConversationMode = state.voiceConversationMode,
                                onClick = { handleOrbTap() },
                            )
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Search Navigation Bar (Next / Previous across all matches)
                            if (state.searchQuery.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.surfaceVariant,
                                    border = BorderStroke(1.dp, colors.divider),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Default.Search,
                                                null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            val displayIndex = if (searchMatches.isEmpty()) 0 else currentMatchIndex.coerceIn(0, searchMatches.lastIndex) + 1
                                            Text(
                                                text = "\"${state.searchQuery}\"  •  $displayIndex / ${searchMatches.size}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = {
                                                    if (searchMatches.isNotEmpty()) {
                                                        currentMatchIndex = (currentMatchIndex - 1 + searchMatches.size) % searchMatches.size
                                                        jumpToMessageId = searchMatches[currentMatchIndex].second
                                                    }
                                                },
                                                enabled = searchMatches.isNotEmpty(),
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.KeyboardArrowUp,
                                                    "Previous match",
                                                    tint = if (searchMatches.isNotEmpty()) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.4f),
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    if (searchMatches.isNotEmpty()) {
                                                        currentMatchIndex = (currentMatchIndex + 1) % searchMatches.size
                                                        jumpToMessageId = searchMatches[currentMatchIndex].second
                                                    }
                                                },
                                                enabled = searchMatches.isNotEmpty(),
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.KeyboardArrowDown,
                                                    "Next match",
                                                    tint = if (searchMatches.isNotEmpty()) colors.onSurface else colors.onSurfaceVariant.copy(alpha = 0.4f),
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { vm.setSearchQuery("") },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    "Clear search",
                                                    tint = colors.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(activeSession.messages, key = { it.id }) { msg ->
                                    val safeMatchIdx = if (searchMatches.isEmpty()) -1 else currentMatchIndex.coerceIn(0, searchMatches.lastIndex)
                                    val isCurrentMatch = safeMatchIdx >= 0 && searchMatches[safeMatchIdx].second == msg.id
                                    val isSpeakingThisMessage = state.isSpeaking && state.speakingMessageId == msg.id
                                    val translated = state.translatedTexts[msg.id]
                                    val isTranslating = state.translatingIds.contains(msg.id)
                                    ChatBubbleWithMenu(
                                        message = msg,
                                        isLastAssistant = msg.id == activeSession.messages.lastOrNull()?.id && msg.role == "assistant",
                                        searchQuery = state.searchQuery,
                                        isCurrentMatch = isCurrentMatch,
                                        isSpeakingThisMessage = isSpeakingThisMessage,
                                        translatedText = translated,
                                        isTranslating = isTranslating,
                                        translationError = if (isTranslating) null else state.translationError,
                                        translationTargetLabel = TranslationHelper.languageLabel(state.translationTargetLang),
                                        onSpeakMessage = { vm.speakMessage(context, msg.id, msg.text) },
                                        onStopSpeaking = { vm.stopSpeaking() },
                                        onTranslate = { vm.translateMessage(context, msg.id) },
                                        onClearTranslation = { vm.clearTranslation(msg.id) },
                                        onEditUserPrompt = {
                                            editingTargetId = msg.id; inputText = msg.text; vm.startEditMessage(msg.id)
                                            pendingImages = effectiveImages(msg)
                                            pendingImageNames = pendingImages.indices.map { "Image ${it + 1}" }
                                            if (pendingImages.isNotEmpty()) {
                                                pendingAttachmentName = if (pendingImages.size > 1) "${pendingImages.size} images" else "image.jpg"
                                                pendingAttachmentType = if (pendingImages.size > 1) "images" else "image"
                                            }
                                        },
                                        onShare = { text ->
                                            val si = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text)
                                            }
                                            context.startActivity(Intent.createChooser(si, "Share"))
                                        },
                                        onCopy = { text ->
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("Ayqoryn", text))
                                            Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                                        },
                                        onRegenerate = { vm.regenerateLastResponse(context) },
                                        onCopyFullChat = {
                                            val full = activeSession.messages.joinToString("\n\n") { m ->
                                                val who = if (m.role == "user") "You" else "Ayqoryn"
                                                "$who: ${m.text}"
                                            }
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("Ayqoryn chat", full))
                                            Toast.makeText(context, "Full chat copied", Toast.LENGTH_SHORT).show()
                                        },
                                        onShareFullChat = {
                                            val full = activeSession.messages.joinToString("\n\n") { m ->
                                                val who = if (m.role == "user") "You" else "Ayqoryn"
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
    }

    if (state.showApiSettingsDialog) {
        UnchangedApiSettingsDialog(
            initial = state.apiConfig,
            onDismiss = { vm.openApiSettings(false) },
            onSave = { vm.saveApiConfig(context, it) },
        )
    }

    if (state.showDownloadModelDialog) {
        DownloadModelDialog(
            isDownloading = state.isDownloadingModel,
            progress = state.downloadProgress,
            onDismiss = { if (!state.isDownloadingModel) vm.openDownloadModelDialog(false) },
            onDownload = { url, name -> vm.downloadOfflineModel(context, url, name) },
        )
    }

    if (state.showHistorySettingsSheet) {
        ModalBottomSheet(
            onDismissRequest = { vm.openHistorySettings(false) },
            containerColor = colors.background
        ) {
            HistoryAndSettingsSheet(
                state = state,
                onSelectSession = { vm.selectSession(context, it) },
                onTogglePin = { vm.togglePinSession(context, it) },
                onDeleteSession = { vm.deleteSession(context, it) },
                onClearAll = { vm.clearAllHistory(context) },
                onOpenApiSettings = { vm.openHistorySettings(false); vm.openApiSettings(true) },
                onSetTtsLanguage = { vm.setTtsLanguage(context, it) },
                onToggleVoiceConversation = { vm.toggleVoiceConversation(context) },
                onToggleDarkMode = { vm.toggleDarkMode(context) },
                onSetMode = { vm.setMode(context, it) },
                onSetPreset = { vm.setPreset(context, it) },
                onOpenDownloadModel = { vm.openHistorySettings(false); vm.openDownloadModelDialog(true) },
                onSetTranslationLang = { vm.setTranslationTargetLang(context, it) },
                onToggleAutoTranslate = { vm.setAutoTranslateAssistant(context, it) },
            )
        }
    }
}

// ---- Download Model Dialog -------------------------------------------------

@Composable
fun DownloadModelDialog(
    isDownloading: Boolean,
    progress: Int,
    onDismiss: () -> Unit,
    onDownload: (String, String) -> Unit,
) {
    val colors = LocalAeroColors.current
    var url by remember { mutableStateOf("") }
    var fileName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        title = { Text("Download Offline Model", fontWeight = FontWeight.Bold, color = colors.onSurface) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Paste a direct link to a MediaPipe .task model (e.g. Gemma 3 1B).",
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariant
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("Model URL (.task)") },
                    singleLine = true,
                    enabled = !isDownloading,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = fileName,
                    onValueChange = { fileName = it },
                    label = { Text("File Name (optional)") },
                    placeholder = { Text("gemma3-1b-it-int4.task") },
                    singleLine = true,
                    enabled = !isDownloading,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isDownloading) {
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth())
                    Text("Downloading... $progress%", fontSize = 12.sp, color = colors.primary)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onDownload(url, fileName) },
                enabled = !isDownloading && url.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
            ) { Text(if (isDownloading) "Downloading" else "Download") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isDownloading) { Text("Cancel") }
        },
    )
}

// ---- 3-State Live Voice Orb ------------------------------------------------

@Composable
fun ChatGptVoiceOrb(
    isListening: Boolean,
    isThinking: Boolean,
    isSpeaking: Boolean,
    voiceConversationMode: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalAeroColors.current
    val isActive = isListening || isThinking || isSpeaking
    val transition = rememberInfiniteTransition(label = "orb_anim")

    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when {
                    isListening -> 650
                    isSpeaking -> 800
                    isThinking -> 1200
                    else -> 2400
                },
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "orb_pulse",
    )
    val swirl by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when {
                    isListening -> 2200
                    isThinking -> 3000
                    isSpeaking -> 2500
                    else -> 9000
                },
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orb_swirl",
    )
    val ringPulse by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.34f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isListening || isSpeaking) 1000 else 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "orb_ring",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.size(210.dp).padding(12.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width; val h = size.height
                val center = Offset(w / 2f, h / 2f)
                val baseRadius = w * 0.42f * pulse

                // Outer glow halo
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x553B6EA5), Color(0x223B6EA5), Color.Transparent),
                        center = center, radius = baseRadius * 1.45f
                    ),
                    radius = baseRadius * 1.45f, center = center
                )

                // Expanding rings for Listening / Speaking
                if (isListening) {
                    drawCircle(
                        color = Color(0x663B6EA5),
                        radius = baseRadius * ringPulse,
                        center = center,
                        style = Stroke(width = 3.5.dp.toPx())
                    )
                } else if (isSpeaking) {
                    drawCircle(
                        color = Color(0x553B6EA5),
                        radius = baseRadius * ringPulse,
                        center = center,
                        style = Stroke(width = 3.dp.toPx())
                    )
                    drawCircle(
                        color = Color(0x333B6EA5),
                        radius = baseRadius * (ringPulse - 0.14f).coerceAtLeast(1f),
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                // Main sphere gradient
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF7AA2D4), Color(0xFF3B6EA5), Color(0xFF1E3A5F)),
                        center = Offset(center.x - baseRadius * 0.25f, center.y - baseRadius * 0.3f),
                        radius = baseRadius * 1.5f
                    ),
                    radius = baseRadius, center = center
                )

                // Swirling soft cloud layers
                rotate(degrees = swirl, pivot = center) {
                    drawCircle(
                        Color(0x55FFFFFF), baseRadius * 0.55f,
                        Offset(center.x + cos(0.6f) * baseRadius * 0.35f, center.y + sin(0.6f) * baseRadius * 0.18f)
                    )
                    drawCircle(
                        Color(0x44DBEAFE), baseRadius * 0.48f,
                        Offset(center.x - cos(0.4f) * baseRadius * 0.42f, center.y + sin(0.4f) * baseRadius * 0.25f)
                    )
                    drawCircle(
                        Color(0x66E0F2FE), baseRadius * 0.36f,
                        Offset(
                            center.x + cos(PI * 0.9).toFloat() * baseRadius * 0.38f,
                            center.y - sin(PI * 0.4).toFloat() * baseRadius * 0.22f
                        )
                    )
                    drawCircle(
                        Color(0x88FFFFFF), baseRadius * 0.22f,
                        Offset(center.x + baseRadius * 0.34f, center.y - baseRadius * 0.32f)
                    )
                }

                // Thinking spinner arc
                if (isThinking) {
                    drawArc(
                        color = Color.White,
                        startAngle = swirl,
                        sweepAngle = 80f,
                        useCenter = false,
                        topLeft = Offset(center.x - baseRadius * 1.12f, center.y - baseRadius * 1.12f),
                        size = androidx.compose.ui.geometry.Size(baseRadius * 2.24f, baseRadius * 2.24f),
                        style = Stroke(width = 4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    )
                }

                // Subtle glass rim
                drawCircle(Color(0x66FFFFFF), baseRadius, center, style = Stroke(width = 2.dp.toPx()))
            }

            Text(
                "Hello",
                fontSize = 42.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = 1.sp,
                style = TextStyle(shadow = Shadow(Color(0x55000000), Offset(0f, 4f), 12f))
            )
        }

        Spacer(Modifier.height(14.dp))

        val statusText = when {
            isListening -> "Listening..."
            isThinking -> "Thinking..."
            isSpeaking -> "Speaking..."
            else -> "How can I help you today?"
        }
        Text(
            statusText,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = if (isActive) colors.primary else colors.onBackground
        )

        Spacer(Modifier.height(6.dp))

        val hintText = when {
            isListening -> "Speak now..."
            isThinking -> "Tap orb to cancel"
            isSpeaking -> "Tap orb to interrupt and speak"
            voiceConversationMode -> "Live Voice Mode is ON • Tap orb to speak"
            else -> "Tap the orb or mic to speak, or type below"
        }
        Text(hintText, fontSize = 12.sp, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
    }
}

// ---- Input bar -------------------------------------------------------------

@Composable
fun GlassInputPillBar(
    value: String,
    onValueChange: (String) -> Unit,
    isGenerating: Boolean,
    isListening: Boolean,
    focusRequester: FocusRequester,
    onPlusClick: () -> Unit,
    onMicClick: () -> Unit,
    onSendOrVoiceClick: () -> Unit,
) {
    val colors = LocalAeroColors.current
    Surface(
        shape = RoundedCornerShape(36.dp),
        color = colors.inputBg.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, colors.divider.copy(alpha = 0.7f)),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlossyBubbleButton(
                44.dp,
                Brush.verticalGradient(listOf(colors.surface, colors.surfaceVariant)),
                Icons.Default.Add, colors.onSurface, onPlusClick
            )
            TextField(
                value = value, onValueChange = onValueChange,
                placeholder = { Text("Ask Ayqoryn", color = colors.onSurfaceVariant, fontSize = 15.sp) },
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
                textStyle = TextStyle(fontFamily = FontFamily.Serif, fontSize = 15.sp),
                singleLine = false, maxLines = 4,
            )
            GlossyBubbleButton(
                42.dp,
                Brush.verticalGradient(
                    if (isListening) listOf(colors.primary, colors.primary.copy(alpha = 0.8f))
                    else listOf(colors.surface, colors.surfaceVariant)
                ),
                Icons.Default.Mic,
                if (isListening) Color.White else colors.onSurface,
                onMicClick
            )
            Spacer(Modifier.width(6.dp))
            val showSend = value.isNotBlank() && !isGenerating
            GlossyBubbleButton(
                46.dp,
                Brush.verticalGradient(listOf(colors.primary, colors.primary.copy(alpha = 0.85f))),
                if (showSend) Icons.AutoMirrored.Filled.Send else Icons.Default.GraphicEq,
                Color.White, onSendOrVoiceClick
            )
        }
    }
}

// ---- Buttons ---------------------------------------------------------------

@Composable
fun GlossyBubbleButton(
    size: androidx.compose.ui.unit.Dp, brush: Brush,
    icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, onClick: () -> Unit,
) {
    Box(
        modifier = Modifier.size(size).shadow(4.dp, CircleShape).clip(CircleShape)
            .background(brush).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun GlassCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector, contentDescription: String,
    tint: Color = LocalAeroColors.current.onBackground, onClick: () -> Unit,
) {
    val colors = LocalAeroColors.current
    Surface(
        shape = CircleShape, color = colors.surfaceVariant, shadowElevation = 2.dp,
        modifier = Modifier.size(40.dp).clickable(onClick = onClick)
    ) {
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
    Surface(
        shape = RoundedCornerShape(24.dp), color = colors.surfaceVariant, shadowElevation = 2.dp,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = colors.onBackground)
            Spacer(Modifier.width(6.dp))
            Text(label, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.onBackground)
        }
    }
}

@Composable
fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalAeroColors.current
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (selected) colors.primary else colors.chipBg,
        shadowElevation = if (selected) 4.dp else 1.dp,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            label, color = if (selected) Color.White else colors.onBackground,
            fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
        )
    }
}

@Composable
fun AttachmentMenuRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit,
) {
    val colors = LocalAeroColors.current
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, fontSize = 14.sp, color = colors.onSurface)
    }
}

// ---- Safe Markdown + Accurate Search Highlight -----------------------------

fun parseSimpleMarkdown(
    text: String,
    query: String = "",
    highlightColor: Color = Color(0x66FFD54F),
): AnnotatedString {
    val builder = AnnotatedString.Builder()

    fun appendChunk(chunk: String, style: SpanStyle? = null) {
        if (chunk.isEmpty()) return
        val start = builder.length
        builder.append(chunk)
        if (style != null) {
            builder.addStyle(style, start, builder.length)
        }
        if (query.isNotBlank()) {
            var idx = chunk.indexOf(query, 0, ignoreCase = true)
            while (idx >= 0) {
                builder.addStyle(
                    SpanStyle(background = highlightColor, fontWeight = FontWeight.Bold),
                    start + idx,
                    start + idx + query.length
                )
                idx = chunk.indexOf(query, idx + query.length, ignoreCase = true)
            }
        }
    }

    var i = 0
    while (i < text.length) {
        if (text.startsWith("**", i)) {
            val end = text.indexOf("**", i + 2)
            if (end > 0) {
                appendChunk(text.substring(i + 2, end), SpanStyle(fontWeight = FontWeight.Bold))
                i = end + 2
                continue
            }
        }
        if (text[i] == '`') {
            val end = text.indexOf('`', i + 1)
            if (end > 0) {
                appendChunk(
                    text.substring(i + 1, end),
                    SpanStyle(fontFamily = FontFamily.Monospace, background = Color(0x223B6EA5))
                )
                i = end + 1
                continue
            }
        }
        if (text[i] == '*' && (i == 0 || text[i - 1] != '*')) {
            val end = text.indexOf('*', i + 1)
            if (end > i + 1 && (end + 1 >= text.length || text[end + 1] != '*')) {
                appendChunk(text.substring(i + 1, end), SpanStyle(fontStyle = FontStyle.Italic))
                i = end + 1
                continue
            }
        }
        appendChunk(text[i].toString())
        i++
    }
    return builder.toAnnotatedString()
}

// ---- Chat bubble -----------------------------------------------------------

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun ChatBubbleWithMenu(
    message: ChatMessage,
    isLastAssistant: Boolean,
    searchQuery: String,
    isCurrentMatch: Boolean,
    isSpeakingThisMessage: Boolean,
    translatedText: String?,
    isTranslating: Boolean,
    translationError: String?,
    translationTargetLabel: String,
    onSpeakMessage: () -> Unit,
    onStopSpeaking: () -> Unit,
    onTranslate: () -> Unit,
    onClearTranslation: () -> Unit,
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
    var showTranslation by remember(message.id, translatedText) {
        mutableStateOf(translatedText != null)
    }
    val isUser = message.role == "user"
    val timeLabel = remember(message.timestamp) {
        val pattern = if (DateUtils.isToday(message.timestamp)) "'Today', hh:mm a" else "dd MMM, hh:mm a"
        SimpleDateFormat(pattern, Locale.US).format(Date(message.timestamp))
    }
    val images = effectiveImages(message)

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Column(horizontalAlignment = if (isUser) Alignment.End else Alignment.Start) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isUser) colors.userBubble else colors.assistantBubble,
                border = BorderStroke(
                    width = if (isCurrentMatch) 1.5.dp else 0.5.dp,
                    color = if (isCurrentMatch) colors.primary else colors.divider.copy(alpha = 0.5f)
                ),
                modifier = Modifier.widthIn(max = 320.dp).combinedClickable(
                    onClick = { if (selectMode) selectMode = false },
                    onLongClick = { showMenu = true },
                )
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    if (message.attachmentName != null) {
                        Text(
                            "[${message.attachmentType ?: "file"}] ${message.attachmentName}",
                            fontSize = 11.sp, color = colors.primary,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    if (images.isNotEmpty()) {
                        Text(
                            if (images.size > 1) "Images attached (${images.size})" else "Image attached",
                            fontSize = 11.sp, color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                    val annotated = remember(message.text, searchQuery, colors.highlightBg) {
                        parseSimpleMarkdown(message.text, searchQuery, colors.highlightBg)
                    }
                    val bookStyle = TextStyle(
                        fontFamily = FontFamily.Serif,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        letterSpacing = 0.2.sp,
                        color = colors.onSurface,
                    )
                    if (selectMode) {
                        SelectionContainer {
                            Text(annotated, style = bookStyle)
                        }
                    } else {
                        Text(annotated, style = bookStyle)
                    }
                }
            }

            // Translated text card (shown below original bubble)
            if (translatedText != null && showTranslation) {
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceVariant,
                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.widthIn(max = 320.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Translate,
                                    null,
                                    tint = colors.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    "Translated • $translationTargetLabel",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.primary
                                )
                            }
                            Text(
                                "Hide",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurfaceVariant,
                                modifier = Modifier.clickable { showTranslation = false }
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            parseSimpleMarkdown(translatedText, searchQuery, colors.highlightBg),
                            style = TextStyle(
                                fontFamily = FontFamily.Serif,
                                fontSize = 14.sp,
                                lineHeight = 21.sp,
                                color = colors.onSurface,
                            )
                        )
                    }
                }
            }

            // If hidden but translation exists -> show tiny "Show translation" chip
            if (translatedText != null && !showTranslation) {
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.surfaceVariant,
                    modifier = Modifier.clickable { showTranslation = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Translate, null, modifier = Modifier.size(13.dp), tint = colors.primary)
                        Spacer(Modifier.width(4.dp))
                        Text("Show translation", fontSize = 11.sp, color = colors.primary)
                    }
                }
            }

            // Translation error (only for this bubble if error present & this is an assistant msg)
            if (translationError != null && !isUser && !isTranslating && translatedText == null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    translationError,
                    fontSize = 10.sp,
                    color = colors.danger,
                    modifier = Modifier.widthIn(max = 320.dp)
                )
            }

            // Per-message action row for assistant answers
            if (!isUser && message.text.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // ---- KEEP: Read aloud button below answer ----
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSpeakingThisMessage) colors.primary else colors.surfaceVariant,
                        modifier = Modifier.clickable {
                            if (isSpeakingThisMessage) onStopSpeaking() else onSpeakMessage()
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (isSpeakingThisMessage) Icons.Default.Stop else Icons.Default.VolumeUp,
                                contentDescription = if (isSpeakingThisMessage) "Stop reading" else "Read aloud",
                                modifier = Modifier.size(14.dp),
                                tint = if (isSpeakingThisMessage) Color.White else colors.primary
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isSpeakingThisMessage) "Stop" else "Read aloud",
                                fontSize = 11.sp,
                                color = if (isSpeakingThisMessage) Color.White else colors.primary
                            )
                        }
                    }

                    // ---- NEW: Translate button ----
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (translatedText != null) colors.primary.copy(alpha = 0.15f) else colors.surfaceVariant,
                        modifier = Modifier.clickable {
                            if (translatedText != null) {
                                showTranslation = !showTranslation
                            } else {
                                onTranslate()
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Translate,
                                contentDescription = "Translate",
                                modifier = Modifier.size(14.dp),
                                tint = colors.primary
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = when {
                                    isTranslating -> "Translating..."
                                    translatedText != null -> if (showTranslation) "Hide translation" else "Show translation"
                                    else -> "Translate"
                                },
                                fontSize = 11.sp,
                                color = colors.primary
                            )
                        }
                    }

                    if (isLastAssistant) {
                        Surface(
                            shape = RoundedCornerShape(10.dp), color = colors.surfaceVariant,
                            modifier = Modifier.clickable { onRegenerate() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Refresh, null, modifier = Modifier.size(14.dp), tint = colors.primary)
                                Spacer(Modifier.width(4.dp))
                                Text("Regenerate", fontSize = 11.sp, color = colors.primary)
                            }
                        }
                    }
                }
            }

            DropdownMenu(
                expanded = showMenu, onDismissRequest = { showMenu = false },
                containerColor = colors.surface
            ) {
                Text(
                    timeLabel, fontSize = 11.sp, color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
                DropdownMenuItem(
                    text = { Text("Copy", color = colors.onSurface) },
                    leadingIcon = { Icon(Icons.Default.ContentCopy, null, tint = colors.onSurface) },
                    onClick = { showMenu = false; onCopy(message.text) }
                )
                DropdownMenuItem(
                    text = { Text("Select text", color = colors.onSurface) },
                    leadingIcon = { Icon(Icons.Default.TextFields, null, tint = colors.onSurface) },
                    onClick = { showMenu = false; selectMode = true }
                )
                if (!isUser && message.text.isNotBlank()) {
                    DropdownMenuItem(
                        text = { Text(if (isSpeakingThisMessage) "Stop reading" else "Read aloud", color = colors.onSurface) },
                        leadingIcon = {
                            Icon(
                                if (isSpeakingThisMessage) Icons.Default.Stop else Icons.Default.VolumeUp,
                                null,
                                tint = colors.onSurface
                            )
                        },
                        onClick = {
                            showMenu = false
                            if (isSpeakingThisMessage) onStopSpeaking() else onSpeakMessage()
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                when {
                                    isTranslating -> "Translating..."
                                    translatedText != null -> "Hide translation"
                                    else -> "Translate"
                                },
                                color = colors.onSurface
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.Translate, null, tint = colors.onSurface) },
                        onClick = {
                            showMenu = false
                            if (translatedText != null) {
                                showTranslation = !showTranslation
                            } else {
                                onTranslate()
                            }
                        }
                    )
                    if (translatedText != null) {
                        DropdownMenuItem(
                            text = { Text("Remove translation", color = colors.onSurface) },
                            leadingIcon = { Icon(Icons.Default.Close, null, tint = colors.onSurface) },
                            onClick = { showMenu = false; onClearTranslation() }
                        )
                    }
                }
                if (isUser) {
                    DropdownMenuItem(
                        text = { Text("Edit message", color = colors.onSurface) },
                        leadingIcon = { Icon(Icons.Default.Edit, null, tint = colors.onSurface) },
                        onClick = { showMenu = false; onEditUserPrompt() }
                    )
                }
                DropdownMenuItem(
                    text = { Text("Share prompt", color = colors.onSurface) },
                    leadingIcon = { Icon(Icons.Default.Share, null, tint = colors.onSurface) },
                    onClick = { showMenu = false; onShare(message.text) }
                )
                DropdownMenuItem(
                    text = { Text("Copy full chat", color = colors.onSurface) },
                    leadingIcon = { Icon(Icons.Default.FileCopy, null, tint = colors.onSurface) },
                    onClick = { showMenu = false; onCopyFullChat() }
                )
                DropdownMenuItem(
                    text = { Text("Share full chat", color = colors.onSurface) },
                    leadingIcon = { Icon(Icons.Default.IosShare, null, tint = colors.onSurface) },
                    onClick = { showMenu = false; onShareFullChat() }
                )
            }
        }
    }
}

// ---- Drawer (with working Images & Library tabs) ---------------------------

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
    onSelectPreset: (String) -> Unit,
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

    val allImages = remember(state.sessions) {
        val list = mutableListOf<Triple<ChatSession, ChatMessage, String>>()
        state.sessions.forEach { s ->
            s.messages.forEach { m ->
                effectiveImages(m).forEach { b64 ->
                    list.add(Triple(s, m, b64))
                }
            }
        }
        list
    }

    ModalDrawerSheet(drawerContainerColor = colors.background, modifier = Modifier.width(310.dp)) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Ayqoryn", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = colors.onBackground)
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

            // Tabs: Chats / Images / Library
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "Chats" to "Chats",
                    "Images" to "Images",
                    "Library" to "Library"
                ).forEach { (tab, label) ->
                    val selected = state.selectedDrawerTab == tab
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) colors.primary else colors.chipBg,
                        modifier = Modifier.weight(1f).clickable { onSelectTab(tab) }
                    ) {
                        Text(
                            label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (selected) Color.White else colors.onBackground,
                            modifier = Modifier.padding(vertical = 8.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            when (state.selectedDrawerTab) {
                "Images" -> {
                    Text(
                        "All Images (${allImages.size})",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                    if (allImages.isEmpty()) {
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 16.dp),
                            contentAlignment = Alignment.TopStart
                        ) {
                            Text("No images attached in any chat yet.", fontSize = 12.sp, color = colors.onSurfaceVariant)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(allImages.size) { index ->
                                val (session, _, _) = allImages[index]
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = colors.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth().clickable { onSelectSession(session.id) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.PhotoLibrary, null, tint = colors.primary, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(session.title, fontSize = 12.sp, color = colors.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("Tap to open chat", fontSize = 10.sp, color = colors.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                "Library" -> {
                    Text(
                        "Presets Library",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(DEFAULT_PRESETS, key = { it.id }) { preset ->
                            val isActive = state.activePresetId == preset.id
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isActive) colors.userBubble else colors.surfaceVariant,
                                border = BorderStroke(1.dp, if (isActive) colors.primary else colors.divider),
                                modifier = Modifier.fillMaxWidth().clickable { onSelectPreset(preset.id) }
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        preset.label,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp,
                                        color = colors.onSurface
                                    )
                                    if (preset.systemPrompt.isNotBlank()) {
                                        Text(
                                            preset.systemPrompt,
                                            fontSize = 11.sp,
                                            color = colors.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else {
                                        Text("Default assistant mode", fontSize = 11.sp, color = colors.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = colors.divider)
                    Text("Notebooks", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.onSurfaceVariant)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = state.activeNotebookFilter == null,
                            onClick = { onSelectNotebook(null) },
                            label = { Text("All") }
                        )
                        state.notebooks.forEach { nb ->
                            FilterChip(
                                selected = state.activeNotebookFilter == nb,
                                onClick = { onSelectNotebook(nb) },
                                label = { Text(nb) }
                            )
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
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 16.dp),
                            contentAlignment = Alignment.TopStart
                        ) {
                            Text(
                                text = if (state.activeNotebookFilter == null) "No chats yet."
                                else "No chats in \"${state.activeNotebookFilter}\" yet.\nTap New chat or move a chat here.",
                                fontSize = 12.sp, color = colors.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            items(filteredSessions, key = { it.id }) { session ->
                                var showNbMenu by remember(session.id) { mutableStateOf(false) }
                                val isSelected = session.id == state.activeSessionId
                                Column(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) colors.userBubble else Color.Transparent)
                                        .clickable { onSelectSession(session.id) }
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        val titleAnnotated = remember(session.title, state.searchQuery, colors.highlightBg) {
                                            parseSimpleMarkdown(session.title, state.searchQuery, colors.highlightBg)
                                        }
                                        Text(
                                            titleAnnotated, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = colors.onBackground, modifier = Modifier.weight(1f)
                                        )
                                        IconButton(
                                            onClick = { onTogglePin(session.id) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (session.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                                contentDescription = "Pin chat",
                                                tint = if (session.isPinned) colors.primary else colors.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Box {
                                        Text(
                                            session.notebook ?: "No notebook", fontSize = 11.sp,
                                            color = colors.primary,
                                            modifier = Modifier.clip(RoundedCornerShape(6.dp))
                                                .clickable { showNbMenu = true }
                                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                        )
                                        DropdownMenu(
                                            expanded = showNbMenu,
                                            onDismissRequest = { showNbMenu = false },
                                            containerColor = colors.surface
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Unassigned", color = colors.onSurface) },
                                                onClick = { showNbMenu = false; onMoveSessionToNotebook(session.id, null) }
                                            )
                                            state.notebooks.forEach { nb ->
                                                DropdownMenuItem(
                                                    text = { Text(nb, color = colors.onSurface) },
                                                    onClick = { showNbMenu = false; onMoveSessionToNotebook(session.id, nb) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = colors.divider)
            Row(
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenSettings).padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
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
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick).padding(vertical = 10.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = colors.onBackground)
        Spacer(Modifier.width(12.dp))
        Text(label, fontSize = 14.sp, color = colors.onBackground)
    }
}

// ---- Settings sheet (Single LazyColumn: crash-free) ------------------------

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
    onToggleDarkMode: () -> Unit,
    onSetMode: (String) -> Unit,
    onSetPreset: (String) -> Unit,
    onOpenDownloadModel: () -> Unit,
    onSetTranslationLang: (String) -> Unit,
    onToggleAutoTranslate: (Boolean) -> Unit,
) {
    val colors = LocalAeroColors.current
    val totalMessages = state.sessions.sumOf { it.messages.size }
    val totalChats = state.sessions.size

    val translationLangs = listOf(
        "bn" to "Bangla",
        "en" to "English",
        "hi" to "Hindi",
        "ur" to "Urdu",
        "ar" to "Arabic",
        "fr" to "French",
        "es" to "Spanish",
        "de" to "German",
        "zh" to "Chinese",
        "ja" to "Japanese",
    )

    LazyColumn(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        contentPadding = PaddingValues(vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Settings & History", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = colors.onBackground)
                TextButton(onClick = onOpenApiSettings) { Text("API Settings") }
            }
        }

        item {
            Text("AI Mode", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.onSurfaceVariant)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModeChip("Online BYOK", state.mode == "ONLINE") { onSetMode("ONLINE") }
                ModeChip("Offline BYOM", state.mode == "OFFLINE") { onSetMode("OFFLINE") }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Book Theme", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.onBackground)
                    Text(
                        if (state.isDarkMode) "Warm brown-black (Night)" else "Warm paper (Day)",
                        fontSize = 11.sp, color = colors.onSurfaceVariant
                    )
                }
                Switch(checked = state.isDarkMode, onCheckedChange = { onToggleDarkMode() })
            }
        }

        if (state.mode == "OFFLINE") {
            item {
                OutlinedButton(
                    onClick = onOpenDownloadModel,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) { Text("Download Offline Model") }
            }
        }

        item {
            Text("Presets", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.onSurfaceVariant)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DEFAULT_PRESETS.forEach { p ->
                    FilterChip(
                        selected = state.activePresetId == p.id,
                        onClick = { onSetPreset(p.id) },
                        label = { Text(p.label, fontSize = 12.sp) }
                    )
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(12.dp), color = colors.surfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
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
        }

        item {
            Text("TTS Language", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.onSurfaceVariant)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("en-US" to "English", "bn-BD" to "Bangla", "hi-IN" to "Hindi").forEach { (tag, label) ->
                    FilterChip(
                        selected = state.ttsLanguage == tag,
                        onClick = { onSetTtsLanguage(tag) },
                        label = { Text(label, fontSize = 12.sp) }
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Live Voice Conversation", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.onBackground)
                    Text("Hands-free auto-listen & auto-send after TTS", fontSize = 11.sp, color = colors.onSurfaceVariant)
                }
                Switch(checked = state.voiceConversationMode, onCheckedChange = { onToggleVoiceConversation() })
            }
        }

        // ---- NEW: Hybrid Translation section ----
        item {
            Spacer(Modifier.height(4.dp))
            Text("Translation", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                translationLangs.forEach { (code, label) ->
                    FilterChip(
                        selected = state.translationTargetLang.equals(code, ignoreCase = true),
                        onClick = { onSetTranslationLang(code) },
                        label = { Text(label, fontSize = 12.sp) }
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto-translate answers", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.onBackground)
                    Text(
                        "Uses ${if (state.mode == "ONLINE") "API" else "ML Kit (offline)"} to translate every answer",
                        fontSize = 11.sp, color = colors.onSurfaceVariant
                    )
                }
                Switch(checked = state.autoTranslateAssistant, onCheckedChange = { onToggleAutoTranslate(it) })
            }
        }

        item {
            Spacer(Modifier.height(2.dp))
            Text("Chat History", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.onSurfaceVariant)
        }

        items(state.sessions, key = { it.id }) { s ->
            Surface(
                shape = RoundedCornerShape(12.dp), color = colors.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.clickable { onSelectSession(s.id) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.title, fontWeight = FontWeight.SemiBold, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, color = colors.onSurface)
                        val nbLabel = s.notebook?.let { " • $it" } ?: ""
                        Text("${s.messages.size} messages$nbLabel", fontSize = 11.sp, color = colors.onSurfaceVariant)
                    }
                    IconButton(onClick = { onTogglePin(s.id) }) {
                        Icon(
                            if (s.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = "Pin",
                            tint = if (s.isPinned) colors.primary else colors.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onDeleteSession(s.id) }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = colors.danger)
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(onClick = onClearAll, modifier = Modifier.fillMaxWidth()) {
                Text("Clear All History", color = colors.danger)
            }
            Spacer(Modifier.height(20.dp))
        }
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
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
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
                            label = { Text(p, maxLines = 1) }
                        )
                    }
                }
                OutlinedTextField(
                    value = apiKey, onValueChange = { apiKey = it },
                    label = { Text("API Key") },
                    singleLine = true,
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = { TextButton(onClick = { showKey = !showKey }) { Text(if (showKey) "Hide" else "Show") } },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = modelName, onValueChange = { modelName = it },
                    label = { Text("Model Name") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = baseUrl, onValueChange = { baseUrl = it },
                    label = { Text("Base URL") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        ApiConfig(
                            provider = provider,
                            apiKey = apiKey.trim(),
                            modelName = modelName.trim().ifBlank { DEFAULT_GEMINI_MODEL },
                            baseUrl = baseUrl.trim().ifBlank { "https://generativelanguage.googleapis.com" }
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.primary)
            ) { Text("Save") }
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
