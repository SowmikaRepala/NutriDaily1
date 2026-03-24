package com.example.nutridaily1

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Calendar

class HomeActivity : AppCompatActivity() {

    private val caloriesGoal = 2000
    private val proteinGoal  = 70
    private val fiberGoal    = 25
    private val carbsGoal    = 260

    private lateinit var caloriesTodayView: TextView
    private lateinit var proteinTodayView: TextView
    private lateinit var fiberTodayView: TextView
    private lateinit var carbsTodayView: TextView
    private lateinit var caloriesProgressText: TextView
    private lateinit var proteinProgressText: TextView
    private lateinit var fiberProgressText: TextView
    private lateinit var caloriesBar: ProgressBar
    private lateinit var proteinBar: ProgressBar
    private lateinit var fiberBar: ProgressBar
    private lateinit var mealListContainer: LinearLayout
    private lateinit var emptyMealsState: LinearLayout

    // TODO: Wire up real scan result when ScanFoodActivity is ready
    private val scanFoodLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            Toast.makeText(this, "Food scanned! (DB not connected yet)", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_home)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val sb = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(sb.left, sb.top, sb.right, sb.bottom); insets
        }

        bindViews()
        setupGreeting()
        setupButtons()
        loadDummyData() // TODO: Replace with real DB call
    }

    override fun onResume() {
        super.onResume()
        loadDummyData() // TODO: Replace with real DB call
    }

    private fun bindViews() {
        caloriesTodayView    = findViewById(R.id.caloriesToday)
        proteinTodayView     = findViewById(R.id.proteinToday)
        fiberTodayView       = findViewById(R.id.fiberToday)
        carbsTodayView       = findViewById(R.id.carbsToday)
        caloriesProgressText = findViewById(R.id.caloriesProgress)
        proteinProgressText  = findViewById(R.id.proteinProgress)
        fiberProgressText    = findViewById(R.id.fiberProgress)
        caloriesBar          = findViewById(R.id.caloriesBar)
        proteinBar           = findViewById(R.id.proteinBar)
        fiberBar             = findViewById(R.id.fiberBar)
        mealListContainer    = findViewById(R.id.mealListContainer)
        emptyMealsState      = findViewById(R.id.emptyMealsState)
    }

    private fun setupGreeting() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val greeting = when {
            hour < 12 -> "Good morning,"
            hour < 17 -> "Good afternoon,"
            else      -> "Good evening,"
        }
        findViewById<TextView>(R.id.userName).text = "User"
    }

    private fun setupButtons() {
        findViewById<LinearLayout>(R.id.scanFoodButton).setOnClickListener {
            val intent = Intent(this, ScanFoodActivity::class.java)
            scanFoodLauncher.launch(intent)
        }

        findViewById<LinearLayout>(R.id.recommendationButton).setOnClickListener {
            startActivity(Intent(this, RecommendationActivity::class.java))
        }

        findViewById<TextView>(R.id.seeAllMeals).setOnClickListener {
            Toast.makeText(this, "Meal history coming soon!", Toast.LENGTH_SHORT).show()
        }
    }

    // TODO: Replace this with real DB call when NutriDatabase is implemented
    private fun loadDummyData() {
        updateNutritionUI(calories = 0, protein = 0, fiber = 0, carbs = 0)
        updateMealList(emptyList())
    }

    private fun updateNutritionUI(calories: Int, protein: Int, fiber: Int, carbs: Int) {
        caloriesTodayView.text = calories.toString()
        proteinTodayView.text  = "${protein}g"
        fiberTodayView.text    = "${fiber}g"
        carbsTodayView.text    = "${carbs}g"

        caloriesProgressText.text = "$calories / $caloriesGoal kcal"
        proteinProgressText.text  = "$protein / ${proteinGoal}g"
        fiberProgressText.text    = "$fiber / ${fiberGoal}g"

        caloriesBar.progress = calories.coerceAtMost(caloriesGoal)
        proteinBar.progress  = protein.coerceAtMost(proteinGoal)
        fiberBar.progress    = fiber.coerceAtMost(fiberGoal)
    }

    private fun updateMealList(entries: List<FoodEntry>) {
        mealListContainer.removeAllViews()

        if (entries.isEmpty()) {
            emptyMealsState.visibility   = View.VISIBLE
            mealListContainer.visibility = View.GONE
            return
        }

        emptyMealsState.visibility   = View.GONE
        mealListContainer.visibility = View.VISIBLE

        entries.forEach { entry ->
            val row = LayoutInflater.from(this)
                .inflate(R.layout.item_meal_row, mealListContainer, false)
            row.findViewById<TextView>(R.id.mealName).text     = entry.foodName
            row.findViewById<TextView>(R.id.mealCalories).text = "${entry.calories} kcal"
            mealListContainer.addView(row)
        }
    }
}