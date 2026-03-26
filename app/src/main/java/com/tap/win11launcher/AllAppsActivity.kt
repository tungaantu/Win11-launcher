package com.tap.win11launcher

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class AllAppsActivity : AppCompatActivity() {

    private lateinit var adapter: AllAppsAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_all_apps)

        val btnBack = findViewById<ImageView>(R.id.btnBack)
        val searchBar = findViewById<EditText>(R.id.allAppsSearch)
        val recyclerView = findViewById<RecyclerView>(R.id.allAppsList)

        val apps = AppUtils.getInstalledApps(this)

        adapter = AllAppsAdapter(apps,
            onAppClick = { app ->
                AppUtils.launchApp(this, app.packageName, app.activityName)
            },
            onAppLongClick = { app, view ->
                showAppContextMenu(app, view)
            }
        )

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        btnBack.setOnClickListener { finish() }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                overrideActivityTransition(Activity.OVERRIDE_TRANSITION_CLOSE, 0, android.R.anim.fade_out)
                finish()
            }
        })

        searchBar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                adapter.filter(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun showAppContextMenu(app: AppInfo, anchor: View) {
        val popup = PopupMenu(this, anchor)
        popup.menu.add(0, 1, 0, "Open")
        popup.menu.add(0, 2, 1, "Pin to taskbar")
        popup.menu.add(0, 3, 2, "Create desktop shortcut")
        popup.menu.add(0, 4, 3, "App info")
        popup.menu.add(0, 5, 4, "Uninstall")
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> AppUtils.launchApp(this, app.packageName, app.activityName)
                2 -> addToTaskbar(app)
                3 -> addDesktopShortcut(app)
                4 -> openAppInfo(app)
                5 -> uninstallApp(app)
            }
            true
        }
        popup.show()
    }

    private fun addToTaskbar(app: AppInfo) {
        val prefs = getSharedPreferences("win11_prefs", MODE_PRIVATE)
        val current = prefs.getStringSet("taskbar_pins", emptySet())?.toMutableSet() ?: mutableSetOf()
        val entry = "${app.packageName}|${app.activityName}"
        if (current.add(entry)) {
            prefs.edit().putStringSet("taskbar_pins", current).apply()
            Toast.makeText(this, "${app.label} pinned to taskbar", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "${app.label} already on taskbar", Toast.LENGTH_SHORT).show()
        }
    }

    private fun addDesktopShortcut(app: AppInfo) {
        val prefs = getSharedPreferences("win11_prefs", MODE_PRIVATE)
        val current = prefs.getStringSet("desktop_shortcuts", emptySet())?.toMutableSet() ?: mutableSetOf()
        val entry = "${app.packageName}|${app.activityName}"
        if (current.add(entry)) {
            prefs.edit().putStringSet("desktop_shortcuts", current).apply()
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
}
