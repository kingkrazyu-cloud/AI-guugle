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
        textSize = textSize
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

        // Header: title can be dragged; the three action controls stay clickable.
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

        val minimize = makeTextButton("—", "Minimalkan browser", Color.rgb(65, 79, 111), 19f)
        val confirm = makeTextButton("✓", "Konfirmasi posisi", Color.rgb(48, 145, 112), 17f)
        val close = makeTextButton("×", "Tutup browser", Color.rgb(174, 62, 79), 21f)

        val actionSize = dp(38)
        val actionMargin = LinearLayout.LayoutParams(actionSize, actionSize).apply {
            leftMargin = dp(3)
        }
        header.addView(minimize, LinearLayout.LayoutParams(actionSize, actionSize).apply {
            leftMargin = dp(3)
        })
        header.addView(confirm, LinearLayout.LayoutParams(actionSize, actionSize).apply {
            leftMargin = dp(3)
        })
        header.addView(close, LinearLayout.LayoutParams(actionSize, actionSize).apply {
            leftMargin = dp(3)
        })
        root.addView(header)

        // Address/search row.
        val addressRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(5), 0, dp(5))
        }

        val address = EditText(this).apply {
            setSingleLine(true)
            textSize = 13f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            hint = "Cari Google atau masukkan URL"
            setText("https://www.google.com")
            background = controlBackground(Color.rgb(37, 47, 68))
            setPadding(dp(10), 0, dp(10), 0)
        }
        addressRow.addView(address, LinearLayout.LayoutParams(0, dp(44), 1f))

        val go = makeTextButton("GO", "Buka alamat", Color.rgb(83, 112, 207), 13f)
        addressRow.addView(go, LinearLayout.LayoutParams(dp(52), dp(44)).apply {
            leftMargin = dp(5)
        })
        root.addView(addressRow)

        // Browser navigation controls.
        val navigation = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val browser = WebView(this)
        webView = browser
        browser.setBackgroundColor(Color.WHITE)
        browser.settings.javaScriptEnabled = true
        browser.settings.domStorageEnabled = true
        browser.settings.javaScriptCanOpenWindowsAutomatically = false
        browser.webViewClient = WebViewClient()
        browser.loadUrl("https://www.google.com")

        fun addNavigationButton(label: String, action: () -> Unit) {
            val button = makeTextButton(
                label, label, Color.rgb(47, 61, 88), 11f
            )
            navigation.addView(
                button,
                LinearLayout.LayoutParams(0, dp(38), 1f).apply {
                    leftMargin = dp(2)
                    rightMargin = dp(2)
                }
            )
            button.setOnClickListener { action() }
        }

        addNavigationButton("BACK") {
            if (browser.canGoBack()) browser.goBack()
        }
        addNavigationButton("NEXT") {
            if (browser.canGoForward()) browser.goForward()
        }
        addNavigationButton("RELOAD") {
            browser.reload()
        }
        root.addView(navigation)

        root.addView(
            browser,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            ).apply {
                topMargin = dp(5)
            }
        )

        // Resize handle is always visible at the lower-right corner.
        val bottomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
        }
        val resizeHandle = TextView(this).apply {
            text = "↘"
            textSize = 20f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = controlBackground(Color.rgb(83, 112, 207))
            contentDescription = "Tarik untuk mengubah ukuran jendela"
        }
        bottomRow.addView(resizeHandle, LinearLayout.LayoutParams(dp(42), dp(34)))
        root.addView(bottomRow)

        go.setOnClickListener {
            var url = address.text.toString().trim()
            if (url.isEmpty()) return@setOnClickListener

            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                url = if (url.contains(".") && !url.contains(" ")) {
                    "https://$url"
                } else {
                    "https://www.google.com/search?q=${Uri.encode(url)}"
                }
            }
            browser.loadUrl(url)
        }

        minimize.setOnClickListener { minimizeOverlay() }
        close.setOnClickListener { stopSelf() }
        confirm.setOnClickListener {
            Toast.makeText(this, "Posisi jendela disimpan sementara", Toast.LENGTH_SHORT).show()
        }

        val params = WindowManager.LayoutParams(
            dp(overlayWidth),
            dp(overlayHeight),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(8)
            y = dp(80)
            dimAmount = 0f
        }
        overlayParams = params

        // Drag only from the title, so action buttons are not blocked.
        var dragStartX = 0
        var dragStartY = 0
        var dragTouchX = 0f
        var dragTouchY = 0f
        title.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    dragStartX = params.x
                    dragStartY = params.y
                    dragTouchX = event.rawX
                    dragTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    params.x = dragStartX + (event.rawX - dragTouchX).toInt()
                    params.y = dragStartY + (event.rawY - dragTouchY).toInt()
                    try { windowManager.updateViewLayout(root, params) } catch (_: Exception) {}
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> true
                else -> false
            }
        }

        // Drag the lower-right handle to resize the floating window.
        var resizeStartWidth = overlayWidth
        var resizeStartHeight = overlayHeight
        var resizeTouchX = 0f
        var resizeTouchY = 0f
        resizeHandle.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    resizeStartWidth = overlayWidth
                    resizeStartHeight = overlayHeight
                    resizeTouchX = event.rawX
                    resizeTouchY = event.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val screenW = resources.displayMetrics.widthPixels
                    val screenH = resources.displayMetrics.heightPixels
                    val maxW = (screenW - params.x - dp(8)).coerceAtLeast(dp(260))
                    val maxH = (screenH - params.y - dp(40)).coerceAtLeast(dp(300))
                    val density = resources.displayMetrics.density
                    val maxWidthDp = (maxW / density).toInt().coerceAtLeast(260)
                    val maxHeightDp = (maxH / density).toInt().coerceAtLeast(300)
                    overlayWidth = (resizeStartWidth + ((event.rawX - resizeTouchX) / density).toInt())
                        .coerceIn(260, maxWidthDp)
                    overlayHeight = (resizeStartHeight + ((event.rawY - resizeTouchY) / density).toInt())
                        .coerceIn(300, maxHeightDp)
                    params.width = dp(overlayWidth)
                    params.height = dp(overlayHeight)
                    try { windowManager.updateViewLayout(root, params) } catch (_: Exception) {}
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> true
                else -> false
            }
        }

        try {
            windowManager.addView(root, params)
            overlayView = root
            isMinimized = false
        } catch (_: Exception) {
            Toast.makeText(
                this,
                "Overlay gagal ditampilkan. Periksa izin tampil di atas aplikasi lain.",
                Toast.LENGTH_LONG
            ).show()
            stopSelf()
        }
    }

    private fun minimizeOverlay() {
        val root = overlayView ?: return
        val params = overlayParams ?: return

        try {
            windowManager.removeView(root)

            val bubble = TextView(this).apply {
                text = "fi"
                textSize = 19f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    colors = intArrayOf(
                        Color.rgb(20, 38, 112),
                        Color.rgb(105, 35, 190)
                    )
                    orientation = GradientDrawable.Orientation.TL_BR
                    shape = GradientDrawable.OVAL
                    setStroke(dp(1), Color.rgb(160, 170, 255))
                }
                contentDescription = "Ketuk untuk membuka kembali Floating Browser"
            }

            val bubbleLp = WindowManager.LayoutParams(
                dp(58),
                dp(58),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = params.x
                y = params.y
            }

            var downX = 0f
            var downY = 0f
            var startX = 0
            var startY = 0
            var moved = false
            bubble.setOnTouchListener { _, event ->
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        downX = event.rawX
                        downY = event.rawY
                        startX = bubbleLp.x
                        startY = bubbleLp.y
                        moved = false
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.rawX - downX
                        val dy = event.rawY - downY
                        if (kotlin.math.abs(dx) > dp(5) || kotlin.math.abs(dy) > dp(5)) moved = true
                        bubbleLp.x = startX + dx.toInt()
                        bubbleLp.y = startY + dy.toInt()
                        try { windowManager.updateViewLayout(bubble, bubbleLp) } catch (_: Exception) {}
                        true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!moved) restoreOverlay()
                        true
                    }
                    else -> true
                }
            }

            windowManager.addView(bubble, bubbleLp)
            bubbleView = bubble
            bubbleParams = bubbleLp
            isMinimized = true
        } catch (_: Exception) {
            Toast.makeText(this, "Tidak dapat meminimalkan jendela.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun restoreOverlay() {
        val bubble = bubbleView ?: return
        try {
            windowManager.removeView(bubble)
        } catch (_: Exception) {
        }
        bubbleView = null
        bubbleParams = null

        val root = overlayView
        val params = overlayParams
        if (root != null && params != null) {
            try {
                windowManager.addView(root, params)
                isMinimized = false
            } catch (_: Exception) {
                Toast.makeText(this, "Jendela gagal dibuka kembali.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroy() {
        try { overlayView?.let { windowManager.removeView(it) } } catch (_: Exception) {}
        try { bubbleView?.let { windowManager.removeView(it) } } catch (_: Exception) {}

        webView?.stopLoading()
        webView?.destroy()
        webView = null
        overlayView = null
        bubbleView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
