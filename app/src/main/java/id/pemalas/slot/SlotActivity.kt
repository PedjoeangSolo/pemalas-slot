package id.pemalas.slot

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.net.Uri
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.TextView
import androidx.webkit.WebViewCompat

/** Menampilkan satu slot: WebView muse.ai dengan profil terisolasi.
 *  Tanpa injeksi JavaScript ke halaman akun, tanpa membaca isi akun. */
class SlotActivity : Activity() {
    private var webView: WebView? = null
    private var fileCallback: ValueCallback<Array<Uri>>? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val slotId = intent.getStringExtra(EXTRA_SLOT_ID) ?: run { finish(); return }

        if (!SlotStore.ensureProfile(slotId)) {
            // Fallback jelas: perangkat tanpa multi-profile tidak boleh
            // membuka slot dengan sesi bersama. Tampilkan penjelasan.
            setContentView(TextView(this).apply {
                text = "Perangkat ini belum mendukung isolasi slot " +
                    "(WebView multi-profile). Perbarui Android System WebView, " +
                    "lalu coba lagi. Slot tidak dibuka dengan sesi bersama."
                setPadding(48, 48, 48, 48)
            })
            return
        }

        val wv = WebView(this)
        WebViewCompat.setProfile(wv, SlotStore.profileName(slotId))
        wv.settings.javaScriptEnabled = true // dibutuhkan muse.ai sendiri
        wv.settings.domStorageEnabled = true
        // Identitas browser slot disamakan ke Pixel 8 Pro (keputusan pemilik).
        wv.settings.userAgentString = USER_AGENT_PIXEL_8_PRO
        wv.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?, request: android.webkit.WebResourceRequest?
            ): Boolean {
                val url = request?.url ?: return false
                // muse.ai + subdomainnya tetap di slot; tautan luar
                // dibuka di browser sistem, sesi slot tidak bocor keluar.
                // Sub-frame dibiarkan di WebView. Skema non-http(s) dari
                // main-frame (tel:, mailto:, intent:) diteruskan ke
                // aplikasi sistem, bukan dibiarkan mati di slot.
                if (request?.isForMainFrame != true) return false
                if (url.scheme != "http" && url.scheme != "https") {
                    return try {
                        val i = if (url.scheme == "intent")
                            android.content.Intent.parseUri(
                                url.toString(),
                                android.content.Intent.URI_INTENT_SCHEME)
                        else android.content.Intent(
                            android.content.Intent.ACTION_VIEW, url)
                        startActivity(i); true
                    } catch (e: Exception) { true }
                }
                val host = url.host ?: return false
                // Rantai login Meta lewat Facebook (dilaporkan King
                // 2026-12-15: tombol Masuk lompat ke Chrome di
                // www.facebook.com/aymh/...). Hanya host Facebook
                // persis + jalur login yang tetap di slot; tautan
                // Facebook lain tetap ke browser sistem.
                val path = url.path ?: "/"
                val facebookLogin =
                    (host == "www.facebook.com" ||
                     host == "m.facebook.com" ||
                     host == "facebook.com") &&
                    (path.startsWith("/aymh/") ||
                     path.startsWith("/login") ||
                     path.startsWith("/dialog/") ||
                     path.startsWith("/oauth") ||
                     path.startsWith("/checkpoint") ||
                     path.startsWith("/two_factor") ||
                     path.startsWith("/recover") ||
                     Regex("^/v\\d+\\.\\d+/dialog/").containsMatchIn(path))
                // Rantai login Meta mungkin mampir ke Instagram
                // (perintah King 2026-12-15: tambahkan sekalian).
                // Sama sempitnya: host Instagram persis + jalur
                // login saja; tautan Instagram lain ke browser sistem.
                val instagramLogin =
                    (host == "www.instagram.com" ||
                     host == "m.instagram.com" ||
                     host == "instagram.com") &&
                    (path.startsWith("/aymh/") ||
                     path.startsWith("/accounts/login") ||
                     path.startsWith("/accounts/onetap") ||
                     path.startsWith("/accounts/emailsignup") ||
                     path.startsWith("/accounts/password") ||
                     path.startsWith("/oauth") ||
                     path.startsWith("/challenge") ||
                     path.startsWith("/two_factor"))
                val internal = host == "muse.ai" || host.endsWith(".muse.ai") ||
                    host == "meta.ai" || host.endsWith(".meta.ai") ||
                    host == "accounts.google.com" || facebookLogin ||
                    instagramLogin
                if (internal) return false
                return try {
                    startActivity(android.content.Intent(
                        android.content.Intent.ACTION_VIEW, url))
                    true
                } catch (e: Exception) { false }
            }
        }
        // Unduhan dari slot masuk folder Download sistem dengan nama berkasnya.
        wv.setDownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            if (url.startsWith("blob:") || url.startsWith("data:")) {
                // Tanpa injeksi JS, unduhan blob/data tidak bisa diambil.
                android.widget.Toast.makeText(
                    this, "Unduhan jenis ini belum didukung di slot",
                    android.widget.Toast.LENGTH_LONG).show()
                return@setDownloadListener
            }
            try {
                val name = android.webkit.URLUtil.guessFileName(url, contentDisposition, mimeType)
                val request = android.app.DownloadManager.Request(Uri.parse(url))
                    .setMimeType(mimeType)
                    .addRequestHeader("User-Agent", userAgent)
                    .setTitle(name)
                    .setNotificationVisibility(
                        android.app.DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setDestinationInExternalPublicDir(
                        android.os.Environment.DIRECTORY_DOWNLOADS, name)
                // Cookie sesi hanya dari profil slot ini sendiri (bukan
                // CookieManager global), supaya unduhan terautentikasi
                // jalan tanpa sesi bocor antar-slot.
                val cookie = try {
                    WebViewCompat.getProfile(wv).cookieManager.getCookie(url)
                } catch (e: Exception) { null }
                if (!cookie.isNullOrEmpty()) {
                    request.addRequestHeader("Cookie", cookie)
                } else {
                    android.widget.Toast.makeText(
                        this, "Unduhan tanpa sesi login slot; " +
                            "bila berkasnya halaman login, unduh dari dalam akun",
                        android.widget.Toast.LENGTH_LONG).show()
                }
                (getSystemService(android.app.DownloadManager::class.java)).enqueue(request)
                android.widget.Toast.makeText(
                    this, "Mengunduh $name", android.widget.Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                android.widget.Toast.makeText(
                    this, "Unduhan gagal dimulai", android.widget.Toast.LENGTH_SHORT).show()
            }
        }
        wv.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                view: WebView?, callback: ValueCallback<Array<Uri>>?,
                params: FileChooserParams?
            ): Boolean {
                fileCallback?.onReceiveValue(null)
                fileCallback = callback
                val intent = params?.createIntent() ?: return false
                return try {
                    @Suppress("DEPRECATION")
                    startActivityForResult(intent, REQUEST_FILE)
                    true
                } catch (e: Exception) {
                    fileCallback = null
                    false
                }
            }
        }
        webView = wv
        setContentView(wv)
        wv.loadUrl("https://muse.ai/")
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_FILE) {
            val uris = WebChromeClient.FileChooserParams.parseResult(resultCode, data)
            fileCallback?.onReceiveValue(uris)
            fileCallback = null
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        val wv = webView
        if (wv != null && wv.canGoBack()) wv.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        webView?.destroy()
        webView = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_SLOT_ID = "slot_id"
        private const val REQUEST_FILE = 42
        const val USER_AGENT_PIXEL_8_PRO =
            "Mozilla/5.0 (Linux; Android 15; Pixel 8 Pro) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/132.0.6834.83 Mobile Safari/537.36"
    }
}
