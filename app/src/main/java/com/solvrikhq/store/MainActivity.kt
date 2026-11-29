package com.solvrikhq.store

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.util.Base64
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
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import java.util.concurrent.Executors
import kotlin.random.Random

class MainActivity : AppCompatActivity() {

    private lateinit var contentContainer: LinearLayout
    private lateinit var dlTabBtn: Button
    private lateinit var toolsTabBtn: Button
    private lateinit var notesTabBtn: Button
    private lateinit var profileTabBtn: Button

    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private var ytDlReady = false
    private var isDownloading = false

    // Notes JSON URL (Aage isko apne PythonAnywhere /api/notes URL se bhi badal sakte hain)
    private val notesConfigUrl = "https://solvrikhq.github.io/config.json"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize Seal-style Native yt-dlp + FFmpeg Engine in background
        executor.execute {
            try {
                YoutubeDL.getInstance().init(applicationContext)
                FFmpeg.getInstance().init(applicationContext)
                ytDlReady = true
            } catch (_: Exception) {
                ytDlReady = false
            }
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#050811"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // Top Native Header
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
            text = "v2.0 Native • Seal Engine + Offline Tools"
            setTextColor(Color.parseColor("#34D399"))
            textSize = 11f
        })

        topBar.addView(logoBadge)
        topBar.addView(titleCol)
        root.addView(topBar)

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

        // Bottom 4-Tab Native Bar
        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#090F1C"))
            setPadding(dp(6), dp(8), dp(6), dp(10))
        }
        dlTabBtn = makeBottomTab("📥 Media") { showDownloaderTab() }
        toolsTabBtn = makeBottomTab("🧰 Tools") { showToolsTab() }
        notesTabBtn = makeBottomTab("📚 Notes") { showNotesTab() }
        profileTabBtn = makeBottomTab("👤 Menu") { showProfileTab() }

        bottomBar.addView(dlTabBtn)
        bottomBar.addView(toolsTabBtn)
        bottomBar.addView(notesTabBtn)
        bottomBar.addView(profileTabBtn)
        root.addView(bottomBar)

        setContentView(root)
        showDownloaderTab()
    }

    // ==================== TAB 1: SEAL-STYLE NATIVE DOWNLOADER ====================
    private fun showDownloaderTab() {
        highlightTab(dlTabBtn)
        contentContainer.removeAllViews()

        contentContainer.addView(sectionHeading("DIRECT MEDIA DOWNLOADER (SEAL ENGINE)"))

        val dlCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardDrawable("#121C33", "#2563EB")
            setPadding(dp(16), dp(16), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(14) }
        }

        dlCard.addView(TextView(this).apply {
            text = "YouTube, Shorts, Reels & Video Downloader"
            setTextColor(Color.WHITE)
            textSize = 15.5f
            typeface = Typeface.DEFAULT_BOLD
        })
        dlCard.addView(TextView(this).apply {
            text = "Aapke phone ke apne internet se direct Downloads/Solvrik folder mein save hoga — zero server block."
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 12f
            setPadding(0, dp(4), 0, dp(12))
        })

        val urlInput = EditText(this).apply {
            hint = "Paste YouTube / Shorts / Reels link here..."
            setHintTextColor(Color.parseColor("#64748B"))
            setTextColor(Color.WHITE)
            textSize = 13.5f
            background = cardDrawable("#090F1C", "#334155")
            setPadding(dp(12), dp(12), dp(12), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) }
        }
        dlCard.addView(urlInput)

        val pasteBtn = Button(this).apply {
            text = "📋 Paste From Clipboard"
            setTextColor(Color.parseColor("#93C5FD"))
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            background = cardDrawable("#0F172A", "#334155")
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) }
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = cm.primaryClip?.getItemAt(0)?.text?.toString() ?: ""
                if (clip.isNotBlank()) urlInput.setText(clip)
                else toast("Clipboard khali hai")
            }
        }
        dlCard.addView(pasteBtn)

        val progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progress = 0
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(8)
            ).apply { bottomMargin = dp(8) }
        }
        val statusText = TextView(this).apply {
            text = "Ready to download"
            setTextColor(Color.parseColor("#34D399"))
            textSize = 12f
            setPadding(0, dp(2), 0, dp(10))
        }

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        val mp4Btn = Button(this).apply {
            text = "🎬 Download MP4"
            setTextColor(Color.WHITE)
            textSize = 12.5f
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#2563EB"))
                cornerRadius = dp(10).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(6)
            }
            setOnClickListener {
                startNativeDownload(urlInput.text.toString().trim(), false, progressBar, statusText)
            }
        }

        val mp3Btn = Button(this).apply {
            text = "🎵 Download MP3"
            setTextColor(Color.WHITE)
            textSize = 12.5f
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#10B981"))
                cornerRadius = dp(10).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(6)
            }
            setOnClickListener {
                startNativeDownload(urlInput.text.toString().trim(), true, progressBar, statusText)
            }
        }

        btnRow.addView(mp4Btn)
        btnRow.addView(mp3Btn)

        dlCard.addView(progressBar)
        dlCard.addView(statusText)
        dlCard.addView(btnRow)
        contentContainer.addView(dlCard)

        contentContainer.addView(sectionHeading("SAVED FILES LOCATION"))
        contentContainer.addView(
            infoBanner("📁 Phone Storage → Downloads → Solvrik", "Saari downloaded videos aur MP3 audio seedha aapki Gallery / File Manager mein save hoti hain.")
        )
    }

    private fun startNativeDownload(
        url: String,
        audioOnly: Boolean,
        progressBar: ProgressBar,
        statusText: TextView
    ) {
        if (url.isBlank() || !url.startsWith("http")) {
            toast("Pehle sahi video link paste karein")
            return
        }
        if (isDownloading) {
            toast("Ek download pehle se chal raha hai...")
            return
        }

        isDownloading = true
        progressBar.visibility = View.VISIBLE
        progressBar.progress = 0
        statusText.setTextColor(Color.parseColor("#38BDF8"))
        statusText.text = "Initializing Seal yt-dlp engine..."

        executor.execute {
            try {
                if (!ytDlReady) {
                    YoutubeDL.getInstance().init(applicationContext)
                    FFmpeg.getInstance().init(applicationContext)
                    ytDlReady = true
                }

                val outDir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "Solvrik"
                )
                if (!outDir.exists()) outDir.mkdirs()

                val request = YoutubeDLRequest(url)
                request.addOption("-o", "${outDir.absolutePath}/%(title).60s.%(ext)s")
                if (audioOnly) {
                    request.addOption("-x")
                    request.addOption("--audio-format", "mp3")
                } else {
                    request.addOption("-f", "best[ext=mp4]/best")
                }

                YoutubeDL.getInstance().execute(request) { progress, eta, _ ->
                    mainHandler.post {
                        val p = progress.toInt().coerceIn(0, 100)
                        progressBar.progress = p
                        statusText.text = "Downloading... $p% (ETA: ${eta}s)"
                    }
                }

                mainHandler.post {
                    isDownloading = false
                    progressBar.progress = 100
                    statusText.setTextColor(Color.parseColor("#34D399"))
                    statusText.text = "✅ Saved in Downloads/Solvrik!"
                    toast("Download Complete! Check Downloads/Solvrik")
                }
            } catch (e: Exception) {
                mainHandler.post {
                    isDownloading = false
                    progressBar.visibility = View.GONE
                    statusText.setTextColor(Color.parseColor("#F87171"))
                    statusText.text = "❌ Error: ${e.message ?: "Download failed"}"
                }
            }
        }
    }

    // ==================== TAB 2: 100% NATIVE OFFLINE TOOLS ====================
    private fun showToolsTab() {
        highlightTab(toolsTabBtn)
        contentContainer.removeAllViews()

        contentContainer.addView(sectionHeading("MATH & FINANCE TOOLS (OFFLINE)"))
        contentContainer.addView(toolCard("🧮", "Smart Calculator", "Instant expression & percentage math") { openSmartCalcDialog() })
        contentContainer.addView(toolCard("💰", "GST Calculator (India)", "Add or remove 5%, 12%, 18%, 28% GST") { openGstDialog() })
        contentContainer.addView(toolCard("🎂", "Age Calculator", "Exact age in years from birth year") { openAgeDialog() })
        contentContainer.addView(toolCard("📏", "Data Size Converter", "Convert KB ↔ MB ↔ GB for exam forms") { openDataUnitDialog() })

        contentContainer.addView(sectionHeading("TEXT & STUDENT UTILITIES (OFFLINE)"))
        contentContainer.addView(toolCard("📝", "Word & Char Counter", "Count words, characters & lines") { openWordCounterDialog() })
        contentContainer.addView(toolCard("🔠", "Text Case Converter", "UPPERCASE, lowercase & Title Case") { openCaseConverterDialog() })
        contentContainer.addView(toolCard("🔐", "Password Generator", "16-character strong random password") { openPassGenDialog() })
        contentContainer.addView(toolCard("🧬", "Base64 Encoder / Decoder", "Encode or decode text locally") { openBase64Dialog() })
    }

    // ==================== TAB 3: LIVE SYNCED NOTES (PYTHONANYWHERE / GITHUB) ====================
    private fun showNotesTab() {
        highlightTab(notesTabBtn)
        contentContainer.removeAllViews()

        contentContainer.addView(sectionHeading("ALL-INDIA NOTES LIBRARY (LIVE SYNC)"))

        val loading = TextView(this).apply {
            text = "Loading synced notes..."
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 13f
            setPadding(dp(4), dp(12), 0, dp(12))
        }
        contentContainer.addView(loading)

        executor.execute {
            try {
                val conn = URL("$notesConfigUrl?t=${System.currentTimeMillis()}").openConnection() as HttpURLConnection
                conn.connectTimeout = 8000
                conn.readTimeout = 8000
                val text = conn.inputStream.bufferedReader().readText()
                val json = JSONObject(text)
                val notes = json.optJSONArray("notes") ?: JSONArray()

                mainHandler.post {
                    contentContainer.removeView(loading)
                    if (notes.length() == 0) {
                        contentContainer.addView(infoBanner("No Notes Yet", "Notes sync hote hi yahan dikhenge."))
                        return@post
                    }
                    for (i in 0 until notes.length()) {
                        val item = notes.getJSONObject(i)
                        val title = item.optString("title", "Study Note")
                        val sub = "${item.optString("category", "General")} • ${item.optString("tag", "PDF")}"
                        val url = item.optString("url", "")
                        contentContainer.addView(toolCard("📄", title, sub) {
                            if (url.isNotBlank()) openUrl(url)
                        })
                    }
                }
            } catch (_: Exception) {
                mainHandler.post {
                    loading.text = "⚠️ Internet check karein ya Telegram Notes Bot use karein."
                    contentContainer.addView(toolCard("🤖", "Open @SolvrikNotesBot", "PythonAnywhere Live Notes Bot") {
                        openTelegram("SolvrikNotesBot")
                    })
                }
            }
        }
    }

    // ==================== TAB 4: PROFILE, LINKS & SUPPORT ====================
    private fun showProfileTab() {
        highlightTab(profileTabBtn)
        contentContainer.removeAllViews()

        contentContainer.addView(
            infoBanner("🔒 Solvrik Zero-Knowledge Native App", "Saare downloads aur tools aapke apne phone par chalte hain — zero file storage on server.")
        )

        contentContainer.addView(sectionHeading("OFFICIAL ECOSYSTEM LINKS"))
        contentContainer.addView(linkRow("Solvrik Web Hub", "solvrikhq.github.io") { openUrl("https://solvrikhq.github.io/") })
        contentContainer.addView(linkRow("Telegram Channel", "@SolvrikHQ") { openTelegram("SolvrikHQ") })
        contentContainer.addView(linkRow("Instagram", "@solvrik.hq") { openUrl("https://www.instagram.com/solvrik.hq/") })
        contentContainer.addView(linkRow("YouTube Shorts", "@SolvrikHQ") { openUrl("https://www.youtube.com/@SolvrikHQ") })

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
            text = "Koi help, bug report ya custom bot/app banwana ho toh seedha Support Desk kholein."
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

    // ==================== NATIVE TOOL DIALOGS ====================
    private fun openSmartCalcDialog() {
        val input = EditText(this).apply { hint = "e.g. 450 * 18 / 100" }
        AlertDialog.Builder(this)
            .setTitle("🧮 Smart Calculator")
            .setView(input)
            .setPositiveButton("Calculate") { _, _ ->
                val expr = input.text.toString().trim()
                toast("Result: ${evalSimpleExpr(expr)}")
            }
            .setNegativeButton("Close", null)
            .show()
    }

    private fun evalSimpleExpr(expr: String): String {
        return try {
            val clean = expr.replace(" ", "")
            when {
                clean.contains("+") -> clean.split("+").sumOf { it.toDouble() }.toString()
                clean.contains("-") -> {
                    val p = clean.split("-")
                    (p[0].toDouble() - p[1].toDouble()).toString()
                }
                clean.contains("*") -> {
                    val p = clean.split("*")
                    (p[0].toDouble() * p[1].toDouble()).toString()
                }
                clean.contains("/") -> {
                    val p = clean.split("/")
                    (p[0].toDouble() / p[1].toDouble()).toString()
                }
                else -> clean.toDouble().toString()
            }
        } catch (_: Exception) {
            "Use format like 450*18 or 100+25"
        }
    }

    private fun openGstDialog() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(10), dp(18), dp(4))
        }
        val amt = EditText(this).apply {
            hint = "Amount (₹)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val rate = EditText(this).apply {
            hint = "GST % (e.g. 18)"
            setText("18")
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        box.addView(amt)
        box.addView(rate)
        AlertDialog.Builder(this)
            .setTitle("💰 GST Calculator")
            .setView(box)
            .setPositiveButton("Calculate") { _, _ ->
                val a = amt.text.toString().toDoubleOrNull() ?: 0.0
                val r = rate.text.toString().toDoubleOrNull() ?: 18.0
                val gst = a * r / 100.0
                val total = a + gst
                AlertDialog.Builder(this)
                    .setTitle("GST Result")
                    .setMessage("Base: ₹%.2f\nGST (%.1f%%): ₹%.2f\nTotal: ₹%.2f".format(a, r, gst, total))
                    .setPositiveButton("OK", null).show()
            }
            .setNegativeButton("Close", null).show()
    }

    private fun openAgeDialog() {
        val input = EditText(this).apply {
            hint = "Birth Year (e.g. 2004)"
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        AlertDialog.Builder(this)
            .setTitle("🎂 Age Calculator")
            .setView(input)
            .setPositiveButton("Check") { _, _ ->
                val y = input.text.toString().toIntOrNull() ?: 2000
                val cur = Calendar.getInstance().get(Calendar.YEAR)
                toast("Approx Age: ${cur - y} years")
            }
            .setNegativeButton("Close", null).show()
    }

    private fun openDataUnitDialog() {
        val input = EditText(this).apply {
            hint = "Enter size in MB (e.g. 2.5)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        AlertDialog.Builder(this)
            .setTitle("📏 Data Converter")
            .setView(input)
            .setPositiveButton("Convert") { _, _ ->
                val mb = input.text.toString().toDoubleOrNull() ?: 0.0
                val kb = mb * 1024
                val gb = mb / 1024
                AlertDialog.Builder(this)
                    .setTitle("Converted Size")
                    .setMessage("%.2f MB =\n• %.0f KB\n• %.4f GB".format(mb, kb, gb))
                    .setPositiveButton("OK", null).show()
            }
            .setNegativeButton("Close", null).show()
    }

    private fun openWordCounterDialog() {
        val input = EditText(this).apply { hint = "Paste or type text here..." }
        AlertDialog.Builder(this)
            .setTitle("📝 Word Counter")
            .setView(input)
            .setPositiveButton("Count") { _, _ ->
                val t = input.text.toString().trim()
                val words = if (t.isEmpty()) 0 else t.split(Regex("\\s+")).size
                toast("Words: $words | Chars: ${t.length}")
            }
            .setNegativeButton("Close", null).show()
    }

    private fun openCaseConverterDialog() {
        val input = EditText(this).apply { hint = "Enter text..." }
        AlertDialog.Builder(this)
            .setTitle("🔠 Case Converter")
            .setView(input)
            .setPositiveButton("UPPERCASE") { _, _ -> copyText(input.text.toString().uppercase()) }
            .setNeutralButton("lowercase") { _, _ -> copyText(input.text.toString().lowercase()) }
            .setNegativeButton("Close", null).show()
    }

    private fun openPassGenDialog() {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789!@#$%&*"
        val pwd = (1..16).map { chars[Random.nextInt(chars.length)] }.joinToString("")
        AlertDialog.Builder(this)
            .setTitle("🔐 Strong Password")
            .setMessage(pwd)
            .setPositiveButton("Copy") { _, _ -> copyText(pwd) }
            .setNegativeButton("Close", null).show()
    }

    private fun openBase64Dialog() {
        val input = EditText(this).apply { hint = "Enter text to encode..." }
        AlertDialog.Builder(this)
            .setTitle("🧬 Base64 Encoder")
            .setView(input)
            .setPositiveButton("Encode & Copy") { _, _ ->
                val encoded = Base64.encodeToString(input.text.toString().toByteArray(), Base64.NO_WRAP)
                copyText(encoded)
            }
            .setNegativeButton("Close", null).show()
    }

    // ==================== UI HELPERS ====================
    private fun toolCard(icon: String, title: String, desc: String, onClick: () -> Unit): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = cardDrawable("#121C33", "#1E293B")
            setPadding(dp(14), dp(13), dp(14), dp(13))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(9) }

            val ico = TextView(this@MainActivity).apply {
                text = icon
                textSize = 21f
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#1E293B"))
                    cornerRadius = dp(11).toFloat()
                }
                layoutParams = LinearLayout.LayoutParams(dp(44), dp(44))
            }
            val mid = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(12)
                }
            }
            mid.addView(TextView(this@MainActivity).apply {
                text = title
                setTextColor(Color.WHITE)
                textSize = 14.5f
                typeface = Typeface.DEFAULT_BOLD
            })
            mid.addView(TextView(this@MainActivity).apply {
                text = desc
                setTextColor(Color.parseColor("#94A3B8"))
                textSize = 12f
            })
            val arrow = TextView(this@MainActivity).apply {
                text = "›"
                setTextColor(Color.parseColor("#60A5FA"))
                textSize = 22f
                typeface = Typeface.DEFAULT_BOLD
            }
            addView(ico)
            addView(mid)
            addView(arrow)
            setOnClickListener { onClick() }
        }
    }

    private fun linkRow(title: String, sub: String, onClick: () -> Unit): View {
        return toolCard("🔗", title, sub, onClick)
    }

    private fun infoBanner(title: String, desc: String): View {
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
                textSize = 13.5f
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
            textSize = 11.5f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { onClick() }
        }
    }

    private fun highlightTab(activeBtn: Button) {
        listOf(dlTabBtn, toolsTabBtn, notesTabBtn, profileTabBtn).forEach { b ->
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

    private fun copyText(text: String) {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Solvrik", text))
        toast("Copied to clipboard!")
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
