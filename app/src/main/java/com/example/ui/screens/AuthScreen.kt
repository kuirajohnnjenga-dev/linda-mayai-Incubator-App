package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.auth.OfflineFarmAuth
import com.example.auth.onGoogleSignInClicked
import com.example.data.remote.DjangoApiClient
import com.example.data.remote.DjangoWhatsappOtpRequestDto
import com.example.data.remote.DjangoWhatsappOtpVerifyRequestDto
import com.example.notifications.ReminderScheduler
import com.example.ui.strings.AppLanguage
import com.example.ui.strings.LocalAppStrings
import com.example.ui.theme.FarmButtons
import com.example.ui.theme.SvNavy
import com.example.ui.theme.SvTheme
import com.example.ui.theme.SvVoltOrange
import kotlinx.coroutines.launch

private enum class AuthMode {
    PIN_UNLOCK,
    LOGIN_OTP,
    CREATE_ACCOUNT,
}

@Composable
fun AuthScreen(
    initialExistingUserLogin: Boolean = false,
    onToggleLanguage: () -> Unit,
    onWatchIntro: (() -> Unit)? = null,
    onOfflineUnlock: (userId: String, displayName: String) -> Unit,
    onAuthSuccess: () -> Unit,
) {
    val s = LocalAppStrings.current
    val isSw = s.lang == AppLanguage.SW
    val context = LocalContext.current
    val isInspection = LocalInspectionMode.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context.applicationContext) }

    val offlineSetup = remember(context) { OfflineFarmAuth.getSetup(context) }
    val djangoClient = remember(context) { DjangoApiClient(context) }
    val waSessionExpired = remember(djangoClient) { djangoClient.isSessionExpired() }
    val hasExistingPin = offlineSetup.hasPin && offlineSetup.phone.isNotBlank()

    // Choose the most helpful landing mode:
    // - If user tapped "Existing user? Log In with OTP" on intro video -> LOGIN_OTP
    // - If returning farmer has a valid local PIN & non-expired token -> PIN_UNLOCK
    // - If 30-day WhatsApp token expired -> LOGIN_OTP (quick renew with OTP!)
    // - Otherwise brand-new user -> CREATE_ACCOUNT (Phone + Name/County + Set PIN + OTP)
    var authMode by remember(initialExistingUserLogin) {
        mutableStateOf(
            when {
                initialExistingUserLogin -> AuthMode.LOGIN_OTP
                hasExistingPin && !waSessionExpired -> AuthMode.PIN_UNLOCK
                waSessionExpired -> AuthMode.LOGIN_OTP
                else -> AuthMode.CREATE_ACCOUNT
            }
        )
    }

    // Fast PIN Unlock state
    var unlockPin by remember { mutableStateOf("") }
    var unlockError by remember { mutableStateOf<String?>(null) }

    // Shared WhatsApp OTP state (used by both LOGIN_OTP and CREATE_ACCOUNT)
    var phone by remember { mutableStateOf(offlineSetup.phone) }
    var displayName by remember { mutableStateOf(offlineSetup.displayName) }
    var county by remember { mutableStateOf(offlineSetup.town) }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var challengeId by remember { mutableStateOf("") }
    var waBusy by remember { mutableStateOf(false) }
    var waError by remember { mutableStateOf<String?>(null) }
    var waStatus by remember {
        mutableStateOf<String?>(
            if (waSessionExpired) {
                if (isSw) "Uthibitisho wa mwezi umekwisha. Ingia tena kwa OTP ya WhatsApp."
                else "Monthly verification expired. Log in once with WhatsApp OTP to renew."
            } else null
        )
    }

    // Optional Google cloud backup state
    var googleLoading by remember { mutableStateOf(false) }
    var googleError by remember { mutableStateOf<String?>(null) }

    val isLoginOtp = authMode == AuthMode.LOGIN_OTP
    val cleanPhoneDigits = phone.filter(Char::isDigit)
    val pinValid = newPin.length in 4..6 && newPin.all(Char::isDigit)
    val pinsMatch = pinValid && newPin == confirmPin
    val canRequestOtp = cleanPhoneDigits.length >= 9 && (isLoginOtp || pinsMatch) && !waBusy
    val canVerifyOtp = challengeId.isNotBlank() && otpCode.length >= 4 && !waBusy

    val heroPreview = if (isInspection) painterResource(R.drawable.img_farm_hero) else null
    val logoPreview = if (isInspection) painterResource(R.drawable.ic_sv_brand_logo) else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 540.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            // Compact VoltGo Header Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(194.dp)
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)),
            ) {
                AsyncImage(
                    model = R.drawable.img_farm_hero,
                    contentDescription = stringResource(R.string.cd_hero_banner),
                    placeholder = heroPreview,
                    error = heroPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    SvTheme.colors.headerBg.copy(alpha = 0.88f),
                                    SvNavy.copy(alpha = 0.88f),
                                    SvTheme.colors.headerBg.copy(alpha = 0.96f),
                                )
                            )
                        ),
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AsyncImage(
                                model = R.drawable.ic_sv_brand_logo,
                                contentDescription = stringResource(R.string.cd_app_logo),
                                placeholder = logoPreview,
                                error = logoPreview,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(99.dp)),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "VoltGo Systems",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.8f),
                                )
                            }
                        }

                        Surface(
                            color = SvVoltOrange,
                            shape = RoundedCornerShape(99.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(99.dp))
                                .clickable(onClick = onToggleLanguage)
                                .testTag("auth_language_toggle"),
                        ) {
                            Text(
                                text = s.switchLangLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = SvNavy,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            )
                        }
                    }

                    Text(
                        text = when (authMode) {
                            AuthMode.PIN_UNLOCK -> if (isSw) "Karibu tena!" else "Welcome back"
                            AuthMode.LOGIN_OTP -> if (isSw) "Ingia kwa OTP" else "Log In with OTP"
                            AuthMode.CREATE_ACCOUNT -> if (isSw) "Fungua Akaunti Yako" else "Create Your Account"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (authMode == AuthMode.PIN_UNLOCK && hasExistingPin) {
                    // ─── FAST RETURNING FARMER PIN UNLOCK ───
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(22.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = SvVoltOrange)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = if (isSw) "Fungua kwa PIN" else "Quick PIN Unlock",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = offlineSetup.phone,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = unlockPin,
                                onValueChange = {
                                    if (it.length <= 6 && it.all(Char::isDigit)) {
                                        unlockPin = it
                                        unlockError = null
                                    }
                                },
                                label = { Text(if (isSw) "Weka PIN yako (4–6)" else "Enter your PIN (4–6 digits)") },
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("offline_login_pin"),
                            )

                            if (unlockError != null) {
                                Text(
                                    text = unlockError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SvTheme.colors.alert,
                                )
                            }

                            Button(
                                onClick = {
                                    if (OfflineFarmAuth.verifyPin(context, unlockPin)) {
                                        val uid = offlineSetup.linkedUserId.ifBlank {
                                            "wa_${offlineSetup.phone.filter(Char::isDigit)}"
                                        }
                                        OfflineFarmAuth.setActiveSession(context, uid)
                                        onOfflineUnlock(uid, offlineSetup.displayName.ifBlank { "VoltGo Farmer" })
                                    } else {
                                        unlockError = if (isSw) "PIN si sahihi. Jaribu tena." else "Incorrect PIN. Try again."
                                    }
                                },
                                enabled = unlockPin.length >= 4,
                                colors = FarmButtons.primary(),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("offline_login_button"),
                            ) {
                                Text(if (isSw) "Ingia" else "Unlock", fontWeight = FontWeight.Bold)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                TextButton(
                                    onClick = {
                                        challengeId = ""
                                        otpCode = ""
                                        waError = null
                                        authMode = AuthMode.LOGIN_OTP
                                    },
                                    modifier = Modifier.height(48.dp).testTag("auth_switch_otp_button"),
                                ) {
                                    Text(if (isSw) "Ingia kwa OTP" else "Log in with OTP")
                                }
                                TextButton(
                                    onClick = {
                                        challengeId = ""
                                        otpCode = ""
                                        waError = null
                                        authMode = AuthMode.CREATE_ACCOUNT
                                    },
                                    modifier = Modifier.height(48.dp).testTag("auth_switch_create_button"),
                                ) {
                                    Text(if (isSw) "Akaunti Mpya" else "New account")
                                }
                            }
                        }
                    }
                } else {
                    // ─── MODE SWITCHER: EXISTING USER (OTP LOGIN) vs NEW USER (CREATE ACCOUNT) ───
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Surface(
                                color = if (isLoginOtp) MaterialTheme.colorScheme.surface else Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                                shadowElevation = if (isLoginOtp) 1.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (!waBusy) {
                                            authMode = AuthMode.LOGIN_OTP
                                            challengeId = ""
                                            otpCode = ""
                                            waError = null
                                            waStatus = null
                                        }
                                    }
                                    .testTag("auth_mode_login_otp"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (isSw) "Ingia (OTP)" else "Log In (OTP)",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isLoginOtp) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (isLoginOtp) FontWeight.Bold else FontWeight.Medium,
                                    )
                                }
                            }
                            Surface(
                                color = if (!isLoginOtp) MaterialTheme.colorScheme.surface else Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                                shadowElevation = if (!isLoginOtp) 1.dp else 0.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (!waBusy) {
                                            authMode = AuthMode.CREATE_ACCOUNT
                                            challengeId = ""
                                            otpCode = ""
                                            waError = null
                                            waStatus = null
                                        }
                                    }
                                    .testTag("auth_mode_create_account"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (isSw) "Akaunti Mpya" else "Create Account",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (!isLoginOtp) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (!isLoginOtp) FontWeight.Bold else FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }

                    // ─── WHATSAPP OTP CARD (Login OR Create Account) ───
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(22.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (challengeId.isBlank()) Icons.Rounded.PhoneAndroid else Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    tint = SvVoltOrange,
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        challengeId.isNotBlank() ->
                                            if (isSw) "Weka Msimbo wa WhatsApp" else "Enter WhatsApp OTP"
                                        isLoginOtp ->
                                            if (isSw) "Ingia kwa Namba ya Simu" else "Existing User Login"
                                        else ->
                                            if (isSw) "Simu, PIN & WhatsApp OTP" else "Phone, PIN & WhatsApp OTP"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            Text(
                                text = when {
                                    isLoginOtp && isSw ->
                                        "Weka namba yako ya WhatsApp upokee msimbo wa kuingia kwenye akaunti yako."
                                    isLoginOtp ->
                                        "Enter your registered WhatsApp number to receive a one-time login code."
                                    isSw ->
                                        "Unabaki umeingia kwenye simu hii. Uthibitisho wa WhatsApp unasasishwa kila siku 30."
                                    else ->
                                        "Set a quick PIN and verify your phone on WhatsApp (renews every 30 days)."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it; waError = null },
                                enabled = challengeId.isBlank() && !waBusy,
                                label = { Text(if (isSw) "Namba ya WhatsApp *" else "WhatsApp Phone Number *") },
                                placeholder = { Text("0712345678") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("auth_whatsapp_phone"),
                            )

                            // Extra registration fields only shown in CREATE_ACCOUNT mode
                            if (challengeId.isBlank() && !isLoginOtp) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = displayName,
                                        onValueChange = { displayName = it },
                                        label = { Text(if (isSw) "Jina Lako" else "Full Name") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("auth_whatsapp_name"),
                                    )
                                    OutlinedTextField(
                                        value = county,
                                        onValueChange = { county = it },
                                        label = { Text(if (isSw) "Kaunti" else "County") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("auth_whatsapp_county"),
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = newPin,
                                        onValueChange = {
                                            if (it.length <= 6 && it.all(Char::isDigit)) {
                                                newPin = it
                                                waError = null
                                            }
                                        },
                                        label = { Text(if (isSw) "Weka PIN (4–6) *" else "Set PIN (4–6) *") },
                                        visualTransformation = PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("auth_set_pin"),
                                    )
                                    OutlinedTextField(
                                        value = confirmPin,
                                        onValueChange = {
                                            if (it.length <= 6 && it.all(Char::isDigit)) {
                                                confirmPin = it
                                                waError = null
                                            }
                                        },
                                        label = { Text(if (isSw) "Thibitisha PIN *" else "Confirm PIN *") },
                                        visualTransformation = PasswordVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("auth_confirm_pin"),
                                    )
                                }

                                if (confirmPin.isNotEmpty() && !pinsMatch) {
                                    Text(
                                        text = if (isSw) "PIN hazilingani (tarakimu 4–6)." else "PINs must match (4–6 digits).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SvTheme.colors.alert,
                                    )
                                }
                            }

                            if (challengeId.isNotBlank()) {
                                OutlinedTextField(
                                    value = otpCode,
                                    onValueChange = { if (it.length <= 8) otpCode = it.filter(Char::isDigit) },
                                    label = { Text(if (isSw) "Msimbo wa WhatsApp (OTP) *" else "WhatsApp OTP Code *") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("auth_whatsapp_otp"),
                                )
                            }

                            if (!waStatus.isNullOrBlank()) {
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = waStatus.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }
                            }

                            if (!waError.isNullOrBlank()) {
                                Surface(
                                    color = SvTheme.colors.alertContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = waError.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SvTheme.colors.onAlertContainer,
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }
                            }

                            if (challengeId.isBlank()) {
                                Button(
                                    onClick = {
                                        val clean = phone.filter { it.isDigit() || it == '+' }.trim()
                                        waBusy = true
                                        waError = null
                                        waStatus = null
                                        scope.launch {
                                            val res = runCatching {
                                                val api = djangoClient.serviceOrNull()
                                                    ?: error("Server URL is not configured.")
                                                api.requestWhatsappOtp(
                                                    DjangoWhatsappOtpRequestDto(
                                                        phone = clean,
                                                        deviceId = djangoClient.getNodeId(),
                                                    )
                                                )
                                            }
                                            waBusy = false
                                            res.fold(
                                                onSuccess = { dto ->
                                                    challengeId = dto.effectiveChallengeId().ifBlank { clean }
                                                    waStatus = dto.effectiveMessage().ifBlank {
                                                        if (isSw) "Msimbo wa OTP umetumwa kwenye WhatsApp ($clean)."
                                                        else "OTP code sent to your WhatsApp ($clean)."
                                                    }
                                                },
                                                onFailure = { err ->
                                                    waError = err.message ?: "Could not send WhatsApp code."
                                                },
                                            )
                                        }
                                    },
                                    enabled = canRequestOtp,
                                    colors = FarmButtons.primary(),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("auth_whatsapp_send_button"),
                                ) {
                                    if (waBusy) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Text(
                                        text = if (isSw) "Tuma Msimbo wa WhatsApp" else "Send WhatsApp OTP",
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            } else {
                                Button(
                                    onClick = {
                                        val clean = phone.filter { it.isDigit() || it == '+' }.trim()
                                        waBusy = true
                                        waError = null
                                        scope.launch {
                                            val res = runCatching {
                                                val api = djangoClient.serviceOrNull()
                                                    ?: error("Server URL is not configured.")
                                                api.verifyWhatsappOtp(
                                                    DjangoWhatsappOtpVerifyRequestDto(
                                                        challengeId = challengeId,
                                                        code = otpCode.trim(),
                                                        phone = clean,
                                                        deviceId = djangoClient.getNodeId(),
                                                        displayName = if (isLoginOtp) "" else displayName.trim().take(80),
                                                        county = if (isLoginOtp) "" else county.trim().take(60),
                                                    )
                                                )
                                            }
                                            waBusy = false
                                            res.fold(
                                                onSuccess = { dto ->
                                                    val access = dto.effectiveAccessToken()
                                                    if (access.isBlank()) {
                                                        waError = "Server did not return a session token."
                                                    } else {
                                                        val resolvedName = dto.effectiveDisplayName()
                                                            .ifBlank { displayName.trim() }
                                                            .ifBlank { offlineSetup.displayName }
                                                            .ifBlank { "VoltGo Farmer" }
                                                        val resolvedPhone = dto.phone.ifBlank { clean }
                                                        djangoClient.saveShopSession(
                                                            accessToken = access,
                                                            refreshToken = dto.effectiveRefreshToken(),
                                                            customerName = resolvedName,
                                                            customerPhone = resolvedPhone,
                                                            verifiedInvoice = dto.verifiedInvoice.orEmpty(),
                                                            expiresAtMs = dto.effectiveExpiresAtMs(),
                                                            expiresInSeconds = dto.expiresInSeconds,
                                                        )
                                                        val uid = dto.farmerId.ifBlank {
                                                            "wa_${resolvedPhone.filter(Char::isDigit)}"
                                                        }
                                                        OfflineFarmAuth.saveOnboardingDetails(
                                                            context = context,
                                                            displayName = resolvedName,
                                                            farmName = offlineSetup.farmName,
                                                            town = county.trim().ifBlank { offlineSetup.town },
                                                            kplcRegion = offlineSetup.kplcRegion,
                                                            phone = resolvedPhone,
                                                            invoiceNumber = dto.verifiedInvoice.orEmpty().ifBlank { offlineSetup.invoiceNumber },
                                                            pin = if (isLoginOtp) "" else newPin,
                                                            waterHour = offlineSetup.waterHour,
                                                            waterMinute = offlineSetup.waterMinute,
                                                        )
                                                        OfflineFarmAuth.setActiveSession(context, uid)
                                                        ReminderScheduler.scheduleDailyWaterReminder(
                                                            context = context.applicationContext,
                                                            enabled = true,
                                                            hour = offlineSetup.waterHour,
                                                            minute = offlineSetup.waterMinute,
                                                            isSwahili = isSw,
                                                        )
                                                        onOfflineUnlock(uid, resolvedName)
                                                    }
                                                },
                                                onFailure = { err ->
                                                    waError = err.message ?: "Invalid or expired OTP code."
                                                },
                                            )
                                        }
                                    },
                                    enabled = canVerifyOtp,
                                    colors = FarmButtons.primary(),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("auth_whatsapp_verify_button"),
                                ) {
                                    if (waBusy) {
                                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    Text(
                                        text = if (isLoginOtp) {
                                            if (isSw) "Thibitisha & Ingia" else "Verify & Log In"
                                        } else {
                                            if (isSw) "Thibitisha & Anza" else "Verify & Create Account"
                                        },
                                        fontWeight = FontWeight.Bold,
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        challengeId = ""
                                        otpCode = ""
                                        waStatus = null
                                        waError = null
                                    },
                                    enabled = !waBusy,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                ) {
                                    Text(if (isSw) "Badilisha Namba ya Simu" else "Change Phone Number")
                                }
                            }

                            if (hasExistingPin && !waSessionExpired) {
                                TextButton(
                                    onClick = { authMode = AuthMode.PIN_UNLOCK },
                                    modifier = Modifier.align(Alignment.CenterHorizontally).height(48.dp),
                                ) {
                                    Text(if (isSw) "Rudi kwenye PIN" else "Back to PIN Unlock")
                                }
                            }
                        }
                    }
                }

                // Bottom helper links: Watch Intro + Optional Google Cloud Sync
                if (googleError != null) {
                    Text(
                        text = googleError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = SvTheme.colors.alert,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (onWatchIntro != null) {
                        TextButton(
                            onClick = onWatchIntro,
                            modifier = Modifier.height(48.dp).testTag("auth_watch_intro_button"),
                        ) {
                            Icon(Icons.Rounded.PlayCircleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isSw) "Tazama Intro" else "Watch Intro")
                        }
                    }
                    TextButton(
                        onClick = {
                            googleError = null
                            googleLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    googleLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    googleLoading = false
                                    googleError = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    googleLoading = false
                                },
                            )
                        },
                        enabled = !googleLoading,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("google_sign_in_button"),
                    ) {
                        if (googleLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = if (isSw) "Unganisha na Google" else "Link Google Account",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
