package com.opencloudgaming.opennow

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DisplaySettings
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.opencloudgaming.opennow.ui.controls.ControlActionRow
import com.opencloudgaming.opennow.ui.controls.ControlNavigationRow
import com.opencloudgaming.opennow.ui.controls.ControlSection
import com.opencloudgaming.opennow.ui.controls.LocalControlRowStyle
import com.opencloudgaming.opennow.ui.controls.LocalControlSectionStyle
import com.opencloudgaming.opennow.ui.controls.controlRowStyle
import com.opencloudgaming.opennow.ui.controls.controlSectionStyle
import com.opencloudgaming.opennow.ui.theme.AppAppearanceMode
import com.opencloudgaming.opennow.ui.theme.LocalAppAppearanceMode
import com.opencloudgaming.opennow.ui.theme.LocalAppAppearanceSetter
import com.opencloudgaming.opennow.ui.theme.LocalReduceMotion
import com.opencloudgaming.opennow.ui.theme.OpenNowPalette
import com.opencloudgaming.opennow.ui.theme.statusNoticeColor
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Aliases onto the shared token layer — these used to be a byte-for-byte copy of the palette in
// OpenNowScreens.kt, which meant any colour change had to be made twice or the two would drift.
internal val SettingsPanel = OpenNowPalette.Panel
internal val SettingsPanelAlt = OpenNowPalette.PanelAlt
internal val SettingsText = OpenNowPalette.TextPrimary
internal val SettingsTextMuted = OpenNowPalette.TextMuted
internal val PHONE_NAV_RAIL_MAX_SMALLEST_WIDTH = 600.dp
internal val APP_NAV_RAIL_WIDTH = 80.dp
internal const val PHONE_ULTRAWIDE_MIN_STREAM_ASPECT = 2.2f
internal const val PHONE_ULTRAWIDE_MIN_VIEWPORT_ASPECT = 2.0f
internal val LocalSettingsControllerNavigationEnabled = androidx.compose.runtime.staticCompositionLocalOf { false }
private val SettingsFocusTopClearance = 16.dp
private val SettingsFocusBottomClearance = 40.dp

internal fun settingsFocusScrollDistance(
    itemOffsetPx: Float,
    itemSizePx: Float,
    containerSizePx: Float,
    topClearancePx: Float,
    bottomClearancePx: Float,
): Float {
    if (itemSizePx <= 0f || containerSizePx <= 0f || itemSizePx >= containerSizePx) return 0f
    val availableClearance = (containerSizePx - itemSizePx).coerceAtLeast(0f)
    val requestedClearance = topClearancePx.coerceAtLeast(0f) + bottomClearancePx.coerceAtLeast(0f)
    val clearanceScale = if (requestedClearance > availableClearance && requestedClearance > 0f) {
        availableClearance / requestedClearance
    } else {
        1f
    }
    val safeTop = topClearancePx.coerceAtLeast(0f) * clearanceScale
    val safeBottom = containerSizePx - bottomClearancePx.coerceAtLeast(0f) * clearanceScale
    val itemBottom = itemOffsetPx + itemSizePx
    return when {
        itemOffsetPx < safeTop -> itemOffsetPx - safeTop
        itemBottom > safeBottom -> itemBottom - safeBottom
        else -> 0f
    }
}

internal data class SettingsChoiceOption(val value: String, val label: String)
internal data class ChoiceMenuOption(
    val value: String,
    val label: String,
    val enabled: Boolean = true,
    val badge: String? = null,
)

internal data class AndroidCodecChoicePresentation(
    val effectiveCodec: VideoCodec,
    val options: List<ChoiceMenuOption>,
    val selectedLabel: String,
)

/** One codec availability presentation shared by Settings and first-run custom setup. */
internal fun androidCodecChoicePresentation(
    stream: StreamSettings,
    codecReport: RuntimeCodecReport?,
    comingSoonLabel: String,
    unavailableLabel: String,
): AndroidCodecChoicePresentation {
    val settingsAvailableStream = stream.withAndroidSettingsAvailability()
    val effectiveCodec = settingsAvailableStream.adjustedForDevice(codecReport).codec
    return AndroidCodecChoicePresentation(
        effectiveCodec = effectiveCodec,
        options = VideoCodec.entries.map { codec ->
            val launchUsable = codecReport
                ?.capabilities
                ?.firstOrNull { it.codec == codec }
                ?.streamingDecoderUsableForLaunch()
                ?: true
            val settingsAvailable = codec.availableForAndroidSettings()
            val available = settingsAvailable && launchUsable
            ChoiceMenuOption(
                value = codec.name,
                label = codec.name,
                enabled = available,
                badge = when {
                    available -> null
                    !settingsAvailable -> comingSoonLabel
                    else -> unavailableLabel
                },
            )
        },
        selectedLabel = if (effectiveCodec == stream.codec) {
            stream.codec.name
        } else {
            "${stream.codec.name} -> ${effectiveCodec.name}"
        },
    )
}

internal enum class SearchTarget {
    Store,
    Library,
    Settings,
}

internal data class LauncherBadge(
    val iconRes: Int,
    val name: String,
    val background: Color,
    val foreground: Color = Color.White,
)

internal fun shouldEnableSettingsControllerNavigation(
    tvProfile: Boolean,
    controllerFamily: AndroidControllerFamily?,
    gamingHandheld: Boolean,
): Boolean = tvProfile || controllerFamily != null || gamingHandheld

private val keyboardLayoutOptions = listOf(
    SettingsChoiceOption("en-US", "English (US)"),
    SettingsChoiceOption("en-GB", "English (UK)"),
    SettingsChoiceOption("tr-TR", "Turkish Q"),
    SettingsChoiceOption("de-DE", "German"),
    SettingsChoiceOption("fr-FR", "French"),
    SettingsChoiceOption("es-ES", "Spanish"),
    SettingsChoiceOption("es-MX", "Spanish (Latin America)"),
    SettingsChoiceOption("it-IT", "Italian"),
    SettingsChoiceOption("pt-PT", "Portuguese (Portugal)"),
    SettingsChoiceOption("pt-BR", "Portuguese (Brazil)"),
    SettingsChoiceOption("pl-PL", "Polish"),
    SettingsChoiceOption("ru-RU", "Russian"),
    SettingsChoiceOption("ja-JP", "Japanese"),
    SettingsChoiceOption("ko-KR", "Korean"),
    SettingsChoiceOption("zh-CN", "Chinese (Simplified)"),
    SettingsChoiceOption("zh-TW", "Chinese (Traditional)"),
)

private val gameLanguageOptions = listOf(
    SettingsChoiceOption("en_US", "English (US)"),
    SettingsChoiceOption("en_GB", "English (UK)"),
    SettingsChoiceOption("de_DE", "Deutsch"),
    SettingsChoiceOption("fr_FR", "Français"),
    SettingsChoiceOption("es_ES", "Español (ES)"),
    SettingsChoiceOption("es_MX", "Español (MX)"),
    SettingsChoiceOption("it_IT", "Italiano"),
    SettingsChoiceOption("pt_PT", "Português (PT)"),
    SettingsChoiceOption("pt_BR", "Português (BR)"),
    SettingsChoiceOption("ru_RU", "Русский"),
    SettingsChoiceOption("pl_PL", "Polski"),
    SettingsChoiceOption("tr_TR", "Türkçe"),
    SettingsChoiceOption("ar_SA", "العربية"),
    SettingsChoiceOption("ja_JP", "日本語"),
    SettingsChoiceOption("ko_KR", "한국어"),
    SettingsChoiceOption("zh_CN", "简体中文"),
    SettingsChoiceOption("zh_TW", "繁體中文"),
    SettingsChoiceOption("th_TH", "ไทย"),
    SettingsChoiceOption("vi_VN", "Tiếng Việt"),
    SettingsChoiceOption("id_ID", "Bahasa Indonesia"),
    SettingsChoiceOption("cs_CZ", "Čeština"),
    SettingsChoiceOption("el_GR", "Ελληνικά"),
    SettingsChoiceOption("hu_HU", "Magyar"),
    SettingsChoiceOption("ro_RO", "Română"),
    SettingsChoiceOption("uk_UA", "Українська"),
    SettingsChoiceOption("nl_NL", "Nederlands"),
    SettingsChoiceOption("sv_SE", "Svenska"),
    SettingsChoiceOption("da_DK", "Dansk"),
    SettingsChoiceOption("fi_FI", "Suomi"),
    SettingsChoiceOption("no_NO", "Norsk"),
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SettingsScreen(
    state: OpenNowUiState,
    viewModel: OpenNowViewModel,
    tvProfile: Boolean,
    searchRequested: Boolean,
    searchQuery: String,
    backRequestToken: Int,
    onSearchQueryChange: (String) -> Unit,
    onDetailRouteChange: (Boolean) -> Unit,
    onOpenSearch: () -> Unit,
    spacePresentation: Boolean = false,
    bottomSearch: Boolean = false,
) = BoxWithConstraints(Modifier.fillMaxSize()) {
    val landscape = !tvProfile && !spacePresentation && maxWidth > maxHeight &&
        LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val split = landscape && maxWidth >= 520.dp
    val compact = landscape && maxHeight < 500.dp
    val railWidth = (maxWidth * 0.28f).coerceIn(176.dp, 260.dp)
    var showSessionProxyWarning by remember { mutableStateOf(false) }
    var notificationsOpen by rememberSaveable { mutableStateOf(false) }
    var selectedCategory by rememberSaveable { mutableStateOf<SettingsCategory?>(null) }
    // The default pane is implicit so rotating the landing page back restores the list.
    val displayedCategory = selectedCategory ?: SettingsCategory.Stream.takeIf { split }
    val landingScroll = rememberScrollState()
    val detailScroll = rememberScrollState()
    val searchScroll = rememberScrollState()
    val scrollState = when {
        searchQuery.isNotBlank() -> searchScroll
        displayedCategory == null -> landingScroll
        else -> detailScroll
    }
    val searchFocusRequester = remember { FocusRequester() }
    val detailFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val controllerFamily = rememberPhysicalControllerFamily(enabled = true)
    val touchSettingsContext = LocalContext.current
    val gamingHandheld = remember { isGamingHandheldDevice() }
    val controllerNavigationEnabled = shouldEnableSettingsControllerNavigation(
        tvProfile = tvProfile,
        controllerFamily = controllerFamily,
        gamingHandheld = gamingHandheld,
    )
    val showSearch = searchRequested || searchQuery.isNotBlank()
    val categories = remember(state.settings.developerOptionsUnlocked, state.partner.active) {
        settingsCategories(state.settings.developerOptionsUnlocked).filterNot {
            state.partner.active && it in gfnSupportCategories
        }
    }
    val reduceMotion = LocalReduceMotion.current
    val platformBringIntoViewSpec = LocalBringIntoViewSpec.current
    val density = LocalDensity.current
    val focusTopClearancePx = with(density) { SettingsFocusTopClearance.toPx() }
    val focusBottomClearancePx = with(density) { SettingsFocusBottomClearance.toPx() }
    val settingsBringIntoViewSpec = remember(
        tvProfile,
        platformBringIntoViewSpec,
        focusTopClearancePx,
        focusBottomClearancePx,
    ) {
        if (tvProfile) {
            platformBringIntoViewSpec
        } else {
            object : BringIntoViewSpec {
                override fun calculateScrollDistance(
                    offset: Float,
                    size: Float,
                    containerSize: Float,
                ): Float = settingsFocusScrollDistance(
                    itemOffsetPx = offset,
                    itemSizePx = size,
                    containerSizePx = containerSize,
                    topClearancePx = focusTopClearancePx,
                    bottomClearancePx = focusBottomClearancePx,
                )
            }
        }
    }
    val selectCategory = rememberSettingsSelection<SettingsCategory>(Triple(selectedCategory, showSearch, backRequestToken)) {
        onSearchQueryChange("")
        notificationsOpen = false
        selectedCategory = it
    }
    LaunchedEffect(searchRequested, bottomSearch) {
        if (searchRequested && !bottomSearch) {
            delay(90)
            runCatching { searchFocusRequester.requestFocus() }
            keyboardController?.show()
        }
    }
    LaunchedEffect(categories) {
        if (selectedCategory != null &&
            (settingsCategoryParent(selectedCategory) ?: selectedCategory) !in categories
        ) {
            selectedCategory = null
        }
    }
    LaunchedEffect(state.settingsRouteTarget) {
        val routeTarget = state.settingsRouteTarget ?: return@LaunchedEffect
        val routeCategory = when (routeTarget) {
            SettingsRouteTarget.BugReports -> SettingsCategory.BugReports
            SettingsRouteTarget.Account -> SettingsCategory.Account
            SettingsRouteTarget.Updates -> SettingsCategory.Updates
            SettingsRouteTarget.Stream -> SettingsCategory.Stream
            SettingsRouteTarget.Interface -> SettingsCategory.Interface
        }
        if (selectedCategory != routeCategory || searchQuery.isNotBlank()) {
            onSearchQueryChange("")
            selectedCategory = routeCategory
        }
        viewModel.consumeSettingsRouteTarget(routeTarget)
    }
    BackHandler(enabled = notificationsOpen || (selectedCategory != null && !(split && selectedCategory == SettingsCategory.Stream))) {
        if (notificationsOpen) notificationsOpen = false
        else selectedCategory = settingsCategoryParent(selectedCategory)
    }
    BackHandler(enabled = showSearch && !spacePresentation) { onSearchQueryChange("") }
    LaunchedEffect(searchQuery) {
        if (searchQuery.isNotBlank()) {
            notificationsOpen = false
            searchScroll.scrollTo(0)
        }
    }
    LaunchedEffect(selectedCategory, split, showSearch, notificationsOpen) {
        onDetailRouteChange(showSearch || notificationsOpen || (selectedCategory != null &&
            (!split || settingsCategoryParent(selectedCategory) != null || selectedCategory == SettingsCategory.OnScreenControls)))
    }
    LaunchedEffect(selectedCategory, controllerNavigationEnabled) {
        val detailOpen = selectedCategory != null
        if (detailOpen && !tvProfile) {
            detailScroll.scrollTo(0)
        }
        if (detailOpen && controllerNavigationEnabled && !spacePresentation) {
            delay(90)
            runCatching { detailFocusRequester.requestFocus() }
        }
        if (tvProfile) {
            // Focus can scroll the first control into view while AnimatedContent is
            // still measuring the new route. Reset afterward so every TV detail
            // page opens with its header and remote Back hint fully visible.
            delay(30)
            scrollState.scrollTo(0)
        }
    }
    LaunchedEffect(backRequestToken) {
        if (backRequestToken > 0) {
            if (showSearch) onSearchQueryChange("")
            else if (notificationsOpen) notificationsOpen = false
            else selectedCategory = settingsCategoryParent(selectedCategory)
        }
    }
    DisposableEffect(Unit) {
        onDispose { onDetailRouteChange(false) }
    }
    CompositionLocalProvider(
        LocalSettingsControllerNavigationEnabled provides controllerNavigationEnabled,
        LocalBringIntoViewSpec provides settingsBringIntoViewSpec,
    ) {
        if (showSessionProxyWarning) {
            SessionProxyWarningDialog(
                onCancel = { showSessionProxyWarning = false },
                onEnable = {
                    viewModel.updateStreamSettings { s -> s.copy(sessionProxyEnabled = true) }
                    showSessionProxyWarning = false
                },
            )
        }
        val touchControls: @Composable () -> Unit = {
            OnScreenControlsSettings(
                touch = if (state.xboxActive) state.settings.androidTouch.copy(keyboardModeEnabled = false)
                    else state.settings.androidTouch,
                gamepadOnly = state.xboxActive,
                controlsVisible = if (state.xboxActive) state.settings.showXboxGamepad(tvProfile, controllerFamily != null)
                    else state.settings.androidTouch.enabled,
                onVisibilityChange = { visible ->
                    if (state.xboxActive) viewModel.setXboxTouchControls(visible)
                    else viewModel.updateTouchLayout(null, null) { it.copy(enabled = visible) }
                },
                stream = state.settings.stream,
                onTouchMouseSensitivityChange = { value ->
                    viewModel.updateStreamSettings { it.copy(touchMouseSensitivity = value) }
                },
                presets = state.settings.touchControlPresets,
                gyroscopeAvailable = remember { hasMobileGyroscope(touchSettingsContext) },
                onChange = { updated ->
                    viewModel.updateTouchLayout(null, null) { current ->
                        if (state.xboxActive) updated.withInputPreferencesFrom(current) else updated
                    }
                },
                onPresetsChange = viewModel::updateTouchPresets,
                onBack = { selectedCategory = null },
                modifier = Modifier.fillMaxSize(),
            )
        }
        if (spacePresentation && selectedCategory == SettingsCategory.OnScreenControls) {
            touchControls()
        } else if (spacePresentation) {
            SpaceSettingsLayout(
                state = state,
                viewModel = viewModel,
                selectedCategory = selectedCategory ?: SettingsCategory.General,
                categories = categories,
                controllerFamily = controllerFamily,
                detailFocusRequester = detailFocusRequester,
                onSelectCategory = selectCategory,
                showSessionProxyWarning = { showSessionProxyWarning = true },
            )
        } else {
            Row(Modifier.fillMaxSize()) {
                if (split) {
                    Box(Modifier.width(railWidth)) {
                        SettingsNavigation(
                            state, categories, selectCategory, onOpenSearch,
                            rail = true,
                            active = if (searchQuery.isBlank()) settingsCategoryParent(displayedCategory) ?: displayedCategory else null,
                        )
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                Column(Modifier.weight(1f)) {
                    if (showSearch && !bottomSearch) {
                        NativeSearchField(
                            query = searchQuery,
                            onQueryChange = onSearchQueryChange,
                            placeholder = stringResource(R.string.search_settings),
                            focusRequester = searchFocusRequester,
                            gamepadImeMode = tvProfile,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                    SettingsControlStyle(compact, grouped = !tvProfile) {
                        if (displayedCategory == SettingsCategory.OnScreenControls && searchQuery.isBlank() && !notificationsOpen) {
                            touchControls()
                        } else {
                            SettingsScrollPane(
                                scrollState, tvProfile, compact, split, state.settingsRefreshing, viewModel::refreshSettings,
                            ) {
                                if (notificationsOpen && searchQuery.isBlank()) {
                                    Column(
                                        Modifier.fillMaxWidth().focusGroup(),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        SettingsDetailHeader(
                                            title = stringResource(R.string.settings_section_notifications_popups),
                                            summary = stringResource(R.string.settings_notifications_popups_summary),
                                            tvProfile = tvProfile,
                                            controllerFamily = controllerFamily,
                                            onBack = { notificationsOpen = false },
                                        )
                                        NotificationsPopupsSettingsContent(
                                            settings = state.settings,
                                            onUpdate = viewModel::updateSettings,
                                        )
                                    }
                                } else {
                                    SettingsRouteContent(
                                        targetState = displayedCategory,
                                        reduceMotion = reduceMotion,
                                        depth = ::settingsRouteDepth,
                                    ) { category ->
                                        SettingsBody(
                                            state = state,
                                            viewModel = viewModel,
                                            tvProfile = tvProfile,
                                            controllerFamily = controllerFamily,
                                            searchQuery = searchQuery,
                                            selectedCategory = category,
                                            categories = categories,
                                            detailFocusRequester = detailFocusRequester,
                                            onSelectCategory = selectCategory,
                                            onOpenNotifications = {
                                                onSearchQueryChange("")
                                                notificationsOpen = true
                                            },
                                            onBack = { selectedCategory = settingsCategoryParent(selectedCategory) },
                                            onOpenSearch = onOpenSearch,
                                            split = split,
                                            showSessionProxyWarning = { showSessionProxyWarning = true },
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
}

@Composable
private fun SettingsScrollPane(
    scroll: ScrollState,
    tvProfile: Boolean,
    compact: Boolean,
    split: Boolean,
    refreshing: Boolean,
    onRefresh: () -> Unit,
    content: @Composable () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val gutter = when {
        compact -> 12.dp
        tvProfile || split -> 20.dp
        else -> 16.dp
    }
    SwipeToRefreshContainer(refreshing, onRefresh, Modifier.fillMaxSize(), enabled = !tvProfile) {
        Box(
            Modifier.fillMaxSize()
                .then(if (tvProfile) Modifier.onPreviewKeyEvent {
                    handleVerticalDpadFocusMove(it, focusManager)
                } else Modifier)
                .verticalScroll(scroll)
                .padding(start = gutter, end = gutter, top = if (compact) 8.dp else gutter, bottom = AppScrollEndSpacing),
        ) {
            content()
        }
    }
}

/** Keep 48 dp targets on short landscape screens, trimming only the space around controls. */
@Composable
private fun SettingsControlStyle(compact: Boolean, grouped: Boolean, content: @Composable () -> Unit) = ExpressiveSection {
    val rows = controlRowStyle()
    val sections = controlSectionStyle()
    CompositionLocalProvider(
        LocalControlRowStyle provides rows.copy(
            shape = RoundedCornerShape(22.dp),
            horizontalPadding = if (compact) 8.dp else rows.horizontalPadding,
            verticalPadding = if (compact) 3.dp else 7.dp,
            labelStyle = if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
            labelWeight = FontWeight.SemiBold,
            containerFocused = accentSurface(),
        ),
        LocalControlSectionStyle provides sections.copy(
            grouped = grouped,
            titleColor = MaterialTheme.colorScheme.primary,
            titleStyle = MaterialTheme.typography.titleMedium,
            itemSpacing = if (compact) 4.dp else 8.dp,
        ),
        content = content,
    )
}

private val UNIFIED_SETTINGS_ORDER = listOf(
    SettingsCategory.General,
    SettingsCategory.Stream,
    SettingsCategory.Input,
    SettingsCategory.Interface,
    SettingsCategory.GameAssist,
    SettingsCategory.OnScreenControls,
    SettingsCategory.Overlay,
    SettingsCategory.Recording,
    SettingsCategory.Advanced,
    SettingsCategory.TestNetwork,
    SettingsCategory.RequestGame,
    SettingsCategory.Account,
    SettingsCategory.About,
    SettingsCategory.Changelogs,
    SettingsCategory.Developer,
)

private fun orderedSettingsCategories(categories: List<SettingsCategory>): List<SettingsCategory> {
    val rank = UNIFIED_SETTINGS_ORDER.withIndex().associate { (i, c) -> c to i }
    return categories.sortedBy { rank[it] ?: UNIFIED_SETTINGS_ORDER.size }
}

/** Console settings keep the section rail visible beside the live controls. */
@Composable
private fun SpaceSettingsLayout(
    state: OpenNowUiState,
    viewModel: OpenNowViewModel,
    selectedCategory: SettingsCategory,
    categories: List<SettingsCategory>,
    controllerFamily: AndroidControllerFamily?,
    detailFocusRequester: FocusRequester,
    onSelectCategory: (SettingsCategory) -> Unit,
    showSessionProxyWarning: () -> Unit,
) {
    val sections = orderedSettingsCategories(categories).map { category ->
        SpaceSettingsSection(category.name, stringResource(category.titleRes), stringResource(category.summaryRes), category.icon)
    }
    val stream = state.settings.stream
    val resShort = stream.resolution.substringAfter('x').takeIf { it.isNotBlank() }?.let { "${it}p" } ?: stream.resolution
    val codecLabel = when (stream.codec) {
        VideoCodec.H264 -> "H.264"
        VideoCodec.H265 -> "H.265"
        VideoCodec.AV1 -> "AV1"
    }
    val streamSummary = "$resShort · ${stream.fps} FPS · $codecLabel · ${stream.maxBitrateMbps}M"
    val controllerLabel = when (controllerFamily) {
        AndroidControllerFamily.PlayStation -> "PlayStation"
        AndroidControllerFamily.Nintendo -> "Nintendo"
        AndroidControllerFamily.Xbox -> "Xbox"
        AndroidControllerFamily.Google -> "Stadia / Google"
        AndroidControllerFamily.Generic -> "Gamepad"
        null -> "D-pad / Remote"
    }
    val user = state.authSession?.user
    val tier = user?.membershipTier?.takeIf { it.isNotBlank() }
    val accountLabel = listOfNotNull(
        user?.displayName?.takeIf { it.isNotBlank() } ?: user?.email?.substringBefore('@'),
        tier,
    ).joinToString(" · ").takeIf { it.isNotBlank() }
    val headerInfo = SpaceSettingsHeaderInfo(
        accountLabel = accountLabel,
        streamSummary = streamSummary,
        controllerFamily = controllerFamily,
        controllerLabel = controllerLabel,
    )
    SpaceSettingsFrame(
        sections = sections,
        selectedId = (settingsCategoryParent(selectedCategory) ?: selectedCategory).name,
        onSelect = { id -> onSelectCategory(SettingsCategory.valueOf(id)) },
        headerInfo = headerInfo,
    ) {
        Column(Modifier.fillMaxWidth().focusRequester(detailFocusRequester).focusGroup(),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            SettingsContent(state, viewModel, searchQuery = "", selectedCategory = selectedCategory,
                onSelectCategory = onSelectCategory, showSessionProxyWarning = showSessionProxyWarning)
        }
    }
}


@Composable
private fun SettingsBody(
    state: OpenNowUiState,
    viewModel: OpenNowViewModel,
    tvProfile: Boolean,
    controllerFamily: AndroidControllerFamily?,
    searchQuery: String,
    selectedCategory: SettingsCategory?,
    categories: List<SettingsCategory>,
    detailFocusRequester: FocusRequester,
    onSelectCategory: (SettingsCategory) -> Unit,
    onOpenNotifications: () -> Unit,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    split: Boolean,
    showSessionProxyWarning: () -> Unit,
) {
    when {
        searchQuery.isNotBlank() -> {
            SettingsContent(
                state = state,
                viewModel = viewModel,
                searchQuery = searchQuery,
                selectedCategory = null,
                onSelectCategory = onSelectCategory,
                showSessionProxyWarning = showSessionProxyWarning,
            )
        }
        selectedCategory == null && !tvProfile -> {
            UnifiedSettingsLanding(
                state = state,
                categories = orderedSettingsCategories(categories),
                onSelectCategory = onSelectCategory,
                onOpenNotifications = onOpenNotifications,
                onOpenSearch = onOpenSearch,
            )
        }
        selectedCategory == null -> {
            SettingsNavigation(
                state, orderedSettingsCategories(categories), onSelectCategory, onOpenSearch,
                tvProfile = tvProfile,
            )
        }
        else -> {
            Column(
                Modifier.fillMaxWidth().then(if (split) Modifier.focusGroup() else Modifier.lockedFocusGroup()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (split && settingsCategoryParent(selectedCategory) == null) {
                    if (selectedCategory != SettingsCategory.BugReports) {
                        Text(
                            stringResource(selectedCategory.titleRes),
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                } else {
                    SettingsDetailHeader(
                        title = if (selectedCategory == SettingsCategory.BugReports) "" else stringResource(selectedCategory.titleRes),
                        summary = if (tvProfile && selectedCategory != SettingsCategory.BugReports) stringResource(selectedCategory.summaryRes) else null,
                        tvProfile = tvProfile,
                        controllerFamily = controllerFamily,
                        onBack = onBack,
                    )
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .focusRequester(detailFocusRequester)
                        .focusGroup(),
                ) {
                    SettingsContent(
                        state = state,
                        viewModel = viewModel,
                        searchQuery = searchQuery,
                        selectedCategory = selectedCategory,
                        onSelectCategory = onSelectCategory,
                        showSessionProxyWarning = showSessionProxyWarning,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsContent(
    state: OpenNowUiState,
    viewModel: OpenNowViewModel,
    searchQuery: String,
    selectedCategory: SettingsCategory?,
    onSelectCategory: (SettingsCategory) -> Unit,
    showSessionProxyWarning: () -> Unit,
) {
    if (selectedCategory in gfnSupportCategories && !state.partner.active) {
        if (selectedCategory == SettingsCategory.RequestGame) {
            RequestGamePanel()
        } else {
            key(state.authSession?.user?.userId, state.authSession?.provider ?: state.selectedProvider) {
                NetworkTestPanel(
                    stream = state.settings.stream,
                    onOpenStream = { onSelectCategory(SettingsCategory.Stream) },
                    test = viewModel::testNetwork,
                )
            }
        }
        return
    }
    val settings = state.settings
    val context = LocalContext.current
    val changelogs by produceState(emptyList<ChangelogEntry>(), context) {
        value = withContext(Dispatchers.IO) { ChangelogRepository(context).entries }
    }
    if (selectedCategory == SettingsCategory.Changelogs && searchQuery.isBlank()) {
        ChangelogSettingsContent(changelogs)
        return
    }
    val deviceHasBattery = rememberDeviceHasBattery()
    val fallbackMembershipTier = state.activeCloudAccount?.membershipTier
    val partnerActive = state.partner.active
    var pendingMicrophoneMode by remember { mutableStateOf<MicrophoneMode?>(null) }
    var showStreamMenuShortcutDialog by remember { mutableStateOf(false) }
    var showBugReportDialog by rememberSaveable { mutableStateOf(false) }
    val recordingFolderName by produceState<String?>(null, context, settings.recordingDirectoryUri) {
        value = settings.recordingDirectoryUri?.let { folder ->
            withContext(Dispatchers.IO) { StreamCaptureDestination.folderName(context, folder) }
        }
    }
    val recordingFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) {
            if (StreamCaptureDestination.rememberFolder(context, uri)) {
                viewModel.updateSettings(state.settings.copy(recordingDirectoryUri = uri.toString()))
            } else {
                Toast.makeText(context, R.string.stream_record_folder_permission_failed, Toast.LENGTH_LONG).show()
            }
        }
    }
    val microphonePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val requestedMode = pendingMicrophoneMode
        pendingMicrophoneMode = null
        if (granted && requestedMode != null) {
            viewModel.updateSettings(
                settings.copy(
                    stream = settings.stream.copy(microphoneMode = requestedMode),
                ),
            )
        } else if (!granted) {
            Toast.makeText(
                context,
                context.getString(R.string.settings_microphone_permission_denied),
                Toast.LENGTH_LONG,
            ).show()
        }
    }
    if (showStreamMenuShortcutDialog) {
        AndroidStreamMenuShortcutDialog(
            currentShortcut = settings.streamMenuShortcut,
            onShortcutChange = { shortcut ->
                viewModel.updateSettings(settings.copy(streamMenuShortcut = shortcut))
                showStreamMenuShortcutDialog = false
            },
            onDismiss = { showStreamMenuShortcutDialog = false },
        )
    }
    if (showBugReportDialog) {
        CompletedSessionBugReportDialog(
            submission = state.bugReportSubmission,
            versionCheck = state.bugReportVersionCheck,
            update = state.androidUpdate,
            experimentalNvstEnabled = state.settings.stream.experimentalNvst,
            onSubmit = { title, description, knownIssueOverrideKey, details, files ->
                viewModel.submitBugReport(title, description, knownIssueOverrideKey, details, files)
            },
            onReset = viewModel::resetBugReportSubmission,
            onVersionCheck = viewModel::verifyBugReportVersion,
            onOpenUpdate = viewModel::performAndroidUpdatePrimaryAction,
            preflightProvider = {
                buildBugReportPreflightDeck(
                    BugReportPreflightEvidence(
                        requestedSettings = state.settings.stream,
                        recommendedSettings = state.recommendedStreamSettings,
                        nativeLowLatencyDecoderEnabled = state.settings.nativeLowLatencyDecoder,
                        runtimeDiagnostics = AndroidRuntimeDiagnostics.snapshot(context),
                        sessionReport = state.sessionReport,
                        codecReport = state.codecReport,
                        androidTvProfile = state.androidTvProfile,
                        serverZone = state.streamSession?.zone,
                        manuallySelectedServer = state.manuallySelectedServerForReport,
                        inputDiagnostics = NativeInputDiagnostics.snapshot(),
                    ),
                )
            },
            descriptionRes = R.string.bug_report_describe_english_from_settings,
            onDismiss = {
                if (!state.bugReportSubmission.uploading) {
                    val submitted = state.bugReportSubmission.submitted
                    showBugReportDialog = false
                    viewModel.resetBugReportSubmission()
                    if (submitted) viewModel.refreshBugReportThreads()
                }
            },
        )
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    if (selectedCategory == SettingsCategory.Stream && settings.stream.shouldWarnAboutHighSettings()) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer,
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.settings_high_settings_warning_title), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.settings_high_settings_warning_body), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    val updates = SettingsCategory.Updates
    if (selectedCategory == SettingsCategory.General && searchQuery.isBlank()) {
        GeneralSettingsStyle { _ ->
            ControlNavigationRow(
                label = stringResource(updates.titleRes),
                leadingIcon = updates.icon,
                value = if (state.androidUpdate.visibleNoticeKey(state.dismissedAndroidUpdateNoticeKey) != null)
                    updateStatusTitle(state.androidUpdate) else null,
                onClick = { onSelectCategory(updates) },
            )
        }
    }
    CategorySettingsSection(selectedCategory, updates, searchQuery, stringResource(updates.titleRes),
        "update", "updates", "disable update checking", "checking", "check", "download", "install", "apk") {
        if (state.androidUpdate.apkUpdatesAllowed) {
            SettingSwitch(stringResource(R.string.settings_disable_update_checking), !settings.autoCheckForUpdates) { disabled ->
                viewModel.updateSettings(settings.copy(autoCheckForUpdates = !disabled))
            }
        }
        AndroidUpdatePanel(state = state, viewModel = viewModel)
    }
    val gameLanguageLabel = stringResource(R.string.settings_game_language)
    CategorySettingsSection(
        selectedCategory, SettingsCategory.General, searchQuery, stringResource(R.string.settings_section_language),
        "language", "locale", "english", "system default", "app language", "game language",
        "Portuguese", "Português", gameLanguageLabel, generalIcon = Icons.Rounded.Language,
    ) {
                val appLocale = currentAndroidAppLocale(context)
                val systemDefaultLabel = stringResource(R.string.app_language_system_default)
                val languageOptions = listOf(
                    ChoiceMenuOption(ANDROID_APP_LANGUAGE_SYSTEM, systemDefaultLabel),
                    ChoiceMenuOption(ANDROID_APP_LANGUAGE_ENGLISH, stringResource(R.string.app_language_english)),
                    ChoiceMenuOption(ANDROID_APP_LANGUAGE_ARABIC, stringResource(R.string.app_language_arabic)),
                    ChoiceMenuOption(ANDROID_APP_LANGUAGE_GERMAN, stringResource(R.string.app_language_german)),
                    ChoiceMenuOption(ANDROID_APP_LANGUAGE_SPANISH, stringResource(R.string.app_language_spanish)),
                    ChoiceMenuOption(ANDROID_APP_LANGUAGE_FRENCH, stringResource(R.string.app_language_french)),
                    ChoiceMenuOption(ANDROID_APP_LANGUAGE_INDONESIAN, stringResource(R.string.app_language_indonesian)),
                    ChoiceMenuOption(ANDROID_APP_LANGUAGE_JAPANESE, stringResource(R.string.app_language_japanese)),
                    ChoiceMenuOption(ANDROID_APP_LANGUAGE_KOREAN, stringResource(R.string.app_language_korean)),
                    ChoiceMenuOption(ANDROID_APP_LANGUAGE_DUTCH, stringResource(R.string.app_language_dutch)),
                    ChoiceMenuOption(ANDROID_APP_LANGUAGE_POLISH, stringResource(R.string.app_language_polish)),
                    ChoiceMenuOption(ANDROID_APP_LANGUAGE_PORTUGUESE, stringResource(R.string.app_language_portuguese)),
                    ChoiceMenuOption(ANDROID_APP_LANGUAGE_ROMANIAN, stringResource(R.string.app_language_romanian)),
                    ChoiceMenuOption(ANDROID_APP_LANGUAGE_RUSSIAN, stringResource(R.string.app_language_russian)),
                    ChoiceMenuOption(ANDROID_APP_LANGUAGE_TURKISH, stringResource(R.string.app_language_turkish)),
                    ChoiceMenuOption(ANDROID_APP_LANGUAGE_VIETNAMESE, stringResource(R.string.app_language_vietnamese)),
                    ChoiceMenuOption(ANDROID_APP_LANGUAGE_SIMPLIFIED_CHINESE, stringResource(R.string.app_language_simplified_chinese)),
                )
                ChoiceMenuRow(
                    label = stringResource(R.string.settings_app_language),
                    options = languageOptions,
                    selectedLabel = if (appLocale.selectedLanguageTag.isBlank()) {
                        "$systemDefaultLabel (${appLocale.effectiveLanguageTag.ifBlank { "unknown" }})"
                    } else {
                        languageOptions.firstOrNull { it.value == appLocale.selectedLanguageTag }?.label
                            ?: appLocale.selectedLanguageTag
                    },
                ) { languageTag ->
                    setAndroidAppLanguage(context, languageTag)
                }
                if (!partnerActive) {
                    ChoiceOptionRow(
                        label = gameLanguageLabel,
                        options = gameLanguageOptions,
                        selectedValue = settings.stream.gameLanguage,
                        onSelect = viewModel::updateGameLanguage,
                    )
                }
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.Advanced, searchQuery, stringResource(R.string.settings_nerd_mode), "advanced", "advanced options", "nerd", "experimental", "diagnostics") {
                AdvancedOptionsSettings(settings = settings, viewModel = viewModel)
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.Stream, searchQuery, stringResource(R.string.settings_section_stream_quality), "stream", "quality", "preset", "data saver", "low", "medium", "high", "custom", "resolution", "aspect ratio", "fps", "bitrate") {
                ChoiceMenuRow(
                    label = stringResource(R.string.settings_stream_preset),
                    options = StreamPreset.entries.map { preset ->
                        ChoiceMenuOption(
                            value = preset.name,
                            label = streamPresetLabel(preset),
                        )
                    },
                    selectedLabel = streamPresetLabel(settings.streamPreset),
                ) { value ->
                    viewModel.applyStreamPreset(StreamPreset.valueOf(value))
                }
                state.recommendedStreamSettings?.let { recommended ->
                    Text(
                        stringResource(
                            R.string.settings_detected_recommendation,
                            recommended.recommendationSummary(),
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                val recommendationOverrides = settings.stream.performanceOverridesComparedTo(
                    recommended = state.recommendedStreamSettings,
                    report = state.codecReport,
                )
                val performanceWarningReasons = settings.stream.lowPowerPerformanceWarningReasons(state.codecReport)
                val performanceWarnings = recommendationOverrides.ifEmpty { performanceWarningReasons }
                if (performanceWarnings.isNotEmpty()) {
                    DeviceStreamRecommendationWarning(
                        reasons = performanceWarnings,
                        recommended = state.recommendedStreamSettings,
                    )
                }
                val resolutionChoices = streamResolutionChoicesForAspect(settings.stream.aspectRatio).ifEmpty {
                    streamResolutionChoicesForAspect("16:9")
                }.filter { !partnerActive || it.value in (if (state.xboxActive) XBOX_RESOLUTIONS else BOOSTEROID_RESOLUTIONS) }
                val selectedResolution = if (partnerActive) settings.stream.resolution else normalizeStreamResolutionForAspectAndPlan(
                    settings.stream.resolution,
                    settings.stream.aspectRatio,
                    state.subscriptionInfo,
                    fallbackMembershipTier,
                )
                ChoiceMenuRow(
                    label = stringResource(R.string.settings_resolution),
                    options = resolutionChoices.map { choice ->
                        val available = partnerActive || choice.isAvailableFor(state.subscriptionInfo, fallbackMembershipTier)
                        ChoiceMenuOption(
                            value = choice.value,
                            label = choice.label,
                            enabled = available,
                            badge = if (available) null else choice.requiredPlanLabel,
                        )
                    },
                    selectedLabel = resolutionChoices.firstOrNull { it.value == selectedResolution }?.label ?: selectedResolution,
                ) {
                    viewModel.updateStreamSettings { s -> s.copy(resolution = it) }
                }
                if (!partnerActive) {
                    ChoiceMenuRow(
                        label = stringResource(R.string.settings_aspect_ratio),
                        options = streamAspectRatioOptions().map { aspectRatio ->
                            val choices = streamResolutionChoicesForAspect(aspectRatio)
                            val available = choices.any { it.isAvailableFor(state.subscriptionInfo, fallbackMembershipTier) }
                            ChoiceMenuOption(
                                value = aspectRatio,
                                label = aspectRatio,
                                enabled = available,
                                badge = if (available) null else choices.firstNotNullOfOrNull { it.requiredPlanLabel },
                            )
                        },
                        selectedLabel = settings.stream.aspectRatio,
                    ) {
                        viewModel.updateStreamSettings { s ->
                            s.copy(
                                aspectRatio = it,
                                resolution = normalizeStreamResolutionForAspectAndPlan(
                                    s.resolution,
                                    it,
                                    state.subscriptionInfo,
                                    fallbackMembershipTier,
                                ),
                            )
                        }
                    }
                }
                if (state.xboxActive) {
                    XboxScreenFitRow(settings.xboxScreenFit, viewModel::setXboxScreenFit)
                } else SettingSwitch(
                    label = stringResource(R.string.settings_stretch_stream_to_fit),
                    checked = settings.stretchStreamToFit,
                    onCheckedChange = viewModel::setStretchStreamToFit,
                )
                val maxFps = if (partnerActive) 120 else maxStreamFpsFor(state.subscriptionInfo, fallbackMembershipTier)
                val minFps = if (partnerActive) 60 else 30
                if (!state.xboxActive) NumberSlider(
                    label = stringResource(R.string.settings_fps),
                    value = settings.stream.fps.coerceAtMost(maxFps).toFloat(),
                    min = minFps.toFloat(),
                    max = maxFps.toFloat(),
                    step = minFps.toFloat(),
                    unit = "FPS",
                ) {
                    val fps = it.roundToInt().coerceIn(minFps, maxFps)
                    viewModel.updateStreamSettings { s -> s.copy(fps = fps) }
                }
                NumberSlider(
                    label = stringResource(R.string.settings_bitrate),
                    value = settings.stream.maxBitrateMbps.toFloat(),
                    min = 1f,
                    max = 150f,
                    step = 1f,
                    description = stringResource(R.string.settings_stream_bitrate_help),
                    descriptionProvider = { mbps -> streamBitrateUsageEstimate(mbps) },
                ) {
                    viewModel.updateStreamSettings { s -> s.copy(maxBitrateMbps = it.roundToInt()) }
                }
            }
    if (!partnerActive) {
        CategorySettingsSection(
            selectedCategory, SettingsCategory.Stream, searchQuery, stringResource(R.string.settings_dlss_overrides),
            "stream", "dlss", "nvidia", "dlaa", "super resolution", "upscaling", "frame generation", "ray reconstruction",
        ) {
            DlssOverrideSettings(
                overrides = settings.dlssOverrides,
                subscription = state.subscriptionInfo,
                fallbackMembershipTier = state.authSession?.user?.membershipTier,
                onChange = viewModel::updateDlssOverrides,
            )
        }
    }
    CategorySettingsSection(selectedCategory, SettingsCategory.Stream, searchQuery, stringResource(R.string.settings_section_stream_video), "stream", "video", "codec", "color", "hdr", "sharpening", "native streamer", "low latency", "native decoder", "decoder", "video output", "surface", "webrtc", "texture") {
                if (!partnerActive) {
                    val defaultVideoOutputLabel = stringResource(when (defaultStreamVideoOutput(BuildConfig.PLAY_STORE_RELEASE)) {
                        StreamVideoOutput.MediaCodecSurface -> R.string.settings_video_output_default_surface
                        StreamVideoOutput.WebRtcTexture -> R.string.settings_video_output_default_texture
                        StreamVideoOutput.Default -> R.string.settings_video_output_default
                    })
                    val videoOutputOptions = listOf(
                        SettingsChoiceOption(StreamVideoOutput.Default.name, defaultVideoOutputLabel),
                        SettingsChoiceOption(StreamVideoOutput.MediaCodecSurface.name, stringResource(R.string.settings_video_output_surface)),
                        SettingsChoiceOption(StreamVideoOutput.WebRtcTexture.name, stringResource(R.string.settings_video_output_texture)),
                    )
                    ChoiceOptionRow(
                        stringResource(R.string.settings_video_output),
                        videoOutputOptions,
                        settings.stream.videoOutput.name,
                        description = stringResource(R.string.settings_video_output_desc),
                        selectedDisplayLabel = stringResource(when (settings.stream.videoOutput) {
                            StreamVideoOutput.Default -> R.string.settings_video_output_default
                            StreamVideoOutput.MediaCodecSurface -> R.string.settings_video_output_direct_short
                            StreamVideoOutput.WebRtcTexture -> R.string.settings_video_output_textures_short
                        }),
                    ) { output -> viewModel.updateVideoOutput(StreamVideoOutput.valueOf(output)) }
                }
                val comingSoonLabel = stringResource(R.string.option_coming_soon)
                val unavailableLabel = stringResource(R.string.common_unavailable)
                val h264H265OnlyLabel = stringResource(R.string.settings_av1_ten_bit_badge)
                val settingsAvailableStream = settings.stream.withAndroidSettingsAvailability()
                val codecChoices = androidCodecChoicePresentation(
                    stream = settings.stream,
                    codecReport = state.codecReport,
                    comingSoonLabel = comingSoonLabel,
                    unavailableLabel = unavailableLabel,
                )
                if (!state.xboxActive) ChoiceMenuRow(
                    label = stringResource(R.string.settings_codec),
                    options = codecChoices.options.filter {
                        !partnerActive || it.value in setOf(VideoCodec.H264.name, VideoCodec.AV1.name)
                    },
                    selectedLabel = codecChoices.selectedLabel,
                    description = stringResource(R.string.settings_stream_codec_help),
                ) { value ->
                    val selectedCodec = VideoCodec.valueOf(value)
                    val downgradedTenBit = selectedCodec == VideoCodec.AV1 &&
                        settings.stream.usesTenBitStreamProfile()
                    viewModel.updateStreamSettings { s ->
                        s.copy(codec = selectedCodec).withCodecColorCompatibility()
                    }
                    if (downgradedTenBit) {
                        Toast.makeText(
                            context,
                            context.getString(R.string.settings_av1_ten_bit_downgraded),
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }
                if (!partnerActive) {
                    val effectiveColorQuality = settingsAvailableStream.withCodecColorCompatibility().colorQuality
                    ChoiceMenuRow(
                        label = stringResource(R.string.settings_color),
                        options = ColorQuality.entries.map { quality ->
                            val available = quality.availableForCodec(settingsAvailableStream.codec)
                            ChoiceMenuOption(
                                value = quality.name,
                                label = quality.label,
                                enabled = available,
                                badge = when {
                                    available -> null
                                    settingsAvailableStream.codec == VideoCodec.AV1 && quality == ColorQuality.TenBit420 -> h264H265OnlyLabel
                                    else -> comingSoonLabel
                                },
                            )
                        },
                        selectedLabel = if (effectiveColorQuality == settings.stream.colorQuality) {
                            settings.stream.colorQuality.label
                        } else {
                            "${settings.stream.colorQuality.label} -> ${effectiveColorQuality.label}"
                        },
                        description = stringResource(R.string.settings_stream_color_help),
                    ) { value ->
                        viewModel.updateStreamSettings { s ->
                            val color = ColorQuality.valueOf(value)
                            s.copy(colorQuality = color, hdrEnabled = s.hdrEnabled && color.isTenBit())
                                .withCodecColorCompatibility()
                        }
                    }
                    if (settingsAvailableStream.codec == VideoCodec.AV1) {
                        Text(
                            stringResource(R.string.settings_av1_ten_bit_hint),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    HdrStreamSetting(
                        settings = settings,
                        planAllowed = settings.nerdMode && hasHdrStreamingPlan(state.subscriptionInfo, fallbackMembershipTier),
                        codecReport = state.codecReport,
                        onChange = viewModel::setHdrEnabled,
                    )
                    SettingSwitch(
                        label = stringResource(R.string.stream_panel_sharpening),
                        checked = settings.stream.streamSharpeningEnabled && !settingsAvailableStream.hdrEnabled,
                        enabled = !settingsAvailableStream.hdrEnabled,
                        description = stringResource(R.string.settings_stream_sharpening_desc),
                    ) {
                        viewModel.updateStreamSettings { s -> s.copy(streamSharpeningEnabled = it) }
                    }
                    if (settings.stream.streamSharpeningEnabled && !settingsAvailableStream.hdrEnabled) {
                        NumberSlider(
                            label = stringResource(R.string.stream_panel_sharpening_amount),
                            value = settings.stream.streamSharpeningAmount,
                            min = 0f,
                            max = 1f,
                            step = 0.05f,
                            description = stringResource(R.string.settings_stream_sharpening_amount_desc),
                        ) {
                            viewModel.updateStreamSettings { s -> s.copy(streamSharpeningAmount = it) }
                        }
                    }
                    SettingSwitch(
                        label = stringResource(R.string.settings_native_streamer),
                        checked = settings.nativeLowLatencyDecoder,
                        description = stringResource(R.string.settings_native_streamer_desc),
                    ) { enabled ->
                        viewModel.updateSettings(settings.copy(nativeLowLatencyDecoder = enabled))
                    }
                }
            }
    if (!partnerActive) {
        CategorySettingsSection(selectedCategory, SettingsCategory.Stream, searchQuery, stringResource(R.string.settings_section_stream_connection), "stream", "connection", "network", "region", "session proxy", "proxy") {
                    SettingSwitch(
                        label = stringResource(R.string.settings_browser_client_mode),
                        checked = settings.stream.browserClientMode,
                        description = stringResource(R.string.settings_browser_client_mode_desc),
                    ) { enabled ->
                        viewModel.updateStreamSettings { s -> s.copy(browserClientMode = enabled) }
                    }
                    if ((state.authSession?.provider ?: state.selectedProvider).supportsRegionSelection) {
                        ChoiceRow(stringResource(R.string.settings_region), listOf(stringResource(R.string.option_auto)) + state.regions.map { it.name }, state.regions.firstOrNull { it.url == settings.stream.region }?.name ?: stringResource(R.string.option_auto)) { label ->
                            val url = state.regions.firstOrNull { it.name == label }?.url.orEmpty()
                            viewModel.updateStreamSettings { s -> s.copy(region = url) }
                        }
                    }
                    SettingSwitch(stringResource(R.string.settings_session_proxy), settings.stream.sessionProxyEnabled) { enabled ->
                        if (enabled) {
                            showSessionProxyWarning()
                        } else {
                            viewModel.updateStreamSettings { s -> s.copy(sessionProxyEnabled = false) }
                        }
                    }
                    Text(
                        stringResource(R.string.settings_session_proxy_hint),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (settings.stream.sessionProxyEnabled) {
                        OutlinedTextField(
                            value = settings.stream.sessionProxyUrl,
                            onValueChange = { value -> viewModel.updateStreamSettings { s -> s.copy(sessionProxyUrl = value) } },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text(stringResource(R.string.settings_session_proxy_url)) },
                            placeholder = { Text("http://127.0.0.1:8080") },
                        )
                    }
                }
    }
    CategorySettingsSection(selectedCategory, SettingsCategory.Recording, searchQuery, stringResource(R.string.settings_section_recording_output), "recording", "recordings", "video", "mp4", "bitrate", "fps", "sharpness", "nitidez", "gravação", "upscale", "microphone", "camera", "narration") {
                ControlActionRow(
                    label = stringResource(R.string.settings_recording_folder),
                    actionLabel = stringResource(R.string.settings_recording_folder_choose),
                    value = recordingFolderName
                        ?: stringResource(if (settings.recordingDirectoryUri == null) {
                            R.string.settings_recording_folder_not_set
                        } else {
                            R.string.settings_recording_folder_selected
                        }),
                    onClick = { StreamCaptureDestination.launchFolderPicker(context, recordingFolderLauncher) },
                )
                Text(
                    stringResource(R.string.settings_recording_next_session_hint),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
                SettingSwitch(
                    label = stringResource(R.string.settings_recording_microphone),
                    checked = settings.stream.recordingMicrophoneEnabled,
                    description = stringResource(R.string.settings_recording_microphone_desc),
                ) { enabled -> viewModel.updateRecordingSettings { it.copy(recordingMicrophoneEnabled = enabled) } }
                SettingSwitch(
                    label = stringResource(R.string.settings_recording_camera),
                    checked = settings.stream.recordingCameraEnabled,
                    description = stringResource(R.string.settings_recording_camera_desc),
                ) { enabled -> viewModel.updateRecordingSettings { it.copy(recordingCameraEnabled = enabled) } }
                SettingSwitch(
                    label = stringResource(R.string.settings_recording_auto_bitrate),
                    checked = settings.stream.recordingBitrateMbps == 0,
                    description = stringResource(R.string.settings_recording_auto_bitrate_desc),
                ) { automatic ->
                    viewModel.updateRecordingSettings { stream ->
                        stream.copy(recordingBitrateMbps = if (automatic) 0 else stream.recordingBitrateMbps.takeIf { it in 2..50 } ?: 12)
                    }
                }
                if (settings.stream.recordingBitrateMbps > 0) {
                    NumberSlider(
                        label = stringResource(R.string.settings_recording_bitrate),
                        value = settings.stream.recordingBitrateMbps.coerceIn(2, 50).toFloat(),
                        min = 2f,
                        max = 50f,
                        step = 1f,
                        unit = stringResource(R.string.settings_recording_bitrate_unit),
                        description = stringResource(R.string.settings_recording_bitrate_desc),
                    ) { bitrate -> viewModel.updateRecordingSettings { it.copy(recordingBitrateMbps = bitrate.roundToInt()) } }
                }
                val recordingFpsOptions = listOf(
                    ChoiceMenuOption("0", stringResource(R.string.settings_recording_fps_auto)),
                    ChoiceMenuOption("24", stringResource(R.string.settings_recording_fps_24)),
                    ChoiceMenuOption("30", stringResource(R.string.settings_recording_fps_30)),
                    ChoiceMenuOption("60", stringResource(R.string.settings_recording_fps_60)),
                )
                ChoiceMenuRow(
                    label = stringResource(R.string.settings_recording_fps),
                    options = recordingFpsOptions,
                    selectedLabel = if (settings.stream.recordingFps == 0) stringResource(R.string.option_auto)
                        else "${settings.stream.recordingFps} FPS",
                    description = stringResource(R.string.settings_recording_fps_desc),
                ) { value -> viewModel.updateRecordingSettings { it.copy(recordingFps = value.toIntOrNull() ?: 0) } }
                SettingSwitch(
                    label = stringResource(R.string.settings_recording_sharpness),
                    checked = settings.stream.recordingSharpeningEnabled,
                    description = stringResource(R.string.settings_recording_sharpness_desc),
                ) { enabled -> viewModel.updateRecordingSettings { it.copy(recordingSharpeningEnabled = enabled) } }
                if (settings.stream.recordingSharpeningEnabled) {
                    NumberSlider(
                        label = stringResource(R.string.settings_recording_sharpness_amount),
                        value = settings.stream.recordingSharpeningAmount,
                        min = 0f,
                        max = 1f,
                        step = 0.05f,
                        description = stringResource(R.string.settings_recording_sharpness_amount_desc),
                    ) { amount -> viewModel.updateRecordingSettings { it.copy(recordingSharpeningAmount = amount) } }
                }
            }
        CategorySettingsSection(selectedCategory, SettingsCategory.Input, searchQuery, stringResource(R.string.settings_section_audio_keyboard), "input", "microphone", "mic", "voice", "audio", "keyboard", "shortcut", "layout", "language", "clipboard", "paste", "back", "esc", "escape") {
                SettingSwitch(
                    label = stringResource(R.string.settings_low_latency_game_audio),
                    checked = settings.lowLatencyGameAudio,
                    description = stringResource(R.string.settings_low_latency_game_audio_desc),
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(lowLatencyGameAudio = enabled))
                }
                SettingSwitch(
                    label = stringResource(R.string.settings_microphone),
                    checked = settings.stream.microphoneMode != MicrophoneMode.Disabled,
                    description = stringResource(R.string.settings_microphone_desc),
                ) { enabled ->
                    if (!enabled) {
                        viewModel.updateSettings(
                            settings.copy(
                                stream = settings.stream.copy(microphoneMode = MicrophoneMode.Disabled),
                            ),
                        )
                    } else if (
                        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        viewModel.updateSettings(
                            settings.copy(
                                stream = settings.stream.copy(microphoneMode = MicrophoneMode.VoiceActivity),
                            ),
                        )
                    } else {
                        pendingMicrophoneMode = MicrophoneMode.VoiceActivity
                        microphonePermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
                ChoiceOptionRow(stringResource(R.string.settings_keyboard_layout), keyboardLayoutOptions, settings.stream.keyboardLayout) {
                    viewModel.updateStreamSettings { s -> s.copy(keyboardLayout = it) }
                }
                SettingSwitch(
                    label = stringResource(R.string.settings_back_as_escape),
                    checked = settings.androidBackAsEscape,
                    description = stringResource(R.string.settings_back_as_escape_description),
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(androidBackAsEscape = enabled))
                }
                ControlActionRow(
                    label = stringResource(R.string.stream_menu_shortcut),
                    actionLabel = stringResource(R.string.stream_menu_shortcut_configure),
                    value = if (settings.streamMenuShortcut.equals(
                            DISABLED_ANDROID_STREAM_MENU_SHORTCUT,
                            ignoreCase = true,
                        )
                    ) {
                        stringResource(R.string.stream_menu_shortcut_disabled)
                    } else {
                        androidKeyboardShortcutDisplay(settings.streamMenuShortcut)
                    },
                    onClick = { showStreamMenuShortcutDialog = true },
                )
                Text(
                    text = stringResource(R.string.stream_menu_shortcut_description),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
                SettingSwitch(stringResource(R.string.settings_clipboard_paste), settings.clipboardPaste) { enabled -> viewModel.updateSettings(settings.copy(clipboardPaste = enabled)) }
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.Input, searchQuery, stringResource(R.string.settings_section_physical_input), "input", "physical", "bluetooth", "controller", "gamepad", "keyboard", "dead zone", "swap", "wasd", "arrows") {
                Text(
                    stringResource(R.string.settings_physical_input_description),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
                if (state.androidTvProfile) {
                    SettingSwitch(
                        label = stringResource(R.string.settings_tv_controller_mouse_auto_arm),
                        checked = settings.controllerMouseAutoArmOnTv,
                        description = stringResource(R.string.settings_tv_controller_mouse_auto_arm_description),
                    ) { enabled ->
                        viewModel.updateSettings(settings.copy(controllerMouseAutoArmOnTv = enabled))
                    }
                }
                SettingSwitch(
                    label = stringResource(R.string.settings_multi_controller),
                    checked = settings.stream.multiControllerEnabled,
                    description = stringResource(R.string.settings_multi_controller_description),
                ) { enabled ->
                    viewModel.updateStreamSettings { stream -> stream.copy(multiControllerEnabled = enabled) }
                }
                NumberSlider(
                    label = stringResource(R.string.settings_physical_stick_dead_zone),
                    value = settings.physicalInput.stickDeadZone,
                    min = 0f,
                    max = 0.4f,
                    step = 0.01f,
                    valueFormatter = { "${(it * 100).roundToInt()}%" },
                ) { value ->
                    viewModel.updateSettings(settings.copy(physicalInput = settings.physicalInput.copy(stickDeadZone = value)))
                }
                NumberSlider(
                    label = stringResource(R.string.settings_physical_trigger_dead_zone),
                    value = settings.physicalInput.triggerDeadZone,
                    min = 0f,
                    max = 0.4f,
                    step = 0.01f,
                    valueFormatter = { "${(it * 100).roundToInt()}%" },
                ) { value ->
                    viewModel.updateSettings(settings.copy(physicalInput = settings.physicalInput.copy(triggerDeadZone = value)))
                }
                NumberSlider(
                    label = stringResource(R.string.settings_physical_stick_sensitivity),
                    value = settings.physicalInput.stickSensitivity,
                    min = 0.5f,
                    max = 2f,
                    step = 0.05f,
                    valueFormatter = { "%.2fx".format(it) },
                ) { value ->
                    viewModel.updateSettings(settings.copy(physicalInput = settings.physicalInput.copy(stickSensitivity = value)))
                }
                SettingSwitch(
                    label = stringResource(R.string.settings_physical_invert_stick_x),
                    checked = settings.physicalInput.invertStickX,
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(physicalInput = settings.physicalInput.copy(invertStickX = enabled)))
                }
                SettingSwitch(
                    label = stringResource(R.string.settings_physical_invert_stick_y),
                    checked = settings.physicalInput.invertStickY,
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(physicalInput = settings.physicalInput.copy(invertStickY = enabled)))
                }
                SettingSwitch(
                    label = stringResource(R.string.settings_physical_swap_ab),
                    checked = settings.physicalInput.swapAB,
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(physicalInput = settings.physicalInput.copy(swapAB = enabled)))
                }
                SettingSwitch(
                    label = stringResource(R.string.settings_physical_swap_xy),
                    checked = settings.physicalInput.swapXY,
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(physicalInput = settings.physicalInput.copy(swapXY = enabled)))
                }
                SettingSwitch(
                    label = stringResource(R.string.settings_physical_swap_movement_keys),
                    checked = settings.physicalInput.swapWASDAndArrows,
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(physicalInput = settings.physicalInput.copy(swapWASDAndArrows = enabled)))
                }
                ControlActionRow(
                    label = stringResource(R.string.settings_physical_reset),
                    actionLabel = stringResource(R.string.action_reset),
                    onClick = { viewModel.updateSettings(settings.copy(physicalInput = PhysicalInputSettings())) },
                )
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.Input, searchQuery, stringResource(R.string.settings_section_pointer_input), "input", "pointer", "mouse", "lock", "grab", "capture", "fullscreen", "sensitivity", "acceleration", "scroll", "controller mouse", "mode", "select", "cursor", "joystick", "gamepad", "native touch", "tap", "stability", "finger", "direct click") {
                SettingSwitch(
                    label = stringResource(R.string.settings_mouse_lock),
                    checked = settings.externalMousePointerLock,
                    description = stringResource(R.string.settings_mouse_lock_desc),
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(externalMousePointerLock = enabled))
                }
                NumberSlider(stringResource(R.string.settings_mouse_sensitivity), settings.stream.mouseSensitivity, 0.25f, 3f, 0.05f, valueFormatter = { "%.2fx".format(it) }) {
                    viewModel.updateStreamSettings { s -> s.copy(mouseSensitivity = it) }
                }
                SettingSwitch(
                    label = stringResource(R.string.settings_physical_invert_mouse_x),
                    checked = settings.physicalInput.invertMouseX,
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(physicalInput = settings.physicalInput.copy(invertMouseX = enabled)))
                }
                SettingSwitch(
                    label = stringResource(R.string.settings_physical_invert_mouse_y),
                    checked = settings.physicalInput.invertMouseY,
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(physicalInput = settings.physicalInput.copy(invertMouseY = enabled)))
                }
                NumberSlider(stringResource(R.string.settings_mouse_acceleration), settings.stream.mouseAcceleration.toFloat(), 1f, 150f, 1f) {
                    viewModel.updateStreamSettings { s -> s.copy(mouseAcceleration = it.roundToInt()) }
                }
                val scrollHint = when {
                    settings.stream.mouseScrollSensitivity <= 20 -> stringResource(R.string.settings_scroll_very_fast)
                    settings.stream.mouseScrollSensitivity <= 40 -> stringResource(R.string.settings_scroll_standard)
                    settings.stream.mouseScrollSensitivity <= 60 -> stringResource(R.string.settings_scroll_precise)
                    else -> stringResource(R.string.settings_scroll_slow)
                }
                NumberSlider(
                    label = stringResource(R.string.settings_mouse_scroll_sensitivity),
                    value = settings.stream.mouseScrollSensitivity.toFloat(),
                    min = 10f,
                    max = 100f,
                    step = 5f,
                    unit = " ($scrollHint)",
                ) { value ->
                    viewModel.updateStreamSettings { s -> s.copy(mouseScrollSensitivity = value.toInt()) }
                }
                SettingSwitch(
                    label = stringResource(R.string.stream_panel_mouse_mode),
                    checked = settings.controllerMouseEmulation,
                    description = stringResource(R.string.settings_mouse_mode_desc),
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(controllerMouseEmulation = enabled))
                }
                SettingSwitch(
                    label = stringResource(R.string.settings_hold_select_mouse),
                    checked = settings.holdSelectForMouseMode,
                    description = stringResource(R.string.settings_hold_select_mouse_description),
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(holdSelectForMouseMode = enabled))
                }
                if (!state.androidTvProfile) {
                    // Sends fingers to the PC as a real touchscreen, so games with a touch mode switch
                    // to it themselves. Auto is limited to catalog variants that advertise touch.
                    val effectiveNativeTouchMode = settings.androidTouch.effectiveNativeTouchMode()
                    ChoiceMenuRow(
                        label = stringResource(R.string.settings_native_touch_label),
                        options = NativeTouchMode.entries.map { mode ->
                            ChoiceMenuOption(value = mode.name, label = nativeTouchModeLabel(mode))
                        },
                        selectedLabel = nativeTouchModeLabel(effectiveNativeTouchMode),
                        description = stringResource(R.string.settings_native_touch_mode_desc),
                    ) { value ->
                        val mode = NativeTouchMode.entries.firstOrNull { it.name == value } ?: NativeTouchMode.Off
                        viewModel.updateSettings(
                            settings.copy(androidTouch = settings.androidTouch.withNativeTouchMode(mode)),
                        )
                    }
                    if (
                        effectiveNativeTouchMode == NativeTouchMode.Auto &&
                        settings.stream.requiresNativeDesktopCloudMatchMode()
                    ) {
                        Text(
                            text = stringResource(R.string.settings_native_touch_high_performance_hint),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                SettingSwitch(stringResource(R.string.stream_panel_finger_mouse), settings.androidTouch.mousePad) { enabled -> viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(mousePad = enabled))) }
                TouchMouseButtonDragSwitch(
                    settings.androidTouch.mouseButtonDragEnabled,
                    onDragEnabledChange = viewModel::setMouseButtonDragEnabled,
                )
                if (settings.androidTouch.mousePad) {
                    TouchMouseSensitivitySlider(settings.stream) { value ->
                        viewModel.updateStreamSettings { it.copy(touchMouseSensitivity = value) }
                    }
                    Column(Modifier.padding(start = 24.dp)) {
                        SettingSwitch(stringResource(R.string.stream_mouse_with_touch_controller), settings.androidTouch.mouseWithTouchController) { enabled ->
                            viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(mouseWithTouchController = enabled)))
                        }
                        Text(
                            text = stringResource(R.string.stream_mouse_with_touch_controller_description),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Box(Modifier.padding(start = 24.dp)) {
                        SettingSwitch(stringResource(R.string.stream_panel_direct_click), settings.androidTouch.mouseDirectClick) { enabled -> viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(mouseDirectClick = enabled))) }
                    }
                }
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.Input, searchQuery, stringResource(R.string.settings_section_controller_touch), "input", "rumble", "touch", "keyboard", "mouse", "wasd", "on-screen", "controller", "style", "skin", "theme", "colour", "color", "labels", "layout", "scale", "size", "opacity", "edge", "padding", "offset", "horizontal", "vertical", "controls", "visible", "hide", "programmable", "extra", "accessibility", "guide", "home", "stick", "joystick", "analog", "dynamic", "dead zone", "button") {
                ControlNavigationRow(
                    label = stringResource(R.string.controls_title),
                    value = stringResource(R.string.controls_summary),
                    onClick = { onSelectCategory(SettingsCategory.OnScreenControls) },
                )
                if (settings.androidPhysicalControllerPromptDismissed) {
                    ControlActionRow(
                        label = stringResource(R.string.settings_show_controller_prompt_again),
                        actionLabel = stringResource(R.string.action_reset),
                        value = stringResource(R.string.settings_show_controller_prompt_again_desc),
                        onClick = { viewModel.updateSettings(settings.resettingControllerPrompt()) },
                    )
                }
                SettingSwitch(
                    label = stringResource(R.string.stream_panel_vibration),
                    checked = settings.vibrationEnabled,
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(vibrationEnabled = enabled))
                }
                if (settings.vibrationEnabled) {
                    val hapticsOutputOptions = listOf(
                        SettingsChoiceOption(
                            HapticsOutputPreference.Auto.name,
                            stringResource(R.string.settings_haptics_output_auto),
                        ),
                        SettingsChoiceOption(
                            HapticsOutputPreference.Controller.name,
                            stringResource(R.string.settings_haptics_output_controller),
                        ),
                        SettingsChoiceOption(
                            HapticsOutputPreference.Device.name,
                            stringResource(R.string.settings_haptics_output_device),
                        ),
                    )
                    ChoiceOptionRow(
                        stringResource(R.string.settings_haptics_output),
                        hapticsOutputOptions,
                        settings.hapticsOutput.name,
                        description = stringResource(R.string.settings_haptics_output_desc),
                    ) { name ->
                        viewModel.updateSettings(
                            settings.copy(hapticsOutput = HapticsOutputPreference.valueOf(name)),
                        )
                    }
                }
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.Interface, searchQuery, stringResource(R.string.settings_section_appearance), "interface", "ui", "appearance", "space", "experimental", "console", "controller", "force landscape", "orientation", "rotation", "dynamic color", "system colors", "accent", "interface style", "material 3", "liquid glass", "expressive", "border", "effects", "bonanza", "cinema", "catalog", "background", "navigation", "sidebar", "opacity", "transparency", "wallpaper", "image", "custom", "tv", "safe area", "screen padding", "overscan", "useless mascot", "screensaver", "inactivity") {
                SpaceUiSettingsToggle(
                    checked = settings.experimentalSpaceUi,
                    onCheckedChange = viewModel::setSpaceUiEnabled,
                )
                SettingSwitch(
                    label = stringResource(R.string.settings_force_landscape),
                    description = stringResource(R.string.settings_force_landscape_desc),
                    checked = settings.forceLandscape,
                ) { viewModel.updateSettings(settings.copy(forceLandscape = it)) }
                if (!state.canCustomizeAppearance && state.adPolicy?.personalization == true) {
                    AppearanceUnlockOffer(
                        onEarned = viewModel::unlockAppearanceCustomization,
                        isCurrentDestination = { viewModel.screenState.value.page == AppPage.Settings },
                    )
                }
                InterfaceStylePicker(settings, state.canCustomizeAppearance, viewModel::updateSettings)
                val accentOptions = selectableUiAccents().map { it to uiAccentLabel(it) }
                SettingSwitch(
                    label = stringResource(R.string.settings_dynamic_color),
                    checked = settings.dynamicColor,
                    enabled = state.canCustomizeAppearance,
                ) { viewModel.updateSettings(settings.copy(dynamicColor = it)) }
                SettingSwitch(
                    label = stringResource(R.string.settings_custom_navigation_background),
                    checked = settings.navigationRailBackgroundOpacity != null,
                    enabled = state.canCustomizeAppearance,
                    description = stringResource(R.string.settings_custom_navigation_background_desc),
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(navigationRailBackgroundOpacity = if (enabled) 0.75f else null))
                }
                settings.navigationRailBackgroundOpacity?.let { opacity ->
                    NumberSlider(
                        label = stringResource(R.string.settings_navigation_background_opacity),
                        value = opacity,
                        min = 0f,
                        max = 1f,
                        step = 0.01f,
                        enabled = state.canCustomizeAppearance,
                    ) { value -> viewModel.updateSettings(settings.copy(navigationRailBackgroundOpacity = value)) }
                }
                ChoiceRow(
                    label = stringResource(R.string.settings_accent),
                    enabled = state.canCustomizeAppearance,
                    options = accentOptions.map { it.second },
                    selected = accentOptions.firstOrNull { it.first == settings.uiAccent }?.second ?: accentOptions.first().second,
                    activeOutlineColor = LocalActiveSelectionColor.current.takeIf { LocalActiveSelectionEnabled.current },
                    activeOutlineSecondaryColor = LocalActiveSelectionSecondaryColor.current.takeIf { LocalActiveSelectionEnabled.current },
                ) { label ->
                    accentOptions.firstOrNull { it.second == label }?.first?.let { accent ->
                        viewModel.updateSettings(settings.copy(uiAccent = accent))
                    }
                }
                SettingSwitch(
                    label = stringResource(R.string.settings_static_outlines),
                    checked = settings.liveSelectedOutlines,
                    description = stringResource(R.string.settings_static_outlines_desc),
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(liveSelectedOutlines = enabled))
                }
                SettingSwitch(
                    label = stringResource(R.string.settings_absolute_cinema_effects),
                    checked = settings.absoluteCinemaEffects,
                    description = stringResource(R.string.settings_absolute_cinema_effects_desc),
                ) { enabled ->
                    viewModel.updateSettings(
                        settings.copy(
                            absoluteCinemaEffects = enabled,
                            absoluteCinemaEverywhere = settings.absoluteCinemaEverywhere && enabled,
                        ),
                    )
                }
                SelectionEffectColorSetting(settings, enabled = state.canCustomizeAppearance) { colors ->
                    viewModel.updateSettings(settings.copy(selectionEffectColors = colors))
                }
                SettingSwitch(
                    label = stringResource(R.string.settings_im_crazy),
                    checked = settings.absoluteCinemaEverywhere,
                    enabled = settings.absoluteCinemaEffects,
                    description = stringResource(R.string.settings_im_crazy_desc),
                    indentLevel = 1,
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(absoluteCinemaEverywhere = enabled))
                }
                SettingSwitch(
                    label = stringResource(R.string.settings_enable_pip),
                    checked = settings.enablePictureInPicture,
                    description = stringResource(R.string.settings_enable_pip_desc),
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(enablePictureInPicture = enabled))
                }
                SettingSwitch(
                    label = stringResource(R.string.screensaver_name),
                    checked = settings.uselessMascotEnabled,
                    description = stringResource(R.string.screensaver_description),
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(uselessMascotEnabled = enabled))
                }
                if (settings.uselessMascotEnabled) {
                    NumberSlider(
                        label = stringResource(R.string.settings_useless_mascot_delay),
                        value = settings.uselessMascotDelaySeconds.toFloat(),
                        min = 5f,
                        max = 300f,
                        step = 5f,
                        unit = "s",
                    ) { seconds ->
                        viewModel.updateSettings(settings.copy(uselessMascotDelaySeconds = seconds.toInt()))
                    }
                }
                if (BuildConfig.LOCAL_APP_LAUNCHER_SUPPORTED) {
                    SettingSwitch(
                        label = stringResource(R.string.settings_local_apps),
                        checked = settings.localAppsEnabled,
                        description = stringResource(R.string.settings_local_apps_desc),
                    ) { enabled ->
                        viewModel.updateSettings(settings.copy(localAppsEnabled = enabled))
                    }
                    if (settings.localAppsEnabled) {
                        DefaultLauncherSetting()
                    }
                }
                NumberSlider(stringResource(R.string.settings_tv_safe_area), settings.tvSafeAreaPaddingDp, 0f, 72f, 2f, unit = "dp") { value ->
                    viewModel.updateSettings(settings.copy(tvSafeAreaPaddingDp = value))
                }
                CatalogBackgroundSettings(
                    settings = settings,
                    viewModel = viewModel,
                    enabled = state.canCustomizeAppearance,
                )
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.Interface, searchQuery, stringResource(R.string.settings_section_library_navigation), "interface", "launch page", "default page", "store", "library", "compact", "cards", "titles", "favorites", "favourites", "save", "icon", "premium", "marker", "game card size", "server selector", "hero", "banner", "featured", "landscape", "new games") {
                SettingSwitch(
                    label = stringResource(R.string.settings_landscape_new_games),
                    checked = settings.landscapeNewGamesHero,
                    description = stringResource(R.string.settings_landscape_new_games_desc),
                ) { enabled ->
                    viewModel.updateSettings(
                        settings.copy(
                            landscapeNewGamesHero = enabled,
                            landscapeNewGamesHeroCollapsed = if (enabled) false else settings.landscapeNewGamesHeroCollapsed,
                        ),
                    )
                }
                val launchPageOptions = AppLaunchPage.entries.map { page -> page to appLaunchPageLabel(page) }
                ChoiceRow(
                    stringResource(R.string.settings_launch_page),
                    launchPageOptions.map { it.second },
                    launchPageOptions.firstOrNull { it.first == settings.launchPage }?.second
                        ?: launchPageOptions.first().second,
                ) { label ->
                    launchPageOptions.firstOrNull { it.second == label }?.first?.let { page ->
                        viewModel.updateSettings(settings.copy(launchPage = page))
                    }
                }
                SettingSwitch(stringResource(R.string.settings_compact_cards), settings.compactGameCards) { viewModel.updateSettings(settings.copy(compactGameCards = it)) }
                SettingSwitch(stringResource(R.string.settings_show_card_titles), settings.showCardTitles) { viewModel.updateSettings(settings.copy(showCardTitles = it)) }
                SettingSwitch(
                    label = stringResource(R.string.settings_show_favorite_icon),
                    checked = settings.showFavoriteIconOnGameCards,
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(showFavoriteIconOnGameCards = enabled))
                }
                SettingSwitch(
                    label = stringResource(R.string.settings_show_premium_marker),
                    checked = settings.showPremiumMarker,
                    description = stringResource(R.string.settings_show_premium_marker_desc),
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(showPremiumMarker = enabled))
                }
                NumberSlider(
                    label = stringResource(R.string.settings_card_size),
                    value = settings.posterSizeScale,
                    min = MIN_GAME_CARD_SCALE,
                    max = MAX_GAME_CARD_SCALE,
                    step = 0.05f,
                    description = stringResource(R.string.settings_card_size_desc),
                ) { value ->
                    viewModel.updateSettings(settings.copy(posterSizeScale = value))
                }
                SettingSwitch(stringResource(R.string.settings_hide_server_selector), settings.hideServerSelector) { viewModel.updateSettings(settings.copy(hideServerSelector = it)) }
            }
    if (selectedCategory == SettingsCategory.Interface && searchQuery.isBlank()) ControlSection("") {
        ControlNavigationRow(
            label = stringResource(R.string.overlay_title),
            leadingIcon = SettingsCategory.Overlay.icon,
            onClick = { onSelectCategory(SettingsCategory.Overlay) },
        )
    }
    if (selectedCategory == SettingsCategory.Overlay || searchQuery.isNotBlank()) {
        OverlaySettings(settings, searchQuery, viewModel::updateSettings)
    }
    CategorySettingsSection(
        selectedCategory,
        SettingsCategory.Interface,
        searchQuery,
        stringResource(R.string.settings_section_notifications_popups),
        "notification", "notifications", "popup", "pop-up", "popups", "toast", "toasts", "alert", "alerts",
        "prompt", "guide", "changelog", "update", "session report", "suppress", "mute", "quiet",
    ) {
        NotificationsPopupsSettingsContent(
            settings = settings,
            onUpdate = viewModel::updateSettings,
        )
    }
    CategorySettingsSection(selectedCategory, SettingsCategory.Interface, searchQuery, stringResource(R.string.settings_section_sounds_sessions), "interface", "controller", "sounds", "button", "tone", "session counter", "session report", "quality summary", "intro", "music", "queue") {
                SettingSwitch(
                    label = stringResource(R.string.settings_button_press_tones),
                    checked = settings.controllerUiSounds,
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(controllerUiSounds = enabled))
                }
                SettingSwitch(stringResource(R.string.settings_session_counter), settings.sessionCounterEnabled) { viewModel.updateSettings(settings.copy(sessionCounterEnabled = it)) }
                SettingSwitch(stringResource(R.string.settings_stream_intro_music), settings.streamIntroMusic) { enabled ->
                    viewModel.updateSettings(settings.copy(streamIntroMusic = enabled))
                }
                if (settings.streamIntroMusic) {
                    val introStartOptions = IntroMusicStartMode.entries.map { mode ->
                        mode to introMusicStartModeLabel(mode)
                    }
                    ChoiceRow(
                        stringResource(R.string.settings_stream_intro_music_start),
                        introStartOptions.map { it.second },
                        introStartOptions.firstOrNull { it.first == settings.streamIntroStartMode }?.second
                            ?: introStartOptions.first().second,
                    ) { label ->
                        introStartOptions.firstOrNull { it.second == label }?.first?.let { mode ->
                            viewModel.updateSettings(settings.copy(streamIntroStartMode = mode))
                        }
                    }
                }
                SettingSwitch(stringResource(R.string.settings_queue_ready_music), settings.queueReadyMusic) { enabled ->
                    viewModel.updateSettings(settings.copy(queueReadyMusic = enabled))
                }
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.General, searchQuery, stringResource(R.string.settings_section_setup), "setup", "intro", "onboarding", "welcome", "first run", "walkthrough", "tour", "getting started", generalIcon = Icons.Rounded.Tune) {
                ControlActionRow(
                    label = stringResource(R.string.settings_run_setup_again),
                    actionLabel = stringResource(R.string.action_open),
                    value = stringResource(R.string.settings_run_setup_again_desc),
                    onClick = { viewModel.updateSettings(settings.restartingSetupFlow()) },
                )
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.General, searchQuery, stringResource(R.string.settings_section_app_data), "app data", "data", "cache", "clear", "reset", "settings", "backup", "restore", "controller layout", "tutorial", "guide", "wipe", "relaunch", "fresh install", generalIcon = Icons.Rounded.Storage) {
                AppDataSettingsPanel(viewModel = viewModel)
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.Account, searchQuery, stringResource(R.string.settings_category_account), "account", "login", "logout", "sign in", "saved", "provider", "membership", "subscription", "tv", "pair", "phone", "qr") {
                AccountSettingsPanel(
                    state = state,
                    viewModel = viewModel,
                    onOpenTvPairing = { onSelectCategory(SettingsCategory.TvPairing) },
                    searchMode = searchQuery.isNotBlank(),
                )
            }
    if (searchQuery.isNotBlank() && !partnerActive) {
        for (category in gfnSupportCategories) {
            val title = stringResource(category.titleRes)
            val keywords = if (category == SettingsCategory.TestNetwork) "ping latency wifi region" else "games catalog NVIDIA"
            SearchableSettingsSection(searchQuery, "", title, stringResource(category.summaryRes), "support", keywords) {
                ControlNavigationRow(title, onClick = { onSelectCategory(category) }, leadingIcon = category.icon)
            }
        }
    }
    CategorySettingsSection(selectedCategory, SettingsCategory.BugReports, searchQuery, if (selectedCategory == SettingsCategory.BugReports && searchQuery.isBlank()) "" else stringResource(R.string.settings_category_bug_reports), "bug", "report", "issue", "status", "reply", "comment", "support", "published", "vote", "logs") {
                BugReportsSettings(
                    publishedState = state.publishedBugs,
                    requestedReportId = state.bugReportThreads.requestedReportId,
                    onRefreshPublished = { viewModel.refreshPublishedBugs() },
                    onLoadMore = { viewModel.refreshPublishedBugs(loadMore = true) },
                    onVote = viewModel::votePublishedBug,
                    onUploadLogs = viewModel::uploadPublishedBugLogs,
                ) {
                    BugReportThreadsSettings(
                        state = state.bugReportThreads,
                        onReplyOpened = viewModel::consumeBugReportReply,
                        onRefresh = viewModel::refreshBugReportThreads,
                        onNewReport = {
                            viewModel.resetBugReportSubmission()
                            showBugReportDialog = true
                        },
                        onComment = viewModel::commentOnBugReport,
                        onClose = viewModel::closeBugReport,
                        onDelete = viewModel::deleteBugReport,
                    )
                }
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.TvPairing, searchQuery, stringResource(R.string.tv_pair_settings_title), "tv", "pair", "phone", "qr", "code", "network") {
                LocalTvSettingsPanel(
                    state = state,
                    viewModel = viewModel,
                    showTitle = false,
                )
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.Advanced, searchQuery, stringResource(R.string.settings_experimental_streaming), "experimental", "stream", "network", "dynamic", "adjustment", "nvst", "l4s", "session", "launch", "failure", "battery", "optimization", "background", "allow", "run", "slide", "direct click", "double tap", "finger", "mouse", "touch") {
                SettingSwitch(
                    label = stringResource(R.string.stream_slide_direct_click_experimental),
                    checked = settings.androidTouch.experimentalSlideDirectClick,
                    description = stringResource(R.string.stream_slide_direct_click_description),
                ) { enabled ->
                    viewModel.updateSettings(settings.copy(androidTouch = settings.androidTouch.copy(experimentalSlideDirectClick = enabled)))
                }
                SettingSwitch(
                    label = stringResource(R.string.settings_nvst_transport),
                    checked = settings.stream.experimentalNvst,
                    description = stringResource(R.string.settings_nvst_transport_desc),
                ) {
                    viewModel.updateStreamSettings { s -> s.copy(experimentalNvst = it) }
                }
                ChoiceMenuRow(
                    label = stringResource(R.string.settings_dynamic_network_adjustment),
                    options = listOf(
                        ChoiceMenuOption("fixed", stringResource(R.string.settings_network_adjustment_fixed)),
                        ChoiceMenuOption("custom", stringResource(R.string.settings_network_adjustment_custom)),
                    ),
                    selectedLabel = stringResource(
                        if (settings.stream.experimentalDynamicNetworkAdjustment) R.string.settings_network_adjustment_custom
                        else R.string.settings_network_adjustment_fixed,
                    ),
                    description = stringResource(R.string.settings_dynamic_network_adjustment_desc),
                ) { choice ->
                    viewModel.updateDynamicNetworkAdjustment(choice == "custom")
                }
                if (settings.stream.experimentalDynamicNetworkAdjustment && settings.stream.maxBitrateMbps > 1) {
                    NumberSlider(
                        label = stringResource(R.string.settings_dynamic_minimum_bitrate),
                        value = settings.stream.experimentalDynamicMinimumBitrateMbps.coerceIn(1, settings.stream.maxBitrateMbps).toFloat(),
                        min = 1f,
                        max = settings.stream.maxBitrateMbps.toFloat(),
                        step = 1f,
                        unit = "Mbps",
                        description = stringResource(R.string.settings_dynamic_minimum_bitrate_desc),
                    ) { mbps ->
                        viewModel.updateDynamicMinimumBitrate(mbps.roundToInt())
                    }
                }
                SettingSwitch(
                    label = stringResource(R.string.settings_l4s),
                    checked = settings.stream.enableL4S,
                    description = stringResource(R.string.settings_l4s_desc),
                ) {
                    viewModel.updateStreamSettings { s -> s.copy(enableL4S = it) }
                }
                if (deviceHasBattery) {
                    Text(
                        text = stringResource(R.string.settings_battery_optimization_title),
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleSmall,
                    )
                    BatteryOptimizationPanel()
                }
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.Advanced, searchQuery, stringResource(R.string.settings_section_codec_diagnostics), "codec", "diagnostics", "probe", "av1", "h264", "h265", "hevc", "decode") {
                    CodecDiagnosticsPanel(state.codecReport)
                }
    CategorySettingsSection(selectedCategory, SettingsCategory.Advanced, searchQuery, stringResource(R.string.settings_section_debug_logs), "debug", "logs", "logcat", "events", "export", "json", "cloudmatch", "queue", "stream") {
                    DebugLogsPanel(state = state, viewModel = viewModel)
                }
    CategorySettingsSection(selectedCategory, SettingsCategory.GameAssist, searchQuery, stringResource(R.string.settings_category_game_assist), "assist", "filter", "color", "crosshair", "lyre", "oled", "afk", "3-finger", "nvisnow") {
                NvisGameAssistPanel(inStream = false)
            }
    CategorySettingsSection(selectedCategory, SettingsCategory.About, searchQuery, stringResource(R.string.settings_category_about), "about", "version", "build", "app", "github", "developer", "kiefer", "zortos", "opennow", "repository") {
                AppVersionPanel(settings = settings, onSettingsChange = viewModel::updateSettings)
                OpenNowGitHubPanel()
                DeveloperPanel()
            }
    if (state.adSupportId != null) {
        CategorySettingsSection(
            selectedCategory, SettingsCategory.About, searchQuery, stringResource(R.string.settings_section_notices),
            stringResource(R.string.settings_notice_ads), stringResource(R.string.ad_support_id), "advertising",
        ) {
            var showAdsNotice by remember { mutableStateOf(false) }
            ControlNavigationRow(
                label = stringResource(R.string.settings_notice_ads),
                onClick = { showAdsNotice = true },
            )
            state.adSupportId?.let { id ->
                val clipboard = LocalClipboard.current
                val scope = rememberCoroutineScope()
                ControlActionRow(
                    label = stringResource(R.string.ad_support_id),
                    value = id,
                    actionLabel = stringResource(R.string.ad_support_copy),
                    onClick = {
                        scope.launch {
                            clipboard.copyPlainText(id)
                            Toast.makeText(context, R.string.ad_support_copied, Toast.LENGTH_SHORT).show()
                        }
                    },
                )
            }
            if (showAdsNotice) {
                SupportNoticeDialog(onDismiss = { showAdsNotice = false })
            }
        }
    }
    if (searchQuery.isNotBlank()) {
        CategorySettingsSection(selectedCategory, SettingsCategory.Changelogs, searchQuery, stringResource(R.string.changelog_title), "changelog", "release", "notes", "what's new", "update") {
                ControlActionRow(
                    label = stringResource(R.string.changelog_history),
                    actionLabel = stringResource(R.string.changelog_open),
                    value = changelogs.firstOrNull()?.let { "${it.version} · ${it.versionCode}" },
                    onClick = { onSelectCategory(SettingsCategory.Changelogs) },
                )
        }
    }
    if (false) CategorySettingsSection(selectedCategory, SettingsCategory.About, searchQuery, stringResource(R.string.settings_section_thanks), "thanks", "credits", "contributors", "darkevilpt", "discord", "community", "support", "donate", "donation", "paypal", "printedwaste") {
                ThanksPanel()
            }
    if (settings.developerOptionsUnlocked) {
        CategorySettingsSection(selectedCategory, SettingsCategory.Developer, searchQuery, stringResource(R.string.settings_category_developer), "developer", "developer options", "demo", "mask", "screenshots", "debug", "reset", "wipe", "diagnostics", "runtime", "environment", "flows", "onboarding", "cache", "clear ad state", "reward") {
                    DeveloperOptionsPanel(state = state, viewModel = viewModel)
                }
    }
    }
}

@Composable
private fun NotificationsPopupsSettingsContent(
    settings: AppSettings,
    onUpdate: (AppSettings) -> Unit,
) {
    val suppressed = settings.suppressAllPopups
    val noticeColor = statusNoticeColor()
    val enabledCount = listOf(
        settings.showAssistToasts,
        settings.showSessionTimerAlerts,
        settings.showControllerTouchPrompt,
        settings.showInputModePrompts,
        settings.showStreamNotices,
        settings.showUpdateAndChangelogPopups,
        settings.showFirstLaunchStreamGuide,
        settings.showSessionReportAfterStream,
        settings.autoCheckForUpdates,
    ).count { it }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = if (suppressed) noticeColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (suppressed) noticeColor.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Text(
            text = if (suppressed) {
                stringResource(R.string.settings_popups_suppressed_hint)
            } else {
                stringResource(R.string.settings_popups_active_summary, enabledCount, 9)
            },
            color = if (suppressed) noticeColor else MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
    SettingSwitch(
        label = stringResource(R.string.settings_suppress_all_popups),
        checked = settings.suppressAllPopups,
        description = stringResource(R.string.settings_suppress_all_popups_desc),
    ) { enabled ->
        onUpdate(settings.copy(suppressAllPopups = enabled))
    }
    SettingSwitch(
        label = stringResource(R.string.settings_show_assist_toasts),
        checked = settings.showAssistToasts,
        enabled = !suppressed,
        description = stringResource(R.string.settings_show_assist_toasts_desc),
    ) { enabled ->
        onUpdate(settings.copy(showAssistToasts = enabled))
    }
    SettingSwitch(
        label = stringResource(R.string.settings_show_session_timer_alerts),
        checked = settings.showSessionTimerAlerts,
        enabled = !suppressed,
        description = stringResource(R.string.settings_show_session_timer_alerts_desc),
    ) { enabled ->
        onUpdate(settings.copy(showSessionTimerAlerts = enabled))
    }
    SettingSwitch(
        label = stringResource(R.string.settings_show_controller_touch_prompt),
        checked = settings.showControllerTouchPrompt,
        enabled = !suppressed,
        description = stringResource(R.string.settings_show_controller_touch_prompt_desc),
    ) { enabled ->
        onUpdate(settings.copy(showControllerTouchPrompt = enabled))
    }
    SettingSwitch(
        label = stringResource(R.string.settings_show_input_mode_prompts),
        checked = settings.showInputModePrompts,
        enabled = !suppressed,
        description = stringResource(R.string.settings_show_input_mode_prompts_desc),
    ) { enabled ->
        onUpdate(settings.copy(showInputModePrompts = enabled))
    }
    SettingSwitch(
        label = stringResource(R.string.settings_show_stream_notices),
        checked = settings.showStreamNotices,
        enabled = !suppressed,
        description = stringResource(R.string.settings_show_stream_notices_desc),
    ) { enabled ->
        onUpdate(settings.copy(showStreamNotices = enabled))
    }
    SettingSwitch(
        label = stringResource(R.string.settings_show_update_changelog_popups),
        checked = settings.showUpdateAndChangelogPopups,
        enabled = !suppressed,
        description = stringResource(R.string.settings_show_update_changelog_popups_desc),
    ) { enabled ->
        onUpdate(settings.copy(showUpdateAndChangelogPopups = enabled))
    }
    SettingSwitch(
        label = stringResource(R.string.settings_show_first_launch_guide),
        checked = settings.showFirstLaunchStreamGuide,
        enabled = !suppressed,
        description = stringResource(R.string.settings_show_first_launch_guide_desc),
    ) { enabled ->
        onUpdate(settings.copy(showFirstLaunchStreamGuide = enabled))
    }
    SettingSwitch(
        label = stringResource(R.string.settings_show_session_report),
        checked = settings.showSessionReportAfterStream,
        enabled = !suppressed,
        description = stringResource(R.string.settings_show_session_report_desc),
    ) { enabled ->
        onUpdate(settings.copy(showSessionReportAfterStream = enabled))
    }
    SettingSwitch(
        label = stringResource(R.string.settings_auto_check_updates),
        checked = settings.autoCheckForUpdates,
        enabled = !suppressed,
        description = stringResource(R.string.settings_auto_check_updates_desc),
    ) { enabled ->
        onUpdate(settings.copy(autoCheckForUpdates = enabled))
    }
}

@Composable
private fun UnifiedSettingsLanding(
    state: OpenNowUiState,
    categories: List<SettingsCategory>,
    onSelectCategory: (SettingsCategory) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSearch: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val reduce = LocalReduceMotion.current
    val haptics = LocalOpenNowHaptics.current
    val account = state.activeCloudAccount ?: state.savedAccounts.firstOrNull()
    val displayName = account?.displayName?.takeIf { it.isNotBlank() }
        ?: account?.email?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.settings_category_account)
    val email = account?.email?.takeIf { it.isNotBlank() && it != displayName }
    val tier = (state.subscriptionInfo?.membershipTier?.takeUnless { state.partner.active || it.isBlank() }
        ?: account?.membershipTier?.takeIf { it.isNotBlank() })?.uppercase()
    val paid = tier?.let { it.contains("ULTIMATE") || it.contains("PRIORITY") || it.contains("PERFORMANCE") } == true
    val streamCfg = state.activeStreamSettings ?: state.settings.stream
    val streamLiveValue = remember(streamCfg.resolution, streamCfg.fps) {
        val h = streamCfg.resolution.substringAfter('x', streamCfg.resolution)
        "${h}p · ${streamCfg.fps}"
    }
    val popupBadge = if (state.settings.suppressAllPopups) {
        stringResource(R.string.settings_popups_badge_muted)
    } else null

    val primaryOrder = listOf(
        SettingsCategory.General,
        SettingsCategory.Stream,
        SettingsCategory.Input,
        SettingsCategory.Interface,
        SettingsCategory.GameAssist,
        SettingsCategory.Advanced,
        SettingsCategory.Account,
        SettingsCategory.About,
    ).filter { it in categories }
    val secondaryCategories = categories.filter { it !in primaryOrder }

    Column(
        Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            stringResource(R.string.nav_settings),
            modifier = Modifier.padding(start = 4.dp).semantics { heading() },
            color = colors.onBackground,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Surface(
            onClick = onOpenSearch,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = colors.surfaceVariant,
        ) {
            Row(
                Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    painterResource(R.drawable.ic_search),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    stringResource(R.string.search_settings),
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        // Profile / Tier Card
        Surface(
            onClick = {
                haptics?.play(HapticCue.Activate)
                onSelectCategory(SettingsCategory.Account)
            },
            shape = RoundedCornerShape(16.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (account != null) {
                    AccountProfileBadge(account, 48.dp)
                } else {
                    ExpressiveBadge(48.dp, profile = true) {
                        Icon(SettingsCategory.Account.icon, null, modifier = Modifier.size(24.dp))
                    }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            displayName,
                            color = colors.onSurface,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (tier != null) {
                            Box(
                                Modifier
                                    .clip(CircleShape)
                                    .background(if (paid) colors.primary else colors.surfaceVariant)
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    tier,
                                    color = if (paid) colors.onPrimary else colors.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    Text(
                        email ?: stringResource(R.string.settings_category_account_summary),
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Icon(
                    Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        // Quick Settings 2x2 Grid
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.settings_quick_settings).uppercase(),
                Modifier.padding(start = 6.dp).semantics { heading() },
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickSettingTile(
                    icon = Icons.Outlined.Speed,
                    title = stringResource(R.string.settings_quick_stream_quality),
                    subtitle = streamLiveValue,
                    onClick = { onSelectCategory(SettingsCategory.Stream) },
                    modifier = Modifier.weight(1f),
                )
                QuickSettingTile(
                    icon = Icons.Outlined.DisplaySettings,
                    title = stringResource(R.string.settings_quick_video_display),
                    subtitle = streamCfg.codec.name,
                    onClick = { onSelectCategory(SettingsCategory.Stream) },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickSettingTile(
                    icon = Icons.Outlined.NotificationsOff,
                    title = stringResource(R.string.settings_quick_popups),
                    subtitle = popupBadge ?: stringResource(R.string.settings_notifications_popups_short),
                    accentTint = state.settings.suppressAllPopups,
                    onClick = onOpenNotifications,
                    modifier = Modifier.weight(1f),
                )
                QuickSettingTile(
                    icon = Icons.Outlined.AutoAwesome,
                    title = stringResource(R.string.settings_quick_game_assist),
                    subtitle = stringResource(R.string.settings_quick_game_assist_sub),
                    onClick = { onSelectCategory(SettingsCategory.GameAssist) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        // Animated Appearance Switcher
        UnifiedAppearanceSwitcher(reduceMotion = reduce)
        // Main Unified Order Group
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outlineVariant),
            ) {
                Column(Modifier.fillMaxWidth()) {
                    primaryOrder.forEachIndexed { idx, category ->
                        if (idx > 0) {
                            HorizontalDivider(
                                Modifier.padding(start = 54.dp, end = 16.dp),
                                thickness = 0.5.dp,
                                color = colors.outlineVariant,
                            )
                        }
                        UnifiedSettingsRow(
                            category = category,
                            trailingValue = when (category) {
                                SettingsCategory.Stream -> streamLiveValue
                                SettingsCategory.Interface -> popupBadge
                                else -> null
                            },
                            onClick = {
                                haptics?.play(HapticCue.Activate)
                                onSelectCategory(category)
                            },
                        )
                    }
                }
            }
        }
        // Secondary tools (Touch Controls, Overlay, Recording, Network Test, Developer, etc.)
        if (secondaryCategories.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outlineVariant),
            ) {
                Column(Modifier.fillMaxWidth()) {
                    secondaryCategories.forEachIndexed { idx, category ->
                        if (idx > 0) {
                            HorizontalDivider(
                                Modifier.padding(start = 54.dp, end = 16.dp),
                                thickness = 0.5.dp,
                                color = colors.outlineVariant,
                            )
                        }
                        UnifiedSettingsRow(
                            category = category,
                            trailingValue = null,
                            onClick = {
                                haptics?.play(HapticCue.Activate)
                                onSelectCategory(category)
                            },
                        )
                    }
                }
            }
        }
        SettingsVersion(Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun QuickSettingTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentTint: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val reduce = LocalReduceMotion.current
    val haptics = LocalOpenNowHaptics.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduce) 0.96f else 1f,
        animationSpec = if (reduce) snap() else spring(dampingRatio = 0.76f, stiffness = 620f),
        label = "quick-tile-scale",
    )
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (accentTint) colors.primary.copy(alpha = 0.12f) else colors.surface,
        border = BorderStroke(
            1.dp,
            if (accentTint) colors.primary.copy(alpha = 0.42f) else colors.outlineVariant,
        ),
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(interactionSource = source, indication = null) {
                haptics?.play(HapticCue.Activate)
                onClick()
            },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 90.dp)
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (accentTint) colors.primary else colors.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = if (accentTint) colors.onPrimary else colors.onSurface,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Icon(
                    Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(16.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    title,
                    color = colors.onSurface,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    subtitle,
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun UnifiedAppearanceSwitcher(reduceMotion: Boolean) {
    val current = LocalAppAppearanceMode.current
    val setMode = LocalAppAppearanceSetter.current
    val colors = MaterialTheme.colorScheme
    val haptics = LocalOpenNowHaptics.current
    val options = listOf(
        Triple(AppAppearanceMode.System, Icons.Outlined.BrightnessAuto, R.string.theme_system),
        Triple(AppAppearanceMode.Light, Icons.Outlined.LightMode, R.string.theme_light),
        Triple(AppAppearanceMode.Dark, Icons.Outlined.DarkMode, R.string.theme_dark),
    )
    val selectedIndex = options.indexOfFirst { it.first == current }.coerceAtLeast(0)
    val indicator by animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.80f, stiffness = 560f),
        label = "appearance-seg-indicator",
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            stringResource(R.string.theme_mode).uppercase(),
            Modifier.padding(start = 6.dp).semantics { heading() },
            color = colors.onSurfaceVariant,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
        )
        Surface(
            modifier = Modifier.fillMaxWidth().height(44.dp),
            shape = RoundedCornerShape(14.dp),
            color = colors.surfaceVariant,
            border = BorderStroke(1.dp, colors.outlineVariant),
        ) {
            BoxWithConstraints(Modifier.fillMaxSize().padding(3.dp)) {
                val slotW = maxWidth / 3f
                val slotPx = constraints.maxWidth / 3f
                Box(
                    Modifier
                        .width(slotW)
                        .fillMaxHeight()
                        .offset { IntOffset((slotPx * indicator).roundToInt(), 0) }
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.surface),
                )
                Row(Modifier.fillMaxSize()) {
                    options.forEach { (mode, icon, labelRes) ->
                        val selected = mode == current
                        Row(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    haptics?.play(HapticCue.Activate)
                                    setMode(mode)
                                },
                            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = if (selected) colors.primary else colors.onSurfaceVariant,
                            )
                            Text(
                                stringResource(labelRes),
                                color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnifiedSettingsRow(
    category: SettingsCategory,
    trailingValue: String?,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                category.icon,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(17.dp),
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                stringResource(category.titleRes),
                color = colors.onSurface,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                stringResource(category.summaryRes),
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailingValue != null) {
            Text(
                trailingValue,
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
            )
        }
        Icon(
            Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = colors.onSurfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.size(17.dp),
        )
    }
}

@Composable
private fun DeviceStreamRecommendationWarning(
    reasons: List<String>,
    recommended: StreamSettings?,
) {
    val warningColor = com.opencloudgaming.opennow.ui.theme.statusNoticeColor()
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = warningColor.copy(alpha = 0.10f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, warningColor.copy(alpha = 0.38f)),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                stringResource(R.string.settings_above_recommendation),
                color = warningColor,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                reasons.joinToString(", "),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                recommended?.let {
                    "Use Recommended (${it.recommendationSummary()}) and restart the stream before reporting lag. You can still use Custom and send a report after acknowledging the warning."
                } ?: "The Recommended preset is the safer option for lag troubleshooting.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun AdvancedOptionsSettings(settings: AppSettings, viewModel: OpenNowViewModel) {
    SettingSwitch(
        label = stringResource(R.string.settings_nerd_mode),
        checked = settings.nerdMode,
        description = stringResource(R.string.settings_nerd_mode_desc),
    ) {
        viewModel.updateSettings(settings.copy(nerdMode = it))
    }
}

@Composable
private fun CatalogBackgroundSettings(settings: AppSettings, viewModel: OpenNowViewModel, enabled: Boolean) {
    val choices = listOf(
        AppBackgroundChoice.Default to stringResource(R.string.setup_background_default),
        AppBackgroundChoice.Nothing to stringResource(R.string.setup_background_nothing),
        AppBackgroundChoice.Wallpaper to stringResource(R.string.settings_background_wallpaper),
        AppBackgroundChoice.SystemWallpaper to stringResource(R.string.settings_background_system_wallpaper),
    )
    ChoiceRow(
        label = stringResource(R.string.settings_background_style),
        enabled = enabled,
        options = choices.map { it.second },
        selected = choices.first { it.first == appBackgroundChoiceFor(settings) }.second,
    ) { selectedLabel ->
        choices.firstOrNull { it.second == selectedLabel }?.first?.let { choice ->
            viewModel.updateSettings(settings.withAppBackgroundChoice(choice))
        }
    }
    // Keep the choices discoverable while the backdrop is off. Choosing an image or preset turns
    // the backdrop on, so users do not have to know that the switch used to gate these controls.
    CatalogBackgroundPicker(settings = settings, onSettingsChange = viewModel::updateSettings, enabled = enabled)
}

/** Est. bandwidth a stream at [mbps] pulls per hour, shared by Settings and the in-stream panel. */
internal fun streamBitrateUsageEstimate(mbps: Float): String =
    "Est. data usage: %.1f GB/hour".format((mbps * 3600f) / (8f * 1000f))

@Composable
private fun streamPresetLabel(preset: StreamPreset): String =
    when (preset) {
        StreamPreset.Recommended -> stringResource(R.string.stream_preset_recommended)
        StreamPreset.Custom -> stringResource(R.string.stream_preset_custom)
        StreamPreset.LowDataSaver -> stringResource(R.string.stream_preset_low_data_saver)
        StreamPreset.Medium -> stringResource(R.string.stream_preset_medium)
        StreamPreset.High -> stringResource(R.string.stream_preset_high)
    }

@Composable
private fun introMusicStartModeLabel(mode: IntroMusicStartMode): String =
    when (mode) {
        IntroMusicStartMode.Muted -> stringResource(R.string.intro_music_start_muted)
        IntroMusicStartMode.Playing -> stringResource(R.string.intro_music_start_playing)
    }

@Composable
private fun appLaunchPageLabel(page: AppLaunchPage): String =
    when (page) {
        AppLaunchPage.Store -> stringResource(R.string.launch_page_store)
        AppLaunchPage.Library -> stringResource(R.string.launch_page_library)
    }

@Composable
private fun GeneralSettingsStyle(content: @Composable (expressive: Boolean) -> Unit) {
    if (LocalSpaceUiPresentation.current || LocalInterfaceStyle.current != InterfaceStyle.Material3) {
        content(false)
        return
    }
    CompositionLocalProvider(
        LocalControlSectionStyle provides controlSectionStyle().copy(grouped = false, usesCard = false, itemSpacing = 6.dp),
        LocalControlRowStyle provides controlRowStyle().copy(
            shape = RoundedCornerShape(22.dp),
            containerRest = MaterialTheme.colorScheme.surfaceVariant,
            containerFocused = accentSurface(),
            borderRestWidth = 0.dp,
            horizontalPadding = 18.dp,
            verticalPadding = 14.dp,
            labelStyle = MaterialTheme.typography.titleMedium,
        ),
    ) { content(true) }
}

@Composable
private fun CategorySettingsSection(
    selectedCategory: SettingsCategory?,
    category: SettingsCategory,
    searchQuery: String,
    title: String,
    vararg keywords: String,
    generalIcon: ImageVector? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    if (searchQuery.isNotBlank() || selectedCategory == null || selectedCategory == category) {
        // Keep headings in search results, but avoid repeating the page title on the first card.
        val heading = if (searchQuery.isBlank() && !LocalSpaceUiPresentation.current && title == stringResource(category.titleRes)) "" else title
        when (category) {
            SettingsCategory.General -> GeneralSettingsStyle { expressive ->
                if (generalIcon == null || !expressive) {
                    SearchableSettingsSection(searchQuery, heading, *keywords, content = content)
                } else {
                    SearchableSettingsSection(searchQuery, "", title, *keywords) {
                        Row(Modifier.padding(top = 8.dp, bottom = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            ExpressiveBadge(generalIcon, 36.dp)
                            Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                        }
                        content()
                    }
                }
            }
            SettingsCategory.About, SettingsCategory.Account, SettingsCategory.BugReports, SettingsCategory.GameAssist -> {
                val style = controlSectionStyle()
                CompositionLocalProvider(
                    LocalControlSectionStyle provides if (LocalSpaceUiPresentation.current) style else
                        style.copy(grouped = false, usesCard = false, itemSpacing = 8.dp),
                ) {
                    SearchableSettingsSection(searchQuery, heading, *keywords, content = content)
                }
            }
            else -> SearchableSettingsSection(searchQuery, heading, *keywords, content = content)
        }
    }
}
