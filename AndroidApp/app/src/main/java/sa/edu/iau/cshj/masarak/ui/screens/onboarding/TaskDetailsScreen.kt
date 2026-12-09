package sa.edu.iau.cshj.masarak.ui.screens.onboarding

import androidx.compose.ui.res.stringResource
import sa.edu.iau.cshj.masarak.data.entity.TaskAttachmentEntity
import sa.edu.iau.cshj.masarak.R
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import sa.edu.iau.cshj.masarak.ui.viewmodel.MasarakViewModelFactory
import sa.edu.iau.cshj.masarak.ui.viewmodel.TaskViewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sa.edu.iau.cshj.masarak.ui.components.AppBottomBar
import sa.edu.iau.cshj.masarak.ui.theme.DeepNavy
import sa.edu.iau.cshj.masarak.ui.theme.MASARAKTheme

enum class TaskStatus {
    RETURNED,
    WAITING_REVIEW,
    PARTIALLY_RELEVANT,
    NOT_RELEVANT,
    INCOMPLETE,
    RELEVANT
}

data class TaskDetails(
    val title: String,
    val date: String,
    val hours: String,
    val type: String,
    val description: String,
    val status: TaskStatus,
    val reviewer: String = "",
    val reviewComment: String = "",
    val supervisorComment: String = "",
    val supervisorTime: String = "",
    val challenges: String = "",

    val evidence: List<String> = emptyList(),
    val attachments: List<sa.edu.iau.cshj.masarak.data.entity.TaskAttachmentEntity> = emptyList(),
    val submissionId: Long? = null,
    val reviewStatusLabel: String = "Waiting for Field Review"
)

internal val sampleTask = TaskDetails(
    title = "Fix the navigation bug",
    date = "11 Sep",
    hours = "2h",
    type = "Individual",
    description = "Fixed the back button closing the app on the profile screen.",
    status = TaskStatus.RETURNED,
    reviewer = "Eng. Khalid",
    reviewComment = "Please add screenshots of the bug and of the fix. Update the details and resubmit.",
    evidence = listOf("navigation-screenshot.png", "bug-report.pdf")
)

@Composable
fun TaskDetailsRoute(
    submissionId: Long,
    studentId: Long,
    onBackClick: () -> Unit,
    onEditClick: () -> Unit
) {
    val model: TaskViewModel = viewModel(
        key = "student-task-details-$studentId-$submissionId",
        factory = MasarakViewModelFactory()
    )
    val state by model.studentDetails.collectAsState()
    LaunchedEffect(model, submissionId, studentId) { model.loadStudentDetails(submissionId, studentId) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val details = state.details
    if (details == null) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(24.dp)) {
            Text(stringResource(if (state.loading) R.string.field_review_loading else R.string.field_review_not_found))
            TextButton(onClick = onBackClick) { Text(stringResource(R.string.action_back)) }
        }
    } else {
        TaskDetailsScreen(
            task = details.submission.toTaskDetails(details.reviews).copy(attachments = details.attachments),
            onBackClick = onBackClick,
            onEditClick = onEditClick,
            onOpenAttachment = { attachment ->
                sa.edu.iau.cshj.masarak.ui.components.openLocalDocument(context, attachment.fileRef, attachment.mimeType)
            }
        )
    }
}

@Composable
fun TaskDetailsScreen(
    task: TaskDetails = sampleTask,
    onBackClick: () -> Unit = {},
    onEditClick: () -> Unit = {},
    onOpenAttachment: (TaskAttachmentEntity) -> Unit = {}
) {
    Scaffold(
        containerColor = Color(0xFFF7F7F3)
    ) { innerPadding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.action_back),
                        tint = DeepNavy,
                        modifier = Modifier
                            .size(24.dp)
                            .clickable { onBackClick() }
                    )

                    Spacer(modifier = Modifier.width(14.dp))

                    Text(
                        text = stringResource(R.string.task_details_task_details),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DeepNavy
                    )
                }
            }

            item {
                TaskInformationCard(task, onOpenAttachment)
            }

            item {
                Text(
                    text = stringResource(R.string.task_details_review),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = DeepNavy,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            item {
                ReviewSection(
                    task = task,
                    onEditClick = onEditClick
                )
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun TaskInformationCard(task: TaskDetails, onOpenAttachment: (TaskAttachmentEntity) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFFFFEF8)
        ),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Text(
                text = task.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = DeepNavy
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MetadataItem(Icons.Default.CalendarToday, task.date)
                MetadataItem(Icons.Default.AccessTime, stringResource(R.string.task_duration_hours, task.hours.removeSuffix("h")))
                MetadataItem(Icons.Default.PersonOutline, when (task.type) {
                    "Individual" -> stringResource(R.string.task_type_individual)
                    "Team" -> stringResource(R.string.task_type_team)
                    else -> task.type
                })
            }

            Spacer(modifier = Modifier.height(10.dp))
            DividerLine()
            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.task_details_description),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = DeepNavy
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = task.description,
                fontSize = 12.sp,
                color = Color(0xFF242424),
                lineHeight = 17.sp
            )

            if (task.challenges.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                DividerLine()
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.task_details_challenges),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DeepNavy
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = task.challenges,
                    fontSize = 13.sp,
                    color = Color(0xFF333333)
                )
            }

            if (task.evidence.isNotEmpty() || task.attachments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                DividerLine()
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stringResource(R.string.task_details_evidence),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DeepNavy
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val entries = if (task.attachments.isEmpty()) {
                        task.evidence.map { it to null }
                    } else {
                        task.attachments.map { it.fileName to it }
                    }
                    entries.forEach { (file, attachment) ->

                        val fileIcon = when {
                            file.endsWith(".png", ignoreCase = true) ||
                                    file.endsWith(".jpg", ignoreCase = true) ||
                                    file.endsWith(".jpeg", ignoreCase = true) ->
                                Icons.Default.Image

                            file.endsWith(".pdf", ignoreCase = true) ->
                                Icons.Default.PictureAsPdf

                            else -> Icons.Default.AttachFile
                        }

                        Row(
                            modifier = Modifier
                                .background(
                                    Color(0xFFF0EFE7),
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable(enabled = attachment != null) {
                                    if (attachment != null) {
                                        onOpenAttachment(attachment)
                                    }
                                }
                                .padding(
                                    horizontal = 9.dp,
                                    vertical = 7.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = fileIcon,
                                contentDescription = null,
                                tint = DeepNavy,
                                modifier = Modifier.size(14.dp)
                            )

                            Text(
                                text = file,
                                fontSize = 10.sp,
                                color = DeepNavy,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetadataItem(
    icon: ImageVector,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color(0xFF555555),
            modifier = Modifier.size(13.dp)
        )

        Text(
            text = text,
            fontSize = 11.sp,
            color = Color(0xFF242424)
        )
    }
}

@Composable
private fun DividerLine() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color(0xFFE6E3D9))
    )
}

@Composable
private fun ReviewSection(
    task: TaskDetails,
    onEditClick: () -> Unit
) {
    when (task.status) {

        TaskStatus.RETURNED -> {
            ReviewCard(
                color = Color(0xFFFFD98A),
                icon = Icons.Default.Assignment,
                title = stringResource(R.string.task_returned),
                message = task.reviewComment
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onEditClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFBDE8E5),
                    contentColor = DeepNavy
                )
            ) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    stringResource(R.string.task_details_edit_and_resubmit),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        TaskStatus.WAITING_REVIEW -> {
            ReviewCard(
                color = Color(0xFFE5E3EF),
                icon = Icons.Default.Schedule,
                title = taskReviewLabel(task.reviewStatusLabel),
                message = if (task.reviewStatusLabel == "Waiting for Academic Review") {
                    stringResource(R.string.task_field_approved_awaiting_academic)
                } else {
                    stringResource(R.string.task_awaiting_field)
                }
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (task.supervisorComment.isNotBlank()) {
                ReviewCard(
                    color = Color(0xFFFFE4A6),
                    icon = Icons.Default.Badge,
                    title = stringResource(R.string.role_field_supervisor),
                    message = task.supervisorComment,
                    time = task.supervisorTime
                )
            }
        }

        TaskStatus.PARTIALLY_RELEVANT -> {
            ReviewCard(
                color = Color(0xFFFFD98A),
                icon = Icons.Default.Contrast,
                title = stringResource(R.string.task_partially_relevant),
                message = task.reviewComment
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (task.supervisorComment.isNotBlank()) {
                ReviewCard(
                    color = Color(0xFFFFE4A6),
                    icon = Icons.Default.Badge,
                    title = stringResource(R.string.role_field_supervisor),
                    message = task.supervisorComment,
                    time = task.supervisorTime
                )
            }
        }

        TaskStatus.NOT_RELEVANT -> {
            ReviewCard(
                color = Color(0xFFFFDAD6),
                icon = Icons.Default.Cancel,
                title = stringResource(R.string.task_not_relevant),
                message = task.reviewComment
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (task.supervisorComment.isNotBlank()) {
                ReviewCard(
                    color = Color(0xFFFFE4A6),
                    icon = Icons.Default.Badge,
                    title = stringResource(R.string.role_field_supervisor),
                    message = task.supervisorComment,
                    time = task.supervisorTime
                )
            }
        }

        TaskStatus.INCOMPLETE -> {
            ReviewCard(
                color = Color(0xFFFFDAD6),
                icon = Icons.Default.Cancel,
                title = stringResource(R.string.task_incomplete),
                message = task.reviewComment
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.task_details_this_task_won_t_count_this_time_use_the_feedback_for),
                fontSize = 12.sp,
                color = Color(0xFF444444),
                lineHeight = 16.sp,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        TaskStatus.RELEVANT -> {
            ReviewCard(
                color = Color(0xFFC7ECC5),
                icon = Icons.Default.CheckCircle,
                title = stringResource(R.string.task_relevant),
                message = task.reviewComment
            )
        }
    }
}

@Composable
private fun ReviewCard(
    color: Color,
    icon: ImageVector,
    title: String,
    message: String,
    time: String = ""
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = color
        ),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = DeepNavy,
                    modifier = Modifier.size(15.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = DeepNavy,
                    modifier = Modifier.weight(1f)
                )

                if (time.isNotBlank()) {
                    Text(
                        text = time,
                        fontSize = 13.sp,
                        color = DeepNavy
                    )
                }
            }

            if (message.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = message,
                    fontSize = 12.sp,
                    color = Color(0xFF333333),
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(start = 23.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Task Details")
@Composable
private fun TaskDetailsPreview() {
    MASARAKTheme {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.weight(1f)) {
                TaskDetailsScreen(task = sampleTask)
            }

            AppBottomBar(
                selectedItem = null,
                onItemSelected = {}
            )
        }
    }
}




@Composable
internal fun taskReviewLabel(label: String): String {
    val resource = when (label) {
        "Returned for Updates" -> R.string.task_returned
        "Incomplete" -> R.string.task_incomplete
        "Relevant" -> R.string.task_relevant
        "Partially Relevant" -> R.string.task_partially_relevant
        "Not Relevant" -> R.string.task_not_relevant
        "Waiting for Field Review" -> R.string.task_waiting_field
        "Waiting for Academic Review" -> R.string.task_waiting_academic
        else -> return label
    }
    return stringResource(resource)
}