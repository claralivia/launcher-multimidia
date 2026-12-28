package dev.claralivia.launcher.music

/** Contract with the companion player app. Android 8 drops implicit broadcasts, so everything is addressed explicitly. */
object CompanionApp {
    const val PACKAGE = "com.hy320.musica"
    const val COMMAND_ACTION = "$PACKAGE.CMD"
    const val COMMAND_RECEIVER = "$PACKAGE.CmdReceiver"
    const val STATE_ACTION = "$PACKAGE.STATE"
    const val ASSISTANT_SERVICE = "$PACKAGE.AssistService"
    const val ASSISTANT_EVENT_ACTION = "$PACKAGE.ASSIST_EVENT"
}
