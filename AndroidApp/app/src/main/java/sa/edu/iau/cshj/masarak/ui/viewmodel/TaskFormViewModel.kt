package sa.edu.iau.cshj.masarak.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import sa.edu.iau.cshj.masarak.R
import sa.edu.iau.cshj.masarak.data.entity.TaskAttachmentEntity
import sa.edu.iau.cshj.masarak.data.entity.TaskSubmissionEntity
import sa.edu.iau.cshj.masarak.data.repository.TaskRepository

data class TaskFormUiState(
    val title: String = "",
    val hours: String = "",
    val description: String = "",
    val challenges: String = "",
    val type: String = "Individual",
    val date: Long? = null,
    val attachment: TaskAttachmentEntity? = null,
    val savedAttachments: List<TaskAttachmentEntity> = emptyList(),
    val removedAttachmentIds: Set<Long> = emptySet(),
    val loading: Boolean = false,
    val saving: Boolean = false,
    val readingAttachment: Boolean = false,
    val saved: Boolean = false,
    val canSave: Boolean = false,
    val error: Int? = null
)

class TaskFormViewModel(
    private val repository: TaskRepository,
    private val recordId: Long?,
    private val submissionId: Long?
) : ViewModel() {
    private val mutableState = MutableStateFlow(TaskFormUiState(loading = submissionId != null))
    val state = mutableState.asStateFlow()
    private var loadFailed = false

    init {
        if (submissionId != null) {
            viewModelScope.launch {
                try {
                    val submission = repository.getSubmissionById(submissionId)
                    check(submission != null && repository.recordContainsTask(recordId, submission.taskId))
                    val attachments = repository.getAttachmentsForSubmission(submissionId).first()
                    val loaded = TaskFormUiState(
                        title = submission.title,
                        hours = (submission.durationMinutes / 60.0).toString().removeSuffix(".0"),
                        description = submission.description,
                        challenges = submission.challenges.orEmpty(),
                        type = submission.taskType,
                        date = submission.taskDate,
                        savedAttachments = attachments
                    )
                    mutableState.value = loaded.copy(canSave = valid(loaded))
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    loadFailed = true
                    mutableState.value = TaskFormUiState(error = R.string.task_form_load_failed)
                }
            }
        }
    }

    fun update(transform: (TaskFormUiState) -> TaskFormUiState) {
        val current = state.value
        if (current.loading || current.saving || current.saved || loadFailed) return
        val draft = transform(current)
        mutableState.value = draft.copy(canSave = valid(draft), error = null)
    }

    fun readAttachment(load: suspend () -> TaskAttachmentEntity) {
        val current = state.value
        if (current.loading || current.saving || current.saved || current.readingAttachment || loadFailed) return
        mutableState.value = current.copy(readingAttachment = true)
        viewModelScope.launch {
            try {
                val attachment = load()
                mutableState.value = state.value.copy(attachment = attachment, error = null)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.value = state.value.copy(error = R.string.document_unavailable)
            } finally {
                mutableState.value = state.value.copy(readingAttachment = false)
            }
        }
    }

    private fun valid(draft: TaskFormUiState): Boolean {
        val minutes = draft.hours.toDoubleOrNull()?.times(60)
        return recordId != null && recordId > 0 &&
            draft.title.isNotBlank() && draft.description.isNotBlank() && draft.date != null &&
            minutes != null && minutes.isFinite() && minutes >= 1 && minutes <= Int.MAX_VALUE.toDouble()
    }

    fun save() {
        val draft = state.value
        if (draft.loading || draft.saving || draft.saved || draft.readingAttachment || loadFailed || !valid(draft)) return
        val date = draft.date ?: return
        val record = recordId ?: return
        val hours = draft.hours.toDoubleOrNull() ?: return
        mutableState.value = draft.copy(saving = true, error = null)
        viewModelScope.launch {
            try {
                val submission = TaskSubmissionEntity(
                    taskId = 0L,
                    attemptNo = 1,
                    title = draft.title.trim(),
                    taskDate = date,
                    durationMinutes = (hours * 60).toInt(),
                    taskType = draft.type,
                    description = draft.description.trim(),
                    challenges = draft.challenges.trim().ifBlank { null },
                    submittedAt = System.currentTimeMillis()
                )
                if (submissionId == null) {
                    repository.saveNewTask(record, submission, draft.attachment)
                } else {
                    repository.resubmitTask(submissionId, submission, draft.removedAttachmentIds, draft.attachment)
                }
                mutableState.value = draft.copy(saved = true)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.value = draft.copy(error = R.string.task_form_save_failed)
            }
        }
    }
}
