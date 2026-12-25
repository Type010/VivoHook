package com.vivohook

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.system.Os
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.pm.PackageInfoCompat
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.concurrent.thread
import top.yukonga.miuix.kmp.anim.folmeSpring
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SearchBar
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.SnackbarHost
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.extra.SuperArrow
import top.yukonga.miuix.kmp.extra.SuperDropdown
import top.yukonga.miuix.kmp.extra.SuperSwitch
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.ArrowRight
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.vivohook.ui.LiquidBottomTab
import com.vivohook.ui.LiquidBottomTabs

/** 模块界面：应用列表 → 单个应用的功能开关，配置实时保存。 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestHighRefreshRate()
        val config = getSharedPreferences(Config.GROUP, MODE_PRIVATE)
        setContent {
            MiuixTheme(controller = remember { ThemeController() }) {
                GateApp(config)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        requestHighRefreshRate()
    }

    /** 让界面优先按 120Hz 出帧；系统最终决定是否接受。 */
    private fun requestHighRefreshRate() {
        try {
            val attrs = window.attributes
            attrs.preferredRefreshRate = 120f
            window.attributes = attrs
        } catch (t: Throwable) {
        }
    }
}

private const val LOGS_ROUTE = "__logs__"
private const val PROJECT_ROUTE = "__project__"
private const val NETWORK_SPEED_ROUTE = "__systemui_network_speed__"
private const val PROJECT_URL = "https://github.com/Type010/VivoHook"
private const val GROUP_NUMBER = "1131341160"
private const val SYSTEMUI_PKG = "com.android.systemui"
private const val THEME_PKG = "com.bbk.theme"

private const val THEME_BASE_DIR = "/data/bbkcore/theme/.dwd/c/o/m/b/b/k/t/h/e/m/e"

@Composable
private fun GateApp(config: SharedPreferences) {
    var route by rememberSaveable { mutableStateOf<String?>(null) }
    var parentRoute by rememberSaveable { mutableStateOf<String?>(null) }
    var goingBack by remember { mutableStateOf(false) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val notify: (String) -> Unit = remember(snackbarHostState, scope) {
        { message ->
            scope.launch { snackbarHostState.showSnackbar(message) }
        }
    }

    fun open(next: String) {
        parentRoute = route
        goingBack = false
        route = next
    }

    fun back() {
        goingBack = true
        route = parentRoute
        parentRoute = null
    }

    BackHandler(enabled = route != null || tab != 0) {
        if (route != null) back() else tab = 0
    }

    AnimatedContent(
        targetState = route,
        transitionSpec = {
            val dir = if (goingBack) -1 else 1
            val enter = slideInHorizontally(
                animationSpec = folmeSpring(damping = 0.9f, response = 0.32f),
                initialOffsetX = { dir * it / 4 }
            ) + fadeIn(animationSpec = folmeSpring(damping = 0.9f, response = 0.24f))
            val exit = slideOutHorizontally(
                animationSpec = folmeSpring(damping = 0.9f, response = 0.32f),
                targetOffsetX = { -dir * it / 8 }
            ) + fadeOut(animationSpec = folmeSpring(damping = 0.9f, response = 0.2f))
            enter togetherWith exit
        },
        label = "screen"
    ) { r ->
        if (r == null) {
            RootScreen(
                tab = tab,
                onTabChange = { tab = it },
                onOpen = { open(it) },
                onOpenLogs = { open(LOGS_ROUTE) },
                onOpenProject = { open(PROJECT_ROUTE) },
                snackbarHostState = snackbarHostState
            )
        } else if (r == LOGS_ROUTE) {
            LogsScreen(
                onBack = { back() },
                snackbarHostState = snackbarHostState
            )
        } else if (r == PROJECT_ROUTE) {
            ProjectScreen(
                onBack = { back() },
                snackbarHostState = snackbarHostState,
                notify = notify
            )
        } else if (r == NETWORK_SPEED_ROUTE) {
            NetworkSpeedScreen(
                config = config,
                onBack = { back() }
            )
        } else {
            DetailScreen(
                pkg = r,
                config = config,
                onBack = { back() },
                onOpenNetworkSpeed = { open(NETWORK_SPEED_ROUTE) },
                snackbarHostState = snackbarHostState,
                notify = notify
            )
        }
    }
}

@Composable
private fun RootScreen(
    tab: Int,
    onTabChange: (Int) -> Unit,
    onOpen: (String) -> Unit,
    onOpenLogs: () -> Unit,
    onOpenProject: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    val scrollBehavior = key(tab) { MiuixScrollBehavior() }
    val title = if (tab == 0) "VivoHook" else "关于"
    val pagerState = rememberPagerState(initialPage = tab) { 2 }

    LaunchedEffect(tab) {
        if (pagerState.currentPage != tab) pagerState.animateScrollToPage(tab)
    }
    LaunchedEffect(pagerState.currentPage) {
        if (pagerState.currentPage != tab) onTabChange(pagerState.currentPage)
    }

    val backdrop = rememberLayerBackdrop()
    val barSpace = 88.dp
    val contentColor = if (isSystemInDarkTheme()) Color.White else Color.Black

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
                .layerBackdrop(backdrop),
            topBar = {
                TopAppBar(
                    title = title,
                    largeTitle = title,
                    scrollBehavior = scrollBehavior
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { padding ->
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) { page ->
                if (page == 0) {
                    HomeContent(onOpen, PaddingValues(0.dp), barSpace)
                } else {
                    AboutContent(PaddingValues(0.dp), onOpenLogs, onOpenProject, barSpace)
                }
            }
        }

        LiquidBottomTabs(
            selectedTabIndex = { tab },
            onTabSelected = { onTabChange(it) },
            backdrop = backdrop,
            tabsCount = 2,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 36.dp, vertical = 12.dp)
        ) {
            LiquidBottomTab(onClick = { onTabChange(0) }) {
                Icon(
                    imageVector = HomeIcon,
                    contentDescription = "首页",
                    tint = contentColor,
                    modifier = Modifier.size(24.dp)
                )
                BasicText(
                    text = "首页",
                    style = TextStyle(color = contentColor, fontSize = 12.sp)
                )
            }
            LiquidBottomTab(onClick = { onTabChange(1) }) {
                Icon(
                    imageVector = InfoIcon,
                    contentDescription = "关于",
                    tint = contentColor,
                    modifier = Modifier.size(24.dp)
                )
                BasicText(
                    text = "关于",
                    style = TextStyle(color = contentColor, fontSize = 12.sp)
                )
            }
        }
    }
}

@Composable
private fun HomeContent(
    onOpen: (String) -> Unit,
    contentPadding: PaddingValues,
    barSpace: Dp
) {
    var query by rememberSaveable { mutableStateOf("") }
    var expanded by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    val trimmed = query.trim()
    val hits = remember(trimmed) { searchFunctions(trimmed) }

    fun closeSearch() {
        query = ""
        expanded = false
        focusManager.clearFocus()
    }

    BackHandler(enabled = expanded) { closeSearch() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        SearchBar(
            inputField = {
                InputField(
                    query = query,
                    onQueryChange = {
                        query = it
                        if (it.isNotEmpty()) expanded = true
                    },
                    onSearch = { focusManager.clearFocus() },
                    expanded = expanded,
                    onExpandedChange = { expanded = it },
                    label = "搜索功能"
                )
            },
            onExpandedChange = { expanded = it },
            expanded = expanded,
            outsideEndAction = {
                TextButton(text = "取消", onClick = ::closeSearch)
            },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {}

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp + barSpace)
        ) {
            if (expanded) {
                item {
                    SearchResultCard(trimmed, hits) { pkg ->
                        closeSearch()
                        onOpen(pkg)
                    }
                }
            } else {
                item { SmallTitle(text = "作用域") }
                item {
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        Targets.SCOPE.forEachIndexed { index, app ->
                            if (index > 0) GroupDivider()
                            SuperArrow(
                                title = shortName(app),
                                summary = app,
                                startAction = { AppIcon(app) },
                                onClick = { onOpen(app) }
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun SearchResultCard(
    trimmed: String,
    hits: List<FunctionHit>,
    onOpen: (String) -> Unit
) {
    Card(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        insideMargin = PaddingValues(0.dp)
    ) {
        when {
            trimmed.isEmpty() -> BasicComponent(
                title = "搜索功能",
                summary = "输入应用名或功能名"
            )

            hits.isEmpty() -> BasicComponent(
                title = "没有匹配的功能",
                summary = "试试其他关键词"
            )

            else -> hits.forEachIndexed { index, hit ->
                if (index > 0) GroupDivider()
                SuperArrow(
                    title = hit.spec.title,
                    summary = listOfNotNull(
                        shortName(hit.pkg),
                        hit.spec.summary
                    ).joinToString(" · "),
                    startAction = { AppIcon(hit.pkg) },
                    onClick = { onOpen(hit.pkg) }
                )
            }
        }
    }
}

@Composable
private fun AboutContent(
    contentPadding: PaddingValues,
    onOpenLogs: () -> Unit,
    onOpenProject: () -> Unit,
    barSpace: Dp
) {
    val context = LocalContext.current
    val appVersion = remember {
        runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            "${info.versionName} (${PackageInfoCompat.getLongVersionCode(info)})"
        }.getOrDefault("—")
    }
    val device = remember { "${Build.MANUFACTURER} ${Build.MODEL}" }
    val androidVersion = remember { "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})" }
    val kernel = remember {
        runCatching { Os.uname().release }
            .getOrElse { System.getProperty("os.version") ?: "—" }
    }
    val chip = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            listOfNotNull(Build.SOC_MANUFACTURER, Build.SOC_MODEL)
                .filter { it.isNotBlank() && !it.equals("unknown", ignoreCase = true) }
                .joinToString(" ")
                .ifBlank { Build.HARDWARE }
        } else {
            Build.HARDWARE
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentPadding = PaddingValues(top = 8.dp, bottom = 8.dp + barSpace)
    ) {
        item {
            Card(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                insideMargin = PaddingValues(0.dp)
            ) {
                BasicComponent(
                    title = "VivoHook",
                    summary = "版本 $appVersion",
                    startAction = { AppIcon(context.packageName, 56.dp) }
                )
            }
        }

        item { SmallTitle(text = "设备") }
        item {
            Card(
                modifier = Modifier.padding(horizontal = 12.dp),
                insideMargin = PaddingValues(0.dp)
            ) {
                BasicComponent(title = "设备", summary = device)
                GroupDivider()
                BasicComponent(title = "版本", summary = androidVersion)
                GroupDivider()
                BasicComponent(title = "内核", summary = kernel)
                GroupDivider()
                BasicComponent(title = "芯片", summary = chip)
            }
        }

        item { SmallTitle(text = "项目") }
        item {
            Card(
                modifier = Modifier.padding(horizontal = 12.dp),
                insideMargin = PaddingValues(0.dp)
            ) {
                SuperArrow(
                    title = "关于本项目",
                    summary = "开源链接、反馈与更新群",
                    onClick = onOpenProject
                )
            }
        }

        item { SmallTitle(text = "其他") }
        item {
            Card(
                modifier = Modifier.padding(horizontal = 12.dp),
                insideMargin = PaddingValues(0.dp)
            ) {
                SuperArrow(
                    title = "日志",
                    summary = "Hook 注入记录",
                    onClick = onOpenLogs
                )
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun ProjectScreen(
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState,
    notify: (String) -> Unit
) {
    val context = LocalContext.current
    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = "关于本项目",
                navigationIcon = { BackIconButton(onBack) }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    insideMargin = PaddingValues(0.dp)
                ) {
                    Image(
                        painter = painterResource(R.drawable.group_qr),
                        contentDescription = "反馈与更新群二维码",
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1284f / 2280f)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Fit
                    )
                }
            }
            item { SmallTitle(text = "开源") }
            item {
                Card(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    insideMargin = PaddingValues(0.dp)
                ) {
                    SuperArrow(
                        title = "项目开源链接",
                        summary = "github.com/Type010/VivoHook",
                        onClick = {
                            try {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(PROJECT_URL))
                                )
                            } catch (t: Throwable) {
                                notify("无法打开链接")
                            }
                        }
                    )
                }
            }
            item { SmallTitle(text = "反馈 & 更新") }
            item {
                Card(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    insideMargin = PaddingValues(0.dp)
                ) {
                    SuperArrow(
                        title = "反馈 & 更新群",
                        summary = "V窝交流组 · 群号 $GROUP_NUMBER",
                        onClick = {
                            try {
                                val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                manager.setPrimaryClip(ClipData.newPlainText("QQ群号", GROUP_NUMBER))
                                notify("群号已复制：$GROUP_NUMBER")
                            } catch (t: Throwable) {
                                notify("复制失败")
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HookLogCard(entry: LogStore.HookLog) {
    val failColor = if (entry.fails > 0) {
        MiuixTheme.colorScheme.error
    } else {
        MiuixTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
        insideMargin = PaddingValues(0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIcon(entry.pkg, 40.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = entry.label,
                            style = MiuixTheme.textStyles.headline2,
                            color = MiuixTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = formatLogTime(entry.ts),
                            style = MiuixTheme.textStyles.footnote1,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${entry.hooks} hooks · ${entry.fails} fail",
                        style = MiuixTheme.textStyles.body2,
                        color = failColor
                    )
                }
            }
        }
    }
}

private fun formatLogTime(ts: Long): String =
    SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault()).format(Date(ts))

@Composable
private fun BackIconButton(onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.padding(start = 8.dp)
    ) {
        Icon(
            imageVector = MiuixIcons.Basic.ArrowRight,
            contentDescription = "返回",
            tint = MiuixTheme.colorScheme.onSurface,
            modifier = Modifier
                .size(18.dp)
                .rotate(180f)
        )
    }
}

@Composable
private fun LogsScreen(
    onBack: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    val context = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            tick++
        }
    }
    val logs = remember(tick) { LogStore.readHooks(context) }

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = "日志",
                navigationIcon = { BackIconButton(onBack) },
                actions = {
                    IconButton(
                        onClick = {
                            LogStore.clearHooks(context)
                            tick++
                        },
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(
                            imageVector = DeleteIcon,
                            contentDescription = "清空日志",
                            tint = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        if (logs.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "暂无 Hook 日志",
                    style = MiuixTheme.textStyles.body1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(logs.asReversed()) { entry ->
                    HookLogCard(entry)
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun DetailScreen(
    pkg: String,
    config: SharedPreferences,
    onBack: () -> Unit,
    onOpenNetworkSpeed: () -> Unit,
    snackbarHostState: SnackbarHostState,
    notify: (String) -> Unit
) {
    val initial = remember(pkg) { Config.from(config, pkg) }
    val specs = remember(pkg) { toggleSpecs(pkg) }
    val groups = remember(specs) { specs.groupBy { it.group } }
    val context = LocalContext.current
    val values = remember(pkg) {
        mutableStateMapOf(
            "muteNotify" to initial.muteNotify,
            "noUpdate" to initial.noUpdate,
            "skipVersionCheck" to initial.skipVersionCheck,
            "noSignatureCheck" to initial.noSignatureCheck,
            "spoofVersion" to initial.spoofVersion,
            "themeImport" to initial.themeImport,
            "vipUnlock" to initial.vipUnlock,
            "findNetwork" to initial.findNetwork,
            "installerClean" to initial.installerClean,
            "clockShow" to initial.clockShow,
            "clockSeconds" to initial.clockSeconds,
            "hideClearAll" to initial.hideClearAll,
            "doubleTapSleep" to initial.doubleTapSleep,
            "cameraZoomStyle" to initial.cameraZoomStyle
        )
    }
    var spoofValue by remember { mutableStateOf(initial.spoofVersionValue) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri -> importThemeUri(context, uri, notify) }
        }
    }

    fun openThemePicker() {
        val base = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        for (pkg in arrayOf(
            "com.google.android.documentsui",
            "com.android.documentsui"
        )) {
            try {
                picker.launch(Intent(base).setPackage(pkg))
                return
            } catch (t: Throwable) {
            }
        }
        picker.launch(base)
    }

    fun save(spec: ToggleSpec, value: Boolean) {
        val prefKey = Config.key(pkg, spec.key)
        config.edit().putBoolean(prefKey, value).apply()
        ConfigSync.push(prefKey, value)
        LogStore.append(
            context,
            "INFO",
            "${shortName(pkg)} · ${spec.title} = ${if (value) "开" else "关"}"
        )
    }

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = shortName(pkg),
                navigationIcon = { BackIconButton(onBack) },
                actions = {
                    IconButton(
                        onClick = { restartScope(context, pkg, notify) },
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(
                            imageVector = RefreshIcon,
                            contentDescription = "重启作用域",
                            tint = MiuixTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            groups.forEach { (group, groupSpecs) ->
                item { SmallTitle(text = group) }
                item {
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        groupSpecs.forEachIndexed { index, spec ->
                            if (index > 0) GroupDivider()
                            if (spec.type == SpecType.ARROW) {
                                SuperArrow(
                                    title = spec.title,
                                    summary = spec.summary,
                                    onClick = onOpenNetworkSpeed
                                )
                            } else {
                                SuperSwitch(
                                    checked = values[spec.key] == true,
                                    onCheckedChange = {
                                        values[spec.key] = it
                                        save(spec, it)
                                    },
                                    title = spec.title,
                                    summary = spec.summary
                                )
                            }
                            AnimatedVisibility(
                                visible = spec.key == "spoofVersion" &&
                                        values["spoofVersion"] == true,
                                enter = fadeIn(
                                    animationSpec = folmeSpring(damping = 0.9f, response = 0.28f)
                                ) + expandVertically(),
                                exit = fadeOut(
                                    animationSpec = folmeSpring(damping = 0.9f, response = 0.2f)
                                ) + shrinkVertically()
                            ) {
                                Column {
                                    GroupDivider()
                                    TextField(
                                        value = spoofValue,
                                        onValueChange = {
                                            spoofValue = it
                                            config.edit()
                                                .putString(Config.key(pkg, "spoofVersionValue"), it)
                                                .apply()
                                            ConfigSync.pushString(
                                                Config.key(pkg, "spoofVersionValue"),
                                                it
                                            )
                                        },
                                        label = "版本号",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (pkg == THEME_PKG) {
                item { SmallTitle(text = "本地主题") }
                item {
                    Card(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        insideMargin = PaddingValues(0.dp)
                    ) {
                        SuperArrow(
                            title = "导入本地主题",
                            summary = "从设备目录选择 .itz 文件",
                            onClick = {
                                if (values["themeImport"] != true) {
                                    notify("请先开启「允许第三方主题」")
                                } else {
                                    openThemePicker()
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NetworkSpeedScreen(
    config: SharedPreferences,
    onBack: () -> Unit
) {
    fun key(name: String) = Config.key(SYSTEMUI_PKG, name)
    fun readBool(name: String, def: Boolean) = config.getBoolean(key(name), def)
    fun readString(name: String, def: String) = config.getString(key(name), def) ?: def

    var master by remember { mutableStateOf(readBool("networkSpeedVertical", false)) }
    var icon by remember {
        mutableIntStateOf((readString("networkSpeedIcon", "0").toIntOrNull() ?: 0).coerceIn(0, 2))
    }
    var swap by remember { mutableStateOf(readBool("networkSpeedSwap", false)) }
    var align by remember {
        mutableIntStateOf((readString("networkSpeedAlign", "1").toIntOrNull() ?: 1).coerceIn(0, 2))
    }
    var refresh by remember { mutableIntStateOf(readString("networkSpeedRefresh", "1").toIntOrNull() ?: 1) }
    var hideLow by remember { mutableStateOf(readBool("networkSpeedHideLow", false)) }
    var threshold by remember { mutableStateOf(readString("networkSpeedLowThreshold", "10")) }

    fun saveBool(name: String, value: Boolean) {
        config.edit().putBoolean(key(name), value).apply()
        ConfigSync.push(key(name), value)
    }

    fun saveString(name: String, value: String) {
        config.edit().putString(key(name), value).apply()
        ConfigSync.pushString(key(name), value)
    }

    Scaffold(
        topBar = {
            SmallTopAppBar(
                title = "网速显示",
                navigationIcon = { BackIconButton(onBack) }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item { SmallTitle(text = "网速显示") }
            item {
                Card(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    insideMargin = PaddingValues(0.dp)
                ) {
                    SuperSwitch(
                        checked = master,
                        onCheckedChange = {
                            master = it
                            saveBool("networkSpeedVertical", it)
                        },
                        title = "启用网速上下显示",
                        summary = "接管状态栏网速显示"
                    )
                    GroupDivider()
                    SuperDropdown(
                        title = "方向图标",
                        items = listOf("箭头  ↑↓", "三角  ▲▼", "无图标"),
                        selectedIndex = icon,
                        onSelectedIndexChange = {
                            icon = it
                            saveString("networkSpeedIcon", it.toString())
                        }
                    )
                    GroupDivider()
                    SuperSwitch(
                        checked = swap,
                        onCheckedChange = {
                            swap = it
                            saveBool("networkSpeedSwap", it)
                        },
                        title = "交换上下行",
                        summary = "上传与下载位置互换"
                    )
                    GroupDivider()
                    SuperDropdown(
                        title = "对齐方式",
                        items = listOf("左对齐", "居中", "右对齐"),
                        selectedIndex = align,
                        onSelectedIndexChange = {
                            align = it
                            saveString("networkSpeedAlign", it.toString())
                        }
                    )
                    GroupDivider()
                    val refreshValues = listOf(1, 2, 3, 5)
                    SuperDropdown(
                        title = "刷新间隔",
                        items = listOf("1 秒", "2 秒", "3 秒", "5 秒"),
                        selectedIndex = refreshValues.indexOf(refresh).coerceAtLeast(0),
                        onSelectedIndexChange = {
                            refresh = refreshValues[it]
                            saveString("networkSpeedRefresh", refresh.toString())
                        }
                    )
                    GroupDivider()
                    SuperSwitch(
                        checked = hideLow,
                        onCheckedChange = {
                            hideLow = it
                            saveBool("networkSpeedHideLow", it)
                        },
                        title = "隐藏低速",
                        summary = "低于阈值时隐藏网速"
                    )
                    AnimatedVisibility(
                        visible = hideLow,
                        enter = fadeIn(
                            animationSpec = folmeSpring(damping = 0.9f, response = 0.28f)
                        ) + expandVertically(),
                        exit = fadeOut(
                            animationSpec = folmeSpring(damping = 0.9f, response = 0.2f)
                        ) + shrinkVertically()
                    ) {
                        Column {
                            GroupDivider()
                            TextField(
                                value = threshold,
                                onValueChange = {
                                    if (it.all(Char::isDigit)) {
                                        threshold = it
                                        saveString("networkSpeedLowThreshold", it)
                                    }
                                },
                                label = "阈值 (KB/s)",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private val RefreshIcon: ImageVector by lazy {
    val nodes = PathParser().parsePathString(
        "M17.65 6.35C16.2 4.9 14.21 4 12 4c-4.42 0-7.99 3.58-7.99 8s3.57 8 7.99 8c3.73 0 6.84-2.55 7.73-6h-2.08c-.82 2.33-3.04 4-5.65 4-3.31 0-6-2.69-6-6s2.69-6 6-6c1.66 0 3.14.69 4.22 1.78L13 11h7V4l-2.35 2.35z"
    ).toNodes()
    ImageVector.Builder(
        name = "Refresh",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(nodes, fill = SolidColor(Color.Black)).build()
}

private val DeleteIcon: ImageVector by lazy {
    val nodes = PathParser().parsePathString(
        "M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z"
    ).toNodes()
    ImageVector.Builder(
        name = "Delete",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(nodes, fill = SolidColor(Color.Black)).build()
}

private val HomeIcon: ImageVector by lazy {
    val nodes = PathParser().parsePathString(
        "M10 20v-6h4v6h5v-8h3L12 3 2 12h3v8z"
    ).toNodes()
    ImageVector.Builder(
        name = "Home",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(nodes, fill = SolidColor(Color.Black)).build()
}

private val InfoIcon: ImageVector by lazy {
    val nodes = PathParser().parsePathString(
        "M11 7h2v2h-2zm0 4h2v6h-2zm1-9C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8z"
    ).toNodes()
    ImageVector.Builder(
        name = "Info",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(nodes, fill = SolidColor(Color.Black)).build()
}

private data class AppIconData(val painter: Painter, val legacy: Boolean)

@Composable
private fun AppIcon(pkg: String, size: Dp = 40.dp) {
    val context = LocalContext.current
    val icon by produceState<AppIconData?>(initialValue = null, key1 = pkg) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val drawable = context.packageManager.getApplicationIcon(pkg)
                AppIconData(
                    painter = BitmapPainter(
                        drawable.toBitmap(128, 128).asImageBitmap()
                    ),
                    legacy = drawable !is android.graphics.drawable.AdaptiveIconDrawable
                )
            }.getOrNull()
        }
    }
    val shape = RoundedCornerShape(10.dp)
    val zoom = if (icon?.legacy == true) 1.24f else 1f

    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(MiuixTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Image(
                painter = icon!!.painter,
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .scale(zoom),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(
                text = shortName(pkg).take(1),
                fontSize = (size.value * 0.42f).sp,
                color = MiuixTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
private fun GroupDivider() {
    HorizontalDivider(modifier = Modifier.padding(start = 16.dp, end = 16.dp))
}

private enum class SpecType { SWITCH, ARROW }

private data class ToggleSpec(
    val key: String,
    val title: String,
    val summary: String? = null,
    val group: String = "策略",
    val type: SpecType = SpecType.SWITCH
)

private data class FunctionHit(
    val pkg: String,
    val spec: ToggleSpec
)

private fun searchFunctions(query: String): List<FunctionHit> {
    if (query.isBlank()) return emptyList()
    return Targets.SCOPE.flatMap { pkg ->
        toggleSpecs(pkg)
            .filter { spec ->
                spec.title.contains(query, ignoreCase = true) ||
                        spec.summary?.contains(query, ignoreCase = true) == true ||
                        shortName(pkg).contains(query, ignoreCase = true) ||
                        pkg.contains(query, ignoreCase = true)
            }
            .map { FunctionHit(pkg, it) }
    }
}

/** 通过 root 停止目标应用的所有进程，下次打开时 LSPosed 会重新注入。 */
private fun restartScope(
    context: android.content.Context,
    pkg: String,
    notify: (String) -> Unit
) {
    notify("正在重启 ${shortName(pkg)}…")
    LogStore.append(context, "INFO", "重启 ${shortName(pkg)}…")
    thread(name = "restart-$pkg") {
        val cmd = "am force-stop $pkg; pid=\$(pidof $pkg); [ -n \"\$pid\" ] && kill -9 \$pid; true"
        val ok = try {
            val process = ProcessBuilder("su", "-c", cmd)
                .redirectErrorStream(true)
                .start()
            process.inputStream.bufferedReader().readText()
            process.waitFor() == 0
        } catch (t: Throwable) {
            false
        }
        Handler(Looper.getMainLooper()).post {
            val msg = if (ok) "已停止 ${shortName(pkg)}，重新打开后生效"
            else "重启失败，请授予 root 权限"
            notify(msg)
            LogStore.append(context, if (ok) "INFO" else "ERROR", msg)
        }
    }
}

private fun toggleSpecs(pkg: String): List<ToggleSpec> = when (pkg) {
    "com.vivo.daemonService" -> listOf(
        ToggleSpec("muteNotify", "静音异常提示")
    )
    "com.bbk.updater" -> listOf(
        ToggleSpec("noUpdate", "屏蔽系统更新"),
        ToggleSpec(
            "skipVersionCheck",
            "绕过系统版本检查",
            "仅双槽机型可用"
        ),
        ToggleSpec(
            "noSignatureCheck",
            "禁用签名校验",
            "仅双槽机型可用"
        ),
        ToggleSpec("spoofVersion", "伪装系统版本")
    )
    "com.bbk.theme" -> listOf(
        ToggleSpec("themeImport", "允许第三方主题"),
        ToggleSpec(
            "vipUnlock",
            "解锁会员主题",
            "解锁会员状态，跳过试用弹窗"
        )
    )
    "com.vivo.e2ee" -> listOf(
        ToggleSpec(
            "findNetwork",
            "允许查找网络",
            "解决解锁后查找网络无法开启"
        )
    )
    "com.android.packageinstaller" -> listOf(
        ToggleSpec(
            "installerClean",
            "安装器净化",
            "跳过风险检测，隐藏搜索和下载入口"
        )
    )
    "com.android.camera" -> listOf(
        ToggleSpec(
            "cameraZoomStyle",
            "轮盘变焦",
            "将相机变焦控件从滑条改为轮盘",
            "相机"
        )
    )
    "com.android.systemui" -> listOf(
        ToggleSpec(
            "clockShow",
            "显示时钟",
            "关闭后隐藏时钟",
            "状态栏"
        ),
        ToggleSpec(
            "clockSeconds",
            "显示秒",
            null,
            "状态栏"
        ),
        ToggleSpec(
            "networkSpeed",
            "网速显示",
            "方向、对齐、刷新、低速隐藏",
            "状态栏",
            SpecType.ARROW
        ),
        ToggleSpec(
            "doubleTapSleep",
            "双击状态栏锁屏",
            "双击状态栏空白处息屏",
            "状态栏"
        ),
        ToggleSpec(
            "hideClearAll",
            "隐藏底部 X",
            "隐藏通知栏底部的全部清除按钮",
            "通知"
        )
    )
    else -> emptyList()
}

private fun shortName(pkg: String): String {
    val real = AppLabels.of(pkg)
    if (real != pkg && real.isNotBlank()) return real
    return when (pkg) {
        "com.vivo.daemonService" -> "vivo服务"
        "com.bbk.updater" -> "系统更新"
        "com.bbk.theme" -> "主题商店"
        "com.vivo.e2ee" -> "vivo查找"
        "com.android.packageinstaller" -> "安装器"
        "com.android.systemui" -> "系统界面"
        "com.android.camera" -> "相机"
        else -> pkg
    }
}

private fun importThemeUri(
    context: android.content.Context,
    uri: Uri,
    notify: (String) -> Unit
) {
    notify("正在读取文件…")
    thread(name = "theme-pick") {
        try {
            val name = queryDisplayName(context, uri)
                ?: "theme_${System.currentTimeMillis()}.itz"
            if (!name.endsWith(".itz", ignoreCase = true)) {
                throw IllegalStateException("请选择 .itz 主题文件")
            }
            val safeName = name.substringAfterLast('/').replace("'", "_")
            val dir = File(context.cacheDir, "theme_import").apply { mkdirs() }
            val temp = File(dir, safeName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                temp.outputStream().use { output -> input.copyTo(output) }
            } ?: throw IllegalStateException("无法读取所选文件")
            importThemeFile(context, temp.absolutePath, notify)
        } catch (t: Throwable) {
            Handler(Looper.getMainLooper()).post {
                notify(t.message ?: "读取文件失败")
            }
        }
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String? =
    runCatching {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()

private fun importThemeFile(
    context: android.content.Context,
    path: String,
    notify: (String) -> Unit
) {
    notify("正在导入…")
    thread(name = "theme-import-file") {
        var ok = false
        var message = "导入失败"
        var targetDir = ""
        try {
            val name = File(path).name.replace("'", "_")
            if (!name.endsWith(".itz", ignoreCase = true)) {
                throw IllegalStateException("不是 .itz 文件")
            }
            val probe = File(context.cacheDir, "import_probe.itz")
            val probeCmd = "cp '$path' '${probe.absolutePath}' && chmod 644 '${probe.absolutePath}'"
            val probeProcess = ProcessBuilder("su", "-c", probeCmd)
                .redirectErrorStream(true)
                .start()
            probeProcess.inputStream.bufferedReader().readText()
            if (probeProcess.waitFor() != 0 || !probe.exists()) {
                throw IllegalStateException("读取文件失败，请确认已授予 root")
            }
            val target = detectImportTarget(probe)
            probe.delete()

            val themeUid = runCatching {
                context.packageManager.getApplicationInfo(THEME_PKG, 0).uid
            }.getOrDefault(-1)
            val dest = "${target.dir}/$name"
            val owner = if (themeUid > 0) {
                "(chown $themeUid:$themeUid '${target.dir}' '$dest' 2>/dev/null || true) && "
            } else {
                ""
            }
            val cmd = "mkdir -p '${target.dir}' && cp '$path' '$dest' && " +
                    owner +
                    "chmod 777 '$dest' && " +
                    "(chcon u:object_r:vivo_data_file:s0:c512,c768 '$dest' 2>/dev/null || true)"
            val process = ProcessBuilder("su", "-c", cmd)
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader().readText()
            if (process.waitFor() != 0) {
                throw IllegalStateException("写入主题目录失败：${output.trim()}")
            }
            ok = true
            targetDir = target.dir
            message = "已导入${target.label} $name"

            if (targetDir.endsWith("/T")) {
                runCatching {
                    ProcessBuilder("su", "-c", "am force-stop $THEME_PKG")
                        .redirectErrorStream(true)
                        .start()
                        .waitFor()
                }
            }
        } catch (t: Throwable) {
            message = t.message ?: "导入失败"
        }
        runCatching {
            val source = File(path)
            if (source.absolutePath.startsWith(context.cacheDir.absolutePath)) {
                source.delete()
            }
        }
        Handler(Looper.getMainLooper()).post {
            notify(message)
            LogStore.append(context, if (ok) "INFO" else "ERROR", message)
            if (ok && targetDir.endsWith("/T")) openThemeStore(context, notify)
        }
    }
}

private data class ImportTarget(val dir: String, val label: String)

/** 按包内目录判断这是主题还是字体/壁纸/图标等子资源，分别放进对应扫描目录。 */
private fun detectImportTarget(file: File): ImportTarget {
    val names = runCatching {
        java.util.zip.ZipFile(file).use { zip ->
            zip.entries().asSequence().take(800).map { it.name }.toList()
        }
    }.getOrDefault(emptyList())
    fun has(prefix: String) = names.any { it == prefix || it.startsWith("$prefix/") }
    fun hasSuffix(suffix: String) = names.any { it.endsWith(suffix, ignoreCase = true) }

    return when {
        has("lockscreen") || has("vivo") || has("launcher") ||
                has("com.bbk.launcher2") || has("com.android.systemui") ||
                names.any { it == "config.xml" } ->
            ImportTarget("$THEME_BASE_DIR/T", "主题")
        has("screenclock") -> ImportTarget("$THEME_BASE_DIR/C", "熄屏样式")
        has("fonts") || hasSuffix(".ttf") -> ImportTarget("$THEME_BASE_DIR/F", "字体")
        has("themeicon") -> ImportTarget("$THEME_BASE_DIR/I", "图标")
        has("behavior") -> ImportTarget("$THEME_BASE_DIR/B", "行为壁纸")
        has("widget") -> ImportTarget("$THEME_BASE_DIR/Widget", "组件")
        has("inputmethod") -> ImportTarget("$THEME_BASE_DIR/I2", "输入法皮肤")
        has("videoringtone") -> ImportTarget("$THEME_BASE_DIR/V", "视频铃声")
        has("com.vivo.systemuiplugin") -> ImportTarget("$THEME_BASE_DIR/C2", "控制中心")
        has("wallpaper") || has("content") -> ImportTarget("$THEME_BASE_DIR/W", "壁纸")
        has("icons") -> ImportTarget("$THEME_BASE_DIR/I", "图标")
        else -> ImportTarget("$THEME_BASE_DIR/T", "主题")
    }
}

private fun openThemeStore(context: android.content.Context, notify: (String) -> Unit) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("themelocal://themehost")).apply {
        setPackage(THEME_PKG)
        addCategory(Intent.CATEGORY_DEFAULT)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        notify("请手动打开主题商店的本地主题")
    }
}
