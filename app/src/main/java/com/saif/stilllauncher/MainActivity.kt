package com.saif.stilllauncher

import android.app.Activity
import android.content.Intent
import android.content.ComponentName
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.text.Editable
import android.text.TextWatcher
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val black = Color.BLACK
    private val white = Color.WHITE
    private val grey = Color.rgb(150, 150, 150)
    private val prefs by lazy { getSharedPreferences("still_launcher", MODE_PRIVATE) }
    private lateinit var root: LinearLayout
    private lateinit var search: EditText
    private lateinit var appList: LinearLayout
    private lateinit var scroll: ScrollView
    private var allApps: List<ResolveInfo> = emptyList()
    private var filteredApps: List<ResolveInfo> = emptyList()
    private var downX = 0f
    private var downY = 0f
    private var drawerVisible = false
    private var hiddenScreen = false

    private fun savedSet(key: String): MutableSet<String> =
        prefs.getStringSet(key, emptySet()).orEmpty().toMutableSet()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = black
        window.navigationBarColor = black
        window.decorView.systemUiVisibility = 0
        loadApps()
        showHome()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == Intent.ACTION_MAIN) showHome()
    }

    override fun onResume() {
        super.onResume()
        loadApps()
        if (::appList.isInitialized && drawerVisible) renderApps(search.text?.toString().orEmpty())
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> { downX = event.rawX; downY = event.rawY }
            MotionEvent.ACTION_UP -> {
                val dx = event.rawX - downX
                val dy = event.rawY - downY
                val horizontal = kotlin.math.abs(dx) > dp(90) && kotlin.math.abs(dx) > kotlin.math.abs(dy) * 1.35f
                val vertical = kotlin.math.abs(dy) > dp(90) && kotlin.math.abs(dy) > kotlin.math.abs(dx) * 1.25f
                if (horizontal && dx < 0 && !drawerVisible && !hiddenScreen) { showDrawer(); return true }
                if (horizontal && dx > 0 && drawerVisible) { showHome(); return true }
                if (vertical && dy < 0 && !drawerVisible && !hiddenScreen) { showDrawer(); return true }
                if (vertical && dy > 0 && drawerVisible) { showHome(); return true }
            }
        }
        return super.dispatchTouchEvent(event)
    }

    private fun baseLayout(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(black)
        setPadding(dp(22), dp(28), dp(18), dp(18))
    }

    private fun label(value: String, size: Float = 16f, color: Int = white): TextView =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            gravity = Gravity.CENTER_VERTICAL
        }

    private fun addDivider(parent: LinearLayout) {
        parent.addView(View(this).apply { setBackgroundColor(Color.rgb(80, 80, 80)) },
            LinearLayout.LayoutParams(-1, dp(1)))
    }

    private fun launch(info: ResolveInfo) {
        val launchIntent = Intent(Intent.ACTION_MAIN).apply {
            component = ComponentName(info.activityInfo.packageName, info.activityInfo.name)
            addCategory(Intent.CATEGORY_LAUNCHER)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(launchIntent)
        } catch (_: Exception) {
            Toast.makeText(this, "Unable to open this app", Toast.LENGTH_SHORT).show()
        }
    }

    private fun name(info: ResolveInfo) = info.loadLabel(packageManager).toString()

    private fun showHome() {
        drawerVisible = false
        hiddenScreen = false
        root = baseLayout()
        val date = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
        val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        root.addView(label(time, 48f).apply {
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            setPadding(0, dp(10), 0, dp(2))
        })
        root.addView(label(date, 13f, grey))
        root.addView(label("FAVORITES", 11f, grey).apply {
            letterSpacing = .16f
            setPadding(0, dp(34), 0, dp(10))
        })
        val favorites = savedSet("favorites")
        val favoriteApps = allApps.filter { favorites.contains(it.activityInfo.packageName) }
            .sortedBy { name(it).lowercase(Locale.getDefault()) }
        val favScroll = ScrollView(this)
        val favList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        favoriteApps.forEach { info ->
            val row = label(name(info), 20f).apply {
                setPadding(dp(2), dp(8), dp(2), dp(8))
                setOnClickListener { launch(info) }
                setOnLongClickListener {
                    favorites.remove(info.activityInfo.packageName)
                    prefs.edit().putStringSet("favorites", favorites).apply()
                    showHome()
                    true
                }
            }
            favList.addView(row, LinearLayout.LayoutParams(-1, dp(46)))
        }
        if (favoriteApps.isEmpty()) {
            favList.addView(label("Add apps from the app list", 15f, grey).apply {
                setPadding(dp(2), dp(8), 0, dp(8))
            })
        }
        favScroll.addView(favList)
        root.addView(favScroll, LinearLayout.LayoutParams(-1, 0, 1f))
        addDivider(root)
        root.addView(label("ALL APPS     →", 14f).apply {
            setPadding(0, dp(16), 0, dp(14))
            setOnClickListener { showDrawer() }
        })
        root.addView(label("SETTINGS", 12f, grey).apply {
            setPadding(0, dp(12), 0, dp(10))
            setOnClickListener { showSettings() }
        })
        setContentView(root)
    }

    private fun showDrawer() {
        drawerVisible = true
        hiddenScreen = false
        root = baseLayout()
        search = EditText(this).apply {
            hint = "Search apps"
            textSize = 14f
            setSingleLine(true)
            setTextColor(white)
            setHintTextColor(grey)
            background = null
            setPadding(0, dp(7), 0, dp(8))
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(42)))
        addDivider(root)
        val content = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        scroll = ScrollView(this)
        appList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(12), dp(4), dp(12))
        }
        scroll.addView(appList)
        content.addView(scroll, LinearLayout.LayoutParams(0, 0, 1f).apply { height = 0; weight = 1f })
        val alphabet = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(4), 0, 0, 0)
        }
        ('A'..'Z').forEach { letter ->
            alphabet.addView(TextView(this).apply {
                text = letter.toString()
                textSize = 8f
                setTextColor(grey)
                gravity = Gravity.CENTER
                setOnClickListener { scrollToLetter(letter) }
            }, LinearLayout.LayoutParams(dp(16), 0, 1f))
        }
        content.addView(alphabet, LinearLayout.LayoutParams(dp(20), -1))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(label("Long-press an app to add or remove it from Favorites", 10f, grey).apply {
            setPadding(0, dp(8), 0, 0)
        })
        setContentView(root)
        renderApps("")
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { renderApps(s?.toString().orEmpty()) }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun showSettings() {
        drawerVisible = false
        hiddenScreen = true
        root = baseLayout()
        root.addView(label("SETTINGS", 24f).apply {
            setPadding(0, 0, 0, dp(24))
        })
        root.addView(label("Hidden apps", 18f).apply {
            setPadding(0, dp(12), 0, dp(12))
            setOnClickListener { showHiddenApps() }
        })
        addDivider(root)
        root.addView(label("Back", 14f, grey).apply {
            setPadding(0, dp(20), 0, 0)
            setOnClickListener { showHome() }
        })
        setContentView(root)
    }

    private fun showHiddenApps() {
        drawerVisible = false
        hiddenScreen = true
        root = baseLayout()
        root.addView(label("HIDDEN APPS", 22f).apply { setPadding(0, 0, 0, dp(16)) })
        val hidden = savedSet("hidden")
        val list = ScrollView(this)
        val rows = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        allApps.forEach { info ->
            val isHidden = hidden.contains(info.activityInfo.packageName)
            rows.addView(label((if (isHidden) "＋  " else "−  ") + name(info), 16f).apply {
                setPadding(dp(2), dp(9), dp(2), dp(9))
                setOnClickListener {
                    if (isHidden) hidden.remove(info.activityInfo.packageName)
                    else hidden.add(info.activityInfo.packageName)
                    prefs.edit().putStringSet("hidden", hidden).apply()
                    showHiddenApps()
                }
            }, LinearLayout.LayoutParams(-1, dp(44)))
        }
        list.addView(rows)
        root.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(label("BACK", 13f, grey).apply {
            setPadding(0, dp(16), 0, 0)
            setOnClickListener { showSettings() }
        })
        setContentView(root)
    }

    @Suppress("DEPRECATION")
    private fun loadApps() {
        val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        allApps = packageManager.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != packageName && it.activityInfo.enabled }
            .distinctBy { ComponentName(it.activityInfo.packageName, it.activityInfo.name) }
            .sortedBy { name(it).lowercase(Locale.getDefault()) }
    }

    private fun renderApps(query: String) {
        if (!::appList.isInitialized) return
        appList.removeAllViews()
        val hidden = savedSet("hidden")
        filteredApps = allApps.filter {
            !hidden.contains(it.activityInfo.packageName) && name(it).contains(query, true)
        }.sortedBy { name(it).lowercase(Locale.getDefault()) }
        if (filteredApps.isEmpty()) {
            appList.addView(label(if (allApps.isEmpty()) "No launchable apps found" else "No matching apps", 15f, grey).apply {
                setPadding(dp(2), dp(12), dp(2), dp(12))
            })
            return
        }
        val favorites = savedSet("favorites")
        filteredApps.forEach { info ->
            val appName = name(info)
            val row = label((if (favorites.contains(info.activityInfo.packageName)) "•  " else "") + appName, 18f)
            row.setPadding(dp(2), dp(8), dp(2), dp(8))
            row.setOnClickListener { launch(info) }
            row.setOnLongClickListener {
                if (!favorites.add(info.activityInfo.packageName)) favorites.remove(info.activityInfo.packageName)
                prefs.edit().putStringSet("favorites", favorites).apply()
                renderApps(search.text.toString())
                Toast.makeText(this, if (favorites.contains(info.activityInfo.packageName)) "Added to Favorites" else "Removed from Favorites", Toast.LENGTH_SHORT).show()
                true
            }
            appList.addView(row, LinearLayout.LayoutParams(-1, dp(45)))
        }
    }

    private fun scrollToLetter(letter: Char) {
        val target = filteredApps.indexOfFirst {
            name(it).firstOrNull()?.uppercaseChar() == letter
        }
        if (target >= 0 && appList.childCount > target) scroll.smoothScrollTo(0, appList.getChildAt(target).top)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
