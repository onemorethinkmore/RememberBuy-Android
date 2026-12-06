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
}
