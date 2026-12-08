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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Registration
import com.example.data.model.RegistrationStatus
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
import com.example.ui.GuildUiState
import com.example.ui.TournamentFilter
import com.example.ui.components.EconomyHighlightRow
import com.example.ui.components.GuildCloudPrivacyBanner
import com.example.ui.components.ModeBadge
import com.example.ui.components.RegistrationStatusPill
import com.example.ui.components.RoomCredentialBox
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.TournamentStatusPill
import com.example.ui.components.WhatsAppSupportCard
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldPrimary
import com.example.ui.theme.GunmetalBorder
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

@Composable
fun HomeScreen(
    uiState: GuildUiState,
    onOpenTournaments: (TournamentFilter) -> Unit,
    onRegisterClick: (Tournament) -> Unit,
    onOpenLobbyClick: (Tournament) -> Unit,
    onOpenLeaderboard: () -> Unit,
    onOpenMatchHistory: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenAdminPanel: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val activeTournaments = uiState.tournaments
        .filter { it.tournamentStatus != TournamentStatus.COMPLETED }
        .take(3)
    val liveRoomTournament = uiState.tournaments.firstOrNull { it.roomPublished }
    val liveRoomAlert = liveRoomTournament?.let { live ->
        uiState.roomAlerts.firstOrNull { it.tournamentId == live.id }
    }
    val latestAlert = uiState.roomAlerts.firstOrNull()
    val topLeader = uiState.leaderboard.firstOrNull()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBlack),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "hero_banner") {
            GuildHeroBannerCard(
                liveCount = uiState.tournaments.count { it.tournamentStatus == TournamentStatus.LIVE },
                upcomingCount = uiState.tournaments.count { it.tournamentStatus == TournamentStatus.UPCOMING },
                onSoloQuickClick = { onOpenTournaments(TournamentFilter.SOLO) },
                onDuoQuickClick = { onOpenTournaments(TournamentFilter.DUO) },
                onSquadQuickClick = { onOpenTournaments(TournamentFilter.SQUAD) }
            )
        }

        item(key = "economy_row") {
            EconomyHighlightRow()
        }

        if (uiState.isAdmin) {
            item(key = "home_admin_panel_card") {
                AdminOnlyQuickLaunchCard(
                    pendingCount = uiState.pendingApprovalsCount,
                    liveRoomsCount = uiState.publishedRoomsCount,
                    onOpenAdminPanel = onOpenAdminPanel
                )
            }
        }

        if (latestAlert != null) {
            item(key = "latest_room_alert_banner") {
                Card(
                    onClick = onOpenAlerts,
                    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                    border = BorderStroke(
                        1.dp,
                        if (!latestAlert.isRead) CrimsonPrimary else GoldPrimary.copy(alpha = 0.5f)
                    ),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_latest_alert_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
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
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = "Latest Room Alert",
                                tint = GoldBright,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (!latestAlert.isRead) "NEW ROOM ALERT" else "LATEST ROOM ALERT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (!latestAlert.isRead) CrimsonPrimary else GoldPrimary
                                )
                                Text(
                                    text = "• ${latestAlert.alertAudience.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            Text(
                                text = "${latestAlert.tournamentTitle}: ID ${latestAlert.roomId} / ${latestAlert.roomPassword}",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Inbox →",
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldBright
                        )
                    }
                }
            }
        }

        if (liveRoomTournament != null) {
            item(key = "live_room_banner") {
                Card(
                    onClick = { onOpenLobbyClick(liveRoomTournament) },
                    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
                    shape = MaterialTheme.shapes.medium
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
                            Text(
                                text = liveRoomTournament.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            TournamentStatusPill(status = liveRoomTournament.tournamentStatus)
                        }
                        if (liveRoomAlert != null) {
                            RoomCredentialBox(
                                roomId = liveRoomAlert.roomId,
                                roomPassword = liveRoomAlert.roomPassword,
                                isPublished = true
                            )
                        } else {
                            RoomCredentialBox(
                                roomId = "",
                                roomPassword = "",
                                isPublished = false,
                                lockedSubtitle = "Room is LIVE! Tap to open lobby & view credentials if your entry is Approved."
                            )
                        }
                    }
                }
            }
        }

        item(key = "featured_header") {
            SectionHeaderRow(
                title = "FEATURED LOBBIES",
                actionText = "View All",
                onActionClick = { onOpenTournaments(TournamentFilter.ALL) }
            )
        }

        if (uiState.isLoading && activeTournaments.isEmpty()) {
            item(key = "home_loading") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                    border = BorderStroke(1.dp, GunmetalBorder),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = GoldBright,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Syncing live guild lobbies from Firebase...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else if (activeTournaments.isEmpty()) {
            item(key = "home_empty_lobbies") {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                    border = BorderStroke(1.dp, GunmetalBorder),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SportsEsports,
                                contentDescription = null,
                                tint = GoldBright,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "NO ACTIVE LOBBIES YET",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = if (uiState.isAdmin) {
                                "Create a Solo, Duo or Squad Free Fire lobby from Admin -> Create Lobby."
                            } else {
                                "Guild Admins haven't posted the next Solo, Duo or Squad lobby yet. Check back soon!"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            items(activeTournaments, key = { "home_t_${it.id}" }) { tournament ->
                val myReg = uiState.registrations.firstOrNull {
                    it.tournamentId == tournament.id && it.userId == uiState.currentUserId
                }
                HomeTournamentQuickCard(
                    tournament = tournament,
                    myRegistration = myReg,
                    onRegisterClick = { onRegisterClick(tournament) },
                    onLobbyClick = { onOpenLobbyClick(tournament) }
                )
            }
        }

        if (topLeader != null) {
            item(key = "top_leader_preview") {
                SectionHeaderRow(
                    title = "GUILD STANDINGS",
                    actionText = "History",
                    onActionClick = onOpenMatchHistory
                )
                Spacer(modifier = Modifier.height(10.dp))
                Card(
                    onClick = onOpenLeaderboard,
                    colors = CardDefaults.cardColors(containerColor = CarbonSurface),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f)),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_top_leader_card")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(GoldContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = "Top Ranked Player",
                                tint = GoldBright,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "#1 • ${topLeader.playerIgn}",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "UID ${topLeader.maskedUid} • ${topLeader.badge} • ${topLeader.wins} Wins • ${topLeader.verifiedKills} Kills",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${topLeader.totalPoints} Pts",
                                style = MaterialTheme.typography.titleLarge,
                                color = GoldBright
                            )
                            Text(
                                text = "Leaderboard →",
                                style = MaterialTheme.typography.labelSmall,
                                color = CrimsonPrimary
                            )
                        }
                    }
                }
            }
        }

        item(key = "whatsapp_support") {
            WhatsAppSupportCard()
        }

        item(key = "privacy_disclaimer") {
            GuildCloudPrivacyBanner()
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun GuildHeroBannerCard(
    liveCount: Int,
    upcomingCount: Int,
    onSoloQuickClick: () -> Unit,
    onDuoQuickClick: () -> Unit,
    onSquadQuickClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.55f)),
        colors = CardDefaults.cardColors(containerColor = CarbonSurface)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_hero_arena_1796702191698),
                contentDescription = "MH Legacy Guild esports arena background",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(226.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(226.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                VoidBlack.copy(alpha = 0.45f),
                                VoidBlack.copy(alpha = 0.88f),
                                VoidBlack.copy(alpha = 0.97f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_guild_crest_1796702191949),
                        contentDescription = "MH Legacy Guild Emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Surface(
                            color = CrimsonContainer,
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, CrimsonPrimary.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = "FIREBASE LIVE ARENA • FREE ENTRY",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldBright,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "MH^LEGACY GUILD",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "$liveCount Live • $upcomingCount Upcoming Free Fire Rooms",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                Text(
                    text = "Compete in free Solo, Duo & Squad Free Fire custom rooms. Earn +25 pts per verified kill, Booyah points, and guild badges.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onSoloQuickClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonAccent,
                            contentColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("home_solo_btn")
                    ) {
                        Text(
                            text = "SOLO",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    OutlinedButton(
                        onClick = onDuoQuickClick,
                        border = BorderStroke(1.dp, GoldPrimary),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = GoldContainer.copy(alpha = 0.45f),
                            contentColor = GoldBright
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("home_duo_btn")
                    ) {
                        Text(
                            text = "DUO",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    OutlinedButton(
                        onClick = onSquadQuickClick,
                        border = BorderStroke(1.dp, GoldBright),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = CrimsonContainer.copy(alpha = 0.65f),
                            contentColor = GoldBright
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("home_squad_btn")
                    ) {
                        Text(
                            text = "SQUAD",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTournamentQuickCard(
    tournament: Tournament,
    myRegistration: Registration?,
    onRegisterClick: () -> Unit,
    onLobbyClick: () -> Unit
) {
    val fillProgress = (tournament.approvedCount.toFloat() / tournament.maxSlots.coerceAtLeast(1L)).coerceIn(0f, 1f)
    val canRegister = myRegistration == null || myRegistration.registrationStatus == RegistrationStatus.REJECTED

    Card(
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        border = BorderStroke(1.dp, GunmetalBorder),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ModeBadge(mode = tournament.tournamentMode)
                    TournamentStatusPill(status = tournament.tournamentStatus)
                }
                Text(
                    text = "${tournament.totalPrizePoints} Pts • ${tournament.winnerBadge}",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = tournament.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${tournament.mapName} • ${tournament.scheduleLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val entryText = tournament.entryLabel.ifBlank { "FREE ENTRY" }
                Text(
                    text = "$entryText • +${tournament.killPoints} Pts/Kill",
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (myRegistration != null) {
                        RegistrationStatusPill(status = myRegistration.registrationStatus)
                    }
                    Text(
                        text = "${tournament.approvedCount}/${tournament.maxSlots} Approved",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            LinearProgressIndicator(
                progress = { fillProgress },
                color = CrimsonPrimary,
                trackColor = GunmetalElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )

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
                            .testTag("home_register_${tournament.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.HowToReg,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (myRegistration != null) "RE-REGISTER" else "REGISTER",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                OutlinedButton(
                    onClick = onLobbyClick,
                    border = BorderStroke(1.dp, GunmetalBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("home_lobby_${tournament.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "ROOM & ROSTER",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminOnlyQuickLaunchCard(
    pendingCount: Int,
    liveRoomsCount: Int,
    onOpenAdminPanel: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CarbonSurface),
        border = BorderStroke(1.dp, CrimsonPrimary.copy(alpha = 0.75f)),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_admin_panel_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        contentDescription = "Private Admin Panel",
                        tint = GoldBright,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "ADMIN PANEL • PRIVATE",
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
                        text = "ONLY YOU",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = "Create Solo / Duo / Squad lobbies, set Room ID, Password, Time & Entry, and approve players. ($pendingCount pending • $liveRoomsCount live rooms)",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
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
                    .testTag("home_admin_panel_btn")
            ) {
                Text(
                    text = "OPEN ADMIN LOBBY CREATOR",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    MyApplicationTheme {
        HomeScreen(
            uiState = GuildUiState(
                isLoading = false,
                tournaments = listOf(
                    Tournament(
                        id = "preview_1",
                        title = "MH^LEGACY Solo Night",
                        mode = TournamentMode.SOLO.name,
                        mapName = "Bermuda",
                        scheduleLabel = "8:30 PM IST",
                        status = TournamentStatus.LIVE.name,
                        maxSlots = 48L,
                        approvedCount = 24L
                    )
                )
            ),
            onOpenTournaments = {},
            onRegisterClick = {},
            onOpenLobbyClick = {},
            onOpenLeaderboard = {},
            onOpenMatchHistory = {},
            onOpenAlerts = {}
        )
    }
}
