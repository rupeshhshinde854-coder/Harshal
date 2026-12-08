package com.example.data.model

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TournamentMode(val label: String) {
    SOLO("SOLO"),
    DUO("DUO"),
    SQUAD("SQUAD");

    companion object {
        fun fromRaw(raw: String?): TournamentMode =
            entries.firstOrNull { it.name == raw } ?: SOLO
    }
}

enum class TournamentStatus(val label: String) {
    LIVE("LIVE"),
    UPCOMING("UPCOMING"),
    COMPLETED("COMPLETED");

    companion object {
        fun fromRaw(raw: String?): TournamentStatus =
            entries.firstOrNull { it.name == raw } ?: UPCOMING
    }
}

enum class RegistrationStatus(val label: String) {
    PENDING("PENDING"),
    APPROVED("APPROVED"),
    REJECTED("REJECTED");

    companion object {
        fun fromRaw(raw: String?): RegistrationStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class AlertAudience(val label: String) {
    APPROVED_ONLY("Approved Players"),
    ALL_REGISTERED("All Registered");

    companion object {
        fun fromRaw(raw: String?): AlertAudience =
            entries.firstOrNull { it.name == raw } ?: APPROVED_ONLY
    }
}

@Keep
@IgnoreExtraProperties
@Immutable
data class Tournament(
    @DocumentId val id: String = "",
    val title: String = "",
    val mode: String = TournamentMode.SOLO.name,
    val mapName: String = "Bermuda",
    val scheduleLabel: String = "",
    val entryLabel: String = "FREE ENTRY",
    val killPoints: Long = 25L,
    val firstPrizePoints: Long = 500L,
    val secondPrizePoints: Long = 300L,
    val thirdPrizePoints: Long = 150L,
    val winnerBadge: String = "Gold Crown",
    val maxSlots: Long = 48L,
    val approvedCount: Long = 0L,
    val status: String = TournamentStatus.UPCOMING.name,
    val roomPublished: Boolean = false,
    val sortOrder: Long = 1L,
    val visibility: String = "PUBLIC",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val tournamentMode: TournamentMode get() = TournamentMode.fromRaw(mode)
    val tournamentStatus: TournamentStatus get() = TournamentStatus.fromRaw(status)
    val totalPrizePoints: Long get() = firstPrizePoints + secondPrizePoints + thirdPrizePoints
}

@Keep
@IgnoreExtraProperties
@Immutable
data class RoomCredentials(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val roomId: String = "",
    val roomPassword: String = "",
    val published: Boolean = false,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
@Immutable
data class PublicRosterEntry(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val playerIgn: String = "",
    val maskedUid: String = "",
    val partnerIgn: String = "",
    val partnerMaskedUid: String = "",
    val squadMember3Ign: String = "",
    val squadMember3MaskedUid: String = "",
    val squadMember4Ign: String = "",
    val squadMember4MaskedUid: String = "",
    val mode: String = TournamentMode.SOLO.name,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
@Immutable
data class Registration(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val tournamentTitle: String = "",
    val mode: String = TournamentMode.SOLO.name,
    val userId: String = "",
    val playerIgn: String = "",
    val playerUid: String = "",
    val maskedUid: String = "",
    val partnerIgn: String = "",
    val partnerUid: String = "",
    val partnerMaskedUid: String = "",
    val squadMember3Ign: String = "",
    val squadMember3Uid: String = "",
    val squadMember3MaskedUid: String = "",
    val squadMember4Ign: String = "",
    val squadMember4Uid: String = "",
    val squadMember4MaskedUid: String = "",
    val squadNote: String = "",
    val status: String = RegistrationStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val tournamentMode: TournamentMode get() = TournamentMode.fromRaw(mode)
    val registrationStatus: RegistrationStatus get() = RegistrationStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
@Immutable
data class RoomAlert(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val tournamentTitle: String = "",
    val mode: String = TournamentMode.SOLO.name,
    val title: String = "",
    val message: String = "",
    val roomId: String = "",
    val roomPassword: String = "",
    val audience: String = AlertAudience.APPROVED_ONLY.name,
    val recipientUids: List<String> = emptyList(),
    val recipientCount: Long = 0L,
    val recipientSummary: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    val isRead: Boolean = false
) {
    val tournamentMode: TournamentMode get() = TournamentMode.fromRaw(mode)
    val alertAudience: AlertAudience get() = AlertAudience.fromRaw(audience)
}

@Keep
@IgnoreExtraProperties
@Immutable
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val playerIgn: String = "",
    val maskedUid: String = "",
    val preferredMode: String = TournamentMode.SOLO.name,
    val badge: String = "Guild Challenger",
    val matchesPlayed: Long = 0L,
    val wins: Long = 0L,
    val verifiedKills: Long = 0L,
    val prizePoints: Long = 0L,
    val totalPoints: Long = 0L,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val mode: TournamentMode get() = TournamentMode.fromRaw(preferredMode)
    val killBonusPoints: Long get() = verifiedKills * 25L
}

@Keep
@IgnoreExtraProperties
@Immutable
data class MatchHistoryEntry(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val tournamentTitle: String = "",
    val mode: String = TournamentMode.SOLO.name,
    val mapName: String = "Bermuda",
    val dateLabel: String = "",
    val winnerIgn: String = "",
    val winnerMaskedUid: String = "",
    val winnerPoints: Long = 0L,
    val winnerBadge: String = "Gold Crown",
    val topFraggerIgn: String = "",
    val topFraggerKills: Long = 0L,
    val runnerUpIgn: String = "",
    val thirdPlaceIgn: String = "",
    val totalPointsAwarded: Long = 0L,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val tournamentMode: TournamentMode get() = TournamentMode.fromRaw(mode)
}

fun maskFreeFireUid(uid: String): String {
    val clean = uid.trim()
    return when {
        clean.length <= 4 -> "••••"
        clean.length <= 6 -> "${clean.take(2)}••${clean.takeLast(1)}"
        else -> "${clean.take(4)}${"•".repeat((clean.length - 6).coerceAtLeast(3))}${clean.takeLast(2)}"
    }
}
