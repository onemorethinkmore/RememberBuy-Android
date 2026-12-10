package com.example.data.repository

import com.example.data.model.SupermarketChain
import com.example.data.model.SupermarketStore
import com.example.data.model.distanceMetersBetween
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SupermarketStoreRepositoryTest {

    @Test
    fun parseOverpassStoresJson_parsesBothChainsAndExtractsDetails() {
        val sampleJson = """
            {
              "elements": [
                {
                  "type": "node",
                  "id": 1001,
                  "lat": 22.3193,
                  "lon": 114.1694,
                  "tags": {
                    "shop": "supermarket",
                    "name": "百佳超級市場 PARKnSHOP",
                    "name:zh-Hant": "百佳超級市場",
                    "name:en": "PARKnSHOP",
                    "branch": "朗豪坊",
                    "addr:district": "油尖旺區",
                    "addr:street": "亞皆老街",
                    "addr:housenumber": "8",
                    "addr:floor": "B2",
                    "opening_hours": "08:00-22:30",
                    "phone": "+852 2606 8658"
                  }
                },
                {
                  "type": "way",
                  "id": 2002,
                  "center": { "lat": 22.3822, "lon": 114.1880 },
                  "tags": {
                    "shop": "supermarket",
                    "name": "惠康 Wellcome",
                    "name:zh": "惠康超級市場",
                    "name:en": "Wellcome",
                    "addr:full": "新界沙田好運中心3樓",
                    "opening_hours": "07:30-23:00"
                  }
                },
                {
                  "type": "node",
                  "id": 3003,
                  "lat": 22.2819,
                  "lon": 114.1588,
                  "tags": {
                    "shop": "supermarket",
                    "name": "Market Place by Jasons"
                  }
                },
                {
                  "type": "node",
                  "id": 9999,
                  "lat": 31.2304,
                  "lon": 121.4737,
                  "tags": {
                    "shop": "supermarket",
                    "name": "PARKnSHOP Shanghai"
                  }
                }
              ]
            }
        """.trimIndent()

        val stores = SupermarketStoreRepository.parseOverpassStoresJson(sampleJson)
        assertEquals(3, stores.size)

        val pns = stores[0]
        assertEquals(SupermarketChain.PARKNSHOP, pns.chain)
        assertEquals("百佳超級市場 (朗豪坊)", pns.nameZh)
        assertEquals("油尖旺區", pns.district)
        assertTrue(pns.address.contains("亞皆老街"))
        assertTrue(pns.hasDetailedAddress)
        assertEquals("08:00-22:30", pns.openingHours)
        assertEquals("+852 2606 8658", pns.phone)

        val wellcome = stores[1]
        assertEquals(SupermarketChain.WELLCOME, wellcome.chain)
        assertEquals("新界沙田好運中心3樓", wellcome.address)

        val mp = stores[2]
        assertEquals(SupermarketChain.WELLCOME, mp.chain)
        assertEquals("", mp.address)
        assertTrue(!mp.hasDetailedAddress)
    }

    @Test
    fun parseOverpassStoresJson_parsesFiveMapChainsAndExcludesFalsePositives() {
        // v54.27: 優品360 / 759阿信屋 / 真好城 / 大生 / 佳宝 from OSM;
        // 佳寶美容治療中心 and 大生肉食公司 must not classify as stores.
        fun el(id: Long, name: String, shop: String = "supermarket") =
            """{"type":"node","id":$id,"lat":22.32,"lon":114.17,"tags":{"shop":"$shop","name":"$name"}}"""
        val json = """{"elements":[
            ${el(1, "優品360 Best Mart 360", "convenience")},
            ${el(2, "759阿信屋 759 Store", "convenience")},
            ${el(3, "JHC 真好城", "houseware")},
            ${el(4, "大生生活超市 DS Groceries")},
            ${el(5, "佳宝食品超級市場 Kai Bo Food Supermarket")},
            ${el(6, "佳寶美容治療中心 K B Beauty Centre", "beauty")},
            ${el(7, "大生肉食公司", "butcher")}
        ]}"""
        val stores = SupermarketStoreRepository.parseOverpassStoresJson(json)
        assertEquals(5, stores.size)
        assertEquals(
            listOf(
                SupermarketChain.BESTMART360,
                SupermarketChain.STORE759,
                SupermarketChain.JHC,
                SupermarketChain.DS_GROCERIES,
                SupermarketChain.KAIBO
            ),
            stores.map { it.chain }
        )
        assertTrue(stores.all { it.brandLabel.isNotBlank() && it.nameZh.isNotBlank() })
    }

    @Test
    fun parseJhcApiJson_filtersTypeAndMacau() {
        val json = """{"Data":{"shopLists":[
            {"shop":"A2","shopname":"健威坊","shopname_e":"Fit Fort","shopaddress":"北角英皇道560號",
             "opening_hours1":"09:00 - 22:00","shoptel":"21170686","district":"北角區",
             "coordinatex":"22.29136","coordinatey":"114.2034","shoptype":"日本城"},
            {"shop":"M1","shopname":"澳門店","shopaddress":"澳門","coordinatex":"22.19",
             "coordinatey":"113.54","shoptype":"日本城"},
            {"shop":"S1","shopname":"日記士多店","shopaddress":"香港","coordinatex":"22.32",
             "coordinatey":"114.17","shoptype":"日記士多"}
        ]}}"""
        val stores = SupermarketStoreRepository.parseJhcApiJson(json)
        assertEquals(1, stores.size)
        assertEquals(SupermarketChain.JHC, stores[0].chain)
        assertEquals("真好城 (健威坊)", stores[0].nameZh)
        assertEquals(22.29136, stores[0].latitude, 0.00001)
        assertEquals("jhc_api", stores[0].source)
    }

    @Test
    fun parseBestMartApiJson_parsesStringCoordsAndDropsMacau() {
        val json = """{"sale_address_lists":[
            {"title":"旺角店","content":"旺角道1號","telephone":"12345678",
             "business_hours":"08:00-23:00","lat":"22.3193","lng":"114.1694"},
            {"title":"澳門店","content":"澳門","lat":22.19,"lng":113.54}
        ]}"""
        val stores = SupermarketStoreRepository.parseBestMartApiJson(json)
        assertEquals(1, stores.size)
        assertEquals(SupermarketChain.BESTMART360, stores[0].chain)
        assertEquals("優品360 (旺角店)", stores[0].nameZh)
    }

    @Test
    fun parseDsGroceriesHtml_joinsCardsWithMarkers() {
        val markers = (1..45).joinToString(",") { i ->
            """{&quot;id&quot;:$i,&quot;latLang&quot;:{&quot;lat&quot;:&quot;22.32&quot;,&quot;lng&quot;:&quot;114.17&quot;}}"""
        }
        val cards = (1..45).joinToString("") { i ->
            """<div data-post-id="$i"><h2 class="elementor-heading-title">分店$i</h2>""" +
                """<h2 class="elementor-heading-title">旺角道${i}號</h2><p>09:00 - 21:30 3619 7401</p></div>"""
        }
        val html = """<div data-markers="[$markers]"></div>$cards"""
        val stores = SupermarketStoreRepository.parseDsGroceriesHtml(html)
        assertEquals(45, stores.size)
        assertEquals(SupermarketChain.DS_GROCERIES, stores[0].chain)
        assertEquals("旺角道1號", stores[0].address)
        assertEquals("3619 7401", stores[0].phone)
        // Shape change guard: too few markers -> empty, OSM fallback.
        assertTrue(SupermarketStoreRepository.parseDsGroceriesHtml("<html></html>").isEmpty())
    }

    @Test
    fun parseWellcomeApiJson_extractsFullAddressPhoneAndSubDistrict() {
        val json = """
            {
              "code": "0000",
              "data": [
                {
                  "storeId": 4042,
                  "storeName": "新豐3",
                  "storeAddress": "新界上水新豐路100號地下",
                  "district": "",
                  "openingHours": "08:30-22:00",
                  "tel": "2465 3083",
                  "latitude": 22.5044615,
                  "longitude": 114.1266018
                },
                {
                  "storeId": 536,
                  "storeName": "天澤",
                  "storeAddress": "新界天水圍天澤商場2樓204號舖",
                  "district": "",
                  "openingHours": "08:00-23:00",
                  "tel": "2486 3501",
                  "latitude": 22.4684086,
                  "longitude": 113.9987318
                }
              ]
            }
        """.trimIndent()

        val stores = SupermarketStoreRepository.parseWellcomeApiJson(json)
        assertEquals(2, stores.size)

        val sheungShui = stores[0]
        assertEquals("惠康超級市場 (新豐3)", sheungShui.nameZh)
        assertEquals("新界上水新豐路100號地下", sheungShui.address)
        assertEquals("2465 3083", sheungShui.phone)
        assertEquals("上水", sheungShui.subDistrict)
        assertTrue(sheungShui.hasDetailedAddress)

        val tinShuiWai = stores[1]
        assertEquals("天水圍", tinShuiWai.subDistrict)
        assertEquals("2486 3501", tinShuiWai.phone)
    }

    @Test
    fun filterStores_findsSheungShuiAndTinShuiWaiEvenWithoutTextTags() {
        val stores = listOf(
            // OSM store in Sheung Shui with NO address and NO sub-district text in name
            SupermarketStore(
                id = "osm_ss_pns",
                chain = SupermarketChain.PARKNSHOP,
                brandLabel = "百佳",
                nameZh = "百佳超級市場",
                nameEn = "PARKnSHOP",
                district = "北區",
                subDistrict = "",
                address = "",
                latitude = 22.5031,
                longitude = 114.1281
            ),
            // Official Wellcome in Tin Shui Wai
            SupermarketStore(
                id = "wel_tsw",
                chain = SupermarketChain.WELLCOME,
                brandLabel = "惠康",
                nameZh = "惠康超級市場 (天澤)",
                nameEn = "Wellcome",
                district = "元朗區",
                subDistrict = "天水圍",
                address = "新界天水圍天澤商場2樓204號舖",
                latitude = 22.4684,
                longitude = 113.9987,
                phone = "2486 3501"
            ),
            // Unrelated Causeway Bay store
            SupermarketStore(
                id = "wel_cwb",
                chain = SupermarketChain.WELLCOME,
                brandLabel = "惠康",
                nameZh = "惠康超級市場 (銅鑼灣)",
                nameEn = "Wellcome",
                district = "灣仔區",
                subDistrict = "銅鑼灣",
                address = "銅鑼灣記利佐治街25號",
                latitude = 22.2802,
                longitude = 114.1850
            )
        )

        val ssResult = SupermarketStoreRepository.filterStores(stores, null, "上水")
        assertNotNull(ssResult.matchedAnchor)
        assertEquals("上水", ssResult.matchedAnchor!!.nameZh)
        assertEquals(1, ssResult.stores.size)
        assertEquals("osm_ss_pns", ssResult.stores[0].id)

        val tswResult = SupermarketStoreRepository.filterStores(stores, null, "天水圍")
        assertNotNull(tswResult.matchedAnchor)
        assertEquals("天水圍", tswResult.matchedAnchor!!.nameZh)
        assertEquals(1, tswResult.stores.size)
        assertEquals("wel_tsw", tswResult.stores[0].id)

        val tswEnResult = SupermarketStoreRepository.filterStores(stores, null, "Tin Shui Wai")
        assertEquals(1, tswEnResult.stores.size)
        assertEquals("wel_tsw", tswEnResult.stores[0].id)
    }

    @Test
    fun deduplicateStores_mergesCrossSourceAndKeepsDistinctOfficialBranches() {
        val stores = listOf(
            SupermarketStore(
                id = "wel_496",
                chain = SupermarketChain.WELLCOME,
                brandLabel = "惠康 Wellcome",
                nameZh = "惠康超級市場 (新豐)",
                nameEn = "Wellcome",
                district = "北區",
                subDistrict = "上水",
                address = "新界上水新豐路130-132號地庫",
                latitude = 22.50370,
                longitude = 114.12653,
                phone = "2673 2127",
                source = "wellcome_api"
            ),
            SupermarketStore(
                id = "wel_4042",
                chain = SupermarketChain.WELLCOME,
                brandLabel = "惠康 Wellcome",
                nameZh = "惠康超級市場 (新豐3)",
                nameEn = "Wellcome",
                district = "北區",
                subDistrict = "上水",
                address = "新界上水新豐路100號地下",
                latitude = 22.50446,
                longitude = 114.12660,
                phone = "2465 3083",
                source = "wellcome_api"
            ),
            // Generic OSM pin ~40m away from wel_496 should merge into wel_496
            SupermarketStore(
                id = "osm_4427833813",
                chain = SupermarketChain.WELLCOME,
                brandLabel = "惠康",
                nameZh = "惠康超級市場",
                nameEn = "Wellcome",
                district = "北區",
                subDistrict = "上水",
                address = "",
                latitude = 22.50400,
                longitude = 114.12655,
                source = "osm"
            )
        )

        val deduped = SupermarketStoreRepository.deduplicateStores(stores)
        assertEquals(2, deduped.size)
        assertTrue(deduped.any { it.id == "wel_496" })
        assertTrue(deduped.any { it.id == "wel_4042" })
    }

    @Test
    fun deduplicateStores_mergesSameChainNearbyAndKeepsDifferentChains() {
        val stores = listOf(
            SupermarketStore(
                id = "osm_1",
                chain = SupermarketChain.PARKNSHOP,
                brandLabel = "百佳",
                nameZh = "PARKnSHOP",
                nameEn = "PARKnSHOP",
                district = "沙田區",
                address = "",
                latitude = 22.3820,
                longitude = 114.1880,
                source = "osm"
            ),
            SupermarketStore(
                id = "pns_1",
                chain = SupermarketChain.PARKNSHOP,
                brandLabel = "百佳 PARKnSHOP",
                nameZh = "百佳超級市場 (新城市廣場)",
                nameEn = "PARKnSHOP (New Town Plaza)",
                district = "沙田區",
                address = "沙田正街18號新城市廣場1期2樓",
                latitude = 22.3821,
                longitude = 114.1881,
                openingHours = "08:00 - 22:30",
                source = "pns"
            ),
            SupermarketStore(
                id = "osm_2",
                chain = SupermarketChain.WELLCOME,
                brandLabel = "惠康",
                nameZh = "惠康超級市場",
                nameEn = "Wellcome",
                district = "沙田區",
                address = "沙田好運中心3樓",
                latitude = 22.38215,
                longitude = 114.18815,
                source = "osm"
            )
        )

        val deduped = SupermarketStoreRepository.deduplicateStores(stores)
        assertEquals(2, deduped.size)
        val pns = deduped.first { it.chain == SupermarketChain.PARKNSHOP }
        assertEquals("沙田正街18號新城市廣場1期2樓", pns.address)
    }

    @Test
    fun findNearestByChain_picksClosestParknshopAndWellcome() {
        val userLat = 22.3193
        val userLon = 114.1694

        val stores = listOf(
            SupermarketStore(
                id = "pns_far",
                chain = SupermarketChain.PARKNSHOP,
                brandLabel = "百佳",
                nameZh = "百佳 (太古)",
                nameEn = "PARKnSHOP (Taikoo)",
                district = "東區",
                address = "太古城",
                latitude = 22.2860,
                longitude = 114.2170
            ),
            SupermarketStore(
                id = "pns_near",
                chain = SupermarketChain.PARKNSHOP,
                brandLabel = "百佳",
                nameZh = "百佳 (旺角)",
                nameEn = "PARKnSHOP (Mong Kok)",
                district = "油尖旺區",
                address = "旺角亞皆老街8號",
                latitude = 22.3185,
                longitude = 114.1690
            ),
            SupermarketStore(
                id = "wel_near",
                chain = SupermarketChain.WELLCOME,
                brandLabel = "惠康",
                nameZh = "惠康 (旺角)",
                nameEn = "Wellcome (Mong Kok)",
                district = "油尖旺區",
                address = "旺角彌敦道688號",
                latitude = 22.3202,
                longitude = 114.1688
            )
        )

        val rec = SupermarketStoreRepository.findNearestByChain(stores, userLat, userLon)
        assertNotNull(rec.nearestParknshop)
        assertNotNull(rec.nearestWellcome)
        assertEquals("pns_near", rec.nearestParknshop!!.first.id)
        assertEquals("wel_near", rec.nearestWellcome!!.first.id)
        assertTrue(distanceMetersBetween(userLat, userLon, 22.3185, 114.1690) < 200.0)
    }

    // v54.30: bundled 759/佳宝 snapshot + cache completeness
    private fun store(chain: SupermarketChain, id: String, lat: Double, lon: Double) =
        SupermarketStore(
            id = id, chain = chain, brandLabel = chain.name,
            nameZh = chain.name, nameEn = chain.name, district = "油尖旺區",
            address = "旺角", latitude = lat, longitude = lon, source = "osm"
        )

    @Test
    fun parseBundledFallbackJson_parses759AndKaiboOnly() {
        val json = """
            {"snapshotDate":"2026-12-09","stores":[
              {"id":"osm_node_1","chain":"STORE759","nameZh":"759阿信屋","nameEn":"759 Store",
               "address":"旺角彌敦道1號","latitude":22.32,"longitude":114.17,
               "openingHours":"","phone":""},
              {"id":"osm_node_2","chain":"KAIBO","nameZh":"佳宝食品超級市場","nameEn":"Kai Bo",
               "address":"","latitude":22.33,"longitude":114.16,"openingHours":"","phone":""},
              {"id":"x","chain":"WELLCOME","nameZh":"惠康","nameEn":"Wellcome",
               "address":"","latitude":22.32,"longitude":114.17,"openingHours":"","phone":""}
            ]}
        """.trimIndent()
        val parsed = SupermarketStoreRepository.parseBundledFallbackJson(json)
        assertEquals(2, parsed.size)
        assertEquals(
            setOf(SupermarketChain.STORE759, SupermarketChain.KAIBO),
            parsed.map { it.chain }.toSet()
        )
        assertTrue(parsed.all { it.source == "osm_snapshot" })
        assertTrue(parsed.all { it.district.isNotBlank() })
    }

    @Test
    fun mergeBundledFallback_topsUpMissingChainsAndDedups() {
        val live = listOf(store(SupermarketChain.PARKNSHOP, "pns1", 22.32, 114.17))
        val fallback = listOf(
            store(SupermarketChain.STORE759, "osm_node_1", 22.3201, 114.1701),
            store(SupermarketChain.KAIBO, "osm_node_2", 22.33, 114.16)
        )
        val merged = SupermarketStoreRepository.mergeBundledFallback(live, fallback)
        assertEquals(3, merged.size)
        assertEquals(1, merged.count { it.chain == SupermarketChain.STORE759 })
        assertEquals(1, merged.count { it.chain == SupermarketChain.KAIBO })

        // Live pin at the same spot as a snapshot pin: no duplicate branch.
        val live759 = listOf(store(SupermarketChain.STORE759, "live759", 22.3201, 114.1701))
        val deduped = SupermarketStoreRepository.mergeBundledFallback(live759, fallback)
        assertEquals(1, deduped.count { it.chain == SupermarketChain.STORE759 })
    }

    @Test
    fun mergeBundledFallback_skipsWhenLiveCountsHealthy() {
        val live = (1..12).map {
            store(SupermarketChain.STORE759, "s$it", 22.30 + it * 0.01, 114.10 + it * 0.01)
        } + (1..6).map {
            store(SupermarketChain.KAIBO, "k$it", 22.25 + it * 0.01, 114.05 + it * 0.01)
        }
        val fallback = listOf(store(SupermarketChain.STORE759, "snap", 22.32, 114.17))
        val merged = SupermarketStoreRepository.mergeBundledFallback(live, fallback)
        assertEquals(live.size, merged.size)
    }

    @Test
    fun isCompleteStoreSet_requiresAllTenChains() {
        val nine = SupermarketChain.values()
            .filter { it != SupermarketChain.LUNGFUNG }
            .mapIndexed { i, chain -> store(chain, "c$i", 22.30 + i * 0.01, 114.10) }
        assertEquals(
            setOf(SupermarketChain.LUNGFUNG),
            SupermarketStoreRepository.missingChains(nine)
        )
        assertTrue(!SupermarketStoreRepository.isCompleteStoreSet(nine))
        val ten = nine + store(SupermarketChain.LUNGFUNG, "lf", 22.40, 114.10)
        assertTrue(SupermarketStoreRepository.isCompleteStoreSet(ten))
        assertTrue(!SupermarketStoreRepository.isCompleteStoreSet(emptyList()))
    }

    // v54.41: bundled pharmacy snapshot (萬寧 / 屈臣氏 / 龍豐) parses like
    // the 759/佳宝 one; unknown chain values are still skipped.
    @Test
    fun parseBundledFallbackJson_parsesPharmacies() {
        val json = """
            {"snapshotDate":"2026-12-10","stores":[
              {"id":"osm_node_1","chain":"MANNINGS","nameZh":"萬寧","nameEn":"Mannings",
               "address":"旺角彌敦道1號","latitude":22.32,"longitude":114.17,
               "openingHours":"","phone":""},
              {"id":"osm_node_2","chain":"WATSONS","nameZh":"屈臣氏","nameEn":"Watsons",
               "address":"","latitude":22.33,"longitude":114.16,"openingHours":"","phone":""},
              {"id":"osm_node_3","chain":"LUNGFUNG","nameZh":"龍豐","nameEn":"Lung Fung",
               "address":"","latitude":22.31,"longitude":114.15,"openingHours":"","phone":""},
              {"id":"x","chain":"WELLCOME","nameZh":"惠康","nameEn":"Wellcome",
               "address":"","latitude":22.32,"longitude":114.17,"openingHours":"","phone":""}
            ]}
        """.trimIndent()
        val parsed = SupermarketStoreRepository.parseBundledFallbackJson(json)
        assertEquals(3, parsed.size)
        assertEquals(
            setOf(SupermarketChain.MANNINGS, SupermarketChain.WATSONS, SupermarketChain.LUNGFUNG),
            parsed.map { it.chain }.toSet()
        )
        assertTrue(parsed.all { it.source == "osm_snapshot" })
        assertTrue(parsed.all { it.district.isNotBlank() })
    }

    // v54.41: pharmacy top-up only kicks in below the per-chain live thresholds.
    @Test
    fun mergeBundledFallback_topsUpPharmaciesWhenLiveLow() {
        val live = listOf(store(SupermarketChain.PARKNSHOP, "pns1", 22.32, 114.17))
        val fallback = listOf(
            store(SupermarketChain.MANNINGS, "osm_m1", 22.3201, 114.1701),
            store(SupermarketChain.WATSONS, "osm_w1", 22.33, 114.16),
            store(SupermarketChain.LUNGFUNG, "osm_l1", 22.31, 114.15)
        )
        val merged = SupermarketStoreRepository.mergeBundledFallback(live, fallback)
        assertEquals(4, merged.size)
        assertEquals(1, merged.count { it.chain == SupermarketChain.MANNINGS })
        assertEquals(1, merged.count { it.chain == SupermarketChain.WATSONS })
        assertEquals(1, merged.count { it.chain == SupermarketChain.LUNGFUNG })
    }

    @Test
    fun mergeBundledFallback_skipsPharmacyTopUpWhenLiveHealthy() {
        // 25 live Mannings (>= MIN_LIVE_MANNINGS 20): snapshot must not add any.
        val live = (1..25).map {
            store(SupermarketChain.MANNINGS, "m$it", 22.30 + it * 0.005, 114.10 + it * 0.005)
        }
        val fallback = listOf(store(SupermarketChain.MANNINGS, "snap", 22.32, 114.17))
        val merged = SupermarketStoreRepository.mergeBundledFallback(live, fallback)
        assertEquals(live.size, merged.size)
    }
}
