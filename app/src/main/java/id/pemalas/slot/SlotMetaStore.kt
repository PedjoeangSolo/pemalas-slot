package id.pemalas.slot

import android.content.Context

/** Metadata lokal per slot (nama, avatar, jaga-slot, terakhir dibuka)
 *  + bahasa UI. Bukan data akun: tidak ada password/token di sini. */
object SlotMetaStore {
    private fun prefs(c: Context) = c.getSharedPreferences("slot_meta", Context.MODE_PRIVATE)
    fun name(c: Context, id: String): String = prefs(c).getString("name_$id", "Slot $id") ?: "Slot $id"
    fun setName(c: Context, id: String, v: String) = prefs(c).edit().putString("name_$id", v).apply()
    fun avatar(c: Context, id: String): String = prefs(c).getString("avatar_$id", "🐯") ?: "🐯"
    fun setAvatar(c: Context, id: String, v: String) = prefs(c).edit().putString("avatar_$id", v).apply()
    fun keepAlive(c: Context, id: String): Boolean = prefs(c).getBoolean("keep_$id", false)
    fun setKeepAlive(c: Context, id: String, v: Boolean) = prefs(c).edit().putBoolean("keep_$id", v).apply()
    fun lastOpened(c: Context, id: String): Long? =
        prefs(c).getLong("opened_$id", 0L).takeIf { it > 0L }
    fun setLastOpened(c: Context, id: String, v: Long) = prefs(c).edit().putLong("opened_$id", v).apply()
    fun clear(c: Context, id: String) = prefs(c).edit()
        .remove("name_$id").remove("avatar_$id").remove("keep_$id").remove("opened_$id").apply()
    fun language(c: Context): String = prefs(c).getString("language", "id") ?: "id"
    fun setLanguage(c: Context, v: String) = prefs(c).edit().putString("language", v).apply()
}
