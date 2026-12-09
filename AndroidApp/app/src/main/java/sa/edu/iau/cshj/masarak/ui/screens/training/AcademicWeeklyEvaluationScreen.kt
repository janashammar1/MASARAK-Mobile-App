package sa.edu.iau.cshj.masarak.ui.screens.training

import androidx.compose.ui.res.stringResource
import sa.edu.iau.cshj.masarak.R
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import sa.edu.iau.cshj.masarak.ui.components.BottomBarItem
import sa.edu.iau.cshj.masarak.ui.viewmodel.AcademicEvaluationUiState

import sa.edu.iau.cshj.masarak.ui.viewmodel.EvaluationWeekUi
import sa.edu.iau.cshj.masarak.ui.viewmodel.MasarakViewModelFactory
import sa.edu.iau.cshj.masarak.ui.viewmodel.AcademicGradeDraft
import sa.edu.iau.cshj.masarak.ui.viewmodel.TrainingViewModel

@Composable
fun AcademicWeeklyEvaluationRoute(
    recordId: Long,
    onBack: () -> Unit = {},
    onTabSelected: (BottomBarItem) -> Unit = {},
    academicEmail: String
) {
    val trainingViewModel: TrainingViewModel = viewModel(factory = MasarakViewModelFactory())
    val state by trainingViewModel.academicEvaluation.collectAsState()
    val drafts by trainingViewModel.gradeDrafts.collectAsState()

    LaunchedEffect(recordId, academicEmail) {
        trainingViewModel.loadAcademicEvaluation(recordId, academicEmail)
    }

    AcademicWeeklyEvaluationScreen(
        state = state,
        onBack = onBack,
        onTabSelected = onTabSelected,
        onRetry = { trainingViewModel.loadAcademicEvaluation(recordId, academicEmail) },
        drafts = drafts,
        onDraftChange = trainingViewModel::updateGradeDraft,
        onSave = { weekId, draft -> trainingViewModel.submitGradeDraft(weekId, draft, academicEmail) }
    )
}

@Composable
private fun AcademicWeeklyEvaluationScreen(
    state: AcademicEvaluationUiState,
    previewFrame: Boolean = false,
    onBack: () -> Unit = {},
    onTabSelected: (BottomBarItem) -> Unit = {},
    onRetry: () -> Unit = {},
    drafts: Map<Long, AcademicGradeDraft> = emptyMap(),
    onDraftChange: (Long, AcademicGradeDraft?) -> Unit = { _, _ -> },
    onSave: (Long, AcademicGradeDraft) -> Unit = { _, _ -> }
) {
    TrainingPage(
        BottomBarItem.MyTraining, academic = true, previewFrame = previewFrame, onTabSelected = onTabSelected,
        header = {
            Column {
                TrainingTitle(
                    state.studentName.ifBlank { stringResource(R.string.nav_weekly_evaluation) }, back = true,
                    subtitle = if (state.organization.isBlank()) null else stringResource(
                        R.string.academic_evaluation_subtitle,
                        state.organization, state.currentWeekNo, state.confirmedHours, state.targetHours
                    ),
                    onBack = onBack
                )
                // Tasks and Attendance live on the person details screen
                AcademicEvaluationTabs(onOtherTab = onBack)
            }
        }
    ) {
        when {
            state.accessDenied -> TrainingMessage(stringResource(R.string.training_record_access_denied))
            state.isLoading -> TrainingMessage(stringResource(R.string.ui_loading_weeks), loading = true)
            state.error != null -> TrainingMessage(stringResource(state.error), onRetry = onRetry)
            state.weeks.isEmpty() -> TrainingMessage(
                stringResource(
                    R.string.ui_1_s_hasn_t_submitted_any_training_weeks_yet,
                    state.studentName.ifBlank { stringResource(R.string.role_student) }
                )
            )
            else -> state.weeks.forEach { week ->
                AcademicWeekItem(week, week.weekId?.let(drafts::get), onDraftChange, onSave)
            }
        }
    }
}

@Composable
private fun AcademicEvaluationTabs(onOtherTab: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 10.dp)) {
        listOf(stringResource(R.string.tasks_tasks), stringResource(R.string.notification_category_attendance), stringResource(R.string.ui_weekly_evaluation)).forEachIndexed { index, label ->
            val selected = index == 2
            Box(
                Modifier.weight(1f).fillMaxHeight()
                    .then(if (selected) Modifier else Modifier.clickable(onClick = onOtherTab)),
                contentAlignment = Alignment.Center
            ) {
                Text(label, color = if (selected) TrainingNavy else TrainingMuted, fontSize = 14.sp,
                    lineHeight = 16.sp, textAlign = TextAlign.Center,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                if (selected) {
                    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth(.8f).height(3.dp)
                        .background(TrainingNavy, RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)))
                }
            }
        }
    }
    HorizontalDivider(color = TrainingLine)
}

/** One week: shows the saved grade, or the form when it isn't graded yet (or while editing). */
@Composable
private fun AcademicWeekItem(
    week: EvaluationWeekUi,
    existingDraft: AcademicGradeDraft?,
    onDraftChange: (Long, AcademicGradeDraft?) -> Unit,
    onSave: (Long, AcademicGradeDraft) -> Unit
) {
    val draft = existingDraft ?: AcademicGradeDraft(week.gradeText.orEmpty(), week.comment.orEmpty())
    val showForm = week.grade == null || draft.editing

    EvaluationWeek(week, supervisorName = stringResource(R.string.ui_you), showComment = !showForm) {
        if (!week.confirmed) {
            Spacer(Modifier.height(10.dp))
            TrainingText(stringResource(R.string.academic_weekly_evaluation_attendance_not_confirmed_by_the_field_supervisor_yet), 12, TrainingMuted)
        }
        if (showForm && week.weekId != null) {
            AcademicGradeForm(
                draft = draft,
                isEdit = week.grade != null,
                onCancel = if (week.grade != null) ({ onDraftChange(week.weekId, null) }) else null,
                onChange = { onDraftChange(week.weekId, it) },
                onSave = { onSave(week.weekId, draft) }
            )
        } else if (week.grade != null) {
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = { week.weekId?.let { onDraftChange(it, draft.copy(editing = true)) } }, contentPadding = PaddingValues(0.dp)) {
                Text(stringResource(R.string.academic_weekly_evaluation_edit_evaluation), color = TrainingNavy, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun AcademicGradeForm(
    draft: AcademicGradeDraft,
    isEdit: Boolean,
    onCancel: (() -> Unit)?,
    onChange: (AcademicGradeDraft) -> Unit,
    onSave: () -> Unit
) {
    HorizontalDivider(Modifier.padding(vertical = 6.dp), color = TrainingLine)
    TrainingText(stringResource(R.string.academic_weekly_evaluation_your_weekly_evaluation), 12, TrainingMuted, FontWeight.SemiBold)
    Spacer(Modifier.height(6.dp))
    TrainingText(stringResource(R.string.academic_weekly_evaluation_grade), 13, weight = FontWeight.SemiBold)
    Spacer(Modifier.height(4.dp))
    TrainingInput(
        draft.grade, { if (!draft.saving) onChange(draft.copy(grade = it.filter { c -> c.isDigit() || c == '.' }.take(4), error = null)) },
        suffix = stringResource(R.string.ui_10), placeholder = stringResource(R.string.ui_0_10), keyboardType = KeyboardType.Decimal,
        minHeight = 44, isError = draft.error != null
    )
    Spacer(Modifier.height(6.dp))
    val commentLabel = stringResource(R.string.evaluation_comment_label)
    val optionalLabel = stringResource(R.string.task_optional_suffix)
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(commentLabel) }
            withStyle(SpanStyle(color = TrainingMuted)) { append(optionalLabel) }
        },
        color = TrainingInk, fontSize = 13.sp
    )
    Spacer(Modifier.height(4.dp))
    TrainingInput(
        draft.comment, { if (!draft.saving) onChange(draft.copy(comment = it.take(500), error = null)) },
        placeholder = stringResource(R.string.evaluation_comment_hint), multiline = true, minHeight = 62
    )
    if (draft.error != null) {
        Spacer(Modifier.height(6.dp))
        TrainingText(stringResource(draft.error), 13, TrainingError, FontWeight.Medium)
    }
    Spacer(Modifier.height(8.dp))
    TrainingAction(
        label = stringResource(if (isEdit) R.string.evaluation_update else R.string.evaluation_save),
        loading = draft.saving,
        onClick = onSave
    )
    if (onCancel != null) {
        TextButton(onClick = onCancel, enabled = !draft.saving, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.date_picker_dialog_cancel), color = TrainingMuted, fontSize = 13.sp)
        }
    }
}

// ---------- Preview (sample data only, no database) ----------

private val previewAcademic = AcademicEvaluationUiState(
    isLoading = false, studentName = "Noura Almutairi",
    organization = "Nakheel Tech", currentWeekNo = 3, confirmedHours = "88", targetHours = "240",
    weeks = listOf(
        EvaluationWeekUi(3, 3, "14–18 September", listOf("Write unit tests for the cart"),
            null, null, null, R.string.evaluation_status_not_evaluated, true),
        EvaluationWeekUi(2, 2, "7–11 September", listOf("Review pull requests"),
            8f, "8", "Good start. Ask questions early when you’re stuck.", null, true)
    )
)

@Preview(name = "Academic Weekly Evaluation", widthDp = 390, heightDp = 844)
@Composable
private fun AcademicWeeklyEvaluationPreview() = MaterialTheme { AcademicWeeklyEvaluationScreen(previewAcademic, previewFrame = true) }