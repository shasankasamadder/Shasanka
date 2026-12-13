package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.config.AppConfig
import com.example.model.CreatorPayoutRequest
import com.example.model.DecryptedPrivateProfile
import com.example.model.UserAccountRecord
import com.example.security.KeystoreCryptoManager
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueBorder
import com.example.ui.theme.BrandBlueContainer
import com.example.ui.theme.CharcoalPrimary
import com.example.ui.theme.CharcoalSecondary
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.SoftCardSurface
import com.example.ui.theme.SubtleSurfaceAlt
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Creator Monetization & Wallet screen (Pure White Light Mode).
 * Displays real-time ad earnings in ₹, monetization activation status from 1st post,
 * encrypted UPI ID withdrawal in ₹3,000 slabs with strict ₹2,000 Creator / ₹1,000 Owner split.
 */
@Composable
fun WalletScreen(
    user: UserAccountRecord,
    privateProfile: DecryptedPrivateProfile?,
    payouts: List<CreatorPayoutRequest>,
    onSubmitWithdrawal: (slabsCount: Int, upiId: String) -> Unit,
    onGoToCreatePost: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var upiInput by remember(user.uid) { mutableStateOf(privateProfile?.savedUpiId.orEmpty()) }
    LaunchedEffect(privateProfile?.savedUpiId) {
        if (upiInput.isBlank() && !privateProfile?.savedUpiId.isNullOrBlank()) {
            upiInput = privateProfile?.savedUpiId.orEmpty()
        }
    }

    val maxSlabs = (user.availableBalanceInr / AppConfig.WITHDRAWAL_SLAB_INR).coerceAtLeast(0)
    var selectedSlabs by remember(maxSlabs) { mutableIntStateOf(if (maxSlabs >= 1) 1 else 1) }
    if (maxSlabs >= 1 && selectedSlabs > maxSlabs) {
        selectedSlabs = maxSlabs
    }

    var showConfirmDialog by remember { mutableStateOf(false) }

    val grossAmount = selectedSlabs * AppConfig.WITHDRAWAL_SLAB_INR
    val creatorNet = selectedSlabs * AppConfig.CREATOR_SHARE_PER_SLAB_INR
    val ownerFee = selectedSlabs * AppConfig.OWNER_FEE_PER_SLAB_INR
    val isUpiValid = KeystoreCryptoManager.isValidUpiId(upiInput)
    val canWithdraw = maxSlabs >= 1 && isUpiValid

    val progressToFirstSlab = (user.availableBalanceInr.toFloat() / AppConfig.WITHDRAWAL_SLAB_INR.toFloat())
        .coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "wallet_header") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Monetization & Wallet",
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = CharcoalPrimary,
                            )
                            Text(
                                text = "Real-time bottom banner ad earnings & UPI payouts",
                                style = MaterialTheme.typography.bodySmall,
                                color = SlateMuted,
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (user.monetizationActive) SuccessGreenContainer else WarningAmberContainer,
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = if (user.monetizationActive) "ACTIVE" else "INACTIVE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (user.monetizationActive) SuccessGreen else WarningAmber,
                            )
                        }
                    }
                }
            }

            // Hero Balance Card
            item(key = "balance_hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(SoftCardSurface)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(20.dp))
                        .padding(18.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(BrandBlueContainer),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AccountBalanceWallet,
                                contentDescription = "Creator wallet balance",
                                tint = BrandBlue,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Available Creator Balance",
                                style = MaterialTheme.typography.labelMedium,
                                color = SlateMuted,
                            )
                            Text(
                                text = formatInr(user.availableBalanceInr),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = CharcoalPrimary,
                                modifier = Modifier.testTag("wallet_available_balance"),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Metrics Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WalletStatChip(
                            label = "Total Earned",
                            value = formatInr(user.totalEarnedInr),
                            modifier = Modifier.weight(1f),
                        )
                        WalletStatChip(
                            label = "Withdrawn",
                            value = formatInr(user.totalWithdrawnInr),
                            modifier = Modifier.weight(1f),
                        )
                        WalletStatChip(
                            label = "Ad Views",
                            value = "${user.totalImpressions}",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (!user.monetizationActive) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(WarningAmberContainer)
                                .padding(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MonetizationOn,
                                contentDescription = null,
                                tint = WarningAmber,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Publish your 1st image post to activate AdMob monetization",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = CharcoalPrimary,
                                )
                                Text(
                                    text = "Zero follower requirement — earnings start on Post #1 (₹${AppConfig.AD_IMPRESSION_CREDIT_INR}/impression).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CharcoalSecondary,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = onGoToCreatePost,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("wallet_go_publish_button"),
                        ) {
                            Text(
                                text = "Publish 1st Image Post",
                                style = MaterialTheme.typography.labelLarge,
                                color = BrandBlue,
                            )
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = if (maxSlabs >= 1) {
                                    "$maxSlabs withdrawal slab${if (maxSlabs > 1) "s" else ""} unlocked (₹3,000 each)"
                                } else {
                                    "Progress to ₹3,000 minimum withdrawal"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (maxSlabs >= 1) SuccessGreen else CharcoalSecondary,
                            )
                            Text(
                                text = "${user.publishedPostsCount} posts",
                                style = MaterialTheme.typography.labelSmall,
                                color = SlateMuted,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { progressToFirstSlab },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (maxSlabs >= 1) SuccessGreen else BrandBlue,
                            trackColor = SubtleSurfaceAlt,
                        )
                    }
                }
            }

            // Withdrawal & ₹3,000 Split Form Card
            item(key = "withdrawal_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(PureWhite)
                        .border(1.dp, HairlineBorder, RoundedCornerShape(20.dp))
                        .padding(18.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CurrencyRupee,
                            contentDescription = null,
                            tint = BrandBlue,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "UPI Withdrawal (₹3,000 Slabs)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = CharcoalPrimary,
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Minimum withdrawal is ₹3,000 in multiples of ₹3,000. Flat split per ₹3,000 slab: ₹2,000 to Creator UPI + ₹1,000 App Owner platform fee.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted,
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Slab Selector
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(SoftCardSurface)
                            .border(1.dp, HairlineBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Column {
                            Text(
                                text = "Withdrawal Slabs",
                                style = MaterialTheme.typography.labelMedium,
                                color = SlateMuted,
                            )
                            Text(
                                text = "$selectedSlabs × ₹3,000 = ${formatInr(grossAmount)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = CharcoalPrimary,
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (selectedSlabs > 1) selectedSlabs-- },
                                enabled = selectedSlabs > 1,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("wallet_slab_minus"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Remove,
                                    contentDescription = "Decrease slab count",
                                    tint = if (selectedSlabs > 1) BrandBlue else SlateMuted,
                                )
                            }
                            Text(
                                text = "$selectedSlabs",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = CharcoalPrimary,
                                modifier = Modifier.padding(horizontal = 6.dp),
                            )
                            IconButton(
                                onClick = { if (selectedSlabs < maxSlabs) selectedSlabs++ },
                                enabled = selectedSlabs < maxSlabs,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("wallet_slab_plus"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Increase slab count",
                                    tint = if (selectedSlabs < maxSlabs) BrandBlue else SlateMuted,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Transparent Split Breakdown
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(BrandBlueContainer)
                            .border(1.dp, BrandBlueBorder, RoundedCornerShape(14.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Transparent Payout Breakdown",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = BrandBlue,
                        )
                        SplitLineRow(
                            label = "Gross Withdrawal ($selectedSlabs slab${if (selectedSlabs > 1) "s" else ""})",
                            amount = formatInr(grossAmount),
                            highlightColor = CharcoalPrimary,
                        )
                        HorizontalDivider(color = BrandBlueBorder)
                        SplitLineRow(
                            label = "Creator Payout (to your UPI)",
                            amount = formatInr(creatorNet),
                            highlightColor = SuccessGreen,
                            bold = true,
                        )
                        SplitLineRow(
                            label = "App Owner Platform Fee (₹1,000/slab)",
                            amount = formatInr(ownerFee),
                            highlightColor = CharcoalSecondary,
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Encrypted UPI ID Field
                    OutlinedTextField(
                        value = upiInput,
                        onValueChange = { upiInput = it.trim() },
                        label = { Text("Your UPI ID (Hardware E2EE)") },
                        placeholder = { Text("name@upi or mobile@ybl") },
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = BrandBlue,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        supportingText = {
                            if (upiInput.isNotBlank() && !isUpiValid) {
                                Text(
                                    text = "Enter a valid UPI ID (e.g. creator@okicici)",
                                    color = ErrorCrimson,
                                )
                            } else {
                                Text(
                                    text = "Encrypted on-device with AES-256-GCM before queueing RazorpayX/Cashfree webhook.",
                                    color = SlateMuted,
                                )
                            }
                        },
                        colors = lightFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("wallet_upi_input"),
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = { showConfirmDialog = true },
                        enabled = canWithdraw,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandBlue,
                            contentColor = PureWhite,
                            disabledContainerColor = SubtleSurfaceAlt,
                            disabledContentColor = SlateMuted,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("wallet_withdraw_button"),
                    ) {
                        Text(
                            text = if (maxSlabs >= 1) {
                                "Withdraw ${formatInr(creatorNet)} to UPI"
                            } else {
                                "Earn ${formatInr(AppConfig.WITHDRAWAL_SLAB_INR - user.availableBalanceInr)} More to Unlock"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }

            // Payout Queue History Header
            item(key = "payout_history_header") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "UPI Payout Queue History",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = CharcoalPrimary,
                    )
                    Text(
                        text = "${payouts.size} request${if (payouts.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelMedium,
                        color = SlateMuted,
                    )
                }
            }

            if (payouts.isEmpty()) {
                item(key = "payout_empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(SoftCardSurface)
                            .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
                            .padding(20.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "No UPI withdrawal requests yet. Once you reach ₹3,000, your payout requests and split receipts appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateMuted,
                        )
                    }
                }
            } else {
                items(payouts, key = { it.id }) { payout ->
                    CreatorPayoutHistoryCard(payout = payout)
                }
            }
        }
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            containerColor = PureWhite,
            titleContentColor = CharcoalPrimary,
            textContentColor = CharcoalSecondary,
            title = {
                Text(
                    text = "Confirm UPI Withdrawal Split",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Review your payout split before queueing to the RazorpayX / Cashfree Cloud Function webhook:",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted,
                    )
                    SplitLineRow("Gross Debit", formatInr(grossAmount), CharcoalPrimary)
                    SplitLineRow("You Receive (UPI)", formatInr(creatorNet), SuccessGreen, bold = true)
                    SplitLineRow("App Owner Share", formatInr(ownerFee), CharcoalSecondary)
                    SplitLineRow("Destination UPI", upiInput, BrandBlue, bold = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDialog = false
                        onSubmitWithdrawal(selectedSlabs, upiInput)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandBlue,
                        contentColor = PureWhite,
                    ),
                    modifier = Modifier.testTag("wallet_confirm_withdraw_button"),
                ) {
                    Text("Confirm & Queue Payout")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showConfirmDialog = false },
                    modifier = Modifier.testTag("wallet_cancel_withdraw_button"),
                ) {
                    Text("Cancel", color = CharcoalSecondary)
                }
            },
        )
    }
}

@Composable
private fun WalletStatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(PureWhite)
            .border(1.dp, HairlineBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 10.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SlateMuted,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = CharcoalPrimary,
        )
    }
}

@Composable
private fun SplitLineRow(
    label: String,
    amount: String,
    highlightColor: androidx.compose.ui.graphics.Color,
    bold: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(
                fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = CharcoalSecondary,
        )
        Text(
            text = amount,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            ),
            color = highlightColor,
        )
    }
}

@Composable
private fun CreatorPayoutHistoryCard(payout: CreatorPayoutRequest) {
    val dateStr = remember(payout.requestedAtMillis) {
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(payout.requestedAtMillis))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SoftCardSurface)
            .border(1.dp, HairlineBorder, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = SuccessGreen,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Creator Net: ${formatInr(payout.creatorNetInr)}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = CharcoalPrimary,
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

        Text(
            text = "Gross: ${formatInr(payout.grossAmountInr)} (${payout.slabsCount} slab) • Owner Fee: ${formatInr(payout.ownerFeeInr)} • UPI: ${payout.maskedUpiId}",
            style = MaterialTheme.typography.bodySmall,
            color = CharcoalSecondary,
        )

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.Schedule,
                contentDescription = null,
                tint = SlateMuted,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "$dateStr • RazorpayX/Cashfree Webhook Payload Ready",
                style = MaterialTheme.typography.labelSmall,
                color = SlateMuted,
            )
        }
    }
}

internal fun formatInr(amount: Int): String {
    val formatter = NumberFormat.getIntegerInstance(Locale("en", "IN"))
    return "₹${formatter.format(amount)}"
}
