package dev.betterdsget.ui

import android.os.SystemClock
import androidx.activity.compose.LocalActivity
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import dev.betterdsget.BetterDSGetApplication
import dev.betterdsget.R
import dev.betterdsget.data.AppPreferences
import dev.betterdsget.data.LockTimeout
import dev.betterdsget.data.Profile
import dev.betterdsget.data.shouldRelock
import dev.betterdsget.data.toRecentDownloads
import dev.betterdsget.di.AppContainer
import dev.betterdsget.ui.browser.BrowserKey
import dev.betterdsget.ui.bt.BtSearchKey
import dev.betterdsget.ui.bt.BtSearchScreen
import dev.betterdsget.ui.bt.BtSearchViewModel
import dev.betterdsget.ui.browser.BrowserScreen
import dev.betterdsget.ui.browser.BrowserState
import dev.betterdsget.ui.lock.LockScreen
import dev.betterdsget.ui.login.LoginKey
import dev.betterdsget.ui.login.LoginScreen
import dev.betterdsget.ui.rss.RssFeedConfigKey
import dev.betterdsget.ui.rss.RssFeedConfigScreen
import dev.betterdsget.ui.rss.RssItemsKey
import dev.betterdsget.ui.rss.RssItemsScreen
import dev.betterdsget.ui.rss.RssItemsViewModel
import dev.betterdsget.ui.rss.RssKey
import dev.betterdsget.ui.rss.RssScreen
import dev.betterdsget.ui.rss.RssViewModel
import dev.betterdsget.ui.settings.ServerSettingsScreen
import dev.betterdsget.ui.settings.ServerSettingsViewModel
import dev.betterdsget.ui.settings.SettingsScreen
import dev.betterdsget.ui.tasks.CreateTaskKey
import dev.betterdsget.ui.tasks.CreateTaskScreen
import dev.betterdsget.ui.tasks.PendingUpload
import dev.betterdsget.ui.tasks.TaskDetailKey
import dev.betterdsget.ui.tasks.TaskDetailPlaceholder
import dev.betterdsget.ui.tasks.TaskDetailScreen
import dev.betterdsget.ui.tasks.TasksKey
import dev.betterdsget.ui.tasks.TasksScreen
import dev.betterdsget.ui.tasks.TasksViewModel
import dev.betterdsget.widget.RecentDownloadsWidget
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
data object SettingsKey : NavKey

@Serializable
data object ServerSettingsKey : NavKey

private sealed interface ProfileState {
    data object Loading : ProfileState
    data class Ready(val profile: Profile?) : ProfileState
}

@Composable
fun BetterDSGetRoot(
    initialTaskId: String? = null,
    initialLink: String? = null,
    initialFile: PendingUpload? = null,
) {
    val container = (LocalContext.current.applicationContext as BetterDSGetApplication).container
    val state by remember(container) {
        container.profileStore.profile.map { ProfileState.Ready(it) as ProfileState }
    }.collectAsStateWithLifecycle(initialValue = ProfileState.Loading)

    val profiles by remember(container) { container.profileStore.profiles }
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val activeId by remember(container) { container.profileStore.activeId }
        .collectAsStateWithLifecycle(initialValue = null)

    val lockEnabled by remember(container) { container.appLock.enabled }
        .collectAsStateWithLifecycle(initialValue = false)
    val lockTimeout by remember(container) { container.appLock.timeout }
        .collectAsStateWithLifecycle(initialValue = LockTimeout.FIVE_MINUTES)
    var unlocked by rememberSaveable { mutableStateOf(false) }
    var backgroundedAt by remember { mutableStateOf<Long?>(null) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val activity = LocalActivity.current
    DisposableEffect(lifecycleOwner, lockEnabled, lockTimeout) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> {
                    if (lockEnabled && activity?.isChangingConfigurations != true) {
                        backgroundedAt = SystemClock.elapsedRealtime()
                    }
                }
                Lifecycle.Event.ON_START -> {
                    if (lockEnabled && unlocked &&
                        shouldRelock(backgroundedAt, SystemClock.elapsedRealtime(), lockTimeout)
                    ) {
                        unlocked = false
                    }
                    backgroundedAt = null
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (lockEnabled && !unlocked) {
        LockScreen(store = container.appLock, onUnlocked = { unlocked = true })
        return
    }

    when (val current = state) {
        ProfileState.Loading -> Box(modifier = Modifier.fillMaxSize())
        is ProfileState.Ready -> AppNav(
            container = container,
            start = if (current.profile == null) LoginKey else TasksKey,
            profile = current.profile,
            lockEnabled = lockEnabled,
            profiles = profiles,
            activeId = activeId,
            initialTaskId = initialTaskId,
            initialLink = initialLink,
            initialFile = initialFile,
        )
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
private fun AppNav(
    container: AppContainer,
    start: NavKey,
    profile: Profile?,
    lockEnabled: Boolean,
    profiles: List<Profile>,
    activeId: String?,
    initialTaskId: String? = null,
    initialLink: String? = null,
    initialFile: PendingUpload? = null,
) {
    val initialStart = remember { start }
    val backStack = rememberNavBackStack(initialStart)
    val listDetailStrategy = rememberListDetailSceneStrategy<NavKey>()
    val scope = rememberCoroutineScope()
    val prefs by remember(container) { container.preferences.preferences }
        .collectAsStateWithLifecycle(initialValue = AppPreferences())
    val tasksViewModel: TasksViewModel = viewModel {
        TasksViewModel(container.dsmRepository, container.preferences)
    }
    val tasksState by tasksViewModel.state.collectAsStateWithLifecycle()
    val downloadsBadgeCount = tasksState.tasks.count { task ->
        if (prefs.hideFinishedInBadge) {
            task.status in ACTIVE_BADGE_STATUSES
        } else {
            task.status in ACTIVE_BADGE_STATUSES || task.status == "finished"
        }
    }
    val rssViewModel: RssViewModel = viewModel { RssViewModel(container.dsmRepository) }
    val btViewModel: BtSearchViewModel = viewModel { BtSearchViewModel(container.dsmRepository) }
    val context = LocalContext.current
    // In-app polling feeds the widget too, so a finished download shows up now
    // instead of waiting for the background worker.
    LaunchedEffect(tasksState.loading, tasksState.tasks) {
        if (tasksState.loading || tasksState.signedOut) return@LaunchedEffect
        if (container.recentDownloads.save(tasksState.tasks.toRecentDownloads())) {
            RecentDownloadsWidget().updateAll(context)
        }
    }
    // A notification tap opens that task once the profile is ready.
    LaunchedEffect(initialTaskId) {
        if (initialTaskId != null && backStack.lastOrNull() != TaskDetailKey(initialTaskId)) {
            backStack.add(TaskDetailKey(initialTaskId))
        }
    }
    // A link shared from another app opens the New task screen once the profile is ready.
    LaunchedEffect(initialLink) {
        if (initialLink != null && backStack.lastOrNull() != CreateTaskKey(initialLink)) {
            backStack.add(CreateTaskKey(initialLink))
        }
    }
    // A torrent/NZB opened from another app goes to the New task screen as an upload.
    val pendingUpload = remember { mutableStateOf(initialFile) }
    LaunchedEffect(initialFile) {
        if (initialFile != null) {
            pendingUpload.value = initialFile
            if (backStack.lastOrNull() !is CreateTaskKey) backStack.add(CreateTaskKey())
        }
    }
    val browser = remember {
        BrowserState(context)
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val quickAdd: (String) -> Unit = { link ->
        tasksViewModel.create(listOf(link), "", "", "") { error ->
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(
                    if (error == null) "Added to NAS" else (error.message ?: "Failed to add"),
                )
            }
        }
    }

    val tab = backStack.lastOrNull()
    val visibleTabs = if (prefs.showBtSearch) tabs else tabs.filterNot { it.key == BtSearchKey }
    val isTab = visibleTabs.any { it.key == tab }
    val isDetailChrome = tab is TaskDetailKey || tab is RssItemsKey || tab is RssFeedConfigKey
    val showChrome = isTab || isDetailChrome
    val selectedTab: NavKey? = when (tab) {
        is TaskDetailKey -> TasksKey
        is RssItemsKey, is RssFeedConfigKey -> RssKey
        else -> tab
    }

    LaunchedEffect(tab, prefs.browserHomeUrl) {
        if (tab == BrowserKey && browser.url == null && prefs.browserHomeUrl.isNotBlank()) {
            browser.go(prefs.browserHomeUrl)
        }
    }

    BoxWithConstraints {
        val useRail = maxWidth >= 600.dp && showChrome
        Row(Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail {
                    visibleTabs.forEach { item ->
                        NavigationRailItem(
                            selected = selectedTab == item.key,
                            onClick = { backStack.jumpTo(item.key) },
                            icon = { NavItemIcon(item = item, downloadsBadgeCount = downloadsBadgeCount) },
                            label = {
                                Text(
                                    stringResource(item.label),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }
            Scaffold(
                modifier = Modifier.weight(1f),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail && showChrome) {
                        NavigationBar {
                            visibleTabs.forEach { item ->
                                NavigationBarItem(
                                    selected = selectedTab == item.key,
                                    onClick = { backStack.jumpTo(item.key) },
                                    icon = { NavItemIcon(item = item, downloadsBadgeCount = downloadsBadgeCount) },
                                    label = {
                                        Text(
                                            stringResource(item.label),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                )
                            }
                        }
                    }
                },
            ) { inner ->
        NavDisplay(
            modifier = Modifier.padding(inner).imePadding(),
            backStack = backStack,
            onBack = { if (backStack.size > 1) backStack.removeLastOrNull() },
            sceneStrategies = listOf(listDetailStrategy),
            entryProvider = entryProvider {
            entry<LoginKey> {
                LoginScreen(
                    onLoggedIn = {
                        backStack.clear()
                        backStack.add(TasksKey)
                    },
                )
            }

            entry<TasksKey>(
                metadata = ListDetailSceneStrategy.listPane(
                    detailPlaceholder = { TaskDetailPlaceholder() },
                ),
            ) {
                TasksScreen(
                    viewModel = tasksViewModel,
                    onTaskClick = { taskId -> backStack.add(TaskDetailKey(taskId)) },
                    onCreateClick = { backStack.add(CreateTaskKey()) },
                    nasName = profile?.address.orEmpty(),
                    onSignedOut = {
                        backStack.clear()
                        backStack.add(LoginKey)
                    },
                )
            }

            entry<TaskDetailKey>(
                metadata = ListDetailSceneStrategy.detailPane(),
            ) { key ->
                TaskDetailScreen(
                    viewModel = tasksViewModel,
                    taskId = key.taskId,
                    onOpenLink = { url ->
                        backStack.add(BrowserKey)
                        browser.go(url)
                    },
                )
            }

            entry<ServerSettingsKey> {
                val serverViewModel: ServerSettingsViewModel = viewModel {
                    ServerSettingsViewModel(container.dsmRepository)
                }
                ServerSettingsScreen(serverViewModel)
            }

            entry<CreateTaskKey> { key ->
                CreateTaskScreen(
                    viewModel = tasksViewModel,
                    initialLink = key.link,
                    initialFile = if (key.link == null) pendingUpload.value else null,
                    onDone = {
                        pendingUpload.value = null
                        backStack.removeLastOrNull()
                    },
                )
            }

            entry<SettingsKey> {
                SettingsScreen(
                    profile = profile,
                    lockEnabled = lockEnabled,
                    lock = container.appLock,
                    profiles = profiles,
                    activeId = activeId,
                    onServerSettings = { backStack.add(ServerSettingsKey) },
                    onSwitchProfile = { target ->
                        scope.launch {
                            container.profileStore.setActive(target.id)
                            container.dsmRepository.dropSession()
                            container.recentDownloads.clear()
                            RecentDownloadsWidget().updateAll(context)
                        }
                        backStack.jumpTo(TasksKey)
                    },
                    onAddProfile = { backStack.add(LoginKey) },
                    onRemoveProfile = { target ->
                        scope.launch {
                            container.profileStore.remove(target.id)
                            if (target.id == activeId) {
                                container.dsmRepository.dropSession()
                                container.recentDownloads.clear()
                                RecentDownloadsWidget().updateAll(context)
                            }
                        }
                    },
                    onSignOut = {
                        scope.launch {
                            container.dsmRepository.signOut()
                            container.recentDownloads.clear()
                            RecentDownloadsWidget().updateAll(context)
                            backStack.clear()
                            backStack.add(LoginKey)
                        }
                    },
                    preferences = prefs,
                    onPollIntervalChange = { interval ->
                        scope.launch { container.preferences.setPollInterval(interval) }
                    },
                    onNotifyCompletedChange = { enabled ->
                        scope.launch { container.preferences.setNotifyCompleted(enabled) }
                    },
                    onNotifyFailedChange = { enabled ->
                        scope.launch { container.preferences.setNotifyFailed(enabled) }
                    },
                    onHideFinishedInBadgeChange = { hide ->
                        scope.launch { container.preferences.setHideFinishedInBadge(hide) }
                    },
                    onShowBtSearchChange = { show ->
                        scope.launch { container.preferences.setShowBtSearch(show) }
                    },
                    onConfirmBeforeDeleteChange = { confirm ->
                        scope.launch { container.preferences.setConfirmBeforeDelete(confirm) }
                    },
                    onOledModeChange = { enabled ->
                        scope.launch { container.preferences.setOledMode(enabled) }
                    },
                    onBrowserHomeUrlChange = { url ->
                        scope.launch { container.preferences.setBrowserHomeUrl(url) }
                    },
                    onThemeModeChange = { mode ->
                        scope.launch { container.preferences.setThemeMode(mode) }
                    },
                    onTitleTagsChange = { tags ->
                        scope.launch { container.preferences.setTitleTags(tags) }
                    },
                )
            }

            entry<RssKey> {
                RssScreen(
                    viewModel = rssViewModel,
                    onFeedClick = { feed -> backStack.add(RssItemsKey(feed.id.toString(), feed.title)) },
                    onFeedConfigClick = { feed -> backStack.add(RssFeedConfigKey(feed.id.toString(), feed.title)) },
                    onSignedOut = {
                        backStack.clear()
                        backStack.add(LoginKey)
                    },
                )
            }

            entry<RssFeedConfigKey> { key ->
                RssFeedConfigScreen(
                    viewModel = rssViewModel,
                    feedId = key.feedId,
                    title = key.title,
                    onBack = { backStack.removeLastOrNull() },
                )
            }

            entry<RssItemsKey> { key ->
                val itemsViewModel: RssItemsViewModel =
                    viewModel(key = "rss-items-${key.feedId}") {
                        RssItemsViewModel(container.dsmRepository, key.feedId)
                    }
                RssItemsScreen(
                    viewModel = itemsViewModel,
                    rss = rssViewModel,
                    feedId = key.feedId,
                    title = key.title,
                    onAdd = { link -> backStack.add(CreateTaskKey(link)) },
                    onSignedOut = {
                        backStack.clear()
                        backStack.add(LoginKey)
                    },
                    onQuickAdd = quickAdd,
                    onConfigClick = { backStack.add(RssFeedConfigKey(key.feedId, key.title)) },
                    preferences = prefs,
                )
            }

            entry<BtSearchKey> {
                BtSearchScreen(
                    viewModel = btViewModel,
                    onAdd = { link -> backStack.add(CreateTaskKey(link)) },
                    onSignedOut = {
                        backStack.clear()
                        backStack.add(LoginKey)
                    },
                    onQuickAdd = quickAdd,
                )
            }

            entry<BrowserKey> {
                BrowserScreen(
                    browser = browser,
                    bookmarks = container.bookmarks,
                    history = container.browserHistory,
                    homeUrl = prefs.browserHomeUrl,
                    onSetHome = { url -> scope.launch { container.preferences.setBrowserHomeUrl(url) } },
                    onAdd = { link -> backStack.add(CreateTaskKey(link)) },
                    onSettingsClick = { backStack.add(SettingsKey) },
                )
            }
        },
            )
        }
    }
}
}

@Composable
private fun NavItemIcon(
    item: TabDestination,
    downloadsBadgeCount: Int,
) {
    if (item.key == TasksKey) {
        BadgedBox(
            badge = {
                if (downloadsBadgeCount > 0) {
                    Badge { Text(downloadsBadgeCount.toString()) }
                }
            },
        ) {
            Icon(painterResource(item.icon), contentDescription = null)
        }
    } else {
        Icon(painterResource(item.icon), contentDescription = null)
    }
}

private val ACTIVE_BADGE_STATUSES = setOf(
    "waiting",
    "downloading",
    "seeding",
    "hash_checking",
    "extracting",
    "finishing",
)

private data class TabDestination(
    val key: NavKey,
    @param:DrawableRes val icon: Int,
    @param:StringRes val label: Int,
)

private val tabs = listOf(
    TabDestination(TasksKey, R.drawable.ic_nav_downloads, R.string.nav_tasks),
    TabDestination(BtSearchKey, R.drawable.ic_nav_search, R.string.nav_bt),
    TabDestination(RssKey, R.drawable.ic_nav_rss, R.string.nav_rss),
    TabDestination(BrowserKey, R.drawable.ic_nav_browser, R.string.nav_browser),
    TabDestination(SettingsKey, R.drawable.ic_nav_settings, R.string.nav_settings),
)

/** Shows one tab, dropping the previous tab's detail screens. */
private fun MutableList<NavKey>.jumpTo(key: NavKey) {
    if (lastOrNull() == key) return
    clear()
    add(key)
}
