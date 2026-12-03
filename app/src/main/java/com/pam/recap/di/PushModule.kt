package com.pam.recap.di

import com.pam.recap.data.push.BuildConfigFirebaseOptionsProvider
import com.pam.recap.data.push.FirebaseMessagingTokenProvider
import com.pam.recap.data.push.FirebaseOptionsProvider
import com.pam.recap.data.push.FirebasePushTokenSource
import com.pam.recap.data.push.FirebaseTokenProvider
import com.pam.recap.data.push.InstallationIdProvider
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
 * Push transport seam.
 *
 * [FirebasePushTokenSource] is installed for every build. With no Firebase project/default app it
 * returns null, so devices register with `hasPushToken=false` exactly as before; when the four
 * `PAM_FIREBASE_*` runtime values (or a future `google-services.json`) are present it returns the
 * real FCM token. Tests replace [FirebaseTokenProvider] to avoid Firebase resources/network.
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
    abstract fun bindPushTokenSource(impl: FirebasePushTokenSource): PushTokenSource

    @Binds
    @Singleton
    abstract fun bindFirebaseTokenProvider(
        impl: FirebaseMessagingTokenProvider,
    ): FirebaseTokenProvider

    @Binds
    @Singleton
    abstract fun bindFirebaseOptionsProvider(
        impl: BuildConfigFirebaseOptionsProvider,
    ): FirebaseOptionsProvider

    @Binds
    @Singleton
    abstract fun bindInstallationIdProvider(
        impl: SharedPreferencesInstallationId,
    ): InstallationIdProvider
}
