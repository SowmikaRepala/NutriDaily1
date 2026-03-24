package com.example.nutridaily1

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.*
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ScanFoodActivity : AppCompatActivity() {

    // ── API KEYS ────────────────────────────────────
    private val GEMINI_API_KEY = "AIzaSyCXQeInrUHOa1RS-TPh3BYyZ7mKk63BBbM"
    private val USDA_API_KEY   = "Ke0L7gl1Kh24eac2J4elnV8Amrr7OBQDO0qZbHzx"
    // ───────────────────────────────────────────────

    private val repo by lazy {
        NutritionRepository(usdaApiKey = USDA_API_KEY, geminiApiKey = GEMINI_API_KEY)
    }

    private var capturedBitmap: Bitmap? = null
    private lateinit var photoUri: Uri
    private var detectedFoods  = mutableListOf<DetectedFood>()
    private var baseNutrition: Nutrition? = null
    private var selectedUnit   = "g"

    private lateinit var tabPlate: TextView
    private lateinit var tabManual: TextView
    private lateinit var plateSection: LinearLayout
    private lateinit var manualSection: LinearLayout
    private lateinit var cameraPlaceholder: LinearLayout
    private lateinit var foodImageView: ImageView
    private lateinit var analyzeButton: Button
    private lateinit var takePhotoButton: Button
    private lateinit var galleryButton: TextView
    private lateinit var loadingView: LinearLayout
    private lateinit var loadingText: TextView
    private lateinit var plateResultCard: LinearLayout
    private lateinit var mealNameText: TextView
    private lateinit var detectedFoodsContainer: LinearLayout
    private lateinit var plateTotalCalories: TextView
    private lateinit var plateTotalProtein: TextView
    private lateinit var plateTotalCarbs: TextView
    private lateinit var plateTotalFat: TextView
    private lateinit var addAllButton: Button
    private lateinit var manualFoodInput: EditText
    private lateinit var manualAnalyzeButton: Button
    private lateinit var resultCard: LinearLayout
    private lateinit var verdictCard: LinearLayout
    private lateinit var foodNameText: TextView
    private lateinit var sourceLabel: TextView
    private lateinit var caloriesText: TextView
    private lateinit var proteinText: TextView
    private lateinit var carbsText: TextView
    private lateinit var fatText: TextView
    private lateinit var fiberText: TextView
    private lateinit var quantityInput: EditText
    private lateinit var per100gLabel: TextView
    private lateinit var unitG: TextView
    private lateinit var unitPcs: TextView
    private lateinit var unitMl: TextView
    private lateinit var addToIntakeButton: Button
    private lateinit var retryButton: Button
    private lateinit var verdictIcon: TextView
    private lateinit var verdictTitle: TextView
    private lateinit var verdictMessage: TextView
    private lateinit var goodForText: TextView
    private lateinit var avoidIfText: TextView

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) openCamera() else openGallery() }

    private val cameraLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success -> if (success) showCapturedImage(getBitmap(photoUri)) }

    private val galleryLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> uri?.let { showCapturedImage(getBitmap(it)) } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_scan_food)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val sb = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(sb.left, sb.top, sb.right, sb.bottom); insets
        }
        bindViews()
        setupClickListeners()
    }

    private fun bindViews() {
        tabPlate               = findViewById(R.id.tabPlate)
        tabManual              = findViewById(R.id.tabManual)
        plateSection           = findViewById(R.id.plateSection)
        manualSection          = findViewById(R.id.manualSection)
        cameraPlaceholder      = findViewById(R.id.cameraPlaceholder)
        foodImageView          = findViewById(R.id.foodImageView)
        analyzeButton          = findViewById(R.id.analyzeButton)
        takePhotoButton        = findViewById(R.id.takePhotoButton)
        galleryButton          = findViewById(R.id.galleryButton)
        loadingView            = findViewById(R.id.loadingView)
        loadingText            = findViewById(R.id.loadingText)
        plateResultCard        = findViewById(R.id.plateResultCard)
        mealNameText           = findViewById(R.id.mealNameText)
        detectedFoodsContainer = findViewById(R.id.detectedFoodsContainer)
        plateTotalCalories     = findViewById(R.id.plateTotalCalories)
        plateTotalProtein      = findViewById(R.id.plateTotalProtein)
        plateTotalCarbs        = findViewById(R.id.plateTotalCarbs)
        plateTotalFat          = findViewById(R.id.plateTotalFat)
        addAllButton           = findViewById(R.id.addAllButton)
        manualFoodInput        = findViewById(R.id.manualFoodInput)
        manualAnalyzeButton    = findViewById(R.id.manualAnalyzeButton)
        resultCard             = findViewById(R.id.resultCard)
        verdictCard            = findViewById(R.id.verdictCard)
        foodNameText           = findViewById(R.id.foodNameText)
        sourceLabel            = findViewById(R.id.sourceLabel)
        caloriesText           = findViewById(R.id.caloriesResult)
        proteinText            = findViewById(R.id.proteinResult)
        carbsText              = findViewById(R.id.carbsResult)
        fatText                = findViewById(R.id.fatResult)
        fiberText              = findViewById(R.id.fiberResult)
        quantityInput          = findViewById(R.id.quantityInput)
        per100gLabel           = findViewById(R.id.per100gLabel)
        unitG                  = findViewById(R.id.unitG)
        unitPcs                = findViewById(R.id.unitPcs)
        unitMl                 = findViewById(R.id.unitMl)
        addToIntakeButton      = findViewById(R.id.addToIntakeButton)
        retryButton            = findViewById(R.id.retryButton)
        verdictIcon            = findViewById(R.id.verdictIcon)
        verdictTitle           = findViewById(R.id.verdictTitle)
        verdictMessage         = findViewById(R.id.verdictMessage)
        goodForText            = findViewById(R.id.goodForText)
        avoidIfText            = findViewById(R.id.avoidIfText)
    }

    private fun setupClickListeners() {
        findViewById<ImageButton>(R.id.backButton).setOnClickListener { finish() }

        tabPlate.setOnClickListener  { showPlateTab();  resetAll() }
        tabManual.setOnClickListener { showManualTab(); resetAll() }

        takePhotoButton.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) openCamera()
            else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }

        galleryButton.setOnClickListener { openGallery() }

        analyzeButton.setOnClickListener {
            capturedBitmap?.let { bitmap ->
                CoroutineScope(Dispatchers.IO).launch {
                    withContext(Dispatchers.Main) {
                        showLoading(true, "AI is scanning your plate...")
                    }
                    try {
                        val foods = repo.analyzePlate(bitmap)
                        withContext(Dispatchers.Main) {
                            showLoading(false)
                            if (foods.isEmpty()) {
                                Toast.makeText(this@ScanFoodActivity,
                                    "No food detected. Try a clearer photo.",
                                    Toast.LENGTH_SHORT).show()
                            } else {
                                detectedFoods = foods.toMutableList()
                                displayPlateResults(foods)
                            }
                        }
                    } catch (e: Exception) {
                        withContext(Dispatchers.Main) {
                            showLoading(false)
                            Toast.makeText(this@ScanFoodActivity,
                                "Error: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                }
            } ?: Toast.makeText(this, "Please take a photo first", Toast.LENGTH_SHORT).show()
        }

        addAllButton.setOnClickListener {
            val selected = detectedFoods.filter { it.isSelected }
            if (selected.isEmpty()) {
                Toast.makeText(this, "Select at least one food", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            var totalCal = 0; var totalPro = 0
            var totalCarb = 0; var totalFat = 0; var totalFib = 0
            val names = mutableListOf<String>()
            selected.forEach { food ->
                val s = food.scaledNutrition
                totalCal  += s.calories.toInt()
                totalPro  += s.protein.toInt()
                totalCarb += s.carbs.toInt()
                totalFat  += s.fat.toInt()
                totalFib  += s.fiber.toInt()
                names.add(food.nutrition.foodName)
            }
            val intent = Intent()
            intent.putExtra("foodName", names.joinToString(", "))
            intent.putExtra("calories", totalCal)
            intent.putExtra("protein",  totalPro)
            intent.putExtra("carbs",    totalCarb)
            intent.putExtra("fat",      totalFat)
            intent.putExtra("fiber",    totalFib)
            setResult(RESULT_OK, intent)
            Toast.makeText(this,
                "${selected.size} foods added! $totalCal kcal total",
                Toast.LENGTH_SHORT).show()
            finish()
        }

        // ── Manual Search ──────────────────────────
        manualAnalyzeButton.setOnClickListener {
            val food = manualFoodInput.text.toString().trim()
            if (food.isEmpty()) {
                Toast.makeText(this, "Please enter a food name", Toast.LENGTH_SHORT).show()
            } else {
                hideKeyboard()
                showLoading(true, "Searching for $food...")
                CoroutineScope(Dispatchers.IO).launch {
                    fetchAndDisplay(food)
                }
            }
        }

        // ── Unit selector ──────────────────────────
        unitG.setOnClickListener   { selectUnit("g") }
        unitPcs.setOnClickListener { selectUnit("pcs") }
        unitMl.setOnClickListener  { selectUnit("ml") }

        quantityInput.addTextChangedListener(object : android.text.TextWatcher {
            override fun afterTextChanged(s: android.text.Editable?) { recalculate() }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        addToIntakeButton.setOnClickListener {
            val n = baseNutrition ?: return@setOnClickListener
            val qty = quantityInput.text.toString().toDoubleOrNull() ?: 100.0
            val scaled = n.scale(toGrams(qty))
            val intent = Intent()
            intent.putExtra("foodName", n.foodName)
            intent.putExtra("calories", scaled.calories.toInt())
            intent.putExtra("protein",  scaled.protein.toInt())
            intent.putExtra("carbs",    scaled.carbs.toInt())
            intent.putExtra("fat",      scaled.fat.toInt())
            intent.putExtra("fiber",    scaled.fiber.toInt())
            setResult(RESULT_OK, intent)
            Toast.makeText(this, "${n.foodName} added!", Toast.LENGTH_SHORT).show()
            finish()
        }

        retryButton.setOnClickListener { resetAll() }
    }

    // ══════════════════════════════════════════════
    //  FETCH AND DISPLAY
    // ══════════════════════════════════════════════

    private suspend fun fetchAndDisplay(foodName: String) {
        withContext(Dispatchers.Main) {
            showLoading(true, "Searching for $foodName...")
        }

        val result = repo.getNutrition(foodName)

        if (result.isFailure) {
            val error = result.exceptionOrNull()?.message ?: "Unknown error"
            Log.e("NutriDebug", "fetchAndDisplay failed: $error")
            withContext(Dispatchers.Main) {
                showLoading(false)
                Toast.makeText(this@ScanFoodActivity,
                    "Failed: $error", Toast.LENGTH_LONG).show()
            }
            return
        }

        val nutrition = result.getOrNull()!!

        withContext(Dispatchers.Main) {
            val msg = when {
                nutrition.source.contains("USDA")      -> "Found in USDA database ✓"
                nutrition.source.contains("Open Food") -> "Found in Open Food Facts ✓"
                else                                   -> "Using Gemini AI estimate..."
            }
            showLoading(true, msg)
        }

        val verdict = repo.getHealthVerdict(nutrition.foodName)

        withContext(Dispatchers.Main) {
            showLoading(false)
            baseNutrition = nutrition
            displayNutrition(nutrition)
            displayVerdict(verdict)
            selectUnit("g")
            quantityInput.setText("100")
        }
    }

    // ══════════════════════════════════════════════
    //  PLATE RESULTS
    // ══════════════════════════════════════════════

    private fun displayPlateResults(foods: List<DetectedFood>) {
        detectedFoodsContainer.removeAllViews()
        foods.forEachIndexed { index, food ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, 0, 0, 12)
            }
            val header = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
            }
            val checkbox = CheckBox(this).apply {
                isChecked = food.isSelected
                buttonTintList = android.content.res.ColorStateList.valueOf(
                    android.graphics.Color.parseColor("#4CAF50"))
                setOnCheckedChangeListener { _, checked ->
                    detectedFoods[index].isSelected = checked
                    updatePlateTotals()
                }
            }
            val nameView = TextView(this).apply {
                text = food.nutrition.foodName
                textSize = 14f
                setTextColor(android.graphics.Color.parseColor("#E8F5E9"))
                typeface = android.graphics.Typeface.DEFAULT_BOLD
                layoutParams = LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val calView = TextView(this).apply {
                text = "${food.scaledNutrition.calories.toInt()} kcal"
                textSize = 13f
                setTextColor(android.graphics.Color.parseColor("#4CAF50"))
            }
            header.addView(checkbox)
            header.addView(nameView)
            header.addView(calView)

            val qtyRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                setPadding(40, 4, 0, 0)
            }
            val qtyLabel = TextView(this).apply {
                text = "Qty: "
                textSize = 12f
                setTextColor(android.graphics.Color.parseColor("#7CB87F"))
            }
            val qtyInput = EditText(this).apply {
                setText(food.estimatedGrams.toInt().toString())
                textSize = 13f
                setTextColor(android.graphics.Color.parseColor("#E8F5E9"))
                inputType = android.text.InputType.TYPE_CLASS_NUMBER
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                layoutParams = LinearLayout.LayoutParams(120,
                    LinearLayout.LayoutParams.WRAP_CONTENT)
                addTextChangedListener(object : android.text.TextWatcher {
                    override fun afterTextChanged(s: android.text.Editable?) {
                        val grams = s.toString().toDoubleOrNull() ?: return
                        detectedFoods[index].estimatedGrams = grams
                        calView.text = "${detectedFoods[index].scaledNutrition.calories.toInt()} kcal"
                        updatePlateTotals()
                    }
                    override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                    override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
                })
            }
            val qtyUnit = TextView(this).apply {
                text = "g"
                textSize = 12f
                setTextColor(android.graphics.Color.parseColor("#7CB87F"))
            }
            qtyRow.addView(qtyLabel)
            qtyRow.addView(qtyInput)
            qtyRow.addView(qtyUnit)

            val divider = View(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, 1).apply { topMargin = 8 }
                setBackgroundColor(android.graphics.Color.parseColor("#1E3321"))
            }
            row.addView(header)
            row.addView(qtyRow)
            row.addView(divider)
            detectedFoodsContainer.addView(row)
        }
        updatePlateTotals()
        plateResultCard.visibility = View.VISIBLE
    }

    private fun updatePlateTotals() {
        val selected = detectedFoods.filter { it.isSelected }
        plateTotalCalories.text = "${selected.sumOf { it.scaledNutrition.calories }.toInt()} kcal"
        plateTotalProtein.text  = "${selected.sumOf { it.scaledNutrition.protein }.toInt()}g"
        plateTotalCarbs.text    = "${selected.sumOf { it.scaledNutrition.carbs }.toInt()}g"
        plateTotalFat.text      = "${selected.sumOf { it.scaledNutrition.fat }.toInt()}g"
    }

    // ══════════════════════════════════════════════
    //  DISPLAY HELPERS
    // ══════════════════════════════════════════════

    private fun displayNutrition(n: Nutrition) {
        foodNameText.text = n.foodName
        sourceLabel.text  = n.source
        sourceLabel.setTextColor(android.graphics.Color.parseColor(
            when {
                n.source.contains("USDA")      -> "#4CAF50"
                n.source.contains("Open Food") -> "#26A69A"
                else                           -> "#FFA726"
            }
        ))
        updateMacroViews(n)
        resultCard.visibility = View.VISIBLE
    }

    private fun updateMacroViews(n: Nutrition) {
        caloriesText.text = "${n.calories.toInt()} kcal"
        proteinText.text  = "${n.protein.toInt()}g"
        carbsText.text    = "${n.carbs.toInt()}g"
        fatText.text      = "${n.fat.toInt()}g"
        fiberText.text    = "${n.fiber.toInt()}g"
    }

    private fun displayVerdict(v: HealthVerdict) {
        when (v.verdict) {
            "good"  -> {
                verdictCard.setBackgroundResource(R.drawable.bg_verdict_good)
                verdictIcon.text = "✓"
                verdictIcon.setTextColor(android.graphics.Color.parseColor("#4CAF50"))
            }
            "avoid" -> {
                verdictCard.setBackgroundResource(R.drawable.bg_verdict_avoid)
                verdictIcon.text = "✗"
                verdictIcon.setTextColor(android.graphics.Color.parseColor("#EF5350"))
            }
            else -> {
                verdictCard.setBackgroundResource(R.drawable.bg_verdict_moderate)
                verdictIcon.text = "~"
                verdictIcon.setTextColor(android.graphics.Color.parseColor("#FFA726"))
            }
        }
        verdictTitle.text      = v.title
        verdictMessage.text    = v.message
        goodForText.text       = "Good for: ${v.goodFor}"
        avoidIfText.text       = "Avoid if: ${v.avoidIf}"
        verdictCard.visibility = View.VISIBLE
    }

    // ══════════════════════════════════════════════
    //  QUANTITY & UNIT
    // ══════════════════════════════════════════════

    private fun selectUnit(unit: String) {
        selectedUnit = unit
        val active   = android.graphics.Color.WHITE
        val inactive = android.graphics.Color.parseColor("#7CB87F")
        unitG.setTextColor(  if (unit == "g")   active else inactive)
        unitPcs.setTextColor(if (unit == "pcs") active else inactive)
        unitMl.setTextColor( if (unit == "ml")  active else inactive)
        unitG.setBackgroundResource(  if (unit == "g")   R.drawable.bg_button_gradient else 0)
        unitPcs.setBackgroundResource(if (unit == "pcs") R.drawable.bg_button_gradient else 0)
        unitMl.setBackgroundResource( if (unit == "ml")  R.drawable.bg_button_gradient else 0)
        val n = baseNutrition
        per100gLabel.text = when (unit) {
            "pcs" -> "Per piece (${n?.perPieceG?.toInt() ?: 100}g each) · ${n?.source ?: ""}"
            "ml"  -> "Per 100ml · ${n?.source ?: ""}"
            else  -> "Per 100g · ${n?.source ?: ""}"
        }
        quantityInput.hint = when (unit) {
            "pcs" -> "e.g. 2"
            "ml"  -> "e.g. 200"
            else  -> "e.g. 100"
        }
        recalculate()
    }

    private fun recalculate() {
        val n   = baseNutrition ?: return
        val qty = quantityInput.text.toString().toDoubleOrNull() ?: return
        if (qty <= 0) return
        updateMacroViews(n.scale(toGrams(qty)))
    }

    private fun toGrams(qty: Double) = when (selectedUnit) {
        "pcs" -> qty * (baseNutrition?.perPieceG ?: 100.0)
        else  -> qty
    }

    // ══════════════════════════════════════════════
    //  TAB SWITCHING
    // ══════════════════════════════════════════════

    private fun showPlateTab() {
        plateSection.visibility  = View.VISIBLE
        manualSection.visibility = View.GONE
        tabPlate.setBackgroundResource(R.drawable.bg_button_gradient)
        tabPlate.setTextColor(android.graphics.Color.WHITE)
        tabManual.background = null
        tabManual.setTextColor(android.graphics.Color.parseColor("#7CB87F"))
    }

    private fun showManualTab() {
        plateSection.visibility  = View.GONE
        manualSection.visibility = View.VISIBLE
        tabManual.setBackgroundResource(R.drawable.bg_button_gradient)
        tabManual.setTextColor(android.graphics.Color.WHITE)
        tabPlate.background = null
        tabPlate.setTextColor(android.graphics.Color.parseColor("#7CB87F"))
    }

    // ══════════════════════════════════════════════
    //  CAMERA
    // ══════════════════════════════════════════════

    private fun openCamera() {
        val file = File.createTempFile(
            "FOOD_${SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())}",
            ".jpg", getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        )
        photoUri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", file)
        cameraLauncher.launch(photoUri)
    }

    private fun openGallery() { galleryLauncher.launch("image/*") }

    private fun showCapturedImage(bitmap: Bitmap) {
        capturedBitmap               = bitmap
        foodImageView.setImageBitmap(bitmap)
        foodImageView.visibility     = View.VISIBLE
        cameraPlaceholder.visibility = View.GONE
        analyzeButton.visibility     = View.VISIBLE
        takePhotoButton.text         = getString(R.string.retake_photo)
        plateResultCard.visibility   = View.GONE
    }

    private fun getBitmap(uri: Uri): Bitmap {
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            android.graphics.ImageDecoder.decodeBitmap(
                android.graphics.ImageDecoder.createSource(contentResolver, uri))
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(contentResolver, uri)
        }
    }

    // ══════════════════════════════════════════════
    //  HELPERS
    // ══════════════════════════════════════════════

    private fun showLoading(show: Boolean, message: String = "Analyzing...") {
        loadingView.visibility        = if (show) View.VISIBLE else View.GONE
        loadingText.text              = message
        analyzeButton.isEnabled       = !show
        manualAnalyzeButton.isEnabled = !show
    }

    private fun resetAll() {
        capturedBitmap               = null
        detectedFoods.clear()
        baseNutrition                = null
        foodImageView.visibility     = View.GONE
        cameraPlaceholder.visibility = View.VISIBLE
        analyzeButton.visibility     = View.GONE
        plateResultCard.visibility   = View.GONE
        resultCard.visibility        = View.GONE
        verdictCard.visibility       = View.GONE
        takePhotoButton.text         = getString(R.string.take_photo)
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(currentFocus?.windowToken, 0)
    }
}