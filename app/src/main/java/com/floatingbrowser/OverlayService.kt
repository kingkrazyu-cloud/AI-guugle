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
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var overlayView: View? = null
    private var webView: WebView? = null

    private var opacity = 90

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radius: Int) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
        }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        opacity = intent?.getIntExtra("opacity", 90) ?: 90

        if (overlayView == null) {
            showOverlay()
        }

        return START_NOT_STICKY
    }

    private fun showOverlay() {
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(7), dp(7), dp(7), dp(7))
            // Opacity is applied only to the panel background, not to the
            // whole view. This keeps the webpage and the screen behind it clear.
            background = rounded(
                Color.argb(
                    (opacity.coerceIn(20, 100) * 255) / 100,
                    20, 27, 42
                ),
                18
            )
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(5), dp(3), dp(3), dp(3))
        }

        val title = TextView(this).apply {
            text = "☷  FLOATING BROWSER"
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(dp(8), dp(11), dp(8), dp(11))
            contentDescription = "Tekan dan geser untuk memindahkan overlay"
        }

        header.addView(
            title,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        val confirm = Button(this).apply {
            text = "✓"
            textSize = 18f
            isAllCaps = false
            contentDescription = "Konfirmasi posisi overlay"
        }
        header.addView(confirm)

        val close = Button(this).apply {
            text = "X"
            textSize = 16f
            isAllCaps = false
            contentDescription = "Tutup overlay"
        }
        header.addView(close)

        root.addView(header)

        val addressBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val address = EditText(this).apply {
            setSingleLine(true)
            textSize = 13f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            hint = "Cari Google atau masukkan URL"
            setText("https://www.google.com")
        }

        addressBar.addView(
            address,
            LinearLayout.LayoutParams(0, dp(48), 1f)
        )

        val go = Button(this).apply {
            text = "GO"
            isAllCaps = false
        }
        addressBar.addView(go)
        root.addView(addressBar)

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val browser = WebView(this)
        webView = browser
        browser.setBackgroundColor(Color.WHITE)
        browser.settings.javaScriptEnabled = true
        browser.settings.domStorageEnabled = true
        browser.settings.javaScriptCanOpenWindowsAutomatically = false
        browser.webViewClient = WebViewClient()
        browser.loadUrl("https://www.google.com")

        fun addControl(label: String, action: () -> Unit) {
            val button = Button(this).apply {
                text = label
                textSize = 11f
                isAllCaps = false
            }
            controls.addView(
                button,
                LinearLayout.LayoutParams(0, dp(43), 1f)
            )
            button.setOnClickListener { action() }
        }

        addControl("BACK") {
            if (browser.canGoBack()) browser.goBack()
        }
        addControl("NEXT") {
            if (browser.canGoForward()) browser.goForward()
        }
        addControl("RELOAD") {
            browser.reload()
        }

        root.addView(controls)
        root.addView(
            browser,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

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

        close.setOnClickListener {
            stopSelf()
        }

        confirm.setOnClickListener {
            Toast.makeText(
                this,
                "Posisi overlay dikonfirmasi",
                Toast.LENGTH_SHORT
            ).show()
        }

        val screenWidth = resources.displayMetrics.widthPixels
        val overlayWidth = minOf(dp(350), screenWidth - dp(16))

        val params = WindowManager.LayoutParams(
            overlayWidth,
            dp(500),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            // Do not use FLAG_NOT_FOCUSABLE.inv(): that sets many unrelated
            // window flags and can cause unpredictable overlay behaviour.
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(8)
            y = dp(80)
            dimAmount = 0f
        }

        var startX = 0
        var startY = 0
        var touchX = 0f
        var touchY = 0f

        // Drag using the title/handle area. The ✓ and X buttons remain clickable.
        title.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    startX = params.x
                    startY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    params.x = startX + (event.rawX - touchX).toInt()
                    params.y = startY + (event.rawY - touchY).toInt()

                    try {
                        windowManager.updateViewLayout(root, params)
                    } catch (_: Exception) {
                    }
                    true
                }

                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL -> true

                else -> false
            }
        }

        try {
            windowManager.addView(root, params)
            overlayView = root
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Tidak dapat menampilkan overlay. Periksa izin tampil di atas aplikasi lain.",
                Toast.LENGTH_LONG
            ).show()
            stopSelf()
        }
    }

    override fun onDestroy() {
        overlayView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }

        webView?.stopLoading()
        webView?.destroy()
        webView = null
        overlayView = null

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
