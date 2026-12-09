package sa.edu.iau.cshj.masarak

import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import sa.edu.iau.cshj.masarak.data.entity.NotificationEntity
import sa.edu.iau.cshj.masarak.notifications.NotificationDelivery

class NotificationDeliveryTest {
    @Test
    fun firstSessionBaselinesHistoryAndPostsOnlyNewOwnedUnreadEvents() = runBlocking {
        val posted = mutableListOf<Long>()
        val cursors = mutableListOf<Long>()
        NotificationDelivery().collect(
            recipientId = 1L,
            stream = flowOf(
                listOf(notification(1)),
                listOf(notification(1), notification(2), notification(3, recipient = 2), notification(4, read = true))
            ),
            synchronize = {},
            post = { posted.add(it.notificationId) },
            recordHighWater = { cursors.add(it) }
        )
        assertEquals(listOf(2L), posted)
        assertEquals(listOf(1L, 4L), cursors)
    }

    @Test
    fun laterSessionResumesSavedCursorWithoutReplayingOldItems() = runBlocking {
        val posted = mutableListOf<Long>()
        NotificationDelivery().collect(
            recipientId = 1L,
            stream = flowOf(listOf(notification(1), notification(2))),
            synchronize = {},
            post = { posted.add(it.notificationId) },
            initialHighWater = 1L
        )
        assertEquals(listOf(2L), posted)
    }

    private fun notification(id: Long, recipient: Long = 1L, read: Boolean = false) = NotificationEntity(
        notificationId = id,
        recipientId = recipient,
        eventType = "GENERAL",
        body = "Demo",
        createdAt = id,
        readAt = id.takeIf { read }
    )
}
