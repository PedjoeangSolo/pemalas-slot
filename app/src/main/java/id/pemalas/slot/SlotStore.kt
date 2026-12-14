package id.pemalas.slot

import android.content.Context
import androidx.webkit.ProfileStore
import androidx.webkit.WebViewFeature

/** Satu slot = satu profil WebView terisolasi (cookie + web storage sendiri).
 *  Aplikasi tidak pernah meminta/menyimpan password atau token:
 *  login dilakukan pemilik akun di halaman resmi muse.ai di dalam slot. */
object SlotStore {
    fun multiProfileSupported(): Boolean =
        WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)

    fun profileName(slotId: String): String = "slot-$slotId"

    /** Buat profil slot bila belum ada. Mengembalikan false bila perangkat
     *  tidak mendukung multi-profile (pemanggil wajib menampilkan fallback,
     *  bukan diam-diam berbagi sesi antar-slot). */
    fun ensureProfile(slotId: String): Boolean {
        if (!multiProfileSupported()) return false
        val store = ProfileStore.getInstance()
        val name = profileName(slotId)
        if (store.getProfile(name) == null) store.getOrCreateProfile(name)
        return true
    }

    /** Hapus slot = hapus profilnya saja; profil slot lain tidak tersentuh. */
    fun deleteProfile(slotId: String) {
        if (!multiProfileSupported()) return
        ProfileStore.getInstance().deleteProfile(profileName(slotId))
    }

    fun slotIds(context: Context): List<String> =
        context.getSharedPreferences("slots", Context.MODE_PRIVATE)
            .getStringSet("ids", emptySet())!!.sorted()

    fun addSlot(context: Context, slotId: String) {
        val prefs = context.getSharedPreferences("slots", Context.MODE_PRIVATE)
        prefs.edit().putStringSet("ids", slotIds(context).toSet() + slotId).apply()
    }

    fun removeSlot(context: Context, slotId: String) {
        val prefs = context.getSharedPreferences("slots", Context.MODE_PRIVATE)
        prefs.edit().putStringSet("ids", slotIds(context).toSet() - slotId).apply()
        deleteProfile(slotId)
    }
}
