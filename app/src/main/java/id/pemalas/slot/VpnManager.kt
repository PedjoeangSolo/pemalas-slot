package id.pemalas.slot

import android.content.Context
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import java.io.BufferedReader
import java.io.File
import java.io.StringReader

/**
 * VPN WireGuard global Pemalas Slot (versi 0.4.0).
 *
 * Satu VPN untuk seluruh HP (batas Android: hanya satu VpnService aktif),
 * berlaku untuk semua slot. Profil negara tetap = 10 negara server gratis
 * Proton VPN. Config .conf diimpor pemilik dari akun Proton gratisnya
 * sendiri dan disimpan privat di filesDir/vpn/<kode>.conf; config berisi
 * kunci pribadi, jadi tidak pernah dikirim ke mana pun dan tidak dicatat
 * ke log.
 */
data class VpnCountry(val code: String, val nameRes: Int, val flag: String)

object VpnCountries {
    val all: List<VpnCountry> = listOf(
        VpnCountry("nl", R.string.vpn_country_nl, "🇳🇱"),
        VpnCountry("jp", R.string.vpn_country_jp, "🇯🇵"),
        VpnCountry("ro", R.string.vpn_country_ro, "🇷🇴"),
        VpnCountry("pl", R.string.vpn_country_pl, "🇵🇱"),
        VpnCountry("no", R.string.vpn_country_no, "🇳🇴"),
        VpnCountry("ch", R.string.vpn_country_ch, "🇨🇭"),
        VpnCountry("sg", R.string.vpn_country_sg, "🇸🇬"),
        VpnCountry("mx", R.string.vpn_country_mx, "🇲🇽"),
        VpnCountry("ca", R.string.vpn_country_ca, "🇨🇦"),
        VpnCountry("us", R.string.vpn_country_us, "🇺🇸"),
    )

    fun byCode(code: String): VpnCountry? = all.firstOrNull { it.code == code }
}

/** Penyimpanan config WireGuard per negara di penyimpanan privat aplikasi. */
object VpnConfigStore {
    private const val MAX_CONFIG_BYTES = 128 * 1024

    private fun dir(context: Context): File = File(context.filesDir, "vpn")

    private fun file(context: Context, code: String): File =
        File(dir(context), "$code.conf")

    fun hasConfig(context: Context, code: String): Boolean =
        file(context, code).isFile

    /**
     * Validasi lalu simpan config hasil impor. Melempar Exception bila
     * berkas bukan config WireGuard yang sah; tidak ada yang disimpan
     * dalam keadaan itu.
     */
    fun importConfig(context: Context, code: String, bytes: ByteArray) {
        require(VpnCountries.byCode(code) != null) { "Negara tidak dikenal" }
        require(bytes.isNotEmpty() && bytes.size <= MAX_CONFIG_BYTES) {
            "Ukuran berkas config tidak wajar"
        }
        val text = String(bytes, Charsets.UTF_8)
        // Validasi penuh dengan parser resmi sebelum menyentuh disk.
        val parsed = Config.parse(BufferedReader(StringReader(text)))
        require(parsed.peers.isNotEmpty()) { "Config tidak punya peer/server" }

        val directory = dir(context)
        if (!directory.exists()) directory.mkdirs()
        val target = file(context, code)
        val temp = File(directory, "$code.conf.tmp")
        temp.writeText(text, Charsets.UTF_8)
        temp.setReadable(true, true)
        temp.setWritable(true, true)
        if (!temp.renameTo(target)) {
            target.delete()
            check(temp.renameTo(target)) { "Gagal menyimpan config" }
        }
        target.setReadable(true, true)
        target.setWritable(true, true)
    }

    /** Baca + parse config tersimpan; melempar Exception bila rusak/hilang. */
    fun loadConfig(context: Context, code: String): Config {
        val stored = file(context, code)
        check(stored.isFile) { "Config belum diimpor" }
        return stored.bufferedReader(Charsets.UTF_8).use { Config.parse(it) }
    }
}

/**
 * Mesin tunnel tunggal. Hidup sebagai object agar tunnel tidak mati saat
 * MainActivity dibuat ulang (mis. ganti bahasa). Semua pemanggilan
 * setState bersifat blocking dan wajib dari background thread.
 */
object VpnEngine {
    @Volatile
    var activeCode: String? = null
        private set

    /** Dipanggil saat tunnel berubah di luar transisi internal (mis. dimatikan sistem). */
    @Volatile
    var onExternalStateChanged: (() -> Unit)? = null

    @Volatile
    private var internalTransition = false

    private var backend: GoBackend? = null

    private val tunnel = object : Tunnel {
        override fun getName(): String = "pemalas-vpn"

        override fun onStateChange(newState: Tunnel.State) {
            if (newState == Tunnel.State.DOWN && !internalTransition) {
                activeCode = null
                onExternalStateChanged?.invoke()
            }
        }
    }

    private fun backend(context: Context): GoBackend =
        backend ?: GoBackend(context.applicationContext).also { backend = it }

    /** Hubungkan negara [code]; tunnel negara lain diputuskan dulu. Blocking. */
    @Synchronized
    fun connect(context: Context, code: String) {
        val config = VpnConfigStore.loadConfig(context, code)
        val engine = backend(context)
        internalTransition = true
        try {
            if (activeCode != null && activeCode != code) {
                engine.setState(tunnel, Tunnel.State.DOWN, null)
                activeCode = null
            }
            engine.setState(tunnel, Tunnel.State.UP, config)
            activeCode = code
        } catch (e: Exception) {
            activeCode = null
            throw e
        } finally {
            internalTransition = false
        }
    }

    /** Putuskan tunnel yang sedang aktif. Blocking. */
    @Synchronized
    fun disconnect(context: Context) {
        internalTransition = true
        try {
            backend(context).setState(tunnel, Tunnel.State.DOWN, null)
        } finally {
            activeCode = null
            internalTransition = false
        }
    }
}
