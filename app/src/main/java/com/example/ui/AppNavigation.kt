package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.AiNutritionService
import com.example.data.FitnessRepository
import com.example.data.GymRepository
import com.example.data.PreviewSeedData
import com.example.data.SUPER_ADMIN_EMAIL
import com.example.data.UiState
import com.example.data.signOutFromGoogle
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.admin.SuperAdminScreen
import com.example.ui.screens.client.BudgetAdvisorScreen
import com.example.ui.screens.client.DashboardScreen
import com.example.ui.screens.client.FoodScannerScreen
import com.example.ui.screens.client.NutritionDiaryScreen
import com.example.ui.screens.client.WorkoutsAndMoreScreen
import com.example.ui.screens.owner.OwnerConsoleScreen
import com.example.ui.theme.CanvasOffWhite
import com.example.ui.theme.ForestSage
import com.example.ui.theme.LightSageContainer
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.viewmodel.MemberViewModel
import com.example.viewmodel.OwnerViewModel
import com.example.viewmodel.SuperAdminViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class ClientTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    SCAN("Scan", Icons.Rounded.CameraAlt, Icons.Outlined.CameraAlt),
    TODAY("Today", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    DIARY("Diary", Icons.Rounded.Restaurant, Icons.Outlined.Restaurant),
    BUDGET("Advisor", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    MORE("More", Icons.Rounded.FitnessCenter, Icons.Outlined.FitnessCenter)
}

private enum class AppMode {
    CLIENT, OWNER, SUPER_ADMIN
}

@Composable
fun AppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var showAuthScreen by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) showAuthScreen = false
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (showAuthScreen && user == null) {
        BackHandler { showAuthScreen = false }
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
                showAuthScreen = false
            }
        )
    } else if (user == null) {
        key("preview_guest") {
            AuthenticatedShell(
                uid = PreviewSeedData.PREVIEW_UID,
                displayName = "Satyam (Preview)",
                email = "preview@vitalsync.app",
                isSuperAdminEmail = false,
                isPreviewMode = true,
                onRequestSignIn = { showAuthScreen = true }
            )
        }
    } else {
        key(user.uid) {
            AuthenticatedShell(
                uid = user.uid,
                displayName = user.displayName.orEmpty(),
                email = user.email.orEmpty(),
                isSuperAdminEmail = user.email.equals(SUPER_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified,
                isPreviewMode = false,
                onRequestSignIn = { showAuthScreen = true }
            )
        }
    }
}

@Composable
private fun AuthenticatedShell(
    uid: String,
    displayName: String,
    email: String,
    isSuperAdminEmail: Boolean,
    isPreviewMode: Boolean = false,
    onRequestSignIn: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val memberVm: MemberViewModel = viewModel(
        key = "member_${uid}_$isPreviewMode",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                MemberViewModel(
                    fitnessRepo = FitnessRepository(db),
                    gymRepo = GymRepository(db),
                    aiService = AiNutritionService(),
                    currentUserId = uid,
                    userEmail = email,
                    isPreviewMode = isPreviewMode
                )
            }
        }
    )

    val ownerVm: OwnerViewModel = viewModel(
        key = "owner_${uid}_$isPreviewMode",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                OwnerViewModel(
                    gymRepo = GymRepository(db),
                    ownerUid = uid,
                    isPreviewMode = isPreviewMode
                )
            }
        }
    )

    val profileState by memberVm.profileState.collectAsStateWithLifecycle()
    val isBusy by memberVm.isBusy.collectAsStateWithLifecycle()
    val memberToast by memberVm.toastMessage.collectAsStateWithLifecycle()
    val ownerToast by ownerVm.toastMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(memberToast) {
        memberToast?.let {
            snackbarHostState.showSnackbar(it)
            memberVm.clearToast()
        }
    }
    LaunchedEffect(ownerToast) {
        ownerToast?.let {
            snackbarHostState.showSnackbar(it)
            ownerVm.clearToast()
        }
    }

    when (val pState = profileState) {
        is UiState.Loading, is UiState.Idle -> {
            Box(
                modifier = Modifier.fillMaxSize().background(CanvasOffWhite),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(color = ForestSage)
                    Text("Loading VitalSync...", style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
                }
            }
            return
        }

        is UiState.Error -> {
            OnboardingScreen(
                existingProfile = null,
                defaultName = displayName,
                isBusy = isBusy,
                onSave = { name, role, age, h, w, tw, act, goal, diet, budget, prot, cal, water, allergies, share, code ->
                    memberVm.saveProfile(name, role, age, h, w, tw, act, goal, diet, budget, prot, cal, water, allergies, share, code, isExisting = false)
                }
            )
            return
        }

        is UiState.Success -> {
            val profile = pState.data
            if (profile == null || !profile.onboardingDone) {
                OnboardingScreen(
                    existingProfile = profile,
                    defaultName = displayName,
                    isBusy = isBusy,
                    onSave = { name, role, age, h, w, tw, act, goal, diet, budget, prot, cal, water, allergies, share, code ->
                        memberVm.saveProfile(
                            name, role, age, h, w, tw, act, goal, diet, budget,
                            prot, cal, water, allergies, share, code,
                            isExisting = profile != null
                        )
                    }
                )
                return
            }

            var mode by remember(profile.role) {
                mutableStateOf(if (profile.role == "OWNER") AppMode.OWNER else AppMode.CLIENT)
            }
            // Per prompt: AI food scanner is the primary entry point and default home experience for clients.
            var activeTab by remember { mutableStateOf(ClientTab.SCAN) }

            // BackHandler for secondary modes/tabs
            BackHandler(enabled = mode != AppMode.CLIENT || activeTab != ClientTab.SCAN) {
                when {
                    mode == AppMode.SUPER_ADMIN -> mode = AppMode.CLIENT
                    mode == AppMode.OWNER -> mode = AppMode.CLIENT
                    activeTab != ClientTab.SCAN -> activeTab = ClientTab.SCAN
                }
            }

            when (mode) {
                AppMode.SUPER_ADMIN -> {
                    if (!isSuperAdminEmail && !isPreviewMode) {
                        mode = AppMode.CLIENT
                    } else {
                        val adminVm: SuperAdminViewModel = viewModel(
                            key = "admin_${uid}_$isPreviewMode",
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY])
                                    val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                    SuperAdminViewModel(GymRepository(db), isPreviewMode = isPreviewMode)
                                }
                            }
                        )
                        val adminToast by adminVm.toastMessage.collectAsStateWithLifecycle()
                        LaunchedEffect(adminToast) {
                            adminToast?.let {
                                snackbarHostState.showSnackbar(it)
                                adminVm.clearToast()
                            }
                        }
                        Scaffold(
                            containerColor = CanvasOffWhite,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            contentWindowInsets = WindowInsets.statusBars
                        ) { inner ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(inner)
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                            ) {
                                SuperAdminScreen(viewModel = adminVm, onBack = { mode = AppMode.CLIENT })
                            }
                        }
                    }
                }

                AppMode.OWNER -> {
                    Scaffold(
                        containerColor = CanvasOffWhite,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        contentWindowInsets = WindowInsets.statusBars
                    ) { inner ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(inner)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            OwnerConsoleScreen(
                                viewModel = ownerVm,
                                onSwitchToClient = { mode = AppMode.CLIENT }
                            )
                        }
                    }
                }

                AppMode.CLIENT -> {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 600.dp
                        if (useRail) {
                            Scaffold(
                                containerColor = CanvasOffWhite,
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                contentWindowInsets = WindowInsets.statusBars
                            ) { inner ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(inner)
                                        .windowInsetsPadding(WindowInsets.navigationBars)
                                ) {
                                    NavigationRail(
                                        containerColor = PureWhite,
                                        modifier = Modifier.fillMaxHeight()
                                    ) {
                                        ClientTab.entries.forEach { tab ->
                                            NavigationRailItem(
                                                selected = activeTab == tab,
                                                onClick = { activeTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (activeTab == tab) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label
                                                    )
                                                },
                                                label = { Text(tab.label) },
                                                colors = NavigationRailItemDefaults.colors(
                                                    selectedIconColor = ForestSage,
                                                    selectedTextColor = ForestSage,
                                                    indicatorColor = LightSageContainer,
                                                    unselectedIconColor = MutedSlate
                                                )
                                            )
                                        }
                                    }
                                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                        ClientTabContent(
                                            tab = activeTab,
                                            memberVm = memberVm,
                                            isSuperAdminEmail = isSuperAdminEmail,
                                            isPreviewMode = isPreviewMode,
                                            onSelectTab = { activeTab = it },
                                            onSwitchToOwner = { mode = AppMode.OWNER },
                                            onSwitchToSuperAdmin = { mode = AppMode.SUPER_ADMIN },
                                            onSignOut = {
                                                if (isPreviewMode) onRequestSignIn()
                                                else signOutFromGoogle(credentialManager, scope)
                                            }
                                        )
                                    }
                                }
                            }
                        } else {
                            Scaffold(
                                containerColor = CanvasOffWhite,
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                contentWindowInsets = WindowInsets.statusBars,
                                bottomBar = {
                                    NavigationBar(
                                        containerColor = PureWhite,
                                        windowInsets = WindowInsets.navigationBars
                                    ) {
                                        ClientTab.entries.forEach { tab ->
                                            NavigationBarItem(
                                                selected = activeTab == tab,
                                                onClick = { activeTab = tab },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (activeTab == tab) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label
                                                    )
                                                },
                                                label = { Text(tab.label) },
                                                colors = NavigationBarItemDefaults.colors(
                                                    selectedIconColor = ForestSage,
                                                    selectedTextColor = ForestSage,
                                                    indicatorColor = LightSageContainer,
                                                    unselectedIconColor = MutedSlate,
                                                    unselectedTextColor = MutedSlate
                                                )
                                            )
                                        }
                                    }
                                }
                            ) { inner ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(inner)
                                ) {
                                    ClientTabContent(
                                        tab = activeTab,
                                        memberVm = memberVm,
                                        isSuperAdminEmail = isSuperAdminEmail,
                                        isPreviewMode = isPreviewMode,
                                        onSelectTab = { activeTab = it },
                                        onSwitchToOwner = { mode = AppMode.OWNER },
                                        onSwitchToSuperAdmin = { mode = AppMode.SUPER_ADMIN },
                                        onSignOut = {
                                            if (isPreviewMode) onRequestSignIn()
                                            else signOutFromGoogle(credentialManager, scope)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClientTabContent(
    tab: ClientTab,
    memberVm: MemberViewModel,
    isSuperAdminEmail: Boolean,
    isPreviewMode: Boolean = false,
    onSelectTab: (ClientTab) -> Unit,
    onSwitchToOwner: () -> Unit,
    onSwitchToSuperAdmin: () -> Unit,
    onSignOut: () -> Unit
) {
    when (tab) {
        ClientTab.SCAN -> FoodScannerScreen(
            viewModel = memberVm,
            onGoToManualDiary = { onSelectTab(ClientTab.DIARY) }
        )
        ClientTab.TODAY -> DashboardScreen(
            viewModel = memberVm,
            onOpenScanner = { onSelectTab(ClientTab.SCAN) },
            onOpenBudget = { onSelectTab(ClientTab.BUDGET) },
            onOpenDiary = { onSelectTab(ClientTab.DIARY) }
        )
        ClientTab.DIARY -> NutritionDiaryScreen(viewModel = memberVm)
        ClientTab.BUDGET -> BudgetAdvisorScreen(viewModel = memberVm)
        ClientTab.MORE -> WorkoutsAndMoreScreen(
            viewModel = memberVm,
            isSuperAdminEmail = isSuperAdminEmail,
            isPreviewMode = isPreviewMode,
            onSwitchToOwner = onSwitchToOwner,
            onSwitchToSuperAdmin = onSwitchToSuperAdmin,
            onSignOut = onSignOut
        )
    }
}
