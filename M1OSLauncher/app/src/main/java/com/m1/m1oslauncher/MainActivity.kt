package com.m1.m1oslauncher

import android.app.Activity
import android.app.ActivityOptions
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.content.ClipData
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.DragEvent
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.*
import android.text.Editable
import android.text.TextWatcher
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val themeId get() = prefs.getInt("theme_id", 0)
    private val ink get() = if (themeId == 1) Color.rgb(235, 244, 252) else Color.rgb(25, 45, 65)
    private val muted get() = if (themeId == 1) Color.rgb(158, 181, 201) else Color.rgb(112, 137, 158)
    private val cyan get() = if (themeId == 1) Color.rgb(74, 205, 244) else Color.rgb(30, 185, 231)
    private val surface get() = if (themeId == 1) Color.rgb(34, 54, 74) else Color.WHITE
    private fun pageBackground() = if (themeId == 1)
        intArrayOf(Color.rgb(13, 27, 43), Color.rgb(20, 43, 64), Color.rgb(13, 27, 43))
    else intArrayOf(Color.rgb(246, 250, 254), Color.rgb(231, 244, 251), Color.rgb(244, 249, 253))
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var clock: TextView
    private lateinit var date: TextView
    private var showingAll = false
    private var apps: List<AppEntry> = emptyList()
    private val prefs by lazy { getSharedPreferences("m1os_launcher", MODE_PRIVATE) }

    data class AppEntry(val label: String, val packageName: String, val icon: android.graphics.drawable.Drawable)

    private val clockTick = object : Runnable {
        override fun run() {
            if (::clock.isInitialized) {
                val now = Date()
                val calendar = java.util.Calendar.getInstance().apply { time = now }
                val hour24 = calendar.get(java.util.Calendar.HOUR_OF_DAY)
                val minute = calendar.get(java.util.Calendar.MINUTE)
                val use24Hour = when (prefs.getInt("clock_mode", -1)) {
                    0 -> false
                    1 -> true
                    else -> android.text.format.DateFormat.is24HourFormat(this@MainActivity)
                }
                val timeText = if (use24Hour) {
                    String.format(Locale.US, "%02d:%02d", hour24, minute)
                } else {
                    val hour12 = (hour24 % 12).let { if (it == 0) 12 else it }
                    val suffix = if (hour24 < 12) " AM" else " PM"
                    String.format(Locale.US, "%d:%02d%s", hour12, minute, suffix)
                }
                clock.text = "\u2066$timeText\u2069"
                date.text = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(now)
            }
            handler.postDelayed(this, 15_000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val darkTheme = themeId == 1
        window.statusBarColor = if (darkTheme) Color.rgb(13, 27, 43) else Color.rgb(244, 249, 253)
        window.navigationBarColor = if (darkTheme) Color.rgb(13, 27, 43) else Color.rgb(244, 249, 253)
        window.decorView.systemUiVisibility = if (darkTheme) 0 else
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        apps = loadApps()
        buildShell()
        showHome()
        handler.post(clockTick)
    }

    override fun onResume() {
        super.onResume()
        // Never let the drawer search field reopen the keyboard after returning from an app.
        if (::root.isInitialized) {
            root.clearFocus()
            currentFocus?.clearFocus()
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                .hideSoftInputFromWindow(root.windowToken, 0)
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(clockTick)
        super.onDestroy()
    }

    private fun loadApps(): List<AppEntry> {
        val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val found = packageManager.queryIntentActivities(intent, 0)
            .mapNotNull { info ->
                try {
                    AppEntry(info.loadLabel(packageManager).toString(),
                        info.activityInfo.packageName, info.loadIcon(packageManager))
                } catch (_: Exception) { null }
            }
            .distinctBy { it.packageName }
        val saved = prefs.getString("app_order", "")!!.split("|").filter { it.isNotBlank() }
        val rank = saved.withIndex().associate { it.value to it.index }
        return if (prefs.getBoolean("sort_alpha", false)) {
            found.sortedBy { it.label.toLowerCase(Locale.getDefault()) }
        } else {
            found.sortedWith(compareBy<AppEntry> { rank[it.packageName] ?: Int.MAX_VALUE }
                .thenBy { it.label.toLowerCase(Locale.getDefault()) })
        }
    }

    private fun buildShell() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(14), dp(22), dp(12))
            isFocusableInTouchMode = true
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR, pageBackground())
        }
        setContentView(root)

        val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val brand = TextView(this).apply {
            text = "M¹"; textSize = 23f; typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(cyan, Color.rgb(67, 133, 225))).apply { cornerRadius = dp(15).toFloat() }
            elevation = dp(4).toFloat()
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(42))
        }
        top.addView(brand)
        top.addView(TextView(this).apply {
            text = "  M1OS"; textSize = 18f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(ink)
        })
        top.addView(Space(this), LinearLayout.LayoutParams(0, 1, 1f))
        top.addView(TextView(this).apply {
            text = "•••"; textSize = 22f; setTextColor(muted); gravity = Gravity.CENTER
            background = rounded(surface, 24)
            layoutParams = LinearLayout.LayoutParams(dp(44), dp(42))
            setOnClickListener { showAbout() }
        })
        root.addView(top)

        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))

        root.addView(TextView(this).apply {
            text = "M1OS  •  DIFFERENT BY DESIGN"; textSize = 9f; letterSpacing = 1.5f
            setTextColor(Color.rgb(145, 169, 187)); gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(2))
        })
    }

    private fun showHome() {
        showingAll = false
        content.removeAllViews()

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(42), dp(8), dp(36))
        }
        clock = TextView(this).apply {
            textSize = 68f; letterSpacing = -2f
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            setTextColor(ink); gravity = Gravity.CENTER
            // Keep the numeric time left-to-right even when the device uses an RTL locale.
            textDirection = View.TEXT_DIRECTION_LTR
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        date = TextView(this).apply {
            textSize = 14f; setTextColor(muted); gravity = Gravity.CENTER
            setPadding(0, dp(2), 0, 0)
        }
        hero.addView(clock)
        hero.addView(date)
        content.addView(hero, LinearLayout.LayoutParams(-1, 0, 1.1f))

        val section = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        section.addView(TextView(this).apply {
            text = "FAVOURITES"; textSize = 11f; letterSpacing = 1.8f
            setTextColor(muted)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        section.addView(TextView(this).apply {
            text = "EDIT ORDER  ↕"; textSize = 10f; letterSpacing = 0.8f
            setTextColor(cyan)
        })
        content.addView(section, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(8)
        })

        val favourites = appGrid(apps.take(8))
        favourites.background = rounded(if (themeId == 1) Color.rgb(34, 54, 74) else Color.argb(220, 255, 255, 255), 22)
        favourites.setPadding(dp(5), dp(5), dp(5), dp(5))
        content.addView(favourites, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(16)
        })

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        actions.addView(actionTile("▦", "All apps") { showDrawer() },
            LinearLayout.LayoutParams(0, dp(64), 1f))
        actions.addView(actionTile("⚙", "Settings") {
            showLauncherSettings()
        }, LinearLayout.LayoutParams(0, dp(64), 1f))
        content.addView(actions)
        // Layered home entrance: clock first, then favourites and dock.
        hero.alpha = 0f
        hero.translationY = dp(18).toFloat()
        hero.scaleX = 0.97f
        hero.scaleY = 0.97f
        hero.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f)
            .setDuration(520).setInterpolator(DecelerateInterpolator(1.7f)).start()
        favourites.alpha = 0f
        favourites.translationY = dp(24).toFloat()
        favourites.scaleX = 0.96f
        favourites.scaleY = 0.96f
        favourites.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f)
            .setStartDelay(110).setDuration(420)
            .setInterpolator(OvershootInterpolator(0.75f)).start()
        actions.alpha = 0f
        actions.translationY = dp(18).toFloat()
        actions.animate().alpha(1f).translationY(0f).setStartDelay(190)
            .setDuration(360).setInterpolator(DecelerateInterpolator()).start()
    }

    private fun actionTile(symbol: String, label: String, action: () -> Unit): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            isClickable = true
            addView(TextView(context).apply {
                text = symbol; textSize = 22f; setTextColor(cyan); gravity = Gravity.CENTER
            })
            addView(TextView(context).apply {
                text = label; textSize = 11f; setTextColor(muted); gravity = Gravity.CENTER
            })
            setOnClickListener { action() }
        }
    }

    private fun showDrawer() {
        showingAll = true
        content.removeAllViews()
        val heading = TextView(this).apply {
            text = "Applications"; textSize = 28f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(ink); setPadding(0, dp(25), 0, dp(18))
        }
        content.addView(heading)
        val drawerSearch = EditText(this).apply {
            hint = "Search applications"; textSize = 15f
            setSingleLine(true); setTextColor(ink); setHintTextColor(muted)
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setPadding(dp(18), 0, dp(18), 0)
            background = rounded(surface, 25)
            isFocusableInTouchMode = true
        }
        content.addView(drawerSearch, LinearLayout.LayoutParams(-1, dp(48)).apply {
            bottomMargin = dp(14)
        })
        val scroll = ScrollView(this)
        val holder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(holder)
        fun render(query: String) {
            holder.removeAllViews()
            holder.addView(appGrid(apps.filter {
                it.label.contains(query, true) || it.packageName.contains(query, true)
            }))
        }
        render("")
        drawerSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                render(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        content.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        val back = TextView(this).apply {
            text = "←  HOME"; textSize = 12f; letterSpacing = 1.2f
            setTextColor(cyan); setPadding(0, dp(14), 0, dp(8))
            setOnClickListener { hideKeyboard(); showHome() }
        }
        content.addView(back)
        content.alpha = 0f
        content.translationY = dp(26).toFloat()
        content.scaleX = 0.985f
        content.scaleY = 0.985f
        content.animate().alpha(1f).translationY(0f).scaleX(1f).scaleY(1f)
            .setDuration(340).setInterpolator(DecelerateInterpolator(1.5f)).start()
    }

    private fun appGrid(items: List<AppEntry>): GridLayout {
        val columns = if (resources.configuration.screenWidthDp >= 600) 5 else 4
        val grid = GridLayout(this).apply { columnCount = columns; useDefaultMargins = false }
        items.forEach { app ->
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                setPadding(dp(3), dp(9), dp(3), dp(9))
                isClickable = true
                setOnClickListener { launch(app, this) }
                setOnTouchListener { view, event ->
                    when (event.action) {
                        android.view.MotionEvent.ACTION_DOWN -> {
                            view.animate().scaleX(0.91f).scaleY(0.91f).alpha(0.82f)
                                .setDuration(90).start()
                        }
                        android.view.MotionEvent.ACTION_UP,
                        android.view.MotionEvent.ACTION_CANCEL -> {
                            view.animate().scaleX(1f).scaleY(1f).alpha(1f)
                                .setDuration(190).setInterpolator(OvershootInterpolator(1.4f)).start()
                        }
                    }
                    false
                }
                setOnLongClickListener {
                    val clip = ClipData.newPlainText("m1os-app", app.packageName)
                    @Suppress("DEPRECATION")
                    startDrag(clip, View.DragShadowBuilder(this), app.packageName, 0)
                    true
                }
                setOnDragListener { target, event ->
                    when (event.action) {
                        DragEvent.ACTION_DRAG_STARTED -> true
                        DragEvent.ACTION_DRAG_ENTERED -> { target.alpha = 0.5f; true }
                        DragEvent.ACTION_DRAG_EXITED -> { target.alpha = 1f; true }
                        DragEvent.ACTION_DROP -> {
                            target.alpha = 1f
                            val from = event.localState as? String
                            if (from != null && from != app.packageName) {
                                val order = apps.map { it.packageName }.toMutableList()
                                order.remove(from)
                                val index = order.indexOf(app.packageName).coerceAtLeast(0)
                                order.add(index, from)
                                prefs.edit().putString("app_order", order.joinToString("|"))
                                    .putBoolean("sort_alpha", false).apply()
                                apps = loadApps()
                                if (showingAll) showDrawer() else showHome()
                            }
                            true
                        }
                        DragEvent.ACTION_DRAG_ENDED -> { target.alpha = 1f; true }
                        else -> true
                    }
                }
            }
            cell.addView(ImageView(this).apply {
                setImageDrawable(app.icon); scaleType = ImageView.ScaleType.FIT_CENTER
            }, LinearLayout.LayoutParams(dp(46), dp(46)))
            cell.addView(TextView(this).apply {
                text = app.label; textSize = 11f; setTextColor(ink); gravity = Gravity.CENTER
                maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(0, dp(6), 0, 0)
            }, LinearLayout.LayoutParams(-1, -2))
            grid.addView(cell, GridLayout.LayoutParams().apply {
                width = 0; height = dp(82)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            })
            // Small stagger on the first rows; keep large app drawers responsive.
            if (items.indexOf(app) < 20) {
                cell.alpha = 0f
                cell.translationY = dp(13).toFloat()
                cell.animate().alpha(1f).translationY(0f)
                    .setStartDelay((items.indexOf(app) * 22L).coerceAtMost(330L))
                    .setDuration(300).setInterpolator(DecelerateInterpolator(1.4f)).start()
            }
        }
        if (items.isEmpty()) {
            grid.addView(TextView(this).apply {
                text = "No applications found"; setTextColor(muted); gravity = Gravity.CENTER
                setPadding(0, dp(24), 0, dp(24))
            }, GridLayout.LayoutParams().apply { width = dp(280); height = dp(70) })
        }
        return grid
    }

    private fun launch(app: AppEntry, source: View) {
        hideKeyboard()
        try {
            packageManager.getLaunchIntentForPackage(app.packageName)?.let { intent ->
                val options = ActivityOptions.makeScaleUpAnimation(
                    source, 0, 0, source.width.coerceAtLeast(dp(48)),
                    source.height.coerceAtLeast(dp(48))
                )
                startActivity(intent, options.toBundle())
            }
        } catch (_: Exception) {
            Toast.makeText(this, "Unable to open app", Toast.LENGTH_SHORT).show()
        }
    }

    private fun hideKeyboard() {
        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
            .hideSoftInputFromWindow(root.windowToken, 0)
        currentFocus?.clearFocus()
    }

    private fun showLauncherSettings() {
        val options = arrayOf(
            "Appearance: " + (if (themeId == 1) "Midnight glass" else "Glass blue"),
            "Clock format",
            "App sorting: " + (if (prefs.getBoolean("sort_alpha", false)) "A–Z" else "Custom order"),
            "Refresh installed apps",
            "Reset app order",
            "About M1OS Launcher",
            "Android system settings"
        )
        android.app.AlertDialog.Builder(this)
            .setTitle("M1OS Settings")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> android.app.AlertDialog.Builder(this)
                        .setTitle("Appearance")
                        .setSingleChoiceItems(arrayOf("Glass blue", "Midnight glass"), themeId) { dialog, choice ->
                            prefs.edit().putInt("theme_id", choice).apply()
                            dialog.dismiss()
                            recreate()
                        }.setNegativeButton("Cancel", null).show()
                    1 -> {
                        val current = prefs.getInt("clock_mode", -1)
                        val selected = when (current) { 0 -> 2; 1 -> 1; else -> 0 }
                        val labels = arrayOf("Use device setting", "24-hour", "12-hour")
                        android.app.AlertDialog.Builder(this)
                            .setTitle("Clock format")
                            .setSingleChoiceItems(labels, selected) { dialog, choice ->
                                prefs.edit().putInt("clock_mode", when (choice) { 1 -> 1; 2 -> 0; else -> -1 }).apply()
                                dialog.dismiss()
                                handler.removeCallbacks(clockTick)
                                handler.post(clockTick)
                            }.setNegativeButton("Cancel", null).show()
                    }
                    2 -> {
                        val alphabetical = !prefs.getBoolean("sort_alpha", false)
                        prefs.edit().putBoolean("sort_alpha", alphabetical).apply()
                        apps = loadApps()
                        if (showingAll) showDrawer() else showHome()
                    }
                    3 -> {
                        apps = loadApps()
                        Toast.makeText(this, "App list refreshed", Toast.LENGTH_SHORT).show()
                        if (showingAll) showDrawer() else showHome()
                    }
                    4 -> android.app.AlertDialog.Builder(this)
                        .setTitle("Reset app order?")
                        .setMessage("This will restore the default alphabetical app order.")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Reset") { _, _ ->
                            prefs.edit().remove("app_order").putBoolean("sort_alpha", true).apply()
                            apps = loadApps()
                            if (showingAll) showDrawer() else showHome()
                        }.show()
                    5 -> showAbout()
                    6 -> try {
                        startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
                    } catch (_: Exception) {
                        Toast.makeText(this, "Unable to open Android Settings", Toast.LENGTH_SHORT).show()
                    }
                }
            }.setNegativeButton("Close", null).show()
    }

    private fun showAbout() {
        android.app.AlertDialog.Builder(this)
            .setTitle("M1OS Launcher 1.4")
            .setMessage("An experimental M1OS home screen for Android.\n\nFeatures: live clock, favourites, app search, saved app ordering, animated transitions and appearance settings.\n\nLong-press an app and drag it onto another icon to change its position.\n\nDesigned for Android 7.0 and newer.")
            .setPositiveButton("OK", null).show()
    }

    private fun rounded(color: Int, radius: Int): GradientDrawable = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), Color.argb(28, 73, 143, 180))
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()
}