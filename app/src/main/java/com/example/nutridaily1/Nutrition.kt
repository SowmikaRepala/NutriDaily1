package com.example.nutridaily1

data class Nutrition(
    val foodName:  String = "",
    val calories:  Double = 0.0,
    val protein:   Double = 0.0,
    val carbs:     Double = 0.0,
    val fat:       Double = 0.0,
    val fiber:     Double = 0.0,
    val source:    String = "",
    val perPieceG: Double = 100.0
) {
    fun scale(grams: Double): Nutrition {
        val m = grams / 100.0
        return copy(
            calories = calories * m,
            protein  = protein  * m,
            carbs    = carbs    * m,
            fat      = fat      * m,
            fiber    = fiber    * m
        )
    }
}