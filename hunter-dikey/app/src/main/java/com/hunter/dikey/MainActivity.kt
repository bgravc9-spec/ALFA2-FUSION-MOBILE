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
        // The game's rotate-phone prompt is a DOM overlay in some versions.
        // Set landscape values before scripts, and remove only that blocking overlay.
        val landscapeShim = """
            (function () {
              if (window.__hunterPortraitPatch) return;
              window.__hunterPortraitPatch = true;
              const longSide = Math.max(screen.width, screen.height);
              const shortSide = Math.min(screen.width, screen.height);
              const orientation = {
                type: 'landscape-primary', angle: 90,
                lock: function(){ return Promise.resolve(); },
                unlock: function(){},
                addEventListener: function(){},
                removeEventListener: function(){}
              };
              const override = (obj, key, getter) => {
                try { Object.defineProperty(obj, key, {configurable:true, get:getter}); } catch(e){}
              };
              override(screen, 'orientation', () => orientation);
              override(screen, 'width', () => longSide);
              override(screen, 'height', () => shortSide);
              override(window, 'orientation', () => 90);
              const realMatch = window.matchMedia.bind(window);
              window.matchMedia = function(query) {
                const portrait = /orientation\\s*:\\s*portrait/i.test(query);
                const landscape = /orientation\\s*:\\s*landscape/i.test(query);
                if (!portrait && !landscape) return realMatch(query);
                const target = realMatch(query);
                return new Proxy(target, {get(obj, key) {
                  if (key === 'matches') return landscape;
                  if (key === 'addListener' || key === 'removeListener' ||
                      key === 'addEventListener' || key === 'removeEventListener')
                    return function(){};
                  const v = obj[key];
                  return typeof v === 'function' ? v.bind(obj) : v;
                }});
              };
              const marker = /(?:lütfen\\s+)?telefonunuzu\\s+yan\\s+çevirin|rotate\\s+(?:your\\s+)?(?:phone|device)|turn\\s+(?:your\\s+)?(?:phone|device)\\s+sideways/i;
              let busy = false;
              function scan(doc) {
                const root = doc.body;
                if (!root) return;
                const walker = doc.createTreeWalker(root, NodeFilter.SHOW_TEXT);
                const nodes = [];
                while (walker.nextNode()) {
                  const node = walker.currentNode;
                  const value = (node.nodeValue || '').trim();
                  if (value && value.length < 180 && marker.test(value)) nodes.push(node);
                }
                nodes.forEach(node => {
                  let child = node.parentElement;
                  if (!child) return;
                  let candidate = child;
                  for (let depth = 0; depth < 7 && candidate && candidate !== root; depth++) {
                    const css = getComputedStyle(candidate);
                    const box = candidate.getBoundingClientRect();
                    const isOverlay = (css.position === 'fixed' || css.position === 'absolute' ||
                        Number(css.zIndex) >= 9) &&
                        box.width >= innerWidth * 0.65 &&
                        box.height >= innerHeight * 0.65;
                    if (isOverlay) { child = candidate; break; }
                    candidate = candidate.parentElement;
                  }
                  if (child !== root && child !== doc.documentElement) {
                    child.style.setProperty('display', 'none', 'important');
                    child.style.setProperty('pointer-events', 'none', 'important');
                  }
                });
                for (const el of root.querySelectorAll('*')) {
                  if (el.shadowRoot) scan({body:el.shadowRoot, createTreeWalker: doc.createTreeWalker.bind(doc),
                    documentElement: doc.documentElement});
                }
              }
              function schedule() {
                if (busy) return;
                busy = true;
                setTimeout(() => { busy = false; try { scan(document); } catch(e){} }, 100);
              }
              new MutationObserver(schedule).observe(document, {subtree:true, childList:true, characterData:true});
              document.addEventListener('DOMContentLoaded', schedule);
              window.addEventListener('load', schedule);
              setInterval(schedule, 1200);
              schedule();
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
        AlertDialog.Builder(this).setTitle("Hunter Dikey 1.3").setItems(names) { dialog, which ->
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
