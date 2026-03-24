package com.example.nutridaily1

import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class NutritionRepository(
    private val usdaApiKey:   String,
    private val geminiApiKey: String
) {

    // ══════════════════════════════════════════════
    //  PLATE ANALYZER
    // ══════════════════════════════════════════════

    fun analyzePlate(bitmap: Bitmap): List<DetectedFood> {
        val base64 = bitmapToBase64(bitmap)
        val body = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("inline_data", JSONObject().apply {
                                put("mime_type", "image/jpeg")
                                put("data", base64)
                            })
                        })
                        put(JSONObject().apply {
                            put("text", """
                                You are an expert nutritionist. Look at this meal plate image carefully.
                                Identify ALL separate food items visible on the plate.
                                Reply ONLY with this exact JSON, no markdown:
                                {
                                  "foods": [
                                    {
                                      "name": "Rice",
                                      "estimated_grams": 200,
                                      "calories_per_100g": 130,
                                      "protein_per_100g": 2.7,
                                      "carbs_per_100g": 28.0,
                                      "fat_per_100g": 0.3,
                                      "fiber_per_100g": 0.4,
                                      "weight_per_piece_g": 100
                                    }
                                  ],
                                  "meal_name": "South Indian Thali"
                                }
                                Rules:
                                - Identify minimum 1, maximum 8 food items
                                - estimated_grams = realistic portion visible on plate
                                - If not food: {"error": "No food detected"}
                            """.trimIndent())
                        })
                    })
                })
            })
        }

        val text = callGeminiSafe(body) ?: return emptyList()
        val json = JSONObject(cleanJson(text))
        if (json.has("error")) return emptyList()

        val foods  = json.optJSONArray("foods") ?: return emptyList()
        val result = mutableListOf<DetectedFood>()
        for (i in 0 until foods.length()) {
            val f = foods.getJSONObject(i)
            result.add(DetectedFood(
                nutrition = Nutrition(
                    foodName  = f.optString("name", "Unknown Food"),
                    calories  = f.optDouble("calories_per_100g", 0.0),
                    protein   = f.optDouble("protein_per_100g",  0.0),
                    carbs     = f.optDouble("carbs_per_100g",    0.0),
                    fat       = f.optDouble("fat_per_100g",      0.0),
                    fiber     = f.optDouble("fiber_per_100g",    0.0),
                    source    = "AI Detected",
                    perPieceG = f.optDouble("weight_per_piece_g", 100.0)
                ),
                estimatedGrams = f.optDouble("estimated_grams", 100.0),
                isSelected     = true
            ))
        }
        return result
    }

    // ══════════════════════════════════════════════
    //  IDENTIFY FOOD FROM IMAGE
    // ══════════════════════════════════════════════

    fun identifyFoodFromImage(bitmap: Bitmap): String {
        val base64 = bitmapToBase64(bitmap)
        val body = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("inline_data", JSONObject().apply {
                                put("mime_type", "image/jpeg")
                                put("data", base64)
                            })
                        })
                        put(JSONObject().apply {
                            put("text", "Look at this food image. Reply with ONLY the food name. Example: Idli. If not food reply: Unknown")
                        })
                    })
                })
            })
        }
        return callGeminiSafe(body)?.trim() ?: "Unknown"
    }

    // ══════════════════════════════════════════════
    //  MAIN NUTRITION LOOKUP: USDA → OFF → Gemini
    // ══════════════════════════════════════════════

    fun getNutrition(foodName: String): Result<Nutrition> {
        return try {
            if (!isCompositeFood(foodName)) {
                try {
                    Log.d("NutriDebug", "Trying USDA: $foodName")
                    val usda = searchUSDA(foodName)
                    if (usda != null) {
                        Log.d("NutriDebug", "USDA success: ${usda.foodName}")
                        return Result.success(usda)
                    }
                } catch (e: Exception) {
                    Log.e("NutriDebug", "USDA error: ${e.message}")
                }

                try {
                    Log.d("NutriDebug", "Trying OpenFoodFacts: $foodName")
                    val off = searchOpenFoodFacts(foodName)
                    if (off != null) {
                        Log.d("NutriDebug", "OpenFoodFacts success: ${off.foodName}")
                        return Result.success(off)
                    }
                } catch (e: Exception) {
                    Log.e("NutriDebug", "OpenFoodFacts error: ${e.message}")
                }
            }

            Log.d("NutriDebug", "Using Gemini for: $foodName")
            val gemini = getNutritionFromGemini(foodName)
            Log.d("NutriDebug", "Gemini result: ${gemini.foodName} — ${gemini.calories} kcal")
            Result.success(gemini)

        } catch (e: Exception) {
            Log.e("NutriDebug", "ALL SOURCES FAILED: ${e.message}")
            Result.failure(e)
        }
    }

    // ══════════════════════════════════════════════
    //  HEALTH VERDICT
    // ══════════════════════════════════════════════

    fun getHealthVerdict(foodName: String): HealthVerdict {
        return try {
            val body = JSONObject().apply {
                put("contents", JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", JSONArray().apply {
                            put(JSONObject().apply {
                                put("text", """
                                    Give a health verdict for: $foodName
                                    Reply ONLY with JSON, no markdown:
                                    {
                                      "verdict": "good",
                                      "verdict_title": "Healthy Choice!",
                                      "verdict_message": "One sentence explanation.",
                                      "good_for": "Weight loss, digestion",
                                      "avoid_if": "Diabetes, high BP"
                                    }
                                    verdict must be exactly: "good", "moderate", or "avoid"
                                """.trimIndent())
                            })
                        })
                    })
                })
            }
            val text = callGeminiSafe(body)
                ?: return HealthVerdict("moderate", "Analysis unavailable", "", "", "")
            val json = JSONObject(cleanJson(text))
            HealthVerdict(
                verdict = json.optString("verdict", "moderate"),
                title   = json.optString("verdict_title", ""),
                message = json.optString("verdict_message", ""),
                goodFor = json.optString("good_for", ""),
                avoidIf = json.optString("avoid_if", "")
            )
        } catch (e: Exception) {
            Log.e("NutriDebug", "Verdict error: ${e.message}")
            HealthVerdict("moderate", "Analysis unavailable", "", "", "")
        }
    }

    // ══════════════════════════════════════════════
    //  1️⃣ USDA
    // ══════════════════════════════════════════════

    private fun searchUSDA(food: String): Nutrition? {
        val encoded = URLEncoder.encode(food, "UTF-8")
        val url = URL("https://api.nal.usda.gov/fdc/v1/foods/search" +
                "?query=$encoded&pageSize=1&api_key=$usdaApiKey")
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.connectTimeout = 8000
        conn.readTimeout    = 8000

        if (conn.responseCode != 200) return null

        val json  = JSONObject(conn.inputStream.bufferedReader().readText())
        val foods = json.optJSONArray("foods") ?: return null
        if (foods.length() == 0) return null

        val item      = foods.getJSONObject(0)
        val name      = item.optString("description", food)
        val nutrients = item.optJSONArray("foodNutrients") ?: return null

        var cal = 0.0; var pro = 0.0; var carb = 0.0
        var fat = 0.0; var fib = 0.0

        for (i in 0 until nutrients.length()) {
            val n = nutrients.getJSONObject(i)
            when (n.optInt("nutrientId", 0)) {
                1008 -> cal  = n.optDouble("value", 0.0)
                1003 -> pro  = n.optDouble("value", 0.0)
                1005 -> carb = n.optDouble("value", 0.0)
                1004 -> fat  = n.optDouble("value", 0.0)
                1079 -> fib  = n.optDouble("value", 0.0)
            }
        }

        if (cal == 0.0 && pro == 0.0) return null
        return Nutrition(name, cal, pro, carb, fat, fib, source = "USDA ✓")
    }

    // ══════════════════════════════════════════════
    //  2️⃣ OPEN FOOD FACTS
    // ══════════════════════════════════════════════

    private fun searchOpenFoodFacts(food: String): Nutrition? {
        val encoded = URLEncoder.encode(food, "UTF-8")
        val url = URL("https://world.openfoodfacts.org/cgi/search.pl" +
                "?search_terms=$encoded&json=1&page_size=1" +
                "&fields=product_name,nutriments")
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "GET"
        conn.setRequestProperty("User-Agent", "NutriDaily/1.0")
        conn.connectTimeout = 8000
        conn.readTimeout    = 8000

        if (conn.responseCode != 200) return null

        val json     = JSONObject(conn.inputStream.bufferedReader().readText())
        val products = json.optJSONArray("products") ?: return null
        if (products.length() == 0) return null

        val product    = products.getJSONObject(0)
        val name       = product.optString("product_name", food)
        val nutriments = product.optJSONObject("nutriments") ?: return null

        val cal  = nutriments.optDouble("energy-kcal_100g", 0.0)
        val pro  = nutriments.optDouble("proteins_100g",    0.0)
        val carb = nutriments.optDouble("carbohydrates_100g", 0.0)
        val fat  = nutriments.optDouble("fat_100g",          0.0)
        val fib  = nutriments.optDouble("fiber_100g",        0.0)

        if (cal == 0.0 && pro == 0.0) return null
        return Nutrition(name.ifEmpty { food }, cal, pro, carb, fat, fib,
            source = "Open Food Facts ✓")
    }

    // ══════════════════════════════════════════════
    //  3️⃣ GEMINI FALLBACK — never crashes
    // ══════════════════════════════════════════════

    private fun getNutritionFromGemini(food: String): Nutrition {
        val body = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", """
                                You are a nutrition database. Give nutrition PER 100g for: $food
                                Reply ONLY with this JSON, no markdown, no extra text:
                                {
                                  "food_name": "$food",
                                  "calories_per_100g": 130,
                                  "protein_per_100g": 3.0,
                                  "carbs_per_100g": 25.0,
                                  "fat_per_100g": 2.0,
                                  "fiber_per_100g": 1.0,
                                  "weight_per_piece_g": 40
                                }
                            """.trimIndent())
                        })
                    })
                })
            })
        }

        // ✅ If Gemini fails → return basic estimate instead of crashing
        val text = callGeminiSafe(body) ?: return Nutrition(
            foodName  = food,
            calories  = 150.0,
            protein   = 4.0,
            carbs     = 25.0,
            fat       = 3.0,
            fiber     = 2.0,
            source    = "Basic Estimate",
            perPieceG = 100.0
        )

        return try {
            val json = JSONObject(cleanJson(text))
            Nutrition(
                foodName  = json.optString("food_name", food),
                calories  = json.optDouble("calories_per_100g", 150.0),
                protein   = json.optDouble("protein_per_100g",  4.0),
                carbs     = json.optDouble("carbs_per_100g",    25.0),
                fat       = json.optDouble("fat_per_100g",      3.0),
                fiber     = json.optDouble("fiber_per_100g",    2.0),
                source    = "AI Estimate ~",
                perPieceG = json.optDouble("weight_per_piece_g", 100.0)
            )
        } catch (e: Exception) {
            Log.e("NutriDebug", "JSON parse error: ${e.message}, text was: $text")
            Nutrition(foodName = food, calories = 150.0, protein = 4.0,
                carbs = 25.0, fat = 3.0, fiber = 2.0, source = "Basic Estimate")
        }
    }

    // ══════════════════════════════════════════════
    //  COMPOSITE FOOD CHECK
    // ══════════════════════════════════════════════

    private fun isCompositeFood(name: String): Boolean {
        val lower = name.lowercase().trim()
        if (lower.contains(" ")) return true
        val indianDishes = listOf(
            "idli","dosa","biryani","chapati","roti","paratha","sambar",
            "rasam","upma","poha","uttapam","vada","halwa","kheer",
            "pongal","pulao","curry","sabzi","dal","paneer","payasam",
            "ladoo","barfi","korma","masala","chutney","raita","pakora",
            "bhaji","thali","maggi","noodles","rice","curd","lassi",
            "chai","coffee","juice","sandwich","burger","pizza"
        )
        return indianDishes.any { lower.contains(it) }
    }

    // ══════════════════════════════════════════════
    //  SAFE GEMINI HTTP HELPER
    // ══════════════════════════════════════════════

    private fun callGeminiSafe(body: JSONObject): String? {
        return try {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/" +
                    "models/gemini-1.5-flash:generateContent?key=$geminiApiKey")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json")
            conn.connectTimeout = 15000
            conn.readTimeout    = 15000
            conn.doOutput = true
            conn.outputStream.write(body.toString().toByteArray())

            val responseCode = conn.responseCode
            val raw = if (responseCode == 200) {
                conn.inputStream.bufferedReader().readText()
            } else {
                val errorBody = conn.errorStream?.bufferedReader()?.readText() ?: ""
                Log.e("NutriDebug", "Gemini HTTP $responseCode: $errorBody")
                when (responseCode) {
                    429 -> throw Exception("API quota exceeded. Try again later.")
                    400 -> throw Exception("Invalid API key or request.")
                    else -> return null
                }
            }

            Log.d("NutriDebug", "Gemini response: ${raw.take(300)}")

            val json       = JSONObject(raw)
            val candidates = json.optJSONArray("candidates")

            if (candidates == null || candidates.length() == 0) {
                val blockReason = json.optJSONObject("promptFeedback")
                    ?.optString("blockReason", "unknown")
                Log.w("NutriDebug", "No candidates. Block reason: $blockReason")
                return null
            }

            val candidate    = candidates.getJSONObject(0)
            val finishReason = candidate.optString("finishReason", "")

            if (finishReason == "SAFETY" || finishReason == "RECITATION") {
                Log.w("NutriDebug", "Blocked: $finishReason")
                return null
            }

            val content = candidate.optJSONObject("content") ?: return null
            val parts   = content.optJSONArray("parts")      ?: return null
            if (parts.length() == 0) return null

            parts.getJSONObject(0).optString("text", "").trim().ifEmpty { null }

        } catch (e: Exception) {
            Log.e("NutriDebug", "Gemini exception: ${e.message}")
            throw e
        }
    }

    // ══════════════════════════════════════════════
    //  HELPERS
    // ══════════════════════════════════════════════

    private fun cleanJson(text: String) = text
        .removePrefix("```json").removePrefix("```")
        .removeSuffix("```").trim()

    private fun bitmapToBase64(bitmap: Bitmap): String {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 80, stream)
        return Base64.encodeToString(stream.toByteArray(), Base64.NO_WRAP)
    }
}

// ══════════════════════════════════════════════════
//  MODELS
// ══════════════════════════════════════════════════

data class DetectedFood(
    val nutrition:      Nutrition,
    var estimatedGrams: Double,
    var isSelected:     Boolean = true
) {
    val scaledNutrition get() = nutrition.scale(estimatedGrams)
}

data class HealthVerdict(
    val verdict: String,
    val title:   String,
    val message: String,
    val goodFor: String,
    val avoidIf: String
)