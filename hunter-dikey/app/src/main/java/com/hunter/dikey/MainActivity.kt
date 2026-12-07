package com.hunter.dikey

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.widget.EditText
import android.widget.Toast

/** Manual play only. No bot, click automation, OCR or background controls. */
class MainActivity : Activity() {
    private lateinit var browser: WebView

    @Suppress("DEPRECATION")
    private fun fullScreen() {
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        fullScreen()
        browser = WebView(this)
        browser.setBackgroundColor(android.graphics.Color.BLACK)
        browser.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = false
            builtInZoomControls = true
            displayZoomControls = false
            setSupportZoom(true)
            mediaPlaybackRequiresUserGesture = false
            cacheMode = WebSettings.LOAD_DEFAULT
            userAgentString = userAgentString.replace("; wv", "")
        }
        browser.webChromeClient = WebChromeClient()
        browser.webViewClient = WebViewClient()
        setContentView(browser)
        val prefs = getSharedPreferences("hunter", MODE_PRIVATE)
        val url = prefs.getString("url", "https://play.alfa2.org/") ?: "https://play.alfa2.org/"
        browser.loadUrl(url)
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        val items = arrayOf("Oyuna dön", "Sayfayı yenile", "Oyun adresini değiştir", "Çıkış")
        AlertDialog.Builder(this).setTitle("Hunter Dikey").setItems(items) { dialog, which ->
            when(which) {
                0 -> dialog.dismiss()
                1 -> browser.reload()
                2 -> {
                    val input = EditText(this)
                    input.setText(browser.url ?: "https://play.alfa2.org/")
                    AlertDialog.Builder(this).setTitle("Oyun adresi").setView(input)
                        .setPositiveButton("Aç") { _, _ ->
                            val url = input.text.toString().trim()
                            if (url.startsWith("https://")) {
                                getSharedPreferences("hunter", MODE_PRIVATE).edit().putString("url", url).apply()
                                browser.loadUrl(url)
                            } else Toast.makeText(this, "HTTPS adresi gir", Toast.LENGTH_LONG).show()
                        }.setNegativeButton("İptal", null).show()
                }
                3 -> finish()
            }
        }.show()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) fullScreen()
    }

    override fun onDestroy() {
        browser.destroy()
        super.onDestroy()
    }
}
