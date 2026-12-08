package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.GuildUiState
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

@Composable
fun ProfileScreen(
    playerName: String,
    mobileNumber: String,
    freeFireUid: String,
    uiState: GuildUiState,
    onSaveProfile: (newName: String, newUid: String, onDone: () -> Unit, onError: (String) -> Unit) -> Unit,
    onAdminModeChanged: (Boolean) -> Unit,
    onSignOutClick: () -> Unit,
    isOwner: Boolean = com.example.data.local.isOwnerMobileNumber(mobileNumber),
    onOpenAdminPanel: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var isEditing by rememberSaveable { mutableStateOf(false) }
    var draftName by rememberSaveable(playerName) { mutableStateOf(playerName) }
    var draftUid by rememberSaveable(freeFireUid) { mutableStateOf(freeFireUid) }
    var editError by rememberSaveable { mutableStateOf<String?>(null) }

    val myRegistrations = uiState.registrations.filter { it.userId == uiState.currentUserId }
    val approvedCount = myRegistrations.count { it.status == "APPROVED" }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBlack),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                border = BorderStroke(1.dp, CrimsonPrimary.copy(alpha = 0.65f)),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_guild_crest_1796702191949),
                        contentDescription = "MH^LEGACY Player Crest",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            color = if (isOwner && uiState.isAdmin) CrimsonContainer else GoldContainer,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isOwner && uiState.isAdmin) CrimsonPrimary else GoldPrimary.copy(alpha = 0.6f)
                            )
                        ) {
                            val roleBadgeText = when {
                                isOwner && uiState.isAdmin -> "OWNER • ADMIN MODE"
                                isOwner -> "OWNER • PLAYER VIEW"
                                else -> "GUILD PLAYER"
                            }
                            Text(
                                text = roleBadgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldBright,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = playerName.ifBlank { "Guild Player" },
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                            modifier = Modifier.testTag("profile_name_text")
                        )
                        Text(
                            text = "Session saved on device • Auto-login enabled",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldSuccess
                        )
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                border = BorderStroke(1.dp, GunmetalBorder),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SAVED PLAYER CREDENTIALS",
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldBright
                        )
                        OutlinedButton(
                            onClick = {
                                isEditing = !isEditing
                                draftName = playerName
                                draftUid = freeFireUid
                                editError = null
                            },
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("profile_edit_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit Profile",
                                tint = GoldBright,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isEditing) "Cancel" else "Edit",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldBright
                            )
                        }
                    }

                    HorizontalDivider(color = GunmetalBorder)

                    ProfileDetailRow(
                        icon = Icons.Filled.Badge,
                        label = "Player Name (IGN)",
                        value = playerName.ifBlank { "Not set" },
                        valueTag = "profile_detail_name"
                    )

                    ProfileDetailRow(
                        icon = Icons.Filled.PhoneAndroid,
                        label = "Mobile Number",
                        value = if (mobileNumber.isNotBlank()) "+91 $mobileNumber" else "Not set",
                        valueTag = "profile_mobile_text"
                    )

                    ProfileDetailRow(
                        icon = Icons.Filled.Shield,
                        label = "Free Fire UID",
                        value = freeFireUid.ifBlank { "Not set" },
                        valueTag = "profile_uid_text"
                    )

                    if (isEditing) {
                        HorizontalDivider(color = GunmetalBorder)
                        OutlinedTextField(
                            value = draftName,
                            onValueChange = {
                                if (it.length <= 30) {
                                    draftName = it
                                    editError = null
                                }
                            },
                            label = { Text("Player Name (IGN)") },
                            singleLine = true,
                            colors = guildTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_edit_name_input")
                        )
                        OutlinedTextField(
                            value = draftUid,
                            onValueChange = { input ->
                                if (input.length <= 12 && input.all { it.isDigit() }) {
                                    draftUid = input
                                    editError = null
                                }
                            },
                            label = { Text("Free Fire UID (8–12 digits)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = guildTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("profile_edit_uid_input")
                        )
                        if (editError != null) {
                            Text(
                                text = editError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = CrimsonAccent
                            )
                        }
                        Button(
                            onClick = {
                                val err = validatePlayerSetup(draftName, draftUid)
                                if (err != null) {
                                    editError = err
                                } else {
                                    onSaveProfile(
                                        draftName.trim(),
                                        draftUid.trim(),
                                        { isEditing = false },
                                        { msg -> editError = msg }
                                    )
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
                                .testTag("profile_save_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Save,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "SAVE PROFILE",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProfileStatBox(
                    label = "My Entries",
                    value = myRegistrations.size.toString(),
                    modifier = Modifier.weight(1f)
                )
                ProfileStatBox(
                    label = "Approved",
                    value = approvedCount.toString(),
                    modifier = Modifier.weight(1f)
                )
                ProfileStatBox(
                    label = "Room Alerts",
                    value = uiState.roomAlerts.size.toString(),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (isOwner) {
            item {
                Surface(
                    color = GunmetalElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (uiState.isAdmin) CrimsonPrimary else GunmetalBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("profile_owner_admin_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(CrimsonContainer, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = GoldBright,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Switch to Admin / Player",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary
                                )
                                Text(
                                    text = if (uiState.isAdmin) {
                                        "Admin Mode ON — Create/Delete Solo, Duo & Squad Lobbies, Approvals & Room IDs."
                                    } else {
                                        "Player View ON — Turn ON to unlock Owner Admin Panel & Lobby Controls."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Switch(
                                checked = uiState.isAdmin,
                                onCheckedChange = onAdminModeChanged,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = VoidBlack,
                                    checkedTrackColor = GoldBright,
                                    uncheckedThumbColor = TextSecondary,
                                    uncheckedTrackColor = CarbonSurface,
                                    uncheckedBorderColor = GunmetalBorder
                                ),
                                modifier = Modifier.testTag("profile_admin_mode_switch")
                            )
                        }
                        if (uiState.isAdmin) {
                            Button(
                                onClick = onOpenAdminPanel,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CrimsonAccent,
                                    contentColor = TextPrimary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("profile_open_admin_btn")
                            ) {
                                Text(
                                    text = "OPEN ADMIN PANEL",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOutClick,
                border = BorderStroke(1.dp, CrimsonPrimary),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonAccent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("profile_logout_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    tint = CrimsonAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "LOG OUT / SWITCH NUMBER",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun ProfileDetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    valueTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(GoldContainer, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = GoldBright,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                modifier = Modifier.testTag(valueTag)
            )
        }
    }
}

@Composable
private fun ProfileStatBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        border = BorderStroke(1.dp, GunmetalBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = null,
                tint = GoldPrimary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = GoldBright
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}
