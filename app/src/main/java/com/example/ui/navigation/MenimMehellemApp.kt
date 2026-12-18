package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppStrings
import com.example.core.location.ConnectivityObserver
import com.example.core.location.LocationHelper
import com.example.data.local.AppDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.model.ChatChannel
import com.example.data.model.PostType
import com.example.data.remote.NeighborhoodRepository
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AgenciesScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatThreadScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.CreateReportScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PostDetailScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReportDetailScreen
import com.example.ui.screens.ReportsListScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.MenimMehellemTheme
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class PrimarySection {
  HOME,
  MAP,
  COMMUNITY,
  REPORTS,
  MESSAGES,
  NOTIFICATIONS,
  PROFILE,
}

sealed interface SubRoute {
  data object None : SubRoute
  data object CreateReport : SubRoute
  data class ReportDetail(val reportId: String) : SubRoute
  data class PostDetail(val postId: String) : SubRoute
  data class ChatThread(val channel: ChatChannel) : SubRoute
  data object Agencies : SubRoute
  data object AdminPanel : SubRoute
  data object Search : SubRoute
}

@Composable
fun MenimMehellemApp() {
  val context = LocalContext.current
  val prefsRepo = remember { UserPreferencesRepository(context) }
  val settings by prefsRepo.settingsFlow.collectAsStateWithLifecycle(initialValue = com.example.data.local.UserSettingsSnapshot())
  val scope = rememberCoroutineScope()

  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  val appStrings = remember(settings.language) { AppStrings.forLanguage(settings.language) }

  CompositionLocalProvider(LocalAppStrings provides appStrings) {
    MenimMehellemTheme(themePreference = settings.themeMode) {
      if (!settings.onboardingDone) {
        OnboardingScreen(
          currentLanguage = settings.language,
          onSelectLanguage = { lang -> scope.launch { prefsRepo.setLanguage(lang) } },
          onFinishOnboarding = { scope.launch { prefsRepo.setOnboardingDone(true) } },
        )
      } else if (currentUser == null) {
        AuthScreen(
          currentLanguage = settings.language,
          onSelectLanguage = { lang -> scope.launch { prefsRepo.setLanguage(lang) } },
          onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        )
      } else {
        val uid = currentUser!!.uid
        key(uid) {
          val vm: MainViewModel =
            viewModel(
              key = uid,
              factory =
                viewModelFactory {
                  initializer {
                    val app =
                      checkNotNull(this[APPLICATION_KEY]) {
                        "APPLICATION_KEY missing from CreationExtras"
                      }
                    val db =
                      FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                    val offlineDao = AppDatabase.getInstance(app).offlineDao()
                    val repo = NeighborhoodRepository(db = db, offlineDao = offlineDao)
                    MainViewModel(
                      repository = repo,
                      prefs = UserPreferencesRepository(app),
                      connectivity = ConnectivityObserver(app),
                      locationHelper = LocationHelper(app),
                      currentUserId = uid,
                    )
                  }
                },
            )
          AuthenticatedShell(viewModel = vm)
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedShell(viewModel: MainViewModel) {
  val strings = LocalAppStrings.current
  val scope = rememberCoroutineScope()
  val snackbarHostState = remember { SnackbarHostState() }

  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
  val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
  val banner by viewModel.actionBanner.collectAsStateWithLifecycle()

  val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
  val privateInfoState by viewModel.privateInfo.collectAsStateWithLifecycle()
  val publicReportsState by viewModel.publicReports.collectAsStateWithLifecycle()
  val myReportsState by viewModel.myReports.collectAsStateWithLifecycle()
  val postsState by viewModel.publicPosts.collectAsStateWithLifecycle()
  val channelsState by viewModel.channels.collectAsStateWithLifecycle()
  val notificationsState by viewModel.notifications.collectAsStateWithLifecycle()
  val agenciesState by viewModel.agencies.collectAsStateWithLifecycle()
  val auditLogsState by viewModel.auditLogs.collectAsStateWithLifecycle()
  val drafts by viewModel.offlineDrafts.collectAsStateWithLifecycle()
  val pendingActions by viewModel.pendingActions.collectAsStateWithLifecycle()

  var activeSection by remember { mutableStateOf(PrimarySection.HOME) }
  var subRoute by remember { mutableStateOf<SubRoute>(SubRoute.None) }
  var communityInitialFilter by remember { mutableStateOf<PostType?>(null) }
  val drawerState = rememberDrawerState(DrawerValue.Closed)

  LaunchedEffect(banner) {
    if (banner != null) {
      snackbarHostState.showSnackbar(banner!!)
      viewModel.clearBanner()
    }
  }

  // Handle back button cleanly when inside any sub-route or non-home section
  BackHandler(enabled = subRoute !is SubRoute.None || activeSection != PrimarySection.HOME) {
    if (subRoute !is SubRoute.None) {
      subRoute = SubRoute.None
    } else {
      activeSection = PrimarySection.HOME
    }
  }

  val unreadNotifCount =
    (notificationsState as? UiState.Success)?.data?.count { !it.read } ?: 0
  val allReports = (publicReportsState as? UiState.Success)?.data.orEmpty()
  val allPosts = (postsState as? UiState.Success)?.data.orEmpty()
  val allAudits = (auditLogsState as? UiState.Success)?.data.orEmpty()
  val profile = (profileState as? UiState.Success)?.data

  val navItems: List<Triple<PrimarySection, String, ImageVector>> =
    listOf(
      Triple(PrimarySection.HOME, strings.navHome, Icons.Filled.Home),
      Triple(PrimarySection.MAP, strings.navMap, Icons.Filled.Map),
      Triple(PrimarySection.COMMUNITY, strings.navCommunity, Icons.Filled.Campaign),
      Triple(PrimarySection.REPORTS, strings.navReports, Icons.Filled.Report),
      Triple(PrimarySection.MESSAGES, strings.navMessages, Icons.Filled.Forum),
      Triple(PrimarySection.NOTIFICATIONS, strings.navNotifications, Icons.Filled.Notifications),
      Triple(PrimarySection.PROFILE, strings.navProfile, Icons.Filled.Person),
    )

  val openSection: (PrimarySection) -> Unit = { sec ->
    subRoute = SubRoute.None
    if (sec != PrimarySection.COMMUNITY) communityInitialFilter = null
    activeSection = sec
    scope.launch { drawerState.close() }
  }

  @Composable
  fun MainScaffoldBody(showDrawerButton: Boolean, showBottomBar: Boolean) {
    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      topBar = {
        if (subRoute is SubRoute.None) {
          TopAppBar(
            title = {
              Text(
                text = navItems.first { it.first == activeSection }.second,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
            navigationIcon = {
              if (showDrawerButton) {
                IconButton(
                  onClick = { scope.launch { drawerState.open() } },
                  modifier = Modifier.testTag("open_expanded_menu_btn"),
                ) {
                  Icon(Icons.Filled.Menu, contentDescription = strings.appName)
                }
              }
            },
            actions = {
              IconButton(
                onClick = { subRoute = SubRoute.Search },
                modifier = Modifier.testTag("topbar_search_btn"),
              ) {
                Icon(Icons.Filled.Search, contentDescription = strings.navSearch)
              }
              IconButton(
                onClick = { openSection(PrimarySection.NOTIFICATIONS) },
                modifier = Modifier.testTag("topbar_notifications_btn"),
              ) {
                BadgedBox(
                  badge = {
                    if (unreadNotifCount > 0) {
                      Badge { Text(unreadNotifCount.toString()) }
                    }
                  }
                ) {
                  Icon(Icons.Filled.Notifications, contentDescription = strings.navNotifications)
                }
              }
              IconButton(
                onClick = { openSection(PrimarySection.PROFILE) },
                modifier = Modifier.testTag("topbar_profile_btn"),
              ) {
                Icon(Icons.Filled.Person, contentDescription = strings.navProfile)
              }
            },
          )
        }
      },
      floatingActionButton = {
        if (subRoute is SubRoute.None) {
          ExtendedFloatingActionButton(
            onClick = { subRoute = SubRoute.CreateReport },
            icon = { Icon(Icons.Filled.Add, contentDescription = null) },
            text = { Text(strings.newReportCta) },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.testTag("fab_new_report"),
          )
        }
      },
      bottomBar = {
        if (showBottomBar && subRoute is SubRoute.None) {
          NavigationBar {
            navItems.take(5).forEach { (sec, label, icon) ->
              NavigationBarItem(
                selected = activeSection == sec,
                onClick = { openSection(sec) },
                icon = { Icon(icon, contentDescription = label) },
                label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.testTag("bottom_nav_${sec.name.lowercase()}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      androidx.compose.foundation.layout.Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding)
      ) {
        when (val route = subRoute) {
          is SubRoute.CreateReport -> {
            CreateReportScreen(
              existingReports = allReports,
              settings = settings,
              onDetectGps = { viewModel.detectGps() },
              onSubmit = { title, desc, cat, urg, city, dist, sett, neigh, addr, lat, lon, approx, anon, photo, draftOnly, onDone ->
                viewModel.submitReport(
                  title, desc, cat, urg, city, dist, sett, neigh, addr, lat, lon, approx, anon, photo, draftOnly, onDone
                )
              },
              onOpenExistingReport = { id -> subRoute = SubRoute.ReportDetail(id) },
              onBack = { subRoute = SubRoute.None },
            )
          }
          is SubRoute.ReportDetail -> {
            val report =
              allReports.firstOrNull { it.id == route.reportId }
                ?: (myReportsState as? UiState.Success)?.data?.firstOrNull { it.id == route.reportId }
            ReportDetailScreen(
              report = report,
              currentUserId = viewModel.currentUserId,
              profile = profile,
              language = settings.language,
              historyFlow = viewModel.observeReportHistory(route.reportId),
              onUpvote = { viewModel.upvoteReport(it) },
              onConfirmResolution = { id, ok -> viewModel.confirmResolution(id, ok) },
              onAdminChangeStatus = { id, from, to, note ->
                viewModel.adminUpdateReportStatus(id, from, to, note) { res ->
                  res.onFailure { viewModel.setBanner(it.localizedMessage ?: "Status error") }
                }
              },
              onBack = { subRoute = SubRoute.None },
            )
          }
          is SubRoute.PostDetail -> {
            val post = allPosts.firstOrNull { it.id == route.postId }
            PostDetailScreen(
              post = post,
              language = settings.language,
              commentsFlow = viewModel.observePostComments(route.postId),
              onLike = { viewModel.likePost(it) },
              onVotePoll = { id, optA -> viewModel.votePoll(id, optA) },
              onAddComment = { id, text, cb -> viewModel.addComment(id, text, cb) },
              onBack = { subRoute = SubRoute.None },
            )
          }
          is SubRoute.ChatThread -> {
            ChatThreadScreen(
              channel = route.channel,
              currentUserId = viewModel.currentUserId,
              messagesFlow = viewModel.observeChannelMessages(route.channel),
              onSendMessage = { txt, reply, cb -> viewModel.sendMessage(route.channel, txt, reply, cb) },
              onEditMessage = { msgId, newTxt -> viewModel.editMessage(route.channel.id, msgId, newTxt) },
              onDeleteMessage = { msgId -> viewModel.deleteMessage(route.channel.id, msgId) },
              onBack = { subRoute = SubRoute.None },
            )
          }
          is SubRoute.Agencies -> {
            AgenciesScreen(agenciesState = agenciesState, onBack = { subRoute = SubRoute.None })
          }
          is SubRoute.AdminPanel -> {
            AdminPanelScreen(
              reports = allReports,
              posts = allPosts,
              auditLogs = allAudits,
              language = settings.language,
              onOpenReport = { id -> subRoute = SubRoute.ReportDetail(id) },
              onBack = { subRoute = SubRoute.None },
            )
          }
          is SubRoute.Search -> {
            SearchScreen(
              reports = allReports,
              posts = allPosts,
              language = settings.language,
              onOpenReport = { id -> subRoute = SubRoute.ReportDetail(id) },
              onOpenPost = { id -> subRoute = SubRoute.PostDetail(id) },
              onBack = { subRoute = SubRoute.None },
            )
          }
          is SubRoute.None -> {
            when (activeSection) {
              PrimarySection.HOME -> {
                HomeScreen(
                  profileState = profileState,
                  reportsState = publicReportsState,
                  postsState = postsState,
                  drafts = drafts,
                  pendingActions = pendingActions,
                  settings = settings,
                  isOnline = isOnline,
                  isSyncing = isSyncing,
                  onSyncNow = { viewModel.syncPendingQueue() },
                  onOpenReport = { id -> subRoute = SubRoute.ReportDetail(id) },
                  onOpenCreateReport = { subRoute = SubRoute.CreateReport },
                  onOpenLostAndFound = {
                    communityInitialFilter = PostType.LOST_FOUND
                    activeSection = PrimarySection.COMMUNITY
                  },
                  onOpenEvents = {
                    communityInitialFilter = PostType.EVENT
                    activeSection = PrimarySection.COMMUNITY
                  },
                  onOpenAgencies = { subRoute = SubRoute.Agencies },
                  onOpenAdmin = { subRoute = SubRoute.AdminPanel },
                  onOpenSearch = { subRoute = SubRoute.Search },
                  onOpenLocationPicker = { activeSection = PrimarySection.PROFILE },
                  onUpvoteReport = { viewModel.upvoteReport(it) },
                )
              }
              PrimarySection.MAP -> {
                MapScreen(
                  reportsState = publicReportsState,
                  language = settings.language,
                  mapProvider = settings.mapProvider,
                  onSelectMapProvider = { viewModel.setMapProvider(it) },
                  onOpenReport = { id -> subRoute = SubRoute.ReportDetail(id) },
                  onCreateReportHere = { subRoute = SubRoute.CreateReport },
                  onUpvoteReport = { viewModel.upvoteReport(it) },
                )
              }
              PrimarySection.COMMUNITY -> {
                CommunityScreen(
                  postsState = postsState,
                  settings = settings,
                  initialTypeFilter = communityInitialFilter,
                  onLikePost = { viewModel.likePost(it) },
                  onVotePoll = { id, optA -> viewModel.votePoll(id, optA) },
                  onOpenPost = { id -> subRoute = SubRoute.PostDetail(id) },
                  onCreatePost = { title, body, type, postScope, city, dist, neigh, photo, lf, date, optA, optB, cb ->
                    viewModel.createPost(title, body, type, postScope, city, dist, neigh, photo, lf, date, optA, optB, cb)
                  },
                )
              }
              PrimarySection.REPORTS -> {
                ReportsListScreen(
                  publicReportsState = publicReportsState,
                  myReportsState = myReportsState,
                  drafts = drafts,
                  language = settings.language,
                  onOpenReport = { id -> subRoute = SubRoute.ReportDetail(id) },
                  onOpenCreateReport = { subRoute = SubRoute.CreateReport },
                  onUpvoteReport = { viewModel.upvoteReport(it) },
                  onDeleteDraft = { viewModel.deleteDraft(it) },
                  onSyncDrafts = { viewModel.syncPendingQueue() },
                )
              }
              PrimarySection.MESSAGES -> {
                MessagesScreen(
                  channelsState = channelsState,
                  settings = settings,
                  onOpenChannel = { ch -> subRoute = SubRoute.ChatThread(ch) },
                  onCreateChannel = { title, type, priv, city, neigh, cb ->
                    viewModel.createChannel(title, type, priv, city, neigh, cb)
                  },
                )
              }
              PrimarySection.NOTIFICATIONS -> {
                NotificationsScreen(
                  notificationsState = notificationsState,
                  privateInfoState = privateInfoState,
                  onMarkRead = { viewModel.markNotificationRead(it) },
                  onMarkAllRead = { viewModel.markAllNotificationsRead(it) },
                  onUpdateChannelPrefs = { push, sms, email, inApp ->
                    val priv = (privateInfoState as? UiState.Success)?.data
                    viewModel.updatePrivateSettings(
                      phone = priv?.phone,
                      streetAddress = priv?.streetAddress,
                      pushEnabled = push,
                      smsEnabled = sms,
                      emailNotifEnabled = email,
                      inAppEnabled = inApp,
                      locationPrecision = priv?.locationPrecision ?: "APPROXIMATE",
                    ) {}
                  },
                )
              }
              PrimarySection.PROFILE -> {
                ProfileScreen(
                  profileState = profileState,
                  privateInfoState = privateInfoState,
                  settings = settings,
                  onSaveProfile = { dName, uName, city, dist, sett, neigh, lang, theme, cb ->
                    viewModel.updateProfile(dName, uName, city, dist, sett, neigh, lang, theme, cb)
                  },
                  onSavePrivateInfo = { phone, addr, precision, cb ->
                    val priv = (privateInfoState as? UiState.Success)?.data
                    viewModel.updatePrivateSettings(
                      phone = phone,
                      streetAddress = addr,
                      pushEnabled = priv?.pushEnabled ?: true,
                      smsEnabled = priv?.smsEnabled ?: false,
                      emailNotifEnabled = priv?.emailNotifEnabled ?: true,
                      inAppEnabled = priv?.inAppEnabled ?: true,
                      locationPrecision = precision,
                      onDone = cb,
                    )
                  },
                  onSetLanguage = { viewModel.setLanguage(it) },
                  onSetThemeMode = { viewModel.setThemeMode(it) },
                  onSetTerritory = { c, d, n -> viewModel.setTerritory(c, d, n) },
                  onDeleteAccountData = { viewModel.deleteOwnAccountData {} },
                )
              }
            }
          }
        }
      }
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isExpanded = maxWidth >= 840.dp
    val isMedium = maxWidth >= 600.dp && maxWidth < 840.dp

    if (isExpanded) {
      // Canonical Expanded Navigation Drawer on wide screens
      PermanentNavigationDrawer(
        drawerContent = {
          PermanentDrawerSheet(modifier = Modifier.width(260.dp)) {
            Spacer(Modifier.height(16.dp))
            Text(
              text = strings.appName,
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            navItems.forEach { (sec, label, icon) ->
              NavigationDrawerItem(
                label = { Text(label) },
                selected = activeSection == sec && subRoute is SubRoute.None,
                onClick = { openSection(sec) },
                icon = { Icon(icon, contentDescription = null) },
                modifier = Modifier.padding(horizontal = 12.dp),
              )
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            NavigationDrawerItem(
              label = { Text(strings.officialAgenciesTitle) },
              selected = subRoute is SubRoute.Agencies,
              onClick = { subRoute = SubRoute.Agencies },
              icon = { Icon(Icons.Filled.AccountBalance, contentDescription = null) },
              modifier = Modifier.padding(horizontal = 12.dp),
            )
            NavigationDrawerItem(
              label = { Text(strings.analyticsAdminTitle) },
              selected = subRoute is SubRoute.AdminPanel,
              onClick = { subRoute = SubRoute.AdminPanel },
              icon = { Icon(Icons.Filled.Analytics, contentDescription = null) },
              modifier = Modifier.padding(horizontal = 12.dp),
            )
          }
        }
      ) {
        MainScaffoldBody(showDrawerButton = false, showBottomBar = false)
      }
    } else if (isMedium) {
      // NavigationRail on Medium foldables / tablets
      Row(modifier = Modifier.fillMaxSize()) {
        NavigationRail {
          Spacer(Modifier.height(12.dp))
          navItems.forEach { (sec, label, icon) ->
            NavigationRailItem(
              selected = activeSection == sec && subRoute is SubRoute.None,
              onClick = { openSection(sec) },
              icon = { Icon(icon, contentDescription = label) },
              label = { Text(label, maxLines = 1) },
            )
          }
        }
        MainScaffoldBody(showDrawerButton = false, showBottomBar = false)
      }
    } else {
      // Compact Phone: Expanded ModalNavigationDrawer + 5-item NavigationBar
      ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
          ModalDrawerSheet(modifier = Modifier.widthIn(max = 300.dp)) {
            Spacer(Modifier.height(16.dp))
            Text(
              text = strings.appName,
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
            Text(
              text = strings.slogan,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            navItems.forEach { (sec, label, icon) ->
              NavigationDrawerItem(
                label = { Text(label) },
                selected = activeSection == sec && subRoute is SubRoute.None,
                onClick = { openSection(sec) },
                icon = { Icon(icon, contentDescription = null) },
                modifier = Modifier.padding(horizontal = 12.dp),
              )
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            NavigationDrawerItem(
              label = { Text(strings.officialAgenciesTitle) },
              selected = subRoute is SubRoute.Agencies,
              onClick = {
                subRoute = SubRoute.Agencies
                scope.launch { drawerState.close() }
              },
              icon = { Icon(Icons.Filled.AccountBalance, contentDescription = null) },
              modifier = Modifier.padding(horizontal = 12.dp),
            )
            NavigationDrawerItem(
              label = { Text(strings.analyticsAdminTitle) },
              selected = subRoute is SubRoute.AdminPanel,
              onClick = {
                subRoute = SubRoute.AdminPanel
                scope.launch { drawerState.close() }
              },
              icon = { Icon(Icons.Filled.Analytics, contentDescription = null) },
              modifier = Modifier.padding(horizontal = 12.dp),
            )
          }
        },
      ) {
        MainScaffoldBody(showDrawerButton = true, showBottomBar = true)
      }
    }
  }
}
