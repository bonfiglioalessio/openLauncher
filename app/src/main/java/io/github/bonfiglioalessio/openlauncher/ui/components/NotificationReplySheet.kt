package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.notification.HubNotificationItem
import io.github.bonfiglioalessio.openlauncher.data.notification.NotificationActionInfo
import io.github.bonfiglioalessio.openlauncher.ui.theme.SheetInk

@Immutable
data class PendingNotificationReply(
    val item: HubNotificationItem,
    val action: NotificationActionInfo,
)

/**
 * In-memory direct reply sheet for a notification's live `RemoteInput`.
 * Stores no text, PendingIntents, or RemoteInput objects beyond composition lifetime.
 */
@Composable
fun NotificationReplySheet(
    target: PendingNotificationReply,
    onSend: (replyText: String, fromChoice: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val item = target.item
    val action = target.action
    var text by remember(item.key, action.index) { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val canSend = text.isNotBlank()
    val sendLabel = stringResource(R.string.notif_reply_send)
    val hint = action.replyLabel.ifBlank { stringResource(R.string.notif_reply_hint) }

    LaunchedEffect(item.key, action.index, action.supportsFreeFormReply) {
        if (action.supportsFreeFormReply) {
            focusRequester.requestFocus()
        }
    }

    val submitFreeForm = {
        val trimmed = text.trim()
        if (trimmed.isNotEmpty()) {
            onSend(trimmed, false)
            onDismiss()
        }
    }

    NiagaraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 22.dp, vertical = 6.dp),
        ) {
            Text(
                text = item.appLabel,
                style = MaterialTheme.typography.labelMedium,
                color = SheetInk.copy(alpha = 0.62f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = item.title.ifEmpty { action.title },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = SheetInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.text.isNotEmpty() && item.title.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = SheetInk.copy(alpha = 0.68f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (action.quickReplies.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    action.quickReplies.forEach { choice ->
                        val chipShape = RoundedCornerShape(14.dp)
                        Text(
                            text = choice,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = SheetInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(chipShape)
                                .background(SheetInk.copy(alpha = 0.08f))
                                .border(1.dp, SheetInk.copy(alpha = 0.16f), chipShape)
                                .clickable(role = Role.Button) {
                                    onSend(choice, true)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            if (action.supportsFreeFormReply) {
                Spacer(modifier = Modifier.height(12.dp))
                val inputShape = RoundedCornerShape(16.dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(inputShape)
                            .background(SheetInk.copy(alpha = 0.08f))
                            .border(1.dp, SheetInk.copy(alpha = 0.14f), inputShape)
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                    ) {
                        if (text.isEmpty()) {
                            Text(
                                text = hint,
                                style = MaterialTheme.typography.bodyLarge,
                                color = SheetInk.copy(alpha = 0.45f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = text,
                            onValueChange = { text = it },
                            maxLines = 4,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = SheetInk),
                            cursorBrush = SolidColor(SheetInk),
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Send,
                            ),
                            keyboardActions = KeyboardActions(
                                onSend = { submitFreeForm() },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (canSend) SheetInk.copy(alpha = 0.16f)
                                else SheetInk.copy(alpha = 0.06f),
                            )
                            .clickable(
                                enabled = canSend,
                                role = Role.Button,
                                onClick = submitFreeForm,
                            )
                            .semantics { contentDescription = sendLabel },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_send),
                            contentDescription = null,
                            tint = SheetInk.copy(alpha = if (canSend) 0.95f else 0.35f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
