package com.example.data.model

import com.example.util.AppLanguage
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

enum class SupermarketChain {
    PARKNSHOP,
    WELLCOME,
    // v54.27: map-only chains (price comparison stays PARKNSHOP/WELLCOME)
    BESTMART360,
    STORE759,
    JHC,
    DS_GROCERIES,
    KAIBO,
    // v54.41: map-only pharmacy chains (price comparison stays PARKNSHOP/WELLCOME)
    MANNINGS,
    WATSONS,
    LUNGFUNG
}

data class SupermarketStore(
    val id: String,
    val chain: SupermarketChain,
    val brandLabel: String,
    val nameZh: String,
    val nameEn: String,
    val district: String,
    val subDistrict: String = "",
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val openingHours: String = "",
    val phone: String = "",
    val source: String = "osm"
) {
    fun displayName(lang: AppLanguage): String {
        return if (lang == AppLanguage.EN) {
            nameEn.ifBlank { nameZh }.ifBlank { brandLabel }
        } else {
            nameZh.ifBlank { nameEn }.ifBlank { brandLabel }
        }
    }

    fun chainTitle(lang: AppLanguage): String = chainTitleOf(chain, lang)

    fun areaLabel(): String {
        val d = district.trim()
        val s = subDistrict.trim()
        return when {
            d.isNotBlank() && s.isNotBlank() && !d.contains(s) && !s.contains(d.removeSuffix("區")) ->
                "$d · $s"
            s.isNotBlank() -> s
            else -> d
        }
    }

    val hasDetailedAddress: Boolean
        get() {
            val trimmed = address.trim()
            if (trimmed.isBlank()) return false
            if (trimmed.startsWith("座標") || trimmed.startsWith("Coords")) return false
            if (trimmed.equals(district.trim(), ignoreCase = true)) return false
            if (trimmed.equals(subDistrict.trim(), ignoreCase = true)) return false
            if (trimmed.length <= 4 && trimmed.endsWith("區")) return false
            return true
        }
}

fun distanceMetersBetween(
    lat1: Double,
    lon1: Double,
    lat2: Double,
    lon2: Double
): Double {
    val earthRadiusMeters = 6_371_000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return earthRadiusMeters * c
}

fun formatDistanceLabel(meters: Double, lang: AppLanguage): String {
    return if (meters < 1000.0) {
        val m = meters.toInt().coerceAtLeast(1)
        if (lang == AppLanguage.EN) "${m}m away" else "距離 ${m}m"
    } else {
        val km = String.format(java.util.Locale.US, "%.1f", meters / 1000.0)
        if (lang == AppLanguage.EN) "${km}km away" else "距離 ${km} 公里"
    }
}

/** Display title for a chain (v54.27: seven map chains; v54.41: ten with pharmacies). */
fun chainTitleOf(chain: SupermarketChain, lang: AppLanguage): String = when (chain) {
    SupermarketChain.PARKNSHOP -> if (lang == AppLanguage.EN) "PARKnSHOP" else "百佳"
    SupermarketChain.WELLCOME -> if (lang == AppLanguage.EN) "Wellcome" else "惠康"
    SupermarketChain.BESTMART360 -> if (lang == AppLanguage.EN) "Best Mart 360" else "優品360"
    SupermarketChain.STORE759 -> if (lang == AppLanguage.EN) "759 Store" else "759阿信屋"
    SupermarketChain.JHC -> if (lang == AppLanguage.EN) "JHC" else "真好城"
    SupermarketChain.DS_GROCERIES -> if (lang == AppLanguage.EN) "DS Groceries" else "大生"
    SupermarketChain.KAIBO -> if (lang == AppLanguage.EN) "Kai Bo" else "佳宝"
    SupermarketChain.MANNINGS -> if (lang == AppLanguage.EN) "Mannings" else "萬寧"
    SupermarketChain.WATSONS -> if (lang == AppLanguage.EN) "Watsons" else "屈臣氏"
    SupermarketChain.LUNGFUNG -> if (lang == AppLanguage.EN) "Lung Fung" else "龍豐"
}
