package com.example.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.config.AppConfig
import com.example.data.OnlinePlatformRepository
import com.example.data.OtpChallenge
import com.example.data.PlatformStateSnapshot
import com.example.model.MainNavTab
import com.example.model.PostCategory
import com.example.model.RemoteVersionConfig
import com.example.network.ConnectivityMonitor
import com.example.network.UpdateCheckerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthFlowUiState(
    val activeChallenge: OtpChallenge? = null,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
)

data class OwnerUiState(
    val isOwnerAuthenticated: Boolean = false,
    val showOwnerLoginDialog: Boolean = false,
    val showOwnerPanel: Boolean = false,
    val authError: String? = null,
    val panelNotice: String? = null,
)

data class MainAppUiState(
    val isOnline: Boolean = true,
    val selectedTab: MainNavTab = MainNavTab.FEED,
    val selectedCategoryFilter: PostCategory? = null, // null = All
    val searchQuery: String = "",
    val snapshot: PlatformStateSnapshot = PlatformStateSnapshot(),
    val mandatoryUpdate: RemoteVersionConfig? = null,
    val lastUpdateCheckStatus: String = "Checking remote version.json…",
)

class SSUpdateV2ViewModel(
    private val repository: OnlinePlatformRepository,
    private val connectivityMonitor: ConnectivityMonitor,
    private val updateChecker: UpdateCheckerService,
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(MainNavTab.FEED)
    private val _selectedCategory = MutableStateFlow<PostCategory?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _remoteUpdateConfig = MutableStateFlow<RemoteVersionConfig?>(null)
    private val _updateCheckStatus = MutableStateFlow("Checking remote version.json…")

    private val _authState = MutableStateFlow(AuthFlowUiState())
    val authState: StateFlow<AuthFlowUiState> = _authState.asStateFlow()

    private val _ownerState = MutableStateFlow(OwnerUiState())
    val ownerState: StateFlow<OwnerUiState> = _ownerState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _isUploadingImage = MutableStateFlow(false)
    val isUploadingImage: StateFlow<Boolean> = _isUploadingImage.asStateFlow()

    private val _pickedImagePath = MutableStateFlow<String?>(null)
    val pickedImagePath: StateFlow<String?> = _pickedImagePath.asStateFlow()

    val uiState: StateFlow<MainAppUiState> = combine(
        connectivityMonitor.isOnline,
        _selectedTab,
        _selectedCategory,
        _searchQuery,
        repository.snapshot,
        _remoteUpdateConfig,
        _updateCheckStatus,
    ) { values ->
        val online = values[0] as Boolean
        val tab = values[1] as MainNavTab
        val category = values[2] as PostCategory?
        val query = values[3] as String
        val snap = values[4] as PlatformStateSnapshot
        val remoteCfg = values[5] as RemoteVersionConfig?
        val checkStatus = values[6] as String

        // Mandatory update triggers if remote version.json OR Owner's live version config exceeds BuildConfig.VERSION_CODE
        val ownerOverrideCfg = if (snap.ownerMaintenance.customVersionCode > BuildConfig.VERSION_CODE) {
            RemoteVersionConfig(
                latestVersionCode = snap.ownerMaintenance.customVersionCode,
                latestVersionName = snap.ownerMaintenance.customVersionName,
                apkDownloadUrl = snap.ownerMaintenance.customApkDownloadUrl.ifBlank {
                    AppConfig.DEFAULT_APK_DOWNLOAD_URL
                },
                releaseNotes = snap.ownerMaintenance.customReleaseNotes,
                isLiveRemote = false,
            )
        } else {
            null
        }

        val effectiveUpdate = when {
            remoteCfg != null && remoteCfg.latestVersionCode > BuildConfig.VERSION_CODE -> remoteCfg
            ownerOverrideCfg != null -> ownerOverrideCfg
            else -> null
        }

        MainAppUiState(
            isOnline = online,
            selectedTab = tab,
            selectedCategoryFilter = category,
            searchQuery = query,
            snapshot = snap,
            mandatoryUpdate = effectiveUpdate,
            lastUpdateCheckStatus = checkStatus,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainAppUiState(isOnline = connectivityMonitor.isOnline.value),
    )

    init {
        checkForMandatoryUpdate()
    }

    fun retryConnectivityAndRefresh() {
        val online = connectivityMonitor.refreshNow()
        if (online) {
            checkForMandatoryUpdate()
        } else {
            _snackbarMessage.value = "Still offline. Please enable Wi-Fi or mobile data."
        }
    }

    fun checkForMandatoryUpdate() {
        if (!connectivityMonitor.isOnline.value) return
        viewModelScope.launch {
            _updateCheckStatus.value = "Checking ${AppConfig.UPDATE_CONFIG_URL}…"
            val customUrl = repository.snapshot.value.ownerMaintenance.customApkDownloadUrl
            val result = updateChecker.fetchRemoteUpdateConfig(AppConfig.UPDATE_CONFIG_URL)
            result.onSuccess { cfg ->
                _remoteUpdateConfig.value = cfg
                _updateCheckStatus.value = if (cfg.latestVersionCode > BuildConfig.VERSION_CODE) {
                    "Update available: v${cfg.latestVersionName} (code ${cfg.latestVersionCode})"
                } else {
                    "Up to date (v${BuildConfig.VERSION_NAME})"
                }
            }.onFailure {
                _updateCheckStatus.value = if (customUrl.isNotBlank()) {
                    "Remote manifest unreachable; using Owner version config"
                } else {
                    "Running v${BuildConfig.VERSION_NAME} (configure version.json at UPDATE_CONFIG_URL)"
                }
            }
        }
    }

    // --- Navigation & Feed Controls ---

    fun selectTab(tab: MainNavTab) {
        _selectedTab.value = tab
    }

    fun selectCategoryFilter(category: PostCategory?) {
        _selectedCategory.value = category
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // --- Phone + SMS OTP Auth ---

    fun requestOtp(phone: String) {
        repository.requestSmsOtp(phone)
            .onSuccess { challenge ->
                _authState.value = AuthFlowUiState(
                    activeChallenge = challenge,
                    errorMessage = null,
                    infoMessage = "OTP dispatched (Firebase Phone Auth ready). Sandbox verification code: ${challenge.demoCodeForSandbox}",
                )
            }
            .onFailure { err ->
                _authState.update { it.copy(errorMessage = err.message ?: "Unable to request OTP.") }
            }
    }

    fun verifyOtpAndLogin(phone: String, displayName: String, otpCode: String) {
        val challenge = _authState.value.activeChallenge
        if (challenge == null) {
            _authState.update { it.copy(errorMessage = "Request an OTP code first.") }
            return
        }
        repository.verifyOtpAndAuthenticate(
            phoneNumber = phone,
            displayName = displayName,
            verificationId = challenge.verificationId,
            otpCode = otpCode,
        ).onSuccess { account ->
            _authState.value = AuthFlowUiState()
            _snackbarMessage.value = "Verified as ${account.displayName} • Hardware E2EE active"
        }.onFailure { err ->
            _authState.update { it.copy(errorMessage = err.message ?: "OTP verification failed.") }
        }
    }

    fun resetOtpChallenge() {
        _authState.value = AuthFlowUiState()
    }

    fun signOutUser() {
        repository.signOutUser()
        _selectedTab.value = MainNavTab.FEED
        _pickedImagePath.value = null
        _snackbarMessage.value = "Signed out securely."
    }

    fun updatePrivateProfile(displayName: String, bio: String, upiId: String) {
        repository.updateCurrentUserPrivateProfile(displayName, bio, upiId)
            .onSuccess { _snackbarMessage.value = "Profile encrypted with hardware AES-256-GCM." }
            .onFailure { _snackbarMessage.value = it.message ?: "Unable to save profile." }
    }

    // --- Public Image-Only Posting ---

    fun onPostImageSelected(uri: Uri) {
        viewModelScope.launch {
            _isUploadingImage.value = true
            repository.persistPostImage(uri)
                .onSuccess { path -> _pickedImagePath.value = path }
                .onFailure { _snackbarMessage.value = it.message ?: "Failed to attach image." }
            _isUploadingImage.value = false
        }
    }

    fun clearPickedImage() {
        _pickedImagePath.value = null
    }

    fun publishImagePost(
        category: PostCategory,
        title: String,
        description: String,
    ) {
        val path = _pickedImagePath.value
        if (path.isNullOrBlank()) {
            _snackbarMessage.value = "Please select or capture 1 image before publishing."
            return
        }
        repository.publishPublicImagePost(path, category, title, description)
            .onSuccess {
                _pickedImagePath.value = null
                _selectedTab.value = MainNavTab.FEED
                _selectedCategory.value = null
                _snackbarMessage.value = "Published to ${category.label} • Ad monetization active!"
            }
            .onFailure { err ->
                _snackbarMessage.value = err.message ?: "Unable to publish post."
            }
    }

    // --- Ad Impression & Creator ₹3,000 Split Withdrawal ---

    fun recordPostAdImpression(postId: String) {
        repository.recordPostViewAndAdImpression(postId)
    }

    fun submitCreatorWithdrawal(slabsCount: Int, upiId: String) {
        repository.requestCreatorUpiWithdrawal(slabsCount, upiId)
            .onSuccess { req ->
                _snackbarMessage.value =
                    "Queued ₹${req.creatorNetInr} to ${req.maskedUpiId} (₹${req.ownerFeeInr} platform fee)"
            }
            .onFailure { err ->
                _snackbarMessage.value = err.message ?: "Withdrawal request failed."
            }
    }

    // --- Hidden App Owner Maintenance & Owner UPI Panel ---

    fun onSecretOwnerTrigger() {
        if (_ownerState.value.isOwnerAuthenticated) {
            _ownerState.update { it.copy(showOwnerPanel = true, panelNotice = null) }
        } else {
            _ownerState.update { it.copy(showOwnerLoginDialog = true, authError = null) }
        }
    }

    fun dismissOwnerLogin() {
        _ownerState.update { it.copy(showOwnerLoginDialog = false, authError = null) }
    }

    fun submitOwnerLogin(phone: String, password: String) {
        repository.verifyOwnerLogin(phone, password)
            .onSuccess {
                _ownerState.update {
                    it.copy(
                        isOwnerAuthenticated = true,
                        showOwnerLoginDialog = false,
                        showOwnerPanel = true,
                        authError = null,
                        panelNotice = null,
                    )
                }
            }
            .onFailure { err ->
                _ownerState.update { it.copy(authError = err.message ?: "Owner login failed.") }
            }
    }

    fun closeOwnerPanel() {
        _ownerState.update { it.copy(showOwnerPanel = false, panelNotice = null) }
    }

    fun logoutOwnerPanel() {
        _ownerState.value = OwnerUiState()
        _snackbarMessage.value = "Owner Maintenance session locked."
    }

    fun toggleMaintenanceMode(enabled: Boolean, notice: String) {
        repository.setMaintenanceMode(enabled, notice)
            .onSuccess {
                _ownerState.update {
                    it.copy(panelNotice = if (enabled) "Maintenance Mode ENABLED." else "Maintenance Mode disabled.")
                }
            }
            .onFailure { err ->
                _ownerState.update { it.copy(panelNotice = err.message) }
            }
    }

    fun saveOwnerVersionManifest(
        code: Int,
        name: String,
        apkUrl: String,
        notes: String,
    ) {
        repository.updateOwnerVersionConfig(code, name, apkUrl, notes)
            .onSuccess {
                _ownerState.update {
                    it.copy(panelNotice = "Version config updated (v$name, code $code).")
                }
            }
            .onFailure { err ->
                _ownerState.update { it.copy(panelNotice = err.message) }
            }
    }

    fun deleteAbusivePostAsOwner(postId: String) {
        repository.deleteAbusivePublicPost(postId)
            .onSuccess {
                _ownerState.update { it.copy(panelNotice = "Abusive public post deleted.") }
            }
            .onFailure { err ->
                _ownerState.update { it.copy(panelNotice = err.message) }
            }
    }

    fun saveOwnerUpiId(upiId: String, reauthPhone: String?, reauthPassword: String?) {
        repository.saveOwnerUpiId(upiId, reauthPhone, reauthPassword)
            .onSuccess {
                _ownerState.update {
                    it.copy(panelNotice = "Owner UPI ID encrypted & locked with hardware Keystore.")
                }
            }
            .onFailure { err ->
                _ownerState.update { it.copy(panelNotice = err.message) }
            }
    }

    fun withdrawOwnerShare() {
        repository.withdrawOwnerShare()
            .onSuccess { req ->
                _ownerState.update {
                    it.copy(panelNotice = "Owner payout of ₹${req.amountInr} queued to ${req.maskedOwnerUpi}.")
                }
            }
            .onFailure { err ->
                _ownerState.update { it.copy(panelNotice = err.message) }
            }
    }

    fun exportVersionJson(): String = repository.generateVersionJsonString()

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    override fun onCleared() {
        super.onCleared()
        connectivityMonitor.unregister()
    }

    companion object {
        fun factory(
            repository: OnlinePlatformRepository,
            connectivityMonitor: ConnectivityMonitor,
            updateChecker: UpdateCheckerService,
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SSUpdateV2ViewModel(repository, connectivityMonitor, updateChecker) as T
            }
        }
    }
}
