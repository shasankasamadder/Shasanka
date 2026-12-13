package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.OnlinePlatformRepository
import com.example.model.MainNavTab
import com.example.network.ConnectivityMonitor
import com.example.network.UpdateCheckerService
import com.example.ui.components.MaintenanceModeScreen
import com.example.ui.components.MandatoryUpdateDialog
import com.example.ui.components.NoInternetBlockerScreen
import com.example.ui.screens.CreatePostScreen
import com.example.ui.screens.FeedScreen
import com.example.ui.screens.OwnerLoginDialog
import com.example.ui.screens.OwnerMaintenanceScreen
import com.example.ui.screens.PhoneOtpAuthScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueContainer
import com.example.ui.theme.CharcoalSecondary
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SSUpdateTheme
import com.example.viewmodel.SSUpdateV2ViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Force pure white light status & navigation bars globally (NO Dark Mode)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.WHITE, Color.WHITE),
            navigationBarStyle = SystemBarStyle.light(Color.WHITE, Color.WHITE),
        )

        val appContext = applicationContext
        val connectivityMonitor = ConnectivityMonitor(appContext)
        val updateChecker = UpdateCheckerService()
        val repository = OnlinePlatformRepository(appContext, connectivityMonitor)

        setContent {
            SSUpdateTheme {
                val viewModel: SSUpdateV2ViewModel = viewModel(
                    factory = SSUpdateV2ViewModel.factory(
                        repository = repository,
                        connectivityMonitor = connectivityMonitor,
                        updateChecker = updateChecker,
                    ),
                )
                SSUpdateV2Root(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun SSUpdateV2Root(viewModel: SSUpdateV2ViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val ownerState by viewModel.ownerState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val isUploadingImage by viewModel.isUploadingImage.collectAsStateWithLifecycle()
    val pickedImagePath by viewModel.pickedImagePath.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Automatically check connectivity & remote version.json whenever the user opens or resumes the app
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.checkForMandatoryUpdate()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite),
    ) {
        when {
            // 1. Strict Internet-Only Gate — blocks the ENTIRE app whenever offline
            !uiState.isOnline -> {
                NoInternetBlockerScreen(
                    onRetry = viewModel::retryConnectivityAndRefresh,
                )
            }

            // 2. Hidden App Owner Maintenance & Owner-Share UPI Panel
            ownerState.showOwnerPanel && ownerState.isOwnerAuthenticated -> {
                OwnerMaintenanceScreen(
                    ownerState = ownerState,
                    maintenance = uiState.snapshot.ownerMaintenance,
                    publicPosts = uiState.snapshot.posts,
                    ownerPayouts = uiState.snapshot.ownerPayouts,
                    anonymizedFeeLogCount = uiState.snapshot.anonymizedFeeLogCount,
                    onClose = viewModel::closeOwnerPanel,
                    onLogoutOwner = viewModel::logoutOwnerPanel,
                    onToggleMaintenance = viewModel::toggleMaintenanceMode,
                    onSaveVersionManifest = viewModel::saveOwnerVersionManifest,
                    onExportVersionJson = viewModel::exportVersionJson,
                    onDeletePublicPost = viewModel::deleteAbusivePostAsOwner,
                    onSaveOwnerUpi = viewModel::saveOwnerUpiId,
                    onWithdrawOwnerShare = viewModel::withdrawOwnerShare,
                )
            }

            // 3. Scheduled Maintenance Mode Gate (controlled by App Owner)
            uiState.snapshot.ownerMaintenance.maintenanceMode -> {
                MaintenanceModeScreen(
                    message = uiState.snapshot.ownerMaintenance.maintenanceMessage,
                    onSecretOwnerTrigger = viewModel::onSecretOwnerTrigger,
                )
            }

            // 4. Facebook-style Phone + SMS OTP Public Account Gate (Device-Locked Hardware E2EE)
            uiState.snapshot.currentUser == null -> {
                PhoneOtpAuthScreen(
                    authState = authState,
                    onRequestOtp = viewModel::requestOtp,
                    onVerifyOtp = viewModel::verifyOtpAndLogin,
                    onResetOtp = viewModel::resetOtpChallenge,
                    onSecretOwnerTrigger = viewModel::onSecretOwnerTrigger,
                )
            }

            // 5. Verified Online Public App Shell
            else -> {
                val currentUser = uiState.snapshot.currentUser!!

                if (uiState.selectedTab != MainNavTab.FEED) {
                    BackHandler { viewModel.selectTab(MainNavTab.FEED) }
                }

                Scaffold(
                    containerColor = PureWhite,
                    contentWindowInsets = WindowInsets.statusBars,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        Box(modifier = Modifier.background(PureWhite)) {
                            HorizontalDivider(color = HairlineBorder, thickness = 1.dp)
                            NavigationBar(
                                containerColor = PureWhite,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars,
                            ) {
                                MainNavTab.entries.forEach { tab ->
                                    val selected = uiState.selectedTab == tab
                                    val icon = when (tab) {
                                        MainNavTab.FEED -> if (selected) Icons.Filled.DynamicFeed else Icons.Outlined.DynamicFeed
                                        MainNavTab.CREATE -> if (selected) Icons.Filled.AddPhotoAlternate else Icons.Outlined.AddPhotoAlternate
                                        MainNavTab.WALLET -> if (selected) Icons.Filled.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
                                        MainNavTab.ACCOUNT -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
                                    }
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = tab.label,
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = BrandBlue,
                                            selectedTextColor = BrandBlue,
                                            indicatorColor = BrandBlueContainer,
                                            unselectedIconColor = CharcoalSecondary,
                                            unselectedTextColor = CharcoalSecondary,
                                        ),
                                        modifier = Modifier.testTag("bottom_nav_${tab.name.lowercase()}"),
                                    )
                                }
                            }
                        }
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(PureWhite)
                            .padding(innerPadding),
                    ) {
                        when (uiState.selectedTab) {
                            MainNavTab.FEED -> FeedScreen(
                                posts = uiState.snapshot.posts,
                                selectedCategory = uiState.selectedCategoryFilter,
                                searchQuery = uiState.searchQuery,
                                onSelectCategory = viewModel::selectCategoryFilter,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onAdImpressionRecorded = viewModel::recordPostAdImpression,
                                onGoToCreatePost = { viewModel.selectTab(MainNavTab.CREATE) },
                                onSecretOwnerTrigger = viewModel::onSecretOwnerTrigger,
                            )

                            MainNavTab.CREATE -> CreatePostScreen(
                                pickedImagePath = pickedImagePath,
                                isUploadingImage = isUploadingImage,
                                onImageSelected = viewModel::onPostImageSelected,
                                onClearImage = viewModel::clearPickedImage,
                                onPublish = viewModel::publishImagePost,
                            )

                            MainNavTab.WALLET -> WalletScreen(
                                user = currentUser,
                                privateProfile = uiState.snapshot.decryptedPrivateProfile,
                                payouts = uiState.snapshot.currentUserPayouts,
                                onSubmitWithdrawal = viewModel::submitCreatorWithdrawal,
                                onGoToCreatePost = { viewModel.selectTab(MainNavTab.CREATE) },
                            )

                            MainNavTab.ACCOUNT -> ProfileScreen(
                                user = currentUser,
                                privateProfile = uiState.snapshot.decryptedPrivateProfile,
                                lastUpdateCheckStatus = uiState.lastUpdateCheckStatus,
                                onUpdateProfile = viewModel::updatePrivateProfile,
                                onCheckUpdates = viewModel::checkForMandatoryUpdate,
                                onSignOut = viewModel::signOutUser,
                            )
                        }
                    }
                }
            }
        }

        // Hidden Owner Login Dialog (accessible via 3-second long-press on SS Update logo)
        if (ownerState.showOwnerLoginDialog) {
            OwnerLoginDialog(
                authError = ownerState.authError,
                onDismiss = viewModel::dismissOwnerLogin,
                onSubmit = viewModel::submitOwnerLogin,
            )
        }

        // Non-dismissible Mandatory Auto-Update Dialog (when remote latestVersionCode > BuildConfig.VERSION_CODE)
        val mandatoryUpdate = uiState.mandatoryUpdate
        if (mandatoryUpdate != null && uiState.isOnline && !ownerState.showOwnerPanel) {
            MandatoryUpdateDialog(config = mandatoryUpdate)
        }

        // Fallback SnackbarHost when outside Scaffold (e.g., offline blocker or auth screen)
        if (!uiState.isOnline || uiState.snapshot.currentUser == null || ownerState.showOwnerPanel) {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 24.dp),
            )
        }
    }
}
