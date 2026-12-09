package sa.edu.iau.cshj.masarak.data.repository

import androidx.room.withTransaction
import kotlinx.coroutines.flow.first
import sa.edu.iau.cshj.masarak.R
import sa.edu.iau.cshj.masarak.data.MasarakDatabase
import sa.edu.iau.cshj.masarak.data.entity.SupervisorLinkEntity
import sa.edu.iau.cshj.masarak.notifications.NotificationEvent
import sa.edu.iau.cshj.masarak.notifications.NotificationEvents
import java.util.Locale

class LinkRequestRepository(private val database: MasarakDatabase) {
    suspend fun send(supervisorId: Long, email: String, academic: Boolean): Int =
        database.withTransaction {
            val users = database.userDao()
            val training = database.trainingDao()
            val supervisor = users.getUserById(supervisorId)
                ?: return@withTransaction R.string.link_supervisor_missing
            val role = if (academic) "academic" else "field"
            val actualRole = supervisor.role.trim().lowercase(Locale.ROOT)
            if (actualRole != role && actualRole != "$role supervisor") {
                return@withTransaction R.string.link_unauthorized
            }
            val student = users.getUserByEmail(email)
                ?: return@withTransaction R.string.link_student_missing
            if (!student.role.trim().equals("student", ignoreCase = true)) {
                return@withTransaction R.string.link_student_role_required
            }
            val record = training.getTrainingRecordsForStudent(student.userId).first().firstOrNull()
                ?: return@withTransaction R.string.link_record_missing
            val existing = training.getLinkRequest(record.recordId, supervisorId)
            if (existing != null) {
                return@withTransaction when (existing.status.trim().lowercase(Locale.ROOT)) {
                    "pending" -> R.string.link_already_pending
                    "accepted" -> R.string.link_already_accepted
                    "rejected" -> R.string.link_previously_rejected
                    else -> R.string.link_already_exists
                }
            }
            val id = training.insertSupervisorLink(
                SupervisorLinkEntity(
                    recordId = record.recordId,
                    supervisorId = supervisorId,
                    supervisorRole = role,
                    status = "pending",
                    requestedAt = System.currentTimeMillis()
                )
            )
            NotificationEvents(NotificationRepository(database.notificationDao())).publish(student.userId, NotificationEvent.LINK_REQUEST, supervisor.fullName, linkId = id)
            R.string.link_sent_success
        }
}
