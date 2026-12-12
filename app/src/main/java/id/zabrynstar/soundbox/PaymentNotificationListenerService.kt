package id.zabrynstar.soundbox

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/**
 * Membaca HANYA notifikasi GoPay Merchant.
 * Template terverifikasi: judul "Pembayaran QRIS statis diterima",
 * isi "Rp {nominal} di ZabrynStore.id, BLKMB."
 * Notifikasi ringkasan grup diabaikan; anti-duplikat persisten.
 * Catatan: notifikasi bukan bukti final penyelesaian dana (settlement).
 */
class PaymentNotificationListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (sbn.packageName != PaymentParser.GOPAY_MERCHANT_PACKAGE) return
        val notification = sbn.notification ?: return
        if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
        val body = listOfNotNull(bigText, text, subText)
            .firstOrNull { it.contains("Rp") } ?: text

        val amount = PaymentParser.parse(title, body) ?: return

        val store = Store(this)
        val now = System.currentTimeMillis()
        val dedupKey = Dedup.key(sbn.key, sbn.postTime, amount, title, body)
        if (!store.tryAcceptDedup(dedupKey, now)) return // duplikat: jangan bunyi/hitung lagi

        store.addTransaction(
            Transaction(
                timestamp = sbn.postTime.takeIf { it > 0 } ?: now,
                amount = amount,
                simulation = false,
                overLimit = amount > Tier.STORE_LIMIT
            )
        )
        val character = store.nextCharacter()
        Announcer.announce(this, amount, character)
    }
}
