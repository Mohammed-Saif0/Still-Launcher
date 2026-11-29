package com.saif.stilllauncher

import android.app.Activity
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.text.Editable
import android.text.TextWatcher
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val black = Color.BLACK
    private val white = Color.WHITE
    private val grey = Color.rgb(145, 145, 145)
    private lateinit var root: LinearLayout
    private lateinit var search: EditText
    private lateinit var appList: LinearLayout
    private lateinit var scroll: ScrollView
    private var allApps: List<ResolveInfo> = emptyList()
    private var downX = 0f
    private var downY = 0f
    private var filteredApps: List<ResolveInfo> = emptyList()
    private var drawerVisible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = black
        window.navigationBarColor = black
        window.decorView.systemUiVisibility = 0
        loadApps()
        showHome()
    }

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
            }
            MotionEvent.ACTION_UP -> {
                val dx = event.rawX - downX
                val dy = event.rawY - downY
                if (kotlin.math.abs(dx) > dp(90) && kotlin.math.abs(dx) > kotlin.math.abs(dy) * 1.35f) {
                    if (dx < 0 && !drawerVisible) {
                        showDrawer()
                        return true
                    }
                    if (dx > 0 && drawerVisible) {
                        showHome()
                        return true
                    }
                }
            }
        }
        return super.dispatchTouchEvent(event)
    }

    private fun baseLayout(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setBackgroundColor(black)
        setPadding(dp(22), dp(28), dp(18), dp(18))
    }

    private fun showHome() {
        drawerVisible = false
        root = baseLayout()
        val center = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        center.addView(TextView(this).apply {
            text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            textSize = 56f
            setTextColor(white)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            gravity = Gravity.CENTER
        })
        center.addView(TextView(this).apply {
            text = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
            textSize = 14f
            setTextColor(grey)
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        })
        root.addView(center, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(TextView(this).apply {
            text = "SWIPE LEFT TO OPEN APPS"
            textSize = 10f
            letterSpacing = .16f
            setTextColor(grey)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(18))
        })
        setContentView(root)
    }

    private fun showDrawer() {
        drawerVisible = true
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
        val divider = View(this).apply { setBackgroundColor(Color.rgb(95, 95, 95)) }
        root.addView(divider, LinearLayout.LayoutParams(-1, dp(1)))

        val content = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        scroll = ScrollView(this).apply { isFillViewport = false }
        appList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(12), dp(4), dp(12))
        }
        scroll.addView(appList)
        content.addView(scroll, LinearLayout.LayoutParams(0, 0, 1f).apply { height = 0; weight = 1f })

        val alphabet = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(5), 0, 0, 0)
        }
        ('A'..'Z').forEach { letter ->
            alphabet.addView(TextView(this).apply {
                text = letter.toString()
                textSize = 8f
                setTextColor(grey)
                gravity = Gravity.CENTER
                setOnClickListener { scrollToLetter(letter) }
            }, LinearLayout.LayoutParams(dp(15), 0, 1f))
        }
        content.addView(alphabet, LinearLayout.LayoutParams(dp(18), -1))
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        renderApps("")
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { renderApps(s?.toString().orEmpty()) }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    @Suppress("DEPRECATION")
    private fun loadApps() {
        val intent = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
        allApps = packageManager.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != packageName }
            .distinctBy { it.activityInfo.packageName }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase(Locale.getDefault()) }
    }

    private fun renderApps(query: String) {
        if (!::appList.isInitialized) return
        appList.removeAllViews()
        filteredApps = allApps.filter { it.loadLabel(packageManager).toString().contains(query, true) }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase(Locale.getDefault()) }
        filteredApps.forEach { info ->
                val name = info.loadLabel(packageManager).toString()
                val row = TextView(this).apply {
                    text = name
                    textSize = 18f
                    setTextColor(white)
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(2), dp(8), dp(2), dp(8))
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        packageManager.getLaunchIntentForPackage(info.activityInfo.packageName)?.let { startActivity(it) }
                    }
                }
                appList.addView(row, LinearLayout.LayoutParams(-1, dp(45)))
            }
    }

    private fun scrollToLetter(letter: Char) {
        val target = filteredApps.indexOfFirst {
            it.loadLabel(packageManager).toString().firstOrNull()?.uppercaseChar() == letter
        }
        if (target >= 0 && appList.childCount > target) scroll.smoothScrollTo(0, appList.getChildAt(target).top)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
