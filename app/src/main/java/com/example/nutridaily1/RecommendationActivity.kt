package com.example.nutridaily1

import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class RecommendationActivity : AppCompatActivity() {

    private val caloriesGoal = 2000
    private val proteinGoal  = 70
    private val fiberGoal    = 25
    private val carbsGoal    = 260
    private val fatGoal      = 65

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_recommendation)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val sb = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(sb.left, sb.top, sb.right, sb.bottom); insets
        }

        findViewById<ImageButton>(R.id.backButton).setOnClickListener { finish() }

        // TODO: Replace with real DB call when NutriDatabase is implemented
        showRecommendations(calories = 0, protein = 0, fiber = 0, carbs = 0, fat = 0)
    }

    private fun showRecommendations(
        calories: Int, protein: Int, fiber: Int, carbs: Int, fat: Int
    ) {
        val container  = findViewById<LinearLayout>(R.id.recommendationsContainer)
        val emptyState = findViewById<LinearLayout>(R.id.emptyState)
        container.removeAllViews()

        val deficiencies = mutableListOf<DeficiencyItem>()

        if (protein  < proteinGoal  * 0.5) deficiencies.add(DeficiencyItem("Low Protein",             "${protein}g",  "${proteinGoal}g",  "high",   "Protein is essential for muscle repair and immunity.", "Eggs, Dal, Paneer, Chicken, Almonds, Milk", ""))
        if (fiber    < fiberGoal    * 0.5) deficiencies.add(DeficiencyItem("Low Fiber",               "${fiber}g",    "${fiberGoal}g",    "medium", "Fiber aids digestion and controls blood sugar.",       "Oats, Whole grains, Fruits, Vegetables, Lentils",  "White rice, Maida, Processed foods"))
        if (calories < caloriesGoal * 0.4) deficiencies.add(DeficiencyItem("Low Calorie Intake",      "${calories} kcal", "${caloriesGoal} kcal", "medium", "You haven't eaten enough today.",            "Rice, Chapati, Banana, Nuts, Milk", ""))
        if (calories > caloriesGoal * 1.1) deficiencies.add(DeficiencyItem("High Calorie Intake",     "${calories} kcal", "${caloriesGoal} kcal", "high",   "You have exceeded your daily calorie goal.",  "Water, Green salad, Cucumber, Fruits", "Fried foods, Sweets, Soft drinks"))
        if (fat      > fatGoal      * 1.2) deficiencies.add(DeficiencyItem("High Fat Intake",         "${fat}g",      "${fatGoal}g",      "high",   "High fat intake increases risk of heart disease.",    "Steamed vegetables, Fruits, Dal, Curd", "Fried food, Butter, Ghee in excess, Chips"))
        if (carbs    > carbsGoal    * 1.2) deficiencies.add(DeficiencyItem("High Carbohydrate Intake","${carbs}g",    "${carbsGoal}g",    "medium", "High carbs can spike blood sugar levels.",             "Protein-rich foods, Salads, Vegetables", "White rice in excess, Bread, Sugar, Sweets"))

        if (deficiencies.isEmpty()) {
            emptyState.visibility = View.VISIBLE
            container.visibility  = View.GONE
            findViewById<TextView>(R.id.statusText).text =
                if (calories == 0) "No food logged today.\nScan food to get recommendations!"
                else "Great job! Your nutrition\nlooks balanced today 🎉"
        } else {
            emptyState.visibility = View.GONE
            container.visibility  = View.VISIBLE
            deficiencies.forEach { addDeficiencyCard(container, it) }
        }
    }

    private fun addDeficiencyCard(container: LinearLayout, item: DeficiencyItem) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 40, 48, 40)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, 0, 32) }
            setBackgroundResource(when (item.severity) {
                "high"   -> R.drawable.bg_verdict_avoid
                "medium" -> R.drawable.bg_verdict_moderate
                else     -> R.drawable.bg_verdict_good
            })
        }

        card.addView(TextView(this).apply { text = item.nutrient;  textSize = 16f; typeface = android.graphics.Typeface.DEFAULT_BOLD; setTextColor(android.graphics.Color.parseColor("#E8F5E9")); setPadding(0,0,0,8) })
        card.addView(TextView(this).apply { text = "${item.current} / ${item.target}"; textSize = 13f; setTextColor(android.graphics.Color.parseColor(if (item.severity == "high") "#EF9A9A" else "#FFCC80")); setPadding(0,0,0,12) })
        card.addView(TextView(this).apply { text = item.message;   textSize = 13f; setTextColor(android.graphics.Color.parseColor("#C8E6C9")); setPadding(0,0,0,16) })
        card.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 1).apply { setMargins(0,0,0,16) }; setBackgroundColor(android.graphics.Color.parseColor("#1E3321")) })

        if (item.foods.isNotEmpty()) {
            card.addView(TextView(this).apply { text = "✓ Eat:";    textSize = 12f; setTextColor(android.graphics.Color.parseColor("#4CAF50")); setPadding(0,0,0,4) })
            card.addView(TextView(this).apply { text = item.foods;  textSize = 13f; setTextColor(android.graphics.Color.parseColor("#A5D6A7")); setPadding(0,0,0,10) })
        }
        if (item.avoidFoods.isNotEmpty()) {
            card.addView(TextView(this).apply { text = "⚠ Avoid:";       textSize = 12f; setTextColor(android.graphics.Color.parseColor("#FFA726")); setPadding(0,0,0,4) })
            card.addView(TextView(this).apply { text = item.avoidFoods;  textSize = 13f; setTextColor(android.graphics.Color.parseColor("#FFCC80")) })
        }

        container.addView(card)
    }

    data class DeficiencyItem(
        val nutrient: String, val current: String, val target: String,
        val severity: String, val message: String, val foods: String, val avoidFoods: String
    )
}