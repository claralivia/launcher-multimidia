package dev.claralivia.launcher.voice

/** What the voice assistant panel shows. */
data class AssistantState(
    val phase: Phase = Phase.HIDDEN,
    val heard: String = "",
    val reply: String = "",
    val choices: List<String> = emptyList(),
    val level: Int = 0,
    val textOnly: Boolean = false,
) {
    enum class Phase { HIDDEN, LOADING, LISTENING, THINKING, CHOOSING, RESULT }

    val isVisible: Boolean get() = phase != Phase.HIDDEN
}
