package id.pemalas.slot

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import id.pemalas.slot.ui.PemalasSlotApp
import id.pemalas.slot.ui.SlotActions
import id.pemalas.slot.ui.SlotUi
import java.util.Locale
import java.util.UUID

/** Gabungan tahap 1: UI Tora (PemalasSlotApp) di atas scaffold Silver Wolf.
 *  State avatar/bahasa/jaga-slot/nama/terakhir-dibuka disimpan lokal
 *  (SharedPreferences). Status login tidak ditebak dari isi akun. */
class MainActivity : ComponentActivity() {
    private var slots by mutableStateOf<List<SlotUi>>(emptyList())
    private var language by mutableStateOf("id")

    override fun attachBaseContext(newBase: Context) {
        val lang = SlotMetaStore.language(newBase)
        val locale = Locale(lang)
        Locale.setDefault(locale)
        val config = Configuration(newBase.resources.configuration)
        config.setLocale(locale)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        language = SlotMetaStore.language(this)
        reload()
        KeepAliveService.sync(this)
        val actions = object : SlotActions {
            override fun onAddSlot(name: String) {
                val id = UUID.randomUUID().toString().take(8)
                SlotStore.addSlot(this@MainActivity, id)
                SlotStore.ensureProfile(id)
                SlotMetaStore.setName(this@MainActivity, id, name)
                reload()
            }
            override fun onOpenSlot(slotId: String) {
                SlotMetaStore.setLastOpened(this@MainActivity, slotId, System.currentTimeMillis())
                startActivity(Intent(this@MainActivity, SlotActivity::class.java)
                    .putExtra(SlotActivity.EXTRA_SLOT_ID, slotId))
                reload()
            }
            override fun onDeleteSlot(slotId: String) {
                SlotStore.removeSlot(this@MainActivity, slotId)
                SlotMetaStore.clear(this@MainActivity, slotId)
                KeepAliveService.sync(this@MainActivity)
                reload()
            }
            override fun onRenameSlot(slotId: String, name: String) {
                SlotMetaStore.setName(this@MainActivity, slotId, name)
                KeepAliveService.sync(this@MainActivity) // nama di notifikasi ikut berubah
                reload()
            }
            override fun onAvatarChanged(slotId: String, avatar: String) {
                SlotMetaStore.setAvatar(this@MainActivity, slotId, avatar); reload()
            }
            override fun onKeepAliveChanged(slotId: String, enabled: Boolean) {
                SlotMetaStore.setKeepAlive(this@MainActivity, slotId, enabled)
                if (enabled) requestNotificationPermission()
                KeepAliveService.sync(this@MainActivity)
                reload()
            }
            override fun onLanguageChanged(languageCode: String) {
                SlotMetaStore.setLanguage(this@MainActivity, languageCode)
                language = languageCode
                recreate()
            }
        }
        setContent {
            MaterialTheme {
                PemalasSlotApp(slots = slots, languageCode = language, actions = actions)
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 7 && grantResults.firstOrNull() !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            android.widget.Toast.makeText(
                this,
                "Izin notifikasi ditolak: penjaga slot tetap jalan, " +
                    "tapi notifikasinya tidak tampil. Aktifkan di Pengaturan aplikasi.",
                android.widget.Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun requestNotificationPermission() {
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 7)
        }
    }

    private fun reload() {
        slots = SlotStore.slotIds(this).map { id ->
            SlotUi(
                id = id,
                name = SlotMetaStore.name(this, id),
                avatar = SlotMetaStore.avatar(this, id),
                isLoggedIn = false,
                isWorking = false,
                keepAlive = SlotMetaStore.keepAlive(this, id),
                lastOpenedAtMillis = SlotMetaStore.lastOpened(this, id),
            )
        }
    }
}
