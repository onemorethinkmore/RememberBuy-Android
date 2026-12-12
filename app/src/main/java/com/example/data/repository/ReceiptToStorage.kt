package com.example.data.repository

import com.example.util.CategoryCatalog
import java.util.Calendar

/**
 * v54.58 掃收據自動入存貨：由貨名關鍵字估分類，再按分類俾一個
 * 估計到期日。呢個只係估計，唔係貨品真實到期日——介面會寫明，
 * 用家可以喺存貨入面隨時改（現有到期日編輯器）。
 * 純邏輯，唔掂 Android，可單元測試。
 */
object ReceiptToStorageLogic {

    /** 分類 → 估計保存日數（由入存貨嗰日起計）。 */
    fun estimatedExpiryDays(category: String): Int = when (category.trim()) {
        CategoryCatalog.CATEGORY_SEAFOOD -> 2
        CategoryCatalog.CATEGORY_MEAT -> 3
        CategoryCatalog.CATEGORY_VEGETABLES -> 5
        CategoryCatalog.CATEGORY_FRUITS -> 7
        CategoryCatalog.CATEGORY_DRINKS -> 30
        CategoryCatalog.CATEGORY_FROZEN -> 60
        CategoryCatalog.CATEGORY_SNACKS -> 60
        CategoryCatalog.CATEGORY_PANTRY -> 90
        CategoryCatalog.CATEGORY_CONDIMENTS -> 180
        CategoryCatalog.CATEGORY_HOUSEHOLD -> 365
        else -> 14 // 唔知分類：俾個中間值，介面標明係估計
    }

    /** 估計到期日（本地午夜毫秒）：今日 + 估計日數。 */
    fun estimatedExpiryMillis(
        category: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, estimatedExpiryDays(category))
        }
        return cal.timeInMillis
    }

    private val KEYWORDS: List<Pair<String, List<String>>> = listOf(
        CategoryCatalog.CATEGORY_SEAFOOD to listOf(
            "魚", "蝦", "蟹", "貝", "蜆", "蠔", "魷魚", "墨魚", "帶子", "海鮮", "三文魚"
        ),
        CategoryCatalog.CATEGORY_MEAT to listOf(
            "豬", "牛", "雞", "羊", "鴨", "肉", "扒", "翼", "排骨", "火腿", "煙肉", "腸仔", "午餐肉"
        ),
        CategoryCatalog.CATEGORY_FROZEN to listOf(
            "急凍", "冷凍", "雪糕", "魚蛋", "牛丸", "餃子", "雲吞", "蟹柳"
        ),
        CategoryCatalog.CATEGORY_VEGETABLES to listOf(
            "菜", "瓜", "茄", "菇", "蔥", "蒜", "薑", "薯", "粟米", "蘿蔔", "豆角", "椒", "芹"
        ),
        CategoryCatalog.CATEGORY_FRUITS to listOf(
            "蘋果", "橙", "蕉", "梨", "提子", "西瓜", "芒果", "士多啤梨", "藍莓", "檸檬", "奇異果", "桃", "李"
        ),
        CategoryCatalog.CATEGORY_DRINKS to listOf(
            "奶", "豆漿", "豆奶", "汽水", "果汁", "茶", "咖啡", "啤酒", "水", "可樂", "維他"
        ),
        CategoryCatalog.CATEGORY_SNACKS to listOf(
            "薯片", "餅", "糖", "朱古力", "花生", "果仁", "蝦片", "紫菜"
        ),
        CategoryCatalog.CATEGORY_CONDIMENTS to listOf(
            "醬", "豉油", "生抽", "老抽", "醋", "鹽", "糖", "胡椒", "麻油", "蠔油", "味精", "沙茶"
        ),
        CategoryCatalog.CATEGORY_PANTRY to listOf(
            "米", "麵", "粉", "麥皮", "燕麥", "罐頭", "午餐", "意粉", "烏冬", "米粉", "麵包", "蛋"
        ),
        CategoryCatalog.CATEGORY_HOUSEHOLD to listOf(
            "紙巾", "廁紙", "洗頭水", "沐浴", "牙膏", "牙刷", "洗衣", "洗潔精", "垃圾袋", "漂白", "消毒", "濕紙巾"
        )
    )

    /**
     * 由貨名估分類；估唔到回傳「其他」。
     * 順序有講究：例如「魚蛋」先中冷凍唔係海鮮、「生抽」先中調味料唔係蔬菜，
     * 所以調味料／冷凍關鍵字排喺生鮮之前檢查嘅靠下面嘅優先次序表。
     */
    fun guessCategory(itemName: String): String {
        val name = itemName.trim()
        if (name.isBlank()) return CategoryCatalog.CATEGORY_OTHER
        // 先查容易俾生鮮關鍵字搶先嘅分類
        val priority = listOf(
            CategoryCatalog.CATEGORY_CONDIMENTS,
            CategoryCatalog.CATEGORY_FROZEN,
            CategoryCatalog.CATEGORY_HOUSEHOLD,
            CategoryCatalog.CATEGORY_SEAFOOD,
            CategoryCatalog.CATEGORY_MEAT,
            CategoryCatalog.CATEGORY_VEGETABLES,
            CategoryCatalog.CATEGORY_FRUITS,
            CategoryCatalog.CATEGORY_DRINKS,
            CategoryCatalog.CATEGORY_SNACKS,
            CategoryCatalog.CATEGORY_PANTRY
        )
        for (category in priority) {
            val words = KEYWORDS.firstOrNull { it.first == category }?.second.orEmpty()
            if (words.any { name.contains(it) }) return category
        }
        return CategoryCatalog.CATEGORY_OTHER
    }
}
