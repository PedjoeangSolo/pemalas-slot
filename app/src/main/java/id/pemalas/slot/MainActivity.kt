package id.pemalas.slot

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.net.VpnService
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import id.pemalas.slot.ui.PemalasSlotApp
import id.pemalas.slot.ui.SlotActions
import id.pemalas.slot.ui.SlotUi
import id.pemalas.slot.ui.VpnProfileUi
import java.util.Locale
import java.util.UUID

/** Gabungan tahap 1: UI Tora (PemalasSlotApp) di atas scaffold Silver Wolf.
 *  State avatar/bahasa/jaga-slot/nama/terakhir-dibuka disimpan lokal
 *  (SharedPreferences). Status login tidak ditebak dari isi akun. */
class MainActivity : ComponentActivity() {
    private var slots by mutableStateOf<List<SlotUi>>(emptyList())
    private var vpnProfiles by mutableStateOf<List<VpnProfileUi>>(emptyList())
    private var vpnBusy by mutableStateOf(false)
    private var language by mutableStateOf("id")
    private var pendingImportCode: String? = null
    private var pendingConnectCode: String? = null

    private val importConfigLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        val code = pendingImportCode
        pendingImportCode = null
        if (uri != null && code != null) importVpnConfig(code, uri)
    }

    private val vpnPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val code = pendingConnectCode
        pendingConnectCode = null
        if (code != null) {
            if (result.resultCode == Activity.RESULT_OK) {
                connectVpn(code)
            } else {
                toast(getString(R.string.vpn_permission_denied))
            }
        }
    }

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
        reloadVpn()
        VpnEngine.onExternalStateChanged = { runOnUiThread { reloadVpn() } }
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
            override fun onImportVpnConfig(countryCode: String) {
                if (vpnBusy) return
                pendingImportCode = countryCode
                // .conf tidak punya MIME baku; terima berkas apa pun,
                // isi divalidasi parser WireGuard sebelum disimpan.
                importConfigLauncher.launch(arrayOf("*/*"))
            }
            override fun onToggleVpn(countryCode: String) {
                if (vpnBusy) return
                if (VpnEngine.activeCode == countryCode) {
                    disconnectVpn()
                } else {
                    val prepareIntent = VpnService.prepare(this@MainActivity)
                    if (prepareIntent != null) {
                        pendingConnectCode = countryCode
                        vpnPermissionLauncher.launch(prepareIntent)
                    } else {
                        connectVpn(countryCode)
                    }
                }
            }
        }
        setContent {
            MaterialTheme {
                PemalasSlotApp(
                    slots = slots,
                    vpnProfiles = vpnProfiles,
                    vpnBusy = vpnBusy,
                    languageCode = language,
                    actions = actions,
                )
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<String>, grantResults: IntArray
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

    private fun toast(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun countryName(code: String): String =
        VpnCountries.byCode(code)?.let { getString(it.nameRes) } ?: code.uppercase()

    private fun importVpnConfig(code: String, uri: Uri) {
        vpnBusy = true
        reloadVpn()
        Thread {
            val error = try {
                // Baca terbatas: config sah jauh di bawah 128 KB, berkas
                // raksasa ditolak tanpa dimuat penuh ke memori.
                val bytes = contentResolver.openInputStream(uri)?.use { input ->
                    val buffer = ByteArray(128 * 1024 + 1)
                    var total = 0
                    while (total < buffer.size) {
                        val read = input.read(buffer, total, buffer.size - total)
                        if (read < 0) break
                        total += read
                    }
                    buffer.copyOf(total)
                } ?: throw IllegalStateException("Berkas tidak bisa dibaca")
                VpnConfigStore.importConfig(this, code, bytes)
                null
            } catch (e: Exception) {
                e
            }
            runOnUiThread {
                vpnBusy = false
                reloadVpn()
                if (error == null) {
                    toast(getString(R.string.vpn_import_ok, countryName(code)))
                } else {
                    toast(getString(R.string.vpn_import_failed))
                }
            }
        }.start()
    }

    private fun connectVpn(code: String) {
        if (vpnBusy) return
        vpnBusy = true
        reloadVpn()
        Thread {
            val error = try {
                VpnEngine.connect(this, code)
                null
            } catch (e: Exception) {
                e
            }
            runOnUiThread {
                vpnBusy = false
                reloadVpn()
                if (error == null) {
                    toast(getString(R.string.vpn_connected, countryName(code)))
                } else {
                    toast(getString(R.string.vpn_connect_failed, countryName(code)))
                }
            }
        }.start()
    }

    private fun disconnectVpn() {
        if (vpnBusy) return
        vpnBusy = true
        reloadVpn()
        Thread {
            try {
                VpnEngine.disconnect(this)
            } catch (e: Exception) {
                // Tunnel tetap dianggap putus; status dibaca ulang di bawah.
            }
            runOnUiThread {
                vpnBusy = false
                reloadVpn()
                toast(getString(R.string.vpn_disconnected))
            }
        }.start()
    }

    private fun reloadVpn() {
        vpnProfiles = VpnCountries.all.map { country ->
            VpnProfileUi(
                code = country.code,
                nameRes = country.nameRes,
                flag = country.flag,
                hasConfig = VpnConfigStore.hasConfig(this, country.code),
                isActive = VpnEngine.activeCode == country.code,
            )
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
