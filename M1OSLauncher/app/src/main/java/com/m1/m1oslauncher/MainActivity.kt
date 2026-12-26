package com.m1.m1oslauncher

import android.app.Activity
import android.app.ActivityOptions
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.DragEvent
import android.view.Gravity
import android.view.View
import android.view.animation.DecelerateInterpolator
import android.view.animation.OvershootInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.*
import android.text.Editable
import android.text.TextWatcher
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val themeId get() = prefs.getInt("theme_id", 0)
    private val dark get() = themeId == 1
    private val ink get() = if (dark) Color.rgb(239, 247, 255) else Color.rgb(22, 43, 64)
    private val muted get() = if (dark) Color.rgb(157, 184, 207) else Color.rgb(105, 132, 155)
    private val cyan get() = if (dark) Color.rgb(88, 213, 255) else Color.rgb(0, 164, 220)
    private val panel get() = if (dark) Color.rgb(27, 49, 70) else Color.WHITE
    private val prefs by lazy { getSharedPreferences("m1os_launcher", MODE_PRIVATE) }
    private lateinit var root: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var dockView: View
    private lateinit var headerView: View
    private var screen = 0
    private var deskMenuOpen = false
    private var apps: List<AppEntry> = emptyList()
    private var clockView: TextView? = null
    private var dateView: TextView? = null
    private val clockHandler = Handler(Looper.getMainLooper())
    private val clockTick = object : Runnable {
        override fun run() {
            clockView?.text = currentTime()
            dateView?.text = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
            clockHandler.postDelayed(this, 15_000)
        }
    }

    data class AppEntry(val label: String, val packageName: String, val icon: android.graphics.drawable.Drawable)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applySystemBars()
        window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        apps = loadApps()
        buildShell()
        showHome()
        clockHandler.post(clockTick)
    }

    override fun onDestroy() {
        clockHandler.removeCallbacks(clockTick)
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        if (::root.isInitialized) {
            root.clearFocus()
            currentFocus?.clearFocus()
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                .hideSoftInputFromWindow(root.windowToken, 0)
            if (screen == 0) refreshDashboardCards()
            else if (screen == 4) {
                content.alpha = 0.82f
                content.scaleX = 0.985f
                content.scaleY = 0.985f
                content.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(260)
                    .setInterpolator(DecelerateInterpolator(1.4f)).start()
            }
        }
    }

    private fun applySystemBars() {
        window.statusBarColor = if (dark) Color.rgb(10, 25, 42) else Color.rgb(229, 243, 251)
        window.navigationBarColor = if (dark) Color.rgb(10, 25, 42) else Color.rgb(229, 243, 251)
        window.decorView.systemUiVisibility = if (dark) 0 else
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
    }

    private fun loadApps(): List<AppEntry> {
        val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        val found = packageManager.queryIntentActivities(intent, 0).mapNotNull { info ->
            try {
                AppEntry(info.loadLabel(packageManager).toString(),
                    info.activityInfo.packageName, info.loadIcon(packageManager))
            } catch (_: Exception) { null }
        }.distinctBy { it.packageName }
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
            setPadding(dp(18), dp(10), dp(18), dp(8))
            isFocusableInTouchMode = true
            background = pageBackground()
        }
        setContentView(root)

        val top = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(2), 0, dp(10))
        }
        val logo = TextView(this).apply {
            text = "M¹"
            textSize = 21f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(38, 199, 239), Color.rgb(54, 105, 211))).apply {
                cornerRadius = dp(15).toFloat()
            }
            elevation = dp(5).toFloat()
            layoutParams = LinearLayout.LayoutParams(dp(46), dp(42))
        }
        top.addView(logo)
        top.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), 0, 0, 0)
            addView(label("M1OS", 17f, ink, true))
            addView(label("DIFFERENT BY DESIGN", 8f, muted, false).apply { letterSpacing = 1.2f })
        })
        top.addView(Space(this), LinearLayout.LayoutParams(0, 1, 1f))
        top.addView(topButton("⌘") { showControlCenter() })
        top.addView(topButton("⋯") { showLauncherSettings() })
        headerView = top
        root.addView(headerView)

        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; clipChildren = false }
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        dockView = buildDock()
        root.addView(dockView, LinearLayout.LayoutParams(-1, dp(66)))
    }

    private fun buildDock(): View {
        val dock = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            orientation = LinearLayout.HORIZONTAL
            background = rounded(if (dark) Color.rgb(24, 45, 65) else Color.argb(235, 255, 255, 255), 24)
            elevation = dp(5).toFloat()
            setPadding(dp(5), dp(4), dp(5), dp(4))
        }
        dock.addView(dockItem("⌂", "Home") { showHome() }, LinearLayout.LayoutParams(0, -1, 1f))
        dock.addView(dockItem("▦", "Apps") { showDrawer() }, LinearLayout.LayoutParams(0, -1, 1f))
        dock.addView(dockItem("⌘", "Control") { showControlCenter() }, LinearLayout.LayoutParams(0, -1, 1f))
        dock.addView(dockItem("⚙", "Settings") { showLauncherSettings() }, LinearLayout.LayoutParams(0, -1, 1f))
        return dock
    }

    private fun dockItem(symbol: String, title: String, action: () -> Unit): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            addView(label(symbol, 21f, cyan, true).apply { gravity = Gravity.CENTER })
            addView(label(title, 9f, muted, false).apply { gravity = Gravity.CENTER })
            setOnClickListener { action() }
            setOnTouchListener { v, e ->
                if (e.action == android.view.MotionEvent.ACTION_DOWN)
                    v.animate().scaleX(.9f).scaleY(.9f).setDuration(80).start()
                if (e.action == android.view.MotionEvent.ACTION_UP || e.action == android.view.MotionEvent.ACTION_CANCEL)
                    v.animate().scaleX(1f).scaleY(1f).setDuration(180).setInterpolator(OvershootInterpolator()).start()
                false
            }
        }

    private fun showHome() {
        restoreLauncherChrome()
        screen = 0
        dockView.visibility = View.VISIBLE
        content.removeAllViews()
        val scroll = ScrollView(this).apply { clipToPadding = false; overScrollMode = View.OVER_SCROLL_NEVER }
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(5), 0, dp(18))
        }
        scroll.addView(page)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = heroBackground()
            setPadding(dp(18), dp(24), dp(18), dp(22))
        }
        hero.addView(label("YOUR SPACE. YOUR RULES.", 9f, cyan, true).apply {
            letterSpacing = 2f; gravity = Gravity.CENTER
        })
        val time = label(currentTime(), 58f, ink, false).apply {
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            gravity = Gravity.CENTER
            textDirection = View.TEXT_DIRECTION_LTR
            letterSpacing = -1.5f
        }
        clockView = time
        hero.addView(time)
        val dateText = label(SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date()),
            14f, muted, false).apply { gravity = Gravity.CENTER }
        dateView = dateText
        hero.addView(dateText)
        hero.addView(label("M1OS  •  MOBILE EXPERIENCE", 8f, muted, true).apply {
            gravity = Gravity.CENTER; letterSpacing = 1.5f
            setPadding(0, dp(12), 0, 0)
        })
        page.addView(hero, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(13) })

        val search = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(panel, 19)
            elevation = dp(2).toFloat()
            setPadding(dp(16), 0, dp(14), 0)
            isClickable = true
            addView(label("⌕", 25f, cyan, false))
            addView(label("Search apps and packages", 13f, muted, false).apply {
                setPadding(dp(12), 0, 0, 0)
            })
            addView(Space(this@MainActivity), LinearLayout.LayoutParams(0, 1, 1f))
            addView(label("↗", 18f, cyan, true))
            setOnClickListener { showDrawer() }
        }
        page.addView(search, LinearLayout.LayoutParams(-1, dp(52)).apply { bottomMargin = dp(14) })

        val glanceTitle = sectionTitle("AT A GLANCE", "LIVE DEVICE")
        page.addView(glanceTitle, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        val glance = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        glance.addView(infoCard("◉", "BATTERY", batteryText(), "Device power") ,
            LinearLayout.LayoutParams(0, dp(94), 1f).apply { rightMargin = dp(6) })
        glance.addView(infoCard("◇", "M1OS MODE", if (dark) "Midnight" else "Glass Blue", "Launcher theme"),
            LinearLayout.LayoutParams(0, dp(94), 1f).apply { leftMargin = dp(6) })
        page.addView(glance, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(17) })

        page.addView(sectionTitle("FAVOURITES", "HOLD & DRAG TO REORDER"),
            LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(7) })
        val fav = appGrid(apps.take(8), true)
        fav.background = rounded(panel, 22)
        fav.setPadding(dp(5), dp(5), dp(5), dp(5))
        page.addView(fav, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) })

        val feature = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rounded(if (dark) Color.rgb(26, 67, 91) else Color.rgb(220, 244, 253), 20)
            setPadding(dp(15), dp(12), dp(12), dp(12))
        }
        feature.addView(LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL
            addView(label("M1OS EXPERIENCE", 10f, cyan, true).apply { letterSpacing = 1.4f })
            addView(label("A different way to use Android.", 13f, ink, true).apply {
                setPadding(0, dp(4), 0, 0)
            })
            addView(label("Personalise your space and explore.", 10f, muted, false).apply {
                setPadding(0, dp(3), 0, 0)
            })
        }, LinearLayout.LayoutParams(0, -2, 1f))
        feature.addView(label("✦", 29f, cyan, true))
        page.addView(feature)

        content.addView(scroll, LinearLayout.LayoutParams(-1, -1))
        animateIn(hero, 0)
        animateIn(search, 70)
        animateIn(glance, 120)
        animateIn(fav, 170)
        animateIn(feature, 220)
    }

    private fun refreshDashboardCards() {
        // Rebuild on return so the battery and theme cards stay current.
        if (screen == 0) showHome()
    }

    private fun showDrawer() {
        restoreLauncherChrome()
        screen = 1
        dockView.visibility = View.VISIBLE
        content.removeAllViews()
        val page = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val heading = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                addView(label("App library", 27f, ink, true))
                addView(label(apps.size.toString() + " installed applications", 11f, muted, false))
            }, LinearLayout.LayoutParams(0, -2, 1f))
            addView(topButton("↻") {
                apps = loadApps()
                showDrawer()
                Toast.makeText(this@MainActivity, "Apps refreshed", Toast.LENGTH_SHORT).show()
            })
        }
        page.addView(heading, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(12); bottomMargin = dp(14)
        })
        val search = EditText(this).apply {
            hint = "Search apps or package names"
            textSize = 14f
            setSingleLine(true)
            setTextColor(ink); setHintTextColor(muted)
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setPadding(dp(16), 0, dp(16), 0)
            background = rounded(panel, 18)
            isFocusableInTouchMode = true
        }
        page.addView(search, LinearLayout.LayoutParams(-1, dp(50)).apply { bottomMargin = dp(12) })
        val scroll = ScrollView(this).apply { overScrollMode = View.OVER_SCROLL_NEVER }
        val holder = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(holder)
        fun render(query: String) {
            holder.removeAllViews()
            val filtered = apps.filter { it.label.contains(query, true) || it.packageName.contains(query, true) }
            holder.addView(appGrid(filtered, false))
            if (filtered.isEmpty()) holder.addView(label("No matching apps", 13f, muted, false).apply {
                gravity = Gravity.CENTER; setPadding(0, dp(30), 0, dp(30))
            })
        }
        render("")
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { render(s?.toString() ?: "") }
            override fun afterTextChanged(s: Editable?) {}
        })
        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        content.addView(page, LinearLayout.LayoutParams(-1, -1))
        animateIn(page, 0)
    }


    private fun restoreLauncherChrome() {
        window.decorView.systemUiVisibility = if (dark) 0 else
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        root.setPadding(dp(18), dp(10), dp(18), dp(8))
        headerView.visibility = View.VISIBLE
    }

    override fun onBackPressed() {
        if (screen == 4) {
            if (deskMenuOpen) {
                val workspace = content.getChildAt(0) as? FrameLayout
                if (workspace != null && workspace.childCount > 1) workspace.removeViewAt(1)
                deskMenuOpen = false
            } else showHome()
        } else super.onBackPressed()
    }

    // M1Desk is a launcher-level desktop workspace, designed for tablets and landscape use.
    private fun showDesk() {
        screen = 4
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION)
        deskMenuOpen = false
        dockView.visibility = View.GONE
        headerView.visibility = View.GONE
        root.setPadding(0, 0, 0, 0)
        content.removeAllViews()
        val workspace = FrameLayout(this).apply {
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                if (dark) intArrayOf(Color.rgb(5, 24, 43), Color.rgb(15, 70, 99), Color.rgb(8, 31, 54))
                else intArrayOf(Color.rgb(87, 181, 220), Color.rgb(32, 123, 177), Color.rgb(13, 69, 119)))
        }
        val desktop = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(12), dp(10), dp(8))
        }
        val topLine = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        topLine.addView(label("M¹  M1Desk", 18f, Color.WHITE, true))
        topLine.addView(Space(this), LinearLayout.LayoutParams(0, 1, 1f))
        topLine.addView(label("DESKTOP WORKSPACE", 9f, Color.argb(210,255,255,255), true))
        desktop.addView(topLine, LinearLayout.LayoutParams(-1, dp(36)))
        val shortcuts = GridLayout(this).apply { columnCount = if (resources.configuration.screenWidthDp >= 600) 6 else 4 }
        apps.take(18).forEachIndexed { index, app ->
            val shortcut = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(4), dp(8), dp(4), dp(8))
                isClickable = true
                addView(ImageView(this@MainActivity).apply {
                    setImageDrawable(app.icon); scaleType = ImageView.ScaleType.FIT_CENTER
                }, LinearLayout.LayoutParams(dp(42), dp(42)))
                addView(label(app.label, 10f, Color.WHITE, true).apply {
                    gravity = Gravity.CENTER; maxLines = 1
                    ellipsize = android.text.TextUtils.TruncateAt.END
                    setShadowLayer(3f, 1f, 1f, Color.BLACK)
                    setPadding(0, dp(4), 0, 0)
                })
                setOnClickListener { launch(app, this) }
            }
            shortcuts.addView(shortcut, GridLayout.LayoutParams().apply {
                width = dp(78); height = dp(88)
                setMargins(dp(2), dp(2), dp(2), dp(2))
            })
            if (index < 12) animateIn(shortcut, index * 24L)
        }
        desktop.addView(shortcuts, LinearLayout.LayoutParams(-1, 0, 1f))
        val taskbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = rounded(Color.argb(225, 13, 35, 54), 18)
            elevation = dp(8).toFloat(); setPadding(dp(8), dp(5), dp(10), dp(5))
        }
        taskbar.addView(TextView(this).apply {
            text = "M¹  Start"; textSize = 13f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.WHITE); gravity = Gravity.CENTER
            background = rounded(Color.rgb(0, 155, 210), 13)
            setPadding(dp(13), dp(9), dp(13), dp(9))
            isClickable = true; setOnClickListener { toggleDeskMenu(workspace) }
        })
        taskbar.addView(label("  M1Desk", 11f, Color.WHITE, true).apply { setPadding(dp(8), 0, 0, 0) })
        taskbar.addView(Space(this), LinearLayout.LayoutParams(0, 1, 1f))
        taskbar.addView(label(currentTime(), 13f, Color.WHITE, true))
        desktop.addView(taskbar, LinearLayout.LayoutParams(-1, dp(52)))
        workspace.addView(desktop, FrameLayout.LayoutParams(-1, -1))
        content.addView(workspace, LinearLayout.LayoutParams(-1, -1))
        desktop.alpha = 0f
        desktop.scaleX = 0.94f
        desktop.scaleY = 0.94f
        desktop.translationY = dp(18).toFloat()
        desktop.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
            .setStartDelay(90).setDuration(520)
            .setInterpolator(DecelerateInterpolator(1.7f)).start()
    }

    private fun toggleDeskMenu(workspace: FrameLayout) {
        if (deskMenuOpen) {
            if (workspace.childCount > 1) workspace.removeViewAt(1)
            deskMenuOpen = false
            return
        }
        deskMenuOpen = true
        lateinit var menu: LinearLayout
        menu = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(if (dark) Color.rgb(18, 39, 58) else Color.rgb(246, 251, 255), 22)
            elevation = dp(18).toFloat(); setPadding(dp(14), dp(14), dp(14), dp(12))
            addView(label("M1Desk", 21f, ink, true))
            addView(label("Applications", 10f, muted, false).apply { setPadding(0, dp(3), 0, dp(8)) })
            apps.take(9).forEach { app ->
                val item = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(7), dp(5), dp(7), dp(5))
                    addView(ImageView(this@MainActivity).apply { setImageDrawable(app.icon) },
                        LinearLayout.LayoutParams(dp(28), dp(28)))
                    addView(label(app.label, 12f, ink, true).apply { setPadding(dp(10), 0, 0, 0) })
                    isClickable = true
                    setOnClickListener { workspace.removeView(menu); deskMenuOpen = false; launch(app, this) }
                }
                addView(item)
            }
            addView(label("M1OS Settings", 10f, cyan, true).apply {
                setPadding(dp(7), dp(10), dp(7), dp(2))
                isClickable = true; setOnClickListener { workspace.removeView(menu); deskMenuOpen = false; showLauncherSettings() }
            })
            addView(label("Exit M1Desk", 12f, cyan, true).apply {
                setPadding(dp(7), dp(12), dp(7), dp(5))
                isClickable = true
                setOnClickListener {
                    workspace.removeView(menu)
                    deskMenuOpen = false
                    showHome()
                }
            })
        }
        workspace.addView(menu, FrameLayout.LayoutParams(dp(260), -2, Gravity.BOTTOM or Gravity.LEFT)
            .apply { leftMargin = dp(10); bottomMargin = dp(70) })
        animateIn(menu, 0)
    }

    private fun showControlCenter() {
        restoreLauncherChrome()
        screen = 2
        dockView.visibility = View.VISIBLE
        content.removeAllViews()
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(12), 0, dp(8))
        }
        page.addView(label("Control center", 28f, ink, true))
        page.addView(label("Quick access to your device settings", 12f, muted, false).apply {
            setPadding(0, dp(4), 0, dp(18))
        })
        val status = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = heroBackground()
            setPadding(dp(18), dp(16), dp(18), dp(16))
            addView(label("M1OS STATUS", 9f, cyan, true).apply { letterSpacing = 1.5f })
            addView(label("System ready", 20f, ink, true).apply { setPadding(0, dp(5), 0, dp(3)) })
            addView(label(batteryText() + "  •  " + apps.size + " apps detected", 11f, muted, false))
        }
        page.addView(status, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(16) })
        page.addView(sectionTitle("DEVICE SHORTCUTS", "ANDROID SETTINGS"),
            LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        val grid = GridLayout(this).apply { columnCount = 2; useDefaultMargins = false }
        val shortcuts = listOf(
            Triple("⌁", "Wi-Fi & network", Intent(android.provider.Settings.ACTION_WIFI_SETTINGS)),
            Triple("ᛒ", "Bluetooth", Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS)),
            Triple("☼", "Display & brightness", Intent(android.provider.Settings.ACTION_DISPLAY_SETTINGS)),
            Triple("♫", "Sound", Intent(android.provider.Settings.ACTION_SOUND_SETTINGS)),
            Triple("◉", "Battery", Intent(android.provider.Settings.ACTION_BATTERY_SAVER_SETTINGS)),
            Triple("⚙", "All system settings", Intent(android.provider.Settings.ACTION_SETTINGS))
        )
        shortcuts.forEachIndexed { index, item ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
                background = rounded(panel, 18)
                setPadding(dp(15), dp(13), dp(10), dp(13))
                isClickable = true
                addView(label(item.first, 24f, cyan, true))
                addView(label(item.second, 12f, ink, true).apply { setPadding(0, dp(5), 0, 0) })
                setOnClickListener { openSystemPage(item.third) }
            }
            val lp = GridLayout.LayoutParams().apply {
                width = 0; height = dp(88)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(3), dp(3), dp(3), dp(3))
            }
            grid.addView(tile, lp)
            animateIn(tile, index * 35L)
        }
        page.addView(grid)
        page.addView(label("M1OS launcher controls are separate from Android's protected system controls.",
            10f, muted, false).apply { setPadding(dp(3), dp(12), dp(3), 0) })
        content.addView(page, LinearLayout.LayoutParams(-1, -1))
        animateIn(status, 60)
    }

    private fun openSystemPage(intent: Intent) {
        try { startActivity(intent) }
        catch (_: Exception) {
            try { startActivity(Intent(android.provider.Settings.ACTION_SETTINGS)) }
            catch (_: Exception) { Toast.makeText(this, "Settings page unavailable", Toast.LENGTH_SHORT).show() }
        }
    }

    private fun appGrid(items: List<AppEntry>, compact: Boolean): GridLayout {
        val columns = if (resources.configuration.screenWidthDp >= 600) 5 else 4
        val grid = GridLayout(this).apply { columnCount = columns; useDefaultMargins = false }
        items.forEachIndexed { index, app ->
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(3), dp(if (compact) 9 else 7), dp(3), dp(8))
                isClickable = true
                setOnClickListener { launch(app, this) }
                setOnLongClickListener {
                    val clip = ClipData.newPlainText("m1os-app", app.packageName)
                    @Suppress("DEPRECATION")
                    startDrag(clip, View.DragShadowBuilder(this), app.packageName, 0)
                    true
                }
                setOnDragListener { target, event ->
                    when (event.action) {
                        DragEvent.ACTION_DRAG_STARTED -> true
                        DragEvent.ACTION_DRAG_ENTERED -> { target.alpha = .48f; true }
                        DragEvent.ACTION_DRAG_EXITED, DragEvent.ACTION_DRAG_ENDED -> { target.alpha = 1f; true }
                        DragEvent.ACTION_DROP -> {
                            target.alpha = 1f
                            val from = event.localState as? String
                            if (from != null && from != app.packageName) {
                                val order = apps.map { it.packageName }.toMutableList()
                                order.remove(from)
                                val at = order.indexOf(app.packageName).coerceAtLeast(0)
                                order.add(at, from)
                                prefs.edit().putString("app_order", order.joinToString("|"))
                                    .putBoolean("sort_alpha", false).apply()
                                apps = loadApps()
                                if (screen == 1) showDrawer() else showHome()
                            }
                            true
                        }
                        else -> true
                    }
                }
                setOnTouchListener { v, e ->
                    if (e.action == android.view.MotionEvent.ACTION_DOWN)
                        v.animate().scaleX(.91f).scaleY(.91f).alpha(.82f).setDuration(80).start()
                    if (e.action == android.view.MotionEvent.ACTION_UP || e.action == android.view.MotionEvent.ACTION_CANCEL)
                        v.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(180)
                            .setInterpolator(OvershootInterpolator(1.25f)).start()
                    false
                }
            }
            val iconSize = if (compact) 42 else 44
            cell.addView(ImageView(this).apply {
                setImageDrawable(app.icon); scaleType = ImageView.ScaleType.FIT_CENTER
            }, LinearLayout.LayoutParams(dp(iconSize), dp(iconSize)))
            cell.addView(label(app.label, if (compact) 10f else 11f, ink, false).apply {
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(0, dp(5), 0, 0)
            }, LinearLayout.LayoutParams(-1, -2))
            grid.addView(cell, GridLayout.LayoutParams().apply {
                width = 0; height = dp(if (compact) 76 else 82)
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
            })
            if (index < 24) animateIn(cell, (index * 18L).coerceAtMost(280L))
        }
        return grid
    }

    private fun launch(app: AppEntry, source: View) {
        hideKeyboard()
        try {
            packageManager.getLaunchIntentForPackage(app.packageName)?.let { intent ->
                val options = ActivityOptions.makeScaleUpAnimation(source, 0, 0,
                    source.width.coerceAtLeast(dp(48)), source.height.coerceAtLeast(dp(48)))
                startActivity(intent, options.toBundle())
            }
        } catch (_: Exception) {
            Toast.makeText(this, "Unable to open app", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showLauncherSettings() {
        val options = arrayOf(
            "M1Desk  ·  " + if (prefs.getBoolean("m1desk_enabled", false)) "Enabled" else "Disabled",
            "Appearance  ·  " + if (dark) "Midnight Glass" else "Glass Blue",
            "Clock format",
            "App sorting  ·  " + if (prefs.getBoolean("sort_alpha", false)) "A–Z" else "Custom",
            "Refresh installed apps",
            "Reset app order",
            "About M1OS Launcher",
            "Android system settings"
        )
        android.app.AlertDialog.Builder(this).setTitle("M1OS Settings")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        val enabled = !prefs.getBoolean("m1desk_enabled", false)
                        prefs.edit().putBoolean("m1desk_enabled", enabled).apply()
                        if (enabled) showDesk() else showHome()
                    }
                    1 -> android.app.AlertDialog.Builder(this).setTitle("Appearance")
                        .setSingleChoiceItems(arrayOf("Glass Blue", "Midnight Glass"), themeId) { dialog, choice ->
                            prefs.edit().putInt("theme_id", choice).apply()
                            dialog.dismiss(); applySystemBars(); showHome()
                        }.setNegativeButton("Cancel", null).show()
                    2 -> {
                        val current = prefs.getInt("clock_mode", -1)
                        val selected = when (current) { 0 -> 2; 1 -> 1; else -> 0 }
                        android.app.AlertDialog.Builder(this).setTitle("Clock format")
                            .setSingleChoiceItems(arrayOf("Use device setting", "24-hour", "12-hour"), selected) { dialog, choice ->
                                prefs.edit().putInt("clock_mode", when (choice) { 1 -> 1; 2 -> 0; else -> -1 }).apply()
                                dialog.dismiss(); showHome()
                            }.setNegativeButton("Cancel", null).show()
                    }
                    3 -> {
                        prefs.edit().putBoolean("sort_alpha", !prefs.getBoolean("sort_alpha", false)).apply()
                        apps = loadApps(); if (screen == 1) showDrawer() else showHome()
                    }
                    4 -> { apps = loadApps(); if (screen == 1) showDrawer() else if (prefs.getBoolean("m1desk_enabled", false)) showDesk() else showHome()
                        Toast.makeText(this, "App list refreshed", Toast.LENGTH_SHORT).show() }
                    5 -> android.app.AlertDialog.Builder(this).setTitle("Reset app order?")
                        .setMessage("Restore the default alphabetical order?")
                        .setNegativeButton("Cancel", null).setPositiveButton("Reset") { _, _ ->
                            prefs.edit().remove("app_order").putBoolean("sort_alpha", true).apply()
                            apps = loadApps(); showHome()
                        }.show()
                    6 -> showAbout()
                    7 -> openSystemPage(Intent(android.provider.Settings.ACTION_SETTINGS))
                }
            }.setNegativeButton("Close", null).show()
    }

    private fun showAbout() {
        android.app.AlertDialog.Builder(this).setTitle("M1OS Launcher 2.0")
            .setMessage("A redesigned M1OS-inspired Android home experience.\n\nIncludes a dashboard, live clock, device glance cards, app library, app search, draggable app order, quick settings shortcuts, Glass Blue and Midnight Glass themes, and animated transitions.\n\nThis is a launcher, not a replacement for Android System UI or firmware.")
            .setPositiveButton("OK", null).show()
    }

    private fun currentTime(): String {
        val now = java.util.Calendar.getInstance()
        val h = now.get(java.util.Calendar.HOUR_OF_DAY)
        val m = now.get(java.util.Calendar.MINUTE)
        val mode = prefs.getInt("clock_mode", -1)
        val use24 = when (mode) { 0 -> false; 1 -> true; else -> android.text.format.DateFormat.is24HourFormat(this) }
        val value = if (use24) String.format(Locale.US, "%02d:%02d", h, m)
            else String.format(Locale.US, "%d:%02d", if (h % 12 == 0) 12 else h % 12, m)
        return "\u2066" + value + "\u2069"
    }

    private fun batteryText(): String {
        val intent = registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val percent = if (level >= 0 && scale > 0) (level * 100 / scale) else -1
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return (if (percent >= 0) percent.toString() + "%" else "Unavailable") +
            if (charging) " · Charging" else " remaining"
    }

    private fun infoCard(symbol: String, heading: String, value: String, subtitle: String): View =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(panel, 18)
            setPadding(dp(13), dp(10), dp(10), dp(9))
            addView(label(symbol + "  " + heading, 9f, muted, true).apply { letterSpacing = .8f })
            addView(label(value, 16f, ink, true).apply { setPadding(0, dp(5), 0, dp(1)) })
            addView(label(subtitle, 9f, muted, false))
        }

    private fun sectionTitle(title: String, action: String): View =
        LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(label(title, 10f, muted, true).apply { letterSpacing = 1.4f },
                LinearLayout.LayoutParams(0, -2, 1f))
            addView(label(action, 8f, cyan, true).apply { letterSpacing = .8f })
        }

    private fun topButton(symbol: String, action: () -> Unit): View =
        TextView(this).apply {
            text = symbol; textSize = 20f; gravity = Gravity.CENTER
            setTextColor(cyan); background = rounded(panel, 15)
            layoutParams = LinearLayout.LayoutParams(dp(42), dp(40)).apply { leftMargin = dp(7) }
            isClickable = true
            setOnClickListener { action() }
        }

    private fun label(value: String, size: Float, color: Int, bold: Boolean): TextView =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }

    // M1 Motion: a consistent OriginOS-inspired spring entrance.
    // Keep the motion lightweight so it remains smooth on older Android 7 devices.
    private fun animateIn(view: View, delay: Long) {
        view.animate().cancel()
        view.alpha = 0f
        view.translationY = dp(22).toFloat()
        view.scaleX = .94f
        view.scaleY = .94f
        view.animate()
            .alpha(1f)
            .translationY(0f)
            .scaleX(1f)
            .scaleY(1f)
            .setStartDelay(delay)
            .setDuration(440)
            .setInterpolator(OvershootInterpolator(0.82f))
            .withLayer()
            .start()
    }

    private fun pageBackground(): GradientDrawable =
        GradientDrawable(GradientDrawable.Orientation.TL_BR,
            if (dark) intArrayOf(Color.rgb(9, 23, 39), Color.rgb(18, 43, 64), Color.rgb(10, 26, 44))
            else intArrayOf(Color.rgb(236, 247, 253), Color.rgb(215, 239, 250), Color.rgb(244, 249, 253)))

    private fun heroBackground(): GradientDrawable =
        GradientDrawable(GradientDrawable.Orientation.TL_BR,
            if (dark) intArrayOf(Color.rgb(28, 73, 101), Color.rgb(22, 48, 73), Color.rgb(31, 57, 83))
            else intArrayOf(Color.rgb(255, 255, 255), Color.rgb(224, 245, 253), Color.rgb(207, 235, 248))).apply {
            cornerRadius = dp(26).toFloat()
            setStroke(dp(1), if (dark) Color.argb(45, 111, 208, 245) else Color.argb(110, 255, 255, 255))
        }

    private fun rounded(color: Int, radius: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(color); cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), if (dark) Color.argb(35, 122, 194, 226) else Color.argb(45, 80, 153, 190))
        }

    private fun hideKeyboard() {
        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
            .hideSoftInputFromWindow(root.windowToken, 0)
        currentFocus?.clearFocus()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density + 0.5f).toInt()
}
