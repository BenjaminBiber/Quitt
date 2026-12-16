package io.github.benjaminbiber.quitt.standing

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.benjaminbiber.quitt.MainActivity
import io.github.benjaminbiber.quitt.R
import io.github.benjaminbiber.quitt.data.model.StandingOrderId
import io.github.benjaminbiber.quitt.ui.navigation.DEEP_LINK_STANDING_ORDERS
import javax.inject.Inject

/**
 * Eine Benachrichtigung je Auftrag im Modus „vorher fragen“ mit „Buchen“ und „Überspringen“ (FR-31).
 * Automatisch gebuchte Termine melden sich nicht. Ohne Berechtigung bleibt es still; die offenen Termine
 * stehen dann nur in der App.
 */
class StandingOrderNotifier @Inject constructor(@ApplicationContext private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)

    /** Zeigt [pending] an und nimmt Benachrichtigungen von Aufträgen weg, die nichts mehr offen haben. */
    fun show(pending: List<PendingOccurrence>) {
        val wanted = pending.map { notificationId(it.order.id) }.toSet()
        manager.activeNotifications
            .filter { it.tag == TAG && it.id !in wanted }
            .forEach { manager.cancel(TAG, it.id) }
        if (pending.isEmpty()) return

        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(context.getString(R.string.standing_notifications_channel_name))
                .setDescription(context.getString(R.string.standing_notifications_channel_description))
                .build(),
        )
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted || !manager.areNotificationsEnabled()) return
        for (occurrence in pending) {
            try {
                manager.notify(TAG, notificationId(occurrence.order.id), build(occurrence))
            } catch (_: SecurityException) {
                // Berechtigung zwischen Prüfung und Anzeige entzogen: still weiter.
                return
            }
        }
    }

    fun cancel(id: StandingOrderId) = manager.cancel(TAG, notificationId(id))

    private fun build(occurrence: PendingOccurrence): Notification {
        val order = occurrence.order
        val amount = order.amount.abs().format()
        val text = if (order.amount.isNegative) {
            context.getString(R.string.standing_notifications_text_i_owe, occurrence.person.name, amount)
        } else {
            context.getString(R.string.standing_notifications_text_owes_me, occurrence.person.name, amount)
        }
        val public = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.standing_notifications_public_title))
            .setContentText(context.getString(R.string.standing_notifications_public_text))
            .build()
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.standing_notifications_title, order.title))
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(public)
            .setOnlyAlertOnce(true)
            .setAutoCancel(true)
            .setContentIntent(openApp(order.id))
            .addAction(
                0,
                context.getString(R.string.standing_notifications_action_book),
                action(occurrence, book = true),
            )
            .addAction(
                0,
                context.getString(R.string.standing_notifications_action_skip),
                action(occurrence, book = false),
            )
            .build()
    }

    private fun openApp(id: StandingOrderId): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, DEEP_LINK_STANDING_ORDERS.toUri(), context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        return PendingIntent.getActivity(
            context,
            notificationId(id),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    private fun action(occurrence: PendingOccurrence, book: Boolean): PendingIntent {
        val id = occurrence.order.id
        return PendingIntent.getBroadcast(
            context,
            // Je Auftrag und Aktion ein eigener Code, sonst überschreiben sich die Extras.
            notificationId(id) * 2 + if (book) 0 else 1,
            StandingOrderActionReceiver.intent(context, id, occurrence.date, book),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    companion object {
        const val CHANNEL_ID = "standing_orders"
        const val TAG = "standing_order"

        fun notificationId(id: StandingOrderId): Int = id.value.toInt()
    }
}
