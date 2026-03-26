package com.tap.win11launcher

import android.app.Activity
import android.app.AlertDialog
import android.app.WallpaperManager
import android.app.role.RoleManager
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.DragEvent
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import android.graphics.BitmapFactory
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class LauncherActivity : AppCompatActivity() {

    private lateinit var startMenuContainer: LinearLayout
    private lateinit var desktopArea: FrameLayout
    private lateinit var clockText: TextView
    private lateinit var pinnedAppsAdapter: PinnedAppsAdapter
    private lateinit var recommendedAdapter: RecommendedAdapter
    private lateinit var taskbarAppsAdapter: TaskbarAppsAdapter

    private val clockHandler = Handler(Looper.getMainLooper())
    private var isStartMenuOpen = false
    private var areWidgetsVisible = false
    private var allApps: List<AppInfo> = emptyList()
    private lateinit var gestureDetector: GestureDetector

    private val defaultLauncherLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { /* User made their choice */ }

    private val wallpaperPickerLauncher = registerForActivityResult(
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
            setupWallpaper()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Edge-to-edge with proper insets handling
        WindowCompat.setDecorFitsSystemWindows(window, false)

        setContentView(R.layout.activity_main)

        initViews()
        setupWindowInsets()
        setupSwipeGesture()
        setupWallpaper()
        loadApps()
        setupTaskbar()
        setupStartMenu()
        setupDesktopIcons()
        setupDesktopWidgets()
        startClock()
        setupBackHandler()
        promptDefaultLauncher()
    }

    private fun promptDefaultLauncher() {
        val roleManager = getSystemService(RoleManager::class.java)
        if (!roleManager.isRoleHeld(RoleManager.ROLE_HOME)) {
            val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
            defaultLauncherLauncher.launch(intent)
        }
    }

    private fun initViews() {
        startMenuContainer = findViewById(R.id.startMenuContainer)
        desktopArea = findViewById(R.id.desktopArea)
        clockText = findViewById(R.id.clockText)
    }

    private fun setupWindowInsets() {
        val taskbar = findViewById<LinearLayout>(R.id.taskbar)
        val dp = resources.displayMetrics.density
        val taskbarBaseHeight = (48 * dp).toInt()
        val taskbarBasePadH = (12 * dp).toInt()

        ViewCompat.setOnApplyWindowInsetsListener(taskbar) { view, insets ->
            val navInsets = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            view.setPadding(taskbarBasePadH, 0, taskbarBasePadH, navInsets.bottom)
            val params = view.layoutParams
            params.height = taskbarBaseHeight + navInsets.bottom
            view.layoutParams = params
            insets
        }

        ViewCompat.setOnApplyWindowInsetsListener(desktopArea) { view, insets ->
            val navInsets = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            val statusInsets = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            val params = view.layoutParams as FrameLayout.LayoutParams
            params.bottomMargin = taskbarBaseHeight + navInsets.bottom
            view.layoutParams = params
            view.setPadding(view.paddingLeft, statusInsets.top + (8 * dp).toInt(), view.paddingRight, view.paddingBottom)
            insets
        }

        ViewCompat.setOnApplyWindowInsetsListener(startMenuContainer) { view, insets ->
            val navInsets = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            val params = view.layoutParams as FrameLayout.LayoutParams
            params.bottomMargin = (56 * dp).toInt() + navInsets.bottom
            view.layoutParams = params
            insets
        }
    }

    private fun setupSwipeGesture() {
        gestureDetector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            private val SWIPE_THRESHOLD = 100
            private val SWIPE_VELOCITY_THRESHOLD = 100

            override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
                if (e1 == null) return false
                val prefs = getSharedPreferences("win11_prefs", MODE_PRIVATE)
                val swipeEnabled = prefs.getBoolean("gesture_swipe_up", true)
                if (!swipeEnabled) return false
                val diffY = e1.y - e2.y
                val diffX = e1.x - e2.x
                if (Math.abs(diffY) > Math.abs(diffX)) {
                    if (diffY > SWIPE_THRESHOLD && Math.abs(velocityY) > SWIPE_VELOCITY_THRESHOLD) {
                        // Swipe UP - open start menu
                        if (!isStartMenuOpen) toggleStartMenu()
                        return true
                    } else if (-diffY > SWIPE_THRESHOLD && Math.abs(velocityY) > SWIPE_VELOCITY_THRESHOLD) {
                        // Swipe DOWN - close start menu
                        if (isStartMenuOpen) toggleStartMenu()
                        return true
                    }
                }
                return false
            }

            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                if (isStartMenuOpen) toggleStartMenu()
                if (areWidgetsVisible) toggleWidgets()
                return true
            }

            override fun onLongPress(e: MotionEvent) {
                if (!isStartMenuOpen && !areWidgetsVisible) showDesktopContextMenu()
            }
        })

        desktopArea.setOnTouchListener { _, event ->
            gestureDetector.onTouchEvent(event)
            false
        }
    }

    private fun setupWallpaper() {
        val wallpaperView = findViewById<ImageView>(R.id.wallpaperView)
        val prefs = getSharedPreferences("win11_prefs", MODE_PRIVATE)
        val wallpaperChoice = prefs.getString("wallpaper_choice", "win11_blue") ?: "win11_blue"

        if (wallpaperChoice == "custom") {
            val uriString = prefs.getString("custom_wallpaper_uri", null)
            if (uriString != null) {
                try {
                    val uri = Uri.parse(uriString)
                    contentResolver.openInputStream(uri)?.use { inputStream ->
                        wallpaperView.background = null
                        val bitmap = BitmapFactory.decodeStream(inputStream)
                        wallpaperView.setImageBitmap(bitmap)
                    }
                    return
                } catch (_: Exception) { }
            }
        }

        if (wallpaperChoice == "system") {
            try {
                val wallpaperManager = WallpaperManager.getInstance(this)
                val wallpaperDrawable: Drawable? = wallpaperManager.drawable
                if (wallpaperDrawable != null) {
                    wallpaperView.setImageDrawable(wallpaperDrawable)
                    return
                }
            } catch (_: Exception) { }
        }

        // Use built-in wallpaper gradient
        wallpaperView.setImageDrawable(null)
        wallpaperView.background = WallpaperUtils.getBuiltInWallpaper(wallpaperChoice)
    }

    private fun loadApps() {
        allApps = AppUtils.getInstalledApps(this)
    }

    private fun setupDesktopIcons() {
        val fileManagerIcon = findViewById<LinearLayout>(R.id.desktopFileManager)

        // Position the default This PC icon from saved position
        val prefs = getSharedPreferences("win11_prefs", MODE_PRIVATE)
        val fmX = prefs.getFloat("icon_pos_this_pc_x", 0f)
        val fmY = prefs.getFloat("icon_pos_this_pc_y", 0f)
        fileManagerIcon.x = fmX
        fileManagerIcon.y = fmY

        fileManagerIcon.setOnClickListener {
            startActivity(Intent(this, FileManagerActivity::class.java))
        }
        fileManagerIcon.setOnLongClickListener {
            val options = arrayOf("Open", "Remove from desktop")
            AlertDialog.Builder(this)
                .setTitle("This PC")
                .setItems(options) { _, which ->
                    when (which) {
                        0 -> startActivity(Intent(this, FileManagerActivity::class.java))
                    }
                }
                .show()
            true
        }
        setupIconDrag(fileManagerIcon, "this_pc")

        val container = findViewById<FrameLayout>(R.id.desktopIconsContainer)
        // Remove all dynamically added icons (keep the first child: desktopFileManager)
        while (container.childCount > 1) {
            container.removeViewAt(container.childCount - 1)
        }

        val shortcuts = prefs.getStringSet("desktop_shortcuts", emptySet()) ?: emptySet()
        val dp = resources.displayMetrics.density
        val iconSizeDp = prefs.getInt("desktop_icon_size", 44)
        val iconWidthDp = 80

        var defaultIndex = 1 // 0 is This PC
        for (entry in shortcuts) {
            val parts = entry.split("|", limit = 2)
            if (parts.size != 2) continue
            val app = allApps.find { it.packageName == parts[0] && it.activityName == parts[1] } ?: continue

            val posKey = "icon_pos_${entry.hashCode()}"
            val savedX = prefs.getFloat("${posKey}_x", -1f)
            val savedY = prefs.getFloat("${posKey}_y", -1f)

            val iconLayout = LinearLayout(this).apply {
                layoutParams = FrameLayout.LayoutParams((iconWidthDp * dp).toInt(), FrameLayout.LayoutParams.WRAP_CONTENT)
                background = getDrawable(R.drawable.ripple_desktop_icon)
                gravity = Gravity.CENTER_HORIZONTAL
                orientation = LinearLayout.VERTICAL
                setPadding((8 * dp).toInt(), (8 * dp).toInt(), (8 * dp).toInt(), (8 * dp).toInt())
            }

            iconLayout.addView(ImageView(this).apply {
                layoutParams = LinearLayout.LayoutParams((iconSizeDp * dp).toInt(), (iconSizeDp * dp).toInt())
                setImageDrawable(app.icon)
            })

            iconLayout.addView(TextView(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = (4 * dp).toInt() }
                text = app.label
                textSize = 11f
                gravity = Gravity.CENTER
                maxLines = 2
                setTextColor(resources.getColor(R.color.win11_desktop_text, theme))
                setShadowLayer(2f, 1f, 1f, resources.getColor(R.color.win11_desktop_text_shadow, theme))
            })

            iconLayout.setOnClickListener {
                AppUtils.launchApp(this, app.packageName, app.activityName)
            }

            iconLayout.setOnLongClickListener {
                showDesktopIconContextMenu(app, entry)
                true
            }

            container.addView(iconLayout)

            // Set position: use saved or auto-grid placement
            if (savedX >= 0f && savedY >= 0f) {
                iconLayout.x = savedX
                iconLayout.y = savedY
            } else {
                // Auto-column placement: arrange in a grid from top-left
                val colSize = (iconWidthDp * dp).toInt()
                val rowHeight = (100 * dp).toInt()
                val maxRows = ((container.height.takeIf { it > 0 } ?: (resources.displayMetrics.heightPixels - (100 * dp).toInt())) / rowHeight).coerceAtLeast(4)
                val col = defaultIndex / maxRows
                val row = defaultIndex % maxRows
                iconLayout.x = (col * colSize).toFloat()
                iconLayout.y = (row * rowHeight).toFloat()
            }

            setupIconDrag(iconLayout, posKey)
            defaultIndex++
        }

        // Setup drop target on the desktop container
        container.setOnDragListener { v, event ->
            when (event.action) {
                DragEvent.ACTION_DRAG_STARTED -> true
                DragEvent.ACTION_DRAG_ENTERED -> true
                DragEvent.ACTION_DRAG_LOCATION -> true
                DragEvent.ACTION_DROP -> {
                    val draggedView = event.localState as? View ?: return@setOnDragListener false
                    val posKey = draggedView.tag as? String ?: return@setOnDragListener false
                    val rawX = event.x - draggedView.width / 2f
                    val rawY = event.y - draggedView.height / 2f

                    // Snap to grid
                    val gridW = 80 * dp
                    val gridH = 100 * dp
                    val snappedX = (Math.round(rawX / gridW) * gridW).coerceAtLeast(0f)
                    val snappedY = (Math.round(rawY / gridH) * gridH).coerceAtLeast(0f)

                    draggedView.x = snappedX
                    draggedView.y = snappedY
                    draggedView.visibility = View.VISIBLE

                    // Save position
                    prefs.edit()
                        .putFloat("${posKey}_x", draggedView.x)
                        .putFloat("${posKey}_y", draggedView.y)
                        .apply()
                    true
                }
                DragEvent.ACTION_DRAG_ENDED -> {
                    val draggedView = event.localState as? View
                    draggedView?.visibility = View.VISIBLE
                    true
                }
                else -> false
            }
        }
    }

    private fun setupIconDrag(view: View, posKey: String) {
        view.tag = posKey
        var startX = 0f
        var startY = 0f
        var isDragging = false

        view.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX
                    startY = event.rawY
                    isDragging = false
                    false // Let other handlers process
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = Math.abs(event.rawX - startX)
                    val dy = Math.abs(event.rawY - startY)
                    if (!isDragging && (dx > 20 || dy > 20)) {
                        isDragging = true
                        val shadow = View.DragShadowBuilder(v)
                        v.startDragAndDrop(null, shadow, v, 0)
                        v.visibility = View.INVISIBLE
                    }
                    isDragging
                }
                else -> false
            }
        }
    }

    private fun showDesktopIconContextMenu(app: AppInfo, entry: String) {
        val options = arrayOf("Open", "Pin to taskbar", "Remove from desktop", "App info", "Uninstall")
        AlertDialog.Builder(this)
            .setTitle(app.label)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> AppUtils.launchApp(this, app.packageName, app.activityName)
                    1 -> pinToTaskbar(app)
                    2 -> {
                        val prefs = getSharedPreferences("win11_prefs", MODE_PRIVATE)
                        val current = prefs.getStringSet("desktop_shortcuts", emptySet())?.toMutableSet() ?: mutableSetOf()
                        current.remove(entry)
                        prefs.edit().putStringSet("desktop_shortcuts", current).apply()
                        setupDesktopIcons()
                        Toast.makeText(this, "${app.label} removed from desktop", Toast.LENGTH_SHORT).show()
                    }
                    3 -> openAppInfo(app)
                    4 -> uninstallApp(app)
                }
            }
            .show()
    }

    private fun setupTaskbar() {
        val btnStart = findViewById<ImageView>(R.id.btnStart)
        val btnSearch = findViewById<ImageView>(R.id.btnTaskbarSearch)
        val taskbarAppsRv = findViewById<RecyclerView>(R.id.taskbarApps)

        val taskbarPinned = getTaskbarPinnedApps()
        taskbarAppsAdapter = TaskbarAppsAdapter(taskbarPinned,
            onAppClick = { app ->
                AppUtils.launchApp(this, app.packageName, app.activityName)
            },
            onAppLongClick = { app, view ->
                val options = arrayOf("Unpin from taskbar", "App info")
                AlertDialog.Builder(this)
                    .setTitle(app.label)
                    .setItems(options) { _, which ->
                        when (which) {
                            0 -> unpinFromTaskbar(app)
                            1 -> openAppInfo(app)
                        }
                    }
                    .show()
            }
        )
        taskbarAppsRv.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        taskbarAppsRv.adapter = taskbarAppsAdapter

        btnStart.setOnClickListener { toggleStartMenu() }
        btnSearch.setOnClickListener {
            if (!isStartMenuOpen) toggleStartMenu()
            findViewById<EditText>(R.id.startSearchBar).requestFocus()
        }

        // Widgets button
        val btnWidgets = findViewById<ImageView>(R.id.btnTaskbarWidgets)
        btnWidgets.setOnClickListener { toggleWidgets() }
    }

    private fun showDesktopContextMenu() {
        val prefs = getSharedPreferences("win11_prefs", MODE_PRIVATE)
        val widgetsEnabled = prefs.getBoolean("widget_clock", true) ||
                prefs.getBoolean("widget_weather", false) ||
                prefs.getBoolean("widget_search", true)

        val options = arrayOf(
            "View",
            "Sort by",
            "Refresh",
            "Change wallpaper",
            if (widgetsEnabled) "Hide widgets" else "Show widgets",
            "Personalize"
        )
        AlertDialog.Builder(this)
            .setTitle("Desktop")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showDesktopViewOptions()
                    1 -> showDesktopSortOptions()
                    2 -> { loadApps(); setupDesktopIcons() }
                    3 -> wallpaperPickerLauncher.launch(arrayOf("image/*"))
                    4 -> {
                        if (widgetsEnabled) {
                            prefs.edit()
                                .putBoolean("widget_clock", false)
                                .putBoolean("widget_weather", false)
                                .putBoolean("widget_search", false)
                                .apply()
                        } else {
                            prefs.edit()
                                .putBoolean("widget_clock", true)
                                .putBoolean("widget_search", true)
                                .apply()
                        }
                        setupDesktopWidgets()
                    }
                    5 -> startActivity(Intent(this, DesktopSettingsActivity::class.java))
                }
            }
            .show()
    }

    private fun showDesktopViewOptions() {
        val options = arrayOf("Large icons", "Medium icons", "Small icons", "Auto arrange icons")
        AlertDialog.Builder(this)
            .setTitle("View")
            .setItems(options) { _, which ->
                val newSize = when (which) {
                    0 -> 56
                    1 -> 44
                    2 -> 32
                    else -> 44
                }
                val prefs = getSharedPreferences("win11_prefs", MODE_PRIVATE)
                prefs.edit().putInt("desktop_icon_size", newSize).apply()
                setupDesktopIcons()
            }
            .show()
    }

    private fun showDesktopSortOptions() {
        val options = arrayOf("Name", "Size", "Item type", "Date modified")
        AlertDialog.Builder(this)
            .setTitle("Sort by")
            .setItems(options) { _, _ ->
                // Just refresh for now
                setupDesktopIcons()
            }
            .show()
    }

    private fun getTaskbarPinnedApps(): List<AppInfo> {
        val prefs = getSharedPreferences("win11_prefs", MODE_PRIVATE)
        val pinnedSet = prefs.getStringSet("taskbar_pins", null)

        if (pinnedSet != null) {
            // Restore pinned apps from saved preferences
            val pinned = mutableListOf<AppInfo>()
            for (entry in pinnedSet) {
                val parts = entry.split("|", limit = 2)
                if (parts.size == 2) {
                    val app = allApps.find { it.packageName == parts[0] && it.activityName == parts[1] }
                    if (app != null) pinned.add(app)
                }
            }
            return pinned
        }

        // First time: default to Phone, Messages, Camera + first 3 other apps
        val defaultPackages = listOf(
            "com.google.android.dialer", "com.android.dialer", "com.samsung.android.dialer",
            "com.google.android.apps.messaging", "com.android.mms", "com.samsung.android.messaging",
            "com.google.android.GoogleCamera", "com.android.camera", "com.android.camera2",
            "com.samsung.android.camera", "net.sourceforge.opencamera"
        )

        val defaults = mutableListOf<AppInfo>()
        // Find Phone app
        allApps.find { app -> app.packageName in listOf("com.google.android.dialer", "com.android.dialer", "com.samsung.android.dialer") }?.let { defaults.add(it) }
        // Find Messages app
        allApps.find { app -> app.packageName in listOf("com.google.android.apps.messaging", "com.android.mms", "com.samsung.android.messaging") }?.let { defaults.add(it) }
        // Find Camera app
        allApps.find { app -> app.packageName in listOf("com.google.android.GoogleCamera", "com.android.camera", "com.android.camera2", "com.samsung.android.camera", "net.sourceforge.opencamera") }?.let { defaults.add(it) }

        // Fill remaining with other apps up to 6 total
        for (app in allApps) {
            if (defaults.size >= 6) break
            if (app.packageName !in defaultPackages && app !in defaults) {
                defaults.add(app)
            }
        }

        saveTaskbarPins(defaults)
        return defaults
    }

    private fun saveTaskbarPins(apps: List<AppInfo>) {
        val prefs = getSharedPreferences("win11_prefs", MODE_PRIVATE)
        val pinSet = apps.map { "${it.packageName}|${it.activityName}" }.toSet()
        prefs.edit().putStringSet("taskbar_pins", pinSet).apply()
    }

    fun pinToTaskbar(app: AppInfo) {
        val current = getTaskbarPinnedApps().toMutableList()
        if (current.none { it.packageName == app.packageName && it.activityName == app.activityName }) {
            current.add(app)
            saveTaskbarPins(current)
            taskbarAppsAdapter.updateApps(current)
            Toast.makeText(this, "${app.label} pinned to taskbar", Toast.LENGTH_SHORT).show()
        }
    }

    private fun unpinFromTaskbar(app: AppInfo) {
        val current = getTaskbarPinnedApps().toMutableList()
        current.removeAll { it.packageName == app.packageName && it.activityName == app.activityName }
        saveTaskbarPins(current)
        taskbarAppsAdapter.updateApps(current)
        Toast.makeText(this, "${app.label} unpinned from taskbar", Toast.LENGTH_SHORT).show()
    }

    private fun addDesktopShortcut(app: AppInfo) {
        val prefs = getSharedPreferences("win11_prefs", MODE_PRIVATE)
        val current = prefs.getStringSet("desktop_shortcuts", emptySet())?.toMutableSet() ?: mutableSetOf()
        val entry = "${app.packageName}|${app.activityName}"
        if (current.add(entry)) {
            prefs.edit().putStringSet("desktop_shortcuts", current).apply()
            setupDesktopIcons()
            Toast.makeText(this, "${app.label} shortcut added to desktop", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "${app.label} already on desktop", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openAppInfo(app: AppInfo) {
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", app.packageName, null)
        })
    }

    private fun uninstallApp(app: AppInfo) {
        startActivity(Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", app.packageName, null)
        })
    }

    private fun setupStartMenu() {
        val pinnedGrid = findViewById<RecyclerView>(R.id.pinnedAppsGrid)
        val recommendedList = findViewById<RecyclerView>(R.id.recommendedList)
        val btnAllApps = findViewById<TextView>(R.id.btnAllApps)
        val btnPower = findViewById<ImageView>(R.id.btnPower)
        val searchBar = findViewById<EditText>(R.id.startSearchBar)

        // Pinned apps (first 12 apps for cleaner 4-column look)
        val pinnedApps = allApps.take(12)
        pinnedAppsAdapter = PinnedAppsAdapter(pinnedApps,
            onAppClick = { app ->
                AppUtils.launchApp(this, app.packageName, app.activityName)
                toggleStartMenu()
            },
            onAppLongClick = { app, view ->
                val options = arrayOf("Pin to taskbar", "Create desktop shortcut", "App info", "Uninstall")
                AlertDialog.Builder(this)
                    .setTitle(app.label)
                    .setItems(options) { _, which ->
                        when (which) {
                            0 -> pinToTaskbar(app)
                            1 -> addDesktopShortcut(app)
                            2 -> openAppInfo(app)
                            3 -> uninstallApp(app)
                        }
                    }
                    .show()
            }
        )
        pinnedGrid.layoutManager = GridLayoutManager(this, 4)
        pinnedGrid.adapter = pinnedAppsAdapter

        // Recommended (last 4 recently used - simulate with random)
        val recommended = allApps.shuffled().take(4)
        recommendedAdapter = RecommendedAdapter(recommended) { app ->
            AppUtils.launchApp(this, app.packageName, app.activityName)
            toggleStartMenu()
        }
        recommendedList.layoutManager = GridLayoutManager(this, 2)
        recommendedList.adapter = recommendedAdapter

        // All Apps button
        btnAllApps.setOnClickListener {
            toggleStartMenu()
            val intent = Intent(this, AllAppsActivity::class.java)
            startActivity(intent)
            overrideActivityTransition(Activity.OVERRIDE_TRANSITION_OPEN, android.R.anim.fade_in, 0)
        }

        // Power button
        btnPower.setOnClickListener {
            toggleStartMenu()
        }

        // Settings button
        val btnSettings = findViewById<ImageView>(R.id.btnSettings)
        btnSettings.setOnClickListener {
            toggleStartMenu()
            startActivity(Intent(this, DesktopSettingsActivity::class.java))
        }

        // Search filtering in start menu
        searchBar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString() ?: ""
                if (query.isEmpty()) {
                    pinnedAppsAdapter.updateApps(allApps.take(12))
                } else {
                    val filtered = allApps.filter { it.label.contains(query, ignoreCase = true) }
                    pinnedAppsAdapter.updateApps(filtered.take(12))
                }
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        // Initial state: hidden
        startMenuContainer.translationY = 80f
        startMenuContainer.alpha = 0f
        startMenuContainer.scaleX = 0.95f
        startMenuContainer.scaleY = 0.95f
    }

    private fun toggleStartMenu() {
        if (isStartMenuOpen) {
            // Close with animation
            startMenuContainer.animate()
                .translationY(80f)
                .alpha(0f)
                .scaleX(0.95f)
                .scaleY(0.95f)
                .setDuration(200)
                .setInterpolator(AccelerateDecelerateInterpolator())
                .withEndAction {
                    startMenuContainer.visibility = View.GONE
                    // Clear search
                    findViewById<EditText>(R.id.startSearchBar).setText("")
                }
                .start()
        } else {
            // Open with animation
            startMenuContainer.visibility = View.VISIBLE
            startMenuContainer.animate()
                .translationY(0f)
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(300)
                .setInterpolator(OvershootInterpolator(0.8f))
                .start()
        }
        isStartMenuOpen = !isStartMenuOpen
    }

    // ── Desktop Widgets ──

    private fun setupDesktopWidgets() {
        val prefs = getSharedPreferences("win11_prefs", MODE_PRIVATE)
        val showClock = prefs.getBoolean("widget_clock", true)
        val showWeather = prefs.getBoolean("widget_weather", false)
        val showSearch = prefs.getBoolean("widget_search", true)

        val widgetClock = findViewById<LinearLayout>(R.id.widgetClock)
        val widgetWeather = findViewById<LinearLayout>(R.id.widgetWeather)
        val widgetSearch = findViewById<LinearLayout>(R.id.widgetSearch)
        val widgetsContainer = findViewById<LinearLayout>(R.id.widgetsContainer)

        widgetClock.visibility = if (showClock) View.VISIBLE else View.GONE
        widgetWeather.visibility = if (showWeather) View.VISIBLE else View.GONE
        widgetSearch.visibility = if (showSearch) View.VISIBLE else View.GONE

        widgetsContainer.visibility =
            if (showClock || showWeather || showSearch) View.VISIBLE else View.GONE
        areWidgetsVisible = widgetsContainer.visibility == View.VISIBLE

        // Search widget click -> open browser search
        widgetSearch.setOnClickListener {
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"))
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
            } catch (_: Exception) {
                Toast.makeText(this, "No browser available", Toast.LENGTH_SHORT).show()
            }
        }

        // Weather widget click -> open weather (best effort)
        widgetWeather.setOnClickListener {
            try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://weather.google.com"))
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(intent)
            } catch (_: Exception) { }
        }

        updateWeatherWidget()
    }

    private fun toggleWidgets() {
        val widgetsContainer = findViewById<LinearLayout>(R.id.widgetsContainer)
        if (areWidgetsVisible) {
            widgetsContainer.animate()
                .alpha(0f)
                .translationX(100f)
                .setDuration(200)
                .setInterpolator(AccelerateDecelerateInterpolator())
                .withEndAction {
                    widgetsContainer.visibility = View.GONE
                }
                .start()
        } else {
            widgetsContainer.visibility = View.VISIBLE
            widgetsContainer.alpha = 0f
            widgetsContainer.translationX = 100f
            widgetsContainer.animate()
                .alpha(1f)
                .translationX(0f)
                .setDuration(300)
                .setInterpolator(DecelerateInterpolator())
                .start()
        }
        areWidgetsVisible = !areWidgetsVisible
    }

    private fun updateWeatherWidget() {
        // Simple weather display based on time of day (no API needed)
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)

        val weatherIcon = findViewById<TextView>(R.id.widgetWeatherIcon)
        val weatherTemp = findViewById<TextView>(R.id.widgetWeatherTemp)
        val weatherDesc = findViewById<TextView>(R.id.widgetWeatherDesc)
        val weatherLocation = findViewById<TextView>(R.id.widgetWeatherLocation)

        when {
            hour in 6..11 -> {
                weatherIcon.text = "🌤️"
                weatherTemp.text = "22°"
                weatherDesc.text = "Morning, partly cloudy"
            }
            hour in 12..16 -> {
                weatherIcon.text = "☀️"
                weatherTemp.text = "28°"
                weatherDesc.text = "Sunny afternoon"
            }
            hour in 17..20 -> {
                weatherIcon.text = "🌅"
                weatherTemp.text = "24°"
                weatherDesc.text = "Clear evening"
            }
            else -> {
                weatherIcon.text = "🌙"
                weatherTemp.text = "18°"
                weatherDesc.text = "Clear night"
            }
        }
        weatherLocation.text = "Tap for details"
    }

    private fun updateWidgetClock() {
        try {
            val widgetClockTime = findViewById<TextView>(R.id.widgetClockTime)
            val widgetClockDate = findViewById<TextView>(R.id.widgetClockDate)
            val now = Date()
            widgetClockTime.text = SimpleDateFormat("h:mm", Locale.getDefault()).format(now)
            val dayOfWeek = SimpleDateFormat("EEEE", Locale.getDefault()).format(now)
            val monthDay = SimpleDateFormat("MMMM d", Locale.getDefault()).format(now)
            widgetClockDate.text = "$dayOfWeek, $monthDay"
        } catch (_: Exception) { }
    }

    private fun startClock() {
        val updateClock = object : Runnable {
            override fun run() {
                val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
                val dateFormat = SimpleDateFormat("M/d/yyyy", Locale.getDefault())
                val now = Date()
                clockText.text = "${timeFormat.format(now)}\n${dateFormat.format(now)}"
                updateWidgetClock()
                clockHandler.postDelayed(this, 30000)
            }
        }
        updateClock.run()
    }

    override fun onResume() {
        super.onResume()
        loadApps()
        if (::pinnedAppsAdapter.isInitialized) {
            pinnedAppsAdapter.updateApps(allApps.take(12))
        }
        if (::taskbarAppsAdapter.isInitialized) {
            taskbarAppsAdapter.updateApps(getTaskbarPinnedApps())
        }
        setupDesktopIcons()
        setupDesktopWidgets()
        applyPersonalizationSettings()
        setupWallpaper()
    }

    private fun applyPersonalizationSettings() {
        val prefs = getSharedPreferences("win11_prefs", MODE_PRIVATE)

        // --- Accent color ---
        val accentHex = prefs.getString("accent_color", "#FF0078D4") ?: "#FF0078D4"
        val accentColor = Color.parseColor(accentHex)

        // Apply to search bar bottom accent
        val searchBar = findViewById<EditText>(R.id.startSearchBar)
        val searchBg = GradientDrawable().apply {
            setColor(Color.parseColor("#FF3B3B3B"))
            cornerRadius = resources.getDimension(R.dimen.start_menu_search_corner_radius)
            setStroke(1, accentColor and 0x66FFFFFF.toInt())
        }
        searchBar.background = searchBg

        // Apply accent to All Apps button
        val btnAllApps = findViewById<TextView>(R.id.btnAllApps)
        val pillBg = GradientDrawable().apply {
            setColor(adjustAlpha(accentColor, 0.2f))
            cornerRadius = 4 * resources.displayMetrics.density
        }
        btnAllApps.background = pillBg

        // Apply accent to More button
        val btnMore = findViewById<TextView>(R.id.btnMore)
        val morePillBg = GradientDrawable().apply {
            setColor(adjustAlpha(accentColor, 0.2f))
            cornerRadius = 4 * resources.displayMetrics.density
        }
        btnMore.background = morePillBg

        // --- Start menu background (transparency & color) ---
        val bgAlpha = prefs.getInt("start_menu_alpha", 0xE8)
        val startMenuColorHex = prefs.getString("start_menu_color", "#FF242424") ?: "#FF242424"
        val smColor = Color.parseColor(startMenuColorHex)
        val startMenuBg = GradientDrawable().apply {
            setColor(Color.argb(bgAlpha, Color.red(smColor), Color.green(smColor), Color.blue(smColor)))
            cornerRadius = resources.getDimension(R.dimen.start_menu_corner_radius)
            setStroke(1, Color.parseColor("#22FFFFFF"))
        }
        startMenuContainer.background = startMenuBg

        // --- Start menu columns ---
        val columns = prefs.getInt("start_menu_columns", 4)
        val pinnedGrid = findViewById<RecyclerView>(R.id.pinnedAppsGrid)
        pinnedGrid.layoutManager = GridLayoutManager(this, columns)

        // --- Recommended visibility ---
        val showRecommended = prefs.getBoolean("show_recommended", true)
        val recommendedList = findViewById<RecyclerView>(R.id.recommendedList)
        recommendedList.visibility = if (showRecommended) View.VISIBLE else View.GONE

        // --- Taskbar alignment ---
        val alignment = prefs.getString("taskbar_alignment", "Left") ?: "Left"
        val leftSpacer = findViewById<View>(R.id.taskbarLeftSpacer)
        val appsGroup = findViewById<LinearLayout>(R.id.taskbarAppsGroup)

        if (alignment == "Center") {
            // Center mode: add left spacer weight, apps group becomes wrap_content centered
            leftSpacer.visibility = View.VISIBLE
            (leftSpacer.layoutParams as LinearLayout.LayoutParams).weight = 1f
            leftSpacer.requestLayout()
            (appsGroup.layoutParams as LinearLayout.LayoutParams).apply {
                weight = 0f
                width = LinearLayout.LayoutParams.WRAP_CONTENT
            }
            appsGroup.requestLayout()
        } else {
            // Left mode: no left spacer, apps group fills left
            leftSpacer.visibility = View.GONE
            (leftSpacer.layoutParams as LinearLayout.LayoutParams).weight = 0f
            (appsGroup.layoutParams as LinearLayout.LayoutParams).apply {
                weight = 1f
                width = 0
            }
            appsGroup.requestLayout()
        }

        // --- Taskbar accent tint on start button ---
        val btnStart = findViewById<ImageView>(R.id.btnStart)
        // Subtle accent glow under start icon when hovered is not possible statically,
        // but we can set a color filter on click state via background
    }

    private fun adjustAlpha(color: Int, factor: Float): Int {
        val alpha = (Color.alpha(color) * factor).toInt().coerceIn(0, 255)
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))
    }

    override fun onDestroy() {
        super.onDestroy()
        clockHandler.removeCallbacksAndMessages(null)
    }

    private fun setupBackHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (isStartMenuOpen) {
                    toggleStartMenu()
                } else if (areWidgetsVisible) {
                    toggleWidgets()
                }
                // Launcher should not exit on back press
            }
        })
    }
}
