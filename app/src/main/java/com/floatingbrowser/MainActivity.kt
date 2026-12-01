package com.floatingbrowser

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.provider.Settings
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {

    private var opacity = 90
    private var buttonShape = "Bulat"

    private val bg = Color.rgb(11, 16, 29)
    private val panel = Color.rgb(22, 30, 48)
    private val panelSoft = Color.rgb(29, 39, 60)
    private val white = Color.rgb(244, 247, 255)
    private val muted = Color.rgb(155, 168, 190)
    private val accent = Color.rgb(103, 142, 255)
    private val green = Color.rgb(75, 205, 151)

    private fun dp(v: Int): Int =
        (v * resources.displayMetrics.density).toInt()

    private fun shape(color: Int, radius: Int, stroke: Int = 0): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (stroke != 0) setStroke(dp(1), stroke)
        }

    private fun text(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ): TextView = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
        includeFontPadding = true
    }

    private fun sectionCard(): LinearLayout =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(17), dp(18), dp(17))
            background = shape(panel, 20, Color.rgb(43, 55, 78))
        }

    private fun addGap(parent: LinearLayout, height: Int = 14) {
        parent.addView(View(this), LinearLayout.LayoutParams(1, dp(height)))
    }

    private fun actionButton(
        label: String,
        color: Int,
        textColor: Int = Color.WHITE
    ): Button = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 14f
        setTextColor(textColor)
        background = shape(color, 14)
        stateListAnimator = null
        minHeight = dp(50)
        setPadding(dp(12), 0, dp(12), 0)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        window.decorView.systemUiVisibility = 0

        val scroll = ScrollView(this).apply {
            setFillViewport(true)
            setBackgroundColor(bg)
            isVerticalScrollBarEnabled = false
        }

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(28))
        }
        scroll.addView(page)
        setContentView(scroll)

        // Brand header
        val brandRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brandIcon = TextView(this).apply {
            text = "F"
            textSize = 23f
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = shape(accent, 15)
        }
        brandRow.addView(brandIcon, LinearLayout.LayoutParams(dp(48), dp(48)))
        val brandText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }
        brandText.addView(text("FLOATING BROWSER", 17f, white, true))
        brandText.addView(text("BROWSER • MULTITASKING", 10f, muted, true))
        brandRow.addView(brandText)
        page.addView(brandRow)

        addGap(page, 25)
        page.addView(text("Your web, always in reach.", 25f, white, true))
        addGap(page, 6)
        page.addView(text(
            "Buka browser kecil di atas aplikasi lain tanpa meninggalkan layar yang sedang kamu gunakan.",
            14f, muted
        ))

        addGap(page, 22)

        // Main launch card
        val launchCard = sectionCard()
        page.addView(launchCard)
        launchCard.addView(text("QUICK START", 11f, accent, true))
        addGap(launchCard, 8)
        launchCard.addView(text("Mulai browsing", 20f, white, true))
        addGap(launchCard, 5)
        launchCard.addView(text(
            "Akses Google dan situs favorit melalui jendela melayang.",
            13f, muted
        ))
        addGap(launchCard, 16)

        val openButton = actionButton("Buka Floating Browser  ↗", accent)
        launchCard.addView(openButton)
        openButton.setOnClickListener { requestAndStartOverlay() }

        addGap(page, 16)

        // Appearance settings
        val settings = sectionCard()
        page.addView(settings)
        settings.addView(text("TAMPILAN", 11f, accent, true))
        addGap(settings, 8)
        settings.addView(text("Atur kontrol sesuai selera", 18f, white, true))
        addGap(settings, 16)

        settings.addView(text("Bentuk tombol", 14f, white, true))
        addGap(settings, 6)

        val shapeGroup = RadioGroup(this).apply {
            orientation = RadioGroup.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        listOf("Bulat", "Kotak", "Sudut membulat").forEachIndexed { index, label ->
            val rb = RadioButton(this).apply {
                id = View.generateViewId()
                text = label
                textSize = 12f
                setTextColor(white)
                buttonTintList = android.content.res.ColorStateList.valueOf(accent)
                setPadding(dp(2), dp(5), dp(8), dp(5))
            }
            shapeGroup.addView(rb)
            if (index == 0) rb.isChecked = true
        }
        settings.addView(shapeGroup)
        shapeGroup.setOnCheckedChangeListener { group, checkedId ->
            val selected = group.findViewById<RadioButton>(checkedId)
            if (selected != null) buttonShape = selected.text.toString()
        }

        addGap(settings, 17)
        val opacityRow = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
        }
        opacityRow.addView(text("Transparansi panel", 14f, white, true),
            LinearLayout.LayoutParams(0, -2, 1f))
        val opacityValue = text("$opacity%", 13f, accent, true)
        opacityRow.addView(opacityValue)
        settings.addView(opacityRow)

        val transparency = SeekBar(this).apply {
            max = 100
            progress = opacity
            progressTintList = android.content.res.ColorStateList.valueOf(accent)
            thumbTintList = android.content.res.ColorStateList.valueOf(Color.WHITE)
        }
        settings.addView(transparency)
        transparency.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                opacity = progress.coerceIn(20, 100)
                opacityValue.text = "$opacity%"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        addGap(settings, 5)
        settings.addView(text(
            "Pengaturan ini mengubah transparansi panel overlay, bukan layar di belakangnya.",
            12f, muted
        ))

        addGap(page, 16)

        // Shortcuts
        val shortcuts = sectionCard()
        page.addView(shortcuts)
        shortcuts.addView(text("AKSES CEPAT", 11f, accent, true))
        addGap(shortcuts, 8)
        shortcuts.addView(text("Langsung ke Google", 18f, white, true))
        addGap(shortcuts, 5)
        shortcuts.addView(text("Buka browser melayang dengan halaman Google.", 13f, muted))
        addGap(shortcuts, 14)
        val googleButton = actionButton("Buka Google", panelSoft, white)
        shortcuts.addView(googleButton)
        googleButton.setOnClickListener { requestAndStartOverlay() }

        addGap(shortcuts, 10)
        val screenshotButton = actionButton("Screenshot layar", Color.rgb(37, 52, 75), white)
        shortcuts.addView(screenshotButton)
        screenshotButton.setOnClickListener {
            Toast.makeText(
                this,
                "Fitur screenshot belum diaktifkan. Perlu izin tangkapan layar Android.",
                Toast.LENGTH_LONG
            ).show()
        }

        addGap(page, 20)
        val footer = text("FLOATING BROWSER  •  VERSION 1.1", 10f, muted, true)
        footer.gravity = Gravity.CENTER
        page.addView(footer)
    }

    private fun requestAndStartOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivity(intent)
        } else {
            startFloatingBrowser()
        }
    }

    private fun startFloatingBrowser() {
        if (!Settings.canDrawOverlays(this)) {
            Toast.makeText(
                this,
                "Izinkan tampil di atas aplikasi lain terlebih dahulu.",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        val intent = Intent(this, OverlayService::class.java).apply {
            putExtra("opacity", opacity)
            putExtra("shape", buttonShape)
        }
        startService(intent)
        Toast.makeText(this, "Floating Browser dimulai", Toast.LENGTH_SHORT).show()
    }
}
