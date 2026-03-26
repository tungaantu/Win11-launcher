package com.tap.win11launcher

import android.Manifest
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import android.provider.Settings
import android.view.MotionEvent
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.isVisible
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FileManagerActivity : AppCompatActivity() {

    private lateinit var fileAdapter: FileAdapter
    private lateinit var driveAdapter: DriveAdapter
    private lateinit var pathText: TextView
    private lateinit var titleText: TextView
    private lateinit var emptyView: LinearLayout
    private lateinit var recyclerView: RecyclerView
    private lateinit var drivesList: RecyclerView
    private lateinit var homeView: ScrollView
    private lateinit var browserView: View
    private lateinit var statusText: TextView
    private lateinit var viewModeLabel: TextView
    private lateinit var pathIcon: ImageView
    private lateinit var sidePanel: ScrollView
    private lateinit var sidePanelDivider: View

    private var currentPath: String = ""
    private val rootPaths = mutableListOf<Pair<String, String>>() // label to path
    private val driveInfoList = mutableListOf<DriveInfo>()
    private var isAtHome = true

    // View/sort preferences
    private var currentViewMode = ViewMode.LIST
    private var currentSortBy = SortBy.NAME
    private var showHidden = false
    private var showExtensions = true
    private var showSidebar = true

    private val prefs by lazy { getSharedPreferences("fm_prefs", MODE_PRIVATE) }

    enum class SortBy { NAME, DATE, TYPE, SIZE }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        if (hasStoragePermission()) {
            showHome()
        } else {
            Toast.makeText(this, "Storage permission required", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_file_manager)

        initViews()
        loadPreferences()
        detectDrives()
        setupSidePanel()
        setupToolbar()
        setupDraggableDivider()
        setupBackHandler()

        if (hasStoragePermission()) {
            showHome()
        } else {
            requestStoragePermission()
        }
    }

    private fun initViews() {
        pathText = findViewById(R.id.pathText)
        titleText = findViewById(R.id.titleText)
        emptyView = findViewById(R.id.emptyView)
        recyclerView = findViewById(R.id.fileList)
        drivesList = findViewById(R.id.drivesList)
        homeView = findViewById(R.id.homeView)
        browserView = findViewById(R.id.browserView)
        statusText = findViewById(R.id.statusText)
        viewModeLabel = findViewById(R.id.viewModeLabel)
        pathIcon = findViewById(R.id.pathIcon)
        sidePanel = findViewById(R.id.sidePanel)
        sidePanelDivider = findViewById(R.id.sidePanelDivider)

        fileAdapter = FileAdapter(emptyList(),
            onItemClick = { item ->
                if (item.isDirectory) {
                    loadDirectory(item.path)
                } else {
                    openFile(item)
                }
            },
            onItemLongClick = { item, view ->
                showContextMenu(item, view)
            }
        )
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = fileAdapter

        driveAdapter = DriveAdapter(emptyList()) { drive ->
            loadDirectory(drive.path)
        }
        drivesList.layoutManager = LinearLayoutManager(this)
        drivesList.adapter = driveAdapter
    }

    private fun detectDrives() {
        rootPaths.clear()
        driveInfoList.clear()

        val internalStorage = Environment.getExternalStorageDirectory().absolutePath
        rootPaths.add("Local Disk (C:)" to internalStorage)

        val statFs = StatFs(internalStorage)
        driveInfoList.add(DriveInfo(
            label = "Local Disk (C:)",
            path = internalStorage,
            totalBytes = statFs.totalBytes,
            freeBytes = statFs.freeBytes
        ))

        val storageManager = getSystemService(StorageManager::class.java)
        val storageVolumes = storageManager.storageVolumes
        var driveLabel = 'D'

        for (volume in storageVolumes) {
            val volumePath = volume.directory?.absolutePath ?: continue
            if (volumePath == internalStorage) continue
            val label = volume.getDescription(this) ?: "Removable Disk"
            val fullLabel = "$label ($driveLabel:)"
            rootPaths.add(fullLabel to volumePath)

            val volStatFs = StatFs(volumePath)
            driveInfoList.add(DriveInfo(
                label = fullLabel,
                path = volumePath,
                totalBytes = volStatFs.totalBytes,
                freeBytes = volStatFs.freeBytes
            ))
            driveLabel++
        }

        driveAdapter.updateDrives(driveInfoList)
    }

    private fun showHome() {
        isAtHome = true
        homeView.isVisible = true
        browserView.isVisible = false
        titleText.text = "This PC"
        pathText.text = "This PC"
        pathIcon.setImageResource(R.drawable.ic_this_pc)
        statusText.text = "${driveInfoList.size} device(s)"
        viewModeLabel.text = ""

        detectDrives()
        setupFolderShortcuts()
    }

    private fun setupFolderShortcuts() {
        val foldersContainer = findViewById<LinearLayout>(R.id.foldersContainer)
        foldersContainer.removeAllViews()

        val folders = listOf(
            Triple("Desktop", R.drawable.ic_nav_desktop, Environment.getExternalStorageDirectory().absolutePath),
            Triple("Downloads", R.drawable.ic_nav_downloads, Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).absolutePath),
            Triple("Documents", R.drawable.ic_nav_documents, Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS).absolutePath),
            Triple("Pictures", R.drawable.ic_nav_pictures, Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).absolutePath),
            Triple("Music", R.drawable.ic_nav_music, Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC).absolutePath),
            Triple("Videos", R.drawable.ic_nav_videos, Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES).absolutePath)
        )

        for ((label, iconRes, path) in folders) {
            val itemView = layoutInflater.inflate(R.layout.item_folder_shortcut, foldersContainer, false)
            itemView.findViewById<ImageView>(R.id.folderIcon).setImageResource(iconRes)
            itemView.findViewById<TextView>(R.id.folderName).text = label
            itemView.setOnClickListener {
                val dir = File(path)
                if (!dir.exists()) dir.mkdirs()
                loadDirectory(path)
            }
            foldersContainer.addView(itemView)
        }
    }

    private fun setupSidePanel() {
        // This PC nav link
        val navThisPc = findViewById<LinearLayout>(R.id.navThisPc)
        navThisPc.setOnClickListener { showHome() }

        val drivesContainer = findViewById<LinearLayout>(R.id.drivesContainer)
        drivesContainer.removeAllViews()

        val quickAccessItems = listOf(
            Triple("Desktop", R.drawable.ic_nav_desktop, "DESKTOP_APPS"),
            Triple("Downloads", R.drawable.ic_nav_downloads, Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).absolutePath),
            Triple("Documents", R.drawable.ic_nav_documents, Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS).absolutePath),
            Triple("Pictures", R.drawable.ic_nav_pictures, Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).absolutePath),
            Triple("Music", R.drawable.ic_nav_music, Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC).absolutePath),
            Triple("Videos", R.drawable.ic_nav_videos, Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES).absolutePath)
        )

        val quickAccessContainer = findViewById<LinearLayout>(R.id.quickAccessContainer)
        quickAccessContainer.removeAllViews()

        for ((label, iconRes, path) in quickAccessItems) {
            val itemView = layoutInflater.inflate(R.layout.item_side_nav, quickAccessContainer, false)
            itemView.findViewById<ImageView>(R.id.navIcon).setImageResource(iconRes)
            itemView.findViewById<TextView>(R.id.navLabel).text = label
            itemView.setOnClickListener {
                if (path == "DESKTOP_APPS") {
                    showDesktopApps()
                } else {
                    val dir = File(path)
                    if (!dir.exists()) dir.mkdirs()
                    loadDirectory(path)
                }
            }
            quickAccessContainer.addView(itemView)
        }

        for ((label, path) in rootPaths) {
            val itemView = layoutInflater.inflate(R.layout.item_side_nav, drivesContainer, false)
            itemView.findViewById<ImageView>(R.id.navIcon).setImageResource(R.drawable.ic_drive)
            itemView.findViewById<TextView>(R.id.navLabel).text = label
            itemView.setOnClickListener {
                loadDirectory(path)
            }
            drivesContainer.addView(itemView)
        }
    }

    private fun showDesktopApps() {
        isAtHome = false
        homeView.isVisible = false
        browserView.isVisible = true
        titleText.text = "Desktop"
        pathText.text = "Desktop"
        pathIcon.setImageResource(R.drawable.ic_nav_desktop)

        // Get all installed launcher apps (the same apps shown on the desktop/start menu)
        val apps = AppUtils.getInstalledApps(this)
        // Convert apps to FileItem-like display using special adapter
        val items = apps.map { app ->
            FileItem(
                name = app.label,
                path = "app://${app.packageName}/${app.activityName}",
                isDirectory = false,
                size = 0,
                lastModified = 0
            )
        }

        // Override the click handler temporarily for app launching
        currentPath = "DESKTOP_APPS"
        fileAdapter.updateItems(items)
        emptyView.isVisible = items.isEmpty()
        recyclerView.isVisible = items.isNotEmpty()
        statusText.text = "${items.size} app(s)"
        applyViewMode()
    }

    private fun setupDraggableDivider() {
        var startX = 0f
        var startWidth = 0

        sidePanelDivider.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.rawX
                    startWidth = sidePanel.width
                    v.parent?.requestDisallowInterceptTouchEvent(true)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val delta = (event.rawX - startX).toInt()
                    val dp = resources.displayMetrics.density
                    val newWidth = (startWidth + delta).coerceIn(
                        (48 * dp).toInt(),
                        (400 * dp).toInt()
                    )
                    val lp = sidePanel.layoutParams
                    lp.width = newWidth
                    sidePanel.layoutParams = lp
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.parent?.requestDisallowInterceptTouchEvent(false)
                    prefs.edit().putInt("sidebar_width", sidePanel.width).apply()
                    true
                }
                else -> false
            }
        }
    }

    private fun setupToolbar() {
        val btnBack = findViewById<ImageView>(R.id.btnBack)
        val btnUp = findViewById<ImageView>(R.id.btnUp)
        val btnClose = findViewById<ImageView>(R.id.btnClose)
        val btnHome = findViewById<ImageView>(R.id.btnHome)
        val btnView = findViewById<ImageView>(R.id.btnView)
        val btnSort = findViewById<ImageView>(R.id.btnSort)
        val btnOptions = findViewById<ImageView>(R.id.btnOptions)

        btnBack.setOnClickListener {
            if (!isAtHome) handleBack() else finish()
        }
        btnClose.setOnClickListener { finish() }
        btnUp.setOnClickListener {
            if (!isAtHome && currentPath != "DESKTOP_APPS") {
                val parent = File(currentPath).parentFile
                if (parent != null && parent.canRead()) {
                    loadDirectory(parent.absolutePath)
                } else {
                    showHome()
                }
            } else {
                showHome()
            }
        }
        btnHome.setOnClickListener { showHome() }

        // View mode menu
        btnView.setOnClickListener { v ->
            val popup = PopupMenu(this, v)
            popup.menuInflater.inflate(R.menu.menu_view_mode, popup.menu)
            popup.setOnMenuItemClickListener { item ->
                currentViewMode = when (item.itemId) {
                    R.id.view_extra_large_icons -> ViewMode.EXTRA_LARGE_ICONS
                    R.id.view_large_icons -> ViewMode.LARGE_ICONS
                    R.id.view_medium_icons -> ViewMode.MEDIUM_ICONS
                    R.id.view_small_icons -> ViewMode.SMALL_ICONS
                    R.id.view_list -> ViewMode.LIST
                    R.id.view_details -> ViewMode.DETAILS
                    R.id.view_tiles -> ViewMode.TILES
                    else -> ViewMode.LIST
                }
                applyViewMode()
                savePreferences()
                true
            }
            popup.show()
        }

        // Sort menu
        btnSort.setOnClickListener { v ->
            val popup = PopupMenu(this, v)
            popup.menuInflater.inflate(R.menu.menu_sort, popup.menu)
            popup.setOnMenuItemClickListener { item ->
                currentSortBy = when (item.itemId) {
                    R.id.sort_name -> SortBy.NAME
                    R.id.sort_date -> SortBy.DATE
                    R.id.sort_type -> SortBy.TYPE
                    R.id.sort_size -> SortBy.SIZE
                    else -> SortBy.NAME
                }
                savePreferences()
                if (!isAtHome && currentPath != "DESKTOP_APPS") {
                    loadDirectory(currentPath)
                }
                true
            }
            popup.show()
        }

        // Options menu
        btnOptions.setOnClickListener { v ->
            val popup = PopupMenu(this, v)
            popup.menuInflater.inflate(R.menu.menu_options, popup.menu)
            popup.menu.findItem(R.id.opt_show_hidden)?.isChecked = showHidden
            popup.menu.findItem(R.id.opt_show_extensions)?.isChecked = showExtensions
            popup.menu.findItem(R.id.opt_show_sidebar)?.isChecked = showSidebar
            popup.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.opt_show_hidden -> {
                        showHidden = !showHidden
                        item.isChecked = showHidden
                        savePreferences()
                        if (!isAtHome && currentPath != "DESKTOP_APPS") loadDirectory(currentPath)
                        true
                    }
                    R.id.opt_show_extensions -> {
                        showExtensions = !showExtensions
                        item.isChecked = showExtensions
                        fileAdapter.showExtensions = showExtensions
                        savePreferences()
                        true
                    }
                    R.id.opt_show_sidebar -> {
                        showSidebar = !showSidebar
                        item.isChecked = showSidebar
                        sidePanel.isVisible = showSidebar
                        sidePanelDivider.isVisible = showSidebar
                        savePreferences()
                        true
                    }
                    R.id.opt_new_folder -> {
                        if (!isAtHome && currentPath != "DESKTOP_APPS") showNewFolderDialog()
                        true
                    }
                    R.id.opt_refresh -> {
                        if (isAtHome) showHome() else if (currentPath == "DESKTOP_APPS") showDesktopApps() else loadDirectory(currentPath)
                        true
                    }
                    R.id.opt_select_all -> {
                        Toast.makeText(this, "All items selected", Toast.LENGTH_SHORT).show()
                        true
                    }
                    else -> false
                }
            }
            popup.show()
        }
    }

    private fun applyViewMode() {
        fileAdapter.viewMode = currentViewMode
        viewModeLabel.text = currentViewMode.label

        when (currentViewMode) {
            ViewMode.LIST, ViewMode.DETAILS, ViewMode.SMALL_ICONS -> {
                recyclerView.layoutManager = LinearLayoutManager(this)
            }
            else -> {
                val minItemWidthDp = when (currentViewMode) {
                    ViewMode.EXTRA_LARGE_ICONS -> 110
                    ViewMode.LARGE_ICONS -> 90
                    ViewMode.MEDIUM_ICONS -> 72
                    ViewMode.TILES -> 90
                    else -> 80
                }
                recyclerView.post {
                    val dp = resources.displayMetrics.density
                    val availableWidth = recyclerView.width
                    val spanCount = if (availableWidth > 0) {
                        (availableWidth / (minItemWidthDp * dp).toInt()).coerceAtLeast(1)
                    } else 3
                    recyclerView.layoutManager = GridLayoutManager(this, spanCount)
                }
            }
        }
    }

    private fun showNewFolderDialog() {
        val editText = EditText(this).apply {
            hint = "New folder"
            setPadding(48, 32, 48, 16)
        }
        AlertDialog.Builder(this)
            .setTitle("New folder")
            .setView(editText)
            .setPositiveButton("Create") { _, _ ->
                val name = editText.text.toString().trim()
                if (name.isNotEmpty()) {
                    val newDir = File(currentPath, name)
                    if (newDir.mkdir()) {
                        loadDirectory(currentPath)
                    } else {
                        Toast.makeText(this, "Failed to create folder", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun loadDirectory(path: String) {
        currentPath = path
        isAtHome = false
        homeView.isVisible = false
        browserView.isVisible = true

        updatePathDisplay()

        val dir = File(path)
        if (!dir.exists() || !dir.canRead()) {
            fileAdapter.updateItems(emptyList())
            emptyView.isVisible = true
            recyclerView.isVisible = false
            statusText.text = "0 items"
            return
        }

        val files = dir.listFiles()
        if (files == null || files.isEmpty()) {
            fileAdapter.updateItems(emptyList())
            emptyView.isVisible = true
            recyclerView.isVisible = false
            statusText.text = "0 items"
            return
        }

        var items = files
            .filter { showHidden || !it.name.startsWith(".") }
            .map { FileItem.fromFile(it) }

        items = sortItems(items)

        emptyView.isVisible = items.isEmpty()
        recyclerView.isVisible = items.isNotEmpty()
        fileAdapter.updateItems(items)
        statusText.text = "${items.size} item(s)"
        applyViewMode()
    }

    private fun sortItems(items: List<FileItem>): List<FileItem> {
        return when (currentSortBy) {
            SortBy.NAME -> items.sortedWith(compareByDescending<FileItem> { it.isDirectory }.thenBy { it.name.lowercase() })
            SortBy.DATE -> items.sortedWith(compareByDescending<FileItem> { it.isDirectory }.thenByDescending { it.lastModified })
            SortBy.TYPE -> items.sortedWith(compareByDescending<FileItem> { it.isDirectory }.thenBy { it.name.substringAfterLast('.', "").lowercase() })
            SortBy.SIZE -> items.sortedWith(compareByDescending<FileItem> { it.isDirectory }.thenByDescending { it.size })
        }
    }

    private fun updatePathDisplay() {
        var displayPath = currentPath

        for ((label, rootPath) in rootPaths) {
            if (currentPath.startsWith(rootPath)) {
                val driveLetter = label.substringAfterLast('(').substringBefore(':')
                val relativePath = currentPath.removePrefix(rootPath)
                displayPath = "$driveLetter:" + relativePath.replace('/', '\\')
                if (displayPath == "$driveLetter:") displayPath = "$driveLetter:\\"
                break
            }
        }

        pathText.text = displayPath
        pathIcon.setImageResource(R.drawable.ic_folder)

        val folderName = File(currentPath).name
        titleText.text = if (rootPaths.any { it.second == currentPath }) {
            rootPaths.first { it.second == currentPath }.first
        } else {
            folderName
        }
    }

    private fun showContextMenu(item: FileItem, anchor: View) {
        // Handle app items from Desktop view
        if (item.path.startsWith("app://")) {
            val parts = item.path.removePrefix("app://").split("/", limit = 2)
            if (parts.size == 2) {
                AppUtils.launchApp(this, parts[0], parts[1])
            }
            return
        }

        val popup = PopupMenu(this, anchor)
        popup.menuInflater.inflate(R.menu.menu_file_context, popup.menu)
        popup.menu.findItem(R.id.menu_share)?.isVisible = !item.isDirectory

        popup.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                R.id.menu_open -> {
                    if (item.isDirectory) loadDirectory(item.path) else openFile(item)
                    true
                }
                R.id.menu_copy_path -> {
                    val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("path", item.path))
                    Toast.makeText(this, "Path copied", Toast.LENGTH_SHORT).show()
                    true
                }
                R.id.menu_rename -> { showRenameDialog(item); true }
                R.id.menu_delete -> { showDeleteDialog(item); true }
                R.id.menu_share -> { shareFile(item); true }
                R.id.menu_properties -> { showProperties(item); true }
                else -> false
            }
        }
        popup.show()
    }

    private fun showRenameDialog(item: FileItem) {
        val editText = EditText(this).apply {
            setText(item.name)
            selectAll()
            setPadding(48, 32, 48, 16)
        }
        AlertDialog.Builder(this)
            .setTitle("Rename")
            .setView(editText)
            .setPositiveButton("Rename") { _, _ ->
                val newName = editText.text.toString().trim()
                if (newName.isNotEmpty() && newName != item.name) {
                    val file = File(item.path)
                    val newFile = File(file.parent, newName)
                    if (file.renameTo(newFile)) {
                        loadDirectory(currentPath)
                    } else {
                        Toast.makeText(this, "Failed to rename", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showDeleteDialog(item: FileItem) {
        AlertDialog.Builder(this)
            .setTitle("Delete")
            .setMessage("Are you sure you want to delete \"${item.name}\"?")
            .setPositiveButton("Delete") { _, _ ->
                val file = File(item.path)
                val deleted = if (file.isDirectory) file.deleteRecursively() else file.delete()
                if (deleted) {
                    loadDirectory(currentPath)
                } else {
                    Toast.makeText(this, "Failed to delete", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun shareFile(item: FileItem) {
        try {
            val file = File(item.path)
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = contentResolver.getType(uri) ?: "*/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Share"))
        } catch (e: Exception) {
            Toast.makeText(this, "Cannot share this file", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showProperties(item: FileItem) {
        val file = File(item.path)
        val sdf = SimpleDateFormat("MMMM d, yyyy h:mm a", Locale.getDefault())
        val info = buildString {
            appendLine("Name: ${item.name}")
            appendLine("Type: ${if (item.isDirectory) "Folder" else file.extension.uppercase().ifEmpty { "File" }}")
            if (!item.isDirectory) {
                appendLine("Size: ${formatSizeDetailed(item.size)}")
            }
            appendLine("Location: ${file.parent}")
            appendLine("Modified: ${sdf.format(Date(item.lastModified))}")
        }
        AlertDialog.Builder(this)
            .setTitle("Properties")
            .setMessage(info)
            .setPositiveButton("OK", null)
            .show()
    }

    private fun formatSizeDetailed(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
        val index = digitGroups.coerceIn(0, units.size - 1)
        return String.format("%.2f %s (%,d bytes)", bytes / Math.pow(1024.0, index.toDouble()), units[index], bytes)
    }

    private fun openFile(item: FileItem) {
        // Handle app:// pseudo-paths from Desktop view
        if (item.path.startsWith("app://")) {
            val parts = item.path.removePrefix("app://").split("/", limit = 2)
            if (parts.size == 2) {
                AppUtils.launchApp(this, parts[0], parts[1])
            }
            return
        }

        try {
            val file = File(item.path)
            val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            val mimeType = contentResolver.getType(uri) ?: getMimeType(item.name)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Cannot open this file", Toast.LENGTH_SHORT).show()
        }
    }

    private fun getMimeType(name: String): String {
        val ext = name.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "gif" -> "image/gif"
            "mp4" -> "video/mp4"
            "mp3" -> "audio/mpeg"
            "pdf" -> "application/pdf"
            "txt" -> "text/plain"
            "doc", "docx" -> "application/msword"
            "zip" -> "application/zip"
            "apk" -> "application/vnd.android.package-archive"
            else -> "*/*"
        }
    }

    private fun hasStoragePermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = Uri.fromParts("package", packageName, null)
            }
            permissionLauncher.launch(intent)
        } else {
            requestPermissions(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE), 100)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            showHome()
        }
    }

    private fun handleBack() {
        if (currentPath == "DESKTOP_APPS") {
            showHome()
            return
        }
        val parent = File(currentPath).parentFile
        val isAtRoot = rootPaths.any { it.second == currentPath }
        if (isAtRoot) {
            showHome()
        } else if (parent != null && parent.canRead()) {
            loadDirectory(parent.absolutePath)
        } else {
            showHome()
        }
    }

    private fun setupBackHandler() {
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (isAtHome) {
                    isEnabled = false
                    finish()
                } else {
                    handleBack()
                }
            }
        })
    }

    private fun loadPreferences() {
        currentViewMode = try {
            ViewMode.valueOf(prefs.getString("view_mode", ViewMode.LIST.name) ?: ViewMode.LIST.name)
        } catch (_: Exception) { ViewMode.LIST }
        currentSortBy = try {
            SortBy.valueOf(prefs.getString("sort_by", SortBy.NAME.name) ?: SortBy.NAME.name)
        } catch (_: Exception) { SortBy.NAME }
        showHidden = prefs.getBoolean("show_hidden", false)
        showExtensions = prefs.getBoolean("show_extensions", true)
        showSidebar = prefs.getBoolean("show_sidebar", true)

        val savedWidth = prefs.getInt("sidebar_width", 0)
        if (savedWidth > 0) {
            sidePanel.post {
                val lp = sidePanel.layoutParams
                lp.width = savedWidth
                sidePanel.layoutParams = lp
            }
        }

        sidePanel.isVisible = showSidebar
        sidePanelDivider.isVisible = showSidebar
        fileAdapter.showExtensions = showExtensions
    }

    private fun savePreferences() {
        prefs.edit()
            .putString("view_mode", currentViewMode.name)
            .putString("sort_by", currentSortBy.name)
            .putBoolean("show_hidden", showHidden)
            .putBoolean("show_extensions", showExtensions)
            .putBoolean("show_sidebar", showSidebar)
            .apply()
    }
}
