package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.RegistrationStatus
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
import com.example.ui.theme.AmberContainer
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
import com.example.ui.util.copyToClipboard
import com.example.ui.util.openWhatsAppSupport

@Composable
fun ModeBadge(mode: TournamentMode, modifier: Modifier = Modifier) {
    val container = when (mode) {
        TournamentMode.SOLO -> CrimsonContainer
        TournamentMode.DUO -> GoldContainer
        TournamentMode.SQUAD -> AmberContainer
    }
    val border = when (mode) {
        TournamentMode.SOLO -> CrimsonPrimary.copy(alpha = 0.65f)
        TournamentMode.DUO -> GoldPrimary.copy(alpha = 0.7f)
        TournamentMode.SQUAD -> GoldBright.copy(alpha = 0.75f)
    }
    val content = when (mode) {
        TournamentMode.SOLO -> CrimsonPrimary
        TournamentMode.DUO -> GoldBright
        TournamentMode.SQUAD -> GoldBright
    }
    val icon = when (mode) {
        TournamentMode.SOLO -> Icons.Filled.Person
        TournamentMode.DUO -> Icons.Filled.People
        TournamentMode.SQUAD -> Icons.Filled.Groups
    }

    Surface(
        modifier = modifier,
        color = container,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = "${mode.label} mode",
                tint = content,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = mode.label,
                style = MaterialTheme.typography.labelSmall,
                color = content,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun TournamentStatusPill(status: TournamentStatus, modifier: Modifier = Modifier) {
    val (bg, fg, border) = when (status) {
        TournamentStatus.LIVE -> Triple(CrimsonAccent, TextPrimary, CrimsonPrimary)
        TournamentStatus.UPCOMING -> Triple(GoldContainer, GoldBright, GoldPrimary.copy(alpha = 0.6f))
        TournamentStatus.COMPLETED -> Triple(GunmetalElevated, TextSecondary, GunmetalBorder)
    }

    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, border)
    ) {
        Text(
            text = if (status == TournamentStatus.LIVE) "● LIVE" else status.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun RegistrationStatusPill(status: RegistrationStatus, modifier: Modifier = Modifier) {
    val (bg, fg, border) = when (status) {
        RegistrationStatus.APPROVED -> Triple(EmeraldContainer, EmeraldSuccess, EmeraldSuccess.copy(alpha = 0.5f))
        RegistrationStatus.PENDING -> Triple(AmberContainer, AmberWarning, AmberWarning.copy(alpha = 0.5f))
        RegistrationStatus.REJECTED -> Triple(CrimsonContainer, CrimsonPrimary, CrimsonPrimary.copy(alpha = 0.5f))
    }

    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, border)
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun EconomyMetricTile(
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accentColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted
            )
        }
    }
}

@Composable
fun EconomyHighlightRow(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        EconomyMetricTile(
            title = "TOURNAMENT ENTRY",
            value = "FREE",
            subtitle = "Solo, Duo & Squad • No Fee",
            accentColor = GoldBright,
            icon = Icons.Filled.EmojiEvents,
            modifier = Modifier
                .weight(1f)
                .testTag("entry_fee_card")
        )
        EconomyMetricTile(
            title = "KILL POINTS",
            value = "+25 PTS",
            subtitle = "Per verified kill + Badge",
            accentColor = CrimsonPrimary,
            icon = Icons.Filled.MilitaryTech,
            modifier = Modifier
                .weight(1f)
                .testTag("kill_reward_card")
        )
    }
}

@Composable
fun WhatsAppSupportCard(
    modifier: Modifier = Modifier,
    contextNote: String = "Roster verification & room support via Guild Organizers"
) {
    val context = LocalContext.current

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        border = BorderStroke(1.dp, GunmetalBorder),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(EmeraldContainer, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = "WhatsApp Support",
                        tint = EmeraldSuccess,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "WHATSAPP GUILD SUPPORT",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = contextNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            WhatsAppNumberRow(
                label = "Organizer Desk 1",
                displayNumber = GuildContactConfig.WHATSAPP_PRIMARY_DISPLAY,
                testTagPrefix = "whatsapp_primary",
                onOpen = {
                    openWhatsAppSupport(context, GuildContactConfig.WHATSAPP_PRIMARY_DIGITS)
                },
                onCopy = {
                    copyToClipboard(
                        context,
                        "WhatsApp Desk 1",
                        GuildContactConfig.WHATSAPP_PRIMARY_DISPLAY
                    )
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            WhatsAppNumberRow(
                label = "Organizer Desk 2",
                displayNumber = GuildContactConfig.WHATSAPP_SECONDARY_DISPLAY,
                testTagPrefix = "whatsapp_secondary",
                onOpen = {
                    openWhatsAppSupport(context, GuildContactConfig.WHATSAPP_SECONDARY_DIGITS)
                },
                onCopy = {
                    copyToClipboard(
                        context,
                        "WhatsApp Desk 2",
                        GuildContactConfig.WHATSAPP_SECONDARY_DISPLAY
                    )
                }
            )
        }
    }
}

@Composable
private fun WhatsAppNumberRow(
    label: String,
    displayNumber: String,
    testTagPrefix: String,
    onOpen: () -> Unit,
    onCopy: () -> Unit
) {
    Surface(
        color = GunmetalElevated,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, GunmetalBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Text(
                    text = displayNumber,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
            }
            IconButton(
                onClick = onCopy,
                modifier = Modifier.testTag("${testTagPrefix}_copy")
            ) {
                Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = "Copy $displayNumber",
                    tint = GoldPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Button(
                onClick = onOpen,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldContainer,
                    contentColor = EmeraldSuccess
                ),
                border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("${testTagPrefix}_chat")
            ) {
                Text(
                    text = "Chat",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
fun GuildCloudPrivacyBanner(
    modifier: Modifier = Modifier,
    title: String = "Firebase Cloud Sync & UID Privacy"
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = CarbonSurface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, GunmetalBorder)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = title,
                tint = GoldPrimary,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldBright
                )
                Text(
                    text = "Tournaments, rankings, and alerts sync live via Firebase Firestore with Google Sign-In. Free Fire UIDs are masked on public rosters, and Room credentials unlock only for approved players.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
fun SectionHeaderRow(
    title: String,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(18.dp)
                    .background(CrimsonPrimary, RoundedCornerShape(2.dp))
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        }
        if (actionText != null && onActionClick != null) {
            OutlinedButton(
                onClick = onActionClick,
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldBright),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
fun RoomCredentialBox(
    roomId: String,
    roomPassword: String,
    isPublished: Boolean,
    lockedSubtitle: String = "Room ID & Password unlock here automatically once approved and published by the Admin.",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = if (isPublished && roomId.isNotBlank()) GoldContainer.copy(alpha = 0.5f) else GunmetalElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            1.dp,
            if (isPublished && roomId.isNotBlank()) GoldPrimary.copy(alpha = 0.7f) else GunmetalBorder
        )
    ) {
        if (isPublished && roomId.isNotBlank() && roomPassword.isNotBlank()) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = "Room Ready",
                        tint = GoldBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "CUSTOM ROOM CREDENTIALS",
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldBright
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CredentialCopyChip(
                        label = "ROOM ID",
                        value = roomId,
                        onCopy = { copyToClipboard(context, "Room ID", roomId) },
                        modifier = Modifier.weight(1f)
                    )
                    CredentialCopyChip(
                        label = "PASSWORD",
                        value = roomPassword,
                        onCopy = { copyToClipboard(context, "Room Password", roomPassword) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Room locked",
                    tint = TextMuted,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "ROOM ID & PASSWORD LOCKED",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = lockedSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun CredentialCopyChip(
    label: String,
    value: String,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onCopy,
        modifier = modifier,
        color = VoidBlack.copy(alpha = 0.75f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, GunmetalBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Filled.ContentCopy,
                contentDescription = "Copy $label",
                tint = GoldBright,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
