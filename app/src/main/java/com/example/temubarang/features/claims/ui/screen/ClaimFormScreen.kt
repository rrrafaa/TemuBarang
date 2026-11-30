
package com.example.temubarang.features.claims.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.temubarang.features.claims.viewmodel.ClaimsViewModel
import com.example.temubarang.features.found.viewmodel.FoundItemsViewModel
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

@Composable
fun ClaimFormScreen(
    claimsViewModel: ClaimsViewModel,
    foundViewModel: FoundItemsViewModel,
    foundItemId: String,
    onBack: () -> Unit,
    onSubmitted: () -> Unit
) {
    val claimState by claimsViewModel.uiState.collectAsState()
    val foundState by foundViewModel.uiState.collectAsState()

    var proofDescription by rememberSaveable(foundItemId) {
        mutableStateOf("")
    }

    // Memuat detail barang yang akan diklaim.
    LaunchedEffect(foundItemId) {
        claimsViewModel.clearMessages()
        foundViewModel.load(foundItemId)
    }

    // Mengambil data barang berdasarkan ID.
    val item = foundState.detail?.takeIf {
        it.id == foundItemId
    } ?: foundState.items.firstOrNull {
        it.id == foundItemId
    }

    // Klaim hanya diperbolehkan atas barang milik pengguna lain
    // yang masih berstatus open.
    val canClaim = item != null &&
            item.reporterId != claimsViewModel.userId &&
            item.status == "open"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {

        // Header halaman.
        TextButton(onClick = onBack) {
            Text("← Kembali")
        }

        Text(
            text = "Ajukan Klaim Kepemilikan",
            style = MaterialTheme.typography.headlineSmall
        )

        Text(
            text = "Lengkapi keterangan untuk membuktikan bahwa barang " +
                    "yang ditemukan tersebut merupakan milikmu.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        HorizontalDivider()

        // Ringkasan barang yang akan diklaim.
        Text(
            text = "Barang yang Diklaim",
            style = MaterialTheme.typography.titleMedium
        )

        when {
            foundState.isLoadingDetail && item == null -> {
                CircularProgressIndicator()
            }

            item == null -> {
                Text(
                    text = "Data barang tidak ditemukan. " +
                            "Silakan kembali dan pilih barang lain.",
                    color = MaterialTheme.colorScheme.error
                )
            }

            else -> {
                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleLarge
                        )

                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodyMedium
                        )

                        Text(
                            text = "Lokasi ditemukan: ${item.foundLocation}",
                            style = MaterialTheme.typography.bodySmall
                        )

                        Text(
                            text = "Tanggal ditemukan: ${item.foundAt}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        // Form bukti kepemilikan.
        Text(
            text = "Keterangan Bukti Kepemilikan *",
            style = MaterialTheme.typography.titleMedium
        )

        OutlinedTextField(
            value = proofDescription,
            onValueChange = {
                proofDescription = it
                claimsViewModel.clearMessages()
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = canClaim && !claimState.isSaving,
            placeholder = {
                Text(
                    "Contoh: Barang memiliki goresan kecil " +
                            "di bagian belakang dan stiker khusus."
                )
            },
            minLines = 5,
            maxLines = 8,
            supportingText = {
                Text(
                    "${proofDescription.length} karakter"
                )
            }
        )

        Text(
            text = "Tips: Jelaskan ciri khusus barang yang tidak " +
                    "dicantumkan pada laporan publik. Hindari hanya " +
                    "mengulang informasi yang sudah terlihat.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Pesan error.
        if (claimState.error != null) {
            Text(
                text = claimState.error.orEmpty(),
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        // Tombol pengiriman.
        Button(
            onClick = {
                claimsViewModel.submitClaim(
                    foundItemId = foundItemId,
                    proofDescription = proofDescription
                ) {
                    onSubmitted()
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = canClaim &&
                    proofDescription.isNotBlank() &&
                    !claimState.isSaving
        ) {
            if (claimState.isSaving) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(8.dp))
            }

            Text(
                if (claimState.isSaving) {
                    "Mengirim..."
                } else {
                    "Kirim Pengajuan"
                }
            )
        }

        if (item != null && !canClaim) {
            Text(
                text = "Barang ini tidak dapat diajukan klaim.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
