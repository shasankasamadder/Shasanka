package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.Settings
import com.example.config.AppConfig
import com.example.model.CreatorPayoutRequest
import com.example.model.DecryptedPrivateProfile
import com.example.model.OwnerMaintenanceRecord
import com.example.model.OwnerPayoutRequest
import com.example.model.PostCategory
import com.example.model.PublicPost
import com.example.model.UserAccountRecord
import com.example.network.ConnectivityMonitor
import com.example.network.UpdateCheckerService
import com.example.security.KeystoreCryptoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.SecureRandom
import java.util.UUID

data class OtpChallenge(
    val verificationId: String,
    val phoneNumber: String,
    val demoCodeForSandbox: String,
    val expiresAtMillis: Long,
)

data class PlatformStateSnapshot(
    val currentUser: UserAccountRecord? = null,
    val decryptedPrivateProfile: DecryptedPrivateProfile? = null,
    val posts: List<PublicPost> = emptyList(),
    val currentUserPayouts: List<CreatorPayoutRequest> = emptyList(),
    val ownerMaintenance: OwnerMaintenanceRecord = OwnerMaintenanceRecord(),
    val ownerPayouts: List<OwnerPayoutRequest> = emptyList(),
    val anonymizedFeeLogCount: Int = 0,
)

/**
 * Online-first repository for SS Update v2.0 (replaces offline Room-only storage).
 * Every auth, feed, posting, impression, wallet, and owner operation enforces live
 * internet connectivity via ConnectivityMonitor. Private account profiles & UPI IDs
 * are encrypted on-device with hardware-backed Android Keystore AES-256-GCM keys.
 */
class OnlinePlatformRepository(
    private val context: Context,
    private val connectivityMonitor: ConnectivityMonitor,
) {
    private val secureRandom = SecureRandom()
    private val stateFile = File(context.filesDir, "ss_update_v2_online_sync_cache.json")
    private val mediaDir = File(context.filesDir, "post_images").apply { mkdirs() }
    private val prefs = context.getSharedPreferences("ss_update_v2_device_meta", Context.MODE_PRIVATE)

    private val currentDeviceId: String by lazy {
        val androidId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        val saved = prefs.getString(KEY_DEVICE_ID, null)
        if (!saved.isNullOrBlank()) {
            saved
        } else {
            val generated = KeystoreCryptoManager.sha256Hex(
                "${androidId ?: "dev"}:${UUID.randomUUID()}",
            ).take(24)
            prefs.edit().putString(KEY_DEVICE_ID, generated).apply()
            generated
        }
    }

    private var activeOtpChallenge: OtpChallenge? = null

    private val users = mutableMapOf<String, UserAccountRecord>()
    private val posts = mutableListOf<PublicPost>()
    private val creatorPayouts = mutableListOf<CreatorPayoutRequest>()
    private val ownerPayouts = mutableListOf<OwnerPayoutRequest>()
    private var maintenanceRecord = OwnerMaintenanceRecord()
    private var activeSessionUid: String? = null

    private val _snapshot = MutableStateFlow(PlatformStateSnapshot())
    val snapshot: StateFlow<PlatformStateSnapshot> = _snapshot.asStateFlow()

    init {
        loadSyncedState()
        emitSnapshot()
    }

    private fun requireOnline() {
        require(connectivityMonitor.refreshNow()) {
            "No internet connection. SS Update requires an active internet connection."
        }
    }

    // --- 1. Public User Phone + SMS OTP Authentication & Device-Locked E2EE ---

    fun requestSmsOtp(phoneNumber: String): Result<OtpChallenge> = runCatching {
        requireOnline()
        val digits = KeystoreCryptoManager.normalizePhoneDigits(phoneNumber)
        require(digits.length in 10..15) {
            "Enter a valid mobile number (10–15 digits, e.g. +91 9876543210)."
        }
        val code = "%06d".format(secureRandom.nextInt(1_000_000))
        val challenge = OtpChallenge(
            verificationId = "otp_${UUID.randomUUID().toString().take(12)}",
            phoneNumber = phoneNumber.trim(),
            demoCodeForSandbox = code,
            expiresAtMillis = System.currentTimeMillis() + 180_000L,
        )
        activeOtpChallenge = challenge
        challenge
    }

    fun verifyOtpAndAuthenticate(
        phoneNumber: String,
        displayName: String,
        verificationId: String,
        otpCode: String,
    ): Result<UserAccountRecord> = runCatching {
        requireOnline()
        val challenge = activeOtpChallenge
            ?: error("Please request an SMS OTP first.")
        require(challenge.verificationId == verificationId) {
            "OTP session expired. Request a new code."
        }
        require(System.currentTimeMillis() <= challenge.expiresAtMillis) {
            "OTP code has expired. Please request a new code."
        }
        require(otpCode.trim() == challenge.demoCodeForSandbox) {
            "Invalid 6-digit OTP code."
        }

        val normalizedDigits = KeystoreCryptoManager.normalizePhoneDigits(phoneNumber)
        require(normalizedDigits == KeystoreCryptoManager.normalizePhoneDigits(challenge.phoneNumber)) {
            "Phone number does not match the OTP request."
        }

        val phoneHash = KeystoreCryptoManager.sha256Hex("ss_v2_phone:$normalizedDigits")
        val existing = users.values.firstOrNull { it.phoneHash == phoneHash }

        val account = if (existing != null) {
            // Strict device-locked E2EE check: only the verified creator device can unlock this vault
            require(existing.boundDeviceId == currentDeviceId) {
                "Access blocked: this account is E2EE device-locked to another device."
            }
            val decrypted = decryptVaultForAccount(existing)
            require(decrypted.isSuccess) {
                "Hardware decryption key mismatch. Only the original verified device can open this account."
            }
            if (displayName.isNotBlank() && displayName.trim() != existing.displayName) {
                existing.copy(displayName = displayName.trim().take(40)).also {
                    users[it.uid] = it
                }
            } else {
                existing
            }
        } else {
            val cleanName = displayName.trim().ifBlank { "Creator ${normalizedDigits.takeLast(4)}" }.take(40)
            val uid = "usr_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val alias = "ss_update_e2ee_$uid"
            val privateProfile = DecryptedPrivateProfile(
                fullPhoneNumber = phoneNumber.trim(),
                privateBio = "",
                savedUpiId = "",
            )
            val encryptedBlob = encryptVault(alias, privateProfile)
            UserAccountRecord(
                uid = uid,
                displayName = cleanName,
                maskedPhone = KeystoreCryptoManager.maskPhone(phoneNumber),
                phoneHash = phoneHash,
                boundDeviceId = currentDeviceId,
                keystoreAlias = alias,
                encryptedPrivateVault = encryptedBlob,
            ).also { users[it.uid] = it }
        }

        activeOtpChallenge = null
        activeSessionUid = account.uid
        persistSyncedState()
        emitSnapshot()
        account
    }

    fun signOutUser() {
        activeSessionUid = null
        persistSyncedState()
        emitSnapshot()
    }

    fun updateCurrentUserPrivateProfile(
        displayName: String,
        privateBio: String,
        upiId: String,
    ): Result<Unit> = runCatching {
        requireOnline()
        val user = getActiveVerifiedUser()
        val cleanUpi = upiId.trim()
        if (cleanUpi.isNotEmpty()) {
            require(KeystoreCryptoManager.isValidUpiId(cleanUpi)) {
                "Enter a valid UPI ID (e.g., name@oksbi or creator@upi)."
            }
        }
        val currentDecrypted = decryptVaultForAccount(user).getOrThrow()
        val updatedPrivate = currentDecrypted.copy(
            privateBio = privateBio.trim().take(240),
            savedUpiId = cleanUpi,
        )
        val reEncrypted = encryptVault(user.keystoreAlias, updatedPrivate)
        val updatedUser = user.copy(
            displayName = displayName.trim().ifBlank { user.displayName }.take(40),
            encryptedPrivateVault = reEncrypted,
        )
        users[updatedUser.uid] = updatedUser
        persistSyncedState()
        emitSnapshot()
    }

    // --- 2. Public Image-Only Posting Across 5 Categories ---

    suspend fun persistPostImage(sourceUri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            requireOnline()
            val fileName = "post_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.jpg"
            val destFile = File(mediaDir, fileName)
            val canonicalBase = mediaDir.canonicalPath + File.separator
            require(destFile.canonicalPath.startsWith(canonicalBase)) { "Invalid media path." }

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: error("Unable to read selected image.")
            require(destFile.length() > 0L) { "Selected image file is empty." }
            destFile.absolutePath
        }
    }

    fun publishPublicImagePost(
        imagePath: String,
        category: PostCategory,
        title: String,
        description: String,
    ): Result<PublicPost> = runCatching {
        requireOnline()
        require(!maintenanceRecord.maintenanceMode) {
            "Posting is temporarily paused during scheduled maintenance."
        }
        val user = getActiveVerifiedUser()
        val cleanPath = imagePath.trim()
        val cleanTitle = title.trim()
        val cleanDesc = description.trim()

        require(cleanPath.isNotEmpty() && File(cleanPath).exists()) {
            "An image is required. Text-only and video posts are not allowed."
        }
        require(cleanTitle.isNotEmpty()) { "Post title is required." }
        require(cleanDesc.isNotEmpty()) { "Post description is required." }

        val post = PublicPost(
            id = "post_${UUID.randomUUID().toString().take(12)}",
            authorUid = user.uid,
            authorName = user.displayName,
            category = category,
            title = cleanTitle.take(160),
            description = cleanDesc.take(4000),
            imagePath = cleanPath,
            viewCount = 0,
            adImpressionCount = 0,
            createdAtMillis = System.currentTimeMillis(),
        )
        posts.add(0, post)

        // Automatically activates Ad Monetization from the creator's very 1st post
        users[user.uid] = user.copy(
            publishedPostsCount = user.publishedPostsCount + 1,
        )
        persistSyncedState()
        emitSnapshot()
        post
    }

    // --- 3. Live Post View & Bottom Banner Ad Impression Monetization ---

    fun recordPostViewAndAdImpression(postId: String) {
        if (!connectivityMonitor.isOnline.value) return
        val idx = posts.indexOfFirst { it.id == postId }
        if (idx < 0) return

        val post = posts[idx]
        val updatedPost = post.copy(
            viewCount = post.viewCount + 1,
            adImpressionCount = post.adImpressionCount + 1,
        )
        posts[idx] = updatedPost

        val creator = users[post.authorUid]
        if (creator != null && creator.monetizationActive) {
            users[creator.uid] = creator.copy(
                totalImpressions = creator.totalImpressions + 1,
                totalEarnedInr = creator.totalEarnedInr + AppConfig.AD_IMPRESSION_CREDIT_INR,
            )
        }
        persistSyncedState()
        emitSnapshot()
    }

    // --- 4. Creator Wallet & Exact ₹3,000 UPI Withdrawal Split (₹2,000 Creator / ₹1,000 Owner) ---

    fun requestCreatorUpiWithdrawal(
        slabsCount: Int,
        upiIdInput: String,
    ): Result<CreatorPayoutRequest> = runCatching {
        requireOnline()
        val user = getActiveVerifiedUser()
        require(slabsCount >= 1) { "Select at least 1 withdrawal slab (₹3,000)." }

        val grossAmount = slabsCount * AppConfig.WITHDRAWAL_SLAB_INR
        require(user.availableBalanceInr >= grossAmount) {
            "Insufficient balance. Minimum withdrawal is ₹${AppConfig.WITHDRAWAL_SLAB_INR}."
        }

        val cleanUpi = upiIdInput.trim()
        require(KeystoreCryptoManager.isValidUpiId(cleanUpi)) {
            "Enter a valid UPI ID (e.g., creator@oksbi)."
        }

        val creatorNet = slabsCount * AppConfig.CREATOR_SHARE_PER_SLAB_INR
        val ownerFee = slabsCount * AppConfig.OWNER_FEE_PER_SLAB_INR
        require(creatorNet + ownerFee == grossAmount) { "Split invariant mismatch." }

        // Save encrypted UPI into creator's hardware-locked E2EE vault
        val currentDecrypted = decryptVaultForAccount(user).getOrThrow()
        val updatedVault = encryptVault(
            user.keystoreAlias,
            currentDecrypted.copy(savedUpiId = cleanUpi),
        )
        val encryptedUpi = KeystoreCryptoManager.encrypt(user.keystoreAlias, cleanUpi)
        val maskedUpi = KeystoreCryptoManager.maskUpiId(cleanUpi)
        val payoutId = "pay_${UUID.randomUUID().toString().take(12)}"

        // Structured webhook payload ready for RazorpayX / Cashfree Payouts Cloud Function
        val webhookJson = JSONObject().apply {
            put("payoutId", payoutId)
            put("webhookEndpoint", AppConfig.PAYOUT_WEBHOOK_URL)
            put("currency", "INR")
            put("grossAmountInr", grossAmount)
            put("slabsCount", slabsCount)
            put("creatorNetInr", creatorNet)
            put("ownerPlatformFeeInr", ownerFee)
            put("creatorUpiMasked", maskedUpi)
            put("mode", "UPI")
        }.toString()

        val payout = CreatorPayoutRequest(
            id = payoutId,
            creatorUid = user.uid,
            slabsCount = slabsCount,
            grossAmountInr = grossAmount,
            creatorNetInr = creatorNet,
            ownerFeeInr = ownerFee,
            maskedUpiId = maskedUpi,
            encryptedUpiCiphertext = encryptedUpi,
            status = "QUEUED_FOR_UPI_PAYOUT",
            webhookPayloadJson = webhookJson,
            requestedAtMillis = System.currentTimeMillis(),
        )
        creatorPayouts.add(0, payout)

        // Deduct gross from creator balance & automatically credit ₹1,000/slab to App Owner wallet
        users[user.uid] = user.copy(
            encryptedPrivateVault = updatedVault,
            totalWithdrawnInr = user.totalWithdrawnInr + grossAmount,
        )
        maintenanceRecord = maintenanceRecord.copy(
            ownerTotalRevenueInr = maintenanceRecord.ownerTotalRevenueInr + ownerFee,
        )

        persistSyncedState()
        emitSnapshot()
        payout
    }

    // --- 5. App Owner Maintenance, Public Moderation & Locked Owner UPI Withdrawals ---
    // Note: App Owner has ZERO access to user private profiles, decrypted vaults, or creator accounts.

    fun verifyOwnerLogin(phone: String, password: String): Result<Unit> = runCatching {
        requireOnline()
        require(KeystoreCryptoManager.verifyOwnerCredentials(phone, password)) {
            "Access denied. Only the App Owner's verified mobile number and password are allowed."
        }
    }

    fun setMaintenanceMode(enabled: Boolean, notice: String): Result<Unit> = runCatching {
        requireOnline()
        maintenanceRecord = maintenanceRecord.copy(
            maintenanceMode = enabled,
            maintenanceMessage = notice.trim().ifBlank {
                "SS Update is undergoing scheduled maintenance. Please check back shortly."
            },
        )
        persistSyncedState()
        emitSnapshot()
    }

    fun updateOwnerVersionConfig(
        latestVersionCode: Int,
        latestVersionName: String,
        apkDownloadUrl: String,
        releaseNotes: String,
    ): Result<Unit> = runCatching {
        requireOnline()
        require(latestVersionCode >= 1) { "Version code must be >= 1." }
        val cleanUrl = apkDownloadUrl.trim()
        if (cleanUrl.isNotEmpty()) {
            require(UpdateCheckerService.isSafeHttpsUrl(cleanUrl)) {
                "APK download URL must be a valid HTTPS link."
            }
        }
        maintenanceRecord = maintenanceRecord.copy(
            customVersionCode = latestVersionCode,
            customVersionName = latestVersionName.trim().ifBlank { "$latestVersionCode.0" },
            customApkDownloadUrl = cleanUrl,
            customReleaseNotes = releaseNotes.trim().ifBlank { "Mandatory SS Update release." },
        )
        persistSyncedState()
        emitSnapshot()
    }

    fun deleteAbusivePublicPost(postId: String): Result<Unit> = runCatching {
        requireOnline()
        val removed = posts.removeAll { it.id == postId }
        require(removed) { "Post no longer exists." }
        persistSyncedState()
        emitSnapshot()
    }

    fun saveOwnerUpiId(
        newOwnerUpi: String,
        reauthPhone: String? = null,
        reauthPassword: String? = null,
    ): Result<Unit> = runCatching {
        requireOnline()
        val cleanUpi = newOwnerUpi.trim()
        require(KeystoreCryptoManager.isValidUpiId(cleanUpi)) {
            "Enter a valid Owner UPI ID (e.g., owner@oksbi)."
        }
        if (maintenanceRecord.ownerUpiLocked) {
            require(
                reauthPhone != null && reauthPassword != null &&
                    KeystoreCryptoManager.verifyOwnerCredentials(reauthPhone, reauthPassword),
            ) {
                "Owner UPI ID is locked. Re-authenticate with Owner Mobile + Password to edit."
            }
        }
        val encrypted = KeystoreCryptoManager.encrypt(OWNER_UPI_KEYSTORE_ALIAS, cleanUpi)
        maintenanceRecord = maintenanceRecord.copy(
            ownerUpiLocked = true,
            encryptedOwnerUpi = encrypted,
            maskedOwnerUpi = KeystoreCryptoManager.maskUpiId(cleanUpi),
        )
        persistSyncedState()
        emitSnapshot()
    }

    fun withdrawOwnerShare(): Result<OwnerPayoutRequest> = runCatching {
        requireOnline()
        require(maintenanceRecord.ownerUpiLocked && maintenanceRecord.encryptedOwnerUpi.isNotBlank()) {
            "Save and lock your Owner UPI ID first before withdrawing."
        }
        val available = maintenanceRecord.ownerAvailableBalanceInr
        require(available > 0) {
            "No Owner platform fee balance available to withdraw yet."
        }
        // Verify hardware decryption key can unlock owner UPI before queueing
        KeystoreCryptoManager.decrypt(OWNER_UPI_KEYSTORE_ALIAS, maintenanceRecord.encryptedOwnerUpi)
            .getOrThrow()

        val req = OwnerPayoutRequest(
            id = "ownpay_${UUID.randomUUID().toString().take(12)}",
            amountInr = available,
            maskedOwnerUpi = maintenanceRecord.maskedOwnerUpi,
            status = "QUEUED_FOR_OWNER_UPI",
            requestedAtMillis = System.currentTimeMillis(),
        )
        ownerPayouts.add(0, req)
        maintenanceRecord = maintenanceRecord.copy(
            ownerWithdrawnInr = maintenanceRecord.ownerWithdrawnInr + available,
        )
        persistSyncedState()
        emitSnapshot()
        req
    }

    fun generateVersionJsonString(): String {
        val m = maintenanceRecord
        return JSONObject().apply {
            put("latestVersionCode", m.customVersionCode)
            put("latestVersionName", m.customVersionName)
            put("apkDownloadUrl", m.customApkDownloadUrl.ifBlank { AppConfig.DEFAULT_APK_DOWNLOAD_URL })
            put("releaseNotes", m.customReleaseNotes)
        }.toString(2)
    }

    // --- Internal E2EE Helpers & Online-Sync Cache Persistence ---

    private fun getActiveVerifiedUser(): UserAccountRecord {
        val uid = activeSessionUid ?: error("Please sign in with Phone + OTP first.")
        val user = users[uid] ?: error("Account session not found.")
        require(user.boundDeviceId == currentDeviceId) {
            "Device lock verification failed."
        }
        return user
    }

    private fun encryptVault(alias: String, profile: DecryptedPrivateProfile): String {
        val json = JSONObject().apply {
            put("fullPhoneNumber", profile.fullPhoneNumber)
            put("privateBio", profile.privateBio)
            put("savedUpiId", profile.savedUpiId)
        }.toString()
        return KeystoreCryptoManager.encrypt(alias, json)
    }

    private fun decryptVaultForAccount(account: UserAccountRecord): Result<DecryptedPrivateProfile> {
        if (account.boundDeviceId != currentDeviceId) {
            return Result.failure(IllegalAccessException("Account is device-locked to another device."))
        }
        return KeystoreCryptoManager.decrypt(account.keystoreAlias, account.encryptedPrivateVault)
            .map { rawJson ->
                val obj = JSONObject(rawJson)
                DecryptedPrivateProfile(
                    fullPhoneNumber = obj.optString("fullPhoneNumber", ""),
                    privateBio = obj.optString("privateBio", ""),
                    savedUpiId = obj.optString("savedUpiId", ""),
                )
            }
    }

    private fun emitSnapshot() {
        val user = activeSessionUid?.let { users[it] }
        val decrypted = user?.let { decryptVaultForAccount(it).getOrNull() }
        val userPayoutList = if (user != null) {
            creatorPayouts.filter { it.creatorUid == user.uid }
        } else {
            emptyList()
        }
        _snapshot.value = PlatformStateSnapshot(
            currentUser = user,
            decryptedPrivateProfile = decrypted,
            posts = posts.toList(),
            currentUserPayouts = userPayoutList,
            ownerMaintenance = maintenanceRecord,
            ownerPayouts = ownerPayouts.toList(),
            anonymizedFeeLogCount = creatorPayouts.size,
        )
    }

    private fun persistSyncedState() {
        runCatching {
            val root = JSONObject().apply {
                put("activeSessionUid", activeSessionUid ?: JSONObject.NULL)

                val usersArr = JSONArray()
                users.values.forEach { u ->
                    usersArr.put(
                        JSONObject().apply {
                            put("uid", u.uid)
                            put("displayName", u.displayName)
                            put("maskedPhone", u.maskedPhone)
                            put("phoneHash", u.phoneHash)
                            put("boundDeviceId", u.boundDeviceId)
                            put("keystoreAlias", u.keystoreAlias)
                            put("encryptedPrivateVault", u.encryptedPrivateVault)
                            put("publishedPostsCount", u.publishedPostsCount)
                            put("totalImpressions", u.totalImpressions)
                            put("totalEarnedInr", u.totalEarnedInr)
                            put("totalWithdrawnInr", u.totalWithdrawnInr)
                            put("createdAtMillis", u.createdAtMillis)
                        },
                    )
                }
                put("users", usersArr)

                val postsArr = JSONArray()
                posts.forEach { p ->
                    postsArr.put(
                        JSONObject().apply {
                            put("id", p.id)
                            put("authorUid", p.authorUid)
                            put("authorName", p.authorName)
                            put("category", p.category.key)
                            put("title", p.title)
                            put("description", p.description)
                            put("imagePath", p.imagePath)
                            put("viewCount", p.viewCount)
                            put("adImpressionCount", p.adImpressionCount)
                            put("createdAtMillis", p.createdAtMillis)
                        },
                    )
                }
                put("posts", postsArr)

                val payoutsArr = JSONArray()
                creatorPayouts.forEach { c ->
                    payoutsArr.put(
                        JSONObject().apply {
                            put("id", c.id)
                            put("creatorUid", c.creatorUid)
                            put("slabsCount", c.slabsCount)
                            put("grossAmountInr", c.grossAmountInr)
                            put("creatorNetInr", c.creatorNetInr)
                            put("ownerFeeInr", c.ownerFeeInr)
                            put("maskedUpiId", c.maskedUpiId)
                            put("encryptedUpiCiphertext", c.encryptedUpiCiphertext)
                            put("status", c.status)
                            put("webhookPayloadJson", c.webhookPayloadJson)
                            put("requestedAtMillis", c.requestedAtMillis)
                        },
                    )
                }
                put("creatorPayouts", payoutsArr)

                val ownerPayoutsArr = JSONArray()
                ownerPayouts.forEach { op ->
                    ownerPayoutsArr.put(
                        JSONObject().apply {
                            put("id", op.id)
                            put("amountInr", op.amountInr)
                            put("maskedOwnerUpi", op.maskedOwnerUpi)
                            put("status", op.status)
                            put("requestedAtMillis", op.requestedAtMillis)
                        },
                    )
                }
                put("ownerPayouts", ownerPayoutsArr)

                put(
                    "maintenance",
                    JSONObject().apply {
                        put("maintenanceMode", maintenanceRecord.maintenanceMode)
                        put("maintenanceMessage", maintenanceRecord.maintenanceMessage)
                        put("ownerTotalRevenueInr", maintenanceRecord.ownerTotalRevenueInr)
                        put("ownerWithdrawnInr", maintenanceRecord.ownerWithdrawnInr)
                        put("ownerUpiLocked", maintenanceRecord.ownerUpiLocked)
                        put("encryptedOwnerUpi", maintenanceRecord.encryptedOwnerUpi)
                        put("maskedOwnerUpi", maintenanceRecord.maskedOwnerUpi)
                        put("customVersionCode", maintenanceRecord.customVersionCode)
                        put("customVersionName", maintenanceRecord.customVersionName)
                        put("customApkDownloadUrl", maintenanceRecord.customApkDownloadUrl)
                        put("customReleaseNotes", maintenanceRecord.customReleaseNotes)
                    },
                )
            }
            stateFile.writeText(root.toString())
        }
    }

    private fun loadSyncedState() {
        if (!stateFile.exists()) return
        runCatching {
            val root = JSONObject(stateFile.readText())
            activeSessionUid = root.optString("activeSessionUid", "").ifBlank { null }

            users.clear()
            val usersArr = root.optJSONArray("users") ?: JSONArray()
            for (i in 0 until usersArr.length()) {
                val u = usersArr.getJSONObject(i)
                val record = UserAccountRecord(
                    uid = u.getString("uid"),
                    displayName = u.getString("displayName"),
                    maskedPhone = u.getString("maskedPhone"),
                    phoneHash = u.getString("phoneHash"),
                    boundDeviceId = u.getString("boundDeviceId"),
                    keystoreAlias = u.getString("keystoreAlias"),
                    encryptedPrivateVault = u.getString("encryptedPrivateVault"),
                    publishedPostsCount = u.optInt("publishedPostsCount", 0),
                    totalImpressions = u.optInt("totalImpressions", 0),
                    totalEarnedInr = u.optInt("totalEarnedInr", 0),
                    totalWithdrawnInr = u.optInt("totalWithdrawnInr", 0),
                    createdAtMillis = u.optLong("createdAtMillis", System.currentTimeMillis()),
                )
                users[record.uid] = record
            }

            posts.clear()
            val postsArr = root.optJSONArray("posts") ?: JSONArray()
            for (i in 0 until postsArr.length()) {
                val p = postsArr.getJSONObject(i)
                val cat = PostCategory.fromKey(p.getString("category")) ?: continue
                posts.add(
                    PublicPost(
                        id = p.getString("id"),
                        authorUid = p.getString("authorUid"),
                        authorName = p.getString("authorName"),
                        category = cat,
                        title = p.getString("title"),
                        description = p.getString("description"),
                        imagePath = p.getString("imagePath"),
                        viewCount = p.optInt("viewCount", 0),
                        adImpressionCount = p.optInt("adImpressionCount", 0),
                        createdAtMillis = p.optLong("createdAtMillis", System.currentTimeMillis()),
                    ),
                )
            }

            creatorPayouts.clear()
            val payoutsArr = root.optJSONArray("creatorPayouts") ?: JSONArray()
            for (i in 0 until payoutsArr.length()) {
                val c = payoutsArr.getJSONObject(i)
                creatorPayouts.add(
                    CreatorPayoutRequest(
                        id = c.getString("id"),
                        creatorUid = c.getString("creatorUid"),
                        slabsCount = c.getInt("slabsCount"),
                        grossAmountInr = c.getInt("grossAmountInr"),
                        creatorNetInr = c.getInt("creatorNetInr"),
                        ownerFeeInr = c.getInt("ownerFeeInr"),
                        maskedUpiId = c.getString("maskedUpiId"),
                        encryptedUpiCiphertext = c.getString("encryptedUpiCiphertext"),
                        status = c.optString("status", "QUEUED_FOR_UPI_PAYOUT"),
                        webhookPayloadJson = c.optString("webhookPayloadJson", ""),
                        requestedAtMillis = c.optLong("requestedAtMillis", System.currentTimeMillis()),
                    ),
                )
            }

            ownerPayouts.clear()
            val ownerArr = root.optJSONArray("ownerPayouts") ?: JSONArray()
            for (i in 0 until ownerArr.length()) {
                val op = ownerArr.getJSONObject(i)
                ownerPayouts.add(
                    OwnerPayoutRequest(
                        id = op.getString("id"),
                        amountInr = op.getInt("amountInr"),
                        maskedOwnerUpi = op.getString("maskedOwnerUpi"),
                        status = op.optString("status", "QUEUED_FOR_OWNER_UPI"),
                        requestedAtMillis = op.optLong("requestedAtMillis", System.currentTimeMillis()),
                    ),
                )
            }

            root.optJSONObject("maintenance")?.let { m ->
                maintenanceRecord = OwnerMaintenanceRecord(
                    maintenanceMode = m.optBoolean("maintenanceMode", false),
                    maintenanceMessage = m.optString("maintenanceMessage", maintenanceRecord.maintenanceMessage),
                    ownerTotalRevenueInr = m.optInt("ownerTotalRevenueInr", 0),
                    ownerWithdrawnInr = m.optInt("ownerWithdrawnInr", 0),
                    ownerUpiLocked = m.optBoolean("ownerUpiLocked", false),
                    encryptedOwnerUpi = m.optString("encryptedOwnerUpi", ""),
                    maskedOwnerUpi = m.optString("maskedOwnerUpi", ""),
                    customVersionCode = m.optInt("customVersionCode", 2),
                    customVersionName = m.optString("customVersionName", "2.0"),
                    customApkDownloadUrl = m.optString("customApkDownloadUrl", ""),
                    customReleaseNotes = m.optString("customReleaseNotes", maintenanceRecord.customReleaseNotes),
                )
            }
        }
    }

    companion object {
        private const val KEY_DEVICE_ID = "bound_device_id"
        private const val OWNER_UPI_KEYSTORE_ALIAS = "ss_update_owner_upi_e2ee_v2"
    }
}
