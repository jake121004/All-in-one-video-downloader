package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.localization.AppLocalization
import com.example.model.AppLanguage
import com.example.model.DownloadRecord
import com.example.model.DownloadStatus
import com.example.model.MainTab
import com.example.ui.components.ApiEndpointDialog
import com.example.ui.components.AppGuideDialog
import com.example.ui.components.DownloadsScreen
import com.example.ui.components.DrawerMenuContent
import com.example.ui.components.HomeScreen
import com.example.ui.components.LinkInputSheet
import com.example.ui.components.SplashScreen
import com.example.ui.components.VideoPlayerDialog
import com.example.ui.components.VideoQualitySheet
import com.example.ui.theme.AllInOneDownloaderTheme
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AllInOneDownloaderApp(viewModel = viewModel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllInOneDownloaderApp(viewModel: MainViewModel) {
    val showSplash by viewModel.showSplash.collectAsStateWithLifecycle()
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val apiEndpoint by viewModel.apiEndpoint.collectAsStateWithLifecycle()
    val platformCounts by viewModel.platformCounts.collectAsStateWithLifecycle()
    val allDownloads by viewModel.allDownloads.collectAsStateWithLifecycle()
    val filteredDownloads by viewModel.filteredDownloads.collectAsStateWithLifecycle()
    val downloadFilter by viewModel.downloadFilter.collectAsStateWithLifecycle()
    val quickUrl by viewModel.quickUrlInput.collectAsStateWithLifecycle()
    val selectedPlatformForInput by viewModel.selectedPlatformForInput.collectAsStateWithLifecycle()
    val modalUrlInput by viewModel.modalUrlInput.collectAsStateWithLifecycle()
    val isFetching by viewModel.isFetching.collectAsStateWithLifecycle()
    val fetchError by viewModel.fetchError.collectAsStateWithLifecycle()
    val fetchedVideo by viewModel.fetchedVideo.collectAsStateWithLifecycle()
    val selectedQuality by viewModel.selectedQuality.collectAsStateWithLifecycle()
    val playerMedia by viewModel.playerMedia.collectAsStateWithLifecycle()
    val showGuideDialog by viewModel.showGuideDialog.collectAsStateWithLifecycle()
    val showApiDialog by viewModel.showApiDialog.collectAsStateWithLifecycle()
    val apiTestStatus by viewModel.apiTestStatus.collectAsStateWithLifecycle()

    val strings = AppLocalization.get(language)
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val activeDownloadCount = remember(allDownloads) {
        allDownloads.count {
            it.status == DownloadStatus.QUEUED || it.status == DownloadStatus.DOWNLOADING
        }
    }

    fun readClipboard(): String? {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val clip = clipboard?.primaryClip
        if (clip != null && clip.itemCount > 0) {
            return clip.getItemAt(0).coerceToText(context)?.toString()?.trim()
        }
        return null
    }

    fun copyToClipboard(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun shareDownloadedRecord(record: DownloadRecord) {
        val uriString = record.localUri ?: return
        try {
            val uri = Uri.parse(uriString)
            val mime = if (record.isAudio) "audio/mpeg" else "video/mp4"
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, record.title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, strings.shareFile))
        } catch (e: Exception) {
            viewModel.emitMessage(e.localizedMessage ?: "Unable to share file")
        }
    }

    fun openTelegramContact() {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/jake12100456"))
            context.startActivity(intent)
        } catch (_: Exception) {
            copyToClipboard("Telegram", "@jake12100456")
            viewModel.emitMessage(strings.handleCopiedMsg)
        }
    }

    AllInOneDownloaderTheme(darkTheme = isDarkMode, language = language) {
        Crossfade(targetState = showSplash, label = "splash_transition") { splashVisible ->
            if (splashVisible) {
                SplashScreen(
                    strings = strings,
                    isDarkMode = isDarkMode
                )
            } else {
                // BackHandler support for drawer and secondary tab
                BackHandler(enabled = drawerState.isOpen) {
                    coroutineScope.launch { drawerState.close() }
                }
                BackHandler(enabled = !drawerState.isOpen && activeTab != MainTab.HOME) {
                    viewModel.selectTab(MainTab.HOME)
                }

                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        DrawerMenuContent(
                            strings = strings,
                            isDarkMode = isDarkMode,
                            language = language,
                            apiEndpoint = apiEndpoint,
                            onToggleDarkMode = { viewModel.setDarkMode(it) },
                            onSelectLanguage = { viewModel.setLanguage(it) },
                            onOpenGuide = {
                                coroutineScope.launch { drawerState.close() }
                                viewModel.openGuideDialog()
                            },
                            onOpenApiConfig = {
                                coroutineScope.launch { drawerState.close() }
                                viewModel.openApiDialog()
                            },
                            onCopyTelegramHandle = {
                                copyToClipboard("Telegram", "@jake12100456")
                                viewModel.emitMessage(strings.handleCopiedMsg)
                            },
                            onOpenTelegram = { openTelegramContact() }
                        )
                    }
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useNavigationRail = maxWidth >= 700.dp

                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            containerColor = MaterialTheme.colorScheme.background,
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                            topBar = {
                                CenterAlignedTopAppBar(
                                    title = {
                                        Text(
                                            text = strings.appName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    navigationIcon = {
                                        IconButton(
                                            onClick = {
                                                coroutineScope.launch { drawerState.open() }
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("hamburger_menu_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Menu,
                                                contentDescription = "Menu"
                                            )
                                        }
                                    },
                                    actions = {
                                        // Instant EN / MM Pill Toggle
                                        Surface(
                                            modifier = Modifier
                                                .padding(end = 4.dp)
                                                .clip(RoundedCornerShape(50))
                                                .clickable { viewModel.toggleLanguage() }
                                                .testTag("header_language_toggle"),
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                                            )
                                        ) {
                                            Text(
                                                text = if (language == AppLanguage.EN) "EN" else "MM",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = JetBrainsMonoFontFamily
                                                ),
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }

                                        // Instant Light / Dark Mode Toggle
                                        IconButton(
                                            onClick = { viewModel.toggleDarkMode() },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("header_theme_toggle")
                                        ) {
                                            Icon(
                                                imageVector = if (isDarkMode) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                                contentDescription = if (isDarkMode) strings.lightModeLabel else strings.darkModeLabel,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    },
                                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                                        titleContentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                            },
                            bottomBar = {
                                if (!useNavigationRail) {
                                    NavigationBar(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        tonalElevation = 4.dp
                                    ) {
                                        NavigationBarItem(
                                            selected = activeTab == MainTab.HOME,
                                            onClick = { viewModel.selectTab(MainTab.HOME) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (activeTab == MainTab.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                                                    contentDescription = strings.navHome
                                                )
                                            },
                                            label = { Text(text = strings.navHome) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                            ),
                                            modifier = Modifier.testTag("nav_home_tab")
                                        )

                                        NavigationBarItem(
                                            selected = activeTab == MainTab.DOWNLOADS,
                                            onClick = { viewModel.selectTab(MainTab.DOWNLOADS) },
                                            icon = {
                                                BadgedBox(
                                                    badge = {
                                                        if (activeDownloadCount > 0) {
                                                            Badge {
                                                                Text(activeDownloadCount.toString())
                                                            }
                                                        }
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = if (activeTab == MainTab.DOWNLOADS) Icons.Rounded.Download else Icons.Outlined.Download,
                                                        contentDescription = strings.navDownloads
                                                    )
                                                }
                                            },
                                            label = { Text(text = strings.navDownloads) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                            ),
                                            modifier = Modifier.testTag("nav_downloads_tab")
                                        )
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                if (useNavigationRail) {
                                    NavigationRail(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.fillMaxHeight()
                                    ) {
                                        NavigationRailItem(
                                            selected = activeTab == MainTab.HOME,
                                            onClick = { viewModel.selectTab(MainTab.HOME) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (activeTab == MainTab.HOME) Icons.Rounded.Home else Icons.Outlined.Home,
                                                    contentDescription = strings.navHome
                                                )
                                            },
                                            label = { Text(text = strings.navHome) }
                                        )
                                        NavigationRailItem(
                                            selected = activeTab == MainTab.DOWNLOADS,
                                            onClick = { viewModel.selectTab(MainTab.DOWNLOADS) },
                                            icon = {
                                                BadgedBox(
                                                    badge = {
                                                        if (activeDownloadCount > 0) {
                                                            Badge { Text(activeDownloadCount.toString()) }
                                                        }
                                                    }
                                                ) {
                                                    Icon(
                                                        imageVector = if (activeTab == MainTab.DOWNLOADS) Icons.Rounded.Download else Icons.Outlined.Download,
                                                        contentDescription = strings.navDownloads
                                                    )
                                                }
                                            },
                                            label = { Text(text = strings.navDownloads) }
                                        )
                                    }
                                }

                                Crossfade(
                                    targetState = activeTab,
                                    modifier = Modifier.weight(1f),
                                    label = "main_tab_crossfade"
                                ) { tab ->
                                    when (tab) {
                                        MainTab.HOME -> {
                                            HomeScreen(
                                                strings = strings,
                                                quickUrl = quickUrl,
                                                isFetching = isFetching,
                                                fetchError = fetchError,
                                                platformCounts = platformCounts,
                                                onQuickUrlChange = viewModel::updateQuickUrl,
                                                onPasteQuickUrl = {
                                                    val text = readClipboard()
                                                    if (text.isNullOrBlank()) {
                                                        viewModel.emitMessage(strings.clipboardEmptyMsg)
                                                    } else {
                                                        viewModel.updateQuickUrl(text)
                                                        viewModel.emitMessage(strings.pastedMsg)
                                                    }
                                                },
                                                onFetchQuickUrl = viewModel::fetchFromQuickBar,
                                                onPlatformClick = viewModel::openPlatformSheet
                                            )
                                        }

                                        MainTab.DOWNLOADS -> {
                                            DownloadsScreen(
                                                strings = strings,
                                                downloads = filteredDownloads,
                                                totalCount = allDownloads.size,
                                                selectedFilter = downloadFilter,
                                                onSelectFilter = viewModel::setDownloadFilter,
                                                onPlayItem = viewModel::playDownloadedItem,
                                                onShareItem = ::shareDownloadedRecord,
                                                onCancelItem = { viewModel.cancelActiveDownload(it.id) },
                                                onRetryItem = viewModel::retryDownload,
                                                onDeleteItem = viewModel::deleteDownload,
                                                onClearCompleted = viewModel::clearCompletedHistory,
                                                onBrowsePlatforms = { viewModel.selectTab(MainTab.HOME) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Platform Link Input Modal Sheet
                        selectedPlatformForInput?.let { platform ->
                            LinkInputSheet(
                                platform = platform,
                                strings = strings,
                                urlInput = modalUrlInput,
                                isFetching = isFetching,
                                errorText = fetchError,
                                onUrlChange = viewModel::updateModalUrl,
                                onPasteLink = {
                                    val text = readClipboard()
                                    if (text.isNullOrBlank()) {
                                        viewModel.emitMessage(strings.clipboardEmptyMsg)
                                    } else {
                                        viewModel.updateModalUrl(text)
                                        viewModel.emitMessage(strings.pastedMsg)
                                    }
                                },
                                onUseSampleLink = { viewModel.fillSampleUrlForPlatform(platform) },
                                onFetchVideo = viewModel::fetchFromPlatformSheet,
                                onDismiss = viewModel::closePlatformSheet
                            )
                        }

                        // Video Found & Quality Selection Sheet
                        fetchedVideo?.let { video ->
                            VideoQualitySheet(
                                videoInfo = video,
                                selectedQuality = selectedQuality,
                                strings = strings,
                                onSelectQuality = viewModel::selectQuality,
                                onWatchVideo = viewModel::watchFetchedVideo,
                                onDownload = viewModel::startDownload,
                                onCancel = viewModel::dismissVideoQualitySheet
                            )
                        }

                        // In-App Media Preview Player Dialog
                        playerMedia?.let { media ->
                            VideoPlayerDialog(
                                media = media,
                                strings = strings,
                                onDismiss = viewModel::closePlayer
                            )
                        }

                        // App Guide Dialog
                        if (showGuideDialog) {
                            AppGuideDialog(
                                strings = strings,
                                onDismiss = viewModel::closeGuideDialog
                            )
                        }

                        // Configurable API Endpoint Dialog
                        if (showApiDialog) {
                            ApiEndpointDialog(
                                currentEndpoint = apiEndpoint,
                                testStatus = apiTestStatus,
                                strings = strings,
                                onTestEndpoint = viewModel::testApiEndpoint,
                                onSaveEndpoint = viewModel::saveApiEndpoint,
                                onDismiss = viewModel::closeApiDialog
                            )
                        }
                    }
                }
            }
        }
    }
}
