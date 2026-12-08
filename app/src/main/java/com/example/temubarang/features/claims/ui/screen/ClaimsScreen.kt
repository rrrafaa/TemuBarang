
package com.example.temubarang.features.claims.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.temubarang.features.claims.model.claimStatusLabel
import com.example.temubarang.features.claims.viewmodel.ClaimsViewModel
import com.example.temubarang.features.found.viewmodel.FoundItemsViewModel
import com.example.temubarang.features.found.ui.component.FoundMessage
import com.example.temubarang.ui.component.AppPage

@Composable
fun ClaimsScreen(
    viewModel: ClaimsViewModel,
    foundViewModel: FoundItemsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val foundState by foundViewModel.uiState.collectAsState()

    var selectedTab by rememberSaveable {
        mutableIntStateOf(0)
    }

    // ID pengguna yang sedang login.
    val userId = viewModel.userId

    // Daftar klaim yang diajukan pengguna.
    val myClaims = state.claims.filter {
        it.claimantId == userId
    }

    // Cari laporan barang ditemukan milik pengguna.
    val ownedFoundIds = foundState.items
        .filter { it.reporterId == userId }
        .map { it.id }
        .toSet()

    // Daftar klaim yang masuk atas laporan pengguna.
    val incomingClaims = state.claims.filter {
        it.foundItemId in ownedFoundIds
    }

    // Tentukan daftar yang sedang ditampilkan.
    val visibleClaims = if (selectedTab == 0) {
        myClaims
    } else {
        incomingClaims
    }

    // Dialog konfirmasi keputusan.
    var pendingDecision by remember {
        mutableStateOf<Pair<String, Boolean>?>(null)
    }

    LaunchedEffect(Unit) {
        viewModel.loadClaims()
        foundViewModel.refresh()
    }

    // Dialog menerima atau menolak klaim.
    pendingDecision?.let { decision ->
        AlertDialog(
            onDismissRequest = {
                if (!state.isSaving) pendingDecision = null
            },
            title = {
                Text(
                    if (decision.second) {
                        "Terima klaim?"
                    } else {
                        "Tolak klaim?"
                    }
                )
            },
            text = {
                Text(
                    if (decision.second) {
                        "Apakah kamu yakin ingin menyetujui klaim ini?"
                    } else {
                        "Apakah kamu yakin ingin menolak klaim ini?"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !state.isSaving,
                    onClick = {
                        pendingDecision = null
                        viewModel.reviewClaim(
                            claimId = decision.first,
                            approve = decision.second
                        ) {
                            if (decision.second) {
                                foundViewModel.refresh()
                            }
                        }
                    }
                ) {
                    Text("Ya, Lanjutkan")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !state.isSaving,
                    onClick = {
                        pendingDecision = null
                    }
                ) {
                    Text("Batal")
                }
            }
        )
    }

    AppPage(
        title = "Klaim Kepemilikan",
        onBack = onBack,
        onRefresh = {
            viewModel.loadClaims()
            foundViewModel.refresh()
        },
        refreshing = state.isLoading || foundState.isLoading,
        enabled = !state.isSaving
    ) {
        Column(Modifier.fillMaxSize()) {

            TabRow(selectedTabIndex = selectedTab) {

                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Klaim Saya") }
                )

                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Klaim Masuk") }
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                FoundMessage(state.error)
                FoundMessage(state.notice, isError = false)

                if (state.isLoading && state.claims.isEmpty()) {

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }

                } else if (visibleClaims.isEmpty()) {

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (selectedTab == 0) {
                                "Kamu belum mengajukan klaim."
                            } else {
                                "Belum ada klaim masuk atas laporanmu."
                            },
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                } else {

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {

                        items(
                            items = visibleClaims,
                            key = { it.id }
                        ) { claim ->

                            val foundItem = foundState.items
                                .firstOrNull {
                                    it.id == claim.foundItemId
                                }

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                elevation = CardDefaults.cardElevation(
                                    defaultElevation = 2.dp
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {

                                    Text(
                                        foundItem?.title
                                            ?: "Barang ditemukan",
                                        style = MaterialTheme.typography.titleMedium
                                    )

                                    Text(
                                        if (selectedTab == 0) {
                                            "Pengajuan saya"
                                        } else {
                                            "Klaim atas laporan saya"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )

                                    Text(
                                        "Keterangan pembuktian:",
                                        style = MaterialTheme.typography.labelMedium
                                    )

                                    Text(
                                        claim.proofDescription,
                                        style = MaterialTheme.typography.bodyMedium
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "Status: ${claim.status.claimStatusLabel()}",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }

                                    if (
                                        selectedTab == 1 &&
                                        claim.status == "pending"
                                    ) {
                                        HorizontalDivider()

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {

                                            OutlinedButton(
                                                modifier = Modifier.weight(1f),
                                                enabled = !state.isSaving,
                                                onClick = {
                                                    pendingDecision =
                                                        claim.id to false
                                                }
                                            ) {
                                                Text("Tolak")
                                            }

                                            Button(
                                                modifier = Modifier.weight(1f),
                                                enabled = !state.isSaving,
                                                onClick = {
                                                    pendingDecision =
                                                        claim.id to true
                                                }
                                            ) {
                                                Text("Terima")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
