package sa.edu.iau.cshj.masarak

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import sa.edu.iau.cshj.masarak.data.MasarakDatabase
import sa.edu.iau.cshj.masarak.data.entity.SupervisorLinkEntity
import sa.edu.iau.cshj.masarak.data.entity.TaskEntity
import sa.edu.iau.cshj.masarak.data.entity.TaskSubmissionEntity
import sa.edu.iau.cshj.masarak.data.entity.TrainingRecordEntity
import sa.edu.iau.cshj.masarak.data.entity.UserEntity
import sa.edu.iau.cshj.masarak.data.repository.FieldReviewFailure
import sa.edu.iau.cshj.masarak.data.repository.FieldReviewRepository
import sa.edu.iau.cshj.masarak.data.repository.LinkRequestRepository
import sa.edu.iau.cshj.masarak.data.repository.NotificationRepository
import sa.edu.iau.cshj.masarak.data.repository.NotificationTarget
import sa.edu.iau.cshj.masarak.data.repository.NotificationTargetRepository
import sa.edu.iau.cshj.masarak.notifications.NotificationEvent

@RunWith(AndroidJUnit4::class)
class ReviewAndNotificationTest {
    private lateinit var db: MasarakDatabase

    @Before
    fun openDatabase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, MasarakDatabase::class.java).build()
    }

    @After
    fun closeDatabase() = db.close()

    @Test
    fun reviewRequiresAcceptedReviewerAndLatestAttemptAndPersistsOneOwnedAlert() = runBlocking {
        val student = user("student")
        val reviewer = user("field")
        val stranger = user("field", "another")
        val record = record(student.userId)
        db.trainingDao().insertSupervisorLink(
            SupervisorLinkEntity(
                recordId = record, supervisorId = reviewer.userId, supervisorRole = "field",
                status = "accepted", requestedAt = 1L
            )
        )
        val task = db.taskDao().insertTask(TaskEntity(recordId = record))
        val first = submission(task, 1)
        val latest = submission(task, 2)
        val reviews = FieldReviewRepository(db)

        assertTrue(runCatching { reviews.save(latest, stranger.userId, "Returned", "Add evidence.") }.exceptionOrNull() is FieldReviewFailure)
        assertTrue(runCatching { reviews.save(first, reviewer.userId, "Returned", "Add evidence.") }.exceptionOrNull() is FieldReviewFailure)
        reviews.save(latest, reviewer.userId, "Returned", "Add evidence.")
        reviews.save(latest, reviewer.userId, "Returned", "Add evidence.")

        val notifications = NotificationRepository(db.notificationDao())
        val alert = notifications.getNotificationsForUser(student.userId).first().single()
        assertEquals(NotificationEvent.TASK_RETURNED.name, alert.eventType)
        val targets = NotificationTargetRepository(db)
        assertNull(targets.resolve(alert.notificationId, stranger))
        val target = targets.resolve(alert.notificationId, student.copy(role = "field")) as NotificationTarget.StudentTask
        assertEquals(latest, target.submissionId)
        assertEquals("Add evidence.", db.taskDao().getReviewsForSubmission(latest).first().single().comment)
    }

    @Test
    fun duplicateLinkRequestIsRejectedAndOnlyOneFieldSupervisorCanBeAccepted() = runBlocking {
        val student = user("student")
        val first = user("field", "first")
        val second = user("field", "second")
        val record = record(student.userId)
        val links = LinkRequestRepository(db)

        assertEquals(R.string.link_sent_success, links.send(first.userId, student.email, academic = false))
        assertEquals(R.string.link_already_pending, links.send(first.userId, student.email, academic = false))
        assertEquals(R.string.link_sent_success, links.send(second.userId, student.email, academic = false))

        val requests = db.trainingDao().getSupervisorLinksForRecord(record).first()
        val firstRequest = requests.single { it.supervisorId == first.userId }
        val secondRequest = requests.single { it.supervisorId == second.userId }
        assertEquals(1, db.profileDao().acceptLinkRequest(student.userId, record, firstRequest.linkId, 2L))
        assertEquals(0, db.profileDao().acceptLinkRequest(student.userId, record, secondRequest.linkId, 2L))
        assertEquals(2, NotificationRepository(db.notificationDao()).getNotificationsForUser(student.userId).first().size)
    }

    private suspend fun user(role: String, name: String = role): UserEntity {
        val user = UserEntity(email = "$name@example.edu", passwordHash = "unused", fullName = name, role = role)
        return user.copy(userId = db.userDao().insertUser(user))
    }

    private suspend fun record(studentId: Long): Long = db.trainingDao().insertTrainingRecord(
        TrainingRecordEntity(studentId = studentId, trainingOrganization = "Demo", startDate = 1L, targetMinutes = 240)
    )

    private suspend fun submission(taskId: Long, attempt: Int): Long = db.taskDao().insertSubmission(
        TaskSubmissionEntity(
            taskId = taskId, attemptNo = attempt, title = "Demo task", taskDate = 1L,
            durationMinutes = 60, taskType = "Individual", description = "Practice", submittedAt = attempt.toLong()
        )
    )
}
