package com.example.ui.dialogs

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TodaySpecial
import com.example.data.repository.KeywordSpecialsMatcher
import com.example.data.repository.LocalShoppingStorage
import com.example.data.repository.SupermarketPriceRepository
import com.example.ui.components.StandardNavDialog
import com.example.ui.theme.CloseCancelButtonBg
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.LowStockWash
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OnCloseCancelButton
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.util.AppLanguage
import com.example.util.Strings

// 訂閱藍（同今日特價入面訂閱行／徽章一致，同關注琥珀色分開）
val KeywordSubsBlue = Color(0xFF1F8FEB)

/**
 * v54.31 關鍵字特價訂閱：加／刪關鍵字（本地儲存），
 * 今日特價有符合嘅商品會置頂，背景檢查亦會通知。
 * onKeywordsChanged 俾主頁同步排程（冇關注貨都要照查）。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KeywordSubscriptionsDialog(
    lang: AppLanguage,
    onKeywordsChanged: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val store = remember { LocalShoppingStorage(context.applicationContext) }
    var keywords by remember { mutableStateOf(store.loadSubscribedKeywords()) }
    var input by remember { mutableStateOf("") }
    var specials by remember { mutableStateOf<List<TodaySpecial>>(emptyList()) }

    LaunchedEffect(Unit) {
        specials = runCatching {
            SupermarketPriceRepository(context.applicationContext).loadTodaySpecials()
        }.getOrDefault(emptyList())
    }

    fun persist(updated: List<String>) {
        keywords = KeywordSpecialsMatcher.normalize(updated)
        store.saveSubscribedKeywords(keywords)
        onKeywordsChanged()
    }

    fun addKeyword() {
        val kw = input.trim()
        when {
            kw.length < 2 -> Toast.makeText(
                context, Strings.keywordSubsTooShort(lang), Toast.LENGTH_SHORT
            ).show()
            keywords.any { it.equals(kw, ignoreCase = true) } -> Toast.makeText(
                context, Strings.keywordSubsDuplicate(lang), Toast.LENGTH_SHORT
            ).show()
            else -> {
                persist(keywords + kw)
                input = ""
            }
        }
    }

    StandardNavDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // v54.51：標題 bell icon 加返圓底（同其他頁標題 icon 一樣）
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(KeywordSubsBlue),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = LucideIcons.Bell,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = Strings.keywordSubsTitle(lang),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarmIvoryText,
                    modifier = Modifier.weight(1f)
                )
                // v54.48：右邊 X 跟「掃描收據」頁一樣用圓灰底（34dp 圓，CloseCancelButtonBg）
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(CloseCancelButtonBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = LucideIcons.X,
                            contentDescription = null,
                            tint = OnCloseCancelButton,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Text(
                text = Strings.keywordSubsHint(lang),
                fontSize = 13.sp,
                color = WarmSandSubtext
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text(Strings.keywordSubsPlaceholder(lang), fontSize = 14.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("keyword_subs_input")
                )
                Button(
                    onClick = { addKeyword() },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KeywordSubsBlue,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    modifier = Modifier.testTag("keyword_subs_add_btn")
                ) {
                    Text(
                        text = Strings.keywordSubsAdd(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1
                    )
                }
            }

            if (keywords.isEmpty()) {
                Text(
                    text = Strings.keywordSubsEmpty(lang),
                    fontSize = 14.sp,
                    color = WarmSandSubtext,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    keywords.forEach { keyword ->
                        val todayCount = specials.count {
                            KeywordSpecialsMatcher.matches(keyword, it)
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(LowStockWash)
                                .border(1.dp, KeywordSubsBlue, RoundedCornerShape(50))
                                .padding(start = 14.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = keyword,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = WarmIvoryText,
                                maxLines = 1
                            )
                            if (todayCount > 0) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = Strings.keywordSubsTodayCount(todayCount, lang),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KeywordSubsBlue,
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(KeywordSubsBlue)
                                    .clickable { persist(keywords - keyword) }
                                    .testTag("keyword_subs_remove_$keyword"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = LucideIcons.X,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            // v54.48：底部掣改做「取消」（跟「掃描收據」頁底部掣同款位置／樣式）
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
                        text = Strings.cancel(lang),
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
