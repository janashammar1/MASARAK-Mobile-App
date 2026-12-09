package sa.edu.iau.cshj.masarak.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import sa.edu.iau.cshj.masarak.data.dao.ChatInboxRow
import sa.edu.iau.cshj.masarak.data.entity.MessageAttachmentEntity
import sa.edu.iau.cshj.masarak.data.repository.ChatRepository
import sa.edu.iau.cshj.masarak.ui.screens.chat.ConversationMessage
import sa.edu.iau.cshj.masarak.ui.screens.chat.chatTime

class ChatViewModel(private val repository: ChatRepository) : ViewModel() {


    val inbox = MutableStateFlow<List<ChatInboxRow>>(emptyList())
    val error = MutableStateFlow<String?>(null)
    val thread = MutableStateFlow<List<ConversationMessage>>(emptyList())

    private var inboxJob: Job? = null
    private var contactsJob: Job? = null
    private var threadJob: Job? = null
    private var account: Long? = null

    fun bind(userId: Long?) {
        if (account == userId) return

        inboxJob?.cancel()
        contactsJob?.cancel()
        threadJob?.cancel()

        account = userId
        inbox.value = emptyList()
        thread.value = emptyList()
        error.value = null

        if (userId == null) return

        inboxJob = viewModelScope.launch {
            try {
                repository.observeInbox(userId).collect {
                    inbox.value = it
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error.value =
                    "Could not load conversations. Please reopen Chat."
            }
        }

        contactsJob = viewModelScope.launch {
            try {
                repository.observeContacts(userId).collect { contacts ->
                    contacts.forEach { peer -> repository.ensureConversation(userId, peer.userId) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error.value =
                    "Could not prepare conversations. Please reopen Chat."
            }
        }
    }

    fun open(
        conversationId: Long,
        userId: Long
    ) {
        threadJob?.cancel()
        thread.value = emptyList()

        threadJob = viewModelScope.launch {
            try {
                check(
                    account == userId &&
                            repository.isMember(conversationId, userId)
                )

                combine(
                    repository.getMessagesForConversation(conversationId),
                    repository.observeAttachments(conversationId)
                ) { messages, attachments ->
                    messages.map { message ->
                        val files = attachments.filter {
                            it.messageId == message.messageId
                        }

                        val attachment = files.firstOrNull()

                        ConversationMessage(
                            text = message.body.orEmpty(),
                            time = chatTime(message.sentAt),
                            isSent = message.senderUserId == userId,
                            attachmentType = if (attachment != null) {
                                "file"
                            } else {
                                null
                            },
                            attachmentName = attachment?.fileName,
                            attachmentSize = attachment?.let {
                                "${(it.sizeBytes + 1023) / 1024} KB"
                            },
                            attachmentRef = attachment?.fileRef,
                            attachmentMime = attachment?.mimeType
                        )
                    }
                }.collect {
                    thread.value = it
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error.value = "Could not load this conversation."
            }
        }
    }

    fun closeThread() {
        threadJob?.cancel()
        thread.value = emptyList()
    }

    suspend fun markVisibleRead(
        conversationId: Long,
        userId: Long
    ) {
        repository.getMessagesForConversation(conversationId)
            .collect { messages ->
                val lastIncoming = messages
                    .filter { it.senderUserId != userId }
                    .maxOfOrNull { it.sentAt }

                if (
                    lastIncoming != null &&
                    account == userId &&
                    repository.isMember(conversationId, userId)
                ) {
                    repository.markReadThrough(
                        conversationId = conversationId,
                        userId = userId,
                        readAt = lastIncoming
                    )
                }
            }
    }

    fun sendAttachment(conversationId: Long, userId: Long, load: suspend () -> MessageAttachmentEntity) {
        if (account != userId) return
        viewModelScope.launch {
            try {
                val attachment = load()
                if (account == userId) {
                    send(conversationId, userId, body = "", attachment = attachment)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (account == userId) error.value = "Could not attach this file. Please choose it again."
            }
        }
    }

    fun send(
        conversationId: Long,
        userId: Long,
        body: String,
        attachment: MessageAttachmentEntity? = null,
        done: (Boolean) -> Unit = {}
    ) {
        if (body.isBlank() && attachment == null) return

        viewModelScope.launch {
            try {
                check(account == userId)
                repository.sendDirectMessage(conversationId, userId, body, attachment)
                done(true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error.value =
                    e.message ?: "Message was not saved. Try again."

                done(false)
            }
        }
    }

}
