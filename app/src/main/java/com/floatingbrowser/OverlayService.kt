package com.floatingbrowser

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var overlayView: View? = null
    private var bubbleView: View? = null
    private var webView: WebView? = null
    private var overlayParams: WindowManager.LayoutParams? = null
    private var bubbleParams: WindowManager.LayoutParams? = null

    private var opacity = 90
    private var buttonShape = "Bulat"
    private var overlayWidth = 350
    private var overlayHeight = 520
    private var isMinimized = false

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun panelBackground(radius: Int): GradientDrawable =
        GradientDrawable().apply {
            setColor(
                Color.argb(
                    (opacity.coerceIn(20, 100) * 255) / 100,
                    19, 27, 45
                )
            )
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), Color.rgb(70, 88, 130))
        }

    private fun controlBackground(color: Int): GradientDrawable {
        val radius = when (buttonShape) {
            "Kotak" -> 5
            "Sudut membulat" -> 12
            else -> 24
        }
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }
    }

    private fun makeTextButton(
        label: String,
        description: String,
        backgroundColor: Int,
        textSize: Float = 17f
    ): TextView = TextView(this).apply {
        text = label
        contentDescription = description
        gravity = Gravity.CENTER
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, textSize)
        setTextColor(Color.WHITE)
        isClickable = true
        isFocusable = true
        background = controlBackground(backgroundColor)
        setPadding(dp(10), dp(5), dp(10), dp(5))
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        opacity = intent?.getIntExtra("opacity", 90) ?: 90
        buttonShape = intent?.getStringExtra("shape") ?: "Bulat"

        if (overlayView == null && bubbleView == null) {
            showOverlay()
        }
        return START_NOT_STICKY
    }

    private fun showOverlay() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val metrics = resources.displayMetrics
        val maxWidth = (metrics.widthPixels / metrics.density).toInt() - 16
        val maxHeight = (metrics.heightPixels / metrics.density).toInt() - 100
        overlayWidth = minOf(350, maxWidth).coerceAtLeast(260)
        overlayHeight = minOf(520, maxHeight).coerceAtLeast(300)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(8), dp(8), dp(5))
            background = panelBackground(18)
        }

        // Header: title can be dragged; action controls stay clickable.
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val title = TextView(this).apply {
            text = "fi  FLOATING BROWSER"
            textSize = 13f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), dp(10), dp(5), dp(10))
            contentDescription = "Geser bagian ini untuk memindahkan jendela"
        }
        header.addView(title, LinearLayout.LayoutParams(0, dp(44), 1f))

        val minimize = makeTextButton(
            "—", "Minimalkan browser", Color.rgb(65, 79, 111), 19f
        )
        val confirm = makeTextButton(
            "✓", "Konfirmasi posisi", Color.rgb(48, 145, 112), 17f
        )
        val close = makeTextButton(
            "×", "Tutup browser", Color.rgb(174, 62, 79), 21f
        )

        val actionSize = dp(38)
        header.addView(
            minimize,
            LinearLayout.LayoutParams(actionSize, actionSize).apply {
                leftMargin = dp(3)
            }
        )
        header.addView(
            confirm,
            LinearLayout.LayoutParams(actionSize, actionSize).apply {
                leftMargin = dp(3)
            }
        )
        header.addView(
            close,
            LinearLayout.LayoutParams(actionSize, actionSize).apply {
                leftMargin = dp(3)
            }
        )
        root.addView(header)

        // Address/search row.
        val addressRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(5), 0, dp(5))
