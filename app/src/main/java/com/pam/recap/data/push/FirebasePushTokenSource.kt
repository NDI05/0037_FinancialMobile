package com.pam.recap.data.push

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.pam.recap.BuildConfig
import com.pam.recap.core.di.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * FCM token source with no compile-time Firebase configuration.
 *
 * Resolution order:
 * 1. An existing **default** [FirebaseApp] (for example one created by `FirebaseInitProvider` when
 *    a future `google-services.json` is present).
 * 2. A manually built [FirebaseOptions] from the four runtime BuildConfig values, only when all of
 *    them are nonblank.
 *
 * Anything else returns null. Failures are swallowed deliberately: push is optional and a missing
 * Firebase project, Play Services, or network must never block device registration or app startup.
 * The token is fetched on an IO dispatcher, never on the main thread, and is never cached here.
 */
@Singleton
class FirebasePushTokenSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val tokenProvider: FirebaseTokenProvider,
    private val optionsProvider: FirebaseOptionsProvider,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : PushTokenSource {

    override suspend fun token(): String? = withContext(ioDispatcher) {
        runCatching { resolveApp() }.getOrNull() ?: return@withContext null
        runCatching { tokenProvider.token() }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
    }

    private fun resolveApp(): FirebaseApp? {
        runCatching { FirebaseApp.getInstance() }.getOrNull()?.let { return it }
        val options = optionsProvider.options() ?: return null
        return FirebaseApp.initializeApp(context, options)
    }

    internal companion object {
        /**
         * Builds FirebaseOptions from runtime values. Any blank value means "not configured":
         * a partial config is never used to initialize Firebase.
         */
        internal fun optionsFromConfig(
            applicationId: String,
            projectId: String,
            apiKey: String,
            senderId: String,
        ): FirebaseOptions? {
            val fields = listOf(applicationId, projectId, apiKey, senderId).map { it.trim() }
            if (fields.any { it.isEmpty() }) return null
            return FirebaseOptions.Builder()
                .setApplicationId(fields[0])
                .setProjectId(fields[1])
                .setApiKey(fields[2])
                .setGcmSenderId(fields[3])
                .build()
        }
    }
}

/**
 * Runtime Firebase config seam. Production reads the four BuildConfig values populated by
 * `buildProperty(...)`; tests supply a deterministic value without touching Gradle properties.
 */
fun interface FirebaseOptionsProvider {
    fun options(): FirebaseOptions?
}

@Singleton
class BuildConfigFirebaseOptionsProvider @Inject constructor() : FirebaseOptionsProvider {
    override fun options(): FirebaseOptions? = FirebasePushTokenSource.optionsFromConfig(
        applicationId = BuildConfig.PAM_FIREBASE_APPLICATION_ID,
        projectId = BuildConfig.PAM_FIREBASE_PROJECT_ID,
        apiKey = BuildConfig.PAM_FIREBASE_API_KEY,
        senderId = BuildConfig.PAM_FIREBASE_SENDER_ID,
    )
}

/**
 * Injectable seam over the Firebase Messaging SDK so JVM/Robolectric tests never need a real
 * Firebase project, Play Services, or network. Production returns the SDK token or null.
 */
fun interface FirebaseTokenProvider {
    suspend fun token(): String?
}

@Singleton
class FirebaseMessagingTokenProvider @Inject constructor() : FirebaseTokenProvider {

    override suspend fun token(): String? = suspendCancellableCoroutine { continuation ->
        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { token ->
                if (continuation.isActive) continuation.resume(token.takeIf { it.isNotBlank() })
            }
            .addOnFailureListener {
                if (continuation.isActive) continuation.resume(null)
            }
            .addOnCanceledListener {
                if (continuation.isActive) continuation.cancel()
            }
    }
}
