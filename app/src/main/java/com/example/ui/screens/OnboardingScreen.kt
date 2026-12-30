package com.example.ui.screens

import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.example.R
import com.example.auth.OfflineSetupData
import com.example.data.KplcRegions
import com.example.ui.strings.AppLanguage
import com.example.ui.theme.FarmButtons
import com.example.ui.theme.SvTheme
import com.example.ui.theme.SvVoltOrange

@Composable
fun OnboardingScreen(
    currentLanguage: AppLanguage,
    initialSetup: OfflineSetupData,
    onSetLanguage: (AppLanguage) -> Unit,
    onCompleteSetup: (
        displayName: String,
        farmName: String,
        town: String,
        kplcRegion: String,
        phone: String,
        invoiceNumber: String,
        pin: String,
        waterHour: Int,
        waterMinute: Int,
    ) -> Unit,
) {
    val context = LocalContext.current
    val isSw = currentLanguage == AppLanguage.SW

    var step by remember { mutableIntStateOf(0) } // 0 = Language, 1 = Farm & KPLC, 2 = Phone, PIN & Water Alarm
    var displayName by remember { mutableStateOf(initialSetup.displayName) }
    var farmName by remember { mutableStateOf(initialSetup.farmName) }
    var town by remember { mutableStateOf(initialSetup.town) }
    var selectedRegion by remember { mutableStateOf(initialSetup.kplcRegion.ifBlank { "Nairobi" }) }
    var phone by remember { mutableStateOf(initialSetup.phone) }
    var invoice by remember { mutableStateOf(initialSetup.invoiceNumber) }
    var pin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var waterHour by remember { mutableIntStateOf(initialSetup.waterHour) }
    var waterMinute by remember { mutableIntStateOf(initialSetup.waterMinute) }

    val formattedTime = "%02d:%02d".format(waterHour, waterMinute)

    // Clear readiness validation so buttons look obviously disabled until ready
    val step1Ready = displayName.trim().length >= 2 && town.trim().length >= 2
    val cleanPhoneDigits = phone.filter { it.isDigit() }
    val pinValid = (pin.length in 4..6 && pin.all { it.isDigit() } && pin == confirmPin) ||
        (initialSetup.hasPin && pin.isEmpty() && confirmPin.isEmpty())
    val step2Ready = cleanPhoneDigits.length >= 9 && pinValid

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
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // VoltGo Systems brand header + step indicator
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_sv_brand_logo),
                        contentDescription = "VoltGo Systems logo",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape),
                    )
                    Column {
                        Text(
                            text = "Linda Mayai Incubator App",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Developed by Eng John Kuira • VoltGo Team",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(
                    text = when (step) {
                        0 -> if (isSw) "Hatua 1 kati ya 3" else "Step 1 of 3"
                        1 -> if (isSw) "Hatua 2 kati ya 3" else "Step 2 of 3"
                        else -> if (isSw) "Hatua 3 kati ya 3" else "Step 3 of 3"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = SvTheme.colors.accentText,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(3) { idx ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(99.dp))
                                .background(if (idx <= step) SvVoltOrange else MaterialTheme.colorScheme.outlineVariant),
                        )
                    }
                }
            }

            when (step) {
                // --- STEP 1: Pick Language ---
                0 -> {
                    Text(
                        text = "Karibu / Welcome!",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Chagua lugha unayoelewa vizuri.\nPick the language you read best.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    LanguageChoiceCard(
                        title = "Kiswahili",
                        subtitle = "Rahisi kwa wakulima wa Kenya",
                        selected = currentLanguage == AppLanguage.SW,
                        testTag = "onboarding_lang_sw",
                        onClick = { onSetLanguage(AppLanguage.SW) },
                    )
                    LanguageChoiceCard(
                        title = "English",
                        subtitle = "Simple, clear English",
                        selected = currentLanguage == AppLanguage.EN,
                        testTag = "onboarding_lang_en",
                        onClick = { onSetLanguage(AppLanguage.EN) },
                    )

                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { step = 1 },
                        colors = FarmButtons.primary(),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("onboarding_next_step_1"),
                    ) {
                        Text(
                            text = if (isSw) "Endelea" else "Next",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }

                // --- STEP 2: Name, Farm & KPLC Region ---
                1 -> {
                    Text(
                        text = if (isSw) "Shamba lako & Eneo" else "Your Farm & Area",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = if (isSw) {
                            "Hii inatusaidia kulinganisha eneo lako na ratiba ya KPLC."
                        } else {
                            "This helps match your town with daily KPLC power schedules."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(22.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it },
                                label = { Text(if (isSw) "Jina lako (lazima)" else "Your Name (required)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_name_input"),
                            )
                            OutlinedTextField(
                                value = farmName,
                                onValueChange = { farmName = it },
                                label = { Text(if (isSw) "Jina la shamba (hiari)" else "Farm Name (optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = town,
                                onValueChange = { input ->
                                    town = input
                                    KplcRegions.matchFromLocation(input)?.let { selectedRegion = it.name }
                                },
                                label = { Text(if (isSw) "Mji / Kaunti (mfano: Nakuru)" else "Town / County (e.g. Nakuru)") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_town_input"),
                            )

                            Text(
                                text = if (isSw) "Mkoa wako wa KPLC" else "Your KPLC Region",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                KplcRegions.all.forEach { region ->
                                    FilterChip(
                                        selected = selectedRegion == region.name,
                                        onClick = { selectedRegion = region.name },
                                        label = { Text(region.name) },
                                        colors = FarmButtons.filterChipColors(),
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = { step = 0 },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(0.4f)
                                .height(54.dp),
                        ) {
                            Text(if (isSw) "Rudi" else "Back")
                        }
                        Button(
                            onClick = { step = 2 },
                            enabled = step1Ready,
                            colors = FarmButtons.primary(),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(0.6f)
                                .height(54.dp)
                                .testTag("onboarding_next_step_2"),
                        ) {
                            Text(if (isSw) "Endelea" else "Next", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    if (!step1Ready) {
                        Text(
                            text = if (isSw) "Andika jina lako na mji ili kuendelea." else "Enter your name and town to enable Next.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // --- STEP 3: Phone, Safety PIN & Daily Water Time ---
                else -> {
                    Text(
                        text = if (isSw) "Simu, PIN & Saa ya Maji" else "Phone, Safety PIN & Water Alarm",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = if (isSw) {
                            "PIN hii itakusaidia kufungua app bila mtandao na kulinda makundi yasifutwe kwa bahati mbaya."
                        } else {
                            "Use your phone + PIN to open saved batches offline and stop accidental batch deletion."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        shape = RoundedCornerShape(22.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text(if (isSw) "Namba ya Simu / WhatsApp" else "Phone / WhatsApp Number") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_phone_input"),
                            )
                            OutlinedTextField(
                                value = invoice,
                                onValueChange = { invoice = it.uppercase() },
                                label = {
                                    Text(
                                        if (isSw) "Namba ya Invoice (kama ulinunua kwetu)"
                                        else "Invoice Number (if bought from us)"
                                    )
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = pin,
                                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
                                    label = { Text(if (isSw) "PIN (tarakimu 4–6)" else "PIN (4–6 digits)") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("onboarding_pin_input"),
                                )
                                OutlinedTextField(
                                    value = confirmPin,
                                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) confirmPin = it },
                                    label = { Text(if (isSw) "Rudia PIN" else "Confirm PIN") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("onboarding_confirm_pin_input"),
                                )
                            }
                            if (pin.isNotEmpty() && confirmPin.isNotEmpty() && pin != confirmPin) {
                                Text(
                                    text = if (isSw) "PIN hazifanani." else "PIN numbers do not match.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    TimePickerDialog(
                                        context,
                                        { _, h, m ->
                                            waterHour = h
                                            waterMinute = m
                                        },
                                        waterHour,
                                        waterMinute,
                                        true,
                                    ).show()
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                            ) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (isSw) "Kikumbusho cha Maji Kila Siku: $formattedTime"
                                    else "Daily Water Reminder Time: $formattedTime"
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = { step = 1 },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(0.38f)
                                .height(54.dp),
                        ) {
                            Text(if (isSw) "Rudi" else "Back")
                        }
                        Button(
                            onClick = {
                                onCompleteSetup(
                                    displayName.trim(),
                                    farmName.trim(),
                                    town.trim(),
                                    selectedRegion,
                                    phone.trim(),
                                    invoice.trim(),
                                    pin.trim(),
                                    waterHour,
                                    waterMinute,
                                )
                            },
                            enabled = step2Ready,
                            colors = FarmButtons.primary(),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(0.62f)
                                .height(54.dp)
                                .testTag("onboarding_finish_button"),
                        ) {
                            Text(
                                text = if (isSw) "Maliza & Anza" else "Finish Setup",
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                    if (!step2Ready) {
                        Text(
                            text = if (isSw) {
                                "Weka namba ya simu (angalau tarakimu 9) na PIN inayofanana (4–6)."
                            } else {
                                "Enter a valid phone number and matching 4–6 digit PIN to enable Finish."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageChoiceCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) SvVoltOrange else MaterialTheme.colorScheme.outline,
        ),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) {
                        MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            if (selected) {
                Surface(color = SvTheme.colors.positiveContainer, shape = CircleShape) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Selected",
                        tint = SvTheme.colors.positive,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(22.dp),
                    )
                }
            }
        }
    }
}
