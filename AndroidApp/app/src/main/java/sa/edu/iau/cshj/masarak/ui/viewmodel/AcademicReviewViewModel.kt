package sa.edu.iau.cshj.masarak.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import sa.edu.iau.cshj.masarak.R
import sa.edu.iau.cshj.masarak.data.entity.TaskReviewEntity
import sa.edu.iau.cshj.masarak.data.repository.TaskReviewDetails
import sa.edu.iau.cshj.masarak.data.repository.TaskRepository

data class AcademicReviewUiState(
    val details: TaskReviewDetails? = null,
    val decision: String = "Partially Relevant",
    val comment: String = "",
    val saving: Boolean = false,
    val message: Int? = null
)

class AcademicReviewViewModel(
    private val repository: TaskRepository,
    private val submissionId: Long,
    private val reviewerId: Long
) : ViewModel() {
    private val mutableState = MutableStateFlow(AcademicReviewUiState())
    val state = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val details = repository.loadAcademicReview(submissionId, reviewerId)
                mutableState.value = AcademicReviewUiState(
                    details = details,
                    comment = details.feedback,
                    decision = details.decision ?: state.value.decision
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.value = state.value.copy(message = R.string.academic_review_unavailable)
            }
        }
    }

    fun choose(decision: String) {
        if (state.value.details != null && !state.value.saving) {
            mutableState.value = state.value.copy(decision = decision, message = null)
        }
    }

    fun edit(comment: String) {
        if (state.value.details != null && !state.value.saving) {
            mutableState.value = state.value.copy(comment = comment, message = null)
        }
    }

    fun save() {
        val draft = state.value
        if (draft.details == null || draft.saving) return
        if (draft.decision != "Relevant" && draft.comment.isBlank()) {
            mutableState.value = draft.copy(message = R.string.academic_review_note_required)
            return
        }

        mutableState.value = draft.copy(saving = true, message = null)
        viewModelScope.launch {
            val message = try {
                repository.saveAcademicReview(
                    TaskReviewEntity(
                        submissionId = submissionId,
                        reviewerId = reviewerId,
                        reviewStage = "Academic",
                        decision = draft.decision,
                        comment = draft.comment.trim().ifBlank { null },
                        reviewedAt = System.currentTimeMillis()
                    )
                )
                R.string.academic_review_saved
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                R.string.academic_review_failed
            }
            mutableState.value = draft.copy(message = message)
        }
    }

    fun clearMessage() {
        mutableState.value = state.value.copy(message = null)
    }
}
