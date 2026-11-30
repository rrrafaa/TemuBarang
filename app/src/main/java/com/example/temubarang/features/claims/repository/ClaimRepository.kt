
package com.example.temubarang.features.claims.repository

import com.example.temubarang.features.claims.model.Claim
import com.example.temubarang.features.claims.model.NewClaim
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put


class ClaimRepository(
    private val client: SupabaseClient
) {

    private companion object {
        const val TABLE = "claims"
    }

    fun signedInUserId(): String? =
        client.auth.currentUserOrNull()?.id

    private fun requireUserId(): String =
        signedInUserId()
            ?: throw IllegalStateException(
                "Sesi belum tersedia. Silakan login terlebih dahulu."
            )


    suspend fun list(): List<Claim> = withContext(Dispatchers.IO) {
        requireUserId()

        client.from(TABLE).select {
            order(
                column = "created_at",
                order = Order.DESCENDING
            )
        }.decodeList<Claim>()
    }


    suspend fun get(id: String): Claim = withContext(Dispatchers.IO) {
        requireUserId()

        client.from(TABLE).select {
            filter {
                eq("id", id)
            }
        }.decodeSingle<Claim>()
    }


    suspend fun create(
        foundItemId: String,
        proofDescription: String
    ): Claim = withContext(Dispatchers.IO) {

        val userId = requireUserId()
        val cleanProof = proofDescription.trim()

        require(foundItemId.isNotBlank()) {
            "Barang yang akan diklaim tidak valid."
        }

        require(cleanProof.isNotBlank()) {
            "Keterangan bukti kepemilikan wajib diisi."
        }

        val inserted = client.from(TABLE).insert(
            NewClaim(
                foundItemId = foundItemId,
                claimantId = userId,
                proofDescription = cleanProof,
                status = "pending"
            )
        ) {
            select()
        }.decodeList<Claim>().singleOrNull()

        check(inserted != null) {
            "Pengajuan klaim gagal disimpan. Periksa koneksi dan izin database."
        }

        inserted
    }


    suspend fun review(
        claimId: String,
        approve: Boolean
    ) = withContext(Dispatchers.IO) {

        requireUserId()

        require(claimId.isNotBlank()) {
            "ID pengajuan klaim tidak valid."
        }

        client.postgrest.rpc(
            "review_found_claim",
            buildJsonObject {
                put("p_claim_id", claimId)
                put("p_approve", approve)
            }
        )
    }
}
