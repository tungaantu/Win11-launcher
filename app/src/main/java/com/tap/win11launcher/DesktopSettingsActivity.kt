package com.tap.win11launcher

import android.app.WallpaperManager
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat

class DesktopSettingsActivity : AppCompatActivity() {

    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let {
            try {
                contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: Exception) {}
            val prefs = getSharedPreferences("win11_prefs", MODE_PRIVATE)
            prefs.edit()
                .putString("wallpaper_choice", "custom")
                .putString("custom_wallpaper_uri", it.toString())
                .apply()
            updateWallpaperPreview(findViewById(R.id.wallpaperPreview))
            setupWallpaperGrid(findViewById(R.id.wallpaperPreview))
        }
    }

    private val startMenuColors = listOf(
        "#FF1C1C1C", "#FF2D2D2D", "#FF242424", "#FF0D1117",
        "#FF1A1A2E", "#FF0F2027", "#FF1B1B2F", "#FF0A0A0A"
    )

    private val accentColors = listOf(
        "#FF0078D4", "#FF0099BC", "#FF7A7574", "#FF767676",
        "#FF00B7C3", "#FF038387", "#FF00CC6A", "#FF107C10",
        "#FFFF8C00", "#FFE81123", "#FFC30052", "#FF881798"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_desktop_settings)

        val prefs = getSharedPreferences("win11_prefs", MODE_PRIVATE)

        // Back button
        findViewById<ImageView>(R.id.btnBack).setOnClickListener { finish() }

        // Wallpaper preview
        val wallpaperPreview = findViewById<ImageView>(R.id.wallpaperPreview)
        updateWallpaperPreview(wallpaperPreview)

        // Built-in wallpaper grid
        setupWallpaperGrid(wallpaperPreview)

        // System wallpaper button
        findViewById<TextView>(R.id.btnChangeWallpaper).setOnClickListener {
            prefs.edit().putString("wallpaper_choice", "system").apply()
            try {
                startActivity(Intent(Intent.ACTION_SET_WALLPAPER))
            } catch (_: Exception) {
                Toast.makeText(this, "Cannot open wallpaper picker", Toast.LENGTH_SHORT).show()
            }
            updateWallpaperPreview(wallpaperPreview)
        }

        // Browse from device button
        findViewById<TextView>(R.id.btnBrowseWallpaper).setOnClickListener {
            imagePickerLauncher.launch(arrayOf("image/*"))
        }

        // Accent colors
        val savedAccent = prefs.getString("accent_color", "#FF0078D4") ?: "#FF0078D4"
        setupColorGrid(savedAccent)

        // Icon size
        val iconSize = prefs.getInt("desktop_icon_size", 44)
        val iconSizeLabel = findViewById<TextView>(R.id.iconSizeLabel)
        val iconSizeSeekBar = findViewById<SeekBar>(R.id.iconSizeSeekBar)
        iconSizeLabel.text = "${iconSize}dp"
        iconSizeSeekBar.progress = iconSize - 24 // min 24dp
        iconSizeSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                val size = progress + 24
                iconSizeLabel.text = "${size}dp"
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {
                val size = (sb?.progress ?: 20) + 24
                prefs.edit().putInt("desktop_icon_size", size).apply()
            }
        })

        // Taskbar alignment
        val btnAlignment = findViewById<TextView>(R.id.btnTaskbarAlignment)
        val alignment = prefs.getString("taskbar_alignment", "Left") ?: "Left"
        btnAlignment.text = alignment
        btnAlignment.setOnClickListener {
            val options = arrayOf("Left", "Center")
            android.app.AlertDialog.Builder(this)
                .setTitle("Taskbar alignment")
                .setItems(options) { _, which ->
                    val chosen = options[which]
                    prefs.edit().putString("taskbar_alignment", chosen).apply()
                    btnAlignment.text = chosen
                }
                .show()
        }

        // Start menu columns
        val btnColumns = findViewById<TextView>(R.id.btnStartMenuColumns)
        val columns = prefs.getInt("start_menu_columns", 4)
        btnColumns.text = "$columns columns"
        btnColumns.setOnClickListener {
            val options = arrayOf("3 columns", "4 columns", "5 columns", "6 columns")
            android.app.AlertDialog.Builder(this)
                .setTitle("Start menu columns")
                .setItems(options) { _, which ->
                    val cols = which + 3
                    prefs.edit().putInt("start_menu_columns", cols).apply()
                    btnColumns.text = "$cols columns"
                }
                .show()
        }

        // Transparency level
        val transparencySeekBar = findViewById<SeekBar>(R.id.transparencySeekBar)
        val transparencyLabel = findViewById<TextView>(R.id.transparencyLabel)
        val currentAlpha = prefs.getInt("start_menu_alpha", 0xE8)
        transparencyLabel.text = "${currentAlpha * 100 / 255}%"
        transparencySeekBar.max = 255
        transparencySeekBar.progress = currentAlpha
        transparencySeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                transparencyLabel.text = "${progress * 100 / 255}%"
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {
                prefs.edit().putInt("start_menu_alpha", sb?.progress ?: 0xE8).apply()
            }
        })

        // Start menu background color
        val savedSmColor = prefs.getString("start_menu_color", "#FF242424") ?: "#FF242424"
        setupStartMenuColorGrid(savedSmColor)

        // Recommended toggle
        val switchRecommended = findViewById<SwitchCompat>(R.id.switchRecommended)
        switchRecommended.isChecked = prefs.getBoolean("show_recommended", true)
        switchRecommended.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("show_recommended", checked).apply()
        }

        // Widget toggles
        val switchWidgetClock = findViewById<SwitchCompat>(R.id.switchWidgetClock)
        val switchWidgetWeather = findViewById<SwitchCompat>(R.id.switchWidgetWeather)
        val switchWidgetSearch = findViewById<SwitchCompat>(R.id.switchWidgetSearch)

        switchWidgetClock.isChecked = prefs.getBoolean("widget_clock", true)
        switchWidgetWeather.isChecked = prefs.getBoolean("widget_weather", false)
        switchWidgetSearch.isChecked = prefs.getBoolean("widget_search", true)

        switchWidgetClock.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("widget_clock", checked).apply()
        }
        switchWidgetWeather.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("widget_weather", checked).apply()
        }
        switchWidgetSearch.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("widget_search", checked).apply()
        }

        // Gesture toggles
        val switchSwipeUp = findViewById<SwitchCompat>(R.id.switchSwipeUp)
        val switchDoubleTapSleep = findViewById<SwitchCompat>(R.id.switchDoubleTapSleep)

        switchSwipeUp.isChecked = prefs.getBoolean("gesture_swipe_up", true)
        switchDoubleTapSleep.isChecked = prefs.getBoolean("gesture_double_tap_sleep", false)

        switchSwipeUp.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("gesture_swipe_up", checked).apply()
        }
        switchDoubleTapSleep.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("gesture_double_tap_sleep", checked).apply()
        }

        // Reset
        findViewById<TextView>(R.id.btnResetDefaults).setOnClickListener {
            android.app.AlertDialog.Builder(this)
                .setTitle("Reset to defaults")
                .setMessage("This will reset all personalization settings to default values.")
                .setPositiveButton("Reset") { _, _ ->
                    prefs.edit()
                        .remove("accent_color")
                        .remove("desktop_icon_size")
                        .remove("taskbar_alignment")
                        .remove("start_menu_columns")
                        .remove("start_menu_alpha")
                        .remove("start_menu_color")
                        .remove("show_recommended")
                        .remove("wallpaper_choice")
                        .remove("custom_wallpaper_uri")
                        .remove("widget_clock")
                        .remove("widget_weather")
                        .remove("widget_search")
                        .remove("gesture_swipe_up")
                        .remove("gesture_double_tap_sleep")
                        .apply()
                    recreate()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun setupColorGrid(selectedColor: String) {
        val colorRow1 = findViewById<LinearLayout>(R.id.colorRow1)
        val colorRow2 = findViewById<LinearLayout>(R.id.colorRow2)
        val prefs = getSharedPreferences("win11_prefs", MODE_PRIVATE)
        val dp = resources.displayMetrics.density

        val half = accentColors.size / 2
        for ((index, hex) in accentColors.withIndex()) {
            val row = if (index < half) colorRow1 else colorRow2
            val size = (40 * dp).toInt()
            val margin = (6 * dp).toInt()

            val circle = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    marginStart = margin
                    marginEnd = margin
                }
                val bgDrawable = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor(hex))
                    if (hex.equals(selectedColor, ignoreCase = true)) {
                        setStroke((3 * dp).toInt(), Color.WHITE)
                    } else {
                        setStroke((1 * dp).toInt(), Color.parseColor("#33FFFFFF"))
                    }
                }
                background = bgDrawable
            }

            circle.setOnClickListener {
                prefs.edit().putString("accent_color", hex).apply()
                // Refresh the color grid to show new selection
                colorRow1.removeAllViews()
                colorRow2.removeAllViews()
                setupColorGrid(hex)
                Toast.makeText(this, "Accent color updated", Toast.LENGTH_SHORT).show()
            }

            row.addView(circle)
        }
    }

    private fun setupStartMenuColorGrid(selectedColor: String) {
        val smColorRow1 = findViewById<LinearLayout>(R.id.smColorRow1)
        val smColorRow2 = findViewById<LinearLayout>(R.id.smColorRow2)
        val prefs = getSharedPreferences("win11_prefs", MODE_PRIVATE)
        val dp = resources.displayMetrics.density

        smColorRow1.removeAllViews()
        smColorRow2.removeAllViews()

        val half = startMenuColors.size / 2
        for ((index, hex) in startMenuColors.withIndex()) {
            val row = if (index < half) smColorRow1 else smColorRow2
            val size = (36 * dp).toInt()
            val margin = (5 * dp).toInt()

            val circle = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    marginStart = margin
                    marginEnd = margin
                }
                val bgDrawable = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(Color.parseColor(hex))
                    if (hex.equals(selectedColor, ignoreCase = true)) {
                        setStroke((3 * dp).toInt(), Color.WHITE)
                    } else {
                        setStroke((1 * dp).toInt(), Color.parseColor("#33FFFFFF"))
                    }
                }
                background = bgDrawable
            }

            circle.setOnClickListener {
                prefs.edit().putString("start_menu_color", hex).apply()
                smColorRow1.removeAllViews()
                smColorRow2.removeAllViews()
                setupStartMenuColorGrid(hex)
                Toast.makeText(this, "Start menu color updated", Toast.LENGTH_SHORT).show()
            }

            row.addView(circle)
        }
    }

    private fun updateWallpaperPreview(preview: ImageView) {
        val prefs = getSharedPreferences("win11_prefs", MODE_PRIVATE)
        val choice = prefs.getString("wallpaper_choice", "win11_blue") ?: "win11_blue"

        if (choice == "custom") {
            val uriString = prefs.getString("custom_wallpaper_uri", null)
            if (uriString != null) {
                try {
                    val uri = Uri.parse(uriString)
                    contentResolver.openInputStream(uri)?.use { stream ->
                        val bitmap = BitmapFactory.decodeStream(stream)
                        preview.setImageBitmap(bitmap)
                        preview.background = null
                    }
                    return
                } catch (_: Exception) { }
            }
        }

        if (choice == "system") {
            try {
                val wm = WallpaperManager.getInstance(this)
                val d = wm.drawable
                if (d != null) {
                    preview.setImageDrawable(d)
                    preview.background = null
                    return
                }
            } catch (_: Exception) { }
        }

        preview.setImageDrawable(null)
        preview.background = WallpaperUtils.getBuiltInWallpaper(choice)
    }

    private fun setupWallpaperGrid(preview: ImageView) {
        val prefs = getSharedPreferences("win11_prefs", MODE_PRIVATE)
        val row1 = findViewById<LinearLayout>(R.id.wallpaperRow1)
        val row2 = findViewById<LinearLayout>(R.id.wallpaperRow2)
        val dp = resources.displayMetrics.density
        val wallpapers = WallpaperUtils.builtInWallpapers
        val selectedId = prefs.getString("wallpaper_choice", "win11_blue") ?: "win11_blue"

        row1.removeAllViews()
        row2.removeAllViews()

        val half = wallpapers.size / 2
        for ((index, wp) in wallpapers.withIndex()) {
            val row = if (index < half) row1 else row2
            val thumbW = (56 * dp).toInt()
            val thumbH = (36 * dp).toInt()
            val margin = (4 * dp).toInt()

            val thumb = ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams(thumbW, thumbH).apply {
                    marginStart = margin
                    marginEnd = margin
                    bottomMargin = margin
                }
                scaleType = ImageView.ScaleType.CENTER_CROP
                background = WallpaperUtils.getWallpaperThumbnail(wp.id)

                // Selection border
                val border = GradientDrawable().apply {
                    setColor(0)
                    cornerRadius = 6 * dp
                    if (wp.id == selectedId) {
                        setStroke((2 * dp).toInt(), Color.WHITE)
                    } else {
                        setStroke((1 * dp).toInt(), Color.parseColor("#33FFFFFF"))
                    }
                }
                foreground = border
                clipToOutline = true
            }

            thumb.setOnClickListener {
                prefs.edit().putString("wallpaper_choice", wp.id).apply()
                updateWallpaperPreview(preview)
                // Refresh grid selection
                setupWallpaperGrid(preview)
                Toast.makeText(this, "${wp.label} wallpaper selected", Toast.LENGTH_SHORT).show()
            }

            row.addView(thumb)
        }
    }
}
