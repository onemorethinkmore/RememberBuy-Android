package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.repository.LocalShoppingStorage
import com.example.ui.components.StandardNavDialog
import com.example.ui.theme.AccentColorChoices
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.BurntTerracotta
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.ThemeSettings
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.util.AppLanguage
import com.example.util.Strings

/**
 * v54.26 外觀設定：模式（跟隨系統／淺色／暗黑）+ 自訂主色（8 色板）。
 * 即揀即變（ThemeSettings 全域狀態），同時寫入 SharedPreferences 記住。
 */
@Composable
fun AppearanceDialog(
    lang: AppLanguage,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val store = remember { LocalShoppingStorage(context.applicationContext) }

    StandardNavDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 標題行
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // v54.52：標題前加返個 icon（Sparkles 圓底，同「我的」頁入口 icon 一樣）
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(CoralCTA),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Sparkles,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = Strings.appearanceTitle(lang),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarmIvoryText,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = LucideIcons.X,
                        contentDescription = Strings.close(lang),
                        tint = WarmSandSubtext,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // 模式
            Text(
                text = Strings.appearanceModeLabel(lang),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = WarmSandSubtext
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    AppThemeMode.SYSTEM to Strings.appearanceModeSystem(lang),
                    AppThemeMode.LIGHT to Strings.appearanceModeLight(lang),
                    AppThemeMode.DARK to Strings.appearanceModeDark(lang)
                ).forEach { (mode, label) ->
                    val selected = ThemeSettings.mode == mode
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) CoralCTA else DarkCardElevated)
                            .border(
                                1.dp,
                                if (selected) CoralCTA else DarkWarmBorder,
                                RoundedCornerShape(50)
                            )
                            .clickable {
                                ThemeSettings.mode = mode
                                store.saveThemeModeName(mode.name)
                            }
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else WarmIvoryText,
                            maxLines = 1
                        )
                    }
                }
            }

            // 主色
            Text(
                text = Strings.appearanceAccentLabel(lang),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = WarmSandSubtext
            )
            AccentColorChoices.chunked(4).forEach { rowColors ->
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    rowColors.forEach { color ->
                        val selected = ThemeSettings.accent == color
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(color)
                                .then(
                                    if (selected) Modifier.border(3.dp, WarmIvoryText, CircleShape)
                                    else Modifier
                                )
                                .clickable {
                                    ThemeSettings.accent = color
                                    store.saveAccentColorArgb(color.toArgb())
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = LucideIcons.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 預覽
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(DarkCardElevated)
                    .border(1.dp, DarkWarmBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = Strings.appearancePreviewLabel(lang),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarmSandSubtext
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(CoralCTA)
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = "+ ${Strings.createNewList(lang)}",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(BurntTerracotta)
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = Strings.todaySpecialsTitle(lang),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }

            Text(
                text = Strings.appearanceAccentNote(lang),
                fontSize = 12.sp,
                color = WarmSandSubtext
            )

            // 關閉（最右）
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
                    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = Strings.close(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
