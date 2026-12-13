package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.CatNews
import com.example.ui.theme.CatPersonal
import com.example.ui.theme.CatPolitics
import com.example.ui.theme.CatSports
import com.example.ui.theme.CatWeather

/**
 * Strictly 5 public post categories for SS Update v2.0.
 */
enum class PostCategory(
    val key: String,
    val label: String,
    val accentColor: Color,
) {
    POLITICS("politics", "Politics", CatPolitics),
    NEWS("news", "News", CatNews),
    PERSONAL_IMAGE("personal_image", "Personal Image", CatPersonal),
    WEATHER_UPDATE("weather_update", "Weather Update", CatWeather),
    SPORTS_UPDATE("sports_update", "Sports Update", CatSports);

    companion object {
        fun fromKey(raw: String): PostCategory? =
            entries.firstOrNull { it.key.equals(raw.trim(), ignoreCase = true) }
    }
}

enum class MainNavTab(val label: String) {
    FEED("Feed"),
    CREATE("Post"),
    WALLET("Wallet"),
    ACCOUNT("Account"),
}

data class PublicPost(
    val id: String,
    val authorUid: String,
    val authorName: String,
    val category: PostCategory,
    val title: String,
    val description: String,
    val imagePath: String,
    val viewCount: Int = 0,
    val adImpressionCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

/**
 * Public-safe account record. Private profile & UPI ID are stored ONLY in
 * encryptedPrivateVault (AES-256-GCM hardware Keystore bound to the creator's device).
 */
data class UserAccountRecord(
    val uid: String,
    val displayName: String,
    val maskedPhone: String,
    val phoneHash: String,
    val boundDeviceId: String,
    val keystoreAlias: String,
    val encryptedPrivateVault: String,
    val publishedPostsCount: Int = 0,
    val totalImpressions: Int = 0,
    val totalEarnedInr: Int = 0,
    val totalWithdrawnInr: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
) {
    val monetizationActive: Boolean
        get() = publishedPostsCount >= 1

    val availableBalanceInr: Int
        get() = (totalEarnedInr - totalWithdrawnInr).coerceAtLeast(0)
}

/**
 * Decrypted ONLY in memory on the account creator's verified device.
 * Never exposed to the App Owner or any other user.
 */
data class DecryptedPrivateProfile(
    val fullPhoneNumber: String,
    val privateBio: String = "",
    val savedUpiId: String = "",
)

data class CreatorPayoutRequest(
    val id: String,
    val creatorUid: String,
    val slabsCount: Int,
    val grossAmountInr: Int,
    val creatorNetInr: Int,
    val ownerFeeInr: Int,
    val maskedUpiId: String,
    val encryptedUpiCiphertext: String,
    val status: String = "QUEUED_FOR_UPI_PAYOUT",
    val webhookPayloadJson: String = "",
    val requestedAtMillis: Long = System.currentTimeMillis(),
)

data class OwnerPayoutRequest(
    val id: String,
    val amountInr: Int,
    val maskedOwnerUpi: String,
    val status: String = "QUEUED_FOR_OWNER_UPI",
    val requestedAtMillis: Long = System.currentTimeMillis(),
)

data class RemoteVersionConfig(
    val latestVersionCode: Int,
    val latestVersionName: String,
    val apkDownloadUrl: String,
    val releaseNotes: String,
    val isLiveRemote: Boolean = true,
)

data class OwnerMaintenanceRecord(
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "SS Update is undergoing scheduled maintenance. Please check back shortly.",
    val ownerTotalRevenueInr: Int = 0,
    val ownerWithdrawnInr: Int = 0,
    val ownerUpiLocked: Boolean = false,
    val encryptedOwnerUpi: String = "",
    val maskedOwnerUpi: String = "",
    val customVersionCode: Int = 2,
    val customVersionName: String = "2.0",
    val customApkDownloadUrl: String = "",
    val customReleaseNotes: String = "SS Update v2.0 — Pure White Light Mode, Phone+OTP E2EE Accounts, 5-Category Image Posts, and Creator Wallet.",
) {
    val ownerAvailableBalanceInr: Int
        get() = (ownerTotalRevenueInr - ownerWithdrawnInr).coerceAtLeast(0)
}
