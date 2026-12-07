package com.example.data.model

import com.example.util.AppLanguage
import java.util.Locale

/**
 * 「附近邊間最平」 (v54.16): cheapest-nearby-store feature.
 *
 * Prices come ONLY from the Consumer Council OPW index already used by
 * [com.example.data.repository.SupermarketPriceRepository] (per-CHAIN online
 * prices for Wellcome / PARKnSHOP). Nothing here is written to Firestore,
 * so this feature needs no schema or rules change.
 *
 * A row therefore shows the BRANCH name + that CHAIN's price + the branch's
 * distance — a branch never has its own price.
 */

data class ChainPrice(
    val chain: SupermarketChain,
    val price: Double,
    val isPromo: Boolean = false
)

data class NearbyBranchOption(
    val chain: SupermarketChain,
    val store: SupermarketStore?,
    val price: Double,
    val distanceMeters: Double?,
    val isPromo: Boolean = false
)

data class CheapestNearbyLine(
    val chain: SupermarketChain,
    val price: Double,
    val distanceMeters: Double?,
    val isPromo: Boolean = false
)

fun normalizeCheapestName(name: String): String = name.trim().lowercase(Locale.ROOT)

fun chainTitle(chain: SupermarketChain, lang: AppLanguage): String = when (chain) {
    SupermarketChain.PARKNSHOP -> if (lang == AppLanguage.EN) "PARKnSHOP" else "百佳"
    SupermarketChain.WELLCOME -> if (lang == AppLanguage.EN) "Wellcome" else "惠康"
}

/** Effective shelf price: promo unit price when there is one, else the current price. */
fun effectiveChainPrice(comparison: SupermarketComparison?): Double? =
    comparison?.promoPricePerUnit ?: comparison?.currentPrice

/** "$32" for whole dollars, "$32.5" otherwise (trailing zeros trimmed). */
fun formatShortPrice(price: Double): String {
    val rounded = String.format(Locale.US, "%.2f", price).trimEnd('0').trimEnd('.')
    return "$$rounded"
}

/** Always kilometres with 1 decimal, e.g. "0.8km" (matches the v54.16 mockup). */
fun formatKmDistance(meters: Double): String =
    String.format(Locale.US, "%.1fkm", meters / 1000.0)

/**
 * One row per chain that has a price, sorted cheapest first. When the user
 * location is known, each row carries that chain's NEAREST branch and its
 * distance; without a location the row has no branch (store == null) and no
 * distance, and the sheet shows the chain price only.
 */
fun buildNearbyOptions(
    chainPrices: List<ChainPrice>,
    stores: List<SupermarketStore>,
    userLat: Double?,
    userLon: Double?
): List<NearbyBranchOption> {
    return chainPrices.map { chainPrice ->
        val nearest: Pair<SupermarketStore, Double>? =
            if (userLat != null && userLon != null) {
                stores.asSequence()
                    .filter { it.chain == chainPrice.chain }
                    .map { it to distanceMetersBetween(userLat, userLon, it.latitude, it.longitude) }
                    .minByOrNull { it.second }
            } else {
                null
            }
        NearbyBranchOption(
            chain = chainPrice.chain,
            store = nearest?.first,
            price = chainPrice.price,
            distanceMeters = nearest?.second,
            isPromo = chainPrice.isPromo
        )
    }.sortedBy { it.price }
}

fun cheapestLineFor(options: List<NearbyBranchOption>): CheapestNearbyLine? {
    val cheapest = options.minByOrNull { it.price } ?: return null
    return CheapestNearbyLine(
        chain = cheapest.chain,
        price = cheapest.price,
        distanceMeters = cheapest.distanceMeters,
        isPromo = cheapest.isPromo
    )
}
