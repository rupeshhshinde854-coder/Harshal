package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.R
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
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack

enum class AuthOnboardingStep(val stepNumber: Int, val label: String) {
    MOBILE(1, "Mobile"),
    OTP(2, "OTP"),
    PROFILE_SETUP(3, "Profile")
}

const val MASTER_TEST_OTP = "123456"

fun isValidMobileNumber(mobile: String): Boolean {
    val clean = mobile.trim()
    return clean.length == 10 && clean.all { it.isDigit() }
}

fun isValidTestOtp(mobileNumber: String, otp: String): Boolean {
    val cleanMobile = mobileNumber.filter { it.isDigit() }
    val cleanOtp = otp.trim()
    if (cleanMobile.length != 10) return false
    if (!cleanOtp.all { it.isDigit() }) return false
    return cleanOtp == MASTER_TEST_OTP || cleanOtp == cleanMobile.takeLast(4)
}

fun validatePlayerSetup(playerName: String, freeFireUid: String): String? {
    val cleanName = playerName.trim()
    val cleanUid = freeFireUid.trim()
    return when {
        cleanName.length !in 2..30 -> "Enter your Player Name / IGN (2–30 characters)."
        !cleanUid.all { it.isDigit() } || cleanUid.length !in 8..12 ->
            "Enter a valid Free Fire UID (8–12 digits)."
        else -> null
    }
}

@Composable
fun AuthScreen(
    onOnboardingComplete: (mobileNumber: String, playerName: String, freeFireUid: String) -> Unit,
    modifier: Modifier = Modifier,
    initialMobileNumber: String = "",
    initialPlayerName: String = "",
    initialFreeFireUid: String = ""
) {
    var currentStep by rememberSaveable { mutableStateOf(AuthOnboardingStep.MOBILE) }
    var mobileNumber by rememberSaveable { mutableStateOf(initialMobileNumber) }
    var otpCode by rememberSaveable { mutableStateOf("") }
    var playerName by rememberSaveable { mutableStateOf(initialPlayerName) }
    var freeFireUid by rememberSaveable { mutableStateOf(initialFreeFireUid) }
    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = currentStep != AuthOnboardingStep.MOBILE) {
        errorMessage = null
        currentStep = when (currentStep) {
            AuthOnboardingStep.OTP -> AuthOnboardingStep.MOBILE
            AuthOnboardingStep.PROFILE_SETUP -> AuthOnboardingStep.OTP
            AuthOnboardingStep.MOBILE -> AuthOnboardingStep.MOBILE
        }
    }

    AuthOnboardingContent(
        currentStep = currentStep,
        mobileNumber = mobileNumber,
        otpCode = otpCode,
        playerName = playerName,
        freeFireUid = freeFireUid,
        errorMessage = errorMessage,
        onMobileChanged = { input ->
            if (input.length <= 10 && input.all { it.isDigit() }) {
                mobileNumber = input
                errorMessage = null
            }
        },
        onGetOtpClick = {
            if (!isValidMobileNumber(mobileNumber)) {
                errorMessage = "Enter a valid 10-digit mobile number."
            } else {
                errorMessage = null
                otpCode = ""
                currentStep = AuthOnboardingStep.OTP
            }
        },
        onOtpChanged = { input ->
            if (input.length <= 6 && input.all { it.isDigit() }) {
                otpCode = input
                errorMessage = null
            }
        },
        onVerifyOtpClick = {
            if (!isValidTestOtp(mobileNumber, otpCode)) {
                errorMessage = "Invalid OTP. Enter last 4 digits (${mobileNumber.takeLast(4)}) or $MASTER_TEST_OTP."
            } else {
                errorMessage = null
                currentStep = AuthOnboardingStep.PROFILE_SETUP
            }
        },
        onChangeMobileClick = {
            errorMessage = null
            otpCode = ""
            currentStep = AuthOnboardingStep.MOBILE
        },
        onPlayerNameChanged = { input ->
            if (input.length <= 30) {
                playerName = input
                errorMessage = null
            }
        },
        onFreeFireUidChanged = { input ->
            if (input.length <= 12 && input.all { it.isDigit() }) {
                freeFireUid = input
                errorMessage = null
            }
        },
        onSaveAndEnterClick = {
            val validationError = validatePlayerSetup(playerName, freeFireUid)
            if (validationError != null) {
                errorMessage = validationError
            } else {
                errorMessage = null
                onOnboardingComplete(
                    mobileNumber.trim(),
                    playerName.trim(),
                    freeFireUid.trim()
                )
            }
        },
        modifier = modifier
    )
}

@Composable
fun AuthOnboardingContent(
    currentStep: AuthOnboardingStep,
    mobileNumber: String,
    otpCode: String,
    playerName: String,
    freeFireUid: String,
    errorMessage: String?,
    onMobileChanged: (String) -> Unit,
    onGetOtpClick: () -> Unit,
    onOtpChanged: (String) -> Unit,
    onVerifyOtpClick: () -> Unit,
    onChangeMobileClick: () -> Unit,
    onPlayerNameChanged: (String) -> Unit,
    onFreeFireUidChanged: (String) -> Unit,
    onSaveAndEnterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_arena_1796702191698),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            VoidBlack.copy(alpha = 0.65f),
                            VoidBlack.copy(alpha = 0.90f),
                            VoidBlack.copy(alpha = 0.98f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_guild_crest_1796702191949),
                contentDescription = "MH^LEGACY GUILD Crest",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(88.dp)
                    .clip(RoundedCornerShape(20.dp))
            )

            Surface(
                color = CrimsonContainer,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, CrimsonPrimary.copy(alpha = 0.6f))
            ) {
                Text(
                    text = "OFFICIAL GUILD ARENA",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldBright,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            Text(
                text = "MH^LEGACY GUILD",
                style = MaterialTheme.typography.displaySmall,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )

            OnboardingStepIndicator(currentStep = currentStep)

            Card(
                colors = CardDefaults.cardColors(containerColor = CarbonSurface.copy(alpha = 0.96f)),
                border = BorderStroke(1.dp, CrimsonPrimary.copy(alpha = 0.55f)),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (currentStep) {
                        AuthOnboardingStep.MOBILE -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(GoldContainer, RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PhoneAndroid,
                                        contentDescription = null,
                                        tint = GoldBright,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "STEP 1 OF 3 • MOBILE LOGIN",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldPrimary
                                    )
                                    Text(
                                        text = "Enter Mobile Number",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary
                                    )
                                }
                            }

                            Text(
                                text = "Sign in once with your 10-digit mobile number to unlock Solo, Duo & Squad Free Fire tournaments.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )

                            OutlinedTextField(
                                value = mobileNumber,
                                onValueChange = onMobileChanged,
                                label = { Text("10-Digit Mobile Number") },
                                placeholder = { Text("9876543210") },
                                prefix = {
                                    Text(
                                        text = "+91 ",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = GoldBright
                                    )
                                },
                                supportingText = {
                                    Text(
                                        text = "${mobileNumber.length} / 10 digits",
                                        color = if (mobileNumber.length == 10) EmeraldSuccess else TextMuted
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = guildTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_mobile_input")
                            )

                            if (errorMessage != null) {
                                ErrorAlertBanner(errorMessage)
                            }

                            Button(
                                onClick = onGetOtpClick,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CrimsonAccent,
                                    contentColor = TextPrimary
                                ),
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("get_otp_btn")
                            ) {
                                Text(
                                    text = "GET OTP",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        AuthOnboardingStep.OTP -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(GoldContainer, RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Lock,
                                            contentDescription = null,
                                            tint = GoldBright,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = "STEP 2 OF 3 • OTP CHECK",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldPrimary
                                        )
                                        Text(
                                            text = "Enter OTP",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = TextPrimary
                                        )
                                    }
                                }

                                TextButton(
                                    onClick = onChangeMobileClick,
                                    modifier = Modifier.testTag("change_mobile_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Change Mobile Number",
                                        tint = GoldBright,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Edit",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = GoldBright
                                    )
                                }
                            }

                            Surface(
                                color = GunmetalElevated,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, GunmetalBorder)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Mobile: +91 $mobileNumber",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "Testing OTP: last 4 digits (${mobileNumber.takeLast(4)}) or master OTP $MASTER_TEST_OTP.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = GoldBright
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = otpCode,
                                onValueChange = onOtpChanged,
                                label = { Text("OTP Code") },
                                placeholder = { Text("e.g., ${mobileNumber.takeLast(4)} or 123456") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = guildTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("login_otp_input")
                            )

                            if (errorMessage != null) {
                                ErrorAlertBanner(errorMessage)
                            }

                            Button(
                                onClick = onVerifyOtpClick,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CrimsonAccent,
                                    contentColor = TextPrimary
                                ),
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("verify_otp_btn")
                            ) {
                                Text(
                                    text = "VERIFY OTP",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        AuthOnboardingStep.PROFILE_SETUP -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(GoldContainer, RoundedCornerShape(8.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.SportsEsports,
                                        contentDescription = null,
                                        tint = GoldBright,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "STEP 3 OF 3 • PLAYER PROFILE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldPrimary
                                    )
                                    Text(
                                        text = "Player Name & UID",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary
                                    )
                                }
                            }

                            Surface(
                                color = GoldContainer.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = EmeraldSuccess,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Verified Mobile: +91 $mobileNumber",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = GoldBright
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = playerName,
                                onValueChange = onPlayerNameChanged,
                                label = { Text("Player Name (Free Fire IGN)") },
                                placeholder = { Text("e.g., MHxSHADOW") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Badge,
                                        contentDescription = null,
                                        tint = GoldPrimary
                                    )
                                },
                                singleLine = true,
                                colors = guildTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("setup_player_name_input")
                            )

                            OutlinedTextField(
                                value = freeFireUid,
                                onValueChange = onFreeFireUidChanged,
                                label = { Text("Free Fire UID (8–12 digits)") },
                                placeholder = { Text("e.g., 2481904593") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Shield,
                                        contentDescription = null,
                                        tint = CrimsonPrimary
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                colors = guildTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("setup_ff_uid_input")
                            )

                            if (errorMessage != null) {
                                ErrorAlertBanner(errorMessage)
                            }

                            Button(
                                onClick = onSaveAndEnterClick,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CrimsonAccent,
                                    contentColor = TextPrimary
                                ),
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("save_enter_app_btn")
                            ) {
                                Text(
                                    text = "SAVE & ENTER APP",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = "Your Name, Mobile Number & Free Fire UID are saved locally so you stay logged in.",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun OnboardingStepIndicator(currentStep: AuthOnboardingStep) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AuthOnboardingStep.entries.forEach { step ->
            val isCompleted = step.stepNumber < currentStep.stepNumber
            val isActive = step == currentStep
            Surface(
                color = when {
                    isActive -> CrimsonContainer
                    isCompleted -> GoldContainer
                    else -> CarbonSurface.copy(alpha = 0.85f)
                },
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(
                    width = 1.dp,
                    color = when {
                        isActive -> CrimsonPrimary
                        isCompleted -> GoldPrimary
                        else -> GunmetalBorder
                    }
                ),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "${step.stepNumber}. ${step.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = when {
                        isActive -> GoldBright
                        isCompleted -> GoldBright
                        else -> TextMuted
                    },
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun ErrorAlertBanner(message: String) {
    Surface(
        color = CrimsonContainer,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, CrimsonPrimary)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AuthOnboardingPreview() {
    MyApplicationTheme {
        AuthOnboardingContent(
            currentStep = AuthOnboardingStep.MOBILE,
            mobileNumber = "9876543210",
            otpCode = "",
            playerName = "",
            freeFireUid = "",
            errorMessage = null,
            onMobileChanged = {},
            onGetOtpClick = {},
            onOtpChanged = {},
            onVerifyOtpClick = {},
            onChangeMobileClick = {},
            onPlayerNameChanged = {},
            onFreeFireUidChanged = {},
            onSaveAndEnterClick = {}
        )
    }
}
