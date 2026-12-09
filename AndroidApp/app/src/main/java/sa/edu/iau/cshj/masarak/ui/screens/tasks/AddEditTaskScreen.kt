package sa.edu.iau.cshj.masarak.ui.screens.tasks

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.clickable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import sa.edu.iau.cshj.masarak.ui.components.DatePickerDialog
import sa.edu.iau.cshj.masarak.ui.components.AddAttachmentSheet
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Send
import sa.edu.iau.cshj.masarak.ui.components.AppBottomBar
import sa.edu.iau.cshj.masarak.ui.components.BottomBarItem
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import android.widget.Toast
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.collectAsState
import sa.edu.iau.cshj.masarak.R
import sa.edu.iau.cshj.masarak.ui.viewmodel.TaskFormUiState
import sa.edu.iau.cshj.masarak.ui.viewmodel.TaskFormViewModel
import androidx.activity.compose.rememberLauncherForActivityResult
import sa.edu.iau.cshj.masarak.ui.components.retainLocalDocument
import sa.edu.iau.cshj.masarak.ui.components.readLocalDocumentDetails
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import sa.edu.iau.cshj.masarak.data.DatabaseProvider
import sa.edu.iau.cshj.masarak.data.repository.TaskRepository
import sa.edu.iau.cshj.masarak.data.entity.TaskEntity
import sa.edu.iau.cshj.masarak.data.entity.TaskAttachmentEntity
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material.icons.outlined.Close
private val TaskNavy = Color(0xFF0C0D45)
private val TaskPaper = Color(0xFFF7F6F5)
private val TaskLine = Color(0xFFD9DADF)

@Composable


fun AddEditTaskRoute(
    onBackClick: () -> Unit,
    recordId: Long?,
    submissionId: Long? = null
) {
    val model = viewModel<TaskFormViewModel>(key = "task-form-$recordId-$submissionId") {
        TaskFormViewModel(TaskRepository(DatabaseProvider.db.taskDao()), recordId, submissionId)
    }
    val state by model.state.collectAsState()
    val context = LocalContext.current
    val resolver = context.applicationContext.contentResolver
    val attachmentFallback = stringResource(R.string.task_attachment)
    LaunchedEffect(state.saved, state.error) {
        if (state.saved) onBackClick()
        state.error?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
    }
    val onDocument: (Uri) -> Unit = { uri ->
        if (retainLocalDocument(context, uri)) {
            model.readAttachment {
                val document = readLocalDocumentDetails(resolver, uri, attachmentFallback)
                TaskAttachmentEntity(
                    submissionId = 0L,
                    fileName = document.name,
                    mimeType = document.mimeType,
                    sizeBytes = document.sizeBytes,
                    fileRef = uri.toString()
                )
            }
        }
    }
    var overlay by rememberSaveable { mutableStateOf("") }
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onDocument(uri)
            overlay = ""
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onDocument(uri)
            overlay = ""
        }
    }

    when (overlay) {

        "date" -> DatePickerDialog(
            onDismiss = { overlay = "" },
            onDateSelected = { date ->
                model.update { draft -> draft.copy(date = date) }
                overlay = ""
            }
        )

        "attachment" -> AddAttachmentSheet(
            onDismiss = { overlay = "" },
            onImageClick = {
                overlay = ""
                imagePicker.launch(arrayOf("image/*"))
            },
            onFileClick = {
                overlay = ""
                filePicker.launch(
                    arrayOf(
                        "application/pdf",
                        "application/msword",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                    )
                )
            }
        )
    }
    StudentTaskForm(
        onBackClick = onBackClick,
        submissionId = submissionId,
        state = state,
        onChange = model::update,
        onSubmit = model::save,
        dateFocused = overlay == "date",
        onPickDate = { overlay = "date" },
        onPickAttachment = { overlay = "attachment" }
    )
}

@Composable
internal fun StudentTaskForm(
    filled: Boolean = true,
    scrolled: Boolean = false,
    dateFocused: Boolean = false,
    showEvidenceRow: Boolean = true,
    onBackClick: () -> Unit = {},
    submissionId: Long? = null,
    state: TaskFormUiState = TaskFormUiState(),
    onChange: ((TaskFormUiState) -> TaskFormUiState) -> Unit = {},
    onSubmit: () -> Unit = {},
    onPickDate: () -> Unit = {},
    onPickAttachment: () -> Unit = {}
) {
    val taskTitle = state.title
    val timeSpent = state.hours
    val description = state.description
    val challenges = state.challenges
    val taskType = state.type
    val selectedDate = state.date
    val attachmentName = state.attachment?.fileName
    val removeAttachment = stringResource(R.string.task_remove_attachment)
    val savedAttachments = state.savedAttachments
    val removedAttachmentIds = state.removedAttachmentIds
    Column(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(0f to Color(0xFFE2ECF9), .24f to TaskPaper, 1f to TaskPaper)
        ).statusBarsPadding()
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.ArrowBack, stringResource(R.string.action_back), tint = TaskNavy, modifier = Modifier.size(21.dp).clickable(onClick = onBackClick))
            Spacer(Modifier.width(17.dp))
            Text(stringResource(R.string.tasks_add_task), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = TaskNavy)
        }
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            if (!scrolled) {
                Text(stringResource(R.string.add_edit_task_add_a_task_after_you_complete_it), fontSize = 13.sp, lineHeight = 17.sp, color = Color(0xFF55555F))

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TaskLabel(stringResource(R.string.add_edit_task_task_title))

                    OutlinedTextField(
                        value = taskTitle,
                        onValueChange = { onChange { draft -> draft.copy(title = it) } },
                        placeholder = {
                            Text(stringResource(R.string.add_edit_task_e_g_build_the_sign_up_form))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(15.dp)
                    )
                }

            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f)) {
                    TaskField(stringResource(R.string.task_form_date_completed),
                        selectedDate?.let { date ->
                            Instant.ofEpochMilli(date)
                                .atZone(ZoneId.systemDefault())
                                .format(
                                    DateTimeFormatter.ofPattern(
                                        "EEE, d MMM",
                                        Locale.ENGLISH
                                    )
                                )
                        } ?: stringResource(R.string.task_form_select_date)
                        , filled = selectedDate != null, icon = Icons.Outlined.CalendarToday, focused = dateFocused, onClick = onPickDate)
                }
                Box(Modifier.weight(1f)) {

                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        TaskLabel(stringResource(R.string.add_edit_task_time_spent))

                        OutlinedTextField(
                            value = timeSpent,
                            onValueChange = { newValue ->
                                if (newValue.isEmpty() ||
                                    newValue.matches(Regex("\\d*\\.?\\d*"))) {
                                    onChange { draft -> draft.copy(hours = newValue) }
                                }
                            },
                            placeholder = { Text(stringResource(R.string.task_hours_placeholder)) },
                            suffix = { Text(stringResource(R.string.hours_unit_short)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(15.dp),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal
                            )
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.add_edit_task_done_as), color = TaskNavy, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(25.dp)) {


                    TaskType(
                        label = stringResource(R.string.task_type_individual),
                        selected = taskType == "Individual",
                        onClick = { onChange { draft -> draft.copy(type = "Individual") } }
                    )

                    TaskType(
                        label = stringResource(R.string.task_type_team),
                        selected = taskType == "Team",
                        onClick = { onChange { draft -> draft.copy(type = "Team") } }
                    )


                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TaskLabel(stringResource(R.string.task_details_description))

                OutlinedTextField(
                    value = description,
                    onValueChange = { onChange { draft -> draft.copy(description = it) } },
                    placeholder = {
                        Text(stringResource(R.string.add_edit_task_what_did_you_do_and_how))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 98.dp),
                    minLines = 3,
                    shape = RoundedCornerShape(15.dp)
                )
            }


            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TaskLabel(stringResource(R.string.task_details_challenges), optional = true)

                OutlinedTextField(
                    value = challenges,
                    onValueChange = { onChange { draft -> draft.copy(challenges = it) } },
                    placeholder = {
                        Text(stringResource(R.string.add_edit_task_anything_that_made_it_harder))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 78.dp),
                    minLines = 2,
                    shape = RoundedCornerShape(15.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TaskLabel(stringResource(R.string.task_details_evidence), optional = true)
                if (showEvidenceRow) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(onClick = { if (!state.readingAttachment) onPickAttachment() }, shape = RoundedCornerShape(14.dp), color = Color.White, border = BorderStroke(1.dp, TaskLine)) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.AttachFile, null, Modifier.size(15.dp), tint = TaskNavy)
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.add_attachment_sheet_add_attachment), color = TaskNavy, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    savedAttachments
                        .filterNot { it.attachmentId in removedAttachmentIds }
                        .forEach { attachment ->                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF3F5F8)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AttachFile,
                                    contentDescription = null,
                                    tint = TaskNavy
                                )

                                Spacer(Modifier.width(8.dp))

                                Text(
                                    text = attachment.fileName,
                                    modifier = Modifier.weight(1f),
                                    fontSize = 12.sp
                                )

                                IconButton(
                                    onClick = {
                                        onChange { draft -> draft.copy(removedAttachmentIds = draft.removedAttachmentIds + attachment.attachmentId) }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.add_edit_task_remove_attachment),
                                        tint = Color.Red
                                    )
                                }

                            }
                        }
                    }

                    if (state.attachment != null) Surface(modifier = Modifier.weight(1f), shape = RoundedCornerShape(13.dp), color = Color.Transparent, border = BorderStroke(1.dp, Color(0xFFE1DFDB))) {
                        Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Image, null, Modifier.size(14.dp), tint = Color(0xFF00696E))
                            Spacer(Modifier.width(5.dp))

                            Text(
                                text = attachmentName ?: stringResource(R.string.task_attachment),
                                modifier = Modifier.weight(1f),
                                color = TaskNavy,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(7.dp))

                            Text(
                                text = "×",
                                modifier = Modifier.semantics { contentDescription = removeAttachment }.clickable {
                                    onChange { draft -> draft.copy(attachment = null) }
                                },
                                color = TaskNavy,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
        Surface(color = Color.White) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(if (state.canSave) R.string.task_form_ready else R.string.task_form_title_required),
                    color = Color(0xFF55555F), fontSize = 11.sp)
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = { onSubmit() },
                    enabled = filled && state.canSave && !state.loading && !state.saving && !state.readingAttachment,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TaskNavy)) {
                    Icon(Icons.Outlined.Send, null, Modifier.size(15.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.add_edit_task_submit_task), fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Box(Modifier.fillMaxWidth().background(TaskNavy).navigationBarsPadding()) {
            AppBottomBar(selectedItem = BottomBarItem.Home, thirdTabLabel = stringResource(R.string.nav_my_training))
        }
    }
}

@Composable
private fun TaskField(label: String, value: String, filled: Boolean, minHeight: Int = 52, icon: ImageVector? = null, suffix: String? = null, focused: Boolean = false, optional: Boolean = false, onClick: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        TaskLabel(label, optional, if (focused) Color(0xFF00696E) else TaskNavy)
        Surface(
            modifier = Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier), shape = RoundedCornerShape(15.dp),
            color = Color.White, border = BorderStroke(if (focused) 2.dp else 1.dp, if (focused) Color(0xFF00696E) else Color(0xFFA3A2A8))
        ) {
            Row(
                Modifier.fillMaxWidth().heightIn(min = minHeight.dp).padding(horizontal = 11.dp, vertical = 10.dp),
                verticalAlignment = if (minHeight > 52) Alignment.Top else Alignment.CenterVertically
            ) {
                Text(value, Modifier.weight(1f), color = if (filled) TaskNavy else Color(0xFF63636D), fontSize = 14.sp)
                if (suffix != null) Text(suffix, color = Color(0xFF63636D), fontSize = 13.sp)
                if (icon != null) {
                    Spacer(Modifier.width(4.dp))
                    Icon(icon, null, tint = TaskNavy, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun TaskLabel(label: String, optional: Boolean = false, color: Color = TaskNavy) {
    val optionalSuffix = stringResource(R.string.task_optional_suffix)
    Text(
        text = buildAnnotatedString {
            append(label)
            if (optional) {
                withStyle(SpanStyle(color = Color(0xFF74747E), fontWeight = FontWeight.Normal)) {
                    append(optionalSuffix)
                }
            }
        },
        color = color, fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold
    )
}

@Composable

private fun TaskType(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(18.dp)
                .border(
                    2.dp,
                    if (selected) TaskNavy else Color(0xFF64646C),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Box(
                    Modifier
                        .size(9.dp)
                        .background(TaskNavy, CircleShape)
                )
            }
        }

        Spacer(Modifier.width(10.dp))

        Text(
            text = label,
            color = TaskNavy,
            fontSize = 14.sp
        )
    }
}


@Preview(name = "Add task", widthDp = 390, heightDp = 844)
@Composable
private fun AddTaskPreview() = TaskPreviewFrame { StudentTaskForm(showEvidenceRow = false) }

@Preview(name = "Add task · scrolled", widthDp = 390, heightDp = 844)
@Composable
private fun AddTaskScrolledPreview() = TaskPreviewFrame { StudentTaskForm(scrolled = true) }

@Composable
private fun TaskPreviewFrame(content: @Composable () -> Unit) {
    MaterialTheme {
        Column(Modifier.fillMaxSize().background(TaskNavy)) {
            TaskPreviewStatusBar()
            Box(Modifier.weight(1f).fillMaxWidth()) {
                content()
            }
            Box(Modifier.fillMaxWidth().height(17.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.width(100.dp).height(4.dp)
                    .background(Color.White.copy(alpha = .45f), CircleShape))
            }
        }
    }
}

@Composable
private fun TaskPreviewStatusBar() {
    Box(Modifier.fillMaxWidth().height(28.dp).background(Color(0xFFE2ECF9)).padding(horizontal = 20.dp)) {
        Text("9:41", modifier = Modifier.align(Alignment.CenterStart),
            color = TaskNavy, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Canvas(Modifier.align(Alignment.CenterEnd).size(50.dp, 14.dp)) {
            val u = size.height / 14f
            repeat(4) { i ->
                val h = (3 + i * 2) * u
                drawRect(TaskNavy, Offset(i * 3 * u, 12 * u - h), Size(2 * u, h))
            }
            listOf(12f, 8f, 4f).forEach { d ->
                drawArc(TaskNavy, 225f, 90f, false,
                    topLeft = Offset((23f - d / 2) * u, (11f - d / 2) * u),
                    size = Size(d * u, d * u), style = Stroke(1.2f * u))
            }
            drawCircle(TaskNavy, u, Offset(23 * u, 11 * u))
            drawRect(TaskNavy, Offset(36 * u, 3 * u), Size(7 * u, 10 * u))
            drawRect(TaskNavy, Offset(38 * u, 1.5f * u), Size(3 * u, 2 * u))
        }
    }
}
