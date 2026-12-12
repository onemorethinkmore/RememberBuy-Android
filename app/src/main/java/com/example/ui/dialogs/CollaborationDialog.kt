package com.example.ui.dialogs

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SharedListMember
import com.example.data.model.ShoppingList
import com.example.ui.components.StandardNavDialog
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.CrimsonSolid
import com.example.ui.theme.DarkButtonNeutral
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkCardSurface
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.EmeraldSolid
import com.example.ui.theme.InputLightGrayBorder
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OceanBlueSolid
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.OnCoralCTA
import com.example.ui.theme.OnDarkButtonNeutral
import com.example.ui.theme.PlumSolid
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.ui.theme.techoCardStyle
import com.example.util.AppLanguage
import com.example.util.Strings

@Composable
fun CollaborationDialog(
    isGuestMode: Boolean,
    currentUserId: String,
    currentList: ShoppingList?,
    members: List<SharedListMember>,
    isBusy: Boolean,
    lang: AppLanguage,
    onGoogleSignInClick: () -> Unit,
    onConvertCurrentList: (onResult: (Boolean, String) -> Unit) -> Unit,
    onCreateSharedList: (name: String, onResult: (Boolean, String) -> Unit) -> Unit,
    onJoinByCode: (code: String, onResult: (Boolean, String) -> Unit) -> Unit,
    onRegenerateCode: (onResult: (Boolean, String) -> Unit) -> Unit,
    onRemoveMember: (SharedListMember, onResult: (Boolean, String) -> Unit) -> Unit,
    onLeaveSharedList: (onResult: (Boolean, String) -> Unit) -> Unit,
    onConvertToPrivate: (dissolve: Boolean, onResult: (Boolean, String) -> Unit) -> Unit = { _, _ -> },
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var inviteInput by remember { mutableStateOf("") }
    var newSharedName by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var showConvertToPrivateConfirm by remember { mutableStateOf(false) }

    fun handleFeedback(success: Boolean, msg: String) {
        statusMessage = success to msg
        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }

    StandardNavDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkCardSurface,
        surfaceModifier = Modifier.testTag("collaboration_dialog")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(OceanBlueSolid),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = LucideIcons.Users,
                                contentDescription = Strings.collaborateDialogTitle(lang),
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Column {
                            Text(
                                text = Strings.collaborateDialogTitle(lang),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = WarmIvoryText
                            )
                            Text(
                                text = if (lang == AppLanguage.EN) {
                                    "Sync & shop together in real time"
                                } else {
                                    "與家人朋友即時同步更新清單與已購狀態"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmSandSubtext
                            )
                        }
                    }

                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = OceanBlueSolid,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("collab_close_x_btn")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(CloseCancelButtonBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = LucideIcons.X,
                                    contentDescription = Strings.close(lang),
                                    tint = OnCloseCancelButton,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = DarkWarmBorder)

                statusMessage?.let { (ok, msg) ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = (if (ok) EmeraldSolid else CrimsonSolid).copy(alpha = 0.13f),
                        border = BorderStroke(1.dp, (if (ok) EmeraldSolid else CrimsonSolid).copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (ok) EmeraldSolid else CrimsonSolid,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isGuestMode) {
                        // Guest Sign-In Gate
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .techoCardStyle(
                                    cornerRadius = 16.dp,
                                    elevation = 4.dp,
                                    containerColor = DarkCardElevated,
                                    borderColor = OceanBlueSolid.copy(alpha = 0.45f)
                                )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = Strings.guestCollabPrompt(lang),
                                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                                    color = WarmIvoryText
                                )
                                Button(
                                    onClick = onGoogleSignInClick,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CoralCTA,
                                        contentColor = OnCoralCTA
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("collab_google_signin_btn")
                                ) {
                                    Icon(LucideIcons.UserPlus, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = Strings.signInToCollabBtn(lang),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    } else {
                        // Signed-in Section 1: Current list collaboration management
                        if (currentList != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .techoCardStyle(
                                        cornerRadius = 16.dp,
                                        elevation = 4.dp,
                                        containerColor = DarkCardElevated,
                                        borderColor = if (currentList.isShared) OceanBlueSolid.copy(alpha = 0.55f) else DarkWarmBorder
                                    )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = currentList.name,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = WarmIvoryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (currentList.isShared) OceanBlueSolid else DarkButtonNeutral
                                        ) {
                                            Text(
                                                text = if (currentList.isShared) {
                                                    Strings.collaboratingBadge(
                                                        members.size.coerceAtLeast(currentList.memberUids.size),
                                                        lang
                                                    )
                                                } else {
                                                    if (lang == AppLanguage.EN) "Private" else "個人清單"
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (currentList.isShared) Color.White else OnDarkButtonNeutral,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    if (currentList.isShared) {
                                        val isOwner = currentList.ownerId == currentUserId

                                        // Invite Code Display & Actions
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = Color.White,
                                            border = BorderStroke(1.dp, OceanBlueSolid.copy(alpha = 0.4f)),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = Strings.inviteCodeLabel(lang),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = WarmSandSubtext
                                                )
                                                Text(
                                                    text = currentList.inviteCode.ifBlank { "--------" },
                                                    style = MaterialTheme.typography.headlineSmall.copy(
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        letterSpacing = 3.sp
                                                    ),
                                                    color = OceanBlueSolid,
                                                    modifier = Modifier.testTag("collab_invite_code_text")
                                                )
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Button(
                                                        onClick = {
                                                            val code = currentList.inviteCode
                                                            if (code.isNotBlank()) {
                                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                                cm.setPrimaryClip(ClipData.newPlainText("邀請碼", code))
                                                                Toast.makeText(context, "已複製邀請碼：$code", Toast.LENGTH_SHORT).show()
                                                            }
                                                        },
                                                        shape = RoundedCornerShape(50),
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = OceanBlueSolid,
                                                            contentColor = Color.White
                                                        ),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("collab_copy_code_btn")
                                                    ) {
                                                        Icon(LucideIcons.Copy, contentDescription = null, modifier = Modifier.size(14.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(Strings.copyCodeBtn(lang), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                    }

                                                    Button(
                                                        onClick = {
                                                            val code = currentList.inviteCode
                                                            val shareBody = if (lang == AppLanguage.EN) {
                                                                "Join my collaborative shopping list \"${currentList.name}\"!\nInvite code: $code"
                                                            } else {
                                                                "邀請你一起共同編輯「${currentList.name}」記住買清單！\n開啟「記住買」App 並輸入邀請碼：$code"
                                                            }
                                                            val sendIntent = Intent().apply {
                                                                action = Intent.ACTION_SEND
                                                                putExtra(Intent.EXTRA_TEXT, shareBody)
                                                                type = "text/plain"
                                                            }
                                                            context.startActivity(Intent.createChooser(sendIntent, Strings.shareInviteBtn(lang)))
                                                        },
                                                        shape = RoundedCornerShape(50),
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = EmeraldSolid,
                                                            contentColor = Color.White
                                                        ),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("collab_share_invite_btn")
                                                    ) {
                                                        Icon(LucideIcons.Share2, contentDescription = null, modifier = Modifier.size(14.dp))
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(Strings.shareInviteBtn(lang), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                                if (isOwner) {
                                                    Button(
                                                        onClick = {
                                                            onRegenerateCode { ok, msg -> handleFeedback(ok, msg) }
                                                        },
                                                        enabled = !isBusy,
                                                        shape = RoundedCornerShape(50),
                                                        colors = ButtonDefaults.buttonColors(
                                                            containerColor = DarkButtonNeutral,
                                                            contentColor = OnDarkButtonNeutral
                                                        ),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("collab_regenerate_code_btn")
                                                    ) {
                                                        Icon(LucideIcons.RefreshCw, contentDescription = null, modifier = Modifier.size(14.dp))
                                                        Spacer(modifier = Modifier.width(6.dp))
                                                        Text(Strings.regenerateCodeBtn(lang), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                                    }
                                                }
                                            }
                                        }

                                        // Members List
                                        val memberCount = members.size.coerceAtLeast(currentList.memberUids.size)
                                        Text(
                                            text = Strings.membersHeader(memberCount, lang),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = WarmIvoryText
                                        )
                                        if (members.isEmpty()) {
                                            Text(
                                                text = if (lang == AppLanguage.EN) "Syncing members..." else "正在同步協作成員列表…",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = WarmSandSubtext
                                            )
                                        } else {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                members.forEach { member ->
                                                    val isMe = member.uid == currentUserId
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = Color.White,
                                                        border = BorderStroke(0.8.dp, DarkWarmBorder),
                                                        modifier = Modifier.fillMaxWidth()
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                                modifier = Modifier.weight(1f)
                                                            ) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(28.dp)
                                                                        .clip(CircleShape)
                                                                        .background(if (member.isOwner) PlumSolid else OceanBlueSolid),
                                                                    contentAlignment = Alignment.Center
                                                                ) {
                                                                    Text(
                                                                        text = member.displayName.take(1).uppercase(),
                                                                        color = Color.White,
                                                                        fontWeight = FontWeight.Bold,
                                                                        fontSize = 13.sp
                                                                    )
                                                                }
                                                                Text(
                                                                    text = if (isMe) "${member.displayName} (我)" else member.displayName,
                                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                                    color = WarmIvoryText,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis,
                                                                    modifier = Modifier.weight(1f, fill = false)
                                                                )
                                                                Surface(
                                                                    shape = RoundedCornerShape(50),
                                                                    color = if (member.isOwner) PlumSolid.copy(alpha = 0.14f) else OceanBlueSolid.copy(alpha = 0.14f)
                                                                ) {
                                                                    Text(
                                                                        text = if (member.isOwner) Strings.ownerRoleBadge(lang) else Strings.editorRoleBadge(lang),
                                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                                        color = if (member.isOwner) PlumSolid else OceanBlueSolid,
                                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                                    )
                                                                }
                                                            }
                                                            if (isOwner && !isMe) {
                                                                IconButton(
                                                                    onClick = {
                                                                        onRemoveMember(member) { ok, msg -> handleFeedback(ok, msg) }
                                                                    },
                                                                    enabled = !isBusy,
                                                                    modifier = Modifier
                                                                        .size(36.dp)
                                                                        .testTag("collab_remove_member_${member.uid}")
                                                                ) {
                                                                    Icon(
                                                                        imageVector = LucideIcons.Trash2,
                                                                        contentDescription = Strings.delete(lang),
                                                                        tint = CrimsonSolid,
                                                                        modifier = Modifier.size(16.dp)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        Button(
                                            onClick = { showConvertToPrivateConfirm = true },
                                            enabled = !isBusy,
                                            shape = RoundedCornerShape(50),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = PlumSolid,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("collab_convert_to_private_btn")
                                        ) {
                                            Icon(LucideIcons.UserCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (isOwner) Strings.convertToPrivateBtn(lang) else Strings.convertToPrivateCopyBtn(lang),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        Button(
                                            onClick = {
                                                onConvertToPrivate(false) { ok, msg -> handleFeedback(ok, msg) }
                                            },
                                            enabled = !isBusy,
                                            shape = RoundedCornerShape(50),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = OceanBlueSolid,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("collab_copy_only_private_btn")
                                        ) {
                                            Icon(LucideIcons.Copy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (lang == AppLanguage.EN) "Copy to Personal List (Keep Sharing)" else "只複製為單人清單（保留協作）",
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        if (!isOwner) {
                                            Button(
                                                onClick = {
                                                    onLeaveSharedList { ok, msg -> handleFeedback(ok, msg) }
                                                },
                                                enabled = !isBusy,
                                                shape = RoundedCornerShape(50),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = CrimsonSolid,
                                                    contentColor = Color.White
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("collab_leave_list_btn")
                                            ) {
                                                Icon(LucideIcons.LogOut, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(Strings.leaveSharedListBtn(lang), fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    } else {
                                        // Private List -> Enable Collaboration CTA
                                        Text(
                                            text = if (lang == AppLanguage.EN) {
                                                "Convert this private list into a collaborative list to get a shareable invite code."
                                            } else {
                                                "目前為個人專屬清單，可一鍵升級為即時協作清單並取得邀請碼，清單內現有商品將完整保留同步。"
                                            },
                                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                            color = WarmSandSubtext
                                        )
                                        Button(
                                            onClick = {
                                                onConvertCurrentList { ok, msg -> handleFeedback(ok, msg) }
                                            },
                                            enabled = !isBusy,
                                            shape = RoundedCornerShape(50),
                                            colors = ButtonDefaults.buttonColors(
                                                // v54.54：多人協力掣底色轉藍色（同其他多人協力入口一致）
                                                containerColor = OceanBlueSolid,
                                                contentColor = Color.White
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("collab_convert_list_btn")
                                        ) {
                                            Icon(LucideIcons.Users, contentDescription = null, modifier = Modifier.size(17.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(Strings.convertToSharedBtn(lang), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        // Signed-in Section 2: Join via Invite Code
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .techoCardStyle(
                                    cornerRadius = 16.dp,
                                    elevation = 4.dp,
                                    containerColor = DarkCardElevated,
                                    borderColor = DarkWarmBorder
                                )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = Strings.joinByCodeTitle(lang),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = WarmIvoryText
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = inviteInput,
                                        onValueChange = { inviteInput = it.uppercase().take(12) },
                                        placeholder = { Text(Strings.inviteCodeHint(lang), fontSize = 13.sp) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            unfocusedContainerColor = DarkCardElevated,
                                            focusedContainerColor = DarkCardElevated,
                                            unfocusedBorderColor = InputLightGrayBorder,
                                            focusedBorderColor = OceanBlueSolid
                                        ),
                                        keyboardOptions = KeyboardOptions(
                                            capitalization = KeyboardCapitalization.Characters,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(
                                            onDone = {
                                                if (inviteInput.isNotBlank() && !isBusy) {
                                                    onJoinByCode(inviteInput) { ok, msg ->
                                                        if (ok) inviteInput = ""
                                                        handleFeedback(ok, msg)
                                                    }
                                                }
                                            }
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("collab_join_code_input")
                                    )
                                    Button(
                                        onClick = {
                                            onJoinByCode(inviteInput) { ok, msg ->
                                                if (ok) inviteInput = ""
                                                handleFeedback(ok, msg)
                                            }
                                        },
                                        enabled = inviteInput.trim().length >= 4 && !isBusy,
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = CoralCTA,
                                            contentColor = OnCoralCTA
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("collab_join_btn")
                                    ) {
                                        Text(Strings.joinNowBtn(lang), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        // Signed-in Section 3: Create New Collaborative List
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .techoCardStyle(
                                    cornerRadius = 16.dp,
                                    elevation = 4.dp,
                                    containerColor = DarkCardElevated,
                                    borderColor = DarkWarmBorder
                                )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = Strings.createSharedListTitle(lang),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = WarmIvoryText
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = newSharedName,
                                        onValueChange = { newSharedName = it.take(100) },
                                        placeholder = {
                                            Text(
                                                text = if (lang == AppLanguage.EN) "e.g. Family Groceries" else "例如：家庭每週採購清單",
                                                fontSize = 13.sp
                                            )
                                        },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            unfocusedContainerColor = DarkCardElevated,
                                            focusedContainerColor = DarkCardElevated,
                                            unfocusedBorderColor = InputLightGrayBorder,
                                            focusedBorderColor = EmeraldSolid
                                        ),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("collab_new_list_name_input")
                                    )
                                    Button(
                                        onClick = {
                                            val nameToUse = newSharedName.trim().ifBlank {
                                                if (lang == AppLanguage.EN) "Shared List" else "協作記住買"
                                            }
                                            onCreateSharedList(nameToUse) { ok, msg ->
                                                if (ok) newSharedName = ""
                                                handleFeedback(ok, msg)
                                            }
                                        },
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(50),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = EmeraldSolid,
                                            contentColor = Color.White
                                        ),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("collab_create_shared_list_btn")
                                    ) {
                                        Icon(LucideIcons.Plus, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (lang == AppLanguage.EN) "Create" else "建立",
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CloseCancelButtonBg,
                            contentColor = OnCloseCancelButton
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("collab_close_btn")
                    ) {
                        Text(Strings.close(lang), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
    }

    if (showConvertToPrivateConfirm && currentList != null && currentList.isShared) {
        val isOwner = currentList.ownerId == currentUserId
        AlertDialog(
            onDismissRequest = { showConvertToPrivateConfirm = false },
            containerColor = DarkCardSurface,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(
                    text = if (isOwner) Strings.convertToPrivateBtn(lang) else Strings.convertToPrivateCopyBtn(lang),
                    fontWeight = FontWeight.Bold,
                    color = WarmIvoryText
                )
            },
            text = {
                Text(
                    text = if (lang == AppLanguage.EN) {
                        if (isOwner) {
                            "Switch \"${currentList.name}\" back to a personal single-user list? All items will be preserved in your private list, real-time sharing will stop, and the invite code will be deactivated." +
                                (if (members.any { it.uid != currentUserId }) "\n\nAffected members: " + members.filter { it.uid != currentUserId }.joinToString(", ") { it.displayName.ifBlank { "Collaborator" } } + ". Online members will get a notice and can save a copy; use \"Copy to Personal List (Keep Sharing)\" to keep sharing." else "")
                        } else {
                            "Save a personal single-user copy of \"${currentList.name}\" with all items and leave this collaborative list? The original shared list will remain intact for other members."
                        }
                    } else {
                        if (isOwner) {
                            "確定要將「${currentList.name}」改為單人操作清單嗎？清單內所有商品會完整保留在您的個人清單中，並停止多人即時協作及使邀請碼失效。" +
                                (if (members.any { it.uid != currentUserId }) "\n\n受影響成員：" + members.filter { it.uid != currentUserId }.joinToString("、") { it.displayName.ifBlank { "協作者" } } + "。在線成員會收到「協力清單已解除」通知，可選擇儲存副本；若想保留協作，請用「只複製為單人清單（保留協作）」。" else "")
                        } else {
                            "確定要將「${currentList.name}」轉存為您的單人操作清單並退出協作嗎？原本的多人協作清單與其他成員不會受影響。"
                        }
                    },
                    color = WarmSandSubtext
                )
            },
            // v54.24：關閉放最右（AlertDialog 右邊係 confirmButton slot，故關閉掣放 confirm slot、確認動作放 dismiss slot）
            confirmButton = {
                Button(
                    onClick = { showConvertToPrivateConfirm = false },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CloseCancelButtonBg,
                        contentColor = OnCloseCancelButton
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(Strings.close(lang), fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                Button(
                    onClick = {
                        showConvertToPrivateConfirm = false
                        onConvertToPrivate(true) { ok, msg -> handleFeedback(ok, msg) }
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PlumSolid,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("collab_confirm_convert_private_btn")
                ) {
                    Text(Strings.confirm(lang), fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}
