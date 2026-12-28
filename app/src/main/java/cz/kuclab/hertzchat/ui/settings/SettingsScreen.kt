package cz.kuclab.hertzchat.ui.settings

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import cz.kuclab.hertzchat.BuildConfig
import cz.kuclab.hertzchat.R
import cz.kuclab.hertzchat.data.agent.GerinAgentStatus
import cz.kuclab.hertzchat.data.agent.NotificationPermissionPrompt
import cz.kuclab.hertzchat.ui.assistant.agent.GerinAgentViewModel
import cz.kuclab.hertzchat.ui.assistant.agent.GerinFeature
import cz.kuclab.hertzchat.ui.assistant.agent.GerinFeaturesViewModel
import cz.kuclab.hertzchat.ui.assistant.agent.GerinUsageBar
import cz.kuclab.hertzchat.ui.assistant.agent.gerinMascotState
import cz.kuclab.hertzchat.ui.common.AppCard
import cz.kuclab.hertzchat.ui.common.AppDropdownMenu
import cz.kuclab.hertzchat.ui.common.AtomSpinner
import cz.kuclab.hertzchat.ui.common.GerinContactAvatar
import cz.kuclab.hertzchat.ui.common.GlassAmbientBackground
import cz.kuclab.hertzchat.ui.common.GlassBar
import cz.kuclab.hertzchat.ui.common.GlassDivider
import cz.kuclab.hertzchat.ui.common.GlassMenuItem
import cz.kuclab.hertzchat.ui.common.GlassPillButton
import cz.kuclab.hertzchat.ui.common.GlassSwitch
import cz.kuclab.hertzchat.ui.common.GlassTextButton
import cz.kuclab.hertzchat.ui.common.HertzAlertDialog
import cz.kuclab.hertzchat.ui.common.HertzGlass
import cz.kuclab.hertzchat.ui.common.HertzLinearProgressIndicator
import cz.kuclab.hertzchat.ui.common.HertzListHost
import cz.kuclab.hertzchat.ui.common.HertzListRow
import cz.kuclab.hertzchat.ui.common.LanguagePickerRow
import cz.kuclab.hertzchat.ui.common.glassClickable
import cz.kuclab.hertzchat.ui.common.glassFocusRing
import cz.kuclab.hertzchat.ui.common.glassPressAlpha
import cz.kuclab.hertzchat.ui.common.softScrollFade
import cz.kuclab.hertzchat.ui.theme.GerinPalette
import cz.kuclab.hertzchat.ui.theme.HertzDimensions
import cz.kuclab.hertzchat.ui.theme.HertzIcons
import cz.kuclab.hertzchat.ui.theme.HertzMotion
import cz.kuclab.hertzchat.ui.theme.HertzShapes
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.delay

/**
 * Unified Profile & Settings screen:
 * Account/Usage, Notifications, Email, Connectors (Calendar/Vault), Devices, Time zone,
 * Language, Media, Updates, About, and Log out.
 * Chat-only tools (Soul, Memory, Spaces, Files, Schedules, Skills, Behavior, Dreams, Brain)
 * live exclusively inside the Chat menu.
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenFeature: (GerinFeature) -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
    agentViewModel: GerinAgentViewModel = hiltViewModel(),
    featureViewModel: GerinFeaturesViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsState()
    val mediaBytes by viewModel.mediaBytes.collectAsState()
    val updateCheckState by viewModel.updateCheckState.collectAsState()
    val agentState by agentViewModel.state.collectAsState()
    val usageState by featureViewModel.accountUsage.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var confirmClearMedia by remember { mutableStateOf(false) }
    var confirmLogout by remember { mutableStateOf(false) }

    val signedIn = agentState.hasLink &&
        agentState.status != GerinAgentStatus.NOT_PAIRED &&
        agentState.status != GerinAgentStatus.REVOKED &&
        agentState.status != GerinAgentStatus.PAIRING
    val mascotState = gerinMascotState(
        connected = agentState.networkOnline && signedIn,
        hasLink = agentState.hasLink,
        phase = null,
        errorCode = agentState.errorCode,
        stopped = false,
        doneMessageVisible = false,
    )

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { /* user preference is already saved; Android controls system delivery */ }

    LaunchedEffect(lifecycleOwner, signedIn) {
        if (!signedIn) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                featureViewModel.refreshUsageSilent()
                delay(5_000L)
            }
        }
    }

    val hazeState = remember { HazeState() }
    Scaffold { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Box(modifier = Modifier.fillMaxSize().haze(hazeState, HertzGlass.hazeStyle())) {
                GlassAmbientBackground()
                HertzListHost {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = HertzDimensions.ScreenPadding)
                            .softScrollFade(),
                        contentPadding = PaddingValues(
                            top = HertzDimensions.BarContentTop + HertzDimensions.Grid,
                            bottom = HertzDimensions.SectionSpaceLarge,
                        ),
                    ) {
                        item(key = "profile-card") {
                            HertzListRow {
                                SettingsCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
                                    ) {
                                        GerinContactAvatar(
                                            size = HertzDimensions.AvatarSizeLarge,
                                            contentDescription = null,
                                            state = mascotState,
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.app_name),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = HertzGlass.contentOnGlass(),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (!agentState.accountLabel.isNullOrBlank()) {
                                                Text(
                                                    text = agentState.accountLabel!!,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(top = HertzDimensions.Grid),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item(key = "usage-card") {
                            HertzListRow {
                                GerinUsageBar(
                                    usage = usageState.data,
                                    busy = usageState.busy && usageState.data == null,
                                    hasError = usageState.errorCode != null && usageState.data == null,
                                    onClick = { onOpenFeature(GerinFeature.USAGE) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = HertzDimensions.GridLarge),
                                )
                            }
                        }

                        item(key = "section-notifications") {
                            HertzListRow {
                                SectionTitle(
                                    HertzIcons.Bell,
                                    stringResource(R.string.settings_notifications_title),
                                )
                            }
                        }
                        item(key = "notifications-card") {
                            HertzListRow {
                                SettingsCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.settings_notifications_title),
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = HertzGlass.contentOnGlass(),
                                            )
                                            Text(
                                                text = stringResource(R.string.settings_notifications_subtitle),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(top = HertzDimensions.Grid),
                                            )
                                        }
                                        GlassSwitch(
                                            checked = agentState.notifyEnabled,
                                            onCheckedChange = { enabled ->
                                                if (enabled && NotificationPermissionPrompt.needsRuntimePermission() &&
                                                    !NotificationPermissionPrompt.isGranted(context)
                                                ) {
                                                    val activity = context.findActivity()
                                                    if (activity != null) {
                                                        NotificationPermissionPrompt.request(
                                                            activity = activity,
                                                            openSettingsWhenBlocked = true,
                                                        ) {
                                                            notificationPermissionLauncher.launch(
                                                                Manifest.permission.POST_NOTIFICATIONS,
                                                            )
                                                        }
                                                    }
                                                }
                                                agentViewModel.setNotifyEnabled(enabled)
                                            },
                                            contentDescription = stringResource(R.string.settings_notifications_title),
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "section-connectors") {
                            HertzListRow {
                                SectionTitle(
                                    HertzIcons.Connectors,
                                    stringResource(R.string.gerin_profile_drawer_connectors),
                                )
                            }
                        }
                        item(key = "connectors-card") {
                            HertzListRow {
                                SettingsListCard {
                                    SettingsTapRow(
                                        icon = HertzIcons.Mail,
                                        title = stringResource(R.string.gerin_account_gmail_title),
                                        subtitle = null,
                                        onClick = { onOpenFeature(GerinFeature.GMAIL) },
                                    )
                                    GlassDivider(modifier = Modifier.padding(horizontal = HertzDimensions.Grid))
                                    SettingsTapRow(
                                        icon = HertzIcons.Connectors,
                                        title = stringResource(R.string.gerin_profile_apps),
                                        subtitle = null,
                                        onClick = { onOpenFeature(GerinFeature.CONNECTORS) },
                                    )
                                    GlassDivider(modifier = Modifier.padding(horizontal = HertzDimensions.Grid))
                                    SettingsTapRow(
                                        icon = HertzIcons.Calendar,
                                        title = stringResource(R.string.gerin_account_calendar_title),
                                        subtitle = null,
                                        onClick = { onOpenFeature(GerinFeature.CALENDAR) },
                                    )
                                    GlassDivider(modifier = Modifier.padding(horizontal = HertzDimensions.Grid))
                                    SettingsTapRow(
                                        icon = HertzIcons.Lock,
                                        title = stringResource(R.string.gerin_profile_vault),
                                        subtitle = null,
                                        onClick = { onOpenFeature(GerinFeature.VAULT) },
                                    )
                                }
                            }
                        }

                        item(key = "section-account") {
                            HertzListRow {
                                SectionTitle(
                                    HertzIcons.Account,
                                    stringResource(R.string.gerin_profile_drawer_account),
                                )
                            }
                        }
                        item(key = "account-card") {
                            HertzListRow {
                                SettingsListCard {
                                    SettingsTapRow(
                                        icon = HertzIcons.Smartphone,
                                        title = stringResource(R.string.gerin_devices_title),
                                        subtitle = null,
                                        onClick = { onOpenFeature(GerinFeature.DEVICES) },
                                    )
                                    GlassDivider(modifier = Modifier.padding(horizontal = HertzDimensions.Grid))
                                    SettingsTapRow(
                                        icon = HertzIcons.Clock,
                                        title = stringResource(R.string.gerin_account_timezone_title),
                                        subtitle = null,
                                        onClick = { onOpenFeature(GerinFeature.TIMEZONE) },
                                    )
                                }
                            }
                        }

                        item(key = "section-language") {
                            HertzListRow {
                                SectionTitle(
                                    HertzIcons.Globe,
                                    stringResource(R.string.settings_section_language),
                                )
                            }
                        }
                        item(key = "language-card") {
                            HertzListRow {
                                SettingsCard {
                                    LanguagePickerRow(
                                        label = stringResource(R.string.settings_language_label),
                                        currentCode = settings.languageCode,
                                        onChange = viewModel::setLanguageCode,
                                        showIcon = false,
                                    )
                                }
                            }
                        }

                        item(key = "section-media") {
                            HertzListRow {
                                SectionTitle(
                                    HertzIcons.Storage,
                                    stringResource(R.string.settings_section_media),
                                )
                            }
                        }
                        item(key = "media-card") {
                            HertzListRow {
                                SettingsCard {
                                    MediaQualityRow(
                                        current = settings.mediaQuality,
                                        onChange = viewModel::setMediaQuality,
                                    )
                                    GlassDivider(modifier = Modifier.padding(vertical = HertzDimensions.CardPadding))
                                    StorageRow(
                                        bytes = mediaBytes,
                                        onClear = { confirmClearMedia = true },
                                    )
                                }
                            }
                        }

                        item(key = "section-updates") {
                            HertzListRow {
                                SectionTitle(
                                    HertzIcons.Update,
                                    stringResource(R.string.settings_section_updates),
                                )
                            }
                        }
                        item(key = "updates-card") {
                            HertzListRow {
                                SettingsCard {
                                    UpdateCheckRow(
                                        currentVersion = viewModel.currentVersion,
                                        state = updateCheckState,
                                        onCheck = viewModel::checkForUpdates,
                                        onOpenRelease = { url ->
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                            }
                                        },
                                        onDownload = viewModel::downloadAndInstall,
                                        onOpenInstallSettings = viewModel::openInstallSettings,
                                    )
                                }
                            }
                        }

                        item(key = "section-about") {
                            HertzListRow {
                                SectionTitle(
                                    HertzIcons.Info,
                                    stringResource(R.string.settings_section_about),
                                )
                            }
                        }
                        item(key = "about-card") {
                            HertzListRow {
                                SettingsCard {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                                    ) {
                                        Text(
                                            "Gerin ${BuildConfig.VERSION_NAME}",
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        Text(
                                            stringResource(R.string.settings_about_description),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                        }

                        item(key = "logout-button") {
                            HertzListRow {
                                GlassPillButton(
                                    text = stringResource(R.string.gerin_agent_logout),
                                    icon = HertzIcons.Logout,
                                    onClick = { confirmLogout = true },
                                    filled = false,
                                    destructive = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = HertzDimensions.SectionSpaceLarge),
                                )
                            }
                        }
                    }
                }
            }
            GlassBar(
                title = stringResource(R.string.settings_profile_title),
                hazeState = hazeState,
                onBack = onBack,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
    }

    if (confirmClearMedia) {
        HertzAlertDialog(
            onDismissRequest = { confirmClearMedia = false },
            title = { Text(stringResource(R.string.settings_media_clear)) },
            text = { Text(stringResource(R.string.settings_media_clear_confirm)) },
            dismissButton = {
                GlassTextButton(
                    text = stringResource(R.string.common_cancel),
                    onClick = { confirmClearMedia = false },
                )
            },
            confirmButton = {
                GlassPillButton(
                    text = stringResource(R.string.settings_media_clear),
                    onClick = {
                        confirmClearMedia = false
                        viewModel.clearMediaCache()
                    },
                    destructive = true,
                )
            },
        )
    }

    if (confirmLogout) {
        HertzAlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text(stringResource(R.string.gerin_agent_logout)) },
            text = { Text(stringResource(R.string.gerin_home_logout_confirm)) },
            dismissButton = {
                GlassTextButton(
                    text = stringResource(R.string.common_cancel),
                    onClick = { confirmLogout = false },
                )
            },
            confirmButton = {
                GlassPillButton(
                    text = stringResource(R.string.gerin_agent_logout),
                    onClick = {
                        confirmLogout = false
                        agentViewModel.revoke()
                        onBack()
                    },
                    destructive = true,
                )
            },
        )
    }
}

private fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun SettingsTapRow(
    icon: ImageVector?,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val press = glassPressAlpha(interactionSource)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = HertzDimensions.TouchTarget)
            .clip(HertzShapes.CardInner)
            .glassClickable(interactionSource, onClick)
            .background(HertzGlass.contentOnGlass().copy(alpha = 0.08f * press), HertzShapes.CardInner)
            .glassFocusRing(HertzShapes.CardInner, interactionSource)
            .padding(horizontal = HertzDimensions.Grid, vertical = HertzDimensions.GridLarge),
        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(HertzShapes.Pill)
                    .background(HertzGlass.fillRaised()),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = HertzGlass.contentOnGlass(),
                    modifier = Modifier.size(HertzDimensions.IconSize),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = HertzGlass.contentOnGlass(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Icon(
            HertzIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(HertzDimensions.IconSizeSmall),
        )
    }
}

/** Symmetric 16 dp padding on all 4 sides (left, right, top, bottom). */
@Composable
private fun SettingsCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HertzDimensions.CardPadding)
                .animateContentSize(HertzMotion.containerSpec()),
            content = content,
        )
    }
}

/** Concentric 12 dp inset for cards holding tappable rows (12 dp + 4 dp row pad = 16 dp visual). */
@Composable
private fun SettingsListCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HertzDimensions.GridLarge)
                .animateContentSize(HertzMotion.containerSpec()),
            content = content,
        )
    }
}

@Composable
private fun SectionTitle(
    icon: ImageVector,
    text: String,
    top: Dp = HertzDimensions.SectionSpace,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = top, bottom = HertzDimensions.GridMedium),
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(HertzDimensions.IconSizeSmall),
        )
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = HertzDimensions.GridMedium),
        )
    }
}

@Composable
private fun MediaQualityRow(current: String, onChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val options = listOf(
        "ORIGINAL" to stringResource(R.string.settings_media_quality_original),
        "HIGH" to stringResource(R.string.settings_media_quality_high),
        "BALANCED" to stringResource(R.string.settings_media_quality_balanced),
    )
    val currentLabel = options.firstOrNull { it.first == current }?.second ?: current

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.settings_media_quality_label),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Box(contentAlignment = Alignment.CenterEnd) {
            GlassTextButton(
                text = currentLabel,
                onClick = { expanded = true },
                modifier = Modifier.wrapContentWidth(),
            )
            AppDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { (value, label) ->
                    GlassMenuItem(text = label, onClick = { onChange(value); expanded = false })
                }
            }
        }
    }
}

@Composable
private fun UpdateCheckRow(
    currentVersion: String,
    state: UpdateCheckState,
    onCheck: () -> Unit,
    onOpenRelease: (String) -> Unit,
    onDownload: (apkUrl: String, version: String) -> Unit,
    onOpenInstallSettings: () -> Unit,
) {
    // Version header row: strictly symmetric 16 dp spacing above/below buttons.
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.settings_installed_version),
            style = MaterialTheme.typography.bodyMedium,
            color = HertzGlass.contentOnGlass(),
        )
        Text(
            text = currentVersion,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    when (state) {
        UpdateCheckState.Idle, UpdateCheckState.Checking -> {
            GlassPillButton(
                text = stringResource(R.string.settings_check_update),
                onClick = onCheck,
                enabled = state !is UpdateCheckState.Checking,
                loading = state is UpdateCheckState.Checking,
                filled = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = HertzDimensions.CardPadding),
            )
        }
        is UpdateCheckState.UpToDate -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = HertzDimensions.CardPadding),
                horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    HertzIcons.Check,
                    contentDescription = null,
                    tint = Color(GerinPalette.Success),
                    modifier = Modifier.size(HertzDimensions.IconSize),
                )
                Text(
                    stringResource(R.string.settings_up_to_date),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(GerinPalette.Success),
                    modifier = Modifier.weight(1f),
                )
            }
            GlassPillButton(
                text = stringResource(R.string.settings_check_update),
                onClick = onCheck,
                filled = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = HertzDimensions.CardPadding),
            )
        }
        is UpdateCheckState.Available -> {
            val interactionSource = remember { MutableInteractionSource() }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = HertzDimensions.CardPadding)
                    .clip(HertzShapes.Small)
                    .glassClickable(interactionSource, onClick = { onOpenRelease(state.url) }),
                horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    HertzIcons.Update,
                    contentDescription = null,
                    tint = Color(GerinPalette.Info),
                    modifier = Modifier.size(HertzDimensions.IconSize),
                )
                Text(
                    stringResource(R.string.settings_update_available, state.version),
                    style = MaterialTheme.typography.bodyMedium,
                    color = HertzGlass.contentOnGlass(),
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    HertzIcons.ChevronRight,
                    contentDescription = stringResource(R.string.settings_open_release),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(HertzDimensions.IconSizeSmall),
                )
            }
            val apkUrl = state.apkUrl
            if (apkUrl != null) {
                GlassPillButton(
                    text = stringResource(R.string.settings_download_install),
                    onClick = { onDownload(apkUrl, state.version) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = HertzDimensions.CardPadding),
                )
            } else {
                GlassPillButton(
                    text = stringResource(R.string.settings_open_release),
                    onClick = { onOpenRelease(state.url) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = HertzDimensions.CardPadding),
                )
            }
        }
        is UpdateCheckState.Downloading -> {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = HertzDimensions.CardPadding),
                verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
            ) {
                if (state.progress < 0f) {
                    AtomSpinner(color = MaterialTheme.colorScheme.primary, size = HertzDimensions.IconSize)
                } else {
                    HertzLinearProgressIndicator(progress = state.progress, modifier = Modifier.fillMaxWidth())
                }
                Text(
                    stringResource(R.string.settings_downloading, (state.progress.coerceAtLeast(0f) * 100).toInt()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        is UpdateCheckState.InstallBlocked -> {
            Text(
                stringResource(R.string.settings_install_blocked),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = HertzDimensions.CardPadding),
            )
            GlassPillButton(
                text = stringResource(R.string.settings_open_install_settings),
                onClick = onOpenInstallSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = HertzDimensions.CardPadding),
            )
            GlassPillButton(
                text = stringResource(R.string.settings_download_install),
                onClick = { onDownload(state.apkUrl, state.version) },
                filled = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = HertzDimensions.CardPadding),
            )
        }
        is UpdateCheckState.Error -> {
            Text(
                state.message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = HertzDimensions.CardPadding),
            )
            GlassPillButton(
                text = stringResource(R.string.settings_check_update),
                onClick = onCheck,
                filled = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = HertzDimensions.CardPadding),
            )
        }
    }
}

@Composable
private fun StorageRow(bytes: Long, onClear: () -> Unit) {
    val mb = bytes / (1024.0 * 1024.0)
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.settings_media_storage_label, mb),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.fillMaxWidth(),
        )
        GlassPillButton(
            text = stringResource(R.string.settings_media_clear),
            onClick = onClear,
            enabled = bytes > 0L,
            filled = false,
            icon = HertzIcons.Delete,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = HertzDimensions.CardPadding),
        )
    }
}
