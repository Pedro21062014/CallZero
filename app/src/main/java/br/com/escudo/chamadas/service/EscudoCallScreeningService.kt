package br.com.escudo.chamadas.service

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import android.telecom.TelecomManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import br.com.escudo.chamadas.EscudoApp
import br.com.escudo.chamadas.MainActivity
import br.com.escudo.chamadas.R
import br.com.escudo.chamadas.data.BlockAction
import br.com.escudo.chamadas.data.BlockedCallEntry
import br.com.escudo.chamadas.data.CallEvaluator
import br.com.escudo.chamadas.data.EvaluationResult

class EscudoCallScreeningService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        val app = applicationContext as? EscudoApp ?: return
        val config = app.prefs.getCurrentConfig()

        // Only screen incoming calls
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (callDetails.callDirection != Call.Details.DIRECTION_INCOMING) {
                respondAllow(callDetails)
                return
            }
        }

        val handle = callDetails.handle
        val rawNumber = handle?.schemeSpecificPart
        val presentation = callDetails.handlePresentation
        val isRestrictedOrPrivate = presentation == TelecomManager.PRESENTATION_RESTRICTED ||
            presentation == TelecomManager.PRESENTATION_UNKNOWN ||
            presentation == TelecomManager.PRESENTATION_PAYPHONE ||
            rawNumber.isNullOrBlank()

        val digits = rawNumber?.filter { it.isDigit() }.orEmpty()
        val trackingKey = if (!isRestrictedOrPrivate && rawNumber != null && digits.isNotEmpty()) {
            CallEvaluator.normalizeBrazilNational(rawNumber, digits)
        } else digits
        val recentCount = if (config.allowRepeatedCalls && !isRestrictedOrPrivate && trackingKey.isNotEmpty()) {
            app.prefs.recordIncomingCallTimestamp(trackingKey)
        } else 1

        val isContact = if (!isRestrictedOrPrivate && rawNumber != null) {
            CallEvaluator.isNumberInContacts(this, rawNumber)
        } else false

        val result = CallEvaluator.evaluate(
            rawNumber = rawNumber,
            config = config,
            isContact = isContact,
            isRestrictedOrPrivate = isRestrictedOrPrivate,
            recentCallCount = recentCount
        )

        if (result.shouldBlock) {
            val responseBuilder = CallResponse.Builder()
            if (config.blockAction == BlockAction.REJECT) {
                responseBuilder
                    .setDisallowCall(true)
                    .setRejectCall(true)
                    .setSkipCallLog(config.skipSystemCallLog)
                    .setSkipNotification(config.skipSystemNotification)
            } else {
                // SILENCE mode: let the call exist silently without blocking/rejecting it
                responseBuilder
                    .setDisallowCall(false)
                    .setRejectCall(false)
                    .setSilenceCall(true)
                    .setSkipCallLog(false)
                    .setSkipNotification(config.skipSystemNotification)
            }

            respondToCall(callDetails, responseBuilder.build())

            val entry = BlockedCallEntry(
                number = result.formattedNumber,
                reason = result.reason,
                category = result.category,
                action = config.blockAction
            )
            app.prefs.addBlockedCall(entry)

            if (config.showEscudoNotification) {
                showBlockedNotification(this, result)
            }
        } else {
            respondAllow(callDetails)
        }
    }

    private fun respondAllow(callDetails: Call.Details) {
        val response = CallResponse.Builder()
            .setDisallowCall(false)
            .setRejectCall(false)
            .setSkipCallLog(false)
            .setSkipNotification(false)
            .build()
        respondToCall(callDetails, response)
    }

    companion object {
        fun showBlockedNotification(context: Context, result: EvaluationResult) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) return
            }

            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("open_tab", 2)
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, EscudoApp.CHANNEL_BLOCKED_CALLS)
                .setSmallIcon(R.drawable.ic_shield_stat)
                .setContentTitle("Chamada bloqueada • ${result.formattedNumber}")
                .setContentText(result.reason)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            try {
                NotificationManagerCompat.from(context)
                    .notify((System.currentTimeMillis() and 0x7FFFFFFF).toInt(), notification)
            } catch (_: SecurityException) {
                // Ignore if notification permission was revoked
            }
        }
    }
}
