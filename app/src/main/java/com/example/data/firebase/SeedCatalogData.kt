package com.example.data.firebase

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

object SeedCatalogData {

    suspend fun seedStorefrontIfEmpty(db: FirebaseFirestore): Result<Boolean> {
        return try {
            val existingProducts = db.collection("products").limit(1).get().await()
            if (!existingProducts.isEmpty) {
                val addedDemos = ensureDemoProductsPresent(db)
                return Result.success(addedDemos)
            }

            val batch = db.batch()

            val categories = listOf(
                "cat_women" to mapOf(
                    "name" to "Women",
                    "slug" to "women",
                    "imageKey" to "drawable:img_collection_women",
                    "sortOrder" to 1,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "cat_men" to mapOf(
                    "name" to "Men",
                    "slug" to "men",
                    "imageKey" to "drawable:img_collection_men",
                    "sortOrder" to 2,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "cat_accessories" to mapOf(
                    "name" to "Accessories",
                    "slug" to "accessories",
                    "imageKey" to "drawable:img_collection_accessories",
                    "sortOrder" to 3,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "cat_shoes" to mapOf(
                    "name" to "Shoes",
                    "slug" to "shoes",
                    "imageKey" to "drawable:img_hero_editorial",
                    "sortOrder" to 4,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "cat_kids" to mapOf(
                    "name" to "Kids",
                    "slug" to "kids",
                    "imageKey" to "drawable:img_collection_women",
                    "sortOrder" to 5,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            categories.forEach { (id, data) ->
                batch.set(db.collection("categories").document(id), data)
            }

            val products = listOf(
                "prod_charcoal_overcoat" to mapOf(
                    "title" to "Double-Breasted Wool Overcoat",
                    "brand" to "Yam Fashion",
                    "description" to "Architectural tailoring in brushed Italian virgin wool. Cut for a relaxed elongated silhouette with peak lapels, horn buttons, and full cupro lining.",
                    "categoryId" to "cat_women",
                    "categoryName" to "Women",
                    "originalPrice" to 320.0,
                    "discountedPrice" to 265.0,
                    "imageUrls" to listOf("drawable:img_hero_editorial", "drawable:img_collection_women"),
                    "sizes" to listOf("XS", "S", "M", "L", "XL"),
                    "colors" to listOf("Charcoal", "Obsidian", "Oatmeal"),
                    "stockCount" to 18,
                    "rating" to 4.9,
                    "reviewCount" to 24,
                    "salesCount" to 86,
                    "featured" to true,
                    "trending" to true,
                    "newArrival" to true,
                    "flashSale" to true,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "prod_ivory_linen_blazer" to mapOf(
                    "title" to "Structured Ivory Linen Blazer",
                    "brand" to "Atelier Verite",
                    "description" to "Crisp Belgian linen tailored with soft shoulder structure and tonal corozo buttons. Effortless day-to-evening drape.",
                    "categoryId" to "cat_women",
                    "categoryName" to "Women",
                    "originalPrice" to 195.0,
                    "discountedPrice" to 159.0,
                    "imageUrls" to listOf("drawable:img_collection_women", "drawable:img_hero_editorial"),
                    "sizes" to listOf("XS", "S", "M", "L"),
                    "colors" to listOf("Ivory", "Warm Sand", "Black"),
                    "stockCount" to 26,
                    "rating" to 4.8,
                    "reviewCount" to 19,
                    "salesCount" to 112,
                    "featured" to true,
                    "trending" to true,
                    "newArrival" to true,
                    "flashSale" to false,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "prod_merino_knit_polo" to mapOf(
                    "title" to "Fine Merino Knit Polo",
                    "brand" to "Yam Fashion",
                    "description" to "Ultra-fine 100% Australian merino wool polo with refined ribbed cuffs and mother-of-pearl collar closure.",
                    "categoryId" to "cat_men",
                    "categoryName" to "Men",
                    "originalPrice" to 135.0,
                    "discountedPrice" to 110.0,
                    "imageUrls" to listOf("drawable:img_collection_men", "drawable:img_hero_editorial"),
                    "sizes" to listOf("S", "M", "L", "XL"),
                    "colors" to listOf("Obsidian", "Espresso", "Stone"),
                    "stockCount" to 34,
                    "rating" to 4.7,
                    "reviewCount" to 31,
                    "salesCount" to 140,
                    "featured" to true,
                    "trending" to true,
                    "newArrival" to true,
                    "flashSale" to true,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "prod_sand_pleated_trouser" to mapOf(
                    "title" to "Tailored Sand Pleated Trousers",
                    "brand" to "Uniqlo Atelier",
                    "description" to "High-waisted double-pleat wool blend trousers engineered for fluid drape and all-day crease retention.",
                    "categoryId" to "cat_men",
                    "categoryName" to "Men",
                    "originalPrice" to 145.0,
                    "discountedPrice" to 145.0,
                    "imageUrls" to listOf("drawable:img_collection_men"),
                    "sizes" to listOf("S", "M", "L", "XL"),
                    "colors" to listOf("Sand", "Charcoal", "Obsidian"),
                    "stockCount" to 29,
                    "rating" to 4.6,
                    "reviewCount" to 15,
                    "salesCount" to 64,
                    "featured" to false,
                    "trending" to true,
                    "newArrival" to true,
                    "flashSale" to false,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "prod_calfskin_tote" to mapOf(
                    "title" to "Architectural Calfskin Tote",
                    "brand" to "Yam Fashion",
                    "description" to "Full-grain pebbled Italian calfskin tote with suede interior, brushed brass hardware, and detachable shoulder strap.",
                    "categoryId" to "cat_accessories",
                    "categoryName" to "Accessories",
                    "originalPrice" to 290.0,
                    "discountedPrice" to 235.0,
                    "imageUrls" to listOf("drawable:img_collection_accessories"),
                    "sizes" to listOf("One Size"),
                    "colors" to listOf("Obsidian", "Cognac", "Warm Taupe"),
                    "stockCount" to 12,
                    "rating" to 4.9,
                    "reviewCount" to 28,
                    "salesCount" to 95,
                    "featured" to true,
                    "trending" to true,
                    "newArrival" to false,
                    "flashSale" to true,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "prod_sculptural_cuff" to mapOf(
                    "title" to "Brushed Brass Sculptural Cuff",
                    "brand" to "Studio Kova",
                    "description" to "Hand-finished 18k matte gold-plated brass cuff designed with organic architectural curves.",
                    "categoryId" to "cat_accessories",
                    "categoryName" to "Accessories",
                    "originalPrice" to 95.0,
                    "discountedPrice" to 78.0,
                    "imageUrls" to listOf("drawable:img_collection_accessories"),
                    "sizes" to listOf("S/M", "M/L"),
                    "colors" to listOf("Champagne Gold", "Brushed Silver"),
                    "stockCount" to 22,
                    "rating" to 4.8,
                    "reviewCount" to 11,
                    "salesCount" to 52,
                    "featured" to false,
                    "trending" to false,
                    "newArrival" to true,
                    "flashSale" to false,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "prod_atelier_loafers" to mapOf(
                    "title" to "Box-Leather Penny Loafers",
                    "brand" to "Yam Fashion",
                    "description" to "Goodyear-welted Italian box leather loafers with stacked leather sole and cushioned calfskin footbed.",
                    "categoryId" to "cat_shoes",
                    "categoryName" to "Shoes",
                    "originalPrice" to 240.0,
                    "discountedPrice" to 198.0,
                    "imageUrls" to listOf("drawable:img_collection_men", "drawable:img_hero_editorial"),
                    "sizes" to listOf("39", "40", "41", "42", "43", "44"),
                    "colors" to listOf("Espresso", "Obsidian"),
                    "stockCount" to 16,
                    "rating" to 4.8,
                    "reviewCount" to 21,
                    "salesCount" to 73,
                    "featured" to true,
                    "trending" to false,
                    "newArrival" to true,
                    "flashSale" to true,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                "prod_kids_cashmere_set" to mapOf(
                    "title" to "Organic Cotton-Cashmere Knit",
                    "brand" to "Petit Atelier",
                    "description" to "Breathable organic cotton blended with brushed cashmere for effortless everyday comfort.",
                    "categoryId" to "cat_kids",
                    "categoryName" to "Kids",
                    "originalPrice" to 78.0,
                    "discountedPrice" to 62.0,
                    "imageUrls" to listOf("drawable:img_collection_women"),
                    "sizes" to listOf("4Y", "6Y", "8Y", "10Y"),
                    "colors" to listOf("Ivory", "Camel", "Slate"),
                    "stockCount" to 20,
                    "rating" to 4.7,
                    "reviewCount" to 9,
                    "salesCount" to 38,
                    "featured" to false,
                    "trending" to false,
                    "newArrival" to true,
                    "flashSale" to false,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ) + demoStreetwearProducts()
            products.forEach { (id, data) ->
                batch.set(db.collection("products").document(id), data)
            }

            batch.set(
                db.collection("banners").document("banner_autumn_edit"),
                mapOf(
                    "title" to "AUTUMN / WINTER ATELIER",
                    "subtitle" to "Architectural silhouettes in virgin wool, raw linen & Italian calfskin.",
                    "badgeText" to "NEW COLLECTION",
                    "imageUrl" to "drawable:img_hero_editorial",
                    "targetCategoryId" to "cat_women",
                    "sortOrder" to 1,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.set(
                db.collection("banners").document("banner_mens_minimal"),
                mapOf(
                    "title" to "MONOLITH MENSWEAR",
                    "subtitle" to "Fine merino knitwear and double-pleated tailoring.",
                    "badgeText" to "CURATED EDIT",
                    "imageUrl" to "drawable:img_collection_men",
                    "targetCategoryId" to "cat_men",
                    "sortOrder" to 2,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.set(
                db.collection("coupons").document("noir15"),
                mapOf(
                    "code" to "NOIR15",
                    "description" to "15% off orders above $100 (up to $60)",
                    "discountType" to "PERCENTAGE",
                    "discountValue" to 15.0,
                    "minOrderAmount" to 100.0,
                    "maxDiscountAmount" to 60.0,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.set(
                db.collection("coupons").document("atelier25"),
                mapOf(
                    "code" to "ATELIER25",
                    "description" to "$25 instant saving on orders over $180",
                    "discountType" to "FIXED",
                    "discountValue" to 25.0,
                    "minOrderAmount" to 180.0,
                    "maxDiscountAmount" to 25.0,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.set(
                db.collection("app_settings").document("storefront"),
                mapOf(
                    "storeName" to "Yam Fashion",
                    "deliveryFee" to 8.0,
                    "freeShippingThreshold" to 150.0,
                    "flashSaleTitle" to "48-Hour Atelier Flash Edit",
                    "flashSaleActive" to true,
                    "supportEmail" to "concierge@yamfashion.shop",
                    "supportPhone" to "+880 1700-000000",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seedStorefrontIfEmpty")
            Result.failure(e)
        }
    }

    private suspend fun ensureDemoProductsPresent(db: FirebaseFirestore): Boolean {
        val demos = demoStreetwearProducts()
        val batch = db.batch()
        var missingCount = 0
        for ((docId, payload) in demos) {
            val snap = db.collection("products").document(docId).get().await()
            if (!snap.exists()) {
                batch.set(db.collection("products").document(docId), payload)
                missingCount++
            }
        }
        if (missingCount > 0) {
            batch.commit().await()
            return true
        }
        return false
    }

    private fun demoStreetwearProducts(): List<Pair<String, Map<String, Any>>> = listOf(
        "prod_emerald_mountain_hoodie" to mapOf(
            "title" to "Alpine Ridge Graphic Hoodie",
            "brand" to "Yam Fashion",
            "description" to "Relaxed-fit pullover hoodie featuring bold alpine line-art back print. Crafted in a structured 71% cotton / 29% polyester French terry blend for crisp drape and warmth.",
            "categoryId" to "cat_men",
            "categoryName" to "Men",
            "originalPrice" to 88.0,
            "discountedPrice" to 72.0,
            "imageUrls" to listOf("drawable:img_demo_emerald_hoodie", "drawable:img_demo_fearless_hoodie"),
            "sizes" to listOf("S", "M", "L", "XL"),
            "colors" to listOf("Emerald", "Black", "Teal", "Rust Orange"),
            "stockCount" to 28,
            "rating" to 4.9,
            "reviewCount" to 34,
            "salesCount" to 124,
            "featured" to true,
            "trending" to true,
            "newArrival" to true,
            "flashSale" to true,
            "active" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "prod_fearless_hoodie" to mapOf(
            "title" to "Fearless Heavyweight Hoodie",
            "brand" to "Yam Fashion",
            "description" to "Limited-edition drop-shoulder hoodie in 100% heavyweight combed cotton fleece with minimalist chest typography and structured kangaroo pocket.",
            "categoryId" to "cat_men",
            "categoryName" to "Men",
            "originalPrice" to 95.0,
            "discountedPrice" to 79.0,
            "imageUrls" to listOf("drawable:img_demo_fearless_hoodie"),
            "sizes" to listOf("S", "M", "L", "XL"),
            "colors" to listOf("Black", "Charcoal"),
            "stockCount" to 14,
            "rating" to 4.9,
            "reviewCount" to 42,
            "salesCount" to 156,
            "featured" to true,
            "trending" to true,
            "newArrival" to true,
            "flashSale" to false,
            "active" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "prod_destiny_sweatshirt" to mapOf(
            "title" to "Destiny Kanji Crewneck Sweatshirt",
            "brand" to "Threads Wrld",
            "description" to "Heavyweight brushed-fleece crewneck sweatshirt in deep teal with minimalist Kanji chest graphic. Engineered with ribbed cuffs and relaxed streetwear silhouette.",
            "categoryId" to "cat_men",
            "categoryName" to "Men",
            "originalPrice" to 78.0,
            "discountedPrice" to 64.0,
            "imageUrls" to listOf("drawable:img_demo_destiny_sweatshirt"),
            "sizes" to listOf("XS", "S", "M", "L", "XL", "XXL"),
            "colors" to listOf("Teal", "Black", "Forest"),
            "stockCount" to 32,
            "rating" to 4.8,
            "reviewCount" to 27,
            "salesCount" to 108,
            "featured" to true,
            "trending" to true,
            "newArrival" to true,
            "flashSale" to true,
            "active" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ),
        "prod_burgundy_quarterzip" to mapOf(
            "title" to "Winter Quarter-Zip Fleece Pullover",
            "brand" to "Xen Xine",
            "description" to "Structured winter collar sweatshirt with brushed metal quarter-zip closure and warm double-knit fleece interior. Limited 80-piece seasonal release.",
            "categoryId" to "cat_men",
            "categoryName" to "Men",
            "originalPrice" to 92.0,
            "discountedPrice" to 76.0,
            "imageUrls" to listOf("drawable:img_demo_quarterzip_sweatshirt"),
            "sizes" to listOf("S", "M", "L", "XL"),
            "colors" to listOf("Burgundy", "Black", "Charcoal", "Grey", "Cream", "Forest", "Navy"),
            "stockCount" to 80,
            "rating" to 4.9,
            "reviewCount" to 39,
            "salesCount" to 132,
            "featured" to true,
            "trending" to true,
            "newArrival" to true,
            "flashSale" to true,
            "active" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    )
}
