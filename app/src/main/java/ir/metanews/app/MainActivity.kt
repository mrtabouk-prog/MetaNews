package ir.metanews.app

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.View
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    private lateinit var web: WebView
    private val network = Executors.newFixedThreadPool(3)
    private val prefs by lazy { getSharedPreferences("metanews_secure", MODE_PRIVATE) }
    private val alias = "metanews_apieco_key_v1"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        web.setBackgroundColor(Color.rgb(244, 245, 247))
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.loadsImagesAutomatically = true
        web.settings.javaScriptCanOpenWindowsAutomatically = false
        web.addJavascriptInterface(Bridge(), "Android")
        web.webChromeClient = WebChromeClient()
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean {
                openExternal(url)
                return true
            }
        }
        setContentView(web)
        web.loadUrl("file:///android_asset/index.html")
    }

    private fun openExternal(value: String) {
        if (!value.startsWith("https://")) return
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(value))) } catch (_: Exception) {}
    }

    private fun secretKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore")
        ks.load(null)
        val old = ks.getKey(alias, null) as? SecretKey
        if (old != null) return old
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return gen.generateKey()
    }

    private fun saveSecret(value: String): Boolean = try {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val encrypted = cipher.doFinal(value.trim().toByteArray(Charsets.UTF_8))
        prefs.edit()
            .putString("iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString("data", Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .apply()
        true
    } catch (_: Exception) { false }

    private fun readSecret(): String? = try {
        val iv = Base64.decode(prefs.getString("iv", null), Base64.NO_WRAP)
        val data = Base64.decode(prefs.getString("data", null), Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), javax.crypto.spec.GCMParameterSpec(128, iv))
        String(cipher.doFinal(data), Charsets.UTF_8)
    } catch (_: Exception) { null }

    inner class Bridge {
        @JavascriptInterface fun hasApiKey(): Boolean =
            !prefs.getString("data", null).isNullOrBlank() && readSecret() != null

        @JavascriptInterface fun saveApiKey(value: String): Boolean {
            if (value.isBlank() || value.length > 512) return false
            return saveSecret(value)
        }

        @JavascriptInterface fun fetch(id: Int, endpoint: String) {
            network.execute {
                var status = 0
                var body = ""
                var connection: HttpURLConnection? = null
                try {
                    val allowed = endpoint.startsWith("everything?") ||
                        endpoint.startsWith("top-headlines?") ||
                        endpoint.startsWith("sources?")
                    if (!allowed || endpoint.contains("://") || endpoint.contains(".."))
                        throw IllegalArgumentException("Invalid endpoint")
                    val key = readSecret() ?: throw IllegalStateException("API key missing")
                    val url = URL("https://api.apieco.ir/newsapi/v2/" + endpoint)
                    connection = (url.openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 18000
                        readTimeout = 18000
                        setRequestProperty("Accept", "application/json")
                        setRequestProperty("User-Agent", "MetaNews-Android/2.0")
                        setRequestProperty("apieco-key", key)
                    }
                    status = connection.responseCode
                    val stream = if (status in 200..299) connection.inputStream else connection.errorStream
                    if (stream != null) {
                        stream.use { input ->
                            val out = ByteArrayOutputStream()
                            val buffer = ByteArray(8192)
                            while (true) {
                                val count = input.read(buffer)
                                if (count <= 0) break
                                out.write(buffer, 0, count)
                            }
                            body = out.toString("UTF-8")
                        }
                    }
                } catch (e: Exception) {
                    body = "{\"message\":\"" + (e.message ?: "Network error").replace("\\", "\\\\").replace("\"", "\\\"") + "\"}"
                    if (status == 0) status = -1
                } finally { connection?.disconnect() }
                val encoded = Base64.encodeToString(body.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
                runOnUiThread {
                    if (::web.isInitialized && !isFinishing) {
                        web.evaluateJavascript("window.onNative($id,$status,'$encoded')", null)
                    }
                }
            }
        }

        @JavascriptInterface fun openUrl(url: String) { runOnUiThread { openExternal(url) } }
        @JavascriptInterface fun systemDark(): Boolean =
            (resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES
        @JavascriptInterface fun bars(dark: Boolean) {
            runOnUiThread {
                window.statusBarColor = if (dark) Color.rgb(16, 20, 28) else Color.rgb(244, 245, 247)
                window.navigationBarColor = if (dark) Color.rgb(16, 20, 28) else Color.rgb(244, 245, 247)
                @Suppress("DEPRECATION")
                window.decorView.systemUiVisibility = if (dark) 0 else
                    (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR)
            }
        }
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        web.evaluateJavascript("window.handleBack ? window.handleBack() : false") { result ->
            if (result != "true") super.onBackPressed()
        }
    }

    override fun onDestroy() {
        network.shutdownNow()
        if (::web.isInitialized) web.destroy()
        super.onDestroy()
    }
}
