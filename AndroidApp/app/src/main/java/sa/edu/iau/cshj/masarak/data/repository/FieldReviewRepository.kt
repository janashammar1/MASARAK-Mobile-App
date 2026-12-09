package sa.edu.iau.cshj.masarak.data.repository

import androidx.room.withTransaction
import kotlinx.coroutines.flow.first
import sa.edu.iau.cshj.masarak.R
import sa.edu.iau.cshj.masarak.data.MasarakDatabase
import sa.edu.iau.cshj.masarak.data.entity.TaskAttachmentEntity
import sa.edu.iau.cshj.masarak.data.entity.TaskReviewEntity
import sa.edu.iau.cshj.masarak.data.entity.TaskSubmissionEntity
import sa.edu.iau.cshj.masarak.notifications.NotificationEvent
import sa.edu.iau.cshj.masarak.notifications.NotificationEvents

data class TaskReviewDetails(
    val submission: TaskSubmissionEntity,
    val studentName: String,
    val attachments: List<TaskAttachmentEntity>,
    val feedback: String,
    val decision: String? = null
)

class FieldReviewFailure(val messageResource: Int) : IllegalStateException()

class FieldReviewRepository(private val database: MasarakDatabase) {
    private val tasks = database.taskDao()
    private val notifications = NotificationEvents(NotificationRepository(database.notificationDao()))

    suspend fun load(submissionId: Long, reviewerId: Long): TaskReviewDetails =
        database.withTransaction {
            val submission = requireReviewable(submissionId, reviewerId)
            TaskReviewDetails(
                submission,
                tasks.submissionStudentName(submissionId).orEmpty(),
                tasks.getAttachmentsForSubmission(submissionId).first(),
                tasks.getReviewByReviewerAndStage(submissionId, reviewerId, "Field")
                    ?.comment.orEmpty()
            )
        }

    suspend fun save(submissionId: Long, reviewerId: Long, decision: String, feedback: String) {
        database.withTransaction {
            val submission = requireReviewable(submissionId, reviewerId)
            val prior = tasks.getReviewByReviewerAndStage(submissionId, reviewerId, "Field")
            val comment = feedback.trim().ifBlank { null }
            if (prior != null && prior.decision == decision && prior.comment == comment) {
                return@withTransaction
            }
            val review = TaskReviewEntity(
                reviewId = prior?.reviewId ?: 0L,
                submissionId = submissionId,
                reviewerId = reviewerId,
                reviewStage = "Field",
                decision = decision,
                comment = comment,
                reviewedAt = System.currentTimeMillis()
            )
            if (prior == null) tasks.insertReview(review) else tasks.updateReview(review)
            val studentId = tasks.taskStudentId(submission.taskId)
            if (studentId != null && studentId != reviewerId) {
                val event = when (decision) {
                    "Approved" -> NotificationEvent.TASK_APPROVED
                    "Returned" -> NotificationEvent.TASK_RETURNED
                    else -> NotificationEvent.TASK_REVIEWED
                }
                notifications.publish(studentId, event, submission.title, taskId = submission.taskId)
            }
            if (decision == "Approved" && prior?.decision != "Approved") {
                val recordId = tasks.recordIdForTask(submission.taskId) ?: return@withTransaction
                val academic = database.trainingDao().getSupervisorLinksForRecord(recordId).first()
                    .firstOrNull {
                        it.supervisorRole.trim().equals("academic", ignoreCase = true) &&
                            it.status.trim().equals("accepted", ignoreCase = true)
                    }
                if (academic != null && academic.supervisorId != reviewerId) {
                    notifications.publish(
                        academic.supervisorId, NotificationEvent.ACADEMIC_ALERT, submission.title,
                        taskId = submission.taskId
                    )
                }
            }
        }
    }

    private suspend fun requireReviewable(submissionId: Long, reviewerId: Long): TaskSubmissionEntity {
        if (!tasks.isAcceptedFieldReviewer(submissionId, reviewerId)) {
            throw FieldReviewFailure(R.string.field_review_access_denied)
        }
        val submission = tasks.getSubmissionById(submissionId)
            ?: throw FieldReviewFailure(R.string.field_review_not_found)
        if (tasks.latestSubmissionId(submissionId) != submissionId) {
            throw FieldReviewFailure(R.string.field_review_newer_attempt)
        }
        return submission
    }
}
