package cz.kuclab.hertzchat.data.agent

import android.content.Context
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Gerin does not keep a background wake-up connection. Google's server will
 * own that later. These entry points stay so existing call sites compile,
 * and they never start a service.
 */
internal object GerinNtfyFallbackControl {
    fun kick(context: Context) = Unit
    fun stop(context: Context) = Unit
}

@Singleton
class GerinNtfyFallbackStarter @Inject constructor() {
    fun start() = Unit
    fun stop() = Unit
    fun sync(state: AgentPushUiState?) = Unit
}
