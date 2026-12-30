package cz.kuclab.hertzchat.ui.assistant.agent

import android.content.Intent
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import java.text.Normalizer
import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.format.TextStyle
import cz.kuclab.hertzchat.R
import cz.kuclab.hertzchat.network.agent.account.AccountBrainList
import cz.kuclab.hertzchat.network.agent.account.AccountBrainNode
import cz.kuclab.hertzchat.network.agent.account.AccountConnectorProvider
import cz.kuclab.hertzchat.network.agent.account.AccountDreamFile
import cz.kuclab.hertzchat.network.agent.account.AccountMailAccount
import cz.kuclab.hertzchat.network.agent.account.AccountSchedule
import cz.kuclab.hertzchat.network.agent.account.AccountScheduleTask
import cz.kuclab.hertzchat.network.agent.account.AccountSkill
import cz.kuclab.hertzchat.network.agent.account.GerinAccountContract
import cz.kuclab.hertzchat.network.agent.account.isValidCalendarIcsUrl
import cz.kuclab.hertzchat.network.agent.account.isValidEmailAddress
import cz.kuclab.hertzchat.network.agent.account.isValidEmailPassword
import cz.kuclab.hertzchat.network.agent.account.isValidGmailAddress
import cz.kuclab.hertzchat.network.agent.account.isValidGmailAppPassword
import cz.kuclab.hertzchat.network.agent.account.isValidIanaTimeZone
import cz.kuclab.hertzchat.network.agent.account.isValidMailLabel
import cz.kuclab.hertzchat.network.agent.account.normalizeGmailAppPassword
import cz.kuclab.hertzchat.network.agent.account.validConnectorDocsUrl
import cz.kuclab.hertzchat.ui.common.AppCard
import cz.kuclab.hertzchat.ui.common.AtomSpinner
import cz.kuclab.hertzchat.ui.common.GlassBar
import cz.kuclab.hertzchat.ui.common.GlassDivider
import cz.kuclab.hertzchat.ui.common.GlassPillButton
import cz.kuclab.hertzchat.ui.common.GlassSurface
import cz.kuclab.hertzchat.ui.common.GlassTextButton
import cz.kuclab.hertzchat.ui.common.HertzAlertDialog
import cz.kuclab.hertzchat.ui.common.HertzGlass
import cz.kuclab.hertzchat.ui.common.HertzListRow
import cz.kuclab.hertzchat.ui.common.HertzLinearProgressIndicator
import cz.kuclab.hertzchat.ui.common.HertzTextField
import cz.kuclab.hertzchat.ui.common.MarkdownText
import cz.kuclab.hertzchat.ui.theme.HertzDimensions
import cz.kuclab.hertzchat.ui.theme.HertzIcons
import cz.kuclab.hertzchat.ui.theme.HertzMotion
import cz.kuclab.hertzchat.ui.theme.HertzShapes
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Native account-management screens for the live Durry account contract.
 * Usage, brain, skills and dreams are presentation-only; Behavior has its
 * own editor. Connector/calendar/gmail secret changes require the paired vault
 * scope; only a missing scope shows re-pair UI. All screens reuse shared glass components.
 */

@Composable
private fun AccountStatusLine(label: String?, value: String?) {
    if (value.isNullOrBlank()) return
    Text(
        text = if (label == null) value else "$label: $value",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = HertzDimensions.Grid),
    )
}

@Composable
private fun AccountErrorLine(error: String?) {
    if (error.isNullOrBlank()) return
    Text(
        text = stringResource(R.string.gerin_account_last_error, error),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.error,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(top = HertzDimensions.Grid),
    )
}

/** Only a missing vault scope needs action: re-pair the device with consent. */
@Composable
private fun AccountVaultGate(viewModel: GerinFeaturesViewModel) {
    val scopeRequired by viewModel.vaultScopeRequired.collectAsState()
    val busy by viewModel.vaultBusy.collectAsState()
    var consentOpen by remember { mutableStateOf(false) }
    if (!scopeRequired) return
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(HertzDimensions.CardPadding)) {
            Text(
                text = stringResource(R.string.gerin_vault_pairing_required),
                style = MaterialTheme.typography.bodySmall,
                color = HertzGlass.accentText(),
            )
            Text(
                text = stringResource(R.string.gerin_vault_scope_missing_body),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = HertzDimensions.Grid),
            )
            GlassPillButton(
                text = stringResource(R.string.gerin_vault_consent_title),
                onClick = { consentOpen = true },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().padding(top = HertzDimensions.GridLarge),
            )
        }
    }
    if (consentOpen) {
        HertzAlertDialog(
            onDismissRequest = { consentOpen = false },
            title = { Text(stringResource(R.string.gerin_vault_consent_title)) },
            text = { Text(stringResource(R.string.gerin_vault_consent_body)) },
            dismissButton = {
                GlassTextButton(stringResource(R.string.common_cancel), onClick = { consentOpen = false })
            },
            confirmButton = {
                GlassPillButton(
                    text = stringResource(R.string.gerin_vault_consent_confirm),
                    onClick = {
                        consentOpen = false
                        viewModel.pairVault()
                    },
                )
            },
        )
    }
}

// ---------- usage ----------

@Composable
internal fun AccountUsageFeature(
    viewModel: GerinFeaturesViewModel,
    noticeCode: String?,
    onBack: () -> Unit,
) {
    val state by viewModel.accountUsage.collectAsState()
    val usage = state.data
    FeaturePage(
        title = stringResource(R.string.gerin_account_usage_title),
        subtitle = "",
        onBack = onBack,
        busy = state.busy && usage == null,
        errorCode = state.errorCode,
        noticeCode = noticeCode,
    ) {
        if (usage == null && !state.busy) {
            item(key = "empty") { FeatureEmpty(stringResource(R.string.gerin_feature_empty)) }
        }
        if (usage != null) {
            item(key = "subscription") {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(HertzDimensions.CardPadding)) {
                        Text(
                            text = stringResource(R.string.gerin_account_subscription),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = stringResource(
                                if (usage.subscription.active) {
                                    R.string.gerin_account_subscription_active
                                } else {
                                    R.string.gerin_account_subscription_inactive
                                },
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (usage.subscription.active) {
                                HertzGlass.accentText()
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(top = HertzDimensions.Grid),
                        )
                        val distinctState = usage.subscription.state?.takeIf {
                            !it.equals("active", ignoreCase = true) && !it.equals("inactive", ignoreCase = true)
                        }
                        AccountStatusLine(
                            stringResource(R.string.gerin_account_subscription_state_label),
                            distinctState,
                        )
                        if (usage.subscription.lifetime) {
                            AccountStatusLine(
                                stringResource(R.string.gerin_account_lifetime_label),
                                stringResource(R.string.gerin_account_lifetime),
                            )
                        } else {
                            usage.subscription.expiresAtEpochMs?.let {
                                AccountStatusLine(
                                    stringResource(R.string.gerin_account_subscription_expires_label),
                                    formatTimestamp(it),
                                )
                            }
                        }
                    }
                }
            }
            item(key = "allowance") {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(HertzDimensions.CardPadding)) {
                        Text(
                            text = stringResource(R.string.gerin_account_allowance),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        val remaining = usage.allowance.remainingPercent
                        if (remaining != null) {
                            val fraction = (remaining / 100.0).toFloat().coerceIn(0f, 1f)
                            Text(
                                text = NumberFormat.getPercentInstance(Locale.getDefault()).format(fraction),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(top = HertzDimensions.Grid),
                            )
                            HertzLinearProgressIndicator(
                                progress = fraction,
                                trackColor = HertzGlass.stroke(),
                                modifier = Modifier.fillMaxWidth().padding(top = HertzDimensions.GridMedium),
                            )
                        }
                        usage.allowance.resetAtEpochMs?.let {
                            AccountStatusLine(
                                stringResource(R.string.gerin_account_allowance_reset_label),
                                formatTimestamp(it),
                            )
                        }
                        AccountStatusLine(
                            stringResource(R.string.gerin_account_allowance_active_label),
                            stringResource(
                                if (usage.allowance.active) {
                                    R.string.gerin_account_subscription_active
                                } else {
                                    R.string.gerin_account_subscription_inactive
                                },
                            ),
                        )
                    }
                }
            }
            item(key = "totals") {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(
                            R.string.gerin_account_usage_totals,
                            usage.usage.messages,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(HertzDimensions.CardPadding),
                    )
                }
            }
        }
    }
}

// ---------- connectors ----------

@Composable
internal fun AccountConnectorsFeature(
    viewModel: GerinFeaturesViewModel,
    noticeCode: String?,
    onBack: () -> Unit,
) {
    val state by viewModel.accountConnectors.collectAsState()
    val providers = state.data.orEmpty()
    var connectTarget by remember { mutableStateOf<AccountConnectorProvider?>(null) }
    var disconnectTarget by remember { mutableStateOf<AccountConnectorProvider?>(null) }
    FeaturePage(
        title = stringResource(R.string.gerin_account_other_connectors_title),
        subtitle = "",
        onBack = onBack,
        busy = state.busy && state.data == null,
        errorCode = state.errorCode,
        noticeCode = noticeCode,
    ) {
        item(key = "vault-gate") { AccountVaultGate(viewModel) }
        if (providers.isEmpty() && !state.busy) {
            item(key = "empty") { FeatureEmpty(stringResource(R.string.gerin_account_connectors_empty)) }
        }
        if (providers.isNotEmpty()) {
            item(key = "connectors-list") {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = HertzDimensions.CardPadding, vertical = HertzDimensions.GridMedium),
                    ) {
                        providers.forEachIndexed { index, provider ->
                            if (index > 0) GlassDivider()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = HertzDimensions.GridLarge),
                                verticalArrangement = Arrangement.spacedBy(HertzDimensions.Grid),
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
                                                text = provider.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(HertzShapes.Pill)
                                                    .background(
                                                        if (provider.connected) HertzGlass.fillAccentTint()
                                                        else HertzGlass.fillRaised(),
                                                    )
                                                    .padding(horizontal = HertzDimensions.GridMedium, vertical = 2.dp),
                                            ) {
                                                Text(
                                                    text = stringResource(
                                                        if (provider.connected) {
                                                            R.string.gerin_account_status_connected
                                                        } else {
                                                            R.string.gerin_account_status_not_connected
                                                        },
                                                    ),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (provider.connected) {
                                                        HertzGlass.accentText()
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                        val detail = provider.account?.takeIf { it.isNotBlank() }
                                            ?: provider.description?.takeIf { it.isNotBlank() }
                                            ?: provider.hint?.takeIf { it.isNotBlank() }
                                        if (detail != null) {
                                            Text(
                                                text = detail,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(top = HertzDimensions.Grid),
                                            )
                                        }
                                    }
                                    val canAct = !state.busy && (provider.connected || provider.fields.isNotEmpty())
                                    Box(
                                        modifier = Modifier
                                            .clip(HertzShapes.Pill)
                                            .background(
                                                if (provider.connected) HertzGlass.fillRaised()
                                                else MaterialTheme.colorScheme.primary.copy(alpha = if (canAct) 1f else 0.35f),
                                            )
                                            .clickable(enabled = canAct) {
                                                if (provider.connected) disconnectTarget = provider
                                                else connectTarget = provider
                                            }
                                            .padding(horizontal = HertzDimensions.GridLarge, vertical = HertzDimensions.GridMedium),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = stringResource(
                                                if (provider.connected) R.string.gerin_account_connector_disconnect
                                                else R.string.gerin_account_connector_connect,
                                            ),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = if (provider.connected) {
                                                MaterialTheme.colorScheme.error
                                            } else {
                                                MaterialTheme.colorScheme.onPrimary
                                            },
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item(key = "connectors-built-in-mcp") {
            val context = LocalContext.current
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(HertzDimensions.CardPadding),
                    verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                ) {
                    Text(
                        text = stringResource(R.string.gerin_account_mcp_builtin_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = HertzGlass.contentOnGlass(),
                    )
                    Text(
                        text = stringResource(R.string.gerin_account_mcp_builtin_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    GlassPillButton(
                        text = stringResource(R.string.gerin_account_open_web_settings),
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse("https://heygerin.com/app")),
                                )
                            }
                        },
                        filled = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
    val connect = connectTarget
    if (connect != null) {
        ConnectorConnectDialog(
            provider = connect,
            busy = state.busy,
            onDismiss = { connectTarget = null },
            onConnect = { credentials ->
                viewModel.connectConnector(connect.id, credentials) { success ->
                    if (success) connectTarget = null
                }
            },
        )
    }
    val disconnect = disconnectTarget
    if (disconnect != null) {
        HertzAlertDialog(
            onDismissRequest = { disconnectTarget = null },
            title = { Text(stringResource(R.string.gerin_account_connector_disconnect_title)) },
            text = { Text(stringResource(R.string.gerin_account_connector_disconnect_body)) },
            dismissButton = {
                GlassTextButton(stringResource(R.string.common_cancel), onClick = { disconnectTarget = null })
            },
            confirmButton = {
                GlassPillButton(
                    text = stringResource(R.string.gerin_account_connector_disconnect),
                    onClick = {
                        viewModel.disconnectConnector(disconnect.id) { disconnectTarget = null }
                    },
                    enabled = !state.busy,
                    destructive = true,
                )
            },
        )
    }
}

@Composable
private fun ConnectorConnectDialog(
    provider: AccountConnectorProvider,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConnect: (Map<String, String>) -> Unit,
) {
    val context = LocalContext.current
    val docsUrl = remember(provider.docs) { validConnectorDocsUrl(provider.docs) }
    var values by remember(provider.id) {
        mutableStateOf(provider.fields.associate { it.key to "" })
    }
    val allFilled = provider.fields.isNotEmpty() && provider.fields.all { field ->
        val value = values[field.key].orEmpty()
        value.isNotEmpty() &&
            value.length <= GerinAccountContract.MAX_CONNECTOR_CREDENTIAL_VALUE_CHARS
    }
    HertzAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(provider.name) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = HertzDimensions.DialogContentMaxHeight)
                    .verticalScroll(rememberScrollState()),
            ) {
                val hint = provider.hint?.trim()?.takeIf { it.isNotEmpty() }
                if (hint != null) {
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = HertzDimensions.GridMedium),
                    )
                }
                provider.fields.forEachIndexed { index, field ->
                    HertzTextField(
                        value = values[field.key].orEmpty(),
                        onValueChange = { new ->
                            values = values.toMutableMap().apply { this[field.key] = new }
                        },
                        label = { Text(field.label) },
                        singleLine = true,
                        enabled = !busy,
                        visualTransformation = if (field.secret) {
                            PasswordVisualTransformation()
                        } else {
                            VisualTransformation.None
                        },
                        modifier = if (index == 0) Modifier else {
                            Modifier.padding(top = HertzDimensions.GridMedium)
                        },
                    )
                }
                if (docsUrl != null) {
                    GlassPillButton(
                        text = stringResource(R.string.gerin_account_connector_open_api_page),
                        icon = HertzIcons.ExternalLink,
                        filled = false,
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(docsUrl)))
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = HertzDimensions.GridLarge),
                    )
                }
            }
        },
        dismissButton = {
            GlassTextButton(stringResource(R.string.common_cancel), onClick = onDismiss)
        },
        confirmButton = {
            GlassPillButton(
                text = stringResource(R.string.gerin_account_connector_connect),
                onClick = { onConnect(values.filterValues { it.isNotEmpty() }) },
                enabled = !busy && allFilled,
            )
        },
    )
}

// ---------- calendar ----------

@Composable
internal fun AccountCalendarFeature(
    viewModel: GerinFeaturesViewModel,
    noticeCode: String?,
    onBack: () -> Unit,
) {
    val state by viewModel.accountConnections.collectAsState()
    val calendar = state.data?.calendar
    var connectOpen by remember { mutableStateOf(false) }
    var disconnectOpen by remember { mutableStateOf(false) }
    FeaturePage(
        title = stringResource(R.string.gerin_account_calendar_title),
        subtitle = "",
        onBack = onBack,
        busy = state.busy && calendar == null,
        errorCode = state.errorCode,
        noticeCode = noticeCode,
    ) {
        item(key = "vault-gate") { AccountVaultGate(viewModel) }
        if (calendar == null && !state.busy) {
            item(key = "empty") { FeatureEmpty(stringResource(R.string.gerin_feature_empty)) }
        }
        if (calendar != null) {
            item(key = "status") {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(HertzDimensions.CardPadding)) {
                        Text(
                            text = stringResource(
                                if (calendar.connected) {
                                    R.string.gerin_account_status_connected
                                } else {
                                    R.string.gerin_account_status_not_connected
                                },
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (calendar.connected) {
                                HertzGlass.accentText()
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        AccountStatusLine(
                            stringResource(R.string.gerin_account_timezone_value_label),
                            calendar.timeZone,
                        )
                        AccountStatusLine(
                            stringResource(R.string.gerin_account_calendar_host_label),
                            calendar.host,
                        )
                        calendar.lastSyncAtEpochMs?.let {
                            AccountStatusLine(
                                stringResource(R.string.gerin_account_calendar_last_sync_label),
                                formatTimestamp(it),
                            )
                        }
                        calendar.imported?.let {
                            AccountStatusLine(
                                stringResource(R.string.gerin_account_calendar_imported_label),
                                it.toString(),
                            )
                        }
                        AccountErrorLine(calendar.lastError)
                    }
                }
            }
            item(key = "actions") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (calendar.connected) {
                        GlassPillButton(
                            text = stringResource(R.string.gerin_account_calendar_sync),
                            onClick = { viewModel.syncCalendar() },
                            enabled = !state.busy,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        GlassTextButton(
                            text = stringResource(R.string.gerin_account_calendar_disconnect),
                            onClick = { disconnectOpen = true },
                            enabled = !state.busy,
                            destructive = true,
                            modifier = Modifier.fillMaxWidth().padding(top = HertzDimensions.GridMedium),
                        )
                    } else {
                        GlassPillButton(
                            text = stringResource(R.string.gerin_account_calendar_connect),
                            onClick = { connectOpen = true },
                            enabled = !state.busy,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
    if (connectOpen) {
        var icsUrl by remember { mutableStateOf("") }
        var timeZone by remember { mutableStateOf("Europe/Prague") }
        val urlValid = isValidCalendarIcsUrl(icsUrl.trim())
        val zoneValid = isValidIanaTimeZone(timeZone.trim())
        HertzAlertDialog(
            onDismissRequest = { connectOpen = false },
            title = { Text(stringResource(R.string.gerin_account_calendar_connect)) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = HertzDimensions.DialogContentMaxHeight)
                        .verticalScroll(rememberScrollState()),
                ) {
                    HertzTextField(
                        value = icsUrl,
                        onValueChange = { icsUrl = it },
                        label = { Text(stringResource(R.string.gerin_account_calendar_ics_url_label)) },
                        singleLine = true,
                        enabled = !state.busy,
                        isError = icsUrl.isNotBlank() && !urlValid,
                        supportingText = if (icsUrl.isNotBlank() && !urlValid) {
                            { Text(stringResource(R.string.gerin_account_calendar_ics_url_invalid)) }
                        } else {
                            null
                        },
                    )
                    HertzTextField(
                        value = timeZone,
                        onValueChange = { timeZone = it },
                        label = { Text(stringResource(R.string.gerin_account_calendar_timezone_label)) },
                        singleLine = true,
                        enabled = !state.busy,
                        isError = timeZone.isNotBlank() && !zoneValid,
                        supportingText = if (timeZone.isNotBlank() && !zoneValid) {
                            { Text(stringResource(R.string.gerin_account_timezone_invalid)) }
                        } else {
                            null
                        },
                        modifier = Modifier.padding(top = HertzDimensions.GridMedium),
                    )
                }
            },
            dismissButton = {
                GlassTextButton(stringResource(R.string.common_cancel), onClick = { connectOpen = false })
            },
            confirmButton = {
                GlassPillButton(
                    text = stringResource(R.string.gerin_account_calendar_connect),
                    onClick = {
                        viewModel.connectCalendar(icsUrl, timeZone) { success ->
                            if (success) connectOpen = false
                        }
                    },
                    enabled = !state.busy && urlValid && zoneValid,
                )
            },
        )
    }
    if (disconnectOpen) {
        HertzAlertDialog(
            onDismissRequest = { disconnectOpen = false },
            title = { Text(stringResource(R.string.gerin_account_calendar_disconnect_title)) },
            text = { Text(stringResource(R.string.gerin_account_calendar_disconnect_body)) },
            dismissButton = {
                GlassTextButton(stringResource(R.string.common_cancel), onClick = { disconnectOpen = false })
            },
            confirmButton = {
                GlassPillButton(
                    text = stringResource(R.string.gerin_account_calendar_disconnect),
                    onClick = { viewModel.disconnectCalendar { disconnectOpen = false } },
                    enabled = !state.busy,
                    destructive = true,
                )
            },
        )
    }
}

// ---------- mail (unified Gmail + Email.cz / Email Profi) ----------

private enum class MailProviderKind { GMAIL, EMAIL }

private data class MailAccountTarget(
    val kind: MailProviderKind,
    val address: String,
    val currentLabel: String?,
)

@Composable
internal fun AccountGmailFeature(
    viewModel: GerinFeaturesViewModel,
    noticeCode: String?,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val state by viewModel.accountConnections.collectAsState()
    val connections = state.data
    val gmail = connections?.gmail
    val email = connections?.email
    var connectGmailOpen by remember { mutableStateOf(false) }
    var connectEmailOpen by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<MailAccountTarget?>(null) }
    var disconnectTarget by remember { mutableStateOf<MailAccountTarget?>(null) }
    val openAppPasswords = {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(GerinAccountContract.GMAIL_APP_PASSWORDS_URL)),
            )
        }
        Unit
    }
    FeaturePage(
        title = stringResource(R.string.gerin_account_mail_title),
        subtitle = "",
        onBack = onBack,
        busy = state.busy && connections == null,
        errorCode = state.errorCode,
        noticeCode = noticeCode,
    ) {
        item(key = "vault-gate") { AccountVaultGate(viewModel) }
        if (connections == null && !state.busy) {
            item(key = "empty") { FeatureEmpty(stringResource(R.string.gerin_feature_empty)) }
        }
        if (gmail != null) {
            item(key = "gmail-section") {
                MailProviderCard(
                    title = stringResource(R.string.gerin_account_gmail_title),
                    subtitle = gmail.lastCheckAtEpochMs?.let {
                        "${stringResource(R.string.gerin_account_gmail_last_check_label)}: ${formatTimestamp(it)}"
                    },
                    connected = gmail.connected,
                    accounts = gmail.accounts,
                    maxAccounts = GerinAccountContract.MAX_GMAIL_ACCOUNTS,
                    lastError = gmail.lastError,
                    connectLabel = stringResource(R.string.gerin_account_gmail_connect),
                    limitText = stringResource(R.string.gerin_account_gmail_limit),
                    busy = state.busy,
                    onConnect = { connectGmailOpen = true },
                    onRename = { account ->
                        account.address?.let { addr ->
                            renameTarget = MailAccountTarget(MailProviderKind.GMAIL, addr, account.label)
                        }
                    },
                    onDisconnect = { account ->
                        account.address?.let { addr ->
                            disconnectTarget = MailAccountTarget(MailProviderKind.GMAIL, addr, account.label)
                        }
                    },
                )
            }
        }
        if (email != null) {
            item(key = "email-section") {
                MailProviderCard(
                    title = stringResource(R.string.gerin_account_email_cz_title),
                    subtitle = stringResource(R.string.gerin_account_email_cz_subtitle),
                    connected = email.connected,
                    accounts = email.accounts,
                    maxAccounts = GerinAccountContract.MAX_EMAIL_ACCOUNTS,
                    lastError = email.lastError,
                    connectLabel = stringResource(R.string.gerin_account_email_cz_connect),
                    limitText = stringResource(R.string.gerin_account_email_cz_limit),
                    busy = state.busy,
                    onConnect = { connectEmailOpen = true },
                    onRename = { account ->
                        account.address?.let { addr ->
                            renameTarget = MailAccountTarget(MailProviderKind.EMAIL, addr, account.label)
                        }
                    },
                    onDisconnect = { account ->
                        account.address?.let { addr ->
                            disconnectTarget = MailAccountTarget(MailProviderKind.EMAIL, addr, account.label)
                        }
                    },
                )
            }
        }
    }

    if (connectGmailOpen) {
        var address by remember { mutableStateOf("") }
        var appPassword by remember { mutableStateOf("") }
        var label by remember { mutableStateOf("") }
        val normalizedPassword = normalizeGmailAppPassword(appPassword)
        val addressValid = isValidGmailAddress(address.trim())
        val passwordValid = isValidGmailAppPassword(normalizedPassword)
        val labelValid = isValidMailLabel(label.trim().ifBlank { null })
        HertzAlertDialog(
            onDismissRequest = { connectGmailOpen = false },
            title = { Text(stringResource(R.string.gerin_account_gmail_connect)) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = HertzDimensions.DialogContentMaxHeight)
                        .verticalScroll(rememberScrollState()),
                ) {
                    HertzTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text(stringResource(R.string.gerin_account_gmail_address_input_label)) },
                        singleLine = true,
                        enabled = !state.busy,
                        isError = address.isNotBlank() && !addressValid,
                        supportingText = if (address.isNotBlank() && !addressValid) {
                            { Text(stringResource(R.string.gerin_account_gmail_address_invalid)) }
                        } else {
                            null
                        },
                    )
                    HertzTextField(
                        value = appPassword,
                        onValueChange = { appPassword = normalizeGmailAppPassword(it) },
                        label = { Text(stringResource(R.string.gerin_account_gmail_password_label)) },
                        singleLine = true,
                        enabled = !state.busy,
                        visualTransformation = PasswordVisualTransformation(),
                        isError = normalizedPassword.isNotBlank() && !passwordValid,
                        supportingText = if (normalizedPassword.isNotBlank() && !passwordValid) {
                            { Text(stringResource(R.string.gerin_account_gmail_password_invalid)) }
                        } else {
                            null
                        },
                        modifier = Modifier.padding(top = HertzDimensions.GridMedium),
                    )
                    GlassPillButton(
                        text = stringResource(R.string.gerin_account_gmail_open_app_passwords),
                        icon = HertzIcons.ExternalLink,
                        filled = false,
                        onClick = openAppPasswords,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = HertzDimensions.GridMedium),
                    )
                    HertzTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text(stringResource(R.string.gerin_account_gmail_label_input_label)) },
                        singleLine = true,
                        enabled = !state.busy,
                        modifier = Modifier.padding(top = HertzDimensions.GridMedium),
                    )
                }
            },
            dismissButton = {
                GlassTextButton(stringResource(R.string.common_cancel), onClick = { connectGmailOpen = false })
            },
            confirmButton = {
                GlassPillButton(
                    text = stringResource(R.string.gerin_account_gmail_connect),
                    onClick = {
                        viewModel.connectGmail(address, normalizedPassword, label) { success ->
                            appPassword = ""
                            if (success) connectGmailOpen = false
                        }
                    },
                    enabled = !state.busy && addressValid && passwordValid && labelValid,
                )
            },
        )
    }

    if (connectEmailOpen) {
        var address by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var label by remember { mutableStateOf("") }
        val addressValid = isValidEmailAddress(address.trim())
        val passwordValid = isValidEmailPassword(password)
        val labelValid = isValidMailLabel(label.trim().ifBlank { null })
        HertzAlertDialog(
            onDismissRequest = { connectEmailOpen = false },
            title = { Text(stringResource(R.string.gerin_account_email_cz_connect)) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = HertzDimensions.DialogContentMaxHeight)
                        .verticalScroll(rememberScrollState()),
                ) {
                    Text(
                        text = stringResource(R.string.gerin_account_email_cz_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = HertzDimensions.GridMedium),
                    )
                    HertzTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text(stringResource(R.string.gerin_account_gmail_address_input_label)) },
                        singleLine = true,
                        enabled = !state.busy,
                        isError = address.isNotBlank() && !addressValid,
                        supportingText = if (address.isNotBlank() && !addressValid) {
                            { Text(stringResource(R.string.gerin_account_gmail_address_invalid)) }
                        } else {
                            null
                        },
                    )
                    HertzTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(stringResource(R.string.gerin_account_email_cz_password_label)) },
                        singleLine = true,
                        enabled = !state.busy,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.padding(top = HertzDimensions.GridMedium),
                    )
                    HertzTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text(stringResource(R.string.gerin_account_gmail_label_input_label)) },
                        singleLine = true,
                        enabled = !state.busy,
                        modifier = Modifier.padding(top = HertzDimensions.GridMedium),
                    )
                }
            },
            dismissButton = {
                GlassTextButton(stringResource(R.string.common_cancel), onClick = { connectEmailOpen = false })
            },
            confirmButton = {
                GlassPillButton(
                    text = stringResource(R.string.gerin_account_email_cz_connect),
                    onClick = {
                        viewModel.connectEmail(address, password, label) { success ->
                            password = ""
                            if (success) connectEmailOpen = false
                        }
                    },
                    enabled = !state.busy && addressValid && passwordValid && labelValid,
                )
            },
        )
    }

    val pendingRename = renameTarget
    if (pendingRename != null) {
        var newLabel by remember(pendingRename.address, pendingRename.kind) {
            mutableStateOf(pendingRename.currentLabel.orEmpty())
        }
        val labelValid = isValidMailLabel(newLabel.trim())
        HertzAlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text(stringResource(R.string.gerin_account_mail_rename_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium)) {
                    Text(
                        text = pendingRename.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HertzTextField(
                        value = newLabel,
                        onValueChange = { newLabel = it },
                        label = { Text(stringResource(R.string.gerin_account_gmail_label_input_label)) },
                        singleLine = true,
                        enabled = !state.busy,
                        isError = !labelValid,
                    )
                }
            },
            dismissButton = {
                GlassTextButton(stringResource(R.string.common_cancel), onClick = { renameTarget = null })
            },
            confirmButton = {
                GlassPillButton(
                    text = stringResource(R.string.common_save),
                    onClick = {
                        val onDone: (Boolean) -> Unit = { success ->
                            if (success) renameTarget = null
                        }
                        when (pendingRename.kind) {
                            MailProviderKind.GMAIL -> viewModel.renameGmailAccount(
                                pendingRename.address,
                                newLabel,
                                onDone,
                            )
                            MailProviderKind.EMAIL -> viewModel.renameEmailAccount(
                                pendingRename.address,
                                newLabel,
                                onDone,
                            )
                        }
                    },
                    enabled = !state.busy && labelValid,
                )
            },
        )
    }

    val pendingDisconnect = disconnectTarget
    if (pendingDisconnect != null) {
        HertzAlertDialog(
            onDismissRequest = { disconnectTarget = null },
            title = { Text(stringResource(R.string.gerin_account_mail_disconnect_title)) },
            text = {
                Text(stringResource(R.string.gerin_account_gmail_disconnect_body, pendingDisconnect.address))
            },
            dismissButton = {
                GlassTextButton(stringResource(R.string.common_cancel), onClick = { disconnectTarget = null })
            },
            confirmButton = {
                GlassPillButton(
                    text = stringResource(R.string.gerin_account_gmail_disconnect),
                    onClick = {
                        val onDone: (Boolean) -> Unit = { disconnectTarget = null }
                        when (pendingDisconnect.kind) {
                            MailProviderKind.GMAIL -> viewModel.disconnectGmail(pendingDisconnect.address, onDone)
                            MailProviderKind.EMAIL -> viewModel.disconnectEmail(pendingDisconnect.address, onDone)
                        }
                    },
                    enabled = !state.busy,
                    destructive = true,
                )
            },
        )
    }
}

@Composable
private fun MailProviderCard(
    title: String,
    subtitle: String?,
    connected: Boolean,
    accounts: List<AccountMailAccount>,
    maxAccounts: Int,
    lastError: String?,
    connectLabel: String,
    limitText: String,
    busy: Boolean,
    onConnect: () -> Unit,
    onRename: (AccountMailAccount) -> Unit,
    onDisconnect: (AccountMailAccount) -> Unit,
) {
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HertzDimensions.CardPadding),
            verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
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
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = HertzGlass.contentOnGlass(),
                        )
                        Box(
                            modifier = Modifier
                                .clip(HertzShapes.Pill)
                                .background(
                                    if (connected || accounts.isNotEmpty()) HertzGlass.fillAccentTint()
                                    else HertzGlass.fillRaised(),
                                )
                                .padding(horizontal = HertzDimensions.GridMedium, vertical = 2.dp),
                        ) {
                            Text(
                                text = "${accounts.size}/$maxAccounts",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (connected || accounts.isNotEmpty()) {
                                    HertzGlass.accentText()
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = HertzDimensions.Grid),
                        )
                    }
                }
            }
            AccountErrorLine(lastError)
            GlassPillButton(
                text = connectLabel,
                icon = HertzIcons.Plus,
                onClick = onConnect,
                enabled = !busy && accounts.size < maxAccounts,
                modifier = Modifier.fillMaxWidth(),
            )
            if (accounts.size >= maxAccounts) {
                Text(
                    text = limitText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (accounts.isNotEmpty()) {
                GlassDivider()
                Column(modifier = Modifier.fillMaxWidth()) {
                    accounts.forEachIndexed { index, account ->
                        if (index > 0) GlassDivider()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = HertzDimensions.GridMedium),
                            verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = account.label?.takeIf { it.isNotBlank() }
                                        ?: account.address
                                        ?: stringResource(R.string.gerin_account_gmail_unknown_account),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!account.label.isNullOrBlank() && !account.address.isNullOrBlank()) {
                                    Text(
                                        text = account.address,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(top = 2.dp),
                                    )
                                }
                            }
                            if (account.address != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(HertzShapes.Pill)
                                            .background(HertzGlass.fillRaised())
                                            .clickable(
                                                enabled = !busy,
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                            ) { onRename(account) }
                                            .padding(
                                                horizontal = HertzDimensions.GridLarge,
                                                vertical = HertzDimensions.GridMedium,
                                            ),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.gerin_account_mail_rename),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = HertzGlass.contentOnGlass(),
                                            maxLines = 1,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(HertzShapes.Pill)
                                            .background(HertzGlass.fillRaised())
                                            .clickable(
                                                enabled = !busy,
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                            ) { onDisconnect(account) }
                                            .padding(
                                                horizontal = HertzDimensions.GridLarge,
                                                vertical = HertzDimensions.GridMedium,
                                            ),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.gerin_account_gmail_disconnect),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.error,
                                            maxLines = 1,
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

// ---------- schedules ----------

@Composable
internal fun AccountSchedulesFeature(
    viewModel: GerinFeaturesViewModel,
    noticeCode: String?,
    onBack: () -> Unit,
) {
    val state by viewModel.accountSchedules.collectAsState()
    val tasks = state.data.orEmpty()
    var deleteTarget by remember { mutableStateOf<AccountScheduleTask?>(null) }
    FeaturePage(
        title = stringResource(R.string.gerin_account_schedules_title),
        subtitle = "",
        onBack = onBack,
        busy = state.busy && state.data == null,
        errorCode = state.errorCode,
        noticeCode = noticeCode,
    ) {
        if (tasks.isEmpty() && !state.busy) {
            item(key = "empty") { FeatureEmpty(stringResource(R.string.gerin_account_schedules_empty)) }
        }
        items(tasks.size, key = { index -> tasks[index].id }) { index ->
            HertzListRow {
            val task = tasks[index]
            ScheduleTaskCard(
                task = task,
                busy = state.busy,
                onPause = { viewModel.scheduleAction("pause", task.id) {} },
                onResume = { viewModel.scheduleAction("resume", task.id) {} },
                onDelete = { deleteTarget = task },
            )
            }
        }
    }
    val pendingDelete = deleteTarget
    if (pendingDelete != null) {
        HertzAlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.gerin_account_schedule_delete_title)) },
            text = { Text(stringResource(R.string.gerin_account_schedule_delete_body)) },
            dismissButton = {
                GlassTextButton(stringResource(R.string.common_cancel), onClick = { deleteTarget = null })
            },
            confirmButton = {
                GlassPillButton(
                    text = stringResource(R.string.common_delete),
                    onClick = {
                        viewModel.scheduleAction("delete", pendingDelete.id) { deleteTarget = null }
                    },
                    enabled = !state.busy,
                    destructive = true,
                )
            },
        )
    }
}

internal data class ScheduleIntervalHuman(
    val unit: ScheduleIntervalUnit,
    val count: Int,
)

internal enum class ScheduleIntervalUnit { DAYS, HOURS, MINUTES }

internal fun decomposeScheduleIntervalMinutes(minutes: Int): ScheduleIntervalHuman = when {
    minutes >= 1440 && minutes % 1440 == 0 -> ScheduleIntervalHuman(ScheduleIntervalUnit.DAYS, minutes / 1440)
    minutes >= 60 && minutes % 60 == 0 -> ScheduleIntervalHuman(ScheduleIntervalUnit.HOURS, minutes / 60)
    else -> ScheduleIntervalHuman(ScheduleIntervalUnit.MINUTES, minutes)
}

internal fun parseIsoInstantEpochMsOrNull(value: String?): Long? {
    val trimmed = value?.trim()?.takeIf { it.isNotBlank() } ?: return null
    return runCatching { Instant.parse(trimmed).toEpochMilli() }.getOrNull()
}

private fun formatScheduleDays(days: List<Int>, locale: Locale = Locale.getDefault()): String? {
    if (days.isEmpty()) return null
    val labels = days.mapNotNull { day ->
        val dow = when (day) {
            0, 7 -> DayOfWeek.SUNDAY
            in 1..6 -> DayOfWeek.of(day)
            else -> null
        }
        dow?.getDisplayName(TextStyle.SHORT, locale)
    }.distinct()
    return labels.takeIf { it.isNotEmpty() }?.joinToString(", ")
}

@Composable
private fun formatScheduleHuman(schedule: AccountSchedule, nextRunAtEpochMs: Long?): String {
    val type = schedule.type?.lowercase(Locale.ROOT)
    val parts = buildList {
        when (type) {
            "once" -> {
                add(stringResource(R.string.gerin_schedule_type_once))
                val atEpoch = parseIsoInstantEpochMsOrNull(schedule.at) ?: nextRunAtEpochMs
                if (atEpoch != null) {
                    add(formatTimestamp(atEpoch))
                } else {
                    schedule.at?.takeIf { it.isNotBlank() }?.let(::add)
                }
            }
            "interval" -> {
                val mins = schedule.minutes
                if (mins != null && mins > 0) {
                    val human = decomposeScheduleIntervalMinutes(mins)
                    add(
                        when (human.unit) {
                            ScheduleIntervalUnit.DAYS -> when {
                                human.count == 1 -> stringResource(R.string.gerin_schedule_every_day)
                                human.count in 2..4 -> stringResource(R.string.gerin_schedule_every_few_days, human.count)
                                else -> stringResource(R.string.gerin_schedule_every_days, human.count)
                            }
                            ScheduleIntervalUnit.HOURS -> if (human.count == 1) {
                                stringResource(R.string.gerin_schedule_every_hour)
                            } else {
                                stringResource(R.string.gerin_schedule_every_hours, human.count)
                            }
                            ScheduleIntervalUnit.MINUTES ->
                                stringResource(R.string.gerin_schedule_every_minutes, human.count)
                        },
                    )
                } else {
                    schedule.type?.let(::add)
                }
            }
            "daily" -> {
                add(stringResource(R.string.gerin_schedule_type_daily))
                schedule.time?.takeIf { it.isNotBlank() }?.let(::add)
            }
            "weekly" -> {
                add(stringResource(R.string.gerin_schedule_type_weekly))
                formatScheduleDays(schedule.days)?.let(::add)
                schedule.time?.takeIf { it.isNotBlank() }?.let(::add)
            }
            else -> {
                schedule.type?.let(::add)
                schedule.minutes?.takeIf { it > 0 }?.let { mins ->
                    val human = decomposeScheduleIntervalMinutes(mins)
                    add(
                        when (human.unit) {
                            ScheduleIntervalUnit.DAYS -> when {
                                human.count == 1 -> stringResource(R.string.gerin_schedule_every_day)
                                human.count in 2..4 -> stringResource(R.string.gerin_schedule_every_few_days, human.count)
                                else -> stringResource(R.string.gerin_schedule_every_days, human.count)
                            }
                            ScheduleIntervalUnit.HOURS -> if (human.count == 1) {
                                stringResource(R.string.gerin_schedule_every_hour)
                            } else {
                                stringResource(R.string.gerin_schedule_every_hours, human.count)
                            }
                            ScheduleIntervalUnit.MINUTES ->
                                stringResource(R.string.gerin_schedule_every_minutes, human.count)
                        },
                    )
                }
                schedule.time?.takeIf { it.isNotBlank() }?.let(::add)
                formatScheduleDays(schedule.days)?.let(::add)
                val atEpoch = parseIsoInstantEpochMsOrNull(schedule.at)
                if (atEpoch != null) {
                    add(formatTimestamp(atEpoch))
                } else {
                    schedule.at?.takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        }
    }
    if (parts.isNotEmpty()) return parts.joinToString(" · ")
    return nextRunAtEpochMs?.let(::formatTimestamp) ?: "—"
}

@Composable
private fun localizedScheduleStatus(status: String): String = when (status.lowercase(Locale.ROOT)) {
    "active" -> stringResource(R.string.gerin_schedule_status_active)
    "paused" -> stringResource(R.string.gerin_schedule_status_paused)
    "finished", "completed", "done" -> stringResource(R.string.gerin_schedule_status_finished)
    "failed", "error" -> stringResource(R.string.gerin_schedule_status_failed)
    "pending", "running", "claimed" -> stringResource(R.string.gerin_schedule_status_pending)
    else -> status.replaceFirstChar { it.titlecase(Locale.getDefault()) }
}

@Composable
private fun localizedScheduleOutcome(outcome: String?): String? {
    val clean = outcome?.trim()?.takeIf { it.isNotBlank() } ?: return null
    return when (clean.lowercase(Locale.ROOT)) {
        "ok", "success", "succeeded" -> stringResource(R.string.gerin_schedule_outcome_ok)
        "error", "failed" -> stringResource(R.string.gerin_schedule_status_failed)
        else -> clean
    }
}

@Composable
private fun ScheduleTaskCard(
    task: AccountScheduleTask,
    busy: Boolean,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit,
) {
    var expanded by remember(task.id) { mutableStateOf(false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = HertzMotion.microSpec(),
        label = "scheduleExpand",
    )
    val isPaused = task.status?.equals("paused", ignoreCase = true) == true
    val scheduleSummary = task.schedule?.let { formatScheduleHuman(it, task.nextRunAtEpochMs) }
        ?: task.nextRunAtEpochMs?.let(::formatTimestamp)
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = { expanded = !expanded },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HertzDimensions.CardPadding)
                .animateContentSize(HertzMotion.containerSpec()),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title?.takeIf { it.isNotBlank() } ?: task.id,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = HertzGlass.contentOnGlass(),
                        maxLines = if (expanded) 3 else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!scheduleSummary.isNullOrBlank()) {
                        Text(
                            text = scheduleSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = HertzDimensions.Grid),
                        )
                    }
                }
                if (!task.status.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(HertzShapes.Pill)
                            .background(if (isPaused) HertzGlass.fillAccentTint() else HertzGlass.fillRaised())
                            .padding(horizontal = HertzDimensions.GridMedium, vertical = HertzDimensions.Grid),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = localizedScheduleStatus(task.status),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPaused) HertzGlass.accentText() else HertzGlass.contentOnGlass(),
                            maxLines = 1,
                        )
                    }
                }
                Icon(
                    imageVector = HertzIcons.ScrollDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(HertzDimensions.IconSizeSmall)
                        .rotate(chevronRotation),
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(HertzMotion.containerSpec()),
                exit = shrinkVertically(HertzMotion.overlayExitSpec()),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    GlassDivider(modifier = Modifier.padding(vertical = HertzDimensions.GridLarge))
                    task.nextRunAtEpochMs?.let {
                        AccountStatusLine(
                            stringResource(R.string.gerin_account_schedule_next_run_label),
                            formatTimestamp(it),
                        )
                    }
                    task.lastRunAtEpochMs?.let {
                        AccountStatusLine(
                            stringResource(R.string.gerin_account_schedule_last_run_label),
                            formatTimestamp(it),
                        )
                    }
                    AccountStatusLine(
                        stringResource(R.string.gerin_account_schedule_run_count_label),
                        task.runCount.toString(),
                    )
                    AccountStatusLine(
                        stringResource(R.string.gerin_account_schedule_last_outcome_label),
                        localizedScheduleOutcome(task.lastOutcome),
                    )
                    if (task.pending != null) {
                        Text(
                            text = stringResource(R.string.gerin_account_schedule_pending),
                            style = MaterialTheme.typography.labelSmall,
                            color = HertzGlass.accentText(),
                            modifier = Modifier.padding(top = HertzDimensions.Grid),
                        )
                    }
                    AccountErrorLine(task.lastError)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = HertzDimensions.CardPadding),
                        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                    ) {
                        GlassPillButton(
                            text = stringResource(
                                if (isPaused) R.string.gerin_account_schedule_resume
                                else R.string.gerin_account_schedule_pause,
                            ),
                            onClick = if (isPaused) onResume else onPause,
                            enabled = !busy,
                            filled = false,
                            modifier = Modifier.weight(1f),
                        )
                        GlassPillButton(
                            text = stringResource(R.string.common_delete),
                            onClick = onDelete,
                            enabled = !busy,
                            filled = false,
                            destructive = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

// ---------- shared detail page for brain / skills / dreams ----------

@Composable
private fun ReadOnlyDetailPage(
    title: String,
    subtitle: String?,
    busy: Boolean,
    content: String?,
    errorCode: String?,
    errorDetail: String?,
    onRetry: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    FeaturePage(
        title = title,
        subtitle = "",
        onBack = onBack,
        busy = false,
        errorCode = null,
        noticeCode = null,
    ) {
        if (!subtitle.isNullOrBlank() && subtitle != title) {
            item(key = "detail-subtitle") {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        when {
            busy && content == null -> item(key = "detail-loading") {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(HertzDimensions.CardPadding),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
                    ) {
                        AtomSpinner(
                            color = MaterialTheme.colorScheme.primary,
                            size = HertzDimensions.IconSize,
                        )
                        Text(
                            text = stringResource(R.string.gerin_feature_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            errorCode != null -> item(key = "detail-error") {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(HertzDimensions.CardPadding),
                        verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                    ) {
                        Text(
                            text = featureErrorText(errorCode),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                        if (!errorDetail.isNullOrBlank()) {
                            SelectionContainer {
                                Text(
                                    text = errorDetail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        GlassPillButton(
                            text = stringResource(R.string.common_retry),
                            onClick = onRetry,
                            filled = false,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            content != null -> item(key = "detail-body") {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    SelectionContainer {
                        if (content.isBlank()) {
                            Text(
                                text = stringResource(R.string.gerin_feature_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(HertzDimensions.CardPadding),
                            )
                        } else {
                            MarkdownText(
                                text = content,
                                color = HertzGlass.contentOnGlass(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(HertzDimensions.CardPadding),
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------- brain ----------

private enum class BrainViewMode { MAP, LIST }

@Composable
internal fun AccountBrainFeature(
    viewModel: GerinFeaturesViewModel,
    noticeCode: String?,
    onBack: () -> Unit,
) {
    val state by viewModel.accountBrain.collectAsState()
    val nodeState by viewModel.accountBrainNode.collectAsState()
    var selectedNode by remember { mutableStateOf<AccountBrainNode?>(null) }
    var viewMode by rememberSaveable { mutableStateOf(BrainViewMode.MAP) }
    val brain = state.data

    val current = selectedNode
    if (current != null) {
        ReadOnlyDetailPage(
            title = current.title?.takeIf { it.isNotBlank() } ?: current.id,
            subtitle = current.id,
            busy = nodeState.busy,
            content = nodeState.data?.content,
            errorCode = nodeState.errorCode,
            errorDetail = nodeState.errorDetail,
            onRetry = { viewModel.loadBrainNode(current.id) },
            onBack = {
                selectedNode = null
                viewModel.closeBrainNode()
            },
        )
        return
    }

    val openNode: (AccountBrainNode) -> Unit = { node ->
        selectedNode = node
        viewModel.loadBrainNode(node.id)
    }

    if (viewMode == BrainViewMode.MAP) {
        val hazeState = remember { HazeState() }
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .haze(hazeState, HertzGlass.hazeStyle())
                    .padding(
                        start = HertzDimensions.ScreenPadding,
                        end = HertzDimensions.ScreenPadding,
                        top = HertzDimensions.BarContentTop,
                        bottom = HertzDimensions.ScreenPadding,
                    ),
                verticalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
            ) {
                BrainViewModeSwitch(
                    mode = viewMode,
                    onSelect = { viewMode = it },
                )
                if (noticeCode != null) {
                    FeatureMessage(text = featureNoticeText(noticeCode), error = false)
                }
                if (state.errorCode != null) {
                    FeatureMessage(text = featureErrorText(state.errorCode!!), error = true)
                }
                when {
                    brain == null && state.busy -> {
                        AppCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(HertzDimensions.CardPadding),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridLarge),
                            ) {
                                AtomSpinner(
                                    color = MaterialTheme.colorScheme.primary,
                                    size = HertzDimensions.IconSize,
                                )
                                Text(
                                    text = stringResource(R.string.gerin_feature_loading),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    brain == null -> {
                        FeatureEmpty(stringResource(R.string.gerin_feature_empty))
                    }
                    brain.nodes.isEmpty() -> {
                        BrainCountsHeader(brain)
                        FeatureEmpty(stringResource(R.string.gerin_account_brain_empty))
                    }
                    else -> {
                        BrainCountsHeader(brain)
                        BrainGraphCanvasCard(
                            brain = brain,
                            onOpenNode = openNode,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        )
                    }
                }
            }
            GlassBar(
                title = stringResource(R.string.gerin_account_brain_title),
                hazeState = hazeState,
                onBack = onBack,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
        return
    }

    FeaturePage(
        title = stringResource(R.string.gerin_account_brain_title),
        subtitle = "",
        onBack = onBack,
        busy = state.busy && brain == null,
        errorCode = state.errorCode,
        noticeCode = noticeCode,
    ) {
        item(key = "brain-mode-switch") {
            BrainViewModeSwitch(
                mode = viewMode,
                onSelect = { viewMode = it },
            )
        }
        if (brain == null && !state.busy) {
            item(key = "empty") { FeatureEmpty(stringResource(R.string.gerin_feature_empty)) }
        }
        if (brain != null) {
            item(key = "counts") {
                BrainCountsHeader(brain)
            }
            if (brain.nodes.isEmpty()) {
                item(key = "no-nodes") {
                    FeatureEmpty(stringResource(R.string.gerin_account_brain_empty))
                }
            } else {
                item(key = "nodes-card") {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = HertzDimensions.CardPadding, vertical = HertzDimensions.Grid),
                        ) {
                            brain.nodes.forEachIndexed { index, node ->
                                if (index > 0) GlassDivider()
                                BrainNodeRow(
                                    node = node,
                                    onOpen = { openNode(node) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrainViewModeSwitch(
    mode: BrainViewMode,
    onSelect: (BrainViewMode) -> Unit,
) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = HertzShapes.Control,
        fill = HertzGlass.fill(),
        shadowElevation = HertzDimensions.NoElevation,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(HertzDimensions.Grid),
            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.Grid),
        ) {
            listOf(
                BrainViewMode.MAP to stringResource(R.string.gerin_brain_view_map),
                BrainViewMode.LIST to stringResource(R.string.gerin_brain_view_list),
            ).forEach { (itemMode, label) ->
                val selected = mode == itemMode
                val fill by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    animationSpec = HertzMotion.microSpec(),
                    label = "brainModeFill",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(HertzShapes.Pill)
                        .background(fill)
                        .clickable(role = Role.Tab) { onSelect(itemMode) }
                        .padding(vertical = HertzDimensions.GridMedium, horizontal = HertzDimensions.GridLarge),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun BrainCountsHeader(brain: AccountBrainList) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = HertzDimensions.Grid),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(
                R.string.gerin_account_brain_counts,
                brain.nodes.size,
                brain.edges.size,
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (brain.brokenLinks.isNotEmpty()) {
            Text(
                text = stringResource(
                    R.string.gerin_account_brain_broken,
                    brain.brokenLinks.size,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun BrainGraphCanvasCard(
    brain: AccountBrainList,
    onOpenNode: (AccountBrainNode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val layout by produceState<BrainGraphLayout?>(initialValue = null, key1 = brain) {
        value = withContext(Dispatchers.Default) {
            computeBrainGraphLayout(brain)
        }
    }
    var zoom by remember(brain) { mutableFloatStateOf(1f) }
    var pan by remember(brain) { mutableStateOf(Offset.Zero) }
    var highlightedNodeId by remember(brain) { mutableStateOf<String?>(null) }

    val presentTypes = remember(brain) {
        brain.nodes
            .mapNotNull { it.type?.lowercase()?.takeIf { t -> t.isNotBlank() } }
            .distinct()
            .sortedBy { brainTypeOrder(it) }
    }
    val highlightedNode = remember(layout, highlightedNodeId) {
        val id = highlightedNodeId ?: return@remember null
        layout?.nodes?.firstOrNull { it.id == id }
    }
    val isTransformed = zoom != 1f || pan != Offset.Zero

    val labelPaint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = with(density) { 11.sp.toPx() }
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
    }
    val labelBoldPaint = remember(density) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = with(density) { 11.5.sp.toPx() }
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }

    GlassSurface(
        modifier = modifier,
        shape = HertzShapes.Card,
        fill = HertzGlass.fillRaised(),
        shadowElevation = HertzDimensions.NoElevation,
    ) {
        val currentLayout = layout
        if (currentLayout == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                AtomSpinner(
                    color = MaterialTheme.colorScheme.primary,
                    size = HertzDimensions.IconSize,
                )
            }
            return@GlassSurface
        }

        val hitRadiusPx = with(density) { 28.dp.toPx() }
        val accentRed = MaterialTheme.colorScheme.primary

        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(currentLayout) {
                        detectTransformGestures { centroid, gesturePan, gestureZoom, _ ->
                            val oldZoom = zoom
                            val newZoom = (oldZoom * gestureZoom).coerceIn(0.45f, 4.5f)
                            val factor = newZoom / oldZoom
                            val center = Offset(size.width * 0.5f, size.height * 0.5f)
                            val anchor = centroid - center
                            val nextX = (pan.x - anchor.x) * factor + anchor.x + gesturePan.x
                            val nextY = (pan.y - anchor.y) * factor + anchor.y + gesturePan.y
                            val maxPanX = size.width * newZoom * 1.4f
                            val maxPanY = size.height * newZoom * 1.4f
                            pan = Offset(
                                x = nextX.coerceIn(-maxPanX, maxPanX),
                                y = nextY.coerceIn(-maxPanY, maxPanY),
                            )
                            zoom = newZoom
                        }
                    }
                    .pointerInput(currentLayout) {
                        detectTapGestures { tap ->
                            val hit = hitTestBrainGraphNode(
                                tap = tap,
                                canvasSize = size.toSize(),
                                layout = currentLayout,
                                zoom = zoom,
                                pan = pan,
                                hitRadiusPx = hitRadiusPx,
                            )
                            if (hit == null) {
                                highlightedNodeId = null
                            } else if (highlightedNodeId == hit.id) {
                                onOpenNode(hit)
                            } else {
                                highlightedNodeId = hit.id
                            }
                        }
                    },
            ) {
                if (size.width <= 0f || size.height <= 0f) return@Canvas

                // Subtle vault dot grid for spatial orientation during pan & zoom
                val gridSpacing = (32.dp.toPx() * zoom).coerceIn(20.dp.toPx(), 72.dp.toPx())
                val startX = ((size.width * 0.5f + pan.x) % gridSpacing + gridSpacing) % gridSpacing
                val startY = ((size.height * 0.5f + pan.y) % gridSpacing + gridSpacing) % gridSpacing
                val dotRadius = 1.dp.toPx()
                val dotColor = Color.White.copy(alpha = 0.045f)
                var gx = startX
                while (gx < size.width) {
                    var gy = startY
                    while (gy < size.height) {
                        drawCircle(dotColor, dotRadius, Offset(gx, gy))
                        gy += gridSpacing
                    }
                    gx += gridSpacing
                }

                val selectedId = highlightedNodeId
                val selectedNeighbors = if (selectedId != null) {
                    currentLayout.neighbors[selectedId].orEmpty()
                } else {
                    emptySet()
                }

                val screenPositions = HashMap<String, Offset>(currentLayout.nodes.size)
                currentLayout.nodes.forEach { node ->
                    val pos = currentLayout.positions[node.id] ?: return@forEach
                    screenPositions[node.id] = brainWorldToScreen(
                        pos = pos,
                        canvasSize = size,
                        maxExtent = currentLayout.maxExtent,
                        zoom = zoom,
                        pan = pan,
                    )
                }

                // 1. Edges
                val normalEdgeColor = Color.White.copy(alpha = 0.16f)
                val dimEdgeColor = Color.White.copy(alpha = 0.05f)
                val activeEdgeColor = accentRed.copy(alpha = 0.88f)
                val normalStroke = 1.dp.toPx()
                val dimStroke = 0.8.dp.toPx()
                val activeStroke = 1.75.dp.toPx()

                currentLayout.edges.forEach { edge ->
                    val a = screenPositions[edge.from] ?: return@forEach
                    val b = screenPositions[edge.to] ?: return@forEach
                    val incident = selectedId != null && (edge.from == selectedId || edge.to == selectedId)
                    val color = when {
                        selectedId == null -> normalEdgeColor
                        incident -> activeEdgeColor
                        else -> dimEdgeColor
                    }
                    drawLine(
                        color = color,
                        start = a,
                        end = b,
                        strokeWidth = when {
                            selectedId == null -> normalStroke
                            incident -> activeStroke
                            else -> dimStroke
                        },
                    )
                }

                // 2. Nodes and labels
                val nodeScale = sqrt(zoom).coerceIn(0.75f, 1.8f)
                val labelGap = 13.dp.toPx()
                val ringOffset = 4.dp.toPx()
                val ringStroke = 2.dp.toPx()
                val neighborRingStroke = 1.25.dp.toPx()
                val showAllLabels = zoom >= 1.25f || (currentLayout.nodes.size <= 26 && zoom >= 0.85f)

                currentLayout.nodes.forEach { node ->
                    val center = screenPositions[node.id] ?: return@forEach
                    val degree = currentLayout.degrees[node.id] ?: 0
                    val isSelected = node.id == selectedId
                    val isNeighbor = node.id in selectedNeighbors
                    val isHub = brainTypeOrder(node.type) <= 1 || degree >= 3

                    val baseDp = 5.5f + min(degree, 8) * 0.9f + if (brainTypeOrder(node.type) <= 1) 1.5f else 0f
                    val radius = baseDp.dp.toPx() * nodeScale

                    val alpha = when {
                        selectedId == null -> 0.95f
                        isSelected -> 1f
                        isNeighbor -> 0.95f
                        else -> 0.22f
                    }
                    val nodeColor = brainNodeColor(node.type).copy(alpha = alpha)

                    if (isSelected) {
                        drawCircle(
                            color = accentRed,
                            radius = radius + ringOffset,
                            center = center,
                            style = Stroke(width = ringStroke),
                        )
                    } else if (isNeighbor) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.35f),
                            radius = radius + ringOffset * 0.65f,
                            center = center,
                            style = Stroke(width = neighborRingStroke),
                        )
                    }

                    drawCircle(
                        color = nodeColor,
                        radius = radius,
                        center = center,
                    )

                    val showLabel = when {
                        selectedId != null -> isSelected || isNeighbor
                        else -> isHub || showAllLabels
                    }
                    if (showLabel) {
                        val paint = if (isSelected || isHub) labelBoldPaint else labelPaint
                        val labelAlpha = when {
                            isSelected -> 1f
                            isNeighbor -> 0.92f
                            isHub -> 0.90f
                            else -> 0.68f
                        }
                        paint.color = Color.White.copy(alpha = labelAlpha).toArgb()
                        drawContext.canvas.nativeCanvas.drawText(
                            brainNodeLabel(node),
                            center.x,
                            center.y + radius + labelGap,
                            paint,
                        )
                    }
                }
            }

            // Top-left compact type legend
            if (presentTypes.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(
                            start = HertzDimensions.GridLarge,
                            top = HertzDimensions.GridLarge,
                            end = if (isTransformed) 112.dp else HertzDimensions.GridLarge,
                        )
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    presentTypes.forEach { type ->
                        Row(
                            modifier = Modifier
                                .clip(HertzShapes.Pill)
                                .background(Color(0xB3000000))
                                .padding(horizontal = HertzDimensions.GridMedium, vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(brainNodeColor(type)),
                            )
                            Text(
                                text = type,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Top-right recenter pill when zoomed or panned
            AnimatedVisibility(
                visible = isTransformed,
                enter = fadeIn(HertzMotion.microSpec()),
                exit = fadeOut(HertzMotion.microSpec()),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(HertzDimensions.GridLarge),
            ) {
                Box(
                    modifier = Modifier
                        .clip(HertzShapes.Pill)
                        .background(Color(0xD9101014))
                        .clickable {
                            zoom = 1f
                            pan = Offset.Zero
                        }
                        .padding(horizontal = HertzDimensions.GridLarge, vertical = 6.dp),
                ) {
                    Text(
                        text = stringResource(R.string.gerin_brain_reset_view),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = Color.White,
                    )
                }
            }

            // Bottom inspector card when a node is selected, otherwise subtle hint
            if (highlightedNode != null) {
                val degree = currentLayout.degrees[highlightedNode.id] ?: 0
                val meta = buildList {
                    highlightedNode.type?.takeIf { it.isNotBlank() }?.let { add(it) }
                    val words = highlightedNode.words
                    if (words != null) {
                        add(
                            stringResource(
                                R.string.gerin_account_brain_node_stats,
                                words,
                                maxOf(degree.toLong(), highlightedNode.links?.size?.toLong() ?: highlightedNode.linkCount ?: 0L),
                            ),
                        )
                    } else {
                        add(stringResource(R.string.gerin_brain_connections, degree))
                    }
                }.joinToString(" · ")
                GlassSurface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(HertzDimensions.GridLarge),
                    shape = HertzShapes.CardInner,
                    fill = Color(0xEB0C0C10),
                    shadowElevation = HertzDimensions.NoElevation,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = HertzDimensions.GridLarge, vertical = HertzDimensions.GridMedium),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(brainNodeColor(highlightedNode.type)),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = highlightedNode.title?.takeIf { it.isNotBlank() } ?: highlightedNode.id,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = HertzGlass.contentOnGlass(),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        GlassPillButton(
                            text = stringResource(R.string.gerin_brain_open_note),
                            onClick = { onOpenNode(highlightedNode) },
                        )
                    }
                }
            } else {
                Text(
                    text = stringResource(R.string.gerin_brain_tap_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = HertzDimensions.GridLarge, start = HertzDimensions.CardPadding, end = HertzDimensions.CardPadding),
                )
            }
        }
    }
}

private fun brainNodeColor(type: String?): Color = when (type?.lowercase()) {
    "soul" -> Color(0xFFEE0000)
    "memory" -> Color(0xFFFF6B6B)
    "dream" -> Color(0xFFE8E8F0)
    "skill" -> Color(0xFFD4A359)
    else -> Color(0xFF8A909E)
}

private fun brainNodeLabel(node: AccountBrainNode): String {
    val raw = node.title?.takeIf { it.isNotBlank() }
        ?: node.id.substringAfterLast('/').removeSuffix(".md")
    return if (raw.length <= 22) raw else raw.take(21) + "…"
}

@Composable
private fun BrainNodeRow(node: AccountBrainNode, onOpen: () -> Unit) {
    val linkCount = node.links?.size?.toLong() ?: node.linkCount
    val meta = buildList {
        if (!node.type.isNullOrBlank()) add(node.type)
        if (node.words != null || linkCount != null) {
            add(stringResource(R.string.gerin_account_brain_node_stats, node.words ?: 0L, linkCount ?: 0L))
        }
    }.joinToString(" · ")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HertzShapes.Small)
            .clickable(onClick = onOpen)
            .padding(vertical = HertzDimensions.GridLarge),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(brainNodeColor(node.type)),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = node.title?.takeIf { it.isNotBlank() } ?: node.id,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        Icon(
            imageVector = HertzIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(HertzDimensions.IconSizeSmall),
        )
    }
}

// ---------- skills ----------

@Composable
internal fun AccountSkillsFeature(
    viewModel: GerinFeaturesViewModel,
    noticeCode: String?,
    onBack: () -> Unit,
) {
    val state by viewModel.accountSkills.collectAsState()
    val detailState by viewModel.accountSkillDetail.collectAsState()
    var selectedSkill by remember { mutableStateOf<AccountSkill?>(null) }
    val skills = state.data

    val current = selectedSkill
    if (current != null) {
        ReadOnlyDetailPage(
            title = detailState.data?.name?.takeIf { it.isNotBlank() }
                ?: current.name?.takeIf { it.isNotBlank() }
                ?: current.path,
            subtitle = current.path,
            busy = detailState.busy,
            content = detailState.data?.content,
            errorCode = detailState.errorCode,
            errorDetail = detailState.errorDetail,
            onRetry = { viewModel.loadSkillDetail(current.path) },
            onBack = {
                selectedSkill = null
                viewModel.closeSkillDetail()
            },
        )
        return
    }

    FeaturePage(
        title = stringResource(R.string.gerin_account_skills_title),
        subtitle = "",
        onBack = onBack,
        busy = state.busy && skills == null,
        errorCode = state.errorCode,
        noticeCode = noticeCode,
    ) {
        if (skills == null && !state.busy) {
            item(key = "empty") { FeatureEmpty(stringResource(R.string.gerin_feature_empty)) }
        }
        if (skills != null) {
            if (!skills.ready) {
                item(key = "not-ready") {
                    FeatureEmpty(stringResource(R.string.gerin_account_skills_not_ready))
                }
            }
            if (skills.truncated) {
                item(key = "truncated") {
                    FeatureMessage(
                        text = stringResource(R.string.gerin_account_skills_truncated),
                        error = false,
                    )
                }
            }
            if (skills.skills.isEmpty() && skills.ready) {
                item(key = "no-skills") {
                    FeatureEmpty(stringResource(R.string.gerin_account_skills_empty))
                }
            } else if (skills.skills.isNotEmpty()) {
                item(key = "skills-card") {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = HertzDimensions.CardPadding, vertical = HertzDimensions.Grid),
                        ) {
                            skills.skills.forEachIndexed { index, skill ->
                                if (index > 0) GlassDivider()
                                SkillRow(
                                    skill = skill,
                                    onOpen = {
                                        selectedSkill = skill
                                        viewModel.loadSkillDetail(skill.path)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SkillRow(skill: AccountSkill, onOpen: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HertzShapes.Small)
            .clickable(onClick = onOpen)
            .padding(vertical = HertzDimensions.GridLarge),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = skill.name?.takeIf { it.isNotBlank() } ?: skill.path,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val sub = skill.description?.takeIf { it.isNotBlank() } ?: skill.path
            Text(
                text = sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Icon(
            imageVector = HertzIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(HertzDimensions.IconSizeSmall),
        )
    }
}

// ---------- behavior ----------

@Composable
internal fun AccountBehaviorFeature(
    viewModel: GerinFeaturesViewModel,
    noticeCode: String?,
    onBack: () -> Unit,
) {
    val state by viewModel.accountBehavior.collectAsState()
    val behavior = state.data
    FeaturePage(
        title = stringResource(R.string.gerin_account_agent_behavior_label),
        subtitle = "",
        onBack = onBack,
        busy = state.busy && behavior == null,
        errorCode = state.errorCode,
        noticeCode = noticeCode,
    ) {
        if (behavior == null && !state.busy) {
            item(key = "empty") { FeatureEmpty(stringResource(R.string.gerin_feature_empty)) }
        }
        if (behavior != null) {
            items(behavior.options, key = { option -> option }) { option ->
                HertzListRow {
                val selected = option == behavior.behavior
                AppCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        if (!selected && !state.busy) viewModel.updateBehavior(option) {}
                    },
                    enabled = !state.busy,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(HertzDimensions.CardPadding),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = behaviorOptionLabel(option),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) HertzGlass.accentText() else HertzGlass.contentOnGlass(),
                            )
                            Text(
                                text = behaviorOptionDescription(option),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = HertzDimensions.Grid),
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = HertzIcons.Check,
                                contentDescription = null,
                                tint = HertzGlass.accentText(),
                            )
                        }
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun behaviorOptionLabel(option: String): String = stringResource(
    when (option) {
        "concise" -> R.string.gerin_account_behavior_concise
        "thorough" -> R.string.gerin_account_behavior_thorough
        else -> R.string.gerin_account_behavior_balanced
    },
)

@Composable
private fun behaviorOptionDescription(option: String): String = stringResource(
    when (option) {
        "concise" -> R.string.gerin_account_behavior_concise_description
        "thorough" -> R.string.gerin_account_behavior_thorough_description
        else -> R.string.gerin_account_behavior_balanced_description
    },
)

// ---------- dreams ----------

@Composable
internal fun AccountDreamsFeature(
    viewModel: GerinFeaturesViewModel,
    noticeCode: String?,
    onBack: () -> Unit,
) {
    val state by viewModel.accountDreams.collectAsState()
    val fileState by viewModel.accountDreamFile.collectAsState()
    var selectedFile by remember { mutableStateOf<AccountDreamFile?>(null) }
    val dreams = state.data

    val current = selectedFile
    if (current != null) {
        ReadOnlyDetailPage(
            title = current.name,
            subtitle = formatBytes(current.sizeBytes),
            busy = fileState.busy,
            content = fileState.data?.content,
            errorCode = fileState.errorCode,
            errorDetail = fileState.errorDetail,
            onRetry = { viewModel.loadDreamFile(current.name) },
            onBack = {
                selectedFile = null
                viewModel.closeDreamFile()
            },
        )
        return
    }

    FeaturePage(
        title = stringResource(R.string.gerin_account_dreams_title),
        subtitle = "",
        onBack = onBack,
        busy = state.busy && dreams == null,
        errorCode = state.errorCode,
        noticeCode = noticeCode,
    ) {
        if (dreams == null && !state.busy) {
            item(key = "empty") { FeatureEmpty(stringResource(R.string.gerin_feature_empty)) }
        }
        if (dreams != null) {
            if (!dreams.available) {
                item(key = "unavailable") {
                    FeatureEmpty(stringResource(R.string.gerin_account_dreams_unavailable))
                }
            }
            if (dreams.available && dreams.files.isEmpty()) {
                item(key = "no-files") {
                    FeatureEmpty(stringResource(R.string.gerin_account_dreams_empty))
                }
            } else if (dreams.files.isNotEmpty()) {
                item(key = "dreams-card") {
                    AppCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = HertzDimensions.CardPadding, vertical = HertzDimensions.Grid),
                        ) {
                            dreams.files.forEachIndexed { index, file ->
                                if (index > 0) GlassDivider()
                                DreamFileRow(
                                    file = file,
                                    onOpen = {
                                        selectedFile = file
                                        viewModel.loadDreamFile(file.name)
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DreamFileRow(file: AccountDreamFile, onOpen: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(HertzShapes.Small)
            .clickable(onClick = onOpen)
            .padding(vertical = HertzDimensions.GridLarge),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
    ) {
        Text(
            text = file.name,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = formatBytes(file.sizeBytes),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Icon(
            imageVector = HertzIcons.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(HertzDimensions.IconSizeSmall),
        )
    }
}

// ---------- timezone ----------

private data class TimeZoneOption(
    val id: String,
    val offsetLabel: String,
    val searchKey: String,
    val citySearchKey: String,
)

private fun normalizeZoneSearch(raw: String): String =
    Normalizer.normalize(raw, Normalizer.Form.NFD)
        .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        .replace('_', ' ')
        .lowercase(Locale.ROOT)
        .trim()

@Composable
internal fun AccountTimeZoneFeature(
    viewModel: GerinFeaturesViewModel,
    noticeCode: String?,
    onBack: () -> Unit,
) {
    val state by viewModel.accountTimeZone.collectAsState()
    val timeZone = state.data
    var query by remember { mutableStateOf("") }
    val allZones = remember {
        val now = Instant.now()
        val deviceZone = ZoneId.systemDefault().id
        val priority = listOf(
            deviceZone,
            "Europe/Prague",
            "Europe/Bratislava",
            "Europe/Berlin",
            "Europe/Vienna",
            "Europe/Warsaw",
            "Europe/London",
            "UTC",
            "America/New_York",
            "America/Los_Angeles",
            "Asia/Tokyo",
        ).distinct()
        val priorityIndex = priority.withIndex().associate { it.value to it.index }
        ZoneId.getAvailableZoneIds()
            .distinct()
            .sortedWith(
                compareBy<String>(
                    { priorityIndex[it] ?: Int.MAX_VALUE },
                    { it },
                ),
            )
            .map { id ->
                val offset = runCatching {
                    val raw = ZoneId.of(id).rules.getOffset(now).id
                    if (raw == "Z") "UTC+00:00" else "UTC$raw"
                }.getOrDefault("")
                val city = id.substringAfterLast('/')
                TimeZoneOption(
                    id = id,
                    offsetLabel = offset,
                    searchKey = normalizeZoneSearch("$id $offset"),
                    citySearchKey = normalizeZoneSearch(city),
                )
            }
    }
    val filteredZones = remember(query, allZones) {
        val q = normalizeZoneSearch(query)
        if (q.isEmpty()) {
            allZones
        } else {
            val tokens = q.split(Regex("\\s+")).filter { it.isNotEmpty() }
            allZones
                .filter { option -> tokens.all { token -> option.searchKey.contains(token) } }
                .sortedWith(
                    compareBy<TimeZoneOption>(
                        { if (it.citySearchKey.startsWith(q)) 0 else if (it.searchKey.startsWith(q)) 1 else 2 },
                        { it.id },
                    ),
                )
        }
    }
    val selected = timeZone?.timeZone
    FeaturePage(
        title = stringResource(R.string.gerin_account_timezone_title),
        subtitle = "",
        onBack = onBack,
        busy = state.busy && timeZone == null,
        errorCode = state.errorCode,
        noticeCode = noticeCode,
    ) {
        item(key = "current") {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = HertzDimensions.CardPadding, vertical = HertzDimensions.GridLarge),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.gerin_account_timezone_current_label),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = selected ?: stringResource(R.string.gerin_account_timezone_default),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = HertzGlass.accentText(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    if (selected != null) {
                        Box(
                            modifier = Modifier
                                .clip(HertzShapes.Pill)
                                .background(HertzGlass.fillRaised())
                                .clickable(enabled = !state.busy) {
                                    viewModel.updateTimeZone(null) {}
                                }
                                .padding(horizontal = HertzDimensions.GridLarge, vertical = HertzDimensions.GridMedium),
                        ) {
                            Text(
                                text = stringResource(R.string.gerin_account_timezone_default),
                                style = MaterialTheme.typography.labelMedium,
                                color = HertzGlass.contentOnGlass(),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
        item(key = "search") {
            HertzTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.gerin_account_timezone_search)) },
                leadingIcon = { Icon(HertzIcons.Search, contentDescription = null) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        Icon(
                            HertzIcons.Close,
                            contentDescription = stringResource(R.string.common_close),
                            modifier = Modifier.clickable { query = "" },
                        )
                    }
                } else {
                    null
                },
                singleLine = true,
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isBlank()) {
            item(key = "zone-default") {
                TimeZoneRow(
                    text = stringResource(R.string.gerin_account_timezone_default),
                    offset = null,
                    selected = selected == null,
                    enabled = !state.busy,
                    onClick = { viewModel.updateTimeZone(null) {} },
                )
            }
        }
        if (filteredZones.isEmpty()) {
            item(key = "zones-empty") {
                FeatureEmpty(stringResource(R.string.gerin_feature_empty))
            }
        } else {
            items(filteredZones, key = { zone -> zone.id }) { zone ->
                HertzListRow {
                    TimeZoneRow(
                        text = zone.id,
                        offset = zone.offsetLabel,
                        selected = selected == zone.id,
                        enabled = !state.busy,
                        onClick = {
                            viewModel.updateTimeZone(zone.id) { success ->
                                if (success) query = ""
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeZoneRow(
    text: String,
    offset: String?,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        enabled = enabled,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .padding(horizontal = HertzDimensions.CardPadding, vertical = HertzDimensions.GridMedium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(HertzDimensions.GridMedium),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) HertzGlass.accentText() else HertzGlass.contentOnGlass(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (!offset.isNullOrBlank()) {
                Text(
                    text = offset,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            if (selected) {
                Icon(
                    HertzIcons.Check,
                    contentDescription = null,
                    tint = HertzGlass.accentText(),
                    modifier = Modifier.size(HertzDimensions.IconSizeSmall),
                )
            }
        }
    }
}
