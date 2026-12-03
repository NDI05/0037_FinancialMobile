package com.pam.recap.data.backend

import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.Outcome
import com.pam.recap.domain.repository.BackendSessionRepository
import com.pam.recap.domain.repository.BankImportSupport
import com.pam.recap.domain.repository.BankOption
import com.pam.recap.domain.repository.OnboardingRepository
import com.pam.recap.domain.repository.SessionRepository
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Daftar onboarding against the v0.3 backend.
 *
 * The catalog is read with the restricted onboarding token; completion upgrades that same session
 * to a full-scope token (the backend leaves the refresh family untouched). Only after both the
 * server commit and the local token swap succeed is the Daftar gate cleared, so a failed call can
 * never leave the app claiming onboarding is done.
 */
@Singleton
class OnboardingRepositoryImpl @Inject constructor(
    private val api: PamApiClient,
    private val backendSessions: BackendSessionRepository,
    private val sessions: SessionRepository,
) : OnboardingRepository {

    override suspend fun catalog(ownerId: String): Outcome<List<BankOption>> =
        when (val result = api.bankCatalog(ownerId)) {
            is Outcome.Success -> Outcome.Success(
                result.value.items.map { item ->
                    BankOption(
                        id = item.id,
                        displayName = item.displayName,
                        stableCode = item.stableCode,
                        catalogId = item.id,
                        isActive = item.active,
                        importSupport = BankImportSupport(
                            manual = item.importSupport.manual,
                            qris = item.importSupport.qris,
                            transfer = item.importSupport.transfer,
                            biFast = item.importSupport.biFast,
                        ),
                    )
                },
            )
            is Outcome.Failure -> result
        }

    override suspend fun complete(ownerId: String, catalogIds: List<String>): Outcome<Unit> {
        val distinct = catalogIds.map(String::trim).filter(String::isNotEmpty).distinct()
        if (distinct.isEmpty()) {
            return Outcome.Failure(AppError.Validation("onboarding_bank_required"))
        }
        return when (val result = backendSessions.completeOnboarding(ownerId, distinct)) {
            is Outcome.Success -> {
                sessions.setNeedsOnboarding(ownerId, false)
                Outcome.Success(Unit)
            }
            is Outcome.Failure -> result
        }
    }
}
