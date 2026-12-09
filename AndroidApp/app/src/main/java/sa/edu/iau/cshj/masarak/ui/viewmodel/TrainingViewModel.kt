
package sa.edu.iau.cshj.masarak.ui.viewmodel

import sa.edu.iau.cshj.masarak.R
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import sa.edu.iau.cshj.masarak.data.entity.TrainingRecordEntity
import sa.edu.iau.cshj.masarak.data.entity.TrainingWeekEntity
import sa.edu.iau.cshj.masarak.data.entity.UserEntity
import sa.edu.iau.cshj.masarak.data.entity.WeeklyEvaluationEntity
import sa.edu.iau.cshj.masarak.data.repository.TrainingRepository
import sa.edu.iau.cshj.masarak.data.dao.SupervisorPersonRow

data class AcademicGradeDraft(
    val grade: String,
    val comment: String,
    val editing: Boolean = false,
    val saving: Boolean = false,
    val error: Int? = null
)

class TrainingViewModel(
    private val trainingRepository: TrainingRepository,
    private val now: () -> Long = System::currentTimeMillis
) : ViewModel() {

    // People list
    private val _people =
        MutableStateFlow<List<SupervisorPersonRow>>(emptyList())
    val people: StateFlow<List<SupervisorPersonRow>> =
        _people.asStateFlow()

    private val _peopleLoading = MutableStateFlow(false)
    val peopleLoading: StateFlow<Boolean> =
        _peopleLoading.asStateFlow()

    private val _peopleError = MutableStateFlow<String?>(null)
    val peopleError: StateFlow<String?> =
        _peopleError.asStateFlow()

    private var peopleJob: Job? = null

    // Training records
    private val _trainingRecords =
        MutableStateFlow<List<TrainingRecordEntity>>(emptyList())
    val trainingRecords: StateFlow<List<TrainingRecordEntity>> =
        _trainingRecords.asStateFlow()

    private val _trainingWeeks =
        MutableStateFlow<List<TrainingWeekEntity>>(emptyList())
    val trainingWeeks: StateFlow<List<TrainingWeekEntity>> =
        _trainingWeeks.asStateFlow()

    fun loadTrainingRecords(studentId: Long) {
        viewModelScope.launch {
            trainingRepository
                .getTrainingRecordsForStudent(studentId)
                .collect { records ->
                    _trainingRecords.value = records
                }
        }
    }

    fun loadTrainingWeeks(recordId: Long) {
        viewModelScope.launch {
            trainingRepository
                .getTrainingWeeksForRecord(recordId)
                .collect { weeks ->
                    _trainingWeeks.value = weeks
                }
        }
    }

    // Load people for the current supervisor using user ID
    fun loadPeopleForSupervisor(
        supervisorId: Long,
        reviewStage: String
    ) {
        peopleJob?.cancel()

        if (supervisorId <= 0L) {
            _people.value = emptyList()
            _peopleError.value =
                "Unable to identify the current supervisor."
            _peopleLoading.value = false
            return
        }

        peopleJob = viewModelScope.launch {
            _peopleLoading.value = true
            _peopleError.value = null
            _people.value = emptyList()

            try {
                trainingRepository
                    .getPeopleForSupervisor(
                        supervisorId,
                        reviewStage
                    )
                    .collect { result ->
                        _people.value = result
                        _peopleLoading.value = false
                    }

            } catch (cancelled: CancellationException) {
                throw cancelled

            } catch (e: Exception) {
                _people.value = emptyList()
                _peopleError.value =
                    "Unable to load people. Please try again."
                _peopleLoading.value = false
            }
        }
    }

    suspend fun addTrainingRecord(
        record: TrainingRecordEntity
    ): Long =
        trainingRepository.insertTrainingRecord(record)

    suspend fun addTrainingWeek(
        week: TrainingWeekEntity
    ): Long =
        trainingRepository.insertTrainingWeek(week)

    suspend fun addWeeklyEvaluation(
        evaluation: WeeklyEvaluationEntity
    ): Long =
        trainingRepository.insertWeeklyEvaluation(evaluation)

    /**
     * Field supervisor confirms one attendance week.
     * Returns null when saved, or an error message.
     */
    suspend fun confirmAttendance(
        week: TrainingWeekEntity,
        currentUserId: Long
    ): Int? {

        if (currentUserId <= 0L) {
            return R.string.training_no_current_supervisor
        }

        if (week.weekId <= 0L || week.recordId <= 0L) {
            return R.string.training_attendance_invalid
        }

        return try {
            if (trainingRepository.confirmAttendance(week.weekId, currentUserId, now())) {
                null
            } else {
                R.string.training_confirmation_unavailable
            }

        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: Exception) {
            R.string.training_confirmation_failed
        }
    }

    suspend fun canViewTrainingRecord(recordId: Long, supervisorId: Long, academic: Boolean) =
        trainingRepository.canViewTrainingRecord(recordId, supervisorId, academic)


    private val _myTraining =
        MutableStateFlow(MyTrainingUiState())
    val myTraining: StateFlow<MyTrainingUiState> =
        _myTraining.asStateFlow()

    private val _weeklyEvaluation =
        MutableStateFlow(WeeklyEvaluationUiState())
    val weeklyEvaluation: StateFlow<WeeklyEvaluationUiState> =
        _weeklyEvaluation.asStateFlow()

    private val _academicEvaluation =
        MutableStateFlow(AcademicEvaluationUiState())
    val academicEvaluation: StateFlow<AcademicEvaluationUiState> =
        _academicEvaluation.asStateFlow()

    // The latest data read from Room (used when saving)
    private var snapshot = TrainingSnapshot()
    private var loadJob: Job? = null

    /** Combines every table the screens need into one snapshot that updates by itself. */
    private fun observeRecord(
        recordId: Long,
        student: UserEntity?
    ): Flow<TrainingSnapshot> = combine(
        trainingRepository.observeTrainingRecord(recordId),
        trainingRepository.getTrainingWeeksForRecord(recordId),
        trainingRepository.observeEvaluationsForRecord(recordId),
        trainingRepository.observeSubmissionsForRecord(recordId),
        trainingRepository.observeSupervisorsForRecord(recordId)
    ) { record, weeks, evaluations, submissions, supervisors ->
        TrainingSnapshot(
            student,
            record,
            weeks,
            evaluations,
            submissions,
            supervisors
        )
    }

    /** Student screens: find the student, pick the active training record, then watch it. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun loadStudentTraining(
        studentEmail: String = DEMO_STUDENT_EMAIL
    ) {
        loadJob?.cancel()

        _myTraining.value =
            MyTrainingUiState(isLoading = true)

        _weeklyEvaluation.value =
            WeeklyEvaluationUiState(isLoading = true)

        loadJob = viewModelScope.launch {
            try {
                val student =
                    trainingRepository.getUserByEmail(studentEmail)

                if (student == null) {
                    val message = "Student account not found."

                    _myTraining.value =
                        MyTrainingUiState(
                            isLoading = false,
                            error = message
                        )

                    _weeklyEvaluation.value =
                        WeeklyEvaluationUiState(
                            isLoading = false,
                            error = message
                        )

                    return@launch
                }

                trainingRepository
                    .getTrainingRecordsForStudent(student.userId)
                    .flatMapLatest { records ->

                        val record =
                            TrainingLogic.pickRecord(records, now())

                        if (record == null) {
                            flowOf(TrainingSnapshot(student = student))
                        } else {
                            observeRecord(record.recordId, student)
                        }
                    }
                    .collect { data ->
                        snapshot = data

                        _myTraining.value =
                            TrainingLogic.myTraining(data, now())

                        _weeklyEvaluation.value =
                            TrainingLogic.studentEvaluation(data, now())
                    }

            } catch (cancelled: CancellationException) {
                throw cancelled

            } catch (e: Exception) {
                val message =
                    "Could not load your training. Please try again."

                _myTraining.value =
                    MyTrainingUiState(
                        isLoading = false,
                        error = message
                    )

                _weeklyEvaluation.value =
                    WeeklyEvaluationUiState(
                        isLoading = false,
                        error = message
                    )
            }
        }
    }

    /** Academic screen: watch one student's record (recordId comes from the person details screen). */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun loadAcademicEvaluation(recordId: Long, academicEmail: String) {
        loadJob?.cancel()
        snapshot = TrainingSnapshot()

        _academicEvaluation.value =
            AcademicEvaluationUiState(isLoading = true)

        if (recordId <= 0L) {
            _academicEvaluation.value =
                AcademicEvaluationUiState(
                    isLoading = false,
                    error = "No student selected."
                )
            return
        }

        loadJob = viewModelScope.launch {
            try {
                val academic = trainingRepository.getUserByEmail(academicEmail)
                if (academic == null ||
                    !trainingRepository.canViewTrainingRecord(recordId, academic.userId, academic = true)
                ) {
                    _academicEvaluation.value = AcademicEvaluationUiState(isLoading = false, accessDenied = true)
                    return@launch
                }
                trainingRepository
                    .observeTrainingRecord(recordId)
                    .flatMapLatest { record ->

                        if (record == null) {
                            flowOf(TrainingSnapshot())
                        } else {
                            trainingRepository
                                .observeUser(record.studentId)
                                .flatMapLatest { student ->
                                    observeRecord(recordId, student)
                                }
                        }
                    }
                    .collect { data ->
                        snapshot = data

                        _academicEvaluation.value =
                            TrainingLogic.academicEvaluation(data, now())
                    }

            } catch (cancelled: CancellationException) {
                throw cancelled

            } catch (e: Exception) {
                _academicEvaluation.value =
                    AcademicEvaluationUiState(
                        isLoading = false,
                        error = "Could not load the evaluations. Please try again."
                    )
            }
        }
    }

    /**
     * Student submits (or edits) the current week.
     * Returns null when saved, or an error message to show on the screen.
     */
    suspend fun submitCurrentWeek(
        daysText: String,
        hoursText: String,
        reportFileName: String?,
        reportFileRef: String?
    ): Int? {

        val record =
            snapshot.record ?: return R.string.training_no_record

        val state = _myTraining.value

        if (!state.canSubmitCurrentWeek) {
            return R.string.training_week_unavailable
        }

        val input =
            TrainingLogic.validateWeek(daysText, hoursText)

        if (input.error != null) return input.error

        val reportName =
            reportFileName?.takeIf { it.isNotBlank() }
                ?: return R.string.training_report_required

        val reportRef =
            reportFileRef?.takeIf { it.isNotBlank() }
                ?: return R.string.training_report_required

        return try {
            val existing = snapshot.weeks
                .filter { it.weekNo == state.currentWeekNo }
                .maxByOrNull { it.submittedAt }

            if (existing?.confirmedAt != null) {
                return R.string.training_week_already_confirmed
            }

            val week = TrainingWeekEntity(
                weekId = existing?.weekId ?: 0L,
                recordId = record.recordId,
                weekNo = state.currentWeekNo,
                daysAttended = input.days,
                durationMinutes = input.minutes,
                reportFileName = reportName,
                reportFileRef = reportRef,
                submittedAt = now()
            )

            trainingRepository.submitAttendance(
                week,
                record.studentId,
                "${snapshot.student?.fullName ?: "A student"} submitted Week ${state.currentWeekNo} attendance."
            )
            null

        } catch (cancelled: CancellationException) {
            throw cancelled

        } catch (e: Exception) {
            R.string.training_week_save_failed
        }
    }

    /**
     * Academic supervisor saves (or edits) the grade of one week.
     * Returns null when saved, or an error message to show on the screen.
     */
    private val gradeDraftState = MutableStateFlow<Map<Long, AcademicGradeDraft>>(emptyMap())
    val gradeDrafts = gradeDraftState.asStateFlow()

    fun updateGradeDraft(weekId: Long, draft: AcademicGradeDraft?) {
        gradeDraftState.value = if (draft == null) gradeDraftState.value - weekId
        else gradeDraftState.value + (weekId to draft)
    }

    fun submitGradeDraft(weekId: Long, draft: AcademicGradeDraft, academicEmail: String) {
        if (gradeDraftState.value[weekId]?.saving == true) return
        updateGradeDraft(weekId, draft.copy(saving = true, error = null))
        viewModelScope.launch {
            val result = saveEvaluation(weekId, draft.grade, draft.comment, academicEmail)
            updateGradeDraft(weekId, if (result == null) null else draft.copy(saving = false, error = result))
        }
    }

    suspend fun saveEvaluation(
        weekId: Long,
        gradeText: String,
        commentText: String,
        academicEmail: String = DEMO_ACADEMIC_EMAIL
    ): Int? {

        val input =
            TrainingLogic.validateGrade(gradeText, commentText)

        if (input.error != null) return input.error

        val week =
            snapshot.weeks.firstOrNull { it.weekId == weekId }
                ?: return R.string.evaluation_week_not_submitted

        return try {
            val academic =
                trainingRepository.getUserByEmail(academicEmail)
                    ?: return R.string.evaluation_account_missing

            trainingRepository.gradeWeek(
                WeeklyEvaluationEntity(
                    weekId = weekId,
                    academicId = academic.userId,
                    gradeOutOf10 = input.grade,
                    comment = input.comment,
                    gradedAt = now()
                ),
                "Week ${week.weekNo} graded: ${TrainingLogic.gradeText(input.grade)} / 10"
            )
            null

        } catch (cancelled: CancellationException) {
            throw cancelled

        } catch (e: Exception) {
            R.string.evaluation_save_failed
        }
    }
}
