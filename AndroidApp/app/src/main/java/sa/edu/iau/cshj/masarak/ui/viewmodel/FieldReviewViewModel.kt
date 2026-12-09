package sa.edu.iau.cshj.masarak.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import sa.edu.iau.cshj.masarak.R
import sa.edu.iau.cshj.masarak.data.repository.TaskReviewDetails
import sa.edu.iau.cshj.masarak.data.repository.FieldReviewFailure
import sa.edu.iau.cshj.masarak.data.repository.FieldReviewRepository

data class FieldReviewUiState(
    val details: TaskReviewDetails? = null,
    val feedback: String = "",
    val loading: Boolean = true,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val error: Int? = null
)

class FieldReviewViewModel(
    private val repository: FieldReviewRepository,
    private val submissionId: Long,
    private val reviewerId: Long
) : ViewModel() {
    private val mutableState = MutableStateFlow(FieldReviewUiState())
    val state = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val details = repository.load(submissionId, reviewerId)
                mutableState.value = FieldReviewUiState(details, details.feedback, loading = false)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = FieldReviewUiState(
                    loading = false,
                    error = (failure as? FieldReviewFailure)?.messageResource
                        ?: R.string.field_review_load_failed
                )
            }
        }
    }

    fun editFeedback(feedback: String) {
        if (!state.value.saving) mutableState.value = state.value.copy(feedback = feedback)
    }

    fun save(decision: String, feedback: String) {
        val current = state.value
        if (current.saving || current.saved || current.details == null) return
        if (decision != "Approved" && feedback.isBlank()) {
            mutableState.value = current.copy(error = R.string.field_review_feedback_required)
            return
        }
        mutableState.value = current.copy(saving = true, error = null)
        viewModelScope.launch {
            try {
                repository.save(submissionId, reviewerId, decision, feedback)
                mutableState.value = state.value.copy(saved = true, saving = false)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = state.value.copy(
                    saving = false,
                    error = (failure as? FieldReviewFailure)?.messageResource
                        ?: R.string.field_review_save_failed
                )
            }
        }
    }
}
