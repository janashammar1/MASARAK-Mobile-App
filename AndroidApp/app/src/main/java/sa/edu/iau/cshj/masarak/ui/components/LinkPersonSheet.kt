package sa.edu.iau.cshj.masarak.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import sa.edu.iau.cshj.masarak.R
import sa.edu.iau.cshj.masarak.data.DatabaseProvider
import sa.edu.iau.cshj.masarak.data.repository.LinkRequestRepository
import sa.edu.iau.cshj.masarak.ui.viewmodel.LinkPersonUiState
import sa.edu.iau.cshj.masarak.ui.viewmodel.LinkPersonViewModel
import sa.edu.iau.cshj.masarak.ui.screens.people.*

@Composable
fun LinkPersonRoute() {
    LinkPersonRoute(
        isAcademic = true,
        currentUserId = null
    )
}

@Composable
fun LinkPersonRoute(
    isAcademic: Boolean,
    currentUserId: Long?,
    onDismiss: () -> Unit = {}
) {
    val preview = LocalInspectionMode.current
    val model = if (!preview && currentUserId != null) {
        viewModel<LinkPersonViewModel>(key = "link-person-$currentUserId-$isAcademic") {
            LinkPersonViewModel(LinkRequestRepository(DatabaseProvider.db), currentUserId, isAcademic)
        }
    } else null
    val state = if (model == null) LinkPersonUiState() else model.state.collectAsState().value
    LinkPersonLayout(
        state = state,
        onEmailChange = { model?.editEmail(it) },
        onSend = { model?.send() },
        academic = isAcademic,
        currentUserId = currentUserId,
        preview = LocalInspectionMode.current,
        onDismiss = onDismiss
    )
}

@Composable
private fun LinkPersonLayout(
    state: LinkPersonUiState = LinkPersonUiState(),
    onEmailChange: (String) -> Unit = {},
    onSend: () -> Unit = {},
    academic: Boolean,
    currentUserId: Long?,
    preview: Boolean,
    onDismiss: () -> Unit = {}
) {


    Box(Modifier.fillMaxSize()) {

        // Load the background list for the current supervisor.
        PeopleListRoute(
            isAcademic = academic,
            supervisorId = currentUserId
        )

        Box(
            Modifier
                .matchParentSize()
                .background(PeopleNavy.copy(alpha = .32f))
                .clickable(
                    interactionSource = remember {
                        MutableInteractionSource()
                    },
                    indication = null,
                    onClick = onDismiss
                )
        )

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Color.White,
                    RoundedCornerShape(
                        topStart = 23.dp,
                        topEnd = 23.dp
                    )
                )
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
            ) {

                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 12.dp, bottom = 15.dp)
                        .width(34.dp)
                        .height(3.dp)
                        .background(
                            Color(0xFFD5D4CE),
                            CircleShape
                        )
                )

                PeopleText(
                    if (academic) "Link a student" else "Link a trainee",
                    17,
                    bold = true
                )

                Spacer(Modifier.height(8.dp))

                PeopleText(
                    stringResource(R.string.link_person_sheet_they_ll_get_your_request_in_their_profile_once_they),
                    13,
                    PeopleMuted
                )

                Spacer(Modifier.height(15.dp))

                PeopleText(
                    stringResource(R.string.link_person_sheet_university_email),
                    12,
                    bold = true
                )

                Spacer(Modifier.height(6.dp))

                OutlinedTextField(
                    value = state.email,
                    onValueChange = onEmailChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(stringResource(R.string.link_person_sheet_enter_student_s_email))
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.MailOutline,
                            contentDescription = null
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email
                    ),
                    enabled = !state.loading && !state.sent
                )

                if (state.message != null) {
                    Spacer(Modifier.height(8.dp))

                    Text(
                        text = stringResource(state.message),
                        color = if (!state.sent) {
                            Color(0xFFB3261E)
                        } else {
                            Color(0xFF18794E)
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(Modifier.height(15.dp))

                Button(
                    onClick = onSend,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    enabled = !state.loading && !state.sent,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PeopleNavy
                    ),
                    shape = RoundedCornerShape(13.dp)
                ) {
                    if (state.loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            Icons.Outlined.Send,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )

                        Spacer(Modifier.width(7.dp))

                        Text(
                            if (state.sent) "Request sent" else "Send request"
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
            }

            if (preview) {
                PeopleGestureBar(dark = false)
            } else {
                Spacer(Modifier.navigationBarsPadding())
            }
        }
    }
}

@Preview(
    name = "Academic · Link a student",
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun LinkStudentPreview() {
    MaterialTheme {
        LinkPersonLayout(
            academic = true,
            currentUserId = null,
            preview = true
        )
    }
}

@Preview(
    name = "Field · Link a trainee",
    widthDp = 390,
    heightDp = 844
)
@Composable
private fun LinkTraineePreview() {
    MaterialTheme {
        LinkPersonLayout(
            academic = false,
            currentUserId = null,
            preview = true
        )
    }
}