package com.example.core.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.core.design.GuestMigrationDialog
import com.example.core.design.IdamTheme
import com.example.core.design.LocalAppStrings
import com.example.core.firebase.AuthManager
import com.example.domain.models.CrowdCompassMode
import com.example.domain.models.DestinationFilter
import com.example.domain.models.ReportTargetType
import com.example.feature.ai_discovery.AiDiscoveryScreen
import com.example.feature.ai_discovery.AiDiscoveryViewModel
import com.example.feature.auth.ForgotPasswordScreen
import com.example.feature.auth.LoginScreen
import com.example.feature.community.CommunityFeedScreen
import com.example.feature.community.CommunityPostDetailScreen
import com.example.feature.community.CreateCommunityPostScreen
import com.example.feature.community.QuestionsAnswersScreen
import com.example.feature.community.ReviewsScreen
import com.example.feature.destinations.DestinationDetailScreen
import com.example.feature.destinations.DestinationDetailViewModel
import com.example.feature.destinations.DestinationGalleryScreen
import com.example.feature.destinations.DestinationPreviewSheet
import com.example.feature.districts.DistrictDetailScreen
import com.example.feature.districts.DistrictsOverviewScreen
import com.example.feature.explore.ExploreScreen
import com.example.feature.explore.SearchResultsScreen
import com.example.feature.explore.SearchScreen
import com.example.feature.home.HomeScreen
import com.example.feature.map.CrowdCompassScreen
import com.example.feature.map.MapScreen
import com.example.feature.map.MapViewModel
import com.example.feature.moderation.AdminDestinationReviewScreen
import com.example.feature.moderation.AdminModerationScreen
import com.example.feature.moderation.AdminSubmissionReviewScreen
import com.example.feature.moderation.ModerationViewModel
import com.example.feature.notifications.NotificationsScreen
import com.example.feature.onboarding.OnboardingScreen
import com.example.feature.onboarding.SplashScreen
import com.example.feature.profile.EditProfileScreen
import com.example.feature.profile.LanguageSelectionScreen
import com.example.feature.profile.ProfileScreen
import com.example.feature.profile.SettingsScreen
import com.example.feature.profile.ThemeSelectionScreen
import com.example.feature.saved.CollectionDetailScreen
import com.example.feature.saved.CollectionsScreen
import com.example.feature.saved.CreateCollectionScreen
import com.example.feature.saved.SavedDestinationsScreen
import com.example.feature.submissions.AddDestinationScreen
import com.example.feature.submissions.SubmissionStatusScreen
import com.example.feature.trips.TripDetailsScreen
import com.example.feature.trips.TripPlannerScreen
import com.example.ui.IdamMainViewModel

@Composable
fun IdamAppShell(
    mainViewModel: IdamMainViewModel,
    initialDeepLinkSpotId: String?,
    useWideNavigationRail: Boolean
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val authUser by mainViewModel.authUser.collectAsStateWithLifecycle()
    val preferences by mainViewModel.preferences.collectAsStateWithLifecycle()
    val allDestinations by mainViewModel.allDestinations.collectAsStateWithLifecycle()
    val publishedSpots by mainViewModel.publishedDestinations.collectAsStateWithLifecycle()
    val researchLeads by mainViewModel.researchLeads.collectAsStateWithLifecycle()
    val districts by mainViewModel.districts.collectAsStateWithLifecycle()
    val savedSpotIds by mainViewModel.savedSpotIds.collectAsStateWithLifecycle()
    val collections by mainViewModel.collections.collectAsStateWithLifecycle()
    val trips by mainViewModel.trips.collectAsStateWithLifecycle()
    val userProfile by mainViewModel.userProfile.collectAsStateWithLifecycle()
    val notifications by mainViewModel.notifications.collectAsStateWithLifecycle()
    val communityPosts by mainViewModel.communityPosts.collectAsStateWithLifecycle()
    val mySubmissions by mainViewModel.mySubmissions.collectAsStateWithLifecycle()
    val searchHistory by mainViewModel.searchHistory.collectAsStateWithLifecycle()
    val recentlyViewed by mainViewModel.recentlyViewedSpots.collectAsStateWithLifecycle()
    val userLocation by mainViewModel.userLocation.collectAsStateWithLifecycle()
    val guestMigrationPrompt by mainViewModel.guestMigrationPrompt.collectAsStateWithLifecycle()
    val snackbarMessage by mainViewModel.snackbarMessage.collectAsStateWithLifecycle()
    val previewSpot by mainViewModel.previewSpot.collectAsStateWithLifecycle()

    var autoSignInAttempted by remember { mutableStateOf(false) }
    LaunchedEffect(preferences.onboardingCompleted, authUser) {
        if (preferences.onboardingCompleted && authUser == null && !autoSignInAttempted) {
            autoSignInAttempted = true
            AuthManager.attemptAutoSignIn(context)
        }
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let {
            snackbarHostState.showSnackbar(it)
            mainViewModel.clearMessage()
        }
    }

    var deepLinkConsumed by remember { mutableStateOf(false) }
    LaunchedEffect(initialDeepLinkSpotId, publishedSpots) {
        if (!deepLinkConsumed && !initialDeepLinkSpotId.isNullOrBlank() && publishedSpots.isNotEmpty()) {
            deepLinkConsumed = true
            navController.navigate(IdamRoute.DestinationDetail(initialDeepLinkSpotId))
        }
    }

    IdamTheme(
        themeMode = preferences.themeMode,
        languageCode = preferences.languageCode
    ) {
        val strings = LocalAppStrings.current
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = navBackStackEntry?.destination

        val showTopLevelNav = currentDestination?.let { dest ->
            dest.hasRoute<IdamRoute.Home>() ||
                dest.hasRoute<IdamRoute.Explore>() ||
                dest.hasRoute<IdamRoute.Map>() ||
                dest.hasRoute<IdamRoute.Saved>() ||
                dest.hasRoute<IdamRoute.Profile>()
        } ?: false

        val topLevelItems = listOf(
            Triple(IdamRoute.Home, strings.navHome, Icons.Filled.Home),
            Triple(IdamRoute.Explore(), strings.navExplore, Icons.Filled.Explore),
            Triple(IdamRoute.Map(), strings.navMap, Icons.Filled.Map),
            Triple(IdamRoute.Saved, strings.navSaved, Icons.Filled.Bookmark),
            Triple(IdamRoute.Profile, strings.navProfile, Icons.Filled.Person)
        )

        fun navigateTopLevel(route: IdamRoute) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showTopLevelNav && !useWideNavigationRail) {
                    NavigationBar {
                        topLevelItems.forEach { (route, label, icon) ->
                            val selected = currentDestination?.hierarchy?.any {
                                when (route) {
                                    IdamRoute.Home -> it.hasRoute<IdamRoute.Home>()
                                    is IdamRoute.Explore -> it.hasRoute<IdamRoute.Explore>()
                                    is IdamRoute.Map -> it.hasRoute<IdamRoute.Map>()
                                    IdamRoute.Saved -> it.hasRoute<IdamRoute.Saved>()
                                    IdamRoute.Profile -> it.hasRoute<IdamRoute.Profile>()
                                    else -> false
                                }
                            } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(route) },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("bottom_nav_$label")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (showTopLevelNav && useWideNavigationRail) {
                    NavigationRail {
                        topLevelItems.forEach { (route, label, icon) ->
                            val selected = currentDestination?.hierarchy?.any {
                                when (route) {
                                    IdamRoute.Home -> it.hasRoute<IdamRoute.Home>()
                                    is IdamRoute.Explore -> it.hasRoute<IdamRoute.Explore>()
                                    is IdamRoute.Map -> it.hasRoute<IdamRoute.Map>()
                                    IdamRoute.Saved -> it.hasRoute<IdamRoute.Saved>()
                                    IdamRoute.Profile -> it.hasRoute<IdamRoute.Profile>()
                                    else -> false
                                }
                            } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(route) },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = IdamRoute.Splash
                    ) {
                        composable<IdamRoute.Splash> {
                            SplashScreen(
                                onboardingCompleted = preferences.onboardingCompleted,
                                onNavigateNext = { completed ->
                                    val target = if (completed) IdamRoute.Home else IdamRoute.Onboarding
                                    navController.navigate(target) {
                                        popUpTo<IdamRoute.Splash> { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable<IdamRoute.Onboarding> {
                            OnboardingScreen(
                                initialLanguage = preferences.languageCode,
                                onCompleteGuest = { lang, interests ->
                                    mainViewModel.completeOnboarding(lang, interests)
                                    navController.navigate(IdamRoute.Home) {
                                        popUpTo<IdamRoute.Onboarding> { inclusive = true }
                                    }
                                },
                                onSignedIn = { lang, interests ->
                                    mainViewModel.completeOnboarding(lang, interests)
                                    navController.navigate(IdamRoute.Home) {
                                        popUpTo<IdamRoute.Onboarding> { inclusive = true }
                                    }
                                },
                                onError = { msg -> mainViewModel.showMessage(msg) }
                            )
                        }

                        composable<IdamRoute.Login> {
                            LoginScreen(
                                isRegisterMode = false,
                                onBack = { navController.popBackStack() },
                                onAuthSuccess = { navController.popBackStack() },
                                onContinueAsGuest = { navController.popBackStack() },
                                onForgotPasswordClick = { navController.navigate(IdamRoute.ForgotPassword) },
                                onToggleMode = { navController.navigate(IdamRoute.Register) },
                                onAuthError = { mainViewModel.showMessage(it) }
                            )
                        }

                        composable<IdamRoute.Register> {
                            LoginScreen(
                                isRegisterMode = true,
                                onBack = { navController.popBackStack() },
                                onAuthSuccess = { navController.popBackStack() },
                                onContinueAsGuest = { navController.popBackStack() },
                                onForgotPasswordClick = { navController.navigate(IdamRoute.ForgotPassword) },
                                onToggleMode = { navController.popBackStack() },
                                onAuthError = { mainViewModel.showMessage(it) }
                            )
                        }

                        composable<IdamRoute.ForgotPassword> {
                            ForgotPasswordScreen(onBack = { navController.popBackStack() })
                        }

                        composable<IdamRoute.Home> {
                            HomeScreen(
                                authUser = authUser,
                                publishedSpots = publishedSpots,
                                districts = districts,
                                savedSpotIds = savedSpotIds,
                                communityPosts = communityPosts,
                                unreadNotificationCount = notifications.count { it.unread },
                                userLocation = userLocation,
                                selectedDistrict = preferences.selectedDistrict,
                                onRequestLocation = { mainViewModel.refreshLocation() },
                                onOpenSearch = { navController.navigate(IdamRoute.Search()) },
                                onOpenAiDiscovery = { navController.navigate(IdamRoute.AiDiscovery) },
                                onOpenExplore = { district, cat, mood, gems ->
                                    navController.navigate(IdamRoute.Explore(district, cat, mood, gems))
                                },
                                onOpenDistrictsOverview = { navController.navigate(IdamRoute.DistrictsOverview) },
                                onOpenDistrictDetail = { name -> navController.navigate(IdamRoute.DistrictDetail(name)) },
                                onOpenMap = { navigateTopLevel(IdamRoute.Map()) },
                                onOpenCrowdCompass = { navController.navigate(IdamRoute.CrowdCompass()) },
                                onOpenSpotDetail = { spot -> navController.navigate(IdamRoute.DestinationDetail(spot.id)) },
                                onToggleSave = { spot -> mainViewModel.toggleSaveSpot(spot) },
                                onOpenCommunityFeed = { navController.navigate(IdamRoute.CommunityFeed) },
                                onOpenAddSpot = { navController.navigate(IdamRoute.AddDestination) },
                                onOpenNotifications = { navController.navigate(IdamRoute.Notifications) },
                                onOpenLogin = { navController.navigate(IdamRoute.Login) }
                            )
                        }

                        composable<IdamRoute.Explore> { entry ->
                            val args = entry.toRoute<IdamRoute.Explore>()
                            ExploreScreen(
                                publishedSpots = publishedSpots,
                                savedSpotIds = savedSpotIds,
                                userLocation = userLocation,
                                initialDistrict = args.initialDistrict,
                                initialCategory = args.initialCategory,
                                initialMood = args.initialMood,
                                initialHiddenGemsOnly = args.hiddenGemsOnly,
                                filterFn = mainViewModel.repository::filterDestinations,
                                onOpenSearch = { navController.navigate(IdamRoute.Search()) },
                                onOpenAiDiscovery = { navController.navigate(IdamRoute.AiDiscovery) },
                                onOpenSpotDetail = { spot -> navController.navigate(IdamRoute.DestinationDetail(spot.id)) },
                                onToggleSave = { spot -> mainViewModel.toggleSaveSpot(spot) }
                            )
                        }

                        composable<IdamRoute.Search> { entry ->
                            val args = entry.toRoute<IdamRoute.Search>()
                            SearchScreen(
                                initialQuery = args.initialQuery,
                                searchHistory = searchHistory,
                                publishedSpots = publishedSpots,
                                onBack = { navController.popBackStack() },
                                onExecuteSearch = { f ->
                                    mainViewModel.addSearchQuery(f.query)
                                    navController.navigate(
                                        IdamRoute.SearchResults(
                                            query = f.query,
                                            district = f.district,
                                            category = f.category,
                                            mood = f.mood,
                                            region = f.region,
                                            hiddenGemsOnly = f.hiddenGemsOnly,
                                            verifiedCoordsOnly = f.verifiedCoordsOnly
                                        )
                                    )
                                },
                                onClearHistory = { mainViewModel.clearSearchHistory() },
                                onSpotClick = { spot -> navController.navigate(IdamRoute.DestinationDetail(spot.id)) },
                                onSelectDistrict = { districtName ->
                                    navController.navigate(IdamRoute.DistrictDetail(districtName))
                                },
                                onOpenPlaceOnMap = { _ ->
                                    navigateTopLevel(IdamRoute.Map())
                                }
                            )
                        }

                        composable<IdamRoute.SearchResults> { entry ->
                            val args = entry.toRoute<IdamRoute.SearchResults>()
                            val filter = DestinationFilter(
                                query = args.query,
                                district = args.district,
                                category = args.category,
                                mood = args.mood,
                                region = args.region,
                                hiddenGemsOnly = args.hiddenGemsOnly,
                                verifiedCoordsOnly = args.verifiedCoordsOnly
                            )
                            val results = remember(publishedSpots, filter) {
                                mainViewModel.repository.filterDestinations(publishedSpots, filter)
                            }
                            SearchResultsScreen(
                                filter = filter,
                                results = results,
                                savedSpotIds = savedSpotIds,
                                userLocation = userLocation,
                                onBack = { navController.popBackStack() },
                                onEditSearch = { navController.navigate(IdamRoute.Search(args.query)) },
                                onSpotClick = { spot -> navController.navigate(IdamRoute.DestinationDetail(spot.id)) },
                                onToggleSave = { spot -> mainViewModel.toggleSaveSpot(spot) }
                            )
                        }

                        composable<IdamRoute.DistrictsOverview> {
                            DistrictsOverviewScreen(
                                districts = districts,
                                publishedSpots = publishedSpots,
                                onBack = { navController.popBackStack() },
                                onDistrictClick = { name -> navController.navigate(IdamRoute.DistrictDetail(name)) }
                            )
                        }

                        composable<IdamRoute.DistrictDetail> { entry ->
                            val args = entry.toRoute<IdamRoute.DistrictDetail>()
                            DistrictDetailScreen(
                                districtName = args.districtName,
                                districts = districts,
                                publishedSpots = publishedSpots,
                                savedSpotIds = savedSpotIds,
                                userLocation = userLocation,
                                onBack = { navController.popBackStack() },
                                onOpenMapForDistrict = { d -> navController.navigate(IdamRoute.Map(focusDistrict = d)) },
                                onSelectDefaultDistrict = { d ->
                                    mainViewModel.setSelectedDistrict(d)
                                    mainViewModel.showMessage("$d set as your preferred district")
                                },
                                onSpotClick = { spot -> navController.navigate(IdamRoute.DestinationDetail(spot.id)) },
                                onToggleSave = { spot -> mainViewModel.toggleSaveSpot(spot) }
                            )
                        }

                        composable<IdamRoute.Map> { entry ->
                            val args = entry.toRoute<IdamRoute.Map>()
                            val mapVm: MapViewModel = viewModel(
                                factory = object : ViewModelProvider.Factory {
                                    @Suppress("UNCHECKED_CAST")
                                    override fun <T : ViewModel> create(modelClass: Class<T>): T =
                                        MapViewModel(context.applicationContext) as T
                                }
                            )
                            MapScreen(
                                mapViewModel = mapVm,
                                publishedSpots = publishedSpots,
                                districts = districts,
                                savedSpotIds = savedSpotIds,
                                userLocation = userLocation,
                                focusSpotId = args.focusSpotId,
                                focusDistrict = args.focusDistrict,
                                onRequestLocation = { mainViewModel.refreshLocation() },
                                onOpenCrowdCompass = { navController.navigate(IdamRoute.CrowdCompass()) },
                                onOpenDistrictDetail = { name -> navController.navigate(IdamRoute.DistrictDetail(name)) },
                                onOpenSpotDetail = { spot -> navController.navigate(IdamRoute.DestinationDetail(spot.id)) },
                                onRecordDirections = { spot -> mainViewModel.recordDirectionsClick(spot) },
                                onToggleSave = { spot -> mainViewModel.toggleSaveSpot(spot) }
                            )
                        }

                        composable<IdamRoute.CrowdCompass> { entry ->
                            val args = entry.toRoute<IdamRoute.CrowdCompass>()
                            val mode = CrowdCompassMode.entries.firstOrNull { it.name == args.initialMode }
                                ?: CrowdCompassMode.HIDDEN_GEM_DISCOVERY
                            CrowdCompassScreen(
                                initialMode = mode,
                                publishedSpots = publishedSpots,
                                districts = districts,
                                savedSpotIds = savedSpotIds,
                                userLocation = userLocation,
                                rankFn = mainViewModel.repository::rankCrowdCompass,
                                onBack = { navController.popBackStack() },
                                onOpenSpotDetail = { spot -> navController.navigate(IdamRoute.DestinationDetail(spot.id)) },
                                onToggleSave = { spot -> mainViewModel.toggleSaveSpot(spot) }
                            )
                        }

                        composable<IdamRoute.DestinationDetail> { entry ->
                            val args = entry.toRoute<IdamRoute.DestinationDetail>()
                            val spot = allDestinations.firstOrNull { it.id == args.spotId }
                            if (spot != null) {
                                val detailVm: DestinationDetailViewModel = viewModel(
                                    key = "detail_${spot.id}_${authUser?.uid ?: "guest"}",
                                    factory = object : ViewModelProvider.Factory {
                                        @Suppress("UNCHECKED_CAST")
                                        override fun <T : ViewModel> create(modelClass: Class<T>): T =
                                            DestinationDetailViewModel(spot.id, mainViewModel.repository) as T
                                    }
                                )
                                val detailMsg by detailVm.actionMessage.collectAsStateWithLifecycle()
                                LaunchedEffect(detailMsg) {
                                    detailMsg?.let {
                                        mainViewModel.showMessage(it)
                                        detailVm.clearMessage()
                                    }
                                }
                                DestinationDetailScreen(
                                    spot = spot,
                                    authUser = authUser,
                                    isSaved = savedSpotIds.contains(spot.id),
                                    collections = collections,
                                    trips = trips,
                                    detailViewModel = detailVm,
                                    nearbySpots = publishedSpots,
                                    savedSpotIds = savedSpotIds,
                                    userLocation = userLocation,
                                    onBack = { navController.popBackStack() },
                                    onRecordView = { mainViewModel.recordSpotView(spot) },
                                    onRecordDirections = { mainViewModel.recordDirectionsClick(spot) },
                                    onRecordCheckIn = { mainViewModel.recordCheckIn(spot) },
                                    onToggleSave = { mainViewModel.toggleSaveSpot(spot) },
                                    onOpenGallery = { navController.navigate(IdamRoute.DestinationGallery(spot.id)) },
                                    onOpenMap = { navController.navigate(IdamRoute.Map(focusSpotId = spot.id)) },
                                    onOpenReviews = { navController.navigate(IdamRoute.Reviews(spot.id)) },
                                    onOpenQa = { navController.navigate(IdamRoute.QuestionsAnswers(spot.id)) },
                                    onOpenNearbySpot = { near -> navController.navigate(IdamRoute.DestinationDetail(near.id)) },
                                    onToggleNearbySave = { near -> mainViewModel.toggleSaveSpot(near) },
                                    onAddToCollection = { col ->
                                        mainViewModel.addSpotToCollection(col, spot.id)
                                    },
                                    onAddToTrip = { trip ->
                                        mainViewModel.saveTrip(
                                            trip.id, trip.title, trip.startDate, trip.endDate, trip.notes,
                                            (trip.spotIds + spot.id).distinct()
                                        )
                                    },
                                    onReportInfo = { reason, details ->
                                        mainViewModel.submitReport(ReportTargetType.DESTINATION.name, spot.id, reason, details)
                                    },
                                    onOpenAdminReview = if (authUser?.isBootstrappedAdmin == true) {
                                        { navController.navigate(IdamRoute.AdminDestinationReview(spot.id)) }
                                    } else null
                                )
                            }
                        }

                        composable<IdamRoute.DestinationGallery> { entry ->
                            val args = entry.toRoute<IdamRoute.DestinationGallery>()
                            allDestinations.firstOrNull { it.id == args.spotId }?.let { spot ->
                                DestinationGalleryScreen(spot = spot, onBack = { navController.popBackStack() })
                            }
                        }

                        composable<IdamRoute.Reviews> { entry ->
                            val args = entry.toRoute<IdamRoute.Reviews>()
                            allDestinations.firstOrNull { it.id == args.spotId }?.let { spot ->
                                val detailVm: DestinationDetailViewModel = viewModel(
                                    key = "reviews_${spot.id}_${authUser?.uid ?: "guest"}",
                                    factory = object : ViewModelProvider.Factory {
                                        @Suppress("UNCHECKED_CAST")
                                        override fun <T : ViewModel> create(modelClass: Class<T>): T =
                                            DestinationDetailViewModel(spot.id, mainViewModel.repository) as T
                                    }
                                )
                                ReviewsScreen(
                                    spot = spot,
                                    authUser = authUser,
                                    viewModel = detailVm,
                                    onBack = { navController.popBackStack() },
                                    onSignInSuccess = { mainViewModel.showMessage("Signed in!") },
                                    onError = { mainViewModel.showMessage(it) },
                                    onReportReview = { revId ->
                                        mainViewModel.submitReport(ReportTargetType.REVIEW.name, revId, "Reported review", null)
                                    }
                                )
                            }
                        }

                        composable<IdamRoute.QuestionsAnswers> { entry ->
                            val args = entry.toRoute<IdamRoute.QuestionsAnswers>()
                            allDestinations.firstOrNull { it.id == args.spotId }?.let { spot ->
                                val detailVm: DestinationDetailViewModel = viewModel(
                                    key = "qa_${spot.id}_${authUser?.uid ?: "guest"}",
                                    factory = object : ViewModelProvider.Factory {
                                        @Suppress("UNCHECKED_CAST")
                                        override fun <T : ViewModel> create(modelClass: Class<T>): T =
                                            DestinationDetailViewModel(spot.id, mainViewModel.repository) as T
                                    }
                                )
                                QuestionsAnswersScreen(
                                    spot = spot,
                                    authUser = authUser,
                                    viewModel = detailVm,
                                    onBack = { navController.popBackStack() },
                                    onSignInSuccess = { mainViewModel.showMessage("Signed in!") },
                                    onError = { mainViewModel.showMessage(it) }
                                )
                            }
                        }

                        composable<IdamRoute.CommunityFeed> {
                            CommunityFeedScreen(
                                authUser = authUser,
                                posts = communityPosts,
                                onBack = { navController.popBackStack() },
                                onCreatePost = { navController.navigate(IdamRoute.CreateCommunityPost()) },
                                onPostClick = { post -> navController.navigate(IdamRoute.CommunityPostDetail(post.id)) },
                                onSignInSuccess = { mainViewModel.showMessage("Signed in!") },
                                onError = { mainViewModel.showMessage(it) }
                            )
                        }

                        composable<IdamRoute.CommunityPostDetail> { entry ->
                            val args = entry.toRoute<IdamRoute.CommunityPostDetail>()
                            communityPosts.firstOrNull { it.id == args.postId }?.let { post ->
                                CommunityPostDetailScreen(
                                    post = post,
                                    onBack = { navController.popBackStack() },
                                    onOpenSpot = { sId -> navController.navigate(IdamRoute.DestinationDetail(sId)) },
                                    onReportPost = { pId ->
                                        mainViewModel.submitReport(ReportTargetType.COMMUNITY_POST.name, pId, "Reported post", null)
                                    }
                                )
                            }
                        }

                        composable<IdamRoute.CreateCommunityPost> { entry ->
                            val args = entry.toRoute<IdamRoute.CreateCommunityPost>()
                            CreateCommunityPostScreen(
                                spots = publishedSpots,
                                preselectedSpotId = args.spotId,
                                onBack = { navController.popBackStack() },
                                onPublish = { d, title, body, type, sId, sName, done ->
                                    mainViewModel.createCommunityPost(d, title, body, type, sId, sName, done)
                                }
                            )
                        }

                        composable<IdamRoute.AddDestination> {
                            AddDestinationScreen(
                                authUser = authUser,
                                districts = districts,
                                userLocation = userLocation,
                                onBack = { navController.popBackStack() },
                                onRequestLocation = { mainViewModel.refreshLocation() },
                                onSignInSuccess = { mainViewModel.showMessage("Signed in!") },
                                onError = { mainViewModel.showMessage(it) },
                                onSubmit = { n, d, c, desc, loc, lat, lng, src, acc, done ->
                                    mainViewModel.submitNewDestination(n, d, c, desc, loc, lat, lng, src, acc, done)
                                }
                            )
                        }

                        composable<IdamRoute.SubmissionStatus> {
                            SubmissionStatusScreen(
                                authUser = authUser,
                                submissions = mySubmissions,
                                onBack = { navController.popBackStack() },
                                onAddDestination = { navController.navigate(IdamRoute.AddDestination) }
                            )
                        }

                        composable<IdamRoute.Saved> {
                            SavedDestinationsScreen(
                                allPublishedSpots = publishedSpots,
                                savedSpotIds = savedSpotIds,
                                recentlyViewedSpots = recentlyViewed,
                                collectionsCount = collections.size,
                                tripsCount = trips.size,
                                userLocation = userLocation,
                                onOpenCollections = { navController.navigate(IdamRoute.Collections) },
                                onOpenTrips = { navController.navigate(IdamRoute.TripPlanner) },
                                onOpenExplore = { navigateTopLevel(IdamRoute.Explore()) },
                                onSpotClick = { spot -> navController.navigate(IdamRoute.DestinationDetail(spot.id)) },
                                onToggleSave = { spot -> mainViewModel.toggleSaveSpot(spot) }
                            )
                        }

                        composable<IdamRoute.Collections> {
                            CollectionsScreen(
                                collections = collections,
                                onBack = { navController.popBackStack() },
                                onCreateCollection = { navController.navigate(IdamRoute.CreateCollection()) },
                                onOpenCollection = { id -> navController.navigate(IdamRoute.CollectionDetail(id)) },
                                onDeleteCollection = { id -> mainViewModel.deleteCollection(id) }
                            )
                        }

                        composable<IdamRoute.CreateCollection> { entry ->
                            val args = entry.toRoute<IdamRoute.CreateCollection>()
                            val existing = collections.firstOrNull { it.id == args.collectionId }
                            CreateCollectionScreen(
                                existing = existing,
                                onBack = { navController.popBackStack() },
                                onSave = { id, title, desc, spotIds, vis ->
                                    mainViewModel.saveCollection(id, title, desc, spotIds, vis)
                                }
                            )
                        }

                        composable<IdamRoute.CollectionDetail> { entry ->
                            val args = entry.toRoute<IdamRoute.CollectionDetail>()
                            val col = collections.firstOrNull { it.id == args.collectionId }
                            CollectionDetailScreen(
                                collection = col,
                                allSpots = publishedSpots,
                                savedSpotIds = savedSpotIds,
                                userLocation = userLocation,
                                onBack = { navController.popBackStack() },
                                onEdit = { col?.let { navController.navigate(IdamRoute.CreateCollection(it.id)) } },
                                onSpotClick = { spot -> navController.navigate(IdamRoute.DestinationDetail(spot.id)) },
                                onToggleSave = { spot -> mainViewModel.toggleSaveSpot(spot) }
                            )
                        }

                        composable<IdamRoute.TripPlanner> {
                            TripPlannerScreen(
                                trips = trips,
                                onBack = { navController.popBackStack() },
                                onCreateTrip = { title, start, end, notes ->
                                    mainViewModel.saveTrip(null, title, start, end, notes, emptyList())
                                },
                                onOpenTrip = { id -> navController.navigate(IdamRoute.TripDetails(id)) },
                                onDeleteTrip = { id -> mainViewModel.deleteTrip(id) }
                            )
                        }

                        composable<IdamRoute.TripDetails> { entry ->
                            val args = entry.toRoute<IdamRoute.TripDetails>()
                            val trip = trips.firstOrNull { it.id == args.tripId }
                            TripDetailsScreen(
                                trip = trip,
                                allSpots = publishedSpots,
                                onBack = { navController.popBackStack() },
                                onUpdateTrip = { updated ->
                                    mainViewModel.saveTrip(updated.id, updated.title, updated.startDate, updated.endDate, updated.notes, updated.spotIds)
                                },
                                onSpotClick = { spot -> navController.navigate(IdamRoute.DestinationDetail(spot.id)) }
                            )
                        }

                        composable<IdamRoute.Notifications> {
                            NotificationsScreen(
                                authUser = authUser,
                                notifications = notifications,
                                onBack = { navController.popBackStack() },
                                onMarkRead = { id -> mainViewModel.markNotificationRead(id) }
                            )
                        }

                        composable<IdamRoute.AiDiscovery> {
                            val aiVm: AiDiscoveryViewModel = viewModel(
                                factory = object : ViewModelProvider.Factory {
                                    @Suppress("UNCHECKED_CAST")
                                    override fun <T : ViewModel> create(modelClass: Class<T>): T =
                                        AiDiscoveryViewModel(mainViewModel.repository) as T
                                }
                            )
                            AiDiscoveryScreen(
                                viewModel = aiVm,
                                publishedSpots = publishedSpots,
                                onBack = { navController.popBackStack() },
                                onOpenSpotById = { spotId ->
                                    if (allDestinations.any { it.id == spotId }) {
                                        navController.navigate(IdamRoute.DestinationDetail(spotId))
                                    }
                                }
                            )
                        }

                        composable<IdamRoute.Profile> {
                            ProfileScreen(
                                authUser = authUser,
                                userProfile = userProfile,
                                preferences = preferences,
                                savedCount = savedSpotIds.size,
                                collectionsCount = collections.size,
                                tripsCount = trips.size,
                                onEditProfile = { navController.navigate(IdamRoute.EditProfile) },
                                onOpenSettings = { navController.navigate(IdamRoute.Settings) },
                                onOpenSubmissions = { navController.navigate(IdamRoute.SubmissionStatus) },
                                onAddDestination = { navController.navigate(IdamRoute.AddDestination) },
                                onOpenTrips = { navController.navigate(IdamRoute.TripPlanner) },
                                onOpenCommunity = { navController.navigate(IdamRoute.CommunityFeed) },
                                onOpenAiDiscovery = { navController.navigate(IdamRoute.AiDiscovery) },
                                onOpenNotifications = { navController.navigate(IdamRoute.Notifications) },
                                onOpenAdminModeration = { navController.navigate(IdamRoute.AdminModeration) },
                                onAuthSuccess = { mainViewModel.showMessage("Signed in with Google!") },
                                onAuthError = { mainViewModel.showMessage(it) }
                            )
                        }

                        composable<IdamRoute.EditProfile> {
                            EditProfileScreen(
                                authUser = authUser,
                                userProfile = userProfile,
                                preferences = preferences,
                                onBack = { navController.popBackStack() },
                                onSave = { name, bio, interests, notif, done ->
                                    mainViewModel.updateProfile(name, bio, interests, notif, done)
                                }
                            )
                        }

                        composable<IdamRoute.Settings> {
                            SettingsScreen(
                                preferences = preferences,
                                onBack = { navController.popBackStack() },
                                onOpenLanguage = { navController.navigate(IdamRoute.LanguageSelection) },
                                onOpenTheme = { navController.navigate(IdamRoute.ThemeSelection) },
                                onToggleNotifications = { mainViewModel.setNotificationsEnabled(it) }
                            )
                        }

                        composable<IdamRoute.LanguageSelection> {
                            LanguageSelectionScreen(
                                currentLanguage = preferences.languageCode,
                                onBack = { navController.popBackStack() },
                                onSelectLanguage = { lang -> mainViewModel.setLanguage(lang) }
                            )
                        }

                        composable<IdamRoute.ThemeSelection> {
                            ThemeSelectionScreen(
                                currentTheme = preferences.themeMode,
                                onBack = { navController.popBackStack() },
                                onSelectTheme = { mode -> mainViewModel.setThemeMode(mode) }
                            )
                        }

                        composable<IdamRoute.AdminModeration> {
                            val modVm: ModerationViewModel = viewModel(
                                key = "mod_${authUser?.uid ?: "none"}",
                                factory = object : ViewModelProvider.Factory {
                                    @Suppress("UNCHECKED_CAST")
                                    override fun <T : ViewModel> create(modelClass: Class<T>): T =
                                        ModerationViewModel(mainViewModel.repository) as T
                                }
                            )
                            val modMsg by modVm.statusMessage.collectAsStateWithLifecycle()
                            LaunchedEffect(modMsg) {
                                modMsg?.let {
                                    mainViewModel.showMessage(it)
                                    modVm.clearStatusMessage()
                                }
                            }
                            AdminModerationScreen(
                                viewModel = modVm,
                                researchLeads = researchLeads,
                                districts = districts,
                                onBack = { navController.popBackStack() },
                                onOpenDestinationReview = { id -> navController.navigate(IdamRoute.AdminDestinationReview(id)) },
                                onOpenSubmissionReview = { id -> navController.navigate(IdamRoute.AdminSubmissionReview(id)) }
                            )
                        }

                        composable<IdamRoute.AdminDestinationReview> { entry ->
                            val args = entry.toRoute<IdamRoute.AdminDestinationReview>()
                            val modVm: ModerationViewModel = viewModel(
                                key = "mod_${authUser?.uid ?: "none"}",
                                factory = object : ViewModelProvider.Factory {
                                    @Suppress("UNCHECKED_CAST")
                                    override fun <T : ViewModel> create(modelClass: Class<T>): T =
                                        ModerationViewModel(mainViewModel.repository) as T
                                }
                            )
                            AdminDestinationReviewScreen(
                                spot = allDestinations.firstOrNull { it.id == args.spotId },
                                viewModel = modVm,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable<IdamRoute.AdminSubmissionReview> { entry ->
                            val args = entry.toRoute<IdamRoute.AdminSubmissionReview>()
                            val modVm: ModerationViewModel = viewModel(
                                key = "mod_${authUser?.uid ?: "none"}",
                                factory = object : ViewModelProvider.Factory {
                                    @Suppress("UNCHECKED_CAST")
                                    override fun <T : ViewModel> create(modelClass: Class<T>): T =
                                        ModerationViewModel(mainViewModel.repository) as T
                                }
                            )
                            val subs by modVm.submissions.collectAsStateWithLifecycle()
                            AdminSubmissionReviewScreen(
                                submission = subs.firstOrNull { it.id == args.submissionId },
                                viewModel = modVm,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }

        previewSpot?.let { spot ->
            DestinationPreviewSheet(
                spot = spot,
                isSaved = savedSpotIds.contains(spot.id),
                onDismiss = { mainViewModel.showPreview(null) },
                onOpenFullDetail = {
                    mainViewModel.showPreview(null)
                    navController.navigate(IdamRoute.DestinationDetail(spot.id))
                },
                onToggleSave = { mainViewModel.toggleSaveSpot(spot) },
                onOpenMap = {
                    mainViewModel.showPreview(null)
                    navController.navigate(IdamRoute.Map(focusSpotId = spot.id))
                }
            )
        }

        guestMigrationPrompt?.let { summary ->
            GuestMigrationDialog(
                summary = summary,
                onMigrate = { mainViewModel.migrateGuestData() },
                onDismiss = { mainViewModel.dismissGuestMigration() }
            )
        }
    }
}
