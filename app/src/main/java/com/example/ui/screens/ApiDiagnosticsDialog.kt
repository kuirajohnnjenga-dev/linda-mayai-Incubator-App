package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.WiringCheckResult
import com.example.data.remote.ApiDebugLog
import com.example.data.remote.DjangoApiClient
import com.example.data.remote.ExternalApiConfig
import com.example.ui.theme.FarmButtons
import com.example.ui.theme.SvTheme

@Composable
fun ApiDiagnosticsDialog(
    currentBaseUrl: String,
    wiringChecks: List<WiringCheckResult>,
    isRunningWiringTest: Boolean,
    onSaveTempBaseUrl: (String) -> Unit,
    onResetBaseUrl: () -> Unit,
    onRunWiringTest: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val client = remember(context) { DjangoApiClient(context) }
    val buildDefault = remember(client) { client.getBuildDefaultBaseUrl() }
    val hasTempOverride = remember(currentBaseUrl, buildDefault) {
        currentBaseUrl.trimEnd('/') != buildDefault.trimEnd('/')
    }

    val allLogs by ApiDebugLog.entries.collectAsStateWithLifecycle()
    var urlInput by remember(currentBaseUrl) { mutableStateOf(currentBaseUrl) }
    var failedOnly by remember { mutableStateOf(true) }
    var showContractPaths by remember { mutableStateOf(false) }

    val displayedLogs = remember(allLogs, failedOnly) {
        if (failedOnly) allLogs.filter { it.isError } else allLogs
    }
    val failCount = remember(allLogs) { allLogs.count { it.isError } }
    val c = SvTheme.colors

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    Icons.Rounded.BugReport,
                    contentDescription = null,
                    tint = if (failCount > 0) c.alert else c.accentText,
                )
                Text("API Diagnostics & Temp URL", style = MaterialTheme.typography.titleMedium)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 520.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // 1. Temporary Base URL Override Section
                Surface(
                    color = if (hasTempOverride) c.alertContainer else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Temporary Server Base URL",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Surface(
                                color = if (hasTempOverride) c.alert else c.positive,
                                shape = RoundedCornerShape(99.dp),
                            ) {
                                Text(
                                    text = if (hasTempOverride) "TEMP OVERRIDE" else "BUILD DEFAULT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = { urlInput = it },
                            label = { Text("https://...trycloudflare.com/") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("diag_temp_base_url_input"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = { onSaveTempBaseUrl(urlInput.trim()) },
                                enabled = urlInput.trim().startsWith("http://") || urlInput.trim().startsWith("https://"),
                                colors = FarmButtons.primary(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("diag_save_temp_url_button"),
                            ) {
                                Text("Save Temp URL", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    urlInput = buildDefault
                                    onResetBaseUrl()
                                },
                                enabled = hasTempOverride,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("diag_reset_url_button"),
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = "Reset URL", modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Reset", maxLines = 1)
                            }
                        }
                        Text(
                            text = "Build default: $buildDefault",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // 2. Endpoint Health Probe
                OutlinedButton(
                    onClick = { onRunWiringTest(urlInput.trim()) },
                    enabled = (urlInput.trim().startsWith("http://") || urlInput.trim().startsWith("https://")) && !isRunningWiringTest,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("diag_test_endpoints_button"),
                ) {
                    if (isRunningWiringTest) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(if (isRunningWiringTest) "Probing Django..." else "Test Live Endpoints Now")
                }

                if (wiringChecks.isNotEmpty()) {
                    DjangoWiringResultsCard(checks = wiringChecks)
                }

                // 3. Failing / Recent API Request Log
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = failedOnly,
                            onClick = { failedOnly = true },
                            label = { Text("Failed ($failCount)") },
                            modifier = Modifier.testTag("diag_filter_failed"),
                        )
                        FilterChip(
                            selected = !failedOnly,
                            onClick = { failedOnly = false },
                            label = { Text("All (${allLogs.size})") },
                            modifier = Modifier.testTag("diag_filter_all"),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("API Logs", ApiDebugLog.exportText(failedOnly)))
                            Toast.makeText(context, "Copied API logs", Toast.LENGTH_SHORT).show()
                        },
                        enabled = displayedLogs.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("diag_copy_logs_button"),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy Log", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { ApiDebugLog.clear() },
                        enabled = allLogs.isNotEmpty(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp).testTag("diag_clear_logs_button"),
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Clear logs", modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear", maxLines = 1)
                    }
                }

                if (displayedLogs.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (failedOnly) {
                                "No failing API calls recorded yet. Tap \"Test Live Endpoints Now\" or use the app to inspect calls."
                            } else {
                                "No API calls recorded yet."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        displayedLogs.forEach { entry ->
                            val badgeColor = if (entry.isError) c.alert else c.positive
                            Surface(
                                color = if (entry.isError) c.alertContainer else c.positiveContainer,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Surface(color = badgeColor, shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                text = entry.statusBadge(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                        Text(
                                            text = "${entry.method} ${entry.endpoint}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    Text(
                                        text = "${entry.formattedTime()} • ${entry.latencyMs}ms",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = entry.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (entry.isError) c.alert else c.positive,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Collapsible Contract Endpoints Reference
                TextButton(
                    onClick = { showContractPaths = !showContractPaths },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (showContractPaths) "Hide Contract Endpoints" else "Show Contract Endpoints (${ExternalApiConfig.OPENAPI_SPEC_PATH})")
                }
                if (showContractPaths) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("• ${ExternalApiConfig.ENDPOINT_WHATSAPP_OTP_REQUEST}", style = MaterialTheme.typography.labelSmall)
                        Text("• ${ExternalApiConfig.ENDPOINT_WHATSAPP_OTP_VERIFY}", style = MaterialTheme.typography.labelSmall)
                        Text("• ${ExternalApiConfig.ENDPOINT_TOKEN_REFRESH}", style = MaterialTheme.typography.labelSmall)
                        Text("• ${ExternalApiConfig.ENDPOINT_PRODUCTS}", style = MaterialTheme.typography.labelSmall)
                        Text("• ${ExternalApiConfig.ENDPOINT_ORDERS}", style = MaterialTheme.typography.labelSmall)
                        Text("• ${ExternalApiConfig.ENDPOINT_RECEIPT}", style = MaterialTheme.typography.labelSmall)
                        Text("• ${ExternalApiConfig.ENDPOINT_MARKET_LISTINGS}", style = MaterialTheme.typography.labelSmall)
                        Text("• ${ExternalApiConfig.ENDPOINT_KPLC_REGIONS}", style = MaterialTheme.typography.labelSmall)
                        Text("• ${ExternalApiConfig.ENDPOINT_KPLC_INTERRUPTIONS}", style = MaterialTheme.typography.labelSmall)
                        Text("• ${ExternalApiConfig.ENDPOINT_NEWS}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("diag_close_button")) {
                Text("Close")
            }
        },
    )
}
