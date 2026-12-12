package com.example.ui.screens

import android.content.res.Configuration
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.ui.theme.PlumSolid
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.DarkCardSurface
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.EmeraldSolid
import com.example.ui.theme.LucideIcons
import com.example.ui.theme.OceanBlueSolid
import com.example.ui.theme.OnCoralCTA
import com.example.ui.theme.SupermarketAisleBackdrop
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.ui.theme.WarmShadowColor
import com.example.ui.theme.techoCardStyle

@Composable
fun SignInScreen(
    onAuthSuccess: () -> Unit,
    onGuestMode: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }

    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    SupermarketAisleBackdrop {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 860.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = DarkCardSurface.copy(alpha = 0.94f),
                            modifier = Modifier.border(1.dp, DarkWarmBorder, RoundedCornerShape(20.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = LucideIcons.ShoppingBag,
                                    contentDescription = null,
                                    tint = CoralCTA,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "記住買 • 智慧採購手帳",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = WarmIvoryText
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "把每一次採買，\n記成專屬生活手帳",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 27.sp,
                                lineHeight = 35.sp
                            ),
                            color = WarmIvoryText
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "語音口述快速加入、繽紛分類、惠康百佳即時格價與預算掌握。",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmSandSubtext
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FeatureCard(
                            icon = LucideIcons.Mic,
                            badgeColor = PlumSolid, // v54.54：語音輸入 icon 轉紫色底（全 app 一致）
                            title = "語音轉文字快速錄入",
                            subtitle = "口述商品名與數量，自動分類整理進採購清單"
                        )
                        FeatureCard(
                            icon = LucideIcons.Store,
                            badgeColor = OceanBlueSolid,
                            title = "惠康百佳即時格價",
                            subtitle = "比較兩大超市最新現價與優惠，單價一鍵套用"
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        SignInSolidButtons(
                            isLoading = isLoading,
                            onGoogleClick = {
                                isLoading = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isLoading = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { errorMsg ->
                                        isLoading = false
                                        Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
                                    },
                                    scope = coroutineScope,
                                    onAuthCancelled = { isLoading = false }
                                )
                            },
                            onGuestClick = onGuestMode
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 480.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(top = 12.dp, bottom = 28.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    // Top floating badge over hero photo (mirroring reference screenshot)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = DarkCardSurface.copy(alpha = 0.94f),
                        modifier = Modifier.border(1.dp, DarkWarmBorder, RoundedCornerShape(20.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = LucideIcons.ShoppingBag,
                                contentDescription = null,
                                tint = CoralCTA,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "記住買",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = WarmIvoryText
                            )
                        }
                    }

                    // Let the top supermarket aisle photo breathe cleanly
                    Spacer(modifier = Modifier.height(172.dp))

                    Text(
                        text = "把每一次採買，\n記成專屬生活手帳",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 31.sp,
                            lineHeight = 39.sp
                        ),
                        color = WarmIvoryText
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "支援麥克風語音口述新增、分色貨架清單、惠康百佳實時比價與雲端同步，走進超市更從容。",
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 23.sp),
                        color = WarmSandSubtext
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        FeatureCard(
                            icon = LucideIcons.Mic,
                            badgeColor = PlumSolid, // v54.54：語音輸入 icon 轉紫色底（全 app 一致）
                            title = "語音口述快速新增",
                            subtitle = "透過麥克風說出多項商品與數量，自動分類整理進貨架清單。"
                        )
                        FeatureCard(
                            icon = LucideIcons.Store,
                            badgeColor = OceanBlueSolid,
                            title = "惠康百佳即時比價",
                            subtitle = "即時查詢香港兩大超市最新價格、優惠資訊與商品圖。"
                        )
                        FeatureCard(
                            icon = LucideIcons.CloudCheck,
                            badgeColor = EmeraldSolid,
                            title = "私人雲端安全同步",
                            subtitle = "透過 Google 帳號或手機本機備份保護清單，換手機也不遺失。"
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    SignInSolidButtons(
                        isLoading = isLoading,
                        onGoogleClick = {
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { errorMsg ->
                                    isLoading = false
                                    Toast.makeText(context, errorMsg, Toast.LENGTH_LONG).show()
                                },
                                scope = coroutineScope,
                                onAuthCancelled = { isLoading = false }
                            )
                        },
                        onGuestClick = onGuestMode
                    )
                }
            }
        }
    }
}

@Composable
private fun SignInSolidButtons(
    isLoading: Boolean,
    onGoogleClick: () -> Unit,
    onGuestClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Solid Coral-Orange Primary CTA (Matching reference screenshot)
        Button(
            onClick = onGoogleClick,
            enabled = !isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .shadow(
                    elevation = 8.dp,
                    shape = RoundedCornerShape(50),
                    ambientColor = WarmShadowColor.copy(alpha = 0.45f),
                    spotColor = WarmShadowColor.copy(alpha = 0.35f)
                )
                .testTag("google_sign_in_button"),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = CoralCTA,
                contentColor = OnCoralCTA,
                disabledContainerColor = CoralCTA.copy(alpha = 0.6f),
                disabledContentColor = OnCoralCTA
            )
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = OnCoralCTA,
                    strokeWidth = 2.dp
                )
            } else {
                Text(
                    text = "使用 Google 帳號登入",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold)
                )
            }
        }

        // Solid Emerald Secondary Button (No light/outlined fills)
        Button(
            onClick = onGuestClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("guest_mode_button"),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = EmeraldSolid,
                contentColor = Color.White
            )
        ) {
            Icon(
                imageVector = LucideIcons.Smartphone,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "本機離線模式（免登入直接使用）",
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
private fun FeatureCard(
    icon: ImageVector,
    badgeColor: Color,
    title: String,
    subtitle: String
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .techoCardStyle(
                cornerRadius = 18.dp,
                elevation = 6.dp,
                containerColor = DarkCardSurface.copy(alpha = 0.96f),
                borderColor = DarkWarmBorder
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = WarmIvoryText
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                    color = WarmSandSubtext
                )
            }
        }
    }
}
