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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ShoppingItem
import com.example.data.model.ShoppingList
import com.example.ui.components.StandardNavDialog
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OceanBlueSolid
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.OnCoralCTA
import com.example.ui.theme.PlumSolid
import com.example.ui.theme.techoCardStyle

@Composable
fun ShareListDialog(
    list: ShoppingList,
    items: List<ShoppingItem>,
    onOpenCollaboration: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    val shareText = remember(list, items) {
        buildString {
            appendLine("🛒【${list.name}】記住買")
            if (list.isShared && list.inviteCode.isNotBlank()) {
                appendLine("👥 多人協作邀請碼：${list.inviteCode}")
            }
            val completed = items.count { it.isPurchased }
            appendLine("進度：已購 $completed / 共 ${items.size} 項")
            if (list.budget != null) {
                val totalPrice = items.sumOf { (it.price ?: 0.0) * it.quantity }
                appendLine("預計金額：約 HK$ ${totalPrice.toInt()} / 預算 HK$ ${list.budget.toInt()}")
            }
            appendLine("------------------------")
            if (items.isEmpty()) {
                appendLine("(清單目前無品項)")
            } else {
                items.forEach { item ->
                    val check = if (item.isPurchased) "[✓]" else "[ ]"
                    val priceStr = if (item.price != null) " (約 HK$ ${(item.price * item.quantity).toInt()})" else ""
                    val notesStr = if (item.notes.isNotBlank()) " - ${item.notes}" else ""
                    appendLine("$check ${item.name} x${item.quantity} ${item.unit}$priceStr$notesStr")
                }
            }
            appendLine("------------------------")
            appendLine("使用「記住買」App 整理匯出")
        }
    }

    StandardNavDialog(
        onDismissRequest = onDismiss,
        surfaceModifier = Modifier.testTag("share_list_dialog")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(PlumSolid),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = LucideIcons.Share2,
                    contentDescription = "分享清單",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = "分享清單",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(48.dp)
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
                        contentDescription = "關閉",
                        tint = OnCloseCancelButton,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        HorizontalDivider(color = DarkWarmBorder)

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text(
                text = "預覽分享文字：",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .techoCardStyle(
                        cornerRadius = 14.dp,
                        elevation = 4.dp,
                        containerColor = DarkCardElevated,
                        borderColor = DarkWarmBorder
                    )
            ) {
                Text(
                    text = shareText,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 14.sp,
                        lineHeight = 20.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(14.dp)
                )
            }
            if (onOpenCollaboration != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        onDismiss()
                        onOpenCollaboration()
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        // v54.54：多人協力掣底色轉藍色（同其他多人協力入口一致）
                        containerColor = OceanBlueSolid,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("share_dialog_open_collab_btn")
                ) {
                    Icon(LucideIcons.Users, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (list.isShared) "管理多人即時協作 / 邀請碼" else "升級為多人即時共同協作清單",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        HorizontalDivider(color = DarkWarmBorder)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = ClipData.newPlainText("記住買", shareText)
                    clipboard.setPrimaryClip(clip)
                    Toast.makeText(context, "已複製清單文字到剪貼簿", Toast.LENGTH_SHORT).show()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = OceanBlueSolid,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("copy_list_button")
            ) {
                Icon(LucideIcons.Copy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("複製", fontWeight = FontWeight.SemiBold)
            }

            Button(
                onClick = {
                    val sendIntent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(Intent.EXTRA_TEXT, shareText)
                        type = "text/plain"
                    }
                    val shareIntent = Intent.createChooser(sendIntent, "分享記住買清單至...")
                    context.startActivity(shareIntent)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoralCTA,
                    contentColor = OnCoralCTA
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("send_share_intent_button")
            ) {
                Icon(LucideIcons.Share2, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("分享", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CloseCancelButtonBg,
                    contentColor = OnCloseCancelButton
                ),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("close_share_dialog_btn")
            ) {
                Text("關閉", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
