package dev.archaeopteryx.muteweb

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.webkit.*
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import java.io.ByteArrayInputStream

class MainActivity : AppCompatActivity() {
    private lateinit var web: WebView
    private lateinit var urlBox: EditText
    private var blockVideo = false

    companion object {
        const val JS = """
(function(){
if(window.__mw)return;window.__mw=1;
var m=function(e){try{e.muted=true;e.volume=0;e.defaultMuted=true}catch(x){}};
var P=HTMLMediaElement.prototype,op=P.play;
P.play=function(){m(this);return op.apply(this,arguments)};
document.addEventListener('loadstart',function(e){m(e.target)},true);
document.addEventListener('play',function(e){m(e.target)},true);
document.addEventListener('volumechange',function(e){var t=e.target;if(!t.muted||t.volume>0)m(t)},true);
setInterval(function(){document.querySelectorAll('video,audio').forEach(m)},500);
['AudioContext','webkitAudioContext'].forEach(function(n){var C=window[n];if(!C)return;
 var W=function(a){var c=new C(a);c.suspend();c.resume=function(){return Promise.resolve()};return c};
 W.prototype=C.prototype;window[n]=W;});
try{window.speechSynthesis.speak=function(){}}catch(x){}
})();
"""
        val AUDIO = listOf(".mp3", ".m4a", ".aac", ".ogg", ".oga", ".opus", ".wav", ".flac")
        val VIDEO = listOf(".mp4", ".webm", ".m3u8", ".mpd", ".mkv", ".ts", ".m4s")
    }

    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(dp(4), dp(4), dp(4), dp(4)) }
        urlBox = EditText(this).apply {
            hint = "Search or enter address"; isSingleLine = true
            imeOptions = EditorInfo.IME_ACTION_GO
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnEditorActionListener { _, a, e ->
                if (a == EditorInfo.IME_ACTION_GO || e?.keyCode == KeyEvent.KEYCODE_ENTER) { go(text.toString()); true } else false
            }
        }
        val vid = Button(this).apply {
            text = "Vid: muted"
            setOnClickListener {
                blockVideo = !blockVideo
                text = if (blockVideo) "Vid: blocked" else "Vid: muted"
                web.reload()
            }
        }
        val files = Button(this).apply {
            text = "Files"
            setOnClickListener { startActivity(Intent(this@MainActivity, FilesActivity::class.java)) }
        }
        bar.addView(urlBox); bar.addView(vid); bar.addView(files)
        val progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { max = 100 }
        web = WebView(this)
        root.addView(bar); root.addView(progress, LinearLayout.LayoutParams(-1, dp(3)))
        root.addView(web, LinearLayout.LayoutParams(-1, -1))
        setContentView(root)

        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = true
        }
        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            WebViewCompat.addDocumentStartJavaScript(web, JS, setOf("*"))
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(v: WebView, p: Int) { progress.progress = p }
        }
        web.webViewClient = object : WebViewClient() {
            override fun onPageStarted(v: WebView, url: String, f: Bitmap?) {
                urlBox.setText(url); v.evaluateJavascript(JS, null)
            }
            override fun onPageFinished(v: WebView, url: String) { v.evaluateJavascript(JS, null) }
            override fun shouldInterceptRequest(v: WebView, r: WebResourceRequest): WebResourceResponse? {
                val p = r.url.path?.lowercase() ?: ""
                if (AUDIO.any { p.endsWith(it) } || (blockVideo && VIDEO.any { p.endsWith(it) })) {
                    return WebResourceResponse("text/plain", "utf-8", 403, "Blocked", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                }
                return null
            }
        }
        go("duckduckgo.com")
    }

    private fun go(s: String) {
        val t = s.trim()
        val url = when {
            t.startsWith("http://") || t.startsWith("https://") -> t
            t.contains(".") && !t.contains(" ") -> "https://$t"
            else -> "https://duckduckgo.com/?q=" + Uri.encode(t)
        }
        web.loadUrl(url)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { if (web.canGoBack()) web.goBack() else super.onBackPressed() }
}
