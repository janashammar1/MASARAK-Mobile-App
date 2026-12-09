package sa.edu.iau.cshj.masarak.ui.viewmodel

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import sa.edu.iau.cshj.masarak.R
import sa.edu.iau.cshj.masarak.data.repository.LinkRequestRepository
import java.util.Locale

data class LinkPersonUiState(
    val email: String = "",
    val message: Int? = null,
    val loading: Boolean = false,
    val sent: Boolean = false
)

class LinkPersonViewModel(
    private val repository: LinkRequestRepository,
    private val supervisorId: Long,
    private val academic: Boolean
) : ViewModel() {
    private val mutableState = MutableStateFlow(LinkPersonUiState())
    val state = mutableState.asStateFlow()

    fun editEmail(value: String) {
        if (!state.value.loading && !state.value.sent) {
            mutableState.value = LinkPersonUiState(email = value)
        }
    }

    fun send() {
        val current = state.value
        if (current.loading || current.sent) return
        val email = current.email.trim().lowercase(Locale.ROOT)
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            mutableState.value = current.copy(message = R.string.link_invalid_email)
            return
        }
        mutableState.value = current.copy(message = null, loading = true)
        viewModelScope.launch {
            val result = try {
                repository.send(supervisorId, email, academic)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                R.string.link_send_failed
            }
            mutableState.value = current.copy(message = result, sent = result == R.string.link_sent_success)
        }
    }
}
