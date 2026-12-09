package sa.edu.iau.cshj.masarak.ui.screens.tasks

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import sa.edu.iau.cshj.masarak.R
import sa.edu.iau.cshj.masarak.data.DatabaseProvider
import sa.edu.iau.cshj.masarak.data.repository.FieldReviewRepository
import sa.edu.iau.cshj.masarak.ui.components.BottomBarItem
import sa.edu.iau.cshj.masarak.ui.components.openLocalDocument
import sa.edu.iau.cshj.masarak.ui.viewmodel.FieldReviewViewModel

@Composable
fun RoomFieldReviewRoute(
    submissionId: Long,
    reviewerId: Long,
    onBack: () -> Unit,
    onTab: (BottomBarItem) -> Unit
) {
    val model = viewModel<FieldReviewViewModel>(key = "field-review-$reviewerId-$submissionId") {
        FieldReviewViewModel(FieldReviewRepository(DatabaseProvider.db), submissionId, reviewerId)
    }
    val state by model.state.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(state.saved) {
        if (state.saved) onBack()
    }
    val details = state.details
    if (details == null) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(20.dp)) {
            Text(stringResource(if (state.loading) R.string.field_review_loading
                else state.error ?: R.string.field_review_not_found))
            TextButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
        }
        return
    }
    ReviewTaskScreen(
        submission = details.submission,
        studentName = details.studentName,
        evidenceName = "",
        attachments = details.attachments,
        onOpenAttachment = { openLocalDocument(context, it.fileRef, it.mimeType) },
        controlledFeedback = state.feedback,
        onFeedbackChange = model::editFeedback,
        saving = state.saving,
        errorMessage = state.error?.let { stringResource(it) },
        chatUnreadCount = 0,
        onBack = onBack,
        onBottomBarItemSelected = onTab,
        onSaveReview = model::save
    )
}
