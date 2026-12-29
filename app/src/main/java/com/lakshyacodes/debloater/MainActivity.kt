
package com.lakshyacodes.debloater

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.setPadding
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var status: TextView
    private lateinit var search: EditText
    private lateinit var list: LinearLayout
    private lateinit var count: TextView

    private var apps: List<AppEntry> = emptyList()
    private var shizukuGranted = false

    private val requestCode = 4102

    private val permissionListener =
        Shizuku.OnRequestPermissionResultListener { code, result ->

            if (code == requestCode) {
                shizukuGranted =
                    result == PackageManager.PERMISSION_GRANTED

                updateStatus()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        Shizuku.addRequestPermissionResultListener(permissionListener)

        buildUi()
        loadApps()
        updateStatus()
    }

    override fun onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permissionListener)
        super.onDestroy()
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun buildUi() {

        val outer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16))
            setBackgroundColor(0xFF070B09.toInt())
        }

        val heading = TextView(this).apply {
            text = "LAKSHYA // DEBLOATER"
            textSize = 22f
            setTextColor(0xFF39F58A.toInt())
            typeface = android.graphics.Typeface.MONOSPACE
        }

        outer.addView(heading)

        val sub = TextView(this).apply {
            text = "SYSTEM APP CONTROL  •  NO ROOT"
            textSize = 11f
            setTextColor(0xFF7AAE91.toInt())
        }

        outer.addView(sub)

        status = TextView(this).apply {
            textSize = 13f
            setTextColor(0xFF35D9E8.toInt())
            setPadding(0, dp(12), 0, dp(8))
        }

        outer.addView(status)

        val connect = Button(this).apply {
            text = "CONNECT / REQUEST SHIZUKU"
            setOnClickListener {
                connectShizuku()
            }
        }

        outer.addView(connect)

        search = EditText(this).apply {
            hint = "Search app or package..."
            setHintTextColor(0xFF668071.toInt())
            setTextColor(0xFFE7F4EC.toInt())
            setSingleLine(true)
            setPadding(dp(12))
            setBackgroundColor(0xFF101A14.toInt())

            addTextChangedListener(
                SimpleTextWatcher {
                    renderApps()
                }
            )
        }

        val searchLp = LinearLayout.LayoutParams(
            -1,
            dp(48)
        ).apply {
            topMargin = dp(10)
        }

        outer.addView(search, searchLp)

        count = TextView(this).apply {
            setTextColor(0xFF39F58A.toInt())
            setPadding(0, dp(10), 0, dp(5))
        }

        outer.addView(count)

        val scroll = ScrollView(this)

        list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        scroll.addView(list)

        outer.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        val footer = TextView(this).apply {
            text = "MADE BY LAKSHYACODES\nTelegram: @lakshyaxgod1  •  WhatsApp: +225 08 10 75 50"
            textSize = 10f
            setTextColor(0xFF6D8978.toInt())
            setPadding(0, dp(10), 0, 0)
        }

        outer.addView(footer)

        setContentView(outer)
    }

    private fun connectShizuku() {

        try {

            if (!Shizuku.pingBinder()) {
                Toast.makeText(
                    this,
                    "Start Shizuku first, then return here.",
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

            Toast.makeText(
                this,
                "Shizuku unavailable: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun updateStatus() {

        val active = try {
            Shizuku.pingBinder()
        } catch (_: Exception) {
            false
        }

        status.text = when {

            !active ->
                "● SHIZUKU: NOT RUNNING  |  Start Shizuku service"

            shizukuGranted ||
                runCatching {
                    Shizuku.checkSelfPermission() ==
                        PackageManager.PERMISSION_GRANTED
                }.getOrDefault(false) ->
                "● SHIZUKU: CONNECTED  |  Ready"

            else ->
                "● SHIZUKU: DETECTED  |  Permission required"
        }
    }

    private fun loadApps() {

        val dpm = getSystemService(
            Context.DEVICE_POLICY_SERVICE
        ) as DevicePolicyManager

        val activeAdmins = runCatching {
            dpm.activeAdmins ?: emptyList<ComponentName>()
        }.getOrDefault(emptyList())
            .map { it.packageName }
            .toSet()

        apps = packageManager
            .getInstalledApplications(0)
            .filter {
                it.packageName != packageName
            }
            .map { appInfo ->

                AppEntry(
                    label = runCatching {
                        packageManager.getApplicationLabel(
                            appInfo
                        ).toString()
                    }.getOrDefault(appInfo.packageName),

                    packageName = appInfo.packageName,

                    icon = runCatching {
                        packageManager.getApplicationIcon(
                            appInfo
                        )
                    }.getOrNull(),

                    isSystem =
                        (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,

                    isAdmin =
                        activeAdmins.contains(appInfo.packageName)
                )
            }
            .sortedWith(
                compareByDescending<AppEntry> {
                    it.isSystem
                }.thenBy {
                    it.label.lowercase(Locale.getDefault())
                }
            )

        renderApps()
    }

    private fun renderApps() {

        if (!::list.isInitialized) return

        list.removeAllViews()

        val query = if (::search.isInitialized) {
            search.text.toString()
                .trim()
                .lowercase(Locale.getDefault())
        } else {
            ""
        }

        val filtered = apps.filter {

            query.isEmpty() ||
                it.label.lowercase(Locale.getDefault()).contains(query) ||
                it.packageName.lowercase(Locale.getDefault()).contains(query)
        }

        count.text = "APPS FOUND: ${filtered.size} / ${apps.size}"

        filtered.forEach { app ->

            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12))
                setBackgroundColor(0xFF101A14.toInt())
            }

            val top = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }

            val icon = ImageView(this).apply {
                setImageDrawable(app.icon)
                scaleType = ImageView.ScaleType.FIT_CENTER
            }

            top.addView(
                icon,
                LinearLayout.LayoutParams(dp(40), dp(40))
            )

            val texts = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(10), 0, 0, 0)
            }

            texts.addView(
                TextView(this).apply {
                    text = app.label
                    textSize = 15f
                    setTextColor(0xFFE5F5EB.toInt())
                }
            )

            texts.addView(
                TextView(this).apply {
                    text = app.packageName +
                        if (app.isSystem) "  •  SYSTEM" else "  •  USER"

                    textSize = 10f
                    setTextColor(0xFF78A88B.toInt())
                }
            )

            if (app.isAdmin) {

                texts.addView(
                    TextView(this).apply {
                        text = "DEVICE ADMIN ACTIVE — deactivate in Android Settings first"
                        textSize = 10f
                        setTextColor(0xFFFFC66D.toInt())
                    }
                )
            }

            top.addView(
                texts,
                LinearLayout.LayoutParams(0, -2, 1f)
            )

            card.addView(top)

            val remove = Button(this).apply {
                text = "UNINSTALL FOR USER"
                isEnabled = !app.isAdmin

                setOnClickListener {
                    confirmRemove(app)
                }
            }

            card.addView(remove)

            val lp = LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(8)
            }

            list.addView(card, lp)
        }
    }

    private fun confirmRemove(app: AppEntry) {

        if (app.isAdmin) {

            Toast.makeText(
                this,
                "Deactivate this Device Admin in Android Settings first.",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        android.app.AlertDialog.Builder(this)
            .setTitle("Remove ${app.label}?")
            .setMessage(
                "This removes the app for the current Android user. " +
                "It does not erase the APK from the system partition. " +
                "Removing essential system packages can affect phone functions."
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

            Toast.makeText(
                this,
                "Connect Shizuku and grant permission first.",
                Toast.LENGTH_LONG
            ).show()

            return
        }

        Thread {

            val result = runCatching {

                // Compatibility workaround for private Shizuku.newProcess()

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

                Triple(
                    exit,
                    output.trim(),
                    error.trim()
                )
            }

            runOnUiThread {

                val message = result.fold(

                    { (exit, output, error) ->

                        if (
                            exit == 0 &&
                            output.contains("Success", true)
                        ) {
                            "Removed for current user."
                        } else {
                            "Not removed: ${
                                (output + " " + error)
                                    .trim()
                                    .ifEmpty {
                                        "Android rejected the request."
                                    }
                            }"
                        }
                    },

                    {
                        "Operation failed: ${it.message}"
                    }
                )

                Toast.makeText(
                    this,
                    message,
                    Toast.LENGTH_LONG
                ).show()

                loadApps()
            }

        }.start()
    }
}
