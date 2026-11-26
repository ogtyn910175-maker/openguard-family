package org.openguard.family.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import org.openguard.domain.model.DeviceRole
import org.openguard.family.ui.theme.CrimsonButton
import org.openguard.family.ui.theme.CrimsonCard
import org.openguard.family.ui.theme.CrimsonNeon
import org.openguard.family.ui.theme.CrimsonPrimary
import org.openguard.family.ui.theme.CrimsonText
import org.openguard.family.ui.theme.CrimsonTextSecondary
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val timeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault())

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenGuardRootScreen(
    state: OpenGuardUiState,
    onSelectRole: (DeviceRole) -> Unit,
    onSavePin: (String) -> Boolean,
    onGeneratePairing: () -> Unit,
    onSubmitPairing: (String) -> Boolean,
    onTogglePause: () -> Unit,
    onToggleSafeDns: () -> Unit,
    onToggleNewAppApproval: () -> Unit,
    onToggleBedtime: () -> Unit,
    onApproveApp: (String) -> Unit,
    onTriggerSos: () -> Unit,
    onRequestExtraTime: () -> Unit,
    onRefreshUsage: () -> Unit,
    onOpenUsageSettings: () -> Unit,
    onEvaluateSample: (String) -> String,
    onWipeAll: () -> Unit
) {
    var showPrivacyDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (state.role) {
                            DeviceRole.PARENT -> "OpenGuard · Parent"
                            DeviceRole.CHILD -> "OpenGuard · Child"
                            DeviceRole.UNSET -> "OpenGuard Family"
                        },
                        fontWeight = FontWeight.Bold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CrimsonCard,
                    titleContentColor = CrimsonText
                ),
                actions = {
                    IconButton(onClick = { showPrivacyDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Visibility,
                            contentDescription = "Privacy & Audit Info",
                            tint = CrimsonNeon
                        )
                    }
                    if (state.role != DeviceRole.UNSET) {
                        TextButton(onClick = { onSelectRole(DeviceRole.UNSET) }) {
                            Text("Switch", color = CrimsonTextSecondary)
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            if (!state.statusBanner.isNullOrBlank()) {
                ThemedCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = state.statusBanner,
                        color = CrimsonNeon,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            when (state.role) {
                DeviceRole.UNSET -> OnboardingRoleScreen(onSelectRole = onSelectRole)
                DeviceRole.PARENT -> ParentDashboardScreen(
                    state = state,
                    onSavePin = onSavePin,
                    onGeneratePairing = onGeneratePairing,
                    onTogglePause = onTogglePause,
                    onToggleSafeDns = onToggleSafeDns,
                    onToggleNewAppApproval = onToggleNewAppApproval,
                    onToggleBedtime = onToggleBedtime,
                    onApproveApp = onApproveApp,
                    onWipeAll = onWipeAll
                )
                DeviceRole.CHILD -> ChildCompanionScreen(
                    state = state,
                    onSubmitPairing = onSubmitPairing,
                    onTriggerSos = onTriggerSos,
                    onRequestExtraTime = onRequestExtraTime,
                    onRefreshUsage = onRefreshUsage,
                    onOpenUsageSettings = onOpenUsageSettings,
                    onEvaluateSample = onEvaluateSample
                )
            }
        }
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = CrimsonCard,
            title = { Text("Open-Source Privacy Guarantee", color = CrimsonText) },
            text = {
                Text(
                    "• Zero Stealth: Always visible launcher icon & persistent notification.\n" +
                        "• PBKDF2-HMAC-SHA256 PINs stored in Android Keystore.\n" +
                        "• No hidden camera, mic, SMS, or chat scraping.\n" +
                        "• DNS filtering runs on-device without reading HTTPS payloads.",
                    color = CrimsonTextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) {
                    Text("Got it", color = CrimsonNeon)
                }
            }
        )
    }
}

@Composable
private fun OnboardingRoleScreen(onSelectRole: (DeviceRole) -> Unit) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            ThemedCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = CrimsonNeon)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Transparent Open-Source Parental Control",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = CrimsonText
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Choose this device's role. Child devices always display a visible status " +
                        "notification and a full Transparency Audit Log.",
                    color = CrimsonTextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        item {
            ThemedCard {
                Text("Parent Device", fontWeight = FontWeight.Bold, color = CrimsonText)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Manage screen time, bedtime schedules, new-app approvals, Safe DNS, and SOS alerts.",
                    color = CrimsonTextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(12.dp))
                PrimaryButton("Set Up as Parent") { onSelectRole(DeviceRole.PARENT) }
            }
        }

        item {
            ThemedCard {
                Text("Child Companion Device", fontWeight = FontWeight.Bold, color = CrimsonText)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Enforces agreed rules openly, provides an Emergency SOS button, and shows a live audit log.",
                    color = CrimsonTextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(12.dp))
                OutlinedNeonButton("Set Up as Child Companion") { onSelectRole(DeviceRole.CHILD) }
            }
        }
    }
}

@Composable
private fun ParentDashboardScreen(
    state: OpenGuardUiState,
    onSavePin: (String) -> Boolean,
    onGeneratePairing: () -> Unit,
    onTogglePause: () -> Unit,
    onToggleSafeDns: () -> Unit,
    onToggleNewAppApproval: () -> Unit,
    onToggleBedtime: () -> Unit,
    onApproveApp: (String) -> Unit,
    onWipeAll: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            ThemedCard {
                Text("Parent PIN Security (PBKDF2)", fontWeight = FontWeight.Bold, color = CrimsonText)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (state.hasParentPin) "Parent PIN is set and encrypted in Android Keystore."
                    else "Set a 4-12 digit Parent PIN to protect rule changes.",
                    color = CrimsonTextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { if (it.length <= 12) pinInput = it },
                    label = { Text("Enter 4-12 digit PIN") },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                PrimaryButton("Save Encrypted PIN") {
                    if (onSavePin(pinInput)) pinInput = ""
                }
            }
        }

        item {
            ThemedCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.QrCode2, contentDescription = null, tint = CrimsonNeon)
                    Spacer(Modifier.width(8.dp))
                    Text("Pair Child Device", fontWeight = FontWeight.Bold, color = CrimsonText)
                }
                Spacer(Modifier.height(6.dp))
                val token = state.activePairingToken
                Text(
                    if (token != null) "One-Time Code: ${token.code} (Family: ${token.familyId})"
                    else "Generate a 5-minute 6-digit pairing code to link a child device in person.",
                    color = CrimsonTextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(8.dp))
                OutlinedNeonButton("Generate 6-Digit Pairing Code", onClick = onGeneratePairing)
            }
        }

        item {
            ThemedCard {
                Text(
                    "${state.childState.displayName} · Battery ${state.childState.batteryPercent}%",
                    fontWeight = FontWeight.Bold,
                    color = CrimsonText
                )
                Spacer(Modifier.height(8.dp))
                ToggleRow(
                    icon = if (state.policy.isDevicePaused) Icons.Default.Lock else Icons.Default.LockOpen,
                    title = "Instant Pause All Non-Essential Apps",
                    checked = state.policy.isDevicePaused,
                    onCheckedChange = { onTogglePause() }
                )
                ToggleRow(
                    icon = Icons.Default.Security,
                    title = "On-Device Safe DNS Filter",
                    checked = state.childState.safeDnsEnabled,
                    onCheckedChange = { onToggleSafeDns() }
                )
                ToggleRow(
                    icon = Icons.Default.Shield,
                    title = "New-App Approval Lock",
                    checked = state.policy.requireNewAppApproval,
                    onCheckedChange = { onToggleNewAppApproval() }
                )
                val bedtimeEnabled = state.policy.schedules.firstOrNull { it.id == "bedtime" }?.enabled == true
                ToggleRow(
                    icon = Icons.Default.Schedule,
                    title = "Bedtime Downtime (22:00 - 07:00)",
                    checked = bedtimeEnabled,
                    onCheckedChange = { onToggleBedtime() }
                )
            }
        }

        if (state.pendingApprovals.isNotEmpty()) {
            item {
                ThemedCard {
                    Text("Pending App Approvals", fontWeight = FontWeight.Bold, color = CrimsonText)
                    Spacer(Modifier.height(8.dp))
                    state.pendingApprovals.forEach { app ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.appLabel, color = CrimsonText, fontWeight = FontWeight.Medium)
                                Text(app.packageName, color = CrimsonTextSecondary, style = MaterialTheme.typography.bodySmall)
                            }
                            TextButton(onClick = { onApproveApp(app.packageName) }) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = CrimsonNeon)
                                Spacer(Modifier.width(4.dp))
                                Text("Approve", color = CrimsonNeon)
                            }
                        }
                    }
                }
            }
        }

        if (state.alerts.isNotEmpty()) {
            item {
                ThemedCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Notifications, contentDescription = null, tint = CrimsonNeon)
                        Spacer(Modifier.width(8.dp))
                        Text("Safety & Time Alerts (${state.alerts.size})", fontWeight = FontWeight.Bold, color = CrimsonText)
                    }
                    Spacer(Modifier.height(6.dp))
                    state.alerts.take(5).forEach { alert ->
                        Text(
                            "• ${alert.title}: ${alert.detail}",
                            color = CrimsonTextSecondary,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }

        item {
            OutlinedNeonButton(
                text = "Delete All Family Data (Reset)",
                icon = Icons.Default.DeleteForever,
                onClick = onWipeAll
            )
        }
    }
}

@Composable
private fun ChildCompanionScreen(
    state: OpenGuardUiState,
    onSubmitPairing: (String) -> Boolean,
    onTriggerSos: () -> Unit,
    onRequestExtraTime: () -> Unit,
    onRefreshUsage: () -> Unit,
    onOpenUsageSettings: () -> Unit,
    onEvaluateSample: (String) -> String
) {
    var pairingInput by remember { mutableStateOf("") }
    var rulePreview by remember { mutableStateOf<String?>(null) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            ThemedCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = CrimsonNeon)
                    Spacer(Modifier.width(8.dp))
                    Text("Supervision Active (Visible Mode)", fontWeight = FontWeight.Bold, color = CrimsonText)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Paused: ${state.policy.isDevicePaused} · Safe DNS: ${state.childState.safeDnsEnabled} · " +
                        "Screen Time: ${state.childState.screenTimeMinutesToday} min",
                    color = CrimsonTextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = onTriggerSos,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonPrimary, contentColor = CrimsonText),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("EMERGENCY SOS ALERT", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(8.dp))
                OutlinedNeonButton("Request +15 Min Extra Time", icon = Icons.Default.Timer, onClick = onRequestExtraTime)
            }
        }

        item {
            ThemedCard {
                Text("Pair With Parent Code", fontWeight = FontWeight.Bold, color = CrimsonText)
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = pairingInput,
                    onValueChange = { if (it.length <= 6) pairingInput = it },
                    label = { Text("6-digit code from Parent") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                PrimaryButton("Verify & Pair") {
                    if (onSubmitPairing(pairingInput)) pairingInput = ""
                }
            }
        }

        item {
            ThemedCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("On-Device Usage Summary", fontWeight = FontWeight.Bold, color = CrimsonText)
                    IconButton(onClick = onRefreshUsage) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh Usage", tint = CrimsonNeon)
                    }
                }
                if (!state.hasUsageStatsAccess) {
                    Text(
                        "Usage Access permission is off. Grant it explicitly in Android Settings to read screen time.",
                        color = CrimsonTextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedNeonButton("Grant Usage Access", onClick = onOpenUsageSettings)
                } else if (state.localAppUsage.isEmpty()) {
                    Text("No foreground app usage recorded yet today.", color = CrimsonTextSecondary, style = MaterialTheme.typography.bodySmall)
                } else {
                    state.localAppUsage.forEach { app ->
                        Text(
                            "• ${app.appLabel}: ${app.usedMinutesToday} min",
                            color = CrimsonTextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedNeonButton("Test Rule Check on Sample Game") {
                    rulePreview = onEvaluateSample("com.example.samplegame")
                }
                if (rulePreview != null) {
                    Spacer(Modifier.height(6.dp))
                    Text("Rule Engine Result: $rulePreview", color = CrimsonNeon, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            Text("Transparency Audit Log", fontWeight = FontWeight.Bold, color = CrimsonText)
        }
        items(state.transparencyLogs, key = { it.id }) { log ->
            ThemedCard {
                Text(
                    "[${log.category}] ${timeFormatter.format(Instant.ofEpochMilli(log.timestampEpochMs))}",
                    color = CrimsonNeon,
                    style = MaterialTheme.typography.labelSmall
                )
                Spacer(Modifier.height(2.dp))
                Text(log.summary, color = CrimsonTextSecondary, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ThemedCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CrimsonCard),
        border = BorderStroke(1.dp, CrimsonNeon)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            content()
        }
    }
}

@Composable
private fun PrimaryButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = CrimsonButton, contentColor = CrimsonText),
        border = BorderStroke(1.dp, CrimsonNeon),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun OutlinedNeonButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(1.dp, CrimsonNeon),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = CrimsonNeon)
            Spacer(Modifier.width(6.dp))
        }
        Text(text, color = CrimsonText)
    }
}

@Composable
private fun ToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = CrimsonNeon)
        Spacer(Modifier.width(10.dp))
        Text(title, color = CrimsonText, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
