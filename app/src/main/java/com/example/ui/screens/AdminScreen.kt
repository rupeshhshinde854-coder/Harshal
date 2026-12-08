package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AlertAudience
import com.example.data.model.Registration
import com.example.data.model.RegistrationStatus
import com.example.data.model.RoomAlert
import com.example.data.model.RoomCredentials
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
import com.example.data.model.maskFreeFireUid
import com.example.ui.AdminSubTab
import com.example.ui.GuildUiState
import com.example.ui.components.ModeBadge
import com.example.ui.components.RegistrationStatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmeraldContainer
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
import com.example.ui.util.RoomNotificationHelper
import com.example.ui.util.openWhatsAppSupport
import com.example.ui.util.shareRoomAlertToWhatsApp

@Composable
fun AdminScreen(
    uiState: GuildUiState,
    selectedSubTab: AdminSubTab,
    selectedRegFilter: RegistrationStatus,
    activeRoomCredentials: RoomCredentials?,
    onSelectRoomTournament: (String) -> Unit,
    onSubTabSelected: (AdminSubTab) -> Unit,
    onRegFilterSelected: (RegistrationStatus) -> Unit,
    onApproveRegistration: (Registration) -> Unit,
    onRejectRegistration: (Registration) -> Unit,
    onSaveRoomCredentials: (String, String, String, Boolean, Boolean) -> Unit,
    onSendRoomAlert: (
        tournament: Tournament,
        title: String,
        message: String,
        roomId: String,
        roomPassword: String,
        audience: AlertAudience
    ) -> Unit,
    onCreateTournament: (
        title: String,
        mode: TournamentMode,
        mapName: String,
        scheduleLabel: String,
        entryLabel: String,
        roomId: String,
        roomPassword: String,
        publishRoomNow: Boolean,
        firstPrizePoints: Long,
        secondPrizePoints: Long,
        thirdPrizePoints: Long,
        killPoints: Long,
        winnerBadge: String,
        maxSlots: Long,
        onSuccess: () -> Unit
    ) -> Unit,
    onPublishMatchResult: (
        tournament: Tournament,
        winnerIgn: String,
        winnerUid: String,
        winnerPoints: Long,
        winnerBadge: String,
        topFraggerIgn: String,
        topFraggerKills: Long,
        runnerUpIgn: String,
        thirdPlaceIgn: String,
        onSuccess: () -> Unit
    ) -> Unit,
    onDeleteTournament: (Tournament) -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBlack)
    ) {
        Surface(
            color = CarbonSurface,
            border = BorderStroke(1.dp, CrimsonPrimary.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = "Verified Admin Console",
                            tint = GoldBright,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "OWNER • ADMIN CONSOLE",
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldBright
                        )
                    }
                    Surface(
                        color = EmeraldContainer,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "OWNER LIVE",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldSuccess,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = "Owner Admin Panel — create or delete Solo/Duo/Squad lobbies, manage Room IDs & approve players.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminMiniStat("Pending", uiState.pendingApprovalsCount.toString(), AmberWarning, Modifier.weight(1f))
                    AdminMiniStat("Approved", uiState.approvedPlayersCount.toString(), EmeraldSuccess, Modifier.weight(1f))
                    AdminMiniStat("Live Rooms", uiState.publishedRoomsCount.toString(), GoldBright, Modifier.weight(1f))
                }
            }
        }

        TabRow(
            selectedTabIndex = selectedSubTab.ordinal,
            containerColor = CarbonSurface,
            contentColor = GoldBright,
            indicator = { tabPositions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedSubTab.ordinal]),
                    color = CrimsonPrimary
                )
            }
        ) {
            AdminSubTab.entries.forEach { tab ->
                val selected = tab == selectedSubTab
                Tab(
                    selected = selected,
                    onClick = { onSubTabSelected(tab) },
                    text = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = if (selected) GoldBright else TextSecondary
                        )
                    },
                    modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}")
                )
            }
        }

        when (selectedSubTab) {
            AdminSubTab.APPROVALS -> AdminApprovalsPane(
                tournaments = uiState.tournaments,
                registrations = uiState.registrations,
                selectedFilter = selectedRegFilter,
                onFilterSelected = onRegFilterSelected,
                onApprove = onApproveRegistration,
                onReject = onRejectRegistration
            )
            AdminSubTab.ROOMS -> AdminRoomsPane(
                tournaments = uiState.tournaments,
                registrations = uiState.registrations,
                roomAlerts = uiState.roomAlerts,
                activeRoomCredentials = activeRoomCredentials,
                onSelectRoomTournament = onSelectRoomTournament,
                onSaveRoom = onSaveRoomCredentials,
                onSendRoomAlert = onSendRoomAlert
            )
            AdminSubTab.TOURNAMENTS -> AdminLobbiesAndResultsPane(
                tournaments = uiState.tournaments,
                onCreateTournament = onCreateTournament,
                onPublishResult = onPublishMatchResult,
                onDeleteTournament = onDeleteTournament
            )
        }
    }
}

@Composable
private fun AdminMiniStat(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = GunmetalElevated,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, GunmetalBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}

@Composable
private fun AdminApprovalsPane(
    tournaments: List<Tournament>,
    registrations: List<Registration>,
    selectedFilter: RegistrationStatus,
    onFilterSelected: (RegistrationStatus) -> Unit,
    onApprove: (Registration) -> Unit,
    onReject: (Registration) -> Unit
) {
    val tournamentMap = remember(tournaments) { tournaments.associateBy { it.id } }
    val filtered = remember(registrations, selectedFilter) {
        registrations.filter { it.registrationStatus == selectedFilter }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RegistrationStatus.entries.forEach { status ->
                val count = registrations.count { it.registrationStatus == status }
                val isSelected = status == selectedFilter
                FilterChip(
                    selected = isSelected,
                    onClick = { onFilterSelected(status) },
                    label = {
                        Text(
                            text = "${status.label} ($count)",
                            style = MaterialTheme.typography.labelSmall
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
                    modifier = Modifier.testTag("admin_reg_filter_${status.name.lowercase()}")
                )
            }
        }

        if (filtered.isEmpty()) {
            BoxEmptyAdmin("No ${selectedFilter.label.lowercase()} registrations")
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { "admin_reg_${it.id}" }) { reg ->
                    val tournament = tournamentMap[reg.tournamentId]
                    AdminRegistrationCard(
                        reg = reg,
                        tournament = tournament,
                        onApprove = { onApprove(reg) },
                        onReject = { onReject(reg) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminRegistrationCard(
    reg: Registration,
    tournament: Tournament?,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val context = LocalContext.current
    var revealUid by rememberSaveable(reg.id) { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        border = BorderStroke(1.dp, GunmetalBorder),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ModeBadge(mode = tournament?.tournamentMode ?: reg.tournamentMode)
                    RegistrationStatusPill(status = reg.registrationStatus)
                }
                IconButton(
                    onClick = { revealUid = !revealUid },
                    modifier = Modifier.testTag("toggle_uid_${reg.id}")
                ) {
                    Icon(
                        imageVector = if (revealUid) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (revealUid) "Mask UID" else "Reveal UID for verification",
                        tint = GoldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            val memberNames = listOf(
                reg.playerIgn,
                reg.partnerIgn,
                reg.squadMember3Ign,
                reg.squadMember4Ign
            ).filter { it.isNotBlank() }
            Text(
                text = when {
                    memberNames.size <= 1 -> reg.playerIgn
                    memberNames.size == 2 -> "${memberNames[0]} & ${memberNames[1]}"
                    else -> memberNames.joinToString(" • ")
                },
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )

            Text(
                text = tournament?.title ?: reg.tournamentTitle,
                style = MaterialTheme.typography.bodySmall,
                color = GoldPrimary
            )

            val memberUids = listOf(
                "FF UID" to reg.playerUid,
                "P2" to reg.partnerUid,
                "P3" to reg.squadMember3Uid,
                "P4" to reg.squadMember4Uid
            ).filter { (_, uid) -> uid.isNotBlank() }
                .map { (prefix, uid) ->
                    val displayUid = if (revealUid) uid else maskFreeFireUid(uid)
                    "$prefix: $displayUid"
                }

            Text(
                text = memberUids.joinToString(" • "),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            if (reg.squadNote.isNotBlank()) {
                Surface(
                    color = GunmetalElevated,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, GunmetalBorder)
                ) {
                    Text(
                        text = "Squad Note: ${reg.squadNote}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (reg.registrationStatus != RegistrationStatus.APPROVED) {
                    Button(
                        onClick = onApprove,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldContainer,
                            contentColor = EmeraldSuccess
                        ),
                        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("approve_reg_${reg.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Approve", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (reg.registrationStatus != RegistrationStatus.REJECTED) {
                    OutlinedButton(
                        onClick = onReject,
                        border = BorderStroke(1.dp, CrimsonPrimary.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonPrimary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("reject_reg_${reg.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reject", style = MaterialTheme.typography.labelMedium)
                    }
                }
                OutlinedButton(
                    onClick = {
                        openWhatsAppSupport(
                            context,
                            GuildContactConfig.WHATSAPP_PRIMARY_DIGITS,
                            "MH^LEGACY Admin check for ${reg.playerIgn} (UID ${maskFreeFireUid(reg.playerUid)})"
                        )
                    },
                    border = BorderStroke(1.dp, GunmetalBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldBright),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Chat,
                        contentDescription = "WhatsApp verify",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminRoomsPane(
    tournaments: List<Tournament>,
    registrations: List<Registration>,
    roomAlerts: List<RoomAlert>,
    activeRoomCredentials: RoomCredentials?,
    onSelectRoomTournament: (String) -> Unit,
    onSaveRoom: (String, String, String, Boolean, Boolean) -> Unit,
    onSendRoomAlert: (
        tournament: Tournament,
        title: String,
        message: String,
        roomId: String,
        roomPassword: String,
        audience: AlertAudience
    ) -> Unit
) {
    val context = LocalContext.current
    val activeTournaments = remember(tournaments) {
        tournaments.filter { it.tournamentStatus != TournamentStatus.COMPLETED }
    }
    var selectedId by rememberSaveable {
        mutableStateOf(activeTournaments.firstOrNull()?.id ?: "")
    }
    val selectedTournament = activeTournaments.find { it.id == selectedId } ?: activeTournaments.firstOrNull()

    LaunchedEffect(selectedTournament?.id) {
        selectedTournament?.id?.let { onSelectRoomTournament(it) }
    }

    var roomId by rememberSaveable(selectedTournament?.id) {
        mutableStateOf("")
    }
    var roomPassword by rememberSaveable(selectedTournament?.id) {
        mutableStateOf("")
    }
    var isPublished by rememberSaveable(selectedTournament?.id) {
        mutableStateOf(selectedTournament?.roomPublished ?: false)
    }
    var autoNotifyOnPublish by rememberSaveable(selectedTournament?.id) {
        mutableStateOf(true)
    }

    LaunchedEffect(
        selectedTournament?.id,
        activeRoomCredentials?.tournamentId,
        activeRoomCredentials?.roomId,
        activeRoomCredentials?.roomPassword,
        activeRoomCredentials?.published
    ) {
        if (selectedTournament != null && activeRoomCredentials?.tournamentId == selectedTournament.id) {
            roomId = activeRoomCredentials.roomId
            roomPassword = activeRoomCredentials.roomPassword
            isPublished = activeRoomCredentials.published
        } else if (selectedTournament != null && activeRoomCredentials == null) {
            isPublished = selectedTournament.roomPublished
        }
    }

    var alertTitle by rememberSaveable(selectedTournament?.id) {
        mutableStateOf("Room ID & Password Live")
    }
    var alertMessage by rememberSaveable(selectedTournament?.id) {
        mutableStateOf("Join the custom room 10 mins before match start using your registered Free Fire UID.")
    }
    var selectedAudience by rememberSaveable {
        mutableStateOf(AlertAudience.APPROVED_ONLY)
    }
    var hasNotifPermission by remember {
        mutableStateOf(RoomNotificationHelper.hasNotificationPermission(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    if (selectedTournament == null) {
        BoxEmptyAdmin("No active or upcoming tournaments to manage. Create one in Lobbies & Results.")
        return
    }

    val approvedTargetCount = remember(registrations, selectedTournament.id) {
        registrations.count {
            it.tournamentId == selectedTournament.id && it.registrationStatus == RegistrationStatus.APPROVED
        }
    }
    val allTargetCount = remember(registrations, selectedTournament.id) {
        registrations.count {
            it.tournamentId == selectedTournament.id && it.registrationStatus != RegistrationStatus.REJECTED
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "room_selector") {
            Text(
                text = "SELECT TOURNAMENT LOBBY",
                style = MaterialTheme.typography.labelMedium,
                color = GoldBright
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                activeTournaments.forEach { tournament ->
                    val selected = tournament.id == selectedTournament.id
                    FilterChip(
                        selected = selected,
                        onClick = { selectedId = tournament.id },
                        label = {
                            Text(
                                text = tournament.title,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GoldContainer,
                            selectedLabelColor = GoldBright,
                            containerColor = CarbonSurface,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = GunmetalBorder,
                            selectedBorderColor = GoldPrimary
                        )
                    )
                }
            }
        }

        item(key = "room_editor_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                border = BorderStroke(1.dp, GunmetalBorder),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = null,
                            tint = GoldBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "ROOM ID & PASSWORD MANAGER",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }

                    OutlinedTextField(
                        value = roomId,
                        onValueChange = { roomId = it },
                        label = { Text("Custom Room ID") },
                        placeholder = { Text("e.g., 84920173") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = guildTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_room_id_input")
                    )

                    OutlinedTextField(
                        value = roomPassword,
                        onValueChange = { roomPassword = it },
                        label = { Text("Room Password") },
                        placeholder = { Text("e.g., MH77") },
                        singleLine = true,
                        colors = guildTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_room_pass_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Publish to Approved Players",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Unlocks protected Room ID & Pass for approved lobby players.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        Switch(
                            checked = isPublished,
                            onCheckedChange = { isPublished = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = VoidBlack,
                                checkedTrackColor = GoldBright,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = GunmetalElevated
                            ),
                            modifier = Modifier.testTag("admin_room_publish_switch")
                        )
                    }

                    if (isPublished) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto-Notify Approved Players",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = GoldBright
                                )
                                Text(
                                    text = "Sends real-time Room Alert notifications automatically when saved.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                            Switch(
                                checked = autoNotifyOnPublish,
                                onCheckedChange = { autoNotifyOnPublish = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = VoidBlack,
                                    checkedTrackColor = GoldBright,
                                    uncheckedThumbColor = TextSecondary,
                                    uncheckedTrackColor = GunmetalElevated
                                ),
                                modifier = Modifier.testTag("admin_room_autonotify_switch")
                            )
                        }
                    }

                    Button(
                        onClick = {
                            onSaveRoom(
                                selectedTournament.id,
                                roomId,
                                roomPassword,
                                isPublished,
                                autoNotifyOnPublish
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonAccent,
                            contentColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_room_save_btn")
                    ) {
                        Text(
                            text = if (isPublished && autoNotifyOnPublish) "PUBLISH ROOM & NOTIFY PLAYERS" else "SAVE ROOM CREDENTIALS",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        item(key = "room_alert_dispatcher_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.55f)),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsActive,
                            contentDescription = "Send Room Alert",
                            tint = GoldBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "SEND REAL-TIME ROOM ALERT",
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldBright
                        )
                    }

                    Text(
                        text = "Dispatches Room ID & Password via Firestore to selected registered players and triggers a notification.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val approvedChipSelected = selectedAudience == AlertAudience.APPROVED_ONLY
                        FilterChip(
                            selected = approvedChipSelected,
                            onClick = { selectedAudience = AlertAudience.APPROVED_ONLY },
                            label = {
                                Text(
                                    text = "Approved ($approvedTargetCount)",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldContainer,
                                selectedLabelColor = EmeraldSuccess,
                                containerColor = GunmetalElevated,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = approvedChipSelected,
                                borderColor = GunmetalBorder,
                                selectedBorderColor = EmeraldSuccess
                            ),
                            modifier = Modifier.testTag("alert_audience_approved")
                        )

                        val allChipSelected = selectedAudience == AlertAudience.ALL_REGISTERED
                        FilterChip(
                            selected = allChipSelected,
                            onClick = { selectedAudience = AlertAudience.ALL_REGISTERED },
                            label = {
                                Text(
                                    text = "All Registered ($allTargetCount)",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldContainer,
                                selectedLabelColor = GoldBright,
                                containerColor = GunmetalElevated,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = allChipSelected,
                                borderColor = GunmetalBorder,
                                selectedBorderColor = GoldPrimary
                            ),
                            modifier = Modifier.testTag("alert_audience_all")
                        )
                    }

                    OutlinedTextField(
                        value = alertTitle,
                        onValueChange = { alertTitle = it },
                        label = { Text("Alert Headline") },
                        singleLine = true,
                        colors = guildTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_alert_title_input")
                    )

                    OutlinedTextField(
                        value = alertMessage,
                        onValueChange = { alertMessage = it },
                        label = { Text("Instructions for Players") },
                        colors = guildTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_alert_message_input")
                    )

                    if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        OutlinedButton(
                            onClick = {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberWarning),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "ALLOW DEVICE NOTIFICATION PERMISSION",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onSendRoomAlert(
                                    selectedTournament,
                                    alertTitle,
                                    alertMessage,
                                    roomId,
                                    roomPassword,
                                    selectedAudience
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldPrimary,
                                contentColor = VoidBlack
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp)
                                .testTag("admin_send_alert_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "SEND ALERT",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                if (roomId.isNotBlank() && roomPassword.isNotBlank()) {
                                    shareRoomAlertToWhatsApp(
                                        context = context,
                                        tournamentTitle = selectedTournament.title,
                                        modeLabel = selectedTournament.tournamentMode.label,
                                        roomId = roomId.trim(),
                                        roomPassword = roomPassword.trim(),
                                        message = alertMessage.trim()
                                    )
                                }
                            },
                            border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.6f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = EmeraldContainer.copy(alpha = 0.35f),
                                contentColor = EmeraldSuccess
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("admin_share_whatsapp_alert_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "WHATSAPP",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }

        if (roomAlerts.isNotEmpty()) {
            item(key = "admin_sent_alerts_header") {
                Text(
                    text = "RECENT DISPATCHED ALERTS (${roomAlerts.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
            items(roomAlerts.take(5), key = { "admin_alert_${it.id}" }) { alert ->
                Surface(
                    color = CarbonSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, GunmetalBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = alert.tournamentTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = GoldBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${alert.recipientCount} ${alert.alertAudience.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSuccess
                            )
                        }
                        Text(
                            text = "ID: ${alert.roomId} • Pass: ${alert.roomPassword}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                        Text(
                            text = alert.recipientSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BoxEmptyAdmin(message: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary
        )
    }
}
