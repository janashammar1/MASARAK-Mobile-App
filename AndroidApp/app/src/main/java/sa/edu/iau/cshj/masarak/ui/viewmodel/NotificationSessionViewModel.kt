package sa.edu.iau.cshj.masarak.ui.viewmodel

import androidx.lifecycle.ViewModel
import sa.edu.iau.cshj.masarak.data.entity.UserEntity
import sa.edu.iau.cshj.masarak.data.repository.NotificationDataSource
import sa.edu.iau.cshj.masarak.data.repository.NotificationTargetRepository

class NotificationSessionViewModel(
    private val notifications: NotificationDataSource,
    private val targets: NotificationTargetRepository
) : ViewModel() {
    fun observe(recipientId: Long) = notifications.getNotificationsForUser(recipientId)

    suspend fun findOwned(notificationId: Long, recipientId: Long) =
        notifications.getOwnedNotification(notificationId, recipientId)

    suspend fun markRead(notificationId: Long, recipientId: Long) =
        notifications.markReadForUser(notificationId, recipientId, System.currentTimeMillis())

    suspend fun resolve(notificationId: Long, user: UserEntity) =
        targets.resolve(notificationId, user)
}
