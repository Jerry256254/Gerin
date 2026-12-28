package cz.kuclab.hertzchat.ui.navigation

/** Cold start always opens the Gerin home screen. */
object SpawnScreen {
    const val HOME = Routes.HOME
    const val GERIN = Routes.GERIN_AGENT
    const val DEFAULT = HOME

    val options: List<String> = listOf(HOME, GERIN)

    fun sanitize(value: String?): String =
        if (value != null && value in options) value else DEFAULT
}

internal fun signedInStartDestination(hasIdentity: Boolean = true, spawnScreen: String = SpawnScreen.DEFAULT): String =
    SpawnScreen.sanitize(spawnScreen)
