package id.pemalas.slot.ui

/**
 * Model UI Pemalas Slot (tahap 1, bagian Tora).
 *
 * Aplikasi tidak pernah meminta, menerima, atau menyimpan kata sandi/token
 * akun Muse. Login dilakukan pemilik akun sendiri di halaman resmi
 * muse.ai di dalam WebView slot yang terisolasi (bagian scaffold).
 */
data class SlotUi(
    val id: String,
    val name: String,
    /** Inisial/emoji avatar per slot, disimpan lokal per slot. */
    val avatar: String = "🐯",
    val isLoggedIn: Boolean = false,
    val isWorking: Boolean = false,
    val keepAlive: Boolean = false,
    val lastOpenedAtMillis: Long? = null,
)

/** Kontrak ke scaffold slot WebView terisolasi (bagian Silver Wolf). */
interface SlotActions {
    /** Buat slot baru; scaffold membuat profil WebView terpisah untuk id ini. */
    fun onAddSlot(name: String)
    /** Buka WebView slot; pemilik akun login sendiri di muse.ai. */
    fun onOpenSlot(slotId: String)
    /** Hapus slot; scaffold menghapus profil WebView slot itu saja. */
    fun onDeleteSlot(slotId: String)
    fun onRenameSlot(slotId: String, name: String)
    fun onAvatarChanged(slotId: String, avatar: String)
    fun onKeepAliveChanged(slotId: String, enabled: Boolean)
    /** "id" atau "en"; disimpan persisten oleh scaffold/DataStore. */
    fun onLanguageChanged(languageCode: String)
    /** Impor config WireGuard .conf untuk profil negara [countryCode]. */
    fun onImportVpnConfig(countryCode: String)
    /** Hubungkan negara itu, atau putuskan bila sedang aktif. */
    fun onToggleVpn(countryCode: String)
}

/** Satu profil VPN negara tetap (server gratis Proton). */
data class VpnProfileUi(
    val code: String,
    val nameRes: Int,
    val flag: String,
    val hasConfig: Boolean = false,
    val isActive: Boolean = false,
)

enum class SlotTab { ACCOUNTS, SESSIONS, VPN, SETTINGS }
