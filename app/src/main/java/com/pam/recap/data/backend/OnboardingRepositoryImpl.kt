package com.pam.recap.data.backend

import com.pam.recap.core.result.AppError
import com.pam.recap.core.result.AppErrorRules
import com.pam.recap.core.result.Outcome
import com.pam.recap.domain.model.OnboardingStatus
import com.pam.recap.domain.repository.BackendSessionRepository
import com.pam.recap.domain.repository.BankImportSupport
import com.pam.recap.domain.repository.BankOption
import com.pam.recap.domain.repository.BankSelection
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
                        aliases = item.aliases,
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

    override suspend fun status(ownerId: String): Outcome<OnboardingStatus> =
        when (val result = backendSessions.me(ownerId)) {
            is Outcome.Success -> Outcome.Success(
                OnboardingStatus(
                    registrationRequired = result.value.requiresOnboarding,
                    bankCount = result.value.bankCount,
                ),
            )
            is Outcome.Failure -> result
        }

    override suspend fun complete(
        ownerId: String,
        selections: List<BankSelection>,
        gmailChoice: String?,
    ): Outcome<Unit> {
        // The contract permits exactly one of catalogId/customName per entry and a 1–80 character
        // custom name. Trim before sending; reject an invalid selection instead of silently
        // dropping it, so Daftar can show a field-level error and stay on the screen.
        val cleaned = mutableListOf<BankSelection>()
        selections.forEach { selection ->
            when (selection) {
                is BankSelection.Catalog -> {
                    val id = selection.catalogId.trim()
                    if (id.isNotEmpty()) cleaned += BankSelection.Catalog(id)
                }
                is BankSelection.Custom -> {
                    val name = selection.customName.trim()
                    if (name.isEmpty() || name.length > MAX_CUSTOM_BANK_NAME) {
                        return Outcome.Failure(
                            AppError.Validation(AppErrorRules.INVALID_BANK_SELECTION),
                        )
                    }
                    cleaned += BankSelection.Custom(name)
                }
            }
        }
        val distinct = cleaned.distinct()
        if (distinct.isEmpty()) {
            return Outcome.Failure(AppError.Validation(AppErrorRules.ONBOARDING_BANK_REQUIRED))
        }
        return when (val result = backendSessions.completeOnboarding(ownerId, distinct, gmailChoice)) {
            is Outcome.Success -> {
                sessions.setNeedsOnboarding(ownerId, false)
                Outcome.Success(Unit)
            }
            is Outcome.Failure -> result
        }
    }

    private companion object {
        const val MAX_CUSTOM_BANK_NAME = 80
    }
}
