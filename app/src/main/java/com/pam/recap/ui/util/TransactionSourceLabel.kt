package com.pam.recap.ui.util

import androidx.annotation.StringRes
import com.pam.recap.R
import com.pam.recap.domain.model.Transaction
import com.pam.recap.domain.repository.BankOption

/** Only reviewed catalog identities can name a bank. A custom display name is not evidence. */
@StringRes
internal fun emailLabelRes(bank: BankOption?): Int = when (bank?.catalogId) {
    "bank_mandiri" -> R.string.source_email_mandiri
    "bank_jago" -> R.string.source_email_jago
    "bank_bri" -> R.string.source_email_bri
    null -> when (bank?.stableCode) {
        "MANDIRI" -> R.string.source_email_mandiri
        "JAGO" -> R.string.source_email_jago
        "BRI" -> R.string.source_email_bri
        else -> R.string.detail_source_email
    }
    else -> R.string.detail_source_email
}

/** The parser records the original email source, even after archiving or reassigning a bank.
 * For older imports without a recognized parser, use only the row's own bank.
 */
@StringRes
internal fun Transaction.sourceLabelRes(bank: BankOption? = null): Int = when {
    isManual -> R.string.status_manual
    parserVersion.startsWith("gmail-livin-") || parserVersion.startsWith("livin-") ->
        R.string.source_email_mandiri
    parserVersion.startsWith("gmail-jago-") -> R.string.source_email_jago
    parserVersion.startsWith("gmail-bri-") -> R.string.source_email_bri
    else -> emailLabelRes(bank?.takeIf { it.id == bankId })
}
