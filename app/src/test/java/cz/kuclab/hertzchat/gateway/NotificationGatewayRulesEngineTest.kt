package cz.kuclab.hertzchat.gateway

import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationGatewayRulesEngineTest {

    private val ownPkg = "cz.kuclab.gerin"
    private val pragueZone = ZoneId.of("Europe/Prague")
    private val midday = ZonedDateTime.of(2026, 12, 30, 12, 30, 0, 0, pragueZone).toInstant().toEpochMilli()

    private fun sample(
        id: String = "n1",
        pkg: String = "com.whatsapp",
        app: String = "WhatsApp",
        title: String = "Honza",
        text: String = "Dorazím v 18:00",
        ts: Long = midday,
        androidCategory: String? = "msg",
        ongoing: Boolean = false,
        groupSummary: Boolean = false,
    ) = RawCapturedNotification(
        id = id,
        packageName = pkg,
        appName = app,
        title = title,
        text = text,
        timestamp = ts,
        androidCategory = androidCategory,
        isOngoing = ongoing,
        isGroupSummary = groupSummary,
    )

    @Test
    fun `defaults are safe with disabled gateway and sensitive categories off`() {
        val defaults = NotificationGatewayRules()
        assertFalse(defaults.enabled)
        assertFalse(defaults.isCapturing)
        assertFalse(NotificationContentCategory.VERIFICATION_CODES in defaults.enabledCategories)
        assertFalse(NotificationContentCategory.BANKING in defaults.enabledCategories)
        assertFalse(defaults.actions.anyEnabled())
        assertEquals(0, defaults.actions.enabledCount())
    }

    @Test
    fun `disabled, paused, self package, ongoing and group summary notifications are blocked`() {
        val off = NotificationGatewayRules(enabled = false)
        assertEquals(
            NotificationDropReason.DISABLED,
            (NotificationGatewayRulesEngine.evaluate(sample(), off, ownPkg, midday, pragueZone) as NotificationEvaluation.Blocked).reason,
        )

        val paused = NotificationGatewayRules(enabled = true, paused = true)
        assertEquals(
            NotificationDropReason.PAUSED,
            (NotificationGatewayRulesEngine.evaluate(sample(), paused, ownPkg, midday, pragueZone) as NotificationEvaluation.Blocked).reason,
        )

        val active = NotificationGatewayRules(enabled = true)
        assertEquals(
            NotificationDropReason.SELF_PACKAGE,
            (NotificationGatewayRulesEngine.evaluate(sample(pkg = ownPkg), active, ownPkg, midday, pragueZone) as NotificationEvaluation.Blocked).reason,
        )
        assertEquals(
            NotificationDropReason.ONGOING_OR_SUMMARY,
            (NotificationGatewayRulesEngine.evaluate(sample(ongoing = true), active, ownPkg, midday, pragueZone) as NotificationEvaluation.Blocked).reason,
        )
        assertEquals(
            NotificationDropReason.ONGOING_OR_SUMMARY,
            (NotificationGatewayRulesEngine.evaluate(sample(groupSummary = true), active, ownPkg, midday, pragueZone) as NotificationEvaluation.Blocked).reason,
        )
    }

    @Test
    fun `OTP codes and banking apps are classified and blocked by default even inside SMS`() {
        val active = NotificationGatewayRules(enabled = true)
        val otpSms = sample(
            pkg = "com.google.android.apps.messaging",
            app = "Messages",
            title = "Banka",
            text = "Váš ověřovací kód pro přihlášení je 482910.",
        )
        val otpResult = NotificationGatewayRulesEngine.evaluate(otpSms, active, ownPkg, midday, pragueZone)
        assertTrue(otpResult is NotificationEvaluation.Blocked)
        otpResult as NotificationEvaluation.Blocked
        assertEquals(NotificationDropReason.CATEGORY_BLOCKED, otpResult.reason)
        assertEquals(NotificationContentCategory.VERIFICATION_CODES, otpResult.category)

        val bankNotif = sample(
            pkg = "cz.airbank.android",
            app = "Air Bank",
            title = "Platba kartou",
            text = "Zaplaceno 249 Kč",
            androidCategory = null,
        )
        val bankResult = NotificationGatewayRulesEngine.evaluate(bankNotif, active, ownPkg, midday, pragueZone)
        assertTrue(bankResult is NotificationEvaluation.Blocked)
        assertEquals(NotificationContentCategory.BANKING, (bankResult as NotificationEvaluation.Blocked).category)

        // Enabling VERIFICATION_CODES explicitly permits the OTP message.
        val otpAllowed = active.copy(
            enabledCategories = active.enabledCategories + NotificationContentCategory.VERIFICATION_CODES,
        )
        assertTrue(NotificationGatewayRulesEngine.evaluate(otpSms, otpAllowed, ownPkg, midday, pragueZone) is NotificationEvaluation.Allowed)
    }

    @Test
    fun `per-app allow and deny modes are strictly enforced`() {
        val denyRules = NotificationGatewayRules(
            enabled = true,
            appFilterMode = NotificationAppFilterMode.ALLOW_ALL_EXCEPT_DENIED,
            deniedPackages = setOf("com.whatsapp"),
        )
        assertEquals(
            NotificationDropReason.APP_BLOCKED,
            (NotificationGatewayRulesEngine.evaluate(sample(pkg = "com.whatsapp"), denyRules, ownPkg, midday, pragueZone) as NotificationEvaluation.Blocked).reason,
        )
        assertTrue(
            NotificationGatewayRulesEngine.evaluate(sample(pkg = "org.thoughtcrime.securesms"), denyRules, ownPkg, midday, pragueZone) is NotificationEvaluation.Allowed,
        )

        val allowOnlyRules = NotificationGatewayRules(
            enabled = true,
            appFilterMode = NotificationAppFilterMode.ALLOW_ONLY_SELECTED,
            allowedPackages = setOf("com.whatsapp"),
        )
        assertTrue(
            NotificationGatewayRulesEngine.evaluate(sample(pkg = "com.whatsapp"), allowOnlyRules, ownPkg, midday, pragueZone) is NotificationEvaluation.Allowed,
        )
        assertEquals(
            NotificationDropReason.APP_BLOCKED,
            (NotificationGatewayRulesEngine.evaluate(sample(pkg = "org.thoughtcrime.securesms"), allowOnlyRules, ownPkg, midday, pragueZone) as NotificationEvaluation.Blocked).reason,
        )
    }

    @Test
    fun `metadata-only redacts title and text before queuing and on upload revalidation`() {
        val metaRules = NotificationGatewayRules(
            enabled = true,
            detailLevel = NotificationDetailLevel.METADATA_ONLY,
        )
        val allowed = NotificationGatewayRulesEngine.evaluate(sample(), metaRules, ownPkg, midday, pragueZone)
            as NotificationEvaluation.Allowed
        assertEquals("WhatsApp", allowed.notification.app)
        assertEquals("com.whatsapp", allowed.notification.packageName)
        assertEquals("", allowed.notification.title)
        assertEquals("", allowed.notification.text)

        // Switching an already-queued FULL_TEXT item to METADATA_ONLY redacts it before upload.
        val fullQueued = (NotificationGatewayRulesEngine.evaluate(
            sample(),
            NotificationGatewayRules(enabled = true),
            ownPkg,
            midday,
            pragueZone,
        ) as NotificationEvaluation.Allowed).notification
        assertEquals("Honza", fullQueued.title)
        val revalidated = NotificationGatewayRulesEngine.revalidateForUpload(
            fullQueued,
            metaRules,
            ownPkg,
            midday,
            pragueZone,
        )
        assertNotNull(revalidated)
        assertEquals("", revalidated!!.title)
        assertEquals("", revalidated.text)
    }

    @Test
    fun `time window and retention expiration handle normal and overnight schedules`() {
        val daytime = NotificationGatewayRules(
            enabled = true,
            timeWindowEnabled = true,
            windowStartMinutes = 8 * 60,
            windowEndMinutes = 22 * 60,
        )
        val lateNight = ZonedDateTime.of(2026, 12, 30, 23, 15, 0, 0, pragueZone).toInstant().toEpochMilli()
        assertTrue(NotificationGatewayRulesEngine.isWithinTimeWindow(midday, daytime, pragueZone))
        assertFalse(NotificationGatewayRulesEngine.isWithinTimeWindow(lateNight, daytime, pragueZone))

        val overnight = daytime.copy(windowStartMinutes = 22 * 60, windowEndMinutes = 7 * 60)
        assertTrue(NotificationGatewayRulesEngine.isWithinTimeWindow(lateNight, overnight, pragueZone))
        assertFalse(NotificationGatewayRulesEngine.isWithinTimeWindow(midday, overnight, pragueZone))

        val expiredTs = midday - 25L * 3_600_000L
        val retentionRules = NotificationGatewayRules(enabled = true, retentionHours = 24)
        val blocked = NotificationGatewayRulesEngine.evaluate(
            sample(ts = expiredTs),
            retentionRules,
            ownPkg,
            midday,
            pragueZone,
        ) as NotificationEvaluation.Blocked
        assertEquals(NotificationDropReason.EXPIRED, blocked.reason)

        // Tightening retention drops previously queued older items before upload.
        val queued = QueuedGatewayNotification(
            id = "old",
            app = "WhatsApp",
            title = "Hi",
            text = "Old",
            timestamp = midday - 2L * 3_600_000L,
            packageName = "com.whatsapp",
            category = NotificationContentCategory.MESSAGES,
        )
        assertNull(
            NotificationGatewayRulesEngine.revalidateForUpload(
                queued,
                NotificationGatewayRules(enabled = true, retentionHours = 1),
                ownPkg,
                midday,
                pragueZone,
            ),
        )
    }
}
