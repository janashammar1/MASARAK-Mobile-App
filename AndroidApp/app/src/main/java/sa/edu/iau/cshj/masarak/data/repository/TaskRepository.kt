
package sa.edu.iau.cshj.masarak.data.repository

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import sa.edu.iau.cshj.masarak.data.DatabaseProvider
import sa.edu.iau.cshj.masarak.data.dao.TaskDao
import sa.edu.iau.cshj.masarak.data.entity.TaskAttachmentEntity
import sa.edu.iau.cshj.masarak.data.entity.TaskEntity
import sa.edu.iau.cshj.masarak.data.entity.TaskReviewEntity
import sa.edu.iau.cshj.masarak.data.entity.TaskSubmissionEntity

import sa.edu.iau.cshj.masarak.notifications.NotificationEvent
import sa.edu.iau.cshj.masarak.notifications.NotificationEvents

data class StudentTaskDetails(
    val submission: TaskSubmissionEntity,
    val reviews: List<TaskReviewEntity>,
    val attachments: List<TaskAttachmentEntity>
)

class TaskRepository(
    private val taskDao: TaskDao
) {

    suspend fun loadStudentTaskDetails(submissionId: Long, studentId: Long): StudentTaskDetails? =
        DatabaseProvider.db.withTransaction {
            val submission = taskDao.getSubmissionById(submissionId) ?: return@withTransaction null
            if (taskDao.taskStudentId(submission.taskId) != studentId) return@withTransaction null
            StudentTaskDetails(
                submission,
                taskDao.getReviewsForSubmission(submissionId).first(),
                taskDao.getAttachmentsForSubmission(submissionId).first()
            )
        }

    suspend fun recordContainsTask(recordId: Long?, taskId: Long): Boolean =
        recordId != null && taskDao.recordIdForTask(taskId) == recordId

    suspend fun saveNewTask(
        recordId: Long,
        submission: TaskSubmissionEntity,
        attachment: TaskAttachmentEntity? = null
    ): Long = DatabaseProvider.db.withTransaction {

        val taskId = taskDao.insertTask(
            TaskEntity(recordId = recordId)
        )

        val submissionId = taskDao.insertSubmission(
            submission.copy(taskId = taskId)
        )

        if (attachment != null) {
            taskDao.insertAttachment(
                attachment.copy(submissionId = submissionId)
            )
        }

        notifyFieldSupervisor(recordId, taskId, submission.title, NotificationEvent.TASK_SUBMITTED)
        submissionId
    }

    suspend fun resubmitTask(
        existingSubmissionId: Long,
        updatedSubmission: TaskSubmissionEntity,
        removedAttachmentIds: Set<Long>,
        newAttachment: TaskAttachmentEntity? = null
    ): Long = DatabaseProvider.db.withTransaction {

        val oldSubmission = taskDao.getSubmissionById(existingSubmissionId)
            ?: error("Original submission not found")

        check(taskDao.latestSubmissionId(existingSubmissionId) == existingSubmissionId) {
            "A newer attempt is available. Reopen the task."
        }

        val submissions = taskDao
            .getSubmissionsForTask(oldSubmission.taskId)
            .first()

        val nextAttemptNo =
            (submissions.maxOfOrNull { it.attemptNo } ?: 0) + 1

        val newSubmissionId = taskDao.insertSubmission(
            updatedSubmission.copy(
                submissionId = 0L,
                taskId = oldSubmission.taskId,
                attemptNo = nextAttemptNo,
                submittedAt = System.currentTimeMillis()
            )
        )

        val oldAttachments = taskDao
            .getAttachmentsForSubmission(existingSubmissionId)
            .first()

        oldAttachments
            .filterNot { it.attachmentId in removedAttachmentIds }
            .forEach { attachment ->
                taskDao.insertAttachment(
                    attachment.copy(
                        attachmentId = 0L,
                        submissionId = newSubmissionId
                    )
                )
            }

        if (newAttachment != null) {
            taskDao.insertAttachment(
                newAttachment.copy(
                    attachmentId = 0L,
                    submissionId = newSubmissionId
                )
            )
        }

        val recordId = taskDao.recordIdForTask(oldSubmission.taskId)
        if (recordId != null) {
            notifyFieldSupervisor(recordId, oldSubmission.taskId, updatedSubmission.title, NotificationEvent.TASK_RESUBMITTED)
        }
        newSubmissionId
    }

    // Tasks

    fun getTasksForRecord(recordId: Long): Flow<List<TaskEntity>> =
        taskDao.getTasksForRecord(recordId)

    suspend fun insertTask(task: TaskEntity): Long =
        taskDao.insertTask(task)


    // Submissions

    fun getSubmissionsForTask(
        taskId: Long
    ): Flow<List<TaskSubmissionEntity>> =
        taskDao.getSubmissionsForTask(taskId)

    suspend fun insertSubmission(
        submission: TaskSubmissionEntity
    ): Long = taskDao.insertSubmission(submission)

    suspend fun getSubmissionById(
        submissionId: Long
    ): TaskSubmissionEntity? =
        taskDao.getSubmissionById(submissionId)


    // Attachments

    fun getAttachmentsForSubmission(
        submissionId: Long
    ): Flow<List<TaskAttachmentEntity>> =
        taskDao.getAttachmentsForSubmission(submissionId)

    suspend fun insertAttachment(
        attachment: TaskAttachmentEntity
    ): Long = taskDao.insertAttachment(attachment)

    suspend fun deleteAttachmentById(attachmentId: Long) =
        taskDao.deleteAttachmentById(attachmentId)


    // Reviews

    fun getReviewsForSubmission(
        submissionId: Long
    ): Flow<List<TaskReviewEntity>> =
        taskDao.getReviewsForSubmission(submissionId)

    // General review save path.
    suspend fun insertReview(
        review: TaskReviewEntity
    ): Long = DatabaseProvider.db.withTransaction {
        upsertReview(review)
    }

    suspend fun loadAcademicReview(submissionId: Long, reviewerId: Long): TaskReviewDetails =
        DatabaseProvider.db.withTransaction {
            check(taskDao.isAcceptedAcademicSupervisorForSubmission(submissionId, reviewerId))
            check(taskDao.latestSubmissionId(submissionId) == submissionId)
            val submission = checkNotNull(taskDao.getSubmissionById(submissionId))
            val review = taskDao.getReviewByReviewerAndStage(submissionId, reviewerId, "Academic")
            TaskReviewDetails(
                submission,
                taskDao.submissionStudentName(submissionId).orEmpty(),
                taskDao.getAttachmentsForSubmission(submissionId).first(),
                review?.comment.orEmpty(),
                review?.decision
            )
        }

    // Academic reviews require an accepted academic supervisor.
    suspend fun saveAcademicReview(
        review: TaskReviewEntity
    ): Long = DatabaseProvider.db.withTransaction {

        if (!review.reviewStage.equals("Academic", ignoreCase = true)) {
            throw IllegalArgumentException(
                "Invalid academic review stage."
            )
        }

        val isAuthorized =
            taskDao.isAcceptedAcademicSupervisorForSubmission(
                submissionId = review.submissionId,
                reviewerId = review.reviewerId
            )

        if (!isAuthorized) {
            throw SecurityException(
                "You are not authorized to review this submission."
            )
        }

        check(taskDao.latestSubmissionId(review.submissionId) == review.submissionId) {
            "A newer attempt is available. Reopen the task."
        }
        val previous = taskDao.getReviewByReviewerAndStage(review.submissionId, review.reviewerId, review.reviewStage)
        if (previous != null && previous.decision == review.decision && previous.comment == review.comment) {
            return@withTransaction previous.reviewId
        }
        val reviewId = upsertReview(review)
        val submission = taskDao.getSubmissionById(review.submissionId)
        val studentId = submission?.let { taskDao.taskStudentId(it.taskId) }
        if (submission != null && studentId != null && studentId != review.reviewerId) {
            NotificationEvents().publish(
                studentId, NotificationEvent.TASK_RELEVANCE_REVIEWED, submission.title,
                taskId = submission.taskId
            )
        }
        reviewId
    }

    private suspend fun notifyFieldSupervisor(recordId: Long, taskId: Long, title: String, event: NotificationEvent) {
        val supervisor = DatabaseProvider.db.trainingDao().getSupervisorLinksForRecord(recordId).first()
            .firstOrNull {
                it.supervisorRole.trim().equals("field", ignoreCase = true) &&
                    it.status.trim().equals("accepted", ignoreCase = true)
            }
        if (supervisor != null) {
            NotificationEvents().publish(supervisor.supervisorId, event, title, taskId = taskId)
        }
    }

    // Insert a new review or update the existing one.
    private suspend fun upsertReview(
        review: TaskReviewEntity
    ): Long {

        val existingReview = taskDao.getReviewByReviewerAndStage(
            submissionId = review.submissionId,
            reviewerId = review.reviewerId,
            reviewStage = review.reviewStage
        )

        return if (existingReview != null) {
            taskDao.updateReview(
                review.copy(
                    reviewId = existingReview.reviewId
                )
            )
            existingReview.reviewId
        } else {
            taskDao.insertReview(review)
        }
    }
}
