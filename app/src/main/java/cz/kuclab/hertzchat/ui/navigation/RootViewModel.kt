package cz.kuclab.hertzchat.ui.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cz.kuclab.hertzchat.data.agent.GerinAgentRepository
import cz.kuclab.hertzchat.ui.assistant.agent.warmGerinAgentMessageRows
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class RootViewModel @Inject constructor(
    private val agentRepository: GerinAgentRepository,
) : ViewModel() {

    private val _startDestination = MutableStateFlow<String?>(Routes.HOME)
    val startDestination: StateFlow<String?> = _startDestination

    private val _homeDestination = MutableStateFlow(Routes.HOME)
    val homeDestination: StateFlow<String> = _homeDestination

    private val _startupUpdate = MutableStateFlow<cz.kuclab.hertzchat.update.UpdateInfo?>(null)
    val startupUpdate: StateFlow<cz.kuclab.hertzchat.update.UpdateInfo?> = _startupUpdate

    init {
        agentRepository.restore()
        viewModelScope.launch(Dispatchers.Default) {
            agentRepository.messages.collect { messages ->
                warmGerinAgentMessageRows(messages)
            }
        }
    }
}
