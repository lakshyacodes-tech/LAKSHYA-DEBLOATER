package com.lakshyacodes.debloater

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private val green = Color.rgb(57, 245, 138)
    private val cyan = Color.rgb(53, 217, 232)
    private val bg = Color.rgb(7, 11, 16)
    private val panel = Color.rgb(17, 25, 34)
    private val muted = Color.rgb(133, 153, 168)
    private val white = Color.rgb(235, 244, 250)
    private val orange = Color.rgb(255, 190, 90)

    private lateinit var root: LinearLayout
    private lateinit var appList: LinearLayout
    private lateinit var search: EditText
    private lateinit var status: TextView
    private lateinit var count: TextView
    private lateinit var totalValue: TextView
    private lateinit var systemValue: TextView
    private lateinit var userValue: TextView
    private lateinit var filterRow: LinearLayout
    private lateinit var mainScroll: ScrollView
    private lateinit var dashboardAnchor: View

    private var apps: List<AppEntry> = emptyList()
    private var currentFilter = "ALL"
    private var showSystem = true
    private var alphabetical = true
    private var shizukuGranted = false
    @Volatile private var isLoadingApps = false
    private val requestCode = 4102

    private val permissionListener =
        Shizuku.OnRequestPermissionResultListener { code, result ->
            if (code == requestCode) {
                shizukuGranted =
                    result == PackageManager.PERMISSION_GRANTED
                updateStatus()
            }
        }

    private data class AppEntry(
        val label: String,
        val packageName: String,
        val icon: android.graphics.drawable.Drawable?,
        val isSystem: Boolean,
        val isAdmin: Boolean
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, true)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        )

        Shizuku.addRequestPermissionResultListener(permissionListener)

        buildInterface()
        loadApps()
        updateStatus()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        super.onDestroy()
    }

    private fun dp(v: Int): Int =
        (v * resources.displayMetrics.density).toInt()

    private fun rounded(
        color: Int,
        radius: Int = 16,
        stroke: Int = 0,
        strokeColor: Int = green
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (stroke > 0) {
                setStroke(dp(stroke), strokeColor)
            }
        }
    }

    private fun gradient(
        colors: IntArray,
        radius: Int = 18,
        strokeColor: Int = 0
    ): GradientDrawable {
        return GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            colors
        ).apply {
            cornerRadius = dp(radius).toFloat()
            if (strokeColor != 0) {
                setStroke(dp(1), strokeColor)
            }
        }
    }

    private fun text(
        value: String,
        size: Float,
        color: Int = white,
        bold: Boolean = false
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) {
                typeface = Typeface.DEFAULT_BOLD
            }
        }
    }

    private fun button(
        label: String,
        onClick: () -> Unit
    ): TextView {
        return TextView(this).apply {
            text = label
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(green)
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(13), dp(11), dp(13), dp(11))
            background = rounded(panel, 12, 1, 0xFF29483A.toInt())
            setOnClickListener { onClick() }
        }
    }

    private fun sectionTitle(value: String): TextView {
        return text(value, 15f, white, true).apply {
            setPadding(0, dp(19), 0, dp(10))
        }
    }

    private fun buildInterface() {

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = gradient(
                intArrayOf(0xFF070B10.toInt(), 0xFF0A121A.toInt(), 0xFF070B10.toInt()),
                0
            )
            fitsSystemWindows = true
        }

        mainScroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            setFillViewport(true)
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            // Extra top spacing keeps the brand clear of the Android status bar.
            setPadding(dp(18), dp(42), dp(18), dp(24))
        }

        // HEADER

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        brand.addView(
            text("LAKSHYA", 29f, green, true).apply {
                letterSpacing = 0.03f
                setShadowLayer(dp(10).toFloat(), 0f, 0f, 0x6639F58A)
            }
        )

        brand.addView(
            text("// DEBLOATER", 12f, muted, true).apply {
                letterSpacing = 0.12f
            }
        )

        header.addView(
            brand,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        header.addView(
            button("↻  REFRESH") {
                loadApps()
                updateStatus()
            }
        )

        val menuButton = TextView(this).apply {
            text = "⋮"
            textSize = 27f
            gravity = Gravity.CENTER
            setTextColor(white)
            setPadding(dp(12), dp(5), dp(12), dp(5))
            background = gradient(
                intArrayOf(0xFF17252D.toInt(), 0xFF101A22.toInt()),
                13,
                0xFF315044.toInt()
            )
            setOnClickListener { showMainMenu(this) }
        }
        val menuParams = LinearLayout.LayoutParams(dp(44), dp(44)).apply {
            marginStart = dp(7)
        }
        header.addView(menuButton, menuParams)

        content.addView(header)

        content.addView(
            text(
                "ADVANCED ANDROID APP MANAGER  •  SHIZUKU POWERED",
                9f,
                muted
            ).apply {
                letterSpacing = 0.06f
                setPadding(0, dp(7), 0, dp(20))
            }
        )

        // SHIZUKU PANEL

        val shizukuPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(15), dp(15), dp(15))
            background = gradient(
                intArrayOf(0xFF142630.toInt(), 0xFF101B25.toInt(), 0xFF10251F.toInt()),
                19,
                0xFF31504A.toInt()
            )
        }

        val shizukuHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        shizukuHeader.addView(
            text("SHIZUKU CONNECTION", 14f, white, true),
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        shizukuHeader.addView(
            text("● LIVE", 10f, cyan, true)
        )

        shizukuPanel.addView(shizukuHeader)

        status = text("Checking connection...", 12f, cyan).apply {
            setPadding(0, dp(12), 0, dp(12))
        }

        shizukuPanel.addView(status)

        val connectButton = button("CONNECT / REQUEST PERMISSION") {
            connectShizuku()
        }

        shizukuPanel.addView(connectButton)

        content.addView(shizukuPanel)

        // DASHBOARD

        content.addView(sectionTitle("OVERVIEW"))

        val stats = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val totalCard = createStatCard(
            "TOTAL APPS", "0", green
        )
        totalValue = totalCard.second
        stats.addView(
            totalCard.first,
            LinearLayout.LayoutParams(0, dp(100), 1f).apply {
                marginEnd = dp(5)
            }
        )

        val systemCard = createStatCard(
            "SYSTEM", "0", cyan
        )
        systemValue = systemCard.second
        stats.addView(
            systemCard.first,
            LinearLayout.LayoutParams(0, dp(100), 1f).apply {
                marginStart = dp(3)
                marginEnd = dp(3)
            }
        )

        val userCard = createStatCard(
            "USER", "0", orange
        )
        userValue = userCard.second
        stats.addView(
            userCard.first,
            LinearLayout.LayoutParams(0, dp(100), 1f).apply {
                marginStart = dp(5)
            }
        )

        dashboardAnchor = stats
        content.addView(stats)

        // APP MANAGER

        content.addView(sectionTitle("APPLICATION MANAGER"))

        search = EditText(this).apply {
            hint = "Search app name or package..."
            setHintTextColor(muted)
            setTextColor(white)
            textSize = 14f
            isSingleLine = true
            setPadding(dp(15), 0, dp(15), 0)
            background = rounded(panel, 13, 1,
                0xFF263B48.toInt())

            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(
                    s: CharSequence?, start: Int,
                    count: Int, after: Int
                ) {}

                override fun onTextChanged(
                    s: CharSequence?, start: Int,
                    before: Int, count: Int
                ) {
                    renderApps()
                }

                override fun afterTextChanged(s: Editable?) {}
            })
        }

        content.addView(
            search,
            LinearLayout.LayoutParams(-1, dp(50))
        )

        // FILTER BUTTONS

        filterRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(12), 0, dp(5))
        }

        content.addView(filterRow)
        updateFilters()

        // SORT AND COUNT

        val toolsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(10), 0, dp(10))
        }

        count = text("0 APPLICATIONS", 11f, green, true)

        toolsRow.addView(
            count,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        toolsRow.addView(
            button("SORT: A–Z") {
                alphabetical = !alphabetical
                renderApps()
            }
        )

        content.addView(toolsRow)

        appList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        content.addView(appList)

        // FOOTER

        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(0, dp(28), 0, dp(10))
        }

        footer.addView(
            text("LAKSHYACODES", 13f, green, true)
        )

        footer.addView(
            text(
                "BUILT FOR ANDROID POWER USERS",
                9f,
                muted
            ).apply {
                setPadding(0, dp(5), 0, 0)
            }
        )

        content.addView(footer)

        mainScroll.addView(content)
        root.addView(mainScroll)

        setContentView(root)
    }

    private fun showMainMenu(anchor: View) {
        val popup = PopupMenu(this, anchor)
        popup.menu.add("⌂  Dashboard")
        popup.menu.add("◉  Owner Profile")
        popup.menu.add("✦  Developer")
        popup.menu.add("↻  Refresh Applications")
        popup.menu.add("ⓘ  About LAKSHYA")

        popup.setOnMenuItemClickListener { item ->
            when (item.title.toString()) {
                "⌂  Dashboard" -> {
                    mainScroll.smoothScrollTo(0, dashboardAnchor.top)
                    true
                }
                "◉  Owner Profile" -> {
                    showOwnerProfile()
                    true
                }
                "✦  Developer" -> {
                    showDeveloperProfile()
                    true
                }
                "↻  Refresh Applications" -> {
                    loadApps()
                    updateStatus()
                    true
                }
                "ⓘ  About LAKSHYA" -> {
                    showAboutDialog()
                    true
                }
                else -> false
            }
        }
        popup.show()
    }

    private fun createProfileAvatar(sizeDp: Int = 68): TextView {
        return TextView(this).apply {
            text = "L"
            textSize = 27f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(green)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xFF15372A.toInt())
                setStroke(dp(2), green)
            }
            elevation = dp(5).toFloat()
            contentDescription = "Developer profile picture placeholder"
        }.also {
            it.layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp))
        }
    }

    private fun showOwnerProfile() {
        val panelView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(18))
            background = gradient(
                intArrayOf(0xFF172A2B.toInt(), 0xFF111B25.toInt()),
                18,
                0xFF315B49.toInt()
            )
        }

        val ownerHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        ownerHeader.addView(createProfileAvatar(66))
        val ownerTitles = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), 0, 0, 0)
        }
        ownerTitles.addView(
            text("◉  OWNER PROFILE", 10f, cyan, true).apply {
                letterSpacing = 0.1f
            }
        )
        ownerTitles.addView(
            text("LAKSHYA", 25f, green, true).apply {
                setPadding(0, dp(6), 0, dp(2))
                setShadowLayer(dp(8).toFloat(), 0f, 0f, 0x6639F58A)
            }
        )
        ownerHeader.addView(ownerTitles)
        panelView.addView(ownerHeader)
        panelView.addView(
            text("Owner • Project Creator", 13f, white, true)
        )
        panelView.addView(
            text(
                "Building useful Android tools with a clean interface and power-user features.",
                12f,
                muted
            ).apply {
                setPadding(0, dp(12), 0, 0)
            }
        )

        android.app.AlertDialog.Builder(this)
            .setTitle("OWNER PROFILE")
            .setView(panelView)
            .setPositiveButton("CLOSE", null)
            .show()
    }

    private fun showDeveloperProfile() {
        val panelView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(8))
        }

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            background = gradient(
                intArrayOf(0xFF17362C.toInt(), 0xFF10212A.toInt()),
                16,
                0xFF3B7958.toInt()
            )
        }
        val developerHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        developerHeader.addView(createProfileAvatar(62))
        val developerTitles = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), 0, 0, 0)
        }
        developerTitles.addView(text("✦  DEVELOPER", 10f, cyan, true))
        developerTitles.addView(
            text("LAKSHYA", 24f, green, true).apply {
                setPadding(0, dp(5), 0, dp(2))
            }
        )
        developerTitles.addView(
            text("Founder & Android App Developer", 11f, white, true)
        )
        developerHeader.addView(developerTitles)
        hero.addView(developerHeader)
        panelView.addView(hero)

        val details = listOf(
            "PROJECT" to "LAKSHYA DEBLOATER",
            "STUDIO" to "LAKSHYACODES",
            "PLATFORM" to "Android",
            "TECHNOLOGY" to "Kotlin • Android SDK",
            "PRIVILEGE LAYER" to "Shizuku integration",
            "FOCUS" to "Utility apps • Clean UI • Android tools"
        )

        details.forEach { pair ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, dp(12), 0, dp(10))
            }
            row.addView(text(pair.first, 9f, cyan, true))
            row.addView(
                text(pair.second, 13f, white, true).apply {
                    setPadding(0, dp(3), 0, 0)
                }
            )
            panelView.addView(row)
            val divider = View(this).apply {
                setBackgroundColor(0xFF263A43.toInt())
            }
            panelView.addView(
                divider,
                LinearLayout.LayoutParams(-1, dp(1))
            )
        }

        panelView.addView(
            text("CONTACT DEVELOPER", 10f, cyan, true).apply {
                letterSpacing = 0.08f
                setPadding(0, dp(18), 0, dp(10))
            }
        )

        fun addContactCard(
            icon: String,
            title: String,
            value: String,
            url: String,
            accent: Int
        ) {
            val contact = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(13), dp(12), dp(13), dp(12))
                background = gradient(
                    intArrayOf(0xFF17252D.toInt(), 0xFF101A22.toInt()),
                    13,
                    0xFF30434E.toInt()
                )
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    } catch (e: Exception) {
                        toast("Unable to open $title")
                    }
                }
            }

            val iconView = TextView(this).apply {
                text = icon
                textSize = 21f
                gravity = Gravity.CENTER
                setTextColor(accent)
            }
            contact.addView(
                iconView,
                LinearLayout.LayoutParams(dp(38), dp(42))
            )

            val labels = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(10), 0, 0, 0)
            }
            labels.addView(text(title, 11f, accent, true))
            labels.addView(
                text(value, 12f, white, true).apply {
                    setPadding(0, dp(3), 0, 0)
                }
            )
            contact.addView(
                labels,
                LinearLayout.LayoutParams(0, -2, 1f)
            )
            contact.addView(
                text("OPEN  ↗", 9f, accent, true)
            )

            panelView.addView(
                contact,
                LinearLayout.LayoutParams(-1, -2).apply {
                    bottomMargin = dp(9)
                }
            )
        }

        addContactCard(
            "✈",
            "TELEGRAM",
            "@lakshyaxgod1",
            "https://t.me/lakshyaxgod1",
            0xFF55B9F3.toInt()
        )
        addContactCard(
            "◉",
            "WHATSAPP",
            "+225 08 10 75 50",
            "https://wa.me/22508107550",
            0xFF39F58A.toInt()
        )

        val scroll = ScrollView(this).apply {
            addView(panelView)
            isFillViewport = false
        }

        android.app.AlertDialog.Builder(this)
            .setTitle("DEVELOPER PROFILE")
            .setView(scroll)
            .setPositiveButton("CLOSE", null)
            .show()
    }

    private fun showAboutDialog() {
        android.app.AlertDialog.Builder(this)
            .setTitle("ABOUT LAKSHYA DEBLOATER")
            .setMessage(
                "A utility app for viewing installed Android applications and managing app information.\n\n" +
                "Version: 1.0\n" +
                "Developer: LAKSHYACODES\n\n" +
                "Shizuku permission is required for supported user-level app operations. " +
                "Review every package carefully before removing it."
            )
            .setPositiveButton("GOT IT", null)
            .show()
    }

    private fun createStatCard(
        title: String,
        value: String,
        color: Int
    ): Pair<LinearLayout, TextView> {

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), dp(10), dp(10), dp(10))
            background = gradient(
                intArrayOf(0xFF17232D.toInt(), 0xFF101820.toInt()),
                15,
                0xFF30434E.toInt()
            )
        }

        val accent = View(this).apply {
            background = rounded(color, 4)
        }
        card.addView(
            accent,
            LinearLayout.LayoutParams(dp(34), dp(3)).apply {
                bottomMargin = dp(10)
            }
        )

        card.addView(
            text(title, 9f, muted, true).apply {
                letterSpacing = 0.07f
            }
        )

        val number = text(value, 24f, color, true)

        number.setPadding(0, dp(7), 0, 0)
        card.addView(number)

        return Pair(card, number)
    }

    private fun updateFilters() {

        if (!::filterRow.isInitialized) return

        filterRow.removeAllViews()

        val filters = listOf("ALL", "USER", "SYSTEM")

        filters.forEach { filter ->

            val selected = currentFilter == filter

            val item = TextView(this).apply {
                text = filter
                textSize = 11f
                gravity = Gravity.CENTER
                typeface = Typeface.DEFAULT_BOLD

                setTextColor(
                    if (selected) bg else muted
                )

                setPadding(dp(15), dp(10), dp(15), dp(10))

                background = rounded(
                    if (selected) green else panel,
                    10
                )

                setOnClickListener {
                    currentFilter = filter
                    updateFilters()
                    renderApps()
                }
            }

            filterRow.addView(
                item,
                LinearLayout.LayoutParams(
                    -2, -2
                ).apply {
                    marginEnd = dp(8)
                }
            )
        }
    }

    private fun connectShizuku() {

        try {

            if (!Shizuku.pingBinder()) {
                Toast.makeText(
                    this,
                    "Start Shizuku service first.",
                    Toast.LENGTH_LONG
                ).show()
                updateStatus()
                return
            }

            if (
                Shizuku.checkSelfPermission() ==
                PackageManager.PERMISSION_GRANTED
            ) {
                shizukuGranted = true
                updateStatus()
            } else {
                Shizuku.requestPermission(requestCode)
            }

        } catch (e: Exception) {
            toast("Shizuku error: ${e.message}")
        }
    }

    private fun updateStatus() {

        val active = runCatching {
            Shizuku.pingBinder()
        }.getOrDefault(false)

        val granted = active && runCatching {
            Shizuku.checkSelfPermission() ==
                PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)

        shizukuGranted = granted

        status.text = when {
            !active ->
                "● NOT RUNNING  •  Start Shizuku service"

            granted ->
                "● CONNECTED  •  Permission granted"

            else ->
                "● DETECTED  •  Permission required"
        }

        status.setTextColor(
            if (granted) green else cyan
        )
    }

    private fun loadApps() {
        if (isLoadingApps) {
            toast("App scan is already running.")
            return
        }

        isLoadingApps = true
        if (::count.isInitialized) {
            count.text = "SCANNING INSTALLED APPS..."
        }

        Thread {
            val result = runCatching {
                val dpm = getSystemService(
                    Context.DEVICE_POLICY_SERVICE
                ) as DevicePolicyManager

                val admins = runCatching {
                    dpm.activeAdmins ?: emptyList<ComponentName>()
                }.getOrDefault(emptyList())
                    .map { it.packageName }
                    .toSet()

                packageManager
                    .getInstalledApplications(0)
                    .filter { it.packageName != packageName }
                    .map { info ->
                        AppEntry(
                            label = runCatching {
                                packageManager.getApplicationLabel(info).toString()
                            }.getOrDefault(info.packageName),
                            packageName = info.packageName,
                            icon = runCatching {
                                packageManager.getApplicationIcon(info)
                            }.getOrNull(),
                            isSystem =
                                (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                            isAdmin = admins.contains(info.packageName)
                        )
                    }
            }

            runOnUiThread {
                isLoadingApps = false

                if (isFinishing || isDestroyed) return@runOnUiThread

                result.fold(
                    onSuccess = { loadedApps ->
                        apps = loadedApps
                        updateDashboard()
                        renderApps()
                        toast("App list refreshed.")
                    },
                    onFailure = { error ->
                        if (::count.isInitialized) {
                            count.text = "${apps.size} APPLICATIONS"
                        }
                        toast("Unable to load apps: ${error.message}")
                    }
                )
            }
        }.start()
    }

    private fun updateDashboard() {

        if (!::totalValue.isInitialized) return

        totalValue.text = apps.size.toString()
        systemValue.text = apps.count { it.isSystem }.toString()
        userValue.text = apps.count { !it.isSystem }.toString()
    }

    private fun renderApps() {

        if (!::appList.isInitialized) return

        appList.removeAllViews()

        val query = search.text.toString()
            .trim()
            .lowercase(Locale.getDefault())

        var filtered = apps.filter { app ->

            val matchesSearch =
                query.isEmpty() ||
                app.label.lowercase(Locale.getDefault()).contains(query) ||
                app.packageName.lowercase(Locale.getDefault()).contains(query)

            val matchesFilter = when (currentFilter) {
                "SYSTEM" -> app.isSystem
                "USER" -> !app.isSystem
                else -> true
            }

            matchesSearch && matchesFilter
        }

        if (!showSystem) {
            filtered = filtered.filter { !it.isSystem }
        }

        filtered = if (alphabetical) {
            filtered.sortedBy {
                it.label.lowercase(Locale.getDefault())
            }
        } else {
            filtered.sortedByDescending {
                it.label.lowercase(Locale.getDefault())
            }
        }

        count.text = "${filtered.size} APPLICATIONS FOUND"

        if (filtered.isEmpty()) {

            val empty = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(20), dp(20), dp(20), dp(20))
                background = rounded(panel, 16)
            }

            empty.addView(
                text("NO APPS FOUND", 16f, green, true)
            )

            empty.addView(
                text("Try another search or filter.", 12f, muted)
            )

            appList.addView(empty)
            return
        }

        filtered.forEach { app ->
            appList.addView(createAppCard(app))
        }
    }

    private fun createAppCard(app: AppEntry): View {

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(13), dp(13), dp(13), dp(13))
            background = gradient(
                intArrayOf(0xFF17232D.toInt(), 0xFF101820.toInt()),
                17,
                0xFF30434E.toInt()
            )
        }

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val icon = ImageView(this).apply {
            setImageDrawable(app.icon)
            scaleType = ImageView.ScaleType.FIT_CENTER
            background = rounded(0xFF202D36.toInt(), 12)
            setPadding(dp(5), dp(5), dp(5), dp(5))
        }

        top.addView(
            icon,
            LinearLayout.LayoutParams(dp(48), dp(48))
        )

        val details = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }

        details.addView(
            text(app.label, 14f, white, true)
        )

        details.addView(
            text(
                app.packageName,
                10f,
                muted
            ).apply {
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(0, dp(4), 0, 0)
            }
        )

        details.addView(
            text(
                if (app.isSystem) "SYSTEM APPLICATION" else "USER APPLICATION",
                9f,
                if (app.isSystem) cyan else green,
                true
            ).apply {
                setPadding(0, dp(5), 0, 0)
            }
        )

        top.addView(
            details,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        val more = TextView(this).apply {
            text = "⋮"
            textSize = 27f
            setTextColor(white)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), dp(8))
            setOnClickListener {
                showAppDetails(app)
            }
        }

        top.addView(more)

        card.addView(top)

        if (app.isAdmin) {
            card.addView(
                text(
                    "DEVICE ADMIN ACTIVE",
                    10f,
                    orange,
                    true
                ).apply {
                    setPadding(0, dp(10), 0, 0)
                }
            )
        }

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(13), 0, 0)
        }

        val detailsButton = button("APP INFO") {
            openAppInfo(app)
        }

        actions.addView(
            detailsButton,
            LinearLayout.LayoutParams(0, dp(42), 1f).apply {
                marginEnd = dp(7)
            }
        )

        val removeButton = TextView(this).apply {
            text = "REMOVE"
            textSize = 11f
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(dp(12), 0, dp(12), 0)
            background = rounded(0xFF244A3A.toInt(), 11)
            setOnClickListener {
                confirmRemove(app)
            }
        }

        actions.addView(
            removeButton,
            LinearLayout.LayoutParams(0, dp(42), 1f)
        )

        card.addView(actions)

        return card.apply {
            layoutParams = LinearLayout.LayoutParams(
                -1, -2
            ).apply {
                bottomMargin = dp(10)
            }
        }
    }

    private fun showAppDetails(app: AppEntry) {

        val options = arrayOf(
            "OPEN APPLICATION",
            "ANDROID APP INFO",
            "REMOVE FOR CURRENT USER",
            "CANCEL"
        )

        android.app.AlertDialog.Builder(this)
            .setTitle(app.label)
            .setItems(options) { _, position ->

                when (position) {
                    0 -> openApp(app)
                    1 -> openAppInfo(app)
                    2 -> confirmRemove(app)
                }
            }
            .show()
    }

    private fun openApp(app: AppEntry) {

        try {
            val launch = packageManager.getLaunchIntentForPackage(
                app.packageName
            )

            if (launch == null) {
                toast("No launch screen available.")
            } else {
                startActivity(launch)
            }

        } catch (e: Exception) {
            toast("Unable to open app.")
        }
    }

    private fun openAppInfo(app: AppEntry) {

        try {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${app.packageName}")
            )

            startActivity(intent)

        } catch (e: Exception) {
            toast("Unable to open App Info.")
        }
    }

    private fun confirmRemove(app: AppEntry) {

        if (app.isAdmin) {
            toast("Deactivate Device Admin in Android Settings first.")
            return
        }

        android.app.AlertDialog.Builder(this)
            .setTitle("Remove ${app.label}?")
            .setMessage(
                "This operation removes the app for Android user 0. " +
                "It does not erase the system APK. " +
                "Some system apps are essential for phone functions. " +
                "Only continue if you understand the consequences."
            )
            .setNegativeButton("CANCEL", null)
            .setPositiveButton("REMOVE") { _, _ ->
                removeApp(app)
            }
            .show()
    }

    private fun removeApp(app: AppEntry) {

        val granted = runCatching {
            Shizuku.pingBinder() &&
                Shizuku.checkSelfPermission() ==
                PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)

        if (!granted) {
            toast("Connect Shizuku and grant permission first.")
            updateStatus()
            return
        }

        Thread {

            val result = runCatching {

                val method = Shizuku::class.java.getDeclaredMethod(
                    "newProcess",
                    Array<String>::class.java,
                    Array<String>::class.java,
                    String::class.java
                )

                method.isAccessible = true

                val process = method.invoke(
                    null,
                    arrayOf(
                        "sh",
                        "-c",
                        "pm uninstall --user 0 '${app.packageName}'"
                    ),
                    null,
                    null
                ) as Process

                val output = BufferedReader(
                    InputStreamReader(process.inputStream)
                ).readText()

                val error = BufferedReader(
                    InputStreamReader(process.errorStream)
                ).readText()

                val exit = process.waitFor()

                Triple(exit, output.trim(), error.trim())
            }

            runOnUiThread {

                val message = result.fold(

                    { (exit, out, err) ->
                        if (
                            exit == 0 &&
                            out.contains("Success", true)
                        ) {
                            "Successfully removed for current user."
                        } else {
                            "Failed: ${(out + " " + err).trim()}"
                        }
                    },

                    { error ->
                        "Operation failed: ${error.message}"
                    }
                )

                toast(message)
                loadApps()
            }

        }.start()
    }

    private fun toast(message: String) {
        Toast.makeText(
            this,
            message,
            Toast.LENGTH_LONG
        ).show()
    }
}
