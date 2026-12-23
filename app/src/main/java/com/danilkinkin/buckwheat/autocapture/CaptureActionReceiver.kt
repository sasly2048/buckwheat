package com.danilkinkin.buckwheat.autocapture

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.danilkinkin.buckwheat.data.entities.Transaction
import com.danilkinkin.buckwheat.data.entities.TransactionType
import com.danilkinkin.buckwheat.di.SpendsRepository
import com.danilkinkin.buckwheat.widget.extend.ExtendWidgetReceiver
import com.danilkinkin.buckwheat.widget.minimal.MinimalWidgetReceiver
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.util.Date
import javax.inject.Inject

/** Handles the Undo and Add buttons of [CaptureNotifier]. Not exported. */
@AndroidEntryPoint
class CaptureActionReceiver : BroadcastReceiver() {
    @Inject lateinit var spendsRepository: SpendsRepository

    override fun onReceive(context: Context, intent: Intent) {
        context.getSystemService(NotificationManager::class.java)
            .cancel(intent.getIntExtra(EXTRA_NOTIFICATION, 0))
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_UNDO -> spendsRepository.removeSpentById(intent.getIntExtra(EXTRA_UID, -1))
                    ACTION_ADD -> if (spendsRepository.hasActiveBudget()) spendsRepository.addSpent(
                        Transaction(
                            type = TransactionType.SPENT,
                            value = BigDecimal(intent.getStringExtra(EXTRA_AMOUNT)),
                            date = Date(intent.getLongExtra(EXTRA_TIME, System.currentTimeMillis())),
                            comment = intent.getStringExtra(EXTRA_MERCHANT) ?: "",
                        )
                    )
                }
                ExtendWidgetReceiver.requestUpdateData(context)
                MinimalWidgetReceiver.requestUpdateData(context)
            } catch (e: Exception) {
                Log.e("AutoCapture", "Action ${intent.action} failed", e)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_UNDO = "com.danilkinkin.buckwheat.autocapture.UNDO"
        const val ACTION_ADD = "com.danilkinkin.buckwheat.autocapture.ADD"
        const val EXTRA_UID = "uid"
        const val EXTRA_AMOUNT = "amount"
        const val EXTRA_MERCHANT = "merchant"
        const val EXTRA_TIME = "time"
        const val EXTRA_NOTIFICATION = "notification"
    }
}
