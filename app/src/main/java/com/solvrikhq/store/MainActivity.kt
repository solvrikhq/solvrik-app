package com.solvrikhq.store

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var contentContainer: LinearLayout
    private lateinit var homeTabBtn: Button
    private lateinit var miniAppsTabBtn: Button
    private lateinit var profileTabBtn: Button

    // In-App Tool Workspace Overlay
    private lateinit var toolOverlay: LinearLayout
    private lateinit var toolTitleView: TextView
    private lateinit var toolWebView: WebView
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private val fileChooserRequestCode = 1001

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val masterFrame = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#050811"))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // 1. MAIN NATIVE SHELL
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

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
            text = "In-App Zero-Knowledge Hub"
            setTextColor(Color.parseColor("#34D399"))
            textSize = 11.5f
        })

        topBar.addView(logoBadge)
        topBar.addView(titleCol)
        root.addView(topBar)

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
            setBackgroundColor(Color.parseColor("#090F1C"))
            setPadding(dp(8), dp(8), dp(8), dp(10))
        }
        homeTabBtn = makeBottomTab("🏠 Store") { showHomeTab() }
        miniAppsTabBtn = makeBottomTab("⚡ Mini Apps") { showMiniAppsTab() }
        profileTabBtn = makeBottomTab("👤 Profile") { showProfileTab() }

        bottomBar.addView(homeTabBtn)
        bottomBar.addView(miniAppsTabBtn)
        bottomBar.addView(profileTabBtn)
        root.addView(bottomBar)

        // 2. IN-APP TOOL OVERLAY (Runs Studio & Media INSIDE the App)
        toolOverlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#050811"))
            visibility = View.GONE
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        val toolHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#090F1C"))
            setPadding(dp(12), dp(10), dp(14), dp(10))
        }
        val backBtn = Button(this).apply {
            text = "← Back"
            setTextColor(Color.WHITE)
            textSize = 12.5f
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1E293B"))
                cornerRadius = dp(9).toFloat()
            }
            setPadding(dp(12), dp(4), dp(12), dp(4))
            setOnClickListener { closeInAppTool() }
        }
        toolTitleView = TextView(this).apply {
            text = "Solvrik Tool"
            setTextColor(Color.WHITE)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        val localBadge = TextView(this).apply {
            text = "🔒 Local"
            setTextColor(Color.parseColor("#34D399"))
            textSize = 11.5f
            typeface = Typeface.DEFAULT_BOLD
        }
        toolHeader.addView(backBtn)
        toolHeader.addView(toolTitleView)
        toolHeader.addView(localBadge)

        toolWebView = WebView(this).apply {
            setBackgroundColor(Color.parseColor("#050811"))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f)
        }
        toolWebView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = true
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            cacheMode = WebSettings.LOAD_NO_CACHE
            userAgentString = userAgentString.replace("; wv", "")
        }
        toolWebView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val uri = request?.url ?: return false
                val host = uri.host?.lowercase() ?: ""
                if (host.contains("solvrikhq.github.io")) return false
                openUrl(uri.toString())
                return true
            }
        }
        toolWebView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                this@MainActivity.filePathCallback?.onReceiveValue(null)
                this@MainActivity.filePathCallback = filePathCallback
                return try {
                    val intent = fileChooserParams?.createIntent()
                        ?: Intent(Intent.ACTION_GET_CONTENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = "*/*"
                        }
                    startActivityForResult(intent, fileChooserRequestCode)
                    true
                } catch (_: Exception) {
                    this@MainActivity.filePathCallback = null
                    false
                }
            }
        }

        toolOverlay.addView(toolHeader)
        toolOverlay.addView(toolWebView)

        masterFrame.addView(root)
        masterFrame.addView(toolOverlay)
        setContentView(masterFrame)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (toolOverlay.visibility == View.VISIBLE) {
                    if (toolWebView.canGoBack()) toolWebView.goBack() else closeInAppTool()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        showHomeTab()
    }

    private fun openInAppTool(title: String, url: String) {
        toolTitleView.text = title
        toolOverlay.visibility = View.VISIBLE
        toolWebView.clearCache(true)
        toolWebView.loadUrl("$url?v=${System.currentTimeMillis()}")
    }

    private fun closeInAppTool() {
        toolOverlay.visibility = View.GONE
        toolWebView.loadUrl("about:blank")
    }

    private fun showHomeTab() {
        highlightTab(homeTabBtn)
        contentContainer.removeAllViews()

        contentContainer.addView(sectionHeading("IN-APP SMART TOOLS (NO EXTERNAL REDIRECT)"))
        contentContainer.addView(
            appCard(
                icon = "🧰",
                title = "Solvrik ToolBox · Pro Studio",
                desc = "4-corner crop, exact KB/MB & PDF Ink Saver",
                tag = "RUNS IN-APP • 100% LOCAL",
                btnText = "Open",
                accentGreen = false
            ) { openInAppTool("Solvrik ToolBox", "https://solvrikhq.github.io/studio.html") }
        )
        contentContainer.addView(
            appCard(
                icon = "🎬",
                title = "Solvrik Media Studio",
                desc = "500MB+ audio extract, video trim & volume boost",
                tag = "RUNS IN-APP • FAST",
                btnText = "Open",
                accentGreen = false
            ) { openInAppTool("Solvrik Media Studio", "https://solvrikhq.github.io/media.html") }
        )
        contentContainer.addView(
            appCard(
                icon = "📚",
                title = "Solvrik All-India Notes",
                desc = "CBSE, State Boards, JEE, NEET & SSC library",
                tag = "STUDY LIBRARY",
                btnText = "Open",
                accentGreen = true
            ) { openTelegram("SolvrikNotesBot") }
        )
    }

    private fun showMiniAppsTab() {
        highlightTab(miniAppsTabBtn)
        contentContainer.removeAllViews()

        contentContainer.addView(sectionHeading("ON-DEVICE MINI APPS"))
        contentContainer.addView(
            appCard(
                icon = "🎨",
                title = "Pro Photo & PDF Studio",
                desc = "Exam forms, ID cards & clean print PDFs",
                tag = "100% LOCAL PRIVACY",
                btnText = "Launch",
                accentGreen = false
            ) { openInAppTool("Pro Studio", "https://solvrikhq.github.io/studio.html") }
        )
        contentContainer.addView(
            appCard(
                icon = "🎧",
                title = "Audio & Video Studio",
                desc = "Extract WAV audio, trim & compress clips",
                tag = "ON-DEVICE ENGINE",
                btnText = "Launch",
                accentGreen = false
            ) { openInAppTool("Media Studio", "https://solvrikhq.github.io/media.html") }
        )
    }

    private fun showProfileTab() {
        highlightTab(profileTabBtn)
        contentContainer.removeAllViews()

        val profileCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardDrawable("#121C33", "#1E293B")
            setPadding(dp(16), dp(14), dp(16), dp(14))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(12)
            }
        }
        profileCard.addView(TextView(this).apply {
            text = "🔒 Solvrik Zero-Knowledge Profile"
            setTextColor(Color.WHITE)
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
        })
        profileCard.addView(TextView(this).apply {
            text = "0 Bytes Stored • Local-First Privacy Architecture"
            setTextColor(Color.parseColor("#34D399"))
            textSize = 12f
            setPadding(0, dp(4), 0, 0)
        })
        contentContainer.addView(profileCard)

        contentContainer.addView(sectionHeading("WEB & TOOL LINKS"))
        contentContainer.addView(linkRow("Solvrik Web (Main Website)", "solvrikhq.github.io") { openUrl("https://solvrikhq.github.io/") })
        contentContainer.addView(linkRow("Pro Studio Mini App", "Runs inside Solvrik Store") { openInAppTool("Pro Studio", "https://solvrikhq.github.io/studio.html") })
        contentContainer.addView(linkRow("Media Studio Mini App", "Runs inside Solvrik Store") { openInAppTool("Media Studio", "https://solvrikhq.github.io/media.html") })

        contentContainer.addView(sectionHeading("SOCIAL LINKS"))
        contentContainer.addView(linkRow("Telegram Channel", "@SolvrikHQ") { openTelegram("SolvrikHQ") })
        contentContainer.addView(linkRow("Instagram", "@solvrik.hq") { openUrl("https://www.instagram.com/solvrik.hq/") })
        contentContainer.addView(linkRow("YouTube Shorts", "@SolvrikHQ") { openUrl("https://www.youtube.com/@SolvrikHQ") })

        contentContainer.addView(sectionHeading("SUPPORT"))
        val supportBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardDrawable("#0F2338", "#34D399")
            setPadding(dp(16), dp(14), dp(16), dp(16))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                topMargin = dp(4)
            }
        }
        supportBox.addView(TextView(this).apply {
            text = "💬 Solvrik Support & Help Desk"
            setTextColor(Color.WHITE)
            textSize = 15.5f
            typeface = Typeface.DEFAULT_BOLD
        })
        supportBox.addView(TextView(this).apply {
            text = "Koi help, issue ya custom bot/website query ho toh neeche button se seedha Support Desk kholein."
            setTextColor(Color.parseColor("#CBD5E1"))
            textSize = 12.5f
            setPadding(0, dp(4), 0, dp(12))
        })
        val supportBtn = Button(this).apply {
            text = "🚀 Open Support Desk"
            setTextColor(Color.WHITE)
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#10B981"))
                cornerRadius = dp(10).toFloat()
            }
            setOnClickListener { openTelegram("SolvrikSupportBot") }
        }
        supportBox.addView(supportBtn)
        contentContainer.addView(supportBox)
    }

    private fun appCard(
        icon: String,
        title: String,
        desc: String,
        tag: String,
        btnText: String,
        accentGreen: Boolean,
        onAction: () -> Unit
    ): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = cardDrawable("#121C33", "#1E293B")
            setPadding(dp(14), dp(14), dp(14), dp(14))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(10)
            }
        }

        val icoView = TextView(this).apply {
            text = icon
            textSize = 22f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.parseColor("#1E293B"))
                cornerRadius = dp(12).toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(dp(46), dp(46))
        }

        val mid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(12)
                marginEnd = dp(8)
            }
        }
        mid.addView(TextView(this).apply {
            text = title
            setTextColor(Color.WHITE)
            textSize = 14.5f
            typeface = Typeface.DEFAULT_BOLD
        })
        mid.addView(TextView(this).apply {
            text = desc
            setTextColor(Color.parseColor("#94A3B8"))
            textSize = 12f
        })
        mid.addView(TextView(this).apply {
            text = tag
            setTextColor(Color.parseColor("#34D399"))
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(4), 0, 0)
        })

        val actionBtn = Button(this).apply {
            text = btnText
            setTextColor(if (accentGreen) Color.parseColor("#34D399") else Color.WHITE)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            background = GradientDrawable().apply {
                setColor(if (accentGreen) Color.parseColor("#10332B") else Color.parseColor("#2563EB"))
                cornerRadius = dp(9).toFloat()
            }
            setPadding(dp(12), dp(6), dp(12), dp(6))
            setOnClickListener { onAction() }
        }

        card.addView(icoView)
        card.addView(mid)
        card.addView(actionBtn)
        return card
    }

    private fun linkRow(title: String, sub: String, onClick: () -> Unit): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = cardDrawable("#121C33", "#1E293B")
            setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            }
            val col = LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            col.addView(TextView(this@MainActivity).apply {
                text = title
                setTextColor(Color.WHITE)
                textSize = 13.5f
                typeface = Typeface.DEFAULT_BOLD
            })
            col.addView(TextView(this@MainActivity).apply {
                text = sub
                setTextColor(Color.parseColor("#94A3B8"))
                textSize = 11.5f
            })
            val arrow = TextView(this@MainActivity).apply {
                text = "↗"
                setTextColor(Color.parseColor("#38BDF8"))
                textSize = 15f
                typeface = Typeface.DEFAULT_BOLD
            }
            addView(col)
            addView(arrow)
            setOnClickListener { onClick() }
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
        listOf(homeTabBtn, miniAppsTabBtn, profileTabBtn).forEach { b ->
            val selected = (b == activeBtn)
            b.setTextColor(if (selected) Color.parseColor("#60A5FA") else Color.parseColor("#94A3B8"))
            b.setBackgroundColor(if (selected) Color.parseColor("#172554") else Color.TRANSPARENT)
        }
    }

    private fun cardDrawable(bgHex: String, strokeHex: String): GradientDrawable {
        return GradientDrawable().apply {
            setColor(Color.parseColor(bgHex))
            setStroke(dp(1), Color.parseColor(strokeHex))
            cornerRadius = dp(15).toFloat()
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

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == fileChooserRequestCode) {
            val cb = filePathCallback
            filePathCallback = null
            if (cb == null) return
            val results = WebChromeClient.FileChooserParams.parseResult(resultCode, data)
            cb.onReceiveValue(results)
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
