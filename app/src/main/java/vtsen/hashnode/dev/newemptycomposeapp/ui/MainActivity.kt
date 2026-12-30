package vtsen.hashnode.dev.newemptycomposeapp.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

enum class AppMode { ONLINE_BYOK, OFFLINE_BYOM }
enum class ProviderType(val label: String, val defaultUrl: String, val defaultModel: String, val keyUrl: String) {
    GEMINI("Gemini", "https://generativelanguage.googleapis.com/v1beta", "gemini-2.5-flash", "https://aistudio.google.com/apikey"),
    GROQ("Groq", "https://api.groq.com/openai/v1", "llama-3.3-70b-versatile", "https://console.groq.com/keys"),
    OPENROUTER("OpenRouter", "https://openrouter.ai/api/v1", "openrouter/free", "https://openrouter.ai/keys"),
    CUSTOM("Custom", "https://api.openai.com/v1", "gpt-4o-mini", "https://platform.openai.com/api-keys")
}

data class ChatMessage(val text: String, val fromUser: Boolean, val isError: Boolean = false)

data class UiState(
    val mode: AppMode = AppMode.ONLINE_BYOK,
    val provider: ProviderType = ProviderType.GEMINI,
    val baseUrl: String = ProviderType.GEMINI.defaultUrl,
    val modelName: String = ProviderType.GEMINI.defaultModel,
    val apiKey: String = "",
    val offlineStatus: String = "কোনো অফলাইন মডেল লোড করা নেই",
    val isBusy: Boolean = false,
    val messages: List<ChatMessage> = emptyList()
)

class AeroViewModel : ViewModel() {
    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state

    private var llmInference: LlmInference? = null
    private val httpClient = OkHttpClient.Builder()
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    fun loadPrefs(context: Context) {
        val p = context.getSharedPreferences("aerollm_prefs", Context.MODE_PRIVATE)
        val prov = runCatching { ProviderType.valueOf(p.getString("provider", "GEMINI") ?: "GEMINI") }
            .getOrDefault(ProviderType.GEMINI)
        _state.update {
            it.copy(
                provider = prov,
                baseUrl = p.getString("base_url", prov.defaultUrl) ?: prov.defaultUrl,
                modelName = p.getString("model", prov.defaultModel) ?: prov.defaultModel,
                apiKey = p.getString("api_key", "") ?: ""
            )
        }
    }

    fun savePrefs(context: Context, provider: ProviderType, baseUrl: String, model: String, apiKey: String) {
        val p = context.getSharedPreferences("aerollm_prefs", Context.MODE_PRIVATE)
        p.edit()
            .putString("provider", provider.name)
            .putString("base_url", baseUrl.trim())
            .putString("model", model.trim())
            .putString("api_key", apiKey.trim())
            .apply()
        _state.update {
            it.copy(provider = provider, baseUrl = baseUrl.trim(), modelName = model.trim(), apiKey = apiKey.trim())
        }
    }

    fun setMode(mode: AppMode) {
        _state.update { it.copy(mode = mode) }
    }

    fun importOfflineModel(context: Context, uri: Uri) {
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, offlineStatus = "ফাইল যাচাই হচ্ছে...") }
            val resultMessage = withContext(Dispatchers.IO) {
                val modelDir = File(context.cacheDir, "models").apply {
                    deleteRecursively()
                    mkdirs()
                }
                val name = queryDisplayName(context, uri) ?: "model.bin"
                val ext = name.substringAfterLast('.', "").lowercase()

                if (ext != "task" && ext != "bin") {
                    modelDir.deleteRecursively()
                    return@withContext "এই ফাইল (.$ext) সরাসরি MediaPipe-এ চলবে না। .task বা .bin ব্যবহার করুন; ক্যাশ পরিষ্কার করা হয়েছে।"
                }

                runCatching {
                    llmInference?.close()
                    llmInference = null

                    val target = File(modelDir, "active.$ext")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        target.outputStream().use { out -> input.copyTo(out) }
                    } ?: error("ফাইল খোলা যাচ্ছে না")

                    val options = LlmInference.LlmInferenceOptions.builder()
                        .setModelPath(target.absolutePath)
                        .setMaxTokens(1024)
                        .build()
                    llmInference = LlmInference.createFromOptions(context, options)
                    "লোড হয়েছে: $name"
                }.getOrElse { e ->
                    modelDir.deleteRecursively()
                    "লোড ব্যর্থ: ${e.message ?: "অজানা ত্রুটি"}"
                }
            }
            _state.update { it.copy(isBusy = false, offlineStatus = resultMessage) }
        }
    }

    fun sendMessage(promptText: String) {
        val prompt = promptText.trim()
        if (prompt.isEmpty() || _state.value.isBusy) return

        val current = _state.value
        _state.update {
            it.copy(
                isBusy = true,
                messages = it.messages + ChatMessage(prompt, fromUser = true) + ChatMessage("", fromUser = false)
            )
        }

        viewModelScope.launch {
            val reply = withContext(Dispatchers.IO) {
                when (current.mode) {
                    AppMode.OFFLINE_BYOM -> runOffline(prompt)
                    AppMode.ONLINE_BYOK -> runOnline(current, prompt)
                }
            }
            _state.update { s ->
                val updated = s.messages.toMutableList()
                if (updated.isNotEmpty()) {
                    val isErr = reply.startsWith("ত্রুটি:")
                    updated[updated.lastIndex] = ChatMessage(reply, fromUser = false, isError = isErr)
                }
                s.copy(isBusy = false, messages = updated)
            }
        }
    }

    private fun runOffline(prompt: String): String {
        val engine = llmInference ?: return "ত্রুটি: আগে অফলাইন .task/.bin মডেল লোড করুন।"
        return runCatching { engine.generateResponse(prompt) }
            .getOrElse { "ত্রুটি: ${it.message ?: "অফলাইন জেনারেশন ব্যর্থ"}" }
    }

    private fun runOnline(state: UiState, prompt: String): String {
        if (state.apiKey.isBlank()) return "ত্রুটি: Settings থেকে API Key দিন।"
        return try {
            val request = if (state.provider == ProviderType.GEMINI) {
                val url = "${state.baseUrl.trimEnd('/')}/models/${state.modelName}:generateContent?key=${state.apiKey}"
                val bodyJson = JSONObject().put(
                    "contents",
                    JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt))))
                )
                Request.Builder().url(url)
                    .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                    .build()
            } else {
                val url = "${state.baseUrl.trimEnd('/')}/chat/completions"
                val bodyJson = JSONObject()
                    .put("model", state.modelName)
                    .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", prompt)))
                Request.Builder().url(url)
                    .addHeader("Authorization", "Bearer ${state.apiKey}")
                    .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                    .build()
            }

            httpClient.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) return "ত্রুটি: HTTP ${resp.code} - $raw"
                if (state.provider == ProviderType.GEMINI) {
                    JSONObject(raw)
                        .optJSONArray("candidates")?.optJSONObject(0)
                        ?.optJSONObject("content")?.optJSONArray("parts")?.optJSONObject(0)
                        ?.optString("text") ?: raw
                } else {
                    JSONObject(raw)
                        .optJSONArray("choices")?.optJSONObject(0)
                        ?.optJSONObject("message")?.optString("content") ?: raw
                }
            }
        } catch (e: Exception) {
            "ত্রুটি: ${e.message ?: "নেটওয়ার্ক সমস্যা"}"
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) return cursor.getString(idx)
        }
        return uri.lastPathSegment
    }

    override fun onCleared() {
        llmInference?.close()
        super.onCleared()
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    AeroChatScreen()
                }
            }
        }
    }
}

@Composable
fun AeroChatScreen(vm: AeroViewModel = viewModel()) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val state by vm.state.collectAsState()

    var input by remember { mutableStateOf("") }
    var showSettings by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { vm.loadPrefs(context) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) vm.importOfflineModel(context, uri)
    }

    Column(modifier = Modifier.fillMaxSize().systemBarsPadding().padding(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = state.mode == AppMode.ONLINE_BYOK,
                onClick = { vm.setMode(AppMode.ONLINE_BYOK) },
                label = { Text("Online BYOK") }
            )
            FilterChip(
                selected = state.mode == AppMode.OFFLINE_BYOM,
                onClick = { vm.setMode(AppMode.OFFLINE_BYOM) },
                label = { Text("Offline BYOM") }
            )
            Spacer(Modifier.weight(1f))
            OutlinedButton(onClick = { showSettings = true }) { Text("API Key") }
        }

        if (state.mode == AppMode.OFFLINE_BYOM) {
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { picker.launch(arrayOf("*/*")) },
                enabled = !state.isBusy,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Model ফাইল নির্বাচন (.task / .bin / .gguf)") }
            Text(state.offlineStatus, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.messages) { msg ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (msg.fromUser) Alignment.End else Alignment.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            msg.isError -> MaterialTheme.colorScheme.errorContainer
                            msg.fromUser -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            text = if (msg.text.isEmpty() && !msg.fromUser && state.isBusy) "ভাবছি..." else msg.text,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    if (!msg.fromUser && msg.text.isNotEmpty()) {
                        TextButton(onClick = { clipboard.setText(AnnotatedString(msg.text)) }) {
                            Text("Copy")
                        }
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("মেসেজ লিখুন...") }
            )
            Button(
                onClick = {
                    vm.sendMessage(input)
                    input = ""
                },
                enabled = !state.isBusy && input.isNotBlank()
            ) { Text("Send") }
        }
    }

    if (showSettings) {
        var selectedProv by remember { mutableStateOf(state.provider) }
        var baseUrl by remember { mutableStateOf(state.baseUrl) }
        var model by remember { mutableStateOf(state.modelName) }
        var apiKey by remember { mutableStateOf(state.apiKey) }

        AlertDialog(
            onDismissRequest = { showSettings = false },
            title = { Text("BYOK Settings") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        ProviderType.entries.take(3).forEach { p ->
                            FilterChip(
                                selected = selectedProv == p,
                                onClick = {
                                    selectedProv = p
                                    baseUrl = p.defaultUrl
                                    model = p.defaultModel
                                },
                                label = { Text(p.label) }
                            )
                        }
                    }
                    OutlinedTextField(value = baseUrl, onValueChange = { baseUrl = it }, label = { Text("Base URL") })
                    OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Model") })
                    OutlinedTextField(value = apiKey, onValueChange = { apiKey = it }, label = { Text("API Key") })
                    TextButton(onClick = {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(selectedProv.keyUrl)))
                    }) { Text("ফ্রি API Key নিন (${selectedProv.label})") }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.savePrefs(context, selectedProv, baseUrl, model, apiKey)
                    showSettings = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSettings = false }) { Text("Cancel") }
            }
        )
    }
}

