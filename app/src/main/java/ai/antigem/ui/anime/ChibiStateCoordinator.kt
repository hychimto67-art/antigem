package ai.antigem.ui.anime

import ai.antigem.domain.model.AgentKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** The 5 poses of the in-app chibi mascot. */
enum class ChibiState { IDLE, THINKING, CODING, SUCCESS, ERROR }

/**
 * Standalone observer for the chibi: combines the chat's own StateFlows (`activeAgent`, `isStreaming`,
 * `isCurrentChatActivelyRunning`, `conversationError`) without adding any state to `ChatViewModel`.
 *
 * IDLE -> THINKING while a turn starts (still thinking), CODING while the agent is streaming code/output, SUCCESS when
 * the work finishes cleanly, ERROR while the active conversation has an error. SUCCESS/ERROR settle back to IDLE after
 * a short beat so the mascot doesn't stay stuck.
 */
object ChibiStateCoordinator {
    private const val SETTLE_MS = 2_400L

    fun observe(
        scope: CoroutineScope,
        agent: StateFlow<AgentKind>,
        streaming: StateFlow<Boolean>,
        running: StateFlow<Boolean>,
        error: StateFlow<String?>,
    ): StateFlow<ChibiState> {
        val out = MutableStateFlow(ChibiState.IDLE)
        scope.launch {
            var wasWorking = false
            var lastWasCodeAgent = false
            combine(agent, streaming, running, error) { a, s, r, e -> Frame(a, s, r, e) }.collect { f ->
                val next = when {
                    !f.error.isNullOrBlank() -> ChibiState.ERROR
                    f.running || f.streaming -> {
                        wasWorking = true
                        // coding agents write files/tools on the stream; on-device chat only thinks
                        lastWasCodeAgent = f.agent != AgentKind.LOCAL
                        if (f.streaming && (f.running || lastWasCodeAgent)) ChibiState.CODING else ChibiState.THINKING
                    }
                    wasWorking -> {
                        wasWorking = false
                        ChibiState.SUCCESS
                    }
                    else -> ChibiState.IDLE
                }
                out.value = next
                if (next == ChibiState.SUCCESS || next == ChibiState.ERROR) {
                    val stamped = next
                    scope.launch {
                        delay(SETTLE_MS)
                        if (out.value == stamped) out.value = ChibiState.IDLE
                    }
                }
            }
        }
        return out.asStateFlow()
    }

    private data class Frame(val agent: AgentKind, val streaming: Boolean, val running: Boolean, val error: String?)
}
