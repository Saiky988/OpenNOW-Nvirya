package com.opencloudgaming.opennow

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DeveloperMode
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Monitor
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import com.opencloudgaming.opennow.ui.theme.AppAppearanceMode
import com.opencloudgaming.opennow.ui.theme.LocalAppAppearanceMode
import com.opencloudgaming.opennow.ui.theme.LocalAppAppearanceSetter
import com.opencloudgaming.opennow.ui.theme.OpenNowPalette

internal enum class SettingsCategory(
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int,
    val icon: ImageVector,
) {
    General(R.string.settings_category_general, R.string.settings_category_general_summary, Icons.Outlined.Tune),
    Updates(R.string.settings_category_updates, R.string.settings_category_updates_summary, Icons.Outlined.Download),
    Stream(R.string.settings_category_stream, R.string.settings_category_stream_summary, Icons.Outlined.Monitor),
    GameAssist(R.string.settings_category_game_assist, R.string.settings_category_game_assist_summary, Icons.Outlined.AutoAwesome),
    Recording(R.string.settings_category_recording, R.string.settings_category_recording_summary, Icons.Outlined.Movie),
    OnScreenControls(R.string.controls_title, R.string.controls_summary, Icons.Outlined.TouchApp),
    Overlay(R.string.overlay_title, R.string.overlay_summary, Icons.Outlined.Insights),
    Input(R.string.settings_category_input, R.string.settings_category_input_summary, Icons.Outlined.SportsEsports),
    Interface(R.string.settings_category_interface, R.string.settings_category_interface_summary, Icons.Outlined.Palette),
    Account(R.string.settings_category_account, R.string.settings_category_account_summary, Icons.Outlined.Person),
    BugReports(
        R.string.settings_category_bug_reports,
        R.string.settings_category_bug_reports_summary,
        Icons.Outlined.BugReport,
    ),
    RequestGame(R.string.settings_request_game, R.string.settings_request_game_summary, Icons.Outlined.AddCircleOutline),
    TestNetwork(R.string.settings_test_network, R.string.settings_test_network_summary, Icons.Outlined.Speed),
    TvPairing(R.string.tv_pair_settings_title, R.string.tv_pair_settings_summary, Icons.Outlined.Tv),
    Advanced(R.string.settings_category_advanced, R.string.settings_category_advanced_summary, Icons.Outlined.Science),
    Changelogs(R.string.changelog_title, R.string.changelog_summary, Icons.Outlined.History),
    About(R.string.settings_category_about, R.string.settings_category_about_summary, Icons.Outlined.Info),

    /** Hidden until the About build-number gesture unlocks it. See `AndroidDeveloperOptions.kt`. */
    Developer(
        R.string.settings_category_developer,
        R.string.settings_category_developer_summary,
        Icons.Outlined.DeveloperMode,
    ),
}

internal fun settingsCategories(developerOptionsUnlocked: Boolean): List<SettingsCategory> =
    SettingsCategory.entries.filter {
        settingsCategoryParent(it) == null &&
            it != SettingsCategory.Updates &&
            it != SettingsCategory.BugReports &&
            (it != SettingsCategory.Developer || developerOptionsUnlocked)
    }

internal val gfnSupportCategories = listOf(SettingsCategory.RequestGame, SettingsCategory.TestNetwork)

internal fun settingsCategoryParent(category: SettingsCategory?): SettingsCategory? =
    when (category) {
        SettingsCategory.TvPairing -> SettingsCategory.Account
        SettingsCategory.Updates -> SettingsCategory.General
        else -> null
    }

internal fun settingsRouteDepth(category: SettingsCategory?): Int = when (category) {
    null -> 0
    else -> if (settingsCategoryParent(category) != null) 2 else 1
}

@Composable
private fun SettingsAccountCard(
    state: OpenNowUiState,
    rail: Boolean,
    active: Boolean,
    onClick: () -> Unit,
) {
    val account = state.activeCloudAccount ?: state.savedAccounts.firstOrNull()
    val label = stringResource(R.string.settings_category_account)
    val email = account?.email?.takeIf { it.isNotBlank() }
    val name = account?.displayName?.takeIf { it.isNotBlank() } ?: email ?: label
    val tier = state.subscriptionInfo?.membershipTier?.takeUnless { state.partner.active || it.isBlank() }
        ?: account?.membershipTier?.takeIf { it.isNotBlank() }
    val subtitle = when {
        account == null -> if (rail) null else stringResource(R.string.settings_category_account_summary)
        account.providerCode == XBOX_PROVIDER_CODE -> xboxLoginProvider.displayName
        rail -> null
        else -> email?.takeUnless { it == name }
    }
    val colors = MaterialTheme.colorScheme
    NavigationRow(rail, active, onClick, background = if (rail) colors.surfaceVariant else colors.surface) {
        val badgeSize = if (rail) 34.dp else 52.dp
        if (account != null) {
            AccountProfileBadge(account, badgeSize)
        } else ExpressiveBadge(badgeSize, profile = true) {
            Icon(SettingsCategory.Account.icon, null, modifier = Modifier.size(if (rail) 20.dp else 26.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    name, color = colors.onSurface,
                    modifier = Modifier.weight(1f, fill = false).then(
                        if (name == label) Modifier else Modifier.semantics { contentDescription = label }
                    ),
                    style = if (rail) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                if (!rail && !tier.isNullOrBlank()) {
                    val paid = tier.uppercase().let {
                        it.contains("ULTIMATE") || it.contains("PRIORITY") || it.contains("PERFORMANCE")
                    }
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(if (paid) colors.primary else colors.surfaceVariant)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                        Text(
                            tier.uppercase(),
                            color = if (paid) colors.onPrimary else colors.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            if (subtitle != null) Text(
                subtitle, color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private val navigationGroups = listOf(
    R.string.settings_group_gameplay to listOf(
        SettingsCategory.Stream, SettingsCategory.Input, SettingsCategory.GameAssist,
        SettingsCategory.OnScreenControls, SettingsCategory.Overlay, SettingsCategory.Recording,
    ),
    R.string.settings_group_app to listOf(
        SettingsCategory.Interface, SettingsCategory.General,
    ),
    R.string.settings_group_system to listOf(
        SettingsCategory.Advanced, SettingsCategory.TestNetwork, SettingsCategory.About, SettingsCategory.Developer,
    ),
)

@Composable
private fun SettingsThemeModeRow() {
    val current = LocalAppAppearanceMode.current
    val setMode = LocalAppAppearanceSetter.current
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(14.dp)
    val options = listOf(
        Triple(AppAppearanceMode.System, Icons.Outlined.BrightnessAuto, R.string.theme_system),
        Triple(AppAppearanceMode.Light, Icons.Outlined.LightMode, R.string.theme_light),
        Triple(AppAppearanceMode.Dark, Icons.Outlined.DarkMode, R.string.theme_dark),
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            stringResource(R.string.theme_mode),
            Modifier.padding(start = 6.dp).semantics { heading() },
            color = colors.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outlineVariant),
        ) {
            Row(
                Modifier.fillMaxWidth().padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                options.forEach { (mode, icon, labelRes) ->
                    val selected = current == mode
                    Row(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) colors.surfaceVariant else Color.Transparent)
                            .clickable { setMode(mode) }
                            .padding(vertical = 9.dp, horizontal = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (selected) colors.onSurface else colors.onSurfaceVariant,
                        )
                        Text(
                            stringResource(labelRes),
                            color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SettingsNavigation(
    state: OpenNowUiState,
    categories: List<SettingsCategory>,
    onSelectCategory: (SettingsCategory) -> Unit,
    onOpenSearch: () -> Unit,
    rail: Boolean = false,
    active: SettingsCategory? = null,
    tvProfile: Boolean = false,
) = ExpressiveSection {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = if (rail) Modifier.fillMaxSize().focusGroup()
            .padding(start = 8.dp, end = 10.dp, top = 6.dp) else Modifier.fillMaxWidth().padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(if (rail) 6.dp else 14.dp),
    ) {
        Text(
            stringResource(R.string.nav_settings),
            modifier = Modifier.padding(start = if (rail) 10.dp else 4.dp).semantics { heading() },
            color = colors.onBackground,
            style = if (rail) MaterialTheme.typography.titleLarge else MaterialTheme.typography.displaySmall,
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
        Column(
            modifier = if (rail) Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp) else Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(if (rail) 6.dp else 14.dp),
        ) {
            SettingsAccountCard(state, rail, active == SettingsCategory.Account) {
                onSelectCategory(SettingsCategory.Account)
            }
            val streamCfg = state.activeStreamSettings ?: state.settings.stream
            val streamLiveValue = remember(streamCfg.resolution, streamCfg.fps) {
                val height = streamCfg.resolution.substringAfter('x', streamCfg.resolution)
                "${height}p · ${streamCfg.fps}"
            }
            val inputLiveValue = stringResource(
                if (state.settings.controllerMode) R.string.settings_live_input_controller
                else R.string.settings_live_input_touch,
            )
            navigationGroups.forEachIndexed { groupIdx, (label, members) ->
                val visible = remember(categories, members) { members.filter { it in categories } }
                if (visible.isEmpty()) return@forEachIndexed
                if (rail) {
                    HorizontalDivider(color = colors.outlineVariant)
                } else {
                    Text(
                        stringResource(label).uppercase(),
                        Modifier.padding(start = 6.dp, top = 6.dp).semantics { heading() },
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = androidx.compose.ui.unit.TextUnit(0.8f, androidx.compose.ui.unit.TextUnitType.Sp),
                    )
                }
                val groupShape = RoundedCornerShape(16.dp)
                Column(
                    modifier = if (rail) Modifier else Modifier.fillMaxWidth()
                        .clip(groupShape)
                        .background(colors.surface),
                    verticalArrangement = Arrangement.spacedBy(if (rail) 2.dp else 0.dp),
                ) {
                    visible.forEachIndexed { index, category ->
                        if (!rail && index > 0) HorizontalDivider(
                            Modifier.padding(start = 58.dp, end = 16.dp),
                            color = colors.outlineVariant,
                        )
                        val trailingValue = when {
                            rail -> null
                            category == SettingsCategory.Stream -> streamLiveValue
                            category == SettingsCategory.Input -> inputLiveValue
                            else -> null
                        }
                        SettingsCategoryRow(
                            category = category,
                            rail = rail,
                            active = active == category,
                            shape = if (rail) CircleShape else RectangleShape,
                            summary = when {
                                rail -> null
                                tvProfile || category in setOf(
                                    SettingsCategory.Stream,
                                    SettingsCategory.Input,
                                    SettingsCategory.GameAssist,
                                ) -> stringResource(category.summaryRes)
                                else -> null
                            },
                            trailingValue = trailingValue,
                            onClick = { onSelectCategory(category) },
                        )
                    }
                }
                if (!rail && groupIdx == 0) {
                    SettingsThemeModeRow()
                }
            }
            SettingsVersion(Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@Composable
internal fun SettingsVersion(modifier: Modifier = Modifier) {
    Text(
        "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
        modifier = modifier.padding(vertical = 6.dp),
        style = MaterialTheme.typography.bodySmall,
        color = if (LocalSpaceUiPresentation.current) SpaceMuted else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun SettingsCategoryRow(
    category: SettingsCategory,
    rail: Boolean,
    active: Boolean,
    shape: androidx.compose.ui.graphics.Shape,
    summary: String?,
    trailingValue: String? = null,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val background = Color.Transparent
    NavigationRow(rail, active, onClick, background, shape) { highlight ->
        if (rail) {
            Icon(category.icon, null, tint = if (highlight) colors.primary else colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp))
        } else {
            Box(
                Modifier
                    .size(30.dp)
                    .background(if (highlight) colors.primary else colors.surfaceVariant, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    category.icon,
                    null,
                    tint = if (highlight) colors.onPrimary else colors.onSurfaceVariant,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(category.titleRes),
                color = if (highlight) colors.primary else colors.onSurface,
                style = if (rail) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyLarge,
                fontWeight = if (rail && !highlight) FontWeight.Medium else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (summary != null) Text(
                summary,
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
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun NavigationRow(
    rail: Boolean,
    active: Boolean,
    onClick: () -> Unit,
    background: Color,
    shape: androidx.compose.ui.graphics.Shape = panelShape(if (rail) 20 else 28),
    content: @Composable RowScope.(Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var focused by remember { mutableStateOf(false) }
    val highlight = focused || active
    val focusRadius = if (rail) 24.dp else 20.dp
    // Deep links and rotation can select an item below the visible part of a short rail.
    val selection = if (rail) {
        val requester = remember { BringIntoViewRequester() }
        if (active) LaunchedEffect(Unit) {
            // Initial selection can be composed before the scroll viewport has been laid out.
            withFrameNanos { }
            requester.bringIntoView()
        }
        Modifier.bringIntoViewRequester(requester).semantics { selected = active }
    } else Modifier
    Box(Modifier.fillMaxWidth().glassEdge(shape, glassEnabled && !rail && background != Color.Transparent)) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = if (rail) 48.dp else 56.dp)
                .then(selection)
                .clip(if (focused) RoundedCornerShape(focusRadius) else shape)
                .onFocusChanged { focused = it.isFocused }
                .background(if (highlight) accentSurface() else background)
                .clickable(onClick = onClick)
                .padding(horizontal = if (rail) 10.dp else 16.dp, vertical = if (rail) 6.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (rail) 10.dp else 14.dp),
        ) {
            content(highlight)
            if (!rail) Icon(
                painterResource(R.drawable.ic_chevron_right), null,
                tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp),
            )
        }
        InteractionFocusFrame(focused, focusRadius, LocalAbsoluteCinemaEffects.current)
    }
}
