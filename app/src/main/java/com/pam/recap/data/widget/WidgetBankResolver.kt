package com.pam.recap.data.widget

import com.pam.recap.domain.repository.BankOption

/**
 * A widget is configured with the reviewed stable key (`jago`), while `summary?bankId=` and a
 * Ringkasan card use the owner bank id (`ub_...`). Both the snapshot refresh and a widget tap must
 * use the same rule, otherwise tapping a Jago widget would open the first card.
 */
internal fun BankOption.widgetStableKey(): String? =
    stableCode?.lowercase()
        ?: WidgetBank.entries
            .firstOrNull { bank ->
                // Some owners save the catalog name with its "Bank" prefix ("Bank Jago"), while the
                // widget stores the short key. Both forms must resolve to the same owner bank row.
                displayName.equals(bank.displayName, ignoreCase = true) ||
                    displayName.equals("Bank ${bank.displayName}", ignoreCase = true)
            }
            ?.id

/**
 * Resolves a widget bank key (or an already resolved owner bank id) to the owner's active bank id.
 * Returns null when the bank was archived or is not part of the owner's current scope, so callers
 * keep a valid selection instead of showing an empty card.
 */
internal fun resolveWidgetBankId(requested: String?, banks: List<BankOption>): String? {
    val key = requested?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return banks.firstOrNull { it.id == key || it.widgetStableKey() == key.lowercase() }?.id
}
