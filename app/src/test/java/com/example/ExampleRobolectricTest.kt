package com.example

import android.content.Context
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.LocalGuildStore
import com.example.data.local.OWNER_MOBILE_NUMBER
import com.example.data.local.SessionPreferences
import com.example.data.local.isOwnerMobileNumber
import com.example.data.model.LeaderboardEntry
import com.example.data.repository.GuildRepository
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
import com.example.ui.AdminSubTab
import com.example.ui.GuildUiState
import com.example.ui.RankingsSubTab
import com.example.ui.TournamentFilter
import com.example.ui.filterTournaments
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreateLobbyBottomSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RankingsScreen
import com.example.ui.screens.RegistrationBottomSheet
import com.example.ui.screens.RoomAlertsBottomSheet
import com.example.ui.screens.TournamentLobbySheet
import com.example.ui.screens.TournamentsScreen
import com.example.ui.screens.isValidMobileNumber
import com.example.ui.screens.isValidTestOtp
import com.example.ui.theme.MyApplicationTheme
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Before
    fun initFirebaseForRobolectric() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context) ?: FirebaseApp.initializeApp(
                context,
                FirebaseOptions.Builder()
                    .setApplicationId("1:124956341444:android:test000000000000")
                    .setApiKey("test-api-key")
                    .setProjectId("gen-lang-client-0889444317")
                    .build()
            )
        }
    }

    @Test
    fun mainActivity_launchesWithoutCrashing() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        assertFalse(activity.isFinishing)
        controller.pause().stop().destroy()
    }

    @Test
    fun mainActivity_coldStartHandlesClearedFirebaseAppSafely() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        FirebaseApp.getApps(context).toList().forEach { app ->
            runCatching { app.delete() }
        }
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        assertFalse(activity.isFinishing)
        controller.pause().stop().destroy()
    }

    @Test
    fun appName_and_free_economy_strings_match() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("MH^LEGACY GUILD", context.getString(R.string.app_name))
        assertEquals("FREE ENTRY", context.getString(R.string.entry_mode_label))
        assertEquals("+25 PTS / Kill", context.getString(R.string.kill_points_label))
    }

    @Test
    fun maskFreeFireUid_preservesPrivacy() {
        assertEquals("••••", maskFreeFireUid("1234"))
        assertEquals("12••5", maskFreeFireUid("12345"))
        assertEquals("2481••••93", maskFreeFireUid("2481904593"))
    }

    @Test
    fun adminAllowlist_recognizesOnlyRupeshhshinde854AndRejectsOthers() {
        assertTrue(GuildRepository.isBootstrappedAdminEmail("rupeshhshinde854@gmail.com"))
        assertTrue(GuildRepository.isBootstrappedAdminEmail("RupeshHShinde854@gmail.com"))
        assertFalse(GuildRepository.isBootstrappedAdminEmail("rupeshshinde854@gmail.com"))
        assertFalse(GuildRepository.isBootstrappedAdminEmail("rupeshshinde2520@gmail.com"))
        assertFalse(GuildRepository.isBootstrappedAdminEmail("player@gmail.com"))
        assertFalse(GuildRepository.isBootstrappedAdminEmail(null))
        assertFalse(GuildRepository.isBootstrappedAdminEmail(""))
    }

    @Test
    fun filterTournaments_filtersSoloDuoSquadLiveUpcomingCorrectly() {
        val sample = listOf(
            Tournament(id = "t1", title = "Solo Cup", mode = TournamentMode.SOLO.name, status = TournamentStatus.LIVE.name),
            Tournament(id = "t2", title = "Duo Clash", mode = TournamentMode.DUO.name, status = TournamentStatus.UPCOMING.name),
            Tournament(id = "t3", title = "Squad Cup", mode = TournamentMode.SQUAD.name, status = TournamentStatus.UPCOMING.name),
            Tournament(id = "t4", title = "Completed Match", mode = TournamentMode.SOLO.name, status = TournamentStatus.COMPLETED.name)
        )
        assertEquals(4, filterTournaments(sample, TournamentFilter.ALL).size)
        assertEquals(2, filterTournaments(sample, TournamentFilter.SOLO).size)
        assertEquals(1, filterTournaments(sample, TournamentFilter.DUO).size)
        assertEquals(listOf("t3"), filterTournaments(sample, TournamentFilter.SQUAD).map { it.id })
        assertEquals(listOf("t1"), filterTournaments(sample, TournamentFilter.LIVE).map { it.id })
        assertEquals(listOf("t2", "t3"), filterTournaments(sample, TournamentFilter.UPCOMING).map { it.id })
    }

    @Test
    fun tournamentAndLeaderboardModels_calculatePointsCorrectly() {
        val tournament = Tournament(
            firstPrizePoints = 500L,
            secondPrizePoints = 300L,
            thirdPrizePoints = 150L,
            killPoints = 25L
        )
        assertEquals(950L, tournament.totalPrizePoints)

        val leader = LeaderboardEntry(
            playerIgn = "MHxSHADOW",
            verifiedKills = 12L,
            prizePoints = 500L,
            totalPoints = 800L
        )
        assertEquals(300L, leader.killBonusPoints)
        assertTrue(leader.totalPoints > 0L)
        assertFalse(leader.badge.isBlank())
    }

    @Test
    fun mobileAndTestOtpValidation_acceptsLast4DigitsAndMasterOtp123456() {
        assertTrue(isValidMobileNumber("9876543210"))
        assertFalse(isValidMobileNumber("98765"))
        assertFalse(isValidMobileNumber("987654321a"))

        assertTrue(isValidTestOtp("9876543210", "3210"))
        assertTrue(isValidTestOtp("9876543210", "123456"))
        assertFalse(isValidTestOtp("9876543210", "9999"))
        assertFalse(isValidTestOtp("9876543210", "12345"))
    }

    @Test
    fun authScreen_completesThreeStepMobileOtpAndPlayerProfileFlow() {
        var capturedMobile = ""
        var capturedName = ""
        var capturedUid = ""

        composeTestRule.setContent {
            MyApplicationTheme {
                AuthScreen(
                    onOnboardingComplete = { mobile, name, uid ->
                        capturedMobile = mobile
                        capturedName = name
                        capturedUid = uid
                    }
                )
            }
        }

        composeTestRule.onNodeWithText("Enter Mobile Number").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_mobile_input").performScrollTo().performTextInput("9876543210")
        composeTestRule.onNodeWithTag("get_otp_btn").performScrollTo().performClick()

        composeTestRule.onNodeWithText("Enter OTP").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_otp_input").performScrollTo().performTextInput("3210")
        composeTestRule.onNodeWithTag("verify_otp_btn").performScrollTo().performClick()

        composeTestRule.onNodeWithText("Player Name & UID").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("setup_player_name_input").performScrollTo().performTextInput("MHxSHADOW")
        composeTestRule.onNodeWithTag("setup_ff_uid_input").performScrollTo().performTextInput("2481904593")
        composeTestRule.onNodeWithTag("save_enter_app_btn").performScrollTo().performClick()

        assertEquals("9876543210", capturedMobile)
        assertEquals("MHxSHADOW", capturedName)
        assertEquals("2481904593", capturedUid)
    }

    @Test
    fun authScreen_acceptsMasterOtp123456() {
        composeTestRule.setContent {
            MyApplicationTheme {
                AuthScreen(onOnboardingComplete = { _, _, _ -> })
            }
        }
        composeTestRule.onNodeWithTag("login_mobile_input").performScrollTo().performTextInput("9123456780")
        composeTestRule.onNodeWithTag("get_otp_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("login_otp_input").performScrollTo().performTextInput("123456")
        composeTestRule.onNodeWithTag("verify_otp_btn").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Player Name & UID").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun profileScreen_showsAdminToggleForOwnerNumber9168727213() {
        var adminToggledTo: Boolean? = null
        composeTestRule.setContent {
            MyApplicationTheme {
                ProfileScreen(
                    playerName = "MHxOWNER",
                    mobileNumber = OWNER_MOBILE_NUMBER,
                    freeFireUid = "2481904593",
                    uiState = GuildUiState(
                        isLoading = false,
                        isAdmin = false,
                        currentUserId = "player_$OWNER_MOBILE_NUMBER"
                    ),
                    onSaveProfile = { _, _, onDone, _ -> onDone() },
                    onAdminModeChanged = { adminToggledTo = it },
                    onSignOutClick = {}
                )
            }
        }
        composeTestRule.onNodeWithTag("profile_name_text").assertIsDisplayed()
        composeTestRule.onNodeWithText("+91 $OWNER_MOBILE_NUMBER").assertIsDisplayed()
        composeTestRule.onNodeWithText("2481904593").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_owner_admin_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_admin_mode_switch").performScrollTo().performClick()
        assertEquals(true, adminToggledTo)
    }

    @Test
    fun profileScreen_hidesAdminToggleForNonOwnerPlayer() {
        composeTestRule.setContent {
            MyApplicationTheme {
                ProfileScreen(
                    playerName = "MHxPLAYER",
                    mobileNumber = "9876543210",
                    freeFireUid = "1122334455",
                    uiState = GuildUiState(
                        isLoading = false,
                        isAdmin = false,
                        currentUserId = "player_9876543210"
                    ),
                    onSaveProfile = { _, _, onDone, _ -> onDone() },
                    onAdminModeChanged = {},
                    onSignOutClick = {}
                )
            }
        }
        composeTestRule.onNodeWithTag("profile_name_text").assertIsDisplayed()
        composeTestRule.onNodeWithText("+91 9876543210").assertIsDisplayed()
        composeTestRule.onNodeWithText("GUILD PLAYER").assertIsDisplayed()
        composeTestRule.onNodeWithTag("profile_owner_admin_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("profile_admin_mode_switch").assertDoesNotExist()
    }

    @Test
    fun sessionPreferences_grantsAdminOnlyForOwner9168727213_andBlocksOtherNumbers() = runBlocking {
        assertTrue(isOwnerMobileNumber("9168727213"))
        assertTrue(isOwnerMobileNumber("+91 9168727213"))
        assertFalse(isOwnerMobileNumber("9876543210"))

        val tempFile = File.createTempFile("session_prefs_test", ".preferences_pb")
        tempFile.deleteOnExit()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val dataStore = PreferenceDataStoreFactory.create(
                scope = scope,
                produceFile = { tempFile }
            )
            val prefs = SessionPreferences(dataStore)
            val initial = prefs.readSnapshot()
            assertTrue(initial.rememberMe)
            assertFalse(initial.isProfileComplete)

            // Regular player cannot get admin mode even if requested
            prefs.savePlayerOnboardingSession(
                mobileNumber = "9876543210",
                playerName = "MHxPLAYER",
                freeFireUid = "2481904593",
                isAdminMode = true
            )
            val playerSaved = SessionPreferences(dataStore).readSnapshot()
            assertTrue(playerSaved.isProfileComplete)
            assertFalse(playerSaved.isOwner)
            assertFalse(playerSaved.isAdminMode)
            assertFalse(playerSaved.effectiveAdminMode)
            prefs.setAdminMode(true)
            assertFalse(prefs.readSnapshot().effectiveAdminMode)

            prefs.clearSignedInSession()

            // Owner (+91 9168727213) defaults to Admin Mode ON and can toggle Player View <-> Admin Mode
            prefs.savePlayerOnboardingSession(
                mobileNumber = OWNER_MOBILE_NUMBER,
                playerName = "MHxOWNER",
                freeFireUid = "9988776655"
            )
            val ownerSaved = SessionPreferences(dataStore).readSnapshot()
            assertTrue(ownerSaved.isProfileComplete)
            assertTrue(ownerSaved.isOwner)
            assertTrue(ownerSaved.isAdminMode)
            assertTrue(ownerSaved.effectiveAdminMode)

            prefs.setAdminMode(false)
            val ownerAsPlayer = prefs.readSnapshot()
            assertTrue(ownerAsPlayer.isOwner)
            assertFalse(ownerAsPlayer.isAdminMode)
            assertFalse(ownerAsPlayer.effectiveAdminMode)

            prefs.setAdminMode(true)
            assertTrue(prefs.readSnapshot().effectiveAdminMode)

            prefs.updatePlayerProfile("MHxKING", "1122334455")
            val updated = prefs.readSnapshot()
            assertEquals("MHxKING", updated.playerName)
            assertEquals("1122334455", updated.freeFireUid)

            prefs.clearSignedInSession()
            val cleared = prefs.readSnapshot()
            assertFalse(cleared.isProfileComplete)
            assertEquals("", cleared.mobileNumber)
        } finally {
            scope.cancel()
            tempFile.delete()
        }
    }

    @Test
    fun homeScreen_rendersFreePointsEconomy_andWhatsAppSupport() {
        val tournament = Tournament(
            id = "t1",
            title = "MH^LEGACY Solo Night",
            mode = TournamentMode.SOLO.name,
            mapName = "Bermuda",
            scheduleLabel = "8:30 PM IST",
            status = TournamentStatus.LIVE.name,
            maxSlots = 48L,
            approvedCount = 12L
        )
        val uiState = GuildUiState(
            isLoading = false,
            isAdmin = false,
            currentUserId = "u1",
            tournaments = listOf(tournament),
            registrations = listOf(
                Registration(
                    id = "t1_u1",
                    tournamentId = "t1",
                    userId = "u1",
                    playerIgn = "MHxSHADOW",
                    playerUid = "2481904593",
                    maskedUid = "2481••••93",
                    status = RegistrationStatus.APPROVED.name
                )
            ),
            roomAlerts = listOf(
                RoomAlert(
                    id = "a1",
                    tournamentId = "t1",
                    tournamentTitle = "MH^LEGACY Solo Night",
                    roomId = "88112233",
                    roomPassword = "MH99",
                    recipientCount = 1L
                )
            ),
            leaderboard = listOf(
                LeaderboardEntry(
                    id = "mhxshadow",
                    playerIgn = "MHxSHADOW",
                    maskedUid = "2481••••93",
                    badge = "Gold Crown",
                    wins = 3L,
                    verifiedKills = 22L,
                    prizePoints = 1200L,
                    totalPoints = 1750L
                )
            )
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                HomeScreen(
                    uiState = uiState,
                    onOpenTournaments = {},
                    onRegisterClick = {},
                    onOpenLobbyClick = {},
                    onOpenLeaderboard = {},
                    onOpenMatchHistory = {},
                    onOpenAlerts = {},
                    modifier = Modifier.testTag("home_list")
                )
            }
        }

        composeTestRule.onNodeWithTag("entry_fee_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("kill_reward_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("FREE").assertIsDisplayed()
        composeTestRule.onNodeWithText("+25 PTS").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_latest_alert_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_admin_panel_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("home_list").performScrollToNode(hasTestTag("home_top_leader_card"))
        composeTestRule.onNodeWithTag("home_top_leader_card").assertIsDisplayed()
    }

    @Test
    fun homeScreen_showsAdminOnlyPanelCardWhenIsAdmin() {
        var openedAdmin = false
        composeTestRule.setContent {
            MyApplicationTheme {
                HomeScreen(
                    uiState = GuildUiState(
                        isLoading = false,
                        isAdmin = true,
                        currentUserId = "admin_1"
                    ),
                    onOpenTournaments = {},
                    onRegisterClick = {},
                    onOpenLobbyClick = {},
                    onOpenLeaderboard = {},
                    onOpenMatchHistory = {},
                    onOpenAlerts = {},
                    onOpenAdminPanel = { openedAdmin = true }
                )
            }
        }
        composeTestRule.onNodeWithTag("home_admin_panel_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("ADMIN PANEL • PRIVATE").assertIsDisplayed()
        composeTestRule.onNodeWithText("ONLY YOU").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_admin_panel_btn").performClick()
        assertTrue(openedAdmin)
    }

    @Test
    fun tournamentsAndRegistrationSheet_renderSoloAndDuoModes() {
        val duoTournament = Tournament(
            id = "t_duo",
            title = "Bermuda Duo Cup",
            mode = TournamentMode.DUO.name,
            mapName = "Bermuda",
            scheduleLabel = "9:00 PM IST",
            status = TournamentStatus.UPCOMING.name,
            maxSlots = 24L,
            approvedCount = 5L
        )
        composeTestRule.setContent {
            MyApplicationTheme {
                TournamentsScreen(
                    uiState = GuildUiState(
                        isLoading = false,
                        currentUserId = "u1",
                        tournaments = listOf(duoTournament)
                    ),
                    selectedFilter = TournamentFilter.ALL,
                    onFilterSelected = {},
                    onRegisterClick = {},
                    onLobbyClick = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Bermuda Duo Cup").assertIsDisplayed()
        composeTestRule.onNodeWithTag("register_btn_t_duo").assertIsDisplayed()
        composeTestRule.onNodeWithTag("lobby_btn_t_duo").assertIsDisplayed()
        composeTestRule.onNodeWithTag("tournaments_create_lobby_btn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("tournaments_delete_lobby_t_duo").assertDoesNotExist()
    }

    @Test
    fun tournamentsScreen_showsCreateAndDeleteLobbyButtonsOnlyForAdmin() {
        var createClicked = false
        var deletedId = ""
        val soloTournament = Tournament(
            id = "t_solo_del",
            title = "MH^LEGACY Solo Clash",
            mode = TournamentMode.SOLO.name,
            status = TournamentStatus.UPCOMING.name
        )
        composeTestRule.setContent {
            MyApplicationTheme {
                TournamentsScreen(
                    uiState = GuildUiState(
                        isLoading = false,
                        isAdmin = true,
                        currentUserId = "player_$OWNER_MOBILE_NUMBER",
                        tournaments = listOf(soloTournament)
                    ),
                    selectedFilter = TournamentFilter.ALL,
                    onFilterSelected = {},
                    onRegisterClick = {},
                    onLobbyClick = {},
                    onCreateLobbyClick = { createClicked = true },
                    onDeleteLobbyClick = { deletedId = it.id }
                )
            }
        }
        composeTestRule.onNodeWithTag("tournaments_create_lobby_btn").assertIsDisplayed().performClick()
        assertTrue(createClicked)
        composeTestRule.onNodeWithTag("tournaments_delete_lobby_t_solo_del").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("confirm_delete_lobby_btn").performClick()
        assertEquals("t_solo_del", deletedId)
    }

    @Test
    fun createLobbyBottomSheet_capturesSoloDuoRoomIdPasswordTimeAndEntry() {
        var capturedTitle = ""
        var capturedMode = TournamentMode.SOLO
        var capturedRoomId = ""
        var capturedPass = ""
        var capturedTime = ""
        var capturedEntry = ""
        var capturedPublish = false

        composeTestRule.setContent {
            MyApplicationTheme {
                CreateLobbyBottomSheet(
                    onDismiss = {},
                    onCreateLobby = { title, mode, _, time, entry, rId, rPass, pub, _, _, _, _, _, _, _ ->
                        capturedTitle = title
                        capturedMode = mode
                        capturedTime = time
                        capturedEntry = entry
                        capturedRoomId = rId
                        capturedPass = rPass
                        capturedPublish = pub
                    }
                )
            }
        }

        composeTestRule.onNodeWithText("CREATE SOLO / DUO / SQUAD").assertIsDisplayed()
        composeTestRule.onNodeWithTag("sheet_create_mode_duo").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("sheet_create_lobby_title").performScrollTo().performTextInput("MH^LEGACY Duo Clash")
        composeTestRule.onNodeWithTag("sheet_create_lobby_room_id").performScrollTo().performTextInput("77889900")
        composeTestRule.onNodeWithTag("sheet_create_lobby_room_pass").performScrollTo().performTextInput("LEGACY7")
        composeTestRule.onNodeWithTag("sheet_create_lobby_submit_btn").performScrollTo().performClick()

        assertEquals("MH^LEGACY Duo Clash", capturedTitle)
        assertEquals(TournamentMode.DUO, capturedMode)
        assertEquals("77889900", capturedRoomId)
        assertEquals("LEGACY7", capturedPass)
        assertEquals("Tonight 8:30 PM IST", capturedTime)
        assertEquals("FREE ENTRY", capturedEntry)
        assertTrue(capturedPublish)
    }

    @Test
    fun createLobbyBottomSheet_supportsSquadModeWith12DefaultSlots() {
        var capturedMode = TournamentMode.SOLO
        var capturedSlots = 0L

        composeTestRule.setContent {
            MyApplicationTheme {
                CreateLobbyBottomSheet(
                    onDismiss = {},
                    onCreateLobby = { _, mode, _, _, _, rId, rPass, _, _, _, _, _, _, slots, _ ->
                        capturedMode = mode
                        capturedSlots = slots
                    }
                )
            }
        }

        composeTestRule.onNodeWithTag("sheet_create_mode_squad").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("sheet_create_lobby_title").performScrollTo().performTextInput("MH^LEGACY Squad Battle")
        composeTestRule.onNodeWithTag("sheet_create_lobby_room_id").performScrollTo().performTextInput("11223344")
        composeTestRule.onNodeWithTag("sheet_create_lobby_room_pass").performScrollTo().performTextInput("SQUAD4")
        composeTestRule.onNodeWithTag("sheet_create_lobby_submit_btn").performScrollTo().performClick()

        assertEquals(TournamentMode.SQUAD, capturedMode)
        assertEquals(12L, capturedSlots)
    }

    @Test
    fun registrationSheet_showsPartnerFieldsForDuo() {
        val duoTournament = Tournament(
            id = "t_duo",
            title = "Bermuda Duo Cup",
            mode = TournamentMode.DUO.name
        )
        composeTestRule.setContent {
            MyApplicationTheme {
                RegistrationBottomSheet(
                    tournament = duoTournament,
                    onDismiss = {},
                    onSubmit = { _, _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }
        composeTestRule.onNodeWithTag("reg_player_ign").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("reg_player_uid").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("reg_partner_ign").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("reg_partner_uid").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("reg_member3_ign").assertDoesNotExist()
        composeTestRule.onNodeWithTag("reg_submit_btn").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun registrationSheet_showsFourPlayerFieldsForSquad() {
        val squadTournament = Tournament(
            id = "t_squad",
            title = "Bermuda Squad Cup",
            mode = TournamentMode.SQUAD.name
        )
        composeTestRule.setContent {
            MyApplicationTheme {
                RegistrationBottomSheet(
                    tournament = squadTournament,
                    onDismiss = {},
                    onSubmit = { _, _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }
        composeTestRule.onNodeWithTag("reg_player_ign").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("reg_player_uid").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("reg_partner_ign").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("reg_partner_uid").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("reg_member3_ign").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("reg_member3_uid").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("reg_member4_ign").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("reg_member4_uid").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("reg_submit_btn").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun tournamentLobbySheet_unlocksRoomCredentialsForApprovedPlayer() {
        val tournament = Tournament(
            id = "t1",
            title = "Crimson Solo Night",
            roomPublished = true,
            status = TournamentStatus.LIVE.name
        )
        val reg = Registration(
            id = "t1_u1",
            tournamentId = "t1",
            userId = "u1",
            playerIgn = "MHxSHADOW",
            status = RegistrationStatus.APPROVED.name
        )
        val creds = RoomCredentials(
            id = "credentials",
            tournamentId = "t1",
            roomId = "84920173",
            roomPassword = "MH77",
            published = true
        )
        val roster = listOf(
            PublicRosterEntry(
                id = "t1_u1",
                tournamentId = "t1",
                playerIgn = "MHxSHADOW",
                maskedUid = "2481••••93"
            )
        )
        composeTestRule.setContent {
            MyApplicationTheme {
                TournamentLobbySheet(
                    tournament = tournament,
                    roster = roster,
                    roomCredentials = creds,
                    myRegistration = reg,
                    isAdmin = false,
                    onDismiss = {},
                    onRegisterClick = {}
                )
            }
        }
        composeTestRule.onNodeWithText("84920173").assertIsDisplayed()
        composeTestRule.onNodeWithText("MH77").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("MHxSHADOW").assertCountEquals(2)
        composeTestRule.onAllNodesWithText("MHxSHADOW")[0].assertIsDisplayed()
        composeTestRule.onAllNodesWithText("MHxSHADOW")[1].assertIsDisplayed()
    }

    @Test
    fun rankingsScreen_displaysLeaderboardAndMatchHistory() {
        val uiState = GuildUiState(
            isLoading = false,
            leaderboard = listOf(
                LeaderboardEntry(
                    id = "e1",
                    playerIgn = "MHxSHADOW",
                    maskedUid = "2481••••93",
                    badge = "Gold Crown",
                    wins = 2L,
                    verifiedKills = 10L,
                    prizePoints = 800L,
                    totalPoints = 1050L
                )
            ),
            matchHistory = listOf(
                MatchHistoryEntry(
                    id = "mh1",
                    tournamentTitle = "MH^LEGACY Duo Clash",
                    mode = TournamentMode.DUO.name,
                    mapName = "Purgatory",
                    dateLabel = "Dec 7, 2026",
                    winnerIgn = "MHxAPEX",
                    winnerMaskedUid = "4491••••11",
                    winnerPoints = 600L,
                    winnerBadge = "Crimson Duo",
                    topFraggerIgn = "MHxBLAZE",
                    topFraggerKills = 8L,
                    runnerUpIgn = "MHxTITAN",
                    thirdPlaceIgn = "MHxNOVA",
                    totalPointsAwarded = 1300L
                )
            )
        )

        composeTestRule.setContent {
            MyApplicationTheme {
                RankingsScreen(
                    uiState = uiState,
                    selectedSubTab = RankingsSubTab.HISTORY,
                    onSubTabSelected = {}
                )
            }
        }

        composeTestRule.onNodeWithText("MH^LEGACY Duo Clash").assertIsDisplayed()
        composeTestRule.onNodeWithText("600 Pts").assertIsDisplayed()
        composeTestRule.onNodeWithText("BOOYAH WINNER • Crimson Duo").assertIsDisplayed()
    }

    @Test
    fun adminScreen_rendersApprovalsPane() {
        val tournament = Tournament(
            id = "t1",
            title = "MH^LEGACY Qualifier",
            status = TournamentStatus.UPCOMING.name
        )
        val pendingReg = Registration(
            id = "t1_u2",
            tournamentId = "t1",
            tournamentTitle = "MH^LEGACY Qualifier",
            playerIgn = "MHxREAPER",
            playerUid = "9988776655",
            maskedUid = "9988••••55",
            status = RegistrationStatus.PENDING.name
        )
        composeTestRule.setContent {
            MyApplicationTheme {
                AdminScreen(
                    uiState = GuildUiState(
                        isLoading = false,
                        isAdmin = true,
                        tournaments = listOf(tournament),
                        registrations = listOf(pendingReg),
                        pendingApprovalsCount = 1
                    ),
                    selectedSubTab = AdminSubTab.APPROVALS,
                    selectedRegFilter = RegistrationStatus.PENDING,
                    activeRoomCredentials = null,
                    onSelectRoomTournament = {},
                    onSubTabSelected = {},
                    onRegFilterSelected = {},
                    onApproveRegistration = {},
                    onRejectRegistration = {},
                    onSaveRoomCredentials = { _, _, _, _, _ -> },
                    onSendRoomAlert = { _, _, _, _, _, _ -> },
                    onCreateTournament = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onPublishMatchResult = { _, _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }
        composeTestRule.onNodeWithText("OWNER • ADMIN CONSOLE").assertIsDisplayed()
        composeTestRule.onNodeWithTag("approve_reg_t1_u2").assertIsDisplayed()
        composeTestRule.onNodeWithTag("reject_reg_t1_u2").assertIsDisplayed()
    }

    @Test
    fun adminScreen_rendersRoomsAndAutoNotifyControls() {
        val tournament = Tournament(
            id = "t1",
            title = "MH^LEGACY Qualifier",
            status = TournamentStatus.LIVE.name,
            roomPublished = true
        )
        composeTestRule.setContent {
            MyApplicationTheme {
                AdminScreen(
                    uiState = GuildUiState(
                        isLoading = false,
                        isAdmin = true,
                        tournaments = listOf(tournament)
                    ),
                    selectedSubTab = AdminSubTab.ROOMS,
                    selectedRegFilter = RegistrationStatus.PENDING,
                    activeRoomCredentials = RoomCredentials(
                        id = "credentials",
                        tournamentId = "t1",
                        roomId = "55443322",
                        roomPassword = "MH99",
                        published = true
                    ),
                    onSelectRoomTournament = {},
                    onSubTabSelected = {},
                    onRegFilterSelected = {},
                    onApproveRegistration = {},
                    onRejectRegistration = {},
                    onSaveRoomCredentials = { _, _, _, _, _ -> },
                    onSendRoomAlert = { _, _, _, _, _, _ -> },
                    onCreateTournament = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                    onPublishMatchResult = { _, _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }
        composeTestRule.onNodeWithTag("admin_room_id_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_room_pass_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_room_publish_switch").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_room_autonotify_switch").assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_room_save_btn").assertIsDisplayed()
    }

    @Test
    fun adminScreen_createLobbyShowsSoloDuoRoomIdPasswordTimeAndEntry() {
        var createdTitle = ""
        var createdMode = TournamentMode.SOLO
        var createdTime = ""
        var createdEntry = ""
        var createdRoomId = ""
        var createdPass = ""
        var createdPublishNow = false

        composeTestRule.setContent {
            MyApplicationTheme {
                AdminScreen(
                    uiState = GuildUiState(
                        isLoading = false,
                        isAdmin = true
                    ),
                    selectedSubTab = AdminSubTab.TOURNAMENTS,
                    selectedRegFilter = RegistrationStatus.PENDING,
                    activeRoomCredentials = null,
                    onSelectRoomTournament = {},
                    onSubTabSelected = {},
                    onRegFilterSelected = {},
                    onApproveRegistration = {},
                    onRejectRegistration = {},
                    onSaveRoomCredentials = { _, _, _, _, _ -> },
                    onSendRoomAlert = { _, _, _, _, _, _ -> },
                    onCreateTournament = { title, mode, _, schedule, entry, roomId, roomPass, publishNow, _, _, _, _, _, _, onSuccess ->
                        createdTitle = title
                        createdMode = mode
                        createdTime = schedule
                        createdEntry = entry
                        createdRoomId = roomId
                        createdPass = roomPass
                        createdPublishNow = publishNow
                        onSuccess()
                    },
                    onPublishMatchResult = { _, _, _, _, _, _, _, _, _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithText("CREATE SOLO / DUO / SQUAD LOBBY").assertIsDisplayed()
        composeTestRule.onNodeWithTag("create_mode_duo").performClick()
        composeTestRule.onNodeWithTag("create_tournament_title").performTextInput("MH Night Duo")
        composeTestRule.onNodeWithTag("create_lobby_room_id").performScrollTo().performTextInput("90919293")
        composeTestRule.onNodeWithTag("create_lobby_room_pass").performScrollTo().performTextInput("MH2026")
        composeTestRule.onNodeWithTag("create_lobby_publish_switch").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("create_tournament_btn").performScrollTo().performClick()

        assertEquals("MH Night Duo", createdTitle)
        assertEquals(TournamentMode.DUO, createdMode)
        assertEquals("Tonight 8:30 PM IST", createdTime)
        assertEquals("FREE ENTRY", createdEntry)
        assertEquals("90919293", createdRoomId)
        assertEquals("MH2026", createdPass)
        assertTrue(createdPublishNow)
    }

    @Test
    fun roomAlertsBottomSheet_rendersDispatchedCredentials() {
        val alert = RoomAlert(
            id = "a1",
            tournamentId = "t1",
            tournamentTitle = "Crimson Solo Night",
            title = "Room ID & Password Live",
            message = "Join 10 mins early",
            roomId = "77441122",
            roomPassword = "GG99",
            recipientCount = 12L,
            recipientSummary = "MHxSHADOW +11 more"
        )
        composeTestRule.setContent {
            MyApplicationTheme {
                RoomAlertsBottomSheet(
                    alerts = listOf(alert),
                    unreadCount = 1,
                    onMarkAlertRead = {},
                    onMarkAllRead = {},
                    onDismiss = {}
                )
            }
        }
        composeTestRule.onNodeWithText("ROOM ALERTS INBOX").assertIsDisplayed()
        composeTestRule.onNodeWithText("77441122").assertIsDisplayed()
        composeTestRule.onNodeWithText("GG99").assertIsDisplayed()
    }

    @Test
    fun localGuildStore_createAndDeleteTournament_removesLobbyAndCredentials() = runBlocking {
        val tempFile = File.createTempFile("guild_store_test", ".preferences_pb")
        tempFile.deleteOnExit()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val dataStore = PreferenceDataStoreFactory.create(
                scope = scope,
                produceFile = { tempFile }
            )
            val store = LocalGuildStore(
                dataStore = dataStore,
                activeUserIdProvider = { "player_$OWNER_MOBILE_NUMBER" },
                adminModeFlow = flowOf(true)
            )
            val createResult = store.createTournament(
                title = "MH Owner Clash",
                mode = TournamentMode.DUO,
                mapName = "Bermuda",
                scheduleLabel = "Tonight 9:00 PM IST",
                entryLabel = "FREE ENTRY",
                roomId = "44556677",
                roomPassword = "OWNER",
                publishRoomNow = true,
                firstPrizePoints = 500L,
                secondPrizePoints = 300L,
                thirdPrizePoints = 150L,
                killPoints = 25L,
                winnerBadge = "Gold Crown",
                maxSlots = 24L
            )
            assertTrue(createResult.isSuccess)
            val createdList = store.observeTournaments().first()
            assertEquals(1, createdList.size)
            val lobbyId = createdList.first().id
            assertEquals("44556677", store.observeRoomCredentials(lobbyId).first()?.roomId)

            val deleteResult = store.deleteTournament(lobbyId)
            assertTrue(deleteResult.isSuccess)
            assertTrue(store.observeTournaments().first().isEmpty())
            assertEquals(null, store.observeRoomCredentials(lobbyId).first())
        } finally {
            scope.cancel()
            tempFile.delete()
        }
    }

    @Test
    fun localGuildStore_squadRegistrationAndApproval_masksAllFourMemberUids() = runBlocking {
        val tempFile = File.createTempFile("guild_squad_test", ".preferences_pb")
        tempFile.deleteOnExit()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        try {
            val dataStore = PreferenceDataStoreFactory.create(
                scope = scope,
                produceFile = { tempFile }
            )
            val store = LocalGuildStore(
                dataStore = dataStore,
                activeUserIdProvider = { "player_$OWNER_MOBILE_NUMBER" },
                adminModeFlow = flowOf(true)
            )
            val createResult = store.createTournament(
                title = "MH Squad War",
                mode = TournamentMode.SQUAD,
                mapName = "Bermuda",
                scheduleLabel = "Tonight 9:30 PM IST",
                entryLabel = "FREE ENTRY",
                roomId = "55667788",
                roomPassword = "SQUAD",
                publishRoomNow = true,
                firstPrizePoints = 800L,
                secondPrizePoints = 400L,
                thirdPrizePoints = 200L,
                killPoints = 25L,
                winnerBadge = "Squad Kings",
                maxSlots = 12L
            )
            assertTrue(createResult.isSuccess)
            val squadLobby = store.observeTournaments().first().single()
            assertEquals(TournamentMode.SQUAD, squadLobby.tournamentMode)

            // Reject duplicate UID across squad members
            val duplicateFail = store.registerPlayer(
                tournament = squadLobby,
                playerIgn = "P1",
                playerUid = "11112222",
                partnerIgn = "P2",
                partnerUid = "11112222",
                squadNote = "",
                squadMember3Ign = "P3",
                squadMember3Uid = "33334444",
                squadMember4Ign = "P4",
                squadMember4Uid = "55556666"
            )
            assertTrue(duplicateFail.isFailure)

            val registerOk = store.registerPlayer(
                tournament = squadLobby,
                playerIgn = "MHxCAP",
                playerUid = "11112222",
                partnerIgn = "MHxBLAZE",
                partnerUid = "22223333",
                squadNote = "Team Legacy",
                squadMember3Ign = "MHxVORTEX",
                squadMember3Uid = "33334444",
                squadMember4Ign = "MHxSTORM",
                squadMember4Uid = "44445555"
            )
            assertTrue(registerOk.isSuccess)

            val savedReg = store.observeRegistrations(
                userId = "player_$OWNER_MOBILE_NUMBER",
                isAdmin = true
            ).first().single()
            assertEquals("MHxVORTEX", savedReg.squadMember3Ign)
            assertEquals("MHxSTORM", savedReg.squadMember4Ign)
            assertTrue(store.approveRegistration(savedReg).isSuccess)

            val roster = store.observePublicRoster(squadLobby.id).first().single()
            assertEquals("MHxCAP", roster.playerIgn)
            assertEquals("MHxBLAZE", roster.partnerIgn)
            assertEquals("MHxVORTEX", roster.squadMember3Ign)
            assertEquals("MHxSTORM", roster.squadMember4Ign)
            assertEquals("1111•••22", roster.maskedUid)
            assertEquals("3333•••44", roster.squadMember3MaskedUid)
            assertEquals("4444•••55", roster.squadMember4MaskedUid)
        } finally {
            scope.cancel()
            tempFile.delete()
        }
    }
}
