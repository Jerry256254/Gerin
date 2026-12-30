package cz.kuclab.hertzchat.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import cz.kuclab.hertzchat.R
import cz.kuclab.hertzchat.gateway.InstalledAppOption
import cz.kuclab.hertzchat.gateway.NotificationAppFilterMode
import cz.kuclab.hertzchat.gateway.NotificationContentCategory
import cz.kuclab.hertzchat.gateway.NotificationDetailLevel
import cz.kuclab.hertzchat.gateway.NotificationGatewayRules
import cz.kuclab.hertzchat.gateway.NotificationGatewayRulesEngine
import cz.kuclab.hertzchat.gateway.QueuedGatewayNotification
import cz.kuclab.hertzchat.ui.common.AppCard
import cz.kuclab.hertzchat.ui.common.AtomSpinner
import cz.kuclab.hertzchat.ui.common.GlassAmbientBackground
import cz.kuclab.hertzchat.ui.common.GlassBar
import cz.kuclab.hertzchat.ui.common.GlassDivider
import cz.kuclab.hertzchat.ui.common.GlassPillButton
import cz.kuclab.hertzchat.ui.common.GlassSwitch
import cz.kuclab.hertzchat.ui.common.GlassTextButton
import cz.kuclab.hertzchat.ui.common.HertzAlertDialog
import cz.kuclab.hertzchat.ui.common.HertzGlass
import cz.kuclab.hertzchat.ui.common.HertzListHost
import cz.kuclab.hertzchat.ui.common.HertzListRow
import cz.kuclab.hertzchat.ui.common.HertzModalBottomSheet
import cz.kuclab.hertzchat.ui.common.HertzTextField
import cz.kuclab.hertzchat.ui.common.softScrollFade
import cz.kuclab.hertzchat.ui.theme.GerinPalette
import cz.kuclab.hertzchat.ui.theme.HertzDimensions
import cz.kuclab.hertzchat.ui.theme.HertzIcons
import cz.kuclab.hertzchat.ui.theme.HertzShapes
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import java.text.DateFormat
import java.util.Date

/**
 * Full on-device configuration and transparency dashboard for Gerin's Phone
 * Notification Gateway: master toggle, Notification Access permission, one-tap
 * pause/revoke, app allow/deny picker, content categories, detail level,
 * time window, retention, phone action permissions (all default OFF), and live
 * audit of currently shared notifications.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationGatewayScreen(
    onBack: () -> Unit,
    viewModel: NotificationGatewayViewModel = hiltViewModel(),
) {
    val rules by viewModel.rules.collectAsState()
    val pending by viewModel.pending.collectAsState()
    val shared by viewModel.shared.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val listenerGranted by viewModel.listenerGranted.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()
    val appsLoading by viewModel.appsLoading.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    var appPickerOpen by remember { mutableStateOf(false) }
    var timePickerTarget by remember { mutableStateOf<TimeWindowEdge?>(null) }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.refreshPermissionState()
        }
    }

    val hazeState = remember { HazeState() }
    val dateFormat = remember { DateFormat.getTimeInstance(DateFormat.SHORT) }
    val dateTimeFormat = remember {
        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
    }

    Box(modifier = Modifier.fillMaxSize()) {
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
                    verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                ) {
                    // 1. Master status, Notification Access permission, metrics & Pause/Revoke kill switch
                    item(key = "gateway-master") {
                        HertzListRow {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(HertzDimensions.CardPadding),
                                    verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.gerin_gateway_enable_title),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = HertzGlass.contentOnGlass(),
                                                )
                                                GatewayStatusBadge(
                                                    enabled = rules.enabled,
                                                    paused = rules.paused,
                                                    listenerGranted = listenerGranted,
                                                )
                                            }
                                            Text(
                                                text = stringResource(R.string.gerin_gateway_enable_subtitle),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(top = HertzDimensions.Grid),
                                            )
                                        }
                                        GlassSwitch(
                                            checked = rules.enabled,
                                            onCheckedChange = viewModel::setEnabled,
                                            contentDescription = stringResource(R.string.gerin_gateway_enable_title),
                                        )
                                    }

                                    if (!listenerGranted) {
                                        GlassDivider()
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                                        ) {
                                            Text(
                                                text = stringResource(R.string.gerin_gateway_permission_missing),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = HertzGlass.accentText(),
                                            )
                                            GlassPillButton(
                                                text = stringResource(R.string.gerin_gateway_permission_grant),
                                                onClick = viewModel::openListenerSettings,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                    }

                                    GlassDivider()

                                    // Compact 3-stat strip
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                                    ) {
                                        GatewayMetricCell(
                                            label = stringResource(R.string.gerin_gateway_metric_pending),
                                            value = stats.pendingCount.toString(),
                                            modifier = Modifier.weight(1f),
                                        )
                                        GatewayMetricCell(
                                            label = stringResource(R.string.gerin_gateway_metric_shared),
                                            value = stats.sharedCount.toString(),
                                            modifier = Modifier.weight(1f),
                                        )
                                        GatewayMetricCell(
                                            label = stringResource(R.string.gerin_gateway_metric_blocked),
                                            value = stats.blockedCount.toString(),
                                            modifier = Modifier.weight(1f),
                                        )
                                    }

                                    if (stats.lastSyncAtEpochMs != null || !stats.lastSyncError.isNullOrBlank()) {
                                        val metaText = if (!stats.lastSyncError.isNullOrBlank()) {
                                            stringResource(R.string.gerin_gateway_sync_error, stats.lastSyncError!!)
                                        } else {
                                            stringResource(
                                                R.string.gerin_gateway_last_sync,
                                                dateTimeFormat.format(Date(stats.lastSyncAtEpochMs!!)),
                                            )
                                        }
                                        Text(
                                            text = metaText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (!stats.lastSyncError.isNullOrBlank()) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    }

                                    // One-tap kill switch (Pause & clear queue) / Resume + Sync now
                                    if (rules.enabled) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                                        ) {
                                            if (rules.paused) {
                                                GlassPillButton(
                                                    text = stringResource(R.string.gerin_gateway_resume),
                                                    onClick = viewModel::resume,
                                                    modifier = Modifier.weight(1f),
                                                )
                                            } else {
                                                GlassPillButton(
                                                    text = stringResource(R.string.gerin_gateway_pause_revoke),
                                                    onClick = viewModel::pauseAndClearQueue,
                                                    filled = false,
                                                    destructive = true,
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                            if (!rules.paused && stats.pendingCount > 0) {
                                                GlassPillButton(
                                                    text = stringResource(R.string.gerin_gateway_sync_now),
                                                    onClick = viewModel::syncNow,
                                                    filled = false,
                                                    enabled = !stats.syncing,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. What Gerin can see: Detail level, Time window, Retention
                    item(key = "section-visibility") {
                        GatewaySectionHeader(
                            icon = HertzIcons.Sliders,
                            title = stringResource(R.string.gerin_gateway_section_visibility),
                        )
                    }
                    item(key = "gateway-visibility-card") {
                        HertzListRow {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(HertzDimensions.CardPadding),
                                    verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
                                ) {
                                    // Detail level toggle: Full text vs Metadata only
                                    Column(verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium)) {
                                        Text(
                                            text = stringResource(R.string.gerin_gateway_detail_level_title),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = HertzGlass.contentOnGlass(),
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                                        ) {
                                            GatewayChoicePill(
                                                label = stringResource(R.string.gerin_gateway_detail_full),
                                                selected = rules.detailLevel == NotificationDetailLevel.FULL_TEXT,
                                                onClick = { viewModel.setDetailLevel(NotificationDetailLevel.FULL_TEXT) },
                                                modifier = Modifier.weight(1f),
                                            )
                                            GatewayChoicePill(
                                                label = stringResource(R.string.gerin_gateway_detail_metadata),
                                                selected = rules.detailLevel == NotificationDetailLevel.METADATA_ONLY,
                                                onClick = { viewModel.setDetailLevel(NotificationDetailLevel.METADATA_ONLY) },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        Text(
                                            text = stringResource(
                                                if (rules.detailLevel == NotificationDetailLevel.METADATA_ONLY) {
                                                    R.string.gerin_gateway_detail_metadata_hint
                                                } else {
                                                    R.string.gerin_gateway_detail_full_hint
                                                },
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }

                                    GlassDivider()

                                    // Active time window
                                    Column(verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = stringResource(R.string.gerin_gateway_time_window_title),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = HertzGlass.contentOnGlass(),
                                                )
                                                Text(
                                                    text = stringResource(R.string.gerin_gateway_time_window_subtitle),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            GlassSwitch(
                                                checked = rules.timeWindowEnabled,
                                                onCheckedChange = { enabled ->
                                                    viewModel.setTimeWindow(enabled = enabled)
                                                },
                                                contentDescription = stringResource(R.string.gerin_gateway_time_window_title),
                                            )
                                        }
                                        if (rules.timeWindowEnabled) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                                            ) {
                                                GatewayChoicePill(
                                                    label = stringResource(
                                                        R.string.gerin_gateway_window_from,
                                                        NotificationGatewayRulesEngine.formatMinutes(rules.windowStartMinutes),
                                                    ),
                                                    selected = true,
                                                    onClick = { timePickerTarget = TimeWindowEdge.START },
                                                    modifier = Modifier.weight(1f),
                                                )
                                                GatewayChoicePill(
                                                    label = stringResource(
                                                        R.string.gerin_gateway_window_to,
                                                        NotificationGatewayRulesEngine.formatMinutes(rules.windowEndMinutes),
                                                    ),
                                                    selected = true,
                                                    onClick = { timePickerTarget = TimeWindowEdge.END },
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                        }
                                    }

                                    GlassDivider()

                                    // Local & upload retention window
                                    Column(verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium)) {
                                        Text(
                                            text = stringResource(R.string.gerin_gateway_retention_title),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = HertzGlass.contentOnGlass(),
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                                            verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                                        ) {
                                            NotificationGatewayRules.RETENTION_HOUR_OPTIONS.forEach { hours ->
                                                GatewayChoicePill(
                                                    label = retentionLabel(hours),
                                                    selected = rules.retentionHours == hours,
                                                    onClick = { viewModel.setRetentionHours(hours) },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. Per-app Allow / Deny rules
                    item(key = "section-apps") {
                        GatewaySectionHeader(
                            icon = HertzIcons.Smartphone,
                            title = stringResource(R.string.gerin_gateway_section_apps),
                        )
                    }
                    item(key = "gateway-apps-card") {
                        HertzListRow {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(HertzDimensions.CardPadding),
                                    verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                                    ) {
                                        GatewayChoicePill(
                                            label = stringResource(R.string.gerin_gateway_mode_deny_selected),
                                            selected = rules.appFilterMode == NotificationAppFilterMode.ALLOW_ALL_EXCEPT_DENIED,
                                            onClick = { viewModel.setAppFilterMode(NotificationAppFilterMode.ALLOW_ALL_EXCEPT_DENIED) },
                                            modifier = Modifier.weight(1f),
                                        )
                                        GatewayChoicePill(
                                            label = stringResource(R.string.gerin_gateway_mode_allow_selected),
                                            selected = rules.appFilterMode == NotificationAppFilterMode.ALLOW_ONLY_SELECTED,
                                            onClick = { viewModel.setAppFilterMode(NotificationAppFilterMode.ALLOW_ONLY_SELECTED) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                    val selectedCount = when (rules.appFilterMode) {
                                        NotificationAppFilterMode.ALLOW_ALL_EXCEPT_DENIED -> rules.deniedPackages.size
                                        NotificationAppFilterMode.ALLOW_ONLY_SELECTED -> rules.allowedPackages.size
                                    }
                                    Text(
                                        text = when (rules.appFilterMode) {
                                            NotificationAppFilterMode.ALLOW_ALL_EXCEPT_DENIED ->
                                                stringResource(R.string.gerin_gateway_apps_denied_summary, selectedCount)
                                            NotificationAppFilterMode.ALLOW_ONLY_SELECTED ->
                                                stringResource(R.string.gerin_gateway_apps_allowed_summary, selectedCount)
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    GlassPillButton(
                                        text = stringResource(R.string.gerin_gateway_apps_pick),
                                        onClick = {
                                            viewModel.loadInstalledAppsIfNeeded()
                                            appPickerOpen = true
                                        },
                                        filled = false,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }

                    // 4. Content Categories
                    item(key = "section-categories") {
                        GatewaySectionHeader(
                            icon = HertzIcons.Bell,
                            title = stringResource(R.string.gerin_gateway_section_categories),
                        )
                    }
                    item(key = "gateway-categories-card") {
                        HertzListRow {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = HertzDimensions.CardPadding,
                                            vertical = HertzDimensions.GridMedium,
                                        ),
                                ) {
                                    val orderedCategories = listOf(
                                        NotificationContentCategory.MESSAGES,
                                        NotificationContentCategory.CALLS,
                                        NotificationContentCategory.DELIVERY,
                                        NotificationContentCategory.SOCIAL,
                                        NotificationContentCategory.OTHER,
                                        NotificationContentCategory.VERIFICATION_CODES,
                                        NotificationContentCategory.BANKING,
                                    )
                                    orderedCategories.forEachIndexed { index, category ->
                                        if (index > 0) GlassDivider()
                                        val sensitive = category == NotificationContentCategory.VERIFICATION_CODES ||
                                            category == NotificationContentCategory.BANKING
                                        GatewayToggleRow(
                                            title = categoryLabel(category),
                                            subtitle = if (sensitive) {
                                                stringResource(R.string.gerin_gateway_category_sensitive_hint)
                                            } else {
                                                null
                                            },
                                            checked = category in rules.enabledCategories,
                                            onCheckedChange = { checked ->
                                                viewModel.toggleCategory(category, checked)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 5. Phone Action Permissions (all individually gated & default OFF)
                    item(key = "section-actions") {
                        GatewaySectionHeader(
                            icon = HertzIcons.Lock,
                            title = stringResource(R.string.gerin_gateway_section_actions),
                        )
                    }
                    item(key = "gateway-actions-card") {
                        HertzListRow {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(
                                            horizontal = HertzDimensions.CardPadding,
                                            vertical = HertzDimensions.GridMedium,
                                        ),
                                ) {
                                    Text(
                                        text = stringResource(R.string.gerin_gateway_actions_subtitle),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(vertical = HertzDimensions.GridMedium),
                                    )
                                    GlassDivider()
                                    GatewayToggleRow(
                                        title = stringResource(R.string.gerin_gateway_action_reply_sms),
                                        subtitle = null,
                                        checked = rules.actions.allowReplyOrSms,
                                        onCheckedChange = { v ->
                                            viewModel.updateActions { it.copy(allowReplyOrSms = v) }
                                        },
                                    )
                                    GlassDivider()
                                    GatewayToggleRow(
                                        title = stringResource(R.string.gerin_gateway_action_dismiss),
                                        subtitle = null,
                                        checked = rules.actions.allowDismissNotification,
                                        onCheckedChange = { v ->
                                            viewModel.updateActions { it.copy(allowDismissNotification = v) }
                                        },
                                    )
                                    GlassDivider()
                                    GatewayToggleRow(
                                        title = stringResource(R.string.gerin_gateway_action_calls),
                                        subtitle = null,
                                        checked = rules.actions.allowCalls,
                                        onCheckedChange = { v ->
                                            viewModel.updateActions { it.copy(allowCalls = v) }
                                        },
                                    )
                                    GlassDivider()
                                    GatewayToggleRow(
                                        title = stringResource(R.string.gerin_gateway_action_contacts),
                                        subtitle = null,
                                        checked = rules.actions.allowContacts,
                                        onCheckedChange = { v ->
                                            viewModel.updateActions { it.copy(allowContacts = v) }
                                        },
                                    )
                                    GlassDivider()
                                    GatewayToggleRow(
                                        title = stringResource(R.string.gerin_gateway_action_clipboard),
                                        subtitle = null,
                                        checked = rules.actions.allowClipboard,
                                        onCheckedChange = { v ->
                                            viewModel.updateActions { it.copy(allowClipboard = v) }
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // 6. Currently shared transparency log
                    item(key = "section-shared") {
                        GatewaySectionHeader(
                            icon = HertzIcons.Info,
                            title = stringResource(R.string.gerin_gateway_section_shared),
                        )
                    }
                    item(key = "gateway-shared-card") {
                        val combined = remember(pending, shared) {
                            (pending + shared).sortedByDescending { it.timestamp }.take(25)
                        }
                        HertzListRow {
                            AppCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(HertzDimensions.CardPadding),
                                    verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                                ) {
                                    if (combined.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.gerin_gateway_shared_empty),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    } else {
                                        combined.forEachIndexed { index, item ->
                                            if (index > 0) GlassDivider()
                                            GatewaySharedRow(
                                                item = item,
                                                formattedTime = dateFormat.format(Date(item.timestamp)),
                                            )
                                        }
                                        GlassDivider()
                                        GlassTextButton(
                                            text = stringResource(R.string.gerin_gateway_clear_history),
                                            onClick = viewModel::clearAllHistory,
                                            destructive = true,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        GlassBar(
            title = stringResource(R.string.gerin_gateway_title),
            onBack = onBack,
            hazeState = hazeState,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }

    if (appPickerOpen) {
        HertzModalBottomSheet(
            onDismissRequest = { appPickerOpen = false },
            fullScreen = true,
        ) {
            GatewayAppPickerSheet(
                mode = rules.appFilterMode,
                selectedPackages = when (rules.appFilterMode) {
                    NotificationAppFilterMode.ALLOW_ALL_EXCEPT_DENIED -> rules.deniedPackages
                    NotificationAppFilterMode.ALLOW_ONLY_SELECTED -> rules.allowedPackages
                },
                apps = installedApps,
                loading = appsLoading,
                onToggleApp = viewModel::toggleAppRule,
                onClose = { appPickerOpen = false },
            )
        }
    }

    val edge = timePickerTarget
    if (edge != null) {
        GatewayTimePickerDialog(
            title = stringResource(
                if (edge == TimeWindowEdge.START) {
                    R.string.gerin_gateway_window_start_title
                } else {
                    R.string.gerin_gateway_window_end_title
                },
            ),
            initialMinutes = if (edge == TimeWindowEdge.START) {
                rules.windowStartMinutes
            } else {
                rules.windowEndMinutes
            },
            onDismiss = { timePickerTarget = null },
            onConfirm = { chosenMinutes ->
                if (edge == TimeWindowEdge.START) {
                    viewModel.setTimeWindow(enabled = true, startMinutes = chosenMinutes)
                } else {
                    viewModel.setTimeWindow(enabled = true, endMinutes = chosenMinutes)
                }
                timePickerTarget = null
            },
        )
    }
}

private enum class TimeWindowEdge { START, END }

@Composable
private fun GatewaySectionHeader(icon: ImageVector, title: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                top = HertzDimensions.GridLarge,
                bottom = HertzDimensions.Grid,
                start = HertzDimensions.Grid,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = HertzGlass.accentText(),
            modifier = Modifier.size(HertzDimensions.IconSizeSmall),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = HertzGlass.contentOnGlass(),
        )
    }
}

@Composable
private fun GatewayStatusBadge(
    enabled: Boolean,
    paused: Boolean,
    listenerGranted: Boolean,
) {
    val (labelRes, tint, bg) = when {
        !enabled -> Triple(
            R.string.gerin_gateway_status_off,
            MaterialTheme.colorScheme.onSurfaceVariant,
            HertzGlass.fillRaised(),
        )
        !listenerGranted -> Triple(
            R.string.gerin_gateway_status_needs_access,
            HertzGlass.accentText(),
            HertzGlass.fillAccentTint(),
        )
        paused -> Triple(
            R.string.gerin_gateway_status_paused,
            Color(GerinPalette.Warning),
            Color(GerinPalette.Warning).copy(alpha = 0.16f),
        )
        else -> Triple(
            R.string.gerin_gateway_status_active,
            Color(GerinPalette.Success),
            Color(GerinPalette.Success).copy(alpha = 0.16f),
        )
    }
    Box(
        modifier = Modifier
            .clip(HertzShapes.Pill)
            .background(bg)
            .padding(horizontal = HertzDimensions.GridMedium, vertical = 2.dp),
    ) {
        Text(
            text = stringResource(labelRes),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = tint,
            maxLines = 1,
        )
    }
}

@Composable
private fun GatewayMetricCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(HertzShapes.CardInner)
            .background(HertzGlass.fillRaised())
            .padding(
                horizontal = HertzDimensions.GridMedium,
                vertical = HertzDimensions.GridMedium,
            ),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = HertzGlass.contentOnGlass(),
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun GatewayChoicePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bg = if (selected) HertzGlass.fillAccentTint() else HertzGlass.fillRaised()
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.10f)
    val textColor = if (selected) HertzGlass.contentOnGlass() else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = modifier
            .clip(HertzShapes.CardInner)
            .background(bg)
            .border(1.dp, borderColor, HertzShapes.CardInner)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(
                horizontal = HertzDimensions.GridLarge,
                vertical = HertzDimensions.GridMedium,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun GatewayToggleRow(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = HertzDimensions.TouchTarget)
            .padding(vertical = HertzDimensions.GridMedium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = HertzGlass.contentOnGlass(),
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        GlassSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            contentDescription = title,
        )
    }
}

@Composable
private fun GatewaySharedRow(
    item: QueuedGatewayNotification,
    formattedTime: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = HertzDimensions.Grid),
        verticalArrangement = Arrangement.spacedBy(HertzDimensions.Grid),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            Text(
                text = item.app,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = HertzGlass.contentOnGlass(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .clip(HertzShapes.Pill)
                    .background(
                        if (item.syncedAtEpochMs != null) {
                            Color(GerinPalette.Success).copy(alpha = 0.16f)
                        } else {
                            HertzGlass.fillRaised()
                        },
                    )
                    .padding(horizontal = HertzDimensions.GridMedium, vertical = 2.dp),
            ) {
                Text(
                    text = stringResource(
                        if (item.syncedAtEpochMs != null) {
                            R.string.gerin_gateway_item_synced
                        } else {
                            R.string.gerin_gateway_item_queued
                        },
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.syncedAtEpochMs != null) {
                        Color(GerinPalette.Success)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            Text(
                text = formattedTime,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (item.detailLevel == NotificationDetailLevel.METADATA_ONLY ||
            (item.title.isBlank() && item.text.isBlank())
        ) {
            Text(
                text = stringResource(R.string.gerin_gateway_item_metadata_only),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            if (item.title.isNotBlank()) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = HertzGlass.contentOnGlass(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (item.text.isNotBlank()) {
                Text(
                    text = item.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun GatewayAppPickerSheet(
    mode: NotificationAppFilterMode,
    selectedPackages: Set<String>,
    apps: List<InstalledAppOption>,
    loading: Boolean,
    onToggleApp: (String) -> Unit,
    onClose: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(apps, query) {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) apps
        else apps.filter {
            it.label.lowercase().contains(needle) || it.packageName.lowercase().contains(needle)
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = HertzDimensions.ScreenPadding)
            .padding(bottom = HertzDimensions.CardPadding),
        verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(
                    if (mode == NotificationAppFilterMode.ALLOW_ALL_EXCEPT_DENIED) {
                        R.string.gerin_gateway_apps_sheet_deny_title
                    } else {
                        R.string.gerin_gateway_apps_sheet_allow_title
                    },
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = HertzGlass.contentOnGlass(),
                modifier = Modifier.weight(1f),
            )
            GlassTextButton(
                text = stringResource(R.string.common_close),
                onClick = onClose,
            )
        }
        HertzTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(R.string.gerin_gateway_apps_search_placeholder)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        if (loading) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(HertzDimensions.SectionSpace),
                contentAlignment = Alignment.Center,
            ) {
                AtomSpinner(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(HertzDimensions.Grid),
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    val checked = app.packageName in selectedPackages
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(HertzShapes.CardInner)
                            .background(if (checked) HertzGlass.fillAccentTint() else HertzGlass.fill())
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { onToggleApp(app.packageName) },
                            )
                            .padding(
                                horizontal = HertzDimensions.GridLarge,
                                vertical = HertzDimensions.GridMedium,
                            ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = HertzGlass.contentOnGlass(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        GlassSwitch(
                            checked = checked,
                            onCheckedChange = { onToggleApp(app.packageName) },
                            contentDescription = app.label,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GatewayTimePickerDialog(
    title: String,
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var hour by remember(initialMinutes) { mutableIntStateOf((initialMinutes / 60).coerceIn(0, 23)) }
    var minute by remember(initialMinutes) { mutableIntStateOf((initialMinutes % 60).coerceIn(0, 59)) }

    HertzAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
            ) {
                Text(
                    text = NotificationGatewayRulesEngine.formatMinutes(hour * 60 + minute),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = HertzGlass.contentOnGlass(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                ) {
                    GatewayChoicePill(
                        label = "-1 h",
                        selected = false,
                        onClick = { hour = (hour + 23) % 24 },
                        modifier = Modifier.weight(1f),
                    )
                    GatewayChoicePill(
                        label = "+1 h",
                        selected = false,
                        onClick = { hour = (hour + 1) % 24 },
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                ) {
                    GatewayChoicePill(
                        label = "-15 m",
                        selected = false,
                        onClick = {
                            val total = (hour * 60 + minute - 15 + 1440) % 1440
                            hour = total / 60
                            minute = total % 60
                        },
                        modifier = Modifier.weight(1f),
                    )
                    GatewayChoicePill(
                        label = "+15 m",
                        selected = false,
                        onClick = {
                            val total = (hour * 60 + minute + 15) % 1440
                            hour = total / 60
                            minute = total % 60
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
        dismissButton = {
            GlassTextButton(stringResource(R.string.common_cancel), onClick = onDismiss)
        },
        confirmButton = {
            GlassPillButton(
                text = stringResource(R.string.common_save),
                onClick = { onConfirm(hour * 60 + minute) },
            )
        },
    )
}

@Composable
private fun categoryLabel(category: NotificationContentCategory): String = stringResource(
    when (category) {
        NotificationContentCategory.MESSAGES -> R.string.gerin_gateway_cat_messages
        NotificationContentCategory.CALLS -> R.string.gerin_gateway_cat_calls
        NotificationContentCategory.DELIVERY -> R.string.gerin_gateway_cat_delivery
        NotificationContentCategory.VERIFICATION_CODES -> R.string.gerin_gateway_cat_otp
        NotificationContentCategory.BANKING -> R.string.gerin_gateway_cat_banking
        NotificationContentCategory.SOCIAL -> R.string.gerin_gateway_cat_social
        NotificationContentCategory.OTHER -> R.string.gerin_gateway_cat_other
    },
)

@Composable
private fun retentionLabel(hours: Int): String = when (hours) {
    1 -> stringResource(R.string.gerin_gateway_retention_1h)
    6 -> stringResource(R.string.gerin_gateway_retention_6h)
    24 -> stringResource(R.string.gerin_gateway_retention_24h)
    72 -> stringResource(R.string.gerin_gateway_retention_3d)
    168 -> stringResource(R.string.gerin_gateway_retention_7d)
    else -> "${hours}h"
}
