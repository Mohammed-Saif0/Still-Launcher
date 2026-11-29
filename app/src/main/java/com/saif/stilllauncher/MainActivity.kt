package com.saif.stilllauncher

import android.app.Activity
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.ViewGroup
import android.widget.EditText
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val ink = Color.rgb(28, 28, 27)
    private val muted = Color.rgb(125, 125, 120)
    private val paper = Color.rgb(245, 245, 242)
    private lateinit var grid: GridLayout
    private lateinit var search: EditText
    private var allApps: List<ResolveInfo> = emptyList()
    private val favorites by lazy { getSharedPreferences("still", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = paper
        window.navigationBarColor = paper
        window.decorView.systemUiVisibility = android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        buildUi()
        loadApps()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(30), dp(24), dp(16))
            setBackgroundColor(paper)
        }
        root.addView(TextView(this).apply {
            text = "STILL"; textSize = 12f; letterSpacing = .28f
            setTextColor(muted); typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        })
        root.addView(TextView(this).apply {
            text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            textSize = 54f; setTextColor(ink)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            setPadding(0, dp(20), 0, 0)
        })
        root.addView(TextView(this).apply {
            text = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
            textSize = 14f; setTextColor(muted); setPadding(0, 0, 0, dp(22))
        })
        search = EditText(this).apply {
            hint = "Search apps"; textSize = 15f; setSingleLine(true)
            setTextColor(ink); setHintTextColor(muted)
            background = rounded(Color.WHITE, 18)
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(50)))
        root.addView(TextView(this).apply {
            text = "YOUR APPS"; textSize = 11f; letterSpacing = .18f
            setTextColor(muted); setPadding(0, dp(26), 0, dp(14))
        })
        val scroll = ScrollView(this)
        grid = GridLayout(this).apply { columnCount = 4; useDefaultMargins = false }
        scroll.addView(grid)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(TextView(this).apply {
            text = "Long-press an app to pin or unpin"; textSize = 11f
            gravity = Gravity.CENTER; setTextColor(muted); setPadding(0, dp(14), 0, 0)
        })
        setContentView(root)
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
        renderApps("")
    }

    private fun renderApps(query: String) {
        if (!::grid.isInitialized) return
        grid.removeAllViews()
        val pinned = favorites.getStringSet("pinned", emptySet()).orEmpty()
        val filtered = allApps.filter { it.loadLabel(packageManager).toString().contains(query, true) }
            .sortedWith(compareByDescending<ResolveInfo> { pinned.contains(it.activityInfo.packageName) }
                .thenBy { it.loadLabel(packageManager).toString().lowercase(Locale.getDefault()) })
        filtered.forEach { info ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
                setPadding(dp(3), dp(8), dp(3), dp(12)); isClickable = true; isFocusable = true
                background = selectableBackground()
            }
            val icon = ImageView(this).apply {
                setImageDrawable(info.loadIcon(packageManager)); scaleType = ImageView.ScaleType.FIT_CENTER
                colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
            }
            tile.addView(icon, LinearLayout.LayoutParams(dp(42), dp(42)))
            tile.addView(TextView(this).apply {
                text = info.loadLabel(packageManager); textSize = 10.5f; maxLines = 2
                gravity = Gravity.CENTER; setTextColor(ink); setPadding(0, dp(7), 0, 0)
            }, LinearLayout.LayoutParams(-1, dp(34)))
            tile.setOnClickListener { packageManager.getLaunchIntentForPackage(info.activityInfo.packageName)?.let { startActivity(it) } }
            tile.setOnLongClickListener {
                val updated = favorites.getStringSet("pinned", emptySet()).orEmpty().toMutableSet()
                val pkg = info.activityInfo.packageName
                if (!updated.add(pkg)) updated.remove(pkg)
                favorites.edit().putStringSet("pinned", updated).apply()
                renderApps(search.text.toString()); true
            }
            val params = GridLayout.LayoutParams().apply {
                width = 0; height = ViewGroup.LayoutParams.WRAP_CONTENT
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(dp(2), dp(2), dp(2), dp(2))
            }
            grid.addView(tile, params)
        }
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(radius).toFloat()
    }

    private fun selectableBackground(): android.graphics.drawable.Drawable? {
        val out = android.util.TypedValue()
        theme.resolveAttribute(android.R.attr.selectableItemBackground, out, true)
        return if (out.resourceId != 0) getDrawable(out.resourceId) else null
    }
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
