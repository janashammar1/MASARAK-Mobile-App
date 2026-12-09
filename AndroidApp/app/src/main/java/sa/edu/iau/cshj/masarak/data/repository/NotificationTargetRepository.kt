package sa.edu.iau.cshj.masarak.data.repository

import androidx.room.withTransaction
import kotlinx.coroutines.flow.first
import sa.edu.iau.cshj.masarak.data.MasarakDatabase
import sa.edu.iau.cshj.masarak.data.entity.UserEntity
import sa.edu.iau.cshj.masarak.notifications.NotificationEvent
import java.util.Locale

sealed interface NotificationTarget {
    data class StudentTask(val submissionId: Long) : NotificationTarget
    data class SupervisorTask(val submissionId: Long) : NotificationTarget
    data class SupervisorAttendance(val recordId: Long, val studentName: String) : NotificationTarget
    data class Conversation(val conversationId: Long) : NotificationTarget
    data class AcademicEvaluation(val recordId: Long) : NotificationTarget
    data object StudentAttendance : NotificationTarget
    data object StudentEvaluation : NotificationTarget
    data object LinkRequest : NotificationTarget
}

class NotificationTargetRepository(private val database: MasarakDatabase) {
    private val training = database.trainingDao()
    private val tasks = database.taskDao()

    suspend fun resolve(notificationId: Long, user: UserEntity): NotificationTarget? =
        database.withTransaction {
            val notification = NotificationRepository(database.notificationDao())
                .getOwnedNotification(notificationId, user.userId) ?: return@withTransaction null

            val currentAccount = database.userDao().getUserById(user.userId)
                ?: return@withTransaction null
            val role = currentAccount.role.trim().lowercase(Locale.ROOT).removeSuffix(" supervisor")
            if (role !in setOf("student", "field", "academic")) return@withTransaction null

            notification.conversationId?.let { id ->
                val chat = ChatRepository(database.chatDao())
                return@withTransaction if (chat.isMember(id, user.userId) &&
                    chat.observeInbox(user.userId).first().any { it.conversationId == id }
                ) {
                    NotificationTarget.Conversation(id)
                } else null
            }

            notification.taskId?.let { id ->
                val submission = tasks.latestSubmissionForTask(id) ?: return@withTransaction null
                return@withTransaction when {
                    role == "student" && tasks.taskStudentId(id) == user.userId ->
                        NotificationTarget.StudentTask(submission.submissionId)
                    role == "field" && tasks.isAcceptedFieldReviewer(submission.submissionId, user.userId) ->
                        NotificationTarget.SupervisorTask(submission.submissionId)
                    role == "academic" && tasks.isAcceptedAcademicSupervisorForSubmission(submission.submissionId, user.userId) ->
                        NotificationTarget.SupervisorTask(submission.submissionId)
                    else -> null
                }
            }

            notification.weekId?.let { id ->
                val week = training.notificationWeek(id) ?: return@withTransaction null
                val record = training.observeTrainingRecord(week.recordId).first() ?: return@withTransaction null
                val evaluation = NotificationEvent.from(notification.eventType) == NotificationEvent.WEEKLY_EVALUATION_ADDED
                if (evaluation && training.getEvaluationForWeek(id) == null) return@withTransaction null
                return@withTransaction when {
                    role == "student" && record.studentId == user.userId ->
                        if (evaluation) NotificationTarget.StudentEvaluation else NotificationTarget.StudentAttendance
                    role == "field" && training.getAcceptedFieldLink(record.recordId, user.userId) != null -> {
                        val student = training.observeUser(record.studentId).first() ?: return@withTransaction null
                        NotificationTarget.SupervisorAttendance(record.recordId, student.fullName)
                    }
                    role == "academic" && training.getSupervisorLinksForRecord(record.recordId).first().any {
                        it.supervisorId == user.userId &&
                            it.supervisorRole.trim().lowercase(Locale.ROOT) in setOf("academic", "academic supervisor") &&
                            it.status.equals("accepted", ignoreCase = true)
                    } -> NotificationTarget.AcademicEvaluation(record.recordId)
                    else -> null
                }
            }

            notification.linkId?.let { id ->
                val link = training.notificationLink(id) ?: return@withTransaction null
                val record = training.observeTrainingRecord(link.recordId).first() ?: return@withTransaction null
                if (record.studentId == user.userId || link.supervisorId == user.userId) {
                    return@withTransaction NotificationTarget.LinkRequest
                }
            }

            null
        }
}
