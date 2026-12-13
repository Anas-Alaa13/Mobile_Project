package com.example.mobileproject.ui.assistant

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.mobileproject.agent.AssistantViewModel
import com.example.mobileproject.agent.UiMessage
import com.example.mobileproject.ui.theme.TodoAppTheme

// Test tags (used by the Compose UI tests).
const val TAG_INPUT = "assistant_input"
const val TAG_LOADING = "assistant_loading"
const val TAG_MESSAGES = "assistant_messages"
const val TAG_EMPTY = "assistant_empty"
const val DESC_SEND = "Send"

// Example prompts shown on the empty state; tapping one sends it directly.
internal val ExamplePrompts = listOf(
    "Add a task to study Android",
    "Show me my active tasks",
    "Mark my study task as done"
)

private val MaxBubbleWidth = 320.dp

/**
 * Stateful entry point used by AppNavigation.
 * It only connects the ViewModel's StateFlows to the UI and owns the top bar;
 * everything else is drawn by [AssistantContent].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantScreen(
    viewModel: AssistantViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Lifecycle-aware: collection stops while the app is in the background.
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Assistant") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = viewModel::clear,
                        enabled = messages.isNotEmpty() || isLoading
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = "Clear conversation")
                    }
                }
            )
        }
    ) { innerPadding ->
        AssistantContent(
            messages = messages,
            isLoading = isLoading,
            onSend = viewModel::send,
            // consumeWindowInsets: the Scaffold already handled the system bars,
            // so imePadding() inside the content must not add them a second time.
            modifier = Modifier
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        )
    }
}

/**
 * Stateless chat UI (State Hoisting): it receives plain state + callbacks and
 * never touches the ViewModel, so it is easy to preview and to test.
 */
@Composable
fun AssistantContent(
    messages: List<UiMessage>,
    isLoading: Boolean,
    onSend: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // UI-only state: the text being typed (survives rotation).
    var input by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()

    // The loading bubble is an extra last item, so it is scrolled into view too.
    val itemCount = messages.size + if (isLoading) 1 else 0
    LaunchedEffect(itemCount) {
        if (itemCount > 0) listState.animateScrollToItem(itemCount - 1)
    }

    val canSend = input.isNotBlank() && !isLoading
    val submit = {
        if (canSend) {
            onSend(input.trim())
            input = ""
        }
    }

    // imePadding: lifts the input above the keyboard.
    Column(modifier = modifier.fillMaxSize().imePadding()) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (messages.isEmpty() && !isLoading) {
                EmptyState(onExampleClick = onSend)
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize().testTag(TAG_MESSAGES),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(messages) { _, message -> MessageBubble(message) }
                    if (isLoading) item { LoadingBubble() }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f).testTag(TAG_INPUT),
                placeholder = { Text("Ask the assistant…") },
                maxLines = 4,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { submit() })
            )
            IconButton(onClick = { submit() }, enabled = canSend) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = DESC_SEND)
            }
        }
    }
}

@Composable
private fun MessageBubble(message: UiMessage) {
    // Every colour comes from the Theme, so light/dark mode works automatically.
    val colors = MaterialTheme.colorScheme
    val (container, content) = when {
        message.isError -> colors.errorContainer to colors.onErrorContainer
        message.fromUser -> colors.primaryContainer to colors.onPrimaryContainer
        else -> colors.surfaceVariant to colors.onSurfaceVariant
    }
    val shape = RoundedCornerShape(
        topStart = 16.dp,
        topEnd = 16.dp,
        bottomStart = if (message.fromUser) 16.dp else 4.dp,
        bottomEnd = if (message.fromUser) 4.dp else 16.dp
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(color = container, contentColor = content, shape = shape) {
            Text(
                text = message.text,
                modifier = Modifier
                    .widthIn(max = MaxBubbleWidth)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun LoadingBubble() {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(16.dp)
        ) {
            CircularProgressIndicator(
                modifier = Modifier
                    .padding(14.dp)
                    .size(20.dp)
                    .testTag(TAG_LOADING)
                    .semantics { contentDescription = "Assistant is thinking" },
                strokeWidth = 2.dp
            )
        }
    }
}

@Composable
private fun EmptyState(onExampleClick: (String) -> Unit) {
    // verticalScroll keeps everything reachable when the keyboard shrinks the area.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
            .testTag(TAG_EMPTY),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = null,
            modifier = Modifier.size(56.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Hi! I can manage your tasks for you.",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Try one of these:",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        ExamplePrompts.forEach { prompt ->
            SuggestionChip(
                onClick = { onExampleClick(prompt) },
                label = { Text(prompt) },
                modifier = Modifier.padding(vertical = 2.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Previews (use these for the PR screenshots)
// ---------------------------------------------------------------------------

@Preview(name = "Empty", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun EmptyPreview() {
    TodoAppTheme { AssistantContent(emptyList(), false, {}) }
}

@Preview(name = "Conversation", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun ConversationPreview() {
    TodoAppTheme {
        AssistantContent(
            messages = listOf(
                UiMessage("Add a task to study Android with high priority", fromUser = true),
                UiMessage("Done! I added \"Study Android\" with high priority.", fromUser = false),
                UiMessage("Show me my active tasks", fromUser = true),
                UiMessage("You have 1 active task: Study Android (High).", fromUser = false)
            ),
            isLoading = false,
            onSend = {}
        )
    }
}

@Preview(name = "Error", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun ErrorPreview() {
    TodoAppTheme {
        AssistantContent(
            messages = listOf(
                UiMessage("Delete all completed tasks", fromUser = true),
                UiMessage("Network error. Please try again.", fromUser = false, isError = true)
            ),
            isLoading = false,
            onSend = {}
        )
    }
}

@Preview(name = "Loading", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun LoadingPreview() {
    TodoAppTheme {
        AssistantContent(
            messages = listOf(UiMessage("Show me my active tasks", fromUser = true)),
            isLoading = true,
            onSend = {}
        )
    }
}
