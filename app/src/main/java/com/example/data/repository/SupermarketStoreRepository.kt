package com.example.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.model.SupermarketChain
import com.example.data.model.SupermarketStore
import com.example.data.model.distanceMetersBetween
import com.example.util.DeviceLocation
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

data class NearestStoresRecommendation(
    val nearestParknshop: Pair<SupermarketStore, Double>?,
    val nearestWellcome: Pair<SupermarketStore, Double>?,
    // v54.27: nearest branch per map chain, distance-sorted
    val nearestByChain: List<Pair<SupermarketStore, Double>> = emptyList()
)

data class HkAreaAnchor(
    val nameZh: String,
    val nameEn: String,
    val lat: Double,
    val lon: Double,
    val radiusMeters: Double = 2600.0,
    val aliases: List<String> = emptyList(),
    val isBroadDistrict: Boolean = false
) {
    fun matchesQuery(normalizedQuery: String): Boolean {
        if (normalizedQuery.isBlank()) return false
        val zhClean = nameZh.removeSuffix("區").lowercase(Locale.US)
        val enLower = nameEn.lowercase(Locale.US)
        if (nameZh.lowercase(Locale.US) == normalizedQuery || zhClean == normalizedQuery) return true
        if (enLower == normalizedQuery || enLower.contains(normalizedQuery) && normalizedQuery.length >= 4) return true
        if (normalizedQuery.length >= 2 && (nameZh.lowercase(Locale.US).contains(normalizedQuery) || normalizedQuery.contains(zhClean))) return true
        return aliases.any { alias ->
            val a = alias.lowercase(Locale.US)
            a == normalizedQuery ||
                (normalizedQuery.length >= 2 && a.contains(normalizedQuery)) ||
                (a.length >= 2 && normalizedQuery.contains(a))
        }
    }
}

data class StoreSearchResult(
    val stores: List<SupermarketStore>,
    val matchedAnchor: HkAreaAnchor?
)

private data class OverpassResponseDto(
    val elements: List<OverpassElementDto> = emptyList()
)

private data class OverpassElementDto(
    val type: String = "node",
    val id: Long = 0L,
    val lat: Double? = null,
    val lon: Double? = null,
    val center: OverpassCenterDto? = null,
    val tags: Map<String, String> = emptyMap()
)

private data class OverpassCenterDto(
    val lat: Double? = null,
    val lon: Double? = null
)

private data class PnsStoresResponseDto(
    val stores: List<PnsStoreDto> = emptyList()
)

private data class PnsStoreDto(
    val name: String = "",
    val displayName: String = "",
    val storeContent: String = "",
    val geoPoint: PnsGeoPointDto? = null,
    val address: PnsAddressDto? = null,
    val openingHours: PnsOpeningHoursDto? = null
)

private data class PnsGeoPointDto(
    val latitude: Double? = null,
    val longitude: Double? = null
)

private data class PnsAddressDto(
    val formattedAddress: String = "",
    val line1: String = "",
    val line2: String = "",
    val district: String = "",
    val town: String = "",
    val phone: String = ""
)

private data class PnsOpeningHoursDto(
    val weekDayOpeningList: List<PnsWeekDayOpeningDto> = emptyList()
)

private data class PnsWeekDayOpeningDto(
    val openingTime: PnsFormattedTimeDto? = null,
    val closingTime: PnsFormattedTimeDto? = null
)

private data class PnsFormattedTimeDto(
    val formattedHour: String = ""
)

private data class WellcomeInitResponseDto(
    val code: String = "",
    val data: WellcomeInitDataDto? = null
)

private data class WellcomeInitDataDto(
    val venderId: Int = 5,
    val storeId: Int = 43,
    val venderBrandId: Int = 6,
    val dmTenantId: Int = 15,
    val shipmentType: Int = 1
)

private data class WellcomeStoreLocationResponseDto(
    val code: String = "",
    val data: List<WellcomeStoreItemDto> = emptyList()
)

private data class WellcomeStoreItemDto(
    val storeId: Long = 0L,
    val storeName: String = "",
    val storeAddress: String = "",
    val district: String = "",
    val openingHours: String = "",
    val tel: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null
)

private data class NominatimReverseDto(
    @Json(name = "display_name") val displayName: String = "",
    val address: Map<String, String> = emptyMap()
)

private data class NominatimSearchItemDto(
    val lat: String = "",
    val lon: String = "",
    @Json(name = "display_name") val displayName: String = ""
)

class SupermarketStoreRepository(private val context: Context) {

    companion object {
        private const val CACHE_FILE_NAME = "hk_supermarket_stores_v5.json"
        private const val CACHE_TTL_MS = 7L * 24 * 60 * 60 * 1000L
        // v54.30: incomplete fetches (a chain missing entirely) are kept
        // in memory only for 6h and never written as a 7-day file cache,
        // so the next map open retries instead of serving a poisoned set.
        private const val INCOMPLETE_MEMORY_TTL_MS = 6L * 60 * 60 * 1000L
        private const val FALLBACK_ASSET_NAME = "osm_fallback_759_kaibo.json"
        // v54.41: bundled OSM snapshot for the three pharmacy chains.
        private const val PHARMACY_FALLBACK_ASSET_NAME = "osm_fallback_pharmacy.json"
        // Below these live counts the bundled OSM snapshot tops the chain up.
        private const val MIN_LIVE_759 = 10
        private const val MIN_LIVE_KAIBO = 5
        private const val MIN_LIVE_MANNINGS = 20
        private const val MIN_LIVE_WATSONS = 10
        private const val MIN_LIVE_LUNGFUNG = 5

        private const val PNS_STORES_API_URL =
            "https://api.pns.hk/api/v2/pnshk/stores?fields=FULL&pageSize=1000&lang=zh_HK"
        private const val PNS_STORE_LOCATOR_URL = "https://www.pns.hk/zh-hk/store-locator"

        private const val WELLCOME_INIT_URL = "https://www.wellcome.com.hk/api/terns/init"
        private const val WELLCOME_STORES_URL = "https://www.wellcome.com.hk/api/index/storeLocator/location"
        private const val MARKETPLACE_INIT_URL = "https://www.marketplacehk.com/api/terns/init"
        private const val MARKETPLACE_STORES_URL = "https://www.marketplacehk.com/api/index/storeLocator/location"

        // v54.27 official locators (verified 2026-12-09):
        // 真好城 JHC JSON API (268 HK branches, all with coordinates);
        // 優品360 Best Mart 360 locator JSON POST (from locator page JS);
        // 大生 DS Groceries locator HTML (cards + data-markers coordinates).
        // 759阿信屋 official locator is address-only HTML with no
        // coordinates, and 佳宝 official site geo-blocks HK IPs, so those
        // two rely on OSM pins.
        private const val JHC_STORES_API_URL = "https://www.jhceshop.com/homeApi/Others/GetShopList"
        private const val BESTMART_STORES_API_URL =
            "https://www.bestmart360.com/index.php?route=information/sale_address/getList"
        private const val DS_LOCATION_URL = "https://www.dsgroceries.com/location/"

        // v54.30: overpass-api.de first — on 2026-12-09 it was the only
        // instance that answered (mail.ru 504, kumi error page, de 502
        // at capacity then 200 after ~44s queueing for the small query;
        // private.coffee timed out at 40s so it is not listed).
        private val OVERPASS_ENDPOINTS = listOf(
            "https://overpass-api.de/api/interpreter",
            "https://overpass.kumi.systems/api/interpreter",
            "https://maps.mail.ru/osm/tools/overpass/api/interpreter"
        )
        // v54.27: five extra map chains. Their OSM shop tags vary
        // (真好城 is not tagged supermarket/convenience), so the extra
        // clauses accept any shop=* and classifyChain() filters precisely.
        // v54.30: split in two. The old single 7-chain query plus a 16s
        // read timeout meant Overpass almost never answered in time on
        // device, so OSM-only 759/佳宝 showed zero stores. The small
        // 759/佳宝 query runs in parallel with the main supplement query.
        private const val OVERPASS_MAIN_QUERY = """
            [out:json][timeout:45];
            (
              nwr["shop"~"supermarket|convenience|department_store|greengrocer"]["name"~"Wellcome|惠康|Market Place|PARKnSHOP|百佳|TASTE|FUSION|International|food le parc|3hreesixty",i](22.15,113.82,22.58,114.45);
              nwr["shop"~"supermarket|convenience|department_store|greengrocer"]["brand"~"Wellcome|惠康|Market Place|PARKnSHOP|百佳|TASTE|FUSION|International|food le parc|3hreesixty",i](22.15,113.82,22.58,114.45);
              nwr["shop"]["name"~"優品360|Best Mart 360|真好城|大生生活超市|DS Groceries",i](22.15,113.82,22.58,114.45);
              nwr["shop"]["brand"~"優品360|Best Mart 360|真好城|大生生活超市|DS Groceries",i](22.15,113.82,22.58,114.45);
            );
            out center tags;
        """
        private const val OVERPASS_759_KAIBO_QUERY = """
            [out:json][timeout:45];
            (
              nwr["shop"]["name"~"759|阿信屋|佳宝食品|佳寶食品|Kai Bo",i](22.15,113.82,22.58,114.45);
              nwr["shop"]["brand"~"759|阿信屋|佳宝食品|佳寶食品|Kai Bo",i](22.15,113.82,22.58,114.45);
            );
            out center tags;
        """
        // v54.41: pharmacies (map only — no price comparison, see CHANGES-V54.41).
        // Pharmacies are tagged shop=chemist as well as shop=supermarket,
        // so this query accepts any shop=* like the 759/佳宝 one and
        // classifyChain() filters precisely. Runs in parallel with the
        // other two Overpass queries.
        private const val OVERPASS_PHARMACY_QUERY = """
            [out:json][timeout:45];
            (
              nwr["shop"]["name"~"萬寧|Mannings|屈臣氏|Watsons|龍豐|Lung Fung",i](22.15,113.82,22.58,114.45);
              nwr["shop"]["brand"~"萬寧|Mannings|屈臣氏|Watsons|龍豐|Lung Fung",i](22.15,113.82,22.58,114.45);
            );
            out center tags;
        """
        private const val BROWSER_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
        private const val OSM_USER_AGENT =
            "RememberBuyHK/1.1 (Android; Supermarket Store Locator)"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        private val httpClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(18, TimeUnit.SECONDS)
                .followRedirects(true)
                .build()
        }

        private val overpassClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                // v54.30: Overpass queues requests server-side; the small
                // query took ~44s end-to-end on 2026-12-09. 16s read
                // timeout guaranteed failure. fetchAll caps the wait.
                .readTimeout(60, TimeUnit.SECONDS)
                .followRedirects(true)
                .build()
        }

        private val moshi: Moshi by lazy {
            Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()
        }

        private val listAdapter by lazy {
            val type = Types.newParameterizedType(List::class.java, SupermarketStore::class.java)
            moshi.adapter<List<SupermarketStore>>(type)
        }

        private val overpassAdapter by lazy { moshi.adapter(OverpassResponseDto::class.java) }
        private val pnsAdapter by lazy { moshi.adapter(PnsStoresResponseDto::class.java) }
        private val wellcomeInitAdapter by lazy { moshi.adapter(WellcomeInitResponseDto::class.java) }
        private val wellcomeStoresAdapter by lazy { moshi.adapter(WellcomeStoreLocationResponseDto::class.java) }
        private val genericMapAdapter by lazy {
            val type = Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
            moshi.adapter<Map<String, Any?>>(type)
        }
        private val nominatimAdapter by lazy { moshi.adapter(NominatimReverseDto::class.java) }
        private val nominatimSearchAdapter by lazy {
            val type = Types.newParameterizedType(List::class.java, NominatimSearchItemDto::class.java)
            moshi.adapter<List<NominatimSearchItemDto>>(type)
        }

        private val loadMutex = Mutex()
        @Volatile
        private var memoryCache: List<SupermarketStore>? = null
        @Volatile
        private var memoryCacheComplete: Boolean = false
        @Volatile
        private var memoryCacheAtMs: Long = 0L
        @Volatile
        private var bundledFallbackCache: List<SupermarketStore>? = null

        val HK_DISTRICT_ANCHORS = listOf(
            HkAreaAnchor("中西區", "Central & Western", 22.2819, 114.1588, 3500.0, isBroadDistrict = true),
            HkAreaAnchor("灣仔區", "Wan Chai District", 22.2775, 114.1731, 3000.0, isBroadDistrict = true),
            HkAreaAnchor("東區", "Eastern District", 22.2841, 114.2241, 4500.0, isBroadDistrict = true),
            HkAreaAnchor("南區", "Southern District", 22.2473, 114.1588, 5500.0, isBroadDistrict = true),
            HkAreaAnchor("油尖旺區", "Yau Tsim Mong", 22.3135, 114.1704, 3000.0, isBroadDistrict = true),
            HkAreaAnchor("深水埗區", "Sham Shui Po District", 22.3335, 114.1540, 3200.0, isBroadDistrict = true),
            HkAreaAnchor("九龍城區", "Kowloon City District", 22.3230, 114.1885, 3400.0, isBroadDistrict = true),
            HkAreaAnchor("黃大仙區", "Wong Tai Sin District", 22.3420, 114.1965, 3000.0, isBroadDistrict = true),
            HkAreaAnchor("觀塘區", "Kwun Tong District", 22.3125, 114.2258, 3600.0, isBroadDistrict = true),
            HkAreaAnchor("葵青區", "Kwai Tsing", 22.3565, 114.1180, 3800.0, isBroadDistrict = true),
            HkAreaAnchor("荃灣區", "Tsuen Wan District", 22.3707, 114.1135, 4200.0, isBroadDistrict = true),
            HkAreaAnchor("屯門區", "Tuen Mun District", 22.3908, 113.9725, 4800.0, isBroadDistrict = true),
            HkAreaAnchor("元朗區", "Yuen Long District", 22.4480, 114.0150, 5800.0, isBroadDistrict = true),
            HkAreaAnchor("北區", "North District", 22.4960, 114.1340, 5200.0, isBroadDistrict = true),
            HkAreaAnchor("大埔區", "Tai Po District", 22.4508, 114.1642, 4800.0, isBroadDistrict = true),
            HkAreaAnchor("沙田區", "Sha Tin District", 22.3960, 114.2050, 5500.0, isBroadDistrict = true),
            HkAreaAnchor("西貢區", "Sai Kung District", 22.3220, 114.2650, 6200.0, isBroadDistrict = true),
            HkAreaAnchor("離島區", "Islands District", 22.2750, 113.9700, 9000.0, isBroadDistrict = true)
        )

        val HK_SUBDISTRICT_ANCHORS = listOf(
            // New Territories North & East
            HkAreaAnchor("上水", "Sheung Shui", 22.5016, 114.1282, 2700.0, listOf("彩園", "清河", "天平", "石湖墟", "新豐路")),
            HkAreaAnchor("粉嶺", "Fanling", 22.4915, 114.1400, 2900.0, listOf("聯和墟", "華明", "牽晴間", "花都", "祥華")),
            HkAreaAnchor("大埔", "Tai Po", 22.4505, 114.1655, 3200.0, listOf("大埔中心", "大埔墟", "太和", "富善", "富亨", "大元", "廣福")),
            HkAreaAnchor("太和", "Tai Wo", 22.4513, 114.1611, 1800.0),
            HkAreaAnchor("馬鞍山", "Ma On Shan", 22.4244, 114.2318, 2800.0, listOf("新港城", "烏溪沙", "恆安", "耀安", "利安", "頌安")),
            HkAreaAnchor("沙田", "Sha Tin", 22.3822, 114.1880, 3100.0, listOf("新城市", "沙田市中心", "第一城", "沙田圍", "禾輋", "瀝源")),
            HkAreaAnchor("大圍", "Tai Wai", 22.3729, 114.1786, 2300.0, listOf("隆亨", "顯徑", "新翠", "美林")),
            HkAreaAnchor("火炭", "Fo Tan", 22.3953, 114.1983, 2100.0, listOf("駿景", "穗禾")),
            HkAreaAnchor("將軍澳", "Tseung Kwan O", 22.3105, 114.2600, 3400.0, listOf("尚德", "唐明", "翠林", "景林", "厚德", "明德")),
            HkAreaAnchor("坑口", "Hang Hau", 22.3156, 114.2644, 1800.0, listOf("東港城", "連理街")),
            HkAreaAnchor("寶琳", "Po Lam", 22.3228, 114.2580, 1800.0, listOf("新都城")),
            HkAreaAnchor("康城", "LOHAS Park", 22.2958, 114.2688, 1900.0, listOf("日出康城")),
            HkAreaAnchor("調景嶺", "Tiu Keng Leng", 22.3043, 114.2526, 1700.0, listOf("都會駅", "彩明")),
            HkAreaAnchor("西貢", "Sai Kung", 22.3818, 114.2735, 3200.0),
            // New Territories West & South
            HkAreaAnchor("天水圍", "Tin Shui Wai", 22.4590, 114.0012, 2900.0, listOf("天澤", "天耀", "天瑞", "天恩", "天悅", "嘉湖", "銀座", "濕地")),
            HkAreaAnchor("元朗", "Yuen Long", 22.4445, 114.0285, 3200.0, listOf("形點", "YOHO", "大馬路", "朗屏", "教育路", "錦繡")),
            HkAreaAnchor("洪水橋", "Hung Shui Kiu", 22.4355, 113.9970, 2100.0),
            HkAreaAnchor("屯門", "Tuen Mun", 22.3910, 113.9725, 4000.0, listOf("屯門市廣場", "良景", "山景", "大興", "蝴蝶", "友愛", "安定", "黃金海岸", "兆康")),
            HkAreaAnchor("荃灣", "Tsuen Wan", 22.3707, 114.1135, 3000.0, listOf("愉景新城", "綠楊", "荃灣廣場", "荃新天地", "海濱", "麗城")),
            HkAreaAnchor("深井", "Sham Tseng", 22.3673, 114.0613, 2200.0, listOf("碧堤", "麗都")),
            HkAreaAnchor("葵涌", "Kwai Chung", 22.3585, 114.1305, 2700.0, listOf("石籬", "安蔭", "葵盛", "大窩口")),
            HkAreaAnchor("葵芳", "Kwai Fong", 22.3568, 114.1277, 1800.0, listOf("新都會", "葵涌廣場")),
            HkAreaAnchor("青衣", "Tsing Yi", 22.3545, 114.1045, 2600.0, listOf("青衣城", "長發", "長康", "青怡")),
            HkAreaAnchor("馬灣", "Ma Wan", 22.3510, 114.0604, 1800.0, listOf("珀麗灣", "Park Island")),
            HkAreaAnchor("東涌", "Tung Chung", 22.2885, 113.9410, 3000.0, listOf("東薈城", "逸東", "富東", "映灣園")),
            HkAreaAnchor("愉景灣", "Discovery Bay", 22.2957, 114.0157, 2500.0),
            HkAreaAnchor("長洲", "Cheung Chau", 22.2089, 114.0285, 2200.0),
            HkAreaAnchor("坪洲", "Peng Chau", 22.2848, 114.0398, 1500.0),
            HkAreaAnchor("梅窩", "Mui Wo", 22.2647, 114.0011, 2200.0),
            // Kowloon
            HkAreaAnchor("旺角", "Mong Kok", 22.3193, 114.1694, 1700.0, listOf("朗豪坊", "新世紀", "MOKO", "亞皆老街", "花園街")),
            HkAreaAnchor("太子", "Prince Edward", 22.3245, 114.1683, 1500.0, listOf("始創")),
            HkAreaAnchor("油麻地", "Yau Ma Tei", 22.3130, 114.1707, 1500.0, listOf("彌敦道")),
            HkAreaAnchor("佐敦", "Jordan", 22.3049, 114.1717, 1500.0),
            HkAreaAnchor("尖沙咀", "Tsim Sha Tsui", 22.2976, 114.1722, 1800.0, listOf("海港城", "K11", "尖東")),
            HkAreaAnchor("大角咀", "Tai Kok Tsui", 22.3219, 114.1619, 1600.0, listOf("奧海城", "奧運", "港灣豪庭")),
            HkAreaAnchor("深水埗", "Sham Shui Po", 22.3302, 114.1622, 1800.0, listOf("西九龍中心", "黃金")),
            HkAreaAnchor("長沙灣", "Cheung Sha Wan", 22.3365, 114.1555, 1800.0, listOf("蘇屋", "元州")),
            HkAreaAnchor("荔枝角", "Lai Chi Kok", 22.3372, 114.1484, 1800.0, listOf("昇悅居", "宇晴軒", "碧海藍天")),
            HkAreaAnchor("美孚", "Mei Foo", 22.3380, 114.1394, 1500.0, listOf("曼克頓")),
            HkAreaAnchor("石硤尾", "Shek Kip Mei", 22.3318, 114.1686, 1600.0, listOf("白田", "南山")),
            HkAreaAnchor("紅磡", "Hung Hom", 22.3055, 114.1870, 1900.0, listOf("海逸", "置富都會")),
            HkAreaAnchor("黃埔", "Whampoa", 22.3049, 114.1897, 1500.0, listOf("黃埔花園")),
            HkAreaAnchor("土瓜灣", "To Kwa Wan", 22.3170, 114.1886, 1800.0),
            HkAreaAnchor("九龍城", "Kowloon City", 22.3292, 114.1896, 1800.0, listOf("九龍城廣場")),
            HkAreaAnchor("啟德", "Kai Tak", 22.3304, 114.1995, 2000.0, listOf("AIRSIDE", "啟晴", "德朗")),
            HkAreaAnchor("九龍塘", "Kowloon Tong", 22.3369, 114.1762, 1800.0, listOf("又一城")),
            HkAreaAnchor("何文田", "Ho Man Tin", 22.3142, 114.1818, 1800.0, listOf("愛民")),
            HkAreaAnchor("黃大仙", "Wong Tai Sin", 22.3418, 114.1937, 1800.0, listOf("黃大仙中心", "竹園")),
            HkAreaAnchor("樂富", "Lok Fu", 22.3380, 114.1870, 1600.0, listOf("橫頭磡")),
            HkAreaAnchor("慈雲山", "Tsz Wan Shan", 22.3484, 114.2016, 1700.0),
            HkAreaAnchor("鑽石山", "Diamond Hill", 22.3400, 114.2017, 1700.0, listOf("荷里活廣場")),
            HkAreaAnchor("新蒲崗", "San Po Kong", 22.3347, 114.1977, 1500.0, listOf("Mikiki", "譽港灣")),
            HkAreaAnchor("彩虹", "Choi Hung", 22.3349, 114.2089, 1700.0, listOf("彩雲", "牛池灣")),
            HkAreaAnchor("九龍灣", "Kowloon Bay", 22.3235, 114.2141, 2000.0, listOf("德福", "淘大", "麗晶")),
            HkAreaAnchor("牛頭角", "Ngau Tau Kok", 22.3154, 114.2192, 1700.0, listOf("樂華")),
            HkAreaAnchor("觀塘", "Kwun Tong", 22.3122, 114.2263, 2100.0, listOf("apm", "裕民坊", "翠屏", "順利")),
            HkAreaAnchor("藍田", "Lam Tin", 22.3069, 114.2333, 2000.0, listOf("匯景", "麗港城", "啟田")),
            HkAreaAnchor("油塘", "Yau Tong", 22.2977, 114.2372, 1900.0, listOf("大本型", "鯉魚門")),
            // Hong Kong Island
            HkAreaAnchor("中環", "Central", 22.2819, 114.1588, 1800.0, listOf("置地", "國際金融中心", "ifc", "皇后大道中")),
            HkAreaAnchor("上環", "Sheung Wan", 22.2866, 114.1516, 1600.0, listOf("信德", "荷李活道")),
            HkAreaAnchor("西環", "Sai Wan", 22.2845, 114.1345, 2200.0, listOf("堅尼地城", "石塘咀", "西營盤", "卑路乍街", "西寶城", "Kennedy Town", "Sai Ying Pun")),
            HkAreaAnchor("半山", "Mid-Levels", 22.2792, 114.1512, 1800.0, listOf("堅道", "羅便臣道")),
            HkAreaAnchor("金鐘", "Admiralty", 22.2790, 114.1655, 1600.0, listOf("太古廣場", "Pacific Place")),
            HkAreaAnchor("灣仔", "Wan Chai", 22.2775, 114.1731, 1800.0, listOf("合和", "軒尼詩道", "莊士敦道")),
            HkAreaAnchor("銅鑼灣", "Causeway Bay", 22.2802, 114.1850, 1800.0, listOf("時代廣場", "崇光", "百德新街", "記利佐治街")),
            HkAreaAnchor("跑馬地", "Happy Valley", 22.2704, 114.1835, 1600.0),
            HkAreaAnchor("天后", "Tin Hau", 22.2827, 114.1917, 1500.0),
            HkAreaAnchor("炮台山", "Fortress Hill", 22.2880, 114.1940, 1500.0),
            HkAreaAnchor("北角", "North Point", 22.2911, 114.2007, 1900.0, listOf("健威坊", "和富", "英皇道")),
            HkAreaAnchor("鰂魚涌", "Quarry Bay", 22.2879, 114.2097, 1700.0, listOf("康怡", "康山")),
            HkAreaAnchor("太古", "Taikoo", 22.2859, 114.2169, 1700.0, listOf("太古城", "Taikoo Shing")),
            HkAreaAnchor("西灣河", "Sai Wan Ho", 22.2821, 114.2220, 1600.0, listOf("嘉亨灣")),
            HkAreaAnchor("筲箕灣", "Shau Kei Wan", 22.2789, 114.2286, 1700.0, listOf("愛東", "東大街")),
            HkAreaAnchor("杏花邨", "Heng Fa Chuen", 22.2768, 114.2398, 1500.0),
            HkAreaAnchor("柴灣", "Chai Wan", 22.2647, 114.2371, 2000.0, listOf("新翠", "興華")),
            HkAreaAnchor("小西灣", "Siu Sai Wan", 22.2633, 114.2498, 1600.0, listOf("藍灣廣場")),
            HkAreaAnchor("香港仔", "Aberdeen", 22.2481, 114.1544, 2100.0, listOf("華富", "香港仔中心")),
            HkAreaAnchor("鴨脷洲", "Ap Lei Chau", 22.2435, 114.1506, 2000.0, listOf("海怡半島", "利東")),
            HkAreaAnchor("黃竹坑", "Wong Chuk Hang", 22.2482, 114.1680, 2000.0),
            HkAreaAnchor("赤柱", "Stanley", 22.2186, 114.2131, 2400.0)
        )

        private val ALL_AREA_ANCHORS: List<HkAreaAnchor> = HK_SUBDISTRICT_ANCHORS + HK_DISTRICT_ANCHORS

        internal fun inferHkDistrict(lat: Double, lon: Double): String {
            return HK_DISTRICT_ANCHORS.minByOrNull { anchor ->
                distanceMetersBetween(lat, lon, anchor.lat, anchor.lon)
            }?.nameZh ?: "香港"
        }

        internal fun inferHkSubDistrict(
            lat: Double,
            lon: Double,
            address: String = "",
            name: String = ""
        ): String {
            val combined = "$address $name".lowercase(Locale.US)
            if (combined.isNotBlank()) {
                val explicit = HK_SUBDISTRICT_ANCHORS.firstOrNull { anchor ->
                    combined.contains(anchor.nameZh.lowercase(Locale.US)) ||
                        combined.contains(anchor.nameEn.lowercase(Locale.US))
                }
                if (explicit != null) return explicit.nameZh
            }
            return HK_SUBDISTRICT_ANCHORS.minByOrNull { anchor ->
                distanceMetersBetween(lat, lon, anchor.lat, anchor.lon)
            }?.nameZh ?: inferHkDistrict(lat, lon)
        }

        internal fun findAreaAnchor(query: String): HkAreaAnchor? {
            val q = query.trim().lowercase(Locale.US)
            if (q.isBlank()) return null
            // Prefer exact sub-district match before broad 18-district match
            HK_SUBDISTRICT_ANCHORS.firstOrNull { anchor ->
                anchor.nameZh.lowercase(Locale.US) == q ||
                    anchor.nameEn.lowercase(Locale.US) == q
            }?.let { return it }

            HK_SUBDISTRICT_ANCHORS.firstOrNull { it.matchesQuery(q) }?.let { return it }

            return HK_DISTRICT_ANCHORS.firstOrNull { it.matchesQuery(q) }
        }

        internal fun filterStores(
            stores: List<SupermarketStore>,
            chainFilter: SupermarketChain?,
            query: String
        ): StoreSearchResult {
            val chainScoped = if (chainFilter == null) {
                stores
            } else {
                stores.filter { it.chain == chainFilter }
            }
            val rawQuery = query.trim()
            if (rawQuery.isBlank()) {
                return StoreSearchResult(stores = chainScoped, matchedAnchor = null)
            }

            val rawLower = rawQuery.lowercase(Locale.US)
            val fullAnchor = findAreaAnchor(rawLower)

            // Also detect if query combines an area name + chain/branch keyword (e.g. "Tin Shui Wai 惠康" or "上水 百佳")
            val embeddedAnchor = fullAnchor ?: ALL_AREA_ANCHORS
                .sortedByDescending { maxOf(it.nameZh.length, it.nameEn.length) }
                .firstOrNull { anchor ->
                    rawLower.contains(anchor.nameZh.removeSuffix("區").lowercase(Locale.US)) ||
                        rawLower.contains(anchor.nameEn.lowercase(Locale.US))
                }

            val filtered = if (fullAnchor != null) {
                chainScoped.filter { store -> storeMatchesAnchor(store, fullAnchor) }
            } else if (embeddedAnchor != null) {
                val stripped = rawLower
                    .replace(embeddedAnchor.nameZh.lowercase(Locale.US), " ")
                    .replace(embeddedAnchor.nameZh.removeSuffix("區").lowercase(Locale.US), " ")
                    .replace(embeddedAnchor.nameEn.lowercase(Locale.US), " ")
                    .trim()
                val extraTokens = stripped.split(Regex("[\\s,，、]+")).filter { it.isNotBlank() }
                chainScoped.filter { store ->
                    storeMatchesAnchor(store, embeddedAnchor) &&
                        extraTokens.all { tok -> storeMatchesText(store, tok) }
                }
            } else {
                val tokens = rawLower.split(Regex("[\\s,，、]+")).filter { it.isNotBlank() }
                chainScoped.filter { store ->
                    storeMatchesText(store, rawLower) ||
                        tokens.all { tok -> storeMatchesText(store, tok) }
                }
            }

            return StoreSearchResult(stores = filtered, matchedAnchor = embeddedAnchor)
        }

        private fun storeMatchesAnchor(store: SupermarketStore, anchor: HkAreaAnchor): Boolean {
            return storeMatchesText(store, anchor.nameZh) ||
                storeMatchesText(store, anchor.nameEn) ||
                distanceMetersBetween(
                    store.latitude,
                    store.longitude,
                    anchor.lat,
                    anchor.lon
                ) <= anchor.radiusMeters
        }

        private fun storeMatchesText(store: SupermarketStore, tok: String): Boolean {
            return store.nameZh.lowercase(Locale.US).contains(tok) ||
                store.nameEn.lowercase(Locale.US).contains(tok) ||
                store.district.lowercase(Locale.US).contains(tok) ||
                store.subDistrict.lowercase(Locale.US).contains(tok) ||
                store.address.lowercase(Locale.US).contains(tok) ||
                store.phone.lowercase(Locale.US).contains(tok) ||
                store.brandLabel.lowercase(Locale.US).contains(tok)
        }

        internal fun classifyChain(rawText: String): SupermarketChain? {
            val lower = rawText.lowercase(Locale.US)
            // False positives seen in OSM: 佳寶美容治療中心 (beauty centre,
            // not the Kai Bo supermarket) must never classify as a store.
            if (lower.contains("美容") || lower.contains("beauty")) return null
            return when {
                // v54.27 map chains first: their names are unambiguous and
                // must win over generic substrings below.
                lower.contains("優品360") || lower.contains("優品 360") ||
                    lower.contains("best mart 360") -> SupermarketChain.BESTMART360
                lower.contains("759") || lower.contains("阿信屋") -> SupermarketChain.STORE759
                lower.contains("真好城") || lower.contains("jhc") -> SupermarketChain.JHC
                // Bare 大生 is not enough (e.g. 大生肉食公司 is a different
                // business); require the supermarket chain's full name.
                lower.contains("大生生活超市") || lower.contains("大生超市") ||
                    lower.contains("ds groceries") -> SupermarketChain.DS_GROCERIES
                lower.contains("佳宝食品") || lower.contains("佳寶食品") ||
                    lower.contains("kai bo") -> SupermarketChain.KAIBO
                // v54.41: pharmacies (map only). 萬寧/屈臣氏/龍豐 names are
                // unambiguous; check before the generic PNS/Wellcome rules.
                lower.contains("萬寧") || lower.contains("mannings") -> SupermarketChain.MANNINGS
                lower.contains("屈臣氏") || lower.contains("watsons") -> SupermarketChain.WATSONS
                lower.contains("龍豐") || lower.contains("lung fung") -> SupermarketChain.LUNGFUNG
                lower.contains("百佳") ||
                    lower.contains("parknshop") ||
                    lower.contains("park n shop") ||
                    lower.contains("taste") ||
                    lower.contains("fusion") ||
                    lower.contains("food le parc") ||
                    lower.contains("great food hall") ||
                    lower.contains("international") -> SupermarketChain.PARKNSHOP
                lower.contains("惠康") ||
                    lower.contains("wellcome") ||
                    lower.contains("market place") ||
                    lower.contains("jasons") ||
                    lower.contains("3hreesixty") ||
                    lower.contains("oliver's") -> SupermarketChain.WELLCOME
                else -> null
            }
        }

        internal fun parseOverpassStoresJson(jsonText: String): List<SupermarketStore> {
            if (jsonText.isBlank()) return emptyList()
            val dto = runCatching { overpassAdapter.fromJson(jsonText) }.getOrNull() ?: return emptyList()
            val parsed = mutableListOf<SupermarketStore>()

            dto.elements.forEachIndexed { index, el ->
                val tags = el.tags
                if (tags.isEmpty()) return@forEachIndexed
                val lat = el.lat ?: el.center?.lat ?: return@forEachIndexed
                val lon = el.lon ?: el.center?.lon ?: return@forEachIndexed
                if (lat !in 22.10..22.62 || lon !in 113.78..114.50) return@forEachIndexed

                val name = tags["name"].orEmpty().trim()
                val nameZh = tags["name:zh-Hant"].orEmpty()
                    .ifBlank { tags["name:zh"].orEmpty() }
                    .ifBlank { name }
                    .trim()
                val nameEn = tags["name:en"].orEmpty().trim()
                val brand = tags["brand"].orEmpty().trim()
                val branch = tags["branch:zh"].orEmpty()
                    .ifBlank { tags["branch"].orEmpty() }
                    .ifBlank { tags["branch:en"].orEmpty() }
                    .trim()

                val chain = classifyChain("$name $nameZh $nameEn $brand") ?: return@forEachIndexed
                val brandLabel = brand.ifBlank { defaultBrandLabel(chain) }

                val displayZh = buildBranchTitle(
                    baseName = nameZh.ifBlank { defaultNameZh(chain) },
                    branch = branch
                )
                val displayEn = buildBranchTitle(
                    baseName = nameEn.ifBlank { defaultNameEn(chain) },
                    branch = tags["branch:en"].orEmpty().trim().ifBlank { branch }
                )

                val district = tags["addr:district"].orEmpty()
                    .ifBlank { tags["addr:suburb"].orEmpty() }
                    .ifBlank { inferHkDistrict(lat, lon) }
                    .trim()

                // IMPORTANT: Only construct address from actual street/building/shop details,
                // never bare district alone, so Nominatim enrichment works when OSM lacks street tags.
                val address = buildOsmAddress(tags)
                val subDistrict = inferHkSubDistrict(lat, lon, address, "$displayZh $displayEn")
                val hours = tags["opening_hours"].orEmpty().trim()
                val phone = tags["phone"].orEmpty()
                    .ifBlank { tags["contact:phone"].orEmpty() }
                    .ifBlank { tags["phone:HK"].orEmpty() }
                    .ifBlank { tags["contact:mobile"].orEmpty() }
                    .trim()

                val elId = if (el.id != 0L) el.id else index.toLong()
                parsed += SupermarketStore(
                    id = "osm_${el.type}_$elId",
                    chain = chain,
                    brandLabel = brandLabel,
                    nameZh = displayZh,
                    nameEn = displayEn,
                    district = district,
                    subDistrict = subDistrict,
                    address = address,
                    latitude = lat,
                    longitude = lon,
                    openingHours = hours,
                    phone = phone,
                    source = "osm"
                )
            }
            return parsed
        }

        internal fun parseWellcomeApiJson(
            jsonText: String,
            isMarketPlace: Boolean = false
        ): List<SupermarketStore> {
            if (jsonText.isBlank()) return emptyList()
            val dto = runCatching { wellcomeStoresAdapter.fromJson(jsonText) }.getOrNull() ?: return emptyList()
            if (dto.data.isEmpty()) return emptyList()

            val parsed = mutableListOf<SupermarketStore>()
            for (item in dto.data) {
                val lat = item.latitude ?: continue
                val lon = item.longitude ?: continue
                if (lat !in 22.10..22.62 || lon !in 113.78..114.50) continue

                val rawBranch = item.storeName.trim()
                if (rawBranch.isBlank()) continue
                val rawAddr = item.storeAddress.trim()
                val district = item.district.trim().ifBlank { inferHkDistrict(lat, lon) }
                val subDistrict = inferHkSubDistrict(lat, lon, rawAddr, rawBranch)

                val prefixZh = if (isMarketPlace) "Market Place" else "惠康超級市場"
                val prefixEn = if (isMarketPlace) "Market Place" else "Wellcome"
                val titleZh = if (rawBranch.contains("惠康") || rawBranch.contains("Market Place", ignoreCase = true) || rawBranch.contains("3hreesixty", ignoreCase = true)) {
                    rawBranch
                } else {
                    "$prefixZh ($rawBranch)"
                }
                val titleEn = if (rawBranch.contains("Wellcome", ignoreCase = true) || rawBranch.contains("Market Place", ignoreCase = true)) {
                    rawBranch
                } else {
                    "$prefixEn ($rawBranch)"
                }

                parsed += SupermarketStore(
                    id = if (isMarketPlace) "mp_${item.storeId}" else "wel_${item.storeId}",
                    chain = SupermarketChain.WELLCOME,
                    brandLabel = if (isMarketPlace) "Market Place" else "惠康 Wellcome",
                    nameZh = titleZh,
                    nameEn = titleEn,
                    district = district,
                    subDistrict = subDistrict,
                    address = rawAddr,
                    latitude = lat,
                    longitude = lon,
                    openingHours = item.openingHours.trim(),
                    phone = item.tel.trim(),
                    source = if (isMarketPlace) "marketplace_api" else "wellcome_api"
                )
            }
            return parsed
        }

        internal fun parsePnsStoresJson(jsonText: String): List<SupermarketStore> {
            if (jsonText.isBlank()) return emptyList()
            val dto = runCatching { pnsAdapter.fromJson(jsonText) }.getOrNull() ?: return emptyList()
            val parsed = mutableListOf<SupermarketStore>()

            dto.stores.forEachIndexed { index, obj ->
                val lat = obj.geoPoint?.latitude ?: return@forEachIndexed
                val lon = obj.geoPoint.longitude ?: return@forEachIndexed
                if (lat !in 22.10..22.62 || lon !in 113.78..114.50) return@forEachIndexed

                val displayName = obj.displayName.ifBlank { obj.name }.trim()
                if (displayName.isBlank()) return@forEachIndexed

                val addr = obj.address
                val formattedAddress = addr?.formattedAddress?.trim().orEmpty()
                    .ifBlank {
                        listOfNotNull(
                            addr?.line1?.trim()?.takeIf { it.isNotBlank() },
                            addr?.line2?.trim()?.takeIf { it.isNotBlank() }
                        ).joinToString(" ").trim()
                    }
                val district = addr?.district
                    ?.ifBlank { addr.town }
                    ?.ifBlank { inferHkDistrict(lat, lon) }
                    ?.trim()
                    ?: inferHkDistrict(lat, lon)
                val subDistrict = inferHkSubDistrict(lat, lon, formattedAddress, displayName)
                val phone = addr?.phone?.trim().orEmpty()
                val firstSlot = obj.openingHours?.weekDayOpeningList?.firstOrNull()
                val openTime = firstSlot?.openingTime?.formattedHour?.trim().orEmpty()
                val closeTime = firstSlot?.closingTime?.formattedHour?.trim().orEmpty()
                val hours = when {
                    openTime.isNotBlank() && closeTime.isNotBlank() -> "$openTime - $closeTime"
                    obj.storeContent.contains(":") -> obj.storeContent.trim()
                    else -> ""
                }
                val id = obj.name.ifBlank { "pns_$index" }

                parsed += SupermarketStore(
                    id = "pns_$id",
                    chain = SupermarketChain.PARKNSHOP,
                    brandLabel = "百佳 PARKnSHOP",
                    nameZh = displayName,
                    nameEn = displayName,
                    district = district,
                    subDistrict = subDistrict,
                    address = formattedAddress,
                    latitude = lat,
                    longitude = lon,
                    openingHours = hours,
                    phone = phone,
                    source = "pns"
                )
            }
            return parsed
        }


        private fun anyDouble(value: Any?): Double? = when (value) {
            is Number -> value.toDouble()
            is String -> value.trim().toDoubleOrNull()
            else -> null
        }

        private fun anyString(value: Any?): String = when (value) {
            null -> ""
            is String -> value.trim()
            else -> value.toString().trim()
        }

        @Suppress("UNCHECKED_CAST")
        private fun anyMapList(value: Any?): List<Map<String, Any?>> =
            (value as? List<*>)?.filterIsInstance<Map<String, Any?>>() ?: emptyList()

        /** 真好城 JHC official API: Data.shopLists, coordinatex=lat, coordinatey=lng. */
        internal fun parseJhcApiJson(jsonText: String): List<SupermarketStore> {
            if (jsonText.isBlank()) return emptyList()
            val root = runCatching { genericMapAdapter.fromJson(jsonText) }.getOrNull() ?: return emptyList()
            val data = root["Data"] as? Map<*, *> ?: return emptyList()
            val parsed = mutableListOf<SupermarketStore>()
            for (item in anyMapList(data["shopLists"])) {
                // Field still uses the pre-rename name 日本城 for JHC shops;
                // sibling formats （日記士多/生活提案/多來買） are not 真好城.
                if (anyString(item["shoptype"]) != "日本城") continue
                val lat = anyDouble(item["coordinatex"]) ?: continue
                val lon = anyDouble(item["coordinatey"]) ?: continue
                if (lat !in 22.10..22.62 || lon !in 113.78..114.50) continue // drops Macau
                val branchZh = anyString(item["shopname"])
                if (branchZh.isBlank()) continue
                val branchEn = anyString(item["shopname_e"])
                val address = anyString(item["shopaddress"])
                val district = anyString(item["district"]).ifBlank { inferHkDistrict(lat, lon) }
                parsed += SupermarketStore(
                    id = "jhc_${anyString(item["shop"]).ifBlank { branchZh }}",
                    chain = SupermarketChain.JHC,
                    brandLabel = defaultBrandLabel(SupermarketChain.JHC),
                    nameZh = buildBranchTitle("真好城", branchZh),
                    nameEn = buildBranchTitle("JHC", branchEn),
                    district = district,
                    subDistrict = inferHkSubDistrict(lat, lon, address, branchZh),
                    address = address,
                    latitude = lat,
                    longitude = lon,
                    openingHours = anyString(item["opening_hours1"]),
                    phone = anyString(item["shoptel"]),
                    source = "jhc_api"
                )
            }
            return parsed
        }

        /** 優品360 Best Mart 360 locator JSON: sale_address_lists with lat/lng. */
        internal fun parseBestMartApiJson(jsonText: String): List<SupermarketStore> {
            if (jsonText.isBlank()) return emptyList()
            val root = runCatching { genericMapAdapter.fromJson(jsonText) }.getOrNull() ?: return emptyList()
            val parsed = mutableListOf<SupermarketStore>()
            for ((index, item) in anyMapList(root["sale_address_lists"]).withIndex()) {
                val lat = anyDouble(item["lat"]) ?: continue
                val lon = anyDouble(item["lng"]) ?: continue
                if (lat !in 22.10..22.62 || lon !in 113.78..114.50) continue // drops Macau
                val title = anyString(item["title"])
                if (title.isBlank()) continue
                val address = anyString(item["content"])
                parsed += SupermarketStore(
                    id = "bm360_${index}_$title",
                    chain = SupermarketChain.BESTMART360,
                    brandLabel = defaultBrandLabel(SupermarketChain.BESTMART360),
                    nameZh = buildBranchTitle("優品360", title),
                    nameEn = buildBranchTitle("Best Mart 360", title),
                    district = inferHkDistrict(lat, lon),
                    subDistrict = inferHkSubDistrict(lat, lon, address, title),
                    address = address,
                    latitude = lat,
                    longitude = lon,
                    openingHours = anyString(item["business_hours"]),
                    phone = anyString(item["telephone"]),
                    source = "bestmart_api"
                )
            }
            return parsed
        }

        /**
         * 大生 DS Groceries locator HTML: listing cards keyed by
         * data-post-id (name/address/hours/phone headings) joined with the
         * data-markers JSON attribute (id -> lat/lng). Returns empty when
         * the page shape changes beyond recognition, so OSM takes over.
         */
        internal fun parseDsGroceriesHtml(html: String): List<SupermarketStore> {
            if (html.isBlank()) return emptyList()
            val markersJson = Regex("""data-markers="([^"]+)"""")
                .find(html)?.groupValues?.get(1)
                ?.replace("&quot;", "\"")?.replace("&amp;", "&")
                ?: return emptyList()
            val markerType = Types.newParameterizedType(List::class.java, Map::class.java)
            val markers = runCatching {
                moshi.adapter<List<Map<String, Any?>>>(markerType).fromJson(markersJson)
            }.getOrNull() ?: return emptyList()
            val coordsById = markers.mapNotNull { marker ->
                val id = anyDouble(marker["id"])?.toLong() ?: return@mapNotNull null
                val latLang = marker["latLang"] as? Map<*, *> ?: return@mapNotNull null
                val lat = anyDouble(latLang["lat"]) ?: return@mapNotNull null
                val lon = anyDouble(latLang["lng"]) ?: return@mapNotNull null
                id to (lat to lon)
            }.toMap()
            if (coordsById.size < 40) return emptyList()

            val cardStarts = Regex("""data-post-id="(\d+)"""").findAll(html).toList()
            val headingRegex = Regex("""elementor-heading-title[^>]*>([^<]+)</h2>""")
            val parsed = mutableListOf<SupermarketStore>()
            for ((i, match) in cardStarts.withIndex()) {
                val postId = match.groupValues[1].toLongOrNull() ?: continue
                val (lat, lon) = coordsById[postId] ?: continue
                if (lat !in 22.10..22.62 || lon !in 113.78..114.50) continue
                val end = cardStarts.getOrNull(i + 1)?.range?.first ?: html.length
                val chunk = html.substring(match.range.first, minOf(end, match.range.first + 12000))
                val headings = headingRegex.findAll(chunk)
                    .map { it.groupValues[1].trim() }
                    .filter { it.isNotBlank() }
                    .toList()
                val name = headings.getOrNull(0) ?: continue
                val address = headings.getOrNull(1).orEmpty()
                val plainText = chunk.replace(Regex("<[^>]+>"), " ")
                val hours = Regex("""\d{1,2}:\d{2}\s*-\s*\d{1,2}:\d{2}""")
                    .find(plainText)?.value?.replace(" ", "").orEmpty()
                val phone = Regex("""\d{4}\s?\d{4}""")
                    .find(plainText)?.value?.trim().orEmpty()
                parsed += SupermarketStore(
                    id = "ds_$postId",
                    chain = SupermarketChain.DS_GROCERIES,
                    brandLabel = defaultBrandLabel(SupermarketChain.DS_GROCERIES),
                    nameZh = buildBranchTitle("大生生活超市", name),
                    nameEn = buildBranchTitle("DS Groceries", name),
                    district = inferHkDistrict(lat, lon),
                    subDistrict = inferHkSubDistrict(lat, lon, address, name),
                    address = address,
                    latitude = lat,
                    longitude = lon,
                    openingHours = hours,
                    phone = phone,
                    source = "ds_official"
                )
            }
            return if (parsed.size >= 40) parsed else emptyList()
        }

        private fun buildBranchTitle(baseName: String, branch: String): String {
            if (branch.isBlank()) return baseName
            return if (baseName.contains(branch, ignoreCase = true)) {
                baseName
            } else {
                "$baseName ($branch)"
            }
        }

        private fun buildOsmAddress(tags: Map<String, String>): String {
            val fullZh = tags["addr:full:zh-Hant"].orEmpty()
                .ifBlank { tags["addr:full:zh"].orEmpty() }
                .ifBlank { tags["addr:zh"].orEmpty() }
                .ifBlank { tags["addr:full"].orEmpty() }
                .trim()
            if (fullZh.isNotBlank()) return fullZh

            val parts = buildList {
                val place = tags["addr:housename:zh"].orEmpty()
                    .ifBlank { tags["addr:housename"].orEmpty() }
                    .ifBlank { tags["addr:place:zh"].orEmpty() }
                    .ifBlank { tags["addr:place"].orEmpty() }
                    .ifBlank { tags["addr:mall"].orEmpty() }
                    .ifBlank { tags["mall"].orEmpty() }
                    .trim()
                val street = tags["addr:street:zh-Hant"].orEmpty()
                    .ifBlank { tags["addr:street:zh"].orEmpty() }
                    .ifBlank { tags["addr:street"].orEmpty() }
                    .trim()
                val houseNumber = tags["addr:housenumber"].orEmpty().trim()
                val floor = tags["addr:floor"].orEmpty()
                    .ifBlank { tags["level"].orEmpty() }
                    .trim()
                val unit = tags["addr:unit"].orEmpty().trim()

                if (street.isNotBlank() && houseNumber.isNotBlank()) {
                    add("$street ${houseNumber}號")
                } else if (street.isNotBlank()) {
                    add(street)
                }
                if (place.isNotBlank()) add(place)
                if (floor.isNotBlank()) add("${floor}樓")
                if (unit.isNotBlank()) add("${unit}號舖")
            }.distinct()

            return parts.joinToString(" ").trim()
        }

        internal fun defaultBrandLabel(chain: SupermarketChain): String = when (chain) {
            SupermarketChain.PARKNSHOP -> "百佳 PARKnSHOP"
            SupermarketChain.WELLCOME -> "惠康 Wellcome"
            SupermarketChain.BESTMART360 -> "優品360 Best Mart 360"
            SupermarketChain.STORE759 -> "759阿信屋 759 Store"
            SupermarketChain.JHC -> "真好城 JHC"
            SupermarketChain.DS_GROCERIES -> "大生生活超市 DS Groceries"
            SupermarketChain.KAIBO -> "佳宝食品超級市場 Kai Bo"
            SupermarketChain.MANNINGS -> "萬寧 Mannings"
            SupermarketChain.WATSONS -> "屈臣氏 Watsons"
            SupermarketChain.LUNGFUNG -> "龍豐 Lung Fung"
        }

        internal fun defaultNameZh(chain: SupermarketChain): String = when (chain) {
            SupermarketChain.PARKNSHOP -> "百佳超級市場"
            SupermarketChain.WELLCOME -> "惠康超級市場"
            SupermarketChain.BESTMART360 -> "優品360"
            SupermarketChain.STORE759 -> "759阿信屋"
            SupermarketChain.JHC -> "真好城"
            SupermarketChain.DS_GROCERIES -> "大生生活超市"
            SupermarketChain.KAIBO -> "佳宝食品超級市場"
            SupermarketChain.MANNINGS -> "萬寧"
            SupermarketChain.WATSONS -> "屈臣氏"
            SupermarketChain.LUNGFUNG -> "龍豐"
        }

        internal fun defaultNameEn(chain: SupermarketChain): String = when (chain) {
            SupermarketChain.PARKNSHOP -> "PARKnSHOP"
            SupermarketChain.WELLCOME -> "Wellcome"
            SupermarketChain.BESTMART360 -> "Best Mart 360"
            SupermarketChain.STORE759 -> "759 Store"
            SupermarketChain.JHC -> "JHC"
            SupermarketChain.DS_GROCERIES -> "DS Groceries"
            SupermarketChain.KAIBO -> "Kai Bo Food Supermarket"
            SupermarketChain.MANNINGS -> "Mannings"
            SupermarketChain.WATSONS -> "Watsons"
            SupermarketChain.LUNGFUNG -> "Lung Fung"
        }

        private fun isGenericStoreName(name: String): Boolean {
            var clean = name.lowercase(Locale.US)
            listOf(
                "超級市場", "百佳", "惠康", "parknshop", "wellcome", "market place",
                "優品360", "best mart 360", "759阿信屋", "759 store", "759",
                "真好城", "jhc", "大生生活超市", "ds groceries",
                "佳宝食品", "佳寶食品", "kai bo food supermarket", "kai bo",
                "萬寧", "mannings", "屈臣氏", "watsons",
                "龍豐", "lung fung", "龍豐mall", "lung fung mall"
            ).forEach { clean = clean.replace(it, "") }
            return clean.trim().isBlank()
        }

        private fun sameBranchLikely(a: SupermarketStore, b: SupermarketStore): Boolean {
            if (isGenericStoreName(a.nameZh) || isGenericStoreName(b.nameZh)) return true
            if (b.subDistrict.isNotBlank() && a.nameZh.contains(b.subDistrict)) return true
            if (a.subDistrict.isNotBlank() && b.nameZh.contains(a.subDistrict)) return true
            val na = a.nameZh.lowercase(Locale.US)
            val nb = b.nameZh.lowercase(Locale.US)
            if (na.isNotBlank() && nb.isNotBlank() && (na.contains(nb) || nb.contains(na))) return true
            val ea = a.nameEn.lowercase(Locale.US)
            val eb = b.nameEn.lowercase(Locale.US)
            return ea.isNotBlank() && eb.isNotBlank() && (ea.contains(eb) || eb.contains(ea))
        }

        internal fun deduplicateStores(stores: List<SupermarketStore>): List<SupermarketStore> {
            val result = mutableListOf<SupermarketStore>()
            for (candidate in stores) {
                val existingIdx = result.indexOfFirst { existing ->
                    if (existing.chain != candidate.chain) return@indexOfFirst false
                    val dist = distanceMetersBetween(
                        existing.latitude,
                        existing.longitude,
                        candidate.latitude,
                        candidate.longitude
                    )
                    when {
                        // 35 米內都唔一定係同一間：同一商場可以有兩間同品牌分店（例如 TASTE + PARKnSHOP），
                        // 一定要有名相似（其中一邊係通用名，或者名互相包含）先可以合併
                        dist <= 35.0 -> sameBranchLikely(existing, candidate)
                        existing.source != candidate.source && dist <= 90.0 -> {
                            // Merge cross-source OSM pin with official branch pin if one is generic or shares keywords
                            sameBranchLikely(existing, candidate)
                        }
                        else -> false
                    }
                }
                if (existingIdx < 0) {
                    result += candidate
                } else {
                    val existing = result[existingIdx]
                    if (richnessScore(candidate) > richnessScore(existing)) {
                        result[existingIdx] = candidate.copy(
                            address = candidate.address.ifBlank { existing.address },
                            openingHours = candidate.openingHours.ifBlank { existing.openingHours },
                            phone = candidate.phone.ifBlank { existing.phone },
                            subDistrict = candidate.subDistrict.ifBlank { existing.subDistrict },
                            nameEn = candidate.nameEn.ifBlank { existing.nameEn }
                        )
                    } else {
                        result[existingIdx] = existing.copy(
                            address = existing.address.ifBlank { candidate.address },
                            openingHours = existing.openingHours.ifBlank { candidate.openingHours },
                            phone = existing.phone.ifBlank { candidate.phone },
                            subDistrict = existing.subDistrict.ifBlank { candidate.subDistrict },
                            nameEn = existing.nameEn.ifBlank { candidate.nameEn }
                        )
                    }
                }
            }
            return result
        }

        private fun richnessScore(store: SupermarketStore): Int {
            var score = 0
            if (store.source in setOf("wellcome_api", "marketplace_api", "pns", "jhc_api", "bestmart_api", "ds_official")) score += 6
            if (store.hasDetailedAddress) score += 5
            if (store.phone.isNotBlank()) score += 3
            if (store.openingHours.isNotBlank()) score += 2
            if (store.nameZh.any { it.code in 0x4E00..0x9FFF } && !isGenericStoreName(store.nameZh)) score += 2
            return score
        }

        /** Chains with zero stores in [stores] (v54.30 cache honesty). */
        internal fun missingChains(stores: List<SupermarketStore>): Set<SupermarketChain> {
            val present = stores.map { it.chain }.toSet()
            return SupermarketChain.values().filter { it !in present }.toSet()
        }

        /** Complete = every one of the 10 map chains has at least one store. */
        internal fun isCompleteStoreSet(stores: List<SupermarketStore>): Boolean =
            stores.isNotEmpty() && missingChains(stores).isEmpty()

        /**
         * Bundled OSM snapshots for the OSM-only chains (ODbL):
         * v54.30: 759阿信屋 / 佳宝 (snapshot 2026-12-09,
         * assets/osm_fallback_759_kaibo.json);
         * v54.41: 萬寧 / 屈臣氏 / 龍豐 (snapshot 2026-12-10,
         * assets/osm_fallback_pharmacy.json, 185 stores).
         * District/subDistrict are inferred like live OSM pins.
         * Unknown chain values are skipped, so a snapshot for another
         * chain can never leak into the map.
         */
        internal fun parseBundledFallbackJson(jsonText: String): List<SupermarketStore> {
            if (jsonText.isBlank()) return emptyList()
            val root = runCatching { genericMapAdapter.fromJson(jsonText) }.getOrNull()
                ?: return emptyList()
            val parsed = mutableListOf<SupermarketStore>()
            for (item in anyMapList(root["stores"])) {
                val chain = when (anyString(item["chain"])) {
                    "STORE759" -> SupermarketChain.STORE759
                    "KAIBO" -> SupermarketChain.KAIBO
                    "MANNINGS" -> SupermarketChain.MANNINGS
                    "WATSONS" -> SupermarketChain.WATSONS
                    "LUNGFUNG" -> SupermarketChain.LUNGFUNG
                    else -> continue
                }
                val lat = anyDouble(item["latitude"]) ?: continue
                val lon = anyDouble(item["longitude"]) ?: continue
                if (lat !in 22.10..22.62 || lon !in 113.78..114.50) continue
                val nameZh = anyString(item["nameZh"]).ifBlank { defaultNameZh(chain) }
                val address = anyString(item["address"])
                parsed += SupermarketStore(
                    id = anyString(item["id"]).ifBlank { "osm_snapshot_${chain.name}_$lat,$lon" },
                    chain = chain,
                    brandLabel = defaultBrandLabel(chain),
                    nameZh = nameZh,
                    nameEn = anyString(item["nameEn"]).ifBlank { defaultNameEn(chain) },
                    district = inferHkDistrict(lat, lon),
                    subDistrict = inferHkSubDistrict(lat, lon, address, nameZh),
                    address = address,
                    latitude = lat,
                    longitude = lon,
                    openingHours = anyString(item["openingHours"]),
                    phone = anyString(item["phone"]),
                    source = "osm_snapshot"
                )
            }
            return parsed
        }

        /**
         * Top up the OSM-only chains (759/佳宝, v54.41: + 萬寧/屈臣氏/龍豐)
         * from the bundled snapshots when live Overpass returned none (or
         * implausibly few). Live pins come first and deduplicateStores
         * keeps the richer record per branch.
         */
        internal fun mergeBundledFallback(
            stores: List<SupermarketStore>,
            fallback: List<SupermarketStore>
        ): List<SupermarketStore> {
            if (fallback.isEmpty()) return stores
            val need759 = stores.count { it.chain == SupermarketChain.STORE759 } < MIN_LIVE_759
            val needKaibo = stores.count { it.chain == SupermarketChain.KAIBO } < MIN_LIVE_KAIBO
            val needMannings = stores.count { it.chain == SupermarketChain.MANNINGS } < MIN_LIVE_MANNINGS
            val needWatsons = stores.count { it.chain == SupermarketChain.WATSONS } < MIN_LIVE_WATSONS
            val needLungfung = stores.count { it.chain == SupermarketChain.LUNGFUNG } < MIN_LIVE_LUNGFUNG
            if (!need759 && !needKaibo && !needMannings && !needWatsons && !needLungfung) return stores
            val topUp = fallback.filter {
                (need759 && it.chain == SupermarketChain.STORE759) ||
                    (needKaibo && it.chain == SupermarketChain.KAIBO) ||
                    (needMannings && it.chain == SupermarketChain.MANNINGS) ||
                    (needWatsons && it.chain == SupermarketChain.WATSONS) ||
                    (needLungfung && it.chain == SupermarketChain.LUNGFUNG)
            }
            if (topUp.isEmpty()) return stores
            return deduplicateStores(stores + topUp)
        }

        internal fun findNearestByChain(
            stores: List<SupermarketStore>,
            userLat: Double,
            userLon: Double
        ): NearestStoresRecommendation {
            val nearestPns = stores
                .asSequence()
                .filter { it.chain == SupermarketChain.PARKNSHOP }
                .map { it to distanceMetersBetween(userLat, userLon, it.latitude, it.longitude) }
                .minByOrNull { it.second }

            val nearestWellcome = stores
                .asSequence()
                .filter { it.chain == SupermarketChain.WELLCOME }
                .map { it to distanceMetersBetween(userLat, userLon, it.latitude, it.longitude) }
                .minByOrNull { it.second }

            val nearestByChain = SupermarketChain.values().mapNotNull { chain ->
                stores.asSequence()
                    .filter { it.chain == chain }
                    .map { it to distanceMetersBetween(userLat, userLon, it.latitude, it.longitude) }
                    .minByOrNull { it.second }
            }.sortedBy { it.second }

            return NearestStoresRecommendation(
                nearestParknshop = nearestPns,
                nearestWellcome = nearestWellcome,
                nearestByChain = nearestByChain
            )
        }
    }

    suspend fun getHongKongStores(forceRefresh: Boolean = false): Result<List<SupermarketStore>> =
        withContext(Dispatchers.IO) {
            loadMutex.withLock {
                if (!forceRefresh) {
                    memoryCache?.takeIf { it.isNotEmpty() }?.let { cached ->
                        // Complete sets serve for the session; incomplete
                        // sets expire after 6h so a later map open retries.
                        val ageMs = System.currentTimeMillis() - memoryCacheAtMs
                        if (memoryCacheComplete || ageMs <= INCOMPLETE_MEMORY_TTL_MS) {
                            return@withLock Result.success(cached)
                        }
                    }
                    readCacheIfFresh(ignoreExpiry = false)
                        ?.takeIf { isCompleteStoreSet(it) }
                        ?.let { cached ->
                            val merged = mergeBundledFallback(cached, loadBundledFallback())
                            memoryCache = merged
                            memoryCacheComplete = true
                            memoryCacheAtMs = System.currentTimeMillis()
                            return@withLock Result.success(merged)
                        }
                }

                val fetched = fetchAllStoresFromNetwork()
                if (fetched.isNotEmpty()) {
                    // Completeness is judged on the LIVE set, before the
                    // bundled 759/佳宝 snapshot tops it up for display.
                    val complete = isCompleteStoreSet(fetched)
                    val merged = mergeBundledFallback(fetched, loadBundledFallback())
                    memoryCache = merged
                    memoryCacheComplete = complete
                    memoryCacheAtMs = System.currentTimeMillis()
                    // Only complete live sets earn the 7-day file cache.
                    if (complete) writeCache(merged)
                    return@withLock Result.success(merged)
                }

                readCacheIfFresh(ignoreExpiry = true)?.takeIf { it.isNotEmpty() }?.let { stale ->
                    val merged = mergeBundledFallback(stale, loadBundledFallback())
                    memoryCache = merged
                    memoryCacheComplete = isCompleteStoreSet(stale)
                    memoryCacheAtMs = System.currentTimeMillis()
                    return@withLock Result.success(merged)
                }

                Result.failure(Exception("無法取得全港超市分店資料，請檢查網絡連線"))
            }
        }

    suspend fun enrichStoreAddressIfBlank(store: SupermarketStore): SupermarketStore =
        withContext(Dispatchers.IO) {
            if (store.hasDetailedAddress) return@withContext store
            val url =
                "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=${store.latitude}&lon=${store.longitude}&zoom=18&addressdetails=1&accept-language=zh-HK,en"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", OSM_USER_AGENT)
                .get()
                .build()

            val resolved = runCatching {
                httpClient.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val body = resp.body?.string().orEmpty()
                    if (body.isBlank()) return@use null
                    val dto = nominatimAdapter.fromJson(body) ?: return@use null
                    val addr = dto.address
                    val districtPart = addr["suburb"].orEmpty()
                        .ifBlank { addr["city_district"].orEmpty() }
                        .trim()
                    val areaPart = addr["quarter"].orEmpty()
                        .ifBlank { addr["neighbourhood"].orEmpty() }
                        .ifBlank { addr["village"].orEmpty() }
                        .trim()
                    val roadPart = addr["road"]?.takeIf { it.isNotBlank() }?.let { road ->
                        val house = addr["house_number"]?.trim().orEmpty()
                        if (house.isNotBlank()) "$road ${house}號" else road
                    }.orEmpty()
                    val buildingPart = addr["mall"].orEmpty()
                        .ifBlank { addr["retail"].orEmpty() }
                        .ifBlank { addr["commercial"].orEmpty() }
                        .ifBlank { addr["building"].orEmpty() }
                        .trim()

                    val concise = listOf(districtPart, areaPart, roadPart, buildingPart)
                        .filter { it.isNotBlank() }
                        .distinct()
                        .joinToString(" ")
                        .trim()
                    concise.ifBlank { dto.displayName.trim() }
                }
            }.getOrNull()

            if (!resolved.isNullOrBlank()) {
                val updatedSub = inferHkSubDistrict(store.latitude, store.longitude, resolved, store.nameZh)
                val updated = store.copy(
                    address = resolved,
                    subDistrict = updatedSub
                )
                memoryCache = memoryCache?.map { if (it.id == store.id) updated else it }
                // Never persist an incomplete set as the 7-day cache.
                if (memoryCacheComplete) memoryCache?.let { writeCache(it) }
                updated
            } else {
                store
            }
        }

    suspend fun geocodeHkPlace(query: String): DeviceLocation? = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext null
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        val url =
            "https://nominatim.openstreetmap.org/search?format=jsonv2&q=$encoded&countrycodes=hk&viewbox=113.80,22.58,114.46,22.14&bounded=1&limit=1&accept-language=zh-HK,en"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", OSM_USER_AGENT)
            .get()
            .build()
        runCatching {
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string().orEmpty()
                if (body.isBlank()) return@use null
                val list = nominatimSearchAdapter.fromJson(body).orEmpty()
                val first = list.firstOrNull() ?: return@use null
                val lat = first.lat.toDoubleOrNull() ?: return@use null
                val lon = first.lon.toDoubleOrNull() ?: return@use null
                if (lat in 22.10..22.62 && lon in 113.78..114.50) {
                    DeviceLocation(lat, lon)
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    private suspend fun fetchAllStoresFromNetwork(): List<SupermarketStore> = coroutineScope {
        val wellcomeDeferred = async { fetchFromWellcomeGroupApi(isMarketPlace = false) }
        val marketplaceDeferred = async { fetchFromWellcomeGroupApi(isMarketPlace = true) }
        val jhcDeferred = async { fetchFromJhcApi() }
        val bestMartDeferred = async { fetchFromBestMartApi() }
        val dsDeferred = async { fetchFromDsGroceries() }
        val overpassMainDeferred = async { fetchFromOverpass(OVERPASS_MAIN_QUERY) }
        val overpass759KaiboDeferred = async { fetchFromOverpass(OVERPASS_759_KAIBO_QUERY) }
        val overpassPharmacyDeferred = async { fetchFromOverpass(OVERPASS_PHARMACY_QUERY) }
        val pnsDeferred = async {
            val apiStores = fetchFromPnsApi()
            if (apiStores.isNotEmpty()) apiStores else fetchFromPnsWebView()
        }

        val wellcomeStores = wellcomeDeferred.await()
        val mpStores = marketplaceDeferred.await()
        val pnsStores = pnsDeferred.await()
        val jhcStores = jhcDeferred.await()
        val bestMartStores = bestMartDeferred.await()
        val dsStores = dsDeferred.await()
        // Cap the Overpass wait so a queued server cannot hang the map;
        // the bundled snapshots cover 759/佳宝 + pharmacies if a small
        // query loses.
        val overpassStores = withTimeoutOrNull(35_000L) { overpassMainDeferred.await() }
            .orEmpty()
        val overpass759KaiboStores =
            withTimeoutOrNull(35_000L) { overpass759KaiboDeferred.await() }.orEmpty()
        val overpassPharmacyStores =
            withTimeoutOrNull(35_000L) { overpassPharmacyDeferred.await() }.orEmpty()

        // Official sources come first so their full addresses & phone
        // numbers take precedence; OSM supplements every chain and is the
        // only pin source for 759阿信屋 / 佳宝 / 萬寧 / 屈臣氏 / 龍豐
        // (see locator notes above).
        deduplicateStores(
            wellcomeStores + mpStores + pnsStores +
                jhcStores + bestMartStores + dsStores +
                overpass759KaiboStores + overpassPharmacyStores + overpassStores
        )
    }

    private fun fetchFromWellcomeGroupApi(isMarketPlace: Boolean): List<SupermarketStore> {
        val initUrl = if (isMarketPlace) MARKETPLACE_INIT_URL else WELLCOME_INIT_URL
        val storesUrl = if (isMarketPlace) MARKETPLACE_STORES_URL else WELLCOME_STORES_URL
        val origin = if (isMarketPlace) "https://www.marketplacehk.com" else "https://www.wellcome.com.hk"
        val referer = "$origin/zh-hant/store_locator"
        val domainFlag = if (isMarketPlace) "marketplace" else "wellcome"

        return runCatching {
            val initBody = """{"param":{},"comm":{}}""".toRequestBody(JSON_MEDIA_TYPE)
            val initReq = Request.Builder()
                .url(initUrl)
                .post(initBody)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "application/json, text/plain, */*")
                .header("domain-flag", domainFlag)
                .header("Origin", origin)
                .header("Referer", "$origin/")
                .build()

            val initData = runCatching {
                httpClient.newCall(initReq).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    val text = resp.body?.string().orEmpty()
                    wellcomeInitAdapter.fromJson(text)?.data
                }
            }.getOrNull()

            val venderId = initData?.venderId ?: 5
            val venderBrandId = initData?.venderBrandId ?: if (isMarketPlace) 5 else 6
            val dmTenantId = initData?.dmTenantId ?: if (isMarketPlace) 0 else 15

            val payload =
                """{"param":{"venderBrandId":$venderBrandId},"comm":{"venderId":$venderId,"venderBrandId":$venderBrandId,"dmTenantId":$dmTenantId}}"""
                    .toRequestBody(JSON_MEDIA_TYPE)

            val storeReq = Request.Builder()
                .url(storesUrl)
                .post(payload)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "application/json, text/plain, */*")
                .header("Accept-Language", "zh-HK,zh-Hant;q=0.9,en;q=0.8")
                .header("domain-flag", domainFlag)
                .header("Origin", origin)
                .header("Referer", referer)
                .build()

            httpClient.newCall(storeReq).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val body = resp.body?.string().orEmpty()
                parseWellcomeApiJson(body, isMarketPlace = isMarketPlace)
            }
        }.getOrDefault(emptyList())
    }


    private fun fetchFromJhcApi(): List<SupermarketStore> {
        return runCatching {
            val req = Request.Builder()
                .url(JHC_STORES_API_URL)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "application/json, text/plain, */*")
                .header("Referer", "https://www.jhceshop.com/hk_tc/stores")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                parseJhcApiJson(resp.body?.string().orEmpty())
            }
        }.getOrDefault(emptyList())
    }

    private fun fetchFromBestMartApi(): List<SupermarketStore> {
        return runCatching {
            val body = FormBody.Builder()
                .add("region_id", "all")
                .add("sale_address_category", "all")
                .add("frozen", "")
                .add("brand", "Best Mart 360")
                .add("search_sale_address", "")
                .build()
            val req = Request.Builder()
                .url(BESTMART_STORES_API_URL)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "application/json, text/javascript, */*; q=0.01")
                .header("X-Requested-With", "XMLHttpRequest")
                .header("Origin", "https://www.bestmart360.com")
                .header("Referer", "https://www.bestmart360.com/storenetwork")
                .post(body)
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                parseBestMartApiJson(resp.body?.string().orEmpty())
            }
        }.getOrDefault(emptyList())
    }

    private fun fetchFromDsGroceries(): List<SupermarketStore> {
        return runCatching {
            val req = Request.Builder()
                .url(DS_LOCATION_URL)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml")
                .header("Accept-Language", "zh-HK,zh-Hant;q=0.9,en;q=0.8")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                parseDsGroceriesHtml(resp.body?.string().orEmpty())
            }
        }.getOrDefault(emptyList())
    }

    private fun fetchFromOverpass(query: String): List<SupermarketStore> {
        for (endpoint in OVERPASS_ENDPOINTS) {
            val result = runCatching {
                val body = FormBody.Builder()
                    .add("data", query.trimIndent())
                    .build()
                val req = Request.Builder()
                    .url(endpoint)
                    .header("User-Agent", OSM_USER_AGENT)
                    .header("Accept", "application/json")
                    .post(body)
                    .build()
                overpassClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList()
                    val text = resp.body?.string().orEmpty()
                    parseOverpassStoresJson(text)
                }
            }.getOrDefault(emptyList())
            if (result.isNotEmpty()) return result
        }
        return emptyList()
    }

    private fun fetchFromPnsApi(): List<SupermarketStore> {
        return runCatching {
            val req = Request.Builder()
                .url(PNS_STORES_API_URL)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "application/json, text/plain, */*")
                .header("Accept-Language", "zh-HK,zh-Hant;q=0.9,en;q=0.8")
                .header("Origin", "https://www.pns.hk")
                .header("Referer", "https://www.pns.hk/")
                .get()
                .build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val text = resp.body?.string().orEmpty()
                parsePnsStoresJson(text)
            }
        }.getOrDefault(emptyList())
    }

    @SuppressLint("SetJavaScriptEnabled")
    private suspend fun fetchFromPnsWebView(): List<SupermarketStore> {
        if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) {
            return emptyList()
        }
        val jsonText = withTimeoutOrNull(11_000L) {
            withContext(Dispatchers.Main) {
                val deferred = CompletableDeferred<String?>()
                val webView = WebView(context.applicationContext)
                var pollJob: kotlinx.coroutines.Job? = null
                try {
                    webView.settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        loadsImagesAutomatically = false
                        blockNetworkImage = true
                        userAgentString = BROWSER_USER_AGENT
                    }

                    val probeScript = """
                        (function() {
                          try {
                            if (window.__pnsStoresJson) return window.__pnsStoresJson;
                            var ngEl = document.getElementById('ng-state');
                            if (ngEl && ngEl.textContent && ngEl.textContent.indexOf('"stores"') >= 0) {
                              var st = JSON.parse(ngEl.textContent);
                              var s = JSON.stringify(st);
                              if (s.indexOf('"geoPoint"') >= 0) return s;
                            }
                            if (!window.__pnsStoresFetching) {
                              window.__pnsStoresFetching = true;
                              fetch('$PNS_STORES_API_URL', { headers: { 'Accept': 'application/json' } })
                                .then(function(r){ return r.ok ? r.text() : ''; })
                                .then(function(t){ if (t && t.indexOf('"stores"') >= 0) window.__pnsStoresJson = t; })
                                .catch(function(){});
                            }
                          } catch (e) {}
                          return '';
                        })();
                    """.trimIndent()

                    var startedPolling = false
                    webView.webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val u = request?.url?.toString().orEmpty()
                            if (u.endsWith(".png") || u.endsWith(".jpg") || u.endsWith(".webp") || u.endsWith(".woff2")) {
                                return WebResourceResponse("text/plain", "utf-8", null)
                            }
                            return super.shouldInterceptRequest(view, request)
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (startedPolling || deferred.isCompleted) return
                            startedPolling = true
                            pollJob = launch {
                                repeat(14) {
                                    if (deferred.isCompleted) return@launch
                                    webView.evaluateJavascript(probeScript) { raw ->
                                        val clean = raw
                                            ?.trim()
                                            ?.removePrefix("\"")
                                            ?.removeSuffix("\"")
                                            ?.replace("\\\"", "\"")
                                            ?.replace("\\\\", "\\")
                                            .orEmpty()
                                        if (clean.contains("\"stores\"") && clean.length > 100) {
                                            deferred.complete(clean)
                                        }
                                    }
                                    delay(550L)
                                }
                                if (!deferred.isCompleted) deferred.complete(null)
                            }
                        }
                    }

                    webView.loadUrl(PNS_STORE_LOCATOR_URL)
                    deferred.await()
                } catch (_: Throwable) {
                    null
                } finally {
                    pollJob?.cancel()
                    runCatching {
                        webView.stopLoading()
                        webView.destroy()
                    }
                }
            }
        } ?: return emptyList()

        return parsePnsStoresJson(jsonText)
    }

    /**
     * Bundled OSM snapshots from assets, parsed once: 759/佳宝 (v54.30)
     * plus the pharmacy snapshot (v54.41). Both share the same JSON
     * shape, so one parser covers both files.
     */
    private fun loadBundledFallback(): List<SupermarketStore> {
        bundledFallbackCache?.let { return it }
        val parsed = listOf(FALLBACK_ASSET_NAME, PHARMACY_FALLBACK_ASSET_NAME)
            .flatMap { assetName ->
                runCatching {
                    context.assets.open(assetName).bufferedReader().use { it.readText() }
                }.getOrNull()?.let { parseBundledFallbackJson(it) }.orEmpty()
            }
        bundledFallbackCache = parsed
        return parsed
    }

    private fun cacheFile(): File = File(context.filesDir, CACHE_FILE_NAME)

    private fun readCacheIfFresh(ignoreExpiry: Boolean): List<SupermarketStore>? {
        val file = cacheFile()
        if (!file.exists()) return null
        if (!ignoreExpiry && (System.currentTimeMillis() - file.lastModified()) > CACHE_TTL_MS) {
            return null
        }
        return runCatching {
            listAdapter.fromJson(file.readText())
        }.getOrNull()
    }

    private fun writeCache(stores: List<SupermarketStore>) {
        runCatching {
            cacheFile().writeText(listAdapter.toJson(stores))
        }
    }
}
