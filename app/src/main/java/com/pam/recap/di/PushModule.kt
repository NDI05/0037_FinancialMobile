package com.pam.recap.di

import com.pam.recap.data.push.InstallationIdProvider
import com.pam.recap.data.push.NoOpPushTokenSource
import com.pam.recap.data.push.PushNotificationRepositoryImpl
import com.pam.recap.data.push.PushTokenSource
import com.pam.recap.data.push.SharedPreferencesInstallationId
import com.pam.recap.domain.repository.PushNotificationRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Push transport seam. The checked-in binding is intentionally no-op: no Firebase SDK and no
 * `google-services.json` are required, while the preference/device contract still runs. A Firebase
 * rollout replaces [NoOpPushTokenSource] with a token source; no screen or repository changes.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class PushModule {

    @Binds
    @Singleton
    abstract fun bindPushNotificationRepository(
        impl: PushNotificationRepositoryImpl,
    ): PushNotificationRepository

    @Binds
    @Singleton
    abstract fun bindPushTokenSource(impl: NoOpPushTokenSource): PushTokenSource

    @Binds
    @Singleton
    abstract fun bindInstallationIdProvider(
        impl: SharedPreferencesInstallationId,
    ): InstallationIdProvider
}
