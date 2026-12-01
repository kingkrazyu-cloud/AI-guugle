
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
    private var shape = "Bulat"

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
        shape = intent?.getStringExtra("shape") ?: "Bulat"

        if (overlayView == null) {
            showOverlay()
        }

        return START_NOT_STICKY
    }

    private fun showOverlay() {
        windowManager =
            getSystemService(WINDOW_SERVICE) as WindowManager

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(8), dp(8), dp(8), dp(8))
        root.background = rounded(
            Color.argb(245, 20, 27, 42), 18
        )
        root.alpha = (opacity.coerceIn(20, 100)) / 100f

        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL
        header.setPadding(dp(6), dp(4), dp(6), dp(4))

        val title = TextView(this)
        title.text = "  FLOATING BROWSER"
        title.textSize = 13f
        title.setTextColor(Color.WHITE)
        title.setPadding(dp(4), dp(8), dp(4), dp(8))

        header.addView(
            title,
            LinearLayout.LayoutParams(0, -2, 1f)
        )

        val minimize = Button(this)
        minimize.text = "—"
        header.addView(minimize)

        val close = Button(this)
        close.text = "✕"
        header.addView(close)

        root.addView(header)

        val addressBar = LinearLayout(this)
        addressBar.orientation = LinearLayout.HORIZONTAL

        val address = EditText(this)
        address.setSingleLine(true)
        address.textSize = 13f
        address.setTextColor(Color.WHITE)
        address.setHintTextColor(Color.LTGRAY)
        address.hint = "Cari Google atau masukkan URL"
        address.setText("https://www.google.com")

        addressBar.addView(
            address,
            LinearLayout.LayoutParams(0, dp(48), 1f)
        )

        val go = Button(this)
        go.text = "GO"
        addressBar.addView(go)

        root.addView(addressBar)

        val controls = LinearLayout(this)
        controls.orientation = LinearLayout.HORIZONTAL

        fun addControl(label: String, action: () -> Unit) {
            val button = Button(this)
            button.text = label
            button.textSize = 11f
            controls.addView(
                button,
                LinearLayout.LayoutParams(0, dp(45), 1f)
            )
            button.setOnClickListener { action() }
        }

        root.addView(controls)

        val browser = WebView(this)
        webView = browser

        browser.settings.javaScriptEnabled = true
        browser.settings.domStorageEnabled = true
        browser.settings.javaScriptCanOpenWindowsAutomatically = false
        browser.webViewClient = WebViewClient()

        browser.loadUrl("https://www.google.com")

        root.addView(
            browser,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        addControl("BACK") {
            if (browser.canGoBack()) browser.goBack()
        }

        addControl("NEXT") {
            if (browser.canGoForward()) browser.goForward()
        }

        addControl("RELOAD") {
            browser.reload()
        }

        go.setOnClickListener {
            var url = address.text.toString().trim()

            if (url.isEmpty()) return@setOnClickListener

            if (!url.startsWith("http://") &&
                !url.startsWith("https://")) {
                url = if (url.contains(".") &&
                    !url.contains(" ")) {
                    "https://$url"
                } else {
                    "https://www.google.com/search?q=" +
                        Uri.encode(url)
                }
            }

            browser.loadUrl(url)
        }

        close.setOnClickListener {
            stopSelf()
        }

        minimize.setOnClickListener {
            Toast.makeText(
                this,
                "Fitur tombol bubble akan dibuat berikutnya.",
                Toast.LENGTH_SHORT
            ).show()
        }

        val params = WindowManager.LayoutParams(
            dp(350),
            dp(500),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv(),
            PixelFormat.TRANSLUCENT
        )

        params.gravity = Gravity.TOP or Gravity.START
        params.x = dp(15)
        params.y = dp(100)

        var initialX = 0
        var initialY = 0
        var touchX = 0f
        var touchY = 0f

        header.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    params.x = initialX +
                        (event.rawX - touchX).toInt()
                    params.y = initialY +
                        (event.rawY - touchY).toInt()

                    windowManager.updateViewLayout(
                        root, params
                    )
                    true
                }

                else -> false
            }
        }

        try {
            windowManager.addView(root, params)
            overlayView = root
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Tidak dapat menampilkan overlay.",
                Toast.LENGTH_LONG
            ).show()
            stopSelf()
        }
    }

    override fun onDestroy() {
        overlayView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {}
        }

        webView?.destroy()
        webView = null
        overlayView = null

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
