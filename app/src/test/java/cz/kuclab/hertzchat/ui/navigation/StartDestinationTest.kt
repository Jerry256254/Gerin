package cz.kuclab.hertzchat.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class StartDestinationTest {
    @Test
    fun `cold start opens the Gerin home screen`() {
        assertEquals(Routes.HOME, signedInStartDestination())
    }

    @Test
    fun `unknown spawn screen falls back to home`() {
        assertEquals(Routes.HOME, signedInStartDestination(spawnScreen = "unknown"))
        assertEquals(Routes.GERIN_AGENT, signedInStartDestination(spawnScreen = SpawnScreen.GERIN))
    }
}
