package com.danilkinkin.buckwheat.autocapture

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.danilkinkin.buckwheat.MainActivity
import com.danilkinkin.buckwheat.R

/** Tells the user what auto-capture did, with a one-tap way to correct it. */
object CaptureNotifier {
    private const val CHANNEL = "auto_capture"

    fun added(context: Context, payment: ParsedPayment, uid: Int) = show(
        context, payment,
        context.getString(R.string.auto_capture_added, payment.amount.toPlainString()),
        R.string.auto_capture_undo,
        Intent(CaptureActionReceiver.ACTION_UNDO).putExtra(CaptureActionReceiver.EXTRA_UID, uid),
    )

    fun ask(context: Context, payment: ParsedPayment) = show(
        context, payment,
        context.getString(R.string.auto_capture_ask, payment.amount.toPlainString()),
        R.string.auto_capture_add,
        Intent(CaptureActionReceiver.ACTION_ADD)
            .putExtra(CaptureActionReceiver.EXTRA_AMOUNT, payment.amount.toPlainString())
            .putExtra(CaptureActionReceiver.EXTRA_MERCHANT, payment.merchant)
            .putExtra(CaptureActionReceiver.EXTRA_TIME, payment.postTime),
    )

    private fun show(context: Context, payment: ParsedPayment, title: String, action: Int, intent: Intent) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL, context.getString(R.string.auto_capture_label), NotificationManager.IMPORTANCE_DEFAULT,
            )
        )
        val id = payment.hashCode()
        intent.setClass(context, CaptureActionReceiver::class.java)
            .putExtra(CaptureActionReceiver.EXTRA_NOTIFICATION, id)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        manager.notify(
            id,
            NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_launcher_monochrome)
                .setContentTitle(title)
                .setContentText(payment.merchant)
                .setAutoCancel(true)
                .setContentIntent(
                    PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), flags)
                )
                .addAction(0, context.getString(action), PendingIntent.getBroadcast(context, id, intent, flags))
                .build(),
        )
    }
}
