
package com.example.temubarang.features.claims.model

data class ClaimUiState(
    val claims: List<Claim> = emptyList(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val error: String? = null,
    val notice: String? = null
)
