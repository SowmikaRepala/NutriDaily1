package com.example.nutridaily1

// TODO: Database implementation left for teammate
// This file is intentionally stubbed out

data class FoodEntry(
    val id:        Int    = 0,
    val date:      String = "",
    val foodName:  String = "",
    val calories:  Int    = 0,
    val protein:   Int    = 0,
    val carbs:     Int    = 0,
    val fat:       Int    = 0,
    val fiber:     Int    = 0,
    val timestamp: Long   = System.currentTimeMillis()
)

data class DailyTotals(
    val calories: Int = 0,
    val protein:  Int = 0,
    val carbs:    Int = 0,
    val fat:      Int = 0,
    val fiber:    Int = 0
)