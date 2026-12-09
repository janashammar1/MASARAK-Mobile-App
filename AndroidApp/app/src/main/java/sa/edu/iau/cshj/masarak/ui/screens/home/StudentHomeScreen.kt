package sa.edu.iau.cshj.masarak.ui.screens.home

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import sa.edu.iau.cshj.masarak.R
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.viewmodel.compose.viewModel
import sa.edu.iau.cshj.masarak.data.entity.UserEntity
import sa.edu.iau.cshj.masarak.ui.viewmodel.StudentHomeViewModel
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import sa.edu.iau.cshj.masarak.ui.components.AppBottomBar
import sa.edu.iau.cshj.masarak.ui.components.BottomBarItem

internal val MahaNavy = Color(0xFF0C0D45)
internal val MahaPaper = Color(0xFFF6F6F3)
internal val MahaInk = Color(0xFF191928)
internal val MahaMuted = Color(0xFF505058)
internal val MahaAqua = Color(0xFF75CBD1)
internal val MahaMint = Color(0xFFCEF0EF)
internal val MahaLilac = Color(0xFFE2E3F3)
internal val MahaGold = Color(0xFFF8E3B8)
internal val MahaLine = Color(0xFFDFDEDA)
internal val MahaRed = Color(0xFFB81320)

internal enum class MahaRole(val thirdTab: String, val unreadChat: Int) {
    Student("My Training", 2),
    Academic("Students", 0),
    Field("Trainees", 1)
}

@Composable
internal fun MahaScreen(role: MahaRole, onTabSelected: (BottomBarItem) -> Unit = {}, content: @Composable ColumnScope.() -> Unit) {
    MahaScreenLayout(role, previewStatusBar = false, onTabSelected = onTabSelected, content = content)
}

@Composable
private fun MahaScreenLayout(
    role: MahaRole,
    previewStatusBar: Boolean,
    onTabSelected: (BottomBarItem) -> Unit = {},
    chatUnreadCount: Int? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val background = if (role == MahaRole.Academic) {
        Brush.verticalGradient(listOf(MahaPaper, MahaPaper))
    } else {
        Brush.verticalGradient(
            0f to Color(0xFFDCE7F5),
            0.24f to MahaPaper,
            1f to MahaPaper
        )
    }
    Column(Modifier.fillMaxSize().background(MahaNavy)) {
        Column(Modifier.weight(1f).fillMaxWidth().background(background)) {
            if (previewStatusBar) MahaPreviewStatusBar()
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth()
                    .then(if (previewStatusBar) Modifier else Modifier.statusBarsPadding())
                    .verticalScroll(rememberScrollState())
                    .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 20.dp),
                content = content
            )
        }
        Box(Modifier.fillMaxWidth().background(MahaNavy).navigationBarsPadding()) {
            AppBottomBar(
                selectedItem = BottomBarItem.Home,
                thirdTabLabel = role.thirdTab,
                chatUnreadCount = chatUnreadCount ?: if (role == MahaRole.Student) 0 else role.unreadChat,
                onItemSelected = onTabSelected
            )
        }
    }
}

@Composable
internal fun MahaAvatar(initials: String, color: Color = MahaMint) {
    Box(Modifier.size(36.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
        Text(initials, color = MahaNavy, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
internal fun MahaHomeHeader(
    initials: String, fullName: String, subtitle: String,
    firstName: String, count: Int, avatar: Color, onNotifications: () -> Unit = {}
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        MahaAvatar(initials, avatar)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(fullName, color = MahaInk, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 17.sp)
            Text(subtitle, color = MahaMuted, fontSize = 12.sp, lineHeight = 15.sp)
        }
        BadgedBox(badge = {
            if (count > 0) {
                Badge(containerColor = MahaRed, contentColor = Color.White) { Text(count.toString()) }
            }
        }) {
            Surface(onClick = onNotifications, shape = RoundedCornerShape(15.dp), color = Color.White,
                border = androidx.compose.foundation.BorderStroke(1.dp, MahaLine)) {
                Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Notifications, contentDescription = stringResource(R.string.student_home_notifications),
                        tint = MahaInk, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    val greetingId = when (java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)) {
        in 0..11 -> R.string.home_greeting_morning
        in 12..17 -> R.string.home_greeting_afternoon
        else -> R.string.home_greeting_evening
    }
    val greeting = stringResource(greetingId, firstName)
    val nameIndex = greeting.lastIndexOf(firstName)
    Text(buildAnnotatedString {
        if (firstName.isEmpty() || nameIndex < 0) {
            append(greeting)
        } else {
            append(greeting.substring(0, nameIndex))
            withStyle(SpanStyle(color = Color(0xFF5D5491), fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.Bold)) { append(firstName) }
            append(greeting.substring(nameIndex + firstName.length))
        }
    }, color = MahaInk, fontSize = 25.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold)
    Spacer(Modifier.height(14.dp))
}

@Composable
internal fun MahaSummary(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(25.dp)
    Surface(shape = shape, shadowElevation = 8.dp, color = MahaNavy) {
        Box(Modifier.fillMaxWidth().clip(shape).background(
            Brush.linearGradient(listOf(MahaNavy, Color(0xFF202F57), MahaNavy),
                start = Offset(0f, 380f), end = Offset(1000f, 0f)))) {
            Canvas(Modifier.align(Alignment.TopEnd).offset(x = 18.dp, y = (-21).dp).size(107.dp)) {
                val w = size.width
                val h = size.height
                val star = Path().apply {
                    moveTo(w / 2f, 0f)
                    quadraticBezierTo(w * .56f, h * .43f, w, h / 2f)
                    quadraticBezierTo(w * .56f, h * .57f, w / 2f, h)
                    quadraticBezierTo(w * .44f, h * .57f, 0f, h / 2f)
                    quadraticBezierTo(w * .44f, h * .43f, w / 2f, 0f)
                    close()
                }
                drawPath(star, Color.White.copy(alpha = .13f))
            }
            Column(Modifier.fillMaxWidth().padding(18.dp), content = content)
        }
    }
}

@Composable
internal fun MahaSummaryLabel(icon: ImageVector, text: String, arrow: Boolean = false) {
    val tint = Color(0xFFC2C5DA)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(16.dp), tint = tint)
        Spacer(Modifier.width(8.dp))
        Text(text, Modifier.weight(1f), color = tint, fontSize = 12.sp, fontWeight = FontWeight.Medium)
        if (arrow) Icon(Icons.Outlined.ChevronRight, null, Modifier.size(18.dp), tint = tint)
    }
}

@Composable
internal fun MahaList(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(), color = Color.White,
        shape = RoundedCornerShape(17.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, MahaLine)
    ) { Column(content = content) }
}

@Composable
internal fun MahaListRow(
    title: String, subtitle: String, time: String? = null, unread: Boolean = false,
    leading: @Composable () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 13.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leading()
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = MahaInk, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 17.sp)
            Spacer(Modifier.height(4.dp))
            Text(subtitle, color = MahaMuted, fontSize = 12.sp, lineHeight = 15.sp)
        }
        if (time != null) {
            Spacer(Modifier.width(7.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(time, color = MahaMuted, fontSize = 11.sp)
                if (unread) {
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.size(7.dp).background(Color(0xFF00696E), CircleShape))
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Icon(Icons.Outlined.ChevronRight, null, Modifier.size(17.dp), tint = MahaMuted)
    }
}

@Composable
internal fun MahaTileIcon(icon: ImageVector, color: Color = MahaLilac, ink: Color = MahaNavy) {
    Box(Modifier.size(36.dp).background(color, RoundedCornerShape(10.dp)), contentAlignment = Alignment.Center) {
        Icon(icon, null, Modifier.size(20.dp), tint = ink)
    }
}

@Composable
fun StudentHomeRoute(
    onWeeklyEvaluation: () -> Unit = {},
    onTasksClick: () -> Unit = {},
    onAddTask: () -> Unit = {},
    onNotifications: () -> Unit = {},
    onTabSelected: (BottomBarItem) -> Unit = {},
    currentUser: UserEntity? = null,
    chatUnreadCount: Int? = null,
    homeViewModel: StudentHomeViewModel
) {
    val state by homeViewModel.state.collectAsState()
    // Prevent another account's state from being shown during an account switch.
    val visible = if (state.userId == currentUser?.userId) state else StudentHomeViewModel.State(isLoading = currentUser != null)
    StudentHomeScreen(
        onWeeklyEvaluation = onWeeklyEvaluation,
        onTasksClick = onTasksClick,
        onAddTask = onAddTask,
        onNotifications = onNotifications,
        onTabSelected = onTabSelected,
        currentUser = currentUser,
        state = visible,
        chatUnreadCount = chatUnreadCount ?: visible.unreadChats,
        onRetry = { homeViewModel.load(currentUser) }
    )
}

@Composable
private fun StudentHomeScreen(
    onWeeklyEvaluation: () -> Unit = {},
    previewStatusBar: Boolean = false,
    onTasksClick: () -> Unit = {},
    onAddTask: () -> Unit = {},
    onNotifications: () -> Unit = {},
    onTabSelected: (BottomBarItem) -> Unit = {},
    currentUser: UserEntity? = null,
    state: StudentHomeViewModel.State = StudentHomeViewModel.State(),
    chatUnreadCount: Int? = null,
    onRetry: () -> Unit = {}
) {
    val name = if (previewStatusBar) "Sara Alqahtani" else currentUser?.fullName.orEmpty()
    val firstName = name.trim().split(Regex("\\s+")).firstOrNull().orEmpty()
    val initials = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        .take(2).mapNotNull { it.firstOrNull() }.joinToString("").uppercase()
    val ready = previewStatusBar || (!state.isLoading && state.error == null && state.recordId != null)
    val minutes = if (previewStatusBar) 3000L else state.confirmedMinutes
    val target = if (previewStatusBar) 14400L else state.targetMinutes
    val week = if (previewStatusBar) 3 else state.currentWeek
    val subtitle = when {
        previewStatusBar -> stringResource(R.string.home_student_week, 3)
        currentUser == null -> stringResource(R.string.home_student_sign_in)
        state.isLoading -> stringResource(R.string.home_student_loading)
        state.error != null -> stringResource(R.string.home_student_role)
        state.recordId == null -> stringResource(R.string.home_student_no_record)
        state.notStarted -> stringResource(R.string.home_student_waiting_start)
        state.ended -> stringResource(R.string.home_student_ended)
        else -> stringResource(R.string.home_student_week, week)
    }
    val progress = if (target > 0L) (minutes.toDouble() / target).coerceIn(0.0, 1.0).toFloat() else 0f
    MahaScreenLayout(MahaRole.Student, previewStatusBar, onTabSelected, chatUnreadCount) {
        // Keep shared header compatible with SupervisorHomeScreen.
        MahaHomeHeader(initials.ifBlank { "?" }, name.ifBlank { stringResource(R.string.home_student_role) }, subtitle,
            firstName.ifBlank { stringResource(R.string.home_student_role) }, if (previewStatusBar) 2 else state.unreadNotifications,
            MahaMint, onNotifications)
        if (!previewStatusBar && state.isLoading && currentUser != null) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
        }
        if (!previewStatusBar && state.error != null) {
            Text(stringResource(state.error), color = MahaRed)
            TextButton(onClick = onRetry) { Text(stringResource(R.string.student_home_retry)) }
        }
        MahaSummary {
            MahaSummaryLabel(Icons.Outlined.AccessTime, stringResource(R.string.home_confirmed_training_hours))
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(if (ready) formatHomeHours(minutes) else "—", color = Color.White,
                    fontSize = 52.sp, lineHeight = 55.sp, fontWeight = FontWeight.Bold)
                Text(if (ready && target > 0) stringResource(R.string.home_target_hours, formatHomeHours(target)) else stringResource(R.string.hours_unit_short),
                    Modifier.padding(bottom = 5.dp), color = Color(0xFFC2C5DA),
                    fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth().height(7.dp).background(MahaLilac.copy(alpha = .24f), CircleShape)) {
                Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(MahaAqua, CircleShape))
            }
            Spacer(Modifier.height(12.dp))
            Surface(onClick = onAddTask, enabled = ready, shape = RoundedCornerShape(15.dp), color = MahaAqua) {
                Text(stringResource(R.string.student_home_add_task), Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    color = MahaNavy, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
        Spacer(Modifier.height(12.dp))
        if (!previewStatusBar && !state.isLoading && state.error == null && currentUser != null && state.recordId == null) {
            Text(stringResource(R.string.student_home_no_training_record_is_available_for_your_account), color = MahaMuted)
            Spacer(Modifier.height(12.dp))
        }
        val returned = if (previewStatusBar) 1 else state.returnedTasks
        val tasksSubtitle = when {
            !ready -> stringResource(R.string.home_training_unavailable)
            returned > 0 -> pluralStringResource(R.plurals.home_returned_tasks, returned, returned)
            else -> stringResource(R.string.home_no_returned_tasks)
        }
        val attendanceSubtitle = when {
            !ready -> stringResource(R.string.home_training_unavailable)
            state.notStarted -> stringResource(R.string.home_training_not_started)
            state.ended -> stringResource(R.string.home_attendance_hours)
            previewStatusBar || !state.hasCurrentWeek -> stringResource(R.string.home_add_attendance)
            state.currentWeekConfirmed -> stringResource(R.string.home_attendance_confirmed)
            else -> stringResource(R.string.home_attendance_pending)
        }
        val evaluationSubtitle = when {
            previewStatusBar -> "Week 2 · 9/10"
            !ready -> stringResource(R.string.home_training_unavailable)
            state.evaluationWeek == null -> stringResource(R.string.home_no_evaluation)
            else -> stringResource(R.string.home_weekly_grade, state.evaluationWeek, state.grade.toString())
        }
        MahaList {
            Box(Modifier.fillMaxWidth().clickable(enabled = ready, onClick = onTasksClick)) {
                MahaListRow(stringResource(R.string.tasks_tasks), tasksSubtitle) { MahaTileIcon(Icons.Outlined.TaskAlt) }
            }
            HorizontalDivider(color = MahaLine)
            Box(Modifier.fillMaxWidth().clickable(enabled = ready) { onTabSelected(BottomBarItem.MyTraining) }) {
                MahaListRow(stringResource(R.string.nav_my_training), attendanceSubtitle) {
                    MahaTileIcon(Icons.Outlined.WorkOutline, MahaMint, Color(0xFF00696E))
                }
            }
            HorizontalDivider(color = MahaLine)
            Box(Modifier.fillMaxWidth().clickable(enabled = ready && (previewStatusBar || state.evaluationWeek != null), onClick = onWeeklyEvaluation)) {
                MahaListRow(stringResource(R.string.nav_weekly_evaluation), evaluationSubtitle) {
                    MahaTileIcon(Icons.Outlined.FactCheck, MahaGold, Color(0xFF795A14))
                }
            }
        }
    }
}

private fun formatHomeHours(minutes: Long): String =
    if (minutes % 60L == 0L) (minutes / 60L).toString()
    else String.format(java.util.Locale.getDefault(), "%.1f", minutes / 60.0)

@Preview(name = "Student · Home", widthDp = 390, heightDp = 844)
@Composable
private fun StudentHomePreview() {
    Column(Modifier.fillMaxSize().background(MahaNavy)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            StudentHomeScreen(previewStatusBar = true)
        }
        Box(Modifier.fillMaxWidth().height(17.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.width(100.dp).height(4.dp)
                .background(Color.White.copy(alpha = .45f), CircleShape))
        }
    }
}

@Composable
private fun MahaPreviewStatusBar() {
    Box(Modifier.fillMaxWidth().height(28.dp).padding(horizontal = 20.dp)) {
        Text("9:41", modifier = Modifier.align(Alignment.CenterStart),
            color = MahaInk, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Canvas(Modifier.align(Alignment.CenterEnd).size(50.dp, 14.dp)) {
            val u = size.height / 14f
            repeat(4) { i ->
                val h = (3 + i * 2) * u
                drawRect(MahaInk, Offset(i * 3 * u, 12 * u - h), Size(2 * u, h))
            }
            listOf(12f, 8f, 4f).forEach { d ->
                drawArc(MahaInk, 225f, 90f, false,
                    topLeft = Offset((23f - d / 2) * u, (11f - d / 2) * u),
                    size = Size(d * u, d * u), style = Stroke(1.2f * u))
            }
            drawCircle(MahaInk, u, Offset(23 * u, 11 * u))
            drawRect(MahaInk, Offset(36 * u, 3 * u), Size(7 * u, 10 * u))
            drawRect(MahaInk, Offset(38 * u, 1.5f * u), Size(3 * u, 2 * u))
        }
    }
}
