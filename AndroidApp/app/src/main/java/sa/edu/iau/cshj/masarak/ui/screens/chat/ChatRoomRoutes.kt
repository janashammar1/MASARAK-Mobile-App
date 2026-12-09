
package sa.edu.iau.cshj.masarak.ui.screens.chat

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import sa.edu.iau.cshj.masarak.data.dao.ChatInboxRow
import sa.edu.iau.cshj.masarak.data.entity.MessageAttachmentEntity
import androidx.compose.ui.res.stringResource
import sa.edu.iau.cshj.masarak.R
import sa.edu.iau.cshj.masarak.ui.components.retainLocalDocument
import sa.edu.iau.cshj.masarak.ui.components.readLocalDocumentDetails
import sa.edu.iau.cshj.masarak.ui.components.BottomBarItem
import sa.edu.iau.cshj.masarak.ui.viewmodel.ChatViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal fun chatTime(time: Long): String {
    return SimpleDateFormat(
        "dd MMM HH:mm",
        Locale.ENGLISH
    ).format(Date(time))
}

private fun ChatInboxRow.toUi(): ChatConversation {
    return ChatConversation(
        conversationId = conversationId.toString(),
        initials = fullName.trim()
            .split(Regex("\\s+"))
            .take(2)
            .mapNotNull { it.firstOrNull() }
            .joinToString("")
            .uppercase(),
        name = fullName,
        role = when (role.trim().lowercase()) {
            "field", "field supervisor" -> "Field Supervisor"
            "academic", "academic supervisor" -> "Academic Supervisor"
            else -> "Student"
        },
        lastMessage = lastMessage ?: if (lastSentAt != null) {
            "Attachment"
        } else {
            "Start a conversation"
        },
        time = lastSentAt?.let(::chatTime).orEmpty(),
        unreadCount = unreadCount,
        isAcademic = role.trim()
            .lowercase()
            .startsWith("academic"),
        isFieldSupervisor = role.trim()
            .lowercase()
            .startsWith("field")
    )
}

@Composable
fun RoomChatRoute(
    vm: ChatViewModel,
    thirdTabLabel: String,
    academic: Boolean,
    onConversation: (String) -> Unit,
    onTab: (BottomBarItem) -> Unit
) {
    val inbox by vm.inbox.collectAsState()

    ChatScreen(
        conversations = inbox.map { it.toUi() },
        thirdTabLabel = thirdTabLabel,
        usePlainBackground = academic,
        onConversationClick = onConversation,
        onBottomBarItemSelected = onTab
    )

    ChatError(vm)
}

@Composable
private fun ChatError(
    vm: ChatViewModel
) {
    val error by vm.error.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(error) {
        error?.let {
            Toast.makeText(
                context,
                it,
                Toast.LENGTH_LONG
            ).show()

            vm.error.value = null
        }
    }
}

@Composable
fun RoomConversationRoute(
    vm: ChatViewModel,
    userId: Long,
    conversationId: Long,
    thirdTabLabel: String,
    onBack: () -> Unit,
    onTab: (BottomBarItem) -> Unit
) {
    val inbox by vm.inbox.collectAsState()
    val messages by vm.thread.collectAsState()

    val contact = inbox.firstOrNull {
        it.conversationId == conversationId
    }

    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    LaunchedEffect(conversationId, userId) {
        vm.open(conversationId, userId)
    }

    DisposableEffect(conversationId, userId) {
        onDispose {
            vm.closeThread()
        }
    }

    LaunchedEffect(conversationId, userId, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            vm.markVisibleRead(conversationId, userId)
        }
    }

    val attachmentFallback = stringResource(R.string.task_attachment)
    val resolver = context.applicationContext.contentResolver
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && retainLocalDocument(context, uri)) {
            vm.sendAttachment(conversationId, userId) {
                val document = readLocalDocumentDetails(resolver, uri, attachmentFallback)
                MessageAttachmentEntity(
                    messageId = 0L,
                    fileName = document.name,
                    mimeType = document.mimeType,
                    sizeBytes = document.sizeBytes,
                    fileRef = uri.toString()
                )
            }
        }
    }

    ConversationScreen(
        contactName = contact?.fullName ?: "Conversation",
        role = when {
            contact?.role?.lowercase()
                ?.startsWith("field") == true -> "Field"

            contact?.role?.lowercase()
                ?.startsWith("academic") == true -> "Academic"

            else -> "Student"
        },
        conversationInfo = null,
        messages = messages,
        thirdTabLabel = thirdTabLabel,
        onBack = onBack,
        onBottomBarItemSelected = onTab,
        onSendPersisted = { text, done ->
            vm.send(
                conversationId = conversationId,
                userId = userId,
                body = text,
                done = done
            )
        },
        onAttachmentClick = {
            picker.launch(arrayOf("*/*"))
        }
    )

    ChatError(vm)
}