package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.PublicRosterEntry
import com.example.data.model.Registration
import com.example.data.model.RegistrationStatus
import com.example.data.model.RoomCredentials
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
import com.example.ui.GuildUiState
import com.example.ui.TournamentFilter
import com.example.ui.components.ModeBadge
import com.example.ui.components.RegistrationStatusPill
import com.example.ui.components.RoomCredentialBox
import com.example.ui.components.TournamentStatusPill
import com.example.ui.filterTournaments
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GunmetalBorder
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.ui.util.GuildContactConfig
import com.example.ui.util.openWhatsAppSupport

@Composable
fun TournamentsScreen(
    uiState: GuildUiState,
    selectedFilter: TournamentFilter,
    onFilterSelected: (TournamentFilter) -> Unit,
    onRegisterClick: (Tournament) -> Unit,
    onLobbyClick: (Tournament) -> Unit,
    onCreateLobbyClick: () -> Unit = {},
    onDeleteLobbyClick: (Tournament) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val filteredList = remember(uiState.tournaments, selectedFilter) {
        filterTournaments(uiState.tournaments, selectedFilter)
    }
    var deleteTarget by remember { mutableStateOf<Tournament?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TournamentFilter.entries.forEach { filter ->
                    val isSelected = filter == selectedFilter
                    FilterChip(
                        selected = isSelected,
                        onClick = { onFilterSelected(filter) },
                        label = {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CrimsonContainer,
                            selectedLabelColor = GoldBright,
                            containerColor = CarbonSurface,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = GunmetalBorder,
                            selectedBorderColor = CrimsonPrimary
                        ),
                        modifier = Modifier.testTag("filter_${filter.name.lowercase()}")
                    )
                }
            }

            if (filteredList.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = GoldPrimary,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "No lobbies match this filter",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (uiState.tournaments.isEmpty()) {
                            "No tournaments created yet. Guild Admins can add Solo, Duo & Squad rooms anytime."
                        } else {
                            "Switch back to All to inspect Solo, Duo & Squad Free Fire tournaments."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    if (uiState.isAdmin) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onCreateLobbyClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonAccent,
                                contentColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("tournaments_empty_create_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "CREATE SOLO / DUO / SQUAD",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = if (uiState.isAdmin) 88.dp else 16.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredList, key = { it.id }) { tournament ->
                        val myReg = uiState.registrations.firstOrNull {
                            it.tournamentId == tournament.id && it.userId == uiState.currentUserId
                        }
                        TournamentDetailCard(
                            tournament = tournament,
                            myRegistration = myReg,
                            onRegisterClick = { onRegisterClick(tournament) },
                            onLobbyClick = { onLobbyClick(tournament) },
                            onDeleteClick = if (uiState.isAdmin) {
                                { deleteTarget = tournament }
                            } else null
                        )
                    }
                }
            }
        }

        if (uiState.isAdmin) {
            ExtendedFloatingActionButton(
                onClick = onCreateLobbyClick,
                containerColor = CrimsonAccent,
                contentColor = GoldBright,
                shape = RoundedCornerShape(14.dp),
                icon = {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Create Lobby",
                        tint = GoldBright
                    )
                },
                text = {
                    Text(
                        text = "Create Lobby",
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldBright
                    )
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("tournaments_create_lobby_btn")
            )
        }
        val pendingDelete = deleteTarget
        if (uiState.isAdmin && pendingDelete != null) {
            AlertDialog(
                onDismissRequest = { deleteTarget = null },
                containerColor = CarbonSurface,
                titleContentColor = GoldBright,
                textContentColor = TextSecondary,
                title = {
                    Text(
                        text = "Delete Lobby?",
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                text = {
                    Text(
                        text = "Remove \"${pendingDelete.title}\" (${pendingDelete.tournamentMode.label}) and its room credentials?",
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onDeleteLobbyClick(pendingDelete)
                            deleteTarget = null
                        },
                        modifier = Modifier.testTag("confirm_delete_lobby_btn")
                    ) {
                        Text(
                            text = "DELETE LOBBY",
                            style = MaterialTheme.typography.labelLarge,
                            color = CrimsonAccent
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { deleteTarget = null }) {
                        Text(
                            text = "CANCEL",
                            style = MaterialTheme.typography.labelLarge,
                            color = GoldBright
                        )
                    }
                }
            )
        }
    }
}

@Composable
private fun TournamentDetailCard(
    tournament: Tournament,
    myRegistration: Registration?,
    onRegisterClick: () -> Unit,
    onLobbyClick: () -> Unit,
    onDeleteClick: (() -> Unit)? = null
) {
    val progress = (tournament.approvedCount.toFloat() / tournament.maxSlots.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val isCompleted = tournament.tournamentStatus == TournamentStatus.COMPLETED
    val canRegister = !isCompleted && (myRegistration == null || myRegistration.registrationStatus == RegistrationStatus.REJECTED)

    Card(
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        border = BorderStroke(
            1.dp,
            if (tournament.tournamentStatus == TournamentStatus.LIVE) CrimsonPrimary.copy(alpha = 0.7f) else GunmetalBorder
        ),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ModeBadge(mode = tournament.tournamentMode)
                    TournamentStatusPill(status = tournament.tournamentStatus)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = GoldContainer,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "${tournament.totalPrizePoints} Pts Pool",
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldBright,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (onDeleteClick != null) {
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("tournaments_delete_lobby_${tournament.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Delete Lobby",
                                tint = CrimsonAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = tournament.title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Map,
                        contentDescription = "Map",
                        tint = GoldPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = tournament.mapName,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = "Schedule",
                        tint = CrimsonPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = tournament.scheduleLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Surface(
                color = GunmetalElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, GunmetalBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val entryText = tournament.entryLabel.ifBlank { "FREE" }
                    PrizeStatItem("Entry", entryText, EmeraldSuccess)
                    PrizeStatItem("Kill Bonus", "+${tournament.killPoints} Pts", CrimsonPrimary)
                    PrizeStatItem("1st Place", "${tournament.firstPrizePoints} Pts", GoldBright)
                    PrizeStatItem("2nd / 3rd", "${tournament.secondPrizePoints}/${tournament.thirdPrizePoints}", TextPrimary)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MilitaryTech,
                        contentDescription = "Winner Badge",
                        tint = GoldBright,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Badge: ${tournament.winnerBadge}",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldBright
                    )
                }
                if (myRegistration != null) {
                    RegistrationStatusPill(status = myRegistration.registrationStatus)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Approved Slots: ${tournament.approvedCount} / ${tournament.maxSlots}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = if (tournament.roomPublished) "Room ID Published" else "Open for Registration",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (tournament.roomPublished) GoldBright else TextMuted
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    color = CrimsonPrimary,
                    trackColor = GunmetalElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (canRegister) {
                    Button(
                        onClick = onRegisterClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonAccent,
                            contentColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("register_btn_${tournament.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.HowToReg,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                myRegistration != null -> "RE-REGISTER"
                                tournament.tournamentMode == TournamentMode.SQUAD -> "REGISTER SQUAD"
                                tournament.tournamentMode == TournamentMode.DUO -> "REGISTER DUO"
                                else -> "REGISTER SOLO"
                            },
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                OutlinedButton(
                    onClick = onLobbyClick,
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldBright),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("lobby_btn_${tournament.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "LOBBY & ROSTER",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun PrizeStatItem(
    label: String,
    value: String,
    valueColor: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            color = valueColor
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistrationBottomSheet(
    tournament: Tournament,
    onDismiss: () -> Unit,
    onSubmit: (
        playerIgn: String,
        playerUid: String,
        partnerIgn: String,
        partnerUid: String,
        squadMember3Ign: String,
        squadMember3Uid: String,
        squadMember4Ign: String,
        squadMember4Uid: String,
        squadNote: String,
        onError: (String) -> Unit
    ) -> Unit,
    defaultPlayerIgn: String = "",
    defaultPlayerUid: String = ""
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current

    var playerIgn by rememberSaveable(tournament.id) { mutableStateOf(defaultPlayerIgn) }
    var playerUid by rememberSaveable(tournament.id) { mutableStateOf(defaultPlayerUid) }
    var partnerIgn by rememberSaveable { mutableStateOf("") }
    var partnerUid by rememberSaveable { mutableStateOf("") }
    var squadMember3Ign by rememberSaveable { mutableStateOf("") }
    var squadMember3Uid by rememberSaveable { mutableStateOf("") }
    var squadMember4Ign by rememberSaveable { mutableStateOf("") }
    var squadMember4Uid by rememberSaveable { mutableStateOf("") }
    var squadNote by rememberSaveable { mutableStateOf("") }
    var errorText by rememberSaveable { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CarbonSurface,
        contentColor = TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModeBadge(mode = tournament.tournamentMode)
                Text(
                    text = tournament.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                color = GoldContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "FREE ENTRY • +${tournament.killPoints} PTS / Verified Kill",
                        style = MaterialTheme.typography.labelLarge,
                        color = GoldBright
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "1st Place earns ${tournament.firstPrizePoints} Pts & the ${tournament.winnerBadge} badge. Room credentials unlock after Admin approval.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            OutlinedTextField(
                value = playerIgn,
                onValueChange = {
                    playerIgn = it
                    errorText = null
                },
                label = { Text("Player Free Fire IGN") },
                placeholder = { Text("e.g., MHxFALCON") },
                singleLine = true,
                colors = guildTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_player_ign")
            )

            OutlinedTextField(
                value = playerUid,
                onValueChange = { input ->
                    if (input.length <= 12 && input.all { it.isDigit() }) {
                        playerUid = input
                        errorText = null
                    }
                },
                label = { Text("Free Fire UID (8–12 digits)") },
                placeholder = { Text("e.g., 2481904593") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = guildTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_player_uid")
            )

            val needsPartner = tournament.tournamentMode == TournamentMode.DUO ||
                tournament.tournamentMode == TournamentMode.SQUAD
            if (needsPartner) {
                val isSquad = tournament.tournamentMode == TournamentMode.SQUAD
                OutlinedTextField(
                    value = partnerIgn,
                    onValueChange = {
                        partnerIgn = it
                        errorText = null
                    },
                    label = { Text(if (isSquad) "Player 2 Free Fire IGN" else "Duo Partner IGN") },
                    placeholder = { Text("e.g., MHxBLAZE") },
                    singleLine = true,
                    colors = guildTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reg_partner_ign")
                )

                OutlinedTextField(
                    value = partnerUid,
                    onValueChange = { input ->
                        if (input.length <= 12 && input.all { it.isDigit() }) {
                            partnerUid = input
                            errorText = null
                        }
                    },
                    label = { Text(if (isSquad) "Player 2 Free Fire UID" else "Duo Partner Free Fire UID") },
                    placeholder = { Text("e.g., 4491827911") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = guildTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reg_partner_uid")
                )
            }

            if (tournament.tournamentMode == TournamentMode.SQUAD) {
                OutlinedTextField(
                    value = squadMember3Ign,
                    onValueChange = {
                        squadMember3Ign = it
                        errorText = null
                    },
                    label = { Text("Player 3 Free Fire IGN") },
                    placeholder = { Text("e.g., MHxVORTEX") },
                    singleLine = true,
                    colors = guildTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reg_member3_ign")
                )

                OutlinedTextField(
                    value = squadMember3Uid,
                    onValueChange = { input ->
                        if (input.length <= 12 && input.all { it.isDigit() }) {
                            squadMember3Uid = input
                            errorText = null
                        }
                    },
                    label = { Text("Player 3 Free Fire UID") },
                    placeholder = { Text("e.g., 5591827364") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = guildTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reg_member3_uid")
                )

                OutlinedTextField(
                    value = squadMember4Ign,
                    onValueChange = {
                        squadMember4Ign = it
                        errorText = null
                    },
                    label = { Text("Player 4 Free Fire IGN") },
                    placeholder = { Text("e.g., MHxSTORM") },
                    singleLine = true,
                    colors = guildTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reg_member4_ign")
                )

                OutlinedTextField(
                    value = squadMember4Uid,
                    onValueChange = { input ->
                        if (input.length <= 12 && input.all { it.isDigit() }) {
                            squadMember4Uid = input
                            errorText = null
                        }
                    },
                    label = { Text("Player 4 Free Fire UID") },
                    placeholder = { Text("e.g., 6691827365") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = guildTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reg_member4_uid")
                )
            }

            OutlinedTextField(
                value = squadNote,
                onValueChange = { squadNote = it.take(120) },
                label = { Text("Guild / Squad Note (Optional)") },
                placeholder = { Text("e.g., MH^LEGACY Roster A") },
                singleLine = true,
                colors = guildTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reg_squad_note")
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = GoldPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Privacy: Your UID is masked on public rosters and visible only to you & Guild Admins.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }

            if (errorText != null) {
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = CrimsonPrimary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        openWhatsAppSupport(
                            context,
                            GuildContactConfig.WHATSAPP_PRIMARY_DIGITS,
                            "Hi MH^LEGACY GUILD Admin, I registered for ${tournament.title} (${tournament.tournamentMode.label}). IGN: $playerIgn"
                        )
                    },
                    border = BorderStroke(1.dp, GunmetalBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldBright),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(
                        text = "WHATSAPP ADMIN",
                        style = MaterialTheme.typography.labelMedium
                    )
                }

                Button(
                    onClick = {
                        onSubmit(
                            playerIgn,
                            playerUid,
                            partnerIgn,
                            partnerUid,
                            squadMember3Ign,
                            squadMember3Uid,
                            squadMember4Ign,
                            squadMember4Uid,
                            squadNote
                        ) { err -> errorText = err }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonAccent,
                        contentColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("reg_submit_btn")
                ) {
                    Text(
                        text = "SUBMIT ENTRY",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentLobbySheet(
    tournament: Tournament,
    roster: List<PublicRosterEntry>,
    roomCredentials: RoomCredentials?,
    myRegistration: Registration?,
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onRegisterClick: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isApproved = myRegistration?.registrationStatus == RegistrationStatus.APPROVED
    val canViewCredentials = isAdmin || isApproved
    val showCreds = canViewCredentials &&
        roomCredentials != null &&
        (roomCredentials.published || isAdmin) &&
        roomCredentials.roomId.isNotBlank() &&
        roomCredentials.roomPassword.isNotBlank()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CarbonSurface,
        contentColor = TextPrimary
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ModeBadge(mode = tournament.tournamentMode)
                    TournamentStatusPill(status = tournament.tournamentStatus)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = tournament.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary
                )
                val entryText = tournament.entryLabel.ifBlank { "FREE" }
                Text(
                    text = "${tournament.mapName} • ${tournament.scheduleLabel} • $entryText • +${tournament.killPoints} Pts/Kill",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            if (myRegistration != null) {
                item {
                    Surface(
                        color = GunmetalElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "YOUR ENTRY STATUS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldPrimary
                                )
                                val myMemberNames = listOf(
                                    myRegistration.playerIgn,
                                    myRegistration.partnerIgn,
                                    myRegistration.squadMember3Ign,
                                    myRegistration.squadMember4Ign
                                ).filter { it.isNotBlank() }
                                Text(
                                    text = formatTeamIgnLine(myMemberNames),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                            }
                            RegistrationStatusPill(status = myRegistration.registrationStatus)
                        }
                    }
                }
            }

            item {
                val lockedReason = when {
                    !canViewCredentials -> "Register and get Admin approval to unlock protected Room ID & Password credentials."
                    roomCredentials == null || !roomCredentials.published -> "Admin has not published room credentials for this lobby yet."
                    else -> "Room credentials locked."
                }
                RoomCredentialBox(
                    roomId = roomCredentials?.roomId.orEmpty(),
                    roomPassword = roomCredentials?.roomPassword.orEmpty(),
                    isPublished = showCreds,
                    lockedSubtitle = lockedReason
                )
            }

            item {
                HorizontalDivider(color = GunmetalBorder)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "APPROVED ROSTER (${roster.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldBright
                    )
                    Text(
                        text = "UIDs Masked",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }

            if (roster.isEmpty()) {
                item {
                    Text(
                        text = "No approved players on the public roster yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            } else {
                items(roster, key = { "lobby_roster_${it.id}" }) { entry ->
                    Surface(
                        color = GunmetalElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, GunmetalBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val rosterMembers = listOf(
                                    entry.playerIgn,
                                    entry.partnerIgn,
                                    entry.squadMember3Ign,
                                    entry.squadMember4Ign
                                ).filter { it.isNotBlank() }
                                val rosterUids = listOf(
                                    entry.maskedUid,
                                    entry.partnerMaskedUid,
                                    entry.squadMember3MaskedUid,
                                    entry.squadMember4MaskedUid
                                ).filter { it.isNotBlank() }
                                Text(
                                    text = formatTeamIgnLine(rosterMembers),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "UID ${rosterUids.joinToString(" • ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            RegistrationStatusPill(status = RegistrationStatus.APPROVED)
                        }
                    }
                }
            }

            if (tournament.tournamentStatus != TournamentStatus.COMPLETED &&
                (myRegistration == null || myRegistration.registrationStatus == RegistrationStatus.REJECTED)
            ) {
                item {
                    Button(
                        onClick = onRegisterClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonAccent,
                            contentColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = if (myRegistration != null) "RE-REGISTER FOR THIS LOBBY" else "REGISTER FOR THIS LOBBY",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

private fun formatTeamIgnLine(members: List<String>): String = when {
    members.size <= 1 -> members.firstOrNull().orEmpty()
    members.size == 2 -> "${members[0]} & ${members[1]}"
    else -> members.joinToString(" • ")
}

@Composable
fun guildTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = GoldPrimary,
    unfocusedBorderColor = GunmetalBorder,
    focusedLabelColor = GoldBright,
    unfocusedLabelColor = TextSecondary,
    cursorColor = GoldBright,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    focusedPlaceholderColor = TextMuted,
    unfocusedPlaceholderColor = TextMuted
)
