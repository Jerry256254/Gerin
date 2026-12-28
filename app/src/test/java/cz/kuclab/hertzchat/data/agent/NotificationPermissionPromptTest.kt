package cz.kuclab.hertzchat.data.agent

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPermissionPromptTest {
    @Test
    fun androidThirteenAndNewerNeedARuntimeAsk() {
        assertTrue(NotificationPermissionPrompt.needsRuntimePermission(33))
        assertTrue(NotificationPermissionPrompt.needsRuntimePermission(34))
    }

    @Test
    fun olderAndroidDoesNotNeedARuntimeAsk() {
        assertFalse(NotificationPermissionPrompt.needsRuntimePermission(32))
        assertFalse(NotificationPermissionPrompt.needsRuntimePermission(26))
    }
}
