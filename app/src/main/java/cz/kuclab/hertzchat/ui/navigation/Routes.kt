package cz.kuclab.hertzchat.ui.navigation

object Routes {
    const val HOME = "home"
    const val ACCOUNT = "account"
    const val SETTINGS = "settings"
    const val SETTINGS_FEATURE = "settings/feature/{feature}"
    const val GERIN_AGENT = "gerin_agent"

    fun settingsFeature(feature: String): String = "settings/feature/$feature"
}
