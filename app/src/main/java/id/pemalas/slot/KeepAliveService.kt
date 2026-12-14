package id.pemalas.slot

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

/** Penjaga slot (tahap 2): foreground service ringan yang menahan proses
 *  aplikasi tetap hidup selama ada slot dengan jaga-slot aktif, supaya
 *  sesi WebView slot tidak dibunuh sistem di latar. Tidak membaca isi
 *  akun, tidak ada jaringan dari service ini. */
class KeepAliveService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Restart START_STICKY datang dengan intent null: bangun ulang
        // daftar slot terjaga dari penyimpanan, jangan langsung mati.
        val names = intent?.getStringArrayListExtra(EXTRA_SLOT_NAMES)
            ?: SlotStore.slotIds(this)
                .filter { SlotMetaStore.keepAlive(this, it) }
                .map { SlotMetaStore.name(this, it) }
        if (names.isEmpty()) {
            stopSelf()
            return START_NOT_STICKY
        }
        val notification = buildNotification(names)
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notification)
        }
        return START_STICKY
    }

    private fun buildNotification(names: List<String>): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Jaga slot", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Pemalas Slot menjaga ${names.size} slot")
            .setContentText(names.joinToString(", "))
            .setContentIntent(openApp)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "jaga_slot"
        private const val NOTIF_ID = 1001
        private const val EXTRA_SLOT_NAMES = "slot_names"

        /** Nyalakan/matikan penjaga mengikuti daftar slot jaga-aktif. */
        fun sync(context: Context) {
            val activeNames = SlotStore.slotIds(context)
                .filter { SlotMetaStore.keepAlive(context, it) }
                .map { SlotMetaStore.name(context, it) }
            if (activeNames.isEmpty()) {
                context.stopService(Intent(context, KeepAliveService::class.java))
            } else {
                val intent = Intent(context, KeepAliveService::class.java)
                    .putStringArrayListExtra(EXTRA_SLOT_NAMES, ArrayList(activeNames))
                ContextCompat.startForegroundService(context, intent)
            }
        }
    }
}
