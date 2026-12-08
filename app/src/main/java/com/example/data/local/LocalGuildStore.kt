package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AlertAudience
import com.example.data.model.LeaderboardEntry
import com.example.data.model.MatchHistoryEntry
import com.example.data.model.PublicRosterEntry
import com.example.data.model.Registration
import com.example.data.model.RegistrationStatus
import com.example.data.model.RoomAlert
import com.example.data.model.RoomCredentials
import com.example.data.model.Tournament
import com.example.data.model.TournamentMode
import com.example.data.model.TournamentStatus
import com.example.data.model.maskFreeFireUid
import com.example.data.repository.GuildDataSource
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

val Context.guildLocalDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "mh_legacy_guild_local_store"
)

class LocalGuildStore(
    private val dataStore: DataStore<Preferences>,
    private val activeUserIdProvider: () -> String,
    private val adminModeFlow: Flow<Boolean>
) : GuildDataSource {

    constructor(
        context: Context,
        activeUserIdProvider: () -> String,
        adminModeFlow: Flow<Boolean>
    ) : this(
        dataStore = context.applicationContext.guildLocalDataStore,
        activeUserIdProvider = activeUserIdProvider,
        adminModeFlow = adminModeFlow
    )

    private object Keys {
        val TOURNAMENTS_JSON = stringPreferencesKey("tournaments_json")
        val REGISTRATIONS_JSON = stringPreferencesKey("registrations_json")
        val CREDENTIALS_JSON = stringPreferencesKey("credentials_json")
        val ALERTS_JSON = stringPreferencesKey("alerts_json")
        val READ_ALERTS_JSON = stringPreferencesKey("read_alerts_json")
        val LEADERBOARD_JSON = stringPreferencesKey("leaderboard_json")
        val MATCH_HISTORY_JSON = stringPreferencesKey("match_history_json")
    }

    private val prefsFlow: Flow<Preferences> = dataStore.data.catch { exception ->
        if (exception is IOException) {
            emit(emptyPreferences())
        } else {
            throw exception
        }
    }

    override fun observeIsAdmin(userId: String, email: String?, emailVerified: Boolean): Flow<Boolean> =
        adminModeFlow

    override fun observeTournaments(): Flow<List<Tournament>> =
        prefsFlow.map { prefs ->
            decodeTournaments(prefs[Keys.TOURNAMENTS_JSON]).sortedBy { it.sortOrder }
        }

    override fun observeRegistrations(userId: String, isAdmin: Boolean): Flow<List<Registration>> =
        prefsFlow.map { prefs ->
            val all = decodeRegistrations(prefs[Keys.REGISTRATIONS_JSON])
            val filtered = if (isAdmin) all else all.filter { it.userId == userId }
            filtered.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }

    override fun observePublicRoster(tournamentId: String): Flow<List<PublicRosterEntry>> =
        prefsFlow.map { prefs ->
            decodeRegistrations(prefs[Keys.REGISTRATIONS_JSON])
                .filter {
                    it.tournamentId == tournamentId &&
                        it.registrationStatus == RegistrationStatus.APPROVED
                }
                .map { reg ->
                    PublicRosterEntry(
                        id = reg.id,
                        tournamentId = reg.tournamentId,
                        playerIgn = reg.playerIgn,
                        maskedUid = reg.maskedUid.ifBlank { maskFreeFireUid(reg.playerUid) },
                        partnerIgn = reg.partnerIgn,
                        partnerMaskedUid = reg.partnerMaskedUid,
                        squadMember3Ign = reg.squadMember3Ign,
                        squadMember3MaskedUid = reg.squadMember3MaskedUid,
                        squadMember4Ign = reg.squadMember4Ign,
                        squadMember4MaskedUid = reg.squadMember4MaskedUid,
                        mode = reg.mode,
                        visibility = "PUBLIC",
                        createdAt = reg.createdAt
                    )
                }
        }

    override fun observeRoomCredentials(tournamentId: String): Flow<RoomCredentials?> =
        prefsFlow.map { prefs ->
            decodeCredentials(prefs[Keys.CREDENTIALS_JSON])[tournamentId]
        }

    override fun observeRoomAlerts(userId: String, isAdmin: Boolean): Flow<List<RoomAlert>> =
        prefsFlow.map { prefs ->
            val all = decodeAlerts(prefs[Keys.ALERTS_JSON])
            val filtered = if (isAdmin) all else all.filter { userId in it.recipientUids }
            filtered.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }

    override fun observeReadAlertIds(userId: String): Flow<Set<String>> =
        prefsFlow.map { prefs ->
            decodeReadAlerts(prefs[Keys.READ_ALERTS_JSON])[userId].orEmpty()
        }

    override fun observeLeaderboard(): Flow<List<LeaderboardEntry>> =
        prefsFlow.map { prefs ->
            decodeLeaderboard(prefs[Keys.LEADERBOARD_JSON])
                .sortedWith(
                    compareByDescending<LeaderboardEntry> { it.totalPoints }
                        .thenByDescending { it.verifiedKills }
                )
        }

    override fun observeMatchHistory(): Flow<List<MatchHistoryEntry>> =
        prefsFlow.map { prefs ->
            decodeMatchHistory(prefs[Keys.MATCH_HISTORY_JSON])
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }

    override suspend fun ensureUserProfile(userId: String, displayName: String) {
        // Profile fields (Name, Mobile, Free Fire UID) are managed via SessionPreferences.
    }

    override suspend fun registerPlayer(
        tournament: Tournament,
        playerIgn: String,
        playerUid: String,
        partnerIgn: String,
        partnerUid: String,
        squadNote: String,
        squadMember3Ign: String,
        squadMember3Uid: String,
        squadMember4Ign: String,
        squadMember4Uid: String
    ): Result<Unit> = runCatching {
        val uid = activeUserIdProvider().takeIf { it.isNotBlank() }
            ?: error("Please verify your mobile number and profile first.")
        val cleanIgn = playerIgn.trim()
        val cleanUid = playerUid.trim()
        val cleanPartnerIgn = partnerIgn.trim()
        val cleanPartnerUid = partnerUid.trim()
        val cleanMember3Ign = squadMember3Ign.trim()
        val cleanMember3Uid = squadMember3Uid.trim()
        val cleanMember4Ign = squadMember4Ign.trim()
        val cleanMember4Uid = squadMember4Uid.trim()
        val cleanNote = squadNote.trim().take(120)
        val mode = tournament.tournamentMode

        require(cleanIgn.length in 2..30) { "Enter a valid Free Fire IGN (2–30 characters)." }
        require(cleanUid.all { it.isDigit() } && cleanUid.length in 8..12) {
            "Free Fire UID must be 8 to 12 digits."
        }
        if (mode == TournamentMode.DUO || mode == TournamentMode.SQUAD) {
            require(cleanPartnerIgn.length in 2..30) {
                "Enter Player 2 Free Fire IGN (2–30 characters)."
            }
            require(cleanPartnerUid.all { it.isDigit() } && cleanPartnerUid.length in 8..12) {
                "Player 2 Free Fire UID must be 8 to 12 digits."
            }
            require(cleanUid != cleanPartnerUid) {
                "Primary player and Player 2 UIDs cannot be identical."
            }
        }
        if (mode == TournamentMode.SQUAD) {
            require(cleanMember3Ign.length in 2..30) {
                "Enter Player 3 Free Fire IGN (2–30 characters)."
            }
            require(cleanMember3Uid.all { it.isDigit() } && cleanMember3Uid.length in 8..12) {
                "Player 3 Free Fire UID must be 8 to 12 digits."
            }
            require(cleanMember4Ign.length in 2..30) {
                "Enter Player 4 Free Fire IGN (2–30 characters)."
            }
            require(cleanMember4Uid.all { it.isDigit() } && cleanMember4Uid.length in 8..12) {
                "Player 4 Free Fire UID must be 8 to 12 digits."
            }
            val uniqueUids = setOf(cleanUid, cleanPartnerUid, cleanMember3Uid, cleanMember4Uid)
            require(uniqueUids.size == 4) {
                "All 4 squad players must have unique Free Fire UIDs."
            }
        }

        val regId = "${tournament.id}_$uid"
        dataStore.edit { prefs ->
            val currentRegs = decodeRegistrations(prefs[Keys.REGISTRATIONS_JSON]).toMutableList()
            val existing = currentRegs.firstOrNull { it.id == regId }
            if (existing != null && existing.registrationStatus != RegistrationStatus.REJECTED) {
                error("You already have an active registration for ${tournament.title}.")
            }
            currentRegs.removeAll { it.id == regId }
            val now = Timestamp.now()
            val hasPartner = mode == TournamentMode.DUO || mode == TournamentMode.SQUAD
            val isSquad = mode == TournamentMode.SQUAD
            currentRegs.add(
                Registration(
                    id = regId,
                    tournamentId = tournament.id,
                    tournamentTitle = tournament.title.take(80),
                    mode = mode.name,
                    userId = uid,
                    playerIgn = cleanIgn,
                    playerUid = cleanUid,
                    maskedUid = maskFreeFireUid(cleanUid),
                    partnerIgn = if (hasPartner) cleanPartnerIgn else "",
                    partnerUid = if (hasPartner) cleanPartnerUid else "",
                    partnerMaskedUid = if (hasPartner) maskFreeFireUid(cleanPartnerUid) else "",
                    squadMember3Ign = if (isSquad) cleanMember3Ign else "",
                    squadMember3Uid = if (isSquad) cleanMember3Uid else "",
                    squadMember3MaskedUid = if (isSquad) maskFreeFireUid(cleanMember3Uid) else "",
                    squadMember4Ign = if (isSquad) cleanMember4Ign else "",
                    squadMember4Uid = if (isSquad) cleanMember4Uid else "",
                    squadMember4MaskedUid = if (isSquad) maskFreeFireUid(cleanMember4Uid) else "",
                    squadNote = cleanNote,
                    status = RegistrationStatus.PENDING.name,
                    createdAt = now,
                    updatedAt = now
                )
            )
            prefs[Keys.REGISTRATIONS_JSON] = encodeRegistrations(currentRegs)
        }
    }

    override suspend fun approveRegistration(registration: Registration): Result<Unit> = runCatching {
        dataStore.edit { prefs ->
            val regs = decodeRegistrations(prefs[Keys.REGISTRATIONS_JSON]).toMutableList()
            val idx = regs.indexOfFirst { it.id == registration.id }
            val wasAlreadyApproved = idx >= 0 && regs[idx].registrationStatus == RegistrationStatus.APPROVED
            if (idx >= 0) {
                regs[idx] = regs[idx].copy(
                    status = RegistrationStatus.APPROVED.name,
                    updatedAt = Timestamp.now()
                )
                prefs[Keys.REGISTRATIONS_JSON] = encodeRegistrations(regs)
            }
            if (!wasAlreadyApproved) {
                val tournaments = decodeTournaments(prefs[Keys.TOURNAMENTS_JSON]).toMutableList()
                val tIdx = tournaments.indexOfFirst { it.id == registration.tournamentId }
                if (tIdx >= 0) {
                    val t = tournaments[tIdx]
                    tournaments[tIdx] = t.copy(
                        approvedCount = (t.approvedCount + 1L).coerceAtMost(t.maxSlots),
                        updatedAt = Timestamp.now()
                    )
                    prefs[Keys.TOURNAMENTS_JSON] = encodeTournaments(tournaments)
                }
            }
        }
    }

    override suspend fun rejectRegistration(registration: Registration): Result<Unit> = runCatching {
        dataStore.edit { prefs ->
            val regs = decodeRegistrations(prefs[Keys.REGISTRATIONS_JSON]).toMutableList()
            val idx = regs.indexOfFirst { it.id == registration.id }
            val wasApproved = idx >= 0 && regs[idx].registrationStatus == RegistrationStatus.APPROVED
            if (idx >= 0) {
                regs[idx] = regs[idx].copy(
                    status = RegistrationStatus.REJECTED.name,
                    updatedAt = Timestamp.now()
                )
                prefs[Keys.REGISTRATIONS_JSON] = encodeRegistrations(regs)
            }
            if (wasApproved) {
                val tournaments = decodeTournaments(prefs[Keys.TOURNAMENTS_JSON]).toMutableList()
                val tIdx = tournaments.indexOfFirst { it.id == registration.tournamentId }
                if (tIdx >= 0) {
                    val t = tournaments[tIdx]
                    tournaments[tIdx] = t.copy(
                        approvedCount = (t.approvedCount - 1L).coerceAtLeast(0L),
                        updatedAt = Timestamp.now()
                    )
                    prefs[Keys.TOURNAMENTS_JSON] = encodeTournaments(tournaments)
                }
            }
        }
    }

    override suspend fun createTournament(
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
        maxSlots: Long
    ): Result<Unit> = runCatching {
        val uid = activeUserIdProvider().takeIf { it.isNotBlank() }
            ?: error("Please complete setup first.")
        val cleanTitle = title.trim()
        val cleanMap = mapName.trim()
        val cleanSchedule = scheduleLabel.trim()
        val cleanEntry = entryLabel.trim().ifBlank { "FREE ENTRY" }
        val cleanRoomId = roomId.trim().take(32)
        val cleanRoomPassword = roomPassword.trim().take(32)
        val cleanBadge = winnerBadge.trim().ifBlank { "Gold Crown" }

        require(cleanTitle.length in 3..80) { "Tournament title must be 3–80 characters." }
        require(cleanMap.length in 2..30) { "Enter a valid map name." }
        require(cleanSchedule.length in 2..50) { "Enter match time (e.g., Tonight 8:30 PM IST)." }
        require(cleanEntry.length in 1..30) { "Entry label must be 1–30 characters." }
        require(!cleanEntry.contains('₹') && !cleanEntry.contains('$')) {
            "Only free points & badges tournaments are supported."
        }
        require(cleanRoomId.isEmpty() == cleanRoomPassword.isEmpty()) {
            "Enter both Room ID and Password, or leave both blank."
        }
        require(!publishRoomNow || cleanRoomId.isNotEmpty()) {
            "Enter Room ID and Password before publishing immediately."
        }

        val hasCredentials = cleanRoomId.isNotEmpty() && cleanRoomPassword.isNotEmpty()
        val isPublishedNow = hasCredentials && publishRoomNow
        val initialStatus = if (isPublishedNow) TournamentStatus.LIVE.name else TournamentStatus.UPCOMING.name
        val tournamentId = "lobby_${UUID.randomUUID().toString().take(8)}"
        val now = Timestamp.now()

        dataStore.edit { prefs ->
            val tournaments = decodeTournaments(prefs[Keys.TOURNAMENTS_JSON]).toMutableList()
            tournaments.add(
                Tournament(
                    id = tournamentId,
                    title = cleanTitle,
                    mode = mode.name,
                    mapName = cleanMap,
                    scheduleLabel = cleanSchedule,
                    entryLabel = cleanEntry,
                    killPoints = killPoints.coerceIn(0L, 1000L),
                    firstPrizePoints = firstPrizePoints.coerceIn(0L, 100000L),
                    secondPrizePoints = secondPrizePoints.coerceIn(0L, 100000L),
                    thirdPrizePoints = thirdPrizePoints.coerceIn(0L, 100000L),
                    winnerBadge = cleanBadge.take(40),
                    maxSlots = maxSlots.coerceIn(2L, 100L),
                    approvedCount = 0L,
                    status = initialStatus,
                    roomPublished = isPublishedNow,
                    sortOrder = System.currentTimeMillis() / 1000L,
                    visibility = "PUBLIC",
                    createdBy = uid,
                    createdAt = now,
                    updatedAt = now
                )
            )
            prefs[Keys.TOURNAMENTS_JSON] = encodeTournaments(tournaments)

            if (hasCredentials) {
                val creds = decodeCredentials(prefs[Keys.CREDENTIALS_JSON]).toMutableMap()
                creds[tournamentId] = RoomCredentials(
                    id = "credentials",
                    tournamentId = tournamentId,
                    roomId = cleanRoomId,
                    roomPassword = cleanRoomPassword,
                    published = isPublishedNow,
                    updatedBy = uid,
                    updatedAt = now
                )
                prefs[Keys.CREDENTIALS_JSON] = encodeCredentials(creds)
            }
        }
    }

    override suspend fun deleteTournament(tournamentId: String): Result<Unit> = runCatching {
        dataStore.edit { prefs ->
            val tournaments = decodeTournaments(prefs[Keys.TOURNAMENTS_JSON])
                .filterNot { it.id == tournamentId }
            prefs[Keys.TOURNAMENTS_JSON] = encodeTournaments(tournaments)

            val creds = decodeCredentials(prefs[Keys.CREDENTIALS_JSON]).toMutableMap()
            if (creds.remove(tournamentId) != null) {
                prefs[Keys.CREDENTIALS_JSON] = encodeCredentials(creds)
            }

            val regs = decodeRegistrations(prefs[Keys.REGISTRATIONS_JSON])
                .filterNot { it.tournamentId == tournamentId }
            prefs[Keys.REGISTRATIONS_JSON] = encodeRegistrations(regs)

            val alerts = decodeAlerts(prefs[Keys.ALERTS_JSON])
                .filterNot { it.tournamentId == tournamentId }
            prefs[Keys.ALERTS_JSON] = encodeAlerts(alerts)
        }
    }

    override suspend fun saveRoomCredentials(
        tournamentId: String,
        roomId: String,
        password: String,
        publish: Boolean
    ): Result<Unit> = runCatching {
        val uid = activeUserIdProvider().takeIf { it.isNotBlank() } ?: "admin"
        val cleanRoomId = roomId.trim().take(32)
        val cleanPass = password.trim().take(32)
        require(cleanRoomId.isNotEmpty() && cleanPass.isNotEmpty()) {
            "Enter both Room ID and Password."
        }
        val now = Timestamp.now()
        dataStore.edit { prefs ->
            val creds = decodeCredentials(prefs[Keys.CREDENTIALS_JSON]).toMutableMap()
            creds[tournamentId] = RoomCredentials(
                id = "credentials",
                tournamentId = tournamentId,
                roomId = cleanRoomId,
                roomPassword = cleanPass,
                published = publish,
                updatedBy = uid,
                updatedAt = now
            )
            prefs[Keys.CREDENTIALS_JSON] = encodeCredentials(creds)

            val tournaments = decodeTournaments(prefs[Keys.TOURNAMENTS_JSON]).toMutableList()
            val tIdx = tournaments.indexOfFirst { it.id == tournamentId }
            if (tIdx >= 0) {
                tournaments[tIdx] = tournaments[tIdx].copy(
                    roomPublished = publish,
                    status = if (publish) TournamentStatus.LIVE.name else TournamentStatus.UPCOMING.name,
                    updatedAt = now
                )
                prefs[Keys.TOURNAMENTS_JSON] = encodeTournaments(tournaments)
            }
        }
    }

    override suspend fun sendRoomAlert(
        tournament: Tournament,
        title: String,
        message: String,
        roomId: String,
        roomPassword: String,
        audience: AlertAudience,
        registrations: List<Registration>
    ): Result<RoomAlert> = runCatching {
        val uid = activeUserIdProvider().takeIf { it.isNotBlank() } ?: "admin"
        val cleanRoomId = roomId.trim().take(32)
        val cleanPass = roomPassword.trim().take(32)
        require(cleanRoomId.isNotEmpty() && cleanPass.isNotEmpty()) {
            "Enter both Room ID and Password before sending an alert."
        }

        val cleanTitle = title.trim().ifEmpty { "Room ID & Password Live" }.take(80)
        val cleanMessage = message.trim()
            .ifEmpty { "Join the custom room 10 mins before match start using your registered Free Fire UID." }
            .take(300)

        val activeRegs = registrations.filter {
            it.tournamentId == tournament.id && it.registrationStatus != RegistrationStatus.REJECTED
        }
        val targets = when (audience) {
            AlertAudience.APPROVED_ONLY -> activeRegs.filter { it.registrationStatus == RegistrationStatus.APPROVED }
            AlertAudience.ALL_REGISTERED -> activeRegs
        }
        val recipientUids = targets.map { it.userId }.distinct().ifEmpty { listOf(uid) }.take(100)
        val summary = if (targets.isEmpty()) {
            "Broadcasted to Admin & lobby"
        } else {
            val preview = targets.take(3).joinToString(", ") { reg ->
                "${reg.playerIgn} (${reg.maskedUid.ifBlank { maskFreeFireUid(reg.playerUid) }})"
            }
            if (targets.size > 3) "$preview +${targets.size - 3} more" else preview
        }.take(200)

        val alertId = "alert_${UUID.randomUUID().toString().take(8)}"
        val now = Timestamp.now()
        val createdAlert = RoomAlert(
            id = alertId,
            tournamentId = tournament.id,
            tournamentTitle = tournament.title.take(80),
            mode = tournament.mode,
            title = cleanTitle,
            message = cleanMessage,
            roomId = cleanRoomId,
            roomPassword = cleanPass,
            audience = audience.name,
            recipientUids = recipientUids,
            recipientCount = targets.size.toLong(),
            recipientSummary = summary,
            createdBy = uid,
            createdAt = now
        )

        dataStore.edit { prefs ->
            val creds = decodeCredentials(prefs[Keys.CREDENTIALS_JSON]).toMutableMap()
            creds[tournament.id] = RoomCredentials(
                id = "credentials",
                tournamentId = tournament.id,
                roomId = cleanRoomId,
                roomPassword = cleanPass,
                published = true,
                updatedBy = uid,
                updatedAt = now
            )
            prefs[Keys.CREDENTIALS_JSON] = encodeCredentials(creds)

            val tournaments = decodeTournaments(prefs[Keys.TOURNAMENTS_JSON]).toMutableList()
            val tIdx = tournaments.indexOfFirst { it.id == tournament.id }
            if (tIdx >= 0) {
                tournaments[tIdx] = tournaments[tIdx].copy(
                    roomPublished = true,
                    status = TournamentStatus.LIVE.name,
                    updatedAt = now
                )
                prefs[Keys.TOURNAMENTS_JSON] = encodeTournaments(tournaments)
            }

            val alerts = decodeAlerts(prefs[Keys.ALERTS_JSON]).toMutableList()
            alerts.add(0, createdAlert)
            prefs[Keys.ALERTS_JSON] = encodeAlerts(alerts)
        }
        createdAlert
    }

    override suspend fun markAlertRead(userId: String, alertId: String): Result<Unit> = runCatching {
        dataStore.edit { prefs ->
            val map = decodeReadAlerts(prefs[Keys.READ_ALERTS_JSON]).toMutableMap()
            val set = map[userId].orEmpty().toMutableSet()
            set.add(alertId)
            map[userId] = set
            prefs[Keys.READ_ALERTS_JSON] = encodeReadAlerts(map)
        }
    }

    override suspend fun markAllAlertsRead(userId: String, unreadAlertIds: List<String>): Result<Unit> = runCatching {
        if (unreadAlertIds.isEmpty()) return@runCatching
        dataStore.edit { prefs ->
            val map = decodeReadAlerts(prefs[Keys.READ_ALERTS_JSON]).toMutableMap()
            val set = map[userId].orEmpty().toMutableSet()
            set.addAll(unreadAlertIds)
            map[userId] = set
            prefs[Keys.READ_ALERTS_JSON] = encodeReadAlerts(map)
        }
    }

    override suspend fun recordMatchResult(
        tournament: Tournament,
        winnerIgn: String,
        winnerUid: String,
        winnerPoints: Long,
        winnerBadge: String,
        topFraggerIgn: String,
        topFraggerKills: Long,
        runnerUpIgn: String,
        thirdPlaceIgn: String
    ): Result<Unit> = runCatching {
        val cleanWinner = winnerIgn.trim()
        require(cleanWinner.length >= 2) {
            "Enter the winning player or duo IGN (at least 2 characters)."
        }
        val cleanFragger = topFraggerIgn.trim().ifEmpty { cleanWinner }.take(60)
        val cleanBadge = winnerBadge.trim().ifEmpty { tournament.winnerBadge }.take(40)
        val kills = topFraggerKills.coerceIn(0L, 100L)
        val pts = winnerPoints.coerceIn(0L, 100000L)
        val maskedWinnerUid = if (winnerUid.isNotBlank()) maskFreeFireUid(winnerUid) else "••••••"
        val totalAwarded = pts + tournament.secondPrizePoints + tournament.thirdPrizePoints + (kills * tournament.killPoints)
        val dateLabel = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())
        val now = Timestamp.now()

        dataStore.edit { prefs ->
            val tournaments = decodeTournaments(prefs[Keys.TOURNAMENTS_JSON]).toMutableList()
            val tIdx = tournaments.indexOfFirst { it.id == tournament.id }
            if (tIdx >= 0) {
                tournaments[tIdx] = tournaments[tIdx].copy(
                    status = TournamentStatus.COMPLETED.name,
                    roomPublished = false,
                    updatedAt = now
                )
                prefs[Keys.TOURNAMENTS_JSON] = encodeTournaments(tournaments)
            }

            val history = decodeMatchHistory(prefs[Keys.MATCH_HISTORY_JSON]).toMutableList()
            history.add(
                0,
                MatchHistoryEntry(
                    id = "mh_${UUID.randomUUID().toString().take(8)}",
                    tournamentId = tournament.id,
                    tournamentTitle = tournament.title.take(80),
                    mode = tournament.mode,
                    mapName = tournament.mapName.take(30),
                    dateLabel = dateLabel,
                    winnerIgn = cleanWinner.take(60),
                    winnerMaskedUid = maskedWinnerUid,
                    winnerPoints = pts,
                    winnerBadge = cleanBadge,
                    topFraggerIgn = cleanFragger,
                    topFraggerKills = kills,
                    runnerUpIgn = runnerUpIgn.trim().ifEmpty { "—" }.take(60),
                    thirdPlaceIgn = thirdPlaceIgn.trim().ifEmpty { "—" }.take(60),
                    totalPointsAwarded = totalAwarded,
                    visibility = "PUBLIC",
                    createdAt = now
                )
            )
            prefs[Keys.MATCH_HISTORY_JSON] = encodeMatchHistory(history)

            val leaders = decodeLeaderboard(prefs[Keys.LEADERBOARD_JSON]).toMutableList()
            val winnerKey = cleanWinner.lowercase(Locale.US).replace(Regex("[^a-z0-9_\\-]"), "_").take(64)
                .ifEmpty { "player_${System.currentTimeMillis()}" }
            val winnerKillsDelta = if (cleanFragger.equals(cleanWinner, ignoreCase = true)) kills else 0L
            val winnerKillPtsDelta = winnerKillsDelta * tournament.killPoints
            val wIdx = leaders.indexOfFirst { it.id == winnerKey }
            if (wIdx >= 0) {
                val prev = leaders[wIdx]
                leaders[wIdx] = prev.copy(
                    playerIgn = cleanWinner.take(60),
                    maskedUid = maskedWinnerUid,
                    preferredMode = tournament.mode,
                    badge = cleanBadge,
                    matchesPlayed = prev.matchesPlayed + 1L,
                    wins = prev.wins + 1L,
                    verifiedKills = prev.verifiedKills + winnerKillsDelta,
                    prizePoints = prev.prizePoints + pts,
                    totalPoints = prev.totalPoints + pts + winnerKillPtsDelta,
                    updatedAt = now
                )
            } else {
                leaders.add(
                    LeaderboardEntry(
                        id = winnerKey,
                        playerIgn = cleanWinner.take(60),
                        maskedUid = maskedWinnerUid,
                        preferredMode = tournament.mode,
                        badge = cleanBadge,
                        matchesPlayed = 1L,
                        wins = 1L,
                        verifiedKills = winnerKillsDelta,
                        prizePoints = pts,
                        totalPoints = pts + winnerKillPtsDelta,
                        visibility = "PUBLIC",
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }

            if (!cleanFragger.equals(cleanWinner, ignoreCase = true) && kills > 0L) {
                val fraggerKey = cleanFragger.lowercase(Locale.US).replace(Regex("[^a-z0-9_\\-]"), "_").take(64)
                    .ifEmpty { "fragger_${System.currentTimeMillis()}" }
                val fragKillPts = kills * tournament.killPoints
                val fIdx = leaders.indexOfFirst { it.id == fraggerKey }
                if (fIdx >= 0) {
                    val prev = leaders[fIdx]
                    leaders[fIdx] = prev.copy(
                        playerIgn = cleanFragger,
                        preferredMode = tournament.mode,
                        badge = "Apex Fragger",
                        matchesPlayed = prev.matchesPlayed + 1L,
                        verifiedKills = prev.verifiedKills + kills,
                        totalPoints = prev.totalPoints + fragKillPts,
                        updatedAt = now
                    )
                } else {
                    leaders.add(
                        LeaderboardEntry(
                            id = fraggerKey,
                            playerIgn = cleanFragger,
                            maskedUid = "••••••",
                            preferredMode = tournament.mode,
                            badge = "Apex Fragger",
                            matchesPlayed = 1L,
                            wins = 0L,
                            verifiedKills = kills,
                            prizePoints = 0L,
                            totalPoints = fragKillPts,
                            visibility = "PUBLIC",
                            createdAt = now,
                            updatedAt = now
                        )
                    )
                }
            }
            prefs[Keys.LEADERBOARD_JSON] = encodeLeaderboard(leaders)
        }
    }

    private fun Long.toTimestamp(): Timestamp = Timestamp(Date(this))
    private fun Timestamp?.toMillis(): Long = this?.toDate()?.time ?: System.currentTimeMillis()

    private fun encodeTournaments(list: List<Tournament>): String = JSONArray().apply {
        list.forEach { t ->
            put(JSONObject().apply {
                put("id", t.id)
                put("title", t.title)
                put("mode", t.mode)
                put("mapName", t.mapName)
                put("scheduleLabel", t.scheduleLabel)
                put("entryLabel", t.entryLabel)
                put("killPoints", t.killPoints)
                put("firstPrizePoints", t.firstPrizePoints)
                put("secondPrizePoints", t.secondPrizePoints)
                put("thirdPrizePoints", t.thirdPrizePoints)
                put("winnerBadge", t.winnerBadge)
                put("maxSlots", t.maxSlots)
                put("approvedCount", t.approvedCount)
                put("status", t.status)
                put("roomPublished", t.roomPublished)
                put("sortOrder", t.sortOrder)
                put("visibility", t.visibility)
                put("createdBy", t.createdBy)
                put("createdAtMs", t.createdAt.toMillis())
                put("updatedAtMs", t.updatedAt.toMillis())
            })
        }
    }.toString()

    private fun decodeTournaments(raw: String?): List<Tournament> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val o = arr.getJSONObject(idx)
                Tournament(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    mode = o.optString("mode", TournamentMode.SOLO.name),
                    mapName = o.optString("mapName", "Bermuda"),
                    scheduleLabel = o.optString("scheduleLabel"),
                    entryLabel = o.optString("entryLabel", "FREE ENTRY"),
                    killPoints = o.optLong("killPoints", 25L),
                    firstPrizePoints = o.optLong("firstPrizePoints", 500L),
                    secondPrizePoints = o.optLong("secondPrizePoints", 300L),
                    thirdPrizePoints = o.optLong("thirdPrizePoints", 150L),
                    winnerBadge = o.optString("winnerBadge", "Gold Crown"),
                    maxSlots = o.optLong("maxSlots", 48L),
                    approvedCount = o.optLong("approvedCount", 0L),
                    status = o.optString("status", TournamentStatus.UPCOMING.name),
                    roomPublished = o.optBoolean("roomPublished", false),
                    sortOrder = o.optLong("sortOrder", 0L),
                    visibility = o.optString("visibility", "PUBLIC"),
                    createdBy = o.optString("createdBy"),
                    createdAt = o.optLong("createdAtMs", 0L).takeIf { it > 0L }?.toTimestamp(),
                    updatedAt = o.optLong("updatedAtMs", 0L).takeIf { it > 0L }?.toTimestamp()
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeRegistrations(list: List<Registration>): String = JSONArray().apply {
        list.forEach { r ->
            put(JSONObject().apply {
                put("id", r.id)
                put("tournamentId", r.tournamentId)
                put("tournamentTitle", r.tournamentTitle)
                put("mode", r.mode)
                put("userId", r.userId)
                put("playerIgn", r.playerIgn)
                put("playerUid", r.playerUid)
                put("maskedUid", r.maskedUid)
                put("partnerIgn", r.partnerIgn)
                put("partnerUid", r.partnerUid)
                put("partnerMaskedUid", r.partnerMaskedUid)
                put("squadMember3Ign", r.squadMember3Ign)
                put("squadMember3Uid", r.squadMember3Uid)
                put("squadMember3MaskedUid", r.squadMember3MaskedUid)
                put("squadMember4Ign", r.squadMember4Ign)
                put("squadMember4Uid", r.squadMember4Uid)
                put("squadMember4MaskedUid", r.squadMember4MaskedUid)
                put("squadNote", r.squadNote)
                put("status", r.status)
                put("createdAtMs", r.createdAt.toMillis())
                put("updatedAtMs", r.updatedAt.toMillis())
            })
        }
    }.toString()

    private fun decodeRegistrations(raw: String?): List<Registration> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val o = arr.getJSONObject(idx)
                Registration(
                    id = o.optString("id"),
                    tournamentId = o.optString("tournamentId"),
                    tournamentTitle = o.optString("tournamentTitle"),
                    mode = o.optString("mode", TournamentMode.SOLO.name),
                    userId = o.optString("userId"),
                    playerIgn = o.optString("playerIgn"),
                    playerUid = o.optString("playerUid"),
                    maskedUid = o.optString("maskedUid"),
                    partnerIgn = o.optString("partnerIgn"),
                    partnerUid = o.optString("partnerUid"),
                    partnerMaskedUid = o.optString("partnerMaskedUid"),
                    squadMember3Ign = o.optString("squadMember3Ign"),
                    squadMember3Uid = o.optString("squadMember3Uid"),
                    squadMember3MaskedUid = o.optString("squadMember3MaskedUid"),
                    squadMember4Ign = o.optString("squadMember4Ign"),
                    squadMember4Uid = o.optString("squadMember4Uid"),
                    squadMember4MaskedUid = o.optString("squadMember4MaskedUid"),
                    squadNote = o.optString("squadNote"),
                    status = o.optString("status", RegistrationStatus.PENDING.name),
                    createdAt = o.optLong("createdAtMs", 0L).takeIf { it > 0L }?.toTimestamp(),
                    updatedAt = o.optLong("updatedAtMs", 0L).takeIf { it > 0L }?.toTimestamp()
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeCredentials(map: Map<String, RoomCredentials>): String = JSONObject().apply {
        map.forEach { (tournamentId, cred) ->
            put(tournamentId, JSONObject().apply {
                put("id", cred.id)
                put("tournamentId", cred.tournamentId)
                put("roomId", cred.roomId)
                put("roomPassword", cred.roomPassword)
                put("published", cred.published)
                put("updatedBy", cred.updatedBy)
                put("updatedAtMs", cred.updatedAt.toMillis())
            })
        }
    }.toString()

    private fun decodeCredentials(raw: String?): Map<String, RoomCredentials> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, RoomCredentials>()
            obj.keys().forEach { key ->
                val o = obj.getJSONObject(key)
                result[key] = RoomCredentials(
                    id = o.optString("id", "credentials"),
                    tournamentId = o.optString("tournamentId", key),
                    roomId = o.optString("roomId"),
                    roomPassword = o.optString("roomPassword"),
                    published = o.optBoolean("published", false),
                    updatedBy = o.optString("updatedBy"),
                    updatedAt = o.optLong("updatedAtMs", 0L).takeIf { it > 0L }?.toTimestamp()
                )
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun encodeAlerts(list: List<RoomAlert>): String = JSONArray().apply {
        list.forEach { a ->
            put(JSONObject().apply {
                put("id", a.id)
                put("tournamentId", a.tournamentId)
                put("tournamentTitle", a.tournamentTitle)
                put("mode", a.mode)
                put("title", a.title)
                put("message", a.message)
                put("roomId", a.roomId)
                put("roomPassword", a.roomPassword)
                put("audience", a.audience)
                put("recipientUids", JSONArray(a.recipientUids))
                put("recipientCount", a.recipientCount)
                put("recipientSummary", a.recipientSummary)
                put("createdBy", a.createdBy)
                put("createdAtMs", a.createdAt.toMillis())
            })
        }
    }.toString()

    private fun decodeAlerts(raw: String?): List<RoomAlert> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val o = arr.getJSONObject(idx)
                val uidsArr = o.optJSONArray("recipientUids") ?: JSONArray()
                val recipientUids = List(uidsArr.length()) { i -> uidsArr.optString(i) }
                RoomAlert(
                    id = o.optString("id"),
                    tournamentId = o.optString("tournamentId"),
                    tournamentTitle = o.optString("tournamentTitle"),
                    mode = o.optString("mode", TournamentMode.SOLO.name),
                    title = o.optString("title"),
                    message = o.optString("message"),
                    roomId = o.optString("roomId"),
                    roomPassword = o.optString("roomPassword"),
                    audience = o.optString("audience", AlertAudience.APPROVED_ONLY.name),
                    recipientUids = recipientUids,
                    recipientCount = o.optLong("recipientCount", 0L),
                    recipientSummary = o.optString("recipientSummary"),
                    createdBy = o.optString("createdBy"),
                    createdAt = o.optLong("createdAtMs", 0L).takeIf { it > 0L }?.toTimestamp()
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeReadAlerts(map: Map<String, Set<String>>): String = JSONObject().apply {
        map.forEach { (userId, ids) ->
            put(userId, JSONArray(ids.toList()))
        }
    }.toString()

    private fun decodeReadAlerts(raw: String?): Map<String, Set<String>> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<String, Set<String>>()
            obj.keys().forEach { userId ->
                val arr = obj.optJSONArray(userId) ?: JSONArray()
                result[userId] = List(arr.length()) { i -> arr.optString(i) }.toSet()
            }
            result
        }.getOrDefault(emptyMap())
    }

    private fun encodeLeaderboard(list: List<LeaderboardEntry>): String = JSONArray().apply {
        list.forEach { e ->
            put(JSONObject().apply {
                put("id", e.id)
                put("playerIgn", e.playerIgn)
                put("maskedUid", e.maskedUid)
                put("preferredMode", e.preferredMode)
                put("badge", e.badge)
                put("matchesPlayed", e.matchesPlayed)
                put("wins", e.wins)
                put("verifiedKills", e.verifiedKills)
                put("prizePoints", e.prizePoints)
                put("totalPoints", e.totalPoints)
                put("visibility", e.visibility)
                put("createdAtMs", e.createdAt.toMillis())
                put("updatedAtMs", e.updatedAt.toMillis())
            })
        }
    }.toString()

    private fun decodeLeaderboard(raw: String?): List<LeaderboardEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val o = arr.getJSONObject(idx)
                LeaderboardEntry(
                    id = o.optString("id"),
                    playerIgn = o.optString("playerIgn"),
                    maskedUid = o.optString("maskedUid"),
                    preferredMode = o.optString("preferredMode", TournamentMode.SOLO.name),
                    badge = o.optString("badge", "Guild Elite"),
                    matchesPlayed = o.optLong("matchesPlayed", 0L),
                    wins = o.optLong("wins", 0L),
                    verifiedKills = o.optLong("verifiedKills", 0L),
                    prizePoints = o.optLong("prizePoints", 0L),
                    totalPoints = o.optLong("totalPoints", 0L),
                    visibility = o.optString("visibility", "PUBLIC"),
                    createdAt = o.optLong("createdAtMs", 0L).takeIf { it > 0L }?.toTimestamp(),
                    updatedAt = o.optLong("updatedAtMs", 0L).takeIf { it > 0L }?.toTimestamp()
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun encodeMatchHistory(list: List<MatchHistoryEntry>): String = JSONArray().apply {
        list.forEach { m ->
            put(JSONObject().apply {
                put("id", m.id)
                put("tournamentId", m.tournamentId)
                put("tournamentTitle", m.tournamentTitle)
                put("mode", m.mode)
                put("mapName", m.mapName)
                put("dateLabel", m.dateLabel)
                put("winnerIgn", m.winnerIgn)
                put("winnerMaskedUid", m.winnerMaskedUid)
                put("winnerPoints", m.winnerPoints)
                put("winnerBadge", m.winnerBadge)
                put("topFraggerIgn", m.topFraggerIgn)
                put("topFraggerKills", m.topFraggerKills)
                put("runnerUpIgn", m.runnerUpIgn)
                put("thirdPlaceIgn", m.thirdPlaceIgn)
                put("totalPointsAwarded", m.totalPointsAwarded)
                put("visibility", m.visibility)
                put("createdAtMs", m.createdAt.toMillis())
            })
        }
    }.toString()

    private fun decodeMatchHistory(raw: String?): List<MatchHistoryEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { idx ->
                val o = arr.getJSONObject(idx)
                MatchHistoryEntry(
                    id = o.optString("id"),
                    tournamentId = o.optString("tournamentId"),
                    tournamentTitle = o.optString("tournamentTitle"),
                    mode = o.optString("mode", TournamentMode.SOLO.name),
                    mapName = o.optString("mapName", "Bermuda"),
                    dateLabel = o.optString("dateLabel"),
                    winnerIgn = o.optString("winnerIgn"),
                    winnerMaskedUid = o.optString("winnerMaskedUid"),
                    winnerPoints = o.optLong("winnerPoints", 0L),
                    winnerBadge = o.optString("winnerBadge", "Gold Crown"),
                    topFraggerIgn = o.optString("topFraggerIgn"),
                    topFraggerKills = o.optLong("topFraggerKills", 0L),
                    runnerUpIgn = o.optString("runnerUpIgn", "—"),
                    thirdPlaceIgn = o.optString("thirdPlaceIgn", "—"),
                    totalPointsAwarded = o.optLong("totalPointsAwarded", 0L),
                    visibility = o.optString("visibility", "PUBLIC"),
                    createdAt = o.optLong("createdAtMs", 0L).takeIf { it > 0L }?.toTimestamp()
                )
            }
        }.getOrDefault(emptyList())
    }
}
