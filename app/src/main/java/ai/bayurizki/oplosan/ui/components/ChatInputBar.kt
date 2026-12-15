package ai.bayurizki.oplosan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ai.bayurizki.oplosan.ui.PendingAttachment
import ai.bayurizki.oplosan.ui.theme.OplosanBackground
import ai.bayurizki.oplosan.ui.theme.OplosanBlue
import ai.bayurizki.oplosan.ui.theme.OplosanBlueSoft
import ai.bayurizki.oplosan.ui.theme.OplosanBorder
import ai.bayurizki.oplosan.ui.theme.OplosanBorderStrong
import ai.bayurizki.oplosan.ui.theme.OplosanRed
import ai.bayurizki.oplosan.ui.theme.OplosanSlateSoft
import ai.bayurizki.oplosan.ui.theme.OplosanTextMuted
import ai.bayurizki.oplosan.ui.theme.OplosanTextPrimary
import ai.bayurizki.oplosan.ui.theme.OplosanTextSecondary
import ai.bayurizki.oplosan.ui.theme.OplosanSurface
import ai.bayurizki.oplosan.ui.theme.OplosanWhite

@Composable
fun ChatInputBar(
    input: String,
    onInputChange: (String) -> Unit,
    pendingAttachments: List<PendingAttachment>,
    attachingCount: Int,
    isGenerating: Boolean,
    focusRequester: FocusRequester,
    onPickGallery: () -> Unit,
    onTakePhoto: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit
) {
    Surface(color = OplosanSurface, shadowElevation = 10.dp) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
        ) {
            HorizontalDivider(color = OplosanBorder)
            if (pendingAttachments.isNotEmpty() || attachingCount > 0) {
                PendingAttachmentsRow(
                    pending = pendingAttachments,
                    attachingCount = attachingCount,
                    onRemove = onRemoveAttachment
                )
                HorizontalDivider(color = OplosanBorder.copy(alpha = 0.7f))
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                val attachmentLimitReached = pendingAttachments.size + attachingCount >= 4
                FilledIconButton(
                    onClick = onPickGallery,
                    enabled = !attachmentLimitReached,
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = OplosanBlueSoft,
                        contentColor = OplosanBlue,
                        disabledContainerColor = OplosanSlateSoft,
                        disabledContentColor = OplosanTextMuted
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = "Lampirkan gambar dari galeri",
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(5.dp))
                FilledIconButton(
                    onClick = onTakePhoto,
                    enabled = !attachmentLimitReached,
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = OplosanBlueSoft,
                        contentColor = OplosanBlue,
                        disabledContainerColor = OplosanSlateSoft,
                        disabledContentColor = OplosanTextMuted
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoCamera,
                        contentDescription = "Ambil foto dengan kamera",
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(22.dp),
                    color = OplosanBackground,
                    border = BorderStroke(1.dp, OplosanBorderStrong)
                ) {
                    BasicTextField(
                        value = input,
                        onValueChange = onInputChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        textStyle = TextStyle(
                            color = OplosanTextPrimary,
                            fontSize = 15.sp,
                            lineHeight = 21.sp
                        ),
                        cursorBrush = SolidColor(OplosanRed),
                        maxLines = 6,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        decorationBox = { innerTextField ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                if (input.isEmpty()) {
                                    Text(
                                        text = "Tulis pesan...",
                                        color = OplosanTextMuted,
                                        fontSize = 15.sp,
                                        lineHeight = 21.sp
                                    )
                                }
                                innerTextField()
                            }
                        }
                    )
                }
                Spacer(Modifier.width(6.dp))
                if (isGenerating) {
                    FilledIconButton(
                        onClick = onStop,
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = OplosanRed,
                            contentColor = OplosanWhite
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "Stop Generate",
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    val canSend = (input.isNotBlank() || pendingAttachments.isNotEmpty()) && attachingCount == 0
                    FilledIconButton(
                        onClick = onSend,
                        enabled = canSend,
                        modifier = Modifier.size(44.dp),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = OplosanRed,
                            contentColor = OplosanWhite,
                            disabledContainerColor = OplosanBorder,
                            disabledContentColor = OplosanTextMuted
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ArrowUpward,
                            contentDescription = "Kirim pesan",
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingAttachmentsRow(
    pending: List<PendingAttachment>,
    attachingCount: Int,
    onRemove: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        pending.forEach { attachment ->
            Box(modifier = Modifier.size(62.dp)) {
                FileImage(
                    path = attachment.path,
                    modifier = Modifier
                        .size(62.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    contentDescription = "Pratinjau lampiran"
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .size(21.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC0F172A))
                        .clickable { onRemove(attachment.path) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Hapus lampiran",
                        tint = OplosanWhite,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
        repeat(attachingCount) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(OplosanSlateSoft),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = OplosanRed,
                    strokeWidth = 2.dp
                )
            }
        }
        if (pending.isNotEmpty()) {
            Text(
                text = "${pending.size}/4 gambar siap",
                style = MaterialTheme.typography.bodySmall,
                color = OplosanTextSecondary,
                modifier = Modifier.padding(start = 2.dp)
            )
        }
    }
}
