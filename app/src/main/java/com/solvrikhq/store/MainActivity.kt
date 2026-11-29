package com.solvrikhq.store

import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var contentContainer: LinearLayout
    private lateinit var storeTabBtn: Button
    private lateinit var launchTabBtn: Button
    private lateinit var menuTabBtn: Button
    private lateinit var announceBanner: TextView

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val storeJsonUrl = "https://solvrikhq.github.io/store.json"
    private val currentStoreVersionCode = 3

    private var storeData: JSONObject? = null
    private var isDownloading = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#050811"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // Top Header
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#090F1C"))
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
        }

        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(12)
            }
        }
        titleCol.addView(TextView(this).apply {
            text = "Solvrik Store"
            setTextColor(Color.WHITE)
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
        })
        titleCol.addView(TextView(this).apply {
            text = "Official App Hub • v3.0"
            setTextColor(Color.parseColor("#34D399"))
            textSize = 11.5f
        })

        val refreshBtn = Button(this).apply {
            text = "↻"
            setTextColor(Color.WHITE)
            textSize = 16f
            background = cardDrawable("#121C33", "#334155")
            layoutParams = LinearLayout.LayoutParams(dp(38), dp(38))
            setOnClickListener { fetchStoreData() }
        }

        topBar.addView(logoBadge)
        topBar.addView(titleCol)
        topBar.addView(refreshBtn)
        root.addView(topBar)

        // Announcement Banner
        announceBanner = TextView(this).apply {
            setBackgroundColor(Color.parseColor("#102347"))
            setTextColor(Color.parseColor("#93C5FD"))
            textSize = 11.5f
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(7), dp(12), dp(7))
            visibility = View.GONE
        }
        root.addView(announceBanner)

        // Scrollable Body
        val scroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
            setPadding(dp(14), dp(12), dp(14), dp(16))
        }
        contentContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        scroll.addView(contentContainer)
        root.addView(scroll)

        // Bottom 3-Tab Bar
        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#090F1C"))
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
        fetchStoreData()
    }

    private fun fetchStoreData() {
        highlightTab(storeTabBtn)
        contentContainer.removeAllViews()
        contentContainer.addView(TextView(this).apply {
            text = "Loading Solvrik Store catalog..."
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 13f
            setPadding(dp(4), dp(16), 0, dp(16))
        })

        executor.execute {
            try {
                val conn = URL("$storeJsonUrl?t=${System.currentTimeMillis()}").openConnection() as HttpURLConnection
                conn.connectTimeout = 8000
                conn.readTimeout = 8000
                val text = conn.inputStream.bufferedReader().readText()
                val json = JSONObject(text)
                storeData = json

                mainHandler.post {
                    val ann = json.optString("announcement", "")
                    if (ann.isNotBlank()) {
                        announceBanner.text = ann
                        announceBanner.visibility = View.VISIBLE
                    }
                    if (json.optBoolean("maintenance", false)) {
                        showMaintenanceScreen(
                            json.optString("maintenanceTitle", "Solvrik Store Upgrading"),
                            json.optString("maintenanceMsg", "Kuch minutes mein wapas check karein.")
                        )
                    } else {
                        showStoreTab()
                    }
                }
            } catch (_: Exception) {
                mainHandler.post {
                    contentContainer.removeAllViews()
                    contentContainer.addView(
                        infoCard("⚠️ Offline / Connection Error", "Internet check karein aur upar ↻ button dabayein.")
                    )
                }
            }
        }
    }

    private fun showMaintenanceScreen(title: String, msg: String) {
        contentContainer.removeAllViews()
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            background = cardDrawable("#121C33", "#F59E0B")
            setPadding(dp(20), dp(24), dp(20), dp(24))
        }
        box.addView(TextView(this).apply {
            text = "🛠️ $title"
            setTextColor(Color.WHITE)
            textSize = 18f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        })
        box.addView(TextView(this).apply {
            text = msg
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(16))
        })
        box.addView(Button(this).apply {
            text = "💬 Contact Support Desk"
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#10B981"))
                cornerRadius = dp(10).toFloat()
            }
            setOnClickListener { openTelegram("SolvrikSupportBot") }
        })
        contentContainer.addView(box)
    }

    // ==================== TAB 1: SOLVRIK APP STORE (APKs) ====================
    private fun showStoreTab() {
        highlightTab(storeTabBtn)
        contentContainer.removeAllViews()

        val data = storeData
        if (data == null) {
            fetchStoreData()
            return
        }

        // Self-Update Check for Solvrik Store
        val latestStoreVer = data.optInt("storeVersionCode", currentStoreVersionCode)
        val latestStoreName = data.optString("storeVersionName", "3.0.0")
        val storeApkUrl = data.optString("storeApkUrl", "")
        if (latestStoreVer > currentStoreVersionCode && storeApkUrl.isNotBlank()) {
            val updateCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = cardDrawable("#0F2338", "#34D399")
                setPadding(dp(14), dp(14), dp(14), dp(14))
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(12) }
            }
            updateCard.addView(TextView(this).apply {
                text = "✨ Solvrik Store Update Available (v$latestStoreName)"
                setTextColor(Color.WHITE)
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
            })
            val pBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = 100
                visibility = View.GONE
            }
            val pTxt = TextView(this).apply {
                setTextColor(Color.parseColor("#34D399"))
                textSize = 11.5f
                visibility = View.GONE
            }
            val updBtn = Button(this).apply {
                text = "⬇️ Update Store Now"
                setTextColor(Color.WHITE)
                textSize = 12.5f
                typeface = Typeface.DEFAULT_BOLD
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#10B981"))
                    cornerRadius = dp(9).toFloat()
                }
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(8) }
                setOnClickListener {
                    downloadAndInstallApk("Solvrik-Store-v$latestStoreName.apk", storeApkUrl, pBar, pTxt)
                }
            }
            updateCard.addView(pBar)
            updateCard.addView(pTxt)
            updateCard.addView(updBtn)
            contentContainer.addView(updateCard)
        }

        contentContainer.addView(sectionHeading("SOLVRIK OFFICIAL APPS (DIRECT INSTALL)"))

        val apps = data.optJSONArray("apps") ?: JSONArray()
        for (i in 0 until apps.length()) {
            val app = apps.getJSONObject(i)
            contentContainer.addView(buildStoreAppCard(app))
        }
    }

    private fun buildStoreAppCard(app: JSONObject): View {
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

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardDrawable("#121C33", "#1E293B")
            setPadding(dp(14), dp(14), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(12) }
        }

        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val icoView = TextView(this).apply {
            text = icon
            textSize = 24f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1E293B"))
                cornerRadius = dp(12).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
        }

        val meta = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(12)
            }
        }
        meta.addView(TextView(this).apply {
            text = name
            setTextColor(Color.WHITE)
            textSize = 15.5f
            typeface = Typeface.DEFAULT_BOLD
        })
        meta.addView(TextView(this).apply {
            text = "$category • v$verName • $size"
            setTextColor(Color.parseColor("#34D399"))
            textSize = 11.5f
        })

        topRow.addView(icoView)
        topRow.addView(meta)
        card.addView(topRow)

        card.addView(TextView(this).apply {
            text = desc
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 12.5f
            setPadding(0, dp(8), 0, dp(10))
        })

        val progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(8)).apply {
                bottomMargin = dp(6)
            }
        }
        val statusText = TextView(this).apply {
            setTextColor(Color.parseColor("#38BDF8"))
            textSize = 11.5f
            visibility = View.GONE
            setPadding(0, 0, 0, dp(6))
        }
        card.addView(progressBar)
        card.addView(statusText)

        val actionBtn = Button(this).apply {
            textSize = 12.5f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            when {
                status != "live" || apkUrl.isBlank() -> {
                    text = "⏳ Coming Soon"
                    setTextColor(Color.parseColor("#FBBF24"))
                    background = cardDrawable("#1F1B12", "#78350F")
                    setOnClickListener { toast("$name jald hi Solvrik Store par live hoga!") }
                }
                installedVerCode >= remoteVerCode -> {
                    text = "✅ Installed — Open App"
                    setTextColor(Color.WHITE)
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#10B981"))
                        cornerRadius = dp(10).toFloat()
                    }
                    setOnClickListener {
                        val launch = packageManager.getLaunchIntentForPackage(pkg)
                        if (launch != null) startActivity(launch) else toast("App launch nahi ho paya")
                    }
                }
                installedVerCode > 0 -> {
                    text = "⬆️ Update Available (v$verName)"
                    setTextColor(Color.WHITE)
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#F59E0B"))
                        cornerRadius = dp(10).toFloat()
                    }
                    setOnClickListener {
                        downloadAndInstallApk("${name.replace(" ", "-")}-v$verName.apk", apkUrl, progressBar, statusText)
                    }
                }
                else -> {
                    text = "⬇️ Download & Install ($size)"
                    setTextColor(Color.WHITE)
                    background = GradientDrawable().apply {
                        setColor(Color.parseColor("#2563EB"))
                        cornerRadius = dp(10).toFloat()
                    }
                    setOnClickListener {
                        downloadAndInstallApk("${name.replace(" ", "-")}-v$verName.apk", apkUrl, progressBar, statusText)
                    }
                }
            }
        }
        card.addView(actionBtn)
        return card
    }

    private fun downloadAndInstallApk(
        fileName: String,
        apkUrl: String,
        progressBar: ProgressBar,
        statusText: TextView
    ) {
        if (isDownloading) {
            toast("Ek download pehle se chal raha hai...")
            return
        }
        isDownloading = true
        progressBar.visibility = View.VISIBLE
        progressBar.progress = 0
        statusText.visibility = View.VISIBLE
        statusText.text = "Starting download..."

        executor.execute {
            try {
                val dir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                if (dir != null && !dir.exists()) dir.mkdirs()
                val outFile = File(dir, fileName)
                if (outFile.exists()) outFile.delete()

                val conn = URL(apkUrl).openConnection() as HttpURLConnection
                conn.instanceFollowRedirects = true
                conn.connectTimeout = 15000
                conn.readTimeout = 30000
                conn.connect()

                val totalBytes = conn.contentLengthLong
                val input = conn.inputStream
                val output = FileOutputStream(outFile)
                val buffer = ByteArray(8192)
                var downloaded = 0L
                var read: Int

                while (input.read(buffer).also { read = it } != -1) {
                    output.write(buffer, 0, read)
                    downloaded += read
                    if (totalBytes > 0) {
                        val pct = ((downloaded * 100) / totalBytes).toInt()
                        mainHandler.post {
                            progressBar.progress = pct
                            statusText.text = "Downloading... $pct%"
                        }
                    }
                }
                output.flush()
                output.close()
                input.close()

                mainHandler.post {
                    isDownloading = false
                    progressBar.progress = 100
                    statusText.text = "✅ Download complete — Opening Installer..."
                    installApkFile(outFile)
                }
            } catch (e: Exception) {
                mainHandler.post {
                    isDownloading = false
                    progressBar.visibility = View.GONE
                    statusText.text = "❌ Download failed: ${e.message ?: "Check internet"}"
                }
            }
        }
    }

    private fun installApkFile(apkFile: File) {
        try {
            val uri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", apkFile)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(intent)
        } catch (e: Exception) {
            toast("Installer error: ${e.message}")
        }
    }

    private fun getInstalledVersionCode(pkg: String): Long {
        if (pkg.isBlank()) return -1
        return try {
            val info = packageManager.getPackageInfo(pkg, 0)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
        } catch (_: PackageManager.NameNotFoundException) {
            -1
        }
    }

    // ==================== TAB 2: BOTS & MINI APPS LAUNCHER ====================
    private fun showLaunchersTab() {
        highlightTab(launchTabBtn)
        contentContainer.removeAllViews()

        contentContainer.addView(sectionHeading("TELEGRAM BOTS (STAGE 1)"))
        contentContainer.addView(linkRow("🧰", "Solvrik ToolBox Bot", "@SolvrikToolsBot • 165+ Tools") { openTelegram("SolvrikToolsBot") })
        contentContainer.addView(linkRow("🎬", "Solvrik Media Bot", "@SolvrikMediaBot • Media Tools") { openTelegram("SolvrikMediaBot") })
        contentContainer.addView(linkRow("📚", "Solvrik Notes Bot", "@SolvrikNotesBot • All-India Notes") { openTelegram("SolvrikNotesBot") })

        contentContainer.addView(sectionHeading("WEB MINI APPS (STAGE 2)"))
        contentContainer.addView(linkRow("🎨", "Pro Photo & PDF Studio", "solvrikhq.github.io/studio.html") { openUrl("https://solvrikhq.github.io/studio.html") })
        contentContainer.addView(linkRow("🎧", "Media Web Studio", "solvrikhq.github.io/media.html") { openUrl("https://solvrikhq.github.io/media.html") })
    }

    // ==================== TAB 3: MENU, SOCIALS & SUPPORT ====================
    private fun showMenuTab() {
        highlightTab(menuTabBtn)
        contentContainer.removeAllViews()

        contentContainer.addView(
            infoCard("🔒 Solvrik Zero-Knowledge Store", "Lightweight (~4 MB) official app hub. Saare apps direct verify aur auto-update hote hain.")
        )

        contentContainer.addView(sectionHeading("OFFICIAL LINKS & SOCIALS"))
        contentContainer.addView(linkRow("🌐", "Solvrik Web", "solvrikhq.github.io") { openUrl("https://solvrikhq.github.io/") })
        contentContainer.addView(linkRow("📢", "Telegram Channel", "@SolvrikHQ") { openTelegram("SolvrikHQ") })
        contentContainer.addView(linkRow("📸", "Instagram", "@solvrik.hq") { openUrl("https://www.instagram.com/solvrik.hq/") })
        contentContainer.addView(linkRow("▶️", "YouTube Shorts", "@SolvrikHQ") { openUrl("https://www.youtube.com/@SolvrikHQ") })

        contentContainer.addView(sectionHeading("SUPPORT DESK"))
        val supportBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardDrawable("#0F2338", "#34D399")
            setPadding(dp(16), dp(14), dp(16), dp(16))
        }
        supportBox.addView(TextView(this).apply {
            text = "💬 Solvrik Support & Help Desk"
            setTextColor(Color.WHITE)
            textSize = 15.5f
            typeface = Typeface.DEFAULT_BOLD
        })
        supportBox.addView(TextView(this).apply {
            text = "Koi help, bug report ya custom bot/app query ho toh seedha Support Desk kholein."
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 12.5f
            setPadding(0, dp(4), 0, dp(12))
        })
        supportBox.addView(Button(this).apply {
            text = "🚀 Open Support Desk"
            setTextColor(Color.WHITE)
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#10B981"))
                cornerRadius = dp(10).toFloat()
            }
            setOnClickListener { openTelegram("SolvrikSupportBot") }
        })
        contentContainer.addView(supportBox)
    }

    // ==================== UI HELPERS ====================
    private fun linkRow(icon: String, title: String, sub: String, onClick: () -> Unit): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = cardDrawable("#121C33", "#1E293B")
            setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }

            addView(TextView(this@MainActivity).apply {
                text = icon
                textSize = 20f
                layoutParams = LinearLayout.LayoutParams(dp(36), dp(36))
                gravity = Gravity.CENTER
            })
            val col = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(10)
                }
            }
            col.addView(TextView(this@MainActivity).apply {
                text = title
                setTextColor(Color.WHITE)
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
            })
            col.addView(TextView(this@MainActivity).apply {
                text = sub
                setTextColor(Color.parseColor("#94A3B8"))
                textSize = 11.5f
            })
            addView(col)
            addView(TextView(this@MainActivity).apply {
                text = "↗"
                setTextColor(Color.parseColor("#60A5FA"))
                textSize = 16f
                typeface = Typeface.DEFAULT_BOLD
            })
            setOnClickListener { onClick() }
        }
    }

    private fun infoCard(title: String, desc: String): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardDrawable("#0F172A", "#1E293B")
            setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) }
            addView(TextView(this@MainActivity).apply {
                text = title
                setTextColor(Color.WHITE)
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
            })
            addView(TextView(this@MainActivity).apply {
                text = desc
                setTextColor(Color.parseColor("#94A3B8"))
                textSize = 12f
                setPadding(0, dp(3), 0, 0)
            })
        }
    }

    private fun sectionHeading(label: String): TextView {
        return TextView(this).apply {
            text = label
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 11.5f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(dp(2), dp(8), 0, dp(8))
        }
    }

    private fun makeBottomTab(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { onClick() }
        }
    }

    private fun highlightTab(activeBtn: Button) {
        listOf(storeTabBtn, launchTabBtn, menuTabBtn).forEach { b ->
            val selected = (b == activeBtn)
            b.setTextColor(if (selected) Color.parseColor("#60A5FA") else Color.parseColor("#94A3B8"))
            b.setBackgroundColor(if (selected) Color.parseColor("#172554") else Color.TRANSPARENT)
        }
    }

    private fun cardDrawable(bgHex: String, strokeHex: String): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(bgHex))
            setStroke(dp(1), Color.parseColor(strokeHex))
            cornerRadius = dp(14).toFloat()
        }
    }

    private fun openTelegram(username: String) {
        val clean = username.removePrefix("@")
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("tg://resolve?domain=$clean")))
        } catch (_: Exception) {
            openUrl("https://telegram.me/$clean")
        }
    }

    private fun openUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
        }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
