package com.example.config

object AppConfig {
    /**
     * Configurable remote update manifest URL fetched on every launch.
     * Host version.json at this URL (e.g., GitHub raw or your HTTPS server)
     * with fields: latestVersionCode, latestVersionName, apkDownloadUrl, releaseNotes.
     */
    const val UPDATE_CONFIG_URL =
        "https://raw.githubusercontent.com/USERNAME/ss-update/main/version.json"

    const val DEFAULT_APK_DOWNLOAD_URL =
        "https://github.com/USERNAME/ss-update/releases/latest/download/SS-Update-latest.apk"

    // Google AdMob live-ready placeholders (replace with production IDs before Play/AdMob release)
    const val ADMOB_APP_ID = "ca-app-pub-3940256099942544~3347511713"
    const val ADMOB_BANNER_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"

    // Cloud Function webhook target for RazorpayX / Cashfree UPI Payouts
    const val PAYOUT_WEBHOOK_URL =
        "https://us-central1-YOUR_FIREBASE_PROJECT.cloudfunctions.net/processUpiPayout"

    // App Owner authentication verification (salted SHA-256 digest — never plaintext)
    const val OWNER_PHONE_LAST_10 = "8482020986"
    const val OWNER_PHONE_DISPLAY = "+91 8482020986"
    const val OWNER_PASSWORD_SALT = "ss_update_v2_owner_salt_2027"
    const val OWNER_PASSWORD_SHA256 =
        "a2dab517369c716909345a18819541ab83c6636a0f2858e7540b72a510bbd10d"

    // Strict Creator Revenue & ₹3,000 Slab Split Rules
    const val WITHDRAWAL_SLAB_INR = 3_000
    const val CREATOR_SHARE_PER_SLAB_INR = 2_000
    const val OWNER_FEE_PER_SLAB_INR = 1_000
    const val AD_IMPRESSION_CREDIT_INR = 25
}
