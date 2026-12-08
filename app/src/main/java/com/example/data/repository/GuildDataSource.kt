package com.example.data.repository

import com.example.data.model.AlertAudience
import com.example.data.model.LeaderboardEntry
import com.example.data.model.MatchHistoryEntry
import com.example.data.model.PublicRosterEntry
import com.example.data.model.Registration
import com.example.data.model.RoomAlert
import com.example.data.model.RoomCredentials
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import kotlinx.coroutines.flow.Flow

interface GuildDataSource {
    fun observeIsAdmin(userId: String, email: String?, emailVerified: Boolean): Flow<Boolean>
    fun observeTournaments(): Flow<List<Tournament>>
    fun observeRegistrations(userId: String, isAdmin: Boolean): Flow<List<Registration>>
    fun observePublicRoster(tournamentId: String): Flow<List<PublicRosterEntry>>
    fun observeRoomCredentials(tournamentId: String): Flow<RoomCredentials?>
    fun observeRoomAlerts(userId: String, isAdmin: Boolean): Flow<List<RoomAlert>>
    fun observeReadAlertIds(userId: String): Flow<Set<String>>
    fun observeLeaderboard(): Flow<List<LeaderboardEntry>>
    fun observeMatchHistory(): Flow<List<MatchHistoryEntry>>

    suspend fun ensureUserProfile(userId: String, displayName: String)

    suspend fun registerPlayer(
        tournament: Tournament,
        playerIgn: String,
        playerUid: String,
        partnerIgn: String,
        partnerUid: String,
        squadNote: String,
        squadMember3Ign: String = "",
        squadMember3Uid: String = "",
        squadMember4Ign: String = "",
        squadMember4Uid: String = ""
    ): Result<Unit>

    suspend fun approveRegistration(registration: Registration): Result<Unit>
    suspend fun rejectRegistration(registration: Registration): Result<Unit>

    suspend fun createTournament(
        title: String,
        mode: TournamentMode,
        mapName: String,
        scheduleLabel: String,
        entryLabel: String = "FREE ENTRY",
        roomId: String = "",
        roomPassword: String = "",
        publishRoomNow: Boolean = false,
        firstPrizePoints: Long,
        secondPrizePoints: Long,
        thirdPrizePoints: Long,
        killPoints: Long,
        winnerBadge: String,
        maxSlots: Long
    ): Result<Unit>

    suspend fun deleteTournament(tournamentId: String): Result<Unit>

    suspend fun saveRoomCredentials(
        tournamentId: String,
        roomId: String,
        password: String,
        publish: Boolean
    ): Result<Unit>

    suspend fun sendRoomAlert(
        tournament: Tournament,
        title: String,
        message: String,
        roomId: String,
        roomPassword: String,
        audience: AlertAudience,
        registrations: List<Registration>
    ): Result<RoomAlert>

    suspend fun markAlertRead(userId: String, alertId: String): Result<Unit>
    suspend fun markAllAlertsRead(userId: String, unreadAlertIds: List<String>): Result<Unit>

    suspend fun recordMatchResult(
        tournament: Tournament,
        winnerIgn: String,
        winnerUid: String,
        winnerPoints: Long,
        winnerBadge: String,
        topFraggerIgn: String,
        topFraggerKills: Long,
        runnerUpIgn: String,
        thirdPlaceIgn: String
    ): Result<Unit>
}
