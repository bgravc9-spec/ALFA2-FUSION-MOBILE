package com.hunter.dikey

import android.annotation.SuppressLint
import android.app.Activity
import android.app.AlertDialog
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.Toast
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature

/**
 * Hunter Dikey 1.4 — the phone stays in portrait, and the game is shown in one of these modes:
 *
 *  MODE_PORTRAIT  : The game gets the real portrait screen (no distortion). The game is told
 *                   "you are in landscape" and the "rotate your phone" screen is hidden.
 *                   If the game supports portrait layout, this is real portrait play.
 *  MODE_FIT       : The game sees a landscape screen and is drawn at the top of the screen
 *                   without distortion (small, but the aspect ratio stays correct).
 *  MODE_ROTATE    : The game sees a landscape screen and the image is rotated 90° to fill
 *                   the screen. The phone stays locked in portrait, but you read the game sideways.
 *  MODE_STRETCH   : Old 1.3 behavior (landscape image stretched to fill portrait; distorted).
 *
 * Android maps touches through the View transform in every mode.
 */
class MainActivity : Activity() {
    companion object {
        const val MODE_PORTRAIT = 0
        const val MODE_FIT = 1
        const val MODE_ROTATE = 2
        const val MODE_STRETCH = 3
        const val DEFAULT_URL = "https://play.alfa2.org/"
    }

    private lateinit var browser: WebView
    private lateinit var root: FrameLayout
    private var mode = MODE_PORTRAIT
    private var zoom = 0.85f

    private val prefs by lazy { getSharedPreferences("hunter", MODE_PRIVATE) }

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

        browser.pivotX = 0f
        browser.pivotY = 0f
        browser.rotation = 0f
        browser.scaleX = 1f
        browser.scaleY = 1f
        browser.translationX = 0f
        browser.translationY = 0f

        if (mode == MODE_PORTRAIT) {
            // Give the game a slightly wider screen and shrink it uniformly (no distortion),
            // so windows like the inventory are not cut off at the edges.
            val z = zoom.coerceIn(0.5f, 1f)
            browser.layoutParams = FrameLayout.LayoutParams(
                (w / z).toInt(), (h / z).toInt(), Gravity.TOP or Gravity.LEFT)
            browser.scaleX = z
            browser.scaleY = z
            return
        }

        // Landscape-sized virtual screen for the game.
        val virtualW = maxOf(w, h)
        val virtualH = minOf(w, h)
        browser.layoutParams = FrameLayout.LayoutParams(virtualW, virtualH, Gravity.TOP or Gravity.LEFT)

        when (mode) {
            MODE_ROTATE -> {
                // 90° rotation around (0,0), then shift right: fills a portrait screen exactly.
                browser.rotation = 90f
                browser.translationX = w.toFloat()
            }
            MODE_FIT -> {
                val scale = minOf(w.toFloat() / virtualW, h.toFloat() / virtualH)
                browser.scaleX = scale
                browser.scaleY = scale
                browser.translationX = (w - virtualW * scale) / 2f
                // Push it toward the top so it is easy to reach with your thumb; the empty area stays at the bottom.
                browser.translationY = ((h - virtualH * scale) * 0.25f)
            }
            else -> { // MODE_STRETCH
                browser.scaleX = w.toFloat() / virtualW
                browser.scaleY = h.toFloat() / virtualH
            }
        }
    }

    private fun shimScript(): String {
        val fakeScreen = if (mode == MODE_PORTRAIT) "false" else "true"
        return """
            (function () {
              if (window.__hunterPortraitPatch) return;
              window.__hunterPortraitPatch = true;
              var FAKE_SCREEN = $fakeScreen;
              var orientation = {
                type: 'landscape-primary', angle: 90, onchange: null,
                lock: function(){ return Promise.resolve(); },
                unlock: function(){},
                addEventListener: function(){},
                removeEventListener: function(){},
                dispatchEvent: function(){ return true; }
              };
              function override(obj, key, getter) {
                try { Object.defineProperty(obj, key, {configurable:true, get:getter}); } catch(e){}
              }
              override(screen, 'orientation', function(){ return orientation; });
              override(window, 'orientation', function(){ return 90; });
              if (FAKE_SCREEN) {
                var longSide = Math.max(screen.width, screen.height);
                var shortSide = Math.min(screen.width, screen.height);
                override(screen, 'width', function(){ return longSide; });
                override(screen, 'height', function(){ return shortSide; });
                override(screen, 'availWidth', function(){ return longSide; });
                override(screen, 'availHeight', function(){ return shortSide; });
              }
              try {
                var realMatch = window.matchMedia.bind(window);
                window.__realMatch = realMatch;
                window.matchMedia = function(query) {
                  var q = String(query);
                  var portrait = /orientation\s*:\s*portrait/i.test(q);
                  var landscape = /orientation\s*:\s*landscape/i.test(q);
                  if (!portrait && !landscape) return realMatch(query);
                  var target = realMatch(query);
                  return new Proxy(target, {get: function(obj, key) {
                    if (key === 'matches') return landscape;
                    if (key === 'addListener' || key === 'removeListener' ||
                        key === 'addEventListener' || key === 'removeEventListener')
                      return function(){};
                    var v = obj[key];
                    return typeof v === 'function' ? v.bind(obj) : v;
                  }});
                };
              } catch(e) {}

              // Hide the "rotate your phone" warning (any wording, Turkish or English).
              var marker = /(yan\s*[çc]evir|[çc]evirin|d[öo]nd[üu]r|yatay\s*(moda|konuma|ekran|tut|kullan)|landscape|rotate|sideways|turn\s+(your\s+)?(phone|device))/i;
              function hideOverlay(el) {
                el.style.setProperty('display', 'none', 'important');
                el.style.setProperty('visibility', 'hidden', 'important');
                el.style.setProperty('pointer-events', 'none', 'important');
                el.setAttribute('data-hunter-hidden', '1');
              }
              function isBig(el) {
                var css = getComputedStyle(el);
                var box = el.getBoundingClientRect();
                var positioned = css.position === 'fixed' || css.position === 'absolute' || Number(css.zIndex) >= 9;
                return positioned && box.width >= innerWidth * 0.6 && box.height >= innerHeight * 0.5;
              }
              function scanRoot(rootNode) {
                if (!rootNode) return;
                var walker = document.createTreeWalker(rootNode, NodeFilter.SHOW_TEXT);
                var hits = [];
                while (walker.nextNode()) {
                  var n = walker.currentNode;
                  var v = (n.nodeValue || '').trim();
                  if (v && v.length < 200 && marker.test(v)) hits.push(n);
                }
                hits.forEach(function(n) {
                  var el = n.parentElement, target = null;
                  for (var d = 0; d < 8 && el && el !== document.body && el !== document.documentElement; d++) {
                    if (isBig(el)) {
                      // Never hide the game itself: the real warning screen has little text and no large canvas/iframe.
                      var text = (el.textContent || '').length;
                      var hasGame = Array.prototype.some.call(el.querySelectorAll('canvas,iframe,video'), function(c) {
                        var b = c.getBoundingClientRect(); return b.width * b.height > innerWidth * innerHeight * 0.3;
                      });
                      if (text < 400 && !hasGame) target = el;
                      break;
                    }
                    el = el.parentElement;
                  }
                  if (target && !target.hasAttribute('data-hunter-hidden')) hideOverlay(target);
                });
                var all = rootNode.querySelectorAll ? rootNode.querySelectorAll('*') : [];
                for (var i = 0; i < all.length; i++) if (all[i].shadowRoot) scanRoot(all[i].shadowRoot);
              }

              // 1) CSS @media (orientation: portrait) rules: the browser applies these by real screen shape,
              //    so JS cannot fake them. Rewrite the rules so the game always gets landscape CSS.
              var PORT = /\(\s*orientation\s*:\s*portrait\s*\)/gi;
              var LAND = /\(\s*orientation\s*:\s*landscape\s*\)/gi;
              function fixMediaText(t) {
                return String(t).replace(PORT, '(max-width: 0px)').replace(LAND, '(min-width: 0px)');
              }
              function fixRules(rules) {
                if (!rules) return;
                for (var i = 0; i < rules.length; i++) {
                  var r = rules[i];
                  try {
                    if (r.media && r.media.mediaText && /orientation/i.test(r.media.mediaText)) {
                      var nt = fixMediaText(r.media.mediaText);
                      if (nt !== r.media.mediaText) r.media.mediaText = nt;
                    }
                    if (r.cssRules) fixRules(r.cssRules);
                  } catch(e) {}
                }
              }
              var fetched = {};
              function fixSheets() {
                var els = document.querySelectorAll('link[rel~="stylesheet"][media], style[media]');
                for (var k = 0; k < els.length; k++) {
                  var m = els[k].getAttribute('media');
                  if (m && /orientation/i.test(m)) els[k].setAttribute('media', fixMediaText(m));
                }
                var sheets = document.styleSheets;
                for (var i = 0; i < sheets.length; i++) {
                  var sh = sheets[i], rules = null;
                  try { rules = sh.cssRules; } catch(e) { rules = null; }
                  if (rules) { fixRules(rules); continue; }
                  // Stylesheet from another site: download it, fix it, and use the fixed copy.
                  var href = sh.href;
                  if (!href || fetched[href]) continue;
                  fetched[href] = true;
                  (function(sheet, url) {
                    fetch(url).then(function(r){ return r.text(); }).then(function(css) {
                      if (!/orientation/i.test(css)) return;
                      var st = document.createElement('style');
                      st.textContent = fixMediaText(css);
                      (document.head || document.documentElement).appendChild(st);
                      try { sheet.disabled = true; } catch(e) {}
                    }).catch(function(){});
                  })(sh, href);
                }
              }

              // 2) The text may come from CSS (::before/::after content) instead of the page text.
              function pseudoText(el) {
                var out = '';
                try {
                  ['::before', '::after'].forEach(function(p) {
                    var c = getComputedStyle(el, p).content;
                    if (c && c !== 'none' && c !== 'normal') out += ' ' + c;
                  });
                } catch(e) {}
                return out;
              }
              function scanPseudo() {
                var all = document.body ? document.body.querySelectorAll('*') : [];
                for (var i = 0; i < all.length; i++) {
                  var el = all[i];
                  if (el.hasAttribute('data-hunter-hidden')) continue;
                  var pt = pseudoText(el);
                  if (!pt || !marker.test(pt)) continue;
                  var cur = el, target = null;
                  for (var d = 0; d < 8 && cur && cur !== document.body && cur !== document.documentElement; d++) {
                    if (isBig(cur)) { target = cur; break; }
                    cur = cur.parentElement;
                  }
                  hideOverlay(target || el);
                }
              }

              // Diagnostic report for the menu: what is in the middle of the screen?
              window.__hunterReport = function() {
                var lines = ['inner ' + innerWidth + 'x' + innerHeight,
                  'portraitCSS ' + (function(){ try { return window.__realMatch('(orientation: portrait)').matches; } catch(e) { return '?'; } })(),
                  'iframes ' + document.querySelectorAll('iframe').length,
                  'canvas ' + document.querySelectorAll('canvas').length];
                var pts = [[0.5, 0.58], [0.5, 0.45], [0.5, 0.7]];
                pts.forEach(function(p) {
                  var list = document.elementsFromPoint(innerWidth * p[0], innerHeight * p[1]).slice(0, 5);
                  lines.push('--- ' + p.join(','));
                  list.forEach(function(el) {
                    var cs = getComputedStyle(el), b = el.getBoundingClientRect();
                    lines.push(el.tagName + (el.id ? '#' + el.id : '') +
                      (typeof el.className === 'string' && el.className ? '.' + el.className.trim().split(/\s+/).slice(0,3).join('.') : '') +
                      ' ' + cs.position + ' z' + cs.zIndex + ' ' + Math.round(b.width) + 'x' + Math.round(b.height) +
                      ' "' + ((el.innerText || '').trim().slice(0, 40)) + '"' + pseudoText(el).slice(0, 40));
                  });
                });
                return lines.join('\n');
              };
              var busy = false;
              function schedule() {
                if (busy) return;
                busy = true;
                setTimeout(function(){ busy = false; try { fixSheets(); } catch(e){} try { scanRoot(document.body); } catch(e){} try { scanPseudo(); } catch(e){} }, 120);
              }
              try {
                new MutationObserver(schedule).observe(document, {subtree:true, childList:true, characterData:true, attributes:true, attributeFilter:['style','class']});
              } catch(e) {}
              document.addEventListener('DOMContentLoaded', schedule);
              window.addEventListener('load', function(){ schedule(); try { window.dispatchEvent(new Event('resize')); } catch(e){} });
              setInterval(schedule, 1000);
              schedule();
            })();
        """.trimIndent()
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        fullScreen()
        mode = prefs.getInt("mode", MODE_PORTRAIT)
        zoom = prefs.getFloat("zoom", 0.85f)
        root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        val shim = shimScript()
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
                    // If this WebView cannot run scripts at document start, inject them when the page finishes loading.
                    view.evaluateJavascript(shim, null)
                    view.evaluateJavascript("try{window.dispatchEvent(new Event('resize'))}catch(e){}", null)
                }
            }
        }
        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            WebViewCompat.addDocumentStartJavaScript(browser, shim, setOf("*"))
        }
        root.addView(browser, FrameLayout.LayoutParams(1, 1))
        setContentView(root)
        root.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> reflow() }
        root.post { reflow() }

        if (!prefs.getBoolean("mode_chosen_v14", false)) {
            root.post { chooseMode(firstRun = true) }
        }
        browser.loadUrl(prefs.getString("url", DEFAULT_URL) ?: DEFAULT_URL)
    }

    private fun chooseMode(firstRun: Boolean = false) {
        val names = arrayOf(
            "Gerçek dikey (oyun dikey ekrana yerleşir)",
            "Yatay oyun üstte, oran korunur (küçük)",
            "Döndürülmüş tam ekran (büyük, yan okunur)",
            "Esnetilmiş (eski 1.3, görüntü bozuk)"
        )
        AlertDialog.Builder(this)
            .setTitle("Görüntü modu")
            .setSingleChoiceItems(names, mode) { dialog, which ->
                dialog.dismiss()
                prefs.edit().putInt("mode", which).putBoolean("mode_chosen_v14", true).apply()
                if (which != mode) recreate()
            }
            .setOnCancelListener { if (firstRun) prefs.edit().putBoolean("mode_chosen_v14", true).apply() }
            .show()
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        val names = arrayOf("Oyuna dön", "Görüntü modunu değiştir", "Ekran ölçeği (sığmıyorsa küçült)", "Sayfayı yenile", "Oyun adresini değiştir", "Tanı bilgisi (ekran görüntüsü at)", "Çıkış")
        AlertDialog.Builder(this).setTitle("Hunter Dikey 1.6").setItems(names) { dialog, which ->
            when (which) {
                0 -> dialog.dismiss()
                1 -> chooseMode()
                2 -> chooseZoom()
                3 -> browser.reload()
                4 -> {
                    val input = EditText(this)
                    input.setText(browser.url ?: DEFAULT_URL)
                    AlertDialog.Builder(this).setTitle("Oyun adresi").setView(input)
                        .setPositiveButton("Aç") { _, _ ->
                            val url = input.text.toString().trim()
                            if (url.startsWith("https://")) {
                                prefs.edit().putString("url", url).apply()
                                browser.loadUrl(url)
                            } else Toast.makeText(this, "HTTPS adresi gir", Toast.LENGTH_LONG).show()
                        }.setNegativeButton("İptal", null).show()
                }
                5 -> showReport()
                6 -> finish()
            }
        }.show()
    }

    private fun chooseZoom() {
        val values = floatArrayOf(1f, 0.9f, 0.85f, 0.8f, 0.75f, 0.7f)
        val names = arrayOf("%100 (en büyük)", "%90", "%85", "%80", "%75", "%70 (en küçük)")
        var current = values.indexOfFirst { kotlin.math.abs(it - zoom) < 0.01f }
        if (current < 0) current = 2
        AlertDialog.Builder(this)
            .setTitle("Ekran ölçeği (Gerçek dikey mod)")
            .setSingleChoiceItems(names, current) { dialog, which ->
                dialog.dismiss()
                zoom = values[which]
                prefs.edit().putFloat("zoom", zoom).apply()
                reflow()
                browser.postDelayed({
                    browser.evaluateJavascript("try{window.dispatchEvent(new Event('resize'))}catch(e){}", null)
                }, 300)
            }
            .show()
    }

    private fun showReport() {
        browser.evaluateJavascript("(function(){try{return window.__hunterReport()}catch(e){return 'hata: '+e}})()") { raw ->
            val text = try { org.json.JSONTokener(raw).nextValue().toString() } catch (e: Exception) { raw ?: "" }
            AlertDialog.Builder(this).setTitle("Tanı bilgisi").setMessage(text)
                .setPositiveButton("Tamam", null).show()
        }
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
