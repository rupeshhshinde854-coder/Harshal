package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Key
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.TournamentMode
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateLobbyBottomSheet(
    onDismiss: () -> Unit,
    onCreateLobby: (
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
        onError: (String) -> Unit
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by rememberSaveable { mutableStateOf("") }
    var selectedMode by rememberSaveable { mutableStateOf(TournamentMode.SOLO) }
    var mapName by rememberSaveable { mutableStateOf("Bermuda") }
    var scheduleLabel by rememberSaveable { mutableStateOf("Tonight 8:30 PM IST") }
    var entryLabel by rememberSaveable { mutableStateOf("FREE ENTRY") }
    var roomId by rememberSaveable { mutableStateOf("") }
    var roomPassword by rememberSaveable { mutableStateOf("") }
    var publishRoomNow by rememberSaveable { mutableStateOf(true) }
    var maxSlotsText by rememberSaveable { mutableStateOf("48") }
    var firstPtsText by rememberSaveable { mutableStateOf("500") }
    var killPtsText by rememberSaveable { mutableStateOf("25") }
    var winnerBadge by rememberSaveable { mutableStateOf("Gold Crown") }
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddCircle,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "CREATE SOLO / DUO / SQUAD",
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldBright
                    )
                }
                Surface(
                    color = CrimsonContainer,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, CrimsonPrimary.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "ADMIN ONLY",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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
                            containerColor = GunmetalElevated,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = GunmetalBorder,
                            selectedBorderColor = CrimsonPrimary
                        ),
                        modifier = Modifier.testTag("sheet_create_mode_${mode.name.lowercase()}")
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    errorText = null
                },
                label = { Text("Lobby Title") },
                placeholder = { Text("e.g., MH^LEGACY Night Clash") },
                singleLine = true,
                colors = guildTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheet_create_lobby_title")
            )

            Surface(
                color = GunmetalElevated,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f))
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
                            onValueChange = {
                                roomId = it.take(32)
                                errorText = null
                            },
                            label = { Text("Room ID") },
                            placeholder = { Text("e.g., 84920173") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = guildTextFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_create_lobby_room_id")
                        )
                        OutlinedTextField(
                            value = roomPassword,
                            onValueChange = {
                                roomPassword = it.take(32)
                                errorText = null
                            },
                            label = { Text("Password") },
                            placeholder = { Text("e.g., MH77") },
                            singleLine = true,
                            colors = guildTextFieldColors(),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sheet_create_lobby_room_pass")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Publish Room ID & Pass live",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Turn OFF if you want to create an Upcoming lobby without room creds yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                        Switch(
                            checked = publishRoomNow,
                            onCheckedChange = {
                                publishRoomNow = it
                                errorText = null
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = VoidBlack,
                                checkedTrackColor = GoldBright,
                                uncheckedThumbColor = TextSecondary,
                                uncheckedTrackColor = CarbonSurface
                            ),
                            modifier = Modifier.testTag("sheet_create_lobby_publish_switch")
                        )
                    }
                }
            }

            OutlinedTextField(
                value = scheduleLabel,
                onValueChange = {
                    scheduleLabel = it
                    errorText = null
                },
                label = { Text("Match Time") },
                placeholder = { Text("e.g., Tonight 9:00 PM IST") },
                singleLine = true,
                colors = guildTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheet_create_lobby_time")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Tonight 8:30 PM IST", "Tonight 9:30 PM IST", "Tonight 10:00 PM IST").forEach { timePreset ->
                    val selected = scheduleLabel == timePreset
                    FilterChip(
                        selected = selected,
                        onClick = { scheduleLabel = timePreset },
                        label = { Text(timePreset, style = MaterialTheme.typography.labelSmall) },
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
                onValueChange = {
                    entryLabel = it.take(30)
                    errorText = null
                },
                label = { Text("Entry (Free Points & Badges Only)") },
                placeholder = { Text("FREE ENTRY") },
                singleLine = true,
                colors = guildTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sheet_create_lobby_entry")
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
                    modifier = Modifier.weight(0.75f)
                )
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
                    value = killPtsText,
                    onValueChange = { if (it.all(Char::isDigit)) killPtsText = it },
                    label = { Text("Kill Pts") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = guildTextFieldColors(),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = winnerBadge,
                    onValueChange = { winnerBadge = it },
                    label = { Text("Badge") },
                    singleLine = true,
                    colors = guildTextFieldColors(),
                    modifier = Modifier.weight(1.2f)
                )
            }

            if (errorText != null) {
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = CrimsonPrimary,
                    modifier = Modifier.testTag("sheet_create_lobby_error")
                )
            }

            Button(
                onClick = {
                    val hasBothCreds = roomId.isNotBlank() && roomPassword.isNotBlank()
                    val shouldPublishNow = publishRoomNow && hasBothCreds
                    if (publishRoomNow && (roomId.isBlank() || roomPassword.isBlank())) {
                        errorText = "Enter both Room ID and Password, or toggle Publish OFF."
                        return@Button
                    }
                    onCreateLobby(
                        title,
                        selectedMode,
                        mapName,
                        scheduleLabel,
                        entryLabel,
                        roomId,
                        roomPassword,
                        shouldPublishNow,
                        firstPtsText.toLongOrNull() ?: 500L,
                        300L,
                        150L,
                        killPtsText.toLongOrNull() ?: 25L,
                        winnerBadge,
                        maxSlotsText.toLongOrNull() ?: when (selectedMode) {
                            TournamentMode.SOLO -> 48L
                            TournamentMode.DUO -> 24L
                            TournamentMode.SQUAD -> 12L
                        }
                    ) { err ->
                        errorText = err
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
                    .testTag("sheet_create_lobby_submit_btn")
            ) {
                val label = if (roomId.isNotBlank() && roomPassword.isNotBlank() && publishRoomNow) {
                    "CREATE & PUBLISH ${selectedMode.label} LOBBY"
                } else {
                    "CREATE ${selectedMode.label} LOBBY"
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
