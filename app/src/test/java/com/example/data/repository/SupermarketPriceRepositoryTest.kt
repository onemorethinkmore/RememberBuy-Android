package com.example.data.repository

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SupermarketPriceRepositoryTest {

    @Test
    fun `searchPrices returns results from both Wellcome and PARKnSHOP for items missing in OPW`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SupermarketPriceRepository(context)

        val result = repo.searchPrices("維他檸檬茶")
        assertTrue("Expected searchPrices to succeed, got: ${result.exceptionOrNull()}", result.isSuccess)
        val items = result.getOrThrow()
        assertTrue("Expected non-empty results for 維他檸檬茶", items.isNotEmpty())

        val hasWellcome = items.any { it.wellcome != null }
        val hasParknshop = items.any { it.parknshop != null }
        assertTrue("Expected Wellcome results", hasWellcome)
        assertTrue("Expected PARKnSHOP results", hasParknshop)

        val firstWithImage = items.firstOrNull { repo.fetchProductImage(it) != null }
        assertTrue("Expected at least one result with product image", firstWithImage != null)
    }

    @Test
    fun `searchPrices finds niche products from live Wellcome API even when absent from OPW`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SupermarketPriceRepository(context)

        val result = repo.searchPrices("津路烏龍茶")
        assertTrue("Expected searchPrices to succeed", result.isSuccess)
        val items = result.getOrThrow()
        assertTrue("Expected results for 津路烏龍茶", items.isNotEmpty())
        assertTrue("Expected live Wellcome results for 津路烏龍茶", items.any { it.wellcome != null })
    }

    @Test
    fun `parseParknShopProductsFromJson parses both OCC API and ng-state payloads`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SupermarketPriceRepository(context)

        val occJson = """
            {
              "products": [
                {
                  "code": "BP_194058",
                  "elabProductName": "烏龍茶",
                  "contentSizeUnit": "500ML",
                  "masterBrand": { "name": "津路" },
                  "price": { "value": 9.0 },
                  "elabPrice": { "value": 11.6 },
                  "elabMarkDownPrice": { "value": 9.0 },
                  "promotionFirstTag": "買2件$15.00",
                  "url": "/烏龍茶/p/BP_194058",
                  "images": [{ "url": "https://medias.pns.hk/publishing/PNSHK-194058-front-prodcat.jpg" }],
                  "categoryNameLevels": [{ "name": "即飲茶類" }]
                }
              ]
            }
        """.trimIndent()

        val occParsed = repo.parseParknShopProductsFromJson(occJson, "津路烏龍茶")
        assertEquals(1, occParsed.size)
        val item = occParsed.first()
        assertEquals("烏龍茶 500ML", item.productName)
        assertEquals("津路", item.brandName)
        assertEquals(9.0, item.parknshop?.currentPrice ?: 0.0, 0.01)
        assertEquals(7.5, item.parknshop?.promoPricePerUnit ?: 0.0, 0.01)
        assertEquals("https://www.pns.hk/zh-hk/烏龍茶/p/BP_194058", item.parknshop?.officialWebUrl)
        assertNotNull(repo.fetchProductImage(item))

        val ngStateJson = """
            {
              "cx-state": {
                "product": {
                  "search": {
                    "results": {
                      "products": [
                        {
                          "code": "BP_193709",
                          "elabProductName": "維他檸檬茶飲品250毫升 9包裝",
                          "masterBrand": { "name": "維他" },
                          "price": { "value": 27.0 },
                          "elabPrice": { "value": 36.0 },
                          "elabMarkDownPrice": { "value": 27.0 },
                          "url": "/維他檸檬茶飲品250毫升-9包裝/p/BP_193709",
                          "images": {
                            "PRIMARY": {
                              "thumbnail": { "url": "https://medias.pns.hk/publishing/193709-prodcat.png" }
                            }
                          }
                        }
                      ]
                    }
                  }
                }
              }
            }
        """.trimIndent()

        val ngParsed = repo.parseParknShopProductsFromJson(ngStateJson, "維他檸檬茶")
        assertEquals(1, ngParsed.size)
        assertEquals(27.0, ngParsed.first().parknshop?.currentPrice ?: 0.0, 0.01)
        assertNotNull(ngParsed.first().imageInfo)
        assertNotNull(repo.fetchProductImage(ngParsed.first()))
    }

    @Test
    fun `searchPrices pre-hydrates images across Wellcome and PARKnSHOP items`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SupermarketPriceRepository(context)

        val result = repo.searchPrices("可口可樂")
        assertTrue("Expected searchPrices to succeed, got: ${result.exceptionOrNull()}", result.isSuccess)
        val items = result.getOrThrow()
        assertTrue("Expected non-empty results for 可口可樂", items.isNotEmpty())
        assertTrue("Expected Wellcome results for 可口可樂", items.any { it.wellcome != null })
        assertTrue("Expected PARKnSHOP results for 可口可樂", items.any { it.parknshop != null })

        val checked = items.take(8)
        val withImages = checked.count { it.imageInfo != null || repo.fetchProductImage(it) != null }
        assertTrue("Expected majority of 可口可樂 items to resolve images, got $withImages/${checked.size}", withImages >= 6)
    }

    @Test
    fun `fetchProductImage falls back to live PARKnSHOP SSR when OPW photoRedirect fails`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SupermarketPriceRepository(context)

        val opwItemWithExpiredPnsLinks = com.example.data.model.ProductPriceResult(
            itemCode = "P000003990",
            productName = "粗粒花生醬 340克",
            brandName = "佳之選",
            categoryName = "果醬 / 塗醬",
            wellcome = null,
            parknshop = com.example.data.model.SupermarketComparison(
                supermarketName = "百佳 PARKnSHOP",
                supermarketCode = "PARKNSHOP",
                currentPrice = 24.9,
                formattedCurrentPrice = "HK$ 24.90",
                offerDescription = null,
                promoPricePerUnit = null,
                hasDiscount = false,
                officialWebUrl = "https://www.pns.hk/zh-hk/search?text=佳之選"
            ),
            lowestPrice = 24.9,
            bestSupermarket = "百佳有售"
        )

        val img = repo.fetchProductImage(opwItemWithExpiredPnsLinks)
        assertNotNull("Expected fallback image via www.pns.hk SSR for P000003990", img)
        assertTrue(img!!.imageUrl.startsWith("https://"))
    }

    @Test
    fun `normalizeImageUrl and isLikelyProductImageUrl handle CDN URLs and reject placeholders`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SupermarketPriceRepository(context)

        assertEquals(
            "https://img.rtacdn-os.com/20261119/merchandise/abc_480x480H",
            repo.normalizeImageUrl("http://img.rtacdn-os.com/20261119/merchandise/abc_480x480H", "https://www.wellcome.com.hk")
        )
        assertEquals(
            "https://medias.pns.hk/publishing/PNSHK-123.jpg",
            repo.normalizeImageUrl("//medias.pns.hk/publishing/PNSHK-123.jpg", "https://www.pns.hk")
        )
        assertEquals(null, repo.normalizeImageUrl("data:image/gif;base64,R0lGODlhAQABAIAA", "https://www.wellcome.com.hk"))

        assertTrue(repo.isLikelyProductImageUrl("https://img.rtacdn-os.com/20261119/merchandise/abc_480x480H"))
        assertTrue(repo.isLikelyProductImageUrl("https://medias.pns.hk/publishing/silicone-brush-prodcat.jpg"))
        assertTrue(!repo.isLikelyProductImageUrl("https://www.pns.hk/assets/logo.png"))
        assertTrue(!repo.isLikelyProductImageUrl("https://www.wellcome.com.hk/static/icon_cart.png"))
        assertTrue(!repo.isLikelyProductImageUrl("https://www.pns.hk/assets/badge.svg"))
    }
}
