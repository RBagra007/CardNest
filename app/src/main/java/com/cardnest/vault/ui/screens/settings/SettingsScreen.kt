package com.cardnest.vault.ui.screens.settings

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cardnest.vault.domain.model.ThemeMode
import com.cardnest.vault.security.AutoLockTimeout
import com.cardnest.vault.ui.theme.EmeraldPrimary
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showWipeConfirm by remember { mutableStateOf(false) }
    var pendingExportUri by remember { mutableStateOf<Uri?>(null) }
    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        scope.launch {
            snackbarHostState.showSnackbar(
                if (granted) "Local reminders enabled" else "Notification permission denied"
            )
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri -> pendingExportUri = uri }

    val restoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> pendingRestoreUri = uri }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings & Security") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Theme Selection
            SettingsCard(title = "Appearance") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            label = { Text(mode.label.substringBefore(' ')) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Security, Auto-Lock & Clipboard Timer
            SettingsCard(title = "Vault Security") {
                Text(
                    text = "Auto-Lock Timer (when moved to background)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AutoLockTimeout.entries.forEach { timeout ->
                        val shortLabel = when (timeout) {
                            AutoLockTimeout.IMMEDIATE -> "Now"
                            AutoLockTimeout.THIRTY_SECONDS -> "30s"
                            AutoLockTimeout.ONE_MINUTE -> "1m"
                            AutoLockTimeout.FIVE_MINUTES -> "5m"
                        }
                        FilterChip(
                            selected = settings.autoLockTimeout == timeout,
                            onClick = { viewModel.setAutoLockTimeout(timeout) },
                            label = { Text(shortLabel) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Clipboard Auto-Clear Timer",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(15, 30, 60).forEach { secs ->
                        FilterChip(
                            selected = settings.clipboardAutoClearSeconds == secs,
                            onClick = { viewModel.setClipboardAutoClearSeconds(secs) },
                            label = { Text("${secs}s") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                SwitchRow(
                    title = "Block screenshots & recording",
                    subtitle = "Applies FLAG_SECURE across the vault (always enforced on card details).",
                    checked = settings.flagSecureEnabled,
                    onCheckedChange = viewModel::setFlagSecureEnabled
                )
            }

            // Password-Protected Encrypted Local Backup & Restore (.cardnest)
            SettingsCard(title = "Encrypted Backup & Restore") {
                Text(
                    text = "Export a password-protected AES-256-GCM `.cardnest` backup file to your device (cards, banks, variants, EMIs, loans & history). Restores cleanly on a new phone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { exportLauncher.launch("CardNest-Backup.cardnest") },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Export")
                    }
                    OutlinedButton(
                        onClick = { restoreLauncher.launch(arrayOf("*/*")) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Restore")
                    }
                }
            }

            // Local Notification Preferences
            SettingsCard(title = "Local Reminders (Offline)") {
                SwitchRow(
                    title = "Bill Due Reminders",
                    subtitle = "Alerts 5 days before, 2 days before, and on due date.",
                    checked = settings.billRemindersEnabled,
                    onCheckedChange = viewModel::setBillRemindersEnabled
                )
                Spacer(modifier = Modifier.height(8.dp))
                SwitchRow(
                    title = "Card Expiry & Reward Expiry Alerts",
                    subtitle = "Notify ${settings.expiryWarningDays} days before card expiry (30–60d window) & 30d/7d before reward expiry.",
                    checked = settings.expiryRemindersEnabled,
                    onCheckedChange = viewModel::setExpiryRemindersEnabled
                )
                if (settings.expiryRemindersEnabled) {
                    Slider(
                        value = settings.expiryWarningDays.toFloat(),
                        onValueChange = { viewModel.setExpiryWarningDays(it.roundToInt()) },
                        valueRange = 30f..60f,
                        steps = 5
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                SwitchRow(
                    title = "Annual Fee Reminders",
                    subtitle = "Includes remaining spend needed for fee waiver (skips LTF cards).",
                    checked = settings.annualFeeRemindersEnabled,
                    onCheckedChange = viewModel::setAnnualFeeRemindersEnabled
                )
                Spacer(modifier = Modifier.height(8.dp))
                SwitchRow(
                    title = "EMI & Loan Reminders",
                    subtitle = "Monthly alerts 3 days before and on card/loan EMI due date.",
                    checked = settings.emiRemindersEnabled,
                    onCheckedChange = viewModel::setEmiRemindersEnabled
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        viewModel.runReminderCheckNow(context)
                        scope.launch {
                            snackbarHostState.showSnackbar("Checking upcoming reminders locally...")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Run Local Reminder Check Now")
                }
            }

            // Built-in Privacy Audit Card
            SettingsCard(title = "Privacy & Encryption Audit") {
                AuditRow("Network permission (INTERNET)", "Not requested & stripped")
                AuditRow("SMS permission (READ_SMS)", "Not requested (paste-only)")
                AuditRow("Database encryption", "Room + SQLCipher AES-256")
                AuditRow("Backup encryption", "PBKDF2 + AES-256-GCM")
                AuditRow("Key management", "Android Keystore + EncryptedPrefs")
                AuditRow("CVV / CVC storage", "Optional • AES-256 • No OCR")
                AuditRow("OCR scanner", "Bundled ML Kit • RAM-only frames")
                AuditRow("Clipboard protection", "Auto-clears in ${settings.clipboardAutoClearSeconds}s")
                AuditRow("Cloud backup", "Disabled (allowBackup = false)")
                AuditRow("Ads & analytics", "None • 100% free")
            }

            // About & Developer Credit
            SettingsCard(title = "About CardNest") {
                Text(
                    text = "CardNest v2.1.0 — Offline Encrypted Vault",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "App developed by Raman Mehta",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        runCatching {
                            val emailIntent = Intent(
                                Intent.ACTION_SENDTO,
                                Uri.parse("mailto:mehta.raman1991@gmail.com")
                            ).apply {
                                putExtra(Intent.EXTRA_SUBJECT, "CardNest v2.1.0 Feedback")
                            }
                            context.startActivity(emailIntent)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("mehta.raman1991@gmail.com")
                }
            }

            // Danger Zone
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Danger Zone",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Permanently deletes the encrypted database, Keystore passphrase, cards, loans, and history.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { showWipeConfirm = true },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Wipe All Vault Data")
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    pendingExportUri?.let { uri ->
        BackupPasswordDialog(
            title = "Encrypt Backup (.cardnest)",
            confirmLabel = "Export",
            onDismiss = { pendingExportUri = null },
            onConfirm = { password ->
                pendingExportUri = null
                viewModel.exportBackup(context, uri, password)
            }
        )
    }

    pendingRestoreUri?.let { uri ->
        BackupPasswordDialog(
            title = "Decrypt & Restore Backup",
            confirmLabel = "Restore",
            onDismiss = { pendingRestoreUri = null },
            onConfirm = { password ->
                pendingRestoreUri = null
                viewModel.restoreBackup(context, uri, password)
            }
        )
    }

    if (showWipeConfirm) {
        AlertDialog(
            onDismissRequest = { showWipeConfirm = false },
            icon = { Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
            title = { Text("Wipe Entire Vault?") },
            text = { Text("This action cannot be undone. Because CardNest is offline-only with zero cloud backup, your data will be permanently destroyed.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showWipeConfirm = false
                        viewModel.wipeAllData()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Wipe Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showWipeConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun BackupPasswordDialog(
    title: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Remember this password — without it the AES-256-GCM backup cannot be unlocked.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Backup Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation()
                )
            }
        },
        confirmButton = {
            Button(
                enabled = password.isNotEmpty(),
                onClick = { onConfirm(password) }
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SettingsCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun AuditRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = EmeraldPrimary,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
