package vtsen.hashnode.dev.newemptycomposeapp.ui

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import java.io.File
import java.util.concurrent.Executors
import kotlinx.coroutines.*

private const val MAX_TOKENS = 1024        // prompt + reply
private const val RESERVED_FOR_REPLY = 256

private val Palette = darkColorScheme(
    primary = Color(0xFF9CC2FF),
    onPrimary = Color(0xFF06264D),
    primaryContainer = Color(0xFF274672),
    onPrimaryContainer = Color(0xFFDCE8FF),
    background = Color(0xFF10131A),
    surface = Color(0xFF10131A),
    surfaceVariant = Color(0xFF222936),
    onSurfaceVariant = Color(0xFFDDE2EC),
)

enum class Status(val color: Color) {
    IDLE(Color(0xFFB0B8C8)),
    LOADING(Color(0xFFFFC66D)),
    READY(Color(0xFF7FD99A)),
    ERROR(Color(0xFFFF8A80)),
}

data class Message(val text: String, val fromUser: Boolean, val isError: Boolean = false)

class ChatViewModel(app: Application) : AndroidViewModel(app) {
    // Every native call runs on this one thread, so load, generate and close never overlap.
    private val executor = Executors.newSingleThreadExecutor()
    private val llmThread = executor.asCoroutineDispatcher()
    private var llm: LlmInference? = null // touch only on llmThread
    private var modelName = ""
    private val prefs = app.getSharedPreferences("crash_guard", Context.MODE_PRIVATE)

    var status by mutableStateOf(Status.IDLE)
        private set
    var statusText by mutableStateOf("Model Not Loaded")
        private set
    var ready by mutableStateOf(false)
        private set
    var thinking by mutableStateOf(false)
        private set
    val messages = mutableStateListOf<Message>()

    init {
        // Native crashes can't be caught. A leftover flag means the last run died mid-task.
        if (prefs.getBoolean("busy", false)) {
            prefs.edit().putBoolean("busy", false).apply()
            show(Status.ERROR, "Model Not Loaded. The app closed while running the last model; try a smaller or different one.")
        }
    }

    private fun show(newStatus: Status, text: String) {
        status = newStatus
        statusText = text
    }

    private fun <T> guarded(block: () -> T): T {
        prefs.edit().putBoolean("busy", true).commit()
        try {
            return block()
        } finally {
            prefs.edit().putBoolean("busy", false).commit()
        }
    }

    fun load(uri: Uri) {
        if (status == Status.LOADING || thinking) return
        show(Status.LOADING, "Loading Model...")
        ready = false
        viewModelScope.launch {
            try {
                val name = withContext(llmThread) { openModel(uri) }
                show(Status.READY, "Offline Ready: $name")
            } catch (e: CancellationException) {
                throw e
            } catch (e: OutOfMemoryError) {
                show(Status.ERROR, "Out of memory. Try a smaller int4 model.")
            } catch (e: Throwable) {
                show(Status.ERROR, "Load failed: ${e.message ?: e.javaClass.simpleName}")
            }
            ready = withContext(llmThread) { llm != null }
        }
    }

    private fun openModel(uri: Uri): String {
        val app = getApplication<Application>()
        val columns = arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        val (name, size) = app.contentResolver.query(uri, columns, null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0).orEmpty() to c.getLong(1) else null
        } ?: error("Can't read that file.")

        val ext = name.substringAfterLast('.', "").lowercase()
        require(ext == "bin" || ext == "task") { "Pick a .bin or .task file." }

        val memory = ActivityManager.MemoryInfo()
        app.getSystemService(ActivityManager::class.java).getMemoryInfo(memory)
        require(size < memory.totalMem * 0.6) { "This model is too large for your phone's RAM." }

        // Free the old model and its copy first.
        runCatching { llm?.close() }
        llm = null
        val dir = File(app.cacheDir, "models").apply { deleteRecursively(); mkdirs() }
        check(size < dir.usableSpace) { "Not enough free storage to copy the model." }

        val file = File(dir, "model.$ext")
        try {
            app.contentResolver.openInputStream(uri).use { input ->
                requireNotNull(input) { "Can't open that file." }
                file.outputStream().use { input.copyTo(it, 1 shl 20) }
            }
            validate(file, ext)
            val options = LlmInference.LlmInferenceOptions.builder()
                .setModelPath(file.absolutePath)
                .setMaxTokens(MAX_TOKENS)
                .build()
            llm = guarded { LlmInference.createFromOptions(app, options) }
        } catch (e: Throwable) {
            file.delete()
            throw e
        }
        modelName = name
        return name
    }

    // Reject obviously wrong files before native code sees them.
    private fun validate(file: File, ext: String) {
        require(file.length() > 1_000_000) { "File is too small to be a model. Download it again." }
        val head = ByteArray(4)
        file.inputStream().use { it.read(head) }
        val magic = String(head, Charsets.ISO_8859_1)
        require(magic != "GGUF") { "GGUF files don't work with MediaPipe." }
        require(ext != "task" || magic.startsWith("PK")) {
            "Not an Android .task bundle (it may be web-only or corrupt)."
        }
    }

    fun send(text: String) {
        val prompt = text.trim()
        if (!ready || thinking || prompt.isEmpty()) return
        messages += Message(prompt, fromUser = true)
        thinking = true
        viewModelScope.launch {
            val reply = try {
                Message(withContext(llmThread) { generate(prompt) }, fromUser = false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: OutOfMemoryError) {
                Message("Out of memory. Try a shorter message or a smaller model.", false, true)
            } catch (e: Throwable) {
                Message("Generation failed: ${e.message ?: e.javaClass.simpleName}", false, true)
            }
            messages += reply
            thinking = false
        }
    }

    private fun generate(prompt: String): String {
        val model = checkNotNull(llm) { "Model Not Loaded" }
        // Gemma .bin files need the chat template added; .task bundles are sent the raw text.
        val input = if (modelName.endsWith(".bin", true) && modelName.contains("gemma", true)) {
            "<start_of_turn>user\n$prompt<end_of_turn>\n<start_of_turn>model\n"
        } else prompt
        require(model.sizeInTokens(input) <= MAX_TOKENS - RESERVED_FOR_REPLY) { "Message is too long." }
        return guarded { model.generateResponse(input) }.trim()
    }

    override fun onCleared() {
        executor.execute { runCatching { llm?.close() } }
        executor.shutdown()
    }
}

class MainActivity : ComponentActivity() {
    private val viewModel: ChatViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = Palette) {
                Surface(Modifier.fillMaxSize()) { ChatScreen(viewModel) }
            }
        }
    }
}

@Composable
fun ChatScreen(vm: ChatViewModel) {
    var input by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(vm::load)
    }

    LaunchedEffect(vm.messages.size, vm.thinking) {
        val count = vm.messages.size + if (vm.thinking) 1 else 0
        if (count > 0) listState.animateScrollToItem(count - 1)
    }

    Column(
        modifier = Modifier.fillMaxSize().systemBarsPadding().imePadding().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Button(
            onClick = { picker.launch(arrayOf("*/*")) },
            enabled = vm.status != Status.LOADING && !vm.thinking,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Load Model (.bin/.task)") }

        Text(vm.statusText, color = vm.status.color, style = MaterialTheme.typography.labelLarge)
        if (vm.status == Status.LOADING) LinearProgressIndicator(Modifier.fillMaxWidth())
        HorizontalDivider()

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            state = listState,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(vm.messages) { Bubble(it) }
            if (vm.thinking) item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Thinking...")
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Message") },
                maxLines = 4,
            )
            Button(
                onClick = { vm.send(input); input = "" },
                enabled = vm.ready && !vm.thinking && input.isNotBlank(),
            ) { Text("Send") }
        }
    }
}

@Composable
fun Bubble(message: Message) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (message.fromUser) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = when {
                message.isError -> colors.errorContainer
                message.fromUser -> colors.primaryContainer
                else -> colors.surfaceVariant
            },
            modifier = Modifier.widthIn(max = 320.dp),
        ) {
            SelectionContainer {
                Text(message.text, Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
            }
        }
    }
}
