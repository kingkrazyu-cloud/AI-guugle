package com.floatingbrowser

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.*
import android.graphics.drawable.GradientDrawable

class MainActivity : Activity() {

    private var opacity = 90
    private var buttonShape = "Bulat"

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun background(color: Int, radius: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun addText(
        parent: LinearLayout,
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ) {
        val text = TextView(this)
        text.text = value
        text.textSize = size
        text.setTextColor(color)
        if (bold) text.setTypeface(null, Typeface.BOLD)
        text.setPadding(0, dp(8), 0, dp(8))
        parent.addView(text)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this)
        scroll.setBackgroundColor(Color.rgb(13, 17, 28))

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(dp(22), dp(30), dp(22), dp(25))

        scroll.addView(layout)
        setContentView(scroll)

        addText(layout, "FLOATING BROWSER", 25f,
            Color.WHITE, true)

        addText(layout, "Your browser. Always on top.",
            14f, Color.LTGRAY)

        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(dp(18), dp(15), dp(18), dp(15))
        card.background = background(
            Color.rgb(28, 36, 53), 18
        )

        layout.addView(card)

        addText(card, "Browser Control", 19f,
            Color.WHITE, true)

        addText(card, "Buka browser melayang di atas aplikasi lain.",
            13f, Color.LTGRAY)

        val openButton = Button(this)
        openButton.text = "BUKA FLOATING BROWSER"
        card.addView(openButton)

        openButton.setOnClickListener {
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

        val settingsCard = LinearLayout(this)
        settingsCard.orientation = LinearLayout.VERTICAL
        settingsCard.setPadding(dp(18), dp(15), dp(18), dp(15))
        settingsCard.background = background(
            Color.rgb(28, 36, 53), 18
        )

        val params = LinearLayout.LayoutParams(
            -1, -2
        )
        params.topMargin = dp(18)
        layout.addView(settingsCard, params)

        addText(settingsCard, "Appearance Settings",
            19f, Color.WHITE, true)

        addText(settingsCard, "Bentuk tombol melayang",
            14f, Color.LTGRAY)

        val shapes = RadioGroup(this)
        shapes.orientation = RadioGroup.VERTICAL

        listOf("Bulat", "Kotak", "Sudut membulat").forEach {
            val radio = RadioButton(this)
            radio.text = it
            radio.setTextColor(Color.WHITE)
            shapes.addView(radio)
        }

        shapes.check(shapes.getChildAt(0).id)
        settingsCard.addView(shapes)

        shapes.setOnCheckedChangeListener { group, id ->
            val selected = group.findViewById<RadioButton>(id)
            buttonShape = selected.text.toString()
        }

        addText(settingsCard, "Transparansi tombol",
            14f, Color.LTGRAY)

        val transparency = SeekBar(this)
        transparency.max = 100
        transparency.progress = opacity
        settingsCard.addView(transparency)

        transparency.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(
                    seekBar: SeekBar?,
                    progress: Int,
                    fromUser: Boolean
                ) {
                    opacity = progress
                }

                override fun onStartTrackingTouch(
                    seekBar: SeekBar?
                ) {}

                override fun onStopTrackingTouch(
                    seekBar: SeekBar?
                ) {}
            }
        )

        addText(settingsCard, "Quick Actions",
            19f, Color.WHITE, true)

        val googleButton = Button(this)
        googleButton.text = "BUKA GOOGLE"
        settingsCard.addView(googleButton)

        googleButton.setOnClickListener {
            startFloatingBrowser()
        }

        val screenshotButton = Button(this)
        screenshotButton.text = "SCREENSHOT LAYAR"
        settingsCard.addView(screenshotButton)

        screenshotButton.setOnClickListener {
            Toast.makeText(
                this,
                "Fitur screenshot akan diaktifkan pada langkah berikutnya.",
                Toast.LENGTH_SHORT
            ).show()
        }

        addText(layout, "FLOATING BROWSER • VERSION 1.0",
            11f, Color.GRAY)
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

        val intent = Intent(this, OverlayService::class.java)
        intent.putExtra("opacity", opacity)
        intent.putExtra("shape", buttonShape)
        startService(intent)

        Toast.makeText(
            this,
            "Floating Browser dimulai",
            Toast.LENGTH_SHORT
        ).show()
    }

    override fun onResume() {
        super.onResume()
    }
}
