package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.config.AppConfig
import com.example.model.OwnerMaintenanceRecord
import com.example.model.OwnerPayoutRequest
import com.example.model.PublicPost
import com.example.security.KeystoreCryptoManager
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueBorder
import com.example.ui.theme.BrandBlueContainer
import com.example.ui.theme.CharcoalPrimary
import com.example.ui.theme.CharcoalSecondary
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.ErrorCrimsonContainer
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SoftCardSurface
import com.example.ui.theme.SubtleSurfaceAlt
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import com.example.viewmodel.OwnerUiState
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Hidden App Owner Maintenance Login Dialog (Pure White Light Mode).
 * Triggered only via 3-second long-press on the SS Update header logo.
 */
@Composable
fun OwnerLoginDialog(
    authError: String?,
    onDismiss: () -> Unit,
    onSubmit: (phone: String, password: String) -> Unit,
) {
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 440.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(PureWhite)
                .border(1.dp, HairlineBorder, RoundedCornerShape(24.dp))
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(BrandBlueContainer),
                ) {
                    Icon(
                        imageVector = Icons.Filled.AdminPanelSettings,
                        contentDescription = "Owner Maintenance Login",
                        tint = BrandBlue,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Owner Maintenance Login",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = CharcoalPrimary,
                    )
                    Text(
                        text = "Restricted to App Owner credentials only",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted,
                    )
                }
            }

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("App Owner Mobile Number") },
                placeholder = { Text("+91 XXXXXXXXXX") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                colors = lightFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("owner_login_phone_input"),
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Owner Passcode") },
                singleLine = true,
                visualTransformation = if (passwordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    IconButton(
                        onClick = { passwordVisible = !passwordVisible },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (passwordVisible) "Hide password" else "Show password",
                            tint = SlateMuted,
                        )
                    }
                },
                colors = lightFieldColors(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("owner_login_password_input"),
            )

            if (!authError.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(ErrorCrimsonContainer)
                        .padding(10.dp),
                ) {
                    Text(
                        text = authError,
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorCrimson,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("owner_login_cancel_button"),
                ) {
                    Text("Cancel", color = CharcoalSecondary)
                }
                Button(
                    onClick = { onSubmit(phone, password) },
                    enabled = phone.isNotBlank() && password.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandBlue,
                        contentColor = PureWhite,
                    ),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                        .testTag("owner_login_submit_button"),
                ) {
                    Text("Unlock Panel", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * Hidden App Owner Maintenance & Owner-Share UPI Withdrawal Panel.
 * Strictly limited to:
 *  1) App Maintenance (version.json remote config + Maintenance Mode toggle)
 *  2) Public Post Moderation (delete abusive public posts only — ZERO private user account access)
 *  3) Owner Revenue Wallet (₹1,000 platform fees) + One-Time Locked Owner UPI ID + Withdraw Owner Share
 */
@Composable
fun OwnerMaintenanceScreen(
    ownerState: OwnerUiState,
    maintenance: OwnerMaintenanceRecord,
    publicPosts: List<PublicPost>,
    ownerPayouts: List<OwnerPayoutRequest>,
    anonymizedFeeLogCount: Int,
    onClose: () -> Unit,
    onLogoutOwner: () -> Unit,
    onToggleMaintenance: (enabled: Boolean, notice: String) -> Unit,
    onSaveVersionManifest: (code: Int, name: String, apkUrl: String, notes: String) -> Unit,
    onExportVersionJson: () -> String,
    onDeletePublicPost: (postId: String) -> Unit,
    onSaveOwnerUpi: (upiId: String, reauthPhone: String?, reauthPassword: String?) -> Unit,
    onWithdrawOwnerShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var pendingDeletePost by remember { mutableStateOf<PublicPost?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite)
            .statusBarsPadding(),
    ) {
        // Pure White Top Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("owner_panel_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Return to app",
                    tint = CharcoalPrimary,
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Owner Maintenance Panel",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = CharcoalPrimary,
                )
                Text(
                    text = "App Maintenance & Owner Share • Zero User Vault Access",
                    style = MaterialTheme.typography.labelSmall,
                    color = SlateMuted,
                )
            }

            TextButton(
                onClick = onLogoutOwner,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("owner_panel_lock_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = ErrorCrimson,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Lock", color = ErrorCrimson, fontWeight = FontWeight.SemiBold)
            }
        }

        // Strict Privacy Boundary Banner
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(BrandBlueContainer)
                .border(1.dp, BrandBlueBorder, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Shield,
                contentDescription = null,
                tint = BrandBlue,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Zero-Knowledge Boundary: User accounts & E2EE UPI vaults are hardware-locked and hidden from this panel.",
                style = MaterialTheme.typography.labelSmall,
                color = CharcoalSecondary,
            )
        }

        if (!ownerState.panelNotice.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SuccessGreenContainer)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    text = ownerState.panelNotice,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = SuccessGreen,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 3 Segmented Owner Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(SoftCardSurface)
                .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            OwnerTabPill(
                label = "Maintenance",
                selected = selectedTabIndex == 0,
                onClick = { selectedTabIndex = 0 },
                testTag = "owner_tab_maintenance",
                modifier = Modifier.weight(1f),
            )
            OwnerTabPill(
                label = "Moderation (${publicPosts.size})",
                selected = selectedTabIndex == 1,
                onClick = { selectedTabIndex = 1 },
                testTag = "owner_tab_moderation",
                modifier = Modifier.weight(1f),
            )
            OwnerTabPill(
                label = "Owner Wallet",
                selected = selectedTabIndex == 2,
                onClick = { selectedTabIndex = 2 },
                testTag = "owner_tab_wallet",
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = HairlineBorder)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(PureWhite),
            contentAlignment = Alignment.TopCenter,
        ) {
            when (selectedTabIndex) {
                0 -> OwnerMaintenanceControlsTab(
                    maintenance = maintenance,
                    onToggleMaintenance = onToggleMaintenance,
                    onSaveVersionManifest = onSaveVersionManifest,
                    onExportVersionJson = onExportVersionJson,
                )

                1 -> OwnerModerationTab(
                    posts = publicPosts,
                    onRequestDelete = { pendingDeletePost = it },
                )

                else -> OwnerRevenueWalletTab(
                    maintenance = maintenance,
                    ownerPayouts = ownerPayouts,
                    anonymizedFeeLogCount = anonymizedFeeLogCount,
                    onSaveOwnerUpi = onSaveOwnerUpi,
                    onWithdrawOwnerShare = onWithdrawOwnerShare,
                )
            }
        }
    }

    val toDelete = pendingDeletePost
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDeletePost = null },
            containerColor = PureWhite,
            titleContentColor = CharcoalPrimary,
            textContentColor = CharcoalSecondary,
            title = { Text("Delete Public Post?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Remove \"${toDelete.title}\" from the public feed? This affects only the public post.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePublicPost(toDelete.id)
                        pendingDeletePost = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ErrorCrimson,
                        contentColor = PureWhite,
                    ),
                ) {
                    Text("Delete Post")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeletePost = null }) {
                    Text("Cancel", color = CharcoalSecondary)
                }
            },
        )
    }
}

@Composable
private fun OwnerTabPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) BrandBlue else SoftCardSurface)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) PureWhite else CharcoalSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun OwnerMaintenanceControlsTab(
    maintenance: OwnerMaintenanceRecord,
    onToggleMaintenance: (Boolean, String) -> Unit,
    onSaveVersionManifest: (Int, String, String, String) -> Unit,
    onExportVersionJson: () -> String,
) {
    val clipboard = LocalClipboardManager.current
    var maintenanceEnabled by remember(maintenance.maintenanceMode) {
        mutableStateOf(maintenance.maintenanceMode)
    }
    var maintenanceMessage by remember(maintenance.maintenanceMessage) {
        mutableStateOf(maintenance.maintenanceMessage)
    }

    var versionCodeText by remember(maintenance.customVersionCode) {
        mutableStateOf(maintenance.customVersionCode.toString())
    }
    var versionNameText by remember(maintenance.customVersionName) {
        mutableStateOf(maintenance.customVersionName)
    }
    var apkUrlText by remember(maintenance.customApkDownloadUrl) {
        mutableStateOf(
            maintenance.customApkDownloadUrl.ifBlank { AppConfig.DEFAULT_APK_DOWNLOAD_URL },
        )
    }
    var releaseNotesText by remember(maintenance.customReleaseNotes) {
        mutableStateOf(maintenance.customReleaseNotes)
    }
    var copiedFeedback by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Maintenance Mode Switch Card
        item(key = "maint_mode_card") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(SoftCardSurface)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Build,
                            contentDescription = null,
                            tint = if (maintenanceEnabled) WarningAmber else BrandBlue,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Maintenance Mode",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = CharcoalPrimary,
                            )
                            Text(
                                text = if (maintenanceEnabled) "Public users see maintenance screen" else "App is live for public users",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted,
                            )
                        }
                    }

                    Switch(
                        checked = maintenanceEnabled,
                        onCheckedChange = { checked ->
                            maintenanceEnabled = checked
                            onToggleMaintenance(checked, maintenanceMessage)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = PureWhite,
                            checkedTrackColor = WarningAmber,
                        ),
                        modifier = Modifier.testTag("owner_maintenance_switch"),
                    )
                }

                OutlinedTextField(
                    value = maintenanceMessage,
                    onValueChange = { maintenanceMessage = it },
                    label = { Text("Public Maintenance Notice") },
                    minLines = 2,
                    colors = lightFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Button(
                    onClick = { onToggleMaintenance(maintenanceEnabled, maintenanceMessage) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandBlue,
                        contentColor = PureWhite,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("owner_save_maintenance_button"),
                ) {
                    Text("Save Maintenance Notice", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Remote version.json Editor Card
        item(key = "version_manifest_card") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(PureWhite)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Mandatory Auto-Update Config (version.json)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = CharcoalPrimary,
                )
                Text(
                    text = "Set latestVersionCode > 2 to trigger the non-dismissible Update Required dialog, or copy the JSON below to your remote UPDATE_CONFIG_URL host.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = versionCodeText,
                        onValueChange = { versionCodeText = it.filter(Char::isDigit) },
                        label = { Text("latestVersionCode") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = lightFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("owner_version_code_input"),
                    )
                    OutlinedTextField(
                        value = versionNameText,
                        onValueChange = { versionNameText = it },
                        label = { Text("latestVersionName") },
                        singleLine = true,
                        colors = lightFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("owner_version_name_input"),
                    )
                }

                OutlinedTextField(
                    value = apkUrlText,
                    onValueChange = { apkUrlText = it.trim() },
                    label = { Text("Fixed HTTPS apkDownloadUrl") },
                    singleLine = true,
                    colors = lightFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("owner_apk_url_input"),
                )

                OutlinedTextField(
                    value = releaseNotesText,
                    onValueChange = { releaseNotesText = it },
                    label = { Text("Release Notes") },
                    minLines = 2,
                    colors = lightFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            val code = versionCodeText.toIntOrNull() ?: 2
                            onSaveVersionManifest(code, versionNameText, apkUrlText, releaseNotesText)
                            copiedFeedback = false
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandBlue,
                            contentColor = PureWhite,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("owner_save_version_button"),
                    ) {
                        Text("Save Config", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(onExportVersionJson()))
                            copiedFeedback = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("owner_copy_version_json_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            tint = BrandBlue,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (copiedFeedback) "Copied!" else "Copy JSON",
                            color = BrandBlue,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerModerationTab(
    posts: List<PublicPost>,
    onRequestDelete: (PublicPost) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (posts.isEmpty()) {
            item(key = "mod_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SoftCardSurface)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No public posts available for moderation yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateMuted,
                    )
                }
            }
        } else {
            items(posts, key = { it.id }) { post ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SoftCardSurface)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
                        .padding(12.dp),
                ) {
                    AsyncImage(
                        model = File(post.imagePath),
                        contentDescription = post.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(SubtleSurfaceAlt),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = post.category.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = post.category.accentColor,
                        )
                        Text(
                            text = post.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = CharcoalPrimary,
                            maxLines = 1,
                        )
                        Text(
                            text = "By ${post.authorName} • ${post.viewCount} views",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted,
                        )
                    }
                    IconButton(
                        onClick = { onRequestDelete(post) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("owner_delete_post_${post.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete abusive public post",
                            tint = ErrorCrimson,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerRevenueWalletTab(
    maintenance: OwnerMaintenanceRecord,
    ownerPayouts: List<OwnerPayoutRequest>,
    anonymizedFeeLogCount: Int,
    onSaveOwnerUpi: (upiId: String, reauthPhone: String?, reauthPassword: String?) -> Unit,
    onWithdrawOwnerShare: () -> Unit,
) {
    var firstTimeUpiInput by remember { mutableStateOf("") }
    var showReauthForm by remember { mutableStateOf(false) }
    var newLockedUpi by remember { mutableStateOf("") }
    var reauthPhone by remember { mutableStateOf("") }
    var reauthPassword by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Owner Share Balance Hero
        item(key = "owner_revenue_hero") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(SoftCardSurface)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(20.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(BrandBlueContainer),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = "Owner Revenue Wallet",
                            tint = BrandBlue,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Owner Platform Share Balance",
                            style = MaterialTheme.typography.labelMedium,
                            color = SlateMuted,
                        )
                        Text(
                            text = formatInr(maintenance.ownerAvailableBalanceInr),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = CharcoalPrimary,
                            modifier = Modifier.testTag("owner_available_balance"),
                        )
                    }
                }

                Text(
                    text = "Collected automatically at ₹1,000 per ₹3,000 creator withdrawal slab ($anonymizedFeeLogCount anonymized payout events recorded).",
                    style = MaterialTheme.typography.bodySmall,
                    color = CharcoalSecondary,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(PureWhite)
                            .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                            .padding(10.dp),
                    ) {
                        Column {
                            Text("Total Collected", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            Text(
                                formatInr(maintenance.ownerTotalRevenueInr),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = CharcoalPrimary,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(PureWhite)
                            .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
                            .padding(10.dp),
                    ) {
                        Column {
                            Text("Owner Withdrawn", style = MaterialTheme.typography.labelSmall, color = SlateMuted)
                            Text(
                                formatInr(maintenance.ownerWithdrawnInr),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = SuccessGreen,
                            )
                        }
                    }
                }
            }
        }

        // One-Time Owner UPI ID Setup & Hardware Lock
        item(key = "owner_upi_lock_card") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(PureWhite)
                    .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "One-Time Owner UPI ID Setup",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = CharcoalPrimary,
                )

                if (!maintenance.ownerUpiLocked) {
                    Text(
                        text = "Enter your official Owner UPI ID once. After saving, it is encrypted via Android Keystore and locked against edits unless re-authenticated.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted,
                    )

                    OutlinedTextField(
                        value = firstTimeUpiInput,
                        onValueChange = { firstTimeUpiInput = it.trim() },
                        label = { Text("Official Owner UPI ID") },
                        placeholder = { Text("owner@okicici") },
                        singleLine = true,
                        colors = lightFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_first_upi_input"),
                    )

                    Button(
                        onClick = { onSaveOwnerUpi(firstTimeUpiInput, null, null) },
                        enabled = KeystoreCryptoManager.isValidUpiId(firstTimeUpiInput),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandBlue,
                            contentColor = PureWhite,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("owner_save_upi_button"),
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save & Lock Owner UPI ID", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(SuccessGreenContainer)
                            .padding(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Locked Owner UPI",
                                tint = SuccessGreen,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = "Locked Owner UPI ID",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SuccessGreen,
                                )
                                Text(
                                    text = maintenance.maskedOwnerUpi,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = CharcoalPrimary,
                                )
                            }
                        }

                        TextButton(
                            onClick = { showReauthForm = !showReauthForm },
                            modifier = Modifier.testTag("owner_edit_locked_upi_toggle"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = null,
                                tint = BrandBlue,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (showReauthForm) "Cancel" else "Edit", color = BrandBlue)
                        }
                    }

                    if (showReauthForm) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(WarningAmberContainer)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "Re-authenticate with App Owner Mobile + Passcode to change the locked UPI ID:",
                                style = MaterialTheme.typography.labelMedium,
                                color = CharcoalPrimary,
                            )
                            OutlinedTextField(
                                value = reauthPhone,
                                onValueChange = { reauthPhone = it },
                                label = { Text("Owner Mobile Number") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                colors = lightFieldColors(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = reauthPassword,
                                onValueChange = { reauthPassword = it },
                                label = { Text("Owner Passcode") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                colors = lightFieldColors(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = newLockedUpi,
                                onValueChange = { newLockedUpi = it.trim() },
                                label = { Text("New Owner UPI ID") },
                                singleLine = true,
                                colors = lightFieldColors(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Button(
                                onClick = {
                                    onSaveOwnerUpi(newLockedUpi, reauthPhone, reauthPassword)
                                    reauthPassword = ""
                                    showReauthForm = false
                                },
                                enabled = KeystoreCryptoManager.isValidUpiId(newLockedUpi) &&
                                    reauthPhone.isNotBlank() &&
                                    reauthPassword.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BrandBlue,
                                    contentColor = PureWhite,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("owner_reauth_update_upi_button"),
                            ) {
                                Text("Verify & Update Locked UPI", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Withdraw Owner Share Button
                Button(
                    onClick = onWithdrawOwnerShare,
                    enabled = maintenance.ownerUpiLocked && maintenance.ownerAvailableBalanceInr > 0,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SuccessGreen,
                        contentColor = PureWhite,
                        disabledContainerColor = SubtleSurfaceAlt,
                        disabledContentColor = SlateMuted,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("owner_withdraw_share_button"),
                ) {
                    Text(
                        text = if (maintenance.ownerAvailableBalanceInr > 0) {
                            "Withdraw Owner Share (${formatInr(maintenance.ownerAvailableBalanceInr)})"
                        } else {
                            "No Owner Share Available Yet"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }

        // Owner Payout History
        item(key = "owner_payout_history_title") {
            Text(
                text = "Owner Withdrawal History",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = CharcoalPrimary,
            )
        }

        if (ownerPayouts.isEmpty()) {
            item(key = "owner_payouts_empty") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SoftCardSurface)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
                        .padding(16.dp),
                ) {
                    Text(
                        text = "No owner share withdrawals processed yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted,
                    )
                }
            }
        } else {
            items(ownerPayouts, key = { it.id }) { payout ->
                val timeStr = remember(payout.requestedAtMillis) {
                    SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(payout.requestedAtMillis))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(SoftCardSurface)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                ) {
                    Column {
                        Text(
                            text = formatInr(payout.amountInr),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = CharcoalPrimary,
                        )
                        Text(
                            text = "To ${payout.maskedOwnerUpi} • $timeStr",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(SuccessGreenContainer)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = payout.status,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = SuccessGreen,
                        )
                    }
                }
            }
        }
    }
}
