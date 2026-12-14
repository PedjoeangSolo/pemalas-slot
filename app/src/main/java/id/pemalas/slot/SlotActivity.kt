package id.pemalas.slot

import android.annotation.SuppressLint
import android.app.Activity
import android.os.Bundle
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.TextView
import androidx.webkit.WebViewCompat

/** Menampilkan satu slot: WebView muse.ai dengan profil terisolasi.
 *  Tanpa injeksi JavaScript ke halaman akun, tanpa membaca isi akun. */
class SlotActivity : Activity() {
    private var webView: WebView? = null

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
        wv.webViewClient = WebViewClient()
        wv.webChromeClient = WebChromeClient()
        webView = wv
        setContentView(wv)
        wv.loadUrl("https://muse.ai/")
    }

    override fun onDestroy() {
        webView?.destroy()
        webView = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_SLOT_ID = "slot_id"
        const val USER_AGENT_PIXEL_8_PRO =
            "Mozilla/5.0 (Linux; Android 15; Pixel 8 Pro) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/132.0.6834.83 Mobile Safari/537.36"
    }
}
