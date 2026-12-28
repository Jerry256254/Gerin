package cz.kuclab.hertzchat.ui.assistant.agent

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import cz.kuclab.hertzchat.R
import cz.kuclab.hertzchat.data.agent.GerinAgentState
import cz.kuclab.hertzchat.data.agent.GerinAgentStatus
import cz.kuclab.hertzchat.network.agent.account.AccountUsage
import cz.kuclab.hertzchat.ui.common.AppCard
import cz.kuclab.hertzchat.ui.common.GerinContactAvatar
import cz.kuclab.hertzchat.ui.common.GerinMascotState
import cz.kuclab.hertzchat.ui.common.GlassDivider
import cz.kuclab.hertzchat.ui.common.GlassPillButton
import cz.kuclab.hertzchat.ui.common.GlassSurface
import cz.kuclab.hertzchat.ui.common.HertzGlass
import cz.kuclab.hertzchat.ui.common.HertzLinearProgressIndicator
import cz.kuclab.hertzchat.ui.theme.HertzDimensions
import cz.kuclab.hertzchat.ui.theme.HertzIcons
import cz.kuclab.hertzchat.ui.theme.HertzShapes
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
internal fun GerinProfileContent(
    state: GerinAgentState,
    mascotState: GerinMascotState,
    viewModel: GerinFeaturesViewModel,
    onOpenFeature: (GerinFeature) -> Unit,
    onLogout: () -> Unit,
) {
    val usageState by viewModel.accountUsage.collectAsState()
    LaunchedEffect(state.hasLink, state.status) {
        if (state.hasLink && state.status == GerinAgentStatus.CONNECTED) {
            viewModel.ensureUsageLoaded()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = HertzDimensions.ScreenPadding)
            .padding(top = HertzDimensions.BarContentTop)
            .padding(bottom = HertzDimensions.SectionSpaceLarge),
        horizontalAlignment = Alignment.Start,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = HertzDimensions.GridMedium),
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
                    stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!state.accountLabel.isNullOrBlank()) {
                    Text(
                        state.accountLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = HertzDimensions.Grid),
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = HertzDimensions.SectionSpace),
            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            GerinProfileTile(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.gerin_agent_soul),
                icon = HertzIcons.Soul,
                onClick = { onOpenFeature(GerinFeature.SOUL) },
            )
            GerinProfileTile(
                modifier = Modifier.weight(1f),
                title = stringResource(R.string.gerin_agent_memory),
                icon = HertzIcons.Memory,
                onClick = { onOpenFeature(GerinFeature.MEMORY) },
            )
        }

        GerinUsageBar(
            usage = usageState.data,
            busy = usageState.busy,
            hasError = usageState.errorCode != null,
            onClick = { onOpenFeature(GerinFeature.USAGE) },
            modifier = Modifier.fillMaxWidth().padding(top = HertzDimensions.GridLarge),
        )

        ProfileSectionCard(
            title = stringResource(R.string.gerin_profile_drawer_workspace),
            icon = HertzIcons.Spaces,
            entries = listOf(
                ProfileEntry(GerinFeature.SPACES, R.string.gerin_agent_spaces),
                ProfileEntry(GerinFeature.FILES, R.string.gerin_files_title),
                ProfileEntry(GerinFeature.SCHEDULES, R.string.gerin_account_schedules_title),
            ),
            onOpenFeature = onOpenFeature,
        )

        ProfileSectionCard(
            title = stringResource(R.string.gerin_profile_drawer_account),
            icon = HertzIcons.Account,
            entries = listOf(
                ProfileEntry(GerinFeature.DEVICES, R.string.gerin_devices_title),
                ProfileEntry(GerinFeature.TIMEZONE, R.string.gerin_account_timezone_title),
            ),
            onOpenFeature = onOpenFeature,
        )

        GlassPillButton(
            text = stringResource(R.string.gerin_agent_logout),
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth().padding(top = HertzDimensions.SectionSpaceLarge),
            filled = false,
            destructive = true,
        )
    }
}

private data class ProfileEntry(val feature: GerinFeature, val titleResource: Int)

@Composable
private fun ProfileSectionCard(
    title: String,
    icon: ImageVector,
    entries: List<ProfileEntry>,
    onOpenFeature: (GerinFeature) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(top = HertzDimensions.SectionSpace)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = HertzDimensions.GridMedium),
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(HertzDimensions.IconSizeSmall),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = HertzDimensions.GridMedium),
            )
        }
        AppCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                entries.forEachIndexed { index, entry ->
                    if (index > 0) {
                        GlassDivider(modifier = Modifier.padding(horizontal = HertzDimensions.CardPadding))
                    }
                    GerinProfileActionRow(
                        title = stringResource(entry.titleResource),
                        onClick = { onOpenFeature(entry.feature) },
                    )
                }
            }
        }
    }
}

@Composable
private fun GerinUsageBar(
    usage: AccountUsage?,
    busy: Boolean,
    hasError: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resetAt = usage?.allowance?.resetAtEpochMs
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(resetAt) {
        if (resetAt == null) return@LaunchedEffect
        now = System.currentTimeMillis()
        while (now < resetAt) {
            delay(minOf(30_000L, resetAt - now))
            now = System.currentTimeMillis()
        }
    }
    val remaining = usage?.allowance?.remainingPercent
    val fraction = ((remaining ?: 0.0) / 100.0).toFloat().coerceIn(0f, 1f)
    val countdown = usageResetCountdown(resetAt, now)
    val countdownText = when {
        resetAt == null && busy -> stringResource(R.string.gerin_feature_loading)
        resetAt == null && hasError -> stringResource(R.string.gerin_feature_error)
        resetAt == null -> stringResource(R.string.gerin_profile_usage_no_reset)
        countdown == null -> stringResource(R.string.gerin_profile_usage_reset_due)
        countdown.days > 0L -> stringResource(
            R.string.gerin_profile_usage_countdown_days,
            countdown.days,
            countdown.hours,
            countdown.minutes,
        )
        countdown.hours > 0L -> stringResource(
            R.string.gerin_profile_usage_countdown_hours,
            countdown.hours,
            countdown.minutes,
        )
        else -> stringResource(R.string.gerin_profile_usage_countdown_minutes, countdown.minutes)
    }

    AppCard(modifier = modifier, onClick = onClick) {
        Column(modifier = Modifier.padding(HertzDimensions.CardPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.gerin_account_usage_title),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = remaining?.let {
                        val formatted = NumberFormat.getPercentInstance(Locale.getDefault()).format(it / 100.0)
                        stringResource(R.string.gerin_profile_usage_remaining, formatted)
                    } ?: "—",
                    style = MaterialTheme.typography.labelLarge,
                    color = HertzGlass.contentOnGlass(),
                )
            }
            HertzLinearProgressIndicator(
                progress = fraction,
                modifier = Modifier.fillMaxWidth().padding(top = HertzDimensions.GridLarge),
            )
            Text(
                text = if (resetAt == null || countdown == null) countdownText else {
                    stringResource(R.string.gerin_profile_usage_reset, countdownText)
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (resetAt == null && hasError) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.fillMaxWidth().padding(top = HertzDimensions.GridMedium),
            )
        }
    }
}

@Composable
private fun GerinProfileTile(
    modifier: Modifier = Modifier,
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    GlassSurface(
        modifier = modifier.heightIn(min = HertzDimensions.ControlHeight),
        shape = HertzShapes.Card,
        fill = HertzGlass.fill(),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = HertzDimensions.CardPadding, vertical = HertzDimensions.GridLarge),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(end = HertzDimensions.GridMedium)
                    .size(HertzDimensions.IconSize),
            )
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                HertzIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(start = HertzDimensions.Grid)
                    .size(HertzDimensions.ProfileTileIconSize),
            )
        }
    }
}

@Composable
private fun GerinProfileActionRow(
    title: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = HertzDimensions.TouchTarget)
            .clickable(onClick = onClick)
            .padding(horizontal = HertzDimensions.CardPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            HertzIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .padding(start = HertzDimensions.GridMedium)
                .size(HertzDimensions.IconSize),
        )
    }
}
