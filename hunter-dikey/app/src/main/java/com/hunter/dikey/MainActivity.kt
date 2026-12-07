package com.hunter.dikey

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.Toast
import kotlin.math.roundToInt

/**
 * Game gets a landscape-sized CSS/WebView viewport while the actual Android
 * Activity remains portrait. Touches are mapped through the View transform.
 * Stretch mode fills the entire screen (may distort artwork).
 * Fit mode preserves aspect ratio (letterboxing).
 */
class MainActivity : Activity() {
    private lateinit var browser: WebView
    private lateinit var root: FrameLayout
    private var fill = true

    @Suppress("DEPRECATION")
    private fun fullScreen() {
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun reflow() {
        if (!::root.isInitialized || !::browser.isInitialized) return
        val w = root.width
        val h = root.height
        if (w < 1 || h < 1) return
        // Always report a wide viewport to the game, even though the device stays portrait.
        val virtualW = maxOf(w, h)
        val virtualH = minOf(w, h)
        val lp = FrameLayout.LayoutParams(virtualW, virtualH, Gravity.TOP or Gravity.LEFT)
        browser.layoutParams = lp
        browser.pivotX = 0f
        browser.pivotY = 0f
        val sx = w.toFloat() / virtualW
        val sy = h.toFloat() / virtualH
        val scale = minOf(sx, sy)
        browser.scaleX = if (fill) sx else scale
        browser.scaleY = if (fill) sy else scale
        browser.translationX = if (fill) 0f else (w - virtualW * scale) / 2f
        browser.translationY = if (fill) 0f else (h - virtualH * scale) / 2f
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        fullScreen()
        fill = getSharedPreferences("hunter", MODE_PRIVATE).getBoolean("fill", true)
        root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        browser = WebView(this).apply {
            setBackgroundColor(Color.BLACK)
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                useWideViewPort = true
                loadWithOverviewMode = false
                builtInZoomControls = false
                displayZoomControls = false
                setSupportZoom(false)
                mediaPlaybackRequiresUserGesture = false
                cacheMode = WebSettings.LOAD_DEFAULT
                userAgentString = userAgentString.replace("; wv", "")
            }
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String) {
                    // Some games look at screen.orientation instead of viewport dimensions.
                    // A property override is best-effort; websites can ignore it.
                    val js = """
                        (function() {
                          try {
                            Object.defineProperty(screen, 'orientation', {
                              configurable:true,
                              get:function(){return {type:'landscape-primary',angle:90,
                                lock:function(){return Promise.resolve();},
                                unlock:function(){},
                                addEventListener:function(){},
                                removeEventListener:function(){}};}
                            });
                          } catch(e) {}
                          try { window.dispatchEvent(new Event('resize')); } catch(e) {}
                        })();
                    """.trimIndent()
                    view.evaluateJavascript(js, null)
                }
            }
        }
        // Install before loading game: orientation checks often execute before onPageFinished.
        val landscapeShim = """
            (function () {
              const nativeMatch = window.matchMedia.bind(window);
              const originalWidth = Math.max(screen.width, screen.height);
              const originalHeight = Math.min(screen.width, screen.height);
              const fakeOrientation = {
                type: 'landscape-primary', angle: 90,
                lock: function(){ return Promise.resolve(); },
                unlock: function(){},
                addEventListener: function(){},
                removeEventListener: function(){}
              };
              function override(obj, prop, getter) {
                try { Object.defineProperty(obj, prop, { configurable: true, get: getter }); } catch(e) {}
              }
              override(screen, 'orientation', () => fakeOrientation);
              override(screen, 'width', () => originalWidth);
              override(screen, 'height', () => originalHeight);
              override(window, 'orientation', () => 90);
              const oldMatch = window.matchMedia.bind(window);
              window.matchMedia = function(q) {
                if (/orientation\\s*:\\s*portrait/i.test(q)) {
                  return {matches:false, media:q, addListener:function(){},removeListener:function(){},
                    addEventListener:function(){},removeEventListener:function(){}};
                }
                if (/orientation\\s*:\\s*landscape/i.test(q)) {
                  return {matches:true, media:q, addListener:function(){},removeListener:function(){},
                    addEventListener:function(){},removeEventListener:function(){}};
                }
                return oldMatch(q);
              };
            })();
        """.trimIndent()
        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            WebViewCompat.addDocumentStartJavaScript(browser, landscapeShim, setOf("*"))
        }
        root.addView(browser, FrameLayout.LayoutParams(1, 1))
        setContentView(root)
        root.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> reflow() }
        root.post { reflow() }
        val prefs = getSharedPreferences("hunter", MODE_PRIVATE)
        browser.loadUrl(prefs.getString("url", "https://play.alfa2.org/") ?: "https://play.alfa2.org/")
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        val names = arrayOf("Oyuna dön", "Tam ekran doldur (büyük)", "Oranı koru (küçük)", "Sayfayı yenile", "Oyun adresini değiştir", "Çıkış")
        AlertDialog.Builder(this).setTitle("Hunter Dikey 1.1").setItems(names) { dialog, which ->
            when (which) {
                0 -> dialog.dismiss()
                1, 2 -> {
                    fill = which == 1
                    getSharedPreferences("hunter", MODE_PRIVATE).edit().putBoolean("fill", fill).apply()
                    reflow()
                    browser.reload()
                }
                3 -> browser.reload()
                4 -> {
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
                5 -> finish()
            }
        }.show()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        root.post { reflow() }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) { fullScreen(); root.post { reflow() } }
    }

    override fun onDestroy() {
        root.removeView(browser)
        browser.destroy()
        super.onDestroy()
    }
}
