package sa.edu.iau.cshj.masarak

import androidx.compose.ui.res.stringResource
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import sa.edu.iau.cshj.masarak.data.entity.NotificationEntity
import sa.edu.iau.cshj.masarak.data.repository.NotificationTarget
import sa.edu.iau.cshj.masarak.notifications.NotificationSessionEffect
import sa.edu.iau.cshj.masarak.ui.viewmodel.NotificationSessionViewModel
import androidx.compose.ui.platform.LocalContext
import sa.edu.iau.cshj.masarak.ui.components.openLocalDocument
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.dialog
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import sa.edu.iau.cshj.masarak.ui.components.AppBottomBar
import sa.edu.iau.cshj.masarak.ui.components.BottomBarItem
import sa.edu.iau.cshj.masarak.ui.components.LinkPersonRoute
import sa.edu.iau.cshj.masarak.ui.components.LocalChatUnreadCount
import sa.edu.iau.cshj.masarak.ui.screens.auth.LoginRoute
import sa.edu.iau.cshj.masarak.ui.screens.chat.RoomChatRoute
import sa.edu.iau.cshj.masarak.ui.viewmodel.ChatViewModel
import sa.edu.iau.cshj.masarak.ui.screens.chat.RoomConversationRoute
import sa.edu.iau.cshj.masarak.ui.screens.home.StudentHomeRoute
import sa.edu.iau.cshj.masarak.ui.screens.home.SupervisorHomeRoute
import sa.edu.iau.cshj.masarak.ui.screens.notifications.NotificationsRoute
import sa.edu.iau.cshj.masarak.ui.screens.onboarding.SplashRoute
import sa.edu.iau.cshj.masarak.ui.screens.onboarding.TaskDetailsRoute
import sa.edu.iau.cshj.masarak.ui.screens.onboarding.TasksRoute
import sa.edu.iau.cshj.masarak.ui.screens.onboarding.WelcomeRoute
import sa.edu.iau.cshj.masarak.ui.screens.people.PeopleListRoute
import sa.edu.iau.cshj.masarak.ui.screens.people.PersonDetailRoute
import sa.edu.iau.cshj.masarak.ui.screens.profile.ProfileRoute
import sa.edu.iau.cshj.masarak.ui.screens.tasks.AddEditTaskRoute
import sa.edu.iau.cshj.masarak.ui.screens.tasks.ReviewRelevanceRoute
import sa.edu.iau.cshj.masarak.ui.screens.tasks.RoomFieldReviewRoute
import sa.edu.iau.cshj.masarak.ui.screens.training.AcademicWeeklyEvaluationRoute
import sa.edu.iau.cshj.masarak.ui.screens.training.MyTrainingRoute
import sa.edu.iau.cshj.masarak.ui.screens.training.WeeklyEvaluationRoute
import sa.edu.iau.cshj.masarak.ui.viewmodel.AuthViewModel
import sa.edu.iau.cshj.masarak.ui.viewmodel.MasarakViewModelFactory
import sa.edu.iau.cshj.masarak.ui.viewmodel.StudentHomeViewModel
import sa.edu.iau.cshj.masarak.ui.viewmodel.TaskViewModel
import java.util.Locale

@Composable
fun AppNavGraph() {
    val nav = rememberNavController()

    val authViewModel: AuthViewModel = viewModel(
        factory = MasarakViewModelFactory()
    )

    val currentUser =
        authViewModel.currentUser.collectAsState().value

    val studentContext: StudentHomeViewModel = viewModel(
        key = "navigation-student-context",
        factory = StudentHomeViewModel.Factory
    )

    val studentState =
        studentContext.state.collectAsState().value

    val studentAccount = currentUser?.takeIf {
        it.role.trim().equals(
            "student",
            ignoreCase = true
        )
    }

    val activeRecordId = studentState.recordId.takeIf {
        studentAccount != null &&
                studentState.userId == studentAccount.userId &&
                !studentState.isLoading &&
                studentState.error == null
    }

    LaunchedEffect(studentAccount?.userId) {
        studentContext.load(studentAccount)
    }

    val roomChat: ChatViewModel = viewModel(
        key = "room-chat-" + (currentUser?.userId ?: 0L),
        factory = MasarakViewModelFactory()
    )

    DisposableEffect(roomChat) {
        onDispose {
            roomChat.bind(null)
        }
    }

    LaunchedEffect(currentUser?.userId) {
        roomChat.bind(currentUser?.userId)
    }

    val chatInbox =
        roomChat.inbox.collectAsState().value

    val unreadChatCount =
        chatInbox.sumOf { it.unreadCount }

    fun normalizedRole(role: String): String? {
        return when (role.trim().lowercase(Locale.ROOT)) {
            "student" -> "student"
            "field", "field supervisor" -> "field"
            "academic", "academic supervisor" -> "academic"
            else -> null
        }
    }

    fun home(role: String): String {
        return if (role == "student") {
            "student_home"
        } else {
            "supervisor/$role"
        }
    }

    fun tabLabel(role: String): String {
        return when (role) {
            "academic" -> "Students"
            "field" -> "Trainees"
            else -> "My Training"
        }
    }

    fun returnToLogin() {
        nav.navigate("login") {
            popUpTo(nav.graph.id) {
                inclusive = false
                saveState = false
            }

            launchSingleTop = true
            restoreState = false
        }
    }

    fun logout() {
        authViewModel.logout()
        returnToLogin()
    }

    fun selectTab(
        role: String,
        item: BottomBarItem
    ) {
        val route = when (item) {
            BottomBarItem.Home -> home(role)

            BottomBarItem.Chat -> "chat/$role"

            BottomBarItem.Profile -> "profile/$role"

            BottomBarItem.MyTraining -> {
                if (role == "student") {
                    "my_training"
                } else {
                    "people/$role"
                }
            }
        }

        nav.navigate(route) {
            popUpTo(home(role))
            launchSingleTop = true
        }
    }

    LaunchedEffect(
        currentUser?.userId,
        currentUser?.role
    ) {
        val user = currentUser ?: return@LaunchedEffect

        val role = normalizedRole(user.role)
            ?: return@LaunchedEffect

        nav.navigate(home(role)) {
            popUpTo(nav.graph.id) {
                inclusive = false
                saveState = false
            }

            launchSingleTop = true
            restoreState = false
        }
    }

    val notificationContext = LocalContext.current
    val notificationScope = rememberCoroutineScope()
    val signedInUser = rememberUpdatedState(currentUser)
    val notificationSession: NotificationSessionViewModel = viewModel(factory = remember { MasarakViewModelFactory() })
    val openNotification: (NotificationEntity) -> Unit = open@{ notification ->
        val user = signedInUser.value ?: return@open
        val role = normalizedRole(user.role) ?: return@open
        if (notification.recipientId != user.userId) return@open
        notificationScope.launch {
            val target = try {
                notificationSession.resolve(notification.notificationId, user)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
            if (signedInUser.value?.userId != user.userId) return@launch
            val destination = when (target) {
                is NotificationTarget.StudentTask -> "task_details/${target.submissionId}"
                is NotificationTarget.SupervisorTask ->
                    if (role == "field") "review_task/${target.submissionId}"
                    else "review_relevance/${target.submissionId}"
                is NotificationTarget.SupervisorAttendance ->
                    "person/$role/${Uri.encode(target.studentName)}/${target.recordId}?attendance=true"
                is NotificationTarget.Conversation -> "conversation/$role/${target.conversationId}"
                is NotificationTarget.AcademicEvaluation -> "academic_weekly_evaluation/${target.recordId}"
                NotificationTarget.StudentAttendance -> "my_training"
                NotificationTarget.StudentEvaluation -> "weekly_evaluation"
                NotificationTarget.LinkRequest -> if (role == "student") "profile/$role" else "people/$role"
                null -> {
                    Toast.makeText(notificationContext, R.string.notification_target_unavailable, Toast.LENGTH_LONG).show()
                    "notifications/$role"
                }
            }
            nav.navigate(destination) { launchSingleTop = true }
        }
    }
    NotificationSessionEffect(currentUser, notificationSession, openNotification) {
        signedInUser.value?.role?.let(::normalizedRole)?.let { role ->
            Toast.makeText(notificationContext, R.string.notification_target_unavailable, Toast.LENGTH_LONG).show()
            nav.navigate("notifications/$role") { launchSingleTop = true }
        }
    }

    CompositionLocalProvider(
        LocalChatUnreadCount provides unreadChatCount
    ) {
        NavHost(
            navController = nav,
            startDestination = "splash"
        ) {
            composable("splash") {
                SplashRoute {
                    nav.navigate("welcome") {
                        popUpTo("splash") {
                            inclusive = true
                        }
                    }
                }
            }

            composable("welcome") {
                WelcomeRoute(
                    onGetStarted = {
                        nav.navigate("login")
                    }
                )
            }

            composable("login") {
                LoginRoute(authViewModel)
            }

            dialog("demo_roles") {
                Surface(
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = "Choose a demo role",
                            style =
                                MaterialTheme.typography.titleLarge
                        )

                        listOf(
                            "Student" to "student_home",
                            "Field Supervisor" to
                                    "supervisor/field",
                            "Academic Supervisor" to
                                    "supervisor/academic"
                        ).forEach { (label, route) ->
                            TextButton(
                                onClick = {
                                    nav.popBackStack()
                                    nav.navigate(route)
                                }
                            ) {
                                Text(label)
                            }
                        }

                        TextButton(
                            onClick = {
                                nav.popBackStack()
                            }
                        ) {
                            Text("Cancel")
                        }
                    }
                }
            }

            composable("supervisor/{role}") { entry ->
                val role = entry.arguments
                    ?.getString("role")
                    ?: "field"

                SupervisorHomeRoute(
                    isAcademic = role == "academic",
                    currentUser = currentUser,
                    onPeopleClick = {
                        nav.navigate("people/$role")
                    },
                    onNotifications = {
                        nav.navigate("notifications/$role")
                    },
                    onTabSelected = {
                        selectTab(role, it)
                    },
                    onPersonClick = { name, recordId ->
                        nav.navigate(
                            "person/$role/${Uri.encode(name)}/$recordId"
                        )
                    }
                )
            }

            composable("people/{role}") { entry ->
                val role = entry.arguments
                    ?.getString("role")
                    ?: "field"

                PeopleListRoute(
                    isAcademic = role == "academic",
                    supervisorId = currentUser?.userId,
                    onLinkClick = {
                        nav.navigate("link_person/$role")
                    },
                    onPersonClick = { name, recordId ->
                        nav.navigate(
                            "person/$role/${Uri.encode(name)}/$recordId"
                        )
                    },
                    onBottomBarItemSelected = {
                        selectTab(role, it)
                    }
                )
            }

            composable(
                "person/{role}/{name}/{recordId}?attendance={attendance}", arguments = listOf(navArgument("attendance") { type = NavType.BoolType; defaultValue = false })
            ) { entry ->
                val academic = entry.arguments
                    ?.getString("role") == "academic"

                val recordId = entry.arguments
                    ?.getString("recordId")
                    ?.toLongOrNull()
                    ?: 0L

                val personName = entry.arguments
                    ?.getString("name")

                val context = LocalContext.current
                PersonDetailRoute(
                    attendance = entry.arguments?.getBoolean("attendance") == true,
                    onReportClick = { openLocalDocument(context, it, "application/pdf") },
                    isAcademic = academic,
                    personName = personName,
                    recordId = recordId,
                    currentUserId = currentUser?.userId,
                    onBackClick = {
                        nav.popBackStack()
                    },
                    onReviewClick = { submissionId ->
                        nav.navigate(
                            "review_relevance/$submissionId"
                        )
                    },
                    onFieldReview = if (!academic) {
                        { submissionId ->
                            nav.navigate(
                                "review_task/$submissionId"
                            )
                        }
                    } else {
                        null
                    },
                    onEvaluation = if (
                        academic && recordId != 0L
                    ) {
                        {
                            nav.navigate(
                                "academic_weekly_evaluation/$recordId"
                            )
                        }
                    } else {
                        null
                    }
                )
            }

            composable("link_person/{role}") { entry ->
                LinkPersonRoute(
                    isAcademic = entry.arguments
                        ?.getString("role") == "academic",
                    currentUserId = currentUser?.userId,
                    onDismiss = {
                        nav.popBackStack()
                    }
                )
            }

            composable(
                "review_task/{submissionId}"
            ) { entry ->
                val submissionId = entry.arguments
                    ?.getString("submissionId")
                    ?.toLongOrNull()

                val userId = currentUser?.userId

                if (
                    submissionId != null &&
                    userId != null
                ) {
                    RoomFieldReviewRoute(
                        submissionId = submissionId,
                        reviewerId = userId,
                        onBack = {
                            nav.popBackStack()
                        },
                        onTab = {
                            selectTab("field", it)
                        }
                    )
                } else {
                    TextButton(
                        onClick = {
                            nav.popBackStack()
                        }
                    ) {
                        Text("Back")
                    }
                }
            }

            composable(
                "review_relevance/{submissionId}"
            ) { entry ->
                val submissionId = entry.arguments
                    ?.getString("submissionId")
                    ?.toLongOrNull()

                if (submissionId != null) {
                    ReviewRelevanceRoute(
                        submissionId = submissionId,
                        reviewerId = currentUser?.userId,
                        onBackClick = {
                            nav.popBackStack()
                        }
                    )
                } else {
                    TextButton(
                        onClick = {
                            nav.popBackStack()
                        }
                    ) {
                        Text("Back")
                    }
                }
            }

            composable("student_home") {
                StudentHomeRoute(
                    homeViewModel = studentContext,
                    currentUser = currentUser,
                    onWeeklyEvaluation = {
                        nav.navigate("weekly_evaluation")
                    },
                    onTasksClick = {
                        nav.navigate("tasks")
                    },
                    onNotifications = {
                        nav.navigate(
                            "notifications/student"
                        )
                    },
                    onTabSelected = {
                        selectTab("student", it)
                    },
                    onAddTask = {
                        nav.navigate("task_form")
                    }
                )
            }

            composable(
                "notifications/{role}"
            ) { entry ->
                val role = entry.arguments
                    ?.getString("role")
                    ?: "student"

                NotificationsRoute(
                    onNotificationClick = openNotification,
                    role = role,
                    currentUser = currentUser,
                    onBack = {
                        nav.popBackStack()
                    },
                    onTabSelected = {
                        selectTab(role, it)
                    }
                )
            }

            composable("chat/{role}") {
                val role = currentUser?.role
                    ?.let(::normalizedRole)
                    ?: "student"

                RoomChatRoute(
                    vm = roomChat,
                    thirdTabLabel = tabLabel(role),
                    academic = role == "academic",
                    onConversation = { id ->
                        nav.navigate(
                            "conversation/$role/$id"
                        )
                    },
                    onTab = {
                        selectTab(role, it)
                    }
                )
            }

            composable(
                "conversation/{role}/{id}"
            ) { entry ->
                val role = currentUser?.role
                    ?.let(::normalizedRole)
                    ?: "student"

                val id = entry.arguments
                    ?.getString("id")
                    ?.toLongOrNull()

                val userId = currentUser?.userId

                if (id != null && userId != null) {
                    RoomConversationRoute(
                        vm = roomChat,
                        userId = userId,
                        conversationId = id,
                        thirdTabLabel = tabLabel(role),
                        onBack = {
                            nav.popBackStack()
                        },
                        onTab = {
                            selectTab(role, it)
                        }
                    )
                } else {
                    TextButton(
                        onClick = {
                            nav.popBackStack()
                        }
                    ) {
                        Text("Back to Chat")
                    }
                }
            }

            composable("profile/{role}") {
                val user = currentUser

                val role = user?.let {
                    normalizedRole(it.role)
                }

                if (user == null || role == null) {
                    LaunchedEffect(Unit) {
                        logout()
                    }
                } else {
                    ProfileRoute(
                        userId = user.userId,
                        onLogout = {
                            logout()
                        },
                        bottomBar = {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        Color(0xFF0C0D45)
                                    )
                                    .navigationBarsPadding()
                            ) {
                                AppBottomBar(
                                    selectedItem =
                                        BottomBarItem.Profile,
                                    thirdTabLabel =
                                        tabLabel(role),
                                    chatUnreadCount = 0,
                                    onItemSelected = {
                                        selectTab(role, it)
                                    }
                                )
                            }
                        }
                    )
                }
            }

            composable("my_training") {
                MyTrainingRoute(
                    studentEmail =
                        studentAccount?.email.orEmpty(),
                    onTabSelected = {
                        selectTab("student", it)
                    }
                )
            }

            composable("weekly_evaluation") {
                WeeklyEvaluationRoute(
                    studentEmail =
                        studentAccount?.email.orEmpty(),
                    onBack = {
                        nav.popBackStack()
                    },
                    onTabSelected = {
                        selectTab("student", it)
                    }
                )
            }

            composable(
                "academic_weekly_evaluation/{recordId}"
            ) { entry ->
                AcademicWeeklyEvaluationRoute(
                    academicEmail =
                        currentUser?.email.orEmpty(),
                    recordId = entry.arguments
                        ?.getString("recordId")
                        ?.toLongOrNull()
                        ?: 0L,
                    onBack = {
                        nav.popBackStack()
                    },
                    onTabSelected = {
                        selectTab("academic", it)
                    }
                )
            }

            composable("tasks") {
                val taskViewModel: TaskViewModel = viewModel(
                    key = "student-tasks-${studentAccount?.userId}-$activeRecordId",
                    factory = MasarakViewModelFactory()
                )

                if (activeRecordId == null) {
                    Column(
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text(
                            text = if (studentState.isLoading) {
                                stringResource(R.string.home_student_loading)
                            } else {
                                stringResource(studentState.error
                                    ?: R.string.student_home_no_training_record_is_available_for_your_account)
                            }
                        )

                        TextButton(
                            onClick = {
                                nav.popBackStack()
                            }
                        ) {
                            Text("Back")
                        }
                    }

                    return@composable
                }

                TasksRoute(
                    taskViewModel = taskViewModel,
                    recordId = activeRecordId,
                    onBackClick = {
                        nav.popBackStack()
                    },
                    onTaskClick = { task ->
                        task.submissionId?.let { nav.navigate("task_details/$it") }
                    },
                    onAddTask = {
                        nav.navigate("task_form")
                    }
                )
            }

            composable(
                "task_details/{submissionId}",
                arguments = listOf(navArgument("submissionId") { type = NavType.LongType })
            ) { entry ->
                val submissionId = entry.arguments?.getLong("submissionId") ?: return@composable
                val studentId = studentAccount?.userId ?: return@composable
                TaskDetailsRoute(
                    submissionId = submissionId,
                    studentId = studentId,
                    onBackClick = { nav.popBackStack() },
                    onEditClick = { nav.navigate("task_form?submissionId=$submissionId") }
                )
            }

            composable(
                route = "task_form?submissionId={submissionId}",
                arguments = listOf(
                    navArgument("submissionId") {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) { backStackEntry ->
                AddEditTaskRoute(
                    recordId = activeRecordId,
                    onBackClick = {
                        nav.popBackStack()
                    },
                    submissionId = backStackEntry.arguments
                        ?.getLong("submissionId")
                        ?.takeIf { it > 0L }
                )
            }
        }
    }
}