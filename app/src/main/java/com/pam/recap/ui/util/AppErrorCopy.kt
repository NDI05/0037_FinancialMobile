package com.pam.recap.ui.util

import androidx.annotation.StringRes
import com.pam.recap.R
import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.ErrorKind

/**
 * B9: the single mapping from a typed [AppError] to user-visible copy. Screens never invent an
 * error message and never render `debugDetail` (NFR-18); they call this mapper.
 *
 * Rule-specific copy is used where the user can act on it (consent, amount, re-auth); everything
 * else falls back to a kind-level message.
 */
@StringRes
fun appErrorRes(error: AppError): Int = when (error) {
    is AppError.Validation -> when (error.rule) {
        com.pam.recap.core.result.AppErrorRules.CONSENT_REQUIRED -> R.string.error_consent_required
        com.pam.recap.core.result.AppErrorRules.AI_CONSENT_WITHDRAWN -> R.string.error_ai_consent_withdrawn
        com.pam.recap.core.result.AppErrorRules.INVALID_AMOUNT -> R.string.error_invalid_amount
        com.pam.recap.core.result.AppErrorRules.MONTH_HAS_NO_DATA -> R.string.error_month_has_no_data
        com.pam.recap.core.result.AppErrorRules.ANALYSIS_REJECTED -> R.string.error_analysis_rejected
        com.pam.recap.core.result.AppErrorRules.ANALYSIS_NOT_ELIGIBLE -> R.string.error_analysis_not_eligible
        com.pam.recap.core.result.AppErrorRules.REAUTH_REQUIRED -> R.string.error_reauth_required
        com.pam.recap.core.result.AppErrorRules.DELETION_IN_PROGRESS -> R.string.error_deletion_in_progress
        com.pam.recap.core.result.AppErrorRules.LAST_ACTIVE_BANK -> R.string.error_last_active_bank
        com.pam.recap.core.result.AppErrorRules.DESCRIPTION_REQUIRED -> R.string.error_description_required
        // NFR-15: manual dates outside the rolling window have their own next-step explanation.
        com.pam.recap.core.result.AppErrorRules.INVALID_DATE -> R.string.manual_date_out_of_window
        com.pam.recap.core.result.AppErrorRules.REFUND_MUST_BE_CREDIT -> R.string.error_refund_must_be_credit
        com.pam.recap.core.result.AppErrorRules.REFUND_TARGET_MUST_BE_EXPENSE ->
            R.string.error_refund_target_must_be_expense

        com.pam.recap.core.result.AppErrorRules.INVALID_EMAIL -> R.string.error_invalid_email
        com.pam.recap.core.result.AppErrorRules.PASSWORD_TOO_SHORT -> R.string.error_password_too_short
        com.pam.recap.core.result.AppErrorRules.INVALID_CREDENTIALS -> R.string.error_invalid_credentials
        com.pam.recap.core.result.AppErrorRules.EMAIL_TAKEN -> R.string.error_email_taken
        com.pam.recap.core.result.AppErrorRules.IMAP_CREDENTIALS_REQUIRED -> R.string.gmail_credentials_required
        com.pam.recap.core.result.AppErrorRules.BROWSER_UNAVAILABLE -> R.string.gmail_link_browser_missing
        com.pam.recap.core.result.AppErrorRules.GMAIL_DISABLED -> R.string.gmail_link_backend_disabled
        com.pam.recap.core.result.AppErrorRules.CATEGORY_DISABLED -> R.string.error_category_disabled
        // §9.3: the server refuses an enqueue because the link is gone; the sheet's own notice says
        // so, and this keeps any other caller's generic copy truthful.
        com.pam.recap.core.result.AppErrorRules.GMAIL_NOT_CONNECTED ->
            R.string.update_status_server_not_connected
        com.pam.recap.core.result.AppErrorRules.NOT_SIGNED_IN -> R.string.error_not_signed_in
        // Google SSO: each refusal has a distinct next step, so a kind-level message would hide it.
        com.pam.recap.core.result.AppErrorRules.GOOGLE_INVALID_TOKEN ->
            R.string.error_google_invalid_token
        com.pam.recap.core.result.AppErrorRules.GOOGLE_IDENTITY_NOT_LINKED ->
            R.string.error_google_identity_not_linked
        com.pam.recap.core.result.AppErrorRules.GOOGLE_IDENTITY_CONFLICT ->
            R.string.error_google_identity_conflict
        com.pam.recap.core.result.AppErrorRules.GOOGLE_ALREADY_LINKED ->
            R.string.error_google_already_linked
        com.pam.recap.core.result.AppErrorRules.ACCOUNT_INACTIVE ->
            R.string.error_account_inactive
        com.pam.recap.core.result.AppErrorRules.GOOGLE_EMAIL_UNVERIFIED ->
            R.string.error_google_email_unverified
        com.pam.recap.core.result.AppErrorRules.GOOGLE_SIGN_IN_REJECTED ->
            R.string.error_google_sign_in_rejected
        com.pam.recap.core.result.AppErrorRules.ONBOARDING_BANK_REQUIRED ->
            R.string.error_onboarding_bank_required
        com.pam.recap.core.result.AppErrorRules.INVALID_BANK_SELECTION ->
            R.string.error_invalid_bank_selection
        com.pam.recap.core.result.AppErrorRules.ONBOARDING_CONFLICT ->
            R.string.error_onboarding_conflict
        else -> R.string.error_validation
    }

    is AppError.Configuration -> when (error.debugDetail) {
        com.pam.recap.core.result.AppErrorRules.GOOGLE_SSO_DISABLED ->
            R.string.error_google_sso_disabled
        com.pam.recap.core.result.AppErrorRules.GOOGLE_PLAY_SERVICES_UNAVAILABLE ->
            R.string.error_google_play_services_unavailable
        else -> R.string.error_configuration
    }

    else -> when (error.kind) {
        ErrorKind.NETWORK -> R.string.error_network
        ErrorKind.UNAUTHORIZED -> R.string.error_unauthorized
        ErrorKind.PERMISSION_REQUIRED -> R.string.error_permission_required
        ErrorKind.CONFIGURATION -> R.string.error_configuration
        ErrorKind.PARSING -> R.string.error_parsing
        ErrorKind.NOT_FOUND -> R.string.error_not_found
        ErrorKind.CONFLICT -> R.string.error_conflict
        ErrorKind.VALIDATION -> R.string.error_validation
        ErrorKind.RATE_LIMITED -> R.string.error_rate_limited
        ErrorKind.STORAGE -> R.string.error_storage
        ErrorKind.UNKNOWN -> R.string.error_unknown
    }
}
