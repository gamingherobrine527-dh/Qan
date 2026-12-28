package com.qan.app.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

data class ParsedFinanceSms(
    val isCredit: Boolean,
    val amount: Double,
    val sender: String,
    val dedupeKey: String
)

object LocalSmsParser {
    private val OTP_OR_PROMO = Regex(
        "\\b(otp|one[\\s-]?time[\\s-]?password|verification code|do not share|pre-approved|cashback offer|apply now|discount|voucher|loan offer)\\b",
        RegexOption.IGNORE_CASE
    )
    private val AMOUNT = Regex("(?:inr|rs\\.?|₹)\\s*([0-9][0-9,]*(?:\\.\\d{1,2})?)", RegexOption.IGNORE_CASE)
    private val CREDIT = Regex("\\b(credited|received|deposited|refund|cr\\b)\\b", RegexOption.IGNORE_CASE)
    private val DEBIT = Regex("\\b(debited|spent|paid|sent|withdrawn|purchase|dr\\b)\\b", RegexOption.IGNORE_CASE)

    fun parse(body: String, sender: String, seenKeys: Set<String>): ParsedFinanceSms? {
        val text = body.trim()
        if (text.isEmpty() || OTP_OR_PROMO.containsMatchIn(text)) return null
        val isCredit = CREDIT.containsMatchIn(text)
        val isDebit = DEBIT.containsMatchIn(text)
        if (!isCredit && !isDebit) return null
        val amountStr = AMOUNT.find(text)?.groupValues?.get(1)?.replace(",", "") ?: return null
        val amount = amountStr.toDoubleOrNull()?.takeIf { it > 0.0 } ?: return null
        val key = "${sender.uppercase()}|$isCredit|$amount|${text.take(40).lowercase()}"
        if (key in seenKeys) return null
        return ParsedFinanceSms(isCredit = isCredit && !isDebit, amount = amount, sender = sender, dedupeKey = key)
    }
}

class SmsFinanceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val prefs = context.getSharedPreferences("qan_prefs", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("sms_tracking_enabled", false)) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        val seen = prefs.getStringSet("sms_dedupe_keys", emptySet()).orEmpty().toMutableSet()
        for (sms in messages) {
            val parsed = LocalSmsParser.parse(
                body = sms.messageBody.orEmpty(),
                sender = sms.originatingAddress.orEmpty(),
                seenKeys = seen
            ) ?: continue
            seen.add(parsed.dedupeKey)
            val key = if (parsed.isCredit) "month_received" else "month_spent"
            val current = prefs.getFloat(key, 0f)
            prefs.edit()
                .putFloat(key, current + parsed.amount.toFloat())
                .putStringSet("sms_dedupe_keys", seen)
                .apply()
        }
    }
}
