package com.example.ui.dialogs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.NearbyBranchOption
import com.example.data.model.ShoppingItem
import com.example.data.model.chainTitle
import com.example.data.model.formatKmDistance
import com.example.data.model.formatShortPrice
import com.example.ui.theme.CoralCTA
import com.example.ui.theme.DarkCardElevated
import com.example.ui.theme.DarkWarmBorder
import com.example.ui.theme.EmeraldSolid
import com.example.ui.theme.WarmIvoryText
import com.example.ui.theme.WarmSandSubtext
import com.example.util.AppLanguage
import com.example.util.Strings

/**
 * v54.16 「附近邊間最平」 bottom sheet (matches the mockup Wong approved).
 *
 * Rows are sorted cheapest first; the cheapest row is highlighted with a
 * 「最平」 badge. Each row shows the branch name + that CHAIN's online price
 * + the branch's distance — prices are per-chain, never per-branch.
 * Without a location, rows show the chain name + price only, with a button
 * to enable location.
 */
@Composable
fun CheapestNearbyBottomSheet(
    item: ShoppingItem,
    lang: AppLanguage,
    options: List<NearbyBranchOption>,
    hasLocation: Boolean,
    onRequestLocation: () -> Unit,
    onDismissRequest: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .navigationBarsPadding(),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = Color.White,
                border = BorderStroke(1.dp, DarkWarmBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(DarkWarmBorder)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = Strings.cheapestNearbyTitle(item.name, lang),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        ),
                        color = WarmIvoryText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = Strings.cheapestPriceNote(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmSandSubtext
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    if (options.isEmpty()) {
                        Text(
                            text = Strings.cheapestNoPriceData(lang),
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmSandSubtext
                        )
                    } else {
                        val cheapestPrice = options.minOf { it.price }
                        options.forEachIndexed { index, option ->
                            val isCheapest = option.price == cheapestPrice
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isCheapest) EmeraldSolid.copy(alpha = 0.10f) else Color.Transparent,
                                border = if (isCheapest) {
                                    BorderStroke(1.dp, EmeraldSolid.copy(alpha = 0.6f))
                                } else {
                                    BorderStroke(1.dp, DarkWarmBorder)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = option.store?.displayName(lang)
                                                    ?: chainTitle(option.chain, lang),
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 16.sp
                                                ),
                                                color = WarmIvoryText
                                            )
                                            if (isCheapest) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = EmeraldSolid
                                                ) {
                                                    Text(
                                                        text = Strings.cheapestBadge(lang),
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        val area = option.store?.areaLabel().orEmpty()
                                        if (area.isNotBlank()) {
                                            Text(
                                                text = area,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = WarmSandSubtext
                                            )
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = formatShortPrice(option.price),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.sp
                                            ),
                                            color = if (isCheapest) EmeraldSolid else WarmIvoryText
                                        )
                                        option.distanceMeters?.let { meters ->
                                            Text(
                                                text = formatKmDistance(meters),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = WarmSandSubtext
                                            )
                                        }
                                    }
                                }
                            }
                            if (index < options.lastIndex) {
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }

                    if (!hasLocation && options.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = Strings.cheapestNoLocationHint(lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmSandSubtext
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = onRequestLocation,
                            colors = ButtonDefaults.buttonColors(containerColor = CoralCTA),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = Strings.cheapestEnableLocation(lang),
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onDismissRequest,
                        colors = ButtonDefaults.buttonColors(containerColor = DarkCardElevated),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = Strings.close(lang),
                            color = WarmIvoryText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}
