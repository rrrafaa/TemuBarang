
package com.example.temubarang.features.claims.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.temubarang.core.supabase.SupabaseProvider
import com.example.temubarang.features.claims.model.ClaimUiState
import com.example.temubarang.features.claims.repository.ClaimRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ClaimsViewModel(
    private val repository: ClaimRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ClaimUiState())
    val uiState: StateFlow<ClaimUiState> = _uiState.asStateFlow()

    val userId: String?
        get() = repository.signedInUserId()

    fun loadClaims() {
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(isLoading = true, error = null)
            }

            try {
                val claims = repository.list()

                _uiState.update {
                    it.copy(claims = claims)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showError("Gagal memuat pengajuan klaim.", e)
            } finally {
                _uiState.update {
                    it.copy(isLoading = false)
                }
            }
        }
    }

    fun submitClaim(
        foundItemId: String,
        proofDescription: String,
        onSuccess: () -> Unit = {}
    ) {
        if (_uiState.value.isSaving) return

        if (foundItemId.isBlank()) {
            _uiState.update {
                it.copy(error = "Barang yang akan diklaim tidak valid.")
            }
            return
        }

        if (proofDescription.isBlank()) {
            _uiState.update {
                it.copy(error = "Keterangan bukti kepemilikan wajib diisi.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(isSaving = true, error = null, notice = null)
            }

            try {
                val created = repository.create(
                    foundItemId = foundItemId,
                    proofDescription = proofDescription
                )

                _uiState.update { state ->
                    state.copy(
                        claims = (listOf(created) + state.claims)
                            .distinctBy { it.id },
                        notice = "Pengajuan klaim berhasil dikirim."
                    )
                }

                onSuccess()

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showError("Pengajuan klaim gagal dikirim.", e)
            } finally {
                _uiState.update {
                    it.copy(isSaving = false)
                }
            }
        }
    }

    fun reviewClaim(
        claimId: String,
        approve: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        if (_uiState.value.isSaving) return

        if (claimId.isBlank()) {
            _uiState.update {
                it.copy(error = "Pengajuan klaim tidak valid.")
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(isSaving = true, error = null, notice = null)
            }

            try {
                repository.review(
                    claimId = claimId,
                    approve = approve
                )

                val updatedClaims = repository.list()

                _uiState.update {
                    it.copy(
                        claims = updatedClaims,
                        notice = if (approve) {
                            "Klaim berhasil disetujui."
                        } else {
                            "Klaim berhasil ditolak."
                        }
                    )
                }

                onSuccess()

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showError("Keputusan klaim gagal diproses.", e)
            } finally {
                _uiState.update {
                    it.copy(isSaving = false)
                }
            }
        }
    }

    fun clearMessages() {
        _uiState.update {
            it.copy(error = null, notice = null)
        }
    }

    private fun showError(message: String, e: Exception) {
        Log.e("TemuBarangClaims", message, e)

        val displayMessage = when (e) {
            is IllegalArgumentException, is IllegalStateException ->
                e.message ?: message

            else -> message
        }

        _uiState.update {
            it.copy(error = displayMessage)
        }
    }

    companion object {
        fun factory(app: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {

                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(
                    modelClass: Class<T>
                ): T {
                    require(
                        modelClass.isAssignableFrom(ClaimsViewModel::class.java)
                    )

                    return ClaimsViewModel(
                        ClaimRepository(SupabaseProvider.client)
                    ) as T
                }
            }
    }
}
