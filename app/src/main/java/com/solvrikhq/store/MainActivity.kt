package com.solvrikhq.store

import android.Manifest
import android.app.AlertDialog
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class MainActivity : AppCompatActivity() {

    private lateinit var contentContainer: LinearLayout
    private lateinit var storeTabBtn: Button
    private lateinit var launchTabBtn: Button
    private lateinit var menuTabBtn: Button
    private lateinit var announceBanner: TextView

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val storeJsonUrl = "https://solvrikhq.github.io/store.json"
    private val telemetryBaseUrl = "https://solvrik-core.onrender.com"
    private val currentStoreVersionCode = 7
    private val notifChannelId = "solvrik_store_dl"
    private val notifId = 1001
    private val adminPin = "2026"

    private var storeData: JSONObject? = null
    private var activeDownloadPkg: String? = null
    private var activeProgressPct: Int = 0
    private val cancelRequested = AtomicBoolean(false)
    private var logoTapCount = 0

    private var liveProgressBar: ProgressBar? = null
    private var liveStatusText: TextView? = null
    private var liveCancelBtn: Button? = null

    private var cBg = 0; private var cSurface = 0; private var cCard = 0
    private var cStroke = 0; private var cText = 0; private var cMuted = 0; private var cTabBg = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applySystemColors()
        setupNotifChannel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(cBg)
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(cSurface)
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }

        val logoBadge = TextView(this).apply {
            text = "S"
            setTextColor(Color.WHITE)
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.parseColor("#2563EB"), Color.parseColor("#10B981"))
            ).apply { cornerRadius = dp(10).toFloat() }
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(38))
            setOnClickListener {
                logoTapCount++
                if (logoTapCount >= 5) {
                    logoTapCount = 0
                    promptAdminLogin()
                }
            }
        }

        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(12) }
        }
        titleCol.addView(TextView(this).apply {
            text = "Solvrik Store"
            setTextColor(cText); textSize = 17f; typeface = Typeface.DEFAULT_BOLD
        })
        titleCol.addView(TextView(this).apply {
            text = "Official App Hub • v5.1"
            setTextColor(Color.parseColor("#10B981")); textSize = 11.5f
        })

        val shareBtn = Button(this).apply {
            text = "📤"
            textSize = 15f
            background = cardDrawable(cCard, cStroke)
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(38)).apply { marginEnd = dp(6) }
            setOnClickListener {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "🚀 Download Solvrik Store (Official Hub for Solvrik Media, ToolBox & Notes):\nhttps://github.com/solvrikhq/solvrik-app/releases/latest/download/Solvrik-Store.apk")
                }
                startActivity(Intent.createChooser(sendIntent, "Share Solvrik Store"))
            }
        }

        val refreshBtn = Button(this).apply {
            text = "↻"
            setTextColor(cText); textSize = 16f
            background = cardDrawable(cCard, cStroke)
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(38))
            setOnClickListener { fetchStoreData() }
        }

        topBar.addView(logoBadge)
        topBar.addView(titleCol)
        topBar.addView(shareBtn)
        topBar.addView(refreshBtn)
        root.addView(topBar)

        announceBanner = TextView(this).apply {
            setBackgroundColor(Color.parseColor("#102347"))
            setTextColor(Color.parseColor("#93C5FD"))
            textSize = 11.5f
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(7), dp(12), dp(7))
            visibility = View.GONE
        }
        root.addView(announceBanner)

        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
            setPadding(dp(14), dp(12), dp(14), dp(16))
        }
        contentContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        scroll.addView(contentContainer)
        root.addView(scroll)

        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(cSurface)
            setPadding(dp(8), dp(8), dp(8), dp(10))
        }
        storeTabBtn = makeBottomTab("🏪 Store") { showStoreTab() }
        launchTabBtn = makeBottomTab("⚡ Bots & Web") { showLaunchersTab() }
        menuTabBtn = makeBottomTab("👤 Menu") { showMenuTab() }

        bottomBar.addView(storeTabBtn)
        bottomBar.addView(launchTabBtn)
        bottomBar.addView(menuTabBtn)
        root.addView(bottomBar)

        setContentView(root)
        sendAnonymousPing("store", "5.1.0")
        fetchStoreData()
    }

    private fun applySystemColors() {
        val isDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        if (isDark) {
            cBg = Color.parseColor("#050811"); cSurface = Color.parseColor("#090F1C"); cCard = Color.parseColor("#121C33")
            cStroke = Color.parseColor("#1E293B"); cText = Color.parseColor("#F8FAFC"); cMuted = Color.parseColor("#94A3B8")
            cTabBg = Color.parseColor("#172554")
        } else {
            cBg = Color.parseColor("#F1F5F9"); cSurface = Color.parseColor("#FFFFFF"); cCard = Color.parseColor("#FFFFFF")
            cStroke = Color.parseColor("#CBD5E1"); cText = Color.parseColor("#0F172A"); cMuted = Color.parseColor("#475569")
            cTabBg = Color.parseColor("#DBEAFE")
        }
    }

    override fun onResume() {
        super.onResume()
        if (storeData != null && activeDownloadPkg == null) {
            showStoreTab()
            // Delayed re-check because Android PackageManager updates 500-900ms after installer closes
            mainHandler.postDelayed({
                if (storeData != null && activeDownloadPkg == null) showStoreTab()
            }, 900)
        }
    }

    private fun sendAnonymousPing(appId: String, version: String) {
        executor.execute {
            try {
                val devId = Settings.Secure.getString(contentResolver, Settings.Secure.ANDROID_ID) ?: "unknown"
                val url = URL("$telemetryBaseUrl/api/telemetry/ping?app=$appId&ver=$version&uid=$devId")
                val conn = url.openConnection() as HttpURLConnection
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                conn.responseCode
            } catch (_: Exception) {
            }
        }
    }

    private fun fetchStoreData() {
        highlightTab(storeTabBtn)
        contentContainer.removeAllViews()
        contentContainer.addView(TextView(this).apply {
            text = "Loading Solvrik Store catalog..."
            setTextColor(cMuted); textSize = 13f; setPadding(dp(4), dp(16), 0, dp(16))
        })

        executor.execute {
            try {
                val conn = URL("$storeJsonUrl?t=${System.currentTimeMillis()}").openConnection() as HttpURLConnection
                conn.connectTimeout = 8000; conn.readTimeout = 8000
                val json = JSONObject(conn.inputStream.bufferedReader().readText())
                storeData = json

                mainHandler.post {
                    val ann = json.optString("announcement", "")
                    if (ann.isNotBlank()) { announceBanner.text = ann; announceBanner.visibility = View.VISIBLE }

                    val remoteStoreCode = json.optInt("storeVersionCode", currentStoreVersionCode)
                    val remoteStoreVer = json.optString("storeVersionName", "5.1.0")
                    val remoteStoreApk = json.optString("storeApkUrl", "")
                    if (remoteStoreCode > currentStoreVersionCode && remoteStoreApk.isNotBlank()) {
                        showDirectStoreUpdatePopup(remoteStoreVer, remoteStoreApk)
                    }
                    showStoreTab()
                }
            } catch (_: Exception) {
                mainHandler.post {
                    contentContainer.removeAllViews()
                    contentContainer.addView(infoCard("⚠️ Offline / Connection Error", "Internet check karein aur upar ↻ button dabayein."))
                }
            }
        }
    }

    private fun showDirectStoreUpdatePopup(verName: String, apkUrl: String) {
        AlertDialog.Builder(this)
            .setTitle("🚀 Solvrik Store Update (v$verName)")
            .setMessage("Solvrik Store ka naya version (v$verName) available hai. Seedha install karne ke liye 'Install Latest Update' dabayein.")
            .setCancelable(false)
            .setPositiveButton("⬇️ Install Latest Update") { _, _ ->
                toast("Downloading Solvrik Store v$verName...")
                downloadAndInstallApk(packageName, "Solvrik-Store-v$verName.apk", apkUrl, null, null, null)
            }
            .setNegativeButton("Later", null)
            .show()
    }

    private fun showStoreTab() {
        highlightTab(storeTabBtn)
        contentContainer.removeAllViews()
        val data = storeData ?: run { fetchStoreData(); return }

        contentContainer.addView(sectionHeading("SOLVRIK OFFICIAL APPS"))
        val apps = data.optJSONArray("apps") ?: JSONArray()
        for (i in 0 until apps.length()) {
            contentContainer.addView(buildStoreAppCard(apps.getJSONObject(i)))
        }
    }

    private fun buildStoreAppCard(app: JSONObject): View {
        val id = app.optString("id", "")
        val name = app.optString("name", "Solvrik App")
        val pkg = app.optString("packageName", "")
        val icon = app.optString("icon", "📱")
        val verName = app.optString("versionName", "1.0")
        val remoteVerCode = app.optInt("versionCode", 1)
        val size = app.optString("size", "")
        val category = app.optString("category", "")
        val desc = app.optString("desc", "")
        val apkUrl = app.optString("apkUrl", "")
        val status = app.optString("status", "coming_soon")

        val installedVerCode = getInstalledVersionCode(pkg)
        val isThisDownloading = (activeDownloadPkg == pkg)
        val prefs = getSharedPreferences("solvrik_store_prefs", MODE_PRIVATE)
        val isPreOrdered = prefs.getBoolean("preorder_$id", false)

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardDrawable(cCard, if (status == "live") Color.parseColor("#10B981") else cStroke)
            setPadding(dp(14), dp(14), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(12)
            }
        }

        val topRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val icoView = TextView(this).apply {
            text = icon; textSize = 24f; gravity = Gravity.CENTER
            background = GradientDrawable().apply { setColor(Color.parseColor("#1E293B")); cornerRadius = dp(12).toFloat() }
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
        }
        val meta = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(12) }
        }
        meta.addView(TextView(this).apply { text = name; setTextColor(cText); textSize = 15.5f; typeface = Typeface.DEFAULT_BOLD })
        meta.addView(TextView(this).apply {
            text = if (status == "live") "$category • v$verName • $size" else "$category • Coming Soon"
            setTextColor(if (status == "live") Color.parseColor("#10B981") else Color.parseColor("#F59E0B"))
            textSize = 11.5f
        })
        topRow.addView(icoView); topRow.addView(meta); card.addView(topRow)

        card.addView(TextView(this).apply { text = desc; setTextColor(cMuted); textSize = 12.5f; setPadding(0, dp(8), 0, dp(10)) })

        val progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100; progress = if (isThisDownloading) activeProgressPct else 0
            visibility = if (isThisDownloading) View.VISIBLE else View.GONE
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(8)).apply { bottomMargin = dp(6) }
        }
        val statusText = TextView(this).apply {
            setTextColor(Color.parseColor("#2563EB")); textSize = 11.5f
            text = if (isThisDownloading) "Downloading... $activeProgressPct%" else ""
            visibility = if (isThisDownloading) View.VISIBLE else View.GONE
            setPadding(0, 0, 0, dp(6))
        }
        val cancelBtn = Button(this).apply {
            text = "✖ Cancel Download"
            setTextColor(Color.WHITE); textSize = 12f; typeface = Typeface.DEFAULT_BOLD
            visibility = if (isThisDownloading) View.VISIBLE else View.GONE
            background = GradientDrawable().apply { setColor(Color.parseColor("#EF4444")); cornerRadius = dp(9).toFloat() }
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(6) }
            setOnClickListener { cancelRequested.set(true); toast("Cancelling download...") }
        }

        if (isThisDownloading) {
            liveProgressBar = progressBar; liveStatusText = statusText; liveCancelBtn = cancelBtn
        }

        card.addView(progressBar); card.addView(statusText); card.addView(cancelBtn)

        val actionBtn = Button(this).apply {
            textSize = 12.5f; typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            when {
                status != "live" || apkUrl.isBlank() -> {
                    if (isPreOrdered) {
                        text = "🔔 Pre-Registered (Notify On Launch)"
                        setTextColor(Color.parseColor("#34D399"))
                        background = cardDrawable(cCard, Color.parseColor("#059669"))
                    } else {
                        text = "⏳ Coming Soon • Tap to Pre-Register"
                        setTextColor(Color.parseColor("#F59E0B"))
                        background = cardDrawable(cCard, Color.parseColor("#78350F"))
                    }
                    setOnClickListener {
                        val next = !prefs.getBoolean("preorder_$id", false)
                        prefs.edit().putBoolean("preorder_$id", next).apply()
                        toast(if (next) "✅ $name Pre-Registered!" else "Pre-registration removed")
                        showStoreTab()
                    }
                }
                installedVerCode >= remoteVerCode -> {
                    text = "✅ Installed — Open App"; setTextColor(Color.WHITE)
                    background = GradientDrawable().apply { setColor(Color.parseColor("#10B981")); cornerRadius = dp(10).toFloat() }
                    setOnClickListener {
                        val launch = packageManager.getLaunchIntentForPackage(pkg)
                        if (launch != null) startActivity(launch) else toast("App launch nahi ho paya")
                    }
                }
                installedVerCode > 0 -> {
                    text = "⬆️ Update Available (v$verName)"; setTextColor(Color.WHITE)
                    background = GradientDrawable().apply { setColor(Color.parseColor("#F59E0B")); cornerRadius = dp(10).toFloat() }
                    setOnClickListener { downloadAndInstallApk(pkg, "${name.replace(" ", "-")}-v$verName.apk", apkUrl, progressBar, statusText, cancelBtn) }
                }
                else -> {
                    text = "⬇️ Download & Install ($size)"; setTextColor(Color.WHITE)
                    background = GradientDrawable().apply { setColor(Color.parseColor("#2563EB")); cornerRadius = dp(10).toFloat() }
                    setOnClickListener { downloadAndInstallApk(pkg, "${name.replace(" ", "-")}-v$verName.apk", apkUrl, progressBar, statusText, cancelBtn) }
                }
            }
        }
        card.addView(actionBtn)
        return card
    }

    private fun promptAdminLogin() {
        val input = EditText(this).apply {
            hint = "Enter Admin PIN"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        }
        AlertDialog.Builder(this)
            .setTitle("🛡️ Solvrik HQ Admin")
            .setView(input)
            .setPositiveButton("Unlock") { _, _ ->
                if (input.text.toString() == adminPin) showAdminDashboard() else toast("❌ Wrong PIN")
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showAdminDashboard() {
        contentContainer.removeAllViews()
        val backBtn = Button(this).apply {
            text = "← Exit Admin Panel"
            setTextColor(Color.parseColor("#2563EB"))
            background = cardDrawable(cCard, cStroke)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
            setOnClickListener { showStoreTab() }
        }
        contentContainer.addView(backBtn)

        val statsCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardDrawable(cCard, Color.parseColor("#10B981"))
            setPadding(dp(16), dp(16), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(12) }
        }
        statsCard.addView(TextView(this).apply {
            text = "📊 Live App Telemetry & Users"
            setTextColor(cText); textSize = 16f; typeface = Typeface.DEFAULT_BOLD
        })
        val statsText = TextView(this).apply {
            text = "Fetching live user count from solvrik-core..."
            setTextColor(cMuted); textSize = 13f; setPadding(0, dp(8), 0, dp(4))
        }
        statsCard.addView(statsText)
        contentContainer.addView(statsCard)

        executor.execute {
            try {
                val conn = URL("$telemetryBaseUrl/api/telemetry/stats?pin=$adminPin").openConnection() as HttpURLConnection
                conn.connectTimeout = 6000
                val res = JSONObject(conn.inputStream.bufferedReader().readText())
                mainHandler.post {
                    statsText.setTextColor(Color.parseColor("#10B981"))
                    statsText.text = "• Total Unique Devices: ${res.optInt("total_devices", 0)}\n" +
                        "• Active Today (24h): ${res.optInt("active_24h", 0)}\n" +
                        "• Live Now (15m): ${res.optInt("live_now", 0)}\n" +
                        "• Store Users: ${res.optInt("store_users", 0)} | Media Users: ${res.optInt("media_users", 0)}"
                }
            } catch (_: Exception) {
                mainHandler.post { statsText.text = "Telemetry API pending on solvrik-core." }
            }
        }

        contentContainer.addView(sectionHeading("QUICK STORE CONTROLS"))
        contentContainer.addView(linkRow("📝", "Edit Live Announcement & Apps", "GitHub store.json ko direct edit karein") {
            openUrl("https://github.com/solvrikhq/solvrikhq.github.io/edit/main/store.json")
        })
        contentContainer.addView(linkRow("🚀", "Publish New Store Release", "solvrik-app releases page kholein") {
            openUrl("https://github.com/solvrikhq/solvrik-app/releases/new")
        })
        contentContainer.addView(linkRow("🎬", "Publish New Media Release", "solvrik-media-app releases page kholein") {
            openUrl("https://github.com/solvrikhq/solvrik-media-app/releases/new")
        })
    }

    private fun downloadAndInstallApk(pkg: String, fileName: String, apkUrl: String, progressBar: ProgressBar?, statusText: TextView?, cancelBtn: Button?) {
        if (activeDownloadPkg != null) { toast("Ek download pehle se chal raha hai — Cancel button use karein"); return }
        activeDownloadPkg = pkg; activeProgressPct = 0; cancelRequested.set(false)
        liveProgressBar = progressBar; liveStatusText = statusText; liveCancelBtn = cancelBtn

        progressBar?.visibility = View.VISIBLE; progressBar?.progress = 0
        statusText?.visibility = View.VISIBLE; statusText?.text = "Connecting..."
        cancelBtn?.visibility = View.VISIBLE
        updateNotif("Downloading $fileName", "0%", 0, true)

        executor.execute {
            try {
                val dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                if (dir != null && !dir.exists()) dir.mkdirs()
                val outFile = File(dir, fileName)
                if (outFile.exists()) outFile.delete()

                val conn = URL(apkUrl).openConnection() as HttpURLConnection
                conn.instanceFollowRedirects = true; conn.connectTimeout = 15000; conn.readTimeout = 30000; conn.connect()

                val totalBytes = conn.contentLengthLong
                val input = conn.inputStream
                val output = FileOutputStream(outFile)
                val buffer = ByteArray(8192)
                var downloaded = 0L; var read: Int

                while (input.read(buffer).also { read = it } != -1) {
                    if (cancelRequested.get()) { output.close(); input.close(); outFile.delete(); throw Exception("Cancelled by user") }
                    output.write(buffer, 0, read); downloaded += read
                    if (totalBytes > 0) {
                        val pct = ((downloaded * 100) / totalBytes).toInt()
                        activeProgressPct = pct
                        updateNotif("Downloading $fileName", "$pct%", pct, true)
                        mainHandler.post { liveProgressBar?.progress = pct; liveStatusText?.text = "Downloading... $pct%" }
                    }
                }
                output.flush(); output.close(); input.close()

                mainHandler.post {
                    activeDownloadPkg = null; liveProgressBar?.progress = 100
                    liveStatusText?.text = "✅ Opening Installer..."; liveCancelBtn?.visibility = View.GONE
                    cancelNotif(); installApkFile(outFile)
                }
            } catch (e: Exception) {
                mainHandler.post {
                    activeDownloadPkg = null; liveProgressBar?.visibility = View.GONE; liveCancelBtn?.visibility = View.GONE
                    liveStatusText?.text = if (cancelRequested.get()) "Download cancelled" else "❌ Failed: ${e.message}"; cancelNotif()
                }
            }
        }
    }

    private fun installApkFile(apkFile: File) {
        try {
            val uri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION); addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        } catch (e: Exception) { toast("Installer error: ${e.message}") }
    }

    private fun getInstalledVersionCode(pkg: String): Long {
        if (pkg.isBlank()) return -1
        return try {
            val info = packageManager.getPackageInfo(pkg, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
        } catch (_: PackageManager.NameNotFoundException) { -1 }
    }

    private fun setupNotifChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(notifChannelId, "Store Downloads", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
        }
    }

    private fun updateNotif(title: String, text: String, pct: Int, ongoing: Boolean) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val b = NotificationCompat.Builder(this, notifChannelId)
            .setSmallIcon(android.R.drawable.stat_sys_download).setContentTitle(title).setContentText(text)
            .setOngoing(ongoing).setOnlyAlertOnce(true).setProgress(100, pct, pct == 0)
        nm.notify(notifId, b.build())
    }

    private fun cancelNotif() { (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(notifId) }

    private fun showLaunchersTab() {
        highlightTab(launchTabBtn); contentContainer.removeAllViews()
        contentContainer.addView(sectionHeading("TELEGRAM BOTS (STAGE 1)"))
        contentContainer.addView(linkRow("🧰", "Solvrik ToolBox Bot", "@SolvrikToolsBot • 165+ Tools") { openTelegram("SolvrikToolsBot") })
        contentContainer.addView(linkRow("🎬", "Solvrik Media Bot", "@SolvrikMediaBot • Media Tools") { openTelegram("SolvrikMediaBot") })
        contentContainer.addView(linkRow("📚", "Solvrik Notes Bot", "@SolvrikNotesBot • All-India Notes") { openTelegram("SolvrikNotesBot") })
        contentContainer.addView(sectionHeading("WEB MINI APPS (STAGE 2)"))
        contentContainer.addView(linkRow("🎨", "Pro Photo & PDF Studio", "solvrikhq.github.io/studio.html") { openUrl("https://solvrikhq.github.io/studio.html") })
        contentContainer.addView(linkRow("🎧", "Media Web Studio", "solvrikhq.github.io/media.html") { openUrl("https://solvrikhq.github.io/media.html") })
    }

    private fun showMenuTab() {
        highlightTab(menuTabBtn); contentContainer.removeAllViews()
        contentContainer.addView(infoCard("🔒 Solvrik Official Store v5.1", "Direct APK install, auto-update popups & Pre-Registration for upcoming apps."))
        contentContainer.addView(sectionHeading("OFFICIAL LINKS & SUPPORT"))
        contentContainer.addView(linkRow("💬", "Support Desk", "@SolvrikSupportBot") { openTelegram("SolvrikSupportBot") })
        contentContainer.addView(linkRow("📢", "Official Channel", "@SolvrikHQ") { openTelegram("SolvrikHQ") })
        contentContainer.addView(linkRow("🌐", "Solvrik Website", "solvrikhq.github.io") { openUrl("https://solvrikhq.github.io/") })
        contentContainer.addView(linkRow("🛡️", "Admin Panel", "Tap for HQ Controls (PIN Protected)") { promptAdminLogin() })
    }

    private fun linkRow(icon: String, title: String, sub: String, onClick: () -> Unit): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
        background = cardDrawable(cCard, cStroke); setPadding(dp(14), dp(12), dp(14), dp(12))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(8) }
        addView(TextView(this@MainActivity).apply { text = icon; textSize = 20f; layoutParams = LinearLayout.LayoutParams(dp(36), dp(36)); gravity = Gravity.CENTER })
        val col = LinearLayout(this@MainActivity).apply {
            orientation = LinearLayout.VERTICAL; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(10) }
        }
        col.addView(TextView(this@MainActivity).apply { text = title; setTextColor(cText); textSize = 14f; typeface = Typeface.DEFAULT_BOLD })
        col.addView(TextView(this@MainActivity).apply { text = sub; setTextColor(cMuted); textSize = 11.5f })
        addView(col)
        addView(TextView(this@MainActivity).apply { text = "↗"; setTextColor(Color.parseColor("#2563EB")); textSize = 16f; typeface = Typeface.DEFAULT_BOLD })
        setOnClickListener { onClick() }
    }

    private fun infoCard(title: String, desc: String): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = cardDrawable(cCard, cStroke); setPadding(dp(14), dp(12), dp(14), dp(12))
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) }
        addView(TextView(this@MainActivity).apply { text = title; setTextColor(cText); textSize = 14f; typeface = Typeface.DEFAULT_BOLD })
        addView(TextView(this@MainActivity).apply { text = desc; setTextColor(cMuted); textSize = 12f; setPadding(0, dp(3), 0, 0) })
    }

    private fun sectionHeading(label: String): TextView = TextView(this).apply {
        text = label; setTextColor(cMuted); textSize = 11.5f; typeface = Typeface.DEFAULT_BOLD; setPadding(dp(2), dp(8), 0, dp(8))
    }

    private fun makeBottomTab(label: String, onClick: () -> Unit): Button = Button(this).apply {
        text = label; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f); setOnClickListener { onClick() }
    }

    private fun highlightTab(activeBtn: Button) {
        listOf(storeTabBtn, launchTabBtn, menuTabBtn).forEach { b ->
            val selected = (b == activeBtn)
            b.setTextColor(if (selected) Color.parseColor("#2563EB") else cMuted)
            b.setBackgroundColor(if (selected) cTabBg else Color.TRANSPARENT)
        }
    }

    private fun cardDrawable(bgColor: Int, strokeColor: Int): GradientDrawable = GradientDrawable().apply {
        setColor(bgColor); setStroke(dp(1), strokeColor); cornerRadius = dp(14).toFloat()
    }

    private fun openTelegram(username: String) {
        val clean = username.removePrefix("@")
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("tg://resolve?domain=$clean"))) }
        catch (_: Exception) { openUrl("https://telegram.me/$clean") }
    }

    private fun openUrl(url: String) { try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (_: Exception) {} }
    private fun toast(msg: String) { Toast.makeText(this, msg, Toast.LENGTH_SHORT).show() }
    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
