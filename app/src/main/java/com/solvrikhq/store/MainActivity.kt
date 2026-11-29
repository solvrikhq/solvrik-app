package com.solvrikhq.store

import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var contentContainer: LinearLayout
    private lateinit var homeTabBtn: Button
    private lateinit var studiosTabBtn: Button
    private lateinit var profileTabBtn: Button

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

        // Top App Header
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
        val appTitle = TextView(this).apply {
            text = "Solvrik App"
            setTextColor(Color.WHITE)
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
        }
        val appSub = TextView(this).apply {
            text = "Zero-Knowledge Native Hub"
            setTextColor(Color.parseColor("#34D399"))
            textSize = 11.5f
        }
        titleCol.addView(appTitle)
        titleCol.addView(appSub)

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
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        scroll.addView(contentContainer)
        root.addView(scroll)

        // Bottom Native Navigation Bar
        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#090F1C"))
            setPadding(dp(8), dp(8), dp(8), dp(10))
        }

        homeTabBtn = makeBottomTab("🏠 Home") { showHomeTab() }
        studiosTabBtn = makeBottomTab("⚡ Studios") { showStudiosTab() }
        profileTabBtn = makeBottomTab("👤 Profile") { showProfileTab() }

        bottomBar.addView(homeTabBtn)
        bottomBar.addView(studiosTabBtn)
        bottomBar.addView(profileTabBtn)
        root.addView(bottomBar)

        setContentView(root)
        showHomeTab()
    }

    private fun showHomeTab() {
        highlightTab(homeTabBtn)
        contentContainer.removeAllViews()

        contentContainer.addView(sectionHeading("APP EDITION BOTS & SUITES"))
        contentContainer.addView(
            appCard(
                icon = "🧰",
                title = "Solvrik ToolBox · App Edition",
                desc = "165+ tools, PDF Ink Saver & 20KB exam photo",
                tag = "APP EDITION • INSTANT",
                btnText = "Launch",
                accentGreen = true
            ) { openTelegram("SolvrikToolsBot") }
        )
        contentContainer.addView(
            appCard(
                icon = "🎬",
                title = "Solvrik Media · App Edition",
                desc = "Media downloader, audio tools & video trimmer",
                tag = "APP EDITION • FAST",
                btnText = "Launch",
                accentGreen = true
            ) { openTelegram("SolvrikMediaBot") }
        )
        contentContainer.addView(
            appCard(
                icon = "📚",
                title = "Solvrik Notes · App Edition",
                desc = "CBSE, State Boards, JEE, NEET & SSC library",
                tag = "APP EDITION • FREE LIBRARY",
                btnText = "Launch",
                accentGreen = true
            ) { openTelegram("SolvrikNotesBot") }
        )
    }

    private fun showStudiosTab() {
        highlightTab(studiosTabBtn)
        contentContainer.removeAllViews()

        contentContainer.addView(sectionHeading("ON-DEVICE STUDIOS"))
        contentContainer.addView(
            appCard(
                icon = "🎨",
                title = "Solvrik Pro Studio",
                desc = "4-corner crop, exact KB/MB & PDF Ink Saver",
                tag = "100% LOCAL PRIVACY",
                btnText = "Open",
                accentGreen = false
            ) { openUrl("https://solvrikhq.github.io/studio.html") }
        )
        contentContainer.addView(
            appCard(
                icon = "🎧",
                title = "Solvrik Media Studio",
                desc = "500MB+ audio extract, trim & volume boost",
                tag = "ON-DEVICE ENGINE",
                btnText = "Open",
                accentGreen = false
            ) { openUrl("https://solvrikhq.github.io/media.html") }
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

        contentContainer.addView(sectionHeading("ALL TOOLS & WEB LINKS"))
        contentContainer.addView(linkRow("Solvrik Store Hub", "solvrikhq.github.io") { openUrl("https://solvrikhq.github.io/") })
        contentContainer.addView(linkRow("Chrome Shortcut Page", "solvrikhq.github.io/app.html") { openUrl("https://solvrikhq.github.io/app.html") })
        contentContainer.addView(linkRow("Pro Studio", "Photo & PDF Ink Saver") { openUrl("https://solvrikhq.github.io/studio.html") })
        contentContainer.addView(linkRow("Media Studio", "Audio Extractor & Trimmer") { openUrl("https://solvrikhq.github.io/media.html") })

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
        listOf(homeTabBtn, studiosTabBtn, profileTabBtn).forEach { b ->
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

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
