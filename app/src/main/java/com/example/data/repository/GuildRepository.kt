package com.example.data.repository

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
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GuildRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : GuildDataSource {

    companion object {
        const val BOOTSTRAPPED_ADMIN_EMAIL = "rupeshhshinde854@gmail.com"
        const val KILL_POINTS_DEFAULT = 25L

        fun isBootstrappedAdminEmail(email: String?): Boolean {
            val clean = email?.trim().orEmpty()
            return clean.isNotEmpty() && clean.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)
        }
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")
    }

    private fun isBootstrappedAdminAccount(
        userId: String,
        fallbackEmail: String?,
        fallbackVerified: Boolean
    ): Boolean {
        val current = runCatching { auth.currentUser }.getOrNull()?.takeIf { it.uid == userId }
        val resolvedEmail = current?.email?.takeIf { isBootstrappedAdminEmail(it) }
            ?: current?.providerData?.firstNotNullOfOrNull { info ->
                info.email?.takeIf { isBootstrappedAdminEmail(it) }
            }
            ?: current?.email?.takeIf { it.isNotBlank() }
            ?: current?.providerData?.firstNotNullOfOrNull { info ->
                info.email?.takeIf { it.isNotBlank() }
            }
            ?: fallbackEmail?.takeIf { it.isNotBlank() }
        val googleProviderMatched = current?.providerData?.any {
            it.providerId == "google.com" && isBootstrappedAdminEmail(it.email)
        } == true
        val resolvedVerified = fallbackVerified || current?.isEmailVerified == true || googleProviderMatched
        return isBootstrappedAdminEmail(resolvedEmail) && resolvedVerified
    }

    override fun observeIsAdmin(userId: String, email: String?, emailVerified: Boolean): Flow<Boolean> {
        val isBootstrapped = isBootstrappedAdminAccount(userId, email, emailVerified)
        if (userId.isBlank()) {
            return flow { emit(false) }
        }
        return db.collection("admins").document(userId)
            .snapshots()
            .map { snapshot ->
                isBootstrapped ||
                    isBootstrappedAdminAccount(userId, email, emailVerified) ||
                    snapshot.exists()
            }
            .onStart { if (isBootstrapped) emit(true) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, "admins/$userId")
                }
                emit(isBootstrapped || isBootstrappedAdminAccount(userId, email, emailVerified))
            }
    }

    override fun observeTournaments(): Flow<List<Tournament>> {
        val path = "tournaments"
        return db.collection(path)
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(Tournament::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .catch { error ->
                unwrapAndLog(error, OperationType.LIST, path)
            }
    }

    override fun observeRegistrations(userId: String, isAdmin: Boolean): Flow<List<Registration>> {
        val path = "registrations"
        val query = if (isAdmin) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("userId", userId)
        }
        return query.snapshots()
            .map { snapshot ->
                snapshot.toObjects(Registration::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                unwrapAndLog(error, OperationType.LIST, path, expectedUid = userId)
            }
    }

    override fun observePublicRoster(tournamentId: String): Flow<List<PublicRosterEntry>> {
        val path = "tournaments/$tournamentId/public_roster"
        return db.collection("tournaments").document(tournamentId)
            .collection("public_roster")
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(PublicRosterEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                unwrapAndLog(error, OperationType.LIST, path)
            }
    }

    override fun observeRoomCredentials(tournamentId: String): Flow<RoomCredentials?> {
        val path = "tournaments/$tournamentId/private/credentials"
        return db.collection("tournaments").document(tournamentId)
            .collection("private").document("credentials")
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(RoomCredentials::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (firestoreError?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    // Pending/unregistered players do not have access to private room credentials
                    emit(null)
                } else {
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                    throw error
                }
            }
    }

    override fun observeRoomAlerts(userId: String, isAdmin: Boolean): Flow<List<RoomAlert>> {
        val path = "room_alerts"
        val query = if (isAdmin) {
            db.collection(path)
        } else {
            db.collection(path).whereArrayContains("recipientUids", userId)
        }
        return query.snapshots()
            .map { snapshot ->
                snapshot.toObjects(RoomAlert::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                unwrapAndLog(error, OperationType.LIST, path, expectedUid = userId)
            }
    }

    override fun observeReadAlertIds(userId: String): Flow<Set<String>> {
        val path = "users/$userId/read_alerts"
        return db.collection("users").document(userId)
            .collection("read_alerts")
            .snapshots()
            .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
            .catch { error ->
                unwrapAndLog(error, OperationType.LIST, path, expectedUid = userId)
            }
    }

    override fun observeLeaderboard(): Flow<List<LeaderboardEntry>> {
        val path = "leaderboard"
        return db.collection(path)
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareByDescending<LeaderboardEntry> { it.totalPoints }
                            .thenByDescending { it.verifiedKills }
                    )
            }
            .catch { error ->
                unwrapAndLog(error, OperationType.LIST, path)
            }
    }

    override fun observeMatchHistory(): Flow<List<MatchHistoryEntry>> {
        val path = "match_history"
        return db.collection(path)
            .whereEqualTo("visibility", "PUBLIC")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(MatchHistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                unwrapAndLog(error, OperationType.LIST, path)
            }
    }

    override suspend fun ensureUserProfile(userId: String, displayName: String) {
        val path = "users/$userId"
        try {
            val uid = requireUserId()
            if (uid != userId) return
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val safeName = displayName.trim().ifBlank { "Guild Player" }.take(60)
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
        }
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
    ): Result<Unit> {
        var docPath = "registrations"
        return try {
            val uid = requireUserId()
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

            if (cleanIgn.length !in 2..30) {
                return Result.failure(IllegalArgumentException("Enter a valid Free Fire IGN (2–30 characters)."))
            }
            if (!cleanUid.all { it.isDigit() } || cleanUid.length !in 8..12) {
                return Result.failure(IllegalArgumentException("Free Fire UID must be 8 to 12 digits."))
            }
            if (mode == TournamentMode.DUO || mode == TournamentMode.SQUAD) {
                if (cleanPartnerIgn.length !in 2..30) {
                    return Result.failure(IllegalArgumentException("Enter Player 2 Free Fire IGN (2–30 characters)."))
                }
                if (!cleanPartnerUid.all { it.isDigit() } || cleanPartnerUid.length !in 8..12) {
                    return Result.failure(IllegalArgumentException("Player 2 Free Fire UID must be 8 to 12 digits."))
                }
                if (cleanUid == cleanPartnerUid) {
                    return Result.failure(IllegalArgumentException("Primary player and Player 2 UIDs cannot be identical."))
                }
            }
            if (mode == TournamentMode.SQUAD) {
                if (cleanMember3Ign.length !in 2..30) {
                    return Result.failure(IllegalArgumentException("Enter Player 3 Free Fire IGN (2–30 characters)."))
                }
                if (!cleanMember3Uid.all { it.isDigit() } || cleanMember3Uid.length !in 8..12) {
                    return Result.failure(IllegalArgumentException("Player 3 Free Fire UID must be 8 to 12 digits."))
                }
                if (cleanMember4Ign.length !in 2..30) {
                    return Result.failure(IllegalArgumentException("Enter Player 4 Free Fire IGN (2–30 characters)."))
                }
                if (!cleanMember4Uid.all { it.isDigit() } || cleanMember4Uid.length !in 8..12) {
                    return Result.failure(IllegalArgumentException("Player 4 Free Fire UID must be 8 to 12 digits."))
                }
                if (setOf(cleanUid, cleanPartnerUid, cleanMember3Uid, cleanMember4Uid).size != 4) {
                    return Result.failure(IllegalArgumentException("All 4 squad players must have unique Free Fire UIDs."))
                }
            }

            val regId = "${tournament.id}_$uid"
            docPath = "registrations/$regId"
            val docRef = db.collection("registrations").document(regId)
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val currentStatus = existingSnap.getString("status")
                if (currentStatus != RegistrationStatus.REJECTED.name) {
                    return Result.failure(IllegalArgumentException("You already have an active registration for ${tournament.title}."))
                }
                docRef.delete().await()
            }

            val payload = mutableMapOf<String, Any?>(
                "tournamentId" to tournament.id,
                "tournamentTitle" to tournament.title.take(80),
                "mode" to mode.name,
                "userId" to uid,
                "playerIgn" to cleanIgn,
                "playerUid" to cleanUid,
                "maskedUid" to maskFreeFireUid(cleanUid),
                "status" to RegistrationStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (mode == TournamentMode.DUO || mode == TournamentMode.SQUAD) {
                payload["partnerIgn"] = cleanPartnerIgn
                payload["partnerUid"] = cleanPartnerUid
                payload["partnerMaskedUid"] = maskFreeFireUid(cleanPartnerUid)
            }
            if (mode == TournamentMode.SQUAD) {
                payload["squadMember3Ign"] = cleanMember3Ign
                payload["squadMember3Uid"] = cleanMember3Uid
                payload["squadMember3MaskedUid"] = maskFreeFireUid(cleanMember3Uid)
                payload["squadMember4Ign"] = cleanMember4Ign
                payload["squadMember4Uid"] = cleanMember4Uid
                payload["squadMember4MaskedUid"] = maskFreeFireUid(cleanMember4Uid)
            }
            if (cleanNote.isNotEmpty()) {
                payload["squadNote"] = cleanNote
            }

            @Suppress("UNCHECKED_CAST")
            docRef.set(payload.filterValues { it != null } as Map<String, Any>).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun approveRegistration(registration: Registration): Result<Unit> {
        val regPath = "registrations/${registration.id}"
        return try {
            requireUserId()
            val batch = db.batch()
            val regRef = db.collection("registrations").document(registration.id)
            batch.update(
                regRef,
                mapOf(
                    "status" to RegistrationStatus.APPROVED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val rosterRef = db.collection("tournaments").document(registration.tournamentId)
                .collection("public_roster").document(registration.id)
            val rosterPayload = mutableMapOf<String, Any?>(
                "tournamentId" to registration.tournamentId,
                "playerIgn" to registration.playerIgn,
                "maskedUid" to registration.maskedUid.ifBlank { maskFreeFireUid(registration.playerUid) },
                "mode" to registration.mode,
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (registration.partnerIgn.isNotBlank()) {
                rosterPayload["partnerIgn"] = registration.partnerIgn
                rosterPayload["partnerMaskedUid"] = registration.partnerMaskedUid.ifBlank {
                    maskFreeFireUid(registration.partnerUid)
                }
            }
            if (registration.squadMember3Ign.isNotBlank()) {
                rosterPayload["squadMember3Ign"] = registration.squadMember3Ign
                rosterPayload["squadMember3MaskedUid"] = registration.squadMember3MaskedUid.ifBlank {
                    maskFreeFireUid(registration.squadMember3Uid)
                }
            }
            if (registration.squadMember4Ign.isNotBlank()) {
                rosterPayload["squadMember4Ign"] = registration.squadMember4Ign
                rosterPayload["squadMember4MaskedUid"] = registration.squadMember4MaskedUid.ifBlank {
                    maskFreeFireUid(registration.squadMember4Uid)
                }
            }
            @Suppress("UNCHECKED_CAST")
            batch.set(rosterRef, rosterPayload.filterValues { it != null } as Map<String, Any>)

            if (registration.registrationStatus != RegistrationStatus.APPROVED) {
                val tRef = db.collection("tournaments").document(registration.tournamentId)
                batch.update(
                    tRef,
                    mapOf(
                        "approvedCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, regPath)
            Result.failure(e)
        }
    }

    override suspend fun rejectRegistration(registration: Registration): Result<Unit> {
        val regPath = "registrations/${registration.id}"
        return try {
            requireUserId()
            val batch = db.batch()
            val regRef = db.collection("registrations").document(registration.id)
            batch.update(
                regRef,
                mapOf(
                    "status" to RegistrationStatus.REJECTED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val rosterRef = db.collection("tournaments").document(registration.tournamentId)
                .collection("public_roster").document(registration.id)
            batch.delete(rosterRef)

            if (registration.registrationStatus == RegistrationStatus.APPROVED) {
                val tRef = db.collection("tournaments").document(registration.tournamentId)
                batch.update(
                    tRef,
                    mapOf(
                        "approvedCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, regPath)
            Result.failure(e)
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
    ): Result<Unit> {
        var docPath = "tournaments"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanMap = mapName.trim()
            val cleanSchedule = scheduleLabel.trim()
            val cleanEntry = entryLabel.trim().ifBlank { "FREE ENTRY" }
            val cleanRoomId = roomId.trim().take(32)
            val cleanRoomPassword = roomPassword.trim().take(32)
            val cleanBadge = winnerBadge.trim().ifBlank { "Gold Crown" }

            if (cleanTitle.length !in 3..80) {
                return Result.failure(IllegalArgumentException("Tournament title must be 3–80 characters."))
            }
            if (cleanMap.length !in 2..30) {
                return Result.failure(IllegalArgumentException("Enter a valid map name."))
            }
            if (cleanSchedule.length !in 2..50) {
                return Result.failure(IllegalArgumentException("Enter match time (e.g., Tonight 8:30 PM IST)."))
            }
            if (cleanEntry.length !in 1..30) {
                return Result.failure(IllegalArgumentException("Entry label must be 1–30 characters."))
            }
            if (cleanEntry.contains('₹') || cleanEntry.contains('$')) {
                return Result.failure(IllegalArgumentException("Only free points & badges tournaments are supported."))
            }
            if (cleanRoomId.isEmpty() != cleanRoomPassword.isEmpty()) {
                return Result.failure(IllegalArgumentException("Enter both Room ID and Password, or leave both blank."))
            }
            if (publishRoomNow && cleanRoomId.isEmpty()) {
                return Result.failure(IllegalArgumentException("Enter Room ID and Password before publishing immediately."))
            }

            val hasCredentials = cleanRoomId.isNotEmpty() && cleanRoomPassword.isNotEmpty()
            val isPublishedNow = hasCredentials && publishRoomNow
            val initialStatus = if (isPublishedNow) TournamentStatus.LIVE.name else TournamentStatus.UPCOMING.name

            val batch = db.batch()
            val docRef = db.collection("tournaments").document()
            docPath = docRef.path
            val payload = mapOf(
                "title" to cleanTitle,
                "mode" to mode.name,
                "mapName" to cleanMap,
                "scheduleLabel" to cleanSchedule,
                "entryLabel" to cleanEntry,
                "killPoints" to killPoints.coerceIn(0L, 1000L),
                "firstPrizePoints" to firstPrizePoints.coerceIn(0L, 100000L),
                "secondPrizePoints" to secondPrizePoints.coerceIn(0L, 100000L),
                "thirdPrizePoints" to thirdPrizePoints.coerceIn(0L, 100000L),
                "winnerBadge" to cleanBadge.take(40),
                "maxSlots" to maxSlots.coerceIn(2L, 100L),
                "approvedCount" to 0L,
                "status" to initialStatus,
                "roomPublished" to isPublishedNow,
                "sortOrder" to System.currentTimeMillis() / 1000L,
                "visibility" to "PUBLIC",
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(docRef, payload)

            if (hasCredentials) {
                val credRef = docRef.collection("private").document("credentials")
                batch.set(
                    credRef,
                    mapOf(
                        "tournamentId" to docRef.id,
                        "roomId" to cleanRoomId,
                        "roomPassword" to cleanRoomPassword,
                        "published" to isPublishedNow,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteTournament(tournamentId: String): Result<Unit> {
        val docPath = "tournaments/$tournamentId"
        return try {
            requireUserId()
            val batch = db.batch()
            val tRef = db.collection("tournaments").document(tournamentId)
            batch.delete(tRef.collection("private").document("credentials"))
            batch.delete(tRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveRoomCredentials(
        tournamentId: String,
        roomId: String,
        password: String,
        publish: Boolean
    ): Result<Unit> {
        val credPath = "tournaments/$tournamentId/private/credentials"
        return try {
            val uid = requireUserId()
            val cleanRoomId = roomId.trim()
            val cleanPass = password.trim()
            if (cleanRoomId.isEmpty() || cleanPass.isEmpty()) {
                return Result.failure(IllegalArgumentException("Enter both Room ID and Password."))
            }

            val batch = db.batch()
            val credRef = db.collection("tournaments").document(tournamentId)
                .collection("private").document("credentials")
            batch.set(
                credRef,
                mapOf(
                    "tournamentId" to tournamentId,
                    "roomId" to cleanRoomId.take(32),
                    "roomPassword" to cleanPass.take(32),
                    "published" to publish,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val tRef = db.collection("tournaments").document(tournamentId)
            batch.update(
                tRef,
                mapOf(
                    "roomPublished" to publish,
                    "status" to if (publish) TournamentStatus.LIVE.name else TournamentStatus.UPCOMING.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, credPath)
            Result.failure(e)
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
    ): Result<RoomAlert> {
        var alertPath = "room_alerts"
        return try {
            val uid = requireUserId()
            val cleanRoomId = roomId.trim().take(32)
            val cleanPass = roomPassword.trim().take(32)
            if (cleanRoomId.isEmpty() || cleanPass.isEmpty()) {
                return Result.failure(IllegalArgumentException("Enter both Room ID and Password before sending an alert."))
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

            val recipientUids = targets.map { it.userId }.distinct().take(100)
            val summary = if (targets.isEmpty()) {
                "No matching ${audience.label.lowercase()} yet"
            } else {
                val preview = targets.take(3).joinToString(", ") { reg ->
                    "${reg.playerIgn} (${reg.maskedUid.ifBlank { maskFreeFireUid(reg.playerUid) }})"
                }
                if (targets.size > 3) "$preview +${targets.size - 3} more" else preview
            }.take(200)

            val batch = db.batch()
            val credRef = db.collection("tournaments").document(tournament.id)
                .collection("private").document("credentials")
            batch.set(
                credRef,
                mapOf(
                    "tournamentId" to tournament.id,
                    "roomId" to cleanRoomId,
                    "roomPassword" to cleanPass,
                    "published" to true,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val tRef = db.collection("tournaments").document(tournament.id)
            batch.update(
                tRef,
                mapOf(
                    "roomPublished" to true,
                    "status" to TournamentStatus.LIVE.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val alertRef = db.collection("room_alerts").document()
            alertPath = alertRef.path
            batch.set(
                alertRef,
                mapOf(
                    "tournamentId" to tournament.id,
                    "tournamentTitle" to tournament.title.take(80),
                    "mode" to tournament.mode,
                    "title" to cleanTitle,
                    "message" to cleanMessage,
                    "roomId" to cleanRoomId,
                    "roomPassword" to cleanPass,
                    "audience" to audience.name,
                    "recipientUids" to recipientUids,
                    "recipientCount" to recipientUids.size.toLong(),
                    "recipientSummary" to summary,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(
                RoomAlert(
                    id = alertRef.id,
                    tournamentId = tournament.id,
                    tournamentTitle = tournament.title,
                    mode = tournament.mode,
                    title = cleanTitle,
                    message = cleanMessage,
                    roomId = cleanRoomId,
                    roomPassword = cleanPass,
                    audience = audience.name,
                    recipientUids = recipientUids,
                    recipientCount = recipientUids.size.toLong(),
                    recipientSummary = summary,
                    createdBy = uid
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, alertPath)
            Result.failure(e)
        }
    }

    override suspend fun markAlertRead(userId: String, alertId: String): Result<Unit> {
        val path = "users/$userId/read_alerts/$alertId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid)
                .collection("read_alerts").document(alertId)
                .set(
                    mapOf(
                        "alertId" to alertId,
                        "readAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun markAllAlertsRead(userId: String, unreadAlertIds: List<String>): Result<Unit> {
        val path = "users/$userId/read_alerts"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            if (unreadAlertIds.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            unreadAlertIds.forEach { alertId ->
                val ref = db.collection("users").document(uid)
                    .collection("read_alerts").document(alertId)
                batch.set(
                    ref,
                    mapOf(
                        "alertId" to alertId,
                        "readAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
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
    ): Result<Unit> {
        val path = "match_history"
        return try {
            requireUserId()
            val cleanWinner = winnerIgn.trim()
            if (cleanWinner.length < 2) {
                return Result.failure(IllegalArgumentException("Enter the winning player or duo IGN (at least 2 characters)."))
            }
            val cleanFragger = topFraggerIgn.trim().ifEmpty { cleanWinner }.take(60)
            val cleanBadge = winnerBadge.trim().ifEmpty { tournament.winnerBadge }.take(40)
            val kills = topFraggerKills.coerceIn(0L, 100L)
            val pts = winnerPoints.coerceIn(0L, 100000L)
            val maskedWinnerUid = if (winnerUid.isNotBlank()) maskFreeFireUid(winnerUid) else "••••••"
            val totalAwarded = pts + tournament.secondPrizePoints + tournament.thirdPrizePoints + (kills * tournament.killPoints)
            val dateLabel = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date())

            val batch = db.batch()

            val tRef = db.collection("tournaments").document(tournament.id)
            batch.update(
                tRef,
                mapOf(
                    "status" to TournamentStatus.COMPLETED.name,
                    "roomPublished" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val mhRef = db.collection("match_history").document()
            batch.set(
                mhRef,
                mapOf(
                    "tournamentId" to tournament.id,
                    "tournamentTitle" to tournament.title.take(80),
                    "mode" to tournament.mode,
                    "mapName" to tournament.mapName.take(30),
                    "dateLabel" to dateLabel,
                    "winnerIgn" to cleanWinner.take(60),
                    "winnerMaskedUid" to maskedWinnerUid,
                    "winnerPoints" to pts,
                    "winnerBadge" to cleanBadge,
                    "topFraggerIgn" to cleanFragger,
                    "topFraggerKills" to kills,
                    "runnerUpIgn" to runnerUpIgn.trim().ifEmpty { "—" }.take(60),
                    "thirdPlaceIgn" to thirdPlaceIgn.trim().ifEmpty { "—" }.take(60),
                    "totalPointsAwarded" to totalAwarded,
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )

            // Upsert winner in leaderboard
            val winnerKey = cleanWinner.lowercase(Locale.US).replace(Regex("[^a-z0-9_\\-]"), "_").take(64)
                .ifEmpty { "player_${System.currentTimeMillis()}" }
            val winnerRef = db.collection("leaderboard").document(winnerKey)
            val winnerSnap = winnerRef.get().await()
            val winnerKillsDelta = if (cleanFragger.equals(cleanWinner, ignoreCase = true)) kills else 0L
            val winnerKillPtsDelta = winnerKillsDelta * tournament.killPoints

            if (winnerSnap.exists()) {
                val prevMatches = (winnerSnap.getLong("matchesPlayed") ?: 0L)
                val prevWins = (winnerSnap.getLong("wins") ?: 0L)
                val prevKills = (winnerSnap.getLong("verifiedKills") ?: 0L)
                val prevPrizePts = (winnerSnap.getLong("prizePoints") ?: 0L)
                val prevTotal = (winnerSnap.getLong("totalPoints") ?: 0L)
                batch.update(
                    winnerRef,
                    mapOf(
                        "playerIgn" to cleanWinner.take(60),
                        "maskedUid" to maskedWinnerUid,
                        "preferredMode" to tournament.mode,
                        "badge" to cleanBadge,
                        "matchesPlayed" to (prevMatches + 1L),
                        "wins" to (prevWins + 1L),
                        "verifiedKills" to (prevKills + winnerKillsDelta),
                        "prizePoints" to (prevPrizePts + pts),
                        "totalPoints" to (prevTotal + pts + winnerKillPtsDelta),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    winnerRef,
                    mapOf(
                        "playerIgn" to cleanWinner.take(60),
                        "maskedUid" to maskedWinnerUid,
                        "preferredMode" to tournament.mode,
                        "badge" to cleanBadge,
                        "matchesPlayed" to 1L,
                        "wins" to 1L,
                        "verifiedKills" to winnerKillsDelta,
                        "prizePoints" to pts,
                        "totalPoints" to (pts + winnerKillPtsDelta),
                        "visibility" to "PUBLIC",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (!cleanFragger.equals(cleanWinner, ignoreCase = true) && kills > 0L) {
                val fraggerKey = cleanFragger.lowercase(Locale.US).replace(Regex("[^a-z0-9_\\-]"), "_").take(64)
                    .ifEmpty { "fragger_${System.currentTimeMillis()}" }
                val fraggerRef = db.collection("leaderboard").document(fraggerKey)
                val fraggerSnap = fraggerRef.get().await()
                val fragKillPts = kills * tournament.killPoints

                if (fraggerSnap.exists()) {
                    val prevMatches = (fraggerSnap.getLong("matchesPlayed") ?: 0L)
                    val prevKills = (fraggerSnap.getLong("verifiedKills") ?: 0L)
                    val prevTotal = (fraggerSnap.getLong("totalPoints") ?: 0L)
                    batch.update(
                        fraggerRef,
                        mapOf(
                            "playerIgn" to cleanFragger,
                            "preferredMode" to tournament.mode,
                            "badge" to "Apex Fragger",
                            "matchesPlayed" to (prevMatches + 1L),
                            "verifiedKills" to (prevKills + kills),
                            "totalPoints" to (prevTotal + fragKillPts),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.set(
                        fraggerRef,
                        mapOf(
                            "playerIgn" to cleanFragger,
                            "maskedUid" to "••••••",
                            "preferredMode" to tournament.mode,
                            "badge" to "Apex Fragger",
                            "matchesPlayed" to 1L,
                            "wins" to 0L,
                            "verifiedKills" to kills,
                            "prizePoints" to 0L,
                            "totalPoints" to fragKillPts,
                            "visibility" to "PUBLIC",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun unwrapAndLog(
        error: Throwable,
        op: OperationType,
        path: String,
        expectedUid: String? = null
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }
}
