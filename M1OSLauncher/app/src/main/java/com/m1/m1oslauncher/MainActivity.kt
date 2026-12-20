package com.m1.m1oslauncher

import android.app.Activity
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.ClipData
import android.view.DragEvent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.*
import android.text.Editable
import android.text.TextWatcher
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val ink = Color.rgb(27, 48, 69)
    private val muted = Color.rgb(112, 137, 158)
    private val cyan = Color.rgb(30, 185, 231)
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var search: EditText
    private lateinit var clock: TextView
    private lateinit var date: TextView
    private var showingAll = false
    private var apps: List<AppEntry> = emptyList()
    private val prefs by lazy { getSharedPreferences("m1os_launcher", MODE_PRIVATE) }

    private val clockTick = object : Runnable {
        override fun run() {
            if (::clock.isInitialized) {
                clock.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
                date.text = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
            }
            handler.postDelayed(this, 30_000)
        }
    }

    data class AppEntry(val label: String, val packageName: String, val icon: android.graphics.drawable.Drawable)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(243, 248, 252)
        window.navigationBarColor = Color.rgb(243, 248, 252)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        apps = loadApps()
        buildShell()
        showHome()
        handler.post(clockTick)
    }

    override fun onDestroy() {
        handler.removeCallbacks(clockTick)
        super.onDestroy()
    }

    private fun loadApps(): List<AppEntry> {
        val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, 0)
            .mapNotNull { info ->
                try {
                    AppEntry(info.loadLabel(packageManager).toString(), info.activityInfo.packageName, info.loadIcon(packageManager))
                } catch (_: Exception) { null }
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.toLowerCase(Locale.getDefault()) }
            .let { found ->
                val saved = prefs.getString("app_order", "")!!.split("|").filter { it.isNotBlank() }
                val rank = saved.withIndex().associate { it.value to it.index }
                found.sortedBy { rank[it.packageName] ?: Int.MAX_VALUE }
            }
    }

    private fun buildShell() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(12), dp(22), dp(10))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(245, 250, 254), Color.rgb(231, 244, 251), Color.rgb(245, 249, 253)))
        }
        setContentView(root)

        val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; orientation = LinearLayout.HORIZONTAL }
        val brand = TextView(this).apply {
            text = "M¹"; textSize = 23f; typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(38, 190, 235), Color.rgb(67, 133, 225))).apply { cornerRadius = dp(15).toFloat() }
            elevation = dp(4).toFloat()
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(42))
        }
        top.addView(brand)
        val brandText = TextView(this).apply {
            text = "  M1OS"; textSize = 18f; typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(ink)
        }
        top.addView(brandText)
        val spacer = Space(this); top.addView(spacer, LinearLayout.LayoutParams(0, 1, 1f))
        val menu = TextView(this).apply {
            text = "•••"; textSize = 22f; setTextColor(muted); gravity = Gravity.CENTER
            background = rounded(Color.WHITE, 24); layoutParams = LinearLayout.LayoutParams(dp(44), dp(42))
            setOnClickListener { showAbout() }
        }
        top.addView(menu)
        root.addView(top)

        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))

        val footer = TextView(this).apply {
            text = "M1OS  •  DIFFERENT BY DESIGN"; textSize = 9f; letterSpacing = 1.4f
            setTextColor(Color.rgb(145, 169, 187)); gravity = Gravity.CENTER
            setPadding(0, dp(7), 0, dp(2))
        }
        root.addView(footer)
    }

    private fun showHome() {
        showingAll = false
        content.removeAllViews()
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(dp(8), dp(25), dp(8), dp(22))
        }
        clock = TextView(this).apply {
            text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            textSize = 58f; letterSpacing = -1.5f; typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            setTextColor(ink); gravity = Gravity.CENTER
        }
        date = TextView(this).apply {
            text = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
            textSize = 14f; setTextColor(muted); gravity = Gravity.CENTER
        }
        hero.addView(clock); hero.addView(date)
        content.addView(hero)

        val quickPanel = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = rounded(Color.argb(225, 255, 255, 255), 20)
            elevation = dp(2).toFloat()
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        val quickItems = listOf("◈" to "Discover", "▦" to "Apps", "⚙" to "Settings")
        quickItems.forEachIndexed { index, item ->
            val tile = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; isClickable = true }
            tile.addView(TextView(this).apply { text = item.first; textSize = 21f; setTextColor(cyan); gravity = Gravity.CENTER })
            tile.addView(TextView(this).apply { text = item.second; textSize = 10f; setTextColor(muted); gravity = Gravity.CENTER; setPadding(0, dp(3), 0, 0) })
            tile.setOnClickListener {
                when (index) {
                    0 -> showAbout()
                    1 -> showDrawer()
                    else -> try { startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) } catch (_: Exception) {}
                }
            }
            quickPanel.addView(tile, LinearLayout.LayoutParams(0, dp(48), 1f))
        }
        content.addView(quickPanel, LinearLayout.LayoutParams(-1, dp(72)).apply { bottomMargin = dp(16) })

        search = EditText(this).apply {
            hint = "Search apps"; textSize = 15f; singleLine = true
            setTextColor(ink); setHintTextColor(muted)
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setPadding(dp(18), 0, dp(18), 0)
            background = rounded(Color.WHITE, 28)
            elevation = dp(3).toFloat()
        }
        content.addView(search, LinearLayout.LayoutParams(-1, dp(50)).apply { bottomMargin = dp(22) })
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                if (!s.isNullOrBlank()) showAppGrid(s.toString(), false) else showHomeGrid()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        showHomeGrid()
    }

    private fun showHomeGrid() {
        // Keep the search field and hero; replace only the app section below it.
        while (content.childCount > 3) content.removeViewAt(3)
        val titleRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        titleRow.addView(TextView(this).apply { text = "YOUR APPS"; textSize = 11f; letterSpacing = 1.5f; setTextColor(muted) }, LinearLayout.LayoutParams(0, -2, 1f))
        titleRow.addView(TextView(this).apply {
            text = "ALL APPS  →"; textSize = 11f; letterSpacing = 1f; setTextColor(cyan)
            setOnClickListener { showDrawer() }
        })
        content.addView(titleRow)
        val grid = appGrid(apps.take(8))
        content.addView(grid, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
    }

    private fun showAppGrid(query: String, drawer: Boolean) {
        while (content.childCount > 3) content.removeViewAt(3)
        val matches = apps.filter { it.label.contains(query, true) }.take(24)
        content.addView(appGrid(matches), LinearLayout.LayoutParams(-1, -1))
    }

    private fun showDrawer() {
        showingAll = true
        content.removeAllViews()
        val heading = TextView(this).apply {
            text = "All applications"; textSize = 26f; typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(ink); setPadding(0, dp(24), 0, dp(16))
        }
        content.addView(heading)
        val drawerSearch = EditText(this).apply {
            hint = "Find an app"; textSize = 15f; singleLine = true; setTextColor(ink); setHintTextColor(muted)
            setPadding(dp(18), 0, dp(18), 0); background = rounded(Color.WHITE, 25)
        }
        content.addView(drawerSearch, LinearLayout.LayoutParams(-1, dp(48)).apply { bottomMargin = dp(16) })
        val scroll = ScrollView(this)
        val holder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(holder)
        fun render(q: String) {
            holder.removeAllViews()
            val filtered = apps.filter { it.label.contains(q, true) }
            holder.addView(appGrid(filtered))
        }
        render("")
        drawerSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { render(s?.toString() ?: "") }
            override fun afterTextChanged(s: Editable?) {}
        })
        content.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        scroll.alpha = 0f
        scroll.translationY = dp(18).toFloat()
        scroll.animate().alpha(1f).translationY(0f).setDuration(220).start()
        val back = TextView(this).apply {
            text = "←  HOME"; textSize = 12f; letterSpacing = 1f; setTextColor(cyan)
            setPadding(0, dp(14), 0, dp(6)); setOnClickListener { showHome() }
        }
        content.addView(back)
    }

    @Suppress("DEPRECATION")
    private fun appGrid(items: List<AppEntry>): GridLayout {
        val grid = GridLayout(this).apply { columnCount = 4; useDefaultMargins = false }
        items.forEach { app ->
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                setPadding(dp(3), dp(10), dp(3), dp(12))
                setOnClickListener { launch(app) }
                setOnLongClickListener {
                    val clip = ClipData.newPlainText("m1os-app", app.packageName)
                    startDrag(clip, View.DragShadowBuilder(this), app.packageName, 0)
                    true
                }
                setOnDragListener { target, event ->
                    when (event.action) {
                        DragEvent.ACTION_DRAG_STARTED -> true
                        DragEvent.ACTION_DRAG_ENTERED -> { target.alpha = 0.55f; true }
                        DragEvent.ACTION_DRAG_EXITED -> { target.alpha = 1f; true }
                        DragEvent.ACTION_DROP -> {
                            target.alpha = 1f
                            val from = event.localState as? String
                            if (from != null && from != app.packageName) {
                                val order = apps.map { it.packageName }.toMutableList()
                                order.remove(from)
                                val targetIndex = order.indexOf(app.packageName).coerceAtLeast(0)
                                order.add(targetIndex, from)
                                prefs.edit().putString("app_order", order.joinToString("|")).apply()
                                apps = apps.sortedBy { order.indexOf(it.packageName) }
                                if (showingAll) showDrawer() else showHome()
                            }
                            true
                        }
                        DragEvent.ACTION_DRAG_ENDED -> { target.alpha = 1f; true }
                        else -> true
                    }
                }
            }
            val icon = ImageView(this).apply { setImageDrawable(app.icon); scaleType = ImageView.ScaleType.FIT_CENTER }
            cell.addView(icon, LinearLayout.LayoutParams(dp(48), dp(48)))
            val label = TextView(this).apply {
                text = app.label; textSize = 11f; setTextColor(ink); gravity = Gravity.CENTER
                maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(0, dp(7), 0, 0)
            }
            cell.addView(label, LinearLayout.LayoutParams(-1, -2))
            grid.addView(cell, GridLayout.LayoutParams().apply {
                width = 0; height = dp(88); columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            })
        }
        if (items.isEmpty()) {
            val empty = TextView(this).apply { text = "No apps found"; setTextColor(muted); gravity = Gravity.CENTER; setPadding(0, dp(24), 0, dp(24)) }
            grid.addView(empty, GridLayout.LayoutParams().apply { width = dp(300); height = dp(80) })
        }
        return grid
    }

    private fun launch(app: AppEntry) {
        try {
            val launchIntent = packageManager.getLaunchIntentForPackage(app.packageName)
            if (launchIntent != null) startActivity(launchIntent)
        } catch (_: Exception) { Toast.makeText(this, "Unable to open ${app.label}", Toast.LENGTH_SHORT).show() }
    }

    private fun showAbout() {
        android.app.AlertDialog.Builder(this)
            .setTitle("M1OS Launcher")
            .setMessage("M1OS Launcher 1.1\nGlass-blue home interface with app search, animated drawer, quick actions and draggable app icons.\n\nLong-press an app and drag it onto another icon to change its position. Your layout is saved automatically.\n\nDesigned for Android 7.0 and newer.")
            .setPositiveButton("OK", null).show()
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), Color.argb(28, 73, 143, 180))
    }
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density + 0.5f).toInt()
}
