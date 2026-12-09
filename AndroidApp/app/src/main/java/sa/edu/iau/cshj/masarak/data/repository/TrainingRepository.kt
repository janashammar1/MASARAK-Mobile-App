
package sa.edu.iau.cshj.masarak.data.repository

import kotlinx.coroutines.flow.Flow
import sa.edu.iau.cshj.masarak.data.dao.TrainingDao
import sa.edu.iau.cshj.masarak.data.entity.SupervisorLinkEntity
import sa.edu.iau.cshj.masarak.data.entity.TrainingRecordEntity
import sa.edu.iau.cshj.masarak.data.entity.TrainingWeekEntity
import sa.edu.iau.cshj.masarak.data.entity.WeeklyEvaluationEntity
import sa.edu.iau.cshj.masarak.data.dao.SupervisorPersonRow
import sa.edu.iau.cshj.masarak.data.dao.RecordSupervisorRow
import sa.edu.iau.cshj.masarak.data.entity.TaskSubmissionEntity
import sa.edu.iau.cshj.masarak.data.entity.UserEntity

import androidx.room.withTransaction
import kotlinx.coroutines.flow.first
import sa.edu.iau.cshj.masarak.data.DatabaseProvider
import sa.edu.iau.cshj.masarak.notifications.NotificationEvent
import sa.edu.iau.cshj.masarak.notifications.NotificationEvents

class TrainingRepository(private val trainingDao: TrainingDao) {

    fun getPeopleForSupervisor(
        supervisorId: Long,
        reviewStage: String
    ): Flow<List<SupervisorPersonRow>> =
        trainingDao.getPeopleForSupervisor(
            supervisorId,
            reviewStage
        )

    fun getTrainingRecordsForStudent(studentId: Long): Flow<List<TrainingRecordEntity>> =
        trainingDao.getTrainingRecordsForStudent(studentId)

    suspend fun insertTrainingRecord(record: TrainingRecordEntity): Long =
        trainingDao.insertTrainingRecord(record)

    fun getTrainingWeeksForRecord(recordId: Long): Flow<List<TrainingWeekEntity>> =
        trainingDao.getTrainingWeeksForRecord(recordId)

    suspend fun insertTrainingWeek(week: TrainingWeekEntity): Long =
        trainingDao.insertTrainingWeek(week)

    suspend fun getEvaluationForWeek(weekId: Long): WeeklyEvaluationEntity? =
        trainingDao.getEvaluationForWeek(weekId)

    suspend fun insertWeeklyEvaluation(evaluation: WeeklyEvaluationEntity): Long =
        trainingDao.insertWeeklyEvaluation(evaluation)

    fun getSupervisorLinksForRecord(recordId: Long): Flow<List<SupervisorLinkEntity>> =
        trainingDao.getSupervisorLinksForRecord(recordId)

    suspend fun insertSupervisorLink(link: SupervisorLinkEntity): Long =
        trainingDao.insertSupervisorLink(link)

    // ---------- My Training & Weekly Evaluation screens ----------

    suspend fun getUserByEmail(email: String): UserEntity? =
        trainingDao.getUserByEmail(email)

    suspend fun getLinkRequest(
        recordId: Long,
        supervisorId: Long
    ): SupervisorLinkEntity? =
        trainingDao.getLinkRequest(recordId, supervisorId)

    suspend fun getAcceptedFieldLink(
        recordId: Long,
        supervisorId: Long
    ): SupervisorLinkEntity? =
        trainingDao.getAcceptedFieldLink(recordId, supervisorId)

    fun observeUser(userId: Long): Flow<UserEntity?> =
        trainingDao.observeUser(userId)

    fun observeTrainingRecord(recordId: Long): Flow<TrainingRecordEntity?> =
        trainingDao.observeTrainingRecord(recordId)

    fun observeEvaluationsForRecord(recordId: Long): Flow<List<WeeklyEvaluationEntity>> =
        trainingDao.observeEvaluationsForRecord(recordId)

    fun observeSubmissionsForRecord(recordId: Long): Flow<List<TaskSubmissionEntity>> =
        trainingDao.observeSubmissionsForRecord(recordId)

    fun observeSupervisorsForRecord(recordId: Long): Flow<List<RecordSupervisorRow>> =
        trainingDao.observeSupervisorsForRecord(recordId)

    suspend fun confirmAttendance(weekId: Long, supervisorId: Long, now: Long): Boolean =
        DatabaseProvider.db.withTransaction {
            val week = trainingDao.notificationWeek(weekId) ?: return@withTransaction false
            val supervisor = DatabaseProvider.db.userDao().getUserById(supervisorId)
                ?: return@withTransaction false
            if (!supervisor.role.trim().equals("field", true) &&
                !supervisor.role.trim().equals("field supervisor", true)
            ) return@withTransaction false
            if (trainingDao.getAcceptedFieldLink(week.recordId, supervisorId) == null ||
                week.confirmedAt != null || week.confirmedBy != null
            ) return@withTransaction false
            val record = trainingDao.observeTrainingRecord(week.recordId).first()
                ?: return@withTransaction false
            trainingDao.insertTrainingWeek(week.copy(confirmedAt = now, confirmedBy = supervisorId))
            if (record.studentId != supervisorId) {
                NotificationEvents().publish(
                    record.studentId, NotificationEvent.WEEK_CONFIRMED, supervisor.fullName, weekId = weekId
                )
            }
            true
        }

    suspend fun submitAttendance(
        week: TrainingWeekEntity,
        studentId: Long,
        notificationBody: String
    ) {
        DatabaseProvider.db.withTransaction {
            val record = trainingDao.observeTrainingRecord(week.recordId).first()
            check(record?.studentId == studentId)
            val current = trainingDao.getTrainingWeeksForRecord(week.recordId).first()
                .firstOrNull { it.weekNo == week.weekNo }
            check(current?.confirmedBy == null && current?.confirmedAt == null)
            if (current != null && current.daysAttended == week.daysAttended &&
                current.durationMinutes == week.durationMinutes &&
                current.reportFileRef == week.reportFileRef && current.reportFileName == week.reportFileName
            ) return@withTransaction
            val inserted = trainingDao.insertTrainingWeek(week.copy(weekId = current?.weekId ?: 0L))
            val id = current?.weekId ?: inserted
            val field = trainingDao.getSupervisorLinksForRecord(week.recordId).first()
                .firstOrNull {
                    it.supervisorId != studentId && it.supervisorRole.trim().equals("field", true) &&
                        it.status.trim().equals("accepted", true)
                }
            if (field != null) {
                NotificationEvents().publish(
                    field.supervisorId, NotificationEvent.ATTENDANCE_SUBMITTED, notificationBody,
                    weekId = id
                )
            }
        }
    }

    suspend fun gradeWeek(evaluation: WeeklyEvaluationEntity, notificationBody: String) {
        DatabaseProvider.db.withTransaction {
            val week = checkNotNull(trainingDao.notificationWeek(evaluation.weekId))
            check(week.confirmedAt != null && week.confirmedBy != null)
            val academic = checkNotNull(DatabaseProvider.db.userDao().getUserById(evaluation.academicId))
            check(academic.role.trim().lowercase(java.util.Locale.ROOT) in setOf("academic", "academic supervisor"))
            check(trainingDao.getSupervisorLinksForRecord(week.recordId).first().any {
                it.supervisorId == academic.userId &&
                    it.supervisorRole.trim().lowercase(java.util.Locale.ROOT) in setOf("academic", "academic supervisor") &&
                    it.status.trim().equals("accepted", true)
            })
            val existing = trainingDao.getEvaluationForWeek(week.weekId)
            if (existing != null && existing.academicId == evaluation.academicId &&
                existing.gradeOutOf10 == evaluation.gradeOutOf10 && existing.comment == evaluation.comment
            ) return@withTransaction
            trainingDao.insertWeeklyEvaluation(evaluation.copy(evaluationId = existing?.evaluationId ?: 0L))
            val record = checkNotNull(trainingDao.observeTrainingRecord(week.recordId).first())
            if (record.studentId != evaluation.academicId) {
                NotificationEvents().publish(
                    record.studentId, NotificationEvent.WEEKLY_EVALUATION_ADDED, notificationBody,
                    weekId = week.weekId
                )
            }
        }
    }
    suspend fun canViewTrainingRecord(recordId: Long, supervisorId: Long, academic: Boolean): Boolean {
        val supervisor = DatabaseProvider.db.userDao().getUserById(supervisorId) ?: return false
        val role = if (academic) "academic" else "field"
        val actualRole = supervisor.role.trim().lowercase(java.util.Locale.ROOT)
        if (actualRole != role && actualRole != "$role supervisor") return false
        return trainingDao.getSupervisorLinksForRecord(recordId).first().any {
            it.supervisorId == supervisorId &&
                (it.supervisorRole.trim().equals(role, true) ||
                    it.supervisorRole.trim().equals("$role supervisor", true)) &&
                it.status.trim().equals("accepted", true)
        }
    }
}
