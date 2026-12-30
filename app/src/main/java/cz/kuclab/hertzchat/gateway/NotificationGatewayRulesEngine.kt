package cz.kuclab.hertzchat.gateway

import java.time.Instant
import java.time.ZoneId
import java.util.Locale

/**
 * On-device privacy & filtering engine for the Notification Gateway.
 *
 * All rules are enforced BEFORE queuing or uploading: the Gerin server only ever
 * receives notifications that pass app allow/deny, category, time window,
 * retention, and detail-level redaction rules.
 */
object NotificationGatewayRulesEngine {
    const val MAX_ID_CHARS = 180
    const val MAX_APP_CHARS = 80
    const val MAX_TITLE_CHARS = 200
    const val MAX_TEXT_CHARS = 1000
    const val MAX_PACKAGE_CHARS = 160

    private val otpCodeRegex = Regex("""(?<!\d)\d{4,8}(?!\d)""")
    private val otpKeywordRegex = Regex(
        """\b(otp|2fa|mfa|pin|tan|passcode|verification\s*code|security\s*code|login\s*code|one[-\s]*time|auth(entication)?\s*code|ověřovací\s*kód|overovaci\s*kod|bezpečnostní\s*kód|přihlašovací\s*kód|potvrzovací\s*kód|autorizační\s*kód|jednorázový\s*kód|bestätigungscode|sicherheitscode|código\s*de\s*verificación|code\s*de\s*vérification|код\s*подтверждения|код\s*підтвердження)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val bankingKeywordRegex = Regex(
        """\b(3d\s*secure|platba\s*kartou|autorizace\s*platby|zůstatek|bankovní|převod|odchozí\s*platba|příchozí\s*platba|card\s*payment|bank\s*transfer|account\s*balance|wire\s*transfer|payment\s*approved|transaction\s*alert)\b""",
        RegexOption.IGNORE_CASE,
    )
    private val deliveryKeywordRegex = Regex(
        """\b(zásilka|zasilka|balík|balik|balíček|doručení|doruceni|kurýr|kuryr|vyzvednutí|z-box|alzabox|parcel|shipment|out\s*for\s*delivery|package\s*delivered|courier|tracking|paket|lieferung|paquete|colis|посылка|посилка)\b""",
        RegexOption.IGNORE_CASE,
    )

    private val bankingPackagePrefixes = listOf(
        "cz.csas.",
        "cz.kb.",
        "cz.airbank.",
        "cz.csob.",
        "cz.moneta.",
        "cz.rb.",
        "cz.fio.",
        "cz.equabank.",
        "cz.unicredit.",
        "cz.credita.",
        "cz.mbank.",
        "cz.raiffeisen.",
        "com.revolut.",
        "com.paypal.",
        "com.wise.",
        "com.transferwise.",
        "com.n26.",
        "com.monzo.",
        "com.google.android.apps.walletnfcrel",
        "com.google.android.apps.nbu.paisa",
        "com.authenticator.",
        "com.google.android.apps.authenticator2",
        "com.azure.authenticator",
        "com.authy.",
        "com.duosecurity.",
    )

    private val messagingPackages = setOf(
        "com.google.android.apps.messaging",
        "com.android.mms",
        "com.samsung.android.messaging",
        "com.whatsapp",
        "com.whatsapp.w4b",
        "org.thoughtcrime.securesms",
        "org.telegram.messenger",
        "org.telegram.messenger.web",
        "com.facebook.orca",
        "com.viber.voip",
        "com.discord",
        "com.slack",
        "com.microsoft.teams",
        "com.skype.raider",
        "im.vector.app",
        "io.element.android.x",
    )

    private val callPackages = setOf(
        "com.google.android.dialer",
        "com.android.dialer",
        "com.samsung.android.dialer",
        "com.android.incallui",
        "com.android.server.telecom",
    )

    private val deliveryPackagePrefixes = listOf(
        "cz.zasilkovna.",
        "com.packeta.",
        "cz.ppl.",
        "cz.alza.",
        "cz.cpost.",
        "com.wolt.",
        "com.bolt.delivery",
        "com.foodora.",
        "cz.damejidlo.",
        "com.ubercab.eats",
        "com.dhl.",
        "com.dpd.",
        "com.gls.",
        "com.ups.",
        "com.fedex.",
        "com.amazon.mShop",
    )

    private val socialPackages = setOf(
        "com.instagram.android",
        "com.instagram.barcelona",
        "com.facebook.katana",
        "com.facebook.lite",
        "com.twitter.android",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.reddit.frontpage",
        "com.linkedin.android",
        "com.snapchat.android",
        "com.google.android.youtube",
        "tv.twitch.android.app",
        "com.pinterest",
    )

    fun classifyPackage(packageName: String): NotificationContentCategory {
        val pkg = packageName.trim().lowercase(Locale.ROOT)
        return when {
            pkg.isEmpty() -> NotificationContentCategory.OTHER
            bankingPackagePrefixes.any { pkg.startsWith(it) } ||
                pkg.contains("bank") || pkg.contains("wallet") || pkg.contains("authenticator") ->
                NotificationContentCategory.BANKING
            pkg in callPackages -> NotificationContentCategory.CALLS
            deliveryPackagePrefixes.any { pkg.startsWith(it) } -> NotificationContentCategory.DELIVERY
            pkg in messagingPackages -> NotificationContentCategory.MESSAGES
            pkg in socialPackages -> NotificationContentCategory.SOCIAL
            else -> NotificationContentCategory.OTHER
        }
    }

    fun classify(raw: RawCapturedNotification): NotificationContentCategory {
        val combinedText = "${raw.title} ${raw.text}".trim()
        // Security-first: detect verification/OTP codes even when delivered via SMS/chat/email.
        if (combinedText.isNotEmpty() &&
            otpKeywordRegex.containsMatchIn(combinedText) &&
            otpCodeRegex.containsMatchIn(combinedText)
        ) {
            return NotificationContentCategory.VERIFICATION_CODES
        }

        val pkgCategory = classifyPackage(raw.packageName)
        if (pkgCategory == NotificationContentCategory.BANKING) {
            return NotificationContentCategory.BANKING
        }
        if (combinedText.isNotEmpty() && bankingKeywordRegex.containsMatchIn(combinedText)) {
            return NotificationContentCategory.BANKING
        }

        when (raw.androidCategory) {
            "call", "missed_call" -> return NotificationContentCategory.CALLS
            "msg" -> return NotificationContentCategory.MESSAGES
            "social" -> return NotificationContentCategory.SOCIAL
        }

        if (pkgCategory != NotificationContentCategory.OTHER) {
            return pkgCategory
        }

        if (combinedText.isNotEmpty() && deliveryKeywordRegex.containsMatchIn(combinedText)) {
            return NotificationContentCategory.DELIVERY
        }

        return NotificationContentCategory.OTHER
    }

    fun isAppAllowed(packageName: String, rules: NotificationGatewayRules): Boolean {
        val pkg = packageName.trim()
        if (pkg.isEmpty()) return false
        if (pkg in rules.deniedPackages) return false
        return when (rules.appFilterMode) {
            NotificationAppFilterMode.ALLOW_ALL_EXCEPT_DENIED -> true
            NotificationAppFilterMode.ALLOW_ONLY_SELECTED -> pkg in rules.allowedPackages
        }
    }

    fun isWithinTimeWindow(
        timestampEpochMs: Long,
        rules: NotificationGatewayRules,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): Boolean {
        if (!rules.timeWindowEnabled) return true
        val start = rules.windowStartMinutes.coerceIn(0, 23 * 60 + 59)
        val end = rules.windowEndMinutes.coerceIn(0, 23 * 60 + 59)
        if (start == end) return true
        val zoned = Instant.ofEpochMilli(timestampEpochMs).atZone(zoneId)
        val minuteOfDay = zoned.hour * 60 + zoned.minute
        return if (start < end) {
            minuteOfDay in start until end
        } else {
            // Overnight window, e.g., 22:00 - 07:00
            minuteOfDay >= start || minuteOfDay < end
        }
    }

    fun isExpired(timestampEpochMs: Long, retentionHours: Int, nowEpochMs: Long): Boolean {
        val maxAgeMs = retentionHours.coerceAtLeast(1).toLong() * 3_600_000L
        return nowEpochMs - timestampEpochMs > maxAgeMs
    }

    /**
     * Evaluates a captured notification against all active gateway rules.
     * Applies detail-level redaction before returning [NotificationEvaluation.Allowed].
     */
    fun evaluate(
        raw: RawCapturedNotification,
        rules: NotificationGatewayRules,
        ownPackageName: String,
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): NotificationEvaluation {
        val category = classify(raw)
        if (!rules.enabled) {
            return NotificationEvaluation.Blocked(NotificationDropReason.DISABLED, category)
        }
        if (rules.paused) {
            return NotificationEvaluation.Blocked(NotificationDropReason.PAUSED, category)
        }
        val pkg = sanitizeSingleLine(raw.packageName, MAX_PACKAGE_CHARS)
        if (pkg.isEmpty() || pkg == ownPackageName) {
            return NotificationEvaluation.Blocked(NotificationDropReason.SELF_PACKAGE, category)
        }
        if (raw.isOngoing || raw.isGroupSummary) {
            return NotificationEvaluation.Blocked(NotificationDropReason.ONGOING_OR_SUMMARY, category)
        }
        val safeTimestamp = if (raw.timestamp > 0L) raw.timestamp else nowEpochMs
        if (isExpired(safeTimestamp, rules.retentionHours, nowEpochMs)) {
            return NotificationEvaluation.Blocked(NotificationDropReason.EXPIRED, category)
        }
        if (!isWithinTimeWindow(safeTimestamp, rules, zoneId)) {
            return NotificationEvaluation.Blocked(NotificationDropReason.OUTSIDE_TIME_WINDOW, category)
        }
        if (!isAppAllowed(pkg, rules)) {
            return NotificationEvaluation.Blocked(NotificationDropReason.APP_BLOCKED, category)
        }
        if (category !in rules.enabledCategories) {
            return NotificationEvaluation.Blocked(NotificationDropReason.CATEGORY_BLOCKED, category)
        }

        val cleanApp = sanitizeSingleLine(raw.appName, MAX_APP_CHARS).ifBlank { pkg }
        val cleanId = sanitizeSingleLine(raw.id, MAX_ID_CHARS).ifBlank { "$pkg:$safeTimestamp" }
        val cleanTitle = sanitizeSingleLine(raw.title, MAX_TITLE_CHARS)
        val cleanText = sanitizeMultiline(raw.text, MAX_TEXT_CHARS)

        if (rules.detailLevel == NotificationDetailLevel.FULL_TEXT && cleanTitle.isEmpty() && cleanText.isEmpty()) {
            return NotificationEvaluation.Blocked(NotificationDropReason.EMPTY_CONTENT, category)
        }

        val finalTitle = if (rules.detailLevel == NotificationDetailLevel.METADATA_ONLY) "" else cleanTitle
        val finalText = if (rules.detailLevel == NotificationDetailLevel.METADATA_ONLY) "" else cleanText

        return NotificationEvaluation.Allowed(
            QueuedGatewayNotification(
                id = cleanId,
                app = cleanApp,
                title = finalTitle,
                text = finalText,
                timestamp = safeTimestamp,
                packageName = pkg,
                category = category,
                detailLevel = rules.detailLevel,
                queuedAtEpochMs = nowEpochMs,
            ),
        )
    }

    /**
     * Re-checks an already queued item right before upload in case the user
     * tightened rules while offline, and applies metadata redaction if needed.
     */
    fun revalidateForUpload(
        item: QueuedGatewayNotification,
        rules: NotificationGatewayRules,
        ownPackageName: String,
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): QueuedGatewayNotification? {
        if (!rules.isCapturing) return null
        if (item.packageName.isBlank() || item.packageName == ownPackageName) return null
        if (isExpired(item.timestamp, rules.retentionHours, nowEpochMs)) return null
        if (!isWithinTimeWindow(item.timestamp, rules, zoneId)) return null
        if (!isAppAllowed(item.packageName, rules)) return null
        if (item.category !in rules.enabledCategories) return null
        return if (rules.detailLevel == NotificationDetailLevel.METADATA_ONLY) {
            item.copy(
                title = "",
                text = "",
                detailLevel = NotificationDetailLevel.METADATA_ONLY,
            )
        } else {
            item
        }
    }

    fun formatMinutes(minutes: Int): String {
        val clamped = minutes.coerceIn(0, 23 * 60 + 59)
        return String.format(Locale.ROOT, "%02d:%02d", clamped / 60, clamped % 60)
    }

    private fun sanitizeSingleLine(value: String, maxChars: Int): String {
        if (value.isEmpty()) return ""
        val sb = StringBuilder(minOf(value.length, maxChars))
        var prevSpace = false
        for (ch in value) {
            val normalized = if (ch.isISOControl() || ch.isWhitespace()) ' ' else ch
            if (normalized == ' ') {
                if (sb.isNotEmpty() && !prevSpace && sb.length < maxChars) {
                    sb.append(' ')
                    prevSpace = true
                }
            } else {
                if (sb.length >= maxChars) break
                sb.append(normalized)
                prevSpace = false
            }
        }
        return sb.toString().trim()
    }

    private fun sanitizeMultiline(value: String, maxChars: Int): String {
        if (value.isEmpty()) return ""
        val sb = StringBuilder(minOf(value.length, maxChars))
        for (ch in value) {
            if (ch.isISOControl() && ch != '\n' && ch != '\r' && ch != '\t') continue
            if (ch == '\r') continue
            if (sb.length >= maxChars) break
            sb.append(if (ch == '\t') ' ' else ch)
        }
        return sb.toString().trim()
    }
}
