package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.model.PriceWatchItem
import com.example.data.model.ProductPriceResult
import com.example.data.model.SupermarketComparison
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import java.util.Locale

data class PriceCheckEvaluation(
    val updatedItem: PriceWatchItem,
    val shouldNotifyUser: Boolean,
    /** v54.44：今次查價相對上次記錄價錢真係跌咗（唔計目標價／baseline），即刻通知用。 */
    val priceDrop: PriceDropInfo? = null
)

/** v54.44：一次價錢下跌事件（舊價 → 新價，邊間平）。 */
data class PriceDropInfo(
    val oldPrice: Double,
    val newPrice: Double,
    /** 最平嗰間，例如「惠康 Wellcome」／「百佳 PARKnSHOP」 */
    val chain: String?
)

data class PriceDropEvent(
    val watch: PriceWatchItem,
    val oldPrice: Double,
    val newPrice: Double,
    val chain: String?
)

data class PriceMonitorBatchResult(
    val updatedItems: List<PriceWatchItem>,
    val newlyTriggeredDeals: List<PriceWatchItem>,
    val checkedCount: Int,
    val failedCount: Int,
    /** v54.44：今輪查價發現嘅下跌（相對上次記錄價錢）。 */
    val priceDrops: List<PriceDropEvent> = emptyList()
)

object PriceMonitorEngine {
    private const val TAG = "PriceMonitorEngine"

    fun effectiveStorePrice(comparison: SupermarketComparison?): Double? {
        if (comparison == null) return null
        val promo = comparison.promoPricePerUnit?.takeIf { it > 0.0 }
        val curr = comparison.currentPrice?.takeIf { it > 0.0 }
        return when {
            promo != null && curr != null -> minOf(promo, curr)
            promo != null -> promo
            curr != null -> curr
            else -> null
        }
    }

    fun buildWatchFromComparison(
        result: ProductPriceResult,
        userId: String,
        targetPrice: Double? = null,
        searchKeywordOverride: String = ""
    ): PriceWatchItem {
        val now = System.currentTimeMillis()
        val wPrice = effectiveStorePrice(result.wellcome)
        val pPrice = effectiveStorePrice(result.parknshop)
        val lowest = listOfNotNull(wPrice, pPrice).minOrNull() ?: result.lowestPrice
        val wOffer = result.wellcome?.offerDescription?.trim()?.takeIf { it.isNotEmpty() }
        val pOffer = result.parknshop?.offerDescription?.trim()?.takeIf { it.isNotEmpty() }
        val hasPromo = (result.wellcome?.hasDiscount == true || result.parknshop?.hasDiscount == true || wOffer != null || pOffer != null)
        val hitTarget = targetPrice != null && lowest != null && lowest <= targetPrice + 0.001

        val bestStore = resolveBestStore(wPrice, pPrice, result.bestSupermarket)
        val summary = buildDealSummary(
            wellcome = result.wellcome,
            parknshop = result.parknshop,
            lowestPrice = lowest,
            bestStore = bestStore,
            targetPrice = targetPrice,
            hitTarget = hitTarget,
            droppedPrice = false
        )
        val signature = buildAlertSignature(
            hasPromo = hasPromo,
            hitTarget = hitTarget,
            droppedPrice = false,
            wOffer = wOffer,
            pOffer = pOffer,
            lowestPrice = lowest
        )

        return PriceWatchItem(
            userId = userId,
            itemCode = result.itemCode,
            productName = result.productName.ifBlank { searchKeywordOverride },
            searchKeyword = searchKeywordOverride.trim().ifBlank { result.productName.trim() },
            targetPrice = targetPrice,
            notifyOnPromo = true,
            notifyOnPriceDrop = true,
            lastWellcomePrice = wPrice,
            lastWellcomeOffer = wOffer,
            lastParknshopPrice = pPrice,
            lastParknshopOffer = pOffer,
            lastLowestPrice = lowest,
            lastBestStore = bestStore,
            baselinePrice = lowest,
            hasActivePromo = hasPromo,
            hasPriceDrop = hitTarget,
            alertSummary = summary,
            lastAlertSignature = if (hasPromo || hitTarget) signature else "",
            isUnreadAlert = hasPromo || hitTarget,
            lastCheckedAtMillis = now,
            lastAlertedAtMillis = if (hasPromo || hitTarget) now else 0L,
            imageUrl = result.imageInfo?.imageUrl
        )
    }

    fun evaluateWatchAgainstResult(
        watch: PriceWatchItem,
        match: ProductPriceResult,
        nowMillis: Long = System.currentTimeMillis()
    ): PriceCheckEvaluation {
        val wPrice = effectiveStorePrice(match.wellcome)
        val pPrice = effectiveStorePrice(match.parknshop)
        val lowest = listOfNotNull(wPrice, pPrice).minOrNull() ?: match.lowestPrice
        val wOffer = match.wellcome?.offerDescription?.trim()?.takeIf { it.isNotEmpty() }
        val pOffer = match.parknshop?.offerDescription?.trim()?.takeIf { it.isNotEmpty() }

        val wHasPromo = match.wellcome?.hasDiscount == true || wOffer != null
        val pHasPromo = match.parknshop?.hasDiscount == true || pOffer != null
        val hasPromo = watch.notifyOnPromo && (wHasPromo || pHasPromo)

        val baseline = watch.baselinePrice ?: watch.lastLowestPrice ?: lowest
        val hitTarget = watch.targetPrice != null && lowest != null && lowest <= watch.targetPrice + 0.001
        val droppedFromLast = watch.notifyOnPriceDrop &&
            lowest != null &&
            watch.lastLowestPrice != null &&
            lowest < watch.lastLowestPrice - 0.05
        val droppedFromBaseline = watch.notifyOnPriceDrop &&
            lowest != null &&
            baseline != null &&
            lowest < baseline - 0.05
        val hasPriceDrop = hitTarget || droppedFromLast || droppedFromBaseline

        val bestStore = resolveBestStore(wPrice, pPrice, match.bestSupermarket)
        val summary = if (hasPromo || hasPriceDrop) {
            buildDealSummary(
                wellcome = match.wellcome,
                parknshop = match.parknshop,
                lowestPrice = lowest,
                bestStore = bestStore,
                targetPrice = watch.targetPrice,
                hitTarget = hitTarget,
                droppedPrice = droppedFromLast || droppedFromBaseline
            )
        } else {
            null
        }

        val signature = if (hasPromo || hasPriceDrop) {
            buildAlertSignature(
                hasPromo = hasPromo,
                hitTarget = hitTarget,
                droppedPrice = droppedFromLast || droppedFromBaseline,
                wOffer = wOffer,
                pOffer = pOffer,
                lowestPrice = lowest
            )
        } else {
            ""
        }

        val isNewTrigger = (hasPromo || hasPriceDrop) &&
            signature.isNotBlank() &&
            signature != watch.lastAlertSignature

        // v54.44：即刻通知用 — 只計相對上次記錄價錢真係跌咗（唔計目標價／baseline），
        // 舊價 = 上次記錄嘅最低價，新價 = 今次最低價。
        val priceDrop = if (droppedFromLast && lowest != null && watch.lastLowestPrice != null) {
            PriceDropInfo(
                oldPrice = watch.lastLowestPrice,
                newPrice = lowest,
                chain = bestStore
            )
        } else {
            null
        }

        val updated = watch.copy(
            itemCode = watch.itemCode.ifBlank { match.itemCode },
            productName = if (watch.productName.isBlank() || watch.productName == watch.searchKeyword) {
                match.productName.ifBlank { watch.productName }
            } else {
                watch.productName
            },
            lastWellcomePrice = wPrice,
            lastWellcomeOffer = wOffer,
            lastParknshopPrice = pPrice,
            lastParknshopOffer = pOffer,
            lastLowestPrice = lowest,
            lastBestStore = bestStore,
            baselinePrice = baseline,
            hasActivePromo = hasPromo,
            hasPriceDrop = hasPriceDrop,
            alertSummary = summary,
            lastAlertSignature = signature,
            isUnreadAlert = if (isNewTrigger) true else if (hasPromo || hasPriceDrop) watch.isUnreadAlert else false,
            lastCheckedAtMillis = nowMillis,
            lastAlertedAtMillis = if (isNewTrigger) nowMillis else watch.lastAlertedAtMillis,
            imageUrl = watch.imageUrl ?: match.imageInfo?.imageUrl
        )
        return PriceCheckEvaluation(
            updatedItem = updated,
            shouldNotifyUser = isNewTrigger,
            priceDrop = priceDrop
        )
    }

    suspend fun checkAllWatches(
        context: Context,
        watches: List<PriceWatchItem>
    ): PriceMonitorBatchResult {
        if (watches.isEmpty()) {
            return PriceMonitorBatchResult(
                updatedItems = emptyList(),
                newlyTriggeredDeals = emptyList(),
                checkedCount = 0,
                failedCount = 0
            )
        }
        val repo = SupermarketPriceRepository(context.applicationContext)
        val updatedList = mutableListOf<PriceWatchItem>()
        val newDeals = mutableListOf<PriceWatchItem>()
        val drops = mutableListOf<PriceDropEvent>()
        var checked = 0
        var failed = 0

        for ((index, watch) in watches.withIndex()) {
            if (index > 0) delay(200L)
            val query = watch.searchKeyword.ifBlank { watch.productName }.trim()
            if (query.isBlank()) {
                updatedList.add(watch)
                continue
            }
            try {
                val res = repo.searchPricesWithFallbacks(query)
                if (res.isSuccess) {
                    checked++
                    val results = res.getOrNull()?.results.orEmpty()
                    val bestMatch = selectBestMatch(watch, results)
                    if (bestMatch != null) {
                        val eval = evaluateWatchAgainstResult(watch, bestMatch)
                        updatedList.add(eval.updatedItem)
                        if (eval.shouldNotifyUser) {
                            newDeals.add(eval.updatedItem)
                        }
                        eval.priceDrop?.let { drop ->
                            drops.add(
                                PriceDropEvent(
                                    watch = eval.updatedItem,
                                    oldPrice = drop.oldPrice,
                                    newPrice = drop.newPrice,
                                    chain = drop.chain
                                )
                            )
                        }
                    } else {
                        updatedList.add(watch.copy(lastCheckedAtMillis = System.currentTimeMillis()))
                    }
                } else {
                    failed++
                    updatedList.add(watch)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Failed checking watch ${watch.productName}: ${e.message}")
                failed++
                updatedList.add(watch)
            }
        }

        return PriceMonitorBatchResult(
            updatedItems = updatedList,
            newlyTriggeredDeals = newDeals,
            checkedCount = checked,
            failedCount = failed,
            priceDrops = drops
        )
    }

    private fun selectBestMatch(
        watch: PriceWatchItem,
        results: List<ProductPriceResult>
    ): ProductPriceResult? {
        if (results.isEmpty()) return null
        if (watch.itemCode.isNotBlank()) {
            val codeMatch = results.firstOrNull { it.itemCode.equals(watch.itemCode, ignoreCase = true) }
            if (codeMatch != null) return codeMatch
        }
        val cleanName = watch.productName.trim()
        if (cleanName.isNotBlank()) {
            val exactNameMatch = results.firstOrNull {
                it.productName.equals(cleanName, ignoreCase = true)
            }
            if (exactNameMatch != null) return exactNameMatch
        }
        // Prefer a match that carries an active promo or price across Wellcome/PARKnSHOP
        return results.firstOrNull { it.wellcome != null || it.parknshop != null } ?: results.first()
    }

    private fun resolveBestStore(
        wPrice: Double?,
        pPrice: Double?,
        fallbackBest: String?
    ): String? {
        return when {
            wPrice != null && pPrice != null -> when {
                wPrice < pPrice - 0.01 -> "惠康 Wellcome"
                pPrice < wPrice - 0.01 -> "百佳 PARKnSHOP"
                else -> "惠康／百佳同價"
            }
            wPrice != null -> "惠康 Wellcome"
            pPrice != null -> "百佳 PARKnSHOP"
            else -> fallbackBest
        }
    }

    private fun buildDealSummary(
        wellcome: SupermarketComparison?,
        parknshop: SupermarketComparison?,
        lowestPrice: Double?,
        bestStore: String?,
        targetPrice: Double?,
        hitTarget: Boolean,
        droppedPrice: Boolean
    ): String {
        val parts = mutableListOf<String>()
        val wOffer = wellcome?.offerDescription?.trim()?.takeIf { it.isNotEmpty() }
        val pOffer = parknshop?.offerDescription?.trim()?.takeIf { it.isNotEmpty() }
        if (wOffer != null) {
            parts.add("惠康：$wOffer")
        } else if (wellcome?.hasDiscount == true) {
            parts.add("惠康特價 ${wellcome.formattedCurrentPrice}")
        }
        if (pOffer != null) {
            parts.add("百佳：$pOffer")
        } else if (parknshop?.hasDiscount == true) {
            parts.add("百佳特價 ${parknshop.formattedCurrentPrice}")
        }
        if (hitTarget && targetPrice != null && lowestPrice != null) {
            val storePrefix = bestStore?.let { "$it " }.orEmpty()
            parts.add("低於目標價 HK$${formatPrice(targetPrice)}（${storePrefix}HK$${formatPrice(lowestPrice)}）")
        } else if (droppedPrice && lowestPrice != null) {
            val storePrefix = bestStore?.let { "$it " }.orEmpty()
            parts.add("最新減至 ${storePrefix}HK$${formatPrice(lowestPrice)}")
        } else if (parts.isEmpty() && lowestPrice != null) {
            val storePrefix = bestStore?.let { "$it " }.orEmpty()
            parts.add("${storePrefix}HK$${formatPrice(lowestPrice)}")
        }
        return parts.joinToString(" • ").take(220)
    }

    private fun buildAlertSignature(
        hasPromo: Boolean,
        hitTarget: Boolean,
        droppedPrice: Boolean,
        wOffer: String?,
        pOffer: String?,
        lowestPrice: Double?
    ): String {
        val pricePart = lowestPrice?.let { String.format(Locale.US, "%.2f", it) } ?: "none"
        return "${hasPromo}|${hitTarget}|${droppedPrice}|${wOffer.orEmpty()}|${pOffer.orEmpty()}|$pricePart"
    }

    private fun formatPrice(price: Double): String {
        return if (price % 1.0 == 0.0) {
            price.toInt().toString()
        } else {
            String.format(Locale.US, "%.2f", price).trimEnd('0').trimEnd('.')
        }
    }
}
