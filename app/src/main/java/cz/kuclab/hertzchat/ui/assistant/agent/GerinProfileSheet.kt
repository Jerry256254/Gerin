package cz.kuclab.hertzchat.ui.assistant.agent

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import cz.kuclab.hertzchat.R
import cz.kuclab.hertzchat.network.agent.account.AccountUsage
import cz.kuclab.hertzchat.ui.common.AppCard
import cz.kuclab.hertzchat.ui.common.HertzGlass
import cz.kuclab.hertzchat.ui.common.HertzLinearProgressIndicator
import cz.kuclab.hertzchat.ui.theme.HertzDimensions
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.delay

/** Compact allowance/usage summary card shown inside unified Profile & Settings. */
@Composable
fun GerinUsageBar(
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
