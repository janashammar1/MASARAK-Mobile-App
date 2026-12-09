
package sa.edu.iau.cshj.masarak.ui.components

import androidx.compose.ui.res.stringResource
import sa.edu.iau.cshj.masarak.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@Composable
fun MarkIncompleteDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val red = Color(0xFFC62828)
    val navy = Color(0xFF171725)
    val teal = Color(0xFF00696E)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.Start
            ) {
                // Error icon
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .background(
                            color = Color(0xFFFFE5E5),
                            shape = RoundedCornerShape(24.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Cancel,
                        contentDescription = stringResource(R.string.mark_incomplete_dialog_incomplete_warning),
                        tint = red,
                        modifier = Modifier.size(42.dp)
                    )
                }

                Spacer(modifier = Modifier.height(26.dp))

                Text(
                    text = stringResource(R.string.mark_incomplete_dialog_mark_as_incomplete),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = navy
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = stringResource(R.string.mark_incomplete_dialog_this_closes_the_task_jana_will_see_your_feedback),
                    fontSize = 18.sp,
                    lineHeight = 25.sp,
                    color = Color(0xFF666666)
                )

                Spacer(modifier = Modifier.height(32.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss
                    ) {
                        Text(
                            text = stringResource(R.string.date_picker_dialog_cancel),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = teal
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Button(
                        onClick = onConfirm,
                        modifier = Modifier.height(56.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = red
                        ),
                        contentPadding = PaddingValues(
                            horizontal = 22.dp,
                            vertical = 12.dp
                        )
                    ) {
                        Text(
                            text = stringResource(R.string.mark_incomplete_dialog_mark_incomplete),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
