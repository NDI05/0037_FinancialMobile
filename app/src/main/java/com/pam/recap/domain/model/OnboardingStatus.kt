package com.pam.recap.domain.model

/** `GET /v1/onboarding/status`: whether Daftar is still required and how many banks exist. */
data class OnboardingStatus(
    val registrationRequired: Boolean,
    val bankCount: Int,
)
