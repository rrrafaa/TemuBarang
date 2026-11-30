
package com.example.temubarang.features.claims.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Model untuk membaca data klaim dari tabel public.claims.
 */
@Serializable
data class Claim(
    val id: String,

    @SerialName("found_item_id")
    val foundItemId: String,

    @SerialName("claimant_id")
    val claimantId: String,

    @SerialName("proof_description")
    val proofDescription: String,

    val status: String,

    @SerialName("created_at")
    val createdAt: String? = null,

    @SerialName("decided_by")
    val decidedBy: String? = null,

    @SerialName("decided_at")
    val decidedAt: String? = null
)

/**
 * Model untuk mengirim pengajuan klaim baru ke Supabase.
 */
@Serializable
data class NewClaim(
    @SerialName("found_item_id")
    val foundItemId: String,

    @SerialName("claimant_id")
    val claimantId: String,

    @SerialName("proof_description")
    val proofDescription: String,

    val status: String = "pending"
)

/**
 * Mengubah kode status menjadi teks yang ditampilkan di aplikasi.
 */
fun String.claimStatusLabel(): String {
    return when (this) {
        "pending" -> "Menunggu"
        "approved" -> "Disetujui"
        "rejected" -> "Ditolak"
        else -> this
    }
}
