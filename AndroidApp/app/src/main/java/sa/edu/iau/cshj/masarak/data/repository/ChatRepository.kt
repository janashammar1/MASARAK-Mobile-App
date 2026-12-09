
package sa.edu.iau.cshj.masarak.data.repository

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import sa.edu.iau.cshj.masarak.data.DatabaseProvider
import sa.edu.iau.cshj.masarak.notifications.NotificationEvents
import sa.edu.iau.cshj.masarak.notifications.NotificationEvent
import sa.edu.iau.cshj.masarak.data.dao.ChatDao
import sa.edu.iau.cshj.masarak.data.entity.ConversationEntity
import sa.edu.iau.cshj.masarak.data.entity.ConversationMemberEntity
import sa.edu.iau.cshj.masarak.data.entity.MessageAttachmentEntity
import sa.edu.iau.cshj.masarak.data.entity.MessageEntity

class ChatRepository(private val chatDao: ChatDao) {

    fun getConversationsForUser(userId: Long): Flow<List<ConversationEntity>> =
        chatDao.getConversationsForUser(userId)

    suspend fun insertConversation(conversation: ConversationEntity): Long =
        chatDao.insertConversation(conversation)

    suspend fun insertConversationMember(member: ConversationMemberEntity) =
        chatDao.insertConversationMember(member)

    fun getMessagesForConversation(conversationId: Long): Flow<List<MessageEntity>> =
        chatDao.getMessagesForConversation(conversationId)

    suspend fun insertMessage(message: MessageEntity): Long =
        chatDao.insertMessage(message)

    fun getAttachmentsForMessage(messageId: Long): Flow<List<MessageAttachmentEntity>> =
        chatDao.getAttachmentsForMessage(messageId)

    suspend fun insertMessageAttachment(attachment: MessageAttachmentEntity): Long =
        chatDao.insertMessageAttachment(attachment)

    suspend fun updateLastReadAt(
        conversationId: Long,
        userId: Long,
        readAt: Long
    ) =
        chatDao.updateLastReadAt(conversationId, userId, readAt)

    fun observeInbox(userId: Long) = combine(
        chatDao.observeInbox(userId), chatDao.observeLinkedContacts(userId)
    ) { rows, contacts ->
        rows.filter { row -> contacts.any { it.userId == row.peerId } }
    }

    fun observeContacts(userId: Long) = chatDao.observeLinkedContacts(userId)

    suspend fun ensureConversation(userId: Long, peerId: Long) {
        DatabaseProvider.db.withTransaction {
            if (chatDao.findDirectConversation(userId, peerId) != null) return@withTransaction
            val id = chatDao.insertConversation(ConversationEntity(createdAt = System.currentTimeMillis()))
            chatDao.insertConversationMember(ConversationMemberEntity(conversationId = id, userId = userId))
            chatDao.insertConversationMember(ConversationMemberEntity(conversationId = id, userId = peerId))
        }
    }

    suspend fun isMember(conversationId: Long, userId: Long) = chatDao.isMember(conversationId, userId)

    fun observeAttachments(conversationId: Long) = chatDao.observeConversationAttachments(conversationId)

    suspend fun markReadThrough(conversationId: Long, userId: Long, readAt: Long) =
        chatDao.markReadThrough(conversationId, userId, readAt)

    suspend fun sendDirectMessage(
        conversationId: Long,
        userId: Long,
        body: String,
        attachment: MessageAttachmentEntity?
    ) {
        DatabaseProvider.db.withTransaction {
            check(chatDao.isMember(conversationId, userId))
            val row = observeInbox(userId).first().firstOrNull { it.conversationId == conversationId }
                ?: throw IllegalStateException("This contact is no longer linked to your training.")
            val previousTime = chatDao.getMessagesForConversation(conversationId).first()
                .maxOfOrNull { it.sentAt } ?: 0L
            val text = body.trim().takeIf { it.isNotEmpty() }
            val messageId = chatDao.insertMessage(
                MessageEntity(
                    conversationId = conversationId,
                    senderUserId = userId,
                    body = text,
                    sentAt = maxOf(System.currentTimeMillis(), previousTime + 1)
                )
            )
            if (attachment != null) {
                chatDao.insertMessageAttachment(attachment.copy(messageId = messageId))
            }
            val preview = text ?: attachment?.fileName
            if (row.peerId != userId && !preview.isNullOrBlank()) {
                NotificationEvents().publish(
                    row.peerId, NotificationEvent.NEW_MESSAGE, preview,
                    conversationId = conversationId
                )
            }
        }
    }
}
