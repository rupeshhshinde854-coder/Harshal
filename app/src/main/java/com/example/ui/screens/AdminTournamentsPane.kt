package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.ModeBadge
import com.example.ui.components.TournamentStatusPill
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GunmetalBorder
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun AdminLobbiesAndResultsPane(
    tournaments: List<Tournament>,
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
    onPublishResult: (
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
    onDeleteTournament: (Tournament) -> Unit = {}
) {
    var deleteCandidate by remember { mutableStateOf<Tournament?>(null) }
    var title by rememberSaveable { mutableStateOf("") }
    var selectedMode by rememberSaveable { mutableStateOf(TournamentMode.SOLO) }
    var mapName by rememberSaveable { mutableStateOf("Bermuda") }
    var scheduleLabel by rememberSaveable { mutableStateOf("Tonight 8:30 PM IST") }
    var entryLabel by rememberSaveable { mutableStateOf("FREE ENTRY") }
    var roomId by rememberSaveable { mutableStateOf("") }
    var roomPassword by rememberSaveable { mutableStateOf("") }
    var publishRoomNow by rememberSaveable { mutableStateOf(false) }
    var firstPtsText by rememberSaveable { mutableStateOf("500") }
    var secondPtsText by rememberSaveable { mutableStateOf("300") }
    var thirdPtsText by rememberSaveable { mutableStateOf("150") }
    var killPtsText by rememberSaveable { mutableStateOf("25") }
    var winnerBadgeInput by rememberSaveable { mutableStateOf("Gold Crown") }
    var maxSlotsText by rememberSaveable { mutableStateOf("48") }

    val openTournaments = remember(tournaments) {
        tournaments.filter { it.tournamentStatus != TournamentStatus.COMPLETED }
    }
    var selectedId by rememberSaveable {
        mutableStateOf(openTournaments.firstOrNull()?.id ?: "")
    }
    val selectedTournament = openTournaments.find { it.id == selectedId } ?: openTournaments.firstOrNull()

    var winnerIgn by rememberSaveable { mutableStateOf("") }
    var winnerUid by rememberSaveable { mutableStateOf("") }
    var winnerPointsText by rememberSaveable(selectedTournament?.id) {
        mutableStateOf((selectedTournament?.firstPrizePoints ?: 500L).toString())
    }
    var resultBadgeText by rememberSaveable(selectedTournament?.id) {
        mutableStateOf(selectedTournament?.winnerBadge ?: "Gold Crown")
    }
    var topFraggerIgn by rememberSaveable { mutableStateOf("") }
    var topFraggerKillsText by rememberSaveable { mutableStateOf("6") }
    var runnerUpIgn by rememberSaveable { mutableStateOf("") }
    var thirdPlaceIgn by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "create_tournament_card") {
            Card(
                colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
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
                            imageVector = Icons.Filled.AddCircle,
                            contentDescription = null,
                            tint = GoldBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = "CREATE SOLO / DUO / SQUAD LOBBY",
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldBright
                            )
                            Text(
                                text = "Admin only • Room ID, Password, Time & Free Entry",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TournamentMode.entries.forEach { mode ->
                            val isSelected = mode == selectedMode
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedMode = mode
                                    maxSlotsText = when (mode) {
                                        TournamentMode.SOLO -> "48"
                                        TournamentMode.DUO -> "24"
                                        TournamentMode.SQUAD -> "12"
                                    }
                                },
                                label = { Text(mode.label, style = MaterialTheme.typography.labelMedium) },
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
                                modifier = Modifier.testTag("create_mode_${mode.name.lowercase()}")
                            )
                        }
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Tournament Title") },
                        placeholder = { Text("e.g., MH^LEGACY Crimson Cup #1") },
                        singleLine = true,
                        colors = guildTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_tournament_title")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = mapName,
                            onValueChange = { mapName = it },
                            label = { Text("Map") },
                            singleLine = true,
                            colors = guildTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxSlotsText,
                            onValueChange = { if (it.all(Char::isDigit) && it.length <= 3) maxSlotsText = it },
                            label = { Text("Max Slots") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = guildTextFieldColors(),
                            modifier = Modifier.weight(0.7f)
                        )
                    }

                    OutlinedTextField(
                        value = scheduleLabel,
                        onValueChange = { scheduleLabel = it },
                        label = { Text("Match Time / Schedule") },
                        placeholder = { Text("e.g., Tonight 9:00 PM IST") },
                        singleLine = true,
                        colors = guildTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_lobby_time")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Tonight 8:30 PM IST", "Tonight 9:30 PM IST", "Tonight 10:00 PM IST").forEach { slotTime ->
                            val selected = scheduleLabel == slotTime
                            FilterChip(
                                selected = selected,
                                onClick = { scheduleLabel = slotTime },
                                label = { Text(slotTime, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldContainer,
                                    selectedLabelColor = GoldBright,
                                    containerColor = GunmetalElevated,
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

                    OutlinedTextField(
                        value = entryLabel,
                        onValueChange = { entryLabel = it.take(30) },
                        label = { Text("Entry (Free Points & Badges Only)") },
                        placeholder = { Text("e.g., FREE ENTRY") },
                        singleLine = true,
                        colors = guildTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_lobby_entry")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("FREE ENTRY", "FREE • OPEN", "FREE • GUILD ONLY").forEach { preset ->
                            val selected = entryLabel == preset
                            FilterChip(
                                selected = selected,
                                onClick = { entryLabel = preset },
                                label = { Text(preset, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GoldContainer,
                                    selectedLabelColor = GoldBright,
                                    containerColor = GunmetalElevated,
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

                    Surface(
                        color = GunmetalElevated,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Key,
                                    contentDescription = null,
                                    tint = GoldBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "ROOM ID & PASSWORD",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldBright
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = roomId,
                                    onValueChange = { roomId = it.take(32) },
                                    label = { Text("Room ID") },
                                    placeholder = { Text("e.g., 84920173") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    colors = guildTextFieldColors(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("create_lobby_room_id")
                                )
                                OutlinedTextField(
                                    value = roomPassword,
                                    onValueChange = { roomPassword = it.take(32) },
                                    label = { Text("Password") },
                                    placeholder = { Text("e.g., MH77") },
                                    singleLine = true,
                                    colors = guildTextFieldColors(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("create_lobby_room_pass")
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Publish Room Immediately",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Approved players unlock Room ID & Pass right away.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }
                                Switch(
                                    checked = publishRoomNow,
                                    onCheckedChange = { publishRoomNow = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = VoidBlack,
                                        checkedTrackColor = GoldBright,
                                        uncheckedThumbColor = TextSecondary,
                                        uncheckedTrackColor = CarbonSurface
                                    ),
                                    modifier = Modifier.testTag("create_lobby_publish_switch")
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = firstPtsText,
                            onValueChange = { if (it.all(Char::isDigit)) firstPtsText = it },
                            label = { Text("1st Pts") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = guildTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = secondPtsText,
                            onValueChange = { if (it.all(Char::isDigit)) secondPtsText = it },
                            label = { Text("2nd Pts") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = guildTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = thirdPtsText,
                            onValueChange = { if (it.all(Char::isDigit)) thirdPtsText = it },
                            label = { Text("3rd Pts") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = guildTextFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = killPtsText,
                            onValueChange = { if (it.all(Char::isDigit)) killPtsText = it },
                            label = { Text("Kill Pts") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = guildTextFieldColors(),
                            modifier = Modifier.weight(0.8f)
                        )
                        OutlinedTextField(
                            value = winnerBadgeInput,
                            onValueChange = { winnerBadgeInput = it },
                            label = { Text("Winner Badge") },
                            singleLine = true,
                            colors = guildTextFieldColors(),
                            modifier = Modifier.weight(1.4f)
                        )
                    }

                    Button(
                        onClick = {
                            onCreateTournament(
                                title,
                                selectedMode,
                                mapName,
                                scheduleLabel,
                                entryLabel,
                                roomId,
                                roomPassword,
                                publishRoomNow,
                                firstPtsText.toLongOrNull() ?: 500L,
                                secondPtsText.toLongOrNull() ?: 300L,
                                thirdPtsText.toLongOrNull() ?: 150L,
                                killPtsText.toLongOrNull() ?: 25L,
                                winnerBadgeInput,
                                maxSlotsText.toLongOrNull() ?: when (selectedMode) {
                                    TournamentMode.SOLO -> 48L
                                    TournamentMode.DUO -> 24L
                                    TournamentMode.SQUAD -> 12L
                                }
                            ) {
                                title = ""
                                roomId = ""
                                roomPassword = ""
                                publishRoomNow = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonAccent,
                            contentColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("create_tournament_btn")
                    ) {
                        val buttonText = if (roomId.isNotBlank() && roomPassword.isNotBlank() && publishRoomNow) {
                            "CREATE & PUBLISH ${selectedMode.label} LOBBY"
                        } else {
                            "CREATE ${selectedMode.label} LOBBY"
                        }
                        Text(
                            text = buttonText,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        item(key = "manage_lobbies_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = null,
                    tint = CrimsonAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "MANAGE & DELETE LOBBIES (${tournaments.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldBright
                )
            }
        }

        if (tournaments.isEmpty()) {
            item(key = "manage_lobbies_empty") {
                Text(
                    text = "No lobbies created yet. Use the form above to add a Solo, Duo or Squad lobby.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        } else {
            items(tournaments, key = { "admin_manage_lobby_${it.id}" }) { lobby ->
                Surface(
                    color = CarbonSurface,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, GunmetalBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ModeBadge(mode = lobby.tournamentMode)
                                TournamentStatusPill(status = lobby.tournamentStatus)
                            }
                            Text(
                                text = lobby.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${lobby.mapName} • ${lobby.scheduleLabel} • ${lobby.approvedCount}/${lobby.maxSlots} Slots",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { deleteCandidate = lobby },
                            border = BorderStroke(1.dp, CrimsonPrimary.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonAccent),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("admin_delete_lobby_${lobby.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = "Delete ${lobby.title}",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "DELETE",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }

        item(key = "results_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = GoldBright,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "COMPLETE MATCH & AWARD POINTS/BADGES",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldBright
                )
            }
        }

        if (selectedTournament == null) {
            item(key = "results_empty") {
                Text(
                    text = "No open or live tournaments available to complete. Create a new tournament above.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted
                )
            }
        } else {
            val killCount = topFraggerKillsText.toLongOrNull() ?: 0L
            val killBonus = killCount * selectedTournament.killPoints

            item(key = "result_tournament_picker") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    openTournaments.forEach { tournament ->
                        val selected = tournament.id == selectedTournament.id
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedId = tournament.id
                                winnerPointsText = tournament.firstPrizePoints.toString()
                                resultBadgeText = tournament.winnerBadge
                            },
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

            item(key = "result_form") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                    border = BorderStroke(1.dp, GunmetalBorder),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = winnerIgn,
                            onValueChange = { winnerIgn = it },
                            label = { Text("Winner IGN / Duo / Squad Name") },
                            placeholder = { Text("e.g., MHxSHADOW") },
                            singleLine = true,
                            colors = guildTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("result_winner_ign")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = winnerUid,
                                onValueChange = { if (it.all(Char::isDigit) && it.length <= 12) winnerUid = it },
                                label = { Text("Winner UID (Masked)") },
                                placeholder = { Text("Optional") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = guildTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = winnerPointsText,
                                onValueChange = { if (it.all(Char::isDigit)) winnerPointsText = it },
                                label = { Text("Winner Pts") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = guildTextFieldColors(),
                                modifier = Modifier.weight(0.8f)
                            )
                        }

                        OutlinedTextField(
                            value = resultBadgeText,
                            onValueChange = { resultBadgeText = it },
                            label = { Text("Awarded Badge") },
                            singleLine = true,
                            colors = guildTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = topFraggerIgn,
                                onValueChange = { topFraggerIgn = it },
                                label = { Text("Top Fragger IGN") },
                                placeholder = { Text("Defaults to Winner") },
                                singleLine = true,
                                colors = guildTextFieldColors(),
                                modifier = Modifier.weight(1.3f)
                            )
                            OutlinedTextField(
                                value = topFraggerKillsText,
                                onValueChange = { if (it.all(Char::isDigit) && it.length <= 2) topFraggerKillsText = it },
                                label = { Text("Kills") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = guildTextFieldColors(),
                                modifier = Modifier.weight(0.7f)
                            )
                        }

                        Text(
                            text = "Kill Points Preview: $killCount kills × ${selectedTournament.killPoints} Pts = +$killBonus Pts",
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldBright
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = runnerUpIgn,
                                onValueChange = { runnerUpIgn = it },
                                label = { Text("2nd Place IGN") },
                                singleLine = true,
                                colors = guildTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = thirdPlaceIgn,
                                onValueChange = { thirdPlaceIgn = it },
                                label = { Text("3rd Place IGN") },
                                singleLine = true,
                                colors = guildTextFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Button(
                            onClick = {
                                onPublishResult(
                                    selectedTournament,
                                    winnerIgn,
                                    winnerUid,
                                    winnerPointsText.toLongOrNull() ?: selectedTournament.firstPrizePoints,
                                    resultBadgeText,
                                    topFraggerIgn,
                                    killCount,
                                    runnerUpIgn,
                                    thirdPlaceIgn
                                ) {
                                    winnerIgn = ""
                                    winnerUid = ""
                                    topFraggerIgn = ""
                                    runnerUpIgn = ""
                                    thirdPlaceIgn = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldPrimary,
                                contentColor = VoidBlack
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("publish_result_btn")
                        ) {
                            Text(
                                text = "PUBLISH TO HISTORY & LEADERBOARD",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }

    val pendingDelete = deleteCandidate
    if (pendingDelete != null) {
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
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
                    text = "Delete \"${pendingDelete.title}\" (${pendingDelete.tournamentMode.label})? Registered entries and room credentials for this lobby will also be removed.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTournament(pendingDelete)
                        deleteCandidate = null
                    },
                    modifier = Modifier.testTag("admin_confirm_delete_lobby_btn")
                ) {
                    Text(
                        text = "DELETE LOBBY",
                        style = MaterialTheme.typography.labelLarge,
                        color = CrimsonAccent
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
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
