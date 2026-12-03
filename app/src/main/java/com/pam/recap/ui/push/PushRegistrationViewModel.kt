package com.pam.recap.ui.push

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.pam.recap.data.notification.TransactionNotificationSettings
import com.pam.recap.data.push.PushRegistrationCoordinator
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

/**
 * Re-registers an already opted-in install whenever the session gate becomes Ready. Each Ready
 * transition (including sign-in after sign-out, which revokes this install) re-syncs; the server
 * registration is idempotent. It is deliberately silent: push is a convenience and must never block
 * the app or surface a financial error.
 */
@HiltViewModel
class PushRegistrationViewModel @Inject constructor(
    private val settings: TransactionNotificationSettings,
    private val coordinator: PushRegistrationCoordinator,
) : ViewModel() {

    fun syncIfEnabled(ownerId: String) {
        if (!settings.isEnabled()) return
        viewModelScope.launch { coordinator.sync(ownerId, enabled = true) }
    }
}
