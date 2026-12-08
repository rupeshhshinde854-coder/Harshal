package com.example.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import com.example.data.repository.GuildDataSource
import com.example.data.repository.GuildRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    HOME("Home"),
    TOURNAMENTS("Tournaments"),
    RANKINGS("Rankings"),
    PROFILE("Profile"),
    ADMIN("Admin")
}

enum class TournamentFilter(val label: String) {
    ALL("All"),
    SOLO("Solo"),
    DUO("Duo"),
    SQUAD("Squad"),
    LIVE("Live"),
    UPCOMING("Upcoming")
}

enum class RankingsSubTab(val label: String) {
    LEADERBOARD("Leaderboard"),
    HISTORY("Match History")
}

enum class AdminSubTab(val label: String) {
    TOURNAMENTS("Create Lobby"),
    APPROVALS("Approvals"),
    ROOMS("Room ID & Pass")
}

private sealed interface StreamState<out T> {
    data object Loading : StreamState<Nothing>
    data class Ready<T>(val data: T) : StreamState<T>
    data class Error(val message: String) : StreamState<Nothing>
}

@Immutable
data class GuildUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val isAdmin: Boolean = false,
    val currentUserId: String = "",
    val tournaments: List<Tournament> = emptyList(),
    val registrations: List<Registration> = emptyList(),
    val leaderboard: List<LeaderboardEntry> = emptyList(),
    val matchHistory: List<MatchHistoryEntry> = emptyList(),
    val roomAlerts: List<RoomAlert> = emptyList(),
    val unreadAlertsCount: Int = 0,
    val pendingApprovalsCount: Int = 0,
    val approvedPlayersCount: Int = 0,
    val publishedRoomsCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class GuildViewModel(
    private val repository: GuildDataSource,
    private val currentUserId: String,
    private val userEmail: String?,
    private val isEmailVerified: Boolean,
    private val displayName: String,
    private val postSystemNotification: (RoomAlert) -> Boolean,
    initialAdminMode: Boolean = false
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(AppTab.HOME)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _tournamentFilter = MutableStateFlow(TournamentFilter.ALL)
    val tournamentFilter: StateFlow<TournamentFilter> = _tournamentFilter.asStateFlow()

    private val _rankingsSubTab = MutableStateFlow(RankingsSubTab.LEADERBOARD)
    val rankingsSubTab: StateFlow<RankingsSubTab> = _rankingsSubTab.asStateFlow()

    private val _adminSubTab = MutableStateFlow(AdminSubTab.TOURNAMENTS)
    val adminSubTab: StateFlow<AdminSubTab> = _adminSubTab.asStateFlow()

    private val _adminRegFilter = MutableStateFlow(RegistrationStatus.PENDING)
    val adminRegFilter: StateFlow<RegistrationStatus> = _adminRegFilter.asStateFlow()

    private val _selectedLobbyId = MutableStateFlow<String?>(null)
    private val _retryTrigger = MutableStateFlow(0)
    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private var hasInitializedAlerts = false
    private val seenAlertIds = mutableSetOf<String>()

    private fun <T> Flow<T>.asStreamState(label: String): Flow<StreamState<T>> =
        map<T, StreamState<T>> { StreamState.Ready(it) }
            .onStart { emit(StreamState.Loading) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val msg = (firestoreError ?: error).localizedMessage ?: "Failed to load $label"
                emit(StreamState.Error(msg))
            }

    private val initialBootstrappedAdmin: Boolean =
        GuildRepository.isBootstrappedAdminEmail(userEmail) && isEmailVerified

    val isAdminFlow: StateFlow<Boolean> = _retryTrigger
        .flatMapLatest {
            repository.observeIsAdmin(
                userId = currentUserId,
                email = userEmail,
                emailVerified = isEmailVerified
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = initialAdminMode || initialBootstrappedAdmin
        )

    private val tournamentsStateFlow: Flow<StreamState<List<Tournament>>> = _retryTrigger
        .flatMapLatest { repository.observeTournaments().asStreamState("tournaments") }

    private val registrationsStateFlow: Flow<StreamState<List<Registration>>> = combine(
        isAdminFlow,
        _retryTrigger
    ) { admin, _ -> admin }
        .flatMapLatest { admin ->
            repository.observeRegistrations(currentUserId, admin).asStreamState("registrations")
        }

    private val leaderboardStateFlow: Flow<StreamState<List<LeaderboardEntry>>> = _retryTrigger
        .flatMapLatest { repository.observeLeaderboard().asStreamState("leaderboard") }

    private val matchHistoryStateFlow: Flow<StreamState<List<MatchHistoryEntry>>> = _retryTrigger
        .flatMapLatest { repository.observeMatchHistory().asStreamState("match history") }

    private val alertsStateFlow: Flow<StreamState<List<RoomAlert>>> = combine(
        isAdminFlow,
        _retryTrigger
    ) { admin, _ -> admin }
        .flatMapLatest { admin ->
            combine(
                repository.observeRoomAlerts(currentUserId, admin),
                repository.observeReadAlertIds(currentUserId)
            ) { alerts, readIds ->
                alerts.map { alert -> alert.copy(isRead = alert.id in readIds) }
            }.asStreamState("room alerts")
        }

    val uiState: StateFlow<GuildUiState> = combine(
        isAdminFlow,
        tournamentsStateFlow,
        registrationsStateFlow,
        leaderboardStateFlow,
        matchHistoryStateFlow,
        alertsStateFlow
    ) { values ->
        val admin = values[0] as Boolean
        @Suppress("UNCHECKED_CAST")
        val tournamentsRes = values[1] as StreamState<List<Tournament>>
        @Suppress("UNCHECKED_CAST")
        val registrationsRes = values[2] as StreamState<List<Registration>>
        @Suppress("UNCHECKED_CAST")
        val leaderboardRes = values[3] as StreamState<List<LeaderboardEntry>>
        @Suppress("UNCHECKED_CAST")
        val historyRes = values[4] as StreamState<List<MatchHistoryEntry>>
        @Suppress("UNCHECKED_CAST")
        val alertsRes = values[5] as StreamState<List<RoomAlert>>

        if (!admin && _selectedTab.value == AppTab.ADMIN) {
            _selectedTab.value = AppTab.HOME
        }

        val tournaments = (tournamentsRes as? StreamState.Ready)?.data ?: emptyList()
        val registrations = (registrationsRes as? StreamState.Ready)?.data ?: emptyList()
        val leaderboard = (leaderboardRes as? StreamState.Ready)?.data ?: emptyList()
        val history = (historyRes as? StreamState.Ready)?.data ?: emptyList()
        val alerts = (alertsRes as? StreamState.Ready)?.data ?: emptyList()

        if (alertsRes is StreamState.Ready) {
            if (!hasInitializedAlerts) {
                hasInitializedAlerts = true
                seenAlertIds.addAll(alerts.map { it.id })
            } else {
                alerts.filter { it.id !in seenAlertIds && !it.isRead }.forEach { newAlert ->
                    seenAlertIds.add(newAlert.id)
                    postSystemNotification(newAlert)
                }
            }
        }

        val firstError = listOf(tournamentsRes, registrationsRes, leaderboardRes, historyRes, alertsRes)
            .filterIsInstance<StreamState.Error>()
            .firstOrNull()
            ?.message

        val stillLoading = tournamentsRes is StreamState.Loading && firstError == null

        GuildUiState(
            isLoading = stillLoading,
            errorMessage = firstError,
            isAdmin = admin,
            currentUserId = currentUserId,
            tournaments = tournaments,
            registrations = registrations,
            leaderboard = leaderboard,
            matchHistory = history,
            roomAlerts = alerts,
            unreadAlertsCount = alerts.count { !it.isRead },
            pendingApprovalsCount = registrations.count { it.registrationStatus == RegistrationStatus.PENDING },
            approvedPlayersCount = registrations.count { it.registrationStatus == RegistrationStatus.APPROVED },
            publishedRoomsCount = tournaments.count { it.roomPublished }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = GuildUiState(currentUserId = currentUserId)
    )

    val activeLobbyRoster: StateFlow<List<PublicRosterEntry>> = _selectedLobbyId
        .flatMapLatest { id ->
            if (id.isNullOrBlank()) flowOf(emptyList())
            else repository.observePublicRoster(id).catch { emit(emptyList()) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    val activeLobbyCredentials: StateFlow<RoomCredentials?> = combine(
        _selectedLobbyId,
        isAdminFlow,
        registrationsStateFlow
    ) { id, admin, regsState ->
        if (id.isNullOrBlank()) null
        else {
            val regs = (regsState as? StreamState.Ready)?.data ?: emptyList()
            val isApproved = regs.any {
                it.tournamentId == id && it.registrationStatus == RegistrationStatus.APPROVED
            }
            if (admin || isApproved) id else null
        }
    }
        .distinctUntilChanged()
        .flatMapLatest { authorizedTournamentId ->
            if (authorizedTournamentId == null) flowOf(null)
            else repository.observeRoomCredentials(authorizedTournamentId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = null
        )

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, displayName)
        }
    }

    fun retrySync() {
        _retryTrigger.value += 1
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, displayName)
        }
    }

    fun selectTab(tab: AppTab) {
        if (tab == AppTab.ADMIN && !uiState.value.isAdmin) {
            _toastEvents.tryEmit("Admin access is restricted to authorized accounts.")
            return
        }
        _selectedTab.value = tab
    }

    fun openTournamentsWithFilter(filter: TournamentFilter) {
        _tournamentFilter.value = filter
        _selectedTab.value = AppTab.TOURNAMENTS
    }

    fun setTournamentFilter(filter: TournamentFilter) {
        _tournamentFilter.value = filter
    }

    fun setRankingsSubTab(subTab: RankingsSubTab) {
        _rankingsSubTab.value = subTab
    }

    fun openMatchHistory() {
        _rankingsSubTab.value = RankingsSubTab.HISTORY
        _selectedTab.value = AppTab.RANKINGS
    }

    fun openProfile() {
        _selectedTab.value = AppTab.PROFILE
    }

    fun setAdminSubTab(subTab: AdminSubTab) {
        _adminSubTab.value = subTab
    }

    fun openAdminCreateLobby() {
        if (!uiState.value.isAdmin) {
            _toastEvents.tryEmit("Admin access is restricted to verified accounts.")
            return
        }
        _adminSubTab.value = AdminSubTab.TOURNAMENTS
        _selectedTab.value = AppTab.ADMIN
    }

    fun setAdminRegFilter(status: RegistrationStatus) {
        _adminRegFilter.value = status
    }

    fun setSelectedLobby(tournamentId: String?) {
        _selectedLobbyId.value = tournamentId
    }

    fun submitRegistration(
        tournament: Tournament,
        playerIgn: String,
        playerUid: String,
        partnerIgn: String,
        partnerUid: String,
        squadNote: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit,
        squadMember3Ign: String = "",
        squadMember3Uid: String = "",
        squadMember4Ign: String = "",
        squadMember4Uid: String = ""
    ) {
        viewModelScope.launch {
            val result = repository.registerPlayer(
                tournament = tournament,
                playerIgn = playerIgn,
                playerUid = playerUid,
                partnerIgn = partnerIgn,
                partnerUid = partnerUid,
                squadNote = squadNote,
                squadMember3Ign = squadMember3Ign,
                squadMember3Uid = squadMember3Uid,
                squadMember4Ign = squadMember4Ign,
                squadMember4Uid = squadMember4Uid
            )
            result.fold(
                onSuccess = {
                    _toastEvents.tryEmit("Registration submitted (Pending admin approval)")
                    onSuccess()
                },
                onFailure = { error ->
                    onError(error.localizedMessage ?: "Unable to register.")
                }
            )
        }
    }

    fun approveRegistration(registration: Registration) {
        if (!uiState.value.isAdmin) return
        viewModelScope.launch {
            repository.approveRegistration(registration).fold(
                onSuccess = { _toastEvents.tryEmit("${registration.playerIgn} approved") },
                onFailure = { _toastEvents.tryEmit(it.localizedMessage ?: "Approval failed") }
            )
        }
    }

    fun rejectRegistration(registration: Registration) {
        if (!uiState.value.isAdmin) return
        viewModelScope.launch {
            repository.rejectRegistration(registration).fold(
                onSuccess = { _toastEvents.tryEmit("${registration.playerIgn} rejected") },
                onFailure = { _toastEvents.tryEmit(it.localizedMessage ?: "Rejection failed") }
            )
        }
    }

    fun createTournament(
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
        onSuccess: () -> Unit,
        onError: (String) -> Unit = {}
    ) {
        if (!uiState.value.isAdmin) {
            val msg = "Admin access required to create lobbies."
            _toastEvents.tryEmit(msg)
            onError(msg)
            return
        }
        viewModelScope.launch {
            repository.createTournament(
                title = title,
                mode = mode,
                mapName = mapName,
                scheduleLabel = scheduleLabel,
                entryLabel = entryLabel,
                roomId = roomId,
                roomPassword = roomPassword,
                publishRoomNow = publishRoomNow,
                firstPrizePoints = firstPrizePoints,
                secondPrizePoints = secondPrizePoints,
                thirdPrizePoints = thirdPrizePoints,
                killPoints = killPoints,
                winnerBadge = winnerBadge,
                maxSlots = maxSlots
            ).fold(
                onSuccess = {
                    val hasCreds = roomId.isNotBlank() && roomPassword.isNotBlank()
                    val msg = when {
                        hasCreds && publishRoomNow -> "${mode.label} lobby & Room ID published!"
                        hasCreds -> "${mode.label} lobby & Room ID saved (hidden until live)!"
                        else -> "${mode.label} lobby created in Firestore!"
                    }
                    _toastEvents.tryEmit(msg)
                    onSuccess()
                },
                onFailure = {
                    val errMsg = it.localizedMessage ?: "Failed to create lobby"
                    _toastEvents.tryEmit(errMsg)
                    onError(errMsg)
                }
            )
        }
    }

    fun deleteTournament(
        tournament: Tournament,
        onSuccess: () -> Unit = {}
    ) {
        if (!uiState.value.isAdmin) {
            _toastEvents.tryEmit("Owner / Admin access required to delete lobbies.")
            return
        }
        viewModelScope.launch {
            repository.deleteTournament(tournament.id).fold(
                onSuccess = {
                    if (_selectedLobbyId.value == tournament.id) {
                        _selectedLobbyId.value = null
                    }
                    _toastEvents.tryEmit("${tournament.title} lobby deleted")
                    onSuccess()
                },
                onFailure = { err ->
                    _toastEvents.tryEmit(err.localizedMessage ?: "Failed to delete lobby")
                }
            )
        }
    }

    fun saveRoomCredentials(
        tournamentId: String,
        roomId: String,
        password: String,
        publish: Boolean,
        autoNotifyApproved: Boolean = true
    ) {
        if (!uiState.value.isAdmin) return
        viewModelScope.launch {
            val tournament = uiState.value.tournaments.firstOrNull { it.id == tournamentId }
            if (publish && autoNotifyApproved && tournament != null) {
                repository.sendRoomAlert(
                    tournament = tournament,
                    title = "Room ID & Password Live",
                    message = "Join the custom room 10 mins before match start using your registered Free Fire UID.",
                    roomId = roomId,
                    roomPassword = password,
                    audience = AlertAudience.APPROVED_ONLY,
                    registrations = uiState.value.registrations
                ).fold(
                    onSuccess = { alert ->
                        seenAlertIds.add(alert.id)
                        postSystemNotification(alert)
                        _toastEvents.tryEmit(
                            "Room published & ${alert.recipientCount} approved players notified"
                        )
                    },
                    onFailure = { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to publish room credentials") }
                )
            } else {
                repository.saveRoomCredentials(tournamentId, roomId, password, publish).fold(
                    onSuccess = {
                        val statusText = if (publish) {
                            "Room credentials published for approved players"
                        } else {
                            "Room credentials saved (hidden)"
                        }
                        _toastEvents.tryEmit(statusText)
                    },
                    onFailure = { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to save room credentials") }
                )
            }
        }
    }

    fun sendRoomAlert(
        tournament: Tournament,
        title: String,
        message: String,
        roomId: String,
        roomPassword: String,
        audience: AlertAudience
    ) {
        if (!uiState.value.isAdmin) return
        viewModelScope.launch {
            repository.sendRoomAlert(
                tournament = tournament,
                title = title,
                message = message,
                roomId = roomId,
                roomPassword = roomPassword,
                audience = audience,
                registrations = uiState.value.registrations
            ).fold(
                onSuccess = { alert ->
                    seenAlertIds.add(alert.id)
                    postSystemNotification(alert)
                    _toastEvents.tryEmit("Real-time room alert sent to ${alert.recipientCount} ${audience.label.lowercase()}")
                },
                onFailure = { error ->
                    _toastEvents.tryEmit(error.localizedMessage ?: "Unable to send room alert")
                }
            )
        }
    }

    fun markAlertRead(alertId: String) {
        viewModelScope.launch {
            repository.markAlertRead(currentUserId, alertId)
        }
    }

    fun markAllAlertsRead() {
        val unreadIds = uiState.value.roomAlerts.filter { !it.isRead }.map { it.id }
        viewModelScope.launch {
            repository.markAllAlertsRead(currentUserId, unreadIds).onSuccess {
                _toastEvents.tryEmit("All alerts marked read")
            }
        }
    }

    fun publishMatchResult(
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
    ) {
        if (!uiState.value.isAdmin) return
        viewModelScope.launch {
            repository.recordMatchResult(
                tournament = tournament,
                winnerIgn = winnerIgn,
                winnerUid = winnerUid,
                winnerPoints = winnerPoints,
                winnerBadge = winnerBadge,
                topFraggerIgn = topFraggerIgn,
                topFraggerKills = topFraggerKills,
                runnerUpIgn = runnerUpIgn,
                thirdPlaceIgn = thirdPlaceIgn
            ).fold(
                onSuccess = {
                    _toastEvents.tryEmit("Match result & badges saved to Firestore")
                    onSuccess()
                },
                onFailure = { err ->
                    _toastEvents.tryEmit(err.localizedMessage ?: "Could not save match result")
                }
            )
        }
    }
}

fun filterTournaments(
    list: List<Tournament>,
    filter: TournamentFilter
): List<Tournament> = when (filter) {
    TournamentFilter.ALL -> list
    TournamentFilter.SOLO -> list.filter { it.tournamentMode == TournamentMode.SOLO }
    TournamentFilter.DUO -> list.filter { it.tournamentMode == TournamentMode.DUO }
    TournamentFilter.SQUAD -> list.filter { it.tournamentMode == TournamentMode.SQUAD }
    TournamentFilter.LIVE -> list.filter { it.tournamentStatus == TournamentStatus.LIVE }
    TournamentFilter.UPCOMING -> list.filter { it.tournamentStatus == TournamentStatus.UPCOMING }
}
